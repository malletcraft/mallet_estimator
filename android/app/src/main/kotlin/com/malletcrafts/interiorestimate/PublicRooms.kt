package com.malletcrafts.interiorestimate

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.malletcrafts.interiorestimate.pano.AsIsPath
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.PublicRestore
import com.malletcrafts.interiorestimate.pano.PublicSend
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.Readings
import com.malletcrafts.interiorestimate.pano.Renames
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.TreeNav
import com.malletcrafts.interiorestimate.pano.UploadNote
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import org.json.JSONObject

/**
 * THE PUBLIC COPY: WHAT S5 HOLDS OF EACH CAPTURE, AS THIS PHONE LAST KNEW (24 Dec 2026; the contract:
 * mcft-interior-estimate docs/public-send.md, "Notes for the phone"; DESIGN-public-signin.md §26). It lies beside the
 * upload's state as asisupload/<id>.s5.json, goes with the capture, and is what lets a send complete itself -- which
 * pictures are there -- and never put an older record over a newer one -- which record is there.
 *
 * The rules are :pano's (PublicSend). This is the file, the look at S5 before a record goes ([look]), what the sync
 * queues by itself ([queue]), and the room's line. The staff build has none of it.
 *
 * A face is named here as S5 knows it: the phone's own name of it, and `photo` for a single photo's one (AsIsPath).
 */
internal object PublicRooms {

    /** What is known of one capture. A field nobody has noted yet is null, never a guess. */
    class Kept {
        /** S5's version of the record this phone last read or sent (its `updated_at`); null: none known. */
        var version: String? = null
        /** S5 keeps MCFT's own work on it: no record of this phone's takes its place. */
        var held = false
        /** The faces S5 has a picture of, and what each was cut by (SurveyPrep.Frame.key). Null: sent by an earlier build, so S5 is asked. */
        var faces: MutableMap<String, String>? = null
        /** The faces whose picture was over S5's limit, by what they were cut by. */
        val large: MutableMap<String, String> = LinkedHashMap()
        /** The client, the site and the project the room went under ([names]). */
        var names: String? = null
        /** When the person last saved the room, until that Save is with S5; 0: nothing saved waits. */
        var save = 0L
        /** Its record goes once more though nothing changed: an older capture of the room was sent after it. */
        var last = false
        /** The version the person is asked about, and the one they said this phone's record may replace. */
        var ask: String? = null
        var allowed: String? = null
        /** The figures that do not go by themselves, as they read when they were put here; [unsure]: the person is asked about them. */
        val still: MutableMap<String, Double?> = LinkedHashMap()
        var unsure = false
        /** What S5's record holds that this build does not write, for the next one (PublicRestore.Room.extra). */
        var rest: Map<String, Any?> = emptyMap()
    }

    private val LOCK = Any()

    /** Moves whenever anything here, or an upload's state, is written: the rooms' lines and the banner are read again. */
    var tick by mutableIntStateOf(0)
        private set

    fun moved() { tick++ }

    private fun file(context: Context, id: String) = File(File(context.filesDir, "asisupload").apply { mkdirs() }, "$id.s5.json")

    @Suppress("UNCHECKED_CAST")
    private fun map(v: Any?): Map<String, Any?> = v as? Map<String, Any?> ?: emptyMap()

    private fun texts(v: Any?): MutableMap<String, String> =
        LinkedHashMap<String, String>().also { o -> for ((k, x) in map(v)) if (x is String) o[k] = x }

    /** What is known of [id]; null when nothing was ever noted -- and for a file that cannot be read, which then says nothing. */
    fun read(context: Context, id: String): Kept? = synchronized(LOCK) {
        val o = runCatching { file(context, id).takeIf { it.exists() }?.readText()?.let { SurveyPrepStore.toMap(JSONObject(it)) } }.getOrNull()
        o?.let {
            Kept().apply {
                version = it["version"] as? String
                held = it["held"] == true
                faces = if (it["faces"] == null) null else texts(it["faces"])
                large.putAll(texts(it["large"]))
                names = it["names"] as? String
                save = (it["save"] as? Number)?.toLong() ?: 0L
                last = it["last"] == true
                ask = it["ask"] as? String
                allowed = it["allowed"] as? String
                for ((k, v) in map(it["still"])) still[k] = (v as? Number)?.toDouble()
                unsure = it["unsure"] == true
                rest = map(it["rest"])
            }
        }
    }

    /** Read, changed and written as one step, whole or not at all: the screen and the upload job share it. */
    fun <T> change(context: Context, id: String, how: (Kept) -> T): T = synchronized(LOCK) {
        val k = read(context, id) ?: Kept()
        val out = how(k)
        val o = linkedMapOf<String, Any?>("version" to k.version, "held" to k.held, "faces" to k.faces, "large" to k.large, "names" to k.names, // text:value the file's own keys
            "save" to k.save, "last" to k.last, "ask" to k.ask, "allowed" to k.allowed, "still" to k.still, "unsure" to k.unsure, "rest" to k.rest) // text:value the file's own keys
        val f = file(context, id)
        val tmp = File(f.path + ".tmp")
        tmp.writeText(SurveyPrepStore.toJson(o).toString())
        if (!tmp.renameTo(f)) throw IOException("the room's state could not be kept") // text:value a full or failing storage; the job is tried again
        moved()
        out
    }

    fun forget(context: Context, id: String) {
        synchronized(LOCK) { runCatching { file(context, id).delete() } }
        moved()
    }

    /**
     * A job is queued for [id]; [saved]: by the person's Save. Its row waits again, also one that was sent before: the
     * Queue counts it, and "Remove local copy" is not offered over what S5 does not have yet.
     */
    fun queued(context: Context, id: String, saved: Boolean) {
        if (saved) runCatching { change(context, id) { it.save = System.currentTimeMillis() } }
        CaptureStore(context).setState(id, "LOCAL") // text:value the store's state, a wire value
    }

    /**
     * The Save a job of [id] answers, by its moment; 0: none, the sync queued it. A room nothing was ever noted of was
     * queued by an earlier build, or never: whatever it was to send, it goes. Read BEFORE the survey prep is.
     */
    fun saved(context: Context, id: String): Long =
        read(context, id)?.save ?: 1L.also { first -> runCatching { change(context, id) { it.save = first } } }

    // ---- the room as this phone has it now ----

    /** What the room is called, as its record says it: one text, to see whether S5 was told. */
    fun names(context: Context, c: CaptureStore.Capture): String = listOf(
        ClientNames.recordName(c.customerName, "").orEmpty(),
        Renames.recordSite(Catalogue(context).siteFor(CaptureStore(context).masters(), c.project, c.customerName, c.projectTitle)).orEmpty(),
        c.projectTitle,
    ).joinToString("\n") // text:value a separator no name holds

    /** A capture's faces by S5's name, each with the phone's own. */
    private fun faces(prep: SurveyPrep.Prep): Map<String, String> =
        if (SurveyPrep.isPhoto(prep)) mapOf(AsIsPath.PHOTO to SurveyPrep.PHOTO_SURFACE) else SurveyPrep.SURFACES.associateWith { it }

    /** What each face's picture would be cut by now: those the upload would square (AsIsUpload.pictured), and no other. */
    private fun keys(prep: SurveyPrep.Prep, size: DoubleArray?, has: (String) -> Boolean): Map<String, String> {
        val z = size ?: DoubleArray(3) { Double.NaN }
        val out = LinkedHashMap<String, String>()
        for ((s, own) in faces(prep)) if (has(own) && prep.surface(own).done()) SurveyPrep.frameOf(own, prep, z[0], z[1], z[2])?.let { out[s] = it.key() }
        return out
    }

    /**
     * The room's line (UploadNote.roomLine), and whether something is amiss that the person can see to: a send that was
     * refused, a face that cannot go as its lines are, a figure or a client only they can decide about. Faces they have not
     * set lines on, MCFT's own work on the room, and an account that is not let in yet are said and are not. Someone who
     * uses the app without signing in is told nothing of sending, here as in the banner. Reads the phone's storage: off
     * the main thread.
     */
    fun line(context: Context, tx: Tx, c: CaptureStore.Capture): Pair<String, Boolean> {
        val phase = PublicAccount.read(context).let { PublicSignin.phase(it.signedIn, it.status) }
        if (phase == PublicSignin.Phase.SIGNED_OUT) return "" to false
        val status = AsIsUpload.status(context, c.deviceId)
        val k = read(context, c.deviceId)
        val store = SurveyPrepStore(context)
        val prep = store.load(c.deviceId)
        // a room nothing was ever noted of: S5 has none of it, unless an earlier build sent it (then S5 is asked first)
        val there = if (k != null) k.faces else if (status?.ok == true) null else emptyMap<String, String>()
        val photos = if (prep == null || there == null) null else {
            val own = faces(prep)
            val has = AsIsUpload.pictured(c, prep)
            PublicSend.photos(own.keys.toList(), { prep.surface(own.getValue(it)).done() }, keys(prep, store.loadSize(c.deviceId), has), there, k?.large.orEmpty()) { has(own.getValue(it)) }
        }
        val room = UploadNote.Room(photos, held = k?.held == true, figures = stays(k, prep).size, noClient = !ClientNames.named(c.customerName),
            part = k != null && (k.version != null || !k.faces.isNullOrEmpty()))
        val refused = status?.state == "refused" && PublicSignin.canSend(phase) // text:value an upload state, never shown
        val stuck = photos?.why.orEmpty().keys.any { it == PublicSend.Why.SHAPE || it == PublicSend.Why.LARGE }
        return UploadNote.roomLine(tx, status, room) to (refused || stuck || room.figures > 0 || room.noClient)
    }

    /** The figures that are on this phone alone: kept back ([Kept.still]), and reading as they did then. */
    private fun stays(k: Kept?, prep: SurveyPrep.Prep?): List<Pair<String, Double>> =
        k?.still.orEmpty().mapNotNull { (key, v) -> v?.takeIf { Readings.same(it, prep?.actual?.get(key)) }?.let { key to it } }

    /**
     * A PROJECT THAT CAME BACK WITHOUT ITS CLIENT IS [name]'s: this [title] alone -- the others of the bucket may be other
     * clients' -- on its own row and on its captures; the sync then finds the names S5 was not told ([queue]) and sends
     * their records once more. Where the client has a project of this title on the phone already, the rooms are that one's.
     */
    fun nameClient(context: Context, cat: Catalogue, store: CaptureStore, title: String, name: String) {
        val to = cat.clients(store.masters()).firstOrNull { it.equals(name, true) } ?: name
        if (cat.localSiteFor(to, title).isNotEmpty())
            cat.removeLocal("project", TreeNav.NO_CLIENT, cat.localSiteFor(TreeNav.NO_CLIENT, title), title) // text:value the wire kind
        else cat.followClient(TreeNav.NO_CLIENT, title, to, "")
        for (c in store.all()) if (!ClientNames.named(c.customerName) && c.projectTitle.equals(title, true)) store.setNames(c.deviceId, to, c.projectTitle)
        moved()
    }

    /** S5's last word that the account's space is full, `used` and `quota` in MB, while a room of this phone waits for space. */
    fun full(context: Context): Pair<String, String>? = CaptureStore(context).all()
        .mapNotNull { c -> AsIsUpload.fullSince(context, c.deviceId)?.let { it to c.deviceId } }.maxByOrNull { it.first }
        ?.let { UploadNote.storage(AsIsUpload.status(context, it.second)?.note) }

    // ---- what the sync queues by itself (SyncWorker.publicLeg) ----

    /**
     * EVERYTHING THAT WAITS GOES, AND WHAT A SEND LEFT OUT IS COMPLETED (Amit, 22 Dec 2026: "all 6 faces were lined up
     * still all fotos were not sync"; his answer "send on Save"), the oldest capture first, so that the newest of a room
     * is sent last. A room is queued here when
     *  - its survey prep was never sent;
     *  - its send ended for want of an approval or a sign-in, or S5 had no space and may have it now (PublicSend.full);
     *  - its send waits out a failure while there is internet, or waits with no job left to start it: it starts now;
     *  - it is done, but a face with its four lines has no picture there; or its client, site or project was renamed here;
     *    or an earlier build sent it and nothing is known of what S5 has.
     * None of these is a Save: a job queued here sends a record only where S5's says something else (PublicSend.differs).
     * All but the first wait until this phone can send: a room that is there is not told that it is not.
     */
    suspend fun queue(context: Context, store: CaptureStore) {
        val preps = SurveyPrepStore(context)
        val rows = store.all().asReversed()
        val can = AsIsUpload.publicCanSend(context)
        val full = LinkedHashMap<String, Long>()
        for (c in rows) {
            val id = c.deviceId
            val prep = preps.load(id) ?: continue
            val state = AsIsUpload.stateOf(context, id)
            if (state != null && !can) continue
            AsIsUpload.fullSince(context, id)?.let { full[id] = it }
            var short = false
            if (state == "done") { // text:value an upload state, never shown
                // noted now, so that the job knows it for one the sync queued and not for a Save of an earlier build's
                val k = read(context, id) ?: change(context, id) { it }
                val there = k.faces
                short = there == null || k.last || k.names != null && k.names != names(context, c) ||
                    PublicSend.faces(keys(prep, preps.loadSize(id), AsIsUpload.pictured(c, prep)), there, k.large).isNotEmpty()
            }
            if (PublicSend.due(state, job(context, id), short)) AsIsUpload.enqueue(context, id, saved = false)
        }
        AsIsUpload.requeueSignInRefused(context, rows.map { it.deviceId })
        val taken = if (full.isEmpty()) 0L else rows.maxOf { AsIsUpload.doneAt(context, it.deviceId) }
        for (id in PublicSend.full(full, taken, System.currentTimeMillis())) AsIsUpload.enqueue(context, id, saved = false)
    }

    /** What is left of [id]'s upload job. */
    private suspend fun job(context: Context, id: String): PublicSend.Job {
        val left = WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(AsIsUpload.workName(id)).first().map { it.state }.filterNot { it.isFinished }
        return if (WorkInfo.State.RUNNING in left) PublicSend.Job.RUNS else if (left.isEmpty()) PublicSend.Job.NONE else PublicSend.Job.WAITS
    }

    // ---- the look at S5 before a record goes ----

    /** One GET through the job's own credential: S5's answer, or null where S5 has nothing there (404, [absent]) or no such call (405, an S5 from before it gave rooms back). */
    private class Got(val body: Map<String, Any?>?, val absent: Boolean)

    private suspend fun get(address: String, ask: suspend (String) -> String): Got = try {
        Got(SurveyPrepStore.toMap(JSONObject(ask(address))), absent = false)
    } catch (e: AsIsUpload.HttpError) {
        if (e.code == 404 || e.code == 405) Got(null, absent = e.code == 404) else throw e
    }

    private fun unread(): Nothing = throw IOException("S5's answer could not be read") // text:value a failed call's note, tried again later

    /**
     * S5 IS ASKED WHAT IT HOLDS OF THE CAPTURE [c] BEFORE ITS RECORD GOES, and what it says is noted; the plan is
     * PublicSend.plan's. [address] is the capture's own, [list] the account's list; [body] is the record as it would go,
     * [file] the survey prep it is made from, and [surfaces] the record's own surfaces, in which a face that will have no
     * picture there is marked so. [keys]: what each face can be cut by now. [unsent]: this phone has figures S5 was not
     * sent. [ask] makes one GET.
     */
    suspend fun look(context: Context, c: CaptureStore.Capture, address: String, list: String, body: Map<String, Any?>, file: Map<String, Any?>,
                     surfaces: JSONObject, keys: Map<String, String>, unsent: Boolean, ask: suspend (String) -> String): PublicSend.Plan {
        val id = c.deviceId
        val got = get(address, ask)
        val stored = PublicSend.stored(got.body)
        if (got.body != null && stored == null) unread()
        // S5 has nothing of it any more: what this phone saw synced of its figures is of a capture that is gone
        if (got.absent) ReadingsSync.forget(context, id)
        val was = read(context, id) ?: Kept()
        val known = PublicSend.Known(was.version, was.allowed, was.faces, was.large, saved = was.save > 0, last = was.last)
        val there = PublicSend.pictures(got.absent, stored, known) ?: (PublicRestore.rows(get(list, ask).body) ?: unread())
            .firstOrNull { it.room == c.webRoom && it.capture == id }?.images.orEmpty().associateWith { PublicSend.UNKNOWN }
        val plan = PublicSend.plan(stored, known, there, file, body, SurveyPrepStore.toMap(surfaces), keys, unsent)
        for (s in plan.without) surfaces.optJSONObject(s)?.put("image", false)
        change(context, id) { k ->
            k.faces = LinkedHashMap(there)
            k.held = stored?.held == true
            if (plan.may != PublicSend.Record.ASK) k.version = stored?.version
            if (plan.may == PublicSend.Record.MCFT) k.last = false
            k.ask = if (plan.ask) stored?.version else null
        }
        return plan
    }

    /**
     * ONE RECORD PUT, [put], around which the version is noted: while it is on its way none is known -- an answer that never
     * comes leaves it so, and the marks are compared before the next one -- a refusal leaves the one that was, and an
     * answer gives the new one. Answered `created`: S5 had no such capture, so it has no picture of it either.
     *
     * A record sent makes its capture the room's current one on the web, which is the newest one's place: where [c]'s went
     * BY ITSELF, with no Save, and S5 has a newer capture of the same room, that one's goes once more ([Kept.last]) -- by a
     * job that waits already, which may have had nothing else to say, or by the next sync.
     */
    fun recorded(context: Context, c: CaptureStore.Capture, put: () -> JSONObject): JSONObject {
        val id = c.deviceId
        val was = change(context, id) { k -> k.version.also { k.version = null } }
        val answer = try {
            put()
        } catch (e: AsIsUpload.HttpError) {
            if (e.refused) change(context, id) { it.version = was }
            throw e
        }
        val byItself = change(context, id) { k ->
            k.version = answer.optString("updated_at").ifBlank { null } // text:value S5's wire key
            k.allowed = null
            k.last = false
            if (answer.optBoolean("created", false)) k.faces = LinkedHashMap() // text:value S5's wire key
            k.save == 0L
        }
        val newest = if (byItself) CaptureStore(context).all().firstOrNull { it.webRoom == c.webRoom && sent(context, it.deviceId) } else null
        if (newest != null && newest.createdAt > c.createdAt) change(context, newest.deviceId) { it.last = true }
        return answer
    }

    /** S5 has the picture of [face], cut by [key]. */
    fun landed(context: Context, id: String, face: String, key: String) = change(context, id) { k ->
        k.large.remove(face)
        k.faces = (k.faces ?: LinkedHashMap()).also { it[face] = key }
    }

    /** The picture of [face], cut by [key], is larger than S5 takes: the room's line names it, and it is not made again until its lines move. */
    fun tooLarge(context: Context, id: String, face: String, key: String) = change(context, id) { it.large[face] = key }

    /** What of the push [p] goes by itself (PublicSend.going); where S5 keeps MCFT's record, what does not is noted as staying here. */
    fun going(context: Context, id: String, p: Readings.Push, codes: Set<String>?): Readings.Push {
        val out = PublicSend.going(p, read(context, id)?.still.orEmpty(), codes)
        if (out !== p) change(context, id) { k -> for ((key, v) in p.set) if (key !in out.set) k.still[key] = v }
        return out
    }

    /** After a part of the figures: those S5 [wrote] are there, and those of [sent] it neither wrote nor answered it holds otherwise and does not tell -- the phone keeps its own and does not send them again by itself. */
    fun figures(context: Context, id: String, sent: Map<String, Double?>, wrote: Collection<String>, answered: Set<String>) {
        val not = sent.filterKeys { it !in wrote && it !in answered }
        if (not.isEmpty() && read(context, id)?.still.isNullOrEmpty()) return
        change(context, id) { k ->
            for (key in wrote) k.still.remove(key)
            for (key in answered) k.still.remove(key)
            k.still.putAll(not)
        }
    }

    /**
     * The room's send is through: it went under [names], and the Save of the moment [save] is with S5. False when the room
     * was saved again meanwhile: that Save has a job of its own, which says how it ends.
     */
    fun done(context: Context, id: String, names: String, save: Long): Boolean = change(context, id) { k ->
        k.names = names
        (k.save <= save).also { if (it) k.save = 0 }
    }

    /**
     * THE ROOM CAME BACK FROM S5 (RoomsBack), its [prep] and [size] as they were just read back from this phone's storage:
     * it counts as sent -- the record S5 gave, its pictures of [pictured] (the phone's own names) and its figures -- and
     * nothing of it goes again until the person changes it. A figure only the record had is theirs to decide about ([Kept.unsure]).
     */
    fun restored(context: Context, id: String, room: PublicRestore.Room, prep: SurveyPrep.Prep, size: DoubleArray?, pictured: Set<String>) {
        ReadingsSync.update(context, id) { st ->
            st.seen.clear(); st.seen.putAll(room.seen); st.conflicts.clear()
        }
        forget(context, id)
        change(context, id) { k ->
            k.version = room.version
            k.held = room.held
            k.faces = LinkedHashMap(keys(prep, size) { it in pictured })
            k.still.putAll(room.unsure)
            k.unsure = room.unsure.isNotEmpty()
            k.rest = room.extra
        }
        AsIsUpload.setState(context, id, "done", null, image = pictured.isNotEmpty(), told = AsIsUpload.Told(room.work)) // text:value an upload state, never shown
    }

    /** Whether S5 has, or was given, anything of [id]: what a delete on this phone leaves with MCFT. */
    fun sent(context: Context, id: String): Boolean =
        AsIsUpload.status(context, id)?.ok == true || read(context, id)?.let { it.version != null || !it.faces.isNullOrEmpty() } == true

    // ---- the two questions (PublicRoomsUi.RoomQuestion) ----

    /** [newer]: S5's record of the room is newer than the one this phone knows. Else the [figures] that S5 does not have. */
    class Question(val newer: Boolean, val figures: List<Pair<String, Double>>)

    /** What [id] waits for the person to decide, or null. */
    fun question(context: Context, id: String): Question? {
        val k = read(context, id) ?: return null
        if (k.ask != null) return Question(newer = true, figures = emptyList())
        val figures = if (k.unsure) stays(k, SurveyPrepStore(context).load(id)) else emptyList()
        return if (figures.isEmpty()) null else Question(newer = false, figures = figures)
    }

    /** The person's word on a newer record at S5: this phone's takes the place of exactly that one, or it stays here, unsent. */
    fun answerNewer(context: Context, id: String, replace: Boolean) {
        change(context, id) { k ->
            k.allowed = if (replace) k.ask else null
            k.ask = null
        }
        if (replace) AsIsUpload.enqueue(context, id) else AsIsUpload.setState(context, id, "refused", UploadNote.PUBLIC_LEFT) // text:value an upload state, never shown
    }

    /** The person's word on the figures S5 does not have: they go, as new ones, or they stay on this phone. */
    fun answerFigures(context: Context, id: String, send: Boolean) {
        change(context, id) { k ->
            k.unsure = false
            if (send) k.still.clear()
        }
        if (send) AsIsUpload.enqueue(context, id, saved = false)
    }
}

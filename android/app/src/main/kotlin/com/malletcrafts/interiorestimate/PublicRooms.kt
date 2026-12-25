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
        /** The Google account the room is this phone's under, by one of its marks (PublicSignin.marks; PublicSend.mine). Null: nobody was signed in, or an earlier build sent it. */
        var account: String? = null
        /** S5 was given it, under [account]. */
        var sent = false
        /** The account it does not go to by itself: S5 has nothing of a room that was [sent] ([gone]), or the person left another account's room as it is. Until the next Save. */
        var not: String? = null
        val gone: Boolean get() = not?.let { PublicSend.mine(account, listOf(it)) } == true
        /** S5's version of the record this phone last read or sent (its `updated_at`); null: none known. */
        var version: String? = null
        /** The mark of a record on its way to S5 (PublicSend.print), until S5 has answered: by it the record is known for this phone's own when the answer never comes. */
        var sending: String? = null
        /** S5 keeps MCFT's own work on it: no record of this phone's takes its place. */
        var held = false
        /** The faces S5 has a picture of, and what each was cut by (SurveyPrep.Frame.key). Null: not known, so S5 is asked. */
        var faces: MutableMap<String, String>? = null
        /** The faces whose picture was over S5's limit, by what they were cut by. */
        val large: MutableMap<String, String> = LinkedHashMap()
        /** WHAT S5 CALLS THE ROOM -- the client, the site and the project of its record as this phone last read or sent it (PublicSend.names) -- never what it is called here: a name that did not go is still another one. Null: nothing was read yet. */
        var names: String? = null
        /** The row "Remove local copy" of an earlier build emptied is being filled again: until its picture is there, which goes in last, it is not (RoomsBack.whole). */
        var filling = false
        /** When the person last saved the room, until that Save is with S5; 0: nothing saved waits. 1: a Save that is only taken for granted ([change]), until S5 has answered its record ([recorded]). */
        var save = 0L
        /** Its record goes once more though nothing changed: an older capture of the room was sent after it. */
        var last = false
        /** The version of a record at S5 that is not this phone's, which nothing here replaces by itself -- the person is asked about it once something of this phone's waits -- and the one they said may be replaced. */
        var ask: String? = null
        var allowed: String? = null
        /** The figures that do not go by themselves, as they read when they were put here; [unsure]: the person is asked about them. */
        val still: MutableMap<String, Double?> = LinkedHashMap()
        var unsure = false
        /** What S5's record holds that this build does not write, for the next one (PublicRestore.Room.extra). */
        var rest: Map<String, Any?> = emptyMap()
        /** When an earlier build last had to do with its upload (PublicSend.Known.before). */
        var before = 0L
        /** The person deletes it here and at MCFT ([drop]): S5 is asked until it has answered, and nothing of it is sent but by a Save, which takes that back. */
        var drop = false
        /** Why S5 did not delete it when it was asked, as a stored note (UploadNote); until the next Save or delete. */
        var stays: String? = null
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
                account = it["account"] as? String
                sent = it["sent"] == true
                not = it["not"] as? String
                sending = it["sending"] as? String
                version = it["version"] as? String
                held = it["held"] == true
                faces = if (it["faces"] == null) null else texts(it["faces"])
                large.putAll(texts(it["large"]))
                names = it["names"] as? String
                filling = it["filling"] == true
                save = (it["save"] as? Number)?.toLong() ?: 0L
                last = it["last"] == true
                ask = it["ask"] as? String
                allowed = it["allowed"] as? String
                for ((k, v) in map(it["still"])) still[k] = (v as? Number)?.toDouble()
                unsure = it["unsure"] == true
                rest = map(it["rest"])
                before = (it["before"] as? Number)?.toLong() ?: 0L
                drop = it["drop"] == true
                stays = it["stays"] as? String
            }
        }
    }

    /**
     * Read, changed and written as one step, whole or not at all: the screen and the upload job share it. THE FIRST NOTE of
     * a room says what an earlier build left of it, and when: one that is done was sent, and S5 is asked what it has; any
     * other waits to be sent, or never was -- what it was to send, it sends, as for a Save.
     */
    fun <T> change(context: Context, id: String, how: (Kept) -> T): T = synchronized(LOCK) {
        val k = read(context, id) ?: Kept().also {
            if (AsIsUpload.stateOf(context, id) == "done") it.sent = true else it.save = 1L // text:value an upload state, never shown
            it.before = AsIsUpload.at(context, id)
        }
        val out = how(k)
        val o = linkedMapOf<String, Any?>("account" to k.account, "sent" to k.sent, "not" to k.not, "sending" to k.sending, "version" to k.version, "held" to k.held, "faces" to k.faces, "large" to k.large, "names" to k.names, "filling" to k.filling, // text:value the file's own keys
            "save" to k.save, "last" to k.last, "ask" to k.ask, "allowed" to k.allowed, "still" to k.still, "unsure" to k.unsure, "rest" to k.rest, "before" to k.before, "drop" to k.drop, "stays" to k.stays) // text:value the file's own keys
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

    /** The marks of the Google account that is signed in, the one to note first; none when nobody is. */
    private fun marks(context: Context): List<String> = PublicAccount.read(context).marks

    /** Whether [id] may go by itself to the account that is signed in ([now]; PublicSend.mine). */
    fun mine(context: Context, id: String, now: PublicAccount = PublicAccount.read(context)): Boolean = PublicSend.mine(read(context, id)?.account, now.marks)

    /**
     * A job is queued for [id]; [saved]: by the person's Save. Its row waits again, also one that was sent before: the
     * Queue counts it, and "Remove local copy" is not offered over what S5 does not have yet. FROM ITS FIRST SAVE OR SEND A
     * ROOM IS ONE ACCOUNT'S: the one signed in then, or the first that signs in while it waits ([queue]) -- never noted of a
     * room an earlier build sent, for S5 is to say whether it has it. Another account's stays that one's, whoever saves it:
     * the person is asked ([question]).
     */
    fun queued(context: Context, id: String, saved: Boolean) {
        runCatching {
            change(context, id) { k ->
                if (saved) { k.save = System.currentTimeMillis(); k.not = null; k.drop = false; k.stays = null }
                if (k.account == null && (saved || !k.sent)) k.account = marks(context).firstOrNull()
            }
        }
        CaptureStore(context).setState(id, "LOCAL") // text:value the store's state, a wire value
    }

    /** The Save a job of [id] answers, by its moment; 0: none, the sync queued it. Read BEFORE the survey prep is. */
    fun saved(context: Context, id: String): Long = read(context, id)?.save ?: change(context, id) { it.save }

    // ---- the room as this phone has it now ----

    /**
     * What S5 calls, or is to call, the project of [c]: its project's row on this phone says it (Catalogue.titleFor). A room
     * whose project is not on the phone's list, deleted here or left behind by a rename of an earlier build, stays what S5
     * was last seen to call it: the title it has here may be one only this phone gave it.
     */
    fun called(context: Context, c: CaptureStore.Capture): String = Catalogue(context).titleFor(c.customerName, c.projectTitle)
        ?: read(context, c.deviceId)?.names?.substringAfterLast("\n")?.ifEmpty { null } ?: c.projectTitle // text:value the separator of PublicSend.names

    /** The site S5 was last seen to have the room at; '' where it has none, or was not asked yet. */
    fun placed(context: Context, c: CaptureStore.Capture): String = read(context, c.deviceId)?.names?.split("\n")?.get(1).orEmpty() // text:value the separator of PublicSend.names

    /** [called], as the record says it: '' for a project without a title. */
    fun title(context: Context, c: CaptureStore.Capture): String = called(context, c).let { if (it == PublicRestore.NO_TITLE) "" else it }

    /** What the room is called on this phone, as its record would say it (PublicSend.names): beside [Kept.names] it tells whether S5 was told. */
    fun names(context: Context, c: CaptureStore.Capture): String = PublicSend.names(mapOf(
        ClientNames.KEY to ClientNames.recordName(c.customerName, ""),
        "site" to Renames.recordSite(Catalogue(context).siteFor(CaptureStore(context).masters(), c.project, c.customerName, c.projectTitle)), // text:value the record's key
        "project_title" to title(context, c))) // text:value the record's key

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
        val account = PublicAccount.read(context)
        val phase = PublicSignin.phase(account.signedIn, account.status)
        if (phase == PublicSignin.Phase.SIGNED_OUT) return "" to false
        val status = AsIsUpload.status(context, c.deviceId)
        val k = read(context, c.deviceId)
        // another account's room: what became of it there is not this one's to be told
        if (!PublicSend.mine(k?.account, account.marks)) return tx.send_other_account to (k?.not !in account.marks)
        if (k?.drop == true) return UploadNote.dropLine(tx, if (AsIsUpload.publicCanSend(context)) null else PublicSend.waiting(phase, account.status)) to false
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
            part = k != null && k.sent && !k.gone, waits = if (PublicSignin.canSend(phase)) null else PublicSend.waiting(phase, account.status), stays = k?.stays)
        val refused = status?.state == "refused" && PublicSignin.canSend(phase) // text:value an upload state, never shown
        val stuck = photos?.why.orEmpty().keys.any { it == PublicSend.Why.SHAPE || it == PublicSend.Why.LARGE }
        return UploadNote.roomLine(tx, status, room) to (refused || stuck || room.figures > 0 || room.noClient)
    }

    /** The figures that are on this phone alone: kept back ([Kept.still]), and reading as they did then. */
    private fun stays(k: Kept?, prep: SurveyPrep.Prep?): List<Pair<String, Double>> =
        k?.still.orEmpty().mapNotNull { (key, v) -> v?.takeIf { Readings.same(it, prep?.actual?.get(key)) }?.let { key to it } }

    /** The captures of the project [title] that no client is named for: those the question is about, and no other. */
    fun unnamed(all: List<CaptureStore.Capture>, title: String): List<CaptureStore.Capture> =
        all.filter { !ClientNames.named(it.customerName) && it.projectTitle.equals(title, true) }

    /**
     * ROOMS THAT CAME BACK WITHOUT THEIR CLIENT ARE [name]'s: those of this [title] the person left ticked ([ids]), and no
     * other -- the rest may be other clients'. They go into the client's own project of that name and site (Catalogue.place);
     * the sync then finds the name S5 was not told ([queue]) and sends their records once more. That project is on the list
     * before the first room moves, and the old one goes after the last: wherever this is cut off every room is in a project of
     * the tree, and the person is asked again about those still without a client.
     */
    fun nameClient(context: Context, cat: Catalogue, store: CaptureStore, title: String, name: String, ids: Set<String>) {
        val masters = store.masters()
        val to = cat.clients(masters).firstOrNull { it.equals(name, true) } ?: name
        val rooms = unnamed(store.all(), title).filter { it.deviceId in ids }
        val site = cat.localSiteFor(TreeNav.NO_CLIENT, title)
        val now = cat.place(masters, to, site, called(context, rooms.firstOrNull() ?: return))
        cat.copyScope(TreeNav.NO_CLIENT, to, site, leave = false)
        for (c in rooms) store.setNames(c.deviceId, to, now)
        if (unnamed(store.all(), title).isEmpty()) cat.removeLocal("project", TreeNav.NO_CLIENT, site, title) // text:value the wire kind
        moved()
    }

    /** S5's last word that the account's space is full, `used` and `quota` in MB, while a room of the account's waits for space. */
    fun full(context: Context): Pair<String, String>? = CaptureStore(context).all().filter { mine(context, it.deviceId) }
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
     *    or an earlier build sent it and nothing is known of what S5 has;
     *  - S5 was asked for such a room under another account than the one signed in now, and had nothing of it.
     * None of these is a Save: a job queued here sends a record only where S5's says something else (PublicSend.differs).
     * All but the first wait until this phone can send: a room that is there is not told that it is not. ANOTHER ACCOUNT'S
     * ROOMS ARE LEFT ALONE, every one of them ([mine]).
     */
    suspend fun queue(context: Context, store: CaptureStore) {
        val preps = SurveyPrepStore(context)
        val rows = store.all().asReversed().filter { mine(context, it.deviceId) }
        val can = AsIsUpload.publicCanSend(context)
        val marks = marks(context)
        val full = LinkedHashMap<String, Long>()
        for (c in rows) {
            val id = c.deviceId
            // one that goes at MCFT too: S5 is asked for that again, now, and nothing of it is sent
            if (read(context, id)?.drop == true) { if (can && job(context, id) != PublicSend.Job.RUNS) AsIsUpload.start(context, id); continue }
            val prep = preps.load(id) ?: continue
            val state = AsIsUpload.stateOf(context, id)
            // one that waits is this account's from the first time it is seen while this one is signed in, let in or not
            if (marks.isNotEmpty() && state != null && state != "done" && read(context, id)?.let { it.sent || it.account != null } != true) change(context, id) { it.account = marks.first() } // text:value an upload state, never shown
            if (state != null && !can) continue
            AsIsUpload.fullSince(context, id)?.let { full[id] = it }
            var short = false
            if (state == "done") { // text:value an upload state, never shown
                // noted now, so that the job knows it for one the sync queued and not for a Save of an earlier build's
                val k = read(context, id) ?: change(context, id) { it }
                val there = k.faces
                // where S5's record is another one ([Kept.ask]), a new name alone is looked at again before the next Save; where MCFT's stays, none goes
                short = !k.held && k.names?.let { PublicSend.renamed(names(context, c), it) } == true || k.ask == null && (there == null || k.last ||
                    PublicSend.faces(keys(prep, preps.loadSize(id), AsIsUpload.pictured(c, prep)), there, k.large).isNotEmpty())
            } else if (state == "refused") short = read(context, id)?.let { it.gone && it.not !in marks } == true // text:value an upload state, never shown
            if (PublicSend.due(state, short) { job(context, id) }) AsIsUpload.enqueue(context, id, saved = false)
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
     * PublicSend.plan's. [who] is the account that asks. [address] is the capture's own, [list] the account's list; [body]
     * is the record as it would go -- a name S5 has and this phone has not goes back in it (PublicSend.kept) -- and
     * [surfaces] its own surfaces, in which a face that will have no picture there is marked so. [keys]: what each face can
     * be cut by now. [unsent]: this phone has figures S5 was not sent. [ask] makes one GET.
     */
    suspend fun look(context: Context, c: CaptureStore.Capture, who: String?, address: String, list: String, body: MutableMap<String, Any?>,
                     surfaces: JSONObject, keys: Map<String, String>, unsent: Boolean, ask: suspend (String) -> String): PublicSend.Plan {
        val id = c.deviceId
        val got = get(address, ask)
        val stored = PublicSend.stored(got.body)
        if (got.body != null && stored == null) unread()
        if (stored != null) body.putAll(PublicSend.kept(body, stored.record))
        val was = read(context, id) ?: Kept()
        val known = PublicSend.Known(was.version, was.allowed, was.faces, was.large, saved = was.save > 0, last = was.last,
            sent = was.sent, sending = was.sending, before = was.before)
        val there = PublicSend.pictures(got.absent, stored, known) ?: (PublicRestore.rows(get(list, ask).body) ?: unread())
            .firstOrNull { it.room == c.webRoom && it.capture == id }?.images.orEmpty().associateWith { PublicSend.UNKNOWN }
        val plan = PublicSend.plan(stored, known, there, SurveyPrepStore.toMap(JSONObject(body as Map<*, *>)), keys, unsent)
        for (s in plan.without) surfaces.optJSONObject(s)?.put("image", false)
        // a record of this capture's that went by itself is there after all, though its answer never came: the newer ones go after
        // it now, as they do after an answer ([recorded]) -- and before it is noted as known, which is what says that they still owe it
        if (PublicSend.arrived(stored, known) && was.save <= 1L) after(context, c)
        change(context, id) { k ->
            // nothing of it under this account says nothing of what S5 has of it under another one
            k.faces = if (plan.may == PublicSend.Record.GONE) null else LinkedHashMap(there)
            k.held = stored?.held == true
            if (stored != null) { k.sent = true; k.account = who; k.names = PublicSend.names(stored.record) }
            if (plan.ours) { k.version = stored?.version; k.sending = null }
            if (plan.may != PublicSend.Record.SEND) k.last = false
            k.ask = if (plan.may == PublicSend.Record.ASK) stored?.version else null
            k.not = if (plan.may == PublicSend.Record.GONE) who else null
        }
        if (plan.may == PublicSend.Record.GONE) return plan
        // S5 has nothing of it any more, and it goes again: what this phone saw synced of its figures is of a capture that is
        // gone, and MCFT has no copy left for a figure to be kept back from -- but for those the person is asked about
        if (got.absent) ReadingsSync.forget(context, id)
        if (got.absent) change(context, id) { k -> if (!k.unsure) k.still.clear() }
        if (stored != null) ReadingsSync.update(context, id) { st -> PublicSend.bases(st.seen, stored).let { st.seen.clear(); st.seen.putAll(it) } }
        return plan
    }

    /**
     * ONE RECORD PUT, [put], of the [record] as it stands, for the account [who]. While it is on its way its mark is noted
     * beside the version this phone knows ([Kept.sending]): an answer that never comes leaves both, and the next look tells
     * whether it arrived, or never did, or another record stands there now. A refusal takes the mark away, and an answer
     * gives the new version. Answered `created`: S5 had no such capture, so it has no picture of it either.
     *
     * A record sent makes its capture the room's current one on the web, which is the newest one's place: where [c]'s went
     * BY ITSELF, with no Save, every newer capture of the same room that S5 has goes once more ([after]) -- by a job that
     * waits already, which may have had nothing else to say, or by the next sync. Every one, not the newest alone: S5 puts the
     * one it was sent last in the place of a current one that is deleted. A Save that was only taken for granted ([change])
     * is none, and ends with this answer: a try that follows completes the pictures and sends no record, so they go after it ONCE.
     * Where the answer never comes, or the app is ended before it is noted, the next look sees that the record is there, and
     * sends them after it then (PublicSend.arrived).
     */
    fun recorded(context: Context, c: CaptureStore.Capture, who: String?, record: JSONObject, put: () -> JSONObject): JSONObject {
        val id = c.deviceId
        val said = SurveyPrepStore.toMap(record)
        change(context, id) { it.sending = PublicSend.print(said) }
        val answer = try {
            put()
        } catch (e: AsIsUpload.HttpError) {
            if (e.refused) change(context, id) { it.sending = null }
            throw e
        }
        // BY ITSELF: no Save, or one that was only taken for granted ([change]). The newer ones first, and the answer's note after
        // them: whatever ends the app in between, the next look finds this record arrived, and marks them then ([look])
        if ((read(context, id)?.save ?: 0L) <= 1L) after(context, c)
        change(context, id) { k ->
            k.version = answer.optString("updated_at").ifBlank { null } // text:value S5's wire key
            k.sending = null
            k.sent = true
            k.account = who
            k.names = PublicSend.names(said)
            k.allowed = null
            k.last = false
            if (answer.optBoolean("created", false)) k.faces = LinkedHashMap() // text:value S5's wire key
            // a Save that was only taken for granted is with S5 from this answer on: what is left of its send is completed without
            // the record, or that would go at every try and send every newer capture after it each time
            if (k.save == 1L) k.save = 0L
        }
        return answer
    }

    /** Every newer capture of [c]'s room that S5 has goes once more ([Kept.last]): [c]'s record has taken the current one's place there. */
    private fun after(context: Context, c: CaptureStore.Capture) {
        for (n in CaptureStore(context).all()) if (n.webRoom == c.webRoom && n.createdAt > c.createdAt && sent(context, n.deviceId)) change(context, n.deviceId) { it.last = true }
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

    /** The room's send is through: the Save of the moment [save] is with S5. False when the room was saved again meanwhile: that Save has a job of its own, which says how it ends. */
    fun done(context: Context, id: String, save: Long): Boolean = change(context, id) { k ->
        (k.save <= save).also { if (it) k.save = 0 }
    }

    /**
     * THE ROOM CAME BACK FROM S5 (RoomsBack) for the account [who], its [prep] and [size] as they were just read back from this
     * phone's storage: it counts as sent -- the record S5 gave, which calls it [names], its pictures of [pictured] (the phone's
     * own names) and its figures -- and nothing of it goes again until the person changes it. A figure only the record had is
     * theirs to decide about ([Kept.unsure]).
     */
    fun restored(context: Context, id: String, who: String?, names: String, room: PublicRestore.Room, prep: SurveyPrep.Prep, size: DoubleArray?, pictured: Set<String>) {
        ReadingsSync.update(context, id) { st ->
            st.seen.clear(); st.seen.putAll(room.seen); st.conflicts.clear()
        }
        forget(context, id)
        change(context, id) { k ->
            k.account = who
            k.sent = true
            k.save = 0
            k.version = room.version
            k.held = room.held
            k.faces = LinkedHashMap(keys(prep, size) { it in pictured })
            k.names = names
            k.still.putAll(room.unsure)
            k.unsure = room.unsure.isNotEmpty()
            k.rest = room.extra
        }
        AsIsUpload.setState(context, id, "done", null, image = pictured.isNotEmpty(), told = AsIsUpload.Told(room.work)) // text:value an upload state, never shown
    }

    /** Whether S5 has, or was given, [id] under the account that is signed in now. */
    private fun sent(context: Context, id: String): Boolean =
        mine(context, id) && read(context, id).let { if (it == null) AsIsUpload.status(context, id)?.ok == true else it.sent && !it.gone }

    /** Whether MCFT may have a copy of [id], under whichever account: what a delete on this phone leaves there. */
    fun there(context: Context, id: String): Boolean =
        read(context, id).let { if (it == null) AsIsUpload.status(context, id)?.ok == true else it.sent && !(it.gone && it.account != null) }

    // ---- a capture deleted at MCFT too (docs/public-send.md section 5; DESIGN-public-signin.md §27) ----

    /**
     * Whether [id] can be deleted at MCFT from this phone: the account that is signed in may send, and S5 has the capture under
     * it -- which this phone knows by the version S5 gave its record. Not while S5's record is another phone's and the person
     * has not said which of the two stays ([Kept.ask]).
     */
    fun deletable(context: Context, id: String): Boolean =
        AsIsUpload.publicCanSend(context) && mine(context, id) && read(context, id)?.let { it.version != null && !it.gone && it.ask == null } == true

    /** Whether [id] is on its way out, here and at MCFT. */
    fun dropping(context: Context, id: String): Boolean = mine(context, id) && read(context, id)?.drop == true

    /** Whether [id] is not to be opened for marking after all: it is on its way out ([dropping]), or is on this phone no more -- it went with MCFT's copy, or by a delete here, while its picture was being read. */
    fun shut(context: Context, id: String): Boolean = dropping(context, id) || CaptureStore(context).all().none { it.deviceId == id }

    /**
     * THE PERSON DELETES [id] HERE AND AT MCFT, which cannot be undone (Amit, 25 Dec 2026: "Everyone: their own only"). It is
     * noted before anything else, so that it holds whatever ends the app, and its job takes the place of its send. Until S5 has
     * answered the capture is on this phone, whole, and says so; nothing opens it, and a Save or [keep] takes the delete back --
     * and so does a sign-out, or another account's sign-in ([keepAll]). False: the note could not be kept (a full storage), and
     * nothing was begun.
     */
    fun drop(context: Context, id: String): Boolean = runCatching {
        change(context, id) { it.drop = true; it.stays = null }
        CaptureStore(context).setState(id, "LOCAL") // text:value the store's state, a wire value: the Queue counts it until S5 has answered
        AsIsUpload.start(context, id)
    }.isSuccess

    /** It stays after all, and what waited of it is sent. */
    fun keep(context: Context, id: String) {
        runCatching { change(context, id) { it.drop = false } }
        SyncWorker.syncNow(context)
    }

    /**
     * NO DELETE WAITS FOR ITS ACCOUNT TO COME BACK: as the person signs out, and as another account takes the phone -- or one
     * signs in to a phone that held none, whose rooms a backup carried there -- every delete MCFT has not answered is taken back,
     * as [keep] takes one back, and the capture stays. Left noted, it would say nothing while its account is away, open for
     * marking, and go on the day that account signs in again, unasked.
     */
    fun keepAll(context: Context) {
        for (c in CaptureStore(context).all()) if (read(context, c.deviceId)?.drop == true) runCatching { change(context, c.deviceId) { it.drop = false } }
    }

    /**
     * S5 IS ASKED TO DELETE [id], by the job's own credential ([send]: a method and an address), and once it has, the capture
     * goes from this phone: true. S5 answers one it does not have any more the same, so a job that was cut off anywhere asks
     * again and ends the same way; before that answer nothing here is touched.
     *
     * False: it stays, and is sent as before. S5 will not delete it ([Kept.stays]), and then nothing is gone, there or here. Or
     * the person took the delete back while S5 was asked: S5 may have nothing of it then, which the look before a send finds.
     */
    suspend fun dropped(context: Context, id: String, send: suspend (String, String) -> String): Boolean {
        val store = CaptureStore(context)
        val c = store.all().firstOrNull { it.deviceId == id }
        if (c != null) {
            val host = BuildConfig.WEB_URL.trimEnd('/')
            // from here on this phone does not know what S5 has of it, whatever ends the app: one that is kept is looked at again
            val faces = change(context, id) { k -> k.faces.also { k.faces = null } }
            try {
                // by the name it was SENT under: a single photo's own, with its tail
                send("DELETE", host + PublicSend.path(AsIsPath.record("", c.webRoom, id)) { AsIsUpload.seg(it) })
            } catch (e: AsIsUpload.HttpError) {
                val why = PublicSend.undeleted(JsonRead, e.code, runCatching { JSONObject(e.body) }.getOrNull(), e.message.orEmpty())
                if (e.refused) change(context, id) { k -> k.faces = faces; if (why != null) { k.drop = false; k.stays = why } }
                if (why == null) throw e
                return false
            }
            // its last record was never answered, and may have landed after the delete: then S5 has the capture again, and is asked again
            if (read(context, id)?.sending != null && (PublicRestore.rows(SurveyPrepStore.toMap(JSONObject(send("GET", host + PublicSend.LIST)))) ?: unread()).any { it.room == c.webRoom && it.capture == id })
                throw IOException("it was sent again meanwhile") // text:value a failed call's note, tried again later
            // the row goes in one step with the last look at what the person wants, and the capture with it, wherever this ends
            val goes = synchronized(LOCK) { (read(context, id)?.drop == true).also { if (it) { RoomsBack.deleted(context, id); store.delete(id) } } }
            if (!goes) return false
        }
        // files that nothing reads any more, and last the note that says they are to go
        deleteCaptureFiles(context, id, c?.panoPath ?: File(File(context.filesDir, "panos"), "$id.jpg").path)
        AsIsUpload.forget(context, id)
        RoomsBack.moved()
        // the space at MCFT is free at once: the oldest room that waits for some is tried, and where it goes the sync takes up the rest
        store.all().lastOrNull { mine(context, it.deviceId) && AsIsUpload.fullSince(context, it.deviceId) != null }?.let { AsIsUpload.enqueue(context, it.deviceId, saved = false) }
        return true
    }

    // ---- the questions (PublicRoomsUi.RoomQuestion) ----

    /** [ACCOUNT]: the room is another Google account's. [NEWER]: S5's record of it is not the one this phone knows. [FIGURES]: S5 does not have them. */
    enum class Ask { ACCOUNT, NEWER, FIGURES }

    class Question(val ask: Ask, val figures: List<Pair<String, Double>> = emptyList())

    /** What [id] waits for the person to decide, or null. */
    fun question(context: Context, id: String): Question? {
        val k = read(context, id) ?: return null
        val marks = marks(context)
        if (!PublicSend.mine(k.account, marks)) return if (marks.isEmpty() || k.not in marks) null else Question(Ask.ACCOUNT)
        if (k.ask != null && AsIsUpload.stateOf(context, id) == "refused") return Question(Ask.NEWER) // text:value an upload state, never shown
        val figures = if (k.unsure) stays(k, SurveyPrepStore(context).load(id)) else emptyList()
        return if (figures.isEmpty()) null else Question(Ask.FIGURES, figures)
    }

    /**
     * The person's word on a room of another account's: it goes to the one signed in now, which has nothing of it yet, and is
     * that one's from here on; or it is left as it is, and asked about again after the next Save.
     */
    fun answerAccount(context: Context, id: String, send: Boolean) {
        val who = marks(context).firstOrNull()
        if (!send) return change(context, id) { it.not = who }
        // what is the room's own goes with it; what S5 has of it under the other account does not count here
        val was = read(context, id)
        ReadingsSync.forget(context, id)
        forget(context, id)
        change(context, id) { it.account = who; it.names = was?.names; it.rest = was?.rest.orEmpty() }
        AsIsUpload.enqueue(context, id)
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

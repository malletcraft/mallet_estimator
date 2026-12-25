package com.malletcrafts.interiorestimate

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.IntentCompat
import com.malletcrafts.interiorestimate.pano.Album
import com.malletcrafts.interiorestimate.pano.AsIsPath
import com.malletcrafts.interiorestimate.pano.FaceNote
import com.malletcrafts.interiorestimate.pano.FacePrep
import com.malletcrafts.interiorestimate.pano.Handover
import com.malletcrafts.interiorestimate.pano.Panorama
import com.malletcrafts.interiorestimate.pano.PlanSave
import com.malletcrafts.interiorestimate.pano.RoomPack
import com.malletcrafts.interiorestimate.pano.SurveyExport
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.SurveyPrepFile
import com.malletcrafts.interiorestimate.pano.TreeNav
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.security.SecureRandom
import java.time.LocalDate

/**
 * A pack file somebody tapped in another app (WhatsApp, mail, the files app). The activity offers the intent here and
 * the main screen takes the file once, when no survey screen is open. Only a content address is taken; the file is read
 * by [RoomPackIo.takeIn], which refuses anything that is not a safe pack (DESIGN-imagemeter section 40).
 */
internal object PackInbox {
    /** The file waiting to be imported, or null. */
    val waiting = mutableStateOf<Uri?>(null)

    /**
     * Takes the file of a VIEW or SEND intent. An activity brought back from the recent apps list carries the intent it
     * was first started with, and a tapped file must not be imported a second time for that: those are left alone.
     */
    fun offer(intent: Intent?) {
        if (intent == null) return
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) waiting.value = uri
    }
}

/**
 * The phone's side of the room, project and client packs. The rules (what a pack holds, what is locked, how a returned
 * pack merges, what is refused) are [RoomPack]'s in :pano, where they are tested; this reads and writes the phone's own
 * stores and pictures. This file makes no network call and needs no sign-in. A photo it takes in is an ordinary photo of
 * this phone, which a signed-in phone's own sync may send like any other.
 */
internal object RoomPackIo {
    /** An export made: the file's bytes, the capture whose folder keeps the private copy, and the file's name without its extension. */
    class Made(val bytes: ByteArray, val deviceId: String, val name: String)

    /** What the banner says when a pack could not be read at all (a file that cannot be opened, a folder that cannot be made). */
    val unsafe: Msg = { tx -> tx.app_msg_pack_unsafe }

    /** What the "Import pack" picker lists: every file, since a pack handed over by WhatsApp or mail often arrives with no type
     *  of its own and the importer refuses whatever is not a pack. The slash is written as a unicode escape so that no source
     *  text here or in MainActivity reads as the opening of a block comment to the tests that strip block comments. */
    val pickTypes: Array<String> = arrayOf("*\u002F*")

    // ---- export -----------------------------------------------------------------------------------------------------

    /**
     * Builds the pack of one room. [rows] are the room's captures, newest first (the order of the capture list). A room
     * that came from a pack is exported as the pack it came from, with what was filled in; any other room is made fresh
     * from its newest 360 and its single photos. Null when there is nothing to pack or a picture cannot be made.
     */
    fun exportPack(context: Context, room: String, customer: String, title: String, rows: List<CaptureStore.Capture>): Made? {
        val prepStore = SurveyPrepStore(context)
        val have = rows.filter { File(it.panoPath).isFile }
        val capts = have.mapNotNull { captOf(prepStore, it) }
        val built = RoomPack.build(room, customer, title, capts, newPackId()) ?: return null
        val byId = have.associateBy { it.deviceId }
        val captById = capts.associateBy { it.id }
        val panos = HashMap<String, Panorama.Image>()
        val pictures = LinkedHashMap<String, ByteArray>()
        for ((entry, pick) in built.picks) {
            val row = byId[pick.captureId] ?: return null
            val capt = captById[pick.captureId] ?: return null
            pictures[entry] = pictureOf(row, capt, pick, panos) ?: return null
        }
        val bytes = RoomPack.write(built.pack, pictures) { m -> SurveyPrepStore.toJson(m).toString() }
        val first = built.picks.values.firstOrNull() ?: return null
        val file = listOf(SurveyExport.safePart(room).ifEmpty { "room" }, SurveyExport.safePart(title))
            .filter { it.isNotEmpty() }
            .joinToString("_") + "_pack"
        return Made(bytes, first.captureId, file)
    }

    /** The two scopes [exportMany] takes, named here so that the screen does not repeat the manifest's words. */
    const val PROJECT = RoomPack.SCOPE_PROJECT
    const val CLIENT = RoomPack.SCOPE_CLIENT

    /** What the banner says while a project's or a client's pack is being built (the room pack's own banner is MainActivity's). */
    val building: Msg = { tx -> tx.app_msg_pack_building }

    /** What the banner says when a project or a client has nothing that can be packed: no 360, no marked photo, or no picture file left. */
    val nothingToPack: Msg = { tx -> tx.app_msg_pack_empty }

    /** What the banner says when the rooms do not fit one pack (more than [RoomPack.MULTI_ROOMS] rooms, [RoomPack.MULTI_PICTURES] pictures or [RoomPack.MULTI_TOTAL] bytes). */
    val tooBig: Msg = { tx -> tx.app_msg_pack_too_big }

    /** One room of a project or client pack: its name, the client and project it belongs to, and its captures, newest first. */
    class Room(val room: String, val customer: String, val title: String, val rows: List<CaptureStore.Capture>)

    /** A project or client export: the file kept for Share, or the banner that says why there is none. */
    class Many(val saved: PlanExport.Saved?, val said: Msg?)

    /** A picture that could not be made while the file was being written: the half-written part is deleted and the export is given up. */
    private class Unreadable : Exception()

    /**
     * The pack of a whole project ([RoomPack.SCOPE_PROJECT]) or client ([RoomPack.SCOPE_CLIENT]): one room pack for each
     * room (or for each pack a room's pictures came from) inside ONE file, each with its own id and names, so that
     * importing it can treat every room as it treats a room pack. [name] is the project's title or the client's name, for
     * the file's name. The file is written straight into the private copy one picture at a time, so that a pack of
     * hundreds of pictures is never held whole in memory. A banner [Many.said] says why there is no file; any other
     * failure (a folder or a disk that will not take it) is thrown for the caller to say.
     */
    fun exportMany(context: Context, scope: String, name: String, rooms: List<Room>): Many {
        val prepStore = SurveyPrepStore(context)
        val rowOf = HashMap<String, CaptureStore.Capture>()
        val captured = HashMap<String, RoomPack.Capt>()
        val builts = ArrayList<RoomPack.Built>()
        for (r in rooms) {
            val here = r.rows.filter { c -> File(c.panoPath).isFile }
            val capts = here.mapNotNull { c -> captOf(prepStore, c) }
            for (c in here) rowOf[c.deviceId] = c
            for (c in capts) captured[c.id] = c
            builts.addAll(RoomPack.buildAll(r.room, r.customer, r.title, capts, newPackId()))
        }
        if (builts.isEmpty()) return Many(null, nothingToPack)
        if (!RoomPack.fits(builts)) return Many(null, tooBig)
        val built = RoomPack.assemble(scope, builts) ?: return Many(null, nothingToPack)
        val keeper = built.picks.values.firstOrNull()?.captureId ?: return Many(null, nothingToPack)
        val panos = HashMap<String, Panorama.Image>()
        val file = listOf(SurveyExport.safePart(name).ifEmpty { scope }, scope + "_pack").joinToString("_")
        return try {
            val saved = PlanExport.keepStream(context, keeper, file, PlanExport.PACK) { out ->
                RoomPack.writeTo(out, built.pack, { m -> SurveyPrepStore.toJson(m).toString() }) { entry ->
                    val pick = built.picks.getValue(entry)
                    val row = rowOf[pick.captureId] ?: throw Unreadable()
                    val capt = captured[pick.captureId] ?: throw Unreadable()
                    pictureOf(row, capt, pick, panos) ?: throw Unreadable()
                }
            }
            Many(saved, null)
        } catch (e: RoomPack.TooBig) {
            Many(null, tooBig)
        } catch (e: Unreadable) {
            Many(null, nothingToPack)
        }
    }

    /** The banner for a pack that could not be built or kept: the survey screen's own words for the reason. */
    fun failed(e: Throwable): Msg = { tx -> tx.app_msg_could_not_save_x(why = whyOf(tx, e)) }

    /** Opens the chooser for a kept file. Null when it opened; the banner when it could not. */
    fun share(context: Context, saved: PlanExport.Saved, tx: Tx): Msg? {
        val e = runCatching { PlanExport.share(context, saved, tx.export_share_x(saved.file.name)) }.exceptionOrNull() ?: return null
        return { t -> t.sp_msg_could_not_share_x_x(file = saved.shown, why = whyOf(t, e)) }
    }

    /** A new pack's id: three of the six-character ids the marks use, so it is long enough never to meet another. */
    private fun newPackId(): String = FacePrep.newId() + FacePrep.newId() + FacePrep.newId()

    /** Why a pack could not be kept or shared, in the survey screen's own words for a refused save and a failed write. */
    fun whyOf(tx: Tx, e: Throwable): String =
        if (e is PlanSave.Refused) PlanSave.text(tx, e.kind, e.file) else FaceNote.line(tx, e).ifEmpty { e.javaClass.simpleName }

    /**
     * The picture of one entry. A capture that came from a pack keeps the pack's own picture ([RoomPack.Pick.reuse]);
     * any other is the surface made flat the way the room export makes it, WITHOUT its marks, so the client sees the
     * wall and not what the office drew on it. [panos] holds the one decoded picture last used, so a 360 that gives
     * four walls is decoded once and a room of many photos never holds more than one.
     */
    private fun pictureOf(row: CaptureStore.Capture, capt: RoomPack.Capt, pick: RoomPack.Pick, panos: MutableMap<String, Panorama.Image>): ByteArray? {
        if (pick.reuse) return runCatching { File(row.panoPath).readBytes() }.getOrNull()
        val f = SurveyPrep.frameOf(pick.surface, capt.prep, capt.l, capt.w, capt.h) ?: return null
        val side = RoomExportWriter.FILE_SIDE
        val wide = if (f.b > f.a) maxOf(1, Math.round(side * f.a / f.b).toInt()) else side
        val sq = SurveyPrep.Square.elevation(f.a, f.b, wide, FaceWriter.ELEV_MARGIN)
        if (!panos.containsKey(capt.id)) panos.clear()
        val pano = runCatching { panos.getOrPut(capt.id) { FaceWriter.fullPano(File(row.panoPath), pick.photo) } }.getOrNull() ?: return null
        return runCatching { FaceWriter.jpegOf(SurveyPrep.render(pano, pick.surface, f, sq), RoomExportWriter.JPEG_QUALITY) }.getOrNull()
    }

    /**
     * What the pack needs to know of one capture: its saved prep (a single photo never marked gets the default lines),
     * its room size in mm (a single photo has none), and the pack it came from, if any. Null when a 360 has no prep.
     */
    private fun captOf(prepStore: SurveyPrepStore, row: CaptureStore.Capture): RoomPack.Capt? {
        val photo = row.kind == AsIsPath.KIND_PHOTO
        val prep = prepStore.load(row.deviceId) ?: (if (photo) freshOf(row) else null) ?: return null
        val size = if (photo) null else SurveyPrep.reopenSize(prepStore.loadSize(row.deviceId), row.roomLengthIn, row.roomWidthIn, row.roomHeightIn)
        return RoomPack.Capt(
            row.deviceId, photo, prep,
            size?.get(0) ?: Double.NaN, size?.get(1) ?: Double.NaN, size?.get(2) ?: Double.NaN,
            originOf(prepStore, row.deviceId),
        )
    }

    /** The prep of a single photo that was never opened: the default lines, from the picture's own size. */
    private fun freshOf(row: CaptureStore.Capture): SurveyPrep.Prep? {
        val size = boundsOf(File(row.panoPath)) ?: return null
        return SurveyPrep.freshPhoto(size.first, size.second)
    }

    /** A picture's width and height from its header alone, or null when it cannot be read as a picture. */
    private fun boundsOf(file: File): Pair<Int, Int>? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(file.path, o) }
        return if (o.outWidth > 0 && o.outHeight > 0) Pair(o.outWidth, o.outHeight) else null
    }

    /** The pack a capture came from, read from its sidecar; null for a capture that was made on this phone. */
    private fun originOf(prepStore: SurveyPrepStore, id: String): RoomPack.Origin? {
        val text = prepStore.packOrigin(id) ?: return null
        return runCatching { RoomPack.origin(SurveyPrepStore.toMap(JSONObject(text))) }.getOrNull()
    }

    // ---- import -----------------------------------------------------------------------------------------------------

    /**
     * Reads the file at [uri] and brings it in: a pack of photos becomes a room of single photos with its locked blank
     * marks; a pack sent back is merged into the room it was made from. Runs on a background thread. The file is
     * unpacked into a folder of its own that is removed when this returns, whatever happened. The result is the line
     * for the banner; a pack that is not safe, or newer than this app reads, changes nothing. One import at a time, so
     * two files tapped together never merge into the same room at once.
     */
    @Synchronized
    fun takeIn(context: Context, store: CaptureStore, cat: Catalogue, uri: Uri, tx: Tx): Msg {
        val dir = runCatching { Files.createTempDirectory(context.cacheDir.toPath(), "pack-").toFile() }.getOrNull() ?: return unsafe
        return try {
            val opened = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    RoomPack.open(input, dir) { json -> runCatching { SurveyPrepStore.toMap(JSONObject(json)) }.getOrNull() }
                }
            }.getOrNull() ?: return unsafe
            when (opened) {
                is RoomPack.Opened.Refused -> opened.why
                is RoomPack.Opened.Ok -> bring(context, store, cat, opened.pack, opened.files, tx)
            }
        } finally {
            runCatching { dir.deleteRecursively() }
        }
    }

    /**
     * Carries out what [RoomPack.plan] decided, picture by picture, and says what came of it. A project or client pack
     * (the rooms inside it) is [bringMany]'s.
     */
    private fun bring(context: Context, store: CaptureStore, cat: Catalogue, pack: RoomPack.Pack, files: Map<String, File>, tx: Tx): Msg {
        if (pack.rooms.isNotEmpty()) return bringMany(context, store, cat, pack, files)
        val prepStore = SurveyPrepStore(context)
        val all = store.all()
        val held = all.map { RoomPack.Held(it.deviceId, originOf(prepStore, it.deviceId)) }
        val acts = RoomPack.plan(pack, held)
        val byId = all.associateBy { it.deviceId }
        val taken = all.filter { it.isIn(pack.customer, pack.title) }.map { it.room }
        val room = RoomPack.copyName(pack.room, taken) { r -> tx.app_pack_room_x_copy(room = r) }
        val base = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        val panoDir = File(context.filesDir, "panos").also { it.mkdirs() }
        if (acts.any { it is RoomPack.Act.New } && !joins(cat, store, pack.customer, pack.title)) runCatching { cat.addLocal(pack.customer, Catalogue.DEFAULT_SITE, pack.title) }
        val tally = carryOut(context, store, prepStore, pack, files, acts, byId, room, today, base, panoDir)
        return RoomPack.said(room, tally.imported, tally.merged, tally.skipped)
    }

    /** The projects of the tree as [TreeNav.existing] is asked: those of [masters], and the phone's own rows. */
    private fun treeOf(cat: Catalogue, masters: JSONObject?): List<TreeNav.P> = cat.projects(masters).map { p -> TreeNav.P(p.key, p.client, p.site, p.title) }

    /**
     * WHETHER A ROOM PACK'S ROOM JOINS A PROJECT THAT IS HERE, so that none is made for it: in a public copy, where the tree as
     * the screens list it has one of that [client] and [title], at whatever site it stands (TreeNav.existing;
     * DESIGN-public-signin section 27). A second one at "Main site" would list every room of the first as well -- a capture is
     * a project's by its client and its title -- and the site of whichever sorts first would go into their records
     * (Catalogue.siteFor). A staff build files a room pack as it always did.
     */
    private fun joins(cat: Catalogue, store: CaptureStore, client: String, title: String): Boolean =
        BuildConfig.PUBLIC_SIGNIN && TreeNav.existing(client, title, treeOf(cat, store.masters())) != null

    /** What [carryOut] did: pictures made new, pictures left as they were (already here, or not kept), and what merged into pictures already here. */
    private class Tally(val imported: Int, val skipped: Int, val merged: RoomPack.Merged)

    /**
     * Carries out [acts] -- what [RoomPack.plan] or [RoomPack.planIn] decided for the pictures of [pack] -- one picture at
     * a time. A new picture is filed in [room] of the pack's project, its time counted up from [base] so that the room
     * lists the pack in its own order; a returned picture is merged into the capture it was made from ([byId] holds the
     * phone's captures); one that is already here, or cannot be kept, is only counted. Nothing already here is replaced.
     */
    private fun carryOut(
        context: Context, store: CaptureStore, prepStore: SurveyPrepStore, pack: RoomPack.Pack, files: Map<String, File>,
        acts: List<RoomPack.Act>, byId: Map<String, CaptureStore.Capture>, room: String, today: String, base: Long, panoDir: File,
    ): Tally {
        var imported = 0
        var skipped = 0
        var merged = RoomPack.Merged()
        for ((index, act) in acts.withIndex()) {
            when (act) {
                is RoomPack.Act.New -> {
                    val kept = bringNew(store, prepStore, pack, act.photo, files[act.photo.entry], room, today, base + index, panoDir)
                    if (kept) {
                        imported++
                    } else {
                        skipped++
                    }
                }
                is RoomPack.Act.Merge -> {
                    val m = mergeInto(context, prepStore, byId[act.heldId], act.photo, pack.id)
                    if (m == null) {
                        skipped++
                    } else {
                        merged += m
                    }
                }
                is RoomPack.Act.Skip -> {
                    skipped++
                }
            }
        }
        return Tally(imported, skipped, merged)
    }

    /** A project or a room as the phone tells them apart: its two names, trimmed and in lower case (the app's own rule for a project's title and a room). */
    private fun nameKey(first: String, second: String): String = first.trim().lowercase() + "|" + second.trim().lowercase()

    /** A room as the phone tells it apart from its project's others: by the project's title and its own name, in a public copy by the client too, as the screens list it (TreeKeep.lists). */
    private fun roomKey(client: String, title: String, room: String): String =
        (if (BuildConfig.PUBLIC_SIGNIN) nameKey(client, "") else "") + nameKey(title, room)

    /**
     * A project or client pack: each room pack inside it is taken in as a room pack is, except that nothing is asked and
     * nothing is made twice. A project this phone has -- a catalogue row or a capture of that client and title; IN A PUBLIC
     * COPY ONE THAT THE TREE LISTS, as the screens list it, and none for a capture that no project lists (its project was
     * deleted here: taken for one that is here, the new photos were filed where nothing showed them) -- is
     * filled in, not made again; a room of the same name (any letter case) takes the pack's new pictures, with no
     * "(pack)" copy; a pack sent back merges into the captures it was made from (a figure fills only where none is read, a
     * differing figure or note is KEPT and counted, never replaced), and a picture already here is left. A project this
     * phone has not got is made under the pack's client name, with its rooms. One banner says what came of it. Runs
     * under [takeIn]'s lock and folder.
     */
    private fun bringMany(context: Context, store: CaptureStore, cat: Catalogue, pack: RoomPack.Pack, files: Map<String, File>): Msg {
        val prepStore = SurveyPrepStore(context)
        val tree = treeOf(cat, if (BuildConfig.PUBLIC_SIGNIN) store.masters() else null)
        val heldOf = HashMap<String, RoomPack.Held>()
        val projectsHere = HashSet<String>()
        val roomNames = HashMap<String, String>()
        for (c in store.all()) {
            if (!BuildConfig.PUBLIC_SIGNIN) projectsHere.add(nameKey(c.customerName, c.projectTitle))
            roomNames.putIfAbsent(roomKey(c.customerName, c.projectTitle, c.room), c.room)
        }
        val base = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        val panoDir = File(context.filesDir, "panos").also { it.mkdirs() }
        var newProjects = 0
        var newRooms = 0
        var photos = 0
        var left = 0
        var merges = RoomPack.Merged()
        var made = 0L
        for (rp in pack.rooms) {
            val all = store.all()
            val held = all.map { c -> heldOf.getOrPut(c.deviceId) { RoomPack.Held(c.deviceId, originOf(prepStore, c.deviceId)) } }
            val acts = RoomPack.planIn(rp, held)
            val projectKey = nameKey(rp.customer, rp.title)
            val projectIsHere = projectKey in projectsHere || TreeNav.existing(rp.customer, rp.title, tree) != null
            val roomKey = roomKey(rp.customer, rp.title, rp.room)
            val room = roomNames[roomKey] ?: rp.room
            val done = carryOut(context, store, prepStore, rp, files, acts, all.associateBy { c -> c.deviceId }, room, today, base + made, panoDir)
            made += acts.size
            photos += done.imported
            left += done.skipped
            merges += done.merged
            if (done.imported > 0) {
                if (!projectIsHere) {
                    runCatching { cat.addLocal(rp.customer, Catalogue.DEFAULT_SITE, rp.title) }
                    newProjects += 1
                }
                projectsHere.add(projectKey)
                if (roomKey !in roomNames) {
                    roomNames[roomKey] = rp.room
                    newRooms += 1
                }
            }
        }
        return RoomPack.saidMany(newProjects, newRooms, photos, merges, left)
    }

    /**
     * One picture of a pack as a new single photo: the picture is copied into the phone's own folder (no gallery copy),
     * its prep is the pack's marks, locked, and a sidecar remembers where it came from. All or nothing: a picture that
     * could not be kept whole leaves nothing behind. Oldest first, so the room lists the pack in its own order.
     */
    private fun bringNew(
        store: CaptureStore, prepStore: SurveyPrepStore, pack: RoomPack.Pack, photo: RoomPack.PPhoto, file: File?,
        room: String, today: String, createdAt: Long, panoDir: File,
    ): Boolean {
        if (file == null) return false
        val size = boundsOf(file) ?: return false
        val prep = RoomPack.toPrep(photo, size.first, size.second) ?: return false
        val id = Handover.mintDeviceId(ByteArray(6).also { SecureRandom().nextBytes(it) })
        val dest = File(panoDir, id + ".jpg")
        val ok = runCatching {
            file.copyTo(dest, overwrite = false)
            check(prepStore.save(id, prep, Double.NaN, Double.NaN, Double.NaN))
            prepStore.setPackOrigin(id, SurveyPrepStore.toJson(RoomPack.originMap(RoomPack.originOf(pack, photo))).toString())
            store.insert(
                CaptureStore.Capture(
                    deviceId = id, project = "", projectTitle = pack.title, customerName = pack.customer, room = room, stage = "",
                    captureDate = today, panoPath = dest.path, createdAt = createdAt, state = "LOCAL", serverName = null, error = null,
                    kind = AsIsPath.KIND_PHOTO, fov = 0.0, work = Album.QUOTE_WORK,
                ),
            )
        }.isSuccess
        if (!ok) {
            runCatching { dest.delete() }
            prepStore.delete(id)
        }
        return ok
    }

    /**
     * One picture of a returned pack merged into the capture it was made from. Null when that capture is gone, its prep
     * cannot be read, or the save is refused; a merge that changes nothing is not saved. When the room was already queued
     * for the office the upload is queued again, as the survey screen does after a save.
     */
    private fun mergeInto(context: Context, prepStore: SurveyPrepStore, row: CaptureStore.Capture?, photo: RoomPack.PPhoto, packId: String): RoomPack.Merged? {
        if (row == null) return null
        val isPhoto = row.kind == AsIsPath.KIND_PHOTO
        val decoded: SurveyPrepFile.Decoded? = when (val o = prepStore.open(row.deviceId)) {
            is SurveyPrepFile.Opened.Restored -> o.decoded
            is SurveyPrepFile.Opened.Salvaged -> o.decoded
            is SurveyPrepFile.Opened.Missing -> null
            is SurveyPrepFile.Opened.Unreadable -> return null
        }
        val prep = decoded?.prep ?: (if (isPhoto) freshOf(row) else null) ?: return null
        val size = if (isPhoto) null else SurveyPrep.reopenSize(decoded?.size, row.roomLengthIn, row.roomWidthIn, row.roomHeightIn)
        val l = size?.get(0) ?: Double.NaN
        val w = size?.get(1) ?: Double.NaN
        val h = size?.get(2) ?: Double.NaN
        val m = RoomPack.merge(prep, l, w, h, photo, packId)
        if (m.filled + m.added == 0) return m
        if (!prepStore.save(row.deviceId, prep, l, w, h)) return null
        if (AsIsUpload.status(context, row.deviceId) != null) runCatching { AsIsUpload.enqueue(context, row.deviceId) }
        return m
    }
}

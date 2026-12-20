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
 * The phone's side of the room pack. The rules (what a pack holds, what is locked, how a returned pack merges, what is
 * refused) are [RoomPack]'s in :pano, where they are tested; this reads and writes the phone's own stores and pictures.
 * No sign-in is needed and nothing is sent anywhere by this file.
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

    /** Carries out what [RoomPack.plan] decided, picture by picture, and says what came of it. */
    private fun bring(context: Context, store: CaptureStore, cat: Catalogue, pack: RoomPack.Pack, files: Map<String, File>, tx: Tx): Msg {
        val prepStore = SurveyPrepStore(context)
        val all = store.all()
        val held = all.map { RoomPack.Held(it.deviceId, originOf(prepStore, it.deviceId)) }
        val acts = RoomPack.plan(pack, held)
        val byId = all.associateBy { it.deviceId }
        val taken = all.filter { it.projectTitle.equals(pack.title, true) }.map { it.room }
        val room = RoomPack.copyName(pack.room, taken) { r -> tx.app_pack_room_x_copy(room = r) }
        val base = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        val panoDir = File(context.filesDir, "panos").also { it.mkdirs() }
        if (acts.any { it is RoomPack.Act.New }) runCatching { cat.addLocal(pack.customer, Catalogue.DEFAULT_SITE, pack.title) }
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
        return RoomPack.said(room, imported, merged, skipped)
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

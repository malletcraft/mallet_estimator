package com.malletcrafts.interiorestimate

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.malletcrafts.interiorestimate.pano.PlanSave
import com.malletcrafts.interiorestimate.pano.RoomPack
import com.malletcrafts.interiorestimate.pano.SurveyExport
import com.malletcrafts.interiorestimate.pano.SurveyPlan
import com.malletcrafts.interiorestimate.pano.SvgWriter
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * THE PLAN TAB'S EXPORT (v52 slice 14a, item 10): one drawing on its A4 sheet, saved to Downloads as SVG or PDF, and
 * shared. Amit, 14 Oct 2026: "like plan i need elevation fo all walls and ceiling plan as well." -- item 10: "Export puts
 * the chosen drawing on its own A4 sheet at 1:50, and the title block names it".
 *
 * Everything on the sheet -- the scale, where the drawing sits, the title block, the footnotes, the file name -- is
 * SurveyExport's in :pano, where it is tested; the SVG is SvgWriter's. This file only turns a sheet into bytes and puts
 * them where the phone keeps files:
 *  - the PDF is painted by android.graphics.pdf.PdfDocument from the SAME sheet, the drawing through paintItems -- the
 *    one painter the screen uses -- at the sheet's scale, in points (A4 landscape, 842 × 595 pt);
 *  - each file goes to Downloads through MediaStore (the Downloads collection; minSdk is 29, so it is always there and
 *    no storage permission is asked for). NOTHING IN DOWNLOADS IS EVER DELETED OR REPLACED (slice 14a review): two
 *    drawings can share a name -- "Master Bedroom" and "Master Bathroom" are both MB -- so a second save of a name is
 *    named beside the first by MediaStore ("… (1).pdf"), and the snackbar says the name it got. All that is ever
 *    removed there is what a save that FAILED wrote itself: its own half-written entry, and -- when a set of pictures
 *    fails partway -- the entries that same press had already written ([unsave]; the review of the room export, 15 Dec
 *    2026, finding 4), so a press that says "Not saved" leaves none of its files in Downloads;
 *  - a private copy under filesDir/drawings/<capture>/ is what Share hands out, through the app's FileProvider with a
 *    read grant (file_paths.xml "drawings") -- the same provider the update installer and the camera already use. It is
 *    written to a ".part" file and renamed only once whole, so a failed write never leaves a half file to be shared.
 * Nothing here runs on its own: the screen calls it when a button is pressed, never on save or sync.
 */
internal object PlanExport {

    private val AUTHORITY get() = AppIdentity.FILE_AUTHORITY
    /** PostScript points per mm: PdfDocument's page is measured in points. */
    private const val PT = 72.0 / 25.4
    /** A4 landscape, points. */
    private const val PAGE_W = 842
    private const val PAGE_H = 595

    const val SVG = "svg"
    const val PDF = "pdf"
    /** One page of a room's export saved as a picture (the room export, 14 Dec 2026). */
    const val JPG = "jpg"
    /** A room's photo pack, to be filled in on another phone (the pack, 20 Dec 2026; DESIGN-imagemeter section 40). */
    const val PACK = RoomPack.EXT

    fun mimeOf(ext: String): String = when (ext) {
        SVG -> "image/svg+xml"
        JPG -> "image/jpeg"
        PACK -> RoomPack.MIME
        else -> "application/pdf"
    }

    /** A file saved: the private copy Share hands out, the name Downloads gave it (MediaStore may add " (1)"), and
     *  [entry], the Downloads entry that save made -- null when only the private copy was written ([keepOnly]). */
    class Saved(val file: File, val shown: String, val mime: String, val entry: Uri? = null)

    /** The sheet as an SVG file, UTF-8. */
    fun svgBytes(s: SurveyExport.Sheet): ByteArray = SvgWriter.write(s).toByteArray(Charsets.UTF_8)

    /** The sheet as a one-page PDF: the border, the drawing at its sheet scale, the title block and the footnotes. */
    fun pdfBytes(s: SurveyExport.Sheet): ByteArray {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            paintSheet(page.canvas, s, PT, 0.0, 0.0)
            doc.finishPage(page)
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    /**
     * The whole sheet onto a canvas at `canvas = (ox, oy) + sheet mm × k`: the white A4, its border, the drawing at its
     * sheet scale (through paintItems, the screen's own painter), the title block and the footnotes. The PDF page (k =
     * points per mm) and the export overlay's preview of the sheet (k = px per mm) both paint through this ONE function,
     * so what the phone shows before a save is the file it saves.
     */
    fun paintSheet(c: android.graphics.Canvas, s: SurveyExport.Sheet, k: Double, ox: Double, oy: Double) {
        if (!(k > 0) || k.isInfinite()) return
        fun x(v: Double) = (ox + v * k).toFloat()
        fun y(v: Double) = (oy + v * k).toFloat()
        fun len(v: Double) = (v * k).toFloat()
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = argb(SurveyPlan.INK) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = android.graphics.Color.WHITE }
        c.drawRect(x(0.0), y(0.0), x(SurveyExport.SHEET_W), y(SurveyExport.SHEET_H), fill)
        val fr = SurveyExport.FRAME
        stroke.strokeWidth = len(0.5)
        c.drawRect(x(fr[0]), y(fr[1]), x(fr[0] + fr[2]), y(fr[1] + fr[3]), stroke)
        // the drawing: its mm at (tx, ty) + mm / scale on the sheet
        paintItems(c, s.drawing.items, s.k * k, ox + s.dx * k, oy + s.dy * k)
        // the title block over it, white, as the SVG has it
        val tb = SurveyExport.TITLE_BOX
        c.drawRect(x(tb[0]), y(tb[1]), x(tb[0] + tb[2]), y(tb[1] + tb[3]), fill)
        stroke.strokeWidth = len(0.4)
        c.drawRect(x(tb[0]), y(tb[1]), x(tb[0] + tb[2]), y(tb[1] + tb[3]), stroke)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT }
        for (l in s.labels) {
            text.color = argb(l.colour); text.textSize = len(l.size)
            text.typeface = if (l.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            c.drawText(l.text, x(l.x), y(l.y), text)   // on its baseline, as the SVG's labels are
        }
    }

    private fun argb(rgb: Int): Int = (0xFF shl 24) or (rgb and 0xFFFFFF)

    /**
     * [bytes] saved as "<name>.<ext>": a private copy for Share (in capture [deviceId]'s own folder), and the file in
     * Downloads. Throws when either will not take it; the caller says so.
     */
    fun save(context: Context, deviceId: String, name: String, ext: String, bytes: ByteArray): Saved {
        val display = "$name.$ext"; val mime = mimeOf(ext)
        val file = keep(context, deviceId, display, bytes)
        val (entry, shown) = toDownloads(context, display, mime, bytes)
        return Saved(file, shown, mime, entry)
    }

    /** [bytes] as the private copy only, for Share: nothing goes to Downloads, so sharing never piles up "(1)" files. */
    fun keepOnly(context: Context, deviceId: String, name: String, ext: String, bytes: ByteArray): Saved {
        val display = "$name.$ext"
        return Saved(keep(context, deviceId, display, bytes), display, mimeOf(ext))
    }

    /**
     * A file too big to hold as one byte array (a project's or a client's pack, which carries every room's pictures) as
     * the private copy only, for Share: [write] is given the stream of the part file and writes straight into it, so the
     * pack is never whole in memory. The same part-then-rename rule as [keepOnly]: a write that fails leaves the earlier
     * copy (or none) and never a truncated one.
     */
    fun keepStream(context: Context, deviceId: String, name: String, ext: String, write: (java.io.OutputStream) -> Unit): Saved {
        val display = "$name.$ext"
        val file = keepWith(context, deviceId, display) { part -> part.outputStream().buffered().use(write) }
        return Saved(file, display, mimeOf(ext))
    }

    private fun keep(context: Context, deviceId: String, display: String, bytes: ByteArray): File =
        keepWith(context, deviceId, display) { part -> part.writeBytes(bytes) }

    /** The private copy: written whole to "<display>.part", then renamed over "<display>" -- a write that fails leaves
     *  the earlier copy (or none) and never a truncated one. [write] fills the part file. */
    private fun keepWith(context: Context, deviceId: String, display: String, write: (File) -> Unit): File {
        val dir = File(File(context.filesDir, "drawings"), SurveyExport.keepDir(deviceId))
        // a refusal travels as DATA (PlanSave.Refused, port 61c slice M3c): this file builds what other parties
        // read, so it holds no words -- the screen renders the kind with the live tx, the exception's own message
        // stays the pinned English render
        if (!dir.isDirectory && !dir.mkdirs()) throw PlanSave.Refused(PlanSave.Kind.FOLDER, display)
        val file = File(dir, display); val part = File(dir, "$display.part")
        try {
            write(part)
            if (!part.renameTo(file)) throw PlanSave.Refused(PlanSave.Kind.KEEP, display)
        } catch (e: Exception) {
            part.delete()
            throw e
        }
        return file
    }

    /** Into Downloads through MediaStore, never replacing anything there: a name already taken is named beside it by
     *  MediaStore ("… (1).pdf"). The entry it made and the name that was given. A write that fails removes only its own
     *  half-written entry. */
    private fun toDownloads(context: Context, display: String, mime: String, bytes: ByteArray): Pair<Uri, String> {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val rel = Environment.DIRECTORY_DOWNLOADS
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, display)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw PlanSave.Refused(PlanSave.Kind.INSERT, display)
        try {
            resolver.openOutputStream(uri).use { out ->
                if (out == null) throw PlanSave.Refused(PlanSave.Kind.WRITE, display)
                out.write(bytes)
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        return uri to (runCatching {
            resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: display)
    }

    /** The Downloads entries of [saved] removed again -- for a set of files that failed partway (a room's pages as
     *  pictures: the review of the room export, 15 Dec 2026, finding 4). Only what THAT press wrote goes, each by its
     *  own entry, as [toDownloads] removes a half-written one: nothing else in Downloads is touched. The private copies
     *  stay, as after any save; a removal that is refused is passed over, and the caller's failure is said as it is. */
    fun unsave(context: Context, saved: List<Saved>) {
        for (s in saved) s.entry?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
    }

    /** The share sheet for a saved file: ACTION_SEND with its FileProvider content URI and a read grant.
     *  [title] is the chooser's heading -- Android's own transient UI, not file content, so the caller renders it
     *  with the live tx (export.share_x); the PAYLOAD (EXTRA_STREAM bytes, SUBJECT = the file's name) is untouched. */
    fun share(context: Context, saved: Saved, title: String) {
        val uri = FileProvider.getUriForFile(context, AUTHORITY, saved.file)
        val send = Intent(Intent.ACTION_SEND).setType(saved.mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, saved.file.name)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // the grant rides the ClipData through the chooser to whichever app is picked
        send.clipData = ClipData.newRawUri(saved.file.name, uri)
        context.startActivity(Intent.createChooser(send, title)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** The share sheet for SEVERAL saved files of one kind -- a room's pages as pictures (the room export, 14 Dec
     *  2026): ACTION_SEND_MULTIPLE with every file's FileProvider content URI and a read grant on each. A single file
     *  goes through [share]; none starts nothing. [title] is the chooser's heading, as it is there. */
    fun shareMany(context: Context, saved: List<Saved>, title: String) {
        if (saved.isEmpty()) return
        if (saved.size == 1) { share(context, saved[0], title); return }
        val uris = ArrayList<Uri>()
        for (s in saved) uris.add(FileProvider.getUriForFile(context, AUTHORITY, s.file))
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).setType(saved[0].mime)
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // one ClipData item per file: the grant rides each of them through the chooser to whichever app is picked
        val clip = ClipData.newRawUri(saved[0].file.name, uris[0])
        for (i in 1 until uris.size) clip.addItem(ClipData.Item(uris[i]))
        send.clipData = clip
        context.startActivity(Intent.createChooser(send, title)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}

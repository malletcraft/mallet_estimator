package com.malletcrafts.interiorestimate

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.malletcrafts.interiorestimate.pano.Panorama
import com.malletcrafts.interiorestimate.pano.RoomExport
import com.malletcrafts.interiorestimate.pano.SurveyMeas
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * THE ROOM EXPORT'S FILES (Amit, 1 Dec 2026: "Export is very important"; his answers of 14 Dec 2026 on the static
 * pictures): a room's Mark, Client wish list, Vendor review or Estimate file turned into a PDF or into one picture a
 * page. EVERYTHING ON A PAGE -- which document reaches which reader, every word, where each stands, the file's
 * name -- is RoomExport's in :pano, where it is tested. This file only measures those words with the phone's own
 * font, squares each surface's photo, has the app's ONE painter put the marks on it, and paints the pages:
 *  - the words are RoomExport's own English: like the saved pictures and the six drawings, a file reads the same on
 *    every phone, whatever language the phone is in, so this file holds no word of its own;
 *  - the marks on a photo are painted by SurveyPrepDraw's painter -- the one the screen and the saved pictures
 *    use -- for the document's own reader (RoomExport.audience) and from the prep RoomExport.photoPrep makes for
 *    that reader. Nothing here picks what a client or a vendor is shown;
 *  - a page is painted by ONE function, in points, for the PDF, for a picture and for the preview on the phone, so
 *    what is seen before Save is the file that is saved.
 * Nothing here runs on its own, and nothing here writes a file: the screen calls it when a button is pressed, and
 * the bytes go out through PlanExport.
 */
internal object RoomExportWriter {

    /** The longer side of a surface's squared photo in a FILE, px. A PDF keeps a photo whole, so this is what bounds
     *  its size: about 138 px to the inch across the photo's place on the page. */
    const val FILE_SIDE = 1000
    /** The same for the preview on the phone, which is drawn from the lighter 360 the screen already holds. Once the
     *  preview's page is zoomed its photos are made at [FILE_SIDE], still from that lighter 360 (DESIGN-imagemeter §33). */
    const val PREVIEW_SIDE = 640
    /** A page as a picture: A4 at 150 px to the inch across. */
    const val PICTURE_W = 1240
    const val JPEG_QUALITY = 88

    /** The saved pictures' own scale: the painter's sizes are per 960 px of a photo's width (FaceWriter.writeSurvey). */
    private const val PER_WIDTH = 960f
    /** A rule on a page, points. */
    private const val HAIRLINE = 0.5f

    /** The file of [doc] for the room as it stands, its words measured with the font they are painted in. */
    fun made(doc: String, prep: SurveyPrep.Prep, room: RoomExport.Room, surfaces: Collection<String>, trade: String?): RoomExport.Made {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        return RoomExport.file(doc, prep, room, surfaces, trade) { s, size, bold ->
            p.textSize = size.toFloat()
            p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            p.measureText(s).toDouble()
        }
    }

    /** The 360 a FILE's photos are squared from: the capture's own file at the size the saved pictures are made from,
     *  or -- for a capture not filed yet, which has no file to read -- the lighter one the screen holds. A single
     *  photo's file is read as flat as the screen's is ([Panorama.Image.flat]; DESIGN-imagemeter §35). */
    fun pano(panoPath: String, preview: Panorama.Image): Panorama.Image {
        val file = File(panoPath)
        return if (panoPath.isNotEmpty() && file.isFile) FaceWriter.fullPano(file, preview.flat) else preview
    }

    /**
     * Surface [s] squared out of [pano] with the marks of [doc] painted on it, its longer side [side] px; null where
     * the surface's four lines are not set. [prep] is the room as the office holds it -- the frame and the size are
     * its -- and [shown] is RoomExport.photoPrep of it, the only marks the painter is handed. Painted as a saved
     * picture is: every mark, nothing picked, the figures at the saved pictures' own size against the photo.
     */
    fun photo(pano: Panorama.Image, doc: String, prep: SurveyPrep.Prep, shown: SurveyPrep.Prep, room: RoomExport.Room, s: String, side: Int): Bitmap? {
        val f = SurveyPrep.frameOf(s, prep, room.l, room.w, room.h) ?: return null
        val wide = if (f.b > f.a) maxOf(1, Math.round(side * f.a / f.b).toInt()) else side
        val sq = SurveyPrep.Square.elevation(f.a, f.b, wide, FaceWriter.ELEV_MARGIN)
        val flat = FaceWriter.bitmapOf(SurveyPrep.render(pano, s, f, sq))
        val pu = flat.width / PER_WIDTH
        val c = Canvas(flat)
        SurveyPrepDraw.drawMarks(c, Tx.EN, RoomExport.audience(doc), s, SurveyPrepDraw.Marks(shown, f.a, f.b, sq,
            mode = SurveyMeas.SAVED_MODE, all = true, selId = null, active = null, width = flat.width.toFloat(),
            height = flat.height.toFloat(), tags = null, dp = 2f * pu, frame = f, look = RoomExport.look(doc, room.freeze.frozen)),
            { x, y -> floatArrayOf(x.toFloat(), y.toFloat()) }, pu)
        return flat
    }

    /**
     * One page onto a canvas IN POINTS, the page's top left at the canvas's origin: the white A4, the photo fitted
     * whole and centred into its place with its shape kept, the rules, and every run of words on its baseline. The
     * PDF's page canvas is in points already; a picture and the preview scale their canvas first.
     */
    fun paintPage(c: Canvas, page: RoomExport.Page, photo: Bitmap?) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = android.graphics.Color.WHITE }
        c.drawRect(0f, 0f, RoomExport.PAGE_W.toFloat(), RoomExport.PAGE_H.toFloat(), fill)
        val slot = page.photo
        if (slot != null && photo != null && photo.width > 0 && photo.height > 0) {
            val k = minOf(slot.w / photo.width, slot.h / photo.height)
            val w = photo.width * k; val h = photo.height * k
            val x = slot.x + (slot.w - w) / 2; val y = slot.y + (slot.h - h) / 2
            c.drawBitmap(photo, null, RectF(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = HAIRLINE }
        for (r in page.rules) {
            stroke.color = argb(r.colour)
            c.drawLine(r.x0.toFloat(), r.y0.toFloat(), r.x1.toFloat(), r.y1.toFloat(), stroke)
        }
        val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT }
        for (r in page.runs) {
            words.color = argb(r.colour); words.textSize = r.size.toFloat()
            words.typeface = if (r.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            c.drawText(r.s, r.x.toFloat(), r.y.toFloat(), words)
        }
    }

    private fun argb(rgb: Int): Int = (0xFF shl 24) or (rgb and 0xFFFFFF)

    /**
     * The file as a PDF, a page of A4 upright for each of its pages. [photoOf] gives a page's photo, or null for a
     * page without one; it is asked once a page, in order. A PDF is only written out at the end, so every photo is
     * kept until then and given back after.
     */
    fun pdfBytes(made: RoomExport.Made, photoOf: (RoomExport.Page) -> Bitmap?): ByteArray {
        val doc = PdfDocument()
        val photos = ArrayList<Bitmap>()
        try {
            for ((i, page) in made.pages.withIndex()) {
                val photo = photoOf(page)
                if (photo != null) photos.add(photo)
                val p = doc.startPage(PdfDocument.PageInfo.Builder(RoomExport.PAGE_W.toInt(), RoomExport.PAGE_H.toInt(), i + 1).create())
                paintPage(p.canvas, page, photo)
                doc.finishPage(p)
            }
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
            for (b in photos) b.recycle()
        }
    }

    /** One page as a JPEG [widthPx] wide, the page's own shape kept. The caller owns [photo]. */
    fun pictureBytes(page: RoomExport.Page, photo: Bitmap?, widthPx: Int, quality: Int): ByteArray {
        val k = widthPx / RoomExport.PAGE_W.toFloat()
        val bmp = Bitmap.createBitmap(widthPx, maxOf(1, Math.round(RoomExport.PAGE_H.toFloat() * k)), Bitmap.Config.ARGB_8888)
        try {
            val c = Canvas(bmp)
            c.scale(k, k)
            paintPage(c, page, photo)
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            return out.toByteArray()
        } finally {
            bmp.recycle()
        }
    }
}

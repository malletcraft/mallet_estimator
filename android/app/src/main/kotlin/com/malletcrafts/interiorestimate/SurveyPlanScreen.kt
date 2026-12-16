package com.malletcrafts.interiorestimate

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.RoomExport
import com.malletcrafts.interiorestimate.pano.SurveyExport
import com.malletcrafts.interiorestimate.pano.SurveyPlan
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.Viewport
import com.malletcrafts.interiorestimate.pano.i18n.Masters
import kotlin.math.roundToInt

/**
 * THE PLAN TAB (v52 slice 13, items 10 and 11): SIX DRAWINGS in one drawing area -- Floor · Ceiling · Front · Right ·
 * Back · Left. Amit, 14 Oct 2026 06:32 IST: "like plan i need elevation fo all walls and ceiling plan as well."; 20:45
 * IST: "where is other walls elevation diagram?"
 *
 * A row of six chips at the top of the drawing box picks the drawing (28 dp, radius 14, the open one gold; 24 dp in
 * landscape -- drawings.css .dvchip); the Canvas under it PAINTS SurveyPlan's display list and decides nothing: every
 * position, figure, colour and word comes from :pano, where it is tested against the prototype's suite. Pinch zooms about
 * the fingers, a drag moves a zoomed drawing, and "fit" (or "fit · 150%" while zoomed) fits it again; every pick fits
 * the drawing picked, and so does opening the tab. Nothing scrolls: the box takes the height the controls leave.
 */
@Composable
internal fun SpPlanPane(
    modifier: Modifier,
    prep: SurveyPrep.Prep,
    /** The room's L, W, H in use, mm. */
    roomSize: DoubleArray,
    /** The room's name, for the floor plan's line. */
    room: String,
    /** The screen's change counter: the drawing is rebuilt when it moves (a reading, a mark, an undo). */
    rev: Int,
    /** The drawing shown: one of SurveyPlan.VIEWS. */
    view: String,
    /** Bumped each time the Plan tab is opened: the drawing is fitted again. */
    fitKey: Int,
    land: Boolean,
    onView: (String) -> Unit,
    /** Over the bottom of the drawing: the screen's note and snackbar. */
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val l = roomSize[0]; val w = roomSize[1]; val h = roomSize[2]
    val tx = LocalTx.current
    // tx is a key: without it a language flip keeps the old canvas words until the next edit bumps rev (M3c);
    // vb keeps its own keys (view, fitKey), so the zoom survives the flip
    val d = remember(view, rev, prep, l, w, h, room, tx) { SurveyPlan.drawing(tx, view, prep, l, w, h, room) }
    // what part of the drawing is on screen, mm; null = fitted. A new drawing, or the tab opened again, fits it.
    var vb by remember(view, fitKey) { mutableStateOf<DoubleArray?>(null) }
    var cs by remember { mutableStateOf(IntSize.Zero) }
    // the long-lived gesture handler reads the CURRENT drawing, view and canvas size through this
    val gesture by rememberUpdatedState<(Offset, Offset, Float) -> Unit>(newValue = { c, pan, z ->
        // plan.js: a pinch only zooms (never pans, however the fingers drift); a one-finger drag only pans -- in :pano
        vb = SurveyPlan.gesture(vb, d.box, c.x.toDouble(), c.y.toDouble(), pan.x.toDouble(), pan.y.toDouble(), z.toDouble(),
            cs.width.toDouble(), cs.height.toDouble())
    })
    val shown = vb ?: d.box
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF000000.toInt() or SurveyPlan.PAPER))) {
        Column(Modifier.fillMaxSize()) {
            // THE SIX CHIPS (drawings.css .dvchips): equal widths, 4 dp apart, 4 dp in from the box (3 dp at the top in landscape)
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = if (land) 3.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((v, lab) in SurveyPlan.VIEWS) {
                    val on = v == view
                    Box(Modifier.weight(1f).height(if (land) 24.dp else 28.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) PLAN_GOLD else PLAN_CHIP)
                        .clickable(role = Role.Tab) { vb = null; onView(v) }
                        .semantics { selected = on; contentDescription = Masters.view_title(tx, SurveyPlan.DTITLE.getValue(v)) },
                        contentAlignment = Alignment.Center) {
                        // 17 sp under मराठी (M3a's remedy for the same element class: a Devanagari matra clips at 14)
                        Text(Masters.surface_tab(tx, lab), color = if (on) PLAN_ON_INK else PLAN_CHIP_INK, fontSize = 12.sp,
                            lineHeight = if (tx.mr) 17.sp else 14.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    }
                }
            }
            // THE DRAWING: painted from the display list, fitted and centred (xMidYMid meet)
            Canvas(Modifier.weight(1f).fillMaxWidth().clipToBounds()
                .onSizeChanged { cs = it }
                .pointerInput(Unit) { detectTransformGestures { c, pan, z, _ -> gesture(c, pan, z) } }
                .semantics { contentDescription = d.title }) {
                drawIntoCanvas { c -> paintPlan(c.nativeCanvas, d, shown, size.width, size.height) }
            }
        }
        // fit: at the top right, under the chips (drawings.css .planv .fitcol top 38 / 32 dp); the zoom shows on it.
        // 17 sp under मराठी like the chips (the M3c critic's finding 4: बसवा is the pane's one Devanagari control)
        Text(SurveyPlan.fitLabel(tx, shown, d.box), color = Color.White, fontSize = 12.sp,
            lineHeight = if (tx.mr) 17.sp else 14.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, softWrap = false,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = if (land) 32.dp else 38.dp, end = 6.dp)
                .clip(RoundedCornerShape(6.dp)).background(Color(0xAA000000)).clickable { vb = null }
                .padding(horizontal = 8.dp, vertical = 5.dp))
        overlay()
    }
}

/**
 * The line under the drawing (v42.css .planfoot, drawings.css #planinfo): which drawing it is -- "Front · 3310 × 2705 ·
 * 2 marks", "Living Room · 3310 × 5458" -- 11 sp on 14, never cut at 360 dp: one line, or two when it must.
 */
@Composable
internal fun SpPlanFoot(info: String, onExport: () -> Unit) {
    val tx = LocalTx.current
    // v42.css .planfoot: the line, then the gold Export pill (36 dp, radius 18, 16 dp each side, 14 sp bold), 8 dp apart;
    // the info line takes 17 sp under मराठी (M3a's remedy: a Devanagari matra clips at 14)
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(info, color = PLAN_MUTED, fontSize = 11.sp, lineHeight = if (tx.mr) 17.sp else 14.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        // "Export drawing" since the room export (14 Dec 2026): this pill saves the ONE drawing shown here, and the
        // Export cell after PLAN -- and the chip on the room's own screen -- export the room
        PlanPill(tx.plan_export_drawing, true, onExport)
    }
}

/** A gold pill (v42.css .pexp): 36 dp high, radius 18, 16 dp each side, 14 sp bold on #1A1A12; dimmed while [on] is
 *  false (a save is running), and then it takes no press. */
@Composable
private fun PlanPill(text: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) PLAN_GOLD else PLAN_GOLD.copy(alpha = 0.45f))
        .clickable(enabled = on, role = Role.Button) { onClick() }.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = PLAN_ON_INK, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/**
 * THE EXPORT OVERLAY (v52 slice 14a, item 10; v42.css .planx): over the WHOLE drawing pane, as the prototype's is
 * (inset 0), so it costs no height. Top to bottom: the bar, "Export · AP_LR_htu_front-elevation" -- the file name
 * already says which drawing it is (plan.js v52 fix), whole at 360 dp or cut with an ellipsis -- with ✕; then THE SHEET
 * ITSELF (.pxsheet), the A4 page the file will hold, painted by PlanExport.paintSheet -- the same painter as the PDF --
 * so the scale, the title block and the footnotes are seen before anything is saved; then SVG and PDF (each SAVES that
 * file to Downloads; the screen says which in its snackbar) and Share (the drawing as it stands now, in the format last
 * saved or as a PDF, through the share sheet). Nothing here runs on its own: every file is written because a button was
 * pressed. The prototype's "On the phone this saves …" note is the prototype's -- the phone says what it saved instead.
 * While a save runs ([busy]) the buttons are dimmed and take no press. [sheet] is null only when the sheet could not be
 * built; the buttons then say why when pressed.
 */
@Composable
internal fun SpPlanExport(name: String, sheet: SurveyExport.Sheet?, busy: Boolean, modifier: Modifier, onSvg: () -> Unit,
                          onPdf: () -> Unit, onShare: () -> Unit, onClose: () -> Unit) {
    val tx = LocalTx.current
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(PLAN_X_BG).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // v42.css .planx .pxbar: 13 sp on 18, #ECEEE8, the name bold and cut with an ellipsis rather than wrapped
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tx.plan_export_x(name), color = PLAN_X_FG, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    .semantics { contentDescription = tx.plan_export_x(name) })
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onClose() }
                .semantics { contentDescription = tx.common_close }, contentAlignment = Alignment.Center) {
                Text("✕", color = PLAN_X_FG, fontSize = 16.sp, lineHeight = 18.sp) // text:value the close glyph; its words are the contentDescription
            }
        }
        // v42.css .planx .pxsheet: the A4 sheet, landscape, as large as the pane leaves, centred (xMidYMid meet);
        // the PREVIEW stays wholly English -- it IS the file (decision 4) -- only its screen-reader label translates
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (sheet != null) {
                val what = tx.plan_aria_a4_sheet_x_x(view = Masters.view_title(tx, SurveyPlan.DTITLE.getValue(sheet.view)),
                    scale = sheet.scale.toString())
                Canvas(Modifier.fillMaxSize().semantics { contentDescription = what }) {
                    val cw = size.width.toDouble(); val ch = size.height.toDouble()
                    val k = minOf(cw / SurveyExport.SHEET_W, ch / SurveyExport.SHEET_H)
                    if (k > 0) {
                        val ox = (cw - SurveyExport.SHEET_W * k) / 2; val oy = (ch - SurveyExport.SHEET_H * k) / 2
                        drawIntoCanvas { c -> PlanExport.paintSheet(c.nativeCanvas, sheet, k, ox, oy) }
                    }
                }
            }
        }
        // v42.css .planx .pxbtns: centred, 10 dp apart; SVG and PDF are format names the page draws Latin under मराठी
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            PlanPill("SVG", !busy, onSvg) // text:value a format name, Latin in every language (the page's own pill)
            PlanPill("PDF", !busy, onPdf) // text:value a format name, Latin in every language (the page's own pill)
            PlanPill(tx.common_share, !busy, onShare)
        }
    }
}

/**
 * THE ROOM EXPORT'S PREVIEW (the room export, 14 Dec 2026; android/docs/port63/DESIGN-imagemeter.md §32): the pages
 * the file will hold, one at a time, over the whole screen. Each is painted by RoomExportWriter.paintPage -- the same
 * painter as the PDF and the pictures -- so what is seen is what is saved, and it is wholly English because it IS the
 * file. Top to bottom, as the drawing's overlay above: the bar with the file's name and ✕; THE PAGE, an A4 portrait, as
 * large as the pane leaves; "Page 2 of 5" between previous and next; then Save to Downloads and Share -- the ONLY two
 * controls of the room export that write a file. [photo] is the photo of the page shown: null while it is being drawn,
 * and on a page that has none. [busy] is the line of a file being made: while there is one it stands in the bar in the
 * name's place, the pages do not turn, and the two buttons are dimmed and take no press.
 *
 * THE PAGE ZOOMS (the export's zoom and tables, 15 Dec 2026; DESIGN-imagemeter.md §33): it opens whole, with the photo
 * viewer's own pill "Pinch to zoom · double-tap to magnify" in the dark band under it -- the visible handle: a tap on
 * it zooms too. Pinch zooms about the fingers from the whole page to 6× (Viewport.MIN … MAX), one finger moves a zoomed
 * page and its edge stops at the box's, and a double-tap goes from the whole page to the readable size about the point
 * tapped and back. Zoomed, the pill goes and the Plan's chip "fit · 250%" stands at the top right; a tap on it brings
 * the whole page back, and so do a double-tap and a new preview, while ◀ ▶ keep the zoom and the place. A turn of the
 * phone builds the screen again, and the preview goes with its zoom (DESIGN-imagemeter §33.1, z9). The words
 * and the rules are vector and are painted again at the zoomed scale; [onZoom] tells the screen the page was zoomed,
 * so the one bitmap -- the photo -- is made again at the file's own size. The file is always the whole document:
 * nothing here changes what Save to Downloads or Share write.
 *
 * [name] is the file the page shown belongs to: under the sheet's `All` (16 Dec 2026; §34) [made] is the pages of
 * several files in a row, the bar names the one in view, and the page count is of the whole set.
 */
@Composable
internal fun SpRoomExportPreview(made: RoomExport.Made, name: String, at: Int, photo: Bitmap?, busy: String?, modifier: Modifier,
                                 onPage: (Int) -> Unit, onZoom: () -> Unit, onSave: () -> Unit, onShare: () -> Unit,
                                 onClose: () -> Unit) {
    val tx = LocalTx.current
    val page = made.pages.getOrNull(at) ?: return
    val where = tx.export_page_x_x(v = (at + 1).toString(), length = made.pages.size)
    val head = busy ?: tx.plan_export_x(name)
    // the page's box, px, and how far the page is zoomed in it: a new preview, or a box of a new size, opens whole; a
    // page turn keeps the zoom and the place (a turn of the phone builds the screen again and the preview is gone)
    var box by remember { mutableStateOf(IntSize.Zero) }
    var view by remember(made, box) { mutableStateOf(Viewport.FIT) }
    val pw = RoomExport.PAGE_W.toFloat(); val ph = RoomExport.PAGE_H.toFloat()
    val bw = box.width.toFloat(); val bh = box.height.toFloat()
    val k = minOf(bw / pw, bh / ph); val fitW = pw * k; val fitH = ph * k; val ready = k > 0f
    // the readable size: the page's 12 pt words as tall as the phone's own 16 sp text, to the nearest half -- 2.5× on
    // the Mi A3 upright
    val sixteen = with(LocalDensity.current) { 16.sp.toPx() }
    val readable = if (ready) ((sixteen / (12f * k) * 2f).roundToInt() / 2f).coerceIn(Viewport.MIN, Viewport.MAX) else Viewport.MIN
    LaunchedEffect(view.zoomed) { if (view.zoomed) onZoom() }
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(PLAN_X_BG).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(head, color = PLAN_X_FG, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    .semantics { contentDescription = head })
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onClose() }
                .semantics { contentDescription = tx.common_close }, contentAlignment = Alignment.Center) {
                Text("✕", color = PLAN_X_FG, fontSize = 16.sp, lineHeight = 18.sp) // text:value the close glyph; its words are the contentDescription
            }
        }
        // the A4 page, portrait, fitted whole and centred, then zoomed and moved by the view; the canvas is turned into
        // the page's own points, so the painter here is the file's painter, line for line. The gestures are the photo
        // viewer's two blocks (ZoomableImage), on the page itself so the pill and the chip above it keep their taps.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().clipToBounds().onSizeChanged { box = it }
                .pointerInput(made, box) {
                    detectTapGestures(onDoubleTap = { p ->
                        if (!ready) return@detectTapGestures
                        view = if (view.zoomed) Viewport.FIT
                               else view.zoomAbout(p.x, p.y, readable / view.scale, fitW, fitH, bw, bh)
                    })
                }
                .pointerInput(made, box) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        if (!ready) return@detectTransformGestures
                        view = view.zoomAbout(centroid.x, centroid.y, zoom, fitW, fitH, bw, bh).pan(pan.x, pan.y, fitW, fitH, bw, bh)
                    }
                }
                .semantics { contentDescription = where }) {
                val s = minOf(size.width / pw, size.height / ph) * view.scale
                if (s > 0f) {
                    drawIntoCanvas { c ->
                        val nc = c.nativeCanvas
                        nc.save()
                        nc.translate(size.width / 2f - pw * s / 2f + view.offX, size.height / 2f - ph * s / 2f + view.offY)
                        nc.scale(s, s)
                        RoomExportWriter.paintPage(nc, page, photo)
                        nc.restore()
                    }
                }
            }
            if (!view.zoomed) {
                // the visible handle: the photo viewer's words in the dark band under the page -- beside it with the
                // phone turned, where the free room is. A tap zooms to the readable size with the page's left edge
                // and the top of its tables (under the photo; the page's top on a page without one) at the top left.
                Text(tx.app_pinch_zoom_double_tap, color = PLAN_X_FG, fontSize = 13.sp, lineHeight = if (tx.mr) 18.sp else 16.sp,
                    maxLines = 2, textAlign = TextAlign.Center,
                    modifier = Modifier.align(if (bw - fitW > bh - fitH) Alignment.BottomEnd else Alignment.BottomCenter)
                        .padding(8.dp).clip(RoundedCornerShape(18.dp)).background(PLAN_CHIP_INK)
                        .clickable(enabled = ready, role = Role.Button) {
                            val top = ((page.photo?.let { it.y + it.h } ?: 0.0) / RoomExport.PAGE_H).toFloat()
                            view = Viewport(readable, fitW * readable / 2f - bw / 2f, (0.5f - top) * fitH * readable - bh / 2f)
                                .clamp(fitW, fitH, bw, bh)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp))
            } else {
                // zoomed: the Plan's chip says how far in, at the top right; a tap brings the whole page back
                Text(tx.sp_fit_x((view.scale * 100f).roundToInt().toString()), color = Color.White, fontSize = 12.sp,
                    lineHeight = if (tx.mr) 17.sp else 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)
                        .clip(RoundedCornerShape(6.dp)).background(Color(0xAA000000)).clickable { view = Viewport.FIT }
                        .padding(horizontal = 8.dp, vertical = 5.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            PlanTurn("◀", tx.export_aria_previous_page, busy == null && at > 0) { onPage(at - 1) } // text:value a glyph; its words are the contentDescription
            Text(where, color = PLAN_X_FG, fontSize = 12.sp, lineHeight = if (tx.mr) 17.sp else 14.sp, maxLines = 1, softWrap = false)
            PlanTurn("▶", tx.export_aria_next_page, busy == null && at < made.pages.size - 1) { onPage(at + 1) } // text:value a glyph; its words are the contentDescription
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            PlanPill(tx.common_save_downloads, busy == null, onSave)
            PlanPill(tx.common_share, busy == null, onShare)
        }
    }
}

/** A page turner of the room export's preview: a 36 dp round cell holding one glyph, named for a screen reader by
 *  [what]; grey, and it takes no press, while [on] is false -- at either end, and while a file is being made. */
@Composable
private fun PlanTurn(glyph: String, what: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable(enabled = on, role = Role.Button) { onClick() }
        .semantics { contentDescription = what }, contentAlignment = Alignment.Center) {
        Text(glyph, color = if (on) PLAN_X_FG else PLAN_MUTED, fontSize = 16.sp, lineHeight = 18.sp)
    }
}

/** A display list onto an [w] × [h] px canvas, [vb] (mm) shown whole and centred. Paints; decides nothing. */
private fun paintPlan(nc: android.graphics.Canvas, d: SurveyPlan.Drawing, vb: DoubleArray, w: Float, h: Float) {
    val k = SurveyPlan.scale(vb, w.toDouble(), h.toDouble())
    if (!(k > 0) || k.isInfinite()) return
    val o = SurveyPlan.origin(vb, w.toDouble(), h.toDouble())
    paintItems(nc, d.items, k, o[0], o[1])
}

/**
 * Display-list [items] onto a canvas at `canvas = (ox, oy) + mm × k`: the screen's drawing box ([paintPlan], k px per
 * mm) and the export's PDF page (PlanExport, k points per drawing mm at the sheet scale) paint through this ONE
 * function, so the PDF is the drawing on the screen, item for item. Paints; decides nothing.
 */
internal fun paintItems(nc: android.graphics.Canvas, items: List<SurveyPlan.Item>, k: Double, ox: Double, oy: Double) {
    if (!(k > 0) || k.isInfinite()) return
    fun px(v: Double) = (ox + v * k).toFloat()
    fun py(v: Double) = (oy + v * k).toFloat()
    fun len(v: Double) = (v * k).toFloat()
    fun argb(rgb: Int, a: Double = 1.0): Int = ((a.coerceIn(0.0, 1.0) * 255).roundToInt() shl 24) or (rgb and 0xFFFFFF)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val text = Paint(Paint.ANTI_ALIAS_FLAG)
    fun setStroke(c: Int, width: Double, dash: DoubleArray?) {
        stroke.color = argb(c); stroke.strokeWidth = len(width)
        stroke.pathEffect = dash?.takeIf { it.size >= 2 && it[0] > 0 && it[1] > 0 }?.let { DashPathEffect(floatArrayOf(len(it[0]), len(it[1])), 0f) }
    }
    for (item in items) when (item) {
        is SurveyPlan.Line -> { setStroke(item.colour, item.width, item.dash); nc.drawLine(px(item.x1), py(item.y1), px(item.x2), py(item.y2), stroke) }
        is SurveyPlan.Poly -> {
            val p = Path()
            if (item.rings.size > 1) p.fillType = Path.FillType.EVEN_ODD
            for (r in item.rings) {
                r.forEachIndexed { i, q -> if (i == 0) p.moveTo(px(q[0]), py(q[1])) else p.lineTo(px(q[0]), py(q[1])) }
                p.close()
            }
            val f = item.fill
            if (f != null && item.fillAlpha > 0) { fill.color = argb(f, item.fillAlpha); nc.drawPath(p, fill) }
            val s = item.stroke
            if (s != null && item.width > 0) { setStroke(s, item.width, item.dash); nc.drawPath(p, stroke) }
        }
        is SurveyPlan.Circle -> {
            val f = item.fill
            if (f != null) { fill.color = argb(f); nc.drawCircle(px(item.cx), py(item.cy), len(item.r), fill) }
            val s = item.stroke
            if (s != null && item.width > 0) { setStroke(s, item.width, item.dash); nc.drawCircle(px(item.cx), py(item.cy), len(item.r), stroke) }
        }
        is SurveyPlan.Ellipse -> {
            nc.save(); nc.rotate(item.rot.toFloat(), px(item.cx), py(item.cy))
            fill.color = argb(item.fill)
            nc.drawOval(RectF(px(item.cx - item.rx), py(item.cy - item.ry), px(item.cx + item.rx), py(item.cy + item.ry)), fill)
            nc.restore()
        }
        is SurveyPlan.Arc -> {
            setStroke(item.colour, item.width, item.dash)
            nc.drawArc(RectF(px(item.cx - item.r), py(item.cy - item.r), px(item.cx + item.r), py(item.cy + item.r)),
                item.start.toFloat(), item.sweep.toFloat(), false, stroke)
        }
        is SurveyPlan.Text -> {
            text.color = argb(item.colour); text.textSize = len(item.size)
            text.typeface = if (item.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            text.textAlign = when (item.anchor) {
                SurveyPlan.Anchor.START -> Paint.Align.LEFT
                SurveyPlan.Anchor.MIDDLE -> Paint.Align.CENTER
                SurveyPlan.Anchor.END -> Paint.Align.RIGHT
            }
            // dominant-baseline middle: the text's middle on y
            val fm = text.fontMetrics; val base = -(fm.ascent + fm.descent) / 2
            val x = px(item.x); val y = py(item.y)
            if (item.rot != 0.0) { nc.save(); nc.rotate(item.rot.toFloat(), x, y) }
            nc.drawText(item.text, x, y + base, text)
            if (item.rot != 0.0) nc.restore()
        }
    }
}

private val PLAN_GOLD = Color(0xFFE0B040)
/** A chip not open (drawings.css .dvchip: #E4E0D2 on #3F433A), and the open one's ink (#1A1A12). */
private val PLAN_CHIP = Color(0xFFE4E0D2)
private val PLAN_CHIP_INK = Color(0xFF3F433A)
private val PLAN_ON_INK = Color(0xFF1A1A12)
private val PLAN_MUTED = Color(0xFF9AA096)
/** The export bar (v42.css .planx: #111311F2, its bar #ECEEE8). */
private val PLAN_X_BG = Color(0xF2111311)
private val PLAN_X_FG = Color(0xFFECEEE8)

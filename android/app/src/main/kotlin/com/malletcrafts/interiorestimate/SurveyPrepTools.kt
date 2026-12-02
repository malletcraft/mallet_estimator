package com.malletcrafts.interiorestimate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.DeleteGuard
import com.malletcrafts.interiorestimate.pano.MarkSheet
import com.malletcrafts.interiorestimate.pano.PhaseTools
import com.malletcrafts.interiorestimate.pano.Phases
import com.malletcrafts.interiorestimate.pano.PlusBar
import com.malletcrafts.interiorestimate.pano.SurveyChain
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.SurveyPrepEdit
import com.malletcrafts.interiorestimate.pano.SurveyPrepPalette
import com.malletcrafts.interiorestimate.pano.ToolBar
import com.malletcrafts.interiorestimate.pano.i18n.Masters

/**
 * SURVEY PREP'S 2 · MARK PALETTE (prototype v52, sp.js 1356-1399 and v42.css .tb.pt; v52 slice 7). ONE row at
 * the bottom, every slot the same width, nothing scrolling sideways: the tools, the three types of the surface,
 * More ▸ -- a sheet of every type with its name -- and, since port 63 slice I1, `▸` last. At most one slot is lit: a
 * 26 % tint of its colour and a 2 dp ring. A TOOL PLACES ONE ITEM AND GOES OFF (port 63 slice I1;
 * SurveyPrepPalette.afterPlaced): there is no Select slot -- with no tool on, a touch selects -- and tapping the slot
 * that is on turns it off. A More type that is on lights the More slot in its colour and names it ("Loft ▾").
 *
 * Amit, 14 Oct 2026 11:48 IST (item 5): "i am getting confused between measure. add one more tool called as
 * Tape which act as a actual tape and can plot measurements like a real tape measure"; 20:45: "i had requested
 * two separate tools. one tape measure like anothr is actual marking simple line." -- v52's eight slots are
 * Select, Tape, Line, Chain, three types and More ▸. A SLOT APPEARS ONLY WHEN ITS TOOL WORKS: Tape and Line
 * joined in slice 9 and Chain (rose, #fb7185) in slice 11 through SurveyPrepPalette.TOOLS, which COMPLETES the eight;
 * the slot list is SurveyPrepPalette.row, tested in :pano. Amit, 11 Oct 2026 20:36 (item 11): "electric control panels plate are rectangle. add mark
 * type for it. also add seprate mark type for fan" -- the Switch plate and the Fan are in More ▸, with their
 * own icons. The old one-row SpMarkToolbar (a tap added a mark at its default place) is gone: there is no
 * second way to add a mark.
 *
 * THE CHAIN'S SLOT IS NOT DRAWN (port 63 slice F1, 16 Nov 2026; Amit, with build 0.3.337 on his phone: "chain mark is
 * rarely used. get rid of it."), NOR IS THE TAPE'S (port 63 slice F3, 23 Nov 2026; Amit, with 0.3.350: "does tape tool
 * make any sense now? as we don't want any foto measured dimensions on fone."): SurveyPrepPalette.row answers SIX
 * slots while Features.CHAINS and Features.TAPES are off -- Line, three types, More ▸ and `▸` (port 63 slice I1:
 * Select's slot went, `▸` is last) -- and every slot is weighed alike here, so each is a sixth of the row. This file
 * asks row() with no list of its own; the Chain's and the Tape's icons and chips below are kept, and each is drawn
 * again by its one line in Features.
 *
 * SINCE 1 DEC 2026 THE ROW IS THE ONE TOOLBAR (SpToolBar below; Amit, with 0.3.360 on his phone: the mark types "should
 * come up when i click +"; build 0.3.364 made it the + row, and his "Yes, this layout" the same night made that the
 * toolbar): Add with the type used last beside it, Undo, Redo, `▸`, Delete and More. The three pinned types and the
 * More slot of types are no longer drawn; the sheet of every type is the + panel and lists the Line as well. The
 * paragraphs above are the history of the row it replaced; the slot rule they name stays in :pano, undrawn.
 */
/**
 * THE TOOL REMEMBERS THE LAST KIND PICKED (port 62 slice L6; T53's subMem, index61c2.html 2470-2473): type and kind of
 * surface -> the sub-kind a tap places, kept PER APP RUN as the prototype keeps it per page load -- never in the prep
 * file, and the type's first again after a restart. A state map, so the chip follows a pick at once. Read through
 * SurveyPrepPalette.subFor, written through SurveyPrepPalette.rememberSub: the rule is theirs.
 */
internal val spKinds = mutableStateMapOf<String, String>()

/**
 * THE + REMEMBERS THE TYPE USED LAST (Amit, 1 Dec 2026): kind of surface -> the tool or type the + panel armed last
 * there, which the toolbar's second cell shows and arms again with one tap. Kept PER APP RUN, like [spKinds] beside it --
 * never in the prep file, and the kind's first type again after a restart. Read through PlusBar.last, written through
 * PlusBar.remember: the rule is theirs.
 */
internal val spLastTool = mutableStateMapOf<String, String>()

/**
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026, on the static pictures: "Yes, this layout"; "One build, colour next").
 * It stands where the + row stood and takes over from the grip on the photo's bottom edge and from the slide-up panel's
 * row of acts. Left to right, each an icon with a WORD under it: Add (+) and the type used last ([last]; the two halves
 * of what was the + ring -- the first opens the panel of every mark type and the Line, SpMoreSheet, the second arms the
 * type again with one tap and is lit while it is the one armed), Undo, Redo, `▸` where a figure is still unread, a thin
 * divider, Delete and More. Delete is after the divider and apart from everything pressed often; it is red only when one
 * tap deletes ([delete]), grey and silent with nothing picked, grey and answering with its reason when the model keeps
 * the picked item. Where the phase places nothing new ([canAdd] false: Estimation, Client approved) Add and the last
 * type are grey and take no tap; the rest of the bar is as everywhere. The HANDLE on the bar's top edge pulls up the second row (SpToolRow2). In landscape the bar is a
 * COLUMN at the far right, its handle on its left edge, and has no `▸` cell. No cell is under PlusBar.HANDLE_DP wide and
 * no word wraps. What the bar lists, measures and greys is ToolBar's, tested in :pano; the colour of a mark type is the
 * next build and has no place here.
 */
@Composable
internal fun SpToolBar(s: String, tool: String, land: Boolean, last: String, next: SurveyPrepPalette.NextSlot,
                       canAdd: Boolean, canUndo: Boolean, canRedo: Boolean, delete: ToolBar.DeleteState, rowOpen: Boolean,
                       onItem: (String) -> Unit, onHandle: (Boolean) -> Unit) {
    val items = ToolBar.items(next.shown && !land)
    if (land) Row(Modifier.fillMaxHeight().background(SP_SHEET_MORE)) {
        SpBarHandle(true, rowOpen, onHandle)
        Column(Modifier.width(ToolBar.LAND_WIDTH_DP.dp).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            for (item in items) {
                if (item == ToolBar.DIVIDER_BEFORE) Box(Modifier.fillMaxWidth().height(ToolBar.DIVIDER_DP.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(1.dp).background(SP_BAND_DIM))
                }
                SpBarCell(item, s, tool, last, next, ToolBar.lit(item, canUndo, canRedo, delete, canAdd), delete,
                    Modifier.fillMaxWidth().height(ToolBar.LAND_CELL_DP.dp), onItem)
            }
        }
    } else Column(Modifier.fillMaxWidth().background(SP_SHEET_MORE)) {
        SpBarHandle(false, rowOpen, onHandle)
        Row(Modifier.fillMaxWidth().height(ToolBar.ROW_DP.dp).padding(horizontal = ToolBar.SIDE_DP.dp)) {
            for (item in items) {
                if (item == ToolBar.DIVIDER_BEFORE) Box(Modifier.width(ToolBar.DIVIDER_DP.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(SP_BAND_DIM))
                }
                SpBarCell(item, s, tool, last, next, ToolBar.lit(item, canUndo, canRedo, delete, canAdd), delete,
                    Modifier.weight(1f).fillMaxHeight(), onItem)
            }
        }
    }
}

/** The bar's handle: a short bar in its own strip, on the top edge (the left edge in landscape). A tap toggles the
 *  second row; a drag up (leftwards in landscape) opens it and a drag back closes it -- ToolBar.pulled decides. */
@Composable
private fun SpBarHandle(land: Boolean, open: Boolean, onHandle: (Boolean) -> Unit) {
    val tx = LocalTx.current
    val now by rememberUpdatedState(open)
    val set by rememberUpdatedState(onHandle)
    val strip = if (land) Modifier.width(ToolBar.LAND_HANDLE_DP.dp).fillMaxHeight() else Modifier.fillMaxWidth().height(ToolBar.HANDLE_STRIP_DP.dp)
    Box(strip
        .pointerInput(land) {
            var acc = 0f
            if (land) detectHorizontalDragGestures(onDragStart = { acc = 0f }, onDragEnd = { set(ToolBar.pulled(now, acc.toDp().value)) }) { _, d -> acc += d }
            else detectVerticalDragGestures(onDragStart = { acc = 0f }, onDragEnd = { set(ToolBar.pulled(now, acc.toDp().value)) }) { _, d -> acc += d }
        }
        .clickable { onHandle(!open) }
        .semantics { contentDescription = if (open) tx.sp_bar_aria_hide_tools else tx.sp_bar_aria_more_tools; role = Role.Button },
        contentAlignment = Alignment.Center) {
        Box((if (land) Modifier.size(4.dp, 36.dp) else Modifier.size(36.dp, 4.dp)).clip(RoundedCornerShape(2.dp))
            .background(if (open) SP_SELECT else SP_BAND_FG))
    }
}

/**
 * WHAT TAKES THE FINGER FOR THE HANDLE: the strip is drawn thin so the photo keeps its room, and this box -- which draws
 * nothing -- is the handle's touch area: [ToolBar.HIT_DP] deep, lying over the strip and [ToolBar.handleReachDp] past
 * it (up over the photo's foot in portrait, left over the gap beside the bar in landscape), and only
 * [ToolBar.HANDLE_HIT_ALONG_DP] along the bar, centred on the pill, so a tap on the photo beside it is still the
 * photo's. The screen places it with [modifier], over the layout and under every sheet, and only while the second row
 * is down. Its tap and its drag are the strip's own; the strip keeps the name a screen reader says.
 */
@Composable
internal fun SpBarHandleReach(land: Boolean, open: Boolean, modifier: Modifier, onHandle: (Boolean) -> Unit) {
    val now by rememberUpdatedState(open)
    val set by rememberUpdatedState(onHandle)
    Box(modifier
        .size(if (land) ToolBar.HIT_DP.dp else ToolBar.HANDLE_HIT_ALONG_DP.dp, if (land) ToolBar.HANDLE_HIT_ALONG_DP.dp else ToolBar.HIT_DP.dp)
        .pointerInput(land) {
            var acc = 0f
            if (land) detectHorizontalDragGestures(onDragStart = { acc = 0f }, onDragEnd = { set(ToolBar.pulled(now, acc.toDp().value)) }) { _, d -> acc += d }
            else detectVerticalDragGestures(onDragStart = { acc = 0f }, onDragEnd = { set(ToolBar.pulled(now, acc.toDp().value)) }) { _, d -> acc += d }
        }
        .pointerInput(Unit) { detectTapGestures { set(!now) } })
}

/** A touch area that draws nothing and says nothing: a tap on it is [onTap]. It widens a control whose drawn size stays
 *  as it is (the top bar's Save in landscape); the control keeps its own name, its own ripple and its own state. */
@Composable
internal fun SpTapReach(modifier: Modifier, onTap: () -> Unit) {
    val go by rememberUpdatedState(onTap)
    Box(modifier.pointerInput(Unit) { detectTapGestures { go() } })
}

/** One cell of the bar: its icon and its word. [lit] false is grey; a grey Delete that the model guards still takes the
 *  tap, to say why. */
@Composable
private fun SpBarCell(item: String, s: String, tool: String, last: String, next: SurveyPrepPalette.NextSlot, lit: Boolean,
                      delete: ToolBar.DeleteState, modifier: Modifier, onItem: (String) -> Unit) {
    val tx = LocalTx.current
    val col = Color(SurveyPrepDraw.argb(PlusBar.colour(s, last)))
    val on = item == ToolBar.LAST && lit && PlusBar.on(tool, last)
    val ink = when {
        !lit -> SP_BAND_DIM
        item == ToolBar.ADD || item == ToolBar.NEXT -> SP_SELECT
        item == ToolBar.LAST -> if (on) Color.White else col
        item == ToolBar.DELETE -> SP_BAR_DEL
        else -> Color.White
    }
    val word = when (item) {
        ToolBar.ADD -> tx.common_add
        ToolBar.LAST -> PlusBar.label(tx, s, last)
        ToolBar.UNDO -> tx.sp_aria_undo
        ToolBar.REDO -> tx.fp_redo
        ToolBar.NEXT -> tx.common_next
        ToolBar.DELETE -> tx.common_delete
        else -> tx.common_more_2
    }
    val said = when (item) {
        ToolBar.ADD -> tx.sp_plus_aria_add
        ToolBar.LAST -> PlusBar.aria(tx, s, last)
        ToolBar.NEXT -> next.label ?: word          // the count of unread figures is in its description alone
        else -> word
    }
    val takes = when (item) {
        ToolBar.ADD, ToolBar.LAST, ToolBar.UNDO, ToolBar.REDO -> lit
        ToolBar.DELETE -> delete != ToolBar.DeleteState.NONE
        else -> true
    }
    Column(
        modifier.background(if (on) col.copy(alpha = 0.26f) else Color.Transparent)
            .clickable(enabled = takes) { onItem(item) }
            .semantics { contentDescription = said; role = Role.Button; if (item == ToolBar.LAST) selected = on },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (item) {
                ToolBar.ADD -> Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(ink), contentAlignment = Alignment.Center) {
                    Text("+", color = SP_INK, fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1) // text:value glyph
                }
                ToolBar.LAST -> Canvas(Modifier.size(22.dp)) {
                    val c = if (lit) col else ink
                    when (last) {
                        SurveyPrepPalette.TAPE -> drawTapeIcon(c)
                        SurveyPrepPalette.CHAIN -> drawChainIcon(c)
                        SurveyPrepPalette.LINE -> drawLineIcon(c)
                        else -> drawMarkIcon(SurveyPrep.typeOf(s, last).name, c)
                    }
                }
                ToolBar.UNDO -> Text("↶", color = ink, fontSize = 21.sp, lineHeight = 24.sp, maxLines = 1) // text:value glyph
                ToolBar.REDO -> Text("↷", color = ink, fontSize = 21.sp, lineHeight = 24.sp, maxLines = 1) // text:value glyph
                ToolBar.NEXT -> Text(SurveyPrepPalette.NEXT_GLYPH, color = ink, fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                else -> Canvas(Modifier.size(22.dp)) { drawBarIcon(item, ink) }
            }
        }
        Spacer(Modifier.height(1.dp))
        // the word under the icon: never cut, never two lines
        Text(word, color = ink, fontSize = if (item == ToolBar.LAST) 9.5.sp else 10.sp, lineHeight = 12.sp, letterSpacing = (-0.2).sp,
            fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
    }
}

/**
 * THE SECOND ROW, pulled up by the bar's handle: Lock · Duplicate · Fine move · Four corners (or Rectangle) · Lock all ·
 * Details -- always these six in this order, so nothing moves under the finger; a cell the picked item has no use for is
 * grey (ToolBar.second). It lies over the photo's foot (a second column left of the bar in landscape), and a tap inside
 * it never falls through to the photo, a grey cell's included.
 */
@Composable
internal fun SpToolRow2(slots: List<ToolBar.Slot>, land: Boolean, modifier: Modifier, onSlot: (ToolBar.Slot) -> Unit) {
    val quiet = remember { MutableInteractionSource() }
    if (land) Column(modifier.width(ToolBar.LAND_ROW2_WIDTH_DP.dp).background(SP_SHEET_MORE)
        .clickable(interactionSource = quiet, indication = null) { }) {   // a tap inside never falls through
        for (slot in slots) SpRow2Cell(slot, Modifier.fillMaxWidth().height(ToolBar.LAND_CELL_DP.dp), onSlot)
    } else Row(modifier.fillMaxWidth().height(ToolBar.ROW2_ROW_DP.dp).background(SP_SHEET_MORE)
        .clickable(interactionSource = quiet, indication = null) { },     // a tap inside never falls through
        horizontalArrangement = Arrangement.Center) {
        slots.forEachIndexed { i, slot -> SpRow2Cell(slot, Modifier.width(ToolBar.ROW2_DP[i].dp).fillMaxHeight(), onSlot) }
    }
}

@Composable
private fun SpRow2Cell(slot: ToolBar.Slot, modifier: Modifier, onSlot: (ToolBar.Slot) -> Unit) {
    val ink = if (slot.on) Color.White else SP_BAND_DIM
    Column(
        modifier.clickable(enabled = slot.on) { onSlot(slot) }
            .semantics { contentDescription = slot.aria; role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(22.dp)) { drawBarIcon(slot.id, ink) }
        Spacer(Modifier.height(2.dp))
        Text(slot.text, color = ink, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Medium,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
    }
}

/** The bar's own icons, drawn on a 24-unit grid like the mark types' beside them: the bin, the three dots, and the six
 *  of the second row. An id with no drawing gets the three dots. */
private fun DrawScope.drawBarIcon(id: String, c: Color) {
    val k = size.width / 24f
    val pen = Stroke(1.8f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun at(x: Float, y: Float) = Offset(x * k, y * k)
    fun lockAt(x0: Float, y0: Float, w: Float, h: Float) {
        // the body, and the shackle as the upper half of an oval standing on it
        drawRoundRect(c, topLeft = at(x0, y0 + h * 0.45f), size = Size(w * k, h * 0.55f * k), cornerRadius = CornerRadius(1.6f * k), style = pen)
        drawArc(c, 180f, 180f, false, topLeft = at(x0 + w * 0.2f, y0), size = Size(w * 0.6f * k, h * 0.9f * k), style = pen)
    }
    when (id) {
        ToolBar.DELETE -> {
            drawLine(c, at(5f, 7f), at(19f, 7f), 2f * k, StrokeCap.Round)
            drawPath(Path().apply { moveTo(9.5f * k, 7f * k); lineTo(9.5f * k, 4.5f * k); lineTo(14.5f * k, 4.5f * k); lineTo(14.5f * k, 7f * k) }, c, style = pen)
            drawPath(Path().apply { moveTo(6.5f * k, 7f * k); lineTo(7.5f * k, 20f * k); lineTo(16.5f * k, 20f * k); lineTo(17.5f * k, 7f * k) }, c, style = pen)
            drawLine(c, at(10f, 10.5f), at(10f, 16.5f), 1.5f * k, StrokeCap.Round)
            drawLine(c, at(14f, 10.5f), at(14f, 16.5f), 1.5f * k, StrokeCap.Round)
        }
        SurveyPrepEdit.LOCK -> lockAt(6f, 3.5f, 12f, 17f)
        SurveyPrepEdit.LOCK_ALL -> { lockAt(2.5f, 8f, 10f, 13f); lockAt(12f, 3f, 10f, 13f) }
        SurveyPrepEdit.DUPLICATE -> {
            drawRoundRect(c, topLeft = at(4.5f, 4.5f), size = Size(11f * k, 11f * k), cornerRadius = CornerRadius(2f * k), style = pen)
            drawRoundRect(c, topLeft = at(8.5f, 8.5f), size = Size(11f * k, 11f * k), cornerRadius = CornerRadius(2f * k), style = pen)
        }
        MarkSheet.FINE -> {
            drawLine(c, at(12f, 4f), at(12f, 20f), 1.8f * k, StrokeCap.Round)
            drawLine(c, at(4f, 12f), at(20f, 12f), 1.8f * k, StrokeCap.Round)
            drawPath(Path().apply { moveTo(9.5f * k, 6.5f * k); lineTo(12f * k, 4f * k); lineTo(14.5f * k, 6.5f * k) }, c, style = pen)
            drawPath(Path().apply { moveTo(9.5f * k, 17.5f * k); lineTo(12f * k, 20f * k); lineTo(14.5f * k, 17.5f * k) }, c, style = pen)
            drawPath(Path().apply { moveTo(6.5f * k, 9.5f * k); lineTo(4f * k, 12f * k); lineTo(6.5f * k, 14.5f * k) }, c, style = pen)
            drawPath(Path().apply { moveTo(17.5f * k, 9.5f * k); lineTo(20f * k, 12f * k); lineTo(17.5f * k, 14.5f * k) }, c, style = pen)
        }
        ToolBar.SHAPE -> {
            drawPath(Path().apply { moveTo(5f * k, 7f * k); lineTo(18f * k, 4.5f * k); lineTo(19.5f * k, 19f * k); lineTo(6.5f * k, 17f * k); close() }, c, style = pen)
            drawCircle(c, 2f * k, at(5f, 7f)); drawCircle(c, 2f * k, at(18f, 4.5f))
            drawCircle(c, 2f * k, at(19.5f, 19f)); drawCircle(c, 2f * k, at(6.5f, 17f))
        }
        ToolBar.DETAILS -> for (y in listOf(7f, 12f, 17f)) {
            drawCircle(c, 1.3f * k, at(5.5f, y))
            drawLine(c, at(9f, y), at(19f, y), 1.8f * k, StrokeCap.Round)
        }
        else -> for (y in listOf(5f, 12f, 19f)) drawCircle(c, 1.9f * k, at(12f, y))
    }
}

/**
 * MORE ▸, ONE ROW PER TRADE (port 62 slice L6; the prototype's renderMore, index61c2.html 2688-2694, CSS 953-968). Amit,
 * 16 Oct 2026, 06:37 IST: "Make mark type categories better by service vendor point of view." -- "Every mark type ·
 * <Face>" over one 44 dp row for each trade that has a type on the surface, GENERAL FIRST (the Note is its first tile):
 * the trade's short name in its own colour, 80 dp wide, up to two lines, then its types as 48 x 40 dp tiles -- the icon,
 * the type's token in its colour, its short name. The type on is tinted. A pick turns that type on (or, already on,
 * back to Select) and closes the sheet; ✕ closes it. A wall has eleven rows: 32 + 11 x 44 + 16 = 532 dp, which a
 * portrait screen holds; in landscape ([land]) the rows are two columns, the first the longer, 700 dp wide at the right
 * (6 + 5 rows: 312 dp). Which rows, which tiles and which column are SurveyPrepPalette.moreRows / moreColumns, tested
 * in :pano; this only draws them.
 *
 * SINCE 1 DEC 2026 THIS IS THE + PANEL: it rises when the + is tapped, is titled "Add to <Face>" (PlusBar.title), and
 * the Line stands as the first tile of the first row, before the Note -- so the panel lists the Line and every mark
 * type (PlusBar.keys) and is no taller than it was. A pick arms that tool or type, as the row's own tiles did, and is
 * what the right half of the + shows next.
 */
@Composable
internal fun SpMoreSheet(s: String, tool: String, land: Boolean, modifier: Modifier, onPick: (String) -> Unit, onClose: () -> Unit) {
    val tx = LocalTx.current
    val columns = SurveyPrepPalette.moreColumns(SurveyPrepPalette.moreRows(tx, s), land)
    val head = columns.firstOrNull()?.firstOrNull()   // the first row of all: the Line stands at its start
    Column(modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(SP_SHEET_MORE)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }   // a tap inside never falls through
        .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(PlusBar.title(tx, s), color = Color(0xFFECEEE8), fontSize = 13.sp, lineHeight = 16.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp, 32.dp).clip(RoundedCornerShape(16.dp)).clickable { onClose() }
                .semantics { contentDescription = tx.common_close }, contentAlignment = Alignment.Center) {
                Text("✕", color = Color.White, fontSize = 15.sp, lineHeight = 18.sp) // text:value glyph
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (column in columns) {
                Column(Modifier.weight(1f)) {
                    for (row in column) SpMoreRow(row, tool, if (row === head) PlusBar.tools() else emptyList(), onPick)
                }
            }
        }
    }
}

/**
 * One trade's row of the + panel: its short name in its colour, then its types' tiles. [lead] is the drawing tools that
 * stand before the types -- the Line -- and is empty on every row but the first (PlusBar.tools: the Chain and the Tape
 * are off). A tool's tile is a type's tile with its icon and its name and no letter.
 */
@Composable
private fun SpMoreRow(row: SurveyPrepPalette.MoreRow, tool: String, lead: List<String>, onPick: (String) -> Unit) {
    val tx = LocalTx.current
    Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // the label: 11 sp on a 13 sp line, two lines at most (14 sp under मराठी, or the feet of its marks are cut)
        Text(row.label, color = Color(SurveyPrepDraw.argb(row.colour)), fontSize = 11.sp, lineHeight = if (tx.mr) 14.sp else 13.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.width(80.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (key in lead) {
                val col = Color(SurveyPrepDraw.argb(SurveyPrepPalette.toolColour(key)))
                val on = key == tool
                val shape = RoundedCornerShape(10.dp)
                // 22 icon + 11 name in 40 dp (22 + 14 under मराठी, with no padding above and below)
                Column(Modifier.size(48.dp, 40.dp).clip(shape)
                    .background(if (on) lerpColour(SP_TILE, col, 0.30f) else SP_TILE)
                    .border(1.5.dp, col, shape)
                    .clickable { onPick(key) }
                    .semantics { contentDescription = SurveyPrepPalette.toolName(tx, key); selected = on }
                    .padding(horizontal = 1.dp, vertical = if (tx.mr) 0.dp else 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Canvas(Modifier.size(22.dp)) {
                        when (key) {
                            SurveyPrepPalette.TAPE -> drawTapeIcon(col)
                            SurveyPrepPalette.CHAIN -> drawChainIcon(col)
                            else -> drawLineIcon(col)
                        }
                    }
                    Text(SurveyPrepPalette.toolName(tx, key), color = Color(0xFFECEEE8), fontSize = 10.sp,
                        lineHeight = if (tx.mr) 14.sp else 11.sp, letterSpacing = (-0.3).sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
            for (ty in row.tiles) {
                val col = Color(SurveyPrepDraw.argb(ty.colour))
                val on = ty.letter == tool
                val shape = RoundedCornerShape(10.dp)
                // 16 icon + 10 token + 11 name in 40 dp (16 + 10 + 14 under मराठी, with no padding above and below)
                Column(Modifier.size(48.dp, 40.dp).clip(shape)
                    .background(if (on) lerpColour(SP_TILE, col, 0.30f) else SP_TILE)
                    .border(1.5.dp, col, shape)
                    .clickable { onPick(ty.letter) }
                    .semantics { contentDescription = Masters.type(tx, ty.name); selected = on }
                    .padding(horizontal = 1.dp, vertical = if (tx.mr) 0.dp else 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Canvas(Modifier.size(16.dp)) { drawMarkIcon(ty.name, col) }
                    Text(ty.letter, color = col, fontSize = 9.sp, lineHeight = 10.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, softWrap = false)
                    Text(SurveyPrepPalette.short(tx, ty.name), color = Color(0xFFECEEE8), fontSize = 10.sp,
                        lineHeight = if (tx.mr) 14.sp else 11.sp, letterSpacing = (-0.3).sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * THE LIST OF KINDS under the tool chip (port 62 slice L6; the prototype's t53subList, index61c2.html 6637-6640, CSS
 * 997-1002): "Carpentry unit · kind" over the type's sub-kinds on this surface, two to a row, each 36 dp -- eight at
 * most, four rows -- on black at 90 %, ringed in the type's colour; the kind a tap places is tinted, ringed and bold.
 * A pick is remembered by the tool and closes the list. Inside the photo, 280 dp wide at most. What it lists is
 * SurveyPrepPalette.kindList, tested in :pano.
 */
@Composable
internal fun SpKindList(list: SurveyPrepPalette.KindList, modifier: Modifier, onPick: (String) -> Unit) {
    val col = Color(SurveyPrepDraw.argb(list.colour)); val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(Color(0xE6000000)).border(1.5.dp, col, shape)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }   // a tap inside never falls through to the photo
        .padding(6.dp)) {
        Text(list.title, color = SP_KIND_HEAD, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (pair in list.options.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (o in pair) {
                        val kindShape = RoundedCornerShape(8.dp)
                        Box(Modifier.weight(1f).height(36.dp).clip(kindShape)
                            .background(if (o.on) lerpColour(SP_TILE, col, 0.35f) else SP_TILE)
                            .let { if (o.on) it.border(1.5.dp, col, kindShape) else it }
                            .clickable(role = Role.Button) { onPick(o.id) }
                            .semantics { selected = o.on }
                            .padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            Text(o.label, color = Color(0xFFECEEE8), fontSize = 12.sp, lineHeight = 14.sp,
                                fontWeight = if (o.on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(2 - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * THE TOOL CHIP over the top-left of the photo while a type is on (sp.js 1454, v42.css .toolchip): "Placing Door
 * · tap the photo" on black at 82 %, a 1.5 dp ring in the type's colour, and ✕ -- back to Select. Hidden with
 * Select on. It takes no touch of its own except ✕, so a tap under it still reaches the photo.
 * With Tape or Line on (v52 slice 9) it says what the tool does -- live while a drag is pulled ("↔ along the face ·
 * 1234 mm") -- with the amber [caution] under it: "Only things on this surface measure correctly." (sp.js .caut).
 * With Chain on (v52 slice 11) it counts the points ("Chain · 2 points · tap points along the surface, double-tap or ✓
 * to end"), and from the second point a green ✓ ([onDone], sp.html data-kdone "End the chain") ends the chain.
 *
 * ITS SECOND HALF, "· as Client wish" (port 62 slice L4; the prototype's asChipHTML, index61c2.html 2860, CSS 1071 and
 * 1280): with a type on, [text] ends in what a tap places the mark AS, from [asFrom] on (SurveyPrepPalette.Chip; -1:
 * none) -- drawn bold, in the same run of words, so it wraps with them. Where the phase fixes it, it is plain words
 * with nothing to pick; while the quote stage is unread ([cycles]) it is a button, underlined, and
 * a press that lands on those words -- and only on them -- cycles it ([onAs]); every other press on the chip's words
 * is still the photo's. [spoken] is what a screen reader is told in place of [text] (each button has its own label).
 *
 * ITS KIND BUTTON, "Wardrobe ▾" (port 62 slice L6; the prototype's t53subBtn, index61c2.html 6635-6636, CSS 996): for a
 * type that has sub-kinds on the surface the chip names the kind a tap places, in [text] from [kindFrom] up to [kindTo]
 * (SurveyPrepPalette.Chip; -1: none) -- bold and underlined, a button as the second half's is: a press on those words
 * opens or shuts the list of kinds ([onKind]). [kindLabel] is what a screen reader calls it ("Kind: Wardrobe — tap to
 * change").
 */
@Composable
internal fun SpToolChip(text: String, colour: Int, modifier: Modifier, caution: String? = null, onDone: (() -> Unit)? = null,
                        asFrom: Int = -1, cycles: Boolean = false, spoken: String? = null, onAs: (() -> Unit)? = null,
                        kindFrom: Int = -1, kindTo: Int = -1, kindLabel: String? = null, onKind: (() -> Unit)? = null,
                        onClose: () -> Unit) {
    val tx = LocalTx.current
    val col = Color(SurveyPrepDraw.argb(colour)); val shape = RoundedCornerShape(16.dp)
    val from = if (asFrom in 0..text.length) asFrom else -1
    // the kind button's words: inside the text, and before the second half
    val kindOk = kindFrom >= 0 && kindTo > kindFrom && kindTo <= text.length && (from < 0 || kindTo <= from)
    val k0 = if (kindOk) kindFrom else -1
    val k1 = if (kindOk) kindTo else -1
    val words: AnnotatedString = if (from < 0 && k0 < 0) AnnotatedString(text) else buildAnnotatedString {
        val head = if (k0 < 0) 0 else k1
        if (k0 >= 0) {
            append(text.substring(0, k0))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) { append(text.substring(k0, k1)) }
        }
        append(text.substring(head, if (from < 0) text.length else from))
        if (from >= 0) withStyle(SpanStyle(fontWeight = FontWeight.Bold, textDecoration = if (cycles) TextDecoration.Underline else null)) {
            append(text.substring(from)) }
    }
    // the words as last laid out, for telling a press on a button's words from one on the rest: written by the layout,
    // read only by the press, so it recomposes nothing
    val laid = remember { arrayOfNulls<TextLayoutResult>(1) }
    val onAsS by rememberUpdatedState(onAs)
    val onKindS by rememberUpdatedState(onKind)
    val asButton = cycles && from >= 0 && onAs != null
    val kindButton = k0 >= 0 && onKind != null
    Row(modifier.heightIn(min = 32.dp).clip(shape).background(Color(0xD0000000)).border(1.5.dp, col, shape).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f, fill = false).padding(vertical = 4.dp)) {
            Text(words, color = Color.White, fontSize = 12.sp, lineHeight = 15.sp, maxLines = if (from < 0 && k0 < 0) 2 else 3, overflow = TextOverflow.Ellipsis,
                onTextLayout = { laid[0] = it },
                modifier = Modifier
                    .let { m -> if (spoken == null) m else m.clearAndSetSemantics {
                        contentDescription = spoken
                        // one press for a screen reader: the kind's list where the chip has a kind, else the cycling second half
                        if (kindButton) onClick(label = kindLabel) { onKindS?.invoke(); true }
                        else if (asButton) onClick { onAsS?.invoke(); true }
                    } }
                    .let { m -> if (!asButton && !kindButton) m else m.pointerInput(from, k0, k1, asButton, kindButton) {
                        // as the step strip's own touch area takes a press (routeToStep): a press that is not on a
                        // button's words is left unconsumed, and the photo under the chip takes it
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val lay = laid[0] ?: return@awaitEachGesture
                            val at = lay.getOffsetForPosition(down.position)
                            val onKindWords = kindButton && at >= k0 && at < k1
                            val onAsWords = asButton && at >= from
                            if (!onKindWords && !onAsWords) return@awaitEachGesture
                            down.consume()
                            do {
                                val ev = awaitPointerEvent()
                                ev.changes.forEach { it.consume() }
                            } while (ev.changes.any { it.pressed })
                            if (onKindWords) onKindS?.invoke() else onAsS?.invoke()
                        }
                    } })
            if (caution != null) Text(caution, color = SP_CAUT, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2)
        }
        if (onDone != null) Box(Modifier.size(32.dp).clip(shape).clickable { onDone() }
            .semantics { contentDescription = SurveyChain.doneLabel(tx); role = Role.Button }, contentAlignment = Alignment.Center) {
            Text("✓", color = SP_DONE, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold) // text:value glyph
        }
        Box(Modifier.size(32.dp).clip(shape).clickable { onClose() }.semantics { contentDescription = tx.sp_aria_back_select },
            contentAlignment = Alignment.Center) {
            Text("✕", color = Color.White, fontSize = 15.sp, lineHeight = 18.sp) // text:value glyph
        }
    }
}

/**
 * THE PHASE BAND (port 62 slice L4; the prototype's P54 band, index61c2.html spPre 4218-4224 and CSS 1260-1270): one
 * 20 dp line that says which phase the open capture's project is in -- five 8 x 3 dp pips, lit up to the phase (all
 * five at Client approved, none while unread), the phase's number and name bold in gold ("2 · Wish list"), then its
 * words in the muted grey, cut with an ellipsis when the line is short ("· every mark you place is a client wish");
 * unread, the words alone in amber ("Phase not read yet — S5 decides when online"). It is why a tool is not there, so
 * it is always on screen; it is never a control -- the phase moves on the project screen -- and takes no touch.
 * In portrait it is survey prep's first line, over the bar (6 dp inset); in landscape ([land]) it lies over the foot of
 * the left column -- the photo, the list or the drawing -- on black at 72 %, its lower corners the photo's 12 dp, 10 dp
 * inset, so the right-hand column loses no height. What it says is PhaseTools.band, tested in :pano.
 */
@Composable
internal fun SpPhaseBand(band: PhaseTools.Band, land: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(20.dp)
        .let { if (land) it.clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)).background(SP_BAND_BG) else it }
        .clearAndSetSemantics { contentDescription = band.label }
        .padding(horizontal = if (land) 10.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 0 until Phases.N) Box(Modifier.size(8.dp, 3.dp).clip(RoundedCornerShape(2.dp))
                .background(if (i < band.lit) SP_SELECT else SP_BAND_DIM))
        }
        if (band.head.isNotEmpty()) Text(band.head, color = SP_SELECT, fontSize = 11.sp, lineHeight = 20.sp, letterSpacing = 0.3.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        if (band.rest.isNotEmpty()) Text(band.rest, color = if (band.unread) SP_CAUT else SP_BAND_FG, fontSize = 11.sp, lineHeight = 20.sp,
            letterSpacing = 0.3.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

private fun lerpColour(a: Color, b: Color, t: Float) =
    Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)

/** Tape (v52 slice 9, sp.js tapeIcon): its case, the reel in it, and the tongue pulled out with its hook. */
private fun DrawScope.drawTapeIcon(c: Color) {
    val k = size.width / 24f; val sw = Stroke(width = 2f * k)
    drawRoundRect(c, Offset(2f * k, 5f * k), Size(13f * k, 14f * k), CornerRadius(3f * k, 3f * k), style = sw)
    drawCircle(c, 3f * k, Offset(8.5f * k, 12f * k), style = sw)
    drawRect(c, Offset(14f * k, 15f * k), Size(8f * k, 4f * k))
    drawRect(c, Offset(21f * k, 13f * k), Size(2f * k, 6f * k))
    for (x in listOf(16f, 18.5f)) drawRect(SP_INK, Offset(x * k, 15f * k), Size(1f * k, 2f * k))
}

/** Line (v52 slice 9, sp.js lineIcon): a diagonal with an arrow head at each end -- the v46 ruler is gone. */
private fun DrawScope.drawLineIcon(c: Color) {
    val k = size.width / 24f
    drawLine(c, Offset(5.5f * k, 18.5f * k), Offset(18.5f * k, 5.5f * k), 2f * k)
    fun hd(x: Float, y: Float, ux: Float, uy: Float) = drawPath(Path().apply {
        moveTo(x * k, y * k); lineTo((x - ux * 6 - uy * 3) * k, (y - uy * 6 + ux * 3) * k)
        lineTo((x - ux * 6 + uy * 3) * k, (y - uy * 6 - ux * 3) * k); close() }, c)
    val r = 0.70710677f
    hd(20f, 4f, r, -r); hd(4f, 20f, -r, r)
}

/** Chain (v52 slice 11, sp.js chainIcon): a line across with a tick at each end and one between -- a dimension chain. */
private fun DrawScope.drawChainIcon(c: Color) {
    val k = size.width / 24f; val w = 2f * k
    drawLine(c, Offset(2f * k, 12f * k), Offset(22f * k, 12f * k), w)
    for (x in listOf(2f, 10f, 22f)) drawLine(c, Offset(x * k, 7f * k), Offset(x * k, 17f * k), w)
}

private val SP_SELECT = Color(0xFFE0B040)
/** The lit Delete cell of the toolbar: the delete ink ([DeleteGuard.INK]), red and apart. */
private val SP_BAR_DEL = Color(SurveyPrepDraw.argb(DeleteGuard.INK))
private val SP_SHEET_MORE = Color(0xFF1E211B)
private val SP_TILE = Color(0xFF2A2D25)
/** The tape icon's ink, and the chip's amber caution line (sp.js .caut). */
private val SP_INK = Color(0xFF14160F)
private val SP_CAUT = Color(0xFFFFC46B)
/** The phase band (phase54.css .p54band): its words #9AA096, an unlit pip #555A50, and in landscape black at 72 % behind it. */
private val SP_BAND_FG = Color(0xFF9AA096)
private val SP_BAND_DIM = Color(0xFF555A50)
private val SP_BAND_BG = Color(0xB8000000)
/** The list of kinds' title (trades53.css .t53sh: #B9BCB2). */
private val SP_KIND_HEAD = Color(0xFFB9BCB2)
/** The chain chip's ✓ (v42.css .toolchip button[data-kdone]: #7dff8a, bold). */
private val SP_DONE = Color(0xFF7DFF8A)

/** One mark type's icon, by its NAME (letters repeat across surfaces: C is a column everywhere, B a beam). */
private fun DrawScope.drawMarkIcon(name: String, c: Color) {
    val w = size.width; val h = size.height; val sw = w * 0.09f
    val line = Stroke(width = sw)
    when (name) {
        "Window" -> {
            drawRect(c, Offset(w * .12f, h * .12f), Size(w * .76f, h * .76f), style = line)
            drawLine(c, Offset(w * .5f, h * .12f), Offset(w * .5f, h * .88f), sw)
            drawLine(c, Offset(w * .12f, h * .5f), Offset(w * .88f, h * .5f), sw)
        }
        "Door" -> {
            drawRect(c, Offset(w * .28f, h * .06f), Size(w * .44f, h * .88f), style = line)
            drawCircle(c, w * .06f, Offset(w * .62f, h * .52f))
        }
        "Niche" -> {
            drawArc(c, 180f, 180f, false, Offset(w * .2f, h * .1f), Size(w * .6f, h * .6f), style = line)
            drawLine(c, Offset(w * .2f, h * .4f), Offset(w * .2f, h * .92f), sw)
            drawLine(c, Offset(w * .8f, h * .4f), Offset(w * .8f, h * .92f), sw)
        }
        "Loft" -> {
            drawRect(c, Offset(w * .1f, h * .1f), Size(w * .8f, h * .8f), style = line)
            drawRect(c, Offset(w * .1f, h * .1f), Size(w * .8f, h * .28f))
        }
        "Column" -> drawRect(c, Offset(w * .36f, h * .05f), Size(w * .28f, h * .9f))
        "Beam" -> drawRect(c, Offset(w * .05f, h * .36f), Size(w * .9f, h * .28f))
        "Opening" -> drawRect(c, Offset(w * .14f, h * .1f), Size(w * .72f, h * .8f),
            style = Stroke(width = sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * .12f, w * .08f), 0f)))
        "Electric point" -> {
            drawCircle(c, w * .4f, Offset(w * .5f, h * .5f), style = line)
            drawCircle(c, w * .07f, Offset(w * .36f, h * .5f))
            drawCircle(c, w * .07f, Offset(w * .64f, h * .5f))
        }
        // v40: a bulb -- its glass, then the cap in three bands
        "Bulb point" -> {
            drawArc(c, 140.4f, 259.2f, false, Offset(w * .24f, h * .38f - w * .26f), Size(w * .52f, w * .52f), style = line)
            drawRect(c, Offset(w * .36f, h * .62f), Size(w * .28f, h * .1f))
            drawRect(c, Offset(w * .38f, h * .76f), Size(w * .24f, h * .08f))
            drawRect(c, Offset(w * .43f, h * .87f), Size(w * .14f, h * .06f))
        }
        // v52: a plate with two switches
        "Switch plate" -> {
            drawRect(c, Offset(w * .08f, h * .28f), Size(w * .84f, h * .44f), style = line)
            drawRect(c, Offset(w * .26f, h * .38f), Size(w * .14f, h * .24f))
            drawRect(c, Offset(w * .6f, h * .38f), Size(w * .14f, h * .24f))
        }
        // v52: three blades round a hub
        "Fan" -> {
            drawCircle(c, w * .08f, Offset(w * .5f, h * .5f))
            for (i in 0 until 3) rotate(-90f + 120f * i, Offset(w * .5f, h * .5f)) {
                drawOval(c, Offset(w * .5f + w * .24f - w * .2f, h * .5f - h * .08f), Size(w * .4f, h * .16f))
            }
        }
        "Step" -> {
            drawRect(c, Offset(w * .08f, h * .58f), Size(w * .84f, h * .32f))
            drawRect(c, Offset(w * .46f, h * .18f), Size(w * .46f, h * .4f))
        }
        "Other" -> for (i in 0 until 3) drawCircle(c, w * .08f, Offset(w * (.22f + .28f * i), h * .5f))
        else -> if (!drawNewIcon(name, c)) drawCircle(c, w * .3f, Offset(w * .5f, h * .5f), style = line)
    }
}

/**
 * THE TEN NEW TYPES' ICONS (port 62 slice L6; the prototype's T53.icon, index61c2.html 2649-2667), by the type's NAME
 * as the twelve above: each drawn on the prototype's 24 x 24 grid, scaled to the slot's or the tile's size, in the
 * type's colour, round caps and joins. False: [name] is not one of the ten. A curve the prototype draws as a quadratic
 * is drawn as the same curve by its cubic.
 */
private fun DrawScope.drawNewIcon(name: String, c: Color): Boolean {
    val k = size.width / 24f
    fun at(x: Float, y: Float) = Offset(x * k, y * k)
    fun pen(w: Float) = Stroke(width = w * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun seg(x1: Float, y1: Float, x2: Float, y2: Float, w: Float) = drawLine(c, at(x1, y1), at(x2, y2), strokeWidth = w * k, cap = StrokeCap.Round)
    /** A quadratic from the path's last point (x0, y0) through the control (cx, cy) to (x, y), as its cubic. */
    fun Path.quad(x0: Float, y0: Float, cx: Float, cy: Float, x: Float, y: Float) =
        cubicTo((x0 + 2f * (cx - x0) / 3f) * k, (y0 + 2f * (cy - y0) / 3f) * k, (x + 2f * (cx - x) / 3f) * k, (y + 2f * (cy - y) / 3f) * k, x * k, y * k)
    when (name) {
        // the pin: a white disc, an ink ring, a pencil across it
        "Note" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawCircle(c, 9f * k, at(12f, 12f))
            drawCircle(SP_INK, 9f * k, at(12f, 12f), style = Stroke(width = 2f * k))
            rotate(-45f, at(12f, 12f)) {
                drawRect(SP_INK, at(7f, 10.4f), Size(8f * k, 3.2f * k))
                drawPath(Path().apply { moveTo(15f * k, 10.4f * k); lineTo(18f * k, 12f * k); lineTo(15f * k, 13.6f * k); close() }, SP_INK)
            }
        }
        // a grill: a frame, three bars and a rail
        "Grill" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawRect(c, at(3f, 3f), Size(18f * k, 18f * k), style = pen(1.8f))
            for (x in listOf(7.5f, 12f, 16.5f)) seg(x, 3f, x, 21f, 1.8f)
            seg(3f, 12f, 21f, 12f, 1.8f)
        }
        // a split unit: its body, its louvre, three streams of air
        "AC unit" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawRoundRect(c, at(2f, 5f), Size(20f * k, 9f * k), CornerRadius(2.5f * k, 2.5f * k), style = pen(2f))
            seg(5f, 11f, 19f, 11f, 2f)
            for (x in listOf(7f, 12f, 17f)) drawPath(Path().apply { moveTo(x * k, 16f * k); quad(x, 16f, x - 2f, 18.5f, x, 21f) }, c, style = pen(1.6f))
        }
        // a ceiling drop: the slab, two drops, the void between them dashed
        "Ceiling drop" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            seg(2f, 4f, 22f, 4f, 2f)
            drawRect(c, at(2f, 4f), Size(7f * k, 9f * k))
            drawRect(c, at(15f, 4f), Size(7f * k, 9f * k))
            drawLine(c, at(9f, 9f), at(15f, 9f), strokeWidth = 1.4f * k, cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * k, 2f * k), 0f))
        }
        // a tap and its drop
        "Plumbing point" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            seg(12f, 3f, 12f, 9f, 2.2f); seg(5f, 9f, 19f, 9f, 2.2f); seg(19f, 9f, 19f, 13f, 2.2f)
            drawPath(Path().apply { moveTo(12f * k, 14f * k); quad(12f, 14f, 8.5f, 18.5f, 12f, 21f); quad(12f, 21f, 15.5f, 18.5f, 12f, 14f); close() }, c)
        }
        // a track and four folds of curtain
        "Curtain track" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            seg(2f, 4f, 22f, 4f, 2.2f)
            for (i in 0 until 4) {
                val x = 4f + i * 4.6f
                drawPath(Path().apply { moveTo(x * k, 4f * k); cubicTo((x + 2.4f) * k, 10f * k, (x - 1.4f) * k, 15f * k, (x + 1f) * k, 21f * k) }, c, style = pen(1.6f))
            }
        }
        // a two-door wardrobe
        "Carpentry unit" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawRect(c, at(4f, 2f), Size(16f * k, 20f * k), style = pen(1.9f))
            seg(12f, 2f, 12f, 22f, 1.9f)
            drawRect(c, at(9f, 10f), Size(1.8f * k, 4f * k))
            drawRect(c, at(13.2f, 10f), Size(1.8f * k, 4f * k))
        }
        // a point and its signal: two arcs above, two below
        "Low-voltage point" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawCircle(c, 3f * k, at(12f, 12f))
            for (r in listOf(6f, 9.5f)) {
                drawArc(c, -144f, 108f, false, at(12f - r, 12f - r), Size(2f * r * k, 2f * r * k), style = pen(2f))
                drawArc(c, 36f, 108f, false, at(12f - r, 12f - r), Size(2f * r * k, 2f * r * k), style = pen(2f))
            }
        }
        // a basin and its tap
        "Sanitary ware" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawPath(Path().apply { moveTo(3f * k, 9f * k); lineTo(21f * k, 9f * k); quad(21f, 9f, 20f, 19f, 12f, 19f); quad(12f, 19f, 4f, 19f, 3f, 9f); close() }, c, style = pen(2f))
            seg(12f, 3f, 12f, 6.5f, 2f); seg(9f, 3.5f, 15f, 3.5f, 2f)
        }
        // a crack
        "Defect" -> { // text:value identity: the type's name, the key of its icon (shown through Masters.type)
            drawPath(Path().apply { moveTo(9f * k, 2f * k); lineTo(13f * k, 8f * k); lineTo(8f * k, 12f * k); lineTo(14f * k, 17f * k); lineTo(11f * k, 22f * k) }, c, style = pen(2f))
            seg(13f, 8f, 18f, 10f, 2f)
        }
        else -> return false
    }
    return true
}

package com.malletcrafts.interiorestimate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import com.malletcrafts.interiorestimate.pano.Layers
import com.malletcrafts.interiorestimate.pano.MarkColours
import com.malletcrafts.interiorestimate.pano.MarkDims
import com.malletcrafts.interiorestimate.pano.MarkSheet
import com.malletcrafts.interiorestimate.pano.PhaseTools
import com.malletcrafts.interiorestimate.pano.Phases
import com.malletcrafts.interiorestimate.pano.PlusBar
import com.malletcrafts.interiorestimate.pano.SurveyChain
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.SurveyPrepEdit
import com.malletcrafts.interiorestimate.pano.SurveyPrepPalette
import com.malletcrafts.interiorestimate.pano.ToolBar
import com.malletcrafts.interiorestimate.pano.WishTypes
import com.malletcrafts.interiorestimate.pano.i18n.Masters
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import kotlinx.coroutines.launch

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
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026, on the static pictures: "Yes, this layout"; its order and its Tools
 * cell, 3 Dec 2026, on the next pictures: "Yes, build this"). It stands where the + row stood and takes over from the
 * grip on the photo's bottom edge and from the slide-up panel's row of acts. Left to right, each an icon with a WORD
 * under it: Add (+) and the type used last ([last]; the first opens the strip of every mark type and the Line,
 * SpPlusStrip, and is lit while that is open ([plusOpen]); the second arms the type again with one tap and is tinted and
 * outlined while it is the one armed), Undo, Redo, `▸` where a figure is still unread, Tools (an arrow, up; down and lit
 * while the second row, SpToolRow2, is open -- [rowOpen]), a thin divider, and the bin, last and alone: after the
 * divider and apart from everything pressed often. It is red only when one tap removes the picked item ([delete]), grey
 * and silent with nothing picked, grey and answering with its reason when the model keeps the picked item. Where the
 * phase places nothing new ([canAdd] false: Estimation, Client approved) Add and the last type are grey and take no tap;
 * the rest of the bar is as everywhere. THE BAR HAS NO HANDLE: the thin one on its top edge was "not easy to pull"
 * (Amit, 2 Dec 2026), and the Tools cell, a cell like any other, is the one way to the second row. In landscape the bar
 * is a COLUMN at the far right and has no `▸` cell. No cell is under PlusBar.HANDLE_DP wide and no word wraps. What the
 * bar lists, measures and greys is ToolBar's, tested in :pano. The colour of a mark type has no cell here: it is
 * changed from the Colour cell of the second row (SpToolRow2; 13 Dec 2026).
 */
@Composable
internal fun SpToolBar(s: String, tool: String, land: Boolean, last: String, next: SurveyPrepPalette.NextSlot,
                       canAdd: Boolean, canUndo: Boolean, canRedo: Boolean, delete: ToolBar.DeleteState, rowOpen: Boolean,
                       plusOpen: Boolean, onItem: (String) -> Unit) {
    val items = ToolBar.items(next.shown && !land)
    if (land) Column(Modifier.width(ToolBar.LAND_WIDTH_DP.dp).fillMaxHeight().background(SP_SHEET_MORE),
        verticalArrangement = Arrangement.Center) {
        for (item in items) {
            if (item == ToolBar.DIVIDER_BEFORE) Box(Modifier.fillMaxWidth().height(ToolBar.DIVIDER_DP.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(1.dp).background(SP_BAND_DIM))
            }
            SpBarCell(item, s, tool, last, next, ToolBar.lit(item, canUndo, canRedo, delete, canAdd), delete,
                rowOpen, plusOpen, Modifier.fillMaxWidth().height(ToolBar.LAND_CELL_DP.dp), onItem)
        }
    } else Row(Modifier.fillMaxWidth().height(ToolBar.ROW_DP.dp).background(SP_SHEET_MORE).padding(horizontal = ToolBar.SIDE_DP.dp)) {
        for (item in items) {
            if (item == ToolBar.DIVIDER_BEFORE) Box(Modifier.width(ToolBar.DIVIDER_DP.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 8.dp).background(SP_BAND_DIM))
            }
            SpBarCell(item, s, tool, last, next, ToolBar.lit(item, canUndo, canRedo, delete, canAdd), delete,
                rowOpen, plusOpen, Modifier.weight(1f).fillMaxHeight(), onItem)
        }
    }
}

/** A touch area that draws nothing and says nothing: a tap on it is [onTap]. It widens a control whose drawn size stays
 *  as it is (the top bar's Save in landscape); the control keeps its own name, its own ripple and its own state. */
@Composable
internal fun SpTapReach(modifier: Modifier, onTap: () -> Unit) {
    val go by rememberUpdatedState(onTap)
    Box(modifier.pointerInput(Unit) { detectTapGestures { go() } })
}

/** One cell of the bar: its icon and its word. [lit] false is grey; a grey Delete that the model guards still takes the
 *  tap, to say why. The WHOLE cell takes the finger; what is drawn lit -- the + while the strip is open ([plusOpen]),
 *  the Tools cell while the second row is ([rowOpen]), the last type while it is the one armed -- is a rounded box set
 *  a little inside it. */
@Composable
private fun SpBarCell(item: String, s: String, tool: String, last: String, next: SurveyPrepPalette.NextSlot, lit: Boolean,
                      delete: ToolBar.DeleteState, rowOpen: Boolean, plusOpen: Boolean, modifier: Modifier, onItem: (String) -> Unit) {
    val tx = LocalTx.current
    val col = Color(SurveyPrepDraw.argb(PlusBar.colour(s, last)))
    val on = item == ToolBar.LAST && lit && PlusBar.on(tool, last)
    val open = (item == ToolBar.TOOLS && rowOpen) || (item == ToolBar.ADD && lit && plusOpen)
    val ink = when {
        !lit -> SP_BAND_DIM
        item == ToolBar.ADD || item == ToolBar.NEXT -> SP_SELECT
        item == ToolBar.TOOLS && rowOpen -> SP_SELECT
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
        ToolBar.TOOLS -> tx.sp_bar_tools
        else -> tx.common_delete
    }
    val said = when (item) {
        ToolBar.ADD -> tx.sp_plus_aria_add
        ToolBar.LAST -> PlusBar.aria(tx, s, last)
        ToolBar.NEXT -> next.label ?: word          // the count of unread figures is in its description alone
        ToolBar.TOOLS -> if (rowOpen) tx.sp_bar_aria_hide_tools else tx.sp_bar_aria_more_tools
        else -> word
    }
    val takes = when (item) {
        ToolBar.ADD, ToolBar.LAST, ToolBar.UNDO, ToolBar.REDO -> lit
        ToolBar.DELETE -> delete != ToolBar.DeleteState.NONE
        else -> true
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clickable(enabled = takes) { onItem(item) }
            .semantics {
                if (item == ToolBar.LAST) selected = on
                if (item == ToolBar.TOOLS) selected = rowOpen
                if (item == ToolBar.ADD) selected = plusOpen
                contentDescription = said; role = Role.Button
            }
            .padding(horizontal = 1.dp, vertical = 3.dp).clip(shape)
            .background(if (on) lerpColour(SP_TILE, col, 0.30f) else if (open) SP_TILE else Color.Transparent)
            .then(if (on) Modifier.border(1.5.dp, col, shape) else if (open) Modifier.border(1.dp, SP_STRIP_HAIR, shape) else Modifier),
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
                        else -> drawMarkIcon(PlusBar.tile(s, last).let { it.wish ?: it.type.name }, c)   // a wish type's own icon (§37)
                    }
                }
                ToolBar.UNDO -> Text("↶", color = ink, fontSize = 21.sp, lineHeight = 24.sp, maxLines = 1) // text:value glyph
                ToolBar.REDO -> Text("↷", color = ink, fontSize = 21.sp, lineHeight = 24.sp, maxLines = 1) // text:value glyph
                ToolBar.NEXT -> Text(SurveyPrepPalette.NEXT_GLYPH, color = ink, fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                ToolBar.TOOLS -> Canvas(Modifier.size(22.dp)) { drawToolsIcon(rowOpen, ink) }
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
 * THE SECOND ROW, opened by the bar's Tools cell: Lock · Duplicate · Fine move · Four corners (or Rectangle) · Lock all ·
 * Details · Colour · More -- always these cells in this order, in equal cells, so nothing moves under the finger; under
 * Layers Details is not one of them and the row is seven (18 Dec 2026, DESIGN-imagemeter §37); a cell the picked item
 * has no use for is grey (ToolBar.second). Colour is a swatch in the colour in force of the picked
 * mark's type and opens the sheet of colours (SpColourSheet; Amit, 13 Dec 2026: "Every mark of that type"). More is the
 * last, after a hairline, and opens the menu. A label may stand on two lines. The row lies over the photo's foot (a
 * second column left of the bar in landscape, which has room for seven cells and is drawn without Colour:
 * ToolBar.drawn), and a tap inside it never falls through to the photo, a grey cell's included.
 */
@Composable
internal fun SpToolRow2(slots: List<ToolBar.Slot>, land: Boolean, modifier: Modifier, onSlot: (ToolBar.Slot) -> Unit) {
    val quiet = remember { MutableInteractionSource() }
    val cells = ToolBar.drawn(slots, land)   // every cell upright; the column of landscape has no Colour cell
    if (land) Column(modifier.width(ToolBar.LAND_ROW2_WIDTH_DP.dp).background(SP_SHEET_MORE)
        .clickable(interactionSource = quiet, indication = null) { }) {   // a tap inside never falls through
        for (slot in cells) SpRow2Cell(slot, Modifier.fillMaxWidth().height(ToolBar.LAND_ROW2_CELL_DP.dp), onSlot)
    } else Row(modifier.fillMaxWidth().height(ToolBar.ROW2_ROW_DP.dp).background(SP_SHEET_MORE)
        .clickable(interactionSource = quiet, indication = null) { }) {   // a tap inside never falls through
        for (slot in cells) {
            if (slot.id == ToolBar.MORE) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(SP_BAND_DIM))
            SpRow2Cell(slot, Modifier.weight(1f).fillMaxHeight(), onSlot)
        }
    }
}

@Composable
private fun SpRow2Cell(slot: ToolBar.Slot, modifier: Modifier, onSlot: (ToolBar.Slot) -> Unit) {
    val ink = if (slot.on) Color.White else SP_BAND_DIM
    Column(
        modifier.clickable(enabled = slot.on) { onSlot(slot) }
            .semantics { contentDescription = slot.aria; role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(22.dp)) {
            // the Colour cell: a swatch in the colour in force of the picked mark's type; grey, the dim outline alone
            if (slot.id == ToolBar.COLOUR) drawSwatch(slot.colour?.let { Color(SurveyPrepDraw.argb(it)) }, ink)
            else drawBarIcon(slot.id, ink)
        }
        Spacer(Modifier.height(2.dp))
        // one line where it fits, two where it does not: "Fine move" and "Four corners" break at their space
        Text(slot.text, color = ink, fontSize = 10.sp, lineHeight = 11.sp, letterSpacing = (-0.2).sp, fontWeight = FontWeight.Medium,
            maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Clip)
    }
}

/** The bar's own icons, drawn on a 24-unit grid like the mark types' beside them: the bin, and those of the second
 *  row -- its six, and the three dots of More, which any id with no drawing gets. */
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

/** The Tools cell's arrow, on the same 24-unit grid: a filled triangle, its point UP while the second row is shut (the
 *  row opens upward) and DOWN while it is [open]. */
private fun DrawScope.drawToolsIcon(open: Boolean, c: Color) {
    val k = size.width / 24f
    val tip = if (open) 17f else 7f
    val base = if (open) 7f else 17f
    drawPath(Path().apply { moveTo(12f * k, tip * k); lineTo(19f * k, base * k); lineTo(5f * k, base * k); close() }, c)
}

/** The Colour cell's swatch, on the same 24-unit grid: a rounded square filled with [fill] -- the colour in force of the
 *  picked mark's type -- inside an outline in the cell's ink [c]; with no [fill] (the cell is grey) the outline alone. */
private fun DrawScope.drawSwatch(fill: Color?, c: Color) {
    val k = size.width / 24f
    val at = Offset(2f * k, 2f * k)
    val box = Size(20f * k, 20f * k)
    val round = CornerRadius(5f * k)
    if (fill != null) drawRoundRect(fill, topLeft = at, size = box, cornerRadius = round)
    drawRoundRect(c, topLeft = at, size = box, cornerRadius = round, style = Stroke(2f * k))
}

/** The hairline of the strip, of the colour sheet and of a lit cell of the bar: between two trades, round the + and the
 *  Tools cell while they are open, round the sheet of colours, and the dots that are not lit. */
private val SP_STRIP_HAIR = Color(0xFF4A4F44)

/**
 * THE + STRIP (Amit, 2 Dec 2026, with 0.3.367 on his phone: "Icon strip above bar"; the pictures, 3 Dec 2026: "Yes,
 * build this"). It stands just above the bar while the + is on -- no title and no scrim, so the photo and its figures
 * stay in sight. A tap on a tile is [onPick]: it arms that type and closes the strip.
 *
 * MARK TYPES BY TRADE, TRADE TABS ON THE STRIP (Amit, 18 Dec 2026, with 0.3.396 on his phone: "so mark type should be
 * classified by trade and not by layer"; "Trade tabs on + strip"; the pictures t1-t2 of
 * `docs/s2-proposals/2026-12-18-trades/`: "Yes, build this"; DESIGN-imagemeter §37). ONE LIST in every layer, trade by
 * trade ([PlusBar.groups]): a ROW OF TABS, each a trade's dot and short name, over TWO ROWS of tiles that move together
 * on one sideways swipe, a divider between two trades. A tab brings its trade's block in, [PlusBar.PEEK_DP] short of the
 * left edge so that the block before it shows; a swipe moves the lit tab ([PlusBar.tabAt]) and the row of tabs follows
 * it. The strip opens on the block of [last], whose tile is the only one tinted and outlined; the tile on now ([armed],
 * else [tool]: [PlusBar.keyOf]) is the one a screen reader hears as selected. A fade at an edge says there is more that
 * way. Which tiles, in which block, where each block starts and which tab is lit are PlusBar's, tested in :pano; this
 * only draws them. The wish types' own strip with its switch (16 Dec 2026, §35) is gone.
 */
@Composable
internal fun SpPlusStrip(s: String, tool: String, last: String, modifier: Modifier, onPick: (String) -> Unit,
                         armed: String? = null) {
    val tx = LocalTx.current
    val groups = PlusBar.groups(tx, s)
    val starts = PlusBar.starts(groups.map { it.size })
    val on = PlusBar.keyOf(tool, armed)
    val quiet = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var tapped by remember(s) { mutableStateOf<Int?>(null) }
    val tabX = remember(s) { mutableStateListOf(*Array(groups.size) { -1 }) }   // where each tab stands in its row, px
    val tabScroll = rememberScrollState()
    BoxWithConstraints(modifier.height(PlusBar.STRIP_DP.dp).background(SP_SHEET_MORE)
        .clickable(interactionSource = quiet, indication = null) { }) {   // a tap between two tiles never falls through
        val most = PlusBar.contentDp(groups.map { it.size }) - maxWidth.value.toInt()
        fun px(d: Int) = with(density) { d.dp.roundToPx() }
        val scroll = remember(s) { ScrollState(px(PlusBar.scrollTo(starts, PlusBar.groupOf(groups, last), most))) }
        val lit = PlusBar.tabAt(starts, with(density) { scroll.value.toDp() }.value.toInt(), most, tapped)
        val litX = tabX.getOrElse(lit) { -1 }
        LaunchedEffect(lit, litX) { if (litX >= 0) tabScroll.animateScrollTo(maxOf(0, litX - px(PlusBar.PEEK_DP))) }
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(start = PlusBar.STRIP_SIDE_DP.dp, end = PlusBar.STRIP_SIDE_DP.dp, top = PlusBar.STRIP_TOP_DP.dp)
                .fillMaxWidth().height(PlusBar.TAB_DP.dp)) {
                Row(Modifier.horizontalScroll(tabScroll), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEachIndexed { i, g ->
                        SpStripTab(g.label, Color(SurveyPrepDraw.argb(g.dot)), i == lit, Modifier.onGloballyPositioned { c ->
                            val x = c.positionInParent().x.toInt()
                            if (i < tabX.size && tabX[i] != x) tabX[i] = x
                        }) {
                            tapped = i
                            scope.launch { scroll.animateScrollTo(px(PlusBar.scrollTo(starts, i, most))) }
                        }
                    }
                }
                // more tabs to the right: the last in sight fade out; nothing here takes the finger
                if (tabScroll.value < tabScroll.maxValue) Box(Modifier.align(Alignment.CenterEnd).width(20.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(SP_SHEET_MORE.copy(alpha = 0f), SP_SHEET_MORE))))
            }
            Spacer(Modifier.height(PlusBar.TAB_GAP_DP.dp))
            Box(Modifier.fillMaxWidth().height((2 * PlusBar.TILE_H_DP).dp)) {
                Row(Modifier.horizontalScroll(scroll).padding(horizontal = PlusBar.STRIP_SIDE_DP.dp)) {
                    groups.forEachIndexed { i, group ->
                        if (i > 0) Box(Modifier.width(PlusBar.GROUP_GAP_DP.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(2.dp, 90.dp).background(Color(0xFF6A7062)))
                        }
                        val cols = PlusBar.cols(group.size)
                        Column {
                            for (r in 0..1) Row(Modifier.height(PlusBar.TILE_H_DP.dp)) {
                                for (key in group.keys.drop(r * cols).take(cols)) SpStripKey(s, key, on, last, onPick)
                            }
                        }
                    }
                }
                // tiles out of sight at an edge: the ones there fade out; nothing here takes the finger
                if (scroll.value > 0) Box(Modifier.align(Alignment.TopStart).width(28.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(SP_SHEET_MORE, SP_SHEET_MORE.copy(alpha = 0f)))))
                if (scroll.value < scroll.maxValue) Box(Modifier.align(Alignment.TopEnd).width(28.dp).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(SP_SHEET_MORE.copy(alpha = 0f), SP_SHEET_MORE))))
            }
        }
    }
}

/** One trade's tab (picture t1): the trade's [dot] and its short [label] on a dark chip, or lit -- gold, dark words --
 *  while its block is the one in view. A tap is [onTap]. */
@Composable
private fun SpStripTab(label: String, dot: Color, lit: Boolean, modifier: Modifier, onTap: () -> Unit) {
    Row(
        modifier.height(PlusBar.TAB_DP.dp).clip(RoundedCornerShape(7.dp)).background(if (lit) SP_SELECT else SP_TILE)
            .clickable { onTap() }.semantics { role = Role.Tab; selected = lit }.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(dot))
        Text(label, color = if (lit) Color(0xFF1A1A12) else Color(0xFFECEEE8), fontSize = 11.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false)
    }
}

/** One key of the strip: a drawing tool's tile, or a mark type's -- a wish type's own icon over its short name
 *  (§37), or today's type's. Each in its own colour: a wish type's is the type it is placed as on [s]. */
@Composable
private fun SpStripKey(s: String, key: String, on: String, last: String, onPick: (String) -> Unit) {
    val tx = LocalTx.current
    if (key in SurveyPrepPalette.TOOLS) {
        val col = Color(SurveyPrepDraw.argb(SurveyPrepPalette.toolColour(key)))
        val name = SurveyPrepPalette.toolName(tx, key)
        SpStripTile(key, name, name, col, on, last, onPick) {
            when (key) {
                SurveyPrepPalette.TAPE -> drawTapeIcon(col)
                SurveyPrepPalette.CHAIN -> drawChainIcon(col)
                else -> drawLineIcon(col)
            }
        }
    } else {
        val tile = PlusBar.tile(s, key)
        val col = Color(SurveyPrepDraw.argb(tile.type.colour))
        SpStripTile(key, PlusBar.label(tx, s, key), tile.wish?.let { WishTypes.label(tx, it) } ?: Masters.type(tx, tile.type.name),
            col, on, last, onPick) { drawMarkIcon(tile.wish ?: tile.type.name, col) }
    }
}

/** One tile of the strip: [icon] in the type's colour [col] over its short [name]; [said] is its full name, for a
 *  screen reader, which hears the tile on now ([on]) as selected. The tile of the type used last ([last]) is tinted and
 *  outlined in its colour; no other tile has an outline. */
@Composable
private fun SpStripTile(key: String, name: String, said: String, col: Color, on: String, last: String,
                        onPick: (String) -> Unit, icon: DrawScope.() -> Unit) {
    val tx = LocalTx.current
    val shape = RoundedCornerShape(10.dp)
    val mine = key == last
    Column(
        Modifier.size(PlusBar.TILE_W_DP.dp, PlusBar.TILE_H_DP.dp).padding(horizontal = 1.5.dp, vertical = 1.dp).clip(shape)
            .background(if (mine) lerpColour(SP_TILE, col, 0.30f) else SP_TILE)
            .then(if (mine) Modifier.border(1.5.dp, col, shape) else Modifier)
            .clickable { onPick(key) }
            .semantics { contentDescription = said; role = Role.Button; selected = key == on },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.size(22.dp), onDraw = icon)
        Spacer(Modifier.height(4.dp))
        Text(name, color = Color(0xFFECEEE8), fontSize = 10.sp, lineHeight = if (tx.mr) 14.sp else 11.sp, letterSpacing = (-0.3).sp,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * THE COLOURS OF A MARK TYPE (Amit, 13 Dec 2026, on the static pictures: "s good"; "Every mark of that type"; "On this
 * phone only"). Opened by the second row's Colour cell, it stands just above the bar, as the + strip does, with no
 * DARK scrim, so the photo and its marks stay in sight; the screen lays a clear box under it, the whole screen wide,
 * and a tap outside the sheet closes it. It shows the type's name and Colour as its title with a ✕, one line that says
 * every mark of the type takes the colour, the twelve of MarkColours.SWATCHES in two rows of six, and "Back to the usual
 * colour". The swatch of the colour in force is ringed and ticked; none is while that colour is not one of the twelve.
 * A tap on a swatch is [onPick] with it and "Back to the usual colour" is [onPick] with null: either applies at once --
 * there is no OK. The ✕ is [onClose]. A swatch is read out by its place, 1 to 12: no colour has a name here. A tap
 * between two swatches never falls through to the photo. Which colours, and what a choice does, is MarkColours',
 * tested in :pano; this only draws them.
 */
@Composable
internal fun SpColourSheet(type: SurveyPrep.MarkType, modifier: Modifier, onPick: (Int?) -> Unit, onClose: () -> Unit) {
    val tx = LocalTx.current
    val quiet = remember { MutableInteractionSource() }
    val name = Masters.type(tx, type.name)
    val now = type.colour
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.padding(horizontal = 4.dp).fillMaxWidth().clip(shape).background(SP_SHEET_MORE).border(1.dp, SP_STRIP_HAIR, shape)
        .clickable(interactionSource = quiet, indication = null) { },   // a tap between two swatches never falls through
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tx.sp_bar_colour_of_x(T = name), color = Color.White, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 14.dp))
            Box(Modifier.size(44.dp, 40.dp).clickable { onClose() }.semantics { contentDescription = tx.common_close; role = Role.Button },
                contentAlignment = Alignment.Center) {
                Text("✕", color = Color(0xFFCFD3CB), fontSize = 15.sp, lineHeight = 18.sp) // text:value glyph
            }
        }
        Text(tx.sp_bar_colour_every_x(T = name), color = Color(0xFFAEB3AA), fontSize = 12.sp, lineHeight = 16.sp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 30.dp).padding(horizontal = 14.dp))
        for ((r, row) in MarkColours.SWATCHES.chunked(6).withIndex()) Row(Modifier.padding(bottom = 6.dp)) {
            for ((i, c) in row.withIndex()) SpSwatch(c, tx.sp_bar_colour + " " + (r * 6 + i + 1), c == now) { onPick(c) }
        }
        val back = RoundedCornerShape(12.dp)
        Box(Modifier.padding(start = 14.dp, top = 4.dp, end = 14.dp, bottom = 14.dp).fillMaxWidth().height(48.dp).clip(back)
            .background(Color(0xFF23261F)).border(1.dp, Color(0xFF3A3E35), back).clickable(role = Role.Button) { onPick(null) },
            contentAlignment = Alignment.Center) {
            Text(tx.sp_bar_colour_back, color = Color(0xFFECEEE8), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One swatch of the sheet: [colour] (0xRRGGBB) in a cell a finger can hit; the one in force ([mine]) stands on a lit
 *  cell, ringed in white and ticked. [said] is how it is read out. */
@Composable
private fun SpSwatch(colour: Int, said: String, mine: Boolean, onPick: () -> Unit) {
    val cell = RoundedCornerShape(10.dp)
    Box(Modifier.size(52.dp, 48.dp).clip(cell).background(if (mine) SP_TILE else Color.Transparent)
        .clickable { onPick() }.semantics { contentDescription = said; role = Role.Button; selected = mine },
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(43.dp).then(if (mine) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(SurveyPrepDraw.argb(colour))), contentAlignment = Alignment.Center) {
                if (mine) Text("✓", color = SP_INK, fontSize = 18.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold) // text:value glyph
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
 * type's colour, round caps and joins. A curve the prototype draws as a quadratic is drawn as the same curve by its
 * cubic. SINCE 18 DEC 2026 ALSO THE SEVENTEEN WISH TYPES WITH TILES OF THEIR OWN (DESIGN-imagemeter §37; the icons
 * of the approved pictures `docs/s2-proposals/2026-12-18-trades/`), by the wish type's name ([WishTypes.NAMES]),
 * outlines on the same grid. False: [name] is none of these.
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
        // THE SEVENTEEN WISH TYPES WITH TILES OF THEIR OWN (§37; the pictures' icons, 24 x 24, stroke 1.8): a frame and
        // the picture in it
        "Photo frame" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRect(c, at(3f, 4f), Size(18f * k, 16f * k), style = pen(1.8f))
            drawRect(c, at(6.5f, 7.5f), Size(11f * k, 9f * k), style = pen(1.8f))
            drawPath(Path().apply { moveTo(6.5f * k, 16.5f * k); lineTo(10f * k, 12.5f * k); lineTo(12.5f * k, 15f * k); lineTo(14.5f * k, 13f * k); lineTo(17.5f * k, 16.5f * k) }, c, style = pen(1.8f))
        }
        // a two-sash window, rounded, its two handles
        "UPVC window" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRoundRect(c, at(3f, 4f), Size(18f * k, 16f * k), CornerRadius(1.5f * k, 1.5f * k), style = pen(1.8f))
            seg(12f, 4f, 12f, 20f, 1.8f)
            seg(8.5f, 10.5f, 8.5f, 13.5f, 2.4f); seg(15.5f, 10.5f, 15.5f, 13.5f, 2.4f)
        }
        // a roof over a railing
        "Balcony cover" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawPath(Path().apply { moveTo(2f * k, 8f * k); lineTo(12f * k, 3f * k); lineTo(22f * k, 8f * k) }, c, style = pen(1.8f))
            seg(3f, 12f, 21f, 12f, 1.8f); seg(3f, 21f, 21f, 21f, 1.8f)
            for (x in listOf(6f, 10f, 14f, 18f)) seg(x, 12f, x, 21f, 1.8f)
        }
        // a sloping rail on four posts
        "Staircase railing" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2f, 15f, 22f, 5f, 1.8f)
            seg(5f, 13.5f, 5f, 21f, 1.8f); seg(10f, 11f, 10f, 21f, 1.8f); seg(15f, 8.5f, 15f, 21f, 1.8f); seg(20f, 6f, 20f, 21f, 1.8f)
        }
        // a coat hanger: its hook, its neck, its shoulders
        "Wardrobe" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawArc(c, 196f, 255f, false, at(12.03f - 1.8f, 5.8f - 1.8f), Size(3.6f * k, 3.6f * k), style = pen(1.8f))
            seg(12f, 7.6f, 12f, 9.2f, 1.8f)
            drawPath(Path().apply {
                moveTo(12f * k, 9.2f * k); lineTo(2.8f * k, 16.5f * k); quad(2.8f, 16.5f, 2f, 17.5f, 3.2f, 17.5f)
                lineTo(20.8f * k, 17.5f * k); quad(20.8f, 17.5f, 22f, 17.5f, 21.2f, 16.5f); close()
            }, c, style = pen(1.8f))
        }
        // a bed from the side: head, mattress, pillow, the sleeper
        "Bed" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(3f, 5f, 3f, 20f, 1.8f)
            drawPath(Path().apply { moveTo(3f * k, 14f * k); lineTo(21f * k, 14f * k); lineTo(21f * k, 20f * k) }, c, style = pen(1.8f))
            seg(3f, 17f, 21f, 17f, 1.8f)
            drawRoundRect(c, at(5f, 10f), Size(5f * k, 4f * k), CornerRadius(1f * k, 1f * k), style = pen(1.8f))
            drawPath(Path().apply {
                moveTo(12f * k, 14f * k); lineTo(12f * k, 10f * k); lineTo(19f * k, 10f * k)
                cubicTo(20.1f * k, 10f * k, 21f * k, 10.9f * k, 21f * k, 12f * k); lineTo(21f * k, 14f * k)   // a quarter round, r 2
            }, c, style = pen(1.8f))
        }
        // a table and a screen on it
        "Study table" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2f, 13f, 22f, 13f, 1.8f); seg(4f, 13f, 4f, 21f, 1.8f); seg(20f, 13f, 20f, 21f, 1.8f)
            drawRoundRect(c, at(7f, 3.5f), Size(10f * k, 6.5f * k), CornerRadius(1f * k, 1f * k), style = pen(1.8f))
            seg(12f, 10f, 12f, 13f, 1.8f)
        }
        // a round mirror over a table
        "Dressing table" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawCircle(c, 4.2f * k, at(12f, 7f), style = pen(1.8f))
            seg(3f, 13f, 21f, 13f, 1.8f); seg(5f, 13f, 5f, 21f, 1.8f); seg(19f, 13f, 19f, 21f, 1.8f); seg(5f, 17f, 19f, 17f, 1.8f)
        }
        // a screen over a low unit with its drawer
        "TV unit" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRoundRect(c, at(4.5f, 2.5f), Size(15f * k, 9.5f * k), CornerRadius(1f * k, 1f * k), style = pen(1.8f))
            drawRect(c, at(2f, 15f), Size(20f * k, 6f * k), style = pen(1.8f))
            seg(8f, 18f, 16f, 18f, 1.8f)
        }
        // four shutters and their handles
        "Kitchen cabinets" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRect(c, at(3f, 3f), Size(18f * k, 18f * k), style = pen(1.8f))
            seg(12f, 3f, 12f, 21f, 1.8f); seg(3f, 12f, 21f, 12f, 1.8f)
            for (x in listOf(10f, 14f)) { seg(x, 6.5f, x, 8.5f, 1.8f); seg(x, 15.5f, x, 17.5f, 1.8f) }
        }
        // three drawers and their pulls
        "Kitchen trolleys" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRect(c, at(3f, 3f), Size(18f * k, 18f * k), style = pen(1.8f))
            seg(3f, 9f, 21f, 9f, 1.8f); seg(3f, 15f, 21f, 15f, 1.8f)
            for (y in listOf(6f, 12f, 18f)) seg(10f, y, 14f, y, 1.8f)
        }
        // an oval glass and two glints
        "Mirror" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawOval(c, at(5.5f, 2.5f), Size(13f * k, 17f * k), style = pen(1.8f))
            seg(9f, 8f, 11.5f, 5.5f, 1.8f); seg(9.5f, 11.5f, 14f, 7f, 1.8f)
        }
        // a seat hung from a beam
        "Indian swing" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2f, 3f, 22f, 3f, 1.8f); seg(6f, 3f, 6f, 15f, 1.8f); seg(18f, 3f, 18f, 15f, 1.8f)
            drawRect(c, at(4f, 15f), Size(16f * k, 3f * k), style = pen(1.8f))
        }
        // a cabinet of sloping shelves
        "Shoe rack" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            drawRect(c, at(3f, 2.5f), Size(18f * k, 19f * k), style = pen(1.8f))
            seg(3f, 9f, 21f, 6.5f, 1.8f); seg(3f, 15f, 21f, 12.5f, 1.8f); seg(3f, 21f, 21f, 18.5f, 1.8f)
        }
        // a counter, its basin and tap, the unit under it
        "Vanity" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2.5f, 10f, 21.5f, 10f, 2f)
            drawPath(Path().apply { moveTo(8f * k, 10f * k); quad(8f, 10f, 8f, 13.5f, 12f, 13.5f); quad(12f, 13.5f, 16f, 13.5f, 16f, 10f) }, c, style = pen(1.8f))
            drawPath(Path().apply { moveTo(12f * k, 10f * k); lineTo(12f * k, 6.5f * k); lineTo(15f * k, 6.5f * k) }, c, style = pen(1.8f))
            drawPath(Path().apply { moveTo(4.5f * k, 10f * k); lineTo(4.5f * k, 21f * k); lineTo(19.5f * k, 21f * k); lineTo(19.5f * k, 10f * k) }, c, style = pen(1.8f))
            seg(12f, 15.5f, 12f, 21f, 1.8f)
        }
        // a thick top on three units, two burners on it
        "Kitchen platform" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2f, 9f, 22f, 9f, 2.4f)
            drawPath(Path().apply { moveTo(3.5f * k, 9f * k); lineTo(3.5f * k, 21f * k); lineTo(20.5f * k, 21f * k); lineTo(20.5f * k, 9f * k) }, c, style = pen(1.8f))
            seg(9f, 9f, 9f, 21f, 1.8f); seg(15f, 9f, 15f, 21f, 1.8f)
            drawCircle(c, 1.8f * k, at(7f, 5.5f), style = pen(1.8f)); drawCircle(c, 1.8f * k, at(13f, 5.5f), style = pen(1.8f))
        }
        // a rod and two drapes drawn back
        "Curtains" -> { // text:value identity: the wish type's name, the key of its icon (shown through WishTypes.label)
            seg(2f, 3f, 22f, 3f, 1.8f)
            drawPath(Path().apply { moveTo(4f * k, 3f * k); cubicTo(4f * k, 9f * k, 6f * k, 14f * k, 9f * k, 21f * k); lineTo(4f * k, 21f * k); close() }, c, style = pen(1.8f))
            drawPath(Path().apply { moveTo(20f * k, 3f * k); cubicTo(20f * k, 9f * k, 18f * k, 14f * k, 15f * k, 21f * k); lineTo(20f * k, 21f * k); close() }, c, style = pen(1.8f))
        }
        else -> return false
    }
    return true
}

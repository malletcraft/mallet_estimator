package com.malletcrafts.interiorestimate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.Layers
import com.malletcrafts.interiorestimate.pano.MarkDims
import com.malletcrafts.interiorestimate.pano.MarkLife
import com.malletcrafts.interiorestimate.pano.MarkSheet
import com.malletcrafts.interiorestimate.pano.MeasureWalk
import com.malletcrafts.interiorestimate.pano.RoomExport
import com.malletcrafts.interiorestimate.pano.RoomFreeze
import com.malletcrafts.interiorestimate.pano.StepRoute
import com.malletcrafts.interiorestimate.pano.SurfaceOrder
import com.malletcrafts.interiorestimate.pano.SurveyMeas
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.Trades

/*
 * LAYERS ON A PHOTO, AS SURVEY PREP SHOWS THEM (S2 APK; Amit, 6 Dec 2026: "Yes, build this";
 * docs/s2-proposals/2026-12-06-revisions/, android/docs/port63/DESIGN-layers.md). Three pieces, each drawn here and
 * driven by survey prep:
 *
 *  - SpLayerRow: the 36 dp row over the photo -- the one layer chip ("● Wish list 3 ▾": the view shown and its count
 *    on this photo; a tap opens the four views; 17 Dec 2026), the picked item's GOLD BOX ("WARDROBE-1-MB-FR-1 ▸" over
 *    "FCRP1 · Wardrobe", where every operation on the picked item starts; 18 Dec 2026) and, apart past a divider, the
 *    room's cell ("❄ Freeze R2", with "Estimate E3" under it) that opens the room's sheet.
 *  - SpItemSheet: the ONE sheet of the picked item -- its id and layer, its type and trade, its figures, its tie, its
 *    note and, in Vendor review, the vendor's answer to a wish.
 *  - SpRoomSheet: Freeze (warns and allows, listing the unanswered wishes), Unfreeze (a reason, the project manager),
 *    the room's revisions, the project's estimates, and what changed (+ new / ~ changed / – removed).
 *
 * Every rule -- what is shown, what is held, the counts, the words of a state -- is :pano's (Layers, RoomFreeze),
 * tested there; these only draw and hand the taps back.
 *
 * SpExportSheet, the room export's one sheet (14 Dec 2026), stands at the end of this file because it wears the same
 * sheet, chips and buttons; its rules are :pano's too (RoomExport).
 */

private val LV_FG = Color(0xFFECEEE8)
private val LV_MUTED = Color(0xFF9AA096)
private val LV_DIM = Color(0xFF555A50)
private val LV_CHIP = Color(0xFF23261F)
private val LV_SHEET = Color(0xFF1A1C18)
private val LV_GOLD = Color(0xFFE0B040)
private val LV_AMB = Color(0xFFFFC46B)
private val LV_LINE = Color(0xFF3A3E35)
private val LV_OUT = Color(0xFFFF5C5C)
private val LV_ROW_BG = Color(0xB8000000)
private fun rgb(c: Int) = Color(0xFF shl 24 or c)
private val LV_NEW = rgb(Layers.NEW_COLOUR)
private val LV_CHANGED = rgb(Layers.CHANGED_COLOUR)
private val LV_REMOVED = rgb(Layers.REMOVED_COLOUR)

/** The dot beside a layer's name: its outline colour, or the gold of Survey (and of All). */
private fun layerDot(layer: String): Color = Layers.colour(layer)?.let { rgb(it) } ?: LV_GOLD

/**
 * THE GOLD BOX of the picked item in the layer row: [text], its id and "▸", read out as [said]; [sub], a small line
 * under it (`code · name`). Squeezed by a long id, it ends in "…" rather than push the room's cell off the row.
 */
@Composable
private fun LvItemCell(text: String, said: String, sub: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color.Black)
        .border(1.5.dp, LV_GOLD, RoundedCornerShape(7.dp)).semantics { contentDescription = said }
        .clickable { onClick() }.padding(horizontal = 7.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = LV_GOLD, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, lineHeight = 13.sp)
        sub?.let {
            Text(it, color = LV_FG, fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                lineHeight = 11.sp)
        }
    }
}

/**
 * THE LAYER ROW (36 dp; DESIGN-layers §2): the one layer chip; when an item is picked, its cell; then, apart, the
 * room's cell. In portrait it stands where the phase band stood, over the bar; in landscape ([land]) over the foot of
 * the photo, on black.
 *
 * THE ONE LAYER CHIP (Amit, 17 Dec 2026: "layers are clutterd up on top bar. fix it"; DESIGN-imagemeter §36): the four
 * segments go. One chip "● Wish list 3 ▾" -- the dot in the view's colour, its full name, its count on this photo --
 * opens a picker of the four views (All, Survey, Wish list, Vendor review), each with its count, the one shown bold
 * and ticked; picking one sets the view as a segment did. While an item is picked the chip is "● 3 ▾", so the chip,
 * the gold box and the room's cell stand in 360 dp without scrolling.
 *
 * THE GOLD BOX (Amit, 18 Dec 2026, his phone test of 0.3.396: "do not show any id on picture when a measurement is
 * selected on screen.  rule is if any operation needs to be done agains a mark type id, user should use top golden
 * box of id being displayed and can use it to do any further operations."; docs/s2-proposals/2026-12-18-trades/ t4;
 * DESIGN-imagemeter §37): ONE gold box for every picked item, in the middle of the row -- its id and "▸" ([id],
 * MarkIds, worked out on the phone) over `code · name` -- that opens the item's ONE sheet (SpItemSheet) and fires
 * nothing. An item with no id (a Note; a surveyed Line, area or chain) shows its code and "▸" alone. It replaces the
 * two named cells of 16 Dec, `Tie to` and `Vendor's answer` (DESIGN-imagemeter §34); a long id ends in "…".
 *
 * [prep] is edited IN PLACE, so [rev] -- survey prep's count of edits -- is READ here: Compose skips a call whose
 * used arguments are all unchanged, and the same Prep is the same argument after any edit (DESIGN-imagemeter §36).
 */
@Composable
internal fun SpLayerRow(
    prep: SurveyPrep.Prep, rev: Int, surface: String, view: String, picked: Layers.Entry?, id: String?,
    freeze: RoomFreeze.Freeze, estimate: Int, land: Boolean, onView: (String) -> Unit, onItem: () -> Unit,
    onRoom: () -> Unit, modifier: Modifier = Modifier,
) {
    rev    // read: the row's counts are redrawn after every edit of [prep] (§36)
    val tx = LocalTx.current
    val counts = Layers.counts(prep, surface)
    var views by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().height(36.dp)
        .let { if (land) it.clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)).background(LV_ROW_BG) else it }
        .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box {
            val n = counts[view] ?: 0
            Row(Modifier.fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(LV_CHIP)
                .semantics { contentDescription = Layers.name(tx, view) + " " + n }
                .clickable { views = true }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(layerDot(view)))
                if (picked == null) Text(Layers.name(tx, view), color = LV_FG, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, softWrap = false)
                Text("$n ▾", color = LV_MUTED, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            DropdownMenu(expanded = views, onDismissRequest = { views = false }) {
                for (v in Layers.VIEWS) {
                    val on = v == view
                    DropdownMenuItem(
                        text = { Text(Layers.name(tx, v), fontWeight = if (on) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { views = false; onView(v) },
                        leadingIcon = { Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(layerDot(v))) },
                        trailingIcon = { Text((if (on) "✓ " else "") + (counts[v] ?: 0)) })
                }
            }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (picked != null) {
                val name = id ?: picked.code
                // `code · name` under the id; an item with no id shows its code once, as its cell always did
                val sub = if (id == null) null else MeasureWalk.head(tx, prep, picked.id, picked.code)
                LvItemCell("$name ▸", sub?.let { "$name · $it" } ?: name, sub) { onItem() }
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 4.dp).background(LV_LINE))
        Column(Modifier.fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(if (freeze.frozen) Color(0xFF1B2E3A) else LV_CHIP)
            .clickable { onRoom() }.padding(horizontal = 8.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Layers.FROZEN_GLYPH + " " + RoomFreeze.cell(tx, freeze), color = LV_FG, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false, lineHeight = 13.sp)
            RoomFreeze.estimate(tx, estimate)?.let {
                Text(it, color = LV_MUTED, fontSize = 9.sp, maxLines = 1, softWrap = false, lineHeight = 11.sp)
            }
        }
    }
}

/** A sheet's frame: SpSizeSheet's, a tap inside it goes nowhere else; it scrolls past [max]. */
@Composable
private fun LvSheet(modifier: Modifier, max: Int, content: @Composable () -> Unit) {
    Column(modifier.heightIn(max = max.dp).clip(RoundedCornerShape(12.dp)).background(LV_SHEET)
        .border(1.5.dp, LV_GOLD, RoundedCornerShape(12.dp))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        .verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

@Composable
private fun LvChip(text: String, on: Boolean, enabled: Boolean, dot: Color? = null, onClick: () -> Unit) {
    Row(Modifier.height(30.dp).clip(RoundedCornerShape(7.dp)).background(if (on) LV_GOLD else LV_CHIP)
        .clickable(enabled = enabled && !on) { onClick() }.padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        dot?.let { Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(it)) }
        Text(text, color = when { on -> Color(0xFF1A1A12); enabled -> LV_FG; else -> LV_DIM }, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun LvButton(text: String, modifier: Modifier, border: Color, enabled: Boolean = true, fill: Boolean = false, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(7.dp)).background(if (fill && enabled) border else Color.Black)
        .border(1.5.dp, if (enabled) border else border.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
        .clickable(enabled = enabled) { onClick() }.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = when { !enabled -> LV_DIM; fill -> Color(0xFF1A1A12); else -> Color.White }, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LvHead(text: String, colour: Color = LV_FG) =
    Text(text, color = colour, fontWeight = FontWeight.Bold, fontSize = 13.sp)

@Composable
private fun LvLine(text: String, colour: Color = LV_MUTED) = Text(text, color = colour, fontSize = 11.sp)

@Composable
private fun LvField(value: String, hint: String, onValue: (String) -> Unit, single: Boolean, onDone: () -> Unit = {}, bad: Boolean = false) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.Black)
        .border(1.5.dp, if (bad) LV_OUT else LV_LINE, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 8.dp)) {
        if (value.isEmpty()) Text(hint, color = LV_DIM, fontSize = 13.sp)
        BasicTextField(value = value, onValueChange = onValue, singleLine = single, maxLines = if (single) 1 else 4,
            textStyle = TextStyle(color = Color.White, fontSize = 13.sp), cursorBrush = SolidColor(LV_GOLD),
            keyboardOptions = KeyboardOptions(imeAction = if (single) ImeAction.Done else ImeAction.Default),
            keyboardActions = KeyboardActions(onDone = { onDone() }), modifier = Modifier.fillMaxWidth())
    }
}

/** The Move-to part of an item's sheet: the three layers, the item's own lit; grey while [can] is false. */
@Composable
private fun LvMove(e: Layers.Entry, can: Boolean, onMove: (String) -> Unit) {
    val tx = LocalTx.current
    LvHead(tx.layer_move_x_to(e.code))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (l in Layers.LAYERS) LvChip(Layers.name(tx, l), e.layer == l, can, layerDot(l)) { onMove(l) }
    }
}

/**
 * THE PICKED ITEM'S ONE SHEET (Amit, 18 Dec 2026, his phone test of 0.3.396: "rule is if any operation needs to be
 * done agains a mark type id, user should use top golden box of id being displayed and can use it to do any further
 * operations."; docs/s2-proposals/2026-12-18-trades/ t4, t5, t8; DESIGN-imagemeter §37), opened from the gold box:
 * its id and layer; `code · type · trade`, whose tap opens Details (the sub-kind, the note, who sees it); Move to;
 * its figures -- a survey mark's readings, a wish's or a suggestion's own size -- each a chip whose tap turns that
 * figure gold with the keypad up; the tie of a wish or a suggestion; the note and who sees it; and, for a wish, the
 * vendor's answer. [stage] is survey prep's gate (Layers.gate): what it holds is said in amber at the top and its
 * controls go grey -- a frozen room holds a wish and a suggestion whole; the Vendor view holds a wish's layer, tie
 * and size, never its answer. While the room is frozen nothing moves between layers, Survey included.
 *
 * WHAT THE VIEW SHOWS (choice 14): in Vendor review a wish's sheet is the vendor's -- its wished size and tie on one
 * line, the client's note, the answer (t8); in the Wish list a wish's sheet says the answer is shown in Vendor review
 * (t5); with All shown it carries the answer under the rest, as it always did.
 *
 * A NOTE FOR CHANGE OR CANNOT (Amit, 18 Dec 2026: "if vendor is not agree, he must comment with his notes there";
 * choice 15): Agree is sent at its tap; Change and Cannot are picked here first, the box edged red until a note is
 * typed, and sent with it as the sheet is left -- by Done, Close, Back or a tap outside it ([keep]); left without one,
 * the answer that was stays ("No answer yet"). S5 QUOTE (5ea8ff7) does not refuse an empty note, so this and
 * Layers.setAnswer are the only guards.
 *
 * THE TIE lists the surface the item is on FIRST, by its name ("Front wall"; Layers.TIE_SURFACE in the record), then
 * each surveyed mark of that surface: "a cabinet to be tied to a wall or window tied to a opening" (Amit, 16 Dec 2026).
 *
 * [markId] is the item's id (MarkIds; null for one that has none); [ab] gives a face's size; [onFigure] is null where
 * no figure may turn gold (outside 2 · Mark), and the figures are grey there. [keep] holds, while the vendor's answer
 * is shown, what sends the answer picked: survey prep calls it on Back and on a tap outside the sheet, as Close does
 * (the review of the trades build, 19 Dec 2026).
 *
 * [prep] is edited IN PLACE by every tap here -- Agree / Change / Cannot, Clear, a tie, Untie, Move to -- so [rev],
 * survey prep's count of edits, is READ here: without it Compose skips the sheet, its arguments being the same, and
 * nothing moves (Amit, 0.3.394: "even if i click Agree, change, cannot, nothing moves on UI"; DESIGN-imagemeter §36).
 */
@Composable
internal fun SpItemSheet(
    prep: SurveyPrep.Prep, rev: Int, id: String, markId: String?, stage: Int?, ab: (String) -> DoubleArray,
    modifier: Modifier, onMove: (String) -> Unit, onTie: (String) -> Unit, onUntie: () -> Unit,
    onAnswer: (String, String) -> Unit, onClear: () -> Unit, onDetails: () -> Unit, onFigure: ((String) -> Unit)?,
    onClose: () -> Unit, keep: Array<(() -> Unit)?>,
) {
    rev    // read: the sheet is redrawn after every edit of [prep], its own taps first (§36)
    val tx = LocalTx.current
    val e = Layers.entry(prep, id) ?: return
    val hold = Layers.hold(e.extra, stage)
    val frozen = Layers.frozenOf(stage)
    val view = Layers.viewOf(stage)
    val sf = prep.surfaces[e.surface]
    val wish = e.layer == Layers.WISH && !e.note
    val answer = if (wish && sf != null) Layers.answerOn(sf, id) else null
    val own = prep.markById(id)?.second
    val mark = own?.takeUnless { e.note }
    val meas = prep.measById(id)?.second
    val wished = mark != null && MarkDims.wished(mark)
    // what it asks -- a wish's or a suggestion's own size, a survey mark's readings, a Line's length, an area's edge:
    // the keys SurveyPrep.keysOf gives, so the very ones ✓ Save waits for
    val figs = mark?.let { m ->
        val z = ab(e.surface)
        if (wished) SurveyPrep.wishMeasures(e.surface, m, z[0], z[1]) else SurveyPrep.measures(e.surface, m, z[0], z[1])
    } ?: meas?.let { SurveyMeas.measures(it) } ?: emptyList()
    fun given(key: String): Double? = prep.actual[e.code + "." + key]
    // the tie by name: a surveyed mark's `code · type`, else the surface's (every wish is tied: 17 Dec 2026)
    val tieTo = Layers.tiedTo(prep, id)?.let { it.code + " · " + SurveyPrep.typeName(tx, e.surface, it.t) }
        ?: Layers.surfaceName(tx, prep, e.surface)
    val note = MarkLife.noteOf(e.extra)
    val vis = if (MarkLife.isOffice(e.extra)) tx.common_office_only else tx.common_client_vendors
    // a wish seen in Vendor review: its sheet is the vendor's (t8)
    val vendors = wish && view == Layers.VENDOR
    LvSheet(modifier, 520) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(markId ?: e.code, color = LV_GOLD, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(layerDot(e.layer)))
            Text(Layers.name(tx, e.layer), color = LV_FG, fontSize = 12.sp)
        }
        // on the vendor's sheet only a frozen room is said: the Vendor view holds a wish's layer, tie and size, never
        // its answer, and the vendor's sheet offers none of those
        hold?.takeUnless { vendors && it == Layers.Hold.VENDOR_VIEW }?.let { LvLine(Layers.refuse(tx, e.code, it), LV_AMB) }

        if (vendors) {
            // t8: the wished size and the tie on ONE line, "Wished 1000 × 600 · ⊥ 100 · tied to FW1 · Window" -- a
            // figure nobody gave is left out (no estimate, 16 Nov 2026)
            val keys = figs.map { it.key }
            val wh = if ("w" in keys && "h" in keys) given("w")?.let { a -> given("h")?.let { b -> RoomFreeze.mm(a) + " × " + RoomFreeze.mm(b) } } else null
            val size = figs.mapNotNull { m ->
                val v = given(m.key) ?: return@mapNotNull null
                when {
                    wh != null && m.key == "h" -> null
                    wh != null && m.key == "w" -> wh
                    m.key == "p" -> MarkDims.DEPTH_GLYPH + RoomFreeze.mm(v)
                    else -> m.what(tx) + " " + RoomFreeze.mm(v)
                }
            }.joinToString(" · ").ifEmpty { null }
            LvLine(size?.let { tx.layer_sheet_wished_x_x(size = it, to = tieTo) } ?: tx.layer_sheet_unsized_x(tieTo), LV_FG)
            // the client's note; one kept for the office is said as the office's
            if (note.isNotBlank()) LvLine(if (MarkLife.isOffice(e.extra)) tx.life_note + " · " + vis + ": " + note else tx.layer_sheet_client_note_x(note))
            LvAnswer(e, answer, hold != Layers.Hold.FROZEN, onAnswer, onClear, onClose, keep)
        } else {
            // `code · type · trade`; its tap opens Details -- the sub-kind, the note and who sees it (MarkSheet) -- as the
            // second row's Details cell did (choice 11); a Tape and a chain have no Details
            val trade = (own?.let { Trades.of(e.surface, it) } ?: meas?.let { Trades.of(e.surface, it) })?.let { " · " + Trades.name(tx, it) }.orEmpty()
            val head = MeasureWalk.head(tx, prep, id, e.code) + trade
            if (MarkSheet.opens(prep, id)) LvButton("$head ▸", Modifier.fillMaxWidth(), LV_LINE) { onDetails() }
            else LvLine(head, LV_FG)

            LvMove(e, hold == null && !frozen, onMove)

            if (figs.isNotEmpty()) {
                // its figures, each a chip: a tap turns it gold with the keypad up, as a tap on its box on the photo does
                // twice; "?" where nobody gave it (no estimate, 16 Nov 2026). Always mm: the inch toggle is the photo's
                LvHead(when {
                    mark != null && MarkDims.suggested(mark) -> tx.layer_sheet_suggested_size
                    wished -> tx.layer_sheet_wished_size
                    else -> tx.common_measured
                })
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in figs) LvChip(m.what(tx) + " " + (given(m.key)?.let { RoomFreeze.mm(it) } ?: "?"), false,
                        hold == null && onFigure != null) { onFigure?.invoke(e.code + "." + m.key) }
                }
                if (wished) LvLine(tx.layer_sheet_typed_lasered)
            }

            if (Layers.sized(e.layer) && e.list == Layers.ELS && !e.note) {
                // EVERY WISH IS TIED (Amit, 17 Dec 2026): one tied to no surveyed mark counts as tied to its face, as the
                // export groups it -- its surface stands picked, and Untie, which would move nothing, is there for a mark
                // only (DESIGN-imagemeter §36). A vendor's suggestion is tied as a wish is (choice 7, §37)
                val to = Layers.tiedTo(prep, id)
                val can = Layers.tieable(prep, id)
                LvHead(tx.layer_sheet_tied_to)
                Row(Modifier.horizontalScroll(rememberScrollState()).semantics { contentDescription = tx.layer_tie_x_to(e.code) },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // the surface the item is on FIRST, by its name (16 Dec 2026); then each surveyed mark by its code AND
                    // its type, `LN1 · Niche` (wish-size choice 10; DESIGN-imagemeter §33)
                    LvChip(Layers.surfaceName(tx, prep, e.surface), to == null, hold == null) { onTie(Layers.TIE_SURFACE) }
                    for (m in can) LvChip(m.code + " · " + SurveyPrep.typeName(tx, e.surface, m.t), to?.id == m.id, hold == null) { onTie(m.id) }
                }
                if (can.isEmpty()) LvLine(tx.layer_tie_none)
                if (to != null) LvButton(tx.layer_untie_x(to.code), Modifier, LV_LINE, enabled = hold == null) { onUntie() }
            }

            // the note and who sees it, as Details heads it; typed and changed there
            if (note.isNotBlank()) {
                LvLine(tx.life_note + " · " + vis)
                Text(note, color = LV_FG, fontSize = 12.sp)
            }

            if (wish && view == Layers.ALL) LvAnswer(e, answer, hold != Layers.Hold.FROZEN, onAnswer, onClear, onClose, keep)
            else {
                if (wish) LvLine(tx.layer_sheet_answer_in_vendor)
                LvButton(tx.common_close, Modifier.fillMaxWidth(), LV_LINE) { onClose() }
            }
        }
    }
}

/**
 * THE VENDOR'S ANSWER TO THE WISH [e] (16 Dec 2026, staff key it in on the phone; 18 Dec 2026, choice 15): Agree ·
 * Change · Cannot, the note, Close and Clear answer. Agree is sent at its tap; Change or Cannot with no note is only
 * PICKED here -- the box edged red, the amber line saying what Close keeps -- and is sent with its note by Done,
 * Close, Back or a tap outside the sheet (Layers.answerSends; [keep] is what survey prep calls on Back and on that
 * tap). [can] is false in a frozen room, where everything is grey.
 */
@Composable
private fun LvAnswer(e: Layers.Entry, answer: Layers.Answer?, can: Boolean, onAnswer: (String, String) -> Unit,
    onClear: () -> Unit, onClose: () -> Unit, keep: Array<(() -> Unit)?>) {
    val tx = LocalTx.current
    var text by remember(e.id, answer?.note) { mutableStateOf(answer?.note ?: "") }
    var chosen by remember(e.id, answer?.ans) { mutableStateOf(answer?.ans) }
    LvHead(tx.layer_ans_title_x(e.code))
    if (answer == null) LvLine(tx.layer_ans_none)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (a in Layers.ANSWERS) LvChip(Layers.answerWord(tx, a), chosen == a, can) {
            chosen = a
            if (!Layers.needsNote(a, text)) onAnswer(a, text)
        }
    }
    val c = chosen
    val needs = c != null && Layers.needsNote(c, text)
    // the answer picked, sent with the note typed: read from the state at the tap, never from this composition
    fun send() {
        val k = chosen
        if (can && k != null && Layers.answerSends(k, text, answer)) onAnswer(k, text)
    }
    // Back and a tap outside the sheet send it too, as Close does: survey prep calls what [keep] holds while shown
    SideEffect { keep[0] = { send() } }
    DisposableEffect(keep) { onDispose { keep[0] = null } }
    LvField(text, when (c) { Layers.CHANGE -> tx.layer_ans_change_hint; Layers.CANNOT -> tx.layer_ans_cannot_hint; else -> tx.layer_ans_note },
        { if (can) text = it.take(500) }, single = true, onDone = { send() }, bad = needs)
    if (needs && c != null) LvLine(tx.layer_ans_needs_note_x_x(answer = Layers.answerWord(tx, c),
        kept = answer?.let { Layers.answerWord(tx, it.ans) } ?: tx.layer_ans_none), LV_AMB)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // a note typed and not yet sent with Done is sent with the answer it belongs to
        LvButton(tx.common_close, Modifier.weight(1f), LV_LINE) { send(); onClose() }
        Spacer(Modifier.weight(0.4f))
        LvButton(tx.layer_ans_clear, Modifier.weight(1f), LV_OUT, enabled = can && answer != null) { onClear() }
    }
}

/**
 * WHAT ✓ SAVE WAITS FOR (Amit, 18 Dec 2026: "Block Save, list them"; his answer "Every figure, every layer";
 * docs/s2-proposals/2026-12-18-trades/ t10; DESIGN-imagemeter §37), opened by a tap on the amber ✓ Save: every mark
 * that lacks a figure its type asks for, under its surface in the one order, `code · name` in its type's colour over
 * the figures it lacks, each with `Measure ▸` (`Size ▸` for a wish's or a suggestion's own size), which goes to it;
 * the foot's gold `Measure <first>` goes to the first. [rows] is :pano's [MeasureWalk.missing]; [ab] gives a face's
 * size. [rev] is READ, as in every sheet here (§36).
 */
@Composable
internal fun SpMissingSheet(
    prep: SurveyPrep.Prep, rev: Int, rows: List<MeasureWalk.Missing>, ab: (String) -> DoubleArray,
    modifier: Modifier, onGo: (MeasureWalk.Missing) -> Unit, onClose: () -> Unit,
) {
    rev    // read: the list is redrawn after every edit of [prep] (§36)
    val tx = LocalTx.current
    if (rows.isEmpty()) return
    LvSheet(modifier, 520) {
        LvHead(if (rows.size == 1) tx.sp_save_missing_one else tx.sp_save_missing_x(n = rows.size.toString()))
        LvLine(tx.sp_save_waits)
        var s: String? = null
        for (m in rows) {
            if (m.s != s) {
                s = m.s
                Text(Layers.surfaceName(tx, prep, m.s).uppercase(), color = LV_MUTED, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            }
            val colour = prep.markById(m.id)?.let { (fs, e) -> rgb(SurveyPrep.typeOf(fs, e.t).colour) } ?: LV_FG
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(MeasureWalk.head(tx, prep, m), color = colour, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LvLine(MeasureWalk.lacks(tx, prep, m, ab))
                }
                LvButton(if (m.size) tx.sp_save_size_go else tx.sp_save_measure_go, Modifier, LV_GOLD) { onGo(m) }
            }
        }
        LvLine(tx.sp_save_not_asked, LV_DIM)
        LvLine(tx.sp_save_kept_phone)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LvButton(tx.common_close, Modifier.weight(1f), LV_LINE) { onClose() }
            LvButton(tx.sp_save_measure_x(code = rows.first().code), Modifier.weight(1f), LV_GOLD, fill = true) { onGo(rows.first()) }
        }
    }
}

@Composable
private fun LvGroup(head: String, list: List<RoomFreeze.Change>, tag: String, colour: Color) {
    val tx = LocalTx.current
    if (list.isEmpty()) return
    Text(head, color = colour, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    for (ch in list) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tag, color = colour, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(ch.code.ifEmpty { ch.id }, color = LV_FG, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(Layers.name(tx, ch.layer) + " · " + StepRoute.tabName(tx, ch.surface), color = LV_MUTED, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        for (l in RoomFreeze.lines(tx, ch)) Text(l, color = LV_MUTED, fontSize = 11.sp, modifier = Modifier.padding(start = 14.dp))
    }
}

/** One line of the Freeze sheet's tally: photo, wishes, answered, Vendor marks; [head] the muted bold header. */
@Composable
private fun LvCells(a: String, b: String, c: String, d: String, head: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((t, w) in listOf(a to 1.3f, b to 0.8f, c to 1.3f, d to 0.8f))
            Text(t, color = if (head) LV_MUTED else LV_FG, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = if (head) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(w))
    }
}

/** What a list of changes shows, grouped: + new, ~ changed, – removed, each item's code, layer and its lines. */
@Composable
private fun LvChanges(c: RoomFreeze.Changes, base: Int?) {
    val tx = LocalTx.current
    if (c.count == 0) LvLine(tx.layer_chg_none)
    LvGroup(tx.layer_chg_added_n(c.added.size.toString()), c.added, tx.layer_tag_new, LV_NEW)
    LvGroup(tx.layer_chg_changed_n(c.changed.size.toString()), c.changed, tx.layer_tag_changed, LV_CHANGED)
    LvGroup(tx.layer_chg_removed_n(c.removed.size.toString()), c.removed, tx.layer_tag_removed, LV_REMOVED)
    if (base != null && base > 0 && c.unchanged.isNotEmpty())
        LvLine(tx.layer_chg_same_rx_n(n = base.toString(), count = c.unchanged.size.toString()))
}

/**
 * THE ROOM'S SHEET (DESIGN-layers §4), opened from the room's cell. Open: the Freeze sheet -- the tally of this
 * room's wishes photo by photo, the unanswered ones named, "Freeze anyway" when any is unanswered (warn and allow),
 * Cancel kept apart from it -- and, once the room was ever frozen, what changed since the last revision. Frozen: who
 * froze it and when, what it is in, what Unfreeze will do, the reason (needed), and Unfreeze. Under both: the
 * room's revisions (a tap reads what one changed) and the project's estimates. [busy]: a line said while a Freeze or
 * Unfreeze is on its way; both buttons wait for it. [blocked]: S5 refused this photo's own Wish-list or Vendor edit
 * (the room was frozen before it reached S5) -- said first, with "Take S5's frozen marks" ([onTake]; the behaviour
 * review of 7 Dec 2026, finding 2), open or frozen alike.
 */
@Composable
internal fun SpRoomSheet(
    room: String, freeze: RoomFreeze.Freeze, estimate: Int, tally: Layers.Tally, open: RoomFreeze.Changes?,
    revisions: RoomFreeze.Revisions?, busy: String?, shown: Int?, shownChanges: RoomFreeze.Changes?, modifier: Modifier,
    onFreeze: () -> Unit, onUnfreeze: (String) -> Unit, onRevision: (Int) -> Unit, onClose: () -> Unit,
    blocked: Boolean = false, onTake: () -> Unit = {},
) {
    val tx = LocalTx.current
    var reason by remember(freeze.revision, freeze.frozen) { mutableStateOf("") }
    var tried by remember(freeze.revision, freeze.frozen) { mutableStateOf(false) }
    LvSheet(modifier, 600) {
        busy?.let { LvLine(it, LV_AMB) }
        if (blocked) {
            LvLine(tx.layer_take_blocks, LV_OUT)
            LvButton(tx.layer_take_button, Modifier.fillMaxWidth(), LV_GOLD, enabled = busy == null, fill = true) { onTake() }
        }
        if (!freeze.frozen) {
            LvHead(if (freeze.ever) tx.layer_fz_title_x_rx(room = room, n = freeze.current.toString()) else tx.layer_fz_title_x(room))
            val state = if (freeze.ever && open != null) tx.layer_rx_open_changes(n = freeze.current.toString(), count = open.count.toString())
                else RoomFreeze.state(tx, freeze)
            LvLine(listOfNotNull(state, RoomFreeze.estimate(tx, estimate)).joinToString(" · "), LV_FG)
            LvLine(if (freeze.ever) tx.layer_fz_body_rx(freeze.current.toString()) else tx.layer_fz_body)
            if (tally.rows.isEmpty()) LvLine(tx.layer_fz_no_wishes, LV_AMB)
            else {
                LvCells(tx.layer_fz_photo, tx.layer_fz_wishes, tx.layer_fz_answered, tx.layer_vendor, true)
                for (r in tally.rows) LvCells(StepRoute.tabName(tx, r.surface), r.wishes.toString(),
                    tx.layer_fz_x_of_y(done = r.answered.toString(), n = r.wishes.toString()), r.vendor.toString(), false)
            }
            if (freeze.ever && open != null) LvLine(tx.layer_fz_since_rx(n = freeze.revision.toString(), count = open.count.toString()), LV_FG)
            val un = tally.unanswered
            if (un.isNotEmpty()) LvLine(tx.layer_fz_unanswered_x(count = un.size.toString(), codes = un.joinToString(", ")), LV_AMB)
            LvLine(if (un.isNotEmpty()) tx.layer_fz_foot_unanswered else tx.layer_fz_foot)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LvButton(tx.common_cancel, Modifier.weight(1f), LV_LINE) { onClose() }
                Spacer(Modifier.weight(0.5f))
                LvButton(if (un.isNotEmpty()) tx.layer_fz_anyway else tx.layer_freeze, Modifier.weight(1.3f), LV_GOLD,
                    enabled = busy == null, fill = true) { onFreeze() }
            }
            if (freeze.ever && open != null) {
                LvHead(tx.layer_chg_title_x_rx(room = room, n = freeze.revision.toString()))
                LvChanges(open, freeze.revision)
            }
        } else {
            val n = freeze.revision.toString()
            LvHead(tx.layer_fr_title_x_rx(room = room, n = n))
            LvLine(tx.layer_fr_when_by(at = RoomFreeze.at(freeze.frozenAt), by = freeze.frozenBy), LV_FG)
            if (freeze.estimate > 0) LvLine(tx.layer_fr_in_ex(n = n, e = freeze.estimate.toString()), LV_FG)
            LvLine(tx.layer_fr_locked)
            LvLine(tx.layer_joins_survey_frozen)
            LvHead(tx.layer_fr_will)
            val next = (freeze.revision + 1).toString()
            LvLine("• " + tx.layer_fr_will_open_rx(next))
            if (freeze.estimate > 0) LvLine("• " + tx.layer_fr_will_keep(n = n, e = freeze.estimate.toString()))
            LvLine("• " + tx.layer_fr_will_tag)
            LvHead(tx.layer_fr_why)
            val err = RoomFreeze.reasonError(tx, reason)
            LvField(reason, tx.layer_fr_why, { reason = it.take(RoomFreeze.REASON_MAX + 50) }, single = false, bad = tried && err != null)
            if (tried && err != null) LvLine(err, LV_OUT)
            LvLine(tx.layer_fr_foot_rx(n))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LvButton(tx.common_cancel, Modifier.weight(1f), LV_LINE) { onClose() }
                Spacer(Modifier.weight(0.4f))
                LvButton(tx.layer_fr_unfreeze_open_rx(next), Modifier.weight(1.6f), LV_AMB, enabled = busy == null) {
                    tried = true
                    if (err == null) onUnfreeze(reason)
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(LV_LINE))
        LvHead(tx.layer_rev_title_x(room))
        when {
            revisions == null -> LvLine(tx.layer_rev_loading)
            revisions.revisions.isEmpty() -> LvLine(tx.layer_rev_none)
            else -> {
                if (!freeze.frozen && freeze.ever) LvLine(tx.layer_rev_open_rx(freeze.current.toString()), LV_GOLD)
                Text(tx.layer_rev_revisions, color = LV_MUTED, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                val latest = revisions.revisions.maxOfOrNull { it.freeze.revision } ?: 0
                for (r in revisions.revisions.sortedByDescending { it.freeze.revision }) {
                    val rn = r.freeze.revision
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (shown == rn) Color(0xFF2A2D25) else LV_CHIP)
                        .clickable { onRevision(rn) }.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(Layers.FROZEN_GLYPH + " " + tx.layer_frozen_rx(rn.toString()), color = LV_FG, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold)
                            Text(if (rn == latest) tx.layer_rev_latest else tx.layer_rev_kept, color = LV_MUTED, fontSize = 11.sp)
                            RoomFreeze.inEstimate(tx, r.freeze)?.let { Text(it, color = LV_MUTED, fontSize = 11.sp) }
                        }
                        for (l in RoomFreeze.card(tx, r)) Text(l, color = LV_MUTED, fontSize = 11.sp)
                        if (shown == rn) {
                            if (rn > 1) Text(tx.layer_rev_changes_since_rx((rn - 1).toString()), color = LV_FG, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold)
                            if (shownChanges == null) LvLine(tx.layer_rev_loading) else LvChanges(shownChanges, rn - 1)
                        }
                    }
                }
            }
        }
        if (revisions != null && revisions.estimates.isNotEmpty()) {
            Text(tx.layer_rev_estimates, color = LV_MUTED, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            for (e in revisions.estimates.sortedByDescending { it.estimate })
                LvLine(tx.layer_rev_estimate_x_at(n = e.estimate.toString(), at = RoomFreeze.at(e.madeAt)), LV_FG)
        }
    }
}

/**
 * THE EXPORT SHEET (the room export; Amit, 1 Dec 2026: "Export is very important", its options "mark / client wish list
 * / vendor review / estimate"; 14 Dec 2026, on the static pictures: "1: Yes, build this";
 * android/docs/port63/DESIGN-imagemeter.md §32). ONE sheet behind both handles -- the Export chip on the room's own
 * screen and the Export cell after PLAN: which document, which trade (every document's since DESIGN-imagemeter §37 --
 * Amit, 18 Dec 2026: "why wish list export does not have trade filter?"; a vendor's review's alone before), which
 * surfaces, and PDF or pictures. It writes nothing and reads nothing: Preview hands the four choices back, and a file
 * is written only under the preview, by Save to Downloads or Share.
 *
 * The four documents are radio rows in the pictures' order and the sheet opens on Mark. The scope of an estimate is
 * offered only while the room is frozen under an estimate number (RoomExport.canMake); until then its row is grey and
 * says why. The Trade row offers only the trades marked in the room for the picked document (RoomExport.trades; every
 * document's under `All`), and a trade the picked document has none of filters nothing. The six surfaces stand in the
 * ONE order, each with the picked document's count of the trade picked -- "none" for none (§37): a tap leaves one out
 * or takes it back in, and a surface whose four lines are not set reads "not set", takes no press and is named in the
 * Left-out line. A changed document or trade starts from its own surfaces again (RoomExport.byDefault).
 *
 * [blocked]: S5 refused this photo's own locked edit, so nothing of it may leave under R n -- the sheet says so, offers
 * "Take S5's frozen marks", and Preview takes no press until they are taken. [busy] is the line of a preview or a file
 * being made; the buttons wait for it.
 *
 * `All` (Amit, 16 Dec 2026: "why all layers are not exportable in one go?" -- "One tap, separate files";
 * DESIGN-imagemeter §34) is a fifth row after the four and no document: [onPreview] is handed [RoomExport.ALL] with no
 * surfaces, and its caller writes every document [RoomExport.allOf] gives as a file of its own, each of the trade
 * picked (§37). Under it the sheet picks no surface -- it lists each file with the surfaces its own choice starts
 * with -- and the row names, without a press, the documents left out.
 *
 * [prep] is edited IN PLACE, so [rev] -- survey prep's count of edits -- is READ here: the counts and the Left-out line
 * are redrawn after an edit made while the sheet is open, a laser reading among them (DESIGN-imagemeter §36).
 */
@Composable
internal fun SpExportSheet(
    room: String,
    prep: SurveyPrep.Prep,
    rev: Int,
    /** The room's L, W, H in use, mm. */
    l: Double, w: Double, h: Double,
    freeze: RoomFreeze.Freeze,
    /** The estimate number the room's scope would leave under, 0 while there is none. */
    estimate: Int,
    busy: String?,
    blocked: Boolean,
    modifier: Modifier,
    onTake: () -> Unit,
    onPreview: (doc: String, surfaces: List<String>, trade: String?, pictures: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    rev    // read: the counts and the Left-out line are redrawn after every edit of [prep] (§36)
    val tx = LocalTx.current
    var doc by remember { mutableStateOf(RoomExport.MARK) }
    var trade by remember { mutableStateOf<String?>(null) }
    var pictures by remember { mutableStateOf(false) }
    // All is not a document (16 Dec 2026, §34): it writes every document that can be made, each on its own surfaces
    val one = doc != RoomExport.ALL
    // the trade narrows EVERY document (§37), of the trades marked in the room for it; one it has none of is no filter
    val offered = RoomExport.trades(doc, prep)
    val tr = trade?.takeIf { it in offered }
    val all = RoomExport.allOf(prep, freeze, estimate, tr, l, w, h)
    var picked by remember(doc, tr) { mutableStateOf(if (one) RoomExport.byDefault(doc, prep, tr, l, w, h).toSet() else emptySet<String>()) }
    val counts = if (one) RoomExport.counts(doc, prep, tr) else emptyMap<String, Int>()
    val leftOut = RoomExport.leftOut(prep, l, w, h)
    fun docName(d: String): String = when (d) {
        RoomExport.MARK -> tx.common_mark
        RoomExport.CLIENT -> tx.quote_client_wish_list
        RoomExport.VENDOR -> tx.layer_vendor_review
        else -> tx.export_room_estimate
    }
    // a single photo's ONE surface is named Photo, and the sheet offers no other (DESIGN-imagemeter §35)
    fun surfaceName(s: String): String = SurveyPrep.photoName(tx, prep, s) ?: StepRoute.tabName(tx, s)
    LvSheet(modifier, 600) {
        LvHead(tx.export_room_title_x(room))
        LvLine(listOfNotNull(RoomFreeze.state(tx, freeze), RoomFreeze.estimate(tx, estimate)).joinToString(" · "), LV_FG)
        busy?.let { LvLine(it, LV_AMB) }
        if (blocked) {
            LvLine(tx.layer_take_blocks, LV_OUT)
            LvLine(tx.export_room_refused, LV_OUT)
            LvButton(tx.layer_take_button, Modifier.fillMaxWidth(), LV_GOLD, enabled = busy == null, fill = true) { onTake() }
        }
        for (d in RoomExport.DOCS) {
            val can = RoomExport.canMake(d, freeze, estimate)
            // why the scope of an estimate cannot be made yet: never frozen, open again, or no estimate number read
            val why = when {
                can -> null
                !freeze.ever -> tx.layer_rev_none
                !freeze.frozen -> tx.export_room_estimate_open
                else -> tx.layer_s5_not_read
            }
            LvRadio(docName(d), doc == d, can, why) { doc = d }
        }
        // All, after the four (§34): one press, a separate file of every document that can be made -- a document
        // that cannot be made of the room as it stands, or has nothing in it, is left out and NAMED under the row
        val out = RoomExport.DOCS.filter { d -> all.none { it.first == d } }
        LvRadio(tx.common_all, !one, all.isNotEmpty(),
            if (out.isEmpty()) null else tx.export_room_all_left_out_x(out.joinToString(", ") { docName(it) })) { doc = RoomExport.ALL }
        // every document's trade (§37, the t11 picture): the trades marked in this room, and no other
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            Text(tx.common_trade, color = LV_MUTED, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(tx.export_room_trades_marked, color = LV_MUTED, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            LvChip(tx.common_all_trades, tr == null, true) { trade = null }
            for (id in offered) LvChip(Trades.name(tx, id), tr == id, true) { trade = id }
        }
        Text(tx.workphase_surfaces, color = LV_MUTED, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        // All picks no surface here: each file is on the surfaces its own choice starts with, and says which
        if (!one) for ((d, on) in all)
            LvLine(listOf(docName(d), on.joinToString(", ") { surfaceName(it) }).filter { it.isNotEmpty() }.joinToString(" · "), LV_FG)
        if (one) for (row in RoomExport.surfacesOf(prep).chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (s in row) {
                    val ready = s !in leftOut
                    LvSurface(surfaceName(s), if (!ready) tx.common_not_set else counts[s]?.takeIf { it > 0 }?.toString() ?: tx.export_room_none,
                        ready && s in picked, ready, Modifier.weight(1f)) { picked = if (s in picked) picked - s else picked + s }
                }
            }
        }
        if (leftOut.isNotEmpty())
            LvLine(tx.export_left_out_x_x(room = room, s = leftOut.joinToString(", ") { surfaceName(it) }))
        Text(tx.export_room_file, color = LV_MUTED, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            LvChip("PDF", !pictures, true) { pictures = false } // text:value a format name, Latin in every language
            LvChip(tx.export_room_pictures, pictures, true) { pictures = true }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LvButton(tx.common_cancel, Modifier.weight(1f), LV_LINE, enabled = busy == null) { onClose() }
            Spacer(Modifier.weight(0.5f))
            // the scope of an estimate has its page whatever the surfaces; every other file needs one surface in it;
            // All needs one document that can be made (its surfaces are each document's own, so none is sent)
            LvButton(tx.export_room_preview, Modifier.weight(1.3f), LV_GOLD,
                enabled = busy == null && !blocked && (if (one) picked.isNotEmpty() || doc == RoomExport.ESTIMATE else all.isNotEmpty()), fill = true) {
                onPreview(doc, SurfaceOrder.DISPLAY.filter { it in picked }, tr, pictures)
            }
        }
    }
}

/** One document of the export sheet, as a radio row: the ring is gold and filled while [on]; [note], under the words,
 *  says why a row that cannot be picked is grey. A row that is on, or not [enabled], takes no press. */
@Composable
private fun LvRadio(text: String, on: Boolean, enabled: Boolean, note: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Color(0xFF2A2D25) else LV_CHIP)
        .clickable(enabled = enabled && !on) { onClick() }.padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp).border(1.5.dp, if (on) LV_GOLD else if (enabled) LV_MUTED else LV_DIM, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center) {
            if (on) Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(LV_GOLD))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text, color = if (enabled) LV_FG else LV_DIM, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
            note?.let { LvLine(it) }
        }
    }
}

/** One surface of the export sheet: its name over the picked document's count, gold-edged while it is in the file;
 *  grey, with "not set" under it and no press, while it is not [enabled] -- its four lines are not set. */
@Composable
private fun LvSurface(name: String, under: String, on: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(8.dp)).background(if (on) Color(0xFF2A2D25) else LV_CHIP)
        .border(1.dp, if (on) LV_GOLD else LV_LINE, RoundedCornerShape(8.dp))
        .clickable(enabled = enabled) { onClick() }.padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, color = if (enabled) LV_FG else LV_DIM, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(under, color = if (on) LV_GOLD else if (enabled) LV_MUTED else LV_DIM, fontSize = 11.sp, maxLines = 1, softWrap = false)
    }
}

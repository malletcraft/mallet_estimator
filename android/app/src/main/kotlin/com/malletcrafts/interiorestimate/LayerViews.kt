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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.malletcrafts.interiorestimate.pano.RoomFreeze
import com.malletcrafts.interiorestimate.pano.StepRoute
import com.malletcrafts.interiorestimate.pano.SurveyPrep

/*
 * LAYERS ON A PHOTO, AS SURVEY PREP SHOWS THEM (S2 APK; Amit, 6 Dec 2026: "Yes, build this";
 * docs/s2-proposals/2026-12-06-revisions/, android/docs/port63/DESIGN-layers.md). Three pieces, each drawn here and
 * driven by survey prep:
 *
 *  - SpLayerRow: the 36 dp row over the photo -- the switch (All, Survey, Wish list, Vendor, each with its count on
 *    this photo), the picked item's cell ("FD1 ▸", the visible handle to its layer, tie and answer) and, apart past a
 *    divider, the room's cell ("❄ Freeze R2", with "Estimate E3" under it) that opens the room's sheet.
 *  - SpItemSheet: one item's layer (Move to), a wish's tie to a surveyed mark, and the vendor's answer to a wish.
 *  - SpRoomSheet: Freeze (warns and allows, listing the unanswered wishes), Unfreeze (a reason, the project manager),
 *    the room's revisions, the project's estimates, and what changed (+ new / ~ changed / – removed).
 *
 * Every rule -- what is shown, what is held, the counts, the words of a state -- is :pano's (Layers, RoomFreeze),
 * tested there; these only draw and hand the taps back.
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
 * THE LAYER ROW (36 dp; DESIGN-layers §2): the switch's four segments, each "<name> <count on this photo>", the one
 * shown gold; when an item is picked, its "<code> ▸" cell; then, apart, the room's cell. In portrait it stands where
 * the phase band stood, over the bar; in landscape ([land]) over the foot of the photo, on black.
 */
@Composable
internal fun SpLayerRow(
    prep: SurveyPrep.Prep, surface: String, view: String, picked: String?, freeze: RoomFreeze.Freeze, estimate: Int,
    land: Boolean, onView: (String) -> Unit, onItem: () -> Unit, onRoom: () -> Unit, modifier: Modifier = Modifier,
) {
    val tx = LocalTx.current
    val counts = Layers.counts(prep, surface)
    Row(modifier.fillMaxWidth().height(36.dp)
        .let { if (land) it.clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)).background(LV_ROW_BG) else it }
        .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            for (v in Layers.VIEWS) {
                val on = v == view
                Row(Modifier.fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(if (on) LV_GOLD else LV_CHIP)
                    .clickable { onView(v) }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (v != Layers.ALL) Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(layerDot(v)))
                    Text(Layers.segment(tx, v), color = if (on) Color(0xFF1A1A12) else LV_FG, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    Text((counts[v] ?: 0).toString(), color = if (on) Color(0xFF1A1A12) else LV_MUTED, fontSize = 11.sp,
                        maxLines = 1, softWrap = false)
                }
            }
        }
        if (picked != null) {
            Box(Modifier.fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(Color.Black)
                .border(1.5.dp, LV_GOLD, RoundedCornerShape(7.dp)).semantics { contentDescription = tx.layer_move_to }
                .clickable { onItem() }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text("$picked ▸", color = LV_GOLD, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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

/**
 * ONE ITEM'S LAYER, TIE AND ANSWER (DESIGN-layers §3), opened from the picked item's cell. [stage] is survey prep's
 * gate (Layers.gate): what it holds is said in amber at the top and its controls go grey -- a frozen room's wishes and
 * Vendor marks hold everything; the Vendor view holds a wish's layer and tie, never its answer. While the room is
 * frozen nothing moves between layers, Survey included: the move would change the locked Wish list.
 */
@Composable
internal fun SpItemSheet(
    prep: SurveyPrep.Prep, id: String, stage: Int?, modifier: Modifier,
    onMove: (String) -> Unit, onTie: (String) -> Unit, onUntie: () -> Unit,
    onAnswer: (String, String) -> Unit, onClear: () -> Unit, onClose: () -> Unit,
) {
    val tx = LocalTx.current
    val e = Layers.entry(prep, id) ?: return
    val hold = Layers.hold(e.extra, stage)
    val frozen = Layers.frozenOf(stage)
    val sf = prep.surfaces[e.surface]
    val answer = if (e.layer == Layers.WISH && sf != null) Layers.answerOn(sf, id) else null
    var note by remember(id, answer?.note) { mutableStateOf(answer?.note ?: "") }
    LvSheet(modifier, 520) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(e.code, color = LV_GOLD, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(layerDot(e.layer)))
            Text(Layers.name(tx, e.layer), color = LV_FG, fontSize = 12.sp)
        }
        hold?.let { LvLine(Layers.refuse(tx, e.code, it), LV_AMB) }

        LvHead(tx.layer_move_x_to(e.code))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (l in Layers.LAYERS) LvChip(Layers.name(tx, l), e.layer == l, hold == null && !frozen, layerDot(l)) { onMove(l) }
        }

        if (e.layer == Layers.WISH && e.list == Layers.ELS && !e.note) {
            val tied = Layers.tiedTo(prep, id)
            LvHead(tx.layer_tie)
            val can = Layers.tieable(prep, id)
            if (can.isEmpty()) LvLine(tx.layer_tie_none)
            else Row(Modifier.horizontalScroll(rememberScrollState()).semantics { contentDescription = tx.layer_tie_x_to(e.code) },
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (m in can) LvChip(m.code, tied?.id == m.id, hold == null) { onTie(m.id) }
            }
            if (tied != null) LvButton(tx.layer_untie_x(tied.code), Modifier, LV_LINE, enabled = hold == null) { onUntie() }
        }

        if (e.layer == Layers.WISH && !e.note) {
            val can = hold != Layers.Hold.FROZEN
            LvHead(tx.layer_ans_title_x(e.code))
            if (answer == null) LvLine(tx.layer_ans_none)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (a in Layers.ANSWERS) LvChip(Layers.answerWord(tx, a), answer?.ans == a, can) { onAnswer(a, note) }
            }
            LvField(note, tx.layer_ans_note, { if (can) note = it.take(500) }, single = true,
                onDone = { if (can && answer != null && note.trim() != answer.note) onAnswer(answer.ans, note) })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LvButton(tx.common_close, Modifier.weight(1f), LV_LINE) {
                    // a note typed and not yet sent with Done is kept with the answer it belongs to
                    if (can && answer != null && note.trim() != answer.note) onAnswer(answer.ans, note)
                    onClose()
                }
                Spacer(Modifier.weight(0.4f))
                LvButton(tx.layer_ans_clear, Modifier.weight(1f), LV_OUT, enabled = can && answer != null) { onClear() }
            }
        } else {
            LvButton(tx.common_close, Modifier.fillMaxWidth(), LV_LINE) { onClose() }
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

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026, on the static pictures: "Yes, this layout"; "One build, colour next").
 *
 * One bar at the foot of the Mark screen replaces the + row, the grip on the photo's bottom edge and the slide-up
 * panel's row of acts. Left to right, each an icon with a WORD under it: Add (+) | the type used last (the two are the
 * split button of [PlusBar]) · Undo · Redo · (Next, while a figure is unread) · Tools · a thin divider · Delete.
 *
 * THE TOOLS CELL OPENS THE SECOND ROW (Amit, 2 Dec 2026, with 0.3.367 on his phone: the handle was "not easy to
 * pull"; his answer: "▲ button in the bar"; the pictures, 3 Dec 2026: "Yes, build this"). The thin handle that stood
 * on the bar's top edge is gone, and nothing is dragged: [TOOLS] is a cell of the bar's own size, ▲ while the second
 * row is down and ▼, lit, while it is up, and one tap toggles it. THE SECOND ROW, over the photo's foot: Lock ·
 * Duplicate · Fine move · Four corners (or Rectangle) · Lock all · Details · Colour · More -- More left the bar for the
 * row's end, so that Delete is the bar's LAST cell and stands alone beyond the divider. Under Layers Details leaves
 * the row and the gold box's one sheet opens what it opened (18 Dec 2026; [second]; DESIGN-imagemeter §37).
 * In landscape the bar is a COLUMN at the far right, the second row a second column beside it.
 *
 * THE COLOUR CELL (Amit, 13 Dec 2026, on the static pictures: "s good"; "Every mark of that type"; "On this phone
 * only"; "Yes, build it"; DESIGN-imagemeter §29) is the second row's, after Details and before More: a swatch in the
 * colour in force of the picked mark's type ([MarkColours]) over the word Colour. A tap closes the row and opens the
 * sheet of [MarkColours.SWATCHES]. The first row is as it was: it has no cell for a colour. In landscape the second
 * column has room for seven cells and the Colour cell is not drawn ([LAND_ROW2]).
 *
 * Pure: the order, the widths on the 360 dp phone, what is grey and what a grey Delete says are tested here; the
 * screen only draws.
 */
object ToolBar {

    const val ADD = "add"
    const val LAST = "last"
    const val UNDO = "undo"
    const val REDO = "redo"
    const val NEXT = "next"
    const val TOOLS = "tools"
    const val DELETE = "delete"

    /** The last cell of the SECOND row ([ROW2]): what the ⋮ menu held. Not a cell of the bar. */
    const val MORE = "more"

    /** The bar's cells in order -- left to right, top to bottom in landscape. [NEXT] (the next unmeasured figure)
     *  stands only while one waits ([next]), after Redo; [TOOLS] closes the cells pressed often, and [DELETE] is
     *  last, alone beyond the divider. */
    fun items(next: Boolean): List<String> = listOfNotNull(ADD, LAST, UNDO, REDO, if (next) NEXT else null, TOOLS, DELETE)

    /** The thin divider stands directly BEFORE this cell: Delete is apart from everything pressed often. */
    const val DIVIDER_BEFORE = DELETE

    /** The phone the bar is drawn for, dp wide (a Xiaomi Mi A3). */
    const val PHONE_DP = 360

    /** The least a cell may be on its short side, dp: a finger's target. */
    const val CELL_MIN_DP = PlusBar.HANDLE_DP

    /** The bar's own margin at each end, dp. */
    const val SIDE_DP = 2

    /** The divider with its clear space, dp: [DeleteGuard.CLEAR_DP] and a one-dp line. */
    const val DIVIDER_DP = DeleteGuard.CLEAR_DP + 1

    /** One cell's width on a bar [widthDp] wide: 48 with the Next cell on 360 dp, 56 without. */
    fun cellDp(widthDp: Int, next: Boolean): Int = (widthDp - 2 * SIDE_DP - DIVIDER_DP) / items(next).size

    /** What the bar takes with cells [cellDp] wide: never over the width it was cut from. */
    fun widthDp(cellDp: Int, next: Boolean): Int = 2 * SIDE_DP + DIVIDER_DP + cellDp * items(next).size

    /** The bar's one row of cells, dp: an icon and one line of a word. With the 18 dp handle strip gone the bar is
     *  16 dp lower than the 68 dp it was, as the approved picture has it, and the photo has those 16 dp. */
    const val ROW_DP = 52

    /** The portrait bar's whole height, dp -- what [StepRoute.toolRowDp] gives the photo's budget: the row alone. */
    fun heightDp(): Int = ROW_DP

    /** LANDSCAPE: the column's width, dp. */
    const val LAND_WIDTH_DP = 56

    /** LANDSCAPE: one cell's height, dp. */
    const val LAND_CELL_DP = 48

    /** LANDSCAPE: what the photo gives up at the far right, dp -- the column alone. */
    fun landTakesDp(): Int = LAND_WIDTH_DP

    /**
     * WHAT TAKES THE FINGER, dp: the least a touch area is in its short dimension. Every cell of the bar is at least
     * this on both sides ([cellDp], [ROW_DP]); the top bar's Save is this high to the finger in landscape too
     * ([reachBelowDp]).
     */
    const val HIT_DP = 48

    /** What a control [ownDp] high, with [aboveDp] of touch area over it already, still needs under it to be [HIT_DP] high, dp. */
    fun reachBelowDp(aboveDp: Float, ownDp: Float): Float = (HIT_DP - aboveDp - ownDp).coerceAtLeast(0f)

    /** LANDSCAPE: the column's height, dp -- six cells (no Next cell there) and the divider. It must fit
     *  [StepRoute.LAND_COLUMN_DP]. */
    fun landHeightDp(): Int = items(false).size * LAND_CELL_DP + DIVIDER_DP

    // ---- the second row ----

    const val SHAPE = "shape"
    const val DETAILS = "details"

    /** The Colour cell: the colour of the picked mark's type ([MarkColours]). */
    const val COLOUR = "colour"

    /** The second row's cells in order: the six acts on a picked item, [COLOUR], and [MORE] last. */
    val ROW2: List<String> = listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SHAPE, SurveyPrepEdit.LOCK_ALL, DETAILS, COLOUR, MORE)

    /** One cell's width in portrait on a row [widthDp] wide, dp: EIGHT EQUAL cells -- 45 on the 360 dp phone, as the
     *  approved picture of 13 Dec 2026 has them. That is 3 under [CELL_MIN_DP] across; the row is [ROW2_ROW_DP] high,
     *  so the finger still has more than [HIT_DP] one way, as it has in landscape ([LAND_ROW2_CELL_DP]). */
    fun row2CellDp(widthDp: Int): Int = widthDp / ROW2.size

    /** The second row's height in portrait, dp: an icon over a word of up to TWO lines ("Fine move", "Four corners"),
     *  which an equal cell has no width to write on one. */
    const val ROW2_ROW_DP = 60

    /** LANDSCAPE: the second column's width, dp. */
    const val LAND_ROW2_WIDTH_DP = 72

    /** LANDSCAPE: one cell's height in the second column, dp. Seven cells of [LAND_CELL_DP] would stand 336 dp high
     *  in a column of 324 ([StepRoute.LAND_COLUMN_DP]); at 46 they take 322. The cell is [LAND_ROW2_WIDTH_DP] wide,
     *  so the finger still has more than [HIT_DP] one way. */
    const val LAND_ROW2_CELL_DP = 46

    /** LANDSCAPE: the second column's cells -- [ROW2] WITHOUT [COLOUR]. Eight cells of [LAND_ROW2_CELL_DP] would stand
     *  368 dp high in the column of 324, and a cell is not made lower than that: the colour of a type is chosen with
     *  the phone upright, and what was chosen is drawn either way. */
    val LAND_ROW2: List<String> = ROW2 - COLOUR

    /** LANDSCAPE: the second column's height, dp. It must fit [StepRoute.LAND_COLUMN_DP]. */
    fun landRow2HeightDp(): Int = LAND_ROW2.size * LAND_ROW2_CELL_DP

    /** One cell of the second row: [act] is what the screen runs (null: [DETAILS], [COLOUR], [MORE], or nothing to
     *  run), [on] false is grey. [colour] is the [COLOUR] cell's swatch, 0xRRGGBB: the colour in force of the picked
     *  mark's type; null in every other cell, and in that one while it is grey. */
    class Slot(val id: String, val act: String?, val text: String, val aria: String, val on: Boolean, val colour: Int? = null)

    /** THE TYPE WHOSE COLOUR THE COLOUR CELL CHANGES with [id] picked: a mark's type, whatever its layer, its state or
     *  its lock -- the colour is a setting of this phone, not a change of the mark. Null when nothing is picked and
     *  for an item that has no type: a Line, an area, a kept Tape, a kept chain, the reference rectangle. Null for a
     *  Note too ([MarkLife.isNote]): its pin is drawn in fixed colours ([NotePin]), so a colour chosen for its type
     *  would not show on the pin. */
    fun colourType(p: SurveyPrep.Prep, id: String?): SurveyPrep.MarkType? =
        id?.let { p.markById(it) }?.takeUnless { (_, m) -> MarkLife.isNote(m) }?.let { (s, m) -> SurveyPrep.typeOf(s, m.t) }

    /**
     * THE SECOND ROW with [id] picked (null: nothing). Always the same cells in [ROW2]'s order -- eight, seven under
     * Layers (below) -- so nothing moves under the finger: a cell is lit exactly when the picked item has that act ([MarkSheet.acts], the same rule the slide-up
     * panel's cells had -- the phase, the lock and the kind of item decide), Details when the item has a sheet
     * ([MarkSheet.opens]), and Colour when it is a mark that is no Note ([colourType]). With nothing picked the six
     * acts and Colour are grey: Lock all works from a picked item. [MORE], the last, opens the menu and asks for no
     * picked item: it is ALWAYS lit. [placedAs] is what this capture's chip was cycled to ([PhaseTools.copyOk]:
     * Duplicate asks it), and has no default.
     *
     * DETAILS LEAVES THE ROW UNDER LAYERS (Amit, 18 Dec 2026, his phone test of 0.3.396: "too many click to reach
     * there"; "if any operation needs to be done agains a mark type id, user should use top golden box of id being
     * displayed"; DESIGN-imagemeter §37): on a gate ([Layers.isGate]) the row is SEVEN cells -- [DETAILS] is not one of
     * them; the gold box's one sheet is the way in, and its type line opens what Details opened. On an old stage the
     * row is the eight it was.
     */
    fun second(tx: Tx, p: SurveyPrep.Prep, id: String?, stage: Int?, placedAs: String?): List<Slot> {
        val a = if (id != null && p.itemById(id) != null) MarkSheet.acts(tx, p, id, stage, placedAs, shape = true) else MarkSheet.Acts.NONE
        fun cell(k: String): MarkSheet.Cell? = a.all.firstOrNull { it.id == k }
        fun slot(k: String, grey: String): Slot = cell(k)?.let { Slot(k, k, it.text, it.aria, true) } ?: Slot(k, null, grey, grey, false)
        val shaped = cell(SurveyPrepEdit.SHAPE_FREE) ?: cell(SurveyPrepEdit.SHAPE_BOX)
        val details = id != null && MarkSheet.opens(p, id)
        val type = colourType(p, id)
        return listOfNotNull(
            slot(SurveyPrepEdit.LOCK, tx.common_lock),
            slot(SurveyPrepEdit.DUPLICATE, tx.common_duplicate),
            slot(MarkSheet.FINE, tx.sp_sheet_fine_move),
            shaped?.let { Slot(SHAPE, it.id, it.text, it.aria, true) }
                ?: Slot(SHAPE, null, tx.sp_shape_four_corners, tx.sp_shape_four_corners, false),
            slot(SurveyPrepEdit.LOCK_ALL, tx.common_lock_all),
            if (Layers.isGate(stage)) null else Slot(DETAILS, null, tx.app_details, tx.app_details, details),
            Slot(COLOUR, null, tx.sp_bar_colour, tx.sp_bar_colour, type != null, type?.colour),
            Slot(MORE, null, tx.common_more_2, tx.common_more_2, true),
        )
    }

    /** What the screen draws of [second]'s cells: every one in portrait, [LAND_ROW2]'s seven in landscape. */
    fun drawn(slots: List<Slot>, land: Boolean): List<Slot> = if (land) slots.filter { it.id in LAND_ROW2 } else slots

    /** What a tap on a lit second-row [act] is refused with, null when it runs: a lock the model does not open
     *  ([SurveyPrepEdit.unlockRefusal]) and Lock all in a phase that has no bulk acts ([PhaseTools.refuseBulk]).
     *  The shape acts answer for themselves ([MarkSheet.shapeStep]). */
    fun refusal(tx: Tx, p: SurveyPrep.Prep, id: String, act: String, stage: Int?): String? = when (act) {
        SurveyPrepEdit.LOCK -> SurveyPrepEdit.unlockRefusal(tx, p, id)
        SurveyPrepEdit.LOCK_ALL -> if (PhaseTools.bulk(stage)) null else PhaseTools.refuseBulk(tx, stage)
        else -> null
    }

    // ---- Delete ----

    /** [NONE]: nothing picked, grey and silent. [READY]: red, one tap deletes. [GUARDED]: grey, and a tap says why. */
    enum class DeleteState { NONE, READY, GUARDED }

    class Delete(val state: DeleteState, val reason: String?)

    /**
     * WHAT THE DELETE CELL IS with [id] picked. The guard is the model's, in the screen's own order and not one rule
     * weaker: the reference rectangle stays ([SurveyRef.noDelete]); the phase decides ([PhaseTools.delOk]); a locked
     * item is unlocked first ([SurveyPrepEdit.refusal]); and, on an old stage, a mark PAST Existing is never deleted
     * from the bar -- what happens to it is a change of its state, under Details. A Line, an area, a Tape and a chain
     * are deleted as before. UNDER LAYERS ANY MARK IS DELETED UNTIL FREEZE (Amit, 18 Dec 2026, his phone test of
     * 0.3.396: "when grey delete is clicked … it says delete is off, change its state under details . but when details
     * is clicked, no option to change its state"; his answer "Any mark until Freeze"; DESIGN-imagemeter §37): a state
     * kept from an older build no longer greys it -- only a frozen room ([PhaseTools.delOk]), the reference and a lock.
     */
    fun delete(tx: Tx, p: SurveyPrep.Prep, id: String?, stage: Int?): Delete {
        if (id == null) return Delete(DeleteState.NONE, null)
        if (SurveyRef.isId(id)) return Delete(DeleteState.GUARDED, SurveyRef.noDelete(tx))
        val o = p.itemById(id) ?: return Delete(DeleteState.NONE, null)
        if (!PhaseTools.delOk(p, id, stage)) return Delete(DeleteState.GUARDED, PhaseTools.refuseText(tx, p, id, stage))
        if (o.locked) return Delete(DeleteState.GUARDED, SurveyPrepEdit.refusal(tx, o.code))
        val mark = p.markById(id)?.second
        if (mark != null && !Layers.isGate(stage) && MarkLife.deleteWord(mark) != MarkLife.DeleteWord.DELETE)
            return Delete(DeleteState.GUARDED, tx.sp_bar_delete_past)
        return Delete(DeleteState.READY, null)
    }

    /**
     * THE REASON DELETE IS OFF STANDS IN VIEW (Amit, 16 Dec 2026, his phone test of 0.3.387: "its confusing when i can
     * delete and when can not"; DESIGN-imagemeter §34): while the picked item cannot be deleted, ONE line over the foot
     * of the photo says so WITHOUT a tap -- it names Delete and quotes the guard's own reason, the text the grey cell's
     * tap has always said (the reference rectangle, the phase or a frozen room, a lock, a mark past Existing on an old stage). Null
     * with nothing picked and while Delete is ready: a line that always stood would say nothing. It is [delete]'s own
     * answer, so the line can never disagree with the cell.
     */
    fun deleteLine(tx: Tx, p: SurveyPrep.Prep, id: String?, stage: Int?): String? {
        val d = delete(tx, p, id, stage)
        return if (d.state == DeleteState.GUARDED) d.reason?.let { tx.sp_bar_delete_off_x(it) } else null
    }

    /** Whether the bar's cell [item] is lit: Add and the type used last only where the phase places anything
     *  ([canAdd]: the bar stands in every phase, and at Estimation and Client approved, where nothing new is marked,
     *  its first two cells are grey and take no tap), Undo and Redo by their stacks, Delete only when [READY]; Next
     *  and Tools always. A grey Delete that is [GUARDED] still takes the tap, to say its reason. */
    fun lit(item: String, canUndo: Boolean, canRedo: Boolean, delete: DeleteState, canAdd: Boolean): Boolean = when (item) {
        ADD, LAST -> canAdd
        UNDO -> canUndo
        REDO -> canRedo
        DELETE -> delete == DeleteState.READY
        else -> true
    }
}

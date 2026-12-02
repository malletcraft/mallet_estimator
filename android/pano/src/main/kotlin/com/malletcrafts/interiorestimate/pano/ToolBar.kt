package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026, on the static pictures: "Yes, this layout"; "One build, colour next").
 *
 * One bar at the foot of the Mark screen replaces the + row, the grip on the photo's bottom edge and the slide-up
 * panel's row of acts. Left to right, each an icon with a WORD under it: Add (+) | the type used last (the two are the
 * split button of [PlusBar]) · Undo · Redo · a thin divider · Delete · More. A small HANDLE on its top edge pulls up a
 * SECOND ROW over the photo's foot: Lock · Duplicate · Fine move · Four corners (or Rectangle) · Lock all · Details.
 * In landscape the bar is a COLUMN at the far right, its handle on its left edge, the second row a second column.
 * The colour of a mark type is the NEXT build: there is no place kept for it here.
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
    const val DELETE = "delete"
    const val MORE = "more"

    /** The bar's cells in order -- left to right, top to bottom in landscape. [NEXT] (the next unmeasured figure)
     *  stands only while one waits ([next]), after Redo and before the divider. */
    fun items(next: Boolean): List<String> = listOfNotNull(ADD, LAST, UNDO, REDO, if (next) NEXT else null, DELETE, MORE)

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

    /** The strip the handle stands in, on the bar's top edge, dp. */
    const val HANDLE_STRIP_DP = 18

    /** The row of cells under it, dp: an icon and one line of a word. */
    const val ROW_DP = 50

    /** The portrait bar's whole height, dp -- what [StepRoute.toolRowDp] gives the photo's budget. */
    fun heightDp(): Int = HANDLE_STRIP_DP + ROW_DP

    /** LANDSCAPE: the column's width, dp. */
    const val LAND_WIDTH_DP = 56

    /** LANDSCAPE: the strip on the column's LEFT edge the handle stands in, dp. */
    const val LAND_HANDLE_DP = 16

    /** LANDSCAPE: one cell's height, dp. */
    const val LAND_CELL_DP = 48

    /** LANDSCAPE: what the photo gives up at the far right, dp. */
    fun landTakesDp(): Int = LAND_HANDLE_DP + LAND_WIDTH_DP

    /**
     * WHAT TAKES THE FINGER, dp: the least a touch area is in its short dimension. The handle's strip is DRAWN
     * [HANDLE_STRIP_DP] thin ([LAND_HANDLE_DP] in landscape) so the photo keeps its room; its touch area is this deep,
     * reaching past the strip by [handleReachDp]. The top bar's Save is this high to the finger in landscape too.
     */
    const val HIT_DP = 48

    /** The handle's touch area ALONG the bar, dp, centred on the pill: a tap on the photo beside it still reaches the photo. */
    const val HANDLE_HIT_ALONG_DP = 64

    /** How far the handle's touch area reaches past its strip, dp: up over the photo's foot in portrait, left in landscape. */
    fun handleReachDp(land: Boolean): Int = HIT_DP - if (land) LAND_HANDLE_DP else HANDLE_STRIP_DP

    /** What a control [ownDp] high, with [aboveDp] of touch area over it already, still needs under it to be [HIT_DP] high, dp. */
    fun reachBelowDp(aboveDp: Float, ownDp: Float): Float = (HIT_DP - aboveDp - ownDp).coerceAtLeast(0f)

    /** LANDSCAPE: the column's height, dp -- six cells (no Next cell there) and the divider. It must fit
     *  [StepRoute.LAND_COLUMN_DP]. */
    fun landHeightDp(): Int = items(false).size * LAND_CELL_DP + DIVIDER_DP

    // ---- the second row ----

    const val SHAPE = "shape"
    const val DETAILS = "details"

    /** The second row's cells in order. */
    val ROW2: List<String> = listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SHAPE, SurveyPrepEdit.LOCK_ALL, DETAILS)

    /** Their widths in portrait, dp, in that order: each a finger's target, together within the phone. */
    val ROW2_DP: List<Int> = listOf(52, 58, 58, 72, 62, 54)

    /** The second row's height in portrait, dp. */
    const val ROW2_ROW_DP = 50

    /** LANDSCAPE: the second column's width, dp; its cells are [LAND_CELL_DP] high. */
    const val LAND_ROW2_WIDTH_DP = 72

    /** One cell of the second row: [act] is what the screen runs (null: [DETAILS], or nothing to run), [on] false
     *  is grey. */
    class Slot(val id: String, val act: String?, val text: String, val aria: String, val on: Boolean)

    /**
     * THE SECOND ROW with [id] picked (null: nothing). Always six cells in [ROW2]'s order, so nothing moves under the
     * finger: a cell is lit exactly when the picked item has that act ([MarkSheet.acts], the same rule the slide-up
     * panel's cells had -- the phase, the lock and the kind of item decide), and Details when the item has a sheet
     * ([MarkSheet.opens]). With nothing picked all six are grey: Lock all works from a picked item. [placedAs] is
     * what this capture's chip was cycled to ([PhaseTools.copyOk]: Duplicate asks it), and has no default.
     */
    fun second(tx: Tx, p: SurveyPrep.Prep, id: String?, stage: Int?, placedAs: String?): List<Slot> {
        val a = if (id != null && p.itemById(id) != null) MarkSheet.acts(tx, p, id, stage, placedAs, shape = true) else MarkSheet.Acts.NONE
        fun cell(k: String): MarkSheet.Cell? = a.all.firstOrNull { it.id == k }
        fun slot(k: String, grey: String): Slot = cell(k)?.let { Slot(k, k, it.text, it.aria, true) } ?: Slot(k, null, grey, grey, false)
        val shaped = cell(SurveyPrepEdit.SHAPE_FREE) ?: cell(SurveyPrepEdit.SHAPE_BOX)
        val details = id != null && MarkSheet.opens(p, id)
        return listOf(
            slot(SurveyPrepEdit.LOCK, tx.common_lock),
            slot(SurveyPrepEdit.DUPLICATE, tx.common_duplicate),
            slot(MarkSheet.FINE, tx.sp_sheet_fine_move),
            shaped?.let { Slot(SHAPE, it.id, it.text, it.aria, true) }
                ?: Slot(SHAPE, null, tx.sp_shape_four_corners, tx.sp_shape_four_corners, false),
            slot(SurveyPrepEdit.LOCK_ALL, tx.common_lock_all),
            Slot(DETAILS, null, tx.app_details, tx.app_details, details),
        )
    }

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
     * item is unlocked first ([SurveyPrepEdit.refusal]); and a mark PAST Existing is never deleted from the bar -- what
     * happens to it is a change of its state, under Details. A Line, an area, a Tape and a chain are deleted as before.
     */
    fun delete(tx: Tx, p: SurveyPrep.Prep, id: String?, stage: Int?): Delete {
        if (id == null) return Delete(DeleteState.NONE, null)
        if (SurveyRef.isId(id)) return Delete(DeleteState.GUARDED, SurveyRef.noDelete(tx))
        val o = p.itemById(id) ?: return Delete(DeleteState.NONE, null)
        if (!PhaseTools.delOk(p, id, stage)) return Delete(DeleteState.GUARDED, PhaseTools.refuseText(tx, p, id, stage))
        if (o.locked) return Delete(DeleteState.GUARDED, SurveyPrepEdit.refusal(tx, o.code))
        val mark = p.markById(id)?.second
        if (mark != null && MarkLife.deleteWord(mark) != MarkLife.DeleteWord.DELETE)
            return Delete(DeleteState.GUARDED, tx.sp_bar_delete_past)
        return Delete(DeleteState.READY, null)
    }

    /** Whether the bar's cell [item] is lit: Add and the type used last only where the phase places anything
     *  ([canAdd]: the bar stands in every phase, and at Estimation and Client approved, where nothing new is marked,
     *  its first two cells are grey and take no tap), Undo and Redo by their stacks, Delete only when [READY]; the
     *  rest always. A grey Delete that is [GUARDED] still takes the tap, to say its reason. */
    fun lit(item: String, canUndo: Boolean, canRedo: Boolean, delete: DeleteState, canAdd: Boolean): Boolean = when (item) {
        ADD, LAST -> canAdd
        UNDO -> canUndo
        REDO -> canRedo
        DELETE -> delete == DeleteState.READY
        else -> true
    }

    // ---- the handle ----

    /** How far the handle is dragged before the second row answers, dp. */
    const val PULL_DP = 10f

    /** The second row after a drag of [dragDp] along the handle's way -- NEGATIVE is up (leftwards in landscape),
     *  which opens; positive closes; a shorter drag leaves it as it was. A tap toggles. */
    fun pulled(open: Boolean, dragDp: Float): Boolean = when {
        dragDp <= -PULL_DP -> true
        dragDp >= PULL_DP -> false
        else -> open
    }
}

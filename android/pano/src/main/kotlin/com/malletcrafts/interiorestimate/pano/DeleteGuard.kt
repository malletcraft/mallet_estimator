package com.malletcrafts.interiorestimate.pano

/**
 * DELETE CANNOT BE PRESSED BY ACCIDENT (port 63 slice F1, 16 Nov 2026). Amit, the same evening, with build 0.3.337 --
 * the first with port 63's measuring screen -- on his phone: "also navigation button and D2 aer very close where d2
 * get accidentally fired. same for delete button for any item."
 *
 * He asked for DISTANCE, so there is no confirm and no second tap: the one way an item of survey prep -- a mark, a
 * Tape, a Line, an area, a chain -- is deleted by one tap stands [CLEAR_DP] clear of whatever else takes a press, at
 * the END of what it is part of, and is drawn apart. A delete is one ↶ step and the screen says what went ("FD1
 * deleted", with UNDO), so a slip is seen and taken back at once.
 *
 * DELETE HAS ONE PLACE (Amit, 1 Dec 2026: "Delete in the bar"; it replaces the slide-up panel's last act of port 63
 * slice I2b): THE ONE TOOLBAR's Delete cell ([ToolBar.DELETE]), LAST and APART -- after a divider that stands
 * [CLEAR_DP] wide ([ToolBar.DIVIDER_DP]) from the cell before it, with nothing beyond it (since the pictures of
 * 3 Dec 2026 More is the last cell of the second row) -- in this ink ([INK]) while an item that
 * may be deleted is picked, and grey otherwise ([ToolBar.delete]). Everything else that deleted by one tap is GONE,
 * not hidden:
 *  - the slide-up panel has no acts, so no Delete (it is what the second row's Details opens);
 *  - THE LONG-PRESS MENU, whose delete row F1 had moved to its foot, is gone: a long press opens the panel;
 *  - THE FLOATING TRASH beside the held item, on the photo and on the 360, is gone.
 * The panel deletes nothing by one tap (a Drop is its why and Done), and More's clears and Start over take two taps:
 * none of them changed.
 *
 * Pure numbers and one ordering rule, so they are tested here; :app only draws from them.
 */
object DeleteGuard {

    /** How far a delete control stands from the nearest thing that takes a press, dp. */
    const val CLEAR_DP = 16

    /** The delete control's icon and word, 0xRRGGBB: the delete red the long-press menu had (v42.css .ctxm: #FF8A8A),
     *  and never [NEIGHBOUR] -- so it is not one more gold button. */
    const val INK = 0xFF8A8A

    /** The gold of what is picked on the same screen (SurveyPrepScreen's SP_GOLD). */
    const val NEIGHBOUR = 0xE0B040

    /** [rows] with its delete row(s) LAST, every other row in the order it had. */
    fun <T> last(rows: List<T>, isDelete: (T) -> Boolean): List<T> = rows.filterNot(isDelete) + rows.filter(isDelete)
}

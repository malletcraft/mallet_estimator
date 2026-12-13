package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * SHOW OR HIDE THE PHOTO BEHIND THE MARKS (Amit, 13 Dec 2026: "need a feature which will show or hide actual foto so
 * that annotation are more readable. imagemeter uses layer for it but you suggest  more suitable approach as we are
 * already having layers in place for survey wishlist and so on"; his answer on the pictures, 13 Dec 2026: "Photo +
 * laser, one build"; DESIGN-imagemeter §30).
 *
 *  - NOT A LAYER: a layer says whose marks are shown and travels with each mark to S5. The photo is not a mark and is
 *    not sent; showing it or not is a way of LOOKING, like fit, grid and zoom -- so it is one more chip in their column
 *    on the photo, under fit and grid.
 *  - THREE SETTINGS, ONE TAP EACH, round and round: [Mode.PHOTO] (as before) -> [Mode.DIM] (a black wash over the photo,
 *    [DIM_WASH]) -> [Mode.HIDDEN] (a black ground) -> [Mode.PHOTO]. The chip names the setting now ([word]) and is lit,
 *    as grid is, while the photo is not plainly shown ([lit]).
 *  - MARK AND 360 ONLY ([shown]): 1 · Lines always shows the photo -- its four lines are set against it.
 *  - IT IS A WASH OVER THE PHOTO AND NOTHING ELSE: marks, figures, codes, the grid and the wall's edge are painted
 *    after it exactly as before; the magnifier still shows the real photo; saved pictures, the plan export and what
 *    goes to S5 carry the photo as always. Kept as grid is: for the room's survey screen, every surface, until it
 *    closes; it opens on [START].
 *
 * Pure, so the round and the strengths are tested here; the screen (compiled only by CI) keeps one remembered value
 * beside grid and paints [wash] between the photo and the marks.
 */
object PhotoShow {

    /** The three settings, in the order a tap goes round them. */
    enum class Mode { PHOTO, DIM, HIDDEN }

    /** What the room's survey screen opens with: the photo shown. */
    val START: Mode = Mode.PHOTO

    /** How dark `dim` is: a 60 % black wash (drawn so on the pictures; to be settled on the phone). */
    const val DIM_WASH = 0.6f

    /** The setting a tap moves to. */
    fun next(m: Mode): Mode = when (m) {
        Mode.PHOTO -> Mode.DIM
        Mode.DIM -> Mode.HIDDEN
        Mode.HIDDEN -> Mode.PHOTO
    }

    /** Whether the chip stands, and the setting counts, in [step] (a StepRoute key): Mark and 360, never Lines. */
    fun shown(step: String): Boolean = step != StepRoute.LINES

    /** How much black lies over the photo in [step]: none, [DIM_WASH] or all of it -- and none in Lines, whatever the
     *  setting. */
    fun wash(m: Mode, step: String): Float = if (!shown(step)) 0f else when (m) {
        Mode.PHOTO -> 0f
        Mode.DIM -> DIM_WASH
        Mode.HIDDEN -> 1f
    }

    /** The chip is lit, as grid is when on, while the photo is dimmed or hidden. */
    fun lit(m: Mode): Boolean = m != Mode.PHOTO

    /** The chip's word: the setting now. */
    fun word(tx: Tx, m: Mode): String = when (m) {
        Mode.PHOTO -> tx.sp_photo_photo
        Mode.DIM -> tx.sp_photo_dim
        Mode.HIDDEN -> tx.sp_photo_hidden
    }

    /** What the chip is read out as; "selected" goes with it while [lit]. */
    fun said(tx: Tx): String = tx.sp_photo_aria
}

package com.malletcrafts.interiorestimate.pano

/**
 * THE ONE ORDER A ROOM'S SIX SURFACES ARE SHOWN IN: front, right, left, back, floor, ceiling (Amit, 1 Dec 2026, after
 * testing 0.3.360: "the order must be consistent which is front / right / left / back / floor / ceiling").
 *
 * Every place the phone SHOWS, LISTS or WALKS THROUGH the six surfaces reads its order from here: the face tabs
 * ([StepRoute.TAB_ROWS]), the measuring walk's next face ([MeasureWalk.FACES]), the Plan tab's six drawings
 * ([SurveyPlan.VIEWS]), Face Prep's face tabs, menu and exports ([FacePrep.FACE_DISPLAY]) and a 360's six faces
 * ([PANO]).
 *
 * IT IS A DISPLAY ORDER AND NOTHING ELSE. What is STORED and what is SENT keeps its own order and is never re-ordered
 * to match: [SurveyPrep.SURFACES] (the saved survey, the upload to S5, the pictures, hit-testing, first-match
 * look-ups), [FacePrep.FACE_ORDER] (the key order of the Face Prep file on the phone), [Panorama.FACES] (the cube
 * faces) and the clockwise wall lists the geometry walks round the room with ([SurveyPlan.WALLS], WallCorners,
 * RoomQuad). A list that is data AND shown is sorted for the screen through [sorted], where it is shown.
 *
 * This object reads no other, so nothing's initialisation can depend on the order it is first touched in.
 */
object SurfaceOrder {

    /** The six surfaces under the survey's own names ([SurveyPrep.SURFACES]'s), in the order they are shown. */
    val DISPLAY: List<String> = listOf("front", "right", "left", "back", "floor", "ceil")

    /** The four walls of [DISPLAY], in its order: front, right, left, back. */
    val WALLS: List<String> = DISPLAY.filter { it != "floor" && it != "ceil" }

    /** The floor and the ceiling, in [DISPLAY]'s order. */
    val PLATES: List<String> = DISPLAY.filter { it == "floor" || it == "ceil" }

    /** [DISPLAY] under Face Prep's names (its ceiling is "ceiling"). */
    val FACE_PREP: List<String> = DISPLAY.map { if (it == "ceil") "ceiling" else it }

    /** [DISPLAY] under the panorama's cube-face names (the floor is "down", the ceiling "up"). */
    val PANO: List<String> = DISPLAY.map { when (it) { "floor" -> "down"; "ceil" -> "up"; else -> it } }

    /** Where a surface stands in the shown order, under any of the three namings; an unknown name stands last. */
    fun rank(name: String): Int {
        val i = maxOf(DISPLAY.indexOf(name), FACE_PREP.indexOf(name), PANO.indexOf(name))
        return if (i < 0) DISPLAY.size else i
    }

    /** [items] in the shown order by the surface each names -- stable, and it changes no item: for a display site. */
    fun <T> sorted(items: Iterable<T>, name: (T) -> String): List<T> = items.sortedBy { rank(name(it)) }
}

package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE ONE ORDER THE SIX SURFACES ARE SHOWN IN (Amit, 1 Dec 2026: "the order must be consistent which is front /
 * right / left / back / floor / ceiling") -- and the orders that are DATA, pinned beside it so that nobody "tidies"
 * one into the other: what is stored and what is sent keeps its own order, byte for byte.
 */
class SurfaceOrderTest {

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, emptyMap()).also { surface(s).marks.add(it) }

    @Test fun `the shown order is front, right, left, back, floor, ceiling -- under each of the three namings`() {
        assertEquals(listOf("front", "right", "left", "back", "floor", "ceil"), SurfaceOrder.DISPLAY)
        assertEquals(listOf("front", "right", "left", "back"), SurfaceOrder.WALLS)
        assertEquals(listOf("floor", "ceil"), SurfaceOrder.PLATES)
        assertEquals(SurfaceOrder.DISPLAY, SurfaceOrder.WALLS + SurfaceOrder.PLATES)
        assertEquals(listOf("front", "right", "left", "back", "floor", "ceiling"), SurfaceOrder.FACE_PREP)
        assertEquals(listOf("front", "right", "left", "back", "down", "up"), SurfaceOrder.PANO)
        // the three namings are one order: Face Prep's own mapping carries one onto the other
        assertEquals(SurfaceOrder.PANO, SurfaceOrder.FACE_PREP.map { FacePrep.panoFace(it) })
        assertEquals(SurfaceOrder.FACE_PREP, SurfaceOrder.PANO.map { FacePrep.prepFace(it) })
    }

    @Test fun `every place that shows the six reads the one order`() {
        assertEquals(SurfaceOrder.DISPLAY, StepRoute.TAB_ROWS.flatten().filter { StepRoute.isFace(it) })
        assertEquals(listOf(SurfaceOrder.WALLS, SurfaceOrder.PLATES + "plan"), StepRoute.TAB_ROWS)
        assertEquals(SurfaceOrder.DISPLAY, MeasureWalk.FACES)
        assertEquals(SurfaceOrder.DISPLAY, SurveyPlan.VIEWS.map { it.first })
        assertEquals(SurfaceOrder.FACE_PREP, FacePrep.FACE_DISPLAY)
    }

    @Test fun `the stored and sent orders are data and did not move`() {
        // the saved survey, the upload to S5, the pictures and the hit-test walk these in THIS order
        assertEquals(listOf("front", "right", "back", "left", "floor", "ceil"), SurveyPrep.SURFACES)
        assertEquals(SurveyPrep.SURFACES, SurveyPrep.fresh(3319.0, 2678.0, 2677.0).surfaces.keys.toList())
        // the key order of the Face Prep file on the phone
        assertEquals(listOf("floor", "front", "left", "right", "back", "ceiling"), FacePrep.FACE_ORDER)
        // the cube faces, and the walls clockwise round the room for the plan's geometry
        assertEquals(listOf("front", "right", "back", "left", "up", "down"), Panorama.FACES.map { it.first })
        assertEquals(listOf("front", "right", "back", "left"), SurveyPlan.WALLS)
        // the shown order is the same six, only in another sequence
        assertEquals(SurveyPrep.SURFACES.toSet(), SurfaceOrder.DISPLAY.toSet())
        assertEquals(FacePrep.FACE_ORDER.toSet(), SurfaceOrder.FACE_PREP.toSet())
        assertEquals(Panorama.FACES.map { it.first }.toSet(), SurfaceOrder.PANO.toSet())
        assertEquals(6, SurfaceOrder.DISPLAY.toSet().size)
    }

    @Test fun `the walk offers the next face in the shown order -- after Right comes Left, not Back`() {
        val l = 3319.0; val w = 2678.0; val h = 2677.0
        val p = SurveyPrep.fresh(l, w, h)
        for (s in SurfaceOrder.WALLS) p.put(s, "E", 1, 1000.0, 1050.0, 300.0, 350.0)
        p.put("floor", "C", 1, 150.0, 450.0, 2800.0, 3100.0)
        p.put("ceil", "F", 1, 1300.0, 1350.0, 1600.0, 1650.0)
        val ab = { s: String -> SurveyPrep.size(s, l, w, h) }
        val seen = ArrayList<String>(); var at = "front"
        repeat(5) { at = MeasureWalk.nextFace(p, at, ab)!!.s; seen += at }
        assertEquals(listOf("right", "left", "back", "floor", "ceil"), seen)
        assertEquals("front", MeasureWalk.nextFace(p, "ceil", ab)!!.s)
    }

    @Test fun `the wall lists that are geometry or a file's order are data too -- pinned as they are, none changed`() {
        // Face Prep walks its four walls in the order its file keeps them (FACE_ORDER without the floor and the ceiling)
        assertEquals(listOf("front", "left", "right", "back"), FacePrep.WALLS)
        assertEquals(FacePrep.FACE_ORDER.filter { it != "floor" && it != "ceiling" }, FacePrep.WALLS)
        // the room's quad and the wall corners go CLOCKWISE round the room: each wall's neighbour is the next in the list
        assertEquals(listOf("front", "right", "back", "left"), RoomQuad.WALLS)
        assertEquals(listOf("front", "right", "back", "left"), WallCorners.WALL_FACES)
        assertEquals(SurveyPlan.WALLS, RoomQuad.WALLS); assertEquals(SurveyPlan.WALLS, WallCorners.WALL_FACES)
        // each is the same four walls as the shown order's, in its own sequence
        for (walls in listOf(FacePrep.WALLS, RoomQuad.WALLS, WallCorners.WALL_FACES)) assertEquals(SurfaceOrder.WALLS.toSet(), walls.toSet())
    }

    @Test fun `the marks outside their face are listed in the shown order -- Left before Back`() {
        val l = 3319.0; val w = 2678.0; val h = 2677.0
        val p = SurveyPrep.fresh(l, w, h)
        // put in the STORED order (Back before Left), each reaching far past its face
        for (s in SurveyPrep.SURFACES) p.put(s, "E", 1, 9000.0, 9100.0, 300.0, 350.0)
        assertEquals(SurfaceOrder.DISPLAY, p.outside(l, w, h).map { it.first })
        // the note names the FIRST of them: with Front and Right in order it is the Left wall's, not the Back wall's
        p.surface("front").marks.clear(); p.surface("right").marks.clear()
        assertEquals(listOf("left", "back", "floor", "ceil"), p.outside(l, w, h).map { it.first })
        val first = SurveyPrep.CODE.getValue("left") + "E1"
        assertEquals(first, p.outside(l, w, h).first().second.code)
        val note = p.outsideNote(Tx.EN, l, w, h)!!
        assertTrue(note.startsWith("$first "), note)
        assertTrue(!note.contains(SurveyPrep.CODE.getValue("back") + "E1"), note)
    }

    @Test fun `a list that is data is sorted for the screen where it is shown -- stable, unknown names last`() {
        assertEquals(SurfaceOrder.DISPLAY, SurfaceOrder.sorted(SurveyPrep.SURFACES) { it })
        assertEquals(SurfaceOrder.FACE_PREP, SurfaceOrder.sorted(FacePrep.FACE_ORDER) { it })
        assertEquals(SurfaceOrder.PANO, SurfaceOrder.sorted(Panorama.FACES.map { it.first }) { it })
        assertEquals(listOf("right" to 1, "right" to 2, "floor" to 0, "plan" to 9, "nowhere" to 8),
            SurfaceOrder.sorted(listOf("plan" to 9, "floor" to 0, "right" to 1, "nowhere" to 8, "right" to 2)) { it.first })
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 5, 4, 6), listOf("front", "right", "left", "back", "floor", "ceil", "up", "down", "plan").map { SurfaceOrder.rank(it) })
    }
}

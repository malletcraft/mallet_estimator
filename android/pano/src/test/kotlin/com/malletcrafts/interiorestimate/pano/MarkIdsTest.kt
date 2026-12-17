package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE IDS OF A ROOM'S FACES, SURVEY MARKS AND WISHES (Amit, 17 Dec 2026; DESIGN-imagemeter §36): worked out on the
 * phone from what is stored. Every room name and code here is made up.
 */
class MarkIdsTest {
    private fun put(p: SurveyPrep.Prep, s: String, t: String, code: String, vararg extra: Pair<String, Any?>) {
        p.surface(s).marks.add(SurveyPrep.Mark("id-$code", t, code, 0.0, 100.0, 0.0, 100.0, linkedMapOf(*extra)))
    }

    @Test
    fun aRoomsCodeIsItsInitialsAndAClashTakesADigit() {
        val rooms = listOf("Master bedroom", "Kitchen", "Master Bathroom", "  ", "Bedroom 2", "मुख्य")
        assertEquals(mapOf("Master bedroom" to "MB", "Kitchen" to "KIT", "Master Bathroom" to "MB2", "  " to "RM", "Bedroom 2" to "B2",
            "मुख्य" to "RM2"), MarkIds.codes(rooms, emptyMap()))
        // a third clash takes the next free digit
        assertEquals("MB3", MarkIds.codes(rooms + "Main bay", emptyMap())["Main bay"])
    }

    @Test
    fun aTypedCodeIsKeptFirstAndAClashIsRefused() {
        val rooms = listOf("Master bedroom", "Master Bathroom", "Kitchen")
        // typed for the later room: it keeps it, and the earlier one keeps its own initials
        assertEquals(mapOf("Master bedroom" to "MB", "Master Bathroom" to "BATH", "Kitchen" to "KIT"),
            MarkIds.codes(rooms, mapOf("Master Bathroom" to " bath! ")))
        // typed codes are reserved before any initials: the room whose initials it was takes a digit
        assertEquals(mapOf("Master bedroom" to "MB2", "Master Bathroom" to "MB", "Kitchen" to "KIT"),
            MarkIds.codes(rooms, mapOf("Master Bathroom" to "mb")))
        // a typed code no room may have, or one cut to six
        assertEquals("ABCDEF", MarkIds.clean("abc-def-ghi"))
        assertEquals("KIT", MarkIds.codes(rooms, mapOf("Kitchen" to "--"))["Kitchen"])
        // refused: what another room has now, its initials or the digit it took
        assertTrue(MarkIds.clash(rooms, emptyMap(), "Kitchen", "mb"))
        assertTrue(MarkIds.clash(rooms, emptyMap(), "Kitchen", "MB2"))
        // not a clash: its own code, a free one, or nothing (back to its initials)
        assertFalse(MarkIds.clash(rooms, emptyMap(), "Kitchen", "kit"))
        assertFalse(MarkIds.clash(rooms, emptyMap(), "Kitchen", "K1"))
        assertFalse(MarkIds.clash(rooms, emptyMap(), "Kitchen", ""))
    }

    @Test
    fun aFaceIsItsRoomItsFaceAndItsPlaceInTheOneOrder() {
        assertEquals(listOf("MB-FR-1", "MB-RT-2", "MB-LT-3", "MB-BK-4", "MB-FL-5", "MB-CL-6"),
            SurfaceOrder.DISPLAY.map { MarkIds.face("MB", it) })
        assertEquals("MB-PH-2", MarkIds.face("MB", "front", 2))
    }

    @Test
    fun everyMarkIsWhatItIsItsCountAndItsFace() {
        val p = SurveyPrep.fresh(3000.0, 2500.0, 2700.0)
        put(p, "front", "D", "FD1")
        put(p, "front", "D", "FD2")
        // a wish named Door shares the word with the surveyed doors, counted after them though placed first
        put(p, "front", "D", "FD3", "born" to "wish", WishTypes.KEY to "Door")
        put(p, "front", "CRP", "FCRP1", "born" to "wish", WishTypes.KEY to "Wardrobe")
        put(p, "front", "CRP", "FCRP2", "born" to "wish")
        put(p, "front", "E", "FE1")
        put(p, "front", "E", "FE2", "born" to "vadd")
        put(p, "front", "NOTE", "FNOTE1", "born" to "wish")
        put(p, "front", "D", "FD4")
        put(p, "right", "W", "RW1")
        put(p, "floor", "S", "GS1")
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(0.0, 10.0), doubleArrayOf(90.0, 10.0)), "m-survey")
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(0.0, 20.0), doubleArrayOf(90.0, 20.0)), "m-wish")
        p.addMeas("front", SurveyMeas.AREA, listOf(doubleArrayOf(0.0, 30.0), doubleArrayOf(90.0, 30.0), doubleArrayOf(90.0, 60.0)), "m-vadd")
        p.addChain("front", "x", listOf(doubleArrayOf(0.0, 50.0), doubleArrayOf(90.0, 50.0)), listOf(null, null), "k-wish")
        p.addChain("front", "x", listOf(doubleArrayOf(0.0, 70.0), doubleArrayOf(90.0, 70.0)), listOf(null, null), "k-survey")
        val sf = p.surface("front")
        sf.meas[1].extra = mapOf("born" to "wish")
        sf.meas[2].extra = mapOf("born" to "vadd")
        sf.chains[0].extra = mapOf("born" to "wish")
        val ids = MarkIds.of(p, "MB")
        assertEquals("DOOR-1-MB-FR-1", ids["id-FD1"])
        assertEquals("DOOR-2-MB-FR-1", ids["id-FD2"])
        assertEquals("DOOR-3-MB-FR-1", ids["id-FD4"])
        assertEquals("DOOR-4-MB-FR-1", ids["id-FD3"])
        assertEquals("WARDROBE-1-MB-FR-1", ids["id-FCRP1"])
        assertEquals("CARPENTRY-UNIT-1-MB-FR-1", ids["id-FCRP2"], "a wish with no wish type: its mark type's word")
        assertEquals("ELECTRIC-POINT-1-MB-FR-1", ids["id-FE1"])
        assertEquals("ELECTRIC-POINT-2-MB-FR-1", ids["id-FE2"], "the vendor's, after the surveyed one")
        assertEquals("WINDOW-1-MB-RT-2", ids["id-RW1"])
        assertEquals("STEP-1-MB-FL-5", ids["id-GS1"], "a floor's S is a Step")
        assertEquals("LINE-1-MB-FR-1", ids["m-wish"])
        assertEquals("AREA-1-MB-FR-1", ids["m-vadd"])
        assertEquals("CHAIN-1-MB-FR-1", ids["k-wish"])
        assertNull(ids["id-FNOTE1"], "a Note has no id")
        assertNull(ids["m-survey"], "a surveyed Line has none: the Lines table keeps its code")
        assertNull(ids["k-survey"])
        // unique in the room, and nothing is stored
        assertEquals(ids.size, ids.values.toSet().size)
        assertFalse(sf.marks.any { e -> e.extra.values.any { it is String && it.contains("MB-FR") } })
    }

    @Test
    fun aSinglePhotosMarksStandOnItsOneFace() {
        val p = SurveyPrep.fresh(3000.0, 2500.0, 2700.0)
        val photo = SurveyPrep.Prep(p.surfaces, p.actual, mapOf(SurveyPrep.KEY_PHOTO to true))
        put(photo, SurveyPrep.PHOTO_SURFACE, "W", "FW1")
        assertEquals("WINDOW-1-MB-PH-3", MarkIds.of(photo, "MB", 3)["id-FW1"])
        // a single photo is always its own face, whatever number it was given
        assertEquals("WINDOW-1-MB-PH-1", MarkIds.of(photo, "MB")["id-FW1"])
        // a 360 is never one, whatever number it was given
        assertEquals("WINDOW-1-MB-FR-1", MarkIds.of(p, "MB", 3)["id-FW1"])
        assertEquals(listOf("MB-PH-3", "MB-PH-1", "MB-FR-1", "MB-CL-6"),
            listOf(MarkIds.faceOf(photo, "MB", "front", 3), MarkIds.faceOf(photo, "MB", "front"), MarkIds.faceOf(p, "MB", "front", 3), MarkIds.faceOf(p, "MB", "ceil")))
    }
}

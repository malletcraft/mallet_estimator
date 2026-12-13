package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.Landing.Haptic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE LASER FOR THE ROOM'S SIZE (Amit, 13 Dec 2026: "room measurements can be keyed in only manually . i need
 * laser  meter for it as well"; "Photo + laser, one build"; DESIGN-imagemeter §30). The meter's own button fills the
 * room's three boxes, on the Capture 360 sheet (Height, Length, Width) and on "Room size · mm" (L, W, H).
 *
 * Held here: the gold goes to the first blank box and moves on as each fills; a filled box is skipped; with every box
 * filled nothing is gold; a tapped box is gold and its figure is replaced; no link, no gold; the ring of the size sheet
 * moves L, W, H and rests; a reading is whole mm, every digit; one out of range is kept and shown as wrong; what the
 * hand feels. The sheets themselves are compiled only by CI.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class RoomLaserTest {

    /** The Capture 360 sheet's boxes as a reading lands: what the sheet does with [RoomLaser.gold]'s box. */
    private fun land(texts: MutableList<String>, tapped: Int?, mm: Int): Int? {
        val box = RoomLaser.gold(texts, true, tapped)
        if (box != null) texts[box] = RoomLaser.text(mm)
        return box
    }

    @Test fun `Capture 360 - with the link the gold is on Height, then Length, then Width, as each fills`() {
        val t = mutableListOf("", "", "")
        assertEquals(0, RoomLaser.gold(t, true, null))
        assertEquals(0, land(t, null, 2677)); assertEquals(listOf("2677", "", ""), t)
        assertEquals(1, RoomLaser.gold(t, true, null))
        assertEquals(1, land(t, null, 3319)); assertEquals(2, RoomLaser.gold(t, true, null))
        assertEquals(2, land(t, null, 2678)); assertEquals(listOf("2677", "3319", "2678"), t)
    }

    @Test fun `Capture 360 - a filled box is skipped, and with every box filled nothing is gold, so a stray press changes nothing`() {
        assertEquals(2, RoomLaser.gold(listOf("2677", "3319", ""), true, null))
        assertEquals(1, RoomLaser.gold(listOf("2677", "", "2678"), true, null))
        assertEquals(0, RoomLaser.gold(listOf("", "3319", "2678"), true, null))
        assertEquals(0, RoomLaser.gold(listOf("  ", "3319", "2678"), true, null))
        val full = mutableListOf("2677", "3319", "2678")
        assertNull(RoomLaser.gold(full, true, null))
        assertNull(land(full, null, 4000)); assertEquals(listOf("2677", "3319", "2678"), full)
    }

    @Test fun `Capture 360 - a tap makes that box the gold one and a reading replaces what it holds`() {
        assertEquals(2, RoomLaser.gold(listOf("", "", ""), true, 2))
        val t = mutableListOf("2677", "3319", "2678")
        assertEquals(1, land(t, 1, 3325)); assertEquals(listOf("2677", "3325", "2678"), t)
        // the tap ends with the reading: the first blank box rules again, and there is none
        assertNull(RoomLaser.gold(t, true, null))
    }

    @Test fun `no link, no gold - both sheets work as they always have`() {
        assertNull(RoomLaser.gold(listOf("", "", ""), false, null))
        assertNull(RoomLaser.gold(listOf("", "", ""), false, 1))
        assertNull(RoomLaser.gold(listOf("2677", "3319", "2678"), false, 0))
    }

    @Test fun `Room size - the ring moves L, W, H and then rests`() {
        assertEquals(1, RoomLaser.next(0)); assertEquals(2, RoomLaser.next(1)); assertNull(RoomLaser.next(2))
        // a walk from the ring on L: three readings replace L, W and H, and a fourth has no box
        val typed = mutableListOf("3319", "2678", "2677")
        var ring: Int? = 0
        for (mm in listOf(3320, 2680, 2690)) { val at = ring!!; typed[at] = RoomLaser.text(mm); ring = RoomLaser.next(at) }
        assertEquals(listOf("3320", "2680", "2690"), typed)
        assertNull(ring)
        assertEquals(Haptic.LONG, RoomLaser.felt(ring, ok = true))
    }

    @Test fun `a reading is whole mm, every digit - never cut to the five a typed box takes`() {
        assertEquals("2677", RoomLaser.text(2677))
        assertEquals("300", RoomLaser.text(300))
        assertEquals("123456", RoomLaser.text(123456))
        assertEquals("12345", SurveyPrep.sizeText("123456"))
    }

    @Test fun `a reading out of range lands and is shown as wrong, never changed, and Apply refuses it as a typed one`() {
        assertTrue(RoomLaser.wrong(299)); assertTrue(RoomLaser.wrong(30001)); assertTrue(RoomLaser.wrong(123456))
        assertFalse(RoomLaser.wrong(300)); assertFalse(RoomLaser.wrong(30000)); assertFalse(RoomLaser.wrong(2677))
        val now = doubleArrayOf(3319.0, 2678.0, 2677.0)
        val typed = listOf(RoomLaser.text(299), RoomLaser.text(2678), RoomLaser.text(123456))
        assertEquals(listOf("299", "2678", "123456"), typed)
        val edit = SurveyPrep.sizeEdit(typed, now)
        assertEquals(listOf(0, 2), edit.bad); assertNull(edit.size)
    }

    @Test fun `the hand feels a landed reading as one tick, a wrong one as two, and one with no box as the long buzz`() {
        assertEquals(Haptic.TICK, RoomLaser.felt(0, ok = true))
        assertEquals(Haptic.DOUBLE, RoomLaser.felt(2, ok = false))
        assertEquals(Haptic.LONG, RoomLaser.felt(null, ok = true))
        assertEquals(Haptic.LONG, RoomLaser.felt(null, ok = false))
        assertEquals(1, Landing.pulses(RoomLaser.felt(1, ok = true)).size)
        assertEquals(2, Landing.pulses(RoomLaser.felt(1, ok = false)).size)
        assertTrue(Landing.pulses(RoomLaser.felt(null, ok = true)).single().strong)
    }
}

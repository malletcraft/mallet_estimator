package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.PhotoShow.Mode
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * SHOW OR HIDE THE PHOTO BEHIND THE MARKS (Amit, 13 Dec 2026: "need a feature which will show or hide actual foto so
 * that annotation are more readable"; "Photo + laser, one build"; DESIGN-imagemeter §30).
 *
 * Held here: the round of three a tap goes through and where it starts; how much black lies over the photo in each
 * setting; that 1 · Lines always shows the photo, whatever the setting; when the chip is lit; and its words.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class PhotoShowTest {

    @Test fun `the screen opens on the photo, and three taps go photo, dim, hidden and back to the photo`() {
        assertEquals(Mode.PHOTO, PhotoShow.START)
        val one = PhotoShow.next(PhotoShow.START)
        val two = PhotoShow.next(one)
        val three = PhotoShow.next(two)
        assertEquals(Mode.DIM, one); assertEquals(Mode.HIDDEN, two); assertEquals(Mode.PHOTO, three)
        // every setting is met once in a round
        assertEquals(Mode.entries.toSet(), setOf(PhotoShow.START, one, two))
    }

    @Test fun `in Mark and 360 the photo is plain, under a 60 percent black wash, or under black`() {
        for (step in listOf(StepRoute.MARK, StepRoute.PANO)) {
            assertEquals(0f, PhotoShow.wash(Mode.PHOTO, step), step)
            assertEquals(0.6f, PhotoShow.wash(Mode.DIM, step), step)
            assertEquals(1f, PhotoShow.wash(Mode.HIDDEN, step), step)
        }
        assertEquals(0.6f, PhotoShow.DIM_WASH)
        for (m in Mode.entries) assertTrue(PhotoShow.wash(m, StepRoute.MARK) in 0f..1f, m.name)
    }

    @Test fun `Lines always shows the photo and has no chip - its four lines are set against it`() {
        assertFalse(PhotoShow.shown(StepRoute.LINES))
        assertTrue(PhotoShow.shown(StepRoute.MARK)); assertTrue(PhotoShow.shown(StepRoute.PANO))
        for (m in Mode.entries) assertEquals(0f, PhotoShow.wash(m, StepRoute.LINES), m.name)
    }

    @Test fun `the chip is lit, as grid is when on, only while the photo is dimmed or hidden`() {
        assertFalse(PhotoShow.lit(Mode.PHOTO))
        assertTrue(PhotoShow.lit(Mode.DIM)); assertTrue(PhotoShow.lit(Mode.HIDDEN))
    }

    @Test fun `the chip names the setting now, in words of six letters at most, and is read out as the photo switch`() {
        assertEquals("photo", PhotoShow.word(Tx.EN, Mode.PHOTO))
        assertEquals("dim", PhotoShow.word(Tx.EN, Mode.DIM))
        assertEquals("hidden", PhotoShow.word(Tx.EN, Mode.HIDDEN))
        for (m in Mode.entries) assertTrue(PhotoShow.word(Tx.EN, m).length <= 6, m.name)
        assertEquals("Photo: shown, dim or hidden", PhotoShow.said(Tx.EN))
    }
}

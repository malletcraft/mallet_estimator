package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.Pick.State
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A WISH HAS ITS OWN SIZE (Amit, 15 Dec 2026: "A wish should have its own size and also to what survey mark its tied
 * to"; his four answers on the wish-size pictures; DESIGN-imagemeter §33): the size keys a Client wish is asked, that it
 * stays out of the room's walk and counts, the move into or out of the Wish list dropping a mark's figures in one undo
 * step -- by ↶ and ↷ alike --, a changed wished size losing the vendor's answer, the keypad's and the meter's walk
 * through the picked wish's own figures, its teal plates, the inch switch, Freeze and the saved pictures. The synthetic
 * room of PickTest (L 3319, W 2678, H 2677). Nothing here is on screen: :app is compiled only by CI.
 */
class WishSizeTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun ab(s: String): DoubleArray = SurveyPrep.size(s, L, W, H)
    private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double,
                                    extra: Map<String, Any?> = emptyMap()): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, extra).also { surface(s).marks.add(it) }

    private val wish = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)
    private val vadd = mapOf(MarkLife.KEY_BORN to MarkLife.VADD, MarkLife.KEY_LIFE to MarkLife.VADD)

    /** A door and a window surveyed, a door born a Client wish, a window a vendor added, and a Line. */
    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "D", 1, 300.0, 1200.0, 0.0, 2100.0)
        p.put("front", "W", 1, 1500.0, 2400.0, 900.0, 2100.0)
        p.put("front", "D", 2, 50.0, 250.0, 0.0, 2100.0, wish)
        p.put("front", "W", 2, 2450.0, 2650.0, 2200.0, 2500.0, vadd)
        p.addMeas("front", SurveyMeas.LINE, listOf(pt(500.0, 1600.0), pt(1300.0, 2200.0)), "m1")
        return p
    }

    private val D1 = "id-front-D1"; private val D2 = "id-front-D2"; private val W1 = "id-front-W1"

    private fun sc(p: SurveyPrep.Prep, stage: Int? = PhaseTools.SURVEY) = Pick.Scene(p, stage, StepRoute.MARK, ::ab)
    private fun mark(p: SurveyPrep.Prep, id: String): SurveyPrep.Mark = p.markById(id)!!.second
    private fun keys(p: SurveyPrep.Prep, s: String, id: String): List<String> = ab(s).let { z -> p.keysOf(s, mark(p, id), z[0], z[1]) }

    @Test fun `a wish is asked its type's size keys alone -- width, height, depth where its type has them, never a place`() {
        val p = wall()
        assertTrue(MarkDims.wished(mark(p, D2))); assertFalse(MarkDims.asked(mark(p, D2)))
        assertEquals(listOf("FD2.w", "FD2.h", "FD2.p"), keys(p, "front", D2))
        assertFalse(MeasureFlow.takes(p, "FD2.l", PhaseTools.SURVEY, ::ab), "a place is never asked of a wish")
        for (k in listOf("FD2.w", "FD2.h", "FD2.p")) assertTrue(MeasureFlow.takes(p, k, PhaseTools.SURVEY, ::ab), k)
        // a curtain track: its width alone; an AC unit on a wall: width, height, depth; on the ceiling: no depth (a drop)
        p.put("front", "CTR", 1, 600.0, 2000.0, 2300.0, 2400.0, wish)
        p.put("front", "AC", 1, 600.0, 1400.0, 2200.0, 2500.0, wish)
        p.put("ceil", "AC", 1, 500.0, 1300.0, 500.0, 900.0, wish)
        assertEquals(listOf("FCTR1.w"), keys(p, "front", "id-front-CTR1"))
        assertEquals(listOf("FAC1.w", "FAC1.h", "FAC1.p"), keys(p, "front", "id-front-AC1"))
        assertEquals(listOf("CAC1.w", "CAC1.h"), keys(p, "ceil", "id-ceil-AC1"))
        // moved, DESIGN-imagemeter §37: a vendor's suggestion has its own size as a wish has (choice 7) -- the same
        // keys, never a place; a mark born of anything else is asked nothing
        assertTrue(MarkDims.wished(mark(p, "id-front-W2"))); assertFalse(MarkDims.asked(mark(p, "id-front-W2")))
        assertEquals(listOf("FW2.w", "FW2.h", "FW2.p"), keys(p, "front", "id-front-W2"))
        assertTrue(MeasureFlow.takes(p, "FW2.w", PhaseTools.SURVEY, ::ab))
        assertFalse(MeasureFlow.takes(p, "FW2.l", PhaseTools.SURVEY, ::ab), "a place is never asked of a suggestion")
        p.put("front", "W", 3, 2450.0, 2650.0, 1000.0, 1400.0, mapOf(MarkLife.KEY_BORN to "later"))
        assertFalse(MarkDims.wished(mark(p, "id-front-W3"))); assertFalse(MarkDims.asked(mark(p, "id-front-W3")))
        assertFalse(MeasureFlow.takes(p, "FW3.w", PhaseTools.SURVEY, ::ab))
        // at every gate of the layers it is asked; a frozen room or the Vendor view holds it
        assertTrue(MeasureFlow.takes(p, "FD2.w", Layers.gate(Layers.WISH, false), ::ab))
        assertNull(Layers.heldKey(p, "FD2.w", Layers.gate(Layers.WISH, false)))
        assertEquals(Layers.Hold.FROZEN, Layers.heldKey(p, "FD2.w", Layers.gate(Layers.ALL, true)))
        assertEquals(Layers.Hold.VENDOR_VIEW, Layers.heldKey(p, "FD2.w", Layers.gate(Layers.VENDOR, false)))
    }

    // DESIGN-imagemeter §37 choice 7: "a suggested point (electric, light, switch, LV, plumbing) asks no figure"
    @Test fun `a suggested point asks no figure -- a wall's Switch too, while a wished Switch keeps its width and height`() {
        val p = wall()
        p.put("front", "E", 1, 900.0, 980.0, 300.0, 380.0, vadd)
        p.put("front", "S", 1, 150.0, 350.0, 1100.0, 1190.0, vadd)
        p.put("front", "S", 2, 400.0, 600.0, 1100.0, 1190.0, wish)
        assertEquals(emptyList<String>(), keys(p, "front", "id-front-E1"))
        assertEquals(emptyList<String>(), keys(p, "front", "id-front-S1"))
        assertFalse(MeasureFlow.takes(p, "FS1.w", PhaseTools.SURVEY, ::ab))
        assertEquals(listOf("FS2.w", "FS2.h"), keys(p, "front", "id-front-S2"))
        // the floor's S is a Step, no point: a suggested step keeps its size
        p.put("floor", "S", 1, 500.0, 1300.0, 0.0, 300.0, vadd)
        assertEquals(listOf("GS1.w", "GS1.h", "GS1.p"), keys(p, "floor", "id-floor-S1"))
    }

    @Test fun `a wish is in no walk and no count, and no figure of it is ever checked`() {
        val p = wall()
        val stops = MeasureWalk.stops(p, "front", W, H)
        val room = MeasureWalk.room(p, ::ab).let { it.read to it.total }
        assertTrue(stops.none { it.startsWith("FD2.") })
        p.actual["FD2.w"] = 99999.0; p.actual["FD2.h"] = 2000.0
        p.put("front", "AC", 1, 600.0, 1400.0, 2200.0, 2500.0, wish)
        assertEquals(stops, MeasureWalk.stops(p, "front", W, H))
        assertEquals(room, MeasureWalk.room(p, ::ab).let { it.read to it.total })
        assertEquals(emptyList<String>(), MeasureWalk.stopsOf(p, D2, ::ab))
        assertFalse(MeasureFlow.flagged(p, "FD2.w", ::ab), "a size somebody gave is never checked against the photo")
    }

    // moved, DESIGN-imagemeter §37: a move into the Vendor review drops a mark's figures too -- a suggestion's size
    // is its own (choice 7); a Line keeps its own
    @Test fun `a mark moved into or out of the Wish list or into the Vendor review drops its figures in that step -- a Line keeps its own`() {
        val p = wall()
        p.actual["FD1.w"] = 900.0; p.actual["FD1.h"] = 2100.0; p.actual["FW1.w"] = 905.0; p.actual["F-M1.len"] = 1000.0
        assertTrue(Layers.moveTo(p, D1, Layers.WISH))
        assertTrue(p.actual.keys.none { it.startsWith("FD1.") }, "a measured figure never becomes a wished one")
        assertEquals(listOf("FD1.w", "FD1.h", "FD1.p"), keys(p, "front", D1))
        assertEquals(905.0, p.actual["FW1.w"])
        p.actual["FD2.w"] = 800.0
        assertTrue(Layers.moveTo(p, D2, Layers.SURVEY))
        assertTrue(p.actual.keys.none { it.startsWith("FD2.") }, "nor a wished one measured")
        assertTrue(Layers.moveTo(p, "m1", Layers.WISH)); assertEquals(1000.0, p.actual["F-M1.len"])
        // moved, DESIGN-imagemeter §37: a measured figure never becomes a suggested one
        assertTrue(Layers.moveTo(p, W1, Layers.VENDOR)); assertTrue(p.actual.keys.none { it.startsWith("FW1.") })
    }

    @Test fun `undo and redo of that move never hand a measured figure to the wish, nor a wished one to the survey`() {
        val p = wall()
        p.actual["FD1.w"] = 900.0; p.actual["FD1.h"] = 2100.0
        val before = p.copy()
        assertTrue(Layers.moveTo(p, D1, Layers.WISH))
        p.actual["FD1.w"] = 600.0      // the wished width, given after the move
        p.actual["FW1.w"] = 905.0      // another mark's reading, taken since
        // ↶ (the screen's undo: undoTo(now, the step)): the surveyed door with its measured figures
        val back = SurveyPrepEdit.undoTo(p, before)
        assertEquals(Layers.SURVEY, Layers.of(mark(back, D1).extra))
        assertEquals(900.0, back.actual["FD1.w"]); assertEquals(2100.0, back.actual["FD1.h"])
        assertEquals(905.0, back.actual["FW1.w"], "a reading of another mark taken since stays, as ever")
        // ↷ (redo: undoTo(now, the step undone)): the wish again, with what was given for it and nothing measured
        val again = SurveyPrepEdit.undoTo(back, p)
        assertEquals(Layers.WISH, Layers.of(mark(again, D1).extra))
        assertEquals(600.0, again.actual["FD1.w"]); assertNull(again.actual["FD1.h"])
        assertEquals(905.0, again.actual["FW1.w"])
    }

    @Test fun `a changed wished size loses the vendor's answer, through the signature`() {
        val p = wall()
        val sigs = HashMap<String, String>()
        Layers.seed(p, sigs)
        assertTrue(Layers.setAnswer(p.surface("front"), D2, Layers.AGREE, "", "a1"))
        val was = Layers.signature(p, D2)
        p.actual["FD2.w"] = 800.0
        assertNotEquals(was, Layers.signature(p, D2))
        assertEquals(listOf("FD2"), Layers.afterChange(p, sigs))
        assertNull(Layers.answerOn(p.surface("front"), D2))
    }

    @Test fun `the gold walks the picked wish's own figures and stops at its last -- by the meter, by Next and by a tap`() {
        val p = wall()
        assertEquals(State(D2, true, "FD2.w"), Pick.body(sc(p), Pick.NONE, D2).state)
        p.actual["FD2.w"] = 800.0
        Pick.landed(sc(p), State(D2, false, "FD2.w"), "FD2.w", busy = false).let {
            assertEquals(State(D2, false, "FD2.h"), it.state); assertTrue(it.byItself); assertNull(it.finished)
        }
        assertEquals(State(D2, false, "FD2.p"), Pick.next(sc(p), State(D2, false, "FD2.h"), "front").state)
        p.actual["FD2.h"] = 2000.0; p.actual["FD2.p"] = 600.0
        Pick.landed(sc(p), State(D2, false, "FD2.p"), "FD2.p", busy = false).let {
            assertEquals(State(D2, false, null), it.state, "after its last: still picked, nothing gold, nothing wraps")
            assertNull(it.finished); assertFalse(it.byItself)
        }
        assertEquals(State(D2, false, null), Pick.next(sc(p), State(D2, false, "FD2.p"), "front").state)
    }

    @Test fun `a wish's plates are teal and never a measured figure's -- gold stays gold`() {
        MarkDims.plate(MarkDims.State.MEASURED, false, wish = true).let {
            assertEquals(0xffffff, it.ink); assertTrue(it.bold); assertEquals(Layers.WISH_COLOUR, it.fill); assertEquals(0xff, it.fillAlpha)
            assertFalse(it.dashed)
        }
        MarkDims.plate(MarkDims.State.UNKNOWN, false, wish = true).let {
            assertEquals(MarkDims.WISH_ASK_INK, it.ink); assertEquals(MarkDims.WISH_ASK_INK, it.outline); assertTrue(it.dashed)
        }
        assertNotEquals(MarkDims.plate(MarkDims.State.MEASURED, false).fill, MarkDims.plate(MarkDims.State.MEASURED, false, wish = true).fill)
        for (st in MarkDims.State.values()) {
            val a = MarkDims.plate(st, true, wish = true); val b = MarkDims.plate(st, true)
            assertEquals(listOf(b.ink, b.bold, b.fill, b.fillAlpha, b.outline, b.dashed), listOf(a.ink, a.bold, a.fill, a.fillAlpha, a.outline, a.dashed))
        }
    }

    @Test fun `the photo shows a wish's given size in either unit, and a saved picture none of it`() {
        val p = wall()
        fun f(picked: Boolean, ask: Boolean = true, inch: Boolean = false) =
            PhotoFigures.ofMark(Tx.EN, p.actual, "front", mark(p, D2), W, H, picked, null, ask = ask, inch = inch)
        assertTrue(f(false).isEmpty(), "an unpicked wish with no size shows nothing")
        p.actual["FD2.w"] = 898.0
        assertEquals(listOf("898"), f(false).map { it.text })
        assertEquals(listOf("35 3/8\""), f(false, inch = true).map { it.text })
        assertEquals(listOf("898", "?", "⊥ ?"), f(true).map { it.text })
        assertTrue(f(true).all { it.wish && !it.check })
        assertTrue(f(true, ask = false).isEmpty(), "a saved picture never carries a wished figure")
    }
}

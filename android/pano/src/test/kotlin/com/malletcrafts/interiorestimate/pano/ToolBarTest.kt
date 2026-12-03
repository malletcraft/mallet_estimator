package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026: "Yes, this layout"; "One build, colour next"): its order, its widths
 * on the 360 dp phone, what is grey, what a grey Delete says, the second row and the Tools cell that opens it
 * (the pictures of 3 Dec 2026: "Yes, build this") -- [ToolBar], pure.
 */
class ToolBarTest {

    private val en = Tx.EN
    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)
    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double,
                                    extra: Map<String, Any?> = emptyMap()): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, extra).also { surface(s).marks.add(it) }
    private val wish = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)
    private val vadd = mapOf(MarkLife.KEY_BORN to MarkLife.VADD, MarkLife.KEY_LIFE to MarkLife.VADD)

    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "W", 1, 1500.0, 2400.0, 900.0, 2100.0)
        p.put("front", MarkTypes.NOTE, 1, 100.0, 150.0, 1200.0, 1250.0, mapOf(MarkLife.KEY_NOTE to "check the lintel"))
        p.put("front", "E", 1, 1325.0, 1375.0, 275.0, 325.0)
        p.put("front", "D", 2, 50.0, 250.0, 0.0, 2100.0, wish)
        p.put("front", "W", 2, 2450.0, 2650.0, 2200.0, 2500.0, vadd)
        p.put("front", "D", 1, 300.0, 1200.0, 0.0, 2100.0)
        p.addMeas("front", SurveyMeas.TAPE, listOf(pt(0.0, 1000.0), pt(1234.0, 1000.0)), "t1")
        p.addMeas("front", SurveyMeas.LINE, listOf(pt(500.0, 1600.0), pt(1300.0, 2200.0)), "m1")
        p.addMeas("front", SurveyMeas.AREA, listOf(pt(1800.0, 300.0), pt(2400.0, 300.0), pt(2400.0, 800.0)), "m2")
        p.addChain("front", "x", listOf(pt(300.0, 2400.0), pt(1200.0, 2400.0), pt(2400.0, 2400.0)), listOf(null, null, null), "k1")
        return p
    }

    private val D1 = "id-front-D1"
    private val D2 = "id-front-D2"
    private val W1 = "id-front-W1"
    private val W2 = "id-front-W2"
    private val E1 = "id-front-E1"
    private val N1 = "id-front-${MarkTypes.NOTE}1"
    private val ids = listOf(D1, D2, W1, W2, E1, N1, "t1", "m1", "m2", "k1")
    private val stages = listOf(0, 1, 2, 3, 4, 5, null)

    private fun lock(p: SurveyPrep.Prep, id: String) { assertEquals(true, SurveyPrepEdit.setLocked(p, id, true)) }

    // ------------------------------------------------------------------ the bar

    @Test fun `the bar's cells in order - Add, the last type, Undo, Redo, Next while one waits, Tools, then Delete alone after the divider`() {
        assertEquals(listOf("add", "last", "undo", "redo", "tools", "delete"), ToolBar.items(false))
        assertEquals(listOf("add", "last", "undo", "redo", "next", "tools", "delete"), ToolBar.items(true))
        // More is not a cell of the bar any more: it is the last cell of the second row
        for (n in listOf(false, true)) assertFalse(ToolBar.MORE in ToolBar.items(n))
        // no place is kept for the colour of a mark type: that is the next build
        for (n in listOf(false, true)) assertFalse(ToolBar.items(n).any { it.contains("col") })
    }

    @Test fun `Delete stands last and alone after the divider - never beside Add, Undo, Redo, Next or Tools`() {
        assertEquals(ToolBar.DELETE, ToolBar.DIVIDER_BEFORE)
        for (n in listOf(false, true)) {
            val it = ToolBar.items(n)
            val i = it.indexOf(ToolBar.DELETE)
            assertTrue(i > 0)
            // what stands before it is on the far side of the divider ...
            assertTrue(it.indexOf(ToolBar.DIVIDER_BEFORE) == i)
            // ... and nothing stands beyond it: it is the bar's last cell
            assertEquals(it.lastIndex, i)
            // the cell on the near side of the divider is Tools, which fires nothing
            assertEquals(ToolBar.TOOLS, it[i - 1])
            for (often in listOf(ToolBar.ADD, ToolBar.LAST, ToolBar.UNDO, ToolBar.REDO, ToolBar.NEXT, ToolBar.TOOLS))
                if (often in it) assertTrue(it.indexOf(often) < i, often)
        }
        // the divider carries the clear space every Delete has had
        assertEquals(DeleteGuard.CLEAR_DP + 1, ToolBar.DIVIDER_DP)
    }

    @Test fun `seven cells fit the 360 dp phone, each a finger's target, and the bar is never wider than the phone`() {
        assertEquals(360, ToolBar.PHONE_DP); assertEquals(48, ToolBar.CELL_MIN_DP)
        assertEquals(48, ToolBar.cellDp(ToolBar.PHONE_DP, true))
        assertEquals(56, ToolBar.cellDp(ToolBar.PHONE_DP, false))
        for (n in listOf(false, true)) {
            val c = ToolBar.cellDp(ToolBar.PHONE_DP, n)
            assertTrue(c >= ToolBar.CELL_MIN_DP, "next=$n: $c dp")
            assertTrue(ToolBar.widthDp(c, n) <= ToolBar.PHONE_DP, "next=$n: ${ToolBar.widthDp(c, n)} dp")
        }
        assertEquals(357, ToolBar.widthDp(48, true)); assertEquals(357, ToolBar.widthDp(56, false))
        // a wider phone only widens the cells
        for (w in listOf(360, 393, 412)) for (n in listOf(false, true)) {
            assertTrue(ToolBar.cellDp(w, n) >= ToolBar.CELL_MIN_DP)
            assertTrue(ToolBar.widthDp(ToolBar.cellDp(w, n), n) <= w)
        }
    }

    @Test fun `the bar is 52 dp tall - one row of icons with a word, no handle strip over it - and that is the photo's budget`() {
        assertEquals(52, ToolBar.ROW_DP)
        // 16 dp lower than the bar with the handle strip (18 + 50): the photo gains them
        assertEquals(52, ToolBar.heightDp()); assertEquals(68 - 16, ToolBar.heightDp())
        assertTrue(ToolBar.ROW_DP >= ToolBar.CELL_MIN_DP)
        assertEquals(ToolBar.heightDp(), StepRoute.toolRowDp(false))
    }

    @Test fun `in landscape the bar is a column at the far right that fits the window, with no Next cell`() {
        assertEquals(56, ToolBar.LAND_WIDTH_DP); assertEquals(48, ToolBar.LAND_CELL_DP)
        // no handle strip on its left edge: the column is all it takes
        assertEquals(56, ToolBar.landTakesDp())
        assertTrue(ToolBar.LAND_WIDTH_DP >= ToolBar.CELL_MIN_DP); assertTrue(ToolBar.LAND_CELL_DP >= ToolBar.CELL_MIN_DP)
        assertEquals(305, ToolBar.landHeightDp())
        assertTrue(ToolBar.landHeightDp() <= StepRoute.LAND_COLUMN_DP)
        // seven cells would not: the next unmeasured figure is the top bar's there
        assertTrue(ToolBar.items(true).size * ToolBar.LAND_CELL_DP + ToolBar.DIVIDER_DP > StepRoute.LAND_COLUMN_DP)
        // the second column beside it: seven cells of 48 dp would be 336 dp, so its cells are 46 dp tall and 72 wide
        assertTrue(ToolBar.ROW2.size * ToolBar.LAND_CELL_DP > StepRoute.LAND_COLUMN_DP)
        assertEquals(46, ToolBar.LAND_ROW2_CELL_DP); assertEquals(322, ToolBar.landRow2HeightDp())
        assertTrue(ToolBar.landRow2HeightDp() <= StepRoute.LAND_COLUMN_DP)
        assertTrue(StepRoute.landBarFits())
        assertTrue(ToolBar.LAND_ROW2_WIDTH_DP >= ToolBar.CELL_MIN_DP)
        // the column takes nothing from the middle column's height
        assertEquals(0, StepRoute.toolRowDp(true))
    }

    // ------------------------------------------------------------------ grey and lit

    @Test fun `Undo and Redo are lit by their stacks, Delete only when it would delete, the rest always`() {
        val u = ArrayList<Int>(); val r = ArrayList<Int>()
        val s = UndoRedo(u, r)
        fun lit(item: String, d: ToolBar.DeleteState = ToolBar.DeleteState.NONE, canAdd: Boolean = true) = ToolBar.lit(item, s.canUndo, s.canRedo, d, canAdd)
        assertFalse(lit(ToolBar.UNDO)); assertFalse(lit(ToolBar.REDO))
        s.push(0)
        assertTrue(lit(ToolBar.UNDO)); assertFalse(lit(ToolBar.REDO))
        s.undo(1)
        assertFalse(lit(ToolBar.UNDO)); assertTrue(lit(ToolBar.REDO))
        s.push(0)
        assertTrue(lit(ToolBar.UNDO)); assertFalse(lit(ToolBar.REDO))
        assertFalse(lit(ToolBar.DELETE, ToolBar.DeleteState.NONE))
        assertFalse(lit(ToolBar.DELETE, ToolBar.DeleteState.GUARDED))
        assertTrue(lit(ToolBar.DELETE, ToolBar.DeleteState.READY))
        for (d in ToolBar.DeleteState.values()) for (i in listOf(ToolBar.ADD, ToolBar.LAST, ToolBar.NEXT, ToolBar.TOOLS)) assertTrue(lit(i, d))
        // THE BAR STANDS IN EVERY PHASE: where the phase places nothing new (Estimation, Client approved) Add and the type
        // used last are grey, and nothing else of the bar changes with it -- Delete of a note and the second row of a
        // vendor-added mark have no other way in at Client approved.
        for (d in ToolBar.DeleteState.values()) {
            assertFalse(lit(ToolBar.ADD, d, canAdd = false)); assertFalse(lit(ToolBar.LAST, d, canAdd = false))
            assertTrue(lit(ToolBar.TOOLS, d, canAdd = false)); assertTrue(lit(ToolBar.NEXT, d, canAdd = false))
            assertEquals(d == ToolBar.DeleteState.READY, lit(ToolBar.DELETE, d, canAdd = false))
        }
        assertEquals(listOf(true, true, true, false, true, false),
            listOf(0, 1, 2, 3, 4, 5).map { PhaseTools.can(PhaseTools.Tool.PALETTE, it) }, "the phases that place anything")
    }

    // ------------------------------------------------------------------ Delete

    @Test fun `nothing picked - Delete is grey and silent`() {
        val d = ToolBar.delete(en, wall(), null, 0)
        assertEquals(ToolBar.DeleteState.NONE, d.state); assertNull(d.reason)
        val gone = ToolBar.delete(en, wall(), "no-such-id", 0)
        assertEquals(ToolBar.DeleteState.NONE, gone.state); assertNull(gone.reason)
    }

    @Test fun `a picked Existing mark, a Line, an area, a Tape and a chain - Delete is ready, one tap`() {
        val p = wall()
        for (id in listOf(D1, W1, E1, "m1", "m2", "t1", "k1")) {
            val d = ToolBar.delete(en, p, id, 0)
            assertEquals(ToolBar.DeleteState.READY, d.state, id); assertNull(d.reason, id)
        }
    }

    @Test fun `a locked item - Delete stays grey and says to unlock it first`() {
        val p = wall()
        for (id in listOf(D1, "m1", "k1")) {
            lock(p, id)
            val d = ToolBar.delete(en, p, id, 0)
            assertEquals(ToolBar.DeleteState.GUARDED, d.state, id)
            assertEquals(SurveyPrepEdit.refusal(en, p.itemById(id)!!.code), d.reason, id)
        }
    }

    @Test fun `a mark past Existing - Delete stays grey and points at Details, in every phase that would let it be touched`() {
        val p = wall()
        var seen = 0
        for (id in ids) for (st in stages) {
            val mark = p.markById(id)?.second ?: continue
            if (MarkLife.deleteWord(mark) == MarkLife.DeleteWord.DELETE) continue
            val d = ToolBar.delete(en, p, id, st)
            assertEquals(ToolBar.DeleteState.GUARDED, d.state, "$id at $st")
            assertNotNull(d.reason, "$id at $st")
            if (PhaseTools.delOk(p, id, st)) { assertEquals(en.sp_bar_delete_past, d.reason, "$id at $st"); seen++ }
        }
        assertTrue(seen > 0, "the fixture holds a mark past Existing that its phase lets be touched")
        assertEquals("Past Existing: change its state under Details", en.sp_bar_delete_past)
    }

    @Test fun `where the phase does not let an item be deleted - Delete stays grey and says the phase's own line`() {
        val p = wall()
        var seen = 0
        for (id in ids) for (st in stages) {
            if (PhaseTools.delOk(p, id, st)) continue
            val d = ToolBar.delete(en, p, id, st)
            assertEquals(ToolBar.DeleteState.GUARDED, d.state, "$id at $st")
            assertEquals(PhaseTools.refuseText(en, p, id, st), d.reason, "$id at $st")
            seen++
        }
        assertTrue(seen > 0, "some phase refuses a delete")
    }

    @Test fun `the reference rectangle stays - grey, with its own line`() {
        val p = wall()
        val ref = SurveyRef.id("front")
        assertTrue(SurveyRef.isId(ref))
        val d = ToolBar.delete(en, p, ref, 0)
        assertEquals(ToolBar.DeleteState.GUARDED, d.state)
        assertEquals(SurveyRef.noDelete(en), d.reason)
    }

    @Test fun `THE GUARD IS NOT WEAKER THAN THE MODEL - Delete is ready only where the panel's own Delete cell stood`() {
        val p = wall()
        lock(p, W1)
        var ready = 0
        for (id in ids) for (st in stages) {
            val d = ToolBar.delete(en, p, id, st)
            val cell = MarkSheet.acts(en, p, id, st, id, shape = true).delete
            if (d.state == ToolBar.DeleteState.READY) {
                ready++
                assertNotNull(cell, "$id at $st: the bar would delete what the model's acts do not offer to")
                assertTrue(PhaseTools.delOk(p, id, st), "$id at $st")
                assertFalse(p.itemById(id)!!.locked, "$id at $st")
            }
            // a grey Delete that takes a tap always has something to say
            if (d.state == ToolBar.DeleteState.GUARDED) assertTrue(!d.reason.isNullOrBlank(), "$id at $st")
        }
        assertTrue(ready > 0)
    }

    // ------------------------------------------------------------------ the second row

    @Test fun `the second row is always seven equal cells in one order - Lock, Duplicate, Fine move, Four corners, Lock all, Details, More`() {
        assertEquals(listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, ToolBar.SHAPE, SurveyPrepEdit.LOCK_ALL, ToolBar.DETAILS, ToolBar.MORE),
            ToolBar.ROW2)
        assertEquals(7, ToolBar.ROW2.size); assertEquals(ToolBar.MORE, ToolBar.ROW2.last())
        // seven equal cells on the 360 dp phone: 51 dp each, a finger's target, and never wider than the phone
        assertEquals(51, ToolBar.row2CellDp(ToolBar.PHONE_DP))
        for (w in listOf(360, 393, 412)) {
            assertTrue(ToolBar.row2CellDp(w) >= ToolBar.CELL_MIN_DP, "$w dp")
            assertTrue(ToolBar.row2CellDp(w) * ToolBar.ROW2.size <= w, "$w dp")
        }
        // 60 dp tall: "Fine move" and "Four corners" stand on two lines
        assertEquals(60, ToolBar.ROW2_ROW_DP)
        val p = wall()
        for (id in ids + listOf(null)) for (st in stages)
            assertEquals(ToolBar.ROW2, ToolBar.second(en, p, id, st, null).map { it.id }, "$id at $st")
        // Delete is not in it: it has one place, the bar
        assertFalse(ToolBar.ROW2.contains(SurveyPrepEdit.DELETE))
    }

    @Test fun `nothing picked - the six acts are grey, in plain words, and none runs - More alone is lit`() {
        val row = ToolBar.second(en, wall(), null, 0, null)
        assertEquals(listOf("Lock", "Duplicate", "Fine move", "Four corners", "Lock all", "Details", "More"), row.map { it.text })
        for (s in row.dropLast(1)) { assertFalse(s.on, s.id); assertNull(s.act, s.id) }
        assertEquals(ToolBar.MORE, row.last().id)
    }

    @Test fun `More is always lit and runs no act of the model - picked or not, in every phase`() {
        val p = wall()
        for (id in ids + listOf(null)) for (st in stages) {
            val more = ToolBar.second(en, p, id, st, null).last()
            assertEquals(ToolBar.MORE, more.id, "$id at $st")
            assertTrue(more.on, "$id at $st"); assertNull(more.act, "$id at $st")
            assertEquals(en.common_more_2, more.text); assertEquals(en.common_more_2, more.aria)
        }
    }

    @Test fun `a picked item lights exactly the acts the model gives it, and Details where it has a sheet`() {
        val p = wall()
        lock(p, W1)
        var lit = 0
        for (id in ids) for (st in stages) for (placed in listOf(null, "exist", "wish", "vadd")) {
            val a = MarkSheet.acts(en, p, id, st, placed, shape = true)
            val row = ToolBar.second(en, p, id, st, placed).associateBy { it.id }
            // Duplicate asks what this capture's chip was cycled to, never the item's own id
            assertEquals(PhaseTools.copyOk(p, id, st, placed), row.getValue(SurveyPrepEdit.DUPLICATE).on, "duplicate of $id at $st, $placed")
            for (k in listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL)) {
                val s = row.getValue(k)
                assertEquals(a.has(k), s.on, "$k of $id at $st")
                assertEquals(if (a.has(k)) k else null, s.act, "$k of $id at $st")
                if (s.on) { lit++; assertEquals(a.all.first { it.id == k }.text, s.text) }
            }
            val shape = row.getValue(ToolBar.SHAPE)
            val free = a.has(SurveyPrepEdit.SHAPE_FREE); val box = a.has(SurveyPrepEdit.SHAPE_BOX)
            assertFalse(free && box)
            assertEquals(free || box, shape.on, "shape of $id at $st")
            assertEquals(if (free) SurveyPrepEdit.SHAPE_FREE else if (box) SurveyPrepEdit.SHAPE_BOX else null, shape.act)
            val det = row.getValue(ToolBar.DETAILS)
            assertEquals(MarkSheet.opens(p, id), det.on, "details of $id")
            assertNull(det.act)
        }
        assertTrue(lit > 0)
        // a locked mark reads Unlock, a mark that is a box reads Four corners
        val w1 = ToolBar.second(en, p, W1, 0, null).associateBy { it.id }
        assertEquals(en.common_unlock, w1.getValue(SurveyPrepEdit.LOCK).text)
        val d1 = ToolBar.second(en, p, D1, 0, null).associateBy { it.id }
        assertEquals(en.common_lock, d1.getValue(SurveyPrepEdit.LOCK).text)
        assertEquals(en.sp_shape_four_corners, d1.getValue(ToolBar.SHAPE).text)
        assertEquals(SurveyPrepEdit.SHAPE_FREE, d1.getValue(ToolBar.SHAPE).act)
    }

    @Test fun `a lit act the model refuses says why - an unlock it does not open, Lock all where the phase has no bulk acts`() {
        val p = wall()
        for (id in ids) for (st in stages) {
            assertEquals(SurveyPrepEdit.unlockRefusal(en, p, id), ToolBar.refusal(en, p, id, SurveyPrepEdit.LOCK, st))
            assertEquals(if (PhaseTools.bulk(st)) null else PhaseTools.refuseBulk(en, st), ToolBar.refusal(en, p, id, SurveyPrepEdit.LOCK_ALL, st))
            for (k in listOf(SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SurveyPrepEdit.SHAPE_FREE, SurveyPrepEdit.SHAPE_BOX))
                assertNull(ToolBar.refusal(en, p, id, k, st))
        }
    }

    // ------------------------------------------------------------------ the Tools cell

    @Test fun `the second row opens by a cell of the bar's own size - one tap, nothing dragged, and it is never grey`() {
        // a cell like the others: it has the bar's cell width and the bar's whole height under a finger
        for (n in listOf(false, true)) {
            assertTrue(ToolBar.TOOLS in ToolBar.items(n))
            assertTrue(ToolBar.cellDp(ToolBar.PHONE_DP, n) >= ToolBar.HIT_DP, "next=$n")
        }
        assertTrue(ToolBar.HIT_DP >= 48); assertTrue(ToolBar.ROW_DP >= ToolBar.HIT_DP); assertTrue(ToolBar.LAND_CELL_DP >= ToolBar.HIT_DP)
        // it stands in every phase and with nothing picked: More is behind it
        for (d in ToolBar.DeleteState.values()) for (add in listOf(false, true))
            assertTrue(ToolBar.lit(ToolBar.TOOLS, canUndo = false, canRedo = false, delete = d, canAdd = add))
    }

    // ------------------------------------------------------------------ its words

    @Test fun `Save in landscape - what the 32 dp bar and the 6 dp over it leave short of 48 is taken under the bar`() {
        assertEquals(10f, ToolBar.reachBelowDp(aboveDp = 6f, ownDp = 32f))
        assertEquals(48f, ToolBar.reachBelowDp(aboveDp = 0f, ownDp = 0f))      // before the bar is measured: the whole 48
        assertEquals(0f, ToolBar.reachBelowDp(aboveDp = 8f, ownDp = 40f))
        assertEquals(0f, ToolBar.reachBelowDp(aboveDp = 20f, ownDp = 40f))     // never negative
    }

    @Test fun `the bar's words are plain and its own - no other product is named`() {
        assertEquals("Add", en.common_add); assertEquals("Undo", en.sp_aria_undo); assertEquals("Redo", en.fp_redo)
        assertEquals("Delete", en.common_delete); assertEquals("More", en.common_more_2); assertEquals("Details", en.app_details)
        assertEquals("Show the second row of tools", en.sp_bar_aria_more_tools)
        assertEquals("Hide the second row of tools", en.sp_bar_aria_hide_tools)
        assertEquals("Tools", en.sp_bar_tools)
        val banned = "image" + "meter"
        for (t in listOf(en.sp_bar_aria_more_tools, en.sp_bar_aria_hide_tools, en.sp_bar_delete_past)) assertFalse(t.lowercase().contains(banned))
    }
}

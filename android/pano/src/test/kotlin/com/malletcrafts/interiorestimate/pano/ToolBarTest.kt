package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE ONE TOOLBAR OF 2 · MARK (Amit, 1 Dec 2026: "Yes, this layout"; "One build, colour next"): its order, its widths
 * on the 360 dp phone, what is grey, what a grey Delete says, the second row and the Tools cell that opens it
 * (the pictures of 3 Dec 2026: "Yes, build this") -- [ToolBar], pure. And THE COLOUR CELL of the second row (Amit,
 * 13 Dec 2026, on its pictures: "s good"; "Every mark of that type"): its place, when it is lit, the colour it shows,
 * and that landscape's column does not draw it.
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
        // the colour of a mark type has no cell in the bar: its cell is the second row's, before More (13 Dec 2026)
        for (n in listOf(false, true)) assertFalse(ToolBar.items(n).any { it.contains("col") })
        for (n in listOf(false, true)) assertFalse(ToolBar.COLOUR in ToolBar.items(n))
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
        // the second column beside it: its seven cells at 48 dp would be 336 dp, so they are 46 dp tall and 72 wide
        assertEquals(7, ToolBar.LAND_ROW2.size)
        assertTrue(ToolBar.LAND_ROW2.size * ToolBar.LAND_CELL_DP > StepRoute.LAND_COLUMN_DP)
        assertEquals(46, ToolBar.LAND_ROW2_CELL_DP); assertEquals(322, ToolBar.landRow2HeightDp())
        assertTrue(ToolBar.landRow2HeightDp() <= StepRoute.LAND_COLUMN_DP)
        assertTrue(StepRoute.landBarFits())
        assertTrue(ToolBar.LAND_ROW2_WIDTH_DP >= ToolBar.CELL_MIN_DP)
        // the column takes nothing from the middle column's height
        assertEquals(0, StepRoute.toolRowDp(true))
    }

    @Test fun `in landscape the second column keeps its seven cells - Colour is not drawn there, and no cell is made lower to fit it`() {
        // the row's eight without Colour, in the row's own order, More still last
        assertEquals(ToolBar.ROW2 - ToolBar.COLOUR, ToolBar.LAND_ROW2)
        assertEquals(listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, ToolBar.SHAPE, SurveyPrepEdit.LOCK_ALL, ToolBar.DETAILS, ToolBar.MORE),
            ToolBar.LAND_ROW2)
        assertFalse(ToolBar.COLOUR in ToolBar.LAND_ROW2)
        // eight cells of the column's 46 dp would stand 368 dp high in a column of 324: they do not fit ...
        assertEquals(368, ToolBar.ROW2.size * ToolBar.LAND_ROW2_CELL_DP)
        assertTrue(ToolBar.ROW2.size * ToolBar.LAND_ROW2_CELL_DP > StepRoute.LAND_COLUMN_DP)
        // ... and the cell that eight would need, 40 dp, is lower than the column's cells are: they stay 46
        assertEquals(40, StepRoute.LAND_COLUMN_DP / ToolBar.ROW2.size)
        assertTrue(StepRoute.LAND_COLUMN_DP / ToolBar.ROW2.size < ToolBar.LAND_ROW2_CELL_DP)
        assertEquals(46, ToolBar.LAND_ROW2_CELL_DP); assertEquals(322, ToolBar.landRow2HeightDp())
        assertTrue(StepRoute.landBarFits())
        // WHAT THE SCREEN DRAWS: every cell upright, the seven in landscape -- whatever is picked, in every phase
        val p = wall()
        for (id in ids + listOf(null)) for (st in stages) {
            val row = ToolBar.second(en, p, id, st, null)
            assertEquals(ToolBar.ROW2, ToolBar.drawn(row, land = false).map { it.id }, "$id at $st")
            assertEquals(ToolBar.LAND_ROW2, ToolBar.drawn(row, land = true).map { it.id }, "$id at $st")
            // the cells kept are the row's own, with the state they had: nothing but Colour is left out
            for (s in ToolBar.drawn(row, land = true)) assertTrue(row.any { it === s }, "${s.id} of $id at $st")
            assertEquals(listOf(ToolBar.COLOUR), (row - ToolBar.drawn(row, land = true).toSet()).map { it.id }, "$id at $st")
        }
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

    @Test fun `THE REASON DELETE IS OFF STANDS IN VIEW - one line naming Delete with the guard's own reason, and no line while Delete is ready or nothing is picked`() {
        val p = wall()
        lock(p, "m1")
        val open = Layers.gate(Layers.ALL, false)
        val vendorView = Layers.gate(Layers.VENDOR, false)
        val frozen = Layers.gate(Layers.ALL, true)
        var guarded = 0; var ready = 0
        for (id in ids + SurveyRef.id("front")) for (st in stages + listOf(open, vendorView, frozen)) {
            val d = ToolBar.delete(en, p, id, st)
            val line = ToolBar.deleteLine(en, p, id, st)
            if (d.state == ToolBar.DeleteState.GUARDED) {
                assertNotNull(d.reason, "a guarded Delete always has its reason: $id at $st")
                assertEquals("Delete is off: " + d.reason, line, "$id at $st"); guarded++
            } else { assertNull(line, "$id at $st"); ready++ }
        }
        assertTrue(guarded > 0 && ready > 0, "the fixture meets both: $guarded guarded, $ready not")
        // the five situations of the owner's point, each by the words he reads
        fun line(id: String?, st: Int?) = ToolBar.deleteLine(en, p, id, st)
        assertEquals("Delete is off: " + SurveyRef.noDelete(en), line(SurveyRef.id("front"), open), "the reference rectangle")
        assertEquals("Delete is off: FD2 is frozen — the Project Manager unfreezes the room first", line(D2, frozen), "a frozen room")
        // (§37 MOVED THIS PIN: a wish shown in the Vendor view was "Delete is off: FD2 is a wish — show Wish list or All to
        // change it"; under "Any mark until Freeze" (Amit, 18 Dec 2026) it is deleted there, so no line stands)
        assertNull(line(D2, vendorView), "a wish in the Vendor view is deleted")
        assertEquals("Delete is off: " + SurveyPrepEdit.refusal(en, p.itemById("m1")!!.code), line("m1", open), "a locked item")
        val past = ids.flatMap { id -> stages.map { st -> id to st } }.first { (id, st) ->
            p.markById(id)?.second?.let { MarkLife.deleteWord(it) != MarkLife.DeleteWord.DELETE } == true && PhaseTools.delOk(p, id, st)
        }
        assertEquals("Delete is off: Past Existing: change its state under Details", line(past.first, past.second), "a mark past Existing")
        // ready, and nothing picked: no line stands
        assertNull(line(W1, open)); assertNull(line(null, open)); assertNull(line("no-such-id", open))
    }

    @Test fun `ANY MARK UNTIL FREEZE - under Layers every mark of every layer is deleted whatever state an older build stored, and only a frozen room, the reference and a lock grey Delete`() {
        // Amit, 18 Dec 2026, his phone test of 0.3.396: "so why he can not delete anything? we are operating on layers
        // only. so what is existing state?"; his answer "Any mark until Freeze" (DESIGN-imagemeter §37). D2 is a wish and
        // W2 a suggestion, each with the state an older build stored (past Existing)
        val p = wall()
        assertTrue(listOf(D2, W2).all { MarkLife.pastExisting(p.markById(it)!!.second) }, "the fixture's wish and suggestion carry a state")
        for (view in Layers.VIEWS) {
            val open = Layers.gate(view, false)
            for (id in ids) {
                val d = ToolBar.delete(en, p, id, open)
                assertEquals(ToolBar.DeleteState.READY, d.state, "$id in $view"); assertNull(ToolBar.deleteLine(en, p, id, open), "$id in $view")
                assertNotNull(MarkSheet.acts(en, p, id, open, id, shape = true).delete, "$id in $view: the acts' own Delete cell stands")
            }
            val frozen = Layers.gate(view, true)
            for (id in listOf(D2, W2)) {
                val d = ToolBar.delete(en, p, id, frozen)
                assertEquals(ToolBar.DeleteState.GUARDED, d.state, "$id in $view, frozen")
                assertEquals(en.layer_refuse_frozen_x(p.itemById(id)!!.code), d.reason, "$id in $view, frozen")
            }
            // a frozen room freezes its wishes and suggestions; a survey mark, a Note, a Line, a Tape and a chain are not held
            for (id in listOf(D1, W1, E1, N1, "t1", "m1", "m2", "k1")) assertEquals(ToolBar.DeleteState.READY, ToolBar.delete(en, p, id, frozen).state, "$id in $view, frozen")
            assertEquals(ToolBar.DeleteState.GUARDED, ToolBar.delete(en, p, SurveyRef.id("front"), open).state, "the reference in $view")
            // the old state's words are never the answer under Layers, and the acts' cell reads Delete, never Drop
            for (id in ids) assertNotEquals(en.sp_bar_delete_past, ToolBar.delete(en, p, id, frozen).reason, "$id in $view")
            assertEquals(en.common_delete, MarkSheet.acts(en, p, D2, open, D2, shape = true).delete!!.text)
            assertEquals(en.sp_delete_x(SurveyPrepEdit.labelOf(en, p, D2)!!), SurveyPrepEdit.deleteLabel(en, p, D2, open))
        }
        lock(p, D1)
        assertEquals(ToolBar.DeleteState.GUARDED, ToolBar.delete(en, p, D1, Layers.gate(Layers.ALL, false)).state, "a lock still greys it")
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

    @Test fun `the second row is always eight equal cells in one order - Lock, Duplicate, Fine move, Four corners, Lock all, Details, Colour, More`() {
        assertEquals(listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, ToolBar.SHAPE, SurveyPrepEdit.LOCK_ALL, ToolBar.DETAILS, ToolBar.COLOUR, ToolBar.MORE),
            ToolBar.ROW2)
        assertEquals(8, ToolBar.ROW2.size); assertEquals(ToolBar.MORE, ToolBar.ROW2.last())
        // COLOUR STANDS DIRECTLY AFTER DETAILS AND DIRECTLY BEFORE MORE (Amit, 13 Dec 2026, on the pictures: "s good")
        assertEquals(ToolBar.ROW2.indexOf(ToolBar.DETAILS) + 1, ToolBar.ROW2.indexOf(ToolBar.COLOUR))
        assertEquals(ToolBar.ROW2.indexOf(ToolBar.MORE) - 1, ToolBar.ROW2.indexOf(ToolBar.COLOUR))
        assertEquals(1, ToolBar.ROW2.count { it == ToolBar.COLOUR })
        // EIGHT equal cells on the 360 dp phone: 45 dp each, as the approved picture has them, and never wider than the
        // phone. That is 3 dp under the bar's 48 ACROSS -- the row is 60 dp tall, so the finger has its 48 the other
        // way, as it has in landscape's second column (46 by 72). On a wider phone a cell is a full 48 across again.
        assertEquals(45, ToolBar.row2CellDp(ToolBar.PHONE_DP))
        assertEquals(3, ToolBar.CELL_MIN_DP - ToolBar.row2CellDp(ToolBar.PHONE_DP))
        assertTrue(ToolBar.ROW2_ROW_DP >= ToolBar.HIT_DP)
        assertEquals(49, ToolBar.row2CellDp(393)); assertEquals(51, ToolBar.row2CellDp(412))
        for (w in listOf(393, 412)) assertTrue(ToolBar.row2CellDp(w) >= ToolBar.CELL_MIN_DP, "$w dp")
        for (w in listOf(360, 393, 412)) assertTrue(ToolBar.row2CellDp(w) * ToolBar.ROW2.size <= w, "$w dp")
        // 60 dp tall: "Fine move" and "Four corners" stand on two lines
        assertEquals(60, ToolBar.ROW2_ROW_DP)
        val p = wall()
        for (id in ids + listOf(null)) for (st in stages)
            assertEquals(ToolBar.ROW2, ToolBar.second(en, p, id, st, null).map { it.id }, "$id at $st")
        // Delete is not in it: it has one place, the bar
        assertFalse(ToolBar.ROW2.contains(SurveyPrepEdit.DELETE))
    }

    /**
     * DETAILS LEAVES THE ROW UNDER LAYERS (Amit, 18 Dec 2026: "too many click to reach there"; "user should use top
     * golden box of id"; DESIGN-imagemeter §37): on every gate -- each view, open or frozen -- the row is the other
     * seven cells in the same order, Colour and More kept; the gold box's sheet is the way in. An old stage keeps eight.
     */
    @Test fun `under layers the second row has no Details cell -- seven cells, Colour and More kept, an old stage keeps eight`() {
        val p = wall()
        for (view in Layers.VIEWS) for (frozen in listOf(false, true)) for (id in ids + listOf(null)) {
            val st = Layers.gate(view, frozen)
            val row = ToolBar.second(en, p, id, st, null)
            assertEquals(ToolBar.ROW2 - ToolBar.DETAILS, row.map { it.id }, "$id in $view, frozen $frozen")
            assertEquals(ToolBar.LAND_ROW2 - ToolBar.DETAILS, ToolBar.drawn(row, land = true).map { it.id }, "$id in $view")
            assertTrue(row.last().on, "More is always lit")
        }
        assertEquals(ToolBar.ROW2, ToolBar.second(en, p, D1, 0, null).map { it.id })
    }

    @Test fun `nothing picked - the six acts and Colour are grey, in plain words, and none runs - More alone is lit`() {
        val row = ToolBar.second(en, wall(), null, 0, null)
        assertEquals(listOf("Lock", "Duplicate", "Fine move", "Four corners", "Lock all", "Details", "Colour", "More"), row.map { it.text })
        for (s in row.dropLast(1)) { assertFalse(s.on, s.id); assertNull(s.act, s.id) }
        // a grey Colour cell shows no type's colour, and no other cell ever carries one
        for (s in row) assertNull(s.colour, s.id)
        assertEquals(ToolBar.MORE, row.last().id)
    }

    // ------------------------------------------------------------------ the Colour cell

    /** Runs [block] with colours chosen and puts back what was chosen before it, whatever happens: the choices are one
     *  setting of the phone ([MarkColours.chosen]), so a test never leaves one behind for the next. */
    private fun choosing(block: () -> Unit) {
        val before = HashMap(MarkColours.chosen)
        try { block() } finally { MarkColours.chosen.clear(); MarkColours.chosen.putAll(before) }
    }

    @Test fun `Colour is lit for a picked mark that is no Note - whatever its layer, its state, its lock or the phase - and grey for a Note and for what has no type`() {
        val p = wall()
        lock(p, W1)
        val ref = SurveyRef.id("front")
        var lit = 0; var grey = 0
        for (id in ids + listOf(null, "no-such-id", ref)) for (st in stages) for (placed in listOf(null, "exist", "wish", "vadd")) {
            val c = ToolBar.second(en, p, id, st, placed).single { it.id == ToolBar.COLOUR }
            // THE RULE: a mark that is no Note. A Note's pin is drawn in fixed colours ([NotePin]), so its type's colour
            // would not show on it: its cell is grey, with no swatch and no type to change
            val mark = id?.let { p.markById(it) }?.takeUnless { MarkLife.isNote(it.second) }
            // it runs no act of the model: the screen opens the sheet of colours, as it opens Details
            assertNull(c.act, "$id at $st"); assertEquals("Colour", c.text); assertEquals("Colour", c.aria)
            assertEquals(mark != null, c.on, "$id at $st, $placed")
            if (mark != null) {
                lit++
                // THE SWATCH IS THE COLOUR IN FORCE OF THE PICKED MARK'S TYPE on its own surface
                val type = SurveyPrep.typeOf(mark.first, mark.second.t)
                assertEquals(type.colour, c.colour, "$id at $st")
                assertEquals(type.name, ToolBar.colourType(p, id)!!.name, "$id")
            } else {
                grey++
                assertNull(c.colour, "$id at $st"); assertNull(ToolBar.colourType(p, id), "$id")
            }
        }
        assertTrue(lit > 0); assertTrue(grey > 0)
        // WHICH IS WHICH. Every mark that is no Note: an Existing one, a locked one, a wish, a vendor-added one ...
        assertTrue(p.itemById(W1)!!.locked)
        for (id in listOf(D1, W1, E1, D2, W2)) assertNotNull(ToolBar.colourType(p, id), id)
        // ... and not the Note -- it IS a mark, with a type of its own, and it is left out all the same ...
        val (noteAt, note) = p.markById(N1)!!
        assertTrue(MarkLife.isNote(note)); assertEquals("Note", SurveyPrep.typeOf(noteAt, note.t).name)
        // ... nor anything that has no type: a kept Tape, a Line, an area, a kept chain, the reference rectangle, nothing
        for (id in listOf(N1, "t1", "m1", "m2", "k1", ref, "no-such-id", null)) assertNull(ToolBar.colourType(p, id), "$id")
        // the phase never greys it: the colour is a setting of this phone, not a change of the mark ...
        for (id in listOf(D1, W1, D2, W2)) for (st in stages)
            assertTrue(ToolBar.second(en, p, id, st, null).single { it.id == ToolBar.COLOUR }.on, "$id at $st")
        // ... and no phase lights it for the Note
        for (st in stages)
            assertFalse(ToolBar.second(en, p, N1, st, null).single { it.id == ToolBar.COLOUR }.on, "$N1 at $st")
        assertEquals(listOf("Door", "Window", "Electric point", "Door", "Window"),
            listOf(D1, W1, E1, D2, W2).map { ToolBar.colourType(p, it)!!.name })
    }

    @Test fun `the Colour cell's swatch follows the choice at once - the usual colour, the chosen one, and the usual again`() = choosing {
        val p = wall()
        fun swatch(id: String) = ToolBar.second(en, p, id, 0, null).single { it.id == ToolBar.COLOUR }.colour
        MarkColours.chosen.clear()
        assertEquals(0xff8a3d, swatch(D1)); assertEquals(0x4dabf7, swatch(W1))
        MarkColours.choose("Window", 0x69db7c)
        // every Window, the Existing one and the vendor-added one alike; the Door beside them keeps its own
        assertEquals(0x69db7c, swatch(W1)); assertEquals(0x69db7c, swatch(W2)); assertEquals(0xff8a3d, swatch(D1)); assertEquals(0xff8a3d, swatch(D2))
        MarkColours.choose("Window", null)
        assertEquals(0x4dabf7, swatch(W1)); assertEquals(0x4dabf7, swatch(W2))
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
        // the Colour cell and its sheet: the type's own name stands in the title and in the line under it
        assertEquals("Colour", en.sp_bar_colour); assertEquals("Back to the usual colour", en.sp_bar_colour_back)
        assertEquals("Window colour", en.sp_bar_colour_of_x(T = "Window"))
        assertEquals("Every Window mark takes this colour.", en.sp_bar_colour_every_x(T = "Window"))
        val banned = "image" + "meter"
        for (t in listOf(en.sp_bar_aria_more_tools, en.sp_bar_aria_hide_tools, en.sp_bar_delete_past, en.sp_bar_colour,
            en.sp_bar_colour_back, en.sp_bar_colour_of_x(T = "Window"), en.sp_bar_colour_every_x(T = "Window"))) assertFalse(t.lowercase().contains(banned))
    }
}

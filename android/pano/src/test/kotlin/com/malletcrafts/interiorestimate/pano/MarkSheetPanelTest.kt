package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.MarkSheet.Outcome
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * THE PANEL THAT SLIDES UP (port 63 slice I2a; DESIGN-imagemeter §6, §13's I2 rows, §14 "I2"). Amit, 16 Nov 2026: "a
 * slide up screen in imagemeter give more options. imagemeter is gold standard when it comes to image annotation." and
 * "navigation button and D2 aer very close where d2 get accidentally fired. same for delete button for any item."
 *
 * The pure rules of the Mark sheet as a panel: its ACTS ([MarkSheet.acts], carried from the long-press menu through
 * [DeleteGuard.last]) -- Lock / Unlock · Duplicate · Fine move on line 1; the four-corner shape row (off until slice
 * Q2) · Lock all · a 24 dp gap · Delete LAST on line 2; no delete cell past Existing; what the phase forbids not drawn;
 * a Tape and a chain as sheet items; Done in the head; the fold; an act as Done followed by the act; and the 300 ms in
 * which the panel takes no tap. The synthetic room and wall of PickTest. Since slice I2b this is what :app draws
 * (app/MarkSheet.kt, read as source by MeasureScreenTest, MarkSheetTest and DeleteGuardTest): :app is compiled only by
 * CI. And from that slice: the panel stands WHOLE while a box of it has the keyboard.
 *
 * SINCE THE ONE TOOLBAR (Amit, 1 Dec 2026: "Yes, this layout"; "Delete in the bar") the panel is DETAILS: :app draws
 * its head, its Done and its blocks and NO row of acts -- Delete is the toolbar's cell and Lock, Duplicate, Fine move,
 * the shape and Lock all are its second row ([ToolBar.second], ToolBarTest). [MarkSheet.acts] is kept as the pure list
 * those cells are read from, so what is pinned of it here still holds; the fold and an act's own Done are gone.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class MarkSheetPanelTest {

    private val en = Tx.EN
    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)
    private val at: Instant = Instant.parse("2026-11-23T09:00:00Z")
    private val STAGES: List<Int?> = listOf(0, 1, 2, 3, 4, 5, null)

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double,
                                    extra: Map<String, Any?> = emptyMap()): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, extra).also { surface(s).marks.add(it) }

    private val wish = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)
    private val vadd = mapOf(MarkLife.KEY_BORN to MarkLife.VADD, MarkLife.KEY_LIFE to MarkLife.VADD)

    /** PickTest's wall: a door, an electric point and a window; a Note, a door born a wish, a window a vendor added;
     *  a tape, a Line, an area and a chain. */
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

    private val D1 = "id-front-D1"; private val D2 = "id-front-D2"; private val W1 = "id-front-W1"; private val W2 = "id-front-W2"
    private val E1 = "id-front-E1"; private val N1 = "id-front-${MarkTypes.NOTE}1"
    private val ALL = listOf(D1, W1, E1, N1, D2, W2, "t1", "m1", "m2", "k1")

    private fun lock(p: SurveyPrep.Prep, id: String) { assertEquals(true, SurveyPrepEdit.setLocked(p, id, true)) }
    private fun said(a: MarkSheet.Acts) = a.line1.joinToString("|") { it.text } + " / " + a.line2.joinToString("|") { it.text }
    private fun ids(a: MarkSheet.Acts) = a.all.map { it.id }

    // ------------------------------------------------------------------ the acts

    @Test fun `the acts at Survey - Lock, Duplicate, Fine move on line 1 - Lock all, then Delete last on line 2`() {
        val p = wall()
        // (port 63 slice F3a moved the Tape out of this list: with the Tape tool off -- Features.TAPES -- its panel has no
        // Duplicate, a copy of a Tape being a new Tape; with the switch on it has these five acts, as it had. Below.)
        for (id in listOf(D1, W1, E1, N1, "m1", "m2")) {
            val a = MarkSheet.acts(en, p, id, 0, null)
            assertEquals("Lock|Duplicate|Fine move / Lock all|Delete", said(a), id)
            assertEquals(listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL, SurveyPrepEdit.DELETE), ids(a), id)
            assertEquals(2, a.rows); assertSame(a.line2.last(), a.delete); assertTrue(a.delete!!.delete)
            assertEquals(1, a.all.count { it.delete }, "one delete cell, and no other act is drawn as one")
        }
        assertEquals("fine", MarkSheet.FINE)
        // THE TAPE: no Duplicate while the Tape tool is off; everything else its panel offered; Delete still last and apart
        MarkSheet.acts(en, p, "t1", 0, null, tapes = false).let { a ->
            assertEquals("Lock|Fine move / Lock all|Delete", said(a))
            assertEquals(listOf(SurveyPrepEdit.LOCK, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL, SurveyPrepEdit.DELETE), ids(a))
            assertEquals(2, a.rows); assertSame(a.line2.last(), a.delete)
        }
        MarkSheet.acts(en, p, "t1", 0, null, tapes = true).let { a ->
            assertEquals("Lock|Duplicate|Fine move / Lock all|Delete", said(a))
            assertEquals(listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL, SurveyPrepEdit.DELETE), ids(a))
        }
        assertEquals(said(MarkSheet.acts(en, p, "t1", 0, null, tapes = Features.TAPES)), said(MarkSheet.acts(en, p, "t1", 0, null)), "the default IS the switch")
        // the cell reads "Lock all"; a screen reader is told the group, in the menu's own words -- and what Lock and Delete act on
        val door = MarkSheet.acts(en, p, D1, 0, null)
        assertEquals(listOf("Lock FD1", "Duplicate", "Fine move", "Lock all Door", "Delete FD1 Door"), door.all.map { it.aria })
        // (F3a: the cell is found by what it is, not by its place -- the Tape's acts are four or five as its switch stands)
        assertEquals("Lock all tapes", MarkSheet.acts(en, p, "t1", 0, null).all.single { it.id == SurveyPrepEdit.LOCK_ALL }.aria); assertEquals("Delete F-T1 tape", MarkSheet.acts(en, p, "t1", 0, null).delete!!.aria)
        assertEquals("Lock all Line marks", MarkSheet.acts(en, p, "m2", 0, null).all[3].aria)
        // unread is Survey's: the same acts
        for (id in ALL) assertEquals(said(MarkSheet.acts(en, p, id, 0, null)), said(MarkSheet.acts(en, p, id, null, null)), id)
        // an id that is no item, the reference rectangle's included: no act -- it has no panel
        assertEquals(0, MarkSheet.acts(en, p, "nobody", 0, null).rows); assertSame(MarkSheet.Acts.NONE, MarkSheet.acts(en, p, SurveyRef.id("front"), 0, null))
    }

    @Test fun `a locked item reads Unlock, has no Fine move, and keeps its Delete - a group all locked reads Unlock all`() {
        val p = wall(); lock(p, D1)
        val a = MarkSheet.acts(en, p, D1, 0, null)
        // the door born a wish is a Door too, and unlocked: the group is not all locked, so the cell still reads Lock all
        assertEquals("Unlock|Duplicate / Lock all|Delete", said(a))
        assertEquals(listOf("Unlock FD1", "Duplicate", "Lock all Door", "Delete FD1 Door"), a.all.map { it.aria })
        assertFalse(MarkSheet.fineOk(p, D1, 0)); assertNotNull(a.delete, "Delete is drawn on a locked item, and answers the lock's words")
        lock(p, D2)
        val all = MarkSheet.acts(en, p, D1, 0, null)
        assertEquals("Unlock|Duplicate / Unlock all|Delete", said(all))
        assertEquals(listOf("Unlock FD1", "Duplicate", "Unlock all Door", "Delete FD1 Door"), all.all.map { it.aria })
        // a Tape, the only one on the wall: locked, its group is all locked
        // (F3a: its Duplicate is there only with the Tape tool on; locked, off, it reads Unlock / Unlock all · Delete)
        lock(p, "t1"); assertEquals("Unlock|Duplicate / Unlock all|Delete", said(MarkSheet.acts(en, p, "t1", 0, null, tapes = true)))
        assertEquals("Unlock / Unlock all|Delete", said(MarkSheet.acts(en, p, "t1", 0, null, tapes = false)))
        assertEquals("Unlock all tapes", MarkSheet.acts(en, p, "t1", 0, null).all.single { it.id == SurveyPrepEdit.LOCK_ALL }.aria)
    }

    @Test fun `a mark past Existing has no delete cell - Drop and Restore stay STATE's moves - and a Note keeps Delete`() {
        val p = wall()
        val dropped = p.put("front", "W", 3, 100.0, 300.0, 2300.0, 2600.0, mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.DROP))
        for (st in STAGES) for (id in listOf(D2, W2, dropped.id)) {
            val a = MarkSheet.acts(en, p, id, st, null)
            assertNull(a.delete, "$id at $st"); assertFalse(a.has(SurveyPrepEdit.DELETE), "$id at $st")
            assertTrue(a.all.none { it.text == "Drop" || it.text == "Restore" }, "$id at $st: ${said(a)}")
        }
        // the menu it replaces offered Drop, and Restore on the Dropped one: those are the sheet's moves now, and only there
        assertEquals("Drop", SurveyPrepEdit.menuItemsOf(en, p, D2, 0, null).last().second); assertEquals("Restore", SurveyPrepEdit.menuItemsOf(en, p, dropped.id, 0, null).last().second)
        assertEquals("Lock|Duplicate|Fine move / Lock all", said(MarkSheet.acts(en, p, D2, 0, null)))
        val moves = MarkSheet.view(en, p, MarkSheet.open(p, D2)!!, 1)!!.state!!.moves.map { it.to }
        assertTrue(MarkLife.DROP in moves, "the wish door's sheet offers Dropped at the Wish list: $moves")
        // an Existing mark and a Note are deleted: the cell is there wherever the phase shows a delete control
        for (id in listOf(D1, N1)) assertEquals("Delete", MarkSheet.acts(en, p, id, 0, null).delete!!.text, id)
        assertEquals("Delete", MarkSheet.acts(en, p, N1, 1, null).delete!!.text, "a Note is the phase's own tool up to Estimation")
    }

    @Test fun `what the phase forbids is not drawn - the menu's own cuts, with no Cancel, and Fine move only where the item may be held`() {
        val p = wall(); lock(p, E1)
        for (st in STAGES) for (picked in listOf(null, MarkLife.EXIST, MarkLife.WISH)) for (id in ALL) for (shape in listOf(false, true)) {
            val what = "$id at $st, as $picked, shape $shape"
            val menu = SurveyPrepEdit.menuItemsOf(en, p, id, st, picked, shape = shape)
            val a = MarkSheet.acts(en, p, id, st, picked, shape = shape)
            val past = p.markById(id)?.second?.let { MarkLife.deleteWord(it) != MarkLife.DeleteWord.DELETE } == true
            val want = menu.map { it.first }.filter { it != SurveyPrepEdit.CANCEL && !(past && it == SurveyPrepEdit.DELETE) }.toSet() +
                (if (MarkSheet.fineOk(p, id, st)) setOf(MarkSheet.FINE) else emptySet())
            assertEquals(want, ids(a).toSet(), what); assertEquals(ids(a).size, ids(a).toSet().size, what)
            // each line in its own order, and Delete the last of all
            assertEquals(a.line1.map { it.id }, listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE).filter { a.has(it) }, what)
            val shapes = setOf(SurveyPrepEdit.SHAPE_FREE, SurveyPrepEdit.SHAPE_BOX)
            assertEquals(a.line2.map { it.id }, a.line2.map { it.id }.sortedBy { if (it in shapes) 0 else if (it == SurveyPrepEdit.LOCK_ALL) 1 else 2 }, what)
            if (a.has(SurveyPrepEdit.DELETE)) { assertEquals(SurveyPrepEdit.DELETE, ids(a).last(), what); assertEquals(2, a.rows, what); assertTrue(a.line1.isNotEmpty(), "$what: line 1 stands between Done and Delete") }
            assertFalse(a.has(SurveyPrepEdit.CANCEL), what)
            // Fine move is exactly what may be held, less a chain
            assertEquals(Pick.mayHold(Pick.Scene(p, st, StepRoute.MARK) { s -> SurveyPrep.size(s, L, W, H) }, id) && p.chainById(id) == null, a.has(MarkSheet.FINE), what)
            if (!shape) assertTrue(a.all.none { it.id in shapes }, what)
        }
        // by hand, the phases after Survey: a surveyed door has no act at all (its menu was its head and Cancel) ...
        for (st in listOf(1, 2, 3, 4, 5)) { assertEquals(0, MarkSheet.acts(en, p, D1, st, null).rows, "at $st"); assertEquals(" / ", said(MarkSheet.acts(en, p, D1, st, null))) }
        // ... a door born a wish, at the Wish list: locked, moved, never copied, never deleted
        assertEquals("Lock|Fine move / Lock all", said(MarkSheet.acts(en, p, D2, 1, null)))
        // ... a vendor's window: at Vendor review and Revisions the same; at Client approved nothing moves
        for (st in listOf(2, 4)) assertEquals("Lock|Fine move / Lock all", said(MarkSheet.acts(en, p, W2, st, null)), "at $st")
        assertEquals("Lock / Lock all", said(MarkSheet.acts(en, p, W2, 5, null)))
        // ... Estimation changes nothing: no act for anything
        for (id in ALL) assertEquals(0, MarkSheet.acts(en, p, id, 3, null).rows, id)
        // ... the measuring tools stay the phase's own outside Estimation
        // (F3a: shown on a Line, which is still copied, and on the Tape with its tool on; off, the Tape's has no Duplicate)
        assertEquals("Lock|Duplicate|Fine move / Lock all|Delete", said(MarkSheet.acts(en, p, "m1", 1, null)))
        assertEquals("Lock|Duplicate / Lock all|Delete", said(MarkSheet.acts(en, p, "m1", 5, null)), "nothing is held at Client approved")
        assertEquals("Lock|Duplicate|Fine move / Lock all|Delete", said(MarkSheet.acts(en, p, "t1", 1, null, tapes = true)))
        assertEquals("Lock|Duplicate / Lock all|Delete", said(MarkSheet.acts(en, p, "t1", 5, null, tapes = true)), "nothing is held at Client approved")
        assertEquals("Lock|Fine move / Lock all|Delete", said(MarkSheet.acts(en, p, "t1", 1, null, tapes = false)))
        assertEquals("Lock / Lock all|Delete", said(MarkSheet.acts(en, p, "t1", 5, null, tapes = false)))
    }

    @Test fun `the four-corner shape row is OFF until slice Q2 turns the switch - then it is line 2's first, on a mark that may have four corners`() {
        val p = wall()
        // OFF by default: at every stage, for every item, no shape cell
        for (st in STAGES) for (id in ALL) assertTrue(MarkSheet.acts(en, p, id, st, null).all.none { it.id == SurveyPrepEdit.SHAPE_FREE || it.id == SurveyPrepEdit.SHAPE_BOX }, "$id at $st")
        // the switch on: a window's line 2 begins with it; a point, a Note, a tape and a chain have none
        assertEquals("Lock|Duplicate|Fine move / Four corners|Lock all|Delete", said(MarkSheet.acts(en, p, W1, 0, null, shape = true)))
        assertEquals(SurveyPrepEdit.SHAPE_FREE, MarkSheet.acts(en, p, W1, 0, null, shape = true).line2.first().id)
        for (id in listOf(E1, N1, "t1", "m1", "k1")) assertEquals(said(MarkSheet.acts(en, p, id, 0, null)), said(MarkSheet.acts(en, p, id, 0, null, shape = true)), id)
        // a mark that carries four corners reads Rectangle
        val w = p.markById(W1)!!.second
        assertTrue(Quad.set(w, listOf(pt(1500.0, 1200.0), pt(2400.0, 900.0), pt(2400.0, 2100.0), pt(1500.0, 2100.0))))
        val shaped = MarkSheet.acts(en, p, W1, 0, null, shape = true)
        assertEquals("Lock|Duplicate|Fine move / Rectangle|Lock all|Delete", said(shaped)); assertEquals(SurveyPrepEdit.SHAPE_BOX, shaped.line2.first().id)
        // a mark past Existing with the switch on: the shape row and Lock all, and still no delete cell
        assertEquals("Lock|Fine move / Four corners|Lock all", said(MarkSheet.acts(en, p, D2, 1, null, shape = true)))
    }

    // ------------------------------------------------------------------ a Tape and a chain

    @Test fun `a Tape and a chain get the panel - the head and the acts, and no block`() {
        val p = wall()
        // every item opens the panel; the sheet as it stands still opens for neither a Tape nor a chain
        for (id in ALL) assertTrue(MarkSheet.panelOpens(p, id), id)
        assertFalse(MarkSheet.panelOpens(p, "nobody")); assertFalse(MarkSheet.panelOpens(p, SurveyRef.id("front")))
        assertFalse(MarkSheet.opens(p, "t1")); assertFalse(MarkSheet.opens(p, "k1")); assertNull(MarkSheet.open(p, "t1")); assertNull(MarkSheet.itemOf(p, "k1"))
        assertNull(MarkSheet.openPanel(p, "nobody", 0L))
        // the Tape
        val tp = assertNotNull(MarkSheet.openPanel(p, "t1", 1_000L))
        assertNull(tp.draft); assertEquals(1_000L, tp.openedAt); assertFalse(tp.stateFirst)
        val tv = assertNotNull(MarkSheet.panel(en, p, tp, 0, null))
        assertEquals(listOf("F-T1", "Tape", "Done"), listOf(tv.head.code, tv.head.name, tv.head.done)); assertNull(tv.head.trade); assertTrue(tv.head.doneEnabled)
        assertNull(tv.body, "no KIND, TRADE, STATE or NOTE"); assertEquals("Options for F-T1", tv.pane)
        // (F3a: no Duplicate while the Tape tool is off -- a copy of a Tape is a new Tape; the rest of its acts stay)
        assertEquals("Lock|Fine move / Lock all|Delete", said(tv.acts))
        assertFalse(Features.TAPES, "the Tape tool is off")
        assertEquals("Lock|Duplicate|Fine move / Lock all|Delete", said(MarkSheet.panel(en, p, tp, 0, null, tapes = true)!!.acts), "the switch comes through the menu's own rule")
        // the chain: no Duplicate while the chain tool is off, and no Fine move -- nothing moves a chain whole
        val kp = assertNotNull(MarkSheet.openPanel(p, "k1", 0L))
        val kv = assertNotNull(MarkSheet.panel(en, p, kp, 0, null))
        assertEquals(listOf("FK1", "Chain"), listOf(kv.head.code, kv.head.name)); assertNull(kv.head.trade); assertNull(kv.body)
        assertEquals("Lock / Lock all|Delete", said(kv.acts)); assertEquals(2, kv.acts.rows)
        assertFalse(Features.CHAINS, "the chain tool is off")
        assertEquals("Lock|Duplicate / Lock all|Delete", said(MarkSheet.acts(en, p, "k1", 0, null, chains = true)), "the switch comes through the menu's own rule")
        assertFalse(MarkSheet.fineOk(p, "k1", 0)); assertTrue(MarkSheet.fineOk(p, "t1", 0))
        // Done has nothing to write and closes; cancel has nothing to lose; neither takes an undo step
        var steps = 0
        assertEquals(Outcome.UNCHANGED, MarkSheet.panelDone(p, tp, 0, at) { steps++ }.outcome); assertEquals(0, steps)
        assertFalse(MarkSheet.panelCancel(p, tp))
        // its item gone: the panel closes
        assertTrue(p.surface("front").meas.removeIf { it.id == "t1" })
        assertNull(MarkSheet.panel(en, p, tp, 0, null)); assertEquals(Outcome.GONE, MarkSheet.panelDone(p, tp, 0, at) { steps++ }.outcome)
    }

    // ------------------------------------------------------------------ the head, and the sheet's own blocks under it

    @Test fun `Done is in the head - the panel's head is the sheet's own, and its blocks are the sheet's as they are`() {
        val p = wall()
        for (st in STAGES) for (id in listOf(D1, W1, E1, N1, D2, W2, "m1", "m2")) {
            val pn = assertNotNull(MarkSheet.openPanel(p, id, 0L), id)
            val d = assertNotNull(pn.draft, id)
            assertEquals(MarkSheet.open(p, id), d, "$id: the draft is the sheet's own state as it opens")
            val pv = assertNotNull(MarkSheet.panel(en, p, pn, st, null), "$id at $st")
            val v = assertNotNull(MarkSheet.view(en, p, d, st))
            val body = assertNotNull(pv.body)
            assertEquals(listOf(v.code, v.name, v.done), listOf(pv.head.code, pv.head.name, pv.head.done), "$id at $st")
            assertEquals("Done", pv.head.done); assertEquals(v.doneEnabled, pv.head.doneEnabled)
            assertEquals(v.trade.text, pv.head.trade!!.text); assertEquals(v.trade.colour, pv.head.trade!!.colour)
            assertEquals(v.kind?.chips?.map { it.text }, body.kind?.chips?.map { it.text }); assertEquals(v.state?.moves?.map { it.to }, body.state?.moves?.map { it.to })
            assertEquals(v.note.text, body.note.text); assertEquals(v.tradeBlock?.label, body.tradeBlock?.label)
            assertEquals("Options for ${v.code}", pv.pane); assertEquals(MarkSheet.optionsLabel(en, v.code), pv.pane)
            assertEquals(said(MarkSheet.acts(en, p, id, st, null)), said(pv.acts)); assertNull(pv.said)
        }
        assertEquals(listOf("FD1", "Door"), MarkSheet.panel(en, p, MarkSheet.openPanel(p, D1, 0L)!!, 0, null)!!.head.let { listOf(it.code, it.name) })
        // a tap or a keystroke in a block replaces the draft, through the sheet's own pure functions
        val pn = MarkSheet.openPanel(p, D1, 0L)!!
        val typed = pn.with { MarkSheet.typeNote(it, "hinge side") }
        assertEquals("hinge side", typed.draft!!.note); assertEquals("hinge side", MarkSheet.panel(en, p, typed, 0, null)!!.body!!.note.text)
        assertEquals(pn.copy(draft = MarkSheet.typeNote(pn.draft!!, "hinge side")), typed)
        // Done writes it, in ONE undo step, exactly as the sheet's Done does
        var steps = 0
        val done = MarkSheet.panelDone(p, typed, 0, at) { steps++ }
        assertEquals(Outcome.DONE, done.outcome); assertEquals(1, steps); assertEquals("hinge side", MarkLife.noteOf(p.markById(D1)!!.second.extra))
        // a new Note with no words: cancel removes it, as the sheet's cancel does
        val q = wall(); val n = q.put("front", MarkTypes.NOTE, 2, 600.0, 650.0, 600.0, 650.0)
        val fresh = MarkSheet.openPanel(q, n.id, 0L, fresh = true, hist = 3)!!
        assertTrue(fresh.draft!!.fresh); assertTrue(MarkSheet.panelCancel(q, fresh)); assertNull(q.markById(n.id))
    }

    @Test fun `a long press on a mark past Existing opens the panel with STATE in view - so does a Drop's own opening`() {
        val p = wall()
        assertTrue(MarkSheet.openPanel(p, D2, 0L, longPress = true)!!.stateFirst, "a wish: its Drop is STATE's")
        assertTrue(MarkSheet.openPanel(p, W2, 0L, longPress = true)!!.stateFirst)
        // a tap on its chip: as the sheet opens today; an Existing mark, a Note, a Line and a Tape: nothing to bring into view
        assertFalse(MarkSheet.openPanel(p, D2, 0L)!!.stateFirst)
        for (id in listOf(D1, E1, N1, "m1", "t1", "k1")) assertFalse(MarkSheet.openPanel(p, id, 0L, longPress = true)!!.stateFirst, id)
        // opened on a move's Why box (a Drop asked for): STATE is in view, and the sheet's own focus is kept
        val drop = MarkSheet.openPanel(p, D2, 0L, focusMove = MarkLife.DROP)!!
        assertTrue(drop.stateFirst); assertEquals(MarkLife.DROP, drop.draft!!.focusMove)
        assertTrue(MarkSheet.panel(en, p, drop, 1, null)!!.stateFirst); assertEquals(MarkLife.DROP, MarkSheet.panel(en, p, drop, 1, null)!!.body!!.focusWhy)
    }

    // ------------------------------------------------------------------ the first 300 ms

    @Test fun `the panel takes no tap for its first 300 ms after it opens`() {
        assertEquals(300L, MarkSheet.DEAF_MS)
        val p = wall()
        for (how in listOf(true, false)) {
            val pn = MarkSheet.openPanel(p, D1, 10_000L, longPress = how)!!
            for (t in listOf(10_000L, 10_001L, 10_150L, 10_299L)) assertFalse(MarkSheet.answers(pn, t), "long press $how, at $t")
            for (t in listOf(10_300L, 10_301L, 12_000L)) assertTrue(MarkSheet.answers(pn, t), "long press $how, at $t")
            // a clock that ran backwards never leaves the panel deaf
            assertTrue(MarkSheet.answers(pn, 9_000L))
        }
        // typing in it does not start the wait again: the panel is the same panel
        val pn = MarkSheet.openPanel(p, D1, 10_000L)!!
        assertEquals(10_000L, pn.with { MarkSheet.typeNote(it, "x") }.openedAt)
    }

    // ------------------------------------------------------------------ the acts moved to the one toolbar (1 Dec 2026)

    @Test fun `the sheet has no act of its own - Lock, Duplicate, Fine move and Lock all are the second row's, lit by this list, and run on the item picked`() {
        val p = wall()
        // the second row reads THIS list ([MarkSheet.acts]): a cell is lit exactly when the list has its act
        for (id in ALL) for (st in STAGES) {
            val a = MarkSheet.acts(en, p, id, st, null, shape = true)
            for (slot in ToolBar.second(en, p, id, st, null)) when (slot.id) {
                ToolBar.DETAILS -> { assertNull(slot.act); assertEquals(MarkSheet.opens(p, id), slot.on, "$id at $st") }
                // More is no act of the item's: the row's last cell opens the menu, live whatever is picked
                ToolBar.MORE -> { assertNull(slot.act); assertTrue(slot.on, "$id at $st") }
                // Colour is no act of the list's either (Amit, 13 Dec 2026: "Every mark of that type"): the colour is the
                // TYPE's, kept on this phone, so the cell is lit for a mark -- a wish and a vendor's mark too, in every
                // phase -- and grey for a Note (N1, in ALL: its pin is drawn in fixed colours, so its type's colour would
                // not show on it) and for what has no type: the Tape, the Line, the area and the chain
                ToolBar.COLOUR -> { assertNull(slot.act); assertEquals(id in listOf(D1, W1, E1, D2, W2), slot.on, "$id at $st") }
                ToolBar.SHAPE -> assertEquals(a.has(SurveyPrepEdit.SHAPE_FREE) || a.has(SurveyPrepEdit.SHAPE_BOX), slot.on, "$id at $st")
                else -> { assertEquals(a.has(slot.id), slot.on, "${slot.id} on $id at $st"); assertEquals(if (slot.on) slot.id else null, slot.act) }
            }
        }
        // the act, as the screen's own Lock does it: ONE step of its own, with no Done before it -- the sheet is not open
        val hist = ArrayList<SurveyPrep.Prep>()
        hist += p.copy(); assertEquals(true, SurveyPrepEdit.setLocked(p, D1, null))
        assertEquals(1, hist.size); assertTrue(SurveyPrep.isLocked(p.markById(D1)!!.second))
        assertFalse(SurveyPrep.isLocked(SurveyPrepEdit.undoTo(p, hist.last()).markById(D1)!!.second))
        // Details is the one way to the sheet from the bar, and Done there still writes what was typed in one step
        val q = wall()
        val pn = MarkSheet.openPanel(q, D1, 0L)!!.with { MarkSheet.typeNote(it, "hinge side") }
        var steps = 0
        val done = MarkSheet.panelDone(q, pn, 0, at) { steps++ }
        assertEquals(Outcome.DONE, done.outcome); assertNull(done.state, "the panel closes"); assertEquals(1, steps)
        assertEquals("hinge side", MarkLife.noteOf(q.markById(D1)!!.second.extra))
        // a Note whose words were emptied: Done says so and stays
        val n = MarkSheet.openPanel(q, N1, 0L)!!.with { MarkSheet.typeNote(it, "  ") }
        val stays = MarkSheet.panelDone(q, n, 0, at) { steps++ }
        assertEquals(Outcome.NEEDS_WORDS, stays.outcome); assertNotNull(stays.state, "the panel stays open"); assertEquals(1, steps)
        assertEquals(6, Outcome.entries.size)
    }

    @Test fun `the bar's Delete on a locked item is grey and answers the lock's words - nothing is deleted, and Duplicate is not refused by the lock`() {
        val p = wall()
        assertEquals(ToolBar.DeleteState.READY, ToolBar.delete(en, p, D1, 0).state)
        assertTrue(p.deleteMark(D1)); assertEquals("FD1 deleted", SurveyPrepEdit.deleted(en, "FD1"))
        assertEquals(ToolBar.DeleteState.NONE, ToolBar.delete(en, p, D1, 0).state, "its item gone, the cell is grey and silent")
        // locked: GUARDED, in the lock's own words, nothing changed
        val q = wall(); lock(q, W1)
        val no = ToolBar.delete(en, q, W1, 0)
        assertEquals(ToolBar.DeleteState.GUARDED, no.state); assertEquals("FW1 is locked — unlock first", no.reason)
        assertFalse(ToolBar.lit(ToolBar.DELETE, canUndo = true, canRedo = true, delete = no.state, canAdd = true)); assertNotNull(q.markById(W1))
        // the shape cell is lit on a locked mark too, and answers the same words
        assertTrue(ToolBar.second(en, q, W1, 0, null).single { it.id == ToolBar.SHAPE }.on)
        val sh = MarkSheet.shapeStep(en, q, W1, SurveyPrepEdit.SHAPE_FREE, 0, null, NudgePad.BODY) { error("a refused act takes no undo step") }
        assertEquals("FW1 is locked — unlock first", sh.said); assertNull(sh.freeId)
        // Duplicate is not refused by the lock: the copy is a new, unlocked thing
        assertTrue(ToolBar.second(en, q, W1, 0, null).single { it.id == SurveyPrepEdit.DUPLICATE }.on)
        assertNull(ToolBar.refusal(en, q, W1, SurveyPrepEdit.DUPLICATE, 0))
        // a locked Tape the same
        lock(q, "t1")
        assertEquals("F-T1 is locked — unlock first", ToolBar.delete(en, q, "t1", 0).reason)
    }

    @Test fun `a refused second-row act changes nothing and says why - Unlock in Scope, Lock all outside Survey - and an act the item has not is a grey cell that runs nothing`() {
        val p = wall()
        // a wish taken into Scope is locked by its state: Unlock answers the Scope's words
        val scope = p.put("front", "W", 3, 100.0, 300.0, 2300.0, 2600.0,
            mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.SCOPE, SurveyPrep.LOCKED to true))
        assertTrue(ToolBar.second(en, p, scope.id, 1, null).single { it.id == SurveyPrepEdit.LOCK }.on)
        val un = ToolBar.refusal(en, p, scope.id, SurveyPrepEdit.LOCK, 1)
        assertEquals(SurveyPrepEdit.unlockRefusal(en, p, scope.id), un); assertNotNull(un); assertTrue(un.contains("FW3"), un)
        // Lock all is a Survey tool: where the phase still draws it (a wish at the Wish list), it says so and locks nothing
        assertEquals(PhaseTools.refuseBulk(en, 1), ToolBar.refusal(en, p, D2, SurveyPrepEdit.LOCK_ALL, 1))
        assertNull(ToolBar.refusal(en, p, D2, SurveyPrepEdit.LOCK_ALL, 0), "at Survey it runs")
        // an act the item has not -- the stage moved under it: the cell is grey and carries nothing to run
        for ((id, act, st) in listOf(Triple(D1, SurveyPrepEdit.LOCK, 1), Triple(D2, SurveyPrepEdit.DUPLICATE, 1), Triple("k1", MarkSheet.FINE, 0))) {
            val slot = ToolBar.second(en, p, id, st, null).single { it.id == act }
            assertFalse(slot.on, "$act on $id at $st"); assertNull(slot.act)
        }
        // a mark past Existing: Delete is grey and says why, never READY
        assertEquals(ToolBar.DeleteState.GUARDED, ToolBar.delete(en, p, D2, 0).state)
        // an item that is gone: seven grey cells (Colour among them: no mark, no type) -- More alone is live -- and a
        // grey, silent Delete
        assertTrue(p.deleteMark(E1))
        assertEquals(listOf(ToolBar.MORE), ToolBar.second(en, p, E1, 0, null).filter { it.on }.map { it.id }); assertEquals(ToolBar.DeleteState.NONE, ToolBar.delete(en, p, E1, 0).state)
    }

    // ------------------------------------------------------------------ while a box has the keyboard (port 63 slice I2b)

    @Test fun `the panel stands whole while a box has the keyboard - it opens whole on a Note just placed and on a Drop's why, half way on anything else`() {
        // THE HALF REST IS HALF THE WINDOW, and the keyboard takes the window's lower part: of the Mi A3's 756 dp the keys
        // take about 280, so at the half rest only the 98 dp between the panel's top and the keys would show -- the grip, the
        // head (56 dp) and the top of the first block -- and never the box being typed in
        val keys = 280.0
        assertEquals(98.0, 756.0 - MarkSheet.halfRestDp(756.0) - keys); assertTrue(MarkSheet.GRIP_DP + MarkSheet.HEAD_DP < 98)
        assertTrue(MarkSheet.standsWhole(false, typing = true)); assertFalse(MarkSheet.standsWhole(false, typing = false))
        assertTrue(MarkSheet.standsWhole(true, typing = false)); assertTrue(MarkSheet.standsWhole(true, typing = true))
        val p = wall()
        fun view(pn: MarkSheet.Panel, stage: Int? = 0) = assertNotNull(MarkSheet.panel(en, p, pn, stage, null))
        // every item opened by its chip or a long press: no box has the keyboard -- half way in portrait, whole in landscape
        // -- BUT WHOLE WHERE IT OPENS WITH STATE IN VIEW (the review of I2, finding 6): a long press on a mark past Existing,
        // whose Drop and Restore are STATE's moves; at the half rest its second move can lie under the fold
        var stateFirst = 0
        for (id in ALL) for (long in listOf(false, true)) {
            val v = view(MarkSheet.openPanel(p, id, 0L, longPress = long)!!)
            assertFalse(MarkSheet.opensTyping(v), id); assertEquals(v.stateFirst, MarkSheet.opensWhole(false, v), id); assertTrue(MarkSheet.opensWhole(true, v), id)
            if (v.stateFirst) { stateFirst++; assertTrue(long, id) }
        }
        assertTrue(stateFirst > 0, "some item of the wall is past Existing")
        assertTrue(MarkSheet.opensWhole(false, view(MarkSheet.openPanel(p, D2, 0L, longPress = true)!!)), "a wish, long-pressed: whole")
        assertFalse(MarkSheet.opensWhole(false, view(MarkSheet.openPanel(p, D2, 0L)!!)), "the same wish by its chip: half way")
        assertFalse(MarkSheet.opensWhole(false, view(MarkSheet.openPanel(p, D1, 0L, longPress = true)!!)), "a surveyed mark, long-pressed: half way")
        // ONCE WHOLE IT STAYS WHOLE; it BECOMES whole when a box takes the keyboard and when the blocks are pulled up
        assertFalse(MarkSheet.wholeAfter(land = false, whole = false)); assertTrue(MarkSheet.wholeAfter(land = false, whole = true))
        assertTrue(MarkSheet.wholeAfter(land = false, whole = false, typing = true)); assertTrue(MarkSheet.wholeAfter(land = false, whole = false, pulled = true))
        assertTrue(MarkSheet.wholeAfter(land = true, whole = false))
        for (t in listOf(false, true)) for (u in listOf(false, true)) assertTrue(MarkSheet.wholeAfter(false, true, typing = t, pulled = u), "never back to half")
        // A NOTE JUST PLACED opens on its note field: whole, or its words would be typed behind the keys
        val note = p.put("front", MarkTypes.NOTE, 2, 700.0, 750.0, 1500.0, 1550.0)
        val fresh = view(MarkSheet.openPanel(p, note.id, 0L, fresh = true, hist = 1)!!)
        assertTrue(fresh.body!!.focusNote); assertTrue(MarkSheet.opensTyping(fresh)); assertTrue(MarkSheet.opensWhole(false, fresh))
        // A DROP opens on Dropped's Why box (a wish at the Wish list): whole
        val drop = view(MarkSheet.openPanel(p, D2, 0L, focusMove = MarkLife.DROP)!!, PhaseTools.WISH_LIST)
        assertEquals(MarkLife.DROP, drop.body!!.focusWhy); assertTrue(MarkSheet.opensTyping(drop)); assertTrue(MarkSheet.opensWhole(false, drop))
        // ... where the phase offers no such box (Survey's gate draws no move) nothing takes the keyboard -- and the panel
        // is whole all the same, since the review of I2: it was opened FOR its STATE, whose gate line is what it has to say
        val gate = view(MarkSheet.openPanel(p, D2, 0L, focusMove = MarkLife.DROP)!!, 0)
        assertNull(gate.body!!.focusWhy); assertFalse(MarkSheet.opensTyping(gate)); assertTrue(gate.stateFirst); assertTrue(MarkSheet.opensWhole(false, gate))
        // a Tape and a chain have no box at all
        for (id in listOf("t1", "k1")) assertFalse(MarkSheet.opensTyping(view(MarkSheet.openPanel(p, id, 0L)!!)), id)
    }
}

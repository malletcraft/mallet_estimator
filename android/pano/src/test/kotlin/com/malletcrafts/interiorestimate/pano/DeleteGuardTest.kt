package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.LiteralScan
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * DELETE CANNOT BE PRESSED BY ACCIDENT (port 63 slice F1, 16 Nov 2026). Amit, the same evening, with build 0.3.337 on
 * his phone: "also navigation button and D2 aer very close where d2 get accidentally fired. same for delete button for
 * any item."
 *
 * He asked for distance: no confirm, no second tap. So the one-tap delete of an item of survey prep stands clear of
 * the nearest thing that takes a press, last in what it is part of, and drawn apart; and a delete is ONE undo step that
 * says what went. DELETE HAS ONE PLACE -- since the one toolbar (Amit, 1 Dec 2026: "Delete in the bar") the
 * toolbar's cell after the divider; before it, from port 63 slice I2b, the last act of the panel that slides up -- and
 * the long-press menu, the floating trash (TrashSpotTest went with it), the panel's row of acts and every row of a
 * picked item are gone. The numbers and the ordering are DeleteGuard's, SurveyPrepEdit's and ToolBar's, pure, held
 * here; the toolbar is drawn by :app, which only CI compiles, so that it asks these rules -- and that every delete
 * comes through the one function -- is read from source.
 *
 * Test names are plain ASCII (see MeasureScreenTest).
 */
class DeleteGuardTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0

    private fun room(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.surface("front").marks.add(SurveyPrep.Mark("d1", "D", "FD1", 300.0, 1200.0, 0.0, 2100.0))
        p.addMeas("front", SurveyMeas.TAPE, listOf(doubleArrayOf(0.0, 1000.0), doubleArrayOf(1234.0, 1000.0)), "t1")
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(500.0, 1600.0), doubleArrayOf(1300.0, 2200.0)), "m1")
        p.addMeas("front", SurveyMeas.AREA, listOf(doubleArrayOf(1800.0, 300.0), doubleArrayOf(2400.0, 300.0), doubleArrayOf(2400.0, 800.0)), "m2")
        p.addChain("front", "x", listOf(doubleArrayOf(300.0, 2400.0), doubleArrayOf(1200.0, 2400.0)), listOf(null, null), "k1")
        return p
    }

    // ---- the numbers ------------------------------------------------------------------------------------------

    @Test fun `a delete control stands 16 dp clear, in a quiet red that is not its neighbours' gold`() {
        assertEquals(16, DeleteGuard.CLEAR_DP)
        fun rgb(c: Int) = Triple((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF)
        val (r, g, b) = rgb(DeleteGuard.INK)
        assertTrue(r > g + 40 && r > b + 40, "red: %06X".format(DeleteGuard.INK))
        assertNotEquals(DeleteGuard.NEIGHBOUR, DeleteGuard.INK)
        assertEquals(0xE0B040, DeleteGuard.NEIGHBOUR)
        // THE ONE TOOLBAR keeps the distance with its divider: the line and its clear space stand directly before
        // Delete, and take more than the 16 dp
        assertEquals(ToolBar.DELETE, ToolBar.DIVIDER_BEFORE)
        assertTrue(ToolBar.DIVIDER_DP > DeleteGuard.CLEAR_DP)
    }

    @Test fun `in every list of acts the delete row is the last, whatever it reads, and the rest keep their order`() {
        // the ordering rule itself
        assertEquals(listOf("b", "c", "d", "a"), DeleteGuard.last(listOf("a", "b", "c", "d")) { it == "a" })
        assertEquals(listOf("a", "b", "d", "c"), DeleteGuard.last(listOf("a", "b", "c", "d")) { it == "c" })
        assertEquals(listOf("a", "b", "c"), DeleteGuard.last(listOf("a", "b", "c")) { false })
        assertEquals(emptyList(), DeleteGuard.last(emptyList<String>()) { true })
        // every item's own rows, as the long-press menu listed them and the panel's acts are still taken from them
        // (MarkSheet.acts): Duplicate first, then the locks, Cancel, and Delete last
        val p = room()
        assertEquals("Duplicate|Lock|Lock all Door|Cancel|Delete", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "d1").joinToString("|") { it.second })
        assertEquals("Duplicate|Lock|Lock all tapes|Cancel|Delete", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "t1").joinToString("|") { it.second })
        assertEquals("Duplicate|Lock|Lock all Line marks|Cancel|Delete", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "m1").joinToString("|") { it.second })
        assertEquals("Duplicate|Lock|Lock all Line marks|Cancel|Delete", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "m2").joinToString("|") { it.second })
        assertEquals("Duplicate|Lock|Lock all chains|Cancel|Delete", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "k1").joinToString("|") { it.second })
        for (tx in listOf(Tx.EN, Tx.MR)) for (id in listOf("d1", "t1", "m1", "m2", "k1")) {
            val rows = SurveyPrepEdit.menuItemsOf(tx, p, id)
            assertEquals(listOf(SurveyPrepEdit.DUPLICATE, SurveyPrepEdit.LOCK, SurveyPrepEdit.LOCK_ALL, SurveyPrepEdit.CANCEL, SurveyPrepEdit.DELETE), rows.map { it.first }, id)
            assertEquals(SurveyPrepEdit.deleteWord(tx, p, id), rows.last().second, "$id: the row reads the control's own word")
        }
        // ... and as the phase cuts it, at every stage: where a delete row is left it is the last, and never the first of two
        for (st in listOf(0, 1, 2, 3, 4, 5, null)) for (picked in listOf(null, "exist", "wish")) for (id in listOf("d1", "t1", "m1", "m2", "k1")) {
            val rows = SurveyPrepEdit.menuItemsOf(Tx.EN, p, id, st, picked).map { it.first }
            if (SurveyPrepEdit.DELETE in rows) {
                assertEquals(SurveyPrepEdit.DELETE, rows.last(), "$id at $st"); assertEquals(1, rows.count { it == SurveyPrepEdit.DELETE })
                assertTrue(rows.size >= 2 && rows[rows.size - 2] == SurveyPrepEdit.CANCEL, "$id at $st: Cancel is the row before it")
            } else assertEquals(SurveyPrepEdit.CANCEL, rows.last(), "$id at $st")
        }
        // a mark past Existing: its Drop and its Restore are that same last row
        p.markById("d1")!!.second.extra = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)
        assertEquals("Lock|Lock all Door|Cancel|Drop", SurveyPrepEdit.menuItemsOf(Tx.EN, p, "d1", 1, null).joinToString("|") { it.second })
        // the reference rectangle is never deleted: its rows have no such row at all -- and it has no panel
        SurveyRef.setMode(p, "front", true, L, W, H)
        assertFalse(SurveyPrepEdit.DELETE in SurveyPrepEdit.menuItemsOf(Tx.EN, p, SurveyRef.id("front")).map { it.first })
        assertNull(MarkSheet.openPanel(p, SurveyRef.id("front"), 0L))
        // THE PANEL'S ACTS carry them through DeleteGuard.last: where there is a delete cell it is the LAST of line 2
        val q = room()
        for (st in listOf(0, 1, 2, 3, 4, 5, null)) for (picked in listOf(null, "exist", "wish")) for (id in listOf("d1", "t1", "m1", "m2", "k1")) {
            val a = MarkSheet.acts(Tx.EN, q, id, st, picked)
            assertEquals(a.all.count { it.delete }, if (a.delete != null) 1 else 0, "$id at $st: one delete cell at most, and it is line 2's last")
            assertTrue(a.line1.none { it.delete }, "$id at $st: no delete cell on line 1")
            assertEquals(SurveyPrepEdit.DELETE in SurveyPrepEdit.menuItemsOf(Tx.EN, q, id, st, picked).map { it.first }, a.delete != null, "$id at $st")
            assertTrue(a.all.none { it.id == SurveyPrepEdit.CANCEL }, "$id at $st: Cancel is no act")
        }
    }

    @Test fun `the bar's Delete is never under a finger pressing something else - after the divider, last but More, and it answers for every item`() {
        // THE LONG-PRESS MENU WENT FIRST (port 63 slice I2b), THEN THE PANEL'S ROW OF ACTS (the one toolbar, 1 Dec 2026).
        // Delete's one place is the bar under the photo: after everything pressed often, a divider's width away from it,
        // with only More behind it -- and More opens a menu, it changes nothing
        for (next in listOf(false, true)) {
            val items = ToolBar.items(next)
            assertEquals(listOf(ToolBar.TOOLS, ToolBar.DELETE), items.takeLast(2), "next=$next")
            assertEquals(1, items.count { it == ToolBar.DELETE })
            assertTrue(ToolBar.cellDp(ToolBar.PHONE_DP, next) >= ToolBar.CELL_MIN_DP, "next=$next: a finger's target on the phone")
        }
        // EVERY KIND OF ITEM IS DELETED FROM IT AT SURVEY, with no word to confirm: red, one tap
        val p = room()
        for (id in listOf("d1", "t1", "m1", "m2", "k1")) {
            val d = ToolBar.delete(Tx.EN, p, id, 0)
            assertEquals(ToolBar.DeleteState.READY, d.state, id); assertNull(d.reason, id)
            assertTrue(ToolBar.lit(ToolBar.DELETE, false, false, d.state, true), id)
        }
        // NOTHING PICKED: grey, and a tap says nothing
        assertEquals(ToolBar.DeleteState.NONE, ToolBar.delete(Tx.EN, p, null, 0).state)
        assertFalse(ToolBar.lit(ToolBar.DELETE, true, true, ToolBar.DeleteState.NONE, true))
        // A LOCKED ITEM: grey, and the tap says to unlock first -- the model's own sentence
        SurveyPrepEdit.setLocked(p, "t1", true)
        val locked = ToolBar.delete(Tx.EN, p, "t1", 0)
        assertEquals(ToolBar.DeleteState.GUARDED, locked.state); assertEquals(SurveyPrepEdit.refusal(Tx.EN, "F-T1"), locked.reason)
        assertFalse(ToolBar.lit(ToolBar.DELETE, true, true, locked.state, true))
        // A MARK PAST EXISTING IS NEVER DELETED FROM THE BAR: Drop and Restore are its STATE moves, under Details --
        // and the panel's own list has no delete cell for it either
        p.markById("d1")!!.second.extra = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)
        val past = ToolBar.delete(Tx.EN, p, "d1", 1)
        assertEquals(ToolBar.DeleteState.GUARDED, past.state); assertTrue(!past.reason.isNullOrBlank())
        assertNull(MarkSheet.acts(Tx.EN, p, "d1", 1, null).delete)
        // the menu's own placement rule went with the menu
        val dg = code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/DeleteGuard.kt")
        for (gone in listOf("fun menuTop(", "fun menuClear(", "MENU_ROW_DP", "MENU_FOOT_DP", "MENU_ABOVE_PRESS_DP", "MENU_EDGE_DP", "OUTLINE")) assertEquals(0, count(dg, gone), "DeleteGuard still has $gone")
    }

    @Test fun `a delete takes the item and its readings, says its code, and one undo brings both back`() {
        val p = room()
        p.actual["FD1.w"] = 905.0; p.actual["F-M1.len"] = 1000.0; p.actual["FK1.1"] = 900.0
        for ((id, code, key) in listOf(Triple("d1", "FD1", "FD1.w"), Triple("m1", "F-M1", "F-M1.len"), Triple("k1", "FK1", "FK1.1"), Triple("t1", "F-T1", null))) {
            // what the screen says: the item's code, in the one existing sentence -- with UNDO
            assertEquals("$code deleted", SurveyPrepEdit.deleted(Tx.EN, code))
            assertEquals(code, p.itemById(id)!!.code)
            val snap = p.copy()                                   // the screen's ONE snapshot
            assertTrue(p.deleteMark(id), id)
            assertNull(p.itemById(id)); if (key != null) assertNull(p.actual[key], key)
            val back = SurveyPrepEdit.undoTo(p, snap)
            assertEquals(code, back.itemById(id)!!.code, "one undo brings $code back")
            if (key != null) assertEquals(snap.actual[key], back.actual[key], "with its reading")
            assertEquals(snap.itemsOf("front").map { it.code }, back.itemsOf("front").map { it.code })
        }
        // a locked item is not deleted, and nothing changes: the screen then takes its undo step back off
        val q = room(); SurveyPrepEdit.setLocked(q, "t1", true)
        assertFalse(q.deleteMark("t1")); assertEquals("F-T1", q.itemById("t1")!!.code)
        assertFalse(q.deleteMark("nothing"))
        assertEquals("F-T1 is locked — unlock first", SurveyPrepEdit.refusal(Tx.EN, "F-T1"))
    }

    // ---- the screen, read as source (only CI compiles :app) ---------------------------------------------------

    private val app = "app/src/main/kotlin/com/malletcrafts/interiorestimate/"
    private val sps = app + "SurveyPrepScreen.kt"
    private fun code(rel: String): String { val f = I18n.android.resolve(rel); assertTrue(f.isFile, rel); return LiteralScan.scan(I18n.android, rel).masked }
    private fun count(hay: String, needle: String): Int = Regex.fromLiteral(needle).findAll(hay).count()
    private fun appSources(): List<String> = listOf("app/src/main/kotlin", "camera/src/main/kotlin").flatMap { root ->
        I18n.android.resolve(root).walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }
            .map { it.relativeTo(I18n.android).invariantSeparatorsPath }.sorted().toList()
    }
    /** The body of the ONE function declared as [head] in [src], brace to brace. */
    private fun body(src: String, head: String): String {
        assertEquals(1, count(src, head), "one declaration of `$head`")
        val open = src.indexOf('{', src.indexOf(head) + head.length)
        var depth = 0; var i = open
        while (i < src.length) { when (src[i]) { '{' -> depth++; '}' -> { depth--; if (depth == 0) return src.substring(open, i + 1) } }; i++ }
        throw AssertionError("`$head`: its body never closes")
    }

    // ---- the F1 review ----------------------------------------------------------------------------------------

    @Test fun `no row of the picked item deletes - its row is gone, the keypad deletes nothing, and the toolbar holds the one Delete`() {
        // PORT 63 SLICE I1b took the Delete and every value out of the held item's row; SLICE I2b TAKES THE ROW ITSELF
        // (DESIGN-imagemeter §14 I2): what stands under the photo in 2 · Mark is the tool row, or the keypad in its place,
        // and nothing of the picked item -- its code is a chip on the photo. Since the one toolbar (Amit, 1 Dec 2026:
        // "Delete in the bar") its Delete is the toolbar's cell after the divider, and its padlock, its copy and its
        // nudges the toolbar's second row.
        val c = code(sps)
        val panel = body(c, "val markPanel: @Composable () -> Unit =")
        assertEquals(0, count(panel, "deleteMark("), "a row under the photo deletes")
        assertEquals(0, count(panel, "SP_DELETE"), "a delete control's look under the photo")
        assertEquals(0, count(panel, "rowValue("), "a value printed under the photo")
        assertEquals(0, count(panel, "SpMeasureBar("), "the measure bar")
        for (gone in listOf("SpPadlock(", "SpButton(", "nudgeMark(", "openPanel(", "toggleLock(", "Pick.row(", "selNow()", "heldRowDp"))
            assertEquals(0, count(panel, gone), "under the photo: $gone")
        assertEquals(1, count(panel, "when (StepRoute.underMark(keypad = padOpen && pick.gold != null)) {"))
        assertEquals(1, count(panel, "StepRoute.Under.TOOLS -> Unit")); assertEquals(1, count(panel, "StepRoute.Under.KEYPAD ->"))
        assertEquals(0, count(c, "StepRoute.Under.NOTHING"), "the toolbar stands in every phase")
        // no delete control, no dead gap before one, no nudge row and nothing of the measure bar is left on the screen or in the rule
        for (gone in listOf("SpDeleteGap", "SP_DELETE", "SP_MARK_ROW_DP", "SP_LINE_ROW_DP", "SpMeasureBar", "MeasureBarLayout", "fun fire()", "fun nudgeMark(", "Pick.row(", "Pick.trash("))
            assertEquals(0, count(c, gone), "SurveyPrepScreen.kt still has $gone")
        val dg = code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/DeleteGuard.kt")
        for (gone in listOf("rowGapDp", "rowClearDp", "rowPadDp", "rowToBarDp", "clearOfD2Dp", "rowToPaletteDp", "clearOfPaletteDp"))
            assertEquals(0, count(dg, "fun $gone("), "DeleteGuard still has $gone")
        assertFalse(I18n.android.resolve("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/MeasureBarLayout.kt").exists(), "the measure bar's layout")
        val pick = code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/Pick.kt")
        for (gone in listOf("fun row(", "class Row(", "fun trash(")) assertEquals(0, count(pick, gone), "Pick still has $gone")
        // THE TOOLBAR holds the ONE Delete, after its divider; the + row is gone, and the keypad deletes and fires nothing
        val pal = code(app + "SurveyPrepTools.kt")
        assertEquals(0, count(pal, "SpPlusRow"), "the + row")
        val bar = body(pal, "internal fun SpToolBar(")
        assertEquals(1, count(bar, "val items = ToolBar.items(next.shown && !land)"))
        assertEquals(2, count(bar, "if (item == ToolBar.DIVIDER_BEFORE) Box("), "the divider, in the row and in the column")
        assertEquals(2, count(bar, "SpBarCell(item, s, tool, last, next, ToolBar.lit(item, canUndo, canRedo, delete, canAdd), delete,"))
        assertEquals(0, count(body(pal, "internal fun SpToolRow2("), "elete"), "the second row deletes nothing")
        assertEquals(0, count(code(app + "SurveyMeasure.kt"), "elete"), "the keypad deletes no item")
        assertEquals(0, count(code(app + "SurveyMeasure.kt"), "D2"), "the keypad fires nothing")
    }

    @Test fun `the model refuses a locked item and a mark past Existing and nothing else - and the screen answers both before its undo step`() {
        // every kind of item, free and locked; a mark in every stored state; a Note (it has no state)
        val p = room()
        fun mark(id: String, code: String, extra: Map<String, Any?>) = p.surface("front").marks.add(SurveyPrep.Mark(id, "W", code, 1500.0, 1900.0, 900.0, 1500.0, extra))
        mark("lk", "FW1", mapOf(SurveyPrep.LOCKED to true))
        val lives = MarkLife.STORED.filter { it != MarkLife.EXIST }
        assertTrue(MarkLife.WISH in lives && MarkLife.DROP in lives && MarkLife.SCOPE in lives)
        lives.forEachIndexed { i, life ->
            mark("life$i", "FW${i + 2}", mapOf(MarkLife.KEY_LIFE to life))
            mark("lifelk$i", "FW${i + 20}", mapOf(MarkLife.KEY_LIFE to life, SurveyPrep.LOCKED to true))
        }
        p.surface("front").marks.add(SurveyPrep.Mark("n1", MarkLife.NOTE_TYPE, "FNOTE1", 100.0, 150.0, 100.0, 150.0, mapOf(MarkLife.KEY_LIFE to MarkLife.WISH)))
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, 100.0), doubleArrayOf(200.0, 200.0)), "m9")
        p.addChain("front", "x", listOf(doubleArrayOf(300.0, 300.0), doubleArrayOf(900.0, 300.0)), listOf(null, null), "k9")
        assertEquals(true, SurveyPrepEdit.setLocked(p, "m9", true)); assertEquals(true, SurveyPrepEdit.setLocked(p, "k9", true))
        val ids = SurveyPrep.SURFACES.flatMap { s -> p.itemsOf(s).map { it.id } }
        assertEquals(5 + 1 + 2 * lives.size + 3, ids.size, "$ids")
        var refused = 0
        for (id in ids) {
            val item = p.itemById(id)!!
            val e = p.markById(id)?.second
            // WHAT THE SCREEN'S deleteMark ANSWERS BEFORE ITS SNAPSHOT: the lock ("FD1 is locked -- unlock first"), and
            // for a mark whatever is not a plain delete (Restore, or the panel on Dropped)
            val answered = item.locked || (e != null && MarkLife.deleteAct(e) != MarkLife.DeleteAct.PLAIN)
            // WHAT THE MODEL REFUSES
            val q = p.copy(); val took = q.deleteMark(id)
            assertEquals(!item.spared, took, "$id: the model refuses exactly a locked item and a mark past Existing")
            assertEquals(!took, answered, "$id: the screen answers every refusal of the model's before any undo step, and no delete it would make")
            assertEquals(took, q.itemById(id) == null, id)
            if (!took) refused++
        }
        assertEquals(1 + 2 * lives.size + 2, refused, "the locked mark, every mark past Existing free or locked, the locked Line and chain")
        // a Note is deleted whatever its `life` says: it has no state
        assertTrue(p.copy().deleteMark("n1")); assertEquals(MarkLife.DeleteAct.PLAIN, MarkLife.deleteAct(p.markById("n1")!!.second))
        // an id nothing has is the model's only other false, and the screen returns on it before anything (itemById)
        assertFalse(p.copy().deleteMark("nobody")); assertNull(p.itemById("nobody"))
        val del = body(code(sps), "fun deleteMark(mid: String)")
        assertTrue(del.indexOf("val it0 = prep.itemById(mid) ?: return") in 0 until del.indexOf("snapshot()"))
        // UNDER LAYERS ANY MARK IS DELETED UNTIL FREEZE (Amit, 18 Dec 2026: "Any mark until Freeze"; DESIGN-imagemeter §37):
        // handed a gate, the model refuses the lock and nothing else -- a mark an older build moved past Existing goes too --
        // and the screen asks no Restore or Drop there, so its one call is handed the stage (the pins below moved with it)
        for (view in Layers.VIEWS) {
            val gate = Layers.gate(view, false)
            for (id in ids) assertEquals(!p.itemById(id)!!.locked, p.copy().deleteMark(id, gate), "$id in $view: under Layers only the lock refuses")
        }
        assertEquals(1, count(del, "if (lifeMark != null && !Layers.isGate(quoteStage)) when (MarkLife.deleteAct(lifeMark)) {"))
    }

    @Test fun `the one delete comes through deleteMark - the toolbar's Delete, one undo step, and the snackbar says the code with UNDO`() {
        val c = code(sps); val p3 = code(app + "SurveyPrep360.kt")
        val del = body(c, "fun deleteMark(mid: String)")
        // ONE step on the plain path, taken with the one call that deletes -- and NEVER taken and then taken back (the F1
        // review, finding 4): snapshot() drops the oldest of 40 held steps, so a pop after it loses a step for nothing.
        // The model's own refusals are answered before the step (the test above holds that those are all it has).
        assertEquals(1, count(del, "\n        snapshot(); prep.deleteMark(mid, quoteStage)\n"))
        assertEquals(1, count(del, "prep.deleteMark(mid, quoteStage)"))
        assertEquals(0, count(del, "if (!prep.deleteMark(mid, quoteStage))"), "no branch for a refusal that cannot happen")
        // the one pop in the whole function is RESTORE's own, and nothing after the plain path's snapshot takes it back
        assertEquals(1, count(del, "steps.drop()")); assertEquals(2, count(del, "snapshot()")); assertEquals(0, count(del, "hist.removeAt("))
        assertEquals(0, count(del.substring(del.indexOf("snapshot(); prep.deleteMark(mid, quoteStage)")), "steps.drop()"))
        for (rel in appSources()) assertEquals(if (rel == sps) 1 else 0, count(code(rel), "prep.deleteMark("), "$rel deletes an item by itself")
        // it says WHAT went, by the existing sentence, in the snackbar that carries UNDO
        assertEquals(1, count(del, "snack(SurveyPrepEdit.deleted(tx, code))")); assertEquals(1, count(c, "SurveyPrepEdit.deleted("))
        assertTrue(del.indexOf("snapshot(); prep.deleteMark(mid, quoteStage)") < del.indexOf("snack(SurveyPrepEdit.deleted(tx, code))"))
        assertEquals(1, count(c, "fun snack(text: String, undo: Boolean = true) { snackText = text; snackUndo = undo; snackSeq++; snackHist = hist.size }"))
        assertEquals("FD1 deleted", SurveyPrepEdit.deleted(Tx.EN, "FD1"))
        // no confirm and no second tap: he asked for distance
        assertEquals(0, count(del, "armed")); assertEquals(0, count(del, "Dialog("))
        // the phase and the lock are asked before the step, as they were
        assertTrue(del.indexOf("if (!PhaseTools.delOk(prep, mid, quoteStage))") in 0 until del.indexOf("if (it0.locked) { refuse(code); return }"))
        assertTrue(del.indexOf("if (it0.locked) { refuse(code); return }") < del.indexOf("snapshot(); prep.deleteMark(mid, quoteStage)"))
        // ... and so is a mark past Existing: Restore and the Drop panel both return before the plain path
        assertTrue(del.indexOf("MarkLife.DeleteAct.DROP_SHEET -> { openPanel(mid, MarkLife.DROP); return }") in 0 until del.indexOf("snapshot(); prep.deleteMark(mid, quoteStage)"))
        assertTrue(del.indexOf("MarkLife.DeleteAct.RESTORE -> {") in 0 until del.indexOf("MarkLife.DeleteAct.DROP_SHEET"))
        // THE ONE WAY IN (the one toolbar; Amit, 1 Dec 2026: "Delete in the bar"): the toolbar's Delete cell, where
        // ToolBar.delete says what the cell is -- READY deletes in one tap, GUARDED says its reason and deletes nothing,
        // NONE is silent. No row, no disc on the photo or the 360, no menu, no act of the panel
        val bar = body(c, "val toolBar: @Composable () -> Unit =")
        assertEquals(1, count(bar, "val del = ToolBar.delete(tx, prep, pick.picked, quoteStage)"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.READY -> pick.picked?.let { id -> deleteMark(id) }"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.GUARDED -> del.reason?.let { t -> say(t) }"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.NONE -> Unit"))
        assertEquals(1, count(bar, "delete = del.state,"), "the cell is drawn from the same answer the tap is given")
        assertEquals(1, count(c, "ToolBar.delete("))
        assertEquals(3, count(c, "deleteMark("), "its declaration, the model's own call, and the ONE way in")
        for (gone in listOf("fun panelAct(", "MarkSheet.actStep(", "MarkSheet.ActStep", "onPanelAct")) assertEquals(0, count(c, gone), "SurveyPrepScreen.kt still has $gone")
        // (the second row's call is the phase's and the shape's: `shape = true` inside ToolBar.second, DESIGN-quad §12.5)
        assertEquals(1, count(c, "ToolBar.second(tx, prep, pick.picked, quoteStage, asPicked)"))
        for (gone in listOf("onDelete", "onDeleteS", "delete = { mid ->", "SurveyPrepEdit.DELETE -> deleteMark(mid)", "trashAt", "Pick.trash(", "ctxPick(", "SpCtx"))
            assertEquals(0, count(c, gone), "SurveyPrepScreen.kt still has $gone")
        for (gone in listOf("actS.delete(", "val delete:", "trashAt", "trashOf(", "fun trash(")) assertEquals(0, count(p3, gone), "SurveyPrep360.kt still has $gone")
        // THE PANEL'S OWN FILE deletes nothing and draws no delete control: Details is Kind / Trade / State / Note
        val sheet = code(app + "MarkSheet.kt")
        for (word in listOf("deleteMark", "onDelete", "common_delete", "DeleteGuard", "MsActs", "MS_DEL")) assertEquals(0, count(sheet, word), "MarkSheet.kt has $word")
        assertEquals(0, count(code(app + "SurveyMeasure.kt"), "elete"), "the keypad deletes no item")
    }

    @Test fun `the long-press menu and both floating discs are gone, and the toolbar draws its Delete after the divider in DeleteGuard's ink`() {
        val locks = code(app + "SurveyPrepLocks.kt"); val c = code(sps); val p3 = code(app + "SurveyPrep360.kt"); val sheet = code(app + "MarkSheet.kt")
        // GONE, from every source of the app: the menu, its placement, both discs and what placed them
        for (rel in appSources()) {
            val src = code(rel)
            for (gone in listOf("SpCtxMenu", "SpCtx(", "DeleteGuard.menuTop(", "DeleteGuard.MENU_", "SurveyPrepTouch.trashSpot(", "keepOfMark(", "keepOfLine(", "Pano360.trashOf(", "trashAt", "P3Draw.trash("))
                assertEquals(0, count(src, gone), "$rel still has $gone")
            assertEquals(0, count(src, "HANDLE_CLEAR_DP"), "$rel still names the 7.5 dp the disc used to keep off an end")
        }
        assertEquals(0, count(code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/SurveyGuide.kt"), "HANDLE_CLEAR_DP"))
        val touch = code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/SurveyPrepTouch.kt")
        for (gone in listOf("fun trashSpot(", "fun keepOfMark(", "fun keepOfLine(", "class TrashKeep(", "TRASH_DP")) assertEquals(0, count(touch, gone), "SurveyPrepTouch still has $gone")
        assertEquals(0, count(code("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/Pano360.kt"), "fun trashOf("))
        assertEquals(0, count(locks, "DeleteGuard"), "the locks' file draws no delete control any more")
        // THE TOOLBAR draws its cells in :pano's order -- Delete after the divider, last but More (ToolBar.items) -- and the
        // lit delete cell in the delete control's own ink, which is DeleteGuard's; grey when one tap does not delete
        val pal = code(app + "SurveyPrepTools.kt")
        assertEquals(1, count(pal, "private val SP_BAR_DEL = Color(SurveyPrepDraw.argb(DeleteGuard.INK))"))
        val cell = body(pal, "private fun SpBarCell(")
        assertEquals(1, count(cell, "item == ToolBar.DELETE -> SP_BAR_DEL"))
        assertEquals(1, count(cell, "ToolBar.DELETE -> delete != ToolBar.DeleteState.NONE"), "a guarded Delete is grey and still takes the tap, to say why")
        for (rel in appSources()) if (rel != app + "SurveyPrepTools.kt") assertEquals(0, count(code(rel), "DeleteGuard."), "$rel draws a delete control of its own")
        assertEquals(1, count(sheet, ".height(MarkSheet.DONE_DP.dp)"), "Done's height is the one the clearance is tested with")
        // the panel is still drawn WITH its shape answered (port 63 slice Q2: `shape = true`), and has no act to hand back
        assertEquals(1, count(c, "val drawn = MarkSheet.panel(tx, prep, pn, quoteStage, asPicked, shape = true)"))
        assertEquals(0, count(c, "onPanelAct"))
        // and nothing in the 360 deletes or draws a delete control
        assertEquals(0, count(p3, "elete("), "the 360 deletes nothing by itself")
    }
}

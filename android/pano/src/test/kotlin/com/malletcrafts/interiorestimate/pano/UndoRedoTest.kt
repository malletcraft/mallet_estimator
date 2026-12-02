package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * UNDO AND REDO (Amit, 1 Dec 2026: "easy undo / redo"): the redo stack is filled by Undo, emptied by a new edit and
 * capped like undo -- [UndoRedo], pure. The "state" here is a number; the screen's is a copy of the prep.
 */
class UndoRedoTest {

    private class Doc(var v: Int = 0) {
        val undo = ArrayList<Int>()
        val redo = ArrayList<Int>()
        val steps = UndoRedo(undo, redo)
        fun edit(to: Int) { steps.push(v); v = to }
        fun undo(): Boolean { v = steps.undo(v) ?: return false; return true }
        fun redo(): Boolean { v = steps.redo(v) ?: return false; return true }
    }

    @Test fun `both stacks start empty and neither button has anything to do`() {
        val d = Doc()
        assertFalse(d.steps.canUndo); assertFalse(d.steps.canRedo)
        assertFalse(d.undo()); assertFalse(d.redo())
        assertNull(d.steps.drop())
        assertEquals(0, d.v)
    }

    @Test fun `undo steps back and redo steps forward again, through every edit`() {
        val d = Doc()
        d.edit(1); d.edit(2); d.edit(3)
        assertTrue(d.steps.canUndo); assertFalse(d.steps.canRedo)
        assertTrue(d.undo()); assertEquals(2, d.v)
        assertTrue(d.undo()); assertEquals(1, d.v)
        assertTrue(d.steps.canRedo)
        assertTrue(d.redo()); assertEquals(2, d.v)
        assertTrue(d.redo()); assertEquals(3, d.v)
        assertFalse(d.steps.canRedo); assertFalse(d.redo())
        assertTrue(d.undo()); assertTrue(d.undo()); assertTrue(d.undo())
        assertEquals(0, d.v); assertFalse(d.steps.canUndo)
        assertEquals(3, d.redo.size)
    }

    @Test fun `a new edit empties the redo stack`() {
        val d = Doc()
        d.edit(1); d.edit(2)
        d.undo()
        assertTrue(d.steps.canRedo)
        d.edit(7)
        assertFalse(d.steps.canRedo); assertFalse(d.redo())
        assertEquals(7, d.v)
        assertTrue(d.undo()); assertEquals(1, d.v)
    }

    @Test fun `a push taken back was no edit, so the redo stack is as it was`() {
        val d = Doc()
        d.edit(1); d.edit(2)
        d.undo()                                   // v = 1, redo holds 2
        d.steps.push(d.v)                          // a drag begins ...
        assertFalse(d.steps.canRedo)
        assertEquals(1, d.steps.drop())            // ... and is refused: nothing changed
        assertTrue(d.steps.canRedo)
        assertTrue(d.redo()); assertEquals(2, d.v)
    }

    @Test fun `the redo comes back only when every push since is taken back`() {
        val d = Doc()
        d.edit(1); d.undo()                        // redo holds 1
        d.steps.push(0); d.steps.push(0)
        d.steps.drop()
        assertFalse(d.steps.canRedo, "one push still stands: it may be an edit")
        d.steps.drop()
        assertTrue(d.steps.canRedo)
        // and once an undo or a redo ran, an older parked redo is never brought back
        d.edit(5)                                  // a real edit: redo gone
        d.undo()                                   // redo holds 5
        d.redo()                                   // redo empty, v = 5
        d.steps.push(d.v); d.steps.drop()
        assertFalse(d.steps.canRedo)
    }

    @Test fun `a drop with no redo parked only takes the push back`() {
        val d = Doc()
        d.edit(1)
        d.steps.push(d.v)
        assertEquals(2, d.undo.size)
        assertEquals(1, d.steps.drop())
        assertEquals(listOf(0), d.undo)
        assertFalse(d.steps.canRedo)
    }

    @Test fun `both stacks are capped alike, the oldest step going first`() {
        assertEquals(40, UndoRedo.CAP)
        val d = Doc()
        for (i in 1..(UndoRedo.CAP + 5)) d.edit(i)
        assertEquals(UndoRedo.CAP, d.undo.size)
        assertEquals(5, d.undo.first())
        var n = 0
        while (d.undo()) n++
        assertEquals(UndoRedo.CAP, n)
        assertEquals(UndoRedo.CAP, d.redo.size)
        assertEquals(5, d.v)
        // a small cap, to see the redo side drop its oldest
        val u = ArrayList<Int>(); val r = ArrayList<Int>()
        val s = UndoRedo(u, r, cap = 2)
        s.push(0); s.push(1)
        assertEquals(1, s.undo(2)); assertEquals(0, s.undo(1))
        assertEquals(listOf(2, 1), r)
        assertEquals(1, s.redo(0)); assertEquals(2, s.redo(1))
        assertEquals(listOf(0, 1), u)
        s.push(2)
        assertEquals(listOf(1, 2), u)
    }

    @Test fun `clear empties both, and a parked redo with them`() {
        val d = Doc()
        d.edit(1); d.undo()
        d.steps.push(d.v)                          // parks the redo
        d.steps.clear()
        assertFalse(d.steps.canUndo); assertFalse(d.steps.canRedo)
        assertNull(d.steps.drop())
        assertFalse(d.steps.canRedo)
    }
}

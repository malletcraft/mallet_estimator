package com.malletcrafts.interiorestimate.pano

/**
 * UNDO AND REDO, ONE PAIR OF STACKS (Amit, 1 Dec 2026: "easy undo / redo").
 *
 * The Mark screen kept one stack: the state BEFORE each edit, at most [CAP] of them. Redo is its mirror -- filled by
 * an Undo, emptied by any new edit, capped the same. Every push goes through [push], so there is exactly one place
 * where a new edit empties the redo stack.
 *
 * The screen pushes BEFORE it knows whether the edit happens, and takes the push back when it did not (a refused drag,
 * a size typed back to what it was): that is [drop]. A push that is dropped again was no edit, so the redo it emptied
 * comes back -- else a tap that changes nothing would throw the redo away.
 *
 * Pure: the two lists are the caller's (the screen passes observable ones, so its buttons grey by themselves).
 */
class UndoRedo<T>(private val undo: MutableList<T>, private val redo: MutableList<T>, val cap: Int = CAP) {

    /** The redo stack as it was before the push that emptied it, kept until that push is known to be an edit. */
    private val parked = ArrayList<T>()

    /** Pushes since the redo stack was parked that are not dropped yet. */
    private var since = 0

    val canUndo: Boolean get() = undo.isNotEmpty()
    val canRedo: Boolean get() = redo.isNotEmpty()

    /** An edit is about to happen: [before] is the state it starts from. The redo stack empties. */
    fun push(before: T) {
        if (redo.isNotEmpty()) { parked.clear(); parked.addAll(redo); redo.clear(); since = 0 }
        if (parked.isNotEmpty()) since++
        undo.add(before)
        // the cap drops the OLDEST step; a parked redo can then no longer be given back in step with it
        if (undo.size > cap) { undo.removeAt(0); parked.clear(); since = 0 }
    }

    /** The last [push] taken back: it was no edit. Returns what was pushed, null when there is nothing. When every
     *  push since the redo stack emptied is taken back, the redo stack is as it was. */
    fun drop(): T? {
        if (undo.isEmpty()) return null
        val t = undo.removeAt(undo.size - 1)
        if (parked.isNotEmpty() && since > 0) {
            since--
            if (since == 0) { redo.addAll(parked); parked.clear() }
        }
        return t
    }

    /** One step back from [current]: returns the state to restore, null when there is none. [current] can be redone. */
    fun undo(current: T): T? {
        if (undo.isEmpty()) return null
        parked.clear(); since = 0
        val t = undo.removeAt(undo.size - 1)
        redo.add(current)
        if (redo.size > cap) redo.removeAt(0)
        return t
    }

    /** One step forward again from [current]: returns the state to restore, null when there is none. */
    fun redo(current: T): T? {
        if (redo.isEmpty()) return null
        parked.clear(); since = 0
        val t = redo.removeAt(redo.size - 1)
        undo.add(current)
        if (undo.size > cap) undo.removeAt(0)
        return t
    }

    /** Both stacks emptied (Start over). */
    fun clear() { undo.clear(); redo.clear(); parked.clear(); since = 0 }

    companion object {
        /** The most steps either stack keeps. */
        const val CAP = 40
    }
}

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE + AND ITS PANEL (Amit, 1 Dec 2026, with build 0.3.360 on his phone: "I am happy with our current mark type but it
 * should come up when i click + like imagemeter tool bar"; after 0.3.362: "No + amit can find so mark types come").
 *
 * THE + IS THE FIRST CELL OF THE ONE TOOLBAR ([ToolBar], since the build after 0.3.364): it opens a panel that
 * lists EVERY current mark type of the open surface and the Line; the cell beside it shows the type used last and arms
 * it again with one tap. The three pinned types and the More slot of the old row ([SurveyPrepPalette.row]) gave way
 * to it -- the types themselves, what a tap places and what a mark stores are as they were; only the way in changed.
 * A pattern, never anybody's art, icons or name.
 *
 * THE PANEL IS AN ICON STRIP STANDING ON THE BAR (Amit, 2 Dec 2026, with 0.3.367 on his phone: + did not show "a nice
 * toolbar of mark types"; his answer: "Icon strip above bar"; the pictures, 3 Dec 2026: "Yes, build this"). The tall
 * sheet with a title and a row per trade is gone: TWO ROWS of icon tiles ([strip]), no title, no trade names, nothing
 * drawn over the photo -- its figures stay in sight. The trades survive only as ORDER, a small gap between groups.
 * Both rows move together on one sideways swipe; a tap on a tile arms the type and closes the strip.
 *
 * Pure, so what the panel lists and in what order, where its two rows break, what is remembered and what the
 * last-type cell does are tested here; SpToolBar and SpPlusStrip only draw.
 */
object PlusBar {

    /** The least a side of the + may be, dp: a finger's target. */
    const val HANDLE_DP = 48

    /** The drawing tools the panel lists, FIRST and in the palette's order: what the palette offers
     *  ([SurveyPrepPalette.offered]) -- the Line alone while the Chain and the Tape are off. */
    fun tools(chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): List<String> =
        SurveyPrepPalette.offered(chains, tapes)

    /** The mark types the panel lists on surface [s], after the tools: every type of the surface, trade by trade,
     *  General first ([SurveyPrepPalette.moreRows]) -- the list the More sheet had, nothing added and nothing left out. */
    fun rows(tx: Tx, s: String): List<SurveyPrepPalette.MoreRow> = SurveyPrepPalette.moreRows(tx, s)

    /** Every key the panel arms on surface [s], in its order: the [tools], then each type's letter trade by trade. */
    fun keys(s: String, tools: List<String> = tools()): List<String> =
        tools + Trades.moreRows(s).flatMap { it.types }

    // ---- the strip ----

    /** One tile of the strip, dp: the type's icon in its own colour over its short name. Six stand whole across the
     *  360 dp phone and a seventh in part, which is what says the strip goes on. */
    const val TILE_W_DP = 52
    const val TILE_H_DP = 54

    /** What the strip keeps clear above its first row, and between its two rows, dp. */
    const val STRIP_TOP_DP = 6
    const val ROW_GAP_DP = 4

    /** The band under the rows the page dots stand in, dp. */
    const val DOTS_DP = 16

    /** The strip's whole height, dp: 134. The same on every surface and whether or not it has dots, so the strip
     *  never changes height under the finger. */
    const val STRIP_DP = STRIP_TOP_DP + 2 * TILE_H_DP + ROW_GAP_DP + DOTS_DP

    /** The gap between two groups of a row, dp; a hairline stands in its middle. */
    const val GROUP_GAP_DP = 7

    /** What a row keeps clear at each end, dp. */
    const val STRIP_SIDE_DP = 6

    /** ONE GROUP of the strip: a [trade]'s tiles in its own order. The FIRST group leads with the drawing [tools]
     *  (the Line), which belong to no trade and so stand with General. */
    class Group(val trade: String, val tools: List<String>, val tiles: List<SurveyPrep.MarkType>) {
        val size: Int get() = tools.size + tiles.size
    }

    /** The strip's groups on surface [s], in the panel's order ([rows]): one per trade that has a type there. */
    fun groups(tx: Tx, s: String, tools: List<String> = tools()): List<Group> =
        rows(tx, s).mapIndexed { i, r -> Group(r.trade, if (i == 0) tools else emptyList(), r.tiles) }

    /**
     * WHERE THE TWO ROWS BREAK: how many of the groups, whose tile counts are [sizes], stand in the FIRST row. Always
     * on a trade boundary, never inside a trade: the LAST boundary at which the first row holds no more than half the
     * tiles, so the second row is the longer one when they cannot be equal and the first never runs on alone. At
     * least one group stands in the first row; a single group has no second row.
     */
    fun split(sizes: List<Int>): Int {
        if (sizes.size < 2) return sizes.size
        val half = sizes.sum() / 2
        var run = 0
        var n = 0
        for (z in sizes) {
            if (run + z > half) break
            run += z
            n++
        }
        return n.coerceIn(1, sizes.size - 1)
    }

    /** The strip's two rows on surface [s]: the [groups], broken at [split]. The second is empty only when the
     *  surface has a single group. */
    fun strip(tx: Tx, s: String, tools: List<String> = tools()): List<List<Group>> {
        val g = groups(tx, s, tools)
        val n = split(g.map { it.size })
        return listOf(g.take(n), g.drop(n))
    }

    /** How wide a row of groups with those tile counts is, dp: the tiles and a [GROUP_GAP_DP] between groups. */
    fun rowDp(sizes: List<Int>): Int =
        if (sizes.isEmpty()) 0 else sizes.sum() * TILE_W_DP + (sizes.size - 1) * GROUP_GAP_DP

    /** How wide the strip's content is, dp: its longer row and [STRIP_SIDE_DP] at each end. Both rows scroll as one,
     *  so the longer decides how far. */
    fun contentDp(rows: List<List<Int>>): Int = (rows.maxOfOrNull { rowDp(it) } ?: 0) + 2 * STRIP_SIDE_DP

    /** How many dots the strip shows for content [contentDp] wide in a strip [viewDp] wide: the widths of the view
     *  the content takes, rounded up. ONE means everything is in sight -- no dots and no fade are drawn. */
    fun pages(contentDp: Int, viewDp: Int): Int =
        if (viewDp <= 0 || contentDp <= viewDp) 1 else (contentDp + viewDp - 1) / viewDp

    /** Which dot is lit with the strip scrolled [scrollDp] of the [maxDp] it can go: the first at rest, the last at
     *  the end, the nearest between. */
    fun page(scrollDp: Int, maxDp: Int, pages: Int): Int =
        if (pages <= 1 || maxDp <= 0) 0 else ((scrollDp.coerceIn(0, maxDp) * (pages - 1) * 2 + maxDp) / (2 * maxDp))

    /** What the right half shows before anything was picked on that kind of surface: the first of the three types the
     *  old row pinned there ([SurveyPrepPalette.MAIN]) -- Window on a wall, Column on the floor, Beam on the ceiling. */
    fun default(s: String): String = SurveyPrepPalette.MAIN.getValue(SurveyPrep.kind(s)).first()

    /** The memory's key for surface [s]: its KIND -- the four walls share one last-used type, the floor and the
     *  ceiling have their own, because a type of one kind need not exist on another. */
    fun memKey(s: String): String = SurveyPrep.kind(s)

    /**
     * THE TYPE USED LAST on surface [s]'s kind, which the right half shows: what [mem] remembers, while the panel still
     * lists it there ([keys]); else the [default]. Kept per app run, never in the prep file.
     */
    fun last(mem: Map<String, String>, s: String, tools: List<String> = tools()): String {
        val m = mem[memKey(s)]
        return if (m != null && m in keys(s, tools)) m else default(s)
    }

    /** A tool picked on surface [s]: [mem] remembers [t] for that kind of surface. Tool off ([SurveyPrepPalette.SEL])
     *  and a key the panel does not list there are not remembered. */
    fun remember(mem: MutableMap<String, String>, s: String, t: String, tools: List<String> = tools()) {
        if (t != SurveyPrepPalette.SEL && t in keys(s, tools)) mem[memKey(s)] = t
    }

    /** Whether the right half is lit: its type is the tool that is on. */
    fun on(current: String, last: String): Boolean = current != SurveyPrepPalette.SEL && current == last

    /** One tap on the right half with [current] on: [last] armed again -- or, tapped while it is the one on, off, as a
     *  tap on any slot that is on always was ([SurveyPrepPalette.next]). */
    fun again(current: String, last: String): String = SurveyPrepPalette.next(current, last)

    /** What the right half names: a drawing tool's name or the type's short name. */
    fun label(tx: Tx, s: String, key: String): String =
        if (key in SurveyPrepPalette.TOOLS) SurveyPrepPalette.toolName(tx, key) else SurveyPrepPalette.short(tx, SurveyPrep.typeOf(s, key).name)

    /** What the right half says to a screen reader: "Add Window". */
    fun aria(tx: Tx, s: String, key: String): String = tx.sp_plus_add_x(
        T = if (key in SurveyPrepPalette.TOOLS) SurveyPrepPalette.toolName(tx, key) else Masters.type(tx, SurveyPrep.typeOf(s, key).name))

    /** The right half's colour, 0xRRGGBB: the tool's or the type's own. */
    fun colour(s: String, key: String): Int = SurveyPrepPalette.chipColour(s, key)
}

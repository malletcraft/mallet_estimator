package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE + AND ITS PANEL (Amit, 1 Dec 2026, with build 0.3.360 on his phone: "I am happy with our current mark type but it
 * should come up when i click + like imagemeter tool bar"; after 0.3.362: "No + amit can find so mark types come").
 *
 * 2 · Mark has ONE row under the photo: Undo, the +, and ✓ Save. THE + IS A SPLIT CONTROL: its left part opens a panel
 * that rises from the bottom and lists EVERY current mark type of the open surface and the Line; its right part shows
 * the type used last and arms it again with one tap. The three pinned types and the More slot of the old row
 * ([SurveyPrepPalette.row]) give way to it -- the types themselves, what a tap places and what a mark stores are as
 * they were; only the way in changes. A pattern, never anybody's art, icons or name.
 *
 * Pure, so what the panel lists and in what order, what is remembered, what the right half does and how tall the row
 * is are tested here; SpPlusRow and SpMoreSheet only draw.
 */
object PlusBar {

    /** The least a side of the + may be, dp: a finger's target. */
    const val HANDLE_DP = 48

    /** The row's own height under [SurveyPrepPalette.TOP_DP], dp: 50 in portrait, 48 in landscape -- never under
     *  [HANDLE_DP], which is why landscape is two over the old row's 46. */
    fun rowDp(land: Boolean): Int = if (land) HANDLE_DP else 50

    /** Whether the row under the photo carries Undo and ✓ Save -- the top bar then drops its own, so each stands in
     *  exactly one place: only where the + row itself is drawn ([StepRoute.Under.TOOLS]). With the keypad up, in
     *  1 · Lines and where the phase has no tool row they stay in the top bar. */
    fun carries(under: StepRoute.Under): Boolean = under == StepRoute.Under.TOOLS

    /** The drawing tools the panel lists, FIRST and in the palette's order: what the palette offers
     *  ([SurveyPrepPalette.offered]) -- the Line alone while the Chain and the Tape are off. */
    fun tools(chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): List<String> =
        SurveyPrepPalette.offered(chains, tapes)

    /** The mark types the panel lists on surface [s], after the tools: every type of the surface, one row per trade,
     *  General first ([SurveyPrepPalette.moreRows]) -- the list the More sheet had, nothing added and nothing left out. */
    fun rows(tx: Tx, s: String): List<SurveyPrepPalette.MoreRow> = SurveyPrepPalette.moreRows(tx, s)

    /** Every key the panel arms on surface [s], in its order: the [tools], then each type's letter trade by trade. */
    fun keys(s: String, tools: List<String> = tools()): List<String> =
        tools + Trades.moreRows(s).flatMap { it.types }

    /** The panel's title: "Add to Front wall". */
    fun title(tx: Tx, s: String): String = tx.sp_plus_add_to_x(T = Masters.surface(tx, SurveyPrep.NAME.getValue(s)))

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

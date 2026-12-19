package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE + AND ITS PANEL (Amit, 1 Dec 2026, with build 0.3.360 on his phone: "I am happy with our current mark type but it
 * should come up when i click + like imagemeter tool bar"; after 0.3.362: "No + amit can find so mark types come").
 *
 * THE + IS THE FIRST CELL OF THE ONE TOOLBAR ([ToolBar], since the build after 0.3.364): it opens a panel that
 * lists EVERY mark type of the open surface and the Line; the cell beside it shows the type used last and arms it
 * again with one tap. A pattern, never anybody's art, icons or name.
 *
 * THE PANEL IS AN ICON STRIP STANDING ON THE BAR (Amit, 2 Dec 2026: "Icon strip above bar"; the pictures, 3 Dec
 * 2026: "Yes, build this"): TWO ROWS of icon tiles, nothing drawn over the photo -- its figures stay in sight; a tap
 * on a tile arms the type and closes the strip.
 *
 * MARK TYPES GO BY TRADE, NOT BY LAYER (Amit, 18 Dec 2026, with 0.3.396 on his phone: "so mark type should be
 * classified by trade and not by layer"; "Trade tabs on + strip"; the pictures `docs/s2-proposals/2026-12-18-trades/`,
 * "Yes, build this"; DESIGN-imagemeter §37). ONE LIST in every layer: today's types and the 24 wish types merged --
 * a wish type that IS one of today's types is that tile ([MERGED]), the other seventeen are tiles of their own, each
 * in the trade of the type it is placed as ([blocks]) -- and the layer, not the tile, decides whether a mark is the
 * survey's, a client's wish or the vendor's suggestion. A ROW OF TRADE TABS stands over the two rows of tiles: a tab
 * jumps to its trade, a swipe moves the lit tab, and the strip opens on the trade of the type used last. The 24 wish
 * types as a list of their own with a switch (16 Dec, §35) are gone.
 *
 * Pure, so what the panel lists and in what order, where each trade's block stands, which tab is lit, what is
 * remembered and what the last-type cell does are tested here; SpToolBar and SpPlusStrip only draw.
 */
object PlusBar {

    /** The least a side of the + may be, dp: a finger's target. */
    const val HANDLE_DP = 48

    /** The drawing tools the panel lists, FIRST and in the palette's order: what the palette offers
     *  ([SurveyPrepPalette.offered]) -- the Line alone while the Chain and the Tape are off. */
    fun tools(chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): List<String> =
        SurveyPrepPalette.offered(chains, tapes)

    /**
     * THE WISH TYPES THAT ARE TODAY'S TYPES: one tile each, today's (Amit's "one list ... without duplicates"). A
     * Window tile placed as a client's wish or a vendor's suggestion is a "New window" ([wishFor]); in the survey it is
     * a Window, as it always was. The other seventeen of [WishTypes.NAMES] are tiles of their own.
     */
    val MERGED: Map<String, String> = mapOf(
        "W" to "New window", // text:value identity
        "D" to "Door", // text:value identity
        "L" to "Loft", // text:value identity
        "AC" to "Air conditioner", // text:value identity
        "GRL" to "Window grill", // text:value identity
        "CDP" to "Ceiling drop", // text:value identity
        Trades.OTHER to "Other wish", // text:value identity
    )

    /**
     * WHERE THE SEVENTEEN STAND, trade by trade, in the order of the approved pictures (t1): a letter is one of today's
     * types, a name one of [WishTypes.NAMES]. A trade not named here lists today's types as [Trades.moreRows] does.
     */
    private val NAMED: Map<String, List<String>> = mapOf(
        Trades.GENERAL to listOf(Trades.NOTE, Trades.OTHER, "Photo frame"), // text:value identity
        Trades.DOORS_WINDOWS to listOf("W", "UPVC window", "D"), // text:value identity
        Trades.GRILLS to listOf("GRL", "Balcony cover", "Staircase railing"), // text:value identity
        Trades.CARPENTRY to listOf("Wardrobe", "Bed", "Study table", "Dressing table", "TV unit", "Kitchen cabinets", // text:value identity
            "Kitchen trolleys", "Mirror", "Indian swing", "Shoe rack", "Vanity", "Kitchen platform", "L", "CRP"), // text:value identity
        Trades.CURTAINS to listOf("Curtains", "CTR"), // text:value identity
    )

    /**
     * THE PANEL'S BLOCKS on surface [s]: one per trade that has a type there, General first ([Trades.moreRows]), each
     * with its keys in order -- today's letters, and the wish types placed as one of that trade's types on [s] (a
     * Ceiling drop's block stands on a ceiling only, a Wardrobe's on a wall and the floor).
     */
    fun blocks(s: String): List<Pair<String, List<String>>> = Trades.moreRows(s).map { r ->
        r.trade to (NAMED[r.trade]?.filter { k -> (WishTypes.typeOf(k)?.t ?: k) in r.types } ?: r.types)
    }

    /** Every key the panel arms on surface [s], in its order: the [tools], then each block's keys. */
    fun keys(s: String, tools: List<String> = tools()): List<String> = tools + blocks(s).flatMap { it.second }

    /** One tile: its [key] (a letter, or a wish type's name), the [type] it places on the surface, and the [wish]
     *  type it names (null for one of today's types). */
    class Tile(val key: String, val type: SurveyPrep.MarkType, val wish: String?)

    /** ONE TRADE'S BLOCK of the strip: its tab's [label] and [dot], and its tiles. The FIRST block leads with the
     *  drawing [tools] (the Line), which belong to no trade and so stand with General. */
    class Group(val trade: String, val label: String, val dot: Int, val tools: List<String>, val tiles: List<Tile>) {
        val size: Int get() = tools.size + tiles.size
        val keys: List<String> get() = tools + tiles.map { it.key }
    }

    /** The tile of [key] on surface [s]. */
    fun tile(s: String, key: String): Tile {
        val wish = WishTypes.typeOf(key)?.name
        return Tile(key, SurveyPrep.typeOf(s, if (wish != null) WishTypes.typeOn(wish, s) else key), wish)
    }

    /** The strip's blocks on surface [s], in the panel's order ([blocks]). */
    fun groups(tx: Tx, s: String, tools: List<String> = tools()): List<Group> = blocks(s).mapIndexed { i, (trade, keys) ->
        Group(trade, Trades.short(tx, trade), Trades.byId(trade)?.dot ?: 0xadb5bd, if (i == 0) tools else emptyList(), keys.map { tile(s, it) })
    }

    // ---- the strip ----

    /** One tile's place, dp: the type's icon in its colour over its short name, drawn 1.5 dp in at each side and 1 dp
     *  at top and foot. Six stand whole across the 360 dp phone and a seventh in part, which says the strip goes on. */
    const val TILE_W_DP = 52
    const val TILE_H_DP = 48

    /** Over the tabs; the tabs' row; between the tabs and the tiles; under the tiles, dp. */
    const val STRIP_TOP_DP = 5
    const val TAB_DP = 26
    const val TAB_GAP_DP = 5
    const val STRIP_FOOT_DP = 2

    /** The strip's whole height, dp: 134, as before the tabs -- the same on every surface, so the strip never changes
     *  height under the finger. */
    const val STRIP_DP = STRIP_TOP_DP + TAB_DP + TAB_GAP_DP + 2 * TILE_H_DP + STRIP_FOOT_DP

    /** The gap between two blocks, dp; a divider stands in its middle. */
    const val GROUP_GAP_DP = 10

    /** What the tiles keep clear at each end, dp. */
    const val STRIP_SIDE_DP = 6

    /** How much of the block before a tab's own shows when its tab is tapped, dp: enough to say there is more. */
    const val PEEK_DP = 24

    /** A block of [n] tiles is this many columns: its two rows filled row by row, the first the longer. */
    fun cols(n: Int): Int = (n + 1) / 2

    /** Where each block of tile counts [sizes] starts, dp from the strip's left edge. */
    fun starts(sizes: List<Int>): List<Int> {
        var x = STRIP_SIDE_DP
        return sizes.map { n -> x.also { x += cols(n) * TILE_W_DP + GROUP_GAP_DP } }
    }

    /** How wide the tiles of blocks with counts [sizes] are, dp, with [STRIP_SIDE_DP] at each end. */
    fun contentDp(sizes: List<Int>): Int =
        if (sizes.isEmpty()) 2 * STRIP_SIDE_DP else starts(sizes).last() + cols(sizes.last()) * TILE_W_DP + STRIP_SIDE_DP

    /** Where block [i] is brought to, dp of scroll: its start less [PEEK_DP], within what the strip can scroll, [maxDp]. */
    fun scrollTo(starts: List<Int>, i: Int, maxDp: Int): Int = (starts[i] - PEEK_DP).coerceIn(0, maxOf(0, maxDp))

    /**
     * THE LIT TAB with the tiles scrolled [scrollDp] of [maxDp]: the [tapped] one while the tiles rest where its tap
     * brought them (a block near the end cannot come to the left edge); else the last block brought as far as it can
     * go; the first at rest.
     */
    fun tabAt(starts: List<Int>, scrollDp: Int, maxDp: Int, tapped: Int? = null): Int {
        if (tapped != null && tapped in starts.indices && kotlin.math.abs(scrollTo(starts, tapped, maxDp) - scrollDp) <= 1) return tapped
        return starts.indices.lastOrNull { scrollTo(starts, it, maxDp) <= scrollDp + 1 } ?: 0
    }

    /** The block whose tiles hold [key], or the first. */
    fun groupOf(groups: List<Group>, key: String): Int = groups.indexOfFirst { key in it.keys }.coerceAtLeast(0)

    /** The key the panel and the last-type cell light with [tool] on and the wish type [armed]: the wish type's tile
     *  while one is armed, else the tool's. */
    fun keyOf(tool: String, armed: String?): String = armed ?: tool

    /**
     * A tap on the tile [key] on surface [s] with [tool] on and the wish type [armed]: the tool to set and the wish type
     * to arm -- a wish type's tile arms the type it is placed as on [s] ([WishTypes.typeOn]) and its name; the tile lit
     * tapped again, Select and none ([SurveyPrepPalette.next]'s rule).
     */
    fun pick(s: String, key: String, tool: String, armed: String?): Pair<String, String?> = when {
        tool != SurveyPrepPalette.SEL && key == keyOf(tool, armed) -> SurveyPrepPalette.SEL to null
        WishTypes.typeOf(key) != null -> WishTypes.typeOn(key, s) to key
        else -> key to null
    }

    /**
     * THE WISH TYPE A MARK OF TYPE [t] PLACED ON [s] IS NAMED: the one [armed] from its own tile; else, for a mark of
     * a layer with its own size ([sized]: a client's wish or a vendor's suggestion, [Layers.sized]), the wish type
     * today's type is ([MERGED]: a Window is a "New window"); none in the survey. Only one placed as [t] on [s].
     */
    fun wishFor(armed: String?, t: String, s: String, sized: Boolean): String? =
        (armed ?: MERGED[t]?.takeIf { sized })?.takeIf { WishTypes.typeOn(it, s) == t }

    /** What the right half shows before anything was picked on that kind of surface: the first of the three types the
     *  old row pinned there ([SurveyPrepPalette.MAIN]) -- Window on a wall, Column on the floor, Beam on the ceiling. */
    fun default(s: String): String = SurveyPrepPalette.MAIN.getValue(SurveyPrep.kind(s)).first()

    /** The memory's key for surface [s]: its KIND -- the four walls share one last-used type, the floor and the
     *  ceiling have their own, because a type of one kind need not exist on another. */
    fun memKey(s: String): String = SurveyPrep.kind(s)

    /**
     * THE TILE USED LAST on surface [s]'s kind, which the right half shows: what [mem] remembers, while the panel still
     * lists it there ([keys]); else the [default]. Kept per app run, never in the prep file.
     */
    fun last(mem: Map<String, String>, s: String, tools: List<String> = tools()): String {
        val m = mem[memKey(s)]
        return if (m != null && m in keys(s, tools)) m else default(s)
    }

    /** A tile picked on surface [s]: [mem] remembers [t] for that kind of surface. Tool off ([SurveyPrepPalette.SEL])
     *  and a key the panel does not list there are not remembered. */
    fun remember(mem: MutableMap<String, String>, s: String, t: String, tools: List<String> = tools()) {
        if (t != SurveyPrepPalette.SEL && t in keys(s, tools)) mem[memKey(s)] = t
    }

    /** Whether the right half is lit: its tile is the one on ([keyOf]). */
    fun on(current: String, last: String): Boolean = current != SurveyPrepPalette.SEL && current == last

    /** One tap on the right half with [current] on: [last] armed again -- or, tapped while it is the one on, off, as a
     *  tap on any slot that is on always was ([SurveyPrepPalette.next]). */
    fun again(current: String, last: String): String = SurveyPrepPalette.next(current, last)

    /** What the right half names: a drawing tool's name, a wish type's short name, or the type's short name. */
    fun label(tx: Tx, s: String, key: String): String = when {
        key in SurveyPrepPalette.TOOLS -> SurveyPrepPalette.toolName(tx, key)
        WishTypes.typeOf(key) != null -> WishTypes.short(tx, key)
        else -> SurveyPrepPalette.short(tx, SurveyPrep.typeOf(s, key).name)
    }

    /** What the right half says to a screen reader: "Add Window". */
    fun aria(tx: Tx, s: String, key: String): String = tx.sp_plus_add_x(T = when {
        key in SurveyPrepPalette.TOOLS -> SurveyPrepPalette.toolName(tx, key)
        WishTypes.typeOf(key) != null -> WishTypes.label(tx, key)
        else -> Masters.type(tx, SurveyPrep.typeOf(s, key).name)
    })

    /** The right half's colour, 0xRRGGBB: the tool's, or the type's own -- a wish type's, the type it is placed as. */
    fun colour(s: String, key: String): Int =
        SurveyPrepPalette.chipColour(s, if (WishTypes.typeOf(key) != null) WishTypes.typeOn(key, s) else key)
}

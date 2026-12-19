package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE + AND ITS PANEL (Amit, 1 Dec 2026: the mark types "should come up when i click +"): what the panel lists and in
 * what order, which type the right half shows and what one tap on it does, and how the strip is laid out -- [PlusBar],
 * pure. That the phone draws it from these rules is pinned against the source in FeaturesTest and MeasureScreenTest.
 *
 * MARK TYPES GO BY TRADE, NOT BY LAYER (Amit, 18 Dec 2026: "so mark type should be classified by trade and not by
 * layer"; "Trade tabs on + strip"; DESIGN-imagemeter §37): ONE list in every layer, today's types and the 24 wish types
 * merged with no type twice, in blocks by trade under a row of tabs. The tests of the strip's two rows broken on a
 * trade boundary, of its dots and of its 54 dp tiles (0.3.370) went with it: the tabs say where the strip is now.
 */
class PlusBarTest {

    private val six = SurveyPrep.SURFACES
    private val en = Tx.EN

    private fun isWish(k: String) = WishTypes.typeOf(k) != null
    private fun on(s: String, t: String) = SurveyPrep.types(s).any { it.letter == t }

    @Test fun `the panel lists the Line first, then every mark type of the surface and every wish type placed there, each once`() {
        // the Chain and the Tape are off (Features.CHAINS, Features.TAPES), so the Line is the one drawing tool listed
        assertEquals(listOf(SurveyPrepPalette.LINE), PlusBar.tools())
        assertEquals(SurveyPrepPalette.offered(), PlusBar.tools())
        for (s in six) {
            val keys = PlusBar.keys(s)
            assertEquals(SurveyPrepPalette.LINE, keys.first(), s)
            assertEquals(keys.size, keys.toSet().size, "$s: a key listed twice")
            val rest = keys.drop(1)
            // today's types: every one the surface has, and nothing else
            assertEquals(SurveyPrep.types(s).map { it.letter }.toSet(), rest.filterNot { isWish(it) }.toSet(), s)
            // the wish types: each one whose own type the surface has, unless it IS one of today's types (MERGED)
            val wishes = WishTypes.ALL.filter { it.name !in PlusBar.MERGED.values && on(s, it.t) }.map { it.name }
            assertEquals(wishes.toSet(), rest.filter { isWish(it) }.toSet(), s)
            // the order is the trade blocks', General first, and the strip's tiles are the same keys in the same order
            assertEquals(Trades.moreRows(s).map { it.trade }, PlusBar.blocks(s).map { it.first }, s)
            assertEquals(Trades.GENERAL, PlusBar.blocks(s).first().first, s)
            assertEquals(keys, PlusBar.groups(en, s).flatMap { it.keys }, s)
            assertEquals(PlusBar.blocks(s).map { it.first }, PlusBar.groups(en, s).map { it.trade }, s)
        }
    }

    @Test fun `ONE LIST - wall 39 tiles in 11 trades, floor 25 in 6, ceiling 16 in 8, with the Line -- no Chain, no Tape, no Tiling block`() {
        val want = mapOf("front" to (39 to 11), "floor" to (25 to 6), "ceil" to (16 to 8))
        for ((s, w) in want) {
            val groups = PlusBar.groups(en, s)
            assertEquals(w.first, groups.sumOf { it.size }, s)
            assertEquals(w.second, groups.size, s)
        }
        for (s in six) {
            val groups = PlusBar.groups(en, s); val keys = groups.flatMap { it.keys }
            assertFalse(SurveyPrepPalette.CHAIN in keys, "$s: a Chain tile"); assertFalse(SurveyPrepPalette.TAPE in keys, "$s: a Tape tile")
            assertFalse(groups.any { it.trade == Trades.TILING }, "$s: Tiling has no type of its own, so no tab")
            assertEquals(groups.map { it.trade }.toSet().size, groups.size, "$s: one block per trade")
            assertTrue(groups.all { it.size > 0 }, "$s: an empty block")
            // the four walls have one strip
            if (SurveyPrep.kind(s) == SurveyPrep.kind("front")) assertEquals(PlusBar.keys("front"), PlusBar.keys(s), s)
            // the same in Marathi: the tiles never move with the language
            assertEquals(groups.map { it.keys }, PlusBar.groups(Tx.MR, s).map { it.keys }, s)
        }
        // the blocks of a wall, in the order of the approved picture t1's tabs
        assertEquals(listOf(Trades.GENERAL, Trades.CIVIL, Trades.DOORS_WINDOWS, Trades.GRILLS, Trades.ELECTRICAL, Trades.LOWVOLT,
            Trades.HVAC, Trades.CARPENTRY, Trades.PLUMBING, Trades.PAINTING, Trades.CURTAINS), PlusBar.groups(en, "front").map { it.trade })
        assertEquals(listOf(4, 4, 3, 3, 4, 1, 1, 14, 2, 1, 2), PlusBar.groups(en, "front").map { it.size })
        assertEquals(listOf(4, 3, 2, 13, 2, 1), PlusBar.groups(en, "floor").map { it.size })
        assertEquals(listOf(4, 3, 3, 1, 1, 1, 1, 2), PlusBar.groups(en, "ceil").map { it.size })
    }

    @Test fun `the blocks hold the approved picture's tiles in its order - the Line and General, Doors, Grills, Carpentry, Curtains`() {
        fun block(s: String, trade: String) = PlusBar.groups(en, s).single { it.trade == trade }.keys
        assertEquals(listOf(SurveyPrepPalette.LINE, Trades.NOTE, Trades.OTHER, "Photo frame"), block("front", Trades.GENERAL))
        assertEquals(listOf("W", "UPVC window", "D"), block("front", Trades.DOORS_WINDOWS))
        assertEquals(listOf("GRL", "Balcony cover", "Staircase railing"), block("front", Trades.GRILLS))
        assertEquals(listOf("Wardrobe", "Bed", "Study table", "Dressing table", "TV unit", "Kitchen cabinets", "Kitchen trolleys",
            "Mirror", "Indian swing", "Shoe rack", "Vanity", "Kitchen platform", "L", "CRP"), block("front", Trades.CARPENTRY))
        assertEquals(listOf("Curtains", "CTR"), block("front", Trades.CURTAINS))
        // the floor has no Loft, so its Carpentry block is the twelve wish types and the Carpentry unit
        assertEquals(block("front", Trades.CARPENTRY) - "L", block("floor", Trades.CARPENTRY))
        // the trades no wish type stands in list today's types, as the More sheet did
        for (s in six) for ((trade, keys) in PlusBar.blocks(s)) if (keys.none { isWish(it) })
            assertEquals(Trades.ownOn(trade, s), keys, "$s $trade")
    }

    @Test fun `the 24 wish types and today's types are one list - seven ARE today's types, seventeen are tiles of their own`() {
        val letters = SurveyPrep.SURFACES.flatMap { s -> SurveyPrep.types(s).map { it.letter } }.toSet()
        assertEquals(7, PlusBar.MERGED.size)
        assertTrue(letters.containsAll(PlusBar.MERGED.keys), "a merged key that is not one of today's types")
        assertTrue(WishTypes.NAMES.containsAll(PlusBar.MERGED.values), "a merged name that is not one of the 24")
        assertEquals(7, PlusBar.MERGED.values.toSet().size)
        for ((t, name) in PlusBar.MERGED) assertEquals(t, WishTypes.typeOf(name)!!.t, "$name is placed as $t")
        // every wish type is either today's tile or a tile of its own somewhere -- never both, never neither
        val tiles = six.flatMap { s -> PlusBar.keys(s).filter { isWish(it) } }.toSet()
        assertEquals(17, tiles.size)
        assertTrue(tiles.intersect(PlusBar.MERGED.values.toSet()).isEmpty())
        assertEquals(WishTypes.NAMES.toSet(), tiles + PlusBar.MERGED.values)
        // a wish type's tile stands only where its own type goes, in that type's trade, and places that type
        for (s in six) for (g in PlusBar.groups(en, s)) for (tile in g.tiles) {
            if (tile.wish == null) {
                assertEquals(tile.key, tile.type.letter, "$s ${tile.key}")
            } else {
                assertEquals(tile.key, tile.wish, s)
                assertEquals(WishTypes.typeOf(tile.wish)!!.t, tile.type.letter, "$s ${tile.key}")
                assertEquals(WishTypes.typeOn(tile.wish, s), tile.type.letter, "$s ${tile.key}")
            }
            assertTrue(tile.type.letter in Trades.ownOn(g.trade, s), "$s ${tile.key} in ${g.trade}")
        }
        // a Ceiling drop on a ceiling only; a Wardrobe on the walls and the floor; Curtains on the walls and the ceiling
        assertEquals(listOf("ceil"), six.filter { "CDP" in PlusBar.keys(it) })
        assertEquals(six.filter { it != "ceil" }, six.filter { "Wardrobe" in PlusBar.keys(it) })
        assertEquals(six.filter { it != "floor" }, six.filter { "Curtains" in PlusBar.keys(it) })
        assertEquals(six, six.filter { "Photo frame" in PlusBar.keys(it) })
    }

    @Test fun `a tool that is switched off is not listed, and comes back with its flag, in the first block`() {
        assertFalse(SurveyPrepPalette.CHAIN in PlusBar.keys("front")); assertFalse(SurveyPrepPalette.TAPE in PlusBar.keys("front"))
        assertEquals(SurveyPrepPalette.offered(chains = true, tapes = true), PlusBar.tools(chains = true, tapes = true))
        assertEquals(SurveyPrepPalette.TOOLS.toSet(), PlusBar.tools(chains = true, tapes = true).toSet())
        val all = PlusBar.tools(chains = true, tapes = true)
        assertEquals(all, PlusBar.keys("front", all).take(all.size))
        assertEquals(PlusBar.keys("front").drop(1), PlusBar.keys("front", all).drop(all.size))
        for (s in six) for (tools in listOf(PlusBar.tools(), all)) {
            val groups = PlusBar.groups(en, s, tools)
            assertEquals(tools, groups.first().tools, s)
            assertTrue(groups.drop(1).all { it.tools.isEmpty() }, s)
            assertEquals(Trades.GENERAL, groups.first().trade, s)
        }
    }

    @Test fun `each tab carries its trade's short name and dot`() {
        for (s in six) for (g in PlusBar.groups(en, s)) {
            assertEquals(Trades.short(en, g.trade), g.label, "$s ${g.trade}")
            assertEquals(Trades.byId(g.trade)!!.dot, g.dot, "$s ${g.trade}")
            assertEquals(g.tools.size + g.tiles.size, g.size)
            assertEquals(g.tools + g.tiles.map { it.key }, g.keys)
        }
    }

    // ------------------------------------------------------------------ the strip (t1: "Trade tabs on + strip")

    @Test fun `the strip is 134 dp tall - the tabs over two rows of tiles - and six tiles stand whole across the phone`() {
        assertEquals(52, PlusBar.TILE_W_DP); assertEquals(48, PlusBar.TILE_H_DP)
        assertEquals(26, PlusBar.TAB_DP); assertEquals(10, PlusBar.GROUP_GAP_DP); assertEquals(6, PlusBar.STRIP_SIDE_DP)
        assertEquals(134, PlusBar.STRIP_DP); assertEquals(5 + 26 + 5 + 2 * 48 + 2, PlusBar.STRIP_DP)
        // a tile is still a finger's target both ways
        assertTrue(PlusBar.TILE_W_DP >= PlusBar.HANDLE_DP && PlusBar.TILE_H_DP >= PlusBar.HANDLE_DP)
        assertTrue(PlusBar.STRIP_SIDE_DP + 6 * PlusBar.TILE_W_DP <= 360); assertTrue(PlusBar.STRIP_SIDE_DP + 7 * PlusBar.TILE_W_DP > 360)
    }

    @Test fun `a block is two rows filled row by row - where each starts and how far the strip goes`() {
        assertEquals(listOf(0, 1, 1, 2, 2, 7), listOf(0, 1, 2, 3, 4, 14).map { PlusBar.cols(it) })
        assertEquals(listOf(6, 120, 234), PlusBar.starts(listOf(4, 4, 3)))
        assertEquals(listOf(6, 68), PlusBar.starts(listOf(1, 3)))
        assertEquals(emptyList(), PlusBar.starts(emptyList()))
        assertEquals(12, PlusBar.contentDp(emptyList())); assertEquals(116, PlusBar.contentDp(listOf(4)))
        assertEquals(344, PlusBar.contentDp(listOf(4, 4, 3)))
        // the wall: eleven blocks, the Carpentry seven columns wide
        val wall = PlusBar.groups(en, "front").map { it.size }
        assertEquals(listOf(6, 120, 234, 348, 462, 576, 638, 700, 1074, 1136, 1198), PlusBar.starts(wall))
        assertEquals(1256, PlusBar.contentDp(wall))
        // every block's start is the one before it, its columns and one gap
        for (s in six) {
            val sizes = PlusBar.groups(en, s).map { it.size }; val at = PlusBar.starts(sizes)
            for (i in 1 until at.size) assertEquals(at[i - 1] + PlusBar.cols(sizes[i - 1]) * PlusBar.TILE_W_DP + PlusBar.GROUP_GAP_DP, at[i], s)
        }
    }

    @Test fun `a tab brings its block to the left edge, a little of the one before in sight, and the lit tab follows the swipe`() {
        val at = listOf(6, 120, 234)
        assertEquals(listOf(0, 96, 210), at.indices.map { PlusBar.scrollTo(at, it, 500) })
        // never past what the strip can scroll, and never before its start
        assertEquals(100, PlusBar.scrollTo(at, 2, 100)); assertEquals(0, PlusBar.scrollTo(at, 1, -5))
        // at rest the first tab is lit; a swipe lights the last block brought as far as it goes
        assertEquals(0, PlusBar.tabAt(at, 0, 500)); assertEquals(0, PlusBar.tabAt(at, 94, 500))
        assertEquals(1, PlusBar.tabAt(at, 95, 500)); assertEquals(1, PlusBar.tabAt(at, 96, 500)); assertEquals(1, PlusBar.tabAt(at, 200, 500))
        assertEquals(2, PlusBar.tabAt(at, 210, 500)); assertEquals(2, PlusBar.tabAt(at, 500, 500))
        // two blocks near the end both stop at the end: the one tapped stays lit while the tiles rest there
        assertEquals(90, PlusBar.scrollTo(at, 1, 90)); assertEquals(90, PlusBar.scrollTo(at, 2, 90))
        assertEquals(2, PlusBar.tabAt(at, 90, 90)); assertEquals(1, PlusBar.tabAt(at, 90, 90, tapped = 1))
        assertEquals(0, PlusBar.tabAt(at, 0, 90, tapped = 1), "the tiles swiped back: the tap is over")
        assertEquals(1, PlusBar.tabAt(at, 96, 500, tapped = 9), "a tab out of range is no tap")
    }

    @Test fun `the strip opens on the block of the type used last`() {
        val wall = PlusBar.groups(en, "front")
        assertEquals(wall.indexOfFirst { it.trade == Trades.CARPENTRY }, PlusBar.groupOf(wall, "Wardrobe"))
        assertEquals(wall.indexOfFirst { it.trade == Trades.CARPENTRY }, PlusBar.groupOf(wall, "CRP"))
        assertEquals(wall.indexOfFirst { it.trade == Trades.DOORS_WINDOWS }, PlusBar.groupOf(wall, "W"))
        assertEquals(0, PlusBar.groupOf(wall, SurveyPrepPalette.LINE)); assertEquals(0, PlusBar.groupOf(wall, "ZZZ"))
        val ceil = PlusBar.groups(en, "ceil")
        assertEquals(ceil.indexOfFirst { it.trade == Trades.FALSE_CEILING }, PlusBar.groupOf(ceil, "CDP"))
        for (s in six) assertEquals(PlusBar.groups(en, s).indexOfFirst { PlusBar.last(emptyMap(), s) in it.keys }, PlusBar.groupOf(PlusBar.groups(en, s), PlusBar.last(emptyMap(), s)), s)
    }

    // ------------------------------------------------------------------ a tap on a tile

    @Test fun `a tap on a tile arms its type - a wish type's tile its type and its name - and the lit tile again puts it off`() {
        val sel = SurveyPrepPalette.SEL
        assertEquals("W" to null, PlusBar.pick("front", "W", sel, null))
        assertEquals("CRP" to "Wardrobe", PlusBar.pick("front", "Wardrobe", sel, null))
        assertEquals("CRP" to "Bed", PlusBar.pick("front", "Bed", "CRP", "Wardrobe"))
        assertEquals("CRP" to null, PlusBar.pick("front", "CRP", "CRP", "Wardrobe"), "the Carpentry unit while a Wardrobe is armed")
        assertEquals(sel to null, PlusBar.pick("front", "Wardrobe", "CRP", "Wardrobe"), "the lit tile again")
        assertEquals("CRP" to "Wardrobe", PlusBar.pick("front", "Wardrobe", "CRP", null), "the Carpentry unit lit: the Wardrobe is another tile")
        assertEquals("W" to "UPVC window", PlusBar.pick("front", "UPVC window", "W", null))
        assertEquals("GRL" to "Balcony cover", PlusBar.pick("front", "Balcony cover", sel, null))
        assertEquals("X" to "Photo frame", PlusBar.pick("ceil", "Photo frame", sel, null))
        // with no wish type armed a tap is the palette's own rule, as it always was
        for (c in listOf(sel, "W", "D", SurveyPrepPalette.LINE)) for (k in listOf("W", "D", SurveyPrepPalette.LINE))
            assertEquals(SurveyPrepPalette.next(c, k) to null, PlusBar.pick("front", k, c, null), "$c $k")
        assertEquals("Wardrobe", PlusBar.keyOf("CRP", "Wardrobe")); assertEquals("CRP", PlusBar.keyOf("CRP", null))
    }

    @Test fun `the wish type a new mark is named - its own tile's, or in a wish or a suggestion the wish type today's type is`() {
        assertEquals("Wardrobe", PlusBar.wishFor("Wardrobe", "CRP", "front", sized = true))
        assertEquals("Wardrobe", PlusBar.wishFor("Wardrobe", "CRP", "front", sized = false), "a survey mark is never stamped (WishTypes.stampName)")
        assertEquals("New window", PlusBar.wishFor(null, "W", "front", sized = true))
        assertNull(PlusBar.wishFor(null, "W", "front", sized = false), "a survey Window is a Window")
        assertEquals("Ceiling drop", PlusBar.wishFor(null, "CDP", "ceil", sized = true))
        assertEquals("Other wish", PlusBar.wishFor(null, Trades.OTHER, "floor", sized = true))
        assertEquals("Door", PlusBar.wishFor(null, "D", "back", sized = true))
        assertNull(PlusBar.wishFor(null, "E", "front", sized = true), "an Electric point is no wish type")
        assertNull(PlusBar.wishFor(null, "CRP", "front", sized = true), "the Carpentry unit names no wish type")
        assertNull(PlusBar.wishFor("Wardrobe", "W", "front", sized = true), "only one placed as its own type")
        // a tile armed on one face of the 360 and tapped onto another that has no such type: placed as Other
        assertEquals("Wardrobe", PlusBar.wishFor("Wardrobe", Trades.OTHER, "ceil", sized = true))
        for ((t, name) in PlusBar.MERGED) for (s in six) if (on(s, t)) assertEquals(name, PlusBar.wishFor(null, t, s, true), "$s $t")
    }

    // ------------------------------------------------------------------ the right half: the type used last

    @Test fun `before anything is picked the right half shows the first type the old row pinned`() {
        assertEquals(listOf("W", "W", "W", "W", "C", "B"), SurfaceOrder.DISPLAY.map { PlusBar.default(it) })
        for (s in six) {
            assertEquals(PlusBar.default(s), PlusBar.last(emptyMap(), s), s)
            assertTrue(PlusBar.default(s) in PlusBar.keys(s), s)
        }
    }

    @Test fun `the type used last is remembered per kind of surface -- the four walls share one`() {
        val mem = HashMap<String, String>()
        PlusBar.remember(mem, "front", "D")
        for (w in SurfaceOrder.WALLS) assertEquals("D", PlusBar.last(mem, w), w)
        assertEquals("C", PlusBar.last(mem, "floor")); assertEquals("B", PlusBar.last(mem, "ceil"))
        PlusBar.remember(mem, "floor", "S"); PlusBar.remember(mem, "ceil", SurveyPrepPalette.LINE)
        assertEquals("S", PlusBar.last(mem, "floor")); assertEquals(SurveyPrepPalette.LINE, PlusBar.last(mem, "ceil"))
        assertEquals("D", PlusBar.last(mem, "back"))
        assertEquals(mapOf("wall" to "D", "floor" to "S", "ceil" to SurveyPrepPalette.LINE), mem)
        assertEquals(listOf("wall", "wall", "wall", "wall", "floor", "ceil"), SurfaceOrder.DISPLAY.map { PlusBar.memKey(it) })
    }

    @Test fun `a wish type's tile is remembered like any other, where the panel lists it`() {
        val mem = HashMap<String, String>()
        PlusBar.remember(mem, "front", "Wardrobe")
        for (w in SurfaceOrder.WALLS) assertEquals("Wardrobe", PlusBar.last(mem, w), w)
        PlusBar.remember(mem, "ceil", "Wardrobe")                      // no Wardrobe on a ceiling: not remembered
        assertEquals("B", PlusBar.last(mem, "ceil"))
        assertEquals("B", PlusBar.last(mapOf("ceil" to "Wardrobe"), "ceil"))
        PlusBar.remember(mem, "ceil", "Ceiling drop")                  // merged: the CDP tile is its tile, not this name
        assertEquals("B", PlusBar.last(mem, "ceil"))
        assertEquals(mapOf("wall" to "Wardrobe"), mem)
    }

    @Test fun `tool off and a key the panel does not list are never remembered`() {
        val mem = HashMap<String, String>()
        PlusBar.remember(mem, "front", "E")
        PlusBar.remember(mem, "front", SurveyPrepPalette.SEL)
        PlusBar.remember(mem, "front", SurveyPrepPalette.CHAIN)       // off: not in the panel
        PlusBar.remember(mem, "front", SurveyPrepPalette.TAPE)
        PlusBar.remember(mem, "front", "ZZZ")
        assertEquals(mapOf("wall" to "E"), mem)
        // a key remembered while its tool was on is not shown once the tool is off: the default stands in
        val all = PlusBar.tools(chains = true, tapes = true)
        PlusBar.remember(mem, "front", SurveyPrepPalette.CHAIN, all)
        assertEquals(SurveyPrepPalette.CHAIN, PlusBar.last(mem, "front", all))
        assertEquals("W", PlusBar.last(mem, "front"))
        // and a type of one kind is never offered on another: the floor has no Window
        assertFalse("W" in PlusBar.keys("floor"))
        assertEquals("C", PlusBar.last(mapOf("floor" to "W"), "floor"))
    }

    @Test fun `one tap on the right half arms the type used last -- and puts it off when it is the one on`() {
        assertEquals("D", PlusBar.again(SurveyPrepPalette.SEL, "D"))
        assertEquals("D", PlusBar.again("W", "D"))
        assertEquals(SurveyPrepPalette.SEL, PlusBar.again("D", "D"))
        for (c in listOf(SurveyPrepPalette.SEL, "W", "D", SurveyPrepPalette.LINE))
            assertEquals(SurveyPrepPalette.next(c, "D"), PlusBar.again(c, "D"), c)
        assertTrue(PlusBar.on("D", "D")); assertFalse(PlusBar.on("W", "D")); assertFalse(PlusBar.on(SurveyPrepPalette.SEL, "D"))
        assertFalse(PlusBar.on(SurveyPrepPalette.SEL, SurveyPrepPalette.SEL))
        // a wish type's tile is lit by its key: the tool and the name armed together (keyOf)
        assertTrue(PlusBar.on(PlusBar.keyOf("CRP", "Wardrobe"), "Wardrobe")); assertFalse(PlusBar.on(PlusBar.keyOf("CRP", null), "Wardrobe"))
    }

    @Test fun `the handle of a type in the + card is a finger's width`() {
        assertEquals(48, PlusBar.HANDLE_DP)
        assertEquals(PlusBar.HANDLE_DP, ToolBar.CELL_MIN_DP)
    }

    @Test fun `what the + says -- the last type's name and what a screen reader hears, a wish type's too`() {
        assertEquals("Add Window", PlusBar.aria(en, "front", "W"))
        assertEquals("Add " + SurveyPrepPalette.toolName(en, SurveyPrepPalette.LINE), PlusBar.aria(en, "front", SurveyPrepPalette.LINE))
        assertEquals("Add " + WishTypes.label(en, "Wardrobe"), PlusBar.aria(en, "front", "Wardrobe"))
        assertEquals("Add a mark or a line", en.sp_plus_aria_add)
        assertEquals(SurveyPrepPalette.toolName(en, SurveyPrepPalette.LINE), PlusBar.label(en, "front", SurveyPrepPalette.LINE))
        assertEquals(WishTypes.short(en, "Study table"), PlusBar.label(en, "front", "Study table"))
        for (s in six) for (k in PlusBar.keys(s)) {
            assertTrue(PlusBar.label(en, s, k).isNotBlank(), "$s $k")
            assertTrue(PlusBar.aria(en, s, k).startsWith("Add "), "$s $k")
            // a wish type's tile is in the colour of the type it places: the carpentry types share one brown
            val t = if (isWish(k)) WishTypes.typeOn(k, s) else k
            assertEquals(SurveyPrepPalette.chipColour(s, t), PlusBar.colour(s, k), "$s $k")
            if (k !in SurveyPrepPalette.TOOLS) assertEquals(PlusBar.tile(s, k).type.colour, PlusBar.colour(s, k), "$s $k")
        }
        assertEquals(SurveyPrepPalette.short(en, SurveyPrep.typeOf("front", "W").name), PlusBar.label(en, "front", "W"))
        assertEquals(SurveyPrepPalette.toolColour(SurveyPrepPalette.LINE), PlusBar.colour("front", SurveyPrepPalette.LINE))
        // English first: the Marathi of the new texts is their English until the journey is verified
        assertTrue(PlusBar.aria(Tx.MR, "front", "W").startsWith("Add "))
        assertEquals("Add a mark or a line", Tx.MR.sp_plus_aria_add)
    }
}

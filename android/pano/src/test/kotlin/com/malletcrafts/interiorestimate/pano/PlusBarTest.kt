package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE + AND ITS PANEL (Amit, 1 Dec 2026: the mark types "should come up when i click +"): what the panel lists and in
 * what order, which type the right half shows and what one tap on it does, and how tall the row is -- [PlusBar], pure.
 * That the phone draws it from these rules is pinned against the source in FeaturesTest and MeasureScreenTest.
 */
class PlusBarTest {

    private val six = SurveyPrep.SURFACES

    @Test fun `the panel lists the Line first and then every mark type of the surface, each once`() {
        // the Chain and the Tape are off (Features.CHAINS, Features.TAPES), so the Line is the one drawing tool listed
        assertEquals(listOf(SurveyPrepPalette.LINE), PlusBar.tools())
        assertEquals(SurveyPrepPalette.offered(), PlusBar.tools())
        for (s in six) {
            val keys = PlusBar.keys(s)
            assertEquals(SurveyPrepPalette.LINE, keys.first(), s)
            val types = keys.drop(1)
            assertEquals(types.size, types.toSet().size, "$s: a type listed twice")
            assertEquals(SurveyPrep.types(s).map { it.letter }.toSet(), types.toSet(), "$s: every type, and nothing else")
            // the order is the trade rows', General first -- the list the More sheet had
            assertEquals(PlusBar.rows(Tx.EN, s).flatMap { r -> r.tiles.map { it.letter } }, types, s)
            assertEquals(SurveyPrepPalette.moreRows(Tx.EN, s).map { it.trade }, PlusBar.rows(Tx.EN, s).map { it.trade }, s)
            assertEquals(Trades.GENERAL, PlusBar.rows(Tx.EN, s).first().trade, s)
        }
    }

    // ------------------------------------------------------------------ the icon strip (Amit, 3 Dec 2026: "Yes, build this")

    private fun sizes(s: String) = PlusBar.strip(Tx.EN, s).map { r -> r.map { it.size } }

    @Test fun `the strip is two rows of every key in the panel's order, broken on a trade boundary - wall 10 + 12, floor 6 + 6, ceiling 6 + 8`() {
        val tiles = mapOf("front" to listOf(10, 12), "floor" to listOf(6, 6), "ceil" to listOf(6, 8))
        val groups = mapOf("front" to 11, "floor" to 6, "ceil" to 8)
        for ((s, want) in tiles) {
            val rows = PlusBar.strip(Tx.EN, s)
            assertEquals(2, rows.size, s)
            assertEquals(want, rows.map { r -> r.sumOf { it.size } }, s)
            assertEquals(groups.getValue(s), rows[0].size + rows[1].size, s)
        }
        for (s in six) {
            val rows = PlusBar.strip(Tx.EN, s); val all = rows.flatten()
            assertTrue(rows.all { it.isNotEmpty() }, "$s: neither row is empty")
            // every key once, in the panel's own order -- the Line first, standing with General
            assertEquals(PlusBar.keys(s), all.flatMap { g -> g.tools + g.tiles.map { it.letter } }, s)
            assertEquals(Trades.GENERAL, all.first().trade, s); assertEquals(listOf(SurveyPrepPalette.LINE), all.first().tools, s)
            assertTrue(all.drop(1).all { it.tools.isEmpty() }, s)
            // a trade is never cut in two: the groups are the trade rows, whole and in their order
            assertEquals(PlusBar.rows(Tx.EN, s).map { it.trade }, all.map { it.trade }, s)
            assertEquals(PlusBar.rows(Tx.EN, s).map { r -> r.tiles.map { it.letter } }, all.map { g -> g.tiles.map { it.letter } }, s)
            // the second row is never the shorter one, and the break is the same in Marathi
            assertTrue(rows[0].sumOf { it.size } <= rows[1].sumOf { it.size }, s)
            assertEquals(sizes(s), PlusBar.strip(Tx.MR, s).map { r -> r.map { it.size } }, s)
            // the four walls have one strip
            if (SurveyPrep.kind(s) == SurveyPrep.kind("front")) assertEquals(sizes("front"), sizes(s), s)
        }
    }

    @Test fun `where the rows break - the last trade boundary at which the first row holds no more than half the tiles`() {
        assertEquals(0, PlusBar.split(emptyList())); assertEquals(1, PlusBar.split(listOf(5)))                 // nothing, or one group: no second row
        assertEquals(1, PlusBar.split(listOf(3, 3))); assertEquals(2, PlusBar.split(listOf(2, 2, 2, 2)))
        assertEquals(2, PlusBar.split(listOf(2, 2, 3, 2)))                                                      // nine tiles: 4 + 5, the second the longer
        assertEquals(3, PlusBar.split(listOf(1, 1, 1, 9)))
        // a first group of more than half still stands in the first row, and the last group always in the second
        assertEquals(1, PlusBar.split(listOf(9, 1))); assertEquals(1, PlusBar.split(listOf(1, 9))); assertEquals(1, PlusBar.split(listOf(4, 1, 1, 1)))
        for (z in listOf(listOf(1, 1), listOf(1, 1, 1), listOf(7, 1, 1), listOf(1, 1, 7), listOf(2, 4, 1, 3, 2))) {
            val n = PlusBar.split(z)
            assertTrue(n in 1 until z.size, "$z -> $n")
            if (z.first() <= z.sum() / 2) assertTrue(z.take(n).sum() <= z.sum() / 2, "$z -> $n")
        }
    }

    @Test fun `the strip has no Chain tile and no Tape tile on any surface, and every other type - wall 22, floor 12, ceiling 14 with the Line`() {
        for (s in six) {
            val all = PlusBar.strip(Tx.EN, s).flatten()
            val tiles = all.flatMap { g -> g.tools + g.tiles.map { it.letter } }
            assertFalse(SurveyPrepPalette.CHAIN in tiles, "$s: a Chain tile"); assertFalse(SurveyPrepPalette.TAPE in tiles, "$s: a Tape tile")
            // the Line, and then every mark type the surface has -- none left out, none twice, none made up
            assertEquals(listOf(SurveyPrepPalette.LINE), all.flatMap { it.tools }, s)
            assertEquals(SurveyPrep.types(s).map { it.letter }.sorted(), all.flatMap { g -> g.tiles.map { it.letter } }.sorted(), s)
            val want = when (SurveyPrep.kind(s)) { SurveyPrep.kind("front") -> 22; SurveyPrep.kind("floor") -> 12; else -> 14 }
            assertEquals(want, tiles.size, s); assertEquals(want, 1 + SurveyPrep.types(s).size, s)
        }
        assertEquals(listOf(22, 12, 14), listOf("front", "floor", "ceil").map { s -> PlusBar.strip(Tx.EN, s).flatten().sumOf { it.size } })
    }

    @Test fun `a trade is never cut in two by the break - not one of more than half the tiles, wherever it stands, and not with every tool on`() {
        // split answers in WHOLE GROUPS, so a row can only end where a group ends: one to size - 1 of them in the first row
        val big = listOf(listOf(2, 10, 2), listOf(1, 9, 1), listOf(10, 2, 2), listOf(2, 2, 10), listOf(1, 20), listOf(20, 1),
            listOf(1, 1, 30, 1, 1), listOf(3, 3, 3, 40), listOf(40, 3, 3, 3), listOf(5, 5), listOf(1, 1, 1, 1, 1, 1, 1))
        for (z in big) {
            val n = PlusBar.split(z)
            assertTrue(n in 1 until z.size, "$z -> $n")
            assertEquals(z.sum(), z.take(n).sum() + z.drop(n).sum(), "$z -> $n")
            // a group of more than half that is not the first one starts the second row; the first row is what stands before it
            val at = z.indexOfFirst { it > z.sum() / 2 }
            if (at > 0) assertEquals(at, n, "$z: the big group opens the second row")
            if (at == 0) assertEquals(1, n, "$z: the big group is the first row")
        }
        // on the phone's own surfaces, with the tools as they are and with every tool on: each group is in one row, whole
        val every = PlusBar.tools(chains = true, tapes = true)
        for (s in six) for (tools in listOf(PlusBar.tools(), every)) {
            val groups = PlusBar.groups(Tx.EN, s, tools)
            val rows = PlusBar.strip(Tx.EN, s, tools)
            assertEquals(2, rows.size, s)
            assertEquals(groups.map { it.trade to it.size }, rows.flatten().map { it.trade to it.size }, s)
            assertEquals(groups.map { it.trade }.toSet().size, groups.size, "$s: one group per trade")
            assertTrue(rows[0].map { it.trade }.intersect(rows[1].map { it.trade }.toSet()).isEmpty(), "$s: a trade in both rows")
        }
    }

    @Test fun `the strip is 134 dp tall, six tiles stand whole across the phone and a seventh in part, and the dots say how far it goes`() {
        assertEquals(52, PlusBar.TILE_W_DP); assertEquals(54, PlusBar.TILE_H_DP)
        assertEquals(134, PlusBar.STRIP_DP); assertEquals(6 + 2 * 54 + 4 + 16, PlusBar.STRIP_DP)
        assertEquals(7, PlusBar.GROUP_GAP_DP)
        // a tile is a finger's target both ways
        assertTrue(PlusBar.TILE_W_DP >= PlusBar.HANDLE_DP && PlusBar.TILE_H_DP >= PlusBar.HANDLE_DP)
        assertTrue(PlusBar.STRIP_SIDE_DP + 6 * PlusBar.TILE_W_DP <= 360); assertTrue(PlusBar.STRIP_SIDE_DP + 7 * PlusBar.TILE_W_DP > 360)
        // a row: its tiles and a gap between groups; the content: the longer row and both ends
        assertEquals(0, PlusBar.rowDp(emptyList())); assertEquals(52, PlusBar.rowDp(listOf(1))); assertEquals(3 * 52 + 7, PlusBar.rowDp(listOf(1, 2)))
        assertEquals(2 * 6 + 3 * 52 + 7, PlusBar.contentDp(listOf(listOf(1), listOf(1, 2)))); assertEquals(2 * 6, PlusBar.contentDp(emptyList()))
        // the dots: as many as the widths of the view the content takes; one means no dots and no fade
        assertEquals(1, PlusBar.pages(360, 360)); assertEquals(2, PlusBar.pages(361, 360)); assertEquals(2, PlusBar.pages(720, 360))
        assertEquals(3, PlusBar.pages(721, 360)); assertEquals(1, PlusBar.pages(500, 0))
        // which dot is lit: the first at rest, the last at the end, the nearest between -- and never out of range
        assertEquals(0, PlusBar.page(0, 300, 2)); assertEquals(0, PlusBar.page(149, 300, 2)); assertEquals(1, PlusBar.page(150, 300, 2))
        assertEquals(1, PlusBar.page(300, 300, 2)); assertEquals(1, PlusBar.page(999, 300, 2)); assertEquals(0, PlusBar.page(-5, 300, 2))
        assertEquals(listOf(0, 1, 1, 2), listOf(74, 75, 150, 300).map { PlusBar.page(it, 300, 3) })
        assertEquals(0, PlusBar.page(50, 0, 2)); assertEquals(0, PlusBar.page(100, 300, 1))
        // on the 360 dp phone: the floor's twelve tiles are all in sight -- no dots; a wall and the ceiling go on
        assertEquals(listOf(2, 1, 2), listOf("front", "floor", "ceil").map { PlusBar.pages(PlusBar.contentDp(sizes(it)), 360) })
    }

    @Test fun `a tool that is switched off is not listed, and comes back with its flag`() {
        assertFalse(SurveyPrepPalette.CHAIN in PlusBar.keys("front")); assertFalse(SurveyPrepPalette.TAPE in PlusBar.keys("front"))
        assertEquals(SurveyPrepPalette.offered(chains = true, tapes = true), PlusBar.tools(chains = true, tapes = true))
        assertEquals(SurveyPrepPalette.TOOLS.toSet(), PlusBar.tools(chains = true, tapes = true).toSet())
        val all = PlusBar.tools(chains = true, tapes = true)
        assertEquals(all, PlusBar.keys("front", all).take(all.size))
        assertEquals(PlusBar.keys("front").drop(1), PlusBar.keys("front", all).drop(all.size))
    }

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
    }

    @Test fun `the handle of a type in the + card is a finger's width`() {
        assertEquals(48, PlusBar.HANDLE_DP)
        assertEquals(PlusBar.HANDLE_DP, ToolBar.CELL_MIN_DP)
    }

    @Test fun `what the + says -- the last type's name and what a screen reader hears, and the strip has no title`() {
        assertEquals("Add Window", PlusBar.aria(Tx.EN, "front", "W"))
        assertEquals("Add " + SurveyPrepPalette.toolName(Tx.EN, SurveyPrepPalette.LINE), PlusBar.aria(Tx.EN, "front", SurveyPrepPalette.LINE))
        assertEquals("Add a mark or a line", Tx.EN.sp_plus_aria_add)
        assertEquals(SurveyPrepPalette.toolName(Tx.EN, SurveyPrepPalette.LINE), PlusBar.label(Tx.EN, "front", SurveyPrepPalette.LINE))
        for (s in six) for (k in PlusBar.keys(s)) {
            assertTrue(PlusBar.label(Tx.EN, s, k).isNotBlank(), "$s $k")
            assertTrue(PlusBar.aria(Tx.EN, s, k).startsWith("Add "), "$s $k")
            assertEquals(SurveyPrepPalette.chipColour(s, k), PlusBar.colour(s, k), "$s $k")
        }
        assertEquals(SurveyPrepPalette.short(Tx.EN, SurveyPrep.typeOf("front", "W").name), PlusBar.label(Tx.EN, "front", "W"))
        assertEquals(SurveyPrepPalette.toolColour(SurveyPrepPalette.LINE), PlusBar.colour("front", SurveyPrepPalette.LINE))
        // English first: the Marathi of the new texts is their English until the journey is verified
        assertTrue(PlusBar.aria(Tx.MR, "front", "W").startsWith("Add "))
        assertEquals("Add a mark or a line", Tx.MR.sp_plus_aria_add)
    }
}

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

    @Test fun `the Line stands in the General row and that row still fits a 360 dp phone -- no row is added to the panel`() {
        // a row of the panel: 360 - 2 x 10 (the panel's padding) - 2 x 4 (the row's) - 80 (the trade's name) - 4 = 248 dp
        // for tiles of 48 dp, 4 dp apart -- four of them (204 dp), never five (256 dp)
        val room = 360 - 20 - 8 - 80 - 4
        for (s in six) {
            val first = PlusBar.tools().size + PlusBar.rows(Tx.EN, s).first().tiles.size
            assertTrue(first * 48 + (first - 1) * 4 <= room, "$s: $first tiles in the first row")
            assertEquals(SurveyPrepPalette.moreRows(Tx.EN, s).size, PlusBar.rows(Tx.EN, s).size, s)
        }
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

    @Test fun `the row is a finger's height, and Undo and Save stand in it only where it is drawn`() {
        assertEquals(48, PlusBar.HANDLE_DP)
        assertEquals(50, PlusBar.rowDp(false)); assertEquals(48, PlusBar.rowDp(true))
        for (land in listOf(false, true)) {
            assertTrue(PlusBar.rowDp(land) >= PlusBar.HANDLE_DP)
            assertEquals(SurveyPrepPalette.TOP_DP + PlusBar.rowDp(land), StepRoute.toolRowDp(land))
        }
        assertEquals(listOf(false, true, false), StepRoute.Under.values().map { PlusBar.carries(it) })
    }

    @Test fun `what the + says -- the panel's title, the right half's name and what a screen reader hears`() {
        assertEquals("Add to Front wall", PlusBar.title(Tx.EN, "front"))
        assertEquals("Add to Floor", PlusBar.title(Tx.EN, "floor"))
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
        // English first: the Marathi of the three new texts is their English until the journey is verified
        assertTrue(PlusBar.title(Tx.MR, "front").startsWith("Add to "))
        assertTrue(PlusBar.aria(Tx.MR, "front", "W").startsWith("Add "))
        assertEquals("Add a mark or a line", Tx.MR.sp_plus_aria_add)
    }
}

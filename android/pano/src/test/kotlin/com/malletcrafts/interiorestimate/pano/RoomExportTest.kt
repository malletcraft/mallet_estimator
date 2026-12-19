package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE ROOM EXPORT (14 Dec 2026; DESIGN-imagemeter §32): the four files of a room as [RoomExport] places their words --
 * who each is for, what it is called, what stands on its pages and what never does. Every initial, code and note here
 * is made up.
 */
class RoomExportTest {
    private companion object {
        const val L = 3319.0
        const val W = 2678.0
        const val H = 2677.0

        const val OWN_NOTE = "Full height please, ownwish"       // a wish's own note, no `vis`: the client's file, and the vendor's and the scope's as the client's note (§36)
        const val OFFICE_NOTE = "undecided, officeonly"          // `vis` office: no file
        const val WHY = "swollen, whyreplace"                    // the reason of a change: no file
        const val NOTE_MARK = "ring twice, notemark"             // a Note: no file
        const val LATER_NOTE = "laterbuild"                      // a born this build does not know: no file
        const val SHOWN_NOTE = "frosted, visnote"                // a note with a `vis` key, whatever it says: no file
        const val VADD_NOTE = "For the AC, vaddnote"             // a vendor's suggestion's own note: every file of the wish round, the client's too (moved, DESIGN-imagemeter §37 choice 20)
        const val VADD_OFFICE = "wiring, vaddoffice"             // `vis` office: no file
        const val LINE_NOTE = "skirting, linenote"               // the note of a Line or a chain: no file
        const val ANS_NOTE = "Make it 1100 wide, to leave room for the curtain, ansnote."
        const val ANS_SURVEYED = "notours"                       // an answer on a mark that is no wish: no file
        const val DOOR_NOTE = "opens inward, doornote"           // a surveyed mark's own note, no `vis`: the Mark file only
        const val SURVEY_OFFICE = "fixed later, surveyoffice"    // a surveyed mark's note, `vis` office: no file
        const val LINE_SHOWN = "skirting to be replaced, surveyline" // a surveyed Line's own note: the Mark file only

        /** What no file of a room may hold, whoever it is for. */
        val NEVER = listOf("officeonly", "whyreplace", "notemark", "laterbuild", "visnote", "vaddoffice", "linenote", "notours", "vendor-x", "v70", "pm-x", "surveyoffice", "≈")

        /**
         * The figures the fixture holds for a wish, a four-corner wish, a vendor-added mark and a wish Line: none is in the
         * Mark file or on any photo, and of the four only the wishes' own sizes, [WISHED] and [QUAD_WISHED] (a four-corner
         * wish's: ONE OF ITS FOUR SIDES, DESIGN-imagemeter §34, which turned §33 w20 round and MOVED the pins here that
         * read its box's width), are in a file -- the client's, the vendor's and the scope's, under Width, Height and
         * Depth (DESIGN-imagemeter §36; under Wished size until then, §33). [QUAD_BOX] is the width its box was given
         * under 0.3.387: kept in the record, and in NO file while the wish has four corners.
         */
        val SIZES = listOf("2611", "1133", "477", "7777", QUAD_BOX)
        const val WISHED = "2611"
        const val QUAD_WISHED = "1133"
        const val QUAD_BOX = "1166"
        /** How a file's Width cell holds the four-corner wish's size: the figure somebody gave, then small under it the side's own words. */
        const val QUAD_SIZE = "$QUAD_WISHED bottom side"

        /** The feet of the wish round's files (DESIGN-imagemeter §36): what a size in them is. */
        const val CLIENT_FOOT = "Each wish is shown where it was marked on the photo. A wished size is the size asked for on site, in mm: it was not measured. Blank: no size given."
        // moved, DESIGN-imagemeter §37 choice 7: a suggestion has a size of its own, given as a wish's is -- so the scope's
        // foot is the vendor's, and its "–: does not apply (a mark the vendor added)" goes
        const val VENDOR_FOOT = "Sizes in mm. A surveyed thing's size, or a wall's, is as measured on site. A wish's or a suggestion's size was given on site, not measured; blank: not given."

        /** The heads of the vendor's table and the scope's, and of the client's (DESIGN-imagemeter §36). */
        val VENDOR_HEADS = listOf("Id", "Wish", "Width", "Height", "Depth", "Client's note", "Vendor's answer")
        val CLIENT_HEADS = listOf("No.", "Id", "Wish", "Width", "Height", "Depth", "Note", "Vendor review")

        /** The room code the fixture's room is given, and so the start of every id its files print. */
        const val CODE = "B"

        val QUAD = listOf(listOf(0.0, 0.5), listOf(1.0, 0.0), listOf(1.0, 1.0), listOf(0.0, 1.0))
        val SET = listOf("front", "right", "floor")
    }

    private val textW = { t: String, size: Double, _: Boolean -> t.length * size * 0.5 }
    private val frozen = RoomFreeze.Freeze(2, true, 3, "2026-12-06T05:00:00.000Z", "pm-x", "", "", "")
    private val day = SurveyExport.drawn(LocalDate.of(2026, 12, 6))

    private fun room(freeze: RoomFreeze.Freeze = frozen, estimate: Int = 3) =
        RoomExport.Room("CA", "f4b", "BED · Bedroom", "2026-12-02", L, W, H, freeze, estimate, "B", 0)

    private fun put(p: SurveyPrep.Prep, s: String, t: String, code: String, x0: Double, x1: Double, y0: Double, y1: Double, vararg extra: Pair<String, Any?>) {
        p.surface(s).marks.add(SurveyPrep.Mark("id-$code", t, code, x0, x1, y0, y1, linkedMapOf(*extra)))
    }

    private fun answer(id: String, on: String, ans: Any?, note: String) =
        mapOf("id" to id, "on" to on, "ans" to ans, "note" to note, "by" to "vendor-x", "at" to 5)

    /**
     * A room with all three layers on its front wall: a surveyed door, a Line and a chain; five wishes (three marks, a
     * Line, a chain), three vendor-added things, a Note and a mark of a later build; a wish on the right wall, a vendor
     * mark on the ceiling, a surveyed mark on the floor. Front, right and floor have their four lines set.
     */
    private fun home(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        put(p, "front", "D", "FD1", 100.0, 1000.0, 0.0, 2100.0, "locked" to true, "note" to DOOR_NOTE)
        put(p, "front", "X", "FX1", 0.0, 2600.0, 2100.0, 2600.0, "born" to "wish", "life" to "wish", "lifeAt" to "2026-12-06T10:30:00+05:30", "lifeAs" to "client", "cat" to "carpentry", "note" to OWN_NOTE)
        put(p, "front", "CRP", "FCRP1", 1200.0, 2300.0, 0.0, 750.0, "born" to "wish", "life" to "vrev", "lifeAs" to "staff", "sub" to "kbase", "tied" to "id-FD1", "quad" to QUAD, "act" to "replace", "why" to WHY, "locked" to true, "note" to OFFICE_NOTE, "vis" to "office", "later" to mapOf("by" to "v70"))
        put(p, "front", "E", "FE9", 325.0, 375.0, 325.0, 375.0, "born" to "vadd", "life" to "vadd", "lifeAs" to "vendor", "note" to VADD_NOTE)
        put(p, "front", "E", "FE8", 525.0, 575.0, 325.0, 375.0, "born" to "vadd", "life" to "cok", "note" to VADD_OFFICE, "vis" to "office")
        put(p, "front", "NOTE", "FNOTE1", 1000.0, 1050.0, 1000.0, 1050.0, "born" to "wish", "note" to NOTE_MARK)
        put(p, "front", "W", "FW9", 1500.0, 2000.0, 900.0, 2100.0, "born" to "later", "note" to LATER_NOTE)
        put(p, "front", "W", "FW7", 1500.0, 2000.0, 900.0, 2100.0, "born" to "wish", "note" to SHOWN_NOTE, "vis" to "everyone")
        put(p, "right", "X", "RX1", 200.0, 1200.0, 0.0, 2100.0, "born" to "wish")
        put(p, "ceil", "E", "CE1", 1725.0, 1775.0, 725.0, 775.0, "born" to "vadd")
        put(p, "floor", "S", "GS1", 889.0, 1789.0, 150.0, 450.0, "note" to SURVEY_OFFICE, "vis" to "office")
        for (y in listOf(200.0, 400.0, 600.0)) p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, y), doubleArrayOf(900.0, y)), "m${y.toInt()}")
        for (y in listOf(500.0, 700.0)) p.addChain("front", "x", listOf(doubleArrayOf(0.0, y), doubleArrayOf(900.0, y)), listOf(null, null), "k${y.toInt()}")
        val sf = p.surface("front")
        sf.meas[0].extra = mapOf("note" to LINE_SHOWN)
        sf.meas[1].extra = mapOf("born" to "wish", "cat" to "carpentry", "note" to LINE_NOTE, "locked" to true)
        sf.meas[2].extra = mapOf("born" to "vadd", "note" to LINE_NOTE)
        sf.chains[1].extra = mapOf("born" to "wish", "note" to LINE_NOTE)
        sf.extra = mapOf("lock" to true, "answers" to listOf(
            answer("a1", "id-FX1", "agree", ""), answer("a2", "id-FCRP1", "change", ANS_NOTE), answer("a3", "id-FD1", "cannot", ANS_SURVEYED),
            answer("a4", sf.meas[1].id, "agree", ""), answer("a5", "id-FE9", "agree", ""), "not an answer", mapOf("on" to "id-FX1", "ans" to 7)))
        p.actual["FD1.w"] = 898.0; p.actual["FX1.w"] = 2611.0; p.actual["FCRP1.bottom"] = 1133.0; p.actual["FCRP1.w"] = 1166.0; p.actual["FE9.cs"] = 477.0
        p.actual[SurveyMeas.key(sf.meas[0])!!] = 801.6
        p.actual[SurveyMeas.key(sf.meas[1])!!] = 7777.0
        for (s in SET) SurveyPrep.SLOTS.forEach { p.surface(s).set[it] = true }
        return p
    }

    private fun file(doc: String, p: SurveyPrep.Prep = home(), r: RoomExport.Room = room(), on: Collection<String> = SurfaceOrder.DISPLAY.toList(), trade: String? = null) =
        RoomExport.file(doc, p, r, on, trade, textW)

    private fun words(m: RoomExport.Made): List<String> = m.pages.flatMap { it.runs }.map { it.s }

    /** A page as it reads: line by line, left to right. */
    private fun read(pg: RoomExport.Page): String = pg.runs.sortedWith(compareBy<RoomExport.Run>({ it.y }, { it.x })).joinToString(" ") { it.s }
    private fun text(m: RoomExport.Made): String = m.pages.joinToString(" ") { read(it) }

    /** A surface's page and the pages its list ran on to. */
    private fun pages(m: RoomExport.Made, tag: String) = m.pages.filter { it.tag == tag || it.tag.startsWith("$tag-") }

    private fun head(pg: RoomExport.Page): String = pg.runs.first { it.y == 52.0 }.s
    private fun under(pg: RoomExport.Page): String? = pg.runs.firstOrNull { it.y == 70.0 && it.size == 12.0 }?.s
    private fun lead(pg: RoomExport.Page): String? = pg.runs.firstOrNull { it.y == 48.0 }?.s
    private fun state(pg: RoomExport.Page): String = pg.runs.first { it.y == 70.0 && it.size == 10.0 }.s
    /** A page's foot, its lines joined by a space: everything below 784, where no other word stands. */
    private fun foot(pg: RoomExport.Page): String = pg.runs.filter { it.y > 784.0 }.sortedBy { it.y }.joinToString(" ") { it.s }

    /** A cell's lines joined back: by a space, but whole where a word -- an id -- was cut just after its hyphen (§36). */
    private fun joined(lines: List<String>): String = lines.fold("") { s, l -> if (s.isEmpty()) l else if (s.endsWith("-")) s + l else "$s $l" }

    /**
     * The bold cells of a page that start a line -- a row's id (10 pt) or a Line's code, a heading, a heading row's id or
     * name, a client's number (12 pt) -- at [x], or anywhere when null; each with its text, an id cut onto the next lines
     * after its hyphens joined back whole.
     */
    private fun cells(pg: RoomExport.Page, x: Double? = 36.0): List<Pair<RoomExport.Run, String>> {
        val bold = pg.runs.filter { (x == null || it.x == x) && it.bold && (it.size == 12.0 || it.size == 10.0) }
        fun below(r: RoomExport.Run) = bold.firstOrNull { it.x == r.x && it.size == r.size && it.y == r.y + 16.0 }
        val tails = bold.filter { c -> bold.any { it.x == c.x && it.size == c.size && it.y == c.y - 16.0 && it.s.endsWith("-") } }
        return bold.filter { c -> tails.none { it === c } }.sortedWith(compareBy<RoomExport.Run>({ it.y }, { it.x })).map { r ->
            r to joined(generateSequence(r) { c -> if (c.s.endsWith("-")) below(c) else null }.map { it.s }.toList())
        }
    }

    /** The first cell of every row, and every heading, down the pages: the ids, codes, numbers and headings at the left edge. */
    private fun firsts(pages: List<RoomExport.Page>): List<String> = pages.flatMap { pg -> cells(pg).map { it.second } }

    /** A page's column heads, table by table, left to right. */
    private fun heads(pg: RoomExport.Page): List<String> = pg.runs.filter { it.size == 9.5 }.sortedWith(compareBy<RoomExport.Run>({ it.y }, { it.x })).map { it.s }

    /**
     * The row whose bold cell -- its first, or a client's heading row's id -- is [first], cell by cell under its table's
     * column heads; a cell's lines joined by a space, an id's joined back whole.
     */
    private fun rowOf(pages: List<RoomExport.Page>, first: String): List<String> {
        for (pg in pages) {
            val lead = cells(pg, null).firstOrNull { it.second == first }?.first ?: continue
            val end = pg.rules.filter { it.y0 == it.y1 && it.y0 > lead.y }.minOf { it.y0 }
            val headY = pg.runs.filter { it.size == 9.5 && it.y < lead.y }.maxOf { it.y }
            val xs = pg.runs.filter { it.size == 9.5 && it.y == headY }.map { it.x }.sorted()
            return xs.map { x -> joined(pg.runs.filter { it.x == x && it.y >= lead.y && it.y < end }.sortedBy { it.y }.map { it.s }) }
        }
        throw AssertionError("no row $first")
    }

    /** The ids the fixture's room [p] prints (DESIGN-imagemeter §36), by a mark's code on [s]. */
    private fun id(p: SurveyPrep.Prep, s: String, code: String): String = MarkIds.of(p, CODE).getValue(mk(p, s, code).id)
    private fun idOf(p: SurveyPrep.Prep, recordId: String): String = MarkIds.of(p, CODE).getValue(recordId)

    private fun mk(p: SurveyPrep.Prep, s: String, code: String) = p.surface(s).marks.first { it.code == code }
    private fun named(p: SurveyPrep.Prep, s: String, code: String) = MarkTypes.displayName(Tx.EN, s, mk(p, s, code))
    private fun trade(id: String?) = id?.let { " " + Trades.name(Tx.EN, it) } ?: ""

    /** What a vendor's row says a mark is: its name as the app's lists have it, then its trade. */
    private fun what(p: SurveyPrep.Prep, s: String, code: String) = named(p, s, code) + trade(Trades.of(s, mk(p, s, code)))

    private fun strings(v: Any?): List<String> = when (v) {
        is String -> listOf(v)
        is Map<*, *> -> v.entries.flatMap { strings(it.key) + strings(it.value) }
        is Iterable<*> -> v.flatMap { strings(it) }
        else -> emptyList()
    }

    // ------------------------------------------------------------------ who, what it is called, what is asked

    @Test fun `All is every document that can be made, each with the surfaces its own choice starts with -- and never a fifth document`() {
        // not a document: the four stay the four, and no file, name or audience is of "all"
        assertTrue(RoomExport.ALL !in RoomExport.DOCS)
        assertFailsWith<IllegalArgumentException> { RoomExport.audience(RoomExport.ALL) }
        assertFailsWith<IllegalArgumentException> { RoomExport.name(RoomExport.ALL, room(), null) }
        assertFailsWith<IllegalArgumentException> { RoomExport.file(RoomExport.ALL, home(), room(), SET, null, textW) }
        // a frozen room with an estimate number: all four, in the documents' own order, each on its own surfaces
        val p = home()
        val all = RoomExport.allOf(p, frozen, 3, null, L, W, H)
        assertEquals(RoomExport.DOCS, all.map { it.first })
        // ...the surfaces its single choice opens with, so each file is the file that choice makes
        for ((d, on) in all) assertEquals(RoomExport.byDefault(d, p, null, L, W, H), on, d)
        // the right wall holds a wish and nothing surveyed, the floor a surveyed mark and no wish: each file its own walls
        assertEquals(listOf("front", "floor"), all.first { it.first == RoomExport.MARK }.second)
        assertEquals(listOf("front", "right"), all.first { it.first == RoomExport.CLIENT }.second)
        // an open room, and a room whose project has no estimate number: the scope of an estimate is left out
        val thawed = RoomFreeze.Freeze(2, false, 3, "2026-12-06T05:00:00.000Z", "pm-x", "", "", "")
        assertEquals(listOf("mark", "client", "vendor"), RoomExport.allOf(p, thawed, 3, null, L, W, H).map { it.first })
        assertEquals(listOf("mark", "client", "vendor"), RoomExport.allOf(p, frozen, 0, null, L, W, H).map { it.first })
        assertEquals(listOf("mark", "client", "vendor"), RoomExport.allOf(p, RoomFreeze.NONE, 0, null, L, W, H).map { it.first })
        // a room with a surveyed mark and no wish: the client's and the vendor's files have nothing in them and are left out
        val bare = SurveyPrep.fresh(L, W, H)
        put(bare, "front", "D", "FD1", 100.0, 1000.0, 0.0, 2100.0)
        SurveyPrep.SLOTS.forEach { bare.surface("front").set[it] = true }
        assertEquals(listOf("mark" to listOf("front")), RoomExport.allOf(bare, RoomFreeze.NONE, 0, null, L, W, H))
        // ...frozen, the scope of its estimate is in whatever the surfaces, as its own Preview is
        assertEquals(listOf("mark" to listOf("front"), "estimate" to emptyList()), RoomExport.allOf(bare, frozen, 3, null, L, W, H))
        // nothing set: nothing to write while the room is open
        assertEquals(emptyList(), RoomExport.allOf(SurveyPrep.fresh(L, W, H), RoomFreeze.NONE, 0, null, L, W, H))
    }

    @Test fun `the four documents are for the saved pictures audience, the client and the vendor and never for the office`() {
        assertEquals(listOf("mark", "client", "vendor", "estimate"), RoomExport.DOCS)
        assertEquals(SheetMarks.Audience.OTHERS, RoomExport.audience(RoomExport.MARK))
        assertEquals(SheetMarks.Audience.CLIENT, RoomExport.audience(RoomExport.CLIENT))
        assertEquals(SheetMarks.Audience.VENDOR, RoomExport.audience(RoomExport.VENDOR))
        assertEquals(SheetMarks.Audience.VENDOR, RoomExport.audience(RoomExport.ESTIMATE))
        for (d in RoomExport.DOCS) assertTrue(RoomExport.audience(d) != SheetMarks.Audience.OFFICE, d)
        assertFailsWith<IllegalArgumentException> { RoomExport.audience("office") }
        assertFailsWith<IllegalArgumentException> { RoomExport.name("office", room(), null) }
        assertFailsWith<IllegalArgumentException> { RoomExport.file("office", home(), room(), SET, null, textW) }
    }

    @Test fun `a photo is drawn as its layer is seen and the room as surveyed as a saved picture`() {
        assertNull(RoomExport.look(RoomExport.MARK, true))
        assertNull(RoomExport.look(RoomExport.MARK, false))
        for (frozen in listOf(true, false)) {
            val c = assertNotNull(RoomExport.look(RoomExport.CLIENT, frozen))
            assertEquals(Layers.WISH, c.view); assertEquals(frozen, c.frozen)
            // the client's file alone is drawn strong (Amit, 18 Dec 2026: "client wish list is very dim on export";
            // DESIGN-imagemeter §37)
            assertTrue(c.strong)
            for (d in listOf(RoomExport.VENDOR, RoomExport.ESTIMATE)) {
                val v = assertNotNull(RoomExport.look(d, frozen))
                assertEquals(Layers.VENDOR, v.view); assertEquals(frozen, v.frozen)
                assertFalse(v.strong)
            }
        }
    }

    @Test fun `the scope of an estimate is offered only while the room is frozen under an estimate number`() {
        val open = RoomFreeze.NONE
        val thawed = RoomFreeze.Freeze(2, false, 3, "2026-12-06T05:00:00.000Z", "pm-x", "", "", "")
        assertTrue(RoomExport.canMake(RoomExport.ESTIMATE, frozen, 3))
        assertFalse(RoomExport.canMake(RoomExport.ESTIMATE, frozen, 0))
        assertFalse(RoomExport.canMake(RoomExport.ESTIMATE, open, 3))
        assertFalse(RoomExport.canMake(RoomExport.ESTIMATE, thawed, 3), "a room unfrozen again is not the scope of an estimate")
        for (d in listOf(RoomExport.MARK, RoomExport.CLIENT, RoomExport.VENDOR)) for (f in listOf(frozen, open, thawed)) assertTrue(RoomExport.canMake(d, f, 0), d)
        for (r in listOf(room(open, 3), room(frozen, 0), room(thawed, 3))) {
            assertFailsWith<IllegalArgumentException> { RoomExport.file(RoomExport.ESTIMATE, home(), r, SET, null, textW) }
        }
    }

    @Test fun `a file is named by the initials, the room, the project and the document`() {
        val open = room(RoomFreeze.NONE, 0)
        val thawed = room(RoomFreeze.Freeze(2, false, 3, "2026-12-06T05:00:00.000Z", "pm-x", "", "", ""), 3)
        assertEquals("CA_BED_f4b_mark", RoomExport.name(RoomExport.MARK, room(), null))
        assertEquals("CA_BED_f4b_mark", RoomExport.name(RoomExport.MARK, open, null))
        // moved, DESIGN-imagemeter §37: every file can be of one trade, and its name says which (a trade was the vendor review's alone)
        assertEquals("CA_BED_f4b_mark_carpentry", RoomExport.name(RoomExport.MARK, room(), "carpentry"))
        assertEquals("CA_BED_f4b_wish-list_carpentry_E3", RoomExport.name(RoomExport.CLIENT, room(), "carpentry"))
        assertEquals("CA_BED_f4b_wish-list_carpentry", RoomExport.name(RoomExport.CLIENT, open, "carpentry"))
        assertEquals("CA_BED_f4b_estimate-scope_carpentry_E3", RoomExport.name(RoomExport.ESTIMATE, room(), "carpentry"))
        assertEquals("CA_BED_f4b_wish-list_E3", RoomExport.name(RoomExport.CLIENT, room(), null))
        assertEquals("CA_BED_f4b_wish-list", RoomExport.name(RoomExport.CLIENT, open, null))
        assertEquals("CA_BED_f4b_wish-list", RoomExport.name(RoomExport.CLIENT, room(frozen, 0), null))
        assertEquals("CA_BED_f4b_wish-list", RoomExport.name(RoomExport.CLIENT, thawed, null), "an open room is under no estimate")
        assertEquals("CA_BED_f4b_vendor-review_R2", RoomExport.name(RoomExport.VENDOR, room(), null))
        assertEquals("CA_BED_f4b_vendor-review", RoomExport.name(RoomExport.VENDOR, open, null))
        assertEquals("CA_BED_f4b_vendor-review", RoomExport.name(RoomExport.VENDOR, thawed, null), "an open room is no revision")
        assertEquals("CA_BED_f4b_vendor-review_carpentry_R2", RoomExport.name(RoomExport.VENDOR, room(), "carpentry"))
        assertEquals("CA_BED_f4b_estimate-scope_E3", RoomExport.name(RoomExport.ESTIMATE, room(), null))
        for (d in RoomExport.DOCS) assertFalse(RoomExport.name(d, room(), null).contains("pm-x"), d)
    }

    @Test fun `a name leaves out what is blank and never holds a path`() {
        fun r(initials: String?, project: String?, title: String) = RoomExport.Room(initials, project, title, "2026-12-02", L, W, H, frozen, 3, "B", 0)
        assertEquals("BED_mark", RoomExport.name(RoomExport.MARK, r(null, null, "BED · Bedroom"), null))
        assertEquals("BED_f4b_mark", RoomExport.name(RoomExport.MARK, r(" ", "f4b", "BED · Bedroom"), null))
        assertEquals("CA_room_f4b_mark", RoomExport.name(RoomExport.MARK, r("CA", "f4b", " · Bedroom"), null))
        for (d in RoomExport.DOCS) {
            val n = RoomExport.name(d, r("C/A", "..\\f4b", "BE/D · Bed room"), "car/pentry")
            assertFalse(n.contains('/') || n.contains('\\'), n)
        }
        val m = file(RoomExport.MARK)
        assertEquals("CA_BED_f4b_mark_front", RoomExport.pictureName(m, m.pages[0]))
    }

    @Test fun `the sheet is told which surfaces are set, what each holds and which trades are in the room`() {
        val p = home()
        assertTrue(RoomExport.isSet(p, "front", L, W, H))
        assertFalse(RoomExport.isSet(p, "back", L, W, H))
        assertEquals(listOf("left", "back", "ceil"), RoomExport.leftOut(p, L, W, H), "the one order")
        fun n(doc: String, trade: String? = null) = RoomExport.counts(doc, p, trade)
        assertEquals(listOf("front", "right", "left", "back", "floor", "ceil"), n(RoomExport.MARK).keys.toList(), "the one order")
        assertEquals(listOf(2, 0, 0, 0, 1, 0), n(RoomExport.MARK).values.toList(), "the door and the surveyed Line; the floor's mark")
        // moved, DESIGN-imagemeter §37: the vendor's suggestions are in the client's file after the wishes (Amit, 18 Dec 2026: "Yes, after the wishes")
        assertEquals(listOf(8, 1, 0, 0, 0, 1), n(RoomExport.CLIENT).values.toList(), "the wishes and the vendor's suggestions")
        assertEquals(listOf(8, 1, 0, 0, 0, 1), n(RoomExport.VENDOR).values.toList(), "the wishes and the vendor's marks")
        assertEquals(n(RoomExport.VENDOR), n(RoomExport.ESTIMATE))
        // moved, DESIGN-imagemeter §37: a trade narrows every document's count (it was the vendor review's alone)
        assertEquals(listOf(3, 0, 0, 0, 0, 0), n(RoomExport.CLIENT, Trades.CARPENTRY).values.toList(), "FX1 and FCRP1, the carpentry Line")
        assertEquals(listOf(2, 0, 0, 0, 0, 1), n(RoomExport.CLIENT, Trades.ELECTRICAL).values.toList(), "the vendor's two points, and the ceiling's")
        assertEquals(listOf(1, 0, 0, 0, 0, 0), n(RoomExport.MARK, Trades.DOORS_WINDOWS).values.toList(), "the door alone")
        assertEquals(listOf(0, 0, 0, 0, 1, 0), n(RoomExport.MARK, Trades.CIVIL).values.toList(), "the floor's step")
        assertEquals(listOf(3, 0, 0, 0, 0, 0), n(RoomExport.ESTIMATE, Trades.CARPENTRY).values.toList())
        assertEquals(listOf("front", "floor"), RoomExport.byDefault(RoomExport.MARK, p, null, L, W, H))
        assertEquals(listOf("front", "right"), RoomExport.byDefault(RoomExport.CLIENT, p, null, L, W, H))
        assertEquals(listOf("front", "right"), RoomExport.byDefault(RoomExport.VENDOR, p, null, L, W, H), "the ceiling's four lines are not set")
        assertEquals(listOf("front"), RoomExport.byDefault(RoomExport.CLIENT, p, Trades.CARPENTRY, L, W, H), "a surface without the trade starts left out")
        assertEquals(listOf("floor"), RoomExport.byDefault(RoomExport.MARK, p, Trades.CIVIL, L, W, H))
        // moved, DESIGN-imagemeter §37: the trades marked in the room FOR THE DOCUMENT picked, every document's under All
        val trades = RoomExport.trades(RoomExport.VENDOR, p)
        assertEquals(Trades.IDS.filter { it in trades }, trades, "in the trades' own order")
        assertTrue(Trades.of("front", mk(p, "front", "FX1")) in trades)
        assertTrue(Trades.of("front", mk(p, "front", "FE9")) in trades)
        assertEquals(listOf(Trades.DOORS_WINDOWS, Trades.ELECTRICAL, Trades.CARPENTRY, Trades.GENERAL), trades)
        assertEquals(trades, RoomExport.trades(RoomExport.CLIENT, p), "the suggestions' trades are the client's too")
        assertEquals(listOf(Trades.CIVIL, Trades.DOORS_WINDOWS, Trades.GENERAL), RoomExport.trades(RoomExport.MARK, p), "the surveyed marks' and Lines' alone")
        assertEquals(listOf(Trades.CIVIL, Trades.DOORS_WINDOWS, Trades.ELECTRICAL, Trades.CARPENTRY, Trades.GENERAL), RoomExport.trades(RoomExport.ALL, p))
        for (d in RoomExport.DOCS + RoomExport.ALL) assertTrue(RoomExport.trades(d, SurveyPrep.fresh(L, W, H)).isEmpty(), d)
    }

    @Test fun `a file has its surfaces in the one order whatever order they were asked in and leaves out one that is not set`() {
        for (d in RoomExport.DOCS) {
            val m = file(d, on = listOf("ceil", "floor", "back", "right", "front"))
            assertEquals(listOf("front", "right", "floor"), m.pages.map { it.tag.substringBefore("-") }.filter { it != RoomExport.SCOPE }.distinct(), d)
            m.pages.forEachIndexed { i, pg -> assertTrue(state(pg).endsWith("page ${i + 1} of ${m.pages.size}"), d + ": " + state(pg)) }
        }
        val one = file(RoomExport.MARK, on = listOf("floor"))
        assertEquals(listOf("floor"), one.pages.map { it.tag })
        assertTrue(file(RoomExport.MARK, on = emptyList()).pages.isEmpty())
        assertTrue(file(RoomExport.CLIENT, on = listOf("back")).pages.isEmpty(), "a surface that is not set has no page")
        assertEquals(listOf(RoomExport.SCOPE), file(RoomExport.ESTIMATE, on = emptyList()).pages.map { it.tag.substringBefore("-") }.distinct())
    }

    // ------------------------------------------------------------------ Mark: the room as surveyed

    @Test fun `the Mark file lists the surveyed marks by their ids, each size in its own column, a blank where none was read and a dash where none is asked`() {
        val p = home()
        val m = file(RoomExport.MARK, p)
        assertEquals("CA_BED_f4b_mark", m.name)
        assertEquals(listOf("front", "right", "floor"), m.pages.map { it.tag })
        val front = m.pages[0]
        val slot = assertNotNull(front.photo)
        assertEquals("front", slot.surface)
        assertEquals(listOf(36.0, 92.0, 523.0, 340.0), listOf(slot.x, slot.y, slot.w, slot.h))
        assertEquals("Mark · Bedroom", head(front))
        assertEquals("B-FR-1 · Front wall · 2678 × 2677 mm", under(front), "the face by its id, its name and its size as measured (§36)")
        assertEquals("CA · f4b", lead(front))
        assertEquals("Captured " + SurveyExport.drawn(LocalDate.of(2026, 12, 2)) + " · page 1 of 3", state(front))
        assertEquals("Sizes in mm, as measured on site. Blank = not measured. – = does not apply.", foot(front))
        assertEquals(listOf("Id", "What", "Width", "Height", "Depth", "From corner", "From floor / ceiling", "Code", "What", "Measurement", "Reading", "Trade", "Note"), heads(front))
        val door = id(p, "front", "FD1")
        assertEquals("DOOR-1-B-FR-1", door, "its type's word, its count on the face, the face's id")
        assertEquals(listOf(door, what(p, "front", "FD1") + " “opens inward, doornote”", "898", "", "reveal depth", "from left corner", "–"), rowOf(listOf(front), door),
            "the type, its trade and its own note; the width read; the height blank, its name the head's; a figure asked and unread blank with its name under it; a dash where nothing is asked")
        val line = p.surface("front").meas[0]
        assertEquals(listOf(line.code, SurveyMeas.typeName(Tx.EN, line), "length", "802", Trades.name(Tx.EN, Trades.of("front", line)), "“skirting to be replaced, surveyline”"), rowOf(listOf(front), line.code),
            "a surveyed Line keeps its code: the ids are the marks' and the wish round's")
        assertEquals(listOf(door, line.code), firsts(listOf(front)), "no wish, no vendor's mark, no Note, no chain")
        assertEquals("B-RT-2 · Right wall · 3319 × 2677 mm", under(m.pages[1]))
        assertTrue(read(m.pages[1]).contains("No surveyed mark on this surface."))
        val floor = m.pages[2]
        assertEquals("B-FL-5 · Floor · 2678 × 3319 mm", under(floor), "the faces counted in the one order, front to ceiling")
        val step = id(p, "floor", "GS1")
        assertEquals("STEP-1-B-FL-5", step)
        assertEquals(listOf(step), firsts(listOf(floor)))
        assertEquals(listOf("Id", "What", "Width", "Depth", "Height / drop", "From side wall", "From front / back"), heads(floor), "a floor has the plan's heads")
        assertEquals(listOf(step, what(p, "floor", "GS1"), "width, left– right", "depth, front– back", "height", "from left wall", "from back wall"), rowOf(listOf(floor), step),
            "nothing read: every figure blank with its name under it; an Office only note is not printed")
        val gs = floor.runs.first { it.x == 36.0 && it.s == step }
        val width = floor.runs.first { it.size == 9.5 && it.s == "Width" }.x
        assertEquals(listOf("width," to gs.y + 16.0, "left–" to gs.y + 32.0, "right" to gs.y + 48.0), floor.runs.filter { it.x == width && it.y >= gs.y }.map { it.s to it.y },
            "the blank keeps its line and its name stands under it, cut after its dash")
        assertFalse("FD1" in words(m) || "GS1" in words(m), "a mark's record code is not printed: its id is")
        assertEquals(text(m), text(file(RoomExport.MARK, p, room(RoomFreeze.NONE, 0))), "the room as surveyed is the same file, frozen or open")
        for (d in RoomExport.DOCS) for (n in listOf("doornote", "surveyline")) assertEquals(d == RoomExport.MARK, text(file(d, p)).contains(n), "$d: $n")
    }

    @Test fun `a four-corner mark's sides stand under Width and Height and its diagonal under Depth, each by its name`() {
        val p = home()
        put(p, "front", "W", "FW2", 300.0, 900.0, 900.0, 2000.0, "quad" to listOf(listOf(0.0, 0.0), listOf(1.0, 0.2), listOf(0.8, 1.0), listOf(0.2, 1.0)))
        p.actual["FW2.bottom"] = 612.0
        val m = file(RoomExport.MARK, p)
        val fw2 = id(p, "front", "FW2")
        assertEquals("WINDOW-1-B-FR-1", fw2, "the face's first surveyed window: the wish round's windows are counted after the room as surveyed")
        assertEquals(listOf(fw2, what(p, "front", "FW2"), "612 bottom side top side", "right side left side", "diagonal, bottom-left to top-right reveal depth",
            "from left corner, to its nearest corner", "sill, from floor, to its nearest corner"), rowOf(pages(m, "front"), fw2))
        assertFalse(text(m).contains("≈"))
    }

    /**
     * A FIGURE UNDER 300 MM IS PRINTED (DESIGN-imagemeter §37): a file prints any reading above 0, as the keypad takes
     * it -- before, it printed only the room size's 300 to 30000 mm, and a door's reveal of 150 went blank.
     */
    @Test fun `a reading under 300 mm is printed -- any figure above 0 is a reading, the room size's range is not a figure's`() {
        val p = home()
        p.actual["FD1.p"] = 150.0
        val door = id(p, "front", "FD1")
        assertEquals("150 reveal depth", rowOf(pages(file(RoomExport.MARK, p), "front"), door)[4])
        p.actual["FD1.p"] = 0.0
        assertEquals("reveal depth", rowOf(pages(file(RoomExport.MARK, p), "front"), door)[4], "0 is no reading: blank, its name under it")
    }

    @Test fun `the Mark photo holds the room as surveyed and none of the wish round's Lines and chains`() {
        val p = home()
        val q = RoomExport.photoPrep(RoomExport.MARK, p, room(), SET, null)
        val sf = q.surface("front")
        assertEquals(listOf("FD1"), sf.marks.map { it.code })
        assertEquals(listOf(p.surface("front").meas[0].id), sf.meas.map { it.id })
        assertEquals(listOf(p.surface("front").chains[0].id), sf.chains.map { it.id })
        assertTrue(q.surface("right").marks.isEmpty()); assertTrue(q.surface("ceil").marks.isEmpty())
        assertEquals(listOf("GS1"), q.surface("floor").marks.map { it.code })
        assertEquals(3, p.surface("front").meas.size, "the room itself is not touched")
    }

    @Test fun `a face squared from a reference prints no size and a capture's day is printed as it was read`() {
        val p = home()
        val laser = assertNotNull(SurveyPrep.laserFrame("front", p, L, W, H))
        val q = listOf(doubleArrayOf(900.0, 400.0), doubleArrayOf(1900.0, 400.0), doubleArrayOf(1900.0, 1600.0), doubleArrayOf(900.0, 1600.0)).map { SurveyPrep.apply(laser.m2p, it) }
        p.surface("front").extra = SurveyPrep.withKey(p.surface("front").extra, SurveyRef.KEY,
            linkedMapOf<String, Any?>("on" to true, "q" to q.map { listOf(it[0], it[1]) }, "w" to 900.0, "h" to 1080.0))
        assertNotNull(assertNotNull(SurveyPrep.frameOf("front", p, L, W, H)).ref, "the face is squared by its reference")
        for (d in listOf(RoomExport.MARK, RoomExport.VENDOR)) assertEquals("B-FR-1 · Front wall", under(file(d, p).pages[0]), d)
        fun r(captured: String) = RoomExport.Room("CA", "f4b", "BED · Bedroom", captured, L, W, H, frozen, 3, "B", 0)
        val stamped = file(RoomExport.MARK, r = r("2026-12-02T09:15:00+05:30"), on = listOf("floor"))
        assertEquals("Captured " + SurveyExport.drawn(LocalDate.of(2026, 12, 2)) + " · page 1 of 1", state(stamped.pages[0]))
        assertEquals("Captured soon · page 1 of 1", state(file(RoomExport.MARK, r = r("soon"), on = listOf("floor")).pages[0]))
    }

    // ------------------------------------------------------------------ Vendor review

    @Test fun `the vendor review lists the wishes by their ids under what each is tied to, with the client's note and the answer, and the vendor's marks last`() {
        val p = home()
        val sf = p.surface("front")
        val wishLine = sf.meas[1]; val vendorLine = sf.meas[2]; val wishChain = sf.chains[1]
        val m = file(RoomExport.VENDOR, p)
        assertEquals("CA_BED_f4b_vendor-review_R2", m.name)
        assertEquals(listOf("front", "right", "floor"), m.pages.map { it.tag.substringBefore("-") }.distinct())
        val front = pages(m, "front")
        assertEquals("Vendor review · Bedroom", head(front[0]))
        assertEquals("B-FR-1 · Front wall · 2678 × 2677 mm", under(front[0]))
        assertEquals("All trades · CA · f4b", lead(front[0]))
        assertEquals("R2 · $day · page 1 of ${m.pages.size}", state(front[0]))
        assertEquals(VENDOR_FOOT, foot(front[0]))
        val fx1 = id(p, "front", "FX1"); val fw7 = id(p, "front", "FW7"); val fcrp1 = id(p, "front", "FCRP1"); val door = id(p, "front", "FD1")
        val fe9 = id(p, "front", "FE9"); val fe8 = id(p, "front", "FE8"); val rx1 = id(p, "right", "RX1")
        val line = idOf(p, wishLine.id); val vline = idOf(p, vendorLine.id); val chain = idOf(p, wishChain.id)
        assertEquals(listOf("OTHER-1-B-FR-1", "WINDOW-2-B-FR-1", "CARPENTRY-UNIT-1-B-FR-1", "DOOR-1-B-FR-1", "ELECTRIC-POINT-1-B-FR-1", "ELECTRIC-POINT-2-B-FR-1",
            "LINE-1-B-FR-1", "LINE-2-B-FR-1", "CHAIN-1-B-FR-1", "OTHER-1-B-RT-2"), listOf(fx1, fw7, fcrp1, door, fe9, fe8, line, vline, chain, rx1),
            "its type's word, its count on its face, the face's id: the later build's window is WINDOW-1, in no file")
        val added = "Added by the vendor"
        assertEquals(listOf("B-FR-1", fx1, fw7, line, chain, door, fcrp1, added, fe9, fe8, vline), firsts(front),
            "the wishes on the wall itself first, then each surveyed thing with a wish tied to it, the vendor's own marks last")
        assertEquals(listOf(door, fcrp1, added, fe9, fe8, vline), firsts(listOf(front[1])), "a heading runs on with the row under it")
        val agree = Layers.answerWord(Tx.EN, "agree")
        assertEquals(listOf("B-FR-1", "Front wall", "2678", "2677", "", "", ""), rowOf(front, "B-FR-1"), "the wall's heading: its id, its name, its size as measured")
        assertEquals(listOf(fx1, what(p, "front", "FX1"), WISHED, "", "", "“$OWN_NOTE”", agree), rowOf(front, fx1),
            "its own size under Width, its height not given blank; the client's own note is the vendor's to read (§36)")
        assertEquals(listOf(fw7, what(p, "front", "FW7"), "", "", "", "", "Not reviewed"), rowOf(front, fw7), "a note with a vis key is not the client's note")
        assertEquals(listOf(line, SurveyMeas.typeName(Tx.EN, wishLine) + trade(Trades.of("front", wishLine)), "", "", "", "", agree), rowOf(front, line))
        assertEquals(listOf(chain, SurveyChain.listName(Tx.EN, "front", wishChain, false), "", "", "", "", "Not reviewed"), rowOf(front, chain), "a chain has no trade")
        assertEquals(listOf(door, named(p, "front", "FD1"), "898", "", "", "", ""), rowOf(front, door),
            "what a wish is tied to heads its group: its id, its name and the size it was read at, once")
        assertEquals(listOf(fcrp1, what(p, "front", "FCRP1"), QUAD_SIZE, "", "", "", Layers.answerWord(Tx.EN, "change") + " “" + ANS_NOTE + "”"), rowOf(front, fcrp1),
            "a four-corner wish's own size is its SIDES (§34), never its box's; an Office only note is not the client's note")
        assertEquals(listOf(fe9, what(p, "front", "FE9"), "", "", "", "", "“$VADD_NOTE”"), rowOf(front, fe9), "a suggested point asks no size of its own (§37 choice 7); its own note where the answer stands")
        assertEquals(listOf(fe8, what(p, "front", "FE8"), "", "", "", "", ""), rowOf(front, fe8))
        assertEquals(listOf(vline, SurveyMeas.typeName(Tx.EN, vendorLine) + trade(Trades.of("front", vendorLine)), "", "", "", "", ""), rowOf(front, vline))
        val right = pages(m, "right")
        assertEquals(listOf("B-RT-2", rx1), firsts(right))
        assertEquals(listOf("B-RT-2", "Right wall", "3319", "2677", "", "", ""), rowOf(right, "B-RT-2"))
        assertEquals(listOf(rx1, what(p, "right", "RX1"), "", "", "", "", "Not reviewed"), rowOf(right, rx1))
        assertTrue(read(pages(m, "floor")[0]).contains("Nothing for the vendor on this surface."))
        for (c in listOf("FD1", "FX1", "FCRP1", "FE9", "FE8", "FW7", "RX1", wishLine.code, vendorLine.code, wishChain.code)) assertFalse(c in words(m), "$c: a record's code is not printed, its id is")
        assertFalse(text(m).contains("V+") || text(m).contains("Not tied") || text(m).contains("Tied to") || text(m).contains("Layer"))
        for (pg in m.pages) assertEquals(VENDOR_HEADS.takeIf { firsts(listOf(pg)).isNotEmpty() }.orEmpty(), pg.runs.filter { it.size == 9.5 }.sortedBy { it.x }.map { it.s }, pg.tag)
    }

    @Test fun `what a wish is tied to heads its group by its id and its name, with the size it was READ at and none it was not`() {
        val p = home()
        val door = id(p, "front", "FD1"); val tie = named(p, "front", "FD1")
        p.actual["FD1.h"] = 2050.0
        assertEquals(listOf(door, tie, "898", "2050", "", "", ""), rowOf(pages(file(RoomExport.VENDOR, p), "front"), door))
        p.actual.remove("FD1.w"); p.actual.remove("FD1.h")
        for ((d, tag) in listOf(RoomExport.VENDOR to "front", RoomExport.ESTIMATE to RoomExport.SCOPE)) {
            val m = file(d, p)
            assertEquals(listOf(door, tie, "", "", "", "", ""), rowOf(pages(m, tag), door), "$d: an unread size is left blank, never estimated")
            assertFalse("FD1" in words(m) || text(m).contains("≈"), d)
        }
        val c = file(RoomExport.CLIENT, home())
        assertEquals(listOf("", door, tie, "", "", "", "", ""), rowOf(pages(c, "front"), door), "the client's: its id and its name alone, read or not")
        assertFalse("FD1" in words(c) || text(c).contains("898") || text(c).contains("≈"))
        mk(p, "front", "FCRP1").extra = mapOf("born" to "wish", "tied" to "id-FW7")
        val onto = firsts(pages(file(RoomExport.VENDOR, p), "front"))
        assertEquals(listOf("B-FR-1", id(p, "front", "FX1"), id(p, "front", "FCRP1"), id(p, "front", "FW7"), idOf(p, p.surface("front").meas[1].id), idOf(p, p.surface("front").chains[1].id),
            "Added by the vendor", id(p, "front", "FE9"), id(p, "front", "FE8"), idOf(p, p.surface("front").meas[2].id)), onto,
            "a tie onto a wish is none (§34): the wish stands with those on the wall itself, and the door, with no wish tied to it, heads nothing")
    }

    @Test fun `a wish tied to its wall stands under the wall's own heading in every file, and the record's word is never printed`() {
        val p = home()
        assertTrue(Layers.tie(p, "id-FCRP1", Layers.TIE_SURFACE) && Layers.tie(p, "id-RX1", Layers.TIE_SURFACE))
        val fcrp1 = id(p, "front", "FCRP1")
        for (d in listOf(RoomExport.VENDOR, RoomExport.ESTIMATE)) {
            val m = file(d, p)
            val all = firsts(m.pages)
            assertEquals(listOf("B-FR-1", id(p, "front", "FX1"), fcrp1, id(p, "front", "FW7")), all.dropWhile { it != "B-FR-1" }.take(4), "$d: with the wishes on the wall itself, in the order they were marked")
            assertEquals(listOf("B-RT-2", id(p, "right", "RX1")), all.dropWhile { it != "B-RT-2" }.take(2), d)
            assertFalse(id(p, "front", "FD1") in all, "$d: the door has no wish tied to it now")
            assertFalse(Layers.TIE_SURFACE in text(m) || "FD1" in words(m), "$d: the record's own word is never printed")
        }
        val c = file(RoomExport.CLIENT, p)
        assertEquals(fcrp1, rowOf(pages(c, "front"), "2")[1], "the client's: numbered in the order of its group, the wall's own")
        assertFalse(Layers.TIE_SURFACE in text(c) || text(c).contains("≈"))
    }

    @Test fun `the vendor review of one trade holds that trade alone, in the list and on the photo`() {
        val p = home()
        val t = assertNotNull(Trades.of("front", mk(p, "front", "FE9")))
        val m = file(RoomExport.VENDOR, p, trade = t)
        assertEquals("CA_BED_f4b_vendor-review_" + SurveyExport.safePart(t) + "_R2", m.name)
        val front = pages(m, "front")
        assertEquals(Trades.name(Tx.EN, t) + " · CA · f4b", lead(front[0]))
        assertEquals(listOf("Added by the vendor", id(p, "front", "FE9"), id(p, "front", "FE8")), firsts(front), "no wish of the trade: no heading but the vendor's own")
        assertEquals(RoomExport.counts(RoomExport.VENDOR, p, t).getValue("front"), firsts(front).size - 1, "the rows, never a heading")
        assertFalse(id(p, "front", "FX1") in firsts(m.pages)); assertFalse(id(p, "right", "RX1") in firsts(m.pages))
        assertTrue(read(pages(m, "right")[0]).contains("Nothing for the vendor on this surface."))
        val q = RoomExport.photoPrep(RoomExport.VENDOR, p, room(), SET, t)
        assertEquals(listOf("FE9", "FE8"), q.surface("front").marks.map { it.code })
        assertTrue(q.surface("front").meas.all { Trades.of("front", it) == t })
        assertTrue(q.surface("front").chains.isEmpty(), "a chain has no trade")
        assertTrue(q.surface("right").marks.isEmpty())
        val all = RoomExport.photoPrep(RoomExport.VENDOR, p, room(), SET, null).surface("front")
        assertEquals(listOf("FX1", "FCRP1", "FE9", "FE8", "FW7"), all.marks.map { it.code })
        assertEquals(2, all.meas.size); assertEquals(1, all.chains.size)
    }

    @Test fun `an open room says where it stands and a frozen one its revision and the day in India`() {
        val open = file(RoomExport.VENDOR, r = room(RoomFreeze.NONE, 0))
        assertEquals("CA_BED_f4b_vendor-review", open.name)
        assertEquals(RoomFreeze.state(Tx.EN, RoomFreeze.NONE) + " · page 1 of ${open.pages.size}", state(open.pages[0]))
        val late = RoomFreeze.Freeze(2, true, 3, "2026-12-06T20:00:00.000Z", "pm-x", "", "", "")
        val next = SurveyExport.drawn(LocalDate.of(2026, 12, 7))
        val v = file(RoomExport.VENDOR, r = room(late, 3))
        assertEquals("R2 · $next · page 1 of ${v.pages.size}", state(v.pages[0]), "01:30 on the 7th in India")
        val c = file(RoomExport.CLIENT, r = room(late, 3))
        assertEquals("Estimate E3 · $next · page 1 of ${c.pages.size}", state(c.pages[0]))
    }

    // ------------------------------------------------------------------ Client wish list

    @Test fun `the client's wish list numbers each wish under what it is tied to, by its id, its plain name, its wished size and the vendor's review -- then the vendor's suggestions, numbered on`() {
        val p = home()
        val sf = p.surface("front")
        val wishLine = sf.meas[1]; val wishChain = sf.chains[1]; val vendorLine = sf.meas[2]
        val m = file(RoomExport.CLIENT, p)
        assertEquals("CA_BED_f4b_wish-list_E3", m.name)
        assertEquals(listOf("front", "front-2", "right", "floor"), m.pages.map { it.tag })
        val front = pages(m, "front"); val right = pages(m, "right"); val floor = pages(m, "floor")
        assertEquals("front", assertNotNull(front[0].photo).surface)
        assertEquals("Wish list · Bedroom", head(front[0]))
        assertEquals("B-FR-1 · Front wall", under(front[0]), "the face's id and its name: no size in the client's file")
        assertEquals("For the client · CA · f4b", lead(front[0]))
        assertEquals("Estimate E3 · $day · page 1 of 4", state(front[0]))
        assertEquals(CLIENT_FOOT, foot(front[0]))
        assertEquals(CLIENT_HEADS, heads(front[0]))
        assertEquals(listOf("1", "2", "3", "4"), firsts(listOf(front[0])))
        // moved, DESIGN-imagemeter §37 choice 20: the vendor's suggestions follow the wishes under "Suggested on review", numbered on
        assertEquals(listOf("5", "Suggested on review", "6", "7", "8"), firsts(listOf(front[1])))
        assertEquals(listOf("9"), firsts(right))
        val fx1 = id(p, "front", "FX1"); val fw7 = id(p, "front", "FW7"); val fcrp1 = id(p, "front", "FCRP1"); val door = id(p, "front", "FD1"); val rx1 = id(p, "right", "RX1")
        val fe9 = id(p, "front", "FE9"); val fe8 = id(p, "front", "FE8")
        val line = idOf(p, wishLine.id); val chain = idOf(p, wishChain.id); val vline = idOf(p, vendorLine.id)
        val agree = Layers.answerWord(Tx.EN, "agree")
        assertEquals(listOf("", "B-FR-1", "Front wall", "", "", "", "", ""), rowOf(front, "B-FR-1"), "the wall's heading: its id and its name, no number and no size")
        // moved, DESIGN-imagemeter §37 choice 19: the trade stands under each name in the client's table
        assertEquals(listOf("1", fx1, what(p, "front", "FX1"), WISHED, "", "", "“$OWN_NOTE”", "Reviewed: $agree"), rowOf(front, "1"),
            "the wish's own size under Width, its height not given blank")
        assertEquals(listOf("2", fw7, what(p, "front", "FW7"), "", "", "", "", "Not reviewed"), rowOf(front, "2"))
        assertEquals(listOf("3", line, SurveyMeas.typeName(Tx.EN, wishLine) + trade(Trades.of("front", wishLine)), "", "", "", "", "Reviewed: $agree"), rowOf(front, "3"))
        assertEquals(listOf("4", chain, SurveyChain.listName(Tx.EN, "front", wishChain, false), "", "", "", "", "Not reviewed"), rowOf(front, "4"), "a chain has no trade")
        assertEquals(listOf("", door, named(p, "front", "FD1"), "", "", "", "", ""), rowOf(front, door), "what a wish is tied to: its id and its name, never its measured size")
        assertEquals(listOf("5", fcrp1, "Carpentry unit · Kitchen base" + trade(Trades.of("front", mk(p, "front", "FCRP1"))), QUAD_SIZE, "", "", "",
            "Reviewed: " + Layers.answerWord(Tx.EN, "change") + " “" + ANS_NOTE + "”"), rowOf(front, "5"),
            "a four-corner wish's own size is its sides (§34), never its box's")
        // the suggestions: each its id, what it is with its trade, its own size (none asked of a suggested point, §37
        // choice 7), its own note where one may reach the client -- an Office only one never -- and "Suggested"
        assertEquals(listOf("6", fe9, what(p, "front", "FE9"), "", "", "", "“$VADD_NOTE”", "Suggested"), rowOf(front, "6"))
        assertEquals(listOf("7", fe8, what(p, "front", "FE8"), "", "", "", "", "Suggested"), rowOf(front, "7"))
        assertEquals(listOf("8", vline, SurveyMeas.typeName(Tx.EN, vendorLine) + trade(Trades.of("front", vendorLine)), "", "", "", "", "Suggested"), rowOf(front, "8"))
        assertEquals(listOf("9", rx1, what(p, "right", "RX1"), "", "", "", "", "Not reviewed"), rowOf(right, "9"))
        assertTrue(read(front[1]).contains("Wish 9 is on the Right wall, page 3."), read(front[1]))
        assertTrue(read(right[0]).contains("Wishes 1 to 8 are on the Front wall, page 1."), read(right[0]))
        assertTrue(read(floor[0]).contains("No wish on this surface."))
        assertTrue(read(floor[0]).contains("Wishes 1 to 8 are on the Front wall, page 1.") && read(floor[0]).contains("Wish 9 is on the Right wall, page 3."), read(floor[0]))
        val said = text(m)
        assertFalse(Regex("\\d mm").containsMatchIn(said) || said.contains("×") || "898" in said, "no measured size: what a wish is tied to by its id and its name alone")
        assertFalse(said.contains("R2"), "no revision number")
        for (c in listOf("FE9", "FE8", "CE1", "FD1", "FX1", "FW7", "FCRP1", "RX1", wishLine.code, wishChain.code, vendorLine.code)) assertFalse(c in words(m), "$c: a record's code is not printed, its id is")
        for (no in listOf("Added by the vendor", "Client's note", "Vendor's answer", "Layer", "Tied to", "Code", "V+"))
            assertFalse(said.contains(no), "$no: no column of the vendor's file, no vendor named, and no Tied to or Code column")
    }

    @Test fun `the client's file of an open room says Not frozen and carries no number of the room`() {
        for (r in listOf(room(RoomFreeze.NONE, 3), room(frozen, 0))) {
            val m = file(RoomExport.CLIENT, r = r)
            assertEquals("CA_BED_f4b_wish-list", m.name)
            assertEquals("Not frozen · page 1 of 4", state(m.pages[0]))
            assertFalse(text(m).contains("E3") || text(m).contains("R2"))
        }
        val two = file(RoomExport.CLIENT, on = listOf("front"))
        assertFalse(text(two).contains("Right wall"), "a surface that is not in the file is not spoken of")
        val p = home()
        put(p, "right", "X", "RX2", 200.0, 1200.0, 0.0, 2100.0, "born" to "wish")
        // moved, DESIGN-imagemeter §37 choice 20: the front's three suggestions are numbered on after its five wishes
        assertTrue(pages(file(RoomExport.CLIENT, p), "front").joinToString(" ") { read(it) }.contains("Wishes 9 and 10 are on the Right wall, page 3."))
    }

    @Test fun `the client's photo carries the wish numbers in the place of the codes and nothing else of a wish`() {
        val p = home()
        val q = RoomExport.photoPrep(RoomExport.CLIENT, p, room(), SET, null)
        val sf = q.surface("front")
        // moved, DESIGN-imagemeter §37 choice 20: the vendor's suggestions are on the client's photo too, numbered on after the wishes
        assertEquals(listOf("1" to "id-FX1", "5" to "id-FCRP1", "6" to "id-FE9", "7" to "id-FE8", "2" to "id-FW7"), sf.marks.map { it.code to it.id },
            "numbered in the list's own order -- the wall's wishes first, then those tied to the door, then the suggestions -- and kept in the room's")
        assertEquals(listOf("3" to p.surface("front").meas[1].id, "8" to p.surface("front").meas[2].id), sf.meas.map { it.code to it.id })
        assertEquals(listOf("4" to p.surface("front").chains[1].id), sf.chains.map { it.code to it.id })
        assertEquals(listOf("9"), q.surface("right").marks.map { it.code })
        for (s in q.surfaces.values) {
            assertTrue(s.extra.isEmpty(), "no answer, no reference, no lock")
            for (x in s.marks.map { it.extra } + s.meas.map { it.extra } + s.chains.map { it.extra }) assertTrue(setOf("born", "sub", "quad").containsAll(x.keys), x.keys.toString())
        }
        assertEquals(QUAD, sf.marks[1].extra["quad"], "a four-corner wish keeps its shape")
        assertTrue(q.actual.isEmpty())
        val one = RoomExport.photoPrep(RoomExport.CLIENT, p, room(), listOf("right", "ceil"), null)
        assertTrue(one.surface("front").marks.isEmpty() && one.surface("front").meas.isEmpty() && one.surface("front").chains.isEmpty(), "a surface outside the file shows nothing")
        assertEquals(listOf("1"), one.surface("right").marks.map { it.code }, "the numbers are the file's own")
        assertEquals("FX1", mk(p, "front", "FX1").code, "the room itself is not touched")
    }

    /**
     * WHAT IS LAID OUT ON THE PHOTO, by the writer's own path (the review of the room export, 15 Dec 2026, findings F1
     * and F2; DESIGN-imagemeter §32.5): the document's prep ([RoomExport.photoPrep]) laid out for the document's
     * audience ([PhotoFigures.saved]) over the frame of the room itself. The copy of the wish round holds no reading of
     * a Line, an area or a chain (a wish MARK's own size alone, DESIGN-imagemeter §33, which no saved picture draws),
     * so before the review a wished Line and a wished area stood unnamed, and a wished chain drawn from wall to wall
     * printed the wall's own size as its total -- a size on the client's photo, which shows none.
     */
    @Test fun `on a photo of the wish round every wished Line, area, Tape and chain is named -- by its number for the client, by its code for the vendor -- and by no size`() {
        val p = SurveyPrep.fresh(L, W, H)
        SurveyPrep.SLOTS.forEach { p.surface("front").set[it] = true }
        val f = assertNotNull(SurveyPrep.frameOf("front", p, L, W, H), "the frame is the room's own")
        assertEquals(listOf(W, H), listOf(f.a, f.b), "the laser's wall")
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, 2000.0), doubleArrayOf(900.0, 2000.0)), "m-line")
        p.addMeas("front", SurveyMeas.AREA, listOf(doubleArrayOf(1200.0, 1200.0), doubleArrayOf(1800.0, 1200.0), doubleArrayOf(1800.0, 1800.0), doubleArrayOf(1200.0, 1800.0)), "m-area")
        p.addMeas("front", SurveyMeas.TAPE, listOf(doubleArrayOf(100.0, 2300.0), doubleArrayOf(900.0, 2300.0)), "m-tape")
        p.addChain("front", "x", listOf(doubleArrayOf(0.0, 900.0), doubleArrayOf(f.a, 900.0)), listOf(null, null), "k-full")     // from wall to wall
        p.addChain("front", "y", listOf(doubleArrayOf(400.0, 0.0), doubleArrayOf(400.0, f.b)), listOf(null, null), "k-tall")     // from floor to ceiling
        val sf = p.surface("front")
        for (m in sf.meas) m.extra = mapOf("born" to "wish")
        for (c in sf.chains) c.extra = mapOf("born" to "wish")
        assertEquals(listOf("F-M1", "F-M2", "F-T1", "FK1", "FK2"), sf.meas.map { it.code } + sf.chains.map { it.code })
        assertTrue(p.actual.isEmpty(), "a face with no reading")

        val toPx = { x: Double, y: Double -> doubleArrayOf(x * 340 / f.a, 340 - y * 340 / f.b) }
        fun laid(doc: String) = PhotoFigures.saved(Tx.EN, RoomExport.photoPrep(doc, p, room(), listOf("front"), null), "front", f.a, f.b, toPx, 1.0, 2.0, textW, RoomExport.audience(doc))
        fun labels(ms: List<DimLayout.Mark>) = ms.flatMap { m -> m.figs.map { m.id to it.text } }

        assertEquals(listOf("m-line" to "1", "m-area" to "2", "m-tape" to "3", "k-full" to "4", "k-tall" to "5"), labels(laid(RoomExport.CLIENT)), "the client's: the numbers of her list")
        for (doc in listOf(RoomExport.VENDOR, RoomExport.ESTIMATE))
            assertEquals(listOf("m-line" to "F-M1", "m-area" to "F-M2", "m-tape" to "F-T1", "k-full" to "FK1", "k-tall" to "FK2"), labels(laid(doc)), "$doc: the codes its rows name")
        for (doc in listOf(RoomExport.CLIENT, RoomExport.VENDOR, RoomExport.ESTIMATE)) for (m in laid(doc)) for (g in m.figs) {
            for (no in listOf("Σ", "≈", "2678", "2677", "3319")) assertFalse(g.text.contains(no), "$doc ${m.id}: ${g.text}")
            assertFalse(g.measured || g.taps || g.active, "$doc ${m.id}: a name, never a reading, a tap target or the gold one")
        }
        val (line, area, _, full, tall) = laid(RoomExport.CLIENT).map { it.figs.single() }
        assertEquals((toPx(100.0, 2000.0) + toPx(900.0, 2000.0)).toList(), line.line!!.let { listOf(it.x1, it.y1, it.x2, it.y2) }, "a Line's name runs along it, from its first point to its last")
        assertEquals(toPx(1500.0, 1500.0).toList(), area.at!!.toList(), "an area's stands level at its middle")
        assertEquals(toPx(f.a, 900.0).toList(), full.at!!.toList(), "a chain's stands ONCE, level, at its last point")
        assertEquals(toPx(400.0, f.b).toList(), tall.at!!.toList())
        assertTrue(line.at == null && area.line == null && full.line == null && tall.line == null)

        // For anyone else nothing has changed: the room as surveyed is laid out as it is without the switch, and as it was.
        val others = PhotoFigures.saved(Tx.EN, p, "front", f.a, f.b, toPx, 1.0, 2.0, textW, SheetMarks.Audience.OTHERS)
        val plain = PhotoFigures.layout(Tx.EN, SheetMarks.prep(p, SheetMarks.Audience.OTHERS), "front", f.a, f.b, PhotoFigures.SAVED_PICK, toPx, 1.0, 2.0, textW, ask = false, tapes = false)
        fun whole(ms: List<DimLayout.Mark>) = ms.map { m -> Triple(m.id, m.picked, m.figs.map { listOf(it.code, it.text, it.measured, it.taps, it.line?.let { l -> listOf(l.x1, l.y1, l.x2, l.y2) }, it.at?.toList()) }) }
        assertEquals(whole(plain), whole(others))
        assertEquals(listOf("m-tape" to "F-T1", "k-full" to "Σ 2678", "k-tall" to "Σ 2677"), labels(others), "the laser's own totals of a chain from edge to edge, where no file of the wish round is being drawn")
        assertTrue(laid(RoomExport.MARK).isEmpty(), "and the Mark file, the room as surveyed, shows no wished item at all")
    }

    // ------------------------------------------------------------------ Estimate: the frozen scope, no amounts

    @Test fun `the scope of an estimate names all six surfaces in the one order, groups each by what its wishes are tied to, tallies the room and says it holds no amounts`() {
        val p = home()
        val sf = p.surface("front")
        val m = file(RoomExport.ESTIMATE, p)
        assertEquals("CA_BED_f4b_estimate-scope_E3", m.name)
        assertEquals(listOf("scope", "front", "right", "floor"), m.pages.map { it.tag.substringBefore("-") }.distinct())
        val scope = pages(m, RoomExport.SCOPE)
        for (pg in scope) assertNull(pg.photo)
        assertEquals("Scope for Estimate E3 · Bedroom", head(scope[0]))
        assertEquals("For the office · R2 is in Estimate E3.", under(scope[0]))
        assertEquals("CA · f4b", lead(scope[0]))
        assertEquals("$day · page 1 of ${m.pages.size}", state(scope[0]))
        assertEquals(VENDOR_FOOT, foot(scope[0]))         // moved, DESIGN-imagemeter §37 choice 7: no "–" left to explain
        assertEquals(VENDOR_HEADS, heads(scope[0]))
        val fx1 = id(p, "front", "FX1"); val fw7 = id(p, "front", "FW7"); val fcrp1 = id(p, "front", "FCRP1"); val door = id(p, "front", "FD1")
        val fe9 = id(p, "front", "FE9"); val fe8 = id(p, "front", "FE8"); val rx1 = id(p, "right", "RX1"); val ce1 = id(p, "ceil", "CE1")
        val line = idOf(p, sf.meas[1].id); val vline = idOf(p, sf.meas[2].id); val chain = idOf(p, sf.chains[1].id)
        assertEquals("ELECTRIC-POINT-1-B-CL-6", ce1, "a ceiling's mark is counted on the ceiling, whose four lines are not set")
        val added = "Added by the vendor"
        assertEquals(listOf("FRONT WALL", "B-FR-1", fx1, fw7, line, chain, door, fcrp1, added, fe9, fe8, vline,
            "RIGHT WALL", "B-RT-2", rx1, "LEFT WALL — its four lines are not set", "BACK WALL — its four lines are not set", "FLOOR — nothing in this scope",
            "CEILING — its four lines are not set", added, ce1, "Wishes 6 · vendor answered 3 of 6 · Vendor marks 4"), firsts(scope))
        assertTrue(text(m).contains("No amounts in this file. It is the frozen scope the priced estimate is made from, in S5 QUOTE."))
        val vendor = pages(file(RoomExport.VENDOR, p), "front")
        // moved, DESIGN-imagemeter §37 choice 7: a suggestion's row is the vendor's in the scope too -- its own size, given
        // as a wish's is, where the scope printed "–" for a mark the vendor added
        for (c in listOf("B-FR-1", fx1, fw7, door, fcrp1, fe9, fe8, vline)) assertEquals(rowOf(vendor, c), rowOf(scope, c), c)
        assertEquals(WISHED, rowOf(scope, fx1)[2], "the frozen wish's own size, under Width")
        for (pg in m.pages.filter { it.photo != null })
            assertTrue(heads(pg).isEmpty() && firsts(listOf(pg)).isEmpty(), "${pg.tag}: the table is printed once, in the scope; a photo page keeps its photo alone")
        val front = pages(m, "front")[0]
        assertEquals("front", assertNotNull(front.photo).surface)
        assertEquals("Scope for Estimate E3 · Bedroom", head(front))
        assertEquals("For the office · CA · f4b", lead(front))
        assertEquals("B-FR-1 · Front wall · 2678 × 2677 mm", under(front))
        assertTrue(state(front).startsWith("R2 · $day · page "), state(front))
        assertEquals(VENDOR_FOOT, foot(front))
    }

    /**
     * A TRADE PICKED for the scope of an estimate (Amit, 18 Dec 2026, asked why the wish list's export has no trade
     * filter: "why wish list export does not have trade filter?"; DESIGN-imagemeter §37 choice 18 -- moved from "a trade
     * is the vendor review's alone"): its rows alone, every surface still named, the tally of those rows, the trade in
     * the lead line of every page and in the file's name; a photo shows that trade's marks, Lines and areas alone.
     */
    @Test fun `a trade picked keeps that trade's rows alone in the scope -- every surface still named, the tally of them, the trade in the lead line and the name`() {
        val p = home()
        val sf = p.surface("front")
        val carp = Trades.name(Tx.EN, "carpentry")
        val m = file(RoomExport.ESTIMATE, p, trade = "carpentry")
        assertEquals("CA_BED_f4b_estimate-scope_carpentry_E3", m.name)
        val scope = pages(m, RoomExport.SCOPE)
        assertEquals("$carp · CA · f4b", lead(scope[0]))
        val fx1 = id(p, "front", "FX1"); val fcrp1 = id(p, "front", "FCRP1"); val door = id(p, "front", "FD1"); val line = idOf(p, sf.meas[1].id)
        assertEquals(listOf("FRONT WALL", "B-FR-1", fx1, line, door, fcrp1, "RIGHT WALL — nothing in this scope", "LEFT WALL — its four lines are not set",
            "BACK WALL — its four lines are not set", "FLOOR — nothing in this scope", "CEILING — its four lines are not set",
            "Wishes 3 · vendor answered 3 of 3 · Vendor marks 0"), firsts(scope))
        val all = pages(file(RoomExport.ESTIMATE, p), RoomExport.SCOPE)
        for (c in listOf(fx1, line, fcrp1)) assertEquals(rowOf(all, c), rowOf(scope, c), "$c: the row itself is the same")
        for (pg in pages(m, "front") + pages(m, "right")) assertEquals("For the office · $carp · CA · f4b", lead(pg), pg.tag)
        val q = RoomExport.photoPrep(RoomExport.ESTIMATE, p, room(), SET, "carpentry")
        assertEquals(listOf("FX1", "FCRP1"), q.surface("front").marks.map { it.code })
        assertEquals(listOf(sf.meas[1].id), q.surface("front").meas.map { it.id }, "the carpentry Line alone")
        assertTrue(q.surface("front").chains.isEmpty() && q.surface("right").marks.isEmpty(), "a chain has no trade, and the right wall's wish is General")
    }

    /**
     * A VENDOR'S SUGGESTION HAS A SIZE OF ITS OWN (Amit, 18 Dec 2026: "a welder can suggest that we should have a
     * taller grill rather than having a shorter grill from safety point of view"; DESIGN-imagemeter §37 choice 7 --
     * moved from "a mark the vendor added has no size -- blank in a vendor's review, a dash in the scope alone"): given
     * as a wish's is, typed or lasered, and printed the same way in the vendor's review, the scope and the client's
     * file. A suggested point asks none and stays blank; so does a wish given no size.
     */
    @Test fun `a suggestion's own size is printed as a wish's is -- in the vendor's review, the scope and the client's file -- and a suggested point stays blank`() {
        val p = home()
        put(p, "front", "GRL", "FGRL2", 1500.0, 2000.0, 900.0, 2100.0, "born" to "vadd", "wishName" to "Window grill", "tied" to "@surface")
        p.actual["FGRL2.w"] = 1100.0; p.actual["FGRL2.h"] = 1300.0; p.actual["FGRL2.p"] = 100.0
        val sf = p.surface("front")
        // the 100 mm projection prints too: a file prints any figure above 0, not the room size's 300 to 30000 (§37);
        // its name, small under it, may wrap inside the narrow Depth column, so the cells are compared without spaces
        fun bare(cells: List<String>) = cells.map { it.replace(" ", "") }
        val size = bare(listOf("1100", "1300", "100 projection from wall"))
        val grl = id(p, "front", "FGRL2")
        val vendor = pages(file(RoomExport.VENDOR, p), "front")
        val scope = pages(file(RoomExport.ESTIMATE, p), RoomExport.SCOPE)
        assertEquals(size, bare(rowOf(vendor, grl).subList(2, 5)), "the vendor's review")
        assertEquals(size, bare(rowOf(scope, grl).subList(2, 5)), "the scope")
        val row = rowOf(pages(file(RoomExport.CLIENT, p), "front"), "8")
        assertEquals(listOf(grl) + size + "Suggested", bare(listOf(row[1]) + row.subList(3, 6) + row.last()), "the client's: numbered on after FE9 and FE8")
        for (c in listOf(id(p, "front", "FE9"), id(p, "front", "FE8"), idOf(p, sf.meas[2].id))) {
            assertEquals(listOf("", "", ""), rowOf(vendor, c).subList(2, 5), "$c: a suggested point, or a suggested Line, asks no size of its own")
            assertEquals(listOf("", "", ""), rowOf(scope, c).subList(2, 5), "$c: blank in the scope too, no “–” any more")
        }
        for (c in listOf(id(p, "front", "FW7"), idOf(p, sf.meas[1].id))) assertEquals(listOf("", "", ""), rowOf(scope, c).subList(2, 5), "$c: a wish given no size is blank in the scope too")
    }

    // ------------------------------------------------------------------ the page

    @Test fun `a list too long for its page runs on under the same head with its column heads again and no photo`() {
        val p = home()
        for (i in 10..49) put(p, "front", "X", "FX$i", 0.0, 100.0, 0.0, 100.0, "born" to "wish")
        val m = file(RoomExport.CLIENT, p)
        val front = pages(m, "front")
        assertTrue(front.size > 1)
        assertEquals(listOf("front") + (2..front.size).map { "front-$it" }, front.map { it.tag })
        assertNotNull(front[0].photo)
        for (pg in front.drop(1)) assertNull(pg.photo, pg.tag)
        for (pg in front) {
            assertEquals(CLIENT_HEADS, heads(pg), pg.tag)
            assertEquals("Wish list · Bedroom", head(pg)); assertEquals("B-FR-1 · Front wall", under(pg)); assertEquals("For the client · CA · f4b", lead(pg))
        }
        // moved, DESIGN-imagemeter §37 choice 20: the front's three suggestions follow the wishes under "Suggested on review", numbered on
        assertEquals((1..45).map { it.toString() } + "Suggested on review" + listOf("46", "47", "48"), firsts(front),
            "numbered down the groups: the wall's 44 wishes, then the one tied to the door, then the suggestions")
        val door = id(p, "front", "FD1")
        assertTrue(front.any { pg -> cells(pg, null).any { it.second == door } && cells(pg).any { it.second == "45" } }, "the door's heading stands on the page of its wish")
        assertEquals(listOf("49"), firsts(pages(m, "right")))
        m.pages.forEachIndexed { i, pg -> assertEquals("Estimate E3 · $day · page ${i + 1} of ${m.pages.size}", state(pg)) }
        assertTrue(read(front.last()).contains("Wish 49 is on the Right wall, page ${front.size + 1}."), read(front.last()))
        assertTrue(read(pages(m, "right")[0]).contains("Wishes 1 to 48 are on the Front wall, page 1."))
        assertEquals("CA_BED_f4b_wish-list_E3_front-2", RoomExport.pictureName(m, front[1]))
        val q = RoomExport.photoPrep(RoomExport.CLIENT, p, room(), SET, null)
        assertEquals(listOf("1", "45", "46", "47", "2") + (3..42).map { it.toString() }, q.surface("front").marks.map { it.code },
            "the photo's numbers are the list's, in its grouped order, the suggestions' too")
    }

    @Test fun `a note longer than a page is cut line by line and loses no word`() {
        val p = home()
        val long = (1..400).joinToString(" ") { "w$it" }
        p.surface("right").extra = mapOf("answers" to listOf(answer("b1", "id-RX1", "change", long)))
        val m = file(RoomExport.VENDOR, p, on = listOf("right"))
        assertTrue(m.pages.size > 1)
        assertEquals(listOf("right") + (2..m.pages.size).map { "right-$it" }, m.pages.map { it.tag })
        val note = m.pages.flatMap { pg -> pg.runs.filter { it.size == 10.0 && it.y > 80.0 && it.y < 800.0 && it.x > 300.0 }.sortedBy { it.y }.map { it.s } }
        assertEquals("“$long”", note.joinToString(" "))
    }

    @Test fun `every word stands inside its page, under the photo and above the foot`() {
        val p = home()
        for (i in 10..49) put(p, "front", "X", "FX$i", 0.0, 100.0, 0.0, 100.0, "born" to "wish", "note" to "a longer note of this wish, to be wrapped under its name")
        for (d in RoomExport.DOCS) for (pg in file(d, p).pages) {
            // a foot on two lines has its first at 794, and the page's words stand 12 pt higher, at or above 772 (§33, r2)
            val two = pg.runs.any { it.y == 794.0 && it.size == 9.0 }
            for (r in pg.runs) {
                assertTrue(r.x >= 36.0 && r.x + textW(r.s, r.size, r.bold) <= 559.0 + 1e-6, "$d ${pg.tag}: ${r.s}")
                assertTrue(r.y == 806.0 || two && r.y == 794.0 && r.size == 9.0 || r.y <= (if (two) 772.0 else 784.0), "$d ${pg.tag}: ${r.s} at ${r.y}")
                assertTrue(r.s.isNotBlank(), "$d ${pg.tag}: an empty run")
            }
            pg.photo?.let { slot ->
                assertTrue(slot.x >= 36.0 && slot.x + slot.w <= 559.0 && slot.y >= 80.0)
                for (r in pg.runs) assertTrue(r.y < 80.0 || r.y - r.size >= slot.y + slot.h, "$d ${pg.tag}: ${r.s} is on the photo")
            }
            for (l in pg.rules) assertTrue(l.x0 >= 36.0 && l.x1 <= 559.0 && l.y0 >= 80.0 && l.y1 <= 792.0, "$d ${pg.tag}: a rule")
            assertEquals(1, pg.runs.count { it.y == 806.0 }, "$d ${pg.tag}: one foot")
        }
        assertEquals(595.0, RoomExport.PAGE_W); assertEquals(842.0, RoomExport.PAGE_H)
    }

    @Test fun `a foot too long for its one line wraps onto a second at 9 pt and is kept whole`() {
        val p = home()
        for (d in RoomExport.DOCS) for (pg in file(d, p).pages) {
            // the Mark file's foot fits its one line; the client's, the vendor's and the scope's take two, 12 pt apart (b1–b3)
            val lines = pg.runs.filter { it.y > 784.0 }.sortedBy { it.y }
            assertEquals(if (d == RoomExport.MARK) listOf(806.0) else listOf(794.0, 806.0), lines.map { it.y }, "$d ${pg.tag}: the foot's lines")
            for (f in lines) {
                assertTrue(f.size == 9.0 && !f.bold && f.x == 36.0, "$d ${pg.tag}: ${f.s} at ${f.size}, never set smaller")
                assertTrue(textW(f.s, f.size, f.bold) <= 523.0 + 1e-6 && !f.s.endsWith("…"), "$d ${pg.tag}: ${f.s}, never cut")
            }
            assertEquals(if (d == RoomExport.MARK) 792.0 else 780.0, pg.rules.maxOf { it.y1 }, "$d ${pg.tag}: the hairline over the foot")
        }
        val m = file(RoomExport.ESTIMATE, p)
        for ((pg, whole) in listOf(
            file(RoomExport.CLIENT, p).pages[0] to CLIENT_FOOT,
            file(RoomExport.VENDOR, p).pages[0] to VENDOR_FOOT,
            pages(m, "front")[0] to VENDOR_FOOT,
            pages(m, RoomExport.SCOPE)[0] to VENDOR_FOOT,   // moved, DESIGN-imagemeter §37 choice 7: no “–” left for the scope's foot to explain
        )) assertEquals(whole, foot(pg), "${pg.tag}: kept whole, word for word, on two lines")
    }

    @Test fun `words are wrapped at their spaces, a word wider than its line is cut and nothing is lost`() {
        fun w(s: String, chars: Int) = RoomExport.wrap(s, chars * 6.0, 12.0, false, textW)
        assertEquals(listOf("aaa bbb", "ccc"), w("aaa bbb ccc", 7))
        assertEquals(listOf("aaa", "bbb", "ccc"), w("aaa\nbbb\tccc", 3))
        assertEquals(listOf("aaa bbb"), w("  aaa   bbb  ", 20))
        assertTrue(w("", 10).isEmpty()); assertTrue(w("   ", 10).isEmpty())
        val cut = w("abcdefghij kl", 4)
        assertEquals("abcdefghijkl", cut.joinToString(""))
        assertTrue(cut.all { it.length <= 4 }, cut.toString())
        assertEquals(listOf("a", "b", "c"), RoomExport.wrap("abc", 0.0, 12.0, false, textW), "a line too narrow for one letter still moves on")
        assertEquals("abcdefghij", RoomExport.clip("abcdefghij", 60.0, 12.0, false, textW))
        assertEquals("abcd…", RoomExport.clip("abcdefghij", 30.0, 12.0, false, textW))
        assertEquals("ab…", RoomExport.clip("ab cdefghij", 24.0, 12.0, false, textW), "no space before the dots")
        assertEquals("…", RoomExport.clip("abcdefghij", 1.0, 12.0, false, textW))
    }

    @Test fun `a word wider than its line is cut just after a dash that fits`() {
        fun w(s: String, chars: Int) = RoomExport.wrap(s, chars * 6.0, 12.0, false, textW)
        assertEquals(listOf("depth,", "front–", "back"), w("depth, front–back", 7))
        assertEquals(listOf("width,", "left–", "right"), w("width, left–right", 8))
        assertEquals(listOf("front–back"), w("front–back", 10), "a word that fits is not cut")
        assertEquals(listOf("abcd", "efgh"), w("abcdefgh", 4), "no dash: cut where the line ends")
    }

    // ------------------------------------------------------------------ what never leaves

    @Test fun `no file of a room holds an office note, a reason, a Note, who answered or a size nobody read`() {
        val p = home()
        val sf = p.surface("front")
        val round = listOf("FX1", "FCRP1", "FW7", "RX1", "FE9", "FE8", "CE1", sf.meas[1].code, sf.meas[2].code, sf.chains[1].code)
        for (doc in RoomExport.DOCS) {
            val m = file(doc, p)
            val said = words(m).joinToString("\n") + "\n" + m.name + "\n" + m.pages.joinToString("\n") { RoomExport.pictureName(m, it) }
            for (n in NEVER + SIZES) if (n != WISHED && n != QUAD_WISHED || doc == RoomExport.MARK) assertFalse(said.contains(n), "$doc: $n")
            assertEquals(doc != RoomExport.MARK, said.split(' ', '\n').contains(WISHED), "$doc: a wish's own size, under Width (§36), is in the wish round's files alone")
            // (a side's name is longer than "width": the client's narrower column breaks the cell over two lines, two runs
            // that are not next to each other in a page -- its words are looked for one by one here, the cell whole in the
            // row pins above)
            assertEquals(doc != RoomExport.MARK, said.split(' ', '\n').containsAll(QUAD_SIZE.split(' ')), "$doc: a four-corner wish's own size, its side (§34), too")
            for (c in listOf("FNOTE1", "FW9")) assertFalse(words(m).any { it == c || it.startsWith("$c ") }, "$doc: $c")
            val prep = RoomExport.photoPrep(doc, p, room(), SET, null)
            for (s in SET) {
                val f = assertNotNull(SurveyPrep.frameOf(s, p, L, W, H), "$doc $s")
                val on = PhotoFigures.saved(Tx.EN, prep, s, f.a, f.b, { x, y -> doubleArrayOf(x, y) }, 1.0, 2.0, textW, RoomExport.audience(doc))
                    .flatMap { mk -> mk.figs.map { it.text } }
                for (n in SIZES) assertFalse(on.any { it.contains(n) }, "$doc $s, on the photo: $n -- a wish's own size stands in the list, never on a picture: $on")
            }
            val held = prep.surfaces.values.flatMap { s ->
                s.marks.flatMap { listOf(it.code) + strings(it.extra) } + s.meas.flatMap { listOf(it.code) + strings(it.extra) } +
                    s.chains.flatMap { listOf(it.code) + strings(it.extra) } + if (doc == RoomExport.MARK) emptyList() else strings(s.extra)
            }
            for (n in NEVER) assertFalse(held.any { it.contains(n) }, "$doc, on the photo: $n")
            for (c in listOf("FNOTE1", "FW9")) assertFalse(c in held, "$doc, on the photo: $c")
            when (doc) {
                RoomExport.MARK -> {
                    for (n in listOf("ansnote", "ownwish", "vaddnote")) assertFalse(said.contains(n) || held.any { it.contains(n) }, "$doc: $n")
                    for (c in round) assertFalse(words(m).any { it == c || it.startsWith("$c ") } || c in held, "$doc: $c")
                    val ids = MarkIds.of(p, CODE)
                    for (c in listOf("id-FX1", "id-FCRP1", "id-FW7", "id-RX1", "id-FE9", "id-FE8", "id-CE1", sf.meas[1].id, sf.meas[2].id, sf.chains[1].id).map { ids.getValue(it) })
                        assertFalse(c in firsts(m.pages), "$doc: $c -- the wish round's ids are not the room's as surveyed")
                }
                RoomExport.CLIENT -> {
                    assertTrue(said.contains("ownwish") && said.contains("ansnote"), "the wish's own note and the answer's note, as typed")
                    // moved, DESIGN-imagemeter §37 choice 20: a vendor's suggestion is in the client's file, after the wishes, with its own note
                    assertTrue(said.contains("vaddnote"), "a suggestion's own note, one that may reach the client")
                    assertFalse(held.any { it.contains("ownwish") || it.contains("ansnote") || it.contains("vaddnote") }, "the photo carries no note")
                    assertTrue(prep.actual.isEmpty())
                }
                else -> {
                    assertTrue(said.contains("ansnote") && said.contains("vaddnote"), doc)
                    assertTrue(said.contains("ownwish"), "$doc: the client's note, the vendor's to read as well (§36)")
                    assertFalse(held.any { it.contains("ownwish") }, "$doc: the photo carries no note")
                    assertEquals(mapOf("FX1.w" to 2611.0, "FCRP1.bottom" to 1133.0), prep.actual, "$doc: a wish's own size rides with it, a four-corner wish's sides too (§34) and not its box's old width, and no other figure")
                }
            }
        }
    }
}

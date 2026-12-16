package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.LocalDate

/**
 * THE ROOM EXPORT (14 Dec 2026; DESIGN-imagemeter §32): one room, one file, in one of four documents -- [MARK] the
 * room as surveyed, [CLIENT] the client's wish list, [VENDOR] the vendor review and [ESTIMATE] the frozen scope of an
 * estimate. Everything that stands on a page is decided HERE, as placed runs of words, rules and one slot for the
 * squared photo, so that it is tested without a phone: the app's writer only paints what it is handed.
 *
 * What may leave the office is [SheetMarks]' part ([audience]): this file never asks for the office's own view, and
 * it reads a wish, a vendor-added mark, an answer and a note only from the prep [SheetMarks.prep] gives that audience
 * -- save the Mark file, whose marks that prep strips to the room as surveyed: there a surveyed mark's trade and note
 * are read from the office's record of that very mark, the note only where no `vis` keeps it in the office
 * (DESIGN-imagemeter §33) -- and the surveyed thing a wish is TIED TO, which [tied] reads by the wish's id from the
 * office's record for every file of the wish round alike: with its measured size for the vendor and the scope, by its
 * name alone for the client.
 *
 * mm only, and only figures that were READ: a figure nobody measured is a blank cell with the figure's name under it,
 * a dash where the mark does not ask for it. A wish's own size is a figure somebody GAVE on site, never measured,
 * under Wished size alone (DESIGN-imagemeter §33); a vendor-added mark has none. No amount is ever printed.
 *
 * Like the drawing ([SurveyExport]) the file IS the document: its words are English for good (decision 4), so every
 * one of them is a marked constant below, and a name comes from the tables in their pinned English.
 */
object RoomExport {
    // ------------------------------------------------------------------ the four documents

    const val MARK = "mark"
    const val CLIENT = "client"
    const val VENDOR = "vendor"
    const val ESTIMATE = "estimate"

    /** The four documents, in the order the sheet offers them. */
    val DOCS: List<String> = listOf(MARK, CLIENT, VENDOR, ESTIMATE)

    /**
     * WHO A DOCUMENT IS FOR, as [SheetMarks] knows it: the room as surveyed leaves as the saved pictures do, the
     * client's wish list by the client's rule, the vendor review and the scope of an estimate by the vendor's. Never
     * the office's own view: no file of a room is made from it.
     */
    fun audience(doc: String): SheetMarks.Audience = when (doc) {
        MARK -> SheetMarks.Audience.OTHERS
        CLIENT -> SheetMarks.Audience.CLIENT
        VENDOR, ESTIMATE -> SheetMarks.Audience.VENDOR
        else -> throw IllegalArgumentException(doc)
    }

    /**
     * How the painter draws the layers on a document's photos: the wish list as the Wish list is seen, the vendor
     * review and the scope as the Vendor review is seen -- solid with the snowflake while the room is [frozen], dashed
     * and dotted while it is open; null for the room as surveyed, which is drawn as a saved picture is.
     */
    fun look(doc: String, frozen: Boolean): Layers.Look? = when (doc) {
        CLIENT -> Layers.Look(Layers.WISH, frozen)
        VENDOR, ESTIMATE -> Layers.Look(Layers.VENDOR, frozen)
        else -> null
    }

    /**
     * Whether a document can be made of the room as it stands: the scope of an estimate only while the room IS frozen
     * and the project has an estimate number; the other three always. (Its name is not the tool list's: no app source
     * may ask what is "offered" but through SurveyPrepPalette's own rule -- FeaturesTest reads every app file for it.)
     */
    fun canMake(doc: String, freeze: RoomFreeze.Freeze, estimate: Int): Boolean =
        doc != ESTIMATE || (freeze.frozen && estimate > 0)

    /**
     * The export sheet's `All` (Amit, 16 Dec 2026: "why all layers are not exportable in one go?" -- "One tap, separate
     * files"; DESIGN-imagemeter §34). It is NOT a fifth document, so it is not in [DOCS]: no file, name or audience is
     * of it, and [name], [file], [counts] and [audience] refuse it like any word they do not know.
     */
    const val ALL = "all"

    /**
     * What `All` writes: every document that can be made of the room as it stands, in [DOCS]' order, each with the
     * surfaces its own choice in the sheet starts with ([byDefault], every trade) -- so each file is the file that
     * choice makes. A document is in by the rule its own Preview button goes by: it [canMake], and it has a surface to
     * show (the scope of an estimate has its page whatever the surfaces). What is not in is LEFT OUT, and the sheet
     * names it.
     */
    fun allOf(prep: SurveyPrep.Prep, freeze: RoomFreeze.Freeze, estimate: Int, l: Double, w: Double, h: Double): List<Pair<String, List<String>>> =
        DOCS.mapNotNull { d ->
            val on = byDefault(d, prep, null, l, w, h)
            if (canMake(d, freeze, estimate) && (on.isNotEmpty() || d == ESTIMATE)) d to on else null
        }

    // ------------------------------------------------------------------ the words of the files

    private const val T_MARK = "Mark" // text:value the file IS the document: English for good (decision 4)
    private const val T_WISH_LIST = "Wish list" // text:value the file IS the document: English for good (decision 4)
    private const val T_VENDOR_REVIEW = "Vendor review" // text:value the file IS the document: English for good (decision 4)
    private const val T_SCOPE_FOR = "Scope for Estimate E" // text:value the file IS the document: English for good (decision 4)
    private const val T_FOR_CLIENT = "For the client" // text:value the file IS the document: English for good (decision 4)
    private const val T_FOR_OFFICE = "For the office" // text:value the file IS the document: English for good (decision 4)
    private const val T_ALL_TRADES = "All trades" // text:value the file IS the document: English for good (decision 4)
    private const val T_CAPTURED = "Captured " // text:value the file IS the document: English for good (decision 4)
    private const val T_PAGE = "page " // text:value the file IS the document: English for good (decision 4)
    private const val T_OF = " of " // text:value the file IS the document: English for good (decision 4)
    private const val T_MM = " mm" // text:value the file IS the document: English for good (decision 4)
    private const val T_ESTIMATE_E = "Estimate E" // text:value the file IS the document: English for good (decision 4)
    private const val T_NOT_FROZEN = "Not frozen" // text:value the file IS the document: English for good (decision 4)
    private const val T_R = "R" // text:value the file IS the document: English for good (decision 4)
    private const val T_IS_IN = " is in Estimate E" // text:value the file IS the document: English for good (decision 4)
    private const val T_CODE = "Code" // text:value the file IS the document: English for good (decision 4)
    private const val T_WHAT = "What" // text:value the file IS the document: English for good (decision 4)
    private const val T_WIDTH = "Width" // text:value the file IS the document: English for good (decision 4)
    private const val T_HEIGHT = "Height" // text:value the file IS the document: English for good (decision 4)
    private const val T_FROM_CORNER = "From corner" // text:value the file IS the document: English for good (decision 4)
    private const val T_FROM_FLOOR_CEILING = "From floor / ceiling" // text:value the file IS the document: English for good (decision 4)
    private const val T_DEPTH = "Depth" // text:value the file IS the document: English for good (decision 4)
    private const val T_FROM_SIDE_WALL = "From side wall" // text:value the file IS the document: English for good (decision 4)
    private const val T_FROM_FRONT_BACK = "From front / back" // text:value the file IS the document: English for good (decision 4)
    private const val T_HEIGHT_DROP = "Height / drop" // text:value the file IS the document: English for good (decision 4)
    private const val T_MEASUREMENT = "Measurement" // text:value the file IS the document: English for good (decision 4)
    private const val T_TRADE = "Trade" // text:value the file IS the document: English for good (decision 4)
    private const val T_NOTE = "Note" // text:value the file IS the document: English for good (decision 4)
    private const val T_READING = "Reading" // text:value the file IS the document: English for good (decision 4)
    private const val T_LAYER = "Layer" // text:value the file IS the document: English for good (decision 4)
    private const val T_WISH_HEAD = "Wish" // text:value the file IS the document: English for good (decision 4)
    private const val T_WISHED = "Wished size" // text:value the file IS the document: English for good (decision 4)
    private const val T_TIED = "Tied to" // text:value the file IS the document: English for good (decision 4)
    private const val T_NOT_TIED = "Not tied" // text:value the file IS the document: English for good (decision 4)
    private const val T_ANSWER = "Vendor's answer" // text:value the file IS the document: English for good (decision 4)
    private const val T_NO = "No." // text:value the file IS the document: English for good (decision 4)
    private const val T_NO_ANSWER = "No answer yet" // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_MARK = "Sizes in mm, as measured on site. Blank = not measured. – = does not apply." // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_CLIENT = "Each wish is shown where it was marked on the photo. A wished size is the size asked for on site, in mm: it was not measured. Blank: no size given." // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_VENDOR = "Wall size in mm, as measured. Wished size: given on site for the wish, not measured; blank: not given. A size under Tied to is the surveyed thing's own." // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_SCOPE = "Wall sizes are on the photo pages. Wished size: given on site, not measured; blank: not given; –: does not apply (a mark the vendor added)." // text:value the file IS the document: English for good (decision 4)
    private const val T_NO_AMOUNTS = "No amounts in this file. It is the frozen scope the priced estimate is made from, in S5 QUOTE." // text:value the file IS the document: English for good (decision 4)
    private const val T_NOTHING = " — nothing in this scope" // text:value the file IS the document: English for good (decision 4)
    private const val T_NOT_SET = " — its four lines are not set" // text:value the file IS the document: English for good (decision 4)
    private const val T_WISHES = "Wishes " // text:value the file IS the document: English for good (decision 4)
    private const val T_ANSWERED = " · vendor answered " // text:value the file IS the document: English for good (decision 4)
    private const val T_VMARKS = " · Vendor marks " // text:value the file IS the document: English for good (decision 4)
    private const val T_WISH = "Wish " // text:value the file IS the document: English for good (decision 4)
    private const val T_AND = " and " // text:value the file IS the document: English for good (decision 4)
    private const val T_TO = " to " // text:value the file IS the document: English for good (decision 4)
    private const val T_IS_ON = " is on the " // text:value the file IS the document: English for good (decision 4)
    private const val T_ARE_ON = " are on the " // text:value the file IS the document: English for good (decision 4)
    private const val T_PAGE_REF = ", page " // text:value the file IS the document: English for good (decision 4)
    private const val T_NONE_MARK = "No surveyed mark on this surface." // text:value the file IS the document: English for good (decision 4)
    private const val T_NONE_WISH = "No wish on this surface." // text:value the file IS the document: English for good (decision 4)
    private const val T_NONE_VENDOR = "Nothing for the vendor on this surface." // text:value the file IS the document: English for good (decision 4)
    private const val DASH = "–" // text:value a glyph of the file: this mark does not ask for the figure
    private const val DOTS = "…" // text:value the ellipsis glyph, file content
    private const val SEP = " · " // text:value a glyph of the file
    private const val TIMES = " × " // text:value a glyph of the file
    private const val QUOTE_OPEN = "“" // text:value a glyph of the file
    private const val QUOTE_CLOSE = "”" // text:value a glyph of the file
    private const val STOP = "." // text:value a glyph of the file
    private const val SPACE = " " // text:value a glyph of the file
    private const val N_MARK = "_mark" // text:value a part of a file name
    private const val N_WISH = "_wish-list" // text:value a part of a file name
    private const val N_VENDOR = "_vendor-review" // text:value a part of a file name
    private const val N_SCOPE = "_estimate-scope" // text:value a part of a file name
    private const val N_E = "_E" // text:value a part of a file name
    private const val N_R = "_R" // text:value a part of a file name
    private const val JOIN = "_" // text:value a part of a file name
    private const val PART = "-" // text:value a part of a file name
    private const val ROOM = "room" // text:value a part of a file name

    /** The tag of the scope page of an [ESTIMATE] file; a surface's page carries the surface's own key. */
    const val SCOPE = "scope"

    // ------------------------------------------------------------------ the page

    /** An A4 page upright, in points: the size the app gives its PDF page and scales its pictures from. */
    const val PAGE_W = 595.0
    const val PAGE_H = 842.0

    private const val EDGE = 36.0
    private const val INNER = PAGE_W - 2 * EDGE
    private const val TOP = EDGE + 56.0
    private const val PHOTO_H = 340.0
    private const val BOTTOM = PAGE_H - EDGE - 22.0
    private const val LEAD = 16.0
    private const val RISE = 12.0
    private const val BIG = 16.0
    private const val MAIN = 12.0
    private const val SMALL = 10.0
    private const val HEAD = 9.5
    private const val FOOT = 9.0
    private const val FOOT_LEAD = 12.0
    private const val GUTTER = 10.0
    private const val HAIR = 0xc9cdc4

    /** Words placed on a page: [x] the left end and [y] the BASELINE, in points from the page's top left. */
    class Run(val x: Double, val y: Double, val s: String, val size: Double, val bold: Boolean, val colour: Int)

    /** A straight rule from ([x0], [y0]) to ([x1], [y1]). */
    class Rule(val x0: Double, val y0: Double, val x1: Double, val y1: Double, val colour: Int)

    /** Where the squared photo of [surface] goes: fitted whole into this box, centred, its shape kept. */
    class Slot(val surface: String, val x: Double, val y: Double, val w: Double, val h: Double)

    /** One page. [tag] is the surface's key, [SCOPE], or either with "-2", "-3" where a list ran on. */
    class Page(val tag: String, val runs: List<Run>, val rules: List<Rule>, val photo: Slot?)

    /** A file as made: its [name] without an extension, and its pages in order. */
    class Made(val name: String, val pages: List<Page>)

    /** The name of the picture of one page, where the file is saved as pictures: the file's name and the page's tag. */
    fun pictureName(made: Made, page: Page): String = made.name + JOIN + page.tag

    /**
     * The room a file is of: the client's [initials] and the [project]'s code, the capture's [title] ("BED · Bedroom")
     * and the day it was [captured], the room's size [l] x [w] x [h] in mm as it was read, where the room stands
     * ([freeze]) and the project's latest [estimate] number, 0 for none.
     */
    class Room(
        val initials: String?, val project: String?, val title: String, val captured: String,
        val l: Double, val w: Double, val h: Double, val freeze: RoomFreeze.Freeze, val estimate: Int,
    )

    private class Part(val s: String, val small: Boolean = false, val bold: Boolean = false)
    private class Head(val left: String, val under: String, val lead: String, val state: String, val foot: String)
    private class Later(val y: Double, val make: (Map<String, Int>) -> String)
    private class Open(val tag: String, val head: Head, val photo: Slot?) {
        val runs = ArrayList<Run>()
        val rules = ArrayList<Rule>()
        val later = ArrayList<Later>()
    }

    /**
     * The pages of one file while they fill: a list that does not fit its page RUNS ON to the next one, under the same
     * head and with its column heads repeated, and without the photo.
     */
    private class Flow(val textW: (String, Double, Boolean) -> Double) {
        private val pages = ArrayList<Open>()
        private var base = ""
        private var part = 1
        private var heads: List<String>? = null
        private var cols = DoubleArray(0)
        private var y = TOP
        private var bottom = BOTTOM

        private val page: Open get() = pages.last()

        /** The foot of a page under [head], line by line at its one size. */
        private fun feet(head: Head) = wrap(head.foot, INNER, FOOT, false, textW)

        fun open(tag: String, head: Head, photo: String?) {
            base = tag
            part = 1
            heads = null
            pages.add(Open(tag, head, photo?.let { Slot(it, EDGE, TOP, INNER, PHOTO_H) }))
            y = if (photo != null) TOP + PHOTO_H + 20.0 else TOP
            bottom = BOTTOM - FOOT_LEAD * (feet(head).size - 1)
        }

        private fun room(h: Double) {
            if (y + h <= bottom) return
            part += 1
            pages.add(Open(base + PART + part, page.head, null))
            y = TOP
            heads?.let { headRow(it) }
        }

        fun gap(h: Double) { y += h }

        fun para(s: String, size: Double, bold: Boolean, colour: Int) {
            for (line in wrap(s, INNER, size, bold, textW)) {
                room(LEAD)
                page.runs.add(Run(EDGE, y + RISE, line, size, bold, colour))
                y += LEAD
            }
        }

        fun table(names: List<String>, shares: DoubleArray) {
            heads = null
            val c = DoubleArray(shares.size + 1)
            var x = EDGE
            for (i in shares.indices) { c[i] = x; x += INNER * shares[i] }
            c[shares.size] = EDGE + INNER
            cols = c
            room(LEAD * 2 + 8.0)
            heads = names
            headRow(names)
        }

        private fun headRow(names: List<String>) {
            for (i in names.indices) page.runs.add(Run(cols[i], y + RISE, names[i], HEAD, true, SurveyExport.MUTED))
            y += LEAD
            page.rules.add(Rule(EDGE, y, EDGE + INNER, y, SurveyPlan.INK))
            y += 4.0
        }

        /**
         * One row: each cell wrapped to its column; kept whole where it fits a page, else cut line by line. An empty
         * part that another part of its cell follows keeps its one line, empty -- a figure nobody read stands blank
         * with its name under it (DESIGN-imagemeter §33).
         */
        fun row(cells: List<List<Part>>) {
            val lines = cells.mapIndexed { i, parts ->
                val width = cols[i + 1] - cols[i] - GUTTER
                parts.flatMapIndexed { j, p ->
                    val wrapped = wrap(p.s, width, if (p.small) SMALL else MAIN, p.bold, textW).map { Part(it, p.small, p.bold) }
                    if (wrapped.isEmpty() && j < parts.size - 1) listOf(Part("", p.small, p.bold)) else wrapped
                }
            }
            val n = lines.maxOfOrNull { it.size } ?: 0
            if (n == 0) return
            if (n * LEAD <= bottom - TOP - LEAD - 4.0) room(n * LEAD)
            for (k in 0 until n) {
                room(LEAD)
                for (i in lines.indices) {
                    val p = lines[i].getOrNull(k) ?: continue
                    if (p.s.isEmpty()) continue
                    page.runs.add(Run(cols[i], y + RISE, p.s, if (p.small) SMALL else MAIN, p.bold, if (p.small) SurveyExport.MUTED else SurveyPlan.INK))
                }
                y += LEAD
            }
            y += 3.0
            page.rules.add(Rule(EDGE, y, EDGE + INNER, y, HAIR))
            y += 5.0
        }

        fun heading(s: String) {
            room(LEAD * 2)
            page.runs.add(Run(EDGE, y + RISE, clip(s, INNER, MAIN, true, textW), MAIN, true, SurveyPlan.INK))
            y += LEAD + 2.0
        }

        /** The table is over: a page begun after this does not repeat its column heads. */
        fun end() { heads = null }

        fun box(s: String) {
            val lines = wrap(s, INNER - 24.0, MAIN, true, textW)
            room(lines.size * LEAD + 22.0)
            val top = y
            y += 8.0
            for (line in lines) {
                page.runs.add(Run(EDGE + 12.0, y + RISE, line, MAIN, true, SurveyPlan.INK))
                y += LEAD
            }
            y += 8.0
            val right = EDGE + INNER
            page.rules.add(Rule(EDGE, top, right, top, SurveyPlan.INK))
            page.rules.add(Rule(EDGE, y, right, y, SurveyPlan.INK))
            page.rules.add(Rule(EDGE, top, EDGE, y, SurveyPlan.INK))
            page.rules.add(Rule(right, top, right, y, SurveyPlan.INK))
            y += 6.0
        }

        /** A line whose words wait for the page numbers: [make] is handed each page's number by its tag. */
        fun later(make: (Map<String, Int>) -> String) {
            room(LEAD)
            page.later.add(Later(y + RISE, make))
            y += LEAD
        }

        fun close(): List<Page> {
            val at = LinkedHashMap<String, Int>()
            pages.forEachIndexed { i, p -> at.putIfAbsent(p.tag, i + 1) }
            val m = pages.size
            return pages.mapIndexed { i, p ->
                for (l in p.later) p.runs.add(Run(EDGE, l.y, clip(l.make(at), INNER, SMALL, false, textW), SMALL, false, SurveyExport.MUTED))
                stamp(p, i + 1, m)
                Page(p.tag, p.runs, p.rules, p.photo)
            }
        }

        /** The head and the foot of page [n] of [m]. */
        private fun stamp(p: Open, n: Int, m: Int) {
            val h = p.head
            val state = listOf(h.state, T_PAGE + n + T_OF + m).filter { it.isNotEmpty() }.joinToString(SEP)
            val right = EDGE + INNER
            val wLead = if (h.lead.isEmpty()) 0.0 else textW(h.lead, SMALL, false)
            val wState = textW(state, SMALL, false)
            val free = INNER - maxOf(wLead, wState) - 2 * GUTTER
            p.runs.add(Run(EDGE, EDGE + 16.0, clip(h.left, free, BIG, true, textW), BIG, true, SurveyPlan.INK))
            if (h.under.isNotEmpty()) p.runs.add(Run(EDGE, EDGE + 34.0, clip(h.under, free, MAIN, false, textW), MAIN, false, SurveyPlan.INK))
            if (h.lead.isNotEmpty()) p.runs.add(Run(right - wLead, EDGE + 12.0, h.lead, SMALL, false, SurveyExport.MUTED))
            p.runs.add(Run(right - wState, EDGE + 34.0, state, SMALL, false, SurveyPlan.INK))
            p.rules.add(Rule(EDGE, EDGE + 44.0, right, EDGE + 44.0, SurveyPlan.INK))
            // A foot too long for its one line wraps onto a second, 12 pt above the last and at the same 9 pt, never set
            // smaller and never cut: the hairline and the page's bottom stand that much higher ([open]; the b1–b3
            // pictures, DESIGN-imagemeter §33).
            val lines = feet(h)
            val up = FOOT_LEAD * (lines.size - 1)
            p.rules.add(Rule(EDGE, PAGE_H - EDGE - 14.0 - up, right, PAGE_H - EDGE - 14.0 - up, HAIR))
            lines.forEachIndexed { i, s -> p.runs.add(Run(EDGE, PAGE_H - EDGE - up + FOOT_LEAD * i, s, FOOT, false, SurveyExport.MUTED)) }
        }
    }

    /**
     * [s] in lines no wider than [width], broken at its spaces; a word wider than a line is cut, just after its last
     * dash that fits where it has one ("front–" / "back", a plan's figure name in its narrow column). [textW] measures
     * words of a size, bold or not, in points -- the app's own painter on the phone.
     */
    fun wrap(s: String, width: Double, size: Double, bold: Boolean, textW: (String, Double, Boolean) -> Double): List<String> {
        val out = ArrayList<String>()
        var line = ""
        for (raw in s.split(' ', '\n', '\t', '\r')) {
            var word = raw
            while (word.isNotEmpty()) {
                val tried = if (line.isEmpty()) word else line + SPACE + word
                if (textW(tried, size, bold) <= width) { line = tried; break }
                if (line.isNotEmpty()) { out.add(line); line = ""; continue }
                var k = word.length - 1
                while (k > 1 && textW(word.substring(0, k), size, bold) > width) k--
                if (k < 1) k = 1
                val dash = word.lastIndexOf(DASH, k - 1)
                if (dash > 0) k = dash + 1
                out.add(word.substring(0, k))
                word = word.substring(k)
            }
        }
        if (line.isNotEmpty()) out.add(line)
        return out
    }

    /** [s] as it is where it fits [width], else its start with the ellipsis. */
    fun clip(s: String, width: Double, size: Double, bold: Boolean, textW: (String, Double, Boolean) -> Double): String {
        if (textW(s, size, bold) <= width) return s
        var k = s.length - 1
        while (k > 0 && textW(s.substring(0, k).trimEnd() + DOTS, size, bold) > width) k--
        return s.substring(0, k).trimEnd() + DOTS
    }

    // ------------------------------------------------------------------ what the sheet asks

    /** Whether [s] can be in a file: its four lines are set and it can be squared. */
    fun isSet(prep: SurveyPrep.Prep, s: String, l: Double, w: Double, h: Double): Boolean =
        prep.surfaces[s]?.done() == true && SurveyPrep.frameOf(s, prep, l, w, h) != null

    /** The surfaces a room HAS, in the one order: the six -- or a single photo's one ([SurveyPrep.isPhoto];
     *  DESIGN-imagemeter §35), whose five others were never taken and are neither offered nor called left out. */
    fun surfacesOf(prep: SurveyPrep.Prep): List<String> =
        if (SurveyPrep.isPhoto(prep)) listOf(SurveyPrep.PHOTO_SURFACE) else SurfaceOrder.DISPLAY

    /** The surfaces no file of this room can show, in the one order: their four lines are not set. */
    fun leftOut(prep: SurveyPrep.Prep, l: Double, w: Double, h: Double): List<String> =
        surfacesOf(prep).filter { !isSet(prep, it, l, w, h) }

    /**
     * How many rows each surface has in a document, for the six surfaces: the surveyed marks with every surveyed Line
     * and area that takes a reading, read or not (DESIGN-imagemeter §33.2, m4); the wishes; the wishes and
     * vendor-added marks, of one [trade] where one is picked.
     */
    fun counts(doc: String, prep: SurveyPrep.Prep, trade: String?): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        val p = SheetMarks.prep(prep, audience(doc))
        val tr = if (doc == VENDOR) trade else null
        for (s in SurfaceOrder.DISPLAY) {
            val sf = p.surfaces[s]
            out[s] = when {
                sf == null -> 0
                doc == MARK -> sf.marks.size + sf.meas.count { surveyed(it.extra) && SurveyMeas.key(it) != null }
                else -> items(p, s).count { tr == null || it.trade == tr }
            }
        }
        return out
    }

    /** The surfaces a document starts with: those that are set and have a row of it. */
    fun byDefault(doc: String, prep: SurveyPrep.Prep, trade: String?, l: Double, w: Double, h: Double): List<String> {
        val n = counts(doc, prep, trade)
        return SurfaceOrder.DISPLAY.filter { isSet(prep, it, l, w, h) && (n[it] ?: 0) > 0 }
    }

    /** The trades that have a wish or a vendor-added mark in the room, in the trades' own order. */
    fun trades(prep: SurveyPrep.Prep): List<String> {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.VENDOR)
        val seen = HashSet<String>()
        for (s in SurfaceOrder.DISPLAY) for (r in items(p, s)) r.trade?.let { seen.add(it) }
        return Trades.IDS.filter { it in seen }
    }

    // ------------------------------------------------------------------ the file's name

    /**
     * A file's name without its extension: the client's initials, the room and the project as a drawing's name has
     * them, then the document -- with the estimate's number where the room is frozen under one, the revision for the
     * vendor review of a frozen room, and the [trade] where one is picked ("CA_BED_f4b_vendor-review_R2").
     */
    fun name(doc: String, room: Room, trade: String?): String {
        val f = room.freeze
        val stem = listOf(
            SurveyExport.safePart(room.initials),
            SurveyExport.safePart(SurveyExport.roomToken(room.title)).ifEmpty { ROOM },
            SurveyExport.safePart(room.project),
        ).filter { it.isNotEmpty() }.joinToString(JOIN)
        val e = if (f.frozen && room.estimate > 0) N_E + room.estimate else ""
        return stem + when (doc) {
            MARK -> N_MARK
            CLIENT -> N_WISH + e
            VENDOR -> N_VENDOR + (trade?.let { JOIN + SurveyExport.safePart(it) } ?: "") + (if (f.frozen) N_R + f.revision else "")
            ESTIMATE -> N_SCOPE + e
            else -> throw IllegalArgumentException(doc)
        }
    }

    // ------------------------------------------------------------------ the photo

    private class Kept(val marks: List<SurveyPrep.Mark>, val meas: List<SurveyPrep.Meas>, val chains: List<SurveyPrep.Chain>)

    private val PHOTO_KEPT = setOf(MarkLife.KEY_BORN, Trades.KEY_SUB, Quad.KEY)

    private fun surveyed(extra: Map<String, Any?>): Boolean = Layers.of(extra) == Layers.SURVEY

    private fun rebuilt(p: SurveyPrep.Prep, pick: (String, SurveyPrep.Surface) -> Kept): SurveyPrep.Prep {
        val surfaces = LinkedHashMap<String, SurveyPrep.Surface>()
        for ((s, sf) in p.surfaces) {
            val k = pick(s, sf)
            surfaces[s] = SurveyPrep.Surface(sf.lines, sf.set, k.marks.toMutableList(), sf.extra, k.meas.toMutableList(), sf.measKey, k.chains.toMutableList(), sf.chainsKey)
        }
        return SurveyPrep.Prep(surfaces, p.actual, p.extra, p.extraSurfaces)
    }

    /**
     * THE PREP THE PAINTER IS HANDED for a document's photos ([prep] is the room as the office holds it; the frame and
     * the size of a surface are still taken from that one). It is [SheetMarks.prep] for the document's [audience],
     * and then:
     *  - the room as surveyed loses the Lines, areas and chains of the wish round, which that prep keeps;
     *  - the vendor review of one [trade] keeps that trade's wishes and vendor-added marks only;
     *  - the client's wish list carries, in the place of each code, the wish's NUMBER as its list has it -- running
     *    through the [surfaces] of the file in the one order -- and nothing of a wish but where it is and its shape:
     *    no note, no tie, no answer, no reading (its own size is in her list), and nothing at all on a surface that
     *    is not in the file.
     * The vendor review's and the scope's photos are handed the wishes' own size readings with the rest of that prep;
     * a saved picture draws none of them ([PhotoFigures.saved]: a wish shows no figure there).
     */
    fun photoPrep(doc: String, prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>, trade: String?): SurveyPrep.Prep {
        val p = SheetMarks.prep(prep, audience(doc))
        return when (doc) {
            MARK -> rebuilt(p) { _, sf -> Kept(sf.marks, sf.meas.filter { surveyed(it.extra) }, sf.chains.filter { surveyed(it.extra) }) }
            CLIENT -> numbered(p, on(prep, room, surfaces))
            else -> if (doc != VENDOR || trade == null) p else rebuilt(p) { s, sf ->
                Kept(sf.marks.filter { Trades.of(s, it) == trade }, sf.meas.filter { Trades.of(s, it) == trade }, emptyList())
            }
        }
    }

    private fun numbered(p: SurveyPrep.Prep, on: List<String>): SurveyPrep.Prep {
        var n = 0
        val got = HashMap<String, Kept>()
        for (s in on) {
            val sf = p.surfaces[s] ?: continue
            got[s] = Kept(
                sf.marks.map { n += 1; SurveyPrep.Mark(it.id, it.t, n.toString(), it.x0, it.x1, it.y0, it.y1, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
                sf.meas.map { n += 1; SurveyPrep.Meas(it.id, it.kind, n.toString(), it.pts, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
                sf.chains.map { n += 1; SurveyPrep.Chain(it.id, n.toString(), it.axis, it.nodes, it.snaps, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
            )
        }
        val out = rebuilt(p) { s, _ -> got[s] ?: Kept(emptyList(), emptyList(), emptyList()) }
        for (sf in out.surfaces.values) sf.extra = emptyMap()
        // no reading either: a number stands where the code its readings are filed under stood, and a wish's own size
        // is in her list, never on the photo
        return SurveyPrep.Prep(out.surfaces, LinkedHashMap(), out.extra, out.extraSurfaces)
    }

    // ------------------------------------------------------------------ the pages

    /** The surfaces of a file: those asked for that are set, in the one order whatever order they were asked in. */
    private fun on(prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>): List<String> =
        SurfaceOrder.DISPLAY.filter { it in surfaces && isSet(prep, it, room.l, room.w, room.h) }

    /**
     * THE FILE of document [doc] for the room as it stands: [prep] as the office holds it, the [surfaces] picked (one
     * that is not set is left out), and for the vendor review one [trade] or null for all. Throws for a document
     * that cannot be made ([canMake]). A file with no surface in it has no page -- but the scope of an estimate, whose
     * first page names all six surfaces.
     */
    fun file(doc: String, prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>, trade: String?, textW: (String, Double, Boolean) -> Double): Made {
        if (doc !in DOCS || !canMake(doc, room.freeze, room.estimate)) throw IllegalArgumentException(doc)
        val tr = if (doc == VENDOR) trade else null
        val on = on(prep, room, surfaces)
        val flow = Flow(textW)
        val roomName = SurveyPlan.roomName(room.title)
        when (doc) {
            MARK -> markPages(flow, prep, room, on, roomName)
            CLIENT -> clientPages(flow, prep, room, on, roomName)
            VENDOR -> vendorPages(flow, prep, room, on, tr, T_VENDOR_REVIEW + SEP + roomName, who(room, tr?.let { Trades.name(Tx.EN, it) } ?: T_ALL_TRADES))
            else -> {
                val left = T_SCOPE_FOR + room.estimate + SEP + roomName
                scopePage(flow, prep, room, left)
                vendorPages(flow, prep, room, on, null, left, who(room, T_FOR_OFFICE))
            }
        }
        return Made(name(doc, room, tr), flow.close())
    }

    private fun who(room: Room, lead: String?): String =
        listOf(lead.orEmpty(), room.initials.orEmpty().trim(), room.project.orEmpty().trim()).filter { it.isNotEmpty() }.joinToString(SEP)

    private fun capturedDay(room: Room): String =
        runCatching { SurveyExport.drawn(LocalDate.parse(room.captured.take(10))) }.getOrDefault(room.captured)

    private fun frozenDay(f: RoomFreeze.Freeze): String =
        QuoteStage.instantOf(f.frozenAt)?.atZone(QuoteStage.IST)?.toLocalDate()?.let { SurveyExport.drawn(it) }.orEmpty()

    /** Where the room stands, for the office and the vendor: "R2 · 06 Dec 2026" while frozen, else the room's state. */
    private fun revision(f: RoomFreeze.Freeze): String =
        if (f.frozen) listOf(T_R + f.revision, frozenDay(f)).filter { it.isNotEmpty() }.joinToString(SEP) else RoomFreeze.state(Tx.EN, f)

    /** A surface as a file names it: "Front wall" -- and a single photo's one surface "Photo" ([SurveyPrep.photoName]). */
    private fun surfaceName(prep: SurveyPrep.Prep, s: String): String = SurveyPrep.photoName(Tx.EN, prep, s) ?: SurveyPrep.NAME[s] ?: s

    /**
     * A surface's size as it was MEASURED, "3319 × 2677 mm" -- null where the surface is squared from a reference of
     * known size: that size is worked out through the photo, and no file prints a figure nobody read. Null as well for
     * a single photo squared without a measure ([SurveyPrep.photoNominal]): its a x b are no size at all.
     */
    private fun sizeOf(prep: SurveyPrep.Prep, s: String, room: Room): String? {
        val f = SurveyPrep.frameOf(s, prep, room.l, room.w, room.h) ?: return null
        if (f.ref != null || SurveyPrep.photoNominal(prep, s)) return null
        return Math.round(f.a).toString() + TIMES + Math.round(f.b) + T_MM
    }

    private fun under(prep: SurveyPrep.Prep, s: String, room: Room): String =
        surfaceName(prep, s) + (sizeOf(prep, s, room)?.let { SEP + it } ?: "")

    private fun read(p: SurveyPrep.Prep, key: String): String {
        val v = p.actual[key]
        return if (v != null && SurveyPrep.valid(v)) Math.round(v).toString() else ""
    }

    /** One row of the wish round: a mark, a Line or an area, or a chain, from the prep of its audience. */
    private class Item(val id: String, val code: String, val name: String, val trade: String?, val vadd: Boolean, val own: String?, val mark: SurveyPrep.Mark?)

    private fun vadd(extra: Map<String, Any?>): Boolean = extra[MarkLife.KEY_BORN] == MarkLife.VADD

    private fun items(p: SurveyPrep.Prep, s: String): List<Item> {
        val sf = p.surfaces[s] ?: return emptyList()
        val out = ArrayList<Item>()
        for (e in sf.marks) out.add(Item(e.id, e.code, MarkTypes.displayName(Tx.EN, s, e), Trades.of(s, e), vadd(e.extra), MarkLife.noteOf(e.extra).trim().ifEmpty { null }, e))
        for (m in sf.meas) out.add(Item(m.id, m.code, SurveyMeas.typeName(Tx.EN, m), Trades.of(s, m), vadd(m.extra), null, null))
        for (c in sf.chains) out.add(Item(c.id, c.code, SurveyChain.listName(Tx.EN, s, c, false), null, vadd(c.extra), null, null))
        return out
    }

    /** The heads of a Mark page's table of marks: a wall's, and a floor's or a ceiling's ([SurveyPrep.isPlan]). */
    private val MARK_HEADS = listOf(T_CODE, T_WHAT, T_WIDTH, T_HEIGHT, T_FROM_CORNER, T_FROM_FLOOR_CEILING, T_DEPTH)
    private val PLAN_HEADS = listOf(T_CODE, T_WHAT, T_WIDTH, T_DEPTH, T_FROM_SIDE_WALL, T_FROM_FRONT_BACK, T_HEIGHT_DROP)
    private val MARK_COLS = doubleArrayOf(0.12, 0.19, 0.10, 0.10, 0.17, 0.18, 0.14)
    private val LINE_HEADS = listOf(T_CODE, T_WHAT, T_MEASUREMENT, T_READING, T_TRADE, T_NOTE)
    private val LINE_COLS = doubleArrayOf(0.12, 0.19, 0.14, 0.11, 0.18, 0.26)

    /**
     * The column of the table of marks a figure stands in, by its ROLE ([MarkDims.Role]): across, with a four-corner
     * mark's bottom and top sides; up (a plan: front to back), with its left and right sides; from a corner (a plan: a
     * side wall); from the floor or the ceiling (a plan: the front or the back wall), with a Beam's drop; and the rest
     * -- a depth, a height on a plan, a diagonal, a key this build has no drawing for.
     */
    private fun column(d: MarkDims.Dim): Int = when (d.role) {
        MarkDims.Role.WIDTH -> 2
        MarkDims.Role.HEIGHT -> 3
        MarkDims.Role.SIDE -> if (Quad.SIDES.indexOf(d.key) % 2 == 0) 2 else 3
        MarkDims.Role.OFF_H -> 4
        MarkDims.Role.OFF_V, MarkDims.Role.DROP -> 5
        else -> 6
    }

    /** A surveyed mark's or Line's own note, small in quotes -- none where a `vis` keeps it in the office, as [SheetMarks] keeps it. */
    private fun ownNote(extra: Map<String, Any?>): List<Part> {
        val said = MarkLife.noteOf(extra).trim()
        return if (said.isEmpty() || extra.containsKey(MarkLife.KEY_VIS)) emptyList() else listOf(Part(QUOTE_OPEN + said + QUOTE_CLOSE, small = true))
    }

    /**
     * THE ROOM AS SURVEYED (`t1a`, DESIGN-imagemeter §33): a row per surveyed mark -- its code; its type, and small
     * under it its trade and its note, both from the office's record of that very mark, the note only where it is not
     * Office only; then each figure the mark asks for ([MarkDims.of]) in the column of its role ([column]) -- a
     * four-corner mark's bottom and top sides under Width, its left and right sides under Height, its diagonal under
     * Depth. A figure is its reading, the number alone, and small under it its own name, unless the name says no more
     * than the head. A figure the mark asks for and nobody read is BLANK with its name still under it; "–" where the
     * mark asks nothing of the column. A floor or a ceiling has the plan's heads. Then the Lines and the areas, each
     * with what it measures (length, perimeter -- never square metres), its reading, blank where unread, its trade and
     * its note. A chain and a Tape are on the photo only. Never a figure from the photo.
     */
    private fun markPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, roomName: String) {
        val p = photoPrep(MARK, prep, room, on, null)
        for (s in on) {
            val f = SurveyPrep.frameOf(s, prep, room.l, room.w, room.h) ?: continue
            flow.open(s, Head(T_MARK + SEP + roomName, under(prep, s, room), who(room, null), T_CAPTURED + capturedDay(room), T_FOOT_MARK), s)
            val sf = p.surface(s)
            val lines = sf.meas.filter { SurveyMeas.key(it) != null }
            if (sf.marks.isEmpty() && lines.isEmpty()) {
                flow.para(T_NONE_MARK, MAIN, false, SurveyExport.MUTED)
                continue
            }
            if (sf.marks.isNotEmpty()) {
                val heads = if (SurveyPrep.isPlan(s)) PLAN_HEADS else MARK_HEADS
                flow.table(heads, MARK_COLS)
                for (e in sf.marks) {
                    val office = prep.markById(e.id)?.second ?: e
                    val dims = MarkDims.of(s, e, f.a, f.b)
                    val what = listOf(Part(MarkTypes.displayName(Tx.EN, s, e)), Part(Trades.name(Tx.EN, Trades.of(s, office)), small = true)) + ownNote(office.extra)
                    val figures = (2 until heads.size).map { c ->
                        dims.filter { column(it) == c }.flatMap { d ->
                            val name = d.what(Tx.EN)
                            listOf(Part(read(p, d.code))) + if (name.equals(heads[c], ignoreCase = true)) emptyList() else listOf(Part(name, small = true))
                        }.ifEmpty { listOf(Part(DASH)) }
                    }
                    flow.row(listOf(listOf(Part(e.code, bold = true)), what) + figures)
                }
                flow.end()
            }
            if (lines.isNotEmpty()) {
                flow.gap(6.0)
                flow.table(LINE_HEADS, LINE_COLS)
                for (m in lines) {
                    val measures = SurveyMeas.measures(m).firstOrNull()?.what?.invoke(Tx.EN).orEmpty()
                    flow.row(listOf(
                        listOf(Part(m.code, bold = true)),
                        listOf(Part(SurveyMeas.typeName(Tx.EN, m))),
                        listOf(Part(measures)),
                        listOf(Part(read(p, SurveyMeas.key(m).orEmpty()))),
                        listOf(Part(Trades.name(Tx.EN, Trades.of(s, m)), small = true)),
                        ownNote(m.extra),
                    ))
                }
                flow.end()
            }
        }
    }

    /**
     * The heads of the vendor's table and of the scope's (`t3`, `t4`), and of the client's (`b1`). Wished size is read
     * from the file's own prep, which carries a wish's own size and no other reading ([SheetMarks.wishRound]); Tied to
     * from the office's record ([tied]) in all three, so the vendor's copy needs no `tied` key (DESIGN-imagemeter §33).
     */
    private val VENDOR_HEADS = listOf(T_CODE, T_WHAT, T_LAYER, T_TRADE, T_WISHED, T_TIED, T_ANSWER)
    private val VENDOR_COLS = doubleArrayOf(0.10, 0.15, 0.11, 0.14, 0.15, 0.14, 0.21)
    private val CLIENT_HEADS = listOf(T_NO, T_WISH_HEAD, T_WISHED, T_NOTE, T_TIED, T_CODE, T_ANSWER)
    private val CLIENT_COLS = doubleArrayOf(0.05, 0.19, 0.15, 0.17, 0.11, 0.10, 0.23)

    /**
     * The figures of mark [e] on surface [s] that [p] holds a reading of, each small, its name and its reading ("width
     * 1500") -- one nobody read is left out; [keep] says which of the mark's figures ([MarkDims.of]) are wanted. [ab]
     * is the surface's size ([SurveyPrep.sizeOf]).
     */
    private fun figures(p: SurveyPrep.Prep, s: String, ab: DoubleArray, e: SurveyPrep.Mark, keep: (MarkDims.Dim) -> Boolean): List<Part> =
        MarkDims.of(s, e, ab[0], ab[1]).filter(keep).mapNotNull { d -> read(p, d.code).ifEmpty { null }?.let { Part(d.what(Tx.EN) + SPACE + it, small = true) } }

    /**
     * A wish's own size, as it was given on site -- the figures its round ([SheetMarks.wishRound]) carries, blank where
     * none was given. A mark the vendor added has none: "–" in the [scope] alone, whose foot says what it means, blank
     * in the vendor's review (wish-size §3, the b2 and b3 pictures). Never a reading of the room.
     */
    private fun wished(p: SurveyPrep.Prep, s: String, ab: DoubleArray, r: Item, scope: Boolean = false): List<Part> =
        if (r.vadd) (if (scope) listOf(Part(DASH)) else emptyList()) else r.mark?.let { e -> figures(p, s, ab, e) { true } }.orEmpty()

    /**
     * What a wish is tied to, by its NAME -- never by a code: THE SURFACE IT IS ON ("Front wall"; [Layers.TIE_SURFACE]),
     * with no size, for the page's own head has the wall's; or a surveyed thing, and for the vendor and the office
     * ([sizes]) its width and its height small under the name, a four-corner mark's sides, as they were READ: from the
     * office's record ([prep]), an unread one left out (wish-size §4 choice 20). A WISH TIED TO NOTHING SAYS SO, "Not
     * tied" (Amit, 16 Dec 2026: "export - tied to is blank"; DESIGN-imagemeter §34) -- the cell is blank only where
     * nothing can be tied: a mark the vendor added, and a wished Line, area or chain.
     */
    private fun tied(prep: SurveyPrep.Prep, s: String, ab: DoubleArray, r: Item, sizes: Boolean): List<Part> {
        val e = r.mark?.takeIf { !r.vadd } ?: return emptyList()
        if (Layers.tiedToSurface(prep, e.id)) return listOf(Part(surfaceName(prep, s)))
        val t = Layers.tiedTo(prep, e.id) ?: return listOf(Part(T_NOT_TIED))
        return listOf(Part(MarkTypes.displayName(Tx.EN, s, t))) + if (sizes) figures(prep, s, ab, t) { column(it) <= 3 } else emptyList()
    }

    /** A vendor-added mark has no answer: the column holds its own note. A wish has the vendor's answer, or none yet. */
    private fun answer(sf: SurveyPrep.Surface, r: Item): List<Part> {
        if (r.vadd) return r.own?.let { listOf(Part(QUOTE_OPEN + it + QUOTE_CLOSE, small = true)) } ?: emptyList()
        val a = Layers.answerOn(sf, r.id) ?: return listOf(Part(T_NO_ANSWER))
        val said = a.note.trim()
        val word = Part(Layers.answerWord(Tx.EN, a.ans))
        return if (said.isEmpty()) listOf(word) else listOf(word, Part(QUOTE_OPEN + said + QUOTE_CLOSE, small = true))
    }

    /**
     * A row of the vendor's table and of the scope's ([scope]): the code; what it is; its layer, Wish list or Vendor
     * review; its trade; its wished size ([wished]); what it is tied to ([tied]); the answer. A wish's own note is not
     * the vendor's.
     */
    private fun vendorRow(prep: SurveyPrep.Prep, p: SurveyPrep.Prep, s: String, ab: DoubleArray, r: Item, scope: Boolean = false): List<List<Part>> = listOf(
        listOf(Part(r.code, bold = true)),
        listOf(Part(r.name)),
        listOf(Part(if (r.vadd) T_VENDOR_REVIEW else T_WISH_LIST)),
        r.trade?.let { listOf(Part(Trades.name(Tx.EN, it), small = true)) }.orEmpty(),
        wished(p, s, ab, r, scope),
        tied(prep, s, ab, r, true),
        answer(p.surface(s), r),
    )

    /**
     * THE VENDOR REVIEW (`t3`), a page per surface: each wish and each vendor-added mark -- its code, what it is, its
     * layer and its trade, the wish's own size as given on site, what it is tied to with that thing's measured size,
     * and the vendor's answer with the answer's note. No vendor is named.
     */
    private fun vendorPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, trade: String?, left: String, lead: String) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.VENDOR)
        for (s in on) {
            flow.open(s, Head(left, under(prep, s, room), lead, revision(room.freeze), T_FOOT_VENDOR), s)
            val rows = items(p, s).filter { trade == null || it.trade == trade }
            if (rows.isEmpty()) {
                flow.para(T_NONE_VENDOR, MAIN, false, SurveyExport.MUTED)
                continue
            }
            val ab = SurveyPrep.sizeOf(s, prep, room.l, room.w, room.h)
            flow.table(VENDOR_HEADS, VENDOR_COLS)
            for (r in rows) flow.row(vendorRow(prep, p, s, ab, r))
            flow.end()
        }
    }

    /** What a wish is, in plain words: its type with its kind ("Carpentry unit · Study"). */
    private fun clientWhat(s: String, r: Item): String {
        val e = r.mark
        val type = e?.let { MarkTypes.typeName(Tx.EN, it.t) }
        return if (e != null && type != null && MarkTypes.subOf(s, e) != null && !r.name.startsWith(type)) type + SEP + r.name else r.name
    }

    private fun elsewhere(prep: SurveyPrep.Prep, a: Int, b: Int, s: String, page: Int?): String {
        val which = when {
            a == b -> T_WISH + a + T_IS_ON
            b == a + 1 -> T_WISHES + a + T_AND + b + T_ARE_ON
            else -> T_WISHES + a + T_TO + b + T_ARE_ON
        }
        return which + surfaceName(prep, s) + (page?.let { T_PAGE_REF + it } ?: "") + STOP
    }

    /**
     * THE CLIENT'S WISH LIST (`b1`), a page per surface: each wish NUMBERED as on its photo -- the numbers run through
     * the surfaces of the file in the one order -- and named in plain words ([clientWhat]), its own size as given on
     * site ([wished]), its own note where one may reach the client, the thing in the room it is tied to BY ITS NAME
     * alone ([tied]), its mark code, and the vendor's answer and the answer's note (Amit, 14 and 15 Dec 2026). Never a
     * vendor's name, a measured size, a revision number or an office note, and no vendor-added mark; the estimate's
     * number is the only number of the room it carries.
     */
    private fun clientPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, roomName: String) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.CLIENT)
        val f = room.freeze
        val state = if (f.frozen && room.estimate > 0) listOf(T_ESTIMATE_E + room.estimate, frozenDay(f)).filter { it.isNotEmpty() }.joinToString(SEP) else T_NOT_FROZEN
        val first = LinkedHashMap<String, Int>()
        val count = LinkedHashMap<String, Int>()
        var n = 0
        for (s in on) {
            val c = items(p, s).size
            first[s] = n + 1
            count[s] = c
            n += c
        }
        for (s in on) {
            flow.open(s, Head(T_WISH_LIST + SEP + roomName, surfaceName(prep, s), who(room, T_FOR_CLIENT), state, T_FOOT_CLIENT), s)
            val rows = items(p, s)
            if (rows.isEmpty()) flow.para(T_NONE_WISH, MAIN, false, SurveyExport.MUTED)
            else {
                val sf = p.surface(s)
                val ab = SurveyPrep.sizeOf(s, prep, room.l, room.w, room.h)
                flow.table(CLIENT_HEADS, CLIENT_COLS)
                rows.forEachIndexed { i, r ->
                    flow.row(listOf(
                        listOf(Part((first.getValue(s) + i).toString(), bold = true)),
                        listOf(Part(clientWhat(s, r))),
                        wished(p, s, ab, r),
                        r.own?.let { listOf(Part(QUOTE_OPEN + it + QUOTE_CLOSE, small = true)) }.orEmpty(),
                        tied(prep, s, ab, r, false),
                        listOf(Part(r.code)),
                        answer(sf, r),
                    ))
                }
                flow.end()
            }
            for (o in on) {
                val c = count.getValue(o)
                if (o == s || c == 0) continue
                val a = first.getValue(o)
                flow.later { at -> elsewhere(prep, a, a + c - 1, o, at[o]) }
            }
        }
    }

    /**
     * THE SCOPE OF AN ESTIMATE (`t4`), page 1: all six surfaces ([surfacesOf]) named in the one order, each with its wishes and its
     * vendor marks in the vendor's columns ([vendorRow]) -- or that nothing of it is in this scope, or that its four
     * lines are not set (what it holds is listed all the same: it is in the scope, only its photo cannot be squared);
     * the tally; and, boxed, that there are NO AMOUNTS in the file. The photo pages follow it.
     */
    private fun scopePage(flow: Flow, prep: SurveyPrep.Prep, room: Room, left: String) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.VENDOR)
        val f = room.freeze
        flow.open(SCOPE, Head(left, T_FOR_OFFICE + SEP + T_R + f.revision + T_IS_IN + room.estimate + STOP, who(room, null), frozenDay(f), T_FOOT_SCOPE), null)
        flow.table(VENDOR_HEADS, VENDOR_COLS)
        var wishes = 0
        var answered = 0
        var vmarks = 0
        for (s in surfacesOf(prep)) {
            val rows = items(p, s)
            val set = isSet(prep, s, room.l, room.w, room.h)
            flow.heading(surfaceName(prep, s).uppercase() + if (!set) T_NOT_SET else if (rows.isEmpty()) T_NOTHING else "")
            val sf = p.surfaces[s] ?: continue
            val ab = SurveyPrep.sizeOf(s, prep, room.l, room.w, room.h)
            for (r in rows) {
                flow.row(vendorRow(prep, p, s, ab, r, scope = true))
                if (r.vadd) vmarks += 1 else {
                    wishes += 1
                    if (Layers.answerOn(sf, r.id) != null) answered += 1
                }
            }
        }
        flow.end()
        flow.gap(6.0)
        flow.para(T_WISHES + wishes + T_ANSWERED + answered + T_OF + wishes + T_VMARKS + vmarks, MAIN, true, SurveyPlan.INK)
        flow.gap(8.0)
        flow.box(T_NO_AMOUNTS)
    }
}

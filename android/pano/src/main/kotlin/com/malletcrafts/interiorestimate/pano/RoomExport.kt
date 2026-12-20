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
 * under Wished size alone (DESIGN-imagemeter §33), and since §37 a vendor's suggestion's own size the same way. No
 * amount is ever printed.
 *
 * EVERY FILE CAN BE OF ONE TRADE (Amit, 18 Dec 2026: "why wish list export does not have trade filter?";
 * DESIGN-imagemeter §37): a row's trade is read from the office's record of that very thing ([tradeOf]) -- the
 * client's copy keeps no `cat` -- and a file of one trade holds that trade's rows alone, on its photos too.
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
     * and dotted while it is open; null for the room as surveyed, which is drawn as a saved picture is. THE CLIENT'S
     * FILE IS DRAWN STRONG (Amit, 18 Dec 2026: "client wish list is very dim on export. it should be visible.";
     * Layers.STRONG_W; DESIGN-imagemeter §37): each wish solid over a dark casing, filled, and numbered on a disc.
     */
    fun look(doc: String, frozen: Boolean): Layers.Look? = when (doc) {
        CLIENT -> Layers.Look(Layers.WISH, frozen, strong = true)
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
     * of it, and [name], [file], [counts] and [audience] refuse it like any word they do not know; [trades] alone
     * reads it, as every document at once.
     */
    const val ALL = "all"

    /**
     * What `All` writes: every document that can be made of the room as it stands, in [DOCS]' order, each with the
     * surfaces its own choice in the sheet starts with ([byDefault], of the one [trade] picked or of every trade --
     * DESIGN-imagemeter §37) -- so each file is the file that choice makes. A document is in by the rule its own
     * Preview button goes by: it [canMake], and it has a surface to show (the scope of an estimate has its page
     * whatever the surfaces). What is not in is LEFT OUT, and the sheet names it.
     */
    fun allOf(prep: SurveyPrep.Prep, freeze: RoomFreeze.Freeze, estimate: Int, trade: String?, l: Double, w: Double, h: Double): List<Pair<String, List<String>>> =
        DOCS.mapNotNull { d ->
            val on = byDefault(d, prep, trade, l, w, h)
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
    private const val T_ID = "Id" // text:value the file IS the document: English for good (decision 4)
    private const val T_WISH_HEAD = "Wish" // text:value the file IS the document: English for good (decision 4)
    private const val T_CLIENT_NOTE = "Client's note" // text:value the file IS the document: English for good (decision 4)
    private const val T_ANSWER = "Vendor's answer" // text:value the file IS the document: English for good (decision 4)
    private const val T_NO = "No." // text:value the file IS the document: English for good (decision 4)
    private const val T_REVIEWED = "Reviewed: " // text:value the file IS the document: English for good (decision 4)
    private const val T_NOT_REVIEWED = "Not reviewed" // text:value the file IS the document: English for good (decision 4)
    private const val T_ADDED = "Added by the vendor" // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_MARK = "Sizes in mm, as measured on site. Blank = not measured. – = does not apply." // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_CLIENT = "Each wish is shown where it was marked on the photo. A wished size is the size asked for on site, in mm: it was not measured. Blank: no size given." // text:value the file IS the document: English for good (decision 4)
    private const val T_FOOT_VENDOR = "Sizes in mm. A surveyed thing's size, or a wall's, is as measured on site. A wish's or a suggestion's size was given on site, not measured; blank: not given." // text:value the file IS the document: English for good (decision 4)
    private const val T_SUGGESTED = "Suggested on review" // text:value the file IS the document: English for good (decision 4)
    private const val T_SUGGESTED_WORD = "Suggested" // text:value the file IS the document: English for good (decision 4)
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
    private const val HYPHEN = "-" // text:value a glyph of the file: an id is cut after one of its hyphens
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
    private const val N_PHOTO = "photo" // text:value a part of a file name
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
        /** The room's code in the project ([MarkIds.codes]) and a single photo's place among the room's photos (0: a 360). */
        val code: String, val photo: Int,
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

        /**
         * Room for [h] and [keep] more -- what comes next, kept on the page with it, so that a heading never stands
         * alone at a page's foot (DESIGN-imagemeter §36) -- where the two fit a page under its column heads; else room
         * for [h] alone.
         */
        private fun room(h: Double, keep: Double) = room(h + if (h + keep <= bottom - TOP - LEAD - 4.0) keep else 0.0)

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
         * A row's cells, each wrapped to its column. An empty part that another part of its cell follows keeps its one
         * line, empty -- a figure nobody read stands blank with its name under it (DESIGN-imagemeter §33).
         */
        private fun lines(cells: List<List<Part>>): List<List<Part>> = cells.mapIndexed { i, parts ->
            val width = cols[i + 1] - cols[i] - GUTTER
            parts.flatMapIndexed { j, p ->
                val wrapped = wrap(p.s, width, if (p.small) SMALL else MAIN, p.bold, textW).map { Part(it, p.small, p.bold) }
                if (wrapped.isEmpty() && j < parts.size - 1) listOf(Part("", p.small, p.bold)) else wrapped
            }
        }

        /** How tall [cells] stand as a row of the table, the rule under it included: what a heading keeps with it. */
        fun tall(cells: List<List<Part>>): Double = (lines(cells).maxOfOrNull { it.size } ?: 0) * LEAD + 8.0

        /**
         * One row ([lines]): kept whole where it fits a page, else cut line by line; [keep] is what comes next and is
         * kept on its page with it ([room]) -- a heading row with its first row.
         */
        fun row(cells: List<List<Part>>, keep: Double = 0.0) {
            val lines = lines(cells)
            val n = lines.maxOfOrNull { it.size } ?: 0
            if (n == 0) return
            if (n * LEAD <= bottom - TOP - LEAD - 4.0) room(n * LEAD, keep)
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

        /** A heading, on one line; [keep] is what comes next, kept on its page with it ([room]) -- one line at the least. */
        fun heading(s: String, keep: Double = LEAD) {
            room(LEAD, keep)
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
     * dash or hyphen that fits where it has one ("front–" / "back", a plan's figure name in its narrow column;
     * "DOOR-1-" / "MB-FR-1", an id in its column, DESIGN-imagemeter §36). [textW] measures words of a size, bold or
     * not, in points -- the app's own painter on the phone.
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
                val dash = maxOf(word.lastIndexOf(DASH, k - 1), word.lastIndexOf(HYPHEN, k - 1))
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
     * The trade of each row surface [s] has in document [doc], [p] being the prep of that document's audience: the
     * surveyed marks with every surveyed Line and area that takes a reading, read or not (DESIGN-imagemeter §33.2,
     * m4), in the Mark file; the rows of the wish round in the other three. Each trade is read from the office's
     * record ([prep], [tradeOf]); a chain has none.
     */
    private fun rowTrades(doc: String, prep: SurveyPrep.Prep, p: SurveyPrep.Prep, s: String): List<String?> {
        val sf = p.surfaces[s] ?: return emptyList()
        return if (doc == MARK) sf.marks.map { tradeOf(prep, s, it) } +
            sf.meas.filter { surveyed(it.extra) && SurveyMeas.key(it) != null }.map { tradeOf(prep, s, it) }
        else items(p, s, prep).map { it.trade }
    }

    /**
     * How many rows each surface has in a document, for the six surfaces ([rowTrades]): the surveyed marks with every
     * surveyed Line and area that takes a reading; the wishes, with the vendor's suggestions since DESIGN-imagemeter
     * §37; the wishes and vendor-added marks -- of one [trade] where one is picked, in EVERY document since §37.
     */
    fun counts(doc: String, prep: SurveyPrep.Prep, trade: String?): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        val p = SheetMarks.prep(prep, audience(doc))
        for (s in SurfaceOrder.DISPLAY) out[s] = rowTrades(doc, prep, p, s).count { trade == null || it == trade }
        return out
    }

    /** The surfaces a document starts with: those that are set and have a row of it, of [trade] where one is picked. */
    fun byDefault(doc: String, prep: SurveyPrep.Prep, trade: String?, l: Double, w: Double, h: Double): List<String> {
        val n = counts(doc, prep, trade)
        return SurfaceOrder.DISPLAY.filter { isSet(prep, it, l, w, h) && (n[it] ?: 0) > 0 }
    }

    /**
     * THE TRADES MARKED IN THE ROOM for document [doc] -- for every document at once under [ALL] -- in the trades' own
     * order: the trades of its rows ([rowTrades]), and the sheet's Trade row offers these alone (Amit, 18 Dec 2026:
     * "why wish list export does not have trade filter?"; DESIGN-imagemeter §37).
     */
    fun trades(doc: String, prep: SurveyPrep.Prep): List<String> {
        val seen = HashSet<String>()
        for (d in if (doc == ALL) DOCS else listOf(doc)) {
            val p = SheetMarks.prep(prep, audience(d))
            for (s in SurfaceOrder.DISPLAY) rowTrades(d, prep, p, s).filterNotNullTo(seen)
        }
        return Trades.IDS.filter { it in seen }
    }

    // ------------------------------------------------------------------ the file's name

    /**
     * A file's name without its extension: the client's initials, the room and the project as a drawing's name has
     * them, then the document -- with the [trade] where one is picked, in every document since DESIGN-imagemeter §37,
     * the estimate's number where the room is frozen under one, and the revision for the vendor review of a frozen
     * room ("CA_BED_f4b_vendor-review_carpentry_R2", "CA_BED_f4b_wish-list_carpentry_E3"). A SINGLE PHOTO'S number
     * follows the project ("CA_BED_f4b_photo-1_mark"), as it follows the room's code in every id of the file
     * (`B-PH-1`): the room's other photos, and its 360, are not named alike (Amit, 20 Dec 2026: "Make sure single foto
     * works exactly as each face of 360 split"; DESIGN-imagemeter §38).
     */
    fun name(doc: String, room: Room, trade: String?): String {
        val f = room.freeze
        val stem = listOf(
            SurveyExport.safePart(room.initials),
            SurveyExport.safePart(SurveyExport.roomToken(room.title)).ifEmpty { ROOM },
            SurveyExport.safePart(room.project),
            if (room.photo > 0) N_PHOTO + PART + room.photo else "",
        ).filter { it.isNotEmpty() }.joinToString(JOIN)
        val e = if (f.frozen && room.estimate > 0) N_E + room.estimate else ""
        val t = trade?.let { JOIN + SurveyExport.safePart(it) } ?: ""
        return stem + when (doc) {
            MARK -> N_MARK + t
            CLIENT -> N_WISH + t + e
            VENDOR -> N_VENDOR + t + (if (f.frozen) N_R + f.revision else "")
            ESTIMATE -> N_SCOPE + t + e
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
     *  - a file of one [trade] keeps that trade's marks, Lines and areas only (each trade read by [tradeOf]): the
     *    vendor review's since §32, every document's since DESIGN-imagemeter §37 -- a Tape and a chain have no trade
     *    and stay off such a photo;
     *  - the client's wish list carries, in the place of each code, the wish's NUMBER as its list has it -- running
     *    through the [surfaces] of the file in the one order, on each in the order of its list ([clientOrder]: the
     *    wishes by their groups, then the vendor's suggestions) -- and nothing of a wish but where it is and its shape:
     *    no note, no tie, no answer, no reading (its own size is in the client's list), and nothing at all on a
     *    surface that is not in the file.
     * The vendor review's and the scope's photos are handed the wishes' own size readings with the rest of that prep;
     * a saved picture draws none of them ([PhotoFigures.saved]: a wish shows no figure there).
     */
    fun photoPrep(doc: String, prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>, trade: String?): SurveyPrep.Prep {
        val p = SheetMarks.prep(prep, audience(doc))
        return when (doc) {
            MARK -> rebuilt(p) { s, sf ->
                Kept(sf.marks.filter { trade == null || tradeOf(prep, s, it) == trade },
                    sf.meas.filter { surveyed(it.extra) && (trade == null || tradeOf(prep, s, it) == trade) },
                    sf.chains.filter { surveyed(it.extra) && trade == null })
            }
            CLIENT -> numbered(prep, p, on(prep, room, surfaces), trade)
            else -> if (trade == null) p else rebuilt(p) { s, sf ->
                Kept(sf.marks.filter { tradeOf(prep, s, it) == trade }, sf.meas.filter { tradeOf(prep, s, it) == trade }, emptyList())
            }
        }
    }

    /**
     * [p], the client's prep, with each wish's code replaced by its number in the client's list -- the order of
     * [clientPages]: the surfaces [on], and on each its rows of [trade] (all where none is picked) as [clientOrder]
     * lists them, read from the office's [prep]. A row of another trade is not on the photo.
     */
    private fun numbered(prep: SurveyPrep.Prep, p: SurveyPrep.Prep, on: List<String>, trade: String?): SurveyPrep.Prep {
        var n = 0
        val no = HashMap<String, String>()
        for (s in on) for (r in clientOrder(prep, s, clientRows(prep, p, s, trade))) { n += 1; no[r.id] = n.toString() }
        val got = HashMap<String, Kept>()
        for (s in on) {
            val sf = p.surfaces[s] ?: continue
            got[s] = Kept(
                sf.marks.filter { it.id in no }.map { SurveyPrep.Mark(it.id, it.t, no.getValue(it.id), it.x0, it.x1, it.y0, it.y1, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
                sf.meas.filter { it.id in no }.map { SurveyPrep.Meas(it.id, it.kind, no.getValue(it.id), it.pts, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
                sf.chains.filter { it.id in no }.map { SurveyPrep.Chain(it.id, no.getValue(it.id), it.axis, it.nodes, it.snaps, it.extra.filterKeys { k -> k in PHOTO_KEPT }) },
            )
        }
        val out = rebuilt(p) { s, _ -> got[s] ?: Kept(emptyList(), emptyList(), emptyList()) }
        for (sf in out.surfaces.values) sf.extra = emptyMap()
        // no reading either: a number stands where the code its readings are filed under stood, and a wish's own size
        // is in the client's list, never on the photo
        return SurveyPrep.Prep(out.surfaces, LinkedHashMap(), out.extra, out.extraSurfaces)
    }

    // ------------------------------------------------------------------ the pages

    /** The surfaces of a file: those asked for that are set, in the one order whatever order they were asked in. */
    private fun on(prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>): List<String> =
        SurfaceOrder.DISPLAY.filter { it in surfaces && isSet(prep, it, room.l, room.w, room.h) }

    /**
     * THE FILE of document [doc] for the room as it stands: [prep] as the office holds it, the [surfaces] picked (one
     * that is not set is left out), and one [trade] or null for all -- in every document since DESIGN-imagemeter §37,
     * the vendor review's alone before. Throws for a document that cannot be made ([canMake]). A file with no surface
     * in it has no page -- but the scope of an estimate, whose first page names all six surfaces.
     */
    fun file(doc: String, prep: SurveyPrep.Prep, room: Room, surfaces: Collection<String>, trade: String?, textW: (String, Double, Boolean) -> Double): Made {
        if (doc !in DOCS || !canMake(doc, room.freeze, room.estimate)) throw IllegalArgumentException(doc)
        val on = on(prep, room, surfaces)
        val flow = Flow(textW)
        val roomName = SurveyPlan.roomName(room.title)
        when (doc) {
            MARK -> markPages(flow, prep, room, on, roomName, trade)
            CLIENT -> clientPages(flow, prep, room, on, roomName, trade)
            VENDOR -> vendorPages(flow, prep, room, on, trade, T_VENDOR_REVIEW + SEP + roomName, who(room, trade?.let { Trades.name(Tx.EN, it) } ?: T_ALL_TRADES))
            else -> {
                val left = T_SCOPE_FOR + room.estimate + SEP + roomName
                scopePage(flow, prep, room, left, trade)
                // the scope's table is printed ONCE (Amit, 17 Dec 2026): each surface's page is its photo alone
                for (s in on) flow.open(s, Head(left, under(prep, s, room), who(room, T_FOR_OFFICE, trade), revision(room.freeze), T_FOOT_VENDOR), s)
            }
        }
        return Made(name(doc, room, trade), flow.close())
    }

    /**
     * A page's lead line: [lead], then the one [trade] picked, by its name (DESIGN-imagemeter §37: a file of one trade
     * says which), the client's initials and the project's code.
     */
    private fun who(room: Room, lead: String?, trade: String? = null): String =
        listOf(lead.orEmpty(), trade?.let { Trades.name(Tx.EN, it) }.orEmpty(), room.initials.orEmpty().trim(), room.project.orEmpty().trim())
            .filter { it.isNotEmpty() }.joinToString(SEP)

    private fun capturedDay(room: Room): String =
        runCatching { SurveyExport.drawn(LocalDate.parse(room.captured.take(10))) }.getOrDefault(room.captured)

    private fun frozenDay(f: RoomFreeze.Freeze): String =
        QuoteStage.instantOf(f.frozenAt)?.atZone(QuoteStage.IST)?.toLocalDate()?.let { SurveyExport.drawn(it) }.orEmpty()

    /** Where the room stands, for the office and the vendor: "R2 · 06 Dec 2026" while frozen, else the room's state. */
    private fun revision(f: RoomFreeze.Freeze): String =
        if (f.frozen) listOf(T_R + f.revision, frozenDay(f)).filter { it.isNotEmpty() }.joinToString(SEP) else RoomFreeze.state(Tx.EN, f)

    /** A surface as a file names it: "Front wall" -- and a single photo's one surface "Photo" ([SurveyPrep.photoName]). */
    private fun surfaceName(prep: SurveyPrep.Prep, s: String): String = SurveyPrep.photoName(Tx.EN, prep, s) ?: SurveyPrep.NAME[s] ?: s

    /** A face by its id and its name, "MB-FR-1 · Front wall" ([MarkIds.faceOf]; DESIGN-imagemeter §36). */
    private fun faceName(prep: SurveyPrep.Prep, s: String, room: Room): String =
        MarkIds.faceOf(prep, room.code, s, room.photo) + SEP + surfaceName(prep, s)

    /**
     * A surface's size as it was MEASURED, its a and its b -- null where the surface is squared from a reference of
     * known size: that size is worked out through the photo, and no file prints a figure nobody read. Null as well for
     * a single photo squared without a measure ([SurveyPrep.photoNominal]): its a x b are no size at all.
     */
    private fun measured(prep: SurveyPrep.Prep, s: String, room: Room): DoubleArray? {
        val f = SurveyPrep.frameOf(s, prep, room.l, room.w, room.h) ?: return null
        if (f.ref != null || SurveyPrep.photoNominal(prep, s)) return null
        return doubleArrayOf(f.a, f.b)
    }

    /** A page's second line: the face ([faceName]) and its size as it was [measured], "3319 × 2677 mm". */
    private fun under(prep: SurveyPrep.Prep, s: String, room: Room): String =
        faceName(prep, s, room) + (measured(prep, s, room)?.let { SEP + Math.round(it[0]) + TIMES + Math.round(it[1]) + T_MM } ?: "")

    /**
     * A reading as a file prints it: any figure above 0, as the keypad takes it ([MmBox.commit]) -- not the room
     * size's 300 to 30000 mm ([SurveyPrep.valid]), which left a reveal of 150 or a projection of 100 blank in every
     * file until DESIGN-imagemeter §37.
     */
    private fun read(p: SurveyPrep.Prep, key: String): String {
        val v = p.actual[key]
        return if (v != null && v > 0) Math.round(v).toString() else ""
    }

    /** One row of the wish round: a mark, a Line or an area, or a chain, from the prep of its audience. */
    private class Item(val id: String, val code: String, val name: String, val trade: String?, val vadd: Boolean, val own: String?, val mark: SurveyPrep.Mark?)

    private fun vadd(extra: Map<String, Any?>): Boolean = extra[MarkLife.KEY_BORN] == MarkLife.VADD

    /** A mark's trade as the OFFICE's record of it ([prep]) has it -- the client's copy keeps no `cat` -- or its own where that record has none. */
    private fun tradeOf(prep: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark): String = Trades.of(s, prep.markById(e.id)?.second ?: e)

    /** A Line's or an area's trade as the office's record of it has it; null for a Tape ([Trades.of]). */
    private fun tradeOf(prep: SurveyPrep.Prep, s: String, m: SurveyPrep.Meas): String? = Trades.of(s, prep.measById(m.id)?.second ?: m)

    /** The rows of surface [s] in [p], the prep of an audience of the wish round, each with its trade from the office's [prep] ([tradeOf]). */
    private fun items(p: SurveyPrep.Prep, s: String, prep: SurveyPrep.Prep): List<Item> {
        val sf = p.surfaces[s] ?: return emptyList()
        val out = ArrayList<Item>()
        for (e in sf.marks) out.add(Item(e.id, e.code, MarkTypes.displayName(Tx.EN, s, e), tradeOf(prep, s, e), vadd(e.extra), MarkLife.noteOf(e.extra).trim().ifEmpty { null }, e))
        for (m in sf.meas) out.add(Item(m.id, m.code, SurveyMeas.typeName(Tx.EN, m), tradeOf(prep, s, m), vadd(m.extra), null, null))
        for (c in sf.chains) out.add(Item(c.id, c.code, SurveyChain.listName(Tx.EN, s, c, false), null, vadd(c.extra), null, null))
        return out
    }

    /** The client's rows of surface [s] ([items] of the client's prep [p]): of the one [trade] picked, or all. */
    private fun clientRows(prep: SurveyPrep.Prep, p: SurveyPrep.Prep, s: String, trade: String?): List<Item> =
        items(p, s, prep).filter { trade == null || it.trade == trade }

    /**
     * THE ORDER OF THE CLIENT'S LIST on surface [s]: the wishes under what each is tied to ([groups]), then the
     * vendor's SUGGESTIONS, numbered on (asked whether a vendor's suggestion goes into the client's file, Amit, 18 Dec
     * 2026: "Yes, after the wishes"; DESIGN-imagemeter §37).
     */
    private fun clientOrder(prep: SurveyPrep.Prep, s: String, rows: List<Item>): List<Item> =
        groups(prep, s, rows.filter { !it.vadd }).flatMap { it.second } + rows.filter { it.vadd }

    /**
     * The heads of a Mark page's table of marks: a wall's, and a floor's or a ceiling's ([SurveyPrep.isPlan]) -- the
     * mark's id, what it is, its three sizes, each in a column of its own, then its two places (DESIGN-imagemeter §36).
     */
    private val MARK_HEADS = listOf(T_ID, T_WHAT, T_WIDTH, T_HEIGHT, T_DEPTH, T_FROM_CORNER, T_FROM_FLOOR_CEILING)
    private val PLAN_HEADS = listOf(T_ID, T_WHAT, T_WIDTH, T_DEPTH, T_HEIGHT_DROP, T_FROM_SIDE_WALL, T_FROM_FRONT_BACK)
    private val MARK_COLS = doubleArrayOf(0.17, 0.15, 0.10, 0.10, 0.13, 0.15, 0.20)
    private val LINE_HEADS = listOf(T_CODE, T_WHAT, T_MEASUREMENT, T_READING, T_TRADE, T_NOTE)
    private val LINE_COLS = doubleArrayOf(0.12, 0.19, 0.14, 0.11, 0.18, 0.26)

    /** The three cells of a thing's own size, in the tables of the wish round. */
    private val SIZE_HEADS = listOf(T_WIDTH, T_HEIGHT, T_DEPTH)

    /**
     * Which of a thing's three sizes a figure is, by its ROLE ([MarkDims.Role]): 0 across, with a four-corner mark's
     * bottom and top sides; 1 up, with its left and right sides; 2 the rest -- a depth, a diagonal, a key this build
     * has no drawing for. On a floor or a ceiling ([plan]) up the plan is the thing's DEPTH and a depth its height, so
     * 1 and 2 change places (a diagonal stays the rest). -1 for a place -- from a corner, from the floor or the
     * ceiling, a Beam's drop: no size.
     */
    private fun size(d: MarkDims.Dim, plan: Boolean): Int = when (d.role) {
        MarkDims.Role.WIDTH -> 0
        MarkDims.Role.HEIGHT -> if (plan) 2 else 1
        MarkDims.Role.SIDE -> if (Quad.SIDES.indexOf(d.key) % 2 == 0) 0 else if (plan) 2 else 1
        MarkDims.Role.OFF_H, MarkDims.Role.OFF_V, MarkDims.Role.DROP -> -1
        MarkDims.Role.DIAG -> 2
        else -> if (plan) 1 else 2
    }

    /**
     * The column of the table of marks a figure stands in: its size ([size], in the order of the page's own heads --
     * a plan's are Width, Depth, Height / drop); then from a corner (a plan: a side wall); then from the floor or the
     * ceiling (a plan: the front or the back wall), with a Beam's drop.
     */
    private fun column(d: MarkDims.Dim): Int = when (d.role) {
        MarkDims.Role.OFF_H -> 5
        MarkDims.Role.OFF_V, MarkDims.Role.DROP -> 6
        else -> 2 + size(d, false)
    }

    /** A surveyed mark's or Line's own note, small in quotes -- none where a `vis` keeps it in the office, as [SheetMarks] keeps it. */
    private fun ownNote(extra: Map<String, Any?>): List<Part> {
        val said = MarkLife.noteOf(extra).trim()
        return if (said.isEmpty() || extra.containsKey(MarkLife.KEY_VIS)) emptyList() else listOf(Part(QUOTE_OPEN + said + QUOTE_CLOSE, small = true))
    }

    /** Words somebody said, small in quotes; nothing for none. */
    private fun quoted(said: String?): List<Part> = said?.trim()?.ifEmpty { null }?.let { listOf(Part(QUOTE_OPEN + it + QUOTE_CLOSE, small = true)) }.orEmpty()

    /**
     * THE ROOM AS SURVEYED (`t1a`, DESIGN-imagemeter §33, §36): a page per face, its id, its name and its size as
     * measured in the page's head ([under]); a row per surveyed mark -- its ID ([MarkIds.of]); its type, and small
     * under it its trade and its note, both from the office's record of that very mark, the note only where it is not
     * Office only; then each figure the mark asks for ([MarkDims.of]) in the column of its role ([column]): its width,
     * its height and its depth each in a column of their own, then its two places -- a four-corner mark's bottom and
     * top sides under Width, its left and right sides under Height, its diagonal under Depth. A figure is its reading,
     * the number alone, and small under it its own name, unless the name says no more than the head. A figure the
     * mark asks for and nobody read is BLANK with its name still under it; "–" where the mark asks nothing of the
     * column. A floor or a ceiling has the plan's heads. Then the Lines and the areas, each with what it measures
     * (length, perimeter -- never square metres), its reading, blank where unread, its trade and its note. A chain and
     * a Tape are on the photo only. Never a figure from the photo. Of one [trade] where one is picked ([photoPrep];
     * DESIGN-imagemeter §37): its marks, Lines and areas alone, and the trade named in the lead line ([who]).
     */
    private fun markPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, roomName: String, trade: String?) {
        val p = photoPrep(MARK, prep, room, on, trade)
        val ids = MarkIds.of(prep, room.code, room.photo)
        for (s in on) {
            val f = SurveyPrep.frameOf(s, prep, room.l, room.w, room.h) ?: continue
            flow.open(s, Head(T_MARK + SEP + roomName, under(prep, s, room), who(room, null, trade), T_CAPTURED + capturedDay(room), T_FOOT_MARK), s)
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
                    flow.row(listOf(listOf(Part(ids[e.id] ?: e.code, small = true, bold = true)), what) + figures)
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
     * The heads of the vendor's table and of the scope's (`t3`, `t4`), and of the client's (`b1`), as Amit chose them on
     * 17 Dec 2026 (DESIGN-imagemeter §36): an id in a column of its own, and a size's three figures each in its own.
     */
    private val VENDOR_HEADS = listOf(T_ID, T_WISH_HEAD, T_WIDTH, T_HEIGHT, T_DEPTH, T_CLIENT_NOTE, T_ANSWER)
    private val VENDOR_COLS = doubleArrayOf(0.18, 0.18, 0.10, 0.10, 0.10, 0.15, 0.19)
    private val CLIENT_HEADS = listOf(T_NO, T_ID, T_WISH_HEAD, T_WIDTH, T_HEIGHT, T_DEPTH, T_NOTE, T_VENDOR_REVIEW)
    private val CLIENT_COLS = doubleArrayOf(0.05, 0.17, 0.17, 0.09, 0.09, 0.09, 0.15, 0.19)

    /**
     * The sizes of mark [e] on surface [s] that [p] holds a reading of, in three cells, Width · Height · Depth
     * ([size]): each its reading, the number alone, and small under it its own name unless the name says no more than
     * the head ("1133", "bottom side"). One nobody read is left out, and so is every place. [ab] is the surface's size
     * ([SurveyPrep.sizeOf]).
     */
    private fun sizes(p: SurveyPrep.Prep, s: String, ab: DoubleArray, e: SurveyPrep.Mark): List<List<Part>> {
        val dims = MarkDims.of(s, e, ab[0], ab[1])
        val plan = SurveyPrep.isPlan(s)
        return SIZE_HEADS.indices.map { c ->
            dims.filter { size(it, plan) == c }.flatMap { d ->
                val v = read(p, d.code)
                val name = d.what(Tx.EN)
                if (v.isEmpty()) emptyList() else listOf(Part(v)) + if (name.equals(SIZE_HEADS[c], ignoreCase = true)) emptyList() else listOf(Part(name, small = true))
            }
        }
    }

    /** A face's own size in the three cells, as it was [measured]: a wall's width and height, a floor's or a ceiling's width and depth; blank where it was not measured. */
    private fun faceSizes(prep: SurveyPrep.Prep, s: String, room: Room): List<List<Part>> {
        val m = measured(prep, s, room)
        val a = m?.let { listOf(Part(Math.round(it[0]).toString())) }.orEmpty()
        val b = m?.let { listOf(Part(Math.round(it[1]).toString())) }.orEmpty()
        return if (SurveyPrep.isPlan(s)) listOf(a, emptyList(), b) else listOf(a, b, emptyList())
    }

    /**
     * A wish's own size, as it was given on site -- the figures its round ([SheetMarks.wishRound]) carries, in its
     * three cells ([sizes]), blank where none was given -- and since DESIGN-imagemeter §37 a vendor's SUGGESTION'S own
     * size the same way (the trade pictures: "FGRL2's own size ... is on violet plates"; before, a mark the vendor added
     * had none, "–" in the scope and blank in the vendor's review). A wished Line, area or chain has none. Never a
     * reading of the room.
     */
    private fun wished(p: SurveyPrep.Prep, s: String, ab: DoubleArray, r: Item): List<List<Part>> =
        r.mark?.let { sizes(p, s, ab, it) } ?: List(SIZE_HEADS.size) { emptyList() }

    /**
     * WHAT EACH WISH IS TIED TO (Amit, 17 Dec 2026: "Wish list will also have unique ids which must tie to some survey
     * mark. Top level survey mark would be face of a room"; DESIGN-imagemeter §36): the wishes of surface [s] ([rows],
     * never a mark the vendor added) under the thing each is tied to, read from the office's record ([prep]) -- first
     * the FACE, which holds every wish tied to the surface, every wish tied to nothing (a wish counts as tied to its
     * face until it is tied elsewhere) and every wished Line, area or chain; then each surveyed mark a wish is tied to,
     * in the order it was marked. A thing no wish is tied to has no group; the wishes keep their order in theirs.
     */
    private fun groups(prep: SurveyPrep.Prep, s: String, rows: List<Item>): List<Pair<SurveyPrep.Mark?, List<Item>>> {
        val marks = prep.surfaces[s]?.marks.orEmpty().filter { surveyed(it.extra) && !MarkLife.isNote(it) }
        val by = LinkedHashMap<String?, MutableList<Item>>()
        by[null] = ArrayList()
        for (e in marks) by[e.id] = ArrayList()
        for (r in rows) by.getValue(r.mark?.let { Layers.tiedTo(prep, it.id) }?.id?.takeIf { it in by }).add(r)
        return by.filterValues { it.isNotEmpty() }.map { (id, list) -> marks.firstOrNull { it.id == id } to list }
    }

    /** A group's heading ([groups]): the face by its id and its name, or the surveyed thing it is tied to by its id ([MarkIds.of]) and its name. */
    private fun groupHead(prep: SurveyPrep.Prep, s: String, room: Room, ids: Map<String, String>, anchor: SurveyPrep.Mark?): List<List<Part>> =
        if (anchor == null) listOf(listOf(Part(MarkIds.faceOf(prep, room.code, s, room.photo), bold = true)), listOf(Part(surfaceName(prep, s), bold = true)))
        else listOf(listOf(Part(ids[anchor.id] ?: anchor.code, bold = true)), listOf(Part(MarkTypes.displayName(Tx.EN, s, anchor), bold = true)))

    /**
     * The vendor's answer to a wish and the answer's note ([word] before it: the client's file says "Reviewed: "), or
     * "Not reviewed". A vendor-added mark has no answer: the column holds its own note.
     */
    private fun answer(sf: SurveyPrep.Surface, r: Item, word: String = ""): List<Part> {
        if (r.vadd) return quoted(r.own)
        val a = Layers.answerOn(sf, r.id) ?: return listOf(Part(T_NOT_REVIEWED))
        return listOf(Part(word + Layers.answerWord(Tx.EN, a.ans))) + quoted(a.note)
    }

    /**
     * A row of the vendor's table and of the scope's: the id ([MarkIds.of]); what it is, its trade small under it; its
     * own size ([wished]); the CLIENT'S NOTE as the client's own file has it ([client], the client's prep -- Amit, 17
     * Dec 2026: "Client note"), so no note reaches the vendor that does not reach the client; the answer ([answer]).
     */
    private fun vendorRow(p: SurveyPrep.Prep, client: SurveyPrep.Prep, s: String, ab: DoubleArray, ids: Map<String, String>, r: Item): List<List<Part>> =
        listOf(
            listOf(Part(ids[r.id] ?: r.code, small = true, bold = true)),
            listOf(Part(r.name)) + r.trade?.let { listOf(Part(Trades.name(Tx.EN, it), small = true)) }.orEmpty(),
        ) + wished(p, s, ab, r) + listOf(
            if (r.vadd) emptyList() else quoted(client.markById(r.id)?.second?.let { MarkLife.noteOf(it.extra) }),
            answer(p.surface(s), r),
        )

    /**
     * The rows of surface [s] in the vendor's columns ([rows], from the vendor's prep [p]): ITS WISHES UNDER WHAT EACH
     * IS TIED TO ([groups]), each group's heading with the thing's id, its name and its size AS MEASURED, once -- the
     * face's from its four lines ([faceSizes]), a surveyed thing's from the office's record ([prep]); then, closing
     * the surface, what the vendor ADDED (Amit, 17 Dec 2026: "added marks last"). The scope's [title], the surface's
     * name, stands over it all. A heading is kept on its page with the first row under it.
     */
    private fun review(flow: Flow, prep: SurveyPrep.Prep, p: SurveyPrep.Prep, client: SurveyPrep.Prep, room: Room, ids: Map<String, String>, s: String, rows: List<Item>, title: String? = null) {
        val ab = SurveyPrep.sizeOf(s, prep, room.l, room.w, room.h)
        val tied = groups(prep, s, rows.filter { !it.vadd }).map { (anchor, list) ->
            val cells = if (anchor == null) faceSizes(prep, s, room) else sizes(prep, s, ab, anchor)
            groupHead(prep, s, room, ids, anchor) + cells + listOf(emptyList(), emptyList()) to list.map { vendorRow(p, client, s, ab, ids, it) }
        }
        val added = rows.filter { it.vadd }.map { vendorRow(p, client, s, ab, ids, it) }
        val next = tied.firstOrNull()?.let { (head, list) -> flow.tall(head) + flow.tall(list.first()) }
            ?: added.firstOrNull()?.let { LEAD + 2.0 + flow.tall(it) } ?: LEAD
        title?.let { flow.heading(it, next) }
        for ((head, list) in tied) {
            flow.row(head, flow.tall(list.first()))
            for (r in list) flow.row(r)
        }
        if (added.isEmpty()) return
        flow.heading(T_ADDED, flow.tall(added.first()))
        for (r in added) flow.row(r)
    }

    /**
     * THE VENDOR REVIEW (`t3`), a page per surface: its wishes under what each is tied to, and what the vendor added
     * last ([review]) -- each with its id, what it is and its trade, its own size as given on site (a suggestion's too,
     * since DESIGN-imagemeter §37), the client's note and the vendor's answer with the answer's note, or that it is
     * not reviewed. Of one [trade] where one is picked. No vendor is named.
     */
    private fun vendorPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, trade: String?, left: String, lead: String) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.VENDOR)
        val client = SheetMarks.prep(prep, SheetMarks.Audience.CLIENT)
        val ids = MarkIds.of(prep, room.code, room.photo)
        for (s in on) {
            flow.open(s, Head(left, under(prep, s, room), lead, revision(room.freeze), T_FOOT_VENDOR), s)
            val rows = items(p, s, prep).filter { trade == null || it.trade == trade }
            if (rows.isEmpty()) {
                flow.para(T_NONE_VENDOR, MAIN, false, SurveyExport.MUTED)
                continue
            }
            flow.table(VENDOR_HEADS, VENDOR_COLS)
            review(flow, prep, p, client, room, ids, s, rows)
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
     * THE CLIENT'S WISH LIST (`b1`, drawn strong since DESIGN-imagemeter §37, `t12`), a page per surface: the client's
     * wishes UNDER WHAT EACH IS TIED TO ([groups]) -- a heading row with the face's or the surveyed thing's id and
     * name, never its size (Amit, 17 Dec 2026; DESIGN-imagemeter §36) -- then, under "Suggested on review", the
     * vendor's SUGGESTIONS, numbered on (asked whether they go into the client's file, Amit, 18 Dec 2026: "Yes, after
     * the wishes"), no vendor named. Each NUMBERED as on its photo, the numbers running through the surfaces of the
     * file in the one order and on each in that order ([clientOrder], [numbered]); its id ([MarkIds.of]); named in
     * plain words ([clientWhat]), bold, with its trade small under it; its own size as given on site ([wished]); its
     * own note where one may reach the client; and whether the vendor has reviewed a wish, "Reviewed: " with the
     * answer and the answer's note, or "Not reviewed" -- a suggestion says "Suggested". Of one [trade] where one is
     * picked, named in the lead line ([who]). Never a vendor's name, a measured size, a revision number or an office
     * note; the estimate's number is the only number of the room it carries.
     */
    private fun clientPages(flow: Flow, prep: SurveyPrep.Prep, room: Room, on: List<String>, roomName: String, trade: String?) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.CLIENT)
        val ids = MarkIds.of(prep, room.code, room.photo)
        val f = room.freeze
        val state = if (f.frozen && room.estimate > 0) listOf(T_ESTIMATE_E + room.estimate, frozenDay(f)).filter { it.isNotEmpty() }.joinToString(SEP) else T_NOT_FROZEN
        val first = LinkedHashMap<String, Int>()
        val count = LinkedHashMap<String, Int>()
        var n = 0
        for (s in on) {
            val c = clientRows(prep, p, s, trade).size
            first[s] = n + 1
            count[s] = c
            n += c
        }
        for (s in on) {
            flow.open(s, Head(T_WISH_LIST + SEP + roomName, faceName(prep, s, room), who(room, T_FOR_CLIENT, trade), state, T_FOOT_CLIENT), s)
            val rows = clientRows(prep, p, s, trade)
            if (rows.isEmpty()) flow.para(T_NONE_WISH, MAIN, false, SurveyExport.MUTED)
            else {
                val sf = p.surface(s)
                val ab = SurveyPrep.sizeOf(s, prep, room.l, room.w, room.h)
                var no = first.getValue(s)
                fun cells(r: Item): List<List<Part>> = listOf(
                    listOf(Part((no++).toString(), bold = true)),
                    listOf(Part(ids[r.id] ?: r.code, small = true)),
                    listOf(Part(clientWhat(s, r), bold = true)) + r.trade?.let { listOf(Part(Trades.name(Tx.EN, it), small = true)) }.orEmpty(),
                ) + wished(p, s, ab, r) + listOf(quoted(r.own), if (r.vadd) listOf(Part(T_SUGGESTED_WORD, bold = true)) else answer(sf, r, T_REVIEWED))
                flow.table(CLIENT_HEADS, CLIENT_COLS)
                for ((anchor, list) in groups(prep, s, rows.filter { !it.vadd })) {
                    val wishes = list.map { cells(it) }
                    flow.row(listOf<List<Part>>(emptyList()) + groupHead(prep, s, room, ids, anchor) + List(CLIENT_HEADS.size - 3) { emptyList() }, flow.tall(wishes.first()))
                    for (w in wishes) flow.row(w)
                }
                val suggested = rows.filter { it.vadd }.map { cells(it) }
                if (suggested.isNotEmpty()) {
                    flow.heading(T_SUGGESTED, flow.tall(suggested.first()))
                    for (w in suggested) flow.row(w)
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
     * THE SCOPE OF AN ESTIMATE (`t4`), page 1 and the file's ONE table (Amit, 17 Dec 2026; DESIGN-imagemeter §36): all
     * six surfaces ([surfacesOf]) named in the one order, each with its wishes under what
     * each is tied to and what the vendor added last ([review]) -- or that nothing of it is in this scope, or that its
     * four lines are not set (what it holds is listed all the same: it is in the scope, only its photo cannot be
     * squared); the tally; and, boxed, that there are NO AMOUNTS in the file. The photo pages follow it, each its
     * face's photo under the head alone. Of one [trade] where one is picked (DESIGN-imagemeter §37): its rows alone,
     * the tally of them, and the trade named in the lead line ([who]); a vendor's suggestion carries its own size.
     */
    private fun scopePage(flow: Flow, prep: SurveyPrep.Prep, room: Room, left: String, trade: String?) {
        val p = SheetMarks.prep(prep, SheetMarks.Audience.VENDOR)
        val client = SheetMarks.prep(prep, SheetMarks.Audience.CLIENT)
        val ids = MarkIds.of(prep, room.code, room.photo)
        val f = room.freeze
        flow.open(SCOPE, Head(left, T_FOR_OFFICE + SEP + T_R + f.revision + T_IS_IN + room.estimate + STOP, who(room, null, trade), frozenDay(f), T_FOOT_VENDOR), null)
        flow.table(VENDOR_HEADS, VENDOR_COLS)
        var wishes = 0
        var answered = 0
        var vmarks = 0
        for (s in surfacesOf(prep)) {
            val rows = items(p, s, prep).filter { trade == null || it.trade == trade }
            val set = isSet(prep, s, room.l, room.w, room.h)
            review(flow, prep, p, client, room, ids, s, rows, surfaceName(prep, s).uppercase() + if (!set) T_NOT_SET else if (rows.isEmpty()) T_NOTHING else "")
            val sf = p.surfaces[s] ?: continue
            for (r in rows) {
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

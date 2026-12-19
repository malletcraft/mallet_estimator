package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.SheetMarks.Audience
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * WHICH MARKS A DRAWING OF A FACE SHOWS, BY WHO IT IS FOR (port 62 slice L2; DESIGN-port62 section 3.2 and the plan
 * critic's finding 3). FaceWriter saves "<face> survey marks" to the gallery for the handover folder -- "documents
 * other parties consume" -- through the painter the screen uses. Those pictures stay THE ROOM AS SURVEYED: no mark
 * born a wish or Vendor added, no Note, and no state, act, why or note on the marks that are there; a v52 prep's
 * picture is what it always was. The synthetic room: L 3319, W 2678, H 2677.
 *
 * The last three tests read the app's own sources -- :app compiles only in CI -- and hold the wiring: the painter is
 * handed its marks by [SheetMarks.marks] alone, takes its audience with no default, and each caller names the right one.
 */
class SheetMarksTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0

    private val WISH_NOTE = "install UPVC window"
    private val WHY = "the client changed her mind"
    private val DROPPED_NOTE = "ask the office before quoting"
    private val BORN_NOTE = "a new wardrobe here"
    private val NOTE_ALL = "the loft stays as it is"
    private val NOTE_OFFICE = "keep the old shelf for the office"

    private fun mark(id: String, t: String, code: String, vararg extra: Pair<String, Any?>) =
        SurveyPrep.Mark(id, t, code, 100.0, 1300.0, 900.0, 2100.0, linkedMapOf(*extra))

    /** A front wall as a room holds it once wishes are marked on it (slices L3 and L4), and a few things a file may carry. */
    private fun wall(): List<SurveyPrep.Mark> = listOf(
        mark("w1", "W", "FW1"),                                                                 // a surveyed window, as v52 wrote it
        mark("d1", "D", "FD1", "locked" to true),                                                // a surveyed door, locked
        mark("w2", "W", "FW2", "locked" to false, "life" to "wish", "lifeAt" to "2026-11-11T10:30:00+05:30", "lifeAs" to "client",
            "act" to "replace", "note" to WISH_NOTE),                                            // a surveyed window the client wants replaced
        mark("w3", "W", "FW3", "life" to "drop", "lifeAt" to "2026-11-11T10:31:00+05:30", "lifeAs" to "client", "act" to "remove",
            "why" to WHY, "note" to DROPPED_NOTE, "vis" to "office"),                            // a surveyed window: a wish since Dropped
        mark("x1", "X", "FX1", "born" to "wish", "life" to "wish", "lifeAt" to "2026-11-11T10:32:00+05:30", "lifeAs" to "client",
            "cat" to "carpentry", "note" to BORN_NOTE),                                          // born a wish: not in the room
        mark("x2", "X", "FX2", "born" to "vadd", "life" to "cok", "lifeAt" to "2026-11-12T09:00:00+05:30", "lifeAs" to "client"), // a vendor's
        mark("n1", "NOTE", "FNOTE1", "note" to NOTE_ALL),                                        // a Note for the client and the vendors
        mark("n2", "NOTE", "FNOTE2", "cat" to "carpentry", "note" to NOTE_OFFICE, "vis" to "office"), // a Note for the office alone
        mark("e1", "E", "FE1", "sub" to "5a", "life" to "scope", "lifeAt" to "2026-11-13T18:05:09+05:30", "lifeAs" to "staff", "locked" to true),
        mark("z1", "W", "FW9", "born" to "later", "life" to "later"),                            // born a state a later build writes
        mark("k1", "W", "FW8", "later" to mapOf("by" to "v70"), "was" to listOf(1.0, 2.0)),      // a surveyed mark with keys this list does not name
    )

    private val others get() = SheetMarks.marks(wall(), Audience.OTHERS)

    @Test fun `the office is handed every mark as it is -- the very list, so the screen draws what it drew`() {
        val w = wall()
        assertSame(w, SheetMarks.marks(w, Audience.OFFICE))
        // Two until the room export (14 Dec 2026), which names its two files of the wish round after them.
        assertEquals(listOf(Audience.OFFICE, Audience.OTHERS, Audience.VENDOR, Audience.CLIENT), Audience.values().toList(),
            "the office, the room as surveyed, and the two files of the wish round -- and nothing between them")
    }

    @Test fun `a sheet for others is the room as surveyed -- no mark born a wish or Vendor added, no Note of either audience`() {
        assertEquals(listOf("FW1", "FD1", "FW2", "FW3", "FE1", "FW8"), others.map { it.code }, "in the surface's own order")
        val left = wall().map { it.code } - others.map { it.code }.toSet()
        assertEquals(listOf("FX1", "FX2", "FNOTE1", "FNOTE2", "FW9"), left)
        // which is the rule, mark by mark
        val by = wall().associateBy { it.code }
        assertFalse(SheetMarks.surveyed(by.getValue("FX1")), "born a Client wish: it is not in the room")
        assertFalse(SheetMarks.surveyed(by.getValue("FX2")), "born Vendor added, whatever state it has reached")
        assertFalse(SheetMarks.surveyed(by.getValue("FNOTE1")), "a Note for the client and the vendors is left out too, until Amit rules")
        assertFalse(SheetMarks.surveyed(by.getValue("FNOTE2")), "an office-only Note")
        assertFalse(SheetMarks.surveyed(by.getValue("FW9")), "a born this build does not know is not 'it was there': office-only until named")
        for (c in listOf("FW1", "FD1", "FW2", "FW3", "FE1", "FW8")) assertTrue(SheetMarks.surveyed(by.getValue(c)), c)
        assertTrue(SheetMarks.surveyed(mark("b", "W", "FW7", "born" to "exist")), "born Existing, were it ever written out")
        assertFalse(SheetMarks.surveyed(mark("b", "W", "FW7", "born" to 1)), "a born that is no string")
    }

    @Test fun `every mark on it is drawn as v52 draws it -- the wished window and the Dropped one as the windows that are there`() {
        val src = wall().associateBy { it.id }
        for (e in others) {
            val was = src.getValue(e.id)
            // the same thing in the same place
            assertEquals(listOf(was.id, was.t, was.code, was.x0, was.x1, was.y0, was.y1), listOf(e.id, e.t, e.code, e.x0, e.x1, e.y0, e.y1), e.code)
            // no state: the painter draws v52's outline, no ring, no tag in either language, crowded or not, no bar
            assertEquals(MarkLife.EXIST, MarkLife.lifeOf(e), e.code); assertNull(MarkLife.stroke(MarkLife.lifeOf(e)), e.code)
            for (tx in listOf(Tx.EN, Tx.MR)) for (crowded in listOf(false, true)) assertNull(MarkLife.tag(tx, e, crowded), e.code)
            assertNull(MarkLife.barColour(e), e.code); assertFalse(MarkLife.pastExisting(e), e.code)
            // no act, why, note or audience -- and no key but the ones the list names
            assertEquals(listOf(null, "", "", false), listOf(MarkLife.actOf(e), MarkLife.whyOf(e), MarkLife.noteOf(e.extra), MarkLife.isOffice(e.extra)), e.code)
            assertTrue(SheetMarks.KEPT.containsAll(e.extra.keys), "${e.code}: ${e.extra.keys}")
        }
        // what a mark keeps besides its box: its lock and its sub-kind
        val o = others.associateBy { it.code }
        assertTrue(SurveyPrep.isLocked(o.getValue("FD1"))); assertTrue(SurveyPrep.isLocked(o.getValue("FE1"))); assertFalse(SurveyPrep.isLocked(o.getValue("FW2")))
        assertEquals(mapOf("locked" to false), o.getValue("FW2").extra); assertEquals(emptyMap(), o.getValue("FW3").extra)
        assertEquals(mapOf("sub" to "5a", "locked" to true), o.getValue("FE1").extra); assertEquals(emptyMap(), o.getValue("FW8").extra)
        // ... and, since port 63 slice Q1, its four corners: a surveyed opening's SHAPE is the room as surveyed, as its box
        // is (DESIGN-quad §3.8; S5's SEEN_MARK gains the same key in slice Q3, on stage before the phone build with Q2)
        assertEquals(setOf("locked", "sub", "quad"), SheetMarks.KEPT)
        assertEquals(setOf("id", "t", "code", "x0", "x1", "y0", "y1", "locked", "sub", "quad"), SurveyPrepFile.MARK_KEYS + SheetMarks.KEPT,
            "S5's list for a caller who is not staff (slice RD, DESIGN-port62 section 3.11), with the sub-kind the phone's sheet keeps and quad (slice Q3)")
    }

    @Test fun `a surveyed mark keeps its four corners on a sheet for others -- its shape is the room as surveyed, a wished one's is not there`() {
        val quad = listOf(listOf(0.0, 0.5), listOf(1.0, 0.0), listOf(1.0, 1.0), listOf(0.0, 1.0))
        val at = "2026-11-16T10:00:00+05:30"
        // a surveyed window the client wants replaced, with a note; a unit born a wish; a surveyed opening, plain
        val win = SurveyPrep.Mark("w", "W", "FW1", 600.0, 2970.0, 900.0, 2450.0, linkedMapOf("locked" to false, "quad" to quad, "life" to "wish", "lifeAt" to at, "act" to "replace", "note" to "UPVC", "vis" to "office"))
        val unit = SurveyPrep.Mark("u", "CRP", "FCRP1", 100.0, 500.0, 0.0, 2100.0, linkedMapOf("quad" to quad, "born" to "wish", "life" to "wish"))
        val open = SurveyPrep.Mark("o", "O", "FO1", 3000.0, 3500.0, 0.0, 2100.0, linkedMapOf("quad" to quad))
        val all = listOf(win, unit, open)
        val others = SheetMarks.marks(all, SheetMarks.Audience.OTHERS)
        assertEquals(listOf("FW1", "FO1"), others.map { it.code }, "the wished unit is not in the room")
        // the window as surveyed: its box, its lock and its SHAPE -- no state, no act, no note
        assertEquals(mapOf("locked" to false, "quad" to quad), others[0].extra); assertEquals(listOf("locked", "quad"), others[0].extra.keys.toList())
        assertEquals(Quad.corners(win).map { it.toList() }, Quad.corners(others[0]).map { it.toList() })
        assertNull(MarkLife.tag(Tx.EN, others[0])); assertEquals(MarkLife.EXIST, MarkLife.lifeOf(others[0]))
        // a mark that carries nothing but kept keys is handed over as ITSELF, the same object
        assertTrue(others[1] === open)
        // the office's screen draws every mark as it is, the same list
        assertTrue(SheetMarks.marks(all, SheetMarks.Audience.OFFICE) === all)
        // WHY IT MAY LEAVE THE OFFICE: nothing of the wish round can be written into a surveyed mark's shape -- a corner is
        // a resize, and a surveyed mark is edited at Survey (and while the stage is unread) and never after
        for (st in listOf(1, 2, 3, 4, 5)) assertFalse(PhaseTools.editable(win, st), "$st"); assertTrue(PhaseTools.editable(win, 0)); assertTrue(PhaseTools.editable(win, null))
        // the prep a drawing of the room for others is made from carries the shape too, and never the wished unit
        val p = SurveyPrep.fresh(5000.0, 3600.0, 2700.0); p.surface("front").marks.addAll(all)
        val room = SheetMarks.prep(p, SheetMarks.Audience.OTHERS).surface("front").marks
        assertEquals(listOf("FW1", "FO1"), room.map { it.code }); assertTrue(Quad.of(room[0]) != null); assertEquals(3, p.surface("front").marks.size)
    }

    @Test fun `not a word of a note or a why reaches a sheet for others, and the prep itself is not changed`() {
        fun words(v: Any?): List<String> = when (v) {
            is String -> listOf(v); is Map<*, *> -> v.values.flatMap(::words); is Iterable<*> -> v.flatMap(::words); else -> emptyList() }
        val w = wall()
        val out = SheetMarks.marks(w, Audience.OTHERS)
        val said = out.flatMap { e -> listOf(e.id, e.t, e.code) + words(e.extra) }
        for (word in listOf(WISH_NOTE, WHY, DROPPED_NOTE, BORN_NOTE, NOTE_ALL, NOTE_OFFICE, "wish", "drop", "scope", "client", "staff", "replace", "remove", "office", "carpentry"))
            assertTrue(said.none { word in it }, "'$word' is on the sheet: $said")
        // the marks the sheet was made from still carry everything: a copy was drawn, never the prep
        val by = w.associateBy { it.code }
        assertEquals(WISH_NOTE, MarkLife.noteOf(by.getValue("FW2").extra)); assertEquals("wish", MarkLife.lifeOf(by.getValue("FW2")))
        assertEquals(WHY, MarkLife.whyOf(by.getValue("FW3"))); assertEquals("drop", MarkLife.lifeOf(by.getValue("FW3")))
        assertEquals(listOf("later", "was"), by.getValue("FW8").extra.keys.toList())
        val o = out.associateBy { it.code }
        for (c in listOf("FW2", "FW3", "FE1", "FW8")) assertNotSame(by.getValue(c), o.getValue(c), "$c is a new mark")
        // a mark that carries nothing else IS the mark: nothing to copy
        assertSame(by.getValue("FW1"), o.getValue("FW1")); assertSame(by.getValue("FD1"), o.getValue("FD1"))
    }

    @Test fun `a v52 prep's list is unchanged -- the same marks, in the same order, for both audiences`() {
        val p = SurveyPrep.fresh(L, W, H)
        p.addMarkAt("front", "D", 600.0, 1050.0, W, H, "fd1"); p.addMarkAt("front", "W", 1800.0, 1500.0, W, H, "fw1")
        p.addMarkAt("front", "E", 300.0, 300.0, W, H, "fe1"); p.addMarkAt("floor", "S", 1000.0, 1000.0, W, L, "gs1")
        SurveyPrepEdit.setLocked(p, "fd1", true); SurveyPrepEdit.setLocked(p, "fw1", true); SurveyPrepEdit.setLocked(p, "fw1", false)
        // ... and as the file gives it back
        val q = SurveyPrepFile.decode(SurveyPrepFile.encode(p, L, W, H))!!.prep
        for (prep in listOf(p, q)) for (s in SurveyPrep.SURFACES) {
            val marks = prep.surface(s).marks
            val out = SheetMarks.marks(marks, Audience.OTHERS)
            assertEquals(marks.size, out.size, s)
            for (i in marks.indices) assertSame(marks[i], out[i], "$s ${marks[i].code}: the mark itself, so the picture is what it was")
            assertSame(marks, SheetMarks.marks(marks, Audience.OFFICE))
            assertEquals(SheetMarks.any(prep.surface(s), Audience.OFFICE), SheetMarks.any(prep.surface(s), Audience.OTHERS), s)
            assertEquals(marks.isNotEmpty(), SheetMarks.any(prep.surface(s), Audience.OTHERS), "$s: a marked picture exactly where there was one")
        }
    }

    @Test fun `the rule holds on a prep read back from its file -- states, notes and whys as the file stores them`() {
        val p = SurveyPrep.fresh(L, W, H)
        p.surface("front").marks.addAll(wall())
        p.actual["FW2.w"] = 1210.0; p.actual["FX1.w"] = 600.0
        val q = SurveyPrepFile.decode(SurveyPrepFile.encode(p, L, W, H))!!.prep
        val out = SheetMarks.marks(q.surface("front").marks, Audience.OTHERS)
        assertEquals(listOf("FW1", "FD1", "FW2", "FW3", "FE1", "FW8"), out.map { it.code })
        assertTrue(out.all { MarkLife.tag(Tx.EN, it) == null && MarkLife.stroke(MarkLife.lifeOf(it)) == null && SheetMarks.KEPT.containsAll(it.extra.keys) })
        // the file still holds every key: the sheet reads the prep, it never rewrites it
        assertEquals(wall().map { it.extra.keys.toList() }, q.surface("front").marks.map { it.extra.keys.toList() })
    }

    @Test fun `whether a surface has a marked picture at all -- wishes alone make none for others, a Line or a chain still does`() {
        fun surface(vararg m: SurveyPrep.Mark) = SurveyPrep.fresh(L, W, H).surface("front").also { it.marks.addAll(m) }
        val w = wall().associateBy { it.code }
        val empty = surface()
        assertFalse(SheetMarks.any(empty, Audience.OFFICE)); assertFalse(SheetMarks.any(empty, Audience.OTHERS))
        // only things that are not in the room: the office has a picture, nobody else does
        val wishes = surface(w.getValue("FX1"), w.getValue("FX2"), w.getValue("FNOTE1"), w.getValue("FNOTE2"))
        assertTrue(SheetMarks.any(wishes, Audience.OFFICE)); assertFalse(SheetMarks.any(wishes, Audience.OTHERS))
        // one surveyed mark among them: both
        val mixed = surface(w.getValue("FX1"), w.getValue("FW2"))
        assertTrue(SheetMarks.any(mixed, Audience.OFFICE)); assertTrue(SheetMarks.any(mixed, Audience.OTHERS))
        // a Tape, a Line, an area and a chain are drawn for every audience: they carry no state, and no painter draws their note
        val p = SurveyPrep.fresh(L, W, H)
        p.surface("front").marks.add(w.getValue("FX1")); p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, 200.0), doubleArrayOf(900.0, 200.0)), "m1")
        assertTrue(SheetMarks.any(p.surface("front"), Audience.OTHERS))
        val k = SurveyPrep.fresh(L, W, H)
        k.surface("front").marks.add(w.getValue("FNOTE2")); k.addChain("front", "x", listOf(doubleArrayOf(0.0, 500.0), doubleArrayOf(900.0, 500.0)), listOf(null, null), "k1")
        assertTrue(SheetMarks.any(k.surface("front"), Audience.OTHERS))
    }

    // ------------------------------------------------------------------ the Plan tab's A4 sheet (the L2 review, finding 1)

    private val meta = SurveyExport.Meta("AP", "htu", "LR · Living Room", "2026-10-14", SurveyExport.drawn(java.time.LocalDate.of(2026, 10, 19)))

    private fun put(p: SurveyPrep.Prep, s: String, t: String, code: String, x0: Double, x1: Double, y0: Double, y1: Double, vararg extra: Pair<String, Any?>) {
        p.surface(s).marks.add(SurveyPrep.Mark("id-$code", t, code, x0, x1, y0, y1, linkedMapOf(*extra)))
    }

    /** The room as it was surveyed, a v52 prep: a window and a socket on the front wall, a door at the back, a step, a beam and a fan overhead. */
    private fun surveyedRoom(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        put(p, "front", "W", "FW1", 782.0, 1953.0, 919.0, 2100.0); put(p, "front", "E", "FE1", 325.0, 375.0, 325.0, 375.0)
        put(p, "back", "D", "BD1", 1500.0, 2300.0, 0.0, 1900.0); put(p, "floor", "S", "GS1", 889.0, 1789.0, 150.0, 450.0)
        put(p, "ceil", "B", "CB1", 600.0, 830.0, 0.0, 3319.0); put(p, "ceil", "F", "CF1", 1325.0, 1475.0, 2125.0, 2275.0)
        p.actual["FW1.s"] = 920.0; p.actual["BD1.w"] = 800.0
        return p
    }

    /** The marks the wish round put into that room that were never in it, by code. */
    private val BORN = listOf("LD1", "RW1", "FO1", "FNOTE1", "BX1", "GX1", "CE1", "CX1")

    /**
     * The same room once wishes are marked on it (slices L3 and L4): the surveyed window to be replaced, the surveyed
     * door's wish since Dropped, the socket in Scope -- and, never in the room, a NEW door on the left wall, a window a
     * vendor added on the right, a new opening and a Note on the front wall, a new unit against the back wall and one
     * on the floor, and two things overhead, with the readings taken for them.
     */
    private fun wishedRoom(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        put(p, "front", "W", "FW1", 782.0, 1953.0, 919.0, 2100.0, "life" to "wish", "lifeAt" to "2026-11-11T10:30:00+05:30", "lifeAs" to "client",
            "act" to "replace", "note" to WISH_NOTE)
        put(p, "front", "E", "FE1", 325.0, 375.0, 325.0, 375.0, "life" to "scope", "lifeAt" to "2026-11-13T18:05:09+05:30", "lifeAs" to "staff")
        put(p, "front", "O", "FO1", 2100.0, 2600.0, 0.0, 2100.0, "born" to "wish", "life" to "wish", "lifeAs" to "client")
        put(p, "front", "NOTE", "FNOTE1", 1000.0, 1050.0, 1000.0, 1050.0, "note" to NOTE_OFFICE, "vis" to "office")
        put(p, "back", "D", "BD1", 1500.0, 2300.0, 0.0, 1900.0, "life" to "drop", "act" to "remove", "why" to WHY)
        put(p, "back", "X", "BX1", 200.0, 1200.0, 0.0, 2100.0, "born" to "wish", "life" to "wish", "cat" to "carpentry", "note" to BORN_NOTE)
        put(p, "left", "D", "LD1", 400.0, 1300.0, 0.0, 2100.0, "born" to "wish", "life" to "wish", "lifeAs" to "client", "note" to BORN_NOTE)
        put(p, "right", "W", "RW1", 900.0, 2100.0, 900.0, 2100.0, "born" to "vadd", "life" to "cok", "lifeAs" to "client")
        put(p, "floor", "S", "GS1", 889.0, 1789.0, 150.0, 450.0)
        put(p, "floor", "X", "GX1", 100.0, 700.0, 2000.0, 3000.0, "born" to "wish", "life" to "wish", "cat" to "carpentry")
        put(p, "ceil", "B", "CB1", 600.0, 830.0, 0.0, 3319.0); put(p, "ceil", "F", "CF1", 1325.0, 1475.0, 2125.0, 2275.0)
        put(p, "ceil", "E", "CE1", 1725.0, 1775.0, 725.0, 775.0, "born" to "vadd", "life" to "vadd", "lifeAs" to "vendor")
        put(p, "ceil", "X", "CX1", 200.0, 2400.0, 200.0, 3100.0, "born" to "wish", "life" to "wish", "cat" to "false-ceiling")
        p.actual["FW1.s"] = 920.0; p.actual["BD1.w"] = 800.0
        p.actual["LD1.w"] = 905.0; p.actual["RW1.w"] = 1210.0; p.actual["GX1.w"] = 600.0; p.actual["CE1.cl"] = 1750.0
        return p
    }

    private fun mine(it: SurveyPlan.Item, code: String) = it.key == code || it.key?.startsWith("$code.") == true ||
        (it is SurveyPlan.Text && Regex("(^|[^A-Za-z0-9])" + Regex.escape(code) + "($|[^A-Za-z0-9])").containsMatchIn(it.text))

    @Test fun `the exported A4 sheet is the room as surveyed on all six drawings -- a mark born a wish is on no sheet, a wished one is drawn as it is there`() {
        val wished = wishedRoom(); val surveyed = surveyedRoom()
        fun held(p: SurveyPrep.Prep) = SurveyPrep.SURFACES.map { s -> p.surface(s).marks.map { m -> listOf(m.id, m.t, m.code, m.x0, m.x1, m.y0, m.y1, m.extra) } } to p.actual.toMap()
        val before = held(wished)
        for ((v, _) in SurveyPlan.VIEWS) {
            val sheet = SurveyExport.sheet(v, wished, L, W, H, meta, "Living Room")
            // byte for byte the sheet of the room with no wish round at all: nothing of a state, an act, a why or a note, and no new thing
            assertEquals(SvgWriter.write(SurveyExport.sheet(v, surveyed, L, W, H, meta, "Living Room")), SvgWriter.write(sheet), v)
            for (code in BORN) assertTrue(sheet.drawing.items.none { mine(it, code) }, "$code is on the exported $v sheet")
            // THE SCREEN'S Plan tab is the office's: it draws the prep it is handed, every mark (until slice L8 draws a wish as
            // a wish) -- under All the prep itself, else the layer the chip shows (DESIGN-imagemeter §37)
            val screen = SurveyPlan.drawing(Tx.EN, v, wished, L, W, H, "Living Room")
            val there = BORN.filter { c -> screen.items.any { mine(it, c) } }
            assertTrue(there.isNotEmpty(), "$v: the fixture puts a mark born a wish on every drawing")
        }
        // the door a client WISHES for is the case that matters: on the floor plan a door is a gap through the wall band
        val screen = SurveyPlan.drawing(Tx.EN, "floor", wished, L, W, H)
        assertTrue(screen.withKey("op", "LD1").isNotEmpty() && screen.withKey("swing", "LD1").isNotEmpty(), "the screen draws the wished door's gap and swing")
        val floor = SurveyExport.sheet("floor", wished, L, W, H, meta).drawing
        assertEquals(listOf("FW1", "BD1"), floor.items.filter { it.role == "op" }.map { it.key }, "the sheet's wall is cut where the room's walls are, and nowhere else")
        assertTrue(floor.withKey("swing", "BD1").isNotEmpty(), "the surveyed door, whose wish was Dropped, is the door that is there")
        assertEquals("920", SurveyExport.sheet("front", wished, L, W, H, meta).drawing.dim("FW1.s")?.text, "a surveyed mark keeps its readings")
        // the prep the sheets were drawn from still holds every wish: a copy was drawn
        assertEquals(before, held(wished))
        assertEquals(listOf("wish", "scope", "wish", "exist"), wished.surface("front").marks.map { MarkLife.lifeOf(it) })
    }

    @Test fun `the prep a drawing for others is made from -- itself when nothing is left out, else a new prep that shares all but the marks`() {
        // a v52 prep IS the prep its sheet is drawn from, for both audiences: the sheet is what it always was
        val v52 = surveyedRoom()
        assertSame(v52, SheetMarks.prep(v52, Audience.OTHERS)); assertSame(v52, SheetMarks.prep(v52, Audience.OFFICE))
        SurveyPrepEdit.setLocked(v52, "id-BD1", true)
        assertSame(v52, SheetMarks.prep(v52, Audience.OTHERS), "a lock is the room's own key")
        // the office is handed the prep with its wishes
        val w = wishedRoom()
        assertSame(w, SheetMarks.prep(w, Audience.OFFICE))
        // others: a new prep, each surface's marks what SheetMarks.marks gives, everything else the very same objects
        w.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, 200.0), doubleArrayOf(900.0, 200.0)), "m1")
        w.addChain("front", "x", listOf(doubleArrayOf(0.0, 500.0), doubleArrayOf(900.0, 500.0)), listOf(null, null), "k1")
        val o = SheetMarks.prep(w, Audience.OTHERS)
        assertNotSame(w, o)
        assertEquals(SurveyPrep.SURFACES.toSet(), o.surfaces.keys)
        for (s in SurveyPrep.SURFACES) {
            val a = w.surface(s); val b = o.surface(s)
            assertEquals(SheetMarks.marks(a.marks, Audience.OTHERS).map { it.code to it.extra }, b.marks.map { it.code to it.extra }, s)
            assertNotSame(a.marks, b.marks, "$s: its own list, so the prep's is never touched")
            assertSame(a.lines, b.lines, s); assertSame(a.set, b.set, s); assertSame(a.extra, b.extra, s)
            assertSame(a.meas, b.meas, s); assertSame(a.chains, b.chains, s)
            assertEquals(listOf(a.measKey, a.chainsKey), listOf(b.measKey, b.chainsKey), s)
        }
        assertEquals(listOf("FW1", "FE1"), o.surface("front").marks.map { it.code }); assertEquals(emptyList(), o.surface("left").marks.map { it.code })
        assertSame(w.actual, o.actual); assertSame(w.extra, o.extra); assertSame(w.extraSurfaces, o.extraSurfaces)
        // a prep whose only difference is a STATE on a surveyed mark is a new prep too: the mark is handed over without it
        val st = surveyedRoom(); val fw1 = st.surface("front").marks[0]; fw1.extra = mapOf("life" to "wish", "act" to "replace")
        val so = SheetMarks.prep(st, Audience.OTHERS)
        assertNotSame(st, so); assertEquals(emptyMap(), so.surface("front").marks[0].extra); assertEquals("wish", MarkLife.lifeOf(fw1))
    }

    /** A :pano source file's code lines, its comment lines left out. */
    private fun pano(name: String): String = File("src/main/kotlin/com/malletcrafts/interiorestimate/pano", name).readLines()
        .filter { l -> l.trimStart().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") } }.joinToString("\n")

    @Test fun `SurveyExport never hands SurveyPlan the prep itself, and in the app only the screen's Plan tab draws from it`() {
        val ex = pano("SurveyExport.kt")
        assertTrue(ex.contains("val room = SheetMarks.prep(prep, SheetMarks.Audience.OTHERS)"), "the sheet's room as surveyed")
        val calls = Regex("""SurveyPlan\s*\.\s*(dims|drawing|infoOf)\(([^)]*)\)""").findAll(ex).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(listOf("dims", "drawing"), calls.map { it.first })
        for ((f, args) in calls) {
            assertTrue(Regex("""\broom\b""").containsMatchIn(args), "SurveyPlan.$f is not handed the room as surveyed: ($args)")
            assertFalse(Regex("""\bprep\b""").containsMatchIn(args), "SurveyPlan.$f is handed the prep itself: ($args)")
        }
        assertFalse(ex.contains("Audience.OFFICE"), "an exported sheet is never the office's")
        // in the app a drawing is made in ONE place, the Plan tab on screen (the live language, the prep itself); every FILE is a
        // SurveyExport.Sheet, which PlanExport paints and writes -- it builds no drawing of its own
        val files = app.walk().filter { it.isFile && it.extension == "kt" }.map { it.name }.sorted().toList()
        assertEquals(listOf("SurveyPlanScreen.kt"), files.filter { Regex("""SurveyPlan\s*\.\s*drawing\(""").containsMatchIn(code(it)) })
        assertEquals(listOf("SurveyPrepScreen.kt"), files.filter { Regex("""SurveyExport\s*\.\s*sheet\(""").containsMatchIn(code(it)) })
        assertFalse(Regex("""SurveyPlan\s*\.\s*(dims|drawing|infoOf)\(""").containsMatchIn(code("PlanExport.kt")), "PlanExport makes a drawing of its own")
    }

    // ------------------------------------------------------------------ port 62 slice L6: the Note and the new types

    @Test fun `L6 - a Note placed on the phone, for everybody or for the office alone, is on no picture and no sheet for others -- nor a new thing born a wish, while a surveyed unit keeps its kind`() {
        val at = java.time.Instant.parse("2026-11-11T05:00:00Z")
        val p = SurveyPrep.fresh(L, W, H)
        fun placed(t: String, x: Double, y: Double, id: String, stage: Int, sub: String? = null): SurveyPrep.Mark =
            requireNotNull(PhaseTools.place(p, "front", t, x, y, W, H, id, stage, null, at, sub) { }).mark
        // two Notes, placed as the screen places them and worded through the Mark sheet's own Done: one for the client and
        // the vendors, one for the office alone
        for ((id, words, office) in listOf(Triple("n1", NOTE_ALL, false), Triple("n2", NOTE_OFFICE, true))) {
            placed(MarkLife.NOTE_TYPE, if (office) 2000.0 else 600.0, 1200.0, id, PhaseTools.WISH_LIST)
            val st = MarkSheet.pickOffice(MarkSheet.typeNote(requireNotNull(MarkSheet.open(p, id, fresh = true, hist = 1)), words), office)
            assertEquals(MarkSheet.Outcome.DONE, MarkSheet.apply(p, st, PhaseTools.WISH_LIST, at) { }.outcome)
        }
        // a Kitchen base that is THERE (placed at Survey), and a wardrobe the client wishes for (placed in the Wish list)
        val base = placed("CRP", 1500.0, 400.0, "u1", PhaseTools.SURVEY, "kbase"); val wish = placed("CRP", 700.0, 1100.0, "u2", PhaseTools.WISH_LIST)
        val sf = p.surface("front")
        assertEquals(listOf("FNOTE1 {note=$NOTE_ALL}", "FNOTE2 {note=$NOTE_OFFICE, vis=office}", "FCRP1 {sub=kbase}"), sf.marks.take(3).map { it.code + " " + it.extra })
        assertEquals(listOf("born", "life", "lifeAt", "lifeAs"), wish.extra.keys.toList(), "the wished wardrobe is born a wish: the first kind stores no sub")
        // the office's screen is handed every one; a picture or a sheet for anybody else, the surveyed unit alone -- with its kind
        assertSame(sf.marks, SheetMarks.marks(sf.marks, Audience.OFFICE))
        val out = SheetMarks.marks(sf.marks, Audience.OTHERS)
        assertEquals(listOf("FCRP1"), out.map { it.code }); assertSame(base, out[0], "it carries nothing a sheet leaves out: the mark itself")
        assertEquals("Kitchen base", MarkTypes.displayName(Tx.EN, "front", out[0]))
        assertEquals(listOf(false, false, true, false), sf.marks.map { SheetMarks.surveyed(it) })
        // Notes alone make no "survey marks" picture for others; the office has one
        val notes = SurveyPrep.fresh(L, W, H).surface("back").also { it.marks.addAll(sf.marks.take(2)) }
        assertTrue(SheetMarks.any(notes, Audience.OFFICE)); assertFalse(SheetMarks.any(notes, Audience.OTHERS))
        // not a word of either Note, nor a code of what is not in the room, on any of the six exported sheets
        for ((v, _) in SurveyPlan.VIEWS) {
            val svg = SvgWriter.write(SurveyExport.sheet(v, p, L, W, H, meta, "Living Room"))
            for (w in listOf(NOTE_ALL, NOTE_OFFICE, "FNOTE1", "FNOTE2", "FCRP2")) assertFalse(svg.contains(w), "$v: $w is on a sheet for others")
        }
        assertTrue(SvgWriter.write(SurveyExport.sheet("front", p, L, W, H, meta, "Living Room")).contains("FCRP1"), "the surveyed unit is on the front elevation")
        // the prep the sheets were drawn from still holds all four
        assertEquals(4, sf.marks.size)
    }

    @Test fun `L6 - the Note's pin is painted from the marks the painter was HANDED -- one painter, called from the squared face and the 360, and never by a document`() {
        val files = app.walk().filter { it.isFile && it.extension == "kt" }.map { it.name }.sorted().toList()
        val calls = files.associateWith { Regex("""\bnotePin\(""").findAll(code(it)).count() }.filterValues { it > 0 }
        assertEquals(mapOf("SurveyPrep360.kt" to 1, "SurveyPrepDraw.kt" to 2), calls, "its definition and its one call in drawMarks; the 360's one call")
        val draw = code("SurveyPrepDraw.kt")
        // in drawMarks the pin is drawn inside the loop over `els` -- SheetMarks.marks' answer -- and nowhere else in the painter
        val loop = draw.substringAfter("val els = SheetMarks.marks(o.prep.surface(s).marks, audience)").substringBefore("fun drawGrid(")
        assertEquals(1, Regex("""\bnotePin\(""").findAll(loop).count()); assertTrue(loop.contains("if (MarkLife.isNote(e)) {"))
        assertTrue(draw.contains("fun notePin(c: Canvas, e: SurveyPrep.Mark, x: Float, y: Float, u: Float, sel: Boolean) {"))
        // what the tag says and where it is cut is NotePin.tag's, measured with the paint it is drawn with
        assertTrue(draw.contains("val tag = NotePin.tag(e, u.toDouble()) { t -> pen.measureText(t).toDouble() }"))
        // the 360 is the office's own screen: it is never saved, and FaceWriter and the Plan's export name no Note painter at all
        for (f in listOf("FaceWriter.kt", "PlanExport.kt")) assertFalse(code(f).contains("NotePin") || code(f).contains("notePin"), f)
    }

    // ------------------------------------------------------------------ the two files of the wish round (the room export, 14 Dec 2026)

    private val ANS_NOTE = "Make it 1100 wide, to leave room for the curtain."
    private val VADD_NOTE = "For the AC."
    private val VADD_OFFICE = "ask the office about the wiring"
    private val LINE_NOTE = "run the skirting to here"
    private val QUAD = listOf(listOf(0.0, 0.5), listOf(1.0, 0.0), listOf(1.0, 1.0), listOf(0.0, 1.0))
    private val ROUND = listOf(Audience.CLIENT, Audience.VENDOR)

    /** Every word a value holds, keys included, however deep: all a file made from it could print. */
    private fun said(v: Any?): List<String> = when (v) {
        is String -> listOf(v); is Map<*, *> -> v.keys.flatMap { said(it) } + v.values.flatMap { said(it) }; is Iterable<*> -> v.flatMap { said(it) }; else -> emptyList() }

    /** One vendor's answer as a surface keeps it, with two keys no build writes, to show they stay behind. */
    private fun answer(id: String, on: String, ans: String, note: String): Map<String, Any?> =
        mapOf("id" to id, "on" to on, "ans" to ans, "note" to note, "by" to "vendor-x", "at" to 5)

    /** All a prep holds that a file could draw or print, as plain values. */
    private fun shape(p: SurveyPrep.Prep): List<Any?> = listOf(p.surfaces.mapValues { (_, sf) -> listOf(
        sf.marks.map { listOf(it.id, it.t, it.code, it.x0, it.x1, it.y0, it.y1, it.extra) },
        sf.meas.map { listOf(it.id, it.kind, it.code, it.pts.map { q -> q.toList() }, it.extra) },
        sf.chains.map { listOf(it.id, it.code, it.axis, it.nodes.map { q -> q.toList() }, it.snaps.toList(), it.extra) },
        sf.extra, sf.set.toMap(), sf.lines.mapValues { (_, l) -> l.map { q -> q.toList() } }, sf.measKey, sf.chainsKey) }, p.actual.toMap(), p.extra, p.extraSurfaces)

    /**
     * A room in the wish round as the Layers build keeps it. Front wall: a surveyed door (locked, read); a wish with a
     * note for everyone and a trade; a wished unit TIED to the door, four-cornered, its note the office's, with a state,
     * an act, a why, a lock and a key no build writes; two points a vendor added, one note for everyone, one the
     * office's; a Note born a wish; a `born` and a `vis` this build does not write; a surveyed Line, a wished Line and
     * a vendor's, each with a note; a surveyed chain and a wished one; the vendor's answers, the reference rectangle
     * and a lock on the surface itself. A wish on the right wall, a vendor's point overhead, a surveyed step on the floor.
     */
    private fun roundRoom(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        put(p, "front", "D", "FD1", 100.0, 1000.0, 0.0, 2100.0, "locked" to true)
        put(p, "front", "X", "FX1", 0.0, 2600.0, 2100.0, 2600.0, "born" to "wish", "life" to "wish", "lifeAt" to "2026-12-06T10:30:00+05:30",
            "lifeAs" to "client", "cat" to "carpentry", "note" to BORN_NOTE)
        put(p, "front", "CRP", "FCRP1", 1200.0, 2300.0, 0.0, 750.0, "born" to "wish", "life" to "vrev", "lifeAs" to "staff", "sub" to "kbase",
            "tied" to "id-FD1", "quad" to QUAD, "act" to "replace", "why" to WHY, "locked" to true, "note" to NOTE_OFFICE, "vis" to "office",
            "later" to mapOf("by" to "v70"))
        put(p, "front", "E", "FE9", 325.0, 375.0, 325.0, 375.0, "born" to "vadd", "life" to "vadd", "lifeAs" to "vendor", "note" to VADD_NOTE)
        put(p, "front", "E", "FE8", 525.0, 575.0, 325.0, 375.0, "born" to "vadd", "life" to "cok", "note" to VADD_OFFICE, "vis" to "office")
        put(p, "front", "NOTE", "FNOTE1", 1000.0, 1050.0, 1000.0, 1050.0, "born" to "wish", "note" to NOTE_ALL)
        put(p, "front", "W", "FW9", 1500.0, 2000.0, 900.0, 2100.0, "born" to "later", "note" to DROPPED_NOTE)
        put(p, "front", "W", "FW7", 1500.0, 2000.0, 900.0, 2100.0, "born" to "wish", "note" to WISH_NOTE, "vis" to "everyone")
        put(p, "right", "X", "RX1", 200.0, 1200.0, 0.0, 2100.0, "born" to "wish")
        put(p, "ceil", "E", "CE1", 1725.0, 1775.0, 725.0, 775.0, "born" to "vadd")
        put(p, "floor", "S", "GS1", 889.0, 1789.0, 150.0, 450.0)
        for (y in listOf(200.0, 400.0, 600.0)) p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, y), doubleArrayOf(900.0, y)), "m${y.toInt()}")
        for (y in listOf(500.0, 700.0)) p.addChain("front", "x", listOf(doubleArrayOf(0.0, y), doubleArrayOf(900.0, y)), listOf(null, null), "k${y.toInt()}")
        val sf = p.surface("front")
        sf.meas[1].extra = mapOf("born" to "wish", "cat" to "carpentry", "note" to LINE_NOTE, "locked" to true)
        sf.meas[2].extra = mapOf("born" to "vadd", "note" to LINE_NOTE)
        sf.chains[1].extra = mapOf("born" to "wish", "note" to LINE_NOTE)
        sf.extra = mapOf("ref" to mapOf("w" to 1200.0, "h" to 2100.0), "lock" to true, "answers" to listOf(
            answer("a1", "id-FX1", "agree", ""), answer("a2", "id-FCRP1", "change", ANS_NOTE), answer("a3", "id-FD1", "cannot", "not ours"),
            answer("a4", sf.meas[1].id, "agree", ""), answer("a5", "id-FE9", "agree", ""), "not an answer", mapOf("on" to "id-FX1", "ans" to 7)))
        p.actual["FD1.w"] = 898.0; p.actual["FX1.w"] = 2600.0; p.actual["FCRP1.w"] = 1100.0; p.actual["FE9.cs"] = 450.0
        return p
    }

    // moved, DESIGN-imagemeter §37 (its name said the client's file holds the client's wishes alone and the vendor's
    // file the wishes and what a vendor added): what a vendor suggested on review is in the client's file too, after the wishes
    @Test fun `the two files of the wish round -- both hold the wishes and what a vendor added, neither the room as surveyed`() {
        val w = wall(); val by = w.associateBy { it.code }
        assertEquals(listOf("FX1", "FX2"), SheetMarks.marks(w, Audience.CLIENT).map { it.code })
        assertEquals(listOf("FX1", "FX2"), SheetMarks.marks(w, Audience.VENDOR).map { it.code })
        // mark by mark: a surveyed mark never, whatever state a wish gave it; a Note never; a `born` this build does not write, never
        for (c in listOf("FW1", "FD1", "FW2", "FW3", "FNOTE1", "FNOTE2", "FE1", "FW9", "FW8")) for (a in ROUND)
            assertFalse(SheetMarks.leaves(by.getValue(c), a), "$c is in the file for $a")
        assertEquals(listOf(false, false, true, true), Audience.values().map { SheetMarks.leaves(by.getValue("FX1"), it) }, "a wish: both files, and those two alone")
        assertEquals(listOf(false, false, true, true), Audience.values().map { SheetMarks.leaves(by.getValue("FX2"), it) }, "what a vendor added: both files, and those two alone")
        for (born in listOf<Any?>("exist", "later", "WISH", "wish ", "", 1, true, listOf("wish"))) for (a in Audience.values())
            assertFalse(SheetMarks.leaves(mark("q", "X", "FX7", "born" to born), a), "born=$born: $a")
        for (a in Audience.values()) {
            assertFalse(SheetMarks.leaves(mark("q", "X", "FX7"), a), "no born: $a")
            assertFalse(SheetMarks.leaves(mark("n", "NOTE", "FNOTE3", "born" to "wish", "note" to NOTE_ALL), a), "a Note born a wish is still a Note: $a")
        }
    }

    /**
     * A WISH SINCE DROPPED (the review of the room export, 15 Dec 2026, finding F7). A record from before the layers
     * (0.3.374, 7 Dec 2026) may hold a mark that was placed as a wish and whose stored state is Dropped: `born` "wish",
     * `life` "drop". It is no live wish, so neither file of the wish round lists it or draws it, and no answer of a
     * vendor's travels for it; nor is a mark a vendor added, since Dropped, in the vendor's file.
     */
    @Test fun `a wish whose stored state is Dropped is in neither file of the wish round -- a live wish still is in both`() {
        val gone = mark("x9", "X", "FX9", "born" to "wish", "life" to "drop", "act" to "remove", "why" to WHY)
        val live = mark("x8", "X", "FX8", "born" to "wish", "life" to "wish")
        val added = mark("e7", "E", "FE7", "born" to "vadd", "life" to "drop")
        for (a in Audience.values()) {
            assertFalse(SheetMarks.leaves(gone, a), "a wish since Dropped: $a")
            assertFalse(SheetMarks.leaves(added, a), "what a vendor added, since Dropped: $a")
        }
        assertEquals(listOf(false, false, true, true), Audience.values().map { SheetMarks.leaves(live, it) }, "a live wish: both files, and those two alone")
        // every other state a wish may hold, and a `life` that is no state at all, leaves it a wish in the file
        for (life in listOf<Any?>("wish", "vrev", "vok", "vadd", "cok", "scope", "later", "DROP", 7, null)) for (a in ROUND)
            assertTrue(SheetMarks.leaves(mark("q", "X", "FX7", "born" to "wish", "life" to life), a), "life=$life: $a")
        for (a in ROUND) assertEquals(listOf("FX8"), SheetMarks.marks(listOf(gone, live, added), a).map { it.code }, "$a")

        // In a room: neither copy holds it, a surface whose only wish it was has nothing for a file, and the answer to it stays behind.
        val room = roundRoom(); val front = room.surface("front")
        put(room, "front", "X", "FX9", 300.0, 800.0, 0.0, 700.0, "born" to "wish", "life" to "drop", "why" to WHY)
        put(room, "left", "X", "LX1", 300.0, 800.0, 0.0, 700.0, "born" to "wish", "life" to "drop")
        front.extra = front.extra + ("answers" to ((front.extra["answers"] as List<*>) + answer("a9", "id-FX9", "agree", "")))
        assertEquals("agree", Layers.answerOn(front, "id-FX9")?.ans, "the room itself holds the answer")
        val before = shape(room)
        for (a in ROUND) {
            val o = SheetMarks.prep(room, a)
            // moved, DESIGN-imagemeter §37: what a vendor added (FE9, FE8) is in the client's file too
            assertEquals(listOf("FX1", "FCRP1", "FE9", "FE8", "FW7"), o.surface("front").marks.map { it.code }, "$a: the live wishes, and not FX9")
            assertTrue(o.surface("left").marks.isEmpty(), "$a")
            assertFalse(SheetMarks.any(room.surface("left"), a), "$a: a surface whose only wish was Dropped has nothing for the file")
            assertTrue(SheetMarks.any(front, a), "$a")
            assertNull(Layers.answerOn(o.surface("front"), "id-FX9"), "$a: no answer travels for a wish that is not in the file")
            assertEquals("agree", Layers.answerOn(o.surface("front"), "id-FX1")?.ans, "$a")
        }
        assertEquals(before, shape(room), "the prep the files were made from is not changed")
    }

    @Test fun `what a wish keeps in each file is an allow-list -- its kind and shape, for the vendor its trade, for the client what it is tied to and her own note for everyone, and its wish type for both`() {
        assertEquals(setOf("born", "sub", "cat", "quad", "wishName"), SheetMarks.VENDOR_KEPT)
        assertEquals(setOf("born", "sub", "quad", "tied", "wishName"), SheetMarks.CLIENT_KEPT)
        assertEquals(setOf("id", "on", "ans", "note"), SheetMarks.ANSWER_KEPT)
        val marks = roundRoom().surface("front").marks; val src = marks.associateBy { it.code }
        val c = SheetMarks.marks(marks, Audience.CLIENT); val v = SheetMarks.marks(marks, Audience.VENDOR)
        // moved, DESIGN-imagemeter §37: the client's file holds what a vendor added too (it read FX1, FCRP1, FW7)
        assertEquals(listOf("FX1", "FCRP1", "FE9", "FE8", "FW7"), c.map { it.code }); assertEquals(listOf("FX1", "FCRP1", "FE9", "FE8", "FW7"), v.map { it.code })
        val cx = c.associate { it.code to it.extra }; val vx = v.associate { it.code to it.extra }
        // the client's: her own note where it is for everyone -- never the trade, the state, the act, the why, the lock
        assertEquals(mapOf("born" to "wish", "note" to BORN_NOTE), cx["FX1"])
        assertEquals(mapOf("born" to "wish", "sub" to "kbase", "tied" to "id-FD1", "quad" to QUAD), cx["FCRP1"], "an office-only note stays in the office")
        assertEquals(mapOf("born" to "wish"), cx["FW7"], "a `vis` this build does not write keeps the note in the office too")
        // ... and a vendor's suggestion with its note for everyone; an office-only one stays in the office (§37)
        assertEquals(mapOf("born" to "vadd", "note" to VADD_NOTE), cx["FE9"]); assertEquals(mapOf("born" to "vadd"), cx["FE8"])
        // the vendor's: the trade, and a note only on what the vendor added
        assertEquals(mapOf("born" to "wish", "cat" to "carpentry"), vx["FX1"], "a wish's own note is not in the vendor's file")
        assertEquals(mapOf("born" to "wish", "sub" to "kbase", "quad" to QUAD), vx["FCRP1"], "nor what it is tied to")
        assertEquals(mapOf("born" to "vadd", "note" to VADD_NOTE), vx["FE9"]); assertEquals(mapOf("born" to "vadd"), vx["FE8"], "the vendor mark's office-only note")
        assertEquals(mapOf("born" to "wish"), vx["FW7"])
        // the box and the names are the mark's own, on a NEW mark: the prep's is never changed
        for (e in c + v) { val o = src.getValue(e.code)
            assertNotSame(o, e, e.code); assertEquals(listOf(o.id, o.t, o.code, o.x0, o.x1, o.y0, o.y1), listOf(e.id, e.t, e.code, e.x0, e.x1, e.y0, e.y1), e.code) }
        assertEquals(NOTE_OFFICE, MarkLife.noteOf(src.getValue("FCRP1").extra)); assertTrue(MarkLife.isOffice(src.getValue("FCRP1").extra))
        // each key only as the text it should be
        val odd = mark("o", "X", "FX6", "born" to "wish", "sub" to 5, "cat" to listOf("carpentry"), "tied" to mapOf("id" to "id-FD1"), "note" to 12)
        for (a in ROUND) assertEquals(mapOf("born" to "wish"), SheetMarks.marks(listOf(odd), a).single().extra, "$a")
        // a mark that carries nothing else IS the mark: nothing to copy
        val bare = mark("b", "X", "FX5", "born" to "wish")
        for (a in ROUND) assertSame(bare, SheetMarks.marks(listOf(bare), a).single(), "$a")
    }

    @Test fun `each rule of the wish round answers itself -- the painter and the saved figures both apply it again to what it gave`() {
        val room = roundRoom()
        for (a in ROUND) {
            val once = SheetMarks.marks(room.surface("front").marks, a); val twice = SheetMarks.marks(once, a)
            assertEquals(once.size, twice.size, "$a")
            for (i in once.indices) assertSame(once[i], twice[i], "$a ${once[i].code}: the very mark, so a second pass changes nothing")
            val o = SheetMarks.prep(room, a)
            assertEquals(shape(o), shape(SheetMarks.prep(o, a)), "$a: the prep of the prep is the same room")
        }
    }

    @Test fun `the prep a file of the wish round is made from -- always a new prep, with no reading but a wish's own size, no reference, no lock and no key of the room's own`() {
        val room = roundRoom(); room.actual["FCRP1.top"] = 1090.0; val before = shape(room)
        val front = room.surface("front"); val wishLine = front.meas[1]; val vendorLine = front.meas[2]; val wishChain = front.chains[1]
        for (a in ROUND) {
            val o = SheetMarks.prep(room, a)
            assertNotSame(room, o); assertEquals(room.surfaces.keys.toList(), o.surfaces.keys.toList(), "$a: every surface, in the prep's own order")
            // DESIGN-imagemeter §34 MOVED THIS PIN (it read FCRP1.w, §33 w20): a four-corner wish's size is its SIDES
            assertEquals(mapOf("FX1.w" to 2600.0, "FCRP1.top" to 1090.0), o.actual, "$a: a wish's own size travels, a four-corner wish's sides too (§34) and not the width its box was given before, and no other reading -- not the room's FD1.w, not a vendor mark's")
            assertTrue(o.extra.isEmpty() && o.extraSurfaces.isEmpty(), "$a")
            for (s in SurveyPrep.SURFACES) {
                val x = room.surface(s); val y = o.surface(s)
                assertSame(x.lines, y.lines, "$a $s: its own four lines"); assertSame(x.set, y.set, "$a $s")
                assertEquals(listOf(x.measKey, x.chainsKey), listOf(y.measKey, y.chainsKey), "$a $s")
                assertEquals(SheetMarks.marks(x.marks, a).map { it.code to it.extra }, y.marks.map { it.code to it.extra }, "$a $s")
                assertNotSame(x.marks, y.marks); assertNotSame(x.meas, y.meas); assertNotSame(x.chains, y.chains)
                assertTrue(y.extra.keys.all { it == "answers" }, "$a $s: of a surface's own keys only the answers: ${y.extra.keys}")
            }
            val y = o.surface("front")
            // moved, DESIGN-imagemeter §37: the Line the vendor added is in the client's file too (without a trade)
            assertEquals(if (a == Audience.CLIENT) listOf(wishLine.id to mapOf("born" to "wish"), vendorLine.id to mapOf("born" to "vadd"))
                else listOf(wishLine.id to mapOf("born" to "wish", "cat" to "carpentry"), vendorLine.id to mapOf("born" to "vadd")),
                y.meas.map { it.id to it.extra }, "$a: a Line only when it is itself a wish (or the vendor's), and never its note")
            assertEquals(listOf(wishChain.id to mapOf("born" to "wish")), y.chains.map { it.id to it.extra }, "$a")
            assertNotSame(wishLine, y.meas[0]); assertSame(wishLine.pts, y.meas[0].pts, "its points are the Line's own")
            assertEquals(listOf(wishLine.code, wishLine.kind), listOf(y.meas[0].code, y.meas[0].kind))
            // the vendor's answers to the wishes kept, each as its four words: not the one on the surveyed door, nor on a vendor's own mark
            assertEquals(listOf(mapOf("id" to "a1", "on" to "id-FX1", "ans" to "agree", "note" to ""), mapOf("id" to "a2", "on" to "id-FCRP1", "ans" to "change", "note" to ANS_NOTE),
                mapOf("id" to "a4", "on" to wishLine.id, "ans" to "agree", "note" to ""), mapOf("on" to "id-FX1")), y.extra["answers"], "$a")
            assertEquals("change", Layers.answerOn(y, "id-FCRP1")?.ans); assertEquals(ANS_NOTE, Layers.answerOn(y, "id-FCRP1")?.note)
            assertEquals("agree", Layers.answerOn(y, "id-FX1")?.ans); assertNull(Layers.answerOn(y, "id-FW7"), "no answer yet")
            assertNull(Layers.answerOn(y, "id-FD1"), "an answer on something surveyed is not a wish's"); assertNull(Layers.answerOn(y, "id-FE9"))
            assertEquals(listOf("RX1"), o.surface("right").marks.map { it.code }); assertTrue(o.surface("floor").marks.isEmpty())
            // moved, DESIGN-imagemeter §37: CE1, a point the vendor added, is in the client's file too
            assertEquals(listOf("CE1"), o.surface("ceil").marks.map { it.code }, "$a")
            assertTrue(o.surface("floor").extra.isEmpty() && o.surface("right").extra.isEmpty())
        }
        assertEquals(before, shape(room), "the prep the files were made from is not changed")
    }

    // moved, DESIGN-imagemeter §37 (its name ended "and no vendor-added mark the client's"): what a vendor suggested on
    // review is in the client's file too, after the wishes, with its note for everyone and its own size
    @Test fun `not a word of the office reaches either file -- and no figure of the room and no surveyed mark`() {
        val room = roundRoom()
        for (a in ROUND) {
            val o = SheetMarks.prep(room, a)
            val words = o.surfaces.values.flatMap { sf -> sf.marks.flatMap { listOf(it.id, it.t, it.code) + said(it.extra) } +
                sf.meas.flatMap { listOf(it.id, it.code) + said(it.extra) } + sf.chains.flatMap { listOf(it.id, it.code) + said(it.extra) } + said(sf.extra) } +
                o.actual.keys + said(o.extra) + said(o.extraSurfaces)
            for (word in listOf(NOTE_OFFICE, VADD_OFFICE, WISH_NOTE, DROPPED_NOTE, NOTE_ALL, LINE_NOTE, WHY, "office", "staff", "client", "everyone", "replace", "vrev",
                "cok", "lock", "ref", "later", "v70", "vendor", "not ours"))
                assertTrue(words.none { word in it }, "$a: '$word' is in the file: $words")
            assertTrue(words.any { ANS_NOTE in it }, "$a: the vendor's answer and its note are in both files")
            assertEquals(a == Audience.CLIENT, words.any { BORN_NOTE in it }, "$a: a wish's own note for everyone is the client's file's")
            // moved, DESIGN-imagemeter §37: the three pins below read "the vendor's file alone"
            assertTrue(words.any { VADD_NOTE in it }, "$a: a vendor's suggestion's note for everyone is in both files")
            assertEquals(a == Audience.VENDOR, words.any { "carpentry" in it }, "$a: the trade")
            assertTrue(words.any { it == "vadd" }, "$a: what a vendor added")
            val codes = o.surfaces.values.flatMap { sf -> sf.marks.map { it.code } }.toSet()
            assertEquals(setOf("FX1", "FCRP1", "FE9", "FE8", "FW7", "RX1", "CE1"), codes, "$a")
            for ((s, sf) in o.surfaces) {
                for (e in sf.marks) {
                    assertFalse(MarkDims.asked(e), "$a ${e.code}: a wish is not asked the room's figures"); assertFalse(SheetMarks.surveyed(e), "$a ${e.code}")
                    // moved, DESIGN-imagemeter §37 (it read "a wish, and only a wish, is asked its own size -- a vendor's mark is not")
                    assertTrue(MarkDims.wished(e), "$a ${e.code}: a wish or a vendor's suggestion is asked its own size")
                    if (e.t == "E") assertTrue(o.keysOf(s, e, W, H).isEmpty(), "$a ${e.code}: a suggested point is asked no figure")
                }
                assertTrue(SheetMarks.marks(sf.marks, Audience.OTHERS).isEmpty(), "$a: nothing in the file is the room as surveyed")
            }
        }
    }

    // moved, DESIGN-imagemeter §37 (its name read "a vendor's mark for the vendor alone"): a vendor's suggestion is in both files
    @Test fun `whether a surface has anything for a file of the wish round -- a wish or a vendor's suggestion for both, the room as surveyed for neither`() {
        fun surface(vararg m: SurveyPrep.Mark) = SurveyPrep.fresh(L, W, H).surface("front").also { it.marks.addAll(m) }
        val w = wall().associateBy { it.code }
        for (a in ROUND) {
            assertFalse(SheetMarks.any(surface(), a), "$a: an empty surface")
            assertFalse(SheetMarks.any(surface(w.getValue("FW1"), w.getValue("FW2"), w.getValue("FNOTE1"), w.getValue("FNOTE2"), w.getValue("FW9")), a), "$a: surveyed marks, Notes, a later build's born")
            assertTrue(SheetMarks.any(surface(w.getValue("FW1"), w.getValue("FX1")), a), "$a: one wish among them")
        }
        val added = surface(w.getValue("FX2"))
        // moved, DESIGN-imagemeter §37: the second pin read assertFalse, "what a vendor added is not in the client's file"
        assertTrue(SheetMarks.any(added, Audience.VENDOR)); assertTrue(SheetMarks.any(added, Audience.CLIENT), "what a vendor added is in the client's file too")
        // a surveyed Line or chain is on neither; one the vendor added on both (§37; the vendor's alone before); one that is itself a wish on both
        val p = SurveyPrep.fresh(L, W, H)
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(100.0, 200.0), doubleArrayOf(900.0, 200.0)), "m1")
        p.addChain("front", "x", listOf(doubleArrayOf(0.0, 500.0), doubleArrayOf(900.0, 500.0)), listOf(null, null), "k1")
        val sf = p.surface("front")
        assertTrue(SheetMarks.any(sf, Audience.OTHERS)); assertFalse(SheetMarks.any(sf, Audience.CLIENT)); assertFalse(SheetMarks.any(sf, Audience.VENDOR))
        sf.meas[0].extra = mapOf("born" to "vadd")
        assertTrue(SheetMarks.any(sf, Audience.VENDOR)); assertTrue(SheetMarks.any(sf, Audience.CLIENT)) // moved, DESIGN-imagemeter §37 (assertFalse)
        sf.chains[0].extra = mapOf("born" to "wish")
        assertTrue(SheetMarks.any(sf, Audience.VENDOR)); assertTrue(SheetMarks.any(sf, Audience.CLIENT))
        // ... and it is the prep's own answer: any() of a surface says whether prep() left it anything
        val room = roundRoom()
        for (a in ROUND) for (s in SurveyPrep.SURFACES) {
            val y = SheetMarks.prep(room, a).surface(s)
            assertEquals(y.marks.isNotEmpty() || y.meas.isNotEmpty() || y.chains.isNotEmpty(), SheetMarks.any(room.surface(s), a), "$a $s")
        }
    }

    // moved, DESIGN-imagemeter §37 (its name ended "a wish's own size only"): a vendor's suggestion is in the client's
    // file too, and its own size travels as a wish's does
    @Test fun `a room nobody has wished in gives both files nothing, and still a new prep -- an older wish round's room, the marks born in it alone and of their readings a wish's or a suggestion's own size only`() {
        val v52 = surveyedRoom(); val before = shape(v52)
        for (a in ROUND) {
            val o = SheetMarks.prep(v52, a)
            assertNotSame(v52, o, "$a"); assertTrue(o.actual.isEmpty(), "$a: ${o.actual}")
            for (s in SurveyPrep.SURFACES) { assertTrue(o.surface(s).marks.isEmpty(), "$a $s"); assertFalse(SheetMarks.any(v52.surface(s), a), "$a $s") }
        }
        assertEquals(before, shape(v52), "the room keeps its marks and its readings")
        val w = wishedRoom()
        fun codes(a: Audience) = SheetMarks.prep(w, a).surfaces.values.flatMap { sf -> sf.marks.map { it.code } }.toSet()
        // moved, DESIGN-imagemeter §37: the client's read FO1, BX1, LD1, GX1, CX1 -- without RW1 and CE1, the vendor's
        assertEquals((BORN - "FNOTE1").toSet(), codes(Audience.CLIENT), "FW1, wished to be replaced, is the surveyed window: not a wish mark")
        assertEquals((BORN - "FNOTE1").toSet(), codes(Audience.VENDOR))
        // moved, DESIGN-imagemeter §37: RW1.w, the suggested window's own size, travels (it stayed behind)
        for (a in ROUND) assertEquals(mapOf("LD1.w" to 905.0, "RW1.w" to 1210.0, "GX1.w" to 600.0), SheetMarks.prep(w, a).actual,
            "$a: a wish's or a suggestion's own size travels -- the surveyed window's, the dropped door's and a suggested point's place stay behind")
    }

    // DESIGN-imagemeter §34 MOVED THIS PIN and its name (they read "a four-corner wish's of its box, never ... a side",
    // §33 w20): a four-corner wish is asked its FOUR SIDES, so its sides travel and its box's old width does not.
    // moved, DESIGN-imagemeter §37 (its name ended "a vendor's mark's or a wished Line's"): a suggestion's own size
    // travels as a wish's does; FE9, a suggested point, is asked none
    @Test fun `a file of the wish round carries a wish's own size alone -- the keys its type asks, a four-corner wish's sides and depth, never a place, its box's old width, a diagonal, a suggested point's place or a wished Line's`() {
        val room = roundRoom(); val line = SurveyMeas.key(room.surface("front").meas[1])!!
        room.actual["FX1.h"] = 500.0; room.actual["FX1.l"] = 0.0; room.actual["FX1.t"] = 100.0; room.actual["FX1.p"] = 600.0
        room.actual["RX1.w"] = 1000.0; room.actual[line] = 777.0
        room.actual["FCRP1.p"] = 560.0; room.actual["FCRP1.bottom"] = 1111.0; room.actual["FCRP1.left"] = 640.0
        room.actual["FCRP1." + Quad.DIAG] = 1234.0; room.actual["FCRP1.l"] = 300.0
        val before = shape(room)
        for (a in ROUND) assertEquals(mapOf("FX1.w" to 2600.0, "FX1.h" to 500.0, "FCRP1.bottom" to 1111.0, "FCRP1.left" to 640.0, "FCRP1.p" to 560.0, "RX1.w" to 1000.0), SheetMarks.prep(room, a).actual,
            "$a: an Other is asked its width and height -- not its place, not a depth its type has not got; a four-corner wish its sides and its depth (§34), never its box's width (FCRP1.w, given under 0.3.387), a diagonal or a place; not FD1's (surveyed), FE9's (a suggested point, asked nothing) or the wished Line's")
        assertEquals(before, shape(room), "the room keeps every reading")
    }

    // ------------------------------------------------------------------ the wiring, read from the app's sources

    private val app = File("../app/src/main/kotlin/com/malletcrafts/interiorestimate")

    /** A source file's code lines: its `//` and KDoc lines left out, so a comment that names a call is not a call. */
    private fun code(name: String): String {
        assertTrue(app.isDirectory, "the app's sources are beside :pano (${app.absolutePath})")
        return File(app, name).readLines().filter { l -> l.trimStart().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") } }.joinToString("\n")
    }

    /** The third argument of every `SurveyPrepDraw.drawMarks(` call in [src]: the audience it names. */
    private fun audiences(src: String): List<String> =
        Regex("""SurveyPrepDraw\s*\.\s*drawMarks\(\s*[^,]+,\s*[^,]+,\s*([^,]+),""").findAll(src).map { it.groupValues[1].trim() }.toList()

    @Test fun `the painter is handed its marks by SheetMarks alone, and takes its audience with no default`() {
        val draw = code("SurveyPrepDraw.kt")
        assertTrue(draw.contains("fun drawMarks(c: Canvas, tx: Tx, audience: SheetMarks.Audience, s: String, o: Marks,"), "drawMarks' signature")
        assertFalse(Regex("""audience\s*:\s*SheetMarks\.Audience\s*=""").containsMatchIn(draw), "the audience has a default: a caller could forget to say who it draws for")
        // ONE line of the whole painter reads a surface's marks, and it asks SheetMarks for them
        assertEquals(listOf("val els = SheetMarks.marks(o.prep.surface(s).marks, audience)"),
            draw.lines().map { it.trim() }.filter { Regex("""\.marks\b""").containsMatchIn(it) })
        // ... and that is the audience's ONLY use: a state is drawn from the mark the painter was handed (MarkLife's
        // readers), never from a second switch on who it is for -- there is no branch to forget
        // Port 63 slice M3 hands the same audience on, unswitched, to the saved picture's figures: figures() takes it and
        // gives it to PhotoFigures.saved, which asks SheetMarks.prep for the room as that audience is given it
        assertEquals(1, draw.split("figures(c, tx, audience, s, o, m, u, codes)").size - 1, "drawMarks hands its audience to figures()")
        assertTrue(draw.contains("private fun figures(c: Canvas, tx: Tx, audience: SheetMarks.Audience, s: String, o: Marks,"), "figures() takes it with no default")
        assertEquals(1, draw.split("PhotoFigures.saved(tx, o.prep, s, o.a, o.b, toPx, du, dp, textW, audience)").size - 1, "figures() gives it to the saved layout")
        assertEquals(5, Regex("""\baudience\b""").findAll(draw).count(), "the audience is named five times in the painter: drawMarks' parameter, the one call that asks SheetMarks, and its hand-on to figures() and PhotoFigures.saved")
    }

    @Test fun `the saved survey-marks pictures are drawn for others, and the same audience decides whether there is one`() {
        val fw = code("FaceWriter.kt")
        assertEquals(listOf("SheetMarks.Audience.OTHERS"), audiences(fw), "FaceWriter's one drawMarks call")
        assertTrue(fw.contains("if (SheetMarks.any(prep.surface(s), SheetMarks.Audience.OTHERS)) {"), "the picture's gate")
        assertFalse(fw.contains("Audience.OFFICE"), "FaceWriter never draws for the office: its pictures leave the phone")
        assertFalse(Regex("""\.marks\b""").containsMatchIn(fw), "FaceWriter reads a surface's marks itself: the gate and the picture could disagree")
    }

    @Test fun `only the screen draws for the office, and every caller of the painter names its audience`() {
        val files = app.walk().filter { it.isFile && it.extension == "kt" }.map { it.name }.sorted().toList()
        val calls = files.associateWith { audiences(code(it)) }.filterValues { it.isNotEmpty() }
        // ONE call on the screen since port 63 slice M2: the editing photo (and its loupe). The second was the list's
        // squared picture, which went with the list (Amit, 15 Nov 2026: "The laundry list of measurements shown below
        // screen is also frustrating.")
        // The room export (14 Dec 2026) is the third caller: its writer names no audience of its own -- it asks
        // RoomExport.audience for the document's, which is never the office's (RoomExportTest pins the four)
        assertEquals(mapOf("FaceWriter.kt" to listOf("SheetMarks.Audience.OTHERS"),
            "RoomExportWriter.kt" to listOf("RoomExport.audience(doc)"),
            "SurveyPrepScreen.kt" to listOf("SheetMarks.Audience.OFFICE")), calls)
        // every call was seen: none is written in a way the reader above does not match
        for (f in files) assertEquals(calls[f]?.size ?: 0, Regex("""SurveyPrepDraw\s*\.\s*drawMarks\(""").findAll(code(f)).count(), f)
        assertEquals(listOf("SurveyPrepScreen.kt"), files.filter { code(it).contains("Audience.OFFICE") }, "who draws a mark's state")
    }
}

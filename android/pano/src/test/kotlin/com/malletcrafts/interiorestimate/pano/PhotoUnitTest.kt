package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.Pick.State
import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE UNIT OF THE FIGURES ON THE PHOTO (Amit, 4 Dec 2026: "default measurements are mm. need a simple toggle button
 * which will show measurements in plain inches and by 1/8 accuracy instead of mm. no need to show mm as unit on line as
 * its understood. only inches unit should be shown like \" when toggled"; DESIGN-imagemeter §28).
 *
 * Held here: the rounding to the eighth at every boundary; that the switch reaches EVERY read figure the photo draws --
 * a mark's, a Line's, an area's, a chain's, and the 360's tags; that it changes NOTHING ELSE -- an unread figure is as
 * it was (blank, or `?`), digits being typed stay as typed, a saved picture stays mm, and nothing is written to the
 * room's record.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class PhotoUnitTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)
    private val toPx = { x: Double, y: Double -> doubleArrayOf(x * 340 / W, 340 - y * 340 / H) }
    private val textW = { t: String, fs: Double, _: Boolean -> t.length * fs * 0.6 }

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, emptyMap()).also { surface(s).marks.add(it) }

    /** A door and a window; a Line, an area and a chain. */
    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "D", 1, 300.0, 1200.0, 0.0, 2100.0)
        p.put("front", "W", 1, 1500.0, 2400.0, 900.0, 2100.0)
        p.addMeas("front", SurveyMeas.LINE, listOf(pt(500.0, 1600.0), pt(1300.0, 2200.0)), "m1")
        p.addMeas("front", SurveyMeas.AREA, listOf(pt(1800.0, 300.0), pt(2400.0, 300.0), pt(2400.0, 800.0)), "m2")
        p.addChain("front", "x", listOf(pt(300.0, 2400.0), pt(1200.0, 2400.0), pt(2400.0, 2400.0)), listOf(null, null, null), "k1")
        return p
    }
    private val D1 = "id-front-D1"; private val W1 = "id-front-W1"
    private fun mark(p: SurveyPrep.Prep, id: String) = p.markById(id)!!.second
    private fun figs(p: SurveyPrep.Prep, id: String, picked: Boolean, gold: String? = null, live: String? = null, inch: Boolean = false) =
        PhotoFigures.ofMark(Tx.EN, p.actual, "front", mark(p, id), W, H, picked, gold, live, inch = inch).map { it.code to it.text }

    // ------------------------------------------------------------------ the formatter

    @Test fun `his own example and the plain cases - 1203 mm is 47 and three eighths, an inch is an inch, nothing is nought`() {
        assertEquals("47 3/8\"", PhotoUnit.inches(1203.0))
        assertEquals("1\"", PhotoUnit.inches(25.4))
        assertEquals("1/2\"", PhotoUnit.inches(12.7))
        assertEquals("0\"", PhotoUnit.inches(0.0))
        assertEquals("47\"", PhotoUnit.inches(1193.8)); assertEquals("47 1/2\"", PhotoUnit.inches(1206.5))
        assertEquals("3/8\"", PhotoUnit.inches(9.525))
        assertEquals("105 3/8\"", PhotoUnit.inches(2678.0)); assertEquals("35 3/8\"", PhotoUnit.inches(898.0)); assertEquals("82 1/2\"", PhotoUnit.inches(2095.0))
    }

    @Test fun `every eighth is written reduced - a quarter, a half, three quarters - and a whole inch carries no fraction`() {
        val want = listOf("0\"", "1/8\"", "1/4\"", "3/8\"", "1/2\"", "5/8\"", "3/4\"", "7/8\"", "1\"")
        for (e in 0..8) assertEquals(want[e], PhotoUnit.inches(e * 25.4 / 8), "$e eighths")
        val over = listOf("12\"", "12 1/8\"", "12 1/4\"", "12 3/8\"", "12 1/2\"", "12 5/8\"", "12 3/4\"", "12 7/8\"", "13\"")
        for (e in 0..8) assertEquals(over[e], PhotoUnit.inches((96 + e) * 25.4 / 8), "12 inches and $e eighths")
        for (e in 0L..2000L) {
            val t = PhotoUnit.inches(e * 25.4 / 8)
            assertEquals(e, PhotoUnit.eighths(e * 25.4 / 8), "$e eighths")
            assertTrue(t.endsWith("\"") && t.count { it == '"' } == 1, t)
            assertFalse("2/8" in t || "4/8" in t || "6/8" in t || "8/8" in t || "0/" in t, t)
            assertFalse("'" in t || "ft" in t || "." in t || "mm" in t || "≈" in t, "no feet, no decimals, no unit but the mark: $t")
            if (e % 8 == 0L) assertEquals("${e / 8}\"", t)
        }
    }

    @Test fun `it rounds to the NEAREST eighth - down below the half, up above it, and up into the next whole inch`() {
        // an eighth of an inch is 3.175 mm; its half is 1.5875 mm
        assertEquals("0\"", PhotoUnit.inches(1.0)); assertEquals("0\"", PhotoUnit.inches(1.5)); assertEquals("1/8\"", PhotoUnit.inches(1.6)); assertEquals("1/8\"", PhotoUnit.inches(4.7))
        assertEquals("1/4\"", PhotoUnit.inches(4.8))
        // up to the next whole inch, the fraction gone: 7.5 eighths and over
        assertEquals("7/8\"", PhotoUnit.inches(23.8)); assertEquals("1\"", PhotoUnit.inches(23.9)); assertEquals("1\"", PhotoUnit.inches(25.3)); assertEquals("1\"", PhotoUnit.inches(26.9))
        assertEquals("1 1/8\"", PhotoUnit.inches(27.0))
        assertEquals("47 7/8\"", PhotoUnit.inches(1217.0)); assertEquals("48\"", PhotoUnit.inches(1218.0)); assertEquals("48\"", PhotoUnit.inches(1219.2)); assertEquals("48\"", PhotoUnit.inches(1220.0))
        assertEquals("48 1/8\"", PhotoUnit.inches(1221.0))
        // 1203 mm is 378.9 eighths: his 47 3/8, not 47 1/4
        assertEquals(379L, PhotoUnit.eighths(1203.0)); assertEquals("47 1/4\"", PhotoUnit.inches(1200.0)); assertEquals("47 3/8\"", PhotoUnit.inches(1202.0))
        // a figure read to a fraction of a mm is rounded from what is stored, not from the mm figure shown
        assertEquals("47 3/8\"", PhotoUnit.inches(1203.4)); assertEquals("1/2\"", PhotoUnit.inches(12.4))
    }

    @Test fun `a length is never negative - one that is keeps its sign, and nought has none`() {
        assertEquals("-1/2\"", PhotoUnit.inches(-12.7)); assertEquals("-47 3/8\"", PhotoUnit.inches(-1203.0)); assertEquals("0\"", PhotoUnit.inches(-1.0))
    }

    @Test fun `in mm the figure is the one it always was - the number alone - and the switch reads its unit`() {
        assertEquals("1203", PhotoUnit.figure(1203.4, false, "1203")); assertEquals("47 3/8\"", PhotoUnit.figure(1203.4, true, "1203"))
        assertEquals("mm", PhotoUnit.label(false)); assertEquals("in", PhotoUnit.label(true))
        assertEquals("Figures on the photo are in mm · tap for inches", PhotoUnit.said(Tx.EN, false))
        assertEquals("Figures on the photo are in inches · tap for mm", PhotoUnit.said(Tx.EN, true))
        assertEquals("photo_inch", PhotoUnit.PREF_KEY); assertNotEquals("imperial", PhotoUnit.PREF_KEY, "the old annotator's feet-and-inches switch is another thing")
        assertEquals(LaserChip.WIDTH_DP, PhotoUnit.WIDTH_DP, "as wide as the chip it stands beside")
    }

    // ------------------------------------------------------------------ the switch reaches every read figure

    @Test fun `a mark's read figures are written in inches, picked or not - and with the switch off nothing has changed`() {
        val p = wall(); p.actual["FD1.w"] = 898.0; p.actual["FD1.h"] = 2095.0; p.actual["FD1.l"] = 310.0; p.actual["FD1.p"] = 120.0
        assertEquals(listOf("FD1.w" to "898", "FD1.h" to "2095", "FD1.l" to "310", "FD1.p" to "⊥ 120"), figs(p, D1, false))
        assertEquals(listOf("FD1.w" to "35 3/8\"", "FD1.h" to "82 1/2\"", "FD1.l" to "12 1/4\"", "FD1.p" to "⊥ 4 3/4\""), figs(p, D1, false, inch = true))
        assertEquals(figs(p, D1, false, inch = true), figs(p, D1, true, inch = true), "all four are read: picked shows the same")
        // the gold one keeps its glyph; the figure after it is the inch text
        assertEquals(figs(p, D1, true, "FD1.w")[0].second.replace("898", "35 3/8\""), figs(p, D1, true, "FD1.w", inch = true)[0].second)
        // the layout the painter is handed: the same texts
        fun lay(inch: Boolean) = PhotoFigures.layout(Tx.EN, p, "front", W, H, Pick.NONE, toPx, 1.0, 1.0, textW, inch = inch).flatMap { m -> m.figs.map { it.text } }
        assertEquals(listOf("898", "2095", "310", "⊥ 120"), lay(false)); assertEquals(listOf("35 3/8\"", "82 1/2\"", "12 1/4\"", "⊥ 4 3/4\""), lay(true))
        assertEquals(lay(false), PhotoFigures.layout(Tx.EN, p, "front", W, H, Pick.NONE, toPx, 1.0, 1.0, textW).flatMap { m -> m.figs.map { it.text } }, "mm is the default")
    }

    @Test fun `a figure nobody read is not converted - blank unpicked, a question mark on the picked mark - and never an estimate`() {
        val p = wall()
        assertTrue(figs(p, W1, false, inch = true).isEmpty(), "unread and unpicked: nothing, in either unit")
        assertEquals(figs(p, W1, true), figs(p, W1, true, inch = true)); assertTrue(figs(p, W1, true, inch = true).all { "?" in it.second && "\"" !in it.second })
        assertEquals(figs(p, W1, true, "FW1.w"), figs(p, W1, true, "FW1.w", inch = true), "the gold one unread: as in mm")
        p.actual["FW1.w"] = 912.0
        val t = figs(p, W1, true, inch = true)
        assertEquals("35 7/8\"", t[0].second); assertTrue(t.drop(1).all { "?" in it.second && "\"" !in it.second })
        for (inch in listOf(false, true)) for ((_, text) in figs(p, W1, true, inch = inch) + figs(p, D1, true, inch = inch)) assertFalse("≈" in text, text)
    }

    @Test fun `digits being typed stay as typed - the keypad takes mm - while every other read figure is in inches`() {
        val p = wall(); p.actual["FD1.w"] = 898.0; p.actual["FD1.h"] = 2095.0
        val mm = figs(p, D1, true, "FD1.w", live = "12"); val inch = figs(p, D1, true, "FD1.w", live = "12", inch = true)
        assertEquals(mm[0], inch[0], "the figure being typed"); assertTrue("12" in inch[0].second && "\"" !in inch[0].second)
        assertEquals("FD1.h" to "82 1/2\"", inch[1])
    }

    @Test fun `a Line, an area and a chain show their readings in inches - the question mark and the glyphs as they were`() {
        val p = wall(); val m1 = p.measById("m1")!!.second; val m2 = p.measById("m2")!!.second; val k1 = p.chainById("k1")!!.second
        fun v() = SurveyChain.vals(k1, p.actual, W, H)
        // unread: the same in either unit
        for (pick in listOf(Pick.NONE, State("m1", true, null), State("m1", true, "F-M1.len"))) assertEquals(PhotoFigures.line(m1, p.actual, pick).text, PhotoFigures.line(m1, p.actual, pick, inch = true).text)
        assertEquals("", PhotoFigures.line360(m1, p.actual, inch = true)); assertNull(PhotoFigures.chainSeg360(v(), 0, inch = true)); assertEquals("", PhotoFigures.chainTotal360(v(), inch = true))
        assertEquals(PhotoFigures.chainSeg(k1, v(), 0, State("k1", true, null))?.text, PhotoFigures.chainSeg(k1, v(), 0, State("k1", true, null), inch = true)?.text)
        p.actual["F-M1.len"] = 1240.0; p.actual["F-M2.per"] = 5734.0; p.actual["FK1.1"] = 905.0; p.actual["FK1.t"] = 2104.0
        assertEquals("1240", PhotoFigures.line(m1, p.actual, Pick.NONE).text); assertEquals("48 7/8\"", PhotoFigures.line(m1, p.actual, Pick.NONE, inch = true).text)
        assertEquals("225 3/4\"", PhotoFigures.line(m2, p.actual, Pick.NONE, inch = true).text, "an area's perimeter, never its square metres")
        assertEquals(PhotoFigures.line(m1, p.actual, State("m1", true, "F-M1.len")).text.replace("1240", "48 7/8\""), PhotoFigures.line(m1, p.actual, State("m1", true, "F-M1.len"), inch = true).text)
        assertEquals("905", PhotoFigures.chainSeg(k1, v(), 0, Pick.NONE)!!.text); assertEquals("35 5/8\"", PhotoFigures.chainSeg(k1, v(), 0, Pick.NONE, inch = true)!!.text)
        assertNull(PhotoFigures.chainSeg(k1, v(), 1, Pick.NONE, inch = true), "a derived segment is nobody's reading: not shown, in either unit")
        assertEquals("Σ 2104", PhotoFigures.chainTotal(k1, v(), Pick.NONE).text); assertEquals("Σ 82 7/8\"", PhotoFigures.chainTotal(k1, v(), Pick.NONE, inch = true).text)
        // the rules those are made of
        assertEquals("48 7/8\"", SurveyMeas.shownTag("F-M1", SurveyMeas.LINE, 1240.0, ask = false, inch = true)); assertEquals("1240", SurveyMeas.shownTag("F-M1", SurveyMeas.LINE, 1240.0, ask = false))
        assertEquals(SurveyMeas.shownTag("F-M1", SurveyMeas.LINE, null, ask = true), SurveyMeas.shownTag("F-M1", SurveyMeas.LINE, null, ask = true, inch = true))
        assertEquals("", SurveyMeas.shownTag("F-M1", SurveyMeas.LINE, null, ask = false, inch = true)); assertEquals("", SurveyMeas.shownTag("F-T1", SurveyMeas.TAPE, 1234.0, true, inch = true))
        assertEquals("35 5/8\"", SurveyChain.segShown(v(), 0, ask = false, inch = true)!!.first); assertEquals(SurveyChain.segShown(v(), 0, ask = false)!!.second, SurveyChain.segShown(v(), 0, ask = false, inch = true)!!.second)
        assertEquals("Σ 82 7/8\"", SurveyChain.totalShown(v(), ask = false, inch = true)); assertEquals("Σ 2104", SurveyChain.totalShown(v(), ask = false))
        // the layout hands the painter the same
        val t = PhotoFigures.layout(Tx.EN, p, "front", W, H, Pick.NONE, toPx, 1.0, 1.0, textW, tapes = true, inch = true).flatMap { m -> m.figs.map { it.text } }
        for (want in listOf("48 7/8\"", "225 3/4\"", "35 5/8\"", "Σ 82 7/8\"")) assertTrue(want in t, "$want in $t")
        for (mm in listOf("1240", "5734", "905", "Σ 2104")) assertFalse(mm in t, "$mm in $t")
    }

    @Test fun `the 360's tags follow the switch - a reading in inches, nothing where nothing was read`() {
        val p = wall(); val m1 = p.measById("m1")!!.second; val m2 = p.measById("m2")!!.second; val k1 = p.chainById("k1")!!.second
        p.actual["F-M1.len"] = 1240.0; p.actual["F-M2.per"] = 5734.0; p.actual["FK1.1"] = 905.0; p.actual["FK1.t"] = 2104.0
        val v = SurveyChain.vals(k1, p.actual, W, H)
        assertEquals("1240", PhotoFigures.line360(m1, p.actual)); assertEquals("48 7/8\"", PhotoFigures.line360(m1, p.actual, inch = true)); assertEquals("225 3/4\"", PhotoFigures.line360(m2, p.actual, true))
        assertEquals("905", PhotoFigures.chainSeg360(v, 0)!!.first); assertEquals("35 5/8\"", PhotoFigures.chainSeg360(v, 0, true)!!.first); assertNull(PhotoFigures.chainSeg360(v, 1, true))
        assertEquals("Σ 2104", PhotoFigures.chainTotal360(v)); assertEquals("Σ 82 7/8\"", PhotoFigures.chainTotal360(v, true))
    }

    // ------------------------------------------------------------------ and nothing else

    @Test fun `a saved picture stays mm - PhotoFigures saved has no switch - and showing inches writes nothing to the record`() {
        val p = wall(); p.actual["FD1.w"] = 898.0; p.actual["F-M1.len"] = 1240.0; p.actual["FK1.1"] = 905.0
        val before = HashMap(p.actual)
        PhotoFigures.layout(Tx.EN, p, "front", W, H, State(D1, true, "FD1.h"), toPx, 1.0, 1.0, textW, inch = true)
        figs(p, D1, true, "FD1.h", inch = true)
        assertEquals(before, p.actual, "the readings are what they were, in mm")
        for (a in SheetMarks.Audience.values()) {
            val t = PhotoFigures.saved(Tx.EN, p, "front", W, H, toPx, 1.0, 2.0, textW, a).flatMap { m -> m.figs.map { it.text } }
            // The two files of the wish round (the room export, 14 Dec 2026) carry no reading at all: a wish has no measured size.
            if (a == SheetMarks.Audience.VENDOR || a == SheetMarks.Audience.CLIENT) { assertTrue(t.isEmpty(), "$a $t"); continue }
            assertTrue("898" in t && "1240" in t && "905" in t, "$a $t"); assertTrue(t.none { "\"" in it }, "$a $t")
        }
        val src = I18n.android.resolve("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/PhotoFigures.kt").readText()
        // (the review of the room export, 15 Dec 2026, moved this pin to the WHOLE call as it stands now: it gained `named`,
        //  for the two files of the wish round, and still holds no `inch`)
        assertEquals(1, Regex.fromLiteral("layout(tx, SheetMarks.prep(prep, audience), s, a, b, SAVED_PICK, toPx, u, dp, textW, ask = false, tapes = false, named = audience == SheetMarks.Audience.VENDOR || audience == SheetMarks.Audience.CLIENT)").findAll(src).count(),
            "saved() never hands the switch on: its layout is mm")
    }
}

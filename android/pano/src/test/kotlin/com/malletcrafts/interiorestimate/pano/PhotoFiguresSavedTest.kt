package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * THE SAVED PICTURES CARRY MEASURED FIGURES ONLY (port 63 slice M3, 30 Nov 2026; DESIGN-imagemeter §18 and §25). Amit,
 * 16 Nov 2026: "Measured figures only" -- and "No foto estimation at all. It confuses user". What a `-survey.jpg`
 * prints is [PhotoFigures.saved]; the painter ([SurveyPrepDraw]) is compiled only by CI, so every answer it will draw is
 * held here. The synthetic room of MeasTest: L 3319, W 2678, H 2677.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class PhotoFiguresSavedTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)
    private val toPx = { x: Double, y: Double -> doubleArrayOf(x * 340 / W, 340 - y * 340 / H) }
    private val textW = { t: String, fs: Double, _: Boolean -> t.length * fs * 0.6 }

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double,
                                    extra: Map<String, Any?> = emptyMap()): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, extra).also { surface(s).marks.add(it) }

    private val wish = mapOf(MarkLife.KEY_BORN to MarkLife.WISH, MarkLife.KEY_LIFE to MarkLife.WISH)

    /** PhotoFiguresTest's wall: a door, a window, an electric point, a door born a wish, a Note; a Tape, a Line, an area, a chain. */
    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "D", 1, 300.0, 1200.0, 0.0, 2100.0)
        p.put("front", "W", 1, 1500.0, 2400.0, 900.0, 2100.0)
        p.put("front", "E", 1, 1325.0, 1375.0, 275.0, 325.0)
        p.put("front", "D", 2, 50.0, 250.0, 0.0, 2100.0, wish)
        p.put("front", MarkTypes.NOTE, 1, 100.0, 150.0, 1200.0, 1250.0)
        p.addMeas("front", SurveyMeas.TAPE, listOf(pt(0.0, 1000.0), pt(1234.0, 1000.0)), "t1")
        p.addMeas("front", SurveyMeas.LINE, listOf(pt(500.0, 1600.0), pt(1300.0, 2200.0)), "m1")
        p.addMeas("front", SurveyMeas.AREA, listOf(pt(1800.0, 300.0), pt(2400.0, 300.0), pt(2400.0, 800.0)), "m2")
        p.addChain("front", "x", listOf(pt(300.0, 2400.0), pt(1200.0, 2400.0), pt(2400.0, 2400.0)), listOf(null, null, null), "k1")
        return p
    }

    private fun saved(p: SurveyPrep.Prep, audience: SheetMarks.Audience = SheetMarks.Audience.OTHERS) =
        PhotoFigures.saved(Tx.EN, p, "front", W, H, toPx, 1.0, 2.0, textW, audience)
    private fun texts(ms: List<DimLayout.Mark>) = ms.flatMap { m -> m.figs.map { it.code to it.text } }

    @Test fun `a wall nobody has measured carries no figure - only the Tape's code, the plain band's name`() {
        val ms = saved(wall())
        assertEquals(listOf("t1#" to "F-T1"), texts(ms))
        // no tabs, no corners, nothing picked
        assertTrue(ms.none { it.picked || it.tabs || it.corners != null })
    }

    @Test fun `a read figure is on the picture, the number alone, and an unread one is left off`() {
        val p = wall()
        p.actual["FD1.w"] = 898.0; p.actual["FW1.s"] = 900.0; p.actual["FE1.cr"] = 410.0
        assertEquals(listOf("FD1.w" to "898", "FW1.s" to "900", "FE1.cr" to "410", "t1#" to "F-T1"), texts(saved(p)))
        // every mark figure is a reading, none of them gold, and not one is a question
        val figs = saved(p).flatMap { it.figs }.filter { it.code != "t1#" }
        assertTrue(figs.all { it.measured && it.state == MarkDims.State.MEASURED && !it.active && !it.typing })
        for (f in saved(p).flatMap { it.figs }) { assertFalse("?" in f.text, f.text); assertFalse("≈" in f.text, f.text); assertFalse(f.text.startsWith("▶") || f.text.startsWith("▷"), f.text) }
    }

    @Test fun `a four-corner mark carries its read sides and diagonal, each only if read`() {
        val p = SurveyPrep.fresh(L, W, H)
        // no square corner, so its diagonal is asked as well (Quad.asked)
        val e = SurveyPrep.Mark("q", "W", "FW1", 600.0, 2400.0, 900.0, 2100.0,
            linkedMapOf(Quad.KEY to listOf(listOf(0.0, 0.3), listOf(1.0, 0.0), listOf(0.8, 1.0), listOf(0.1, 0.9))))
        p.surface("front").marks.add(e)
        assertTrue(Quad.of(e) != null); assertTrue("FW1.diag" in p.keysOf("front", e, W, H))
        assertTrue(saved(p).flatMap { it.figs }.isEmpty(), "nothing read, nothing printed")
        p.actual["FW1.top"] = 1800.0; p.actual["FW1.left"] = 600.0
        assertEquals(listOf("FW1.top" to "1800", "FW1.left" to "600"), texts(saved(p)))
        p.actual["FW1.bottom"] = 1850.0; p.actual["FW1.right"] = 1200.0; p.actual["FW1.diag"] = 2150.0
        val got = texts(saved(p)).toMap()
        assertEquals(mapOf("FW1.bottom" to "1850", "FW1.right" to "1200", "FW1.top" to "1800", "FW1.left" to "600", "FW1.diag" to "2150"), got)
        // a side figure is drawn along its side: it has a line
        assertTrue(saved(p).flatMap { it.figs }.all { it.line != null })
    }

    @Test fun `a wished mark and a Note carry nothing for anyone but the office, whatever was read on them`() {
        val p = wall(); p.actual["FD2.w"] = 800.0
        val others = saved(p)
        assertFalse("id-front-D2" in others.map { it.id }); assertFalse("id-front-NOTE1" in others.map { it.id })
        assertTrue(texts(others).none { it.first.startsWith("FD2") })
        // the office's own picture lists the wished door, still with no figure (it is not in the room: rule 2)
        val office = saved(p, SheetMarks.Audience.OFFICE)
        assertTrue("id-front-D2" in office.map { it.id }); assertTrue(office.first { it.id == "id-front-D2" }.figs.isEmpty())
    }

    @Test fun `a Tape carries its code and no length, whichever way the Tape switch stands`() {
        val p = wall(); p.actual["F-T1.len"] = 1234.0
        assertEquals(listOf("t1#" to "F-T1"), texts(saved(p)))
        assertTrue(saved(p).flatMap { it.figs }.none { it.text.any(Char::isDigit) && it.code == "t1#" && it.text != "F-T1" })
        assertTrue(saved(p).flatMap { it.figs }.none { "1234" in it.text })
    }

    @Test fun `a Line carries its reading, an area its perimeter, a chain its read segments - each once read`() {
        val p = wall()
        assertEquals(listOf("F-T1"), texts(saved(p)).map { it.second })
        p.actual["F-M1.len"] = 1240.0; p.actual["F-M2.per"] = 5734.0; p.actual["FK1.1"] = 905.0
        val t = texts(saved(p)).map { it.second }
        assertTrue("1240" in t, "$t"); assertTrue("5734" in t, "$t"); assertTrue("905" in t, "$t")
        // never the area's square metres, never the photo's length of a Line, never a derived chain segment
        assertTrue(t.none { "m²" in it || "≈" in it || "mm" in it }, "$t")
        assertFalse("1000" in t, "the Line's photo length")
        assertEquals(listOf("1240", "5734", "F-T1", "905"), t, "$t")
        // NO PLATE OF THE SAVED PICTURE carries a photo figure or a question, whoever it is for
        for (a in SheetMarks.Audience.values()) for (f in saved(p, a).flatMap { it.figs }) {
            assertFalse("≈" in f.text, "$a ${f.code} ${f.text}"); assertFalse("?" in f.text, "$a ${f.code} ${f.text}")
        }
        // the chain: its read segment and nothing else -- the unread segment 2 has no figure, and no total is printed
        fun chain(q: SurveyPrep.Prep) = texts(saved(q)).filter { it.first.startsWith("FK1.") }
        assertEquals(listOf("FK1.1" to "905"), chain(p))
        // with its total read, segment 2 could be DERIVED (2100 - 905 = 1195): it is a figure nobody measured, so it is
        // still not printed -- only the read segment and the read total are
        p.actual["FK1." + SurveyChain.TOTAL] = 2100.0
        assertEquals(listOf("FK1.1" to "905", "FK1.t" to "Σ 2100"), chain(p))
        assertTrue(texts(saved(p)).none { "1195" in it.second || "FK1.2" == it.first }, "${texts(saved(p))}")
    }

    @Test fun `the painter lays out every mode but the magnifier's`() {
        assertTrue(PhotoFigures.laysOut("main")); assertTrue(PhotoFigures.laysOut(SurveyMeas.SAVED_MODE)); assertFalse(PhotoFigures.laysOut("loupe"))
        assertEquals(Pick.State(null, false, null), PhotoFigures.SAVED_PICK)
    }

    @Test fun `no painter of a Line, an area, a Tape or a chain draws its own tag - not even in the magnifier`() {
        // the editing photo, a saved picture and the magnifier: the old tag, with the photo's figure, is drawn by none
        for (mode in listOf("main", SurveyMeas.SAVED_MODE, "loupe")) assertTrue(PhotoFigures.quiet(mode), mode)
    }

    private fun refSurface(w: Double?, h: Double?): SurveyPrep.Surface {
        val sf = SurveyPrep.fresh(L, W, H).surface("front")
        sf.extra = sf.extra + (SurveyRef.KEY to mapOf("on" to true, "q" to listOf(listOf(10.0, 10.0), listOf(90.0, 10.0), listOf(90.0, 60.0), listOf(10.0, 60.0)),
            "w" to w, "h" to h))
        return sf
    }

    @Test fun `a saved picture never prints the reference's size as a question - the editing photo still does`() {
        val none = SurveyRef.of(refSurface(null, null))!!; val half = SurveyRef.of(refSurface(905.0, null))!!
        val both = SurveyRef.of(refSurface(905.0, 2053.0))!!
        // saved: its plain name until both sides are typed, then its size
        assertEquals("Reference ▭", SurveyRef.label(Tx.EN, none, SurveyMeas.SAVED_MODE))
        assertEquals("Reference ▭", SurveyRef.label(Tx.EN, half, SurveyMeas.SAVED_MODE))
        assertEquals("Ref 905 × 2053", SurveyRef.label(Tx.EN, both, SurveyMeas.SAVED_MODE))
        for (r in listOf(none, half, both)) assertFalse("?" in SurveyRef.label(Tx.EN, r, SurveyMeas.SAVED_MODE))
        // the editing photo is unchanged: the size is typed there, so the `?` asks for it
        assertEquals("Ref ? × ?", SurveyRef.label(Tx.EN, none, "main")); assertEquals("Ref 905 × ?", SurveyRef.label(Tx.EN, half, "main"))
        assertEquals(SurveyRef.label(Tx.EN, both), SurveyRef.label(Tx.EN, both, "main"))
    }
}

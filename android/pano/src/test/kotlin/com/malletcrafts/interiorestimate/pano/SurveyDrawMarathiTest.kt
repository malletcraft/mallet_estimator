package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * THE WORDS DRAWN ON THE PHOTO under मराठी (port 61c slice M3b) -- the canvas-metrics check. Three parts:
 * (a) a byte-exact pin per DRAWN word under Tx.MR -- the eight boundary-line names, the reference's संदर्भ tag and
 * the chain total at each src, the " d" marker pinned LATIN (the prototype's own screen draws "3310 d" under मराठी;
 * critic note 4) and " लेझर" pinned Devanagari; (b) every drawn tag that holds only a code and figures is the SAME
 * BYTES in every language -- tapeTag, lineTag, segFigure and zoomText take no Tx at all since M3b, which is the
 * strongest possible "the Devanagari figure fits" guarantee, and the pins here keep them wordless; (c) for the words
 * that do change, a width proxy (MR code points ≤ EN + 6, characters only Devanagari ∪ ASCII ∪ the drawn glyph set --
 * a mojibake guard) and the placement rule: SurveyMeas.tapeTagAt keeps a text 1.6 × the English width inside the
 * canvas (it is pure, so this is a real test, not a budget). The RENDERING itself has one proof, the phone (the M3a
 * review's rule); the prototype screenshots in §26's derivation are its preview.
 */
class SurveyDrawMarathiTest {

    private val latin = Regex("[A-Za-z]")
    private val deva = Regex("[ऀ-ॿ]")

    // ------------------------------------------------------------ (a) the drawn words, byte-exact under Tx.MR

    @Test fun `the eight boundary-line names draw in Marathi`() {
        // a wall's four: the floor and ceiling lines, the two corners
        assertEquals("जमिनीची रेषा", SurveyPrep.lineName(Tx.MR, "front", "bottom"))
        assertEquals("छताची रेषा", SurveyPrep.lineName(Tx.MR, "front", "top"))
        assertEquals("डावा कोपरा", SurveyPrep.lineName(Tx.MR, "front", "left"))
        assertEquals("उजवा कोपरा", SurveyPrep.lineName(Tx.MR, "front", "right"))
        // a plan's four edges
        assertEquals("मागची कडा", SurveyPrep.lineName(Tx.MR, "floor", "bottom"))
        assertEquals("पुढची कडा", SurveyPrep.lineName(Tx.MR, "floor", "top"))
        assertEquals("डावी कडा", SurveyPrep.lineName(Tx.MR, "floor", "left"))
        assertEquals("उजवी कडा", SurveyPrep.lineName(Tx.MR, "floor", "right"))
        for (s in SurveyPrep.SURFACES) for (k in SurveyPrep.SLOTS)
            assertFalse(latin.containsMatchIn(SurveyPrep.lineName(Tx.MR, s, k)), "line name $s/$k still Latin")
    }

    @Test fun `the reference's drawn tag is संदर्भ with its figures, question marks before a size is typed`() {
        val r = SurveyRef.Ref(true, listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(1.0, 0.0), doubleArrayOf(1.0, 1.0),
            doubleArrayOf(0.0, 1.0)), 905.0, 2053.0, true, false, emptyMap())
        assertEquals("संदर्भ 905 × 2053", SurveyRef.label(Tx.MR, r))
        assertEquals("Ref 905 × 2053", SurveyRef.label(Tx.EN, r))
        val none = SurveyRef.Ref(true, null, null, null, true, false, emptyMap())
        assertEquals("संदर्भ ? × ?", SurveyRef.label(Tx.MR, none))
    }

    private fun vals(src: String?): SurveyChain.Vals {
        val est = listOf(905.0, 2405.0)
        return when (src) {
            SurveyChain.LASER -> SurveyChain.Vals(est, 3310.0, listOf(null, null), listOf(null, null), -1, 3310.0, src, 3310.0, null, null)
            SurveyChain.DERIVED -> SurveyChain.Vals(est, 3310.0, listOf(900.0, 2410.0), listOf(900.0, 2410.0), -1, 3310.0, src, null, 3310.0, null)
            SurveyChain.MEASURED -> SurveyChain.Vals(est, 3310.0, listOf(900.0, null), listOf(900.0, 2410.0), 1, 3310.0, src, null, 3310.0, null)
            else -> SurveyChain.Vals(est, 3310.0, listOf(null, null), listOf(null, null), -1, null, null, null, null, null)
        }
    }

    @Test fun `the chain total draws लेझर in Marathi, the derived d stays Latin, a bare total and the photo's are figures`() {
        assertEquals("3310 लेझर", SurveyChain.totalText(Tx.MR, vals(SurveyChain.LASER)))
        assertEquals("3310 laser", SurveyChain.totalText(Tx.EN, vals(SurveyChain.LASER)))
        assertEquals("FK1 Σ 3310 लेझर", SurveyChain.totalTag(Tx.MR, "FK1", vals(SurveyChain.LASER)))
        // " d" is pinned LATIN: the prototype's fragment dictionary only admits 3+-letter words, so its own screen
        // draws "3310 d" under मराठी, and a Marathi single-letter marker would be a state it does not draw
        assertEquals("3310 d", SurveyChain.totalText(Tx.MR, vals(SurveyChain.DERIVED)))
        assertEquals("3310 d", SurveyChain.totalText(Tx.EN, vals(SurveyChain.DERIVED)))
        assertEquals("3310", SurveyChain.totalText(Tx.MR, vals(SurveyChain.MEASURED)))
        assertEquals("≈3310", SurveyChain.totalText(Tx.MR, vals(null)))
        assertEquals("FK1 Σ 3310 d", SurveyChain.totalTag(Tx.MR, "FK1", vals(SurveyChain.DERIVED)))
    }

    // ------------------------------------------------------------ (b) code-and-figure tags: the same bytes in every language

    @Test fun `tapeTag, lineTag, segFigure and zoomText hold only codes, figures and glyphs -- no language at all`() {
        // these take no Tx since M3b: byte-equal under English and Marathi by construction, which is the strongest
        // possible "the Devanagari figure fits" guarantee -- there is none to fit
        assertEquals("F-T1 1234 mm", SurveyMeas.tapeTag("F-T1", 1234.4))
        assertEquals("1234 mm", SurveyMeas.tapeTag(null, 1234.4))
        val pts = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(1000.0, 0.0))
        assertEquals("F-M1 1000 mm", SurveyMeas.lineTag("F-M1", SurveyMeas.LINE, pts))
        assertEquals("2410 d" to SurveyChain.DERIVED_COLOUR, SurveyChain.segFigure(vals(SurveyChain.MEASURED), 1))
        assertEquals("900" to SurveyChain.MEASURED_COLOUR, SurveyChain.segFigure(vals(SurveyChain.MEASURED), 0))
        assertEquals("≈905" to SurveyChain.PHOTO_COLOUR, SurveyChain.segFigure(vals(null), 0))
        assertEquals("90°", Pano360.zoomText(90.0))
        for (t in listOf(SurveyMeas.tapeTag("F-T1", 1234.4), SurveyMeas.lineTag("F-M2", SurveyMeas.AREA, pts + listOf(doubleArrayOf(500.0, 500.0))),
            SurveyChain.segFigure(vals(SurveyChain.MEASURED), 1).first, Pano360.zoomText(47.0)))
            assertFalse(deva.containsMatchIn(t), "a figure tag grew Devanagari: '$t'")
    }

    // ------------------------------------------------------------ (c) the words that change: width proxy and placement

    /** ASCII, Devanagari, and the glyphs the painters draw beside words. */
    private val allowed = Regex("""^[ -~ऀ-ॿ·×Σ≈°—–]*$""")

    @Test fun `every changed drawn word is near the English width and holds no mojibake`() {
        val r = SurveyRef.Ref(true, listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(1.0, 0.0), doubleArrayOf(1.0, 1.0),
            doubleArrayOf(0.0, 1.0)), 905.0, 2053.0, true, false, emptyMap())
        val pairs = SurveyPrep.SURFACES.flatMap { s -> SurveyPrep.SLOTS.map { k ->
            SurveyPrep.lineName(Tx.EN, s, k) to SurveyPrep.lineName(Tx.MR, s, k) } } +
            listOf(SurveyRef.label(Tx.EN, r) to SurveyRef.label(Tx.MR, r),
                SurveyChain.totalTag(Tx.EN, "FK1", vals(SurveyChain.LASER)) to SurveyChain.totalTag(Tx.MR, "FK1", vals(SurveyChain.LASER)))
        for ((en, mr) in pairs) {
            assertTrue(mr.codePointCount(0, mr.length) <= en.codePointCount(0, en.length) + 6,
                "drawn Marathi '$mr' is far wider than '$en'")
            assertTrue(allowed.matches(mr), "mojibake or a stray script in drawn '$mr'")
        }
    }

    @Test fun `the tape tag placer keeps a Marathi-wide text inside the canvas`() {
        // tapeTagAt is pure: a text 1.6 × the English width still comes back inside the w x h canvas, whatever the
        // tape's direction -- the real guarantee behind "a longer Marathi word moves its tag instead of clipping"
        val dp = 2.0; val w = 720.0; val h = 780.0; val tw = 1.6 * 80.0
        for ((a, b) in listOf(
            doubleArrayOf(100.0, 300.0) to doubleArrayOf(700.0, 300.0),   // to the right edge
            doubleArrayOf(700.0, 300.0) to doubleArrayOf(10.0, 300.0),    // to the left edge
            doubleArrayOf(400.0, 50.0) to doubleArrayOf(400.0, 775.0),    // plumb, to the bottom
            doubleArrayOf(30.0, 740.0) to doubleArrayOf(690.0, 760.0))) { // a corner-to-corner diagonal
            val k = SurveyMeas.tapeTagAt(a, b, tw, 0.0, dp, w, h)
            assertTrue(k[0] >= 2 * dp && k[0] + tw <= w - 2 * dp, "left ${k[0]} for $tw px on $w px")
            assertTrue(k[1] >= 14 * dp && k[1] <= h - 4 * dp, "baseline ${k[1]}")
        }
    }

    @Test fun `the guide labels Face Prep draws render in Marathi -- and in English byte for byte what they composed before`() {
        // a wall column carried onto the floor plan, its depth known from the plan column (FacePrepTest's room)
        val r = FacePrep.Room(2665, 3336, 4318)
        r.face("floor").steps.add(FacePrep.Step("column", 3036.0 / 3336, 1500.0 / 4318, 1.0, 1800.0 / 4318, site = true))
        r.face("right").steps.add(FacePrep.Step("column", 0.3, 0.0, 0.4, 1.0))
        val g = assertNotNull(FacePrep.plateGuides(r, "floor").singleOrNull())
        assertTrue(g.corrected)
        val en = g.label(Tx.EN)
        val m = assertNotNull(Regex("""^Column 1 · right wall · corrected for (\d+) mm depth$""").matchEntire(en), en)
        assertEquals("कॉलम 1 · उजवी भिंत · ${m.groupValues[1]} mm डेप्थ धरून दुरुस्त", g.label(Tx.MR))
        // the same wall column with no plan column: depth unknown
        val r2 = FacePrep.Room(2665, 3336, 4318)
        r2.face("right").steps.add(FacePrep.Step("column", 0.3, 0.0, 0.4, 1.0))
        val g2 = assertNotNull(FacePrep.plateGuides(r2, "floor").singleOrNull())
        assertFalse(g2.corrected)
        assertEquals("Column 1 · right wall · depth unknown — draw it here to correct", g2.label(Tx.EN))
        assertEquals("कॉलम 1 · उजवी भिंत · डेप्थ माहीत नाही — दुरुस्तीसाठी इथे काढा", g2.label(Tx.MR))
        // the plan step shown on the wall photo
        val wg = assertNotNull(FacePrep.wallGuides(r, "right").singleOrNull())
        val en2 = wg.label(Tx.EN)
        val m2 = assertNotNull(Regex("""^Column 1 · floor plan · (\d+) mm deep$""").matchEntire(en2), en2)
        assertEquals("कॉलम 1 · फ्लोअर प्लॅन · ${m2.groupValues[1]} mm डेप्थ", wg.label(Tx.MR))
        // the step and detail names, and the locator's from-word: the six edges by their measure.* keys, a named
        // mark through app.from_x -- "230 जमिनीपासून" reads figure-first, "दरवाजा 1 पासून" for a mark
        val f = FacePrep.Face()
        f.steps.add(FacePrep.Step("column", 0.0, 0.0, 0.1, 1.0)); f.steps.add(FacePrep.Step("beam", 0.0, 0.0, 1.0, 0.1))
        f.dets.add(FacePrep.Detail("door", 0.3, 0.25, 0.62, 1.0))
        assertEquals("कॉलम 1", FacePrep.stepName(Tx.MR, f, 0)); assertEquals("बीम 1", FacePrep.stepName(Tx.MR, f, 1))
        assertEquals("Column 1", FacePrep.stepName(Tx.EN, f, 0))
        assertEquals("दरवाजा 1", FacePrep.detName(Tx.MR, f, 0)); assertEquals("Door 1", FacePrep.detName(Tx.EN, f, 0))
        assertEquals("डाव्या भिंतीपासून", FacePrep.fromWord(Tx.MR, "left wall"))
        assertEquals("from left wall", FacePrep.fromWord(Tx.EN, "left wall"))
        assertEquals("जमिनीपासून", FacePrep.fromWord(Tx.MR, "floor"))
        assertEquals("दरवाजा 1 पासून", FacePrep.fromWord(Tx.MR, "दरवाजा 1"))
        assertEquals("from Door 1", FacePrep.fromWord(Tx.EN, "Door 1"))
    }

    // ------------------------------------------------------------ the plan block (port 61c slice M3c)
    // (a) a byte-exact pin per word DRAWN on the plan canvas under Tx.MR -- the translated rows of §27's drawn-words
    // table, each against the string the served page's own plan SVG drew or vis() answered in the M3c derivation --
    // and (b) the figure-items pin: the Devanagari drawing IS the English drawing, item for item, but for the
    // worded Text items. SurveyPlan measures no text (every label is anchored), so (b) is exact, not a budget.

    private val pL = 3319.0; private val pW = 2678.0; private val pH = 2677.0
    private var pn = 0
    private fun mark(p: SurveyPrep.Prep, s: String, t: String, code: String, x0: Double, x1: Double, y0: Double, y1: Double) {
        p.surface(s).marks.add(SurveyPrep.Mark("pm${pn++}", t, code, x0, x1, y0, y1))
    }

    /** Every worded drawn label on one prep: doors at and off both corners, a beam and a loft on a wall, a ceiling beam. */
    private fun planRoom(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(pL, pW, pH)
        mark(p, "front", "D", "FD1", 0.0, 905.0, 0.0, 2053.0)          // at the left corner
        mark(p, "front", "D", "FD2", pW - 905.0 - 450.0, pW - 905.0, 0.0, 2000.0)  // 905 off the right corner
        mark(p, "back", "D", "BD1", 905.0, 1355.0, 0.0, 1900.0)        // 905 off its left corner (mid < a/2)
        mark(p, "front", "B", "FB1", 600.0, 830.0, 2277.0, 2677.0)
        mark(p, "front", "L", "FL1", 1200.0, 2100.0, 2077.0, 2677.0)
        mark(p, "ceil", "B", "CB1", 600.0, 830.0, 0.0, 3319.0)
        return p
    }

    private fun texts(d: SurveyPlan.Drawing, role: String, key: String? = null): List<String> =
        d.items.filterIsInstance<SurveyPlan.Text>().filter { it.role == role && (key == null || it.key == key) }.map { it.text }

    @Test fun `the floor plan draws समोर, the corner fills and the beam and loft tails in Marathi`() {
        val p = planRoom()
        p.actual["BD1.l"] = 905.0   // a read offset: the figure in ink
        // FD2's offset and FD1's width are not read yet: no words for the one, the code alone for the other -- and the
        // corner's own words, which hold no figure, are there all the same (DESIGN-imagemeter §18 rule 2, §32.3)
        val u = SurveyPlan.drawing(Tx.MR, "floor", p, pL, pW, pH)
        assertEquals(emptyList<String>(), texts(u, "opo", "FD2")); assertEquals(listOf("FD1"), texts(u, "opl", "FD1"))
        assertEquals(listOf("डाव्या कोपऱ्यात"), texts(u, "opo", "FD1"))
        p.actual["FD2.r"] = 907.0; p.actual["FD1.w"] = 903.0
        val d = SurveyPlan.drawing(Tx.MR, "floor", p, pL, pW, pH)
        assertEquals(listOf("समोर"), texts(d, "frontlab"))
        assertEquals(listOf("डाव्या कोपऱ्यात"), texts(d, "opo", "FD1"))
        assertEquals(listOf("उजव्या कोपऱ्यापासून 907"), texts(d, "opo", "FD2"))
        assertEquals(listOf("डाव्या कोपऱ्यापासून 905"), texts(d, "opo", "BD1"))
        assertEquals(listOf("FB1 वर बीम"), texts(d, "mkl", "FB1"))
        assertEquals(listOf("FL1 वर लॉफ्ट"), texts(d, "mkl", "FL1"))
        // identities stay Latin on the same drawing: the room's W and L, the 1 m bar, a code-and-figure label
        assertEquals(listOf("W 2678"), texts(d, "dimW")); assertEquals(listOf("L 3319"), texts(d, "dimL"))
        assertEquals(listOf("1 m"), texts(d, "scalebar"))
        assertEquals(listOf("FD1 903"), texts(d, "opl", "FD1"))
    }

    @Test fun `the ceiling plan draws its title, समोर and the beam and loft words in Marathi`() {
        val d = SurveyPlan.drawing(Tx.MR, "ceil", planRoom(), pL, pW, pH)
        assertEquals(listOf("रिफ्लेक्टेड सीलिंग प्लॅन"), texts(d, "rcplab"))
        assertEquals(listOf("समोर"), texts(d, "frontlab"))
        assertEquals(listOf("FB1 बीम"), texts(d, "elc", "FB1"))
        assertEquals(listOf("FL1 लॉफ्ट"), texts(d, "elc", "FL1"))
        assertEquals(listOf("CB1 बीम"), texts(d, "elc", "CB1"))
        assertEquals("रिफ्लेक्टेड सीलिंग प्लॅन", d.title)
    }

    @Test fun `an elevation draws its wall's name and its neighbours in Marathi, upper-case a no-op on Devanagari`() {
        val p = planRoom()
        val f = SurveyPlan.drawing(Tx.MR, "front", p, pL, pW, pH)
        assertEquals(listOf("समोरील भिंत"), texts(f, "walllab"))
        assertEquals(listOf("◂ डावी भिंत", "उजवी भिंत ▸"), texts(f, "neigh"))
        assertEquals(listOf("◂ समोरील भिंत", "मागील भिंत ▸"), texts(SurveyPlan.drawing(Tx.MR, "right", p, pL, pW, pH), "neigh"))
        assertEquals(listOf("मागील भिंत"), texts(SurveyPlan.drawing(Tx.MR, "back", p, pL, pW, pH), "walllab"))
        // the wall's own size tags stay the Latin identities beside the Marathi name
        assertEquals(listOf("W 2678"), texts(f, "dimA")); assertEquals(listOf("H 2677"), texts(f, "dimH"))
        for (t in texts(f, "walllab") + texts(f, "neigh")) assertFalse(latin.containsMatchIn(t), "still Latin: '$t'")
    }

    @Test fun `the Devanagari drawing is the English drawing -- every item byte-equal but the worded texts`() {
        val p = planRoom()
        p.actual["FD1.w"] = 900.0
        for ((v, _) in SurveyPlan.VIEWS) {
            val en = SurveyPlan.drawing(Tx.EN, v, p, pL, pW, pH, room = "Living Room")
            val mr = SurveyPlan.drawing(Tx.MR, v, p, pL, pW, pH, room = "Living Room")
            assertEquals(en.items.size, mr.items.size, v)
            assertEquals(en.box.toList(), mr.box.toList(), v); assertEquals(en.fs, mr.fs, v)
            // the dimensions (keys, figures, read flags) are figures only: byte-equal in both languages
            assertEquals(en.dims.map { Triple(it.key, it.text, it.read) }, mr.dims.map { Triple(it.key, it.text, it.read) }, v)
            var worded = 0
            for ((a, b) in en.items.zip(mr.items)) {
                assertEquals(itemSig(a, withText = false), itemSig(b, withText = false), v)
                if (a is SurveyPlan.Text && b is SurveyPlan.Text && a.text != b.text) {
                    worded++
                    assertTrue(deva.containsMatchIn(b.text), "$v: '${a.text}' -> '${b.text}' grew no Devanagari")
                }
            }
            assertTrue(worded > 0, "$v: no worded text translated")
        }
    }

    /** Every field of [i] but (optionally) a Text's text: positions, inks, sizes, dashes, role and key. */
    private fun itemSig(i: SurveyPlan.Item, withText: Boolean): String = when (i) {
        is SurveyPlan.Line -> "L ${i.x1} ${i.y1} ${i.x2} ${i.y2} ${i.colour} ${i.width} ${i.dash?.toList()}"
        is SurveyPlan.Poly -> "P ${i.rings.map { r -> r.map { q -> q.toList() } }} ${i.fill} ${i.fillAlpha} ${i.stroke} ${i.width} ${i.dash?.toList()} ${i.s}"
        is SurveyPlan.Circle -> "C ${i.cx} ${i.cy} ${i.r} ${i.fill} ${i.stroke} ${i.width} ${i.dash?.toList()}"
        is SurveyPlan.Ellipse -> "E ${i.cx} ${i.cy} ${i.rx} ${i.ry} ${i.rot} ${i.fill}"
        is SurveyPlan.Arc -> "A ${i.cx} ${i.cy} ${i.r} ${i.start} ${i.sweep} ${i.colour} ${i.width} ${i.dash?.toList()}"
        is SurveyPlan.Text -> "T ${i.x} ${i.y} ${i.colour} ${i.size} ${i.anchor} ${i.bold} ${i.rot}" + (if (withText) " ${i.text}" else "")
        else -> throw IllegalStateException("unknown item ${i.javaClass}")
    } + " · ${i.role} · ${i.key}"
}

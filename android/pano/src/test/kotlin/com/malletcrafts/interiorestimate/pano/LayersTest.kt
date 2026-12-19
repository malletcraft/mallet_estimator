package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * LAYERS ON A PHOTO (port 63 slice L1; Amit, 2 and 6 Dec 2026): every mark belongs to ONE layer -- Survey, Wish list
 * or Vendor review -- by its `born`; the photo shows one layer or all; a wish may be tied to a surveyed mark; the
 * vendor answers a wish, and a changed wish loses that answer on the phone; a frozen room keeps its Wish-list and
 * Vendor marks read-only while Survey stays open. The keys are S5's (`docs/layers-revisions.md` there), and a record
 * without them behaves exactly as before.
 */
class LayersTest {

    private val tx = Tx.EN
    private val at: Instant = Instant.parse("2026-12-07T05:00:00Z")

    private fun mark(id: String, code: String, extra: Map<String, Any?> = emptyMap(), t: String = "W", x0: Double = 0.1) =
        SurveyPrep.Mark(id, t, code, x0, x0 + 0.2, 0.2, 0.5, extra)

    private val WISH = mapOf<String, Any?>("born" to "wish")
    private val VADD = mapOf<String, Any?>("born" to "vadd")

    /** Front: a surveyed window s1, a wish w1, a vendor mark v1, a wish Line l1; right: a wish w2. */
    private fun room(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        val f = p.surface("front")
        f.marks.add(mark("s1", "FW1"))
        f.marks.add(mark("w1", "FW2", WISH, x0 = 0.4))
        f.marks.add(mark("v1", "FW3", VADD, x0 = 0.7))
        f.meas.add(SurveyPrep.Meas("l1", SurveyMeas.LINE, "FL1", mutableListOf(doubleArrayOf(0.1, 0.1), doubleArrayOf(0.5, 0.1)), WISH))
        p.surface("right").marks.add(mark("w2", "RW1", WISH))
        return p
    }

    private val ALL = Layers.gate(Layers.ALL, false)
    private val SURVEY = Layers.gate(Layers.SURVEY, false)
    private val WISHES = Layers.gate(Layers.WISH, false)
    private val VENDOR = Layers.gate(Layers.VENDOR, false)
    private val FROZEN = Layers.gate(Layers.ALL, true)

    // ------------------------------------------------------------------ which layer

    @Test fun `a record without the key is Survey, as it always was, and the layer is read as S5 reads it`() {
        assertEquals("survey", Layers.of(emptyMap()))
        assertEquals("survey", Layers.of(mapOf("born" to "exist")))
        assertEquals("wish", Layers.of(mapOf("born" to "wish")))
        assertEquals("vendor", Layers.of(mapOf("born" to "vadd")))
        assertEquals("wish", Layers.of(mapOf("born" to "something else")), "any other value present is the Wish list, as on S5")
        assertEquals("wish", Layers.of(mapOf("born" to null)))
        assertEquals("survey", Layers.of(mapOf("life" to "wish")), "an old state alone names no layer")
    }

    @Test fun `stamping a layer writes born alone and Survey writes no key`() {
        val x = Layers.stamp(mapOf("note" to "n", "tied" to "s1"), Layers.WISH)
        assertEquals(listOf("note", "tied", "born"), x.keys.toList())
        assertEquals("wish", x["born"])
        val v = Layers.stamp(x, Layers.VENDOR)
        assertEquals("vadd", v["born"])
        // moved, DESIGN-imagemeter §37: a vendor's suggestion is tied as a wish is, so the tie stays in Vendor review
        assertEquals("s1", v["tied"], "a tie is a wish's and a suggestion's, and leaves with them for Survey")
        val s = Layers.stamp(v, Layers.SURVEY)
        assertEquals(listOf("note"), s.keys.toList())
        assertFalse(x.containsKey("life") || x.containsKey("lifeAt") || x.containsKey("lifeAs"), "a layered mark carries no state keys")
    }

    // ------------------------------------------------------------------ the gate

    @Test fun `a gate is never a phase and reads back its view and whether the room is frozen`() {
        for (st in listOf<Int?>(null, 0, 1, 2, 3, 4, 5, 6, 99, 104, 120, -1)) assertFalse(Layers.isGate(st), "$st")
        for (view in Layers.VIEWS) for (frozen in listOf(false, true)) {
            val g = Layers.gate(view, frozen)
            assertTrue(Layers.isGate(g))
            assertEquals(view, Layers.viewOf(g))
            assertEquals(frozen, Layers.frozenOf(g))
            assertNull(PhaseTools.phaseOf(g), "no phase rule answers for a gate")
        }
        assertEquals("all", Layers.viewOf(3))
        assertFalse(Layers.frozenOf(null))
    }

    // ------------------------------------------------------------------ the switch

    @Test fun `one layer alone hides the others and the Vendor view shows the wishes too`() {
        val p = room()
        assertSame(p, Layers.shown(p, Layers.ALL), "All is the room itself")
        val s = Layers.shown(p, Layers.SURVEY)
        assertEquals(listOf("s1"), s.surface("front").marks.map { it.id })
        assertEquals(0, s.surface("front").meas.size)
        assertEquals(0, s.surface("right").marks.size)
        val w = Layers.shown(p, Layers.WISH)
        assertEquals(listOf("w1"), w.surface("front").marks.map { it.id })
        assertEquals(listOf("l1"), w.surface("front").meas.map { it.id })
        val v = Layers.shown(p, Layers.VENDOR)
        assertEquals(listOf("w1", "v1"), v.surface("front").marks.map { it.id })
        assertSame(p.markById("w1")!!.second, v.markById("w1")!!.second, "what is drawn is the real mark, so a drag moves it")
        assertSame(p.actual, v.actual)
        assertSame(p.surface("back"), v.surface("back"), "a surface with nothing hidden is the same surface")
        assertEquals(4, p.surface("front").marks.size + p.surface("front").meas.size, "the room itself is not touched")
    }

    @Test fun `the switch counts each layer of the surface shown`() {
        assertEquals(mapOf("all" to 4, "survey" to 1, "wish" to 2, "vendor" to 1), Layers.counts(room(), "front"))
        assertEquals(mapOf("all" to 0, "survey" to 0, "wish" to 0, "vendor" to 0), Layers.counts(room(), "floor"))
    }

    @Test fun `a new mark joins the layer shown, with All the layer last used, and Survey while frozen`() {
        assertEquals("survey", Layers.joins(Layers.ALL, null, false), "Survey at a room's first opening")
        assertEquals("wish", Layers.joins(Layers.ALL, "wish", false))
        assertEquals("vendor", Layers.joins(Layers.VENDOR, "wish", false))
        assertEquals("survey", Layers.joins(Layers.SURVEY, "vendor", false))
        assertEquals("survey", Layers.joins(Layers.WISH, "wish", true), "the other two are locked while frozen")
        assertEquals("wish", Layers.bornAt(ALL, "wish"))
        assertEquals("exist", Layers.bornAt(ALL, null))
        assertEquals("vadd", Layers.bornAt(VENDOR, null))
        assertEquals("exist", Layers.bornAt(FROZEN, "wish"))
    }

    @Test fun `a Line, an area or a chain drawn at a gate joins the layer a mark would, and a copy keeps its source's`() {
        assertEquals("wish", Layers.joinsAt(WISHES, null))
        assertEquals("vendor", Layers.joinsAt(ALL, "vadd"))
        assertEquals("survey", Layers.joinsAt(FROZEN, "wish"))
        assertEquals("survey", Layers.joinsAt(3, "wish"), "at a phase nothing is stamped")
        assertEquals("survey", Layers.joinsAt(null, "wish"))
        val copy = mapOf<String, Any?>("quad" to listOf(1.0))
        assertEquals(mapOf("quad" to listOf(1.0), "born" to "wish"), Layers.stampLike(copy, mapOf("born" to "wish", "tied" to "s1")),
            "the copy joins the Wish list, untied")
        assertSame(copy, Layers.stampLike(copy, emptyMap()), "a surveyed source leaves the copy exactly as it was")
        assertEquals("vadd", Layers.stampLike(copy, VADD)["born"])
    }

    @Test fun `with the room frozen the Wish-list and Vendor views leave only Select`() {
        assertTrue(Layers.selectOnly(Layers.gate(Layers.WISH, true)))
        assertTrue(Layers.selectOnly(Layers.gate(Layers.VENDOR, true)))
        assertFalse(Layers.selectOnly(Layers.gate(Layers.SURVEY, true)))
        assertFalse(Layers.selectOnly(FROZEN))
        assertFalse(Layers.selectOnly(WISHES))
        assertFalse(Layers.selectOnly(null))
        assertFalse(Layers.selectOnly(2))
    }

    @Test fun `a new Line, area or chain is written into its layer and Survey writes nothing, and a copy joins its source`() {
        val p = room()
        val f = p.surface("front")
        f.meas.add(SurveyPrep.Meas("l2", SurveyMeas.LINE, "FL2", mutableListOf(doubleArrayOf(0.1, 0.2), doubleArrayOf(0.5, 0.2)), emptyMap()))
        val before = f.meas.last().extra
        assertFalse(Layers.joinNew(p, "l2", Layers.SURVEY)); assertSame(before, f.meas.last().extra, "Survey writes no key")
        assertFalse(Layers.joinNew(p, "l2", "nonsense")); assertFalse(Layers.joinNew(p, "nobody", Layers.WISH))
        assertTrue(Layers.joinNew(p, "l2", Layers.WISH)); assertEquals("wish", Layers.entry(p, "l2")!!.layer)
        f.marks.add(mark("c1", "FW9"))
        assertFalse(Layers.copyJoins(p, "c1", emptyMap()), "a surveyed source: the copy is as it always was")
        assertTrue(Layers.copyJoins(p, "c1", VADD)); assertEquals("vendor", Layers.entry(p, "c1")!!.layer)
    }

    @Test fun `the one tool rule leaves only Select where every item shown is held, and is unchanged elsewhere`() {
        for (v in listOf(Layers.WISH, Layers.VENDOR))
            assertEquals(SurveyPrepPalette.SEL, PhaseTools.toolFor(SurveyPrepPalette.LINE, Layers.gate(v, true)), v)
        assertEquals(SurveyPrepPalette.LINE, PhaseTools.toolFor(SurveyPrepPalette.LINE, Layers.gate(Layers.SURVEY, true)))
        assertEquals(SurveyPrepPalette.LINE, PhaseTools.toolFor(SurveyPrepPalette.LINE, WISHES))
        assertEquals(SurveyPrepPalette.LINE, PhaseTools.toolFor(SurveyPrepPalette.LINE, 2), "a phase answers as it did")
    }

    // ------------------------------------------------------------------ move to layer, the tie

    // moved, DESIGN-imagemeter §37 (the name read "takes its answer and its tie with it"): a vendor's suggestion is
    // tied as a wish is, so to Vendor review the tie stays and the answer goes; to Survey the tie goes too
    @Test fun `moving a wish out of the Wish list takes its answer with it, and its tie when it goes to Survey`() {
        val p = room()
        assertTrue(Layers.tie(p, "w1", "s1"))
        assertTrue(Layers.setAnswer(p.surface("front"), "w1", "agree", "", "a1"))
        assertFalse(Layers.moveTo(p, "w1", Layers.WISH), "already there")
        assertTrue(Layers.moveTo(p, "w1", Layers.VENDOR))
        val e = p.markById("w1")!!.second
        assertEquals("vadd", e.extra["born"])
        assertEquals("s1", e.extra["tied"], "a suggestion keeps the tie")
        assertNull(Layers.answerOn(p.surface("front"), "w1"))
        assertTrue(Layers.moveTo(p, "w1", Layers.SURVEY))
        assertFalse(p.markById("w1")!!.second.extra.containsKey("tied"), "a survey mark is tied to nothing")
        assertTrue(Layers.moveTo(p, "l1", Layers.SURVEY), "a Line moves as a mark does")
        assertFalse(p.measById("l1")!!.second.extra.containsKey("born"))
        assertFalse(Layers.moveTo(p, "nobody", Layers.WISH))
    }

    @Test fun `picking a wish with no answer in the Vendor view of an open room leads to the vendor's answer`() {
        val p = room()
        assertTrue(Layers.answerWaits(p, "w1", VENDOR))
        assertTrue(Layers.answerWaits(p, "l1", VENDOR), "a wished Line is answered as a wish mark is")
        assertTrue(Layers.answerWaits(p, "w2", VENDOR), "on every surface")
        assertFalse(Layers.answerWaits(p, "s1", VENDOR), "a surveyed mark is never answered")
        assertFalse(Layers.answerWaits(p, "v1", VENDOR), "nor the vendor's own mark")
        assertFalse(Layers.answerWaits(p, "nobody", VENDOR))
        // only the Vendor view leads there: in every other view a picked wish is changed, and its named cell answers it
        for (g in listOf(ALL, SURVEY, WISHES)) assertFalse(Layers.answerWaits(p, "w1", g))
        // a frozen room holds the answer itself, in every view
        for (v in Layers.VIEWS) assertFalse(Layers.answerWaits(p, "w1", Layers.gate(v, true)), v)
        assertFalse(Layers.answerWaits(p, "w1", null), "no gate, no layers")
        // once it is answered the wish is picked as ever
        assertTrue(Layers.setAnswer(p.surface("front"), "w1", "agree", "", "a1"))
        assertFalse(Layers.answerWaits(p, "w1", VENDOR))
        assertTrue(Layers.answerWaits(p, "l1", VENDOR), "the answer to one wish is not the answer to another")
        assertTrue(Layers.clearAnswer(p.surface("front"), "w1"))
        assertTrue(Layers.answerWaits(p, "w1", VENDOR), "cleared, it waits again")
    }

    @Test fun `a wish is tied to a surveyed mark of its own surface and the tie leaves when that mark does`() {
        val p = room()
        assertEquals(listOf("s1"), Layers.tieable(p, "w1").map { it.id })
        assertEquals(emptyList(), Layers.tieable(p, "w2"), "no surveyed mark on the right wall")
        assertEquals(emptyList(), Layers.tieable(p, "s1"), "only a wish is tied")
        assertFalse(Layers.tie(p, "w2", "s1"), "never across surfaces")
        assertFalse(Layers.tie(p, "w1", "v1"), "never to a vendor mark")
        assertTrue(Layers.tie(p, "w1", "s1"))
        assertEquals("s1", p.markById("w1")!!.second.extra["tied"])
        assertEquals("FW1", Layers.tiedTo(p, "w1")?.code)
        assertEquals(emptyMap(), p.markById("s1")!!.second.extra, "the surveyed mark is not touched")
        p.surface("front").marks.removeAll { it.id == "s1" }
        Layers.prune(p)
        assertFalse(p.markById("w1")!!.second.extra.containsKey("tied"))
        assertFalse(Layers.untie(p, "w1"))
    }

    @Test fun `a wish is tied to the wall it is on by the record's own word, and a person reads the wall's name`() {
        val p = room()
        assertEquals("@surface", Layers.TIE_SURFACE)
        assertFalse(Layers.tie(p, "s1", Layers.TIE_SURFACE), "only a wish is tied")
        // moved, DESIGN-imagemeter §37 (it read "never a vendor mark"): a vendor's suggestion is tied as a wish is
        assertTrue(Layers.tie(p, "v1", Layers.TIE_SURFACE), "a vendor's suggestion is tied as a wish is")
        assertFalse(Layers.tie(p, "l1", Layers.TIE_SURFACE), "a wished Line has no tie")
        assertNull(Layers.tiedName(tx, p, "w1"))
        assertTrue(Layers.tie(p, "w2", Layers.TIE_SURFACE), "a wall with no surveyed mark on it is still a tie")
        assertEquals("Right wall", Layers.tiedName(tx, p, "w2"))
        assertTrue(Layers.tie(p, "w1", "s1"))
        assertEquals("FW1", Layers.tiedName(tx, p, "w1"), "a surveyed mark is named by its code on the phone")
        Layers.setAnswer(p.surface("front"), "w1", "agree", "", "a1")
        val before = Layers.signature(p, "w1")
        assertTrue(Layers.tie(p, "w1", Layers.TIE_SURFACE), "ONE tie: the wall takes the place of the mark")
        val w1 = p.markById("w1")!!.second
        assertEquals(Layers.TIE_SURFACE, w1.extra["tied"], "sent to S5 as it is")
        assertTrue(Layers.tiedToSurface(p, "w1"))
        assertNull(Layers.tiedTo(p, "w1"), "the wall is no mark")
        assertEquals("Front wall", Layers.tiedName(tx, p, "w1"))
        assertEquals(before, Layers.signature(p, "w1"), "the tie is no change of the wish: the vendor's answer stays")
        assertEquals("→Front wall", Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.ALL, false))?.act)
        assertEquals(listOf("s1"), Layers.tieable(p, "w1").map { it.id }, "the wall is offered before the marks, not among them")
        p.surface("front").marks.removeAll { it.id == "s1" }
        Layers.prune(p)
        assertEquals(Layers.TIE_SURFACE, w1.extra["tied"], "the wall cannot leave: its tie is kept")
        // moved, DESIGN-imagemeter §37 (it read "out of the Wish list, the tie goes with it"): a suggestion keeps its
        // tie, and it goes with the mark to Survey
        assertTrue(Layers.moveTo(p, "w1", Layers.VENDOR))
        assertEquals(Layers.TIE_SURFACE, p.markById("w1")!!.second.extra["tied"], "a suggestion keeps the wall as its tie")
        assertTrue(Layers.tiedToSurface(p, "w1"))
        assertTrue(Layers.moveTo(p, "w1", Layers.SURVEY))
        assertFalse(p.markById("w1")!!.second.extra.containsKey("tied"), "out of the sized layers, the tie goes with it")
        assertFalse(Layers.tiedToSurface(p, "w1"))
        assertTrue(Layers.untie(p, "w2"))
        assertNull(Layers.tiedName(tx, p, "w2"))
    }

    @Test fun `a note in the Survey layer is never offered as what a wish is tied to`() {
        val p = room()
        p.surface("front").marks.add(mark("n1", "FN1", t = MarkLife.NOTE_TYPE))
        assertEquals(listOf("s1"), Layers.tieable(p, "w1").map { it.id })
    }

    // ------------------------------------------------------------------ the vendor's answer

    @Test fun `an answer is one entry on the surface, read first on its wish, and rewritten in place`() {
        val p = room(); val f = p.surface("front")
        assertNull(Layers.answerOn(f, "w1"))
        assertFalse(Layers.setAnswer(f, "w1", "maybe", "", "a1"), "only agree, change, cannot")
        assertTrue(Layers.setAnswer(f, "w1", "change", "450 deep", "a1"))
        assertEquals(listOf(mapOf("id" to "a1", "on" to "w1", "ans" to "change", "note" to "450 deep")), f.extra["answers"])
        assertEquals(listOf("id", "on", "ans", "note"), ((f.extra["answers"] as List<*>)[0] as Map<*, *>).keys.toList())
        assertTrue(Layers.setAnswer(f, "w1", "agree", "", "a2"))
        val a = Layers.answerOn(f, "w1")!!
        assertEquals("a1", a.id, "the entry keeps its id")
        assertEquals("agree", a.ans)
        assertEquals(1, (f.extra["answers"] as List<*>).size)
        assertTrue(Layers.clearAnswer(f, "w1"))
        assertFalse(Layers.clearAnswer(f, "w1"))
        assertEquals(emptyList<Any?>(), f.extra["answers"])
    }

    // Amit, 18 Dec 2026: "if vendor is not agree, he must comment with his notes there" (DESIGN-imagemeter §37). S5 QUOTE
    // stage keeps an answer with an empty note (5ea8ff7, 19 Dec 2026), so what the phone writes is the only guard.
    @Test fun `a new or changed Change or Cannot is kept only with a note, an Agree with none -- the phone is the only guard`() {
        val f = room().surface("front")
        for (ans in listOf(Layers.CHANGE, Layers.CANNOT)) for (blank in listOf("", "   ")) {
            assertTrue(Layers.needsNote(ans, blank), ans)
            assertFalse(Layers.setAnswer(f, "w1", ans, blank, "a1"), "$ans with no note")
        }
        assertNull(Layers.answerOn(f, "w1"), "nothing written")
        assertFalse(Layers.needsNote(Layers.AGREE, ""))
        assertTrue(Layers.setAnswer(f, "w1", Layers.AGREE, "", "a1"), "Agree needs none")
        assertFalse(Layers.setAnswer(f, "w1", Layers.CANNOT, " ", "a2"), "a changed answer needs it too")
        assertEquals(Layers.AGREE, Layers.answerOn(f, "w1")?.ans, "the answer stands as it was")
        assertTrue(Layers.setAnswer(f, "w1", Layers.CANNOT, "no room", "a2"))
        assertEquals(listOf(Layers.CANNOT, "no room"), Layers.answerOn(f, "w1")?.let { listOf(it.ans, it.note) })
        // an answer S5 sends back with no note is read as it stands: the guard is on what the phone writes
        f.extra = SurveyPrep.withKey(f.extra, "answers", listOf(mapOf("id" to "a1", "on" to "w1", "ans" to "change", "note" to "")))
        assertEquals(Layers.CHANGE, Layers.answerOn(f, "w1")?.ans)
    }

    // The review of the trades build, 19 Dec 2026: a Change or a Cannot picked with its note typed was lost when the
    // vendor's sheet was left by Back or a tap outside it -- every way of leaving it now sends what Close sends
    @Test fun `leaving the vendor's sheet by Done, Close, Back or a tap outside sends the answer picked with its note, and a Change or a Cannot with none sends nothing`() {
        val was = Layers.Answer("a1", "w1", Layers.CHANGE, "450 deep")
        assertFalse(Layers.answerSends(null, "450 deep", null), "nothing picked")
        for (ans in listOf(Layers.CHANGE, Layers.CANNOT)) for (blank in listOf("", "  "))
            assertFalse(Layers.answerSends(ans, blank, null), "$ans with no note")
        assertTrue(Layers.answerSends(Layers.CANNOT, "no room", null), "picked, its note typed")
        assertTrue(Layers.answerSends(Layers.AGREE, "", null), "Agree needs none")
        assertFalse(Layers.answerSends(Layers.CHANGE, " 450 deep ", was), "the answer kept, with the note kept")
        assertTrue(Layers.answerSends(Layers.CHANGE, "500 deep", was), "the note changed")
        assertTrue(Layers.answerSends(Layers.CANNOT, "450 deep", was), "the answer changed")
        assertFalse(Layers.answerSends(Layers.CANNOT, "", was), "a blank note keeps the answer that was")
        // survey prep's Back and its tap outside the sheet call, before closing, what the sheet's answer left them
        val app = "app/src/main/kotlin/com/malletcrafts/interiorestimate/"
        val screen = I18n.android.resolve(app + "SurveyPrepScreen.kt").readText()
        val views = I18n.android.resolve(app + "LayerViews.kt").readText()
        assertEquals(2, screen.split("itemKeep[0]?.invoke(); itemSheet = null").size - 1, "Back and the tap outside")
        for (line in listOf("if (can && k != null && Layers.answerSends(k, text, answer)) onAnswer(k, text)",
                "SideEffect { keep[0] = { send() } }", "DisposableEffect(keep) { onDispose { keep[0] = null } }"))
            assertEquals(1, views.split(line).size - 1, line)
    }

    @Test fun `an answer with a word that is none of the three is no answer, and a stored value that is no list is kept`() {
        val f = room().surface("front")
        f.extra = SurveyPrep.withKey(f.extra, "answers", listOf(mapOf("id" to "a1", "on" to "w1", "ans" to "later", "note" to "")))
        assertNull(Layers.answerOn(f, "w1"))
        f.extra = SurveyPrep.withKey(f.extra, "answers", "odd")
        assertFalse(Layers.setAnswer(f, "w1", "agree", "", "a9"))
        assertEquals("odd", f.extra["answers"])
    }

    @Test fun `the answers ride in the record at the surface, where S5 reads them`() {
        val p = room()
        Layers.setAnswer(p.surface("front"), "w1", "cannot", "no room", "a1")
        val w = SurveyPrepFile.encode(p, 3000.0, 4000.0, 2700.0)["w"] as Map<*, *>
        val front = w["front"] as Map<*, *>
        assertEquals(listOf(mapOf("id" to "a1", "on" to "w1", "ans" to "cannot", "note" to "no room")), front["answers"])
        val els = front["els"] as List<*>
        assertEquals("wish", (els[1] as Map<*, *>)["born"])
        assertFalse((els[0] as Map<*, *>).containsKey("born"), "a surveyed mark is written as it always was")
    }

    // ------------------------------------------------------------------ a changed wish loses its answer

    @Test fun `a wish that changes in place, size, type or figures loses its vendor answer, on the phone`() {
        val p = room(); val f = p.surface("front"); val sigs = HashMap<String, String>()
        Layers.setAnswer(f, "w1", "agree", "", "a1")
        // moved, DESIGN-imagemeter §37: a Change is kept only with its note (Layers.needsNote)
        assertTrue(Layers.setAnswer(f, "l1", "change", "450 deep", "a2"))
        assertEquals(emptyList(), Layers.afterChange(p, sigs), "the first look clears nothing")
        assertEquals(emptyList(), Layers.afterChange(p, sigs))
        p.markById("w1")!!.second.x0 = 0.45
        assertEquals(listOf("FW2"), Layers.afterChange(p, sigs))
        assertNull(Layers.answerOn(f, "w1"))
        assertNotNull(Layers.answerOn(f, "l1"), "another wish keeps its answer")
        p.actual["FL1.len"] = 1200.0
        assertEquals(listOf("FL1"), Layers.afterChange(p, sigs), "a figure of the wish is a change")
        assertEquals(emptyList(), Layers.afterChange(p, sigs))
    }

    @Test fun `a note, a tie or a lock on a wish keeps the vendor's answer, and so does a change to another mark`() {
        val p = room(); val f = p.surface("front"); val sigs = HashMap<String, String>()
        Layers.setAnswer(f, "w1", "agree", "", "a1")
        Layers.afterChange(p, sigs)
        val e = p.markById("w1")!!.second
        e.extra = SurveyPrep.withKey(e.extra, "note", "paint it white")
        e.extra = SurveyPrep.withKey(e.extra, "locked", true)
        Layers.tie(p, "w1", "s1")
        p.markById("s1")!!.second.x0 = 0.05
        p.actual["FW1.w"] = 900.0
        assertEquals(emptyList(), Layers.afterChange(p, sigs))
        assertEquals("agree", Layers.answerOn(f, "w1")?.ans)
    }

    @Test fun `an answer given to a wish in the same step is kept, and a wish the edit deleted takes its answer with it`() {
        val p = room(); val f = p.surface("front"); val sigs = HashMap<String, String>()
        Layers.afterChange(p, sigs)
        Layers.setAnswer(f, "w1", "agree", "", "a1")
        assertEquals(emptyList(), Layers.afterChange(p, sigs))
        f.marks.removeAll { it.id == "w1" }
        assertEquals(emptyList(), Layers.afterChange(p, sigs))
        assertEquals(emptyList<Any?>(), f.extra["answers"], "an answer on a wish that is gone is taken away")
    }

    @Test fun `an undo brings a wish back with other figures, so its old answer goes`() {
        val p = room(); val f = p.surface("front"); val sigs = HashMap<String, String>()
        Layers.setAnswer(f, "w1", "agree", "", "a1")
        Layers.afterChange(p, sigs)
        val before = p.copy()                         // the step undo goes back to: w1 at 0.4, answered
        p.markById("w1")!!.second.x0 = 0.45
        Layers.afterChange(p, sigs)                   // the answer is cleared
        val step = p.copy()                           // what the screen held when undo was pressed
        val back = SurveyPrep.Prep(before.surfaces, p.actual, before.extra, before.extraSurfaces)
        assertEquals("agree", Layers.answerOn(back.surface("front"), "w1")?.ans, "the undone record holds the old answer")
        assertEquals(listOf("FW2"), Layers.reconcile(back, step, sigs), "it was given to the wish as it stood after the move")
        assertNull(Layers.answerOn(back.surface("front"), "w1"))
        assertEquals(emptyList(), Layers.afterChange(back, sigs), "and the memory is the undone room's")
    }

    @Test fun `seeding the memory clears and prunes nothing, and the next change is judged against it`() {
        val p = room(); val f = p.surface("front"); val sigs = HashMap<String, String>()
        Layers.setAnswer(f, "w1", "agree", "", "a1")
        Layers.setAnswer(f, "gone", "agree", "", "a9")        // an answer on no wish: prune would take it, seed must not
        p.markById("w1")!!.second.x0 = 0.45                   // a change made while frozen: the answer stays
        Layers.seed(p, sigs)
        assertEquals("agree", Layers.answerOn(f, "w1")?.ans)
        assertEquals(2, (f.extra["answers"] as List<*>).size, "seed prunes nothing")
        assertEquals(setOf("w1"), Layers.answeredIds(p), "only wishes count as answered")
        assertEquals(emptyList(), Layers.afterChange(p, sigs), "the seeded room is the one the next change is compared with")
        p.markById("w1")!!.second.x0 = 0.5
        assertEquals(listOf("FW2"), Layers.afterChange(p, sigs))
        assertEquals(emptySet(), Layers.answeredIds(p))
    }

    // ------------------------------------------------------------------ read-only

    @Test fun `while frozen the Wish-list and Vendor marks are read-only and Survey stays editable`() {
        val p = room()
        for (view in Layers.VIEWS) {
            val g = Layers.gate(view, true)
            assertNull(Layers.hold(p, "s1", g), "Survey is never held")
            assertEquals(Layers.Hold.FROZEN, Layers.hold(p, "w1", g))
            assertEquals(Layers.Hold.FROZEN, Layers.hold(p, "v1", g))
            assertEquals(Layers.Hold.FROZEN, Layers.hold(p, "l1", g))
        }
        assertNull(Layers.hold(p, "w1", ALL))
        assertNull(Layers.hold(p, "w1", WISHES))
        assertNull(Layers.hold(p, "v1", VENDOR))
        assertEquals(Layers.Hold.VENDOR_VIEW, Layers.hold(p, "w1", VENDOR), "in the Vendor view a wish is answered, never moved")
        assertNull(Layers.hold(p, "w1", 2), "no gate, no hold")
        assertNull(Layers.hold(p, "w1", null))
    }

    @Test fun `a figure of a held item is held with it, and a surveyed figure never is`() {
        val p = room()
        assertEquals(Layers.Hold.FROZEN, Layers.heldKey(p, "FW2.w", FROZEN))
        assertEquals(Layers.Hold.FROZEN, Layers.heldKey(p, "FL1.len", FROZEN))
        assertNull(Layers.heldKey(p, "FW1.w", FROZEN))
        assertNull(Layers.heldKey(p, "room.L", FROZEN))
        assertNull(Layers.heldKey(p, "FW2.w", ALL))
        assertEquals(Layers.Hold.VENDOR_VIEW, Layers.heldKey(p, "FW2.w", VENDOR))
    }

    @Test fun `a refused act says why in one sentence`() {
        assertEquals("FW2 is frozen — the Project Manager unfreezes the room first", Layers.refuse(tx, "FW2", Layers.Hold.FROZEN))
        assertEquals("FW2 is a wish — show Wish list or All to change it", Layers.refuse(tx, "FW2", Layers.Hold.VENDOR_VIEW))
        assertEquals("This is frozen — the Project Manager unfreezes the room first", Layers.refuse(tx, "", Layers.Hold.FROZEN))
    }

    @Test fun `Clear and Lock all run only with All shown and the room not frozen`() {
        assertTrue(Layers.bulk(ALL))
        assertFalse(Layers.bulk(SURVEY)); assertFalse(Layers.bulk(WISHES)); assertFalse(Layers.bulk(FROZEN))
        assertEquals("Show All layers first — this acts on every layer's marks", Layers.refuseBulk(tx, WISHES))
        assertEquals("The room is frozen — this would change its wishes", Layers.refuseBulk(tx, FROZEN))
    }

    // ------------------------------------------------------------------ the rules the screen already asks, at a gate

    @Test fun `at a gate the screen's own rules follow the layers and at a phase they are what they were`() {
        val p = room()
        val s1 = p.markById("s1")!!.second; val w1 = p.markById("w1")!!.second; val l1 = p.measById("l1")!!.second
        assertTrue(PhaseTools.holds(ALL)); assertTrue(PhaseTools.holds(FROZEN))
        assertTrue(PhaseTools.editable(s1, FROZEN)); assertFalse(PhaseTools.editable(w1, FROZEN)); assertFalse(PhaseTools.editable(l1, FROZEN))
        assertTrue(PhaseTools.editable(w1, ALL)); assertTrue(PhaseTools.editable(l1, WISHES)); assertFalse(PhaseTools.editable(w1, VENDOR))
        assertTrue(PhaseTools.editable(w1, null), "an unread stage edits everything, as before")
        assertTrue(PhaseTools.delOk(w1, ALL)); assertFalse(PhaseTools.delOk(w1, FROZEN)); assertTrue(PhaseTools.delOk(s1, FROZEN))
        assertFalse(PhaseTools.delOk(p, "l1", FROZEN))
        assertTrue(PhaseTools.copyOk(w1, ALL, null), "a wish is duplicated at a gate")
        assertFalse(PhaseTools.copyOk(w1, FROZEN, null))
        assertTrue(PhaseTools.bulk(ALL)); assertFalse(PhaseTools.bulk(SURVEY)); assertFalse(PhaseTools.bulk(FROZEN))
        assertTrue(PhaseTools.bulk(null)); assertTrue(PhaseTools.bulk(0)); assertFalse(PhaseTools.bulk(2))
        assertEquals("FW2 is frozen — the Project Manager unfreezes the room first", PhaseTools.refuseText(tx, w1, FROZEN))
        assertEquals("FL1 is frozen — the Project Manager unfreezes the room first", PhaseTools.refuseText(tx, l1, FROZEN))
        assertEquals("FW2 is a wish — show Wish list or All to change it", PhaseTools.refuseText(tx, w1, VENDOR))
        assertEquals("The room is frozen — this would change its wishes", PhaseTools.refuseBulk(tx, FROZEN))
    }

    @Test fun `at a gate a new mark is born into the layer and the chip says which`() {
        assertEquals("exist", PhaseTools.asFor(ALL, null))
        assertEquals("wish", PhaseTools.asFor(ALL, "wish"))
        assertEquals("wish", PhaseTools.asFor(WISHES, null))
        assertEquals("vadd", PhaseTools.asFor(VENDOR, "wish"))
        assertEquals("exist", PhaseTools.asFor(FROZEN, "vadd"))
        assertEquals(PhaseTools.AsChip.CYCLE, PhaseTools.asChip(ALL), "with All shown the chip opens the choice")
        assertEquals(PhaseTools.AsChip.FIXED, PhaseTools.asChip(WISHES))
        assertEquals(PhaseTools.AsChip.FIXED, PhaseTools.asChip(FROZEN))
        val c = SurveyPrepPalette.chip(tx, "front", "W", ALL, "wish")!!
        assertTrue(c.cycles)
        assertTrue(c.asText!!.startsWith("to Wish list"), c.asText)
        assertEquals("A new mark goes to", c.asLabel)
        val v = SurveyPrepPalette.chip(tx, "front", "W", VENDOR, "wish")!!
        assertFalse(v.cycles)
        assertEquals("to Vendor review", v.asText)
        assertEquals("to Survey", SurveyPrepPalette.chip(tx, "front", "W", FROZEN, "wish")!!.asText)
    }

    @Test fun `a mark placed at a gate carries born and no state key, a surveyed one nothing`() {
        val w = mark("n1", "FW9")
        assertEquals("wish", MarkLife.placeAs(w, "wish", ALL, at))
        assertEquals(mapOf<String, Any?>("born" to "wish"), w.extra)
        val v = mark("n2", "FW8")
        assertEquals("vadd", MarkLife.placeAs(v, "vadd", VENDOR, at))
        assertEquals(mapOf<String, Any?>("born" to "vadd"), v.extra)
        val s = mark("n3", "FW7")
        assertNull(MarkLife.placeAs(s, "exist", ALL, at))
        assertEquals(emptyMap(), s.extra)
        val n = mark("n4", "FN1", t = MarkLife.NOTE_TYPE)
        assertEquals("wish", MarkLife.placeAs(n, "wish", ALL, at), "a Note joins a layer as any mark does")
        assertEquals("existing", "existing".takeIf { MarkLife.lifeOf(w) == MarkLife.EXIST }, "the state stays Existing")
    }

    @Test fun `the sheet of a held mark takes nothing`() {
        val p = room()
        val st = MarkSheet.open(p, "w1")!!.copy(note = "changed while frozen")
        var snaps = 0
        val a = MarkSheet.apply(p, st, FROZEN, at) { snaps++ }
        assertEquals(MarkSheet.Outcome.UNCHANGED, a.outcome)
        assertEquals(0, snaps)
        assertFalse(p.markById("w1")!!.second.extra.containsKey("note"))
        val open = MarkSheet.apply(p, MarkSheet.open(p, "w1")!!.copy(note = "paint it white"), ALL, at) { snaps++ }
        assertEquals(MarkSheet.Outcome.DONE, open.outcome, "and an open room's wish takes its note")
        assertEquals("paint it white", p.markById("w1")!!.second.extra["note"])
    }

    // ------------------------------------------------------------------ the count a Freeze shows

    @Test fun `the Freeze sheet counts wishes and answers photo by photo, in the one surface order`() {
        val p = room()
        p.surface("ceil").marks.add(mark("v9", "CW1", VADD))
        p.surface("front").marks.add(mark("n1", "FN1", WISH, t = MarkLife.NOTE_TYPE))
        Layers.setAnswer(p.surface("front"), "w1", "agree", "", "a1")
        val t = Layers.tally(p)
        assertEquals(listOf("front", "right", "ceil"), t.rows.map { it.surface })
        assertEquals(listOf(2, 1, 0), t.rows.map { it.wishes }, "a Note is not a wish to answer")
        assertEquals(listOf(1, 0, 0), t.rows.map { it.answered })
        assertEquals(listOf(1, 0, 1), t.rows.map { it.vendor })
        assertEquals(3, t.wishes); assertEquals(1, t.answered); assertEquals(2, t.vendor)
        assertEquals(listOf("FL1", "RW1"), t.unanswered)
    }

    @Test fun `a room of surveyed marks alone carries nothing a Freeze locks`() {
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        p.surface("front").marks.add(mark("s1", "FW1"))
        assertFalse(Layers.carries(p))
        assertEquals(0, Layers.tally(p).rows.size)
        assertTrue(Layers.carries(room()))
    }

    // ------------------------------------------------------------------ how it is drawn, and the words

    @Test fun `the Wish list is dashed, the Vendor dotted, both solid while frozen, and Survey is drawn as before`() {
        assertNull(Layers.stroke(emptyMap(), false))
        assertNull(Layers.stroke(emptyMap(), true))
        val w = Layers.stroke(WISH, false)!!; val v = Layers.stroke(VADD, false)!!
        assertTrue(w.dash.isNotEmpty()); assertTrue(v.dash.isNotEmpty())
        assertNotSame(w.dash, v.dash)
        assertTrue(Layers.stroke(WISH, true)!!.dash.isEmpty())
        assertTrue(Layers.stroke(VADD, true)!!.dash.isEmpty())
        assertNull(Layers.colour(Layers.SURVEY))
        assertEquals(0x0F766E, Layers.colour(Layers.WISH))
    }

    @Test fun `the client's file draws a wish solid and wide, a suggestion in wide dots, and numbers in an ink that reads`() {
        // Amit, 18 Dec 2026: "client wish list is very dim on export. it should be visible." (DESIGN-imagemeter §37)
        assertNull(Layers.stroke(emptyMap(), false, strong = true))
        val w = Layers.stroke(WISH, false, strong = true)!!; val v = Layers.stroke(VADD, false, strong = true)!!
        assertTrue(w.dash.isEmpty()); assertEquals(Layers.STRONG_W, w.width)
        assertEquals(Layers.STRONG_DOT, v.dash); assertTrue(v.round); assertEquals(Layers.STRONG_W, v.width)
        // a round cap adds half the width at each end: the gap between two dots must stay open
        assertTrue(v.dash[1] > Layers.STRONG_W)
        assertTrue(Layers.stroke(VADD, true, strong = true)!!.dash.isEmpty())
        // twice a mark's line, and wider than a mark's widest when picked, so the casing shows both sides of it
        assertEquals(2 * 2.5, Layers.STRONG_W)
        assertTrue(Layers.STRONG_CASE_W > Layers.STRONG_W)
        // a light colour takes the dark ink and a deep one white: the electric yellow, the sanitary blue and the grill's
        // green dark; the carpentry brown and the curtains' red white
        for (light in listOf(0xffd43b, 0xd0ebff, 0x82c91e)) assertEquals(Layers.STRONG_CASE, Layers.discInk(light))
        for (deep in listOf(0xa0522d, 0xc2255c, 0x0F766E)) assertEquals(0xffffff, Layers.discInk(deep))
    }

    @Test fun `in All an unanswered wish carries no pill, an answered one its answer, a cleared one says so`() {
        val p = room(); val f = p.surface("front")
        val w1 = p.markById("w1")!!.second
        val all = Layers.Look(Layers.ALL, false)
        assertNull(Layers.tag(tx, p, "front", w1, false, all))
        assertNull(Layers.tag(tx, p, "front", p.markById("s1")!!.second, false, all), "Survey is drawn as before")
        assertEquals("No answer yet", Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.VENDOR, false))?.pill)
        assertEquals("Vendor answer cleared", Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.ALL, false, cleared = setOf("w1")))?.pill)
        Layers.setAnswer(f, "w1", "change", "450 deep", "a1")
        assertEquals("Change", Layers.tag(tx, p, "front", w1, false, all)?.pill)
        Layers.tie(p, "w1", "s1")
        val frozen = Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.ALL, true))!!
        assertEquals("❄ →FW1", frozen.act)
        assertEquals("+ new", Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.ALL, false, tags = mapOf("w1" to Layers.TAG_NEW)))?.pill)
        assertEquals("~ changed", Layers.tag(tx, p, "front", w1, false, Layers.Look(Layers.ALL, false, tags = mapOf("w1" to Layers.TAG_CHANGED)))?.pill)
        assertNotNull(Layers.tag(tx, p, "front", p.markById("v1")!!.second, false, all)?.vplus, "a vendor mark keeps its badge")
    }

    @Test fun `the layers are named as the approved pictures name them`() {
        // the one layer chip and its picker name the four views in full (17 Dec 2026: the four segments, with the
        // Vendor review cut to "Vendor", are gone)
        assertEquals(listOf("All", "Survey", "Wish list", "Vendor review"), Layers.VIEWS.map { Layers.name(tx, it) })
        assertEquals("Vendor review", Layers.name(tx, Layers.VENDOR))
        assertEquals("to Wish list", Layers.chipTo(tx, ALL, "wish"))
        assertEquals(listOf("Agree", "Change", "Cannot"), Layers.ANSWERS.map { Layers.answerWord(tx, it) })
    }

    @Test fun `no layer text shows a figure nobody measured`() {
        val texts = listOf(Layers.refuse(tx, "FW2", Layers.Hold.FROZEN), Layers.refuseBulk(tx, FROZEN), Layers.chipTo(tx, ALL, null),
            tx.layer_ans_cleared, tx.layer_fz_body, tx.layer_fz_foot)
        for (t in texts) assertFalse(t.contains('≈'), t)
    }
}

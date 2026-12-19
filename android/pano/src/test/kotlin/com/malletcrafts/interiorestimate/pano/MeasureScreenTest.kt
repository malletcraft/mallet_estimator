package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.Pick.State
import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.LiteralScan
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * THE ONE STEP THAT MARKS AND MEASURES, READ AS SOURCE (port 63 slice I1b, 23 Nov 2026; DESIGN-imagemeter §13 "Tests
 * that are rewritten", §14 I1, §18, §21). Rewritten from slice M2's pins for 3 · Measure, which went in this slice.
 * Amit, 16 Nov 2026: "do we really need two screen now? which is mark and measure? as we should be measure where marking
 * is done." -- "i do not want explicit box below foto which show the measurements." -- "No foto estimation at all. It
 * confuses user". And on 0.3.345 (23 Nov 2026): "every time i open a foto, it always start from 1 - lines", "Click on
 * save always take me out to room foto", "i want to see all measurements in its units always visible", "Measurements on
 * any mark type alwyas show FM1 , 2 etc.", "no way to set alignment of measurements to line direction".
 *
 * :app is compiled only by CI, so what the screen CALLS is read here; the rules themselves are :pano's and are tested
 * where they live (PickTest, LandingTest, LaserChipTest, PhotoFiguresTest, TurnedLabelsTest, OpenStepTest, SaveStayTest,
 * OneStepTest). These pins hold that the screen asks them, in ONE place each, that what the slice deleted is gone, and
 * -- with the pure half beside each -- the things the design names: no figure text under the photo in any state, no
 * estimate on the editing photo or the 360, every read figure on an unpicked mark, a Line's label without its code, a
 * turned label on a slanted Line, the face opening on Mark once its lines are set, and Save not closing the screen.
 *
 * AND, SINCE SLICE I2b (the panel that slides up; DESIGN-imagemeter §6, §14 I2; Amit, 16 Nov 2026: "a slide up screen in
 * imagemeter give more options", "same for delete button for any item"): NOTHING under the photo but the tool row, NO
 * delete control anywhere but the panel, DONE in the panel's head, the picked item's code a chip that opens it, the
 * photo lifted under it, and Fine move's pad in the nudge row's place.
 *
 * AND, SINCE SLICE F3b (DESIGN-imagemeter §24; Amit, 23 Nov 2026, on 0.3.350: "options like unlock duplicate etc are
 * coming when i tap the mark type very hard. there should be a simple pull out dash which will let me pull up those
 * optios." and "does tape tool make any sense now? as we don't want any foto measured dimensions on fone."): the panel's
 * GRIP on the photo's foot, a control of its own that opens the panel by the tap's one function -- and still nothing in
 * a row under the photo but the tool row; and NO TAPE TOOL: the row offers none, and a Tape a room already has is drawn
 * by the rules as its plain band with its code.
 *
 * Test names are plain ASCII: this container's Kotlin daemon cannot write a class file for a local function or a
 * lambda of a method whose name carries a middle dot or a long dash.
 */
class MeasureScreenTest {

    private val app = "app/src/main/kotlin/com/malletcrafts/interiorestimate/"
    private val pano = "pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/"
    private val sps = app + "SurveyPrepScreen.kt"
    private val spd = app + "SurveyPrepDraw.kt"
    private val pad = app + "SurveyMeasure.kt"
    private val s360 = app + "SurveyPrep360.kt"
    private val tools = app + "SurveyPrepTools.kt"
    private val main = app + "MainActivity.kt"
    private val writer = app + "FaceWriter.kt"

    private val lexed = HashMap<String, String>()

    /** One source under android/ with its comments and the bodies of its string literals blanked (the scanner's own lexer): CODE alone. */
    private fun code(rel: String): String = lexed.getOrPut(rel) {
        val f = I18n.android.resolve(rel)
        assertTrue(f.isFile, "$rel is there (${f.absolutePath})")
        LiteralScan.scan(I18n.android, rel).masked
    }

    /** One source with its comment LINES taken out and its string literals as written: for a pin that names a literal. */
    private fun text(rel: String): String {
        val f = I18n.android.resolve(rel)
        assertTrue(f.isFile, "$rel is there (${f.absolutePath})")
        return f.readLines().filter { l -> l.trimStart().let { !it.startsWith("//") && !it.startsWith("*") && !it.startsWith("/*") } }.joinToString("\n")
    }

    private fun count(hay: String, needle: String): Int = Regex.fromLiteral(needle).findAll(hay).count()

    /** The six quote stages, then a project whose stage has not been read. */
    private val stages: List<Int?> = listOf(0, 1, 2, 3, 4, 5, null)

    /** Every Kotlin source of the app and the camera module, as its path under android/. */
    private fun appSources(): List<String> = listOf("app/src/main/kotlin", "camera/src/main/kotlin").flatMap { root ->
        I18n.android.resolve(root).walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }
            .map { it.relativeTo(I18n.android).invariantSeparatorsPath }.sorted().toList()
    }

    /** The body of the ONE function (or lambda) declared as [head] in [src], brace to brace. */
    private fun body(src: String, head: String): String {
        assertEquals(1, count(src, head), "one declaration of `$head`")
        val open = src.indexOf('{', src.indexOf(head) + head.length)
        assertTrue(open > 0, "`$head` has a body")
        var depth = 0
        var i = open
        while (i < src.length) {
            when (src[i]) { '{' -> depth++; '}' -> { depth--; if (depth == 0) return src.substring(open, i + 1) } }
            i++
        }
        throw AssertionError("`$head`: its body never closes")
    }

    // ---- a small wall, for the pure halves ---------------------------------------------------------------------

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun ab(s: String) = SurveyPrep.size(s, L, W, H)
    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.surface("front").marks.add(SurveyPrep.Mark("d1", "D", "FD1", 300.0, 1200.0, 0.0, 2100.0))
        p.surface("front").marks.add(SurveyPrep.Mark("w1", "W", "FW1", 1500.0, 2400.0, 900.0, 2100.0))
        p.addMeas("front", SurveyMeas.LINE, listOf(doubleArrayOf(500.0, 1600.0), doubleArrayOf(1300.0, 2200.0)), "m1")
        p.addMeas("front", SurveyMeas.TAPE, listOf(doubleArrayOf(0.0, 1000.0), doubleArrayOf(1234.0, 1000.0)), "t1")
        return p
    }
    private fun sc(p: SurveyPrep.Prep, stage: Int? = 0, step: String = StepRoute.MARK) = Pick.Scene(p, stage, step, ::ab)

    // ---- 1 · Lines, 2 · Mark, 3 · 360 ------------------------------------------------------------------------

    @Test fun `the steps are Lines Mark and 360 - 3 Measure, its panel, its bar, all and fire are gone from the screen`() {
        assertEquals(listOf("lines", "mark", "360"), StepRoute.ROUTE)
        val c = code(sps)
        for (gone in listOf("StepRoute.MEASURE", "measurePanel", "prepSteps", "prepMode", "MeasureFlow.move", "MeasureFlow.onFace",
            "MeasureFlow.onItem", "SpMeasureBar", "allFigs", "sp_measure_all", "fun fire()", "fun barStep", "fun walkOn", "fun measureAt",
            "fun sayCheck", "fun figureTap", "fun markTap", "fun selectMark", "fun selectMeas", "fun selectChain", "measureHit",
            "photoSays", "checkEst", "DimLayout.Scope", "var active by", "var sel by"))
            assertEquals(0, count(c, gone), "SurveyPrepScreen.kt still has $gone")
        assertEquals(2, count(c, "if (mode == StepRoute.LINES) linesPanel() else markPanel()"), "portrait and landscape")
        assertEquals(1, count(c, "val mode = PhaseTools.routeMode(modeSet, quoteStage) { StepRoute.isFace(tab) && frameOf(tab) != null }"))
        assertEquals(2, count(c, "PhaseTools.routeSteps(quoteStage)"), "the strip and the press routed to a step")
        assertEquals(1, count(c, "val ask = PhaseTools.routeAsk(m, quoteStage) { StepRoute.isFace(tab) && frameOf(tab) != null }"))
        assertEquals(0, count(code(pad), "SpMeasureBar"), "the measure bar is deleted, not hidden")
        for (rel in appSources()) assertEquals(0, count(code(rel), "StepRoute.MEASURE"), "$rel names the old third step")
        // nothing scrolls, and there is no list
        assertEquals(0, count(c, "verticalScroll")); assertEquals(0, count(c, "listView"))
    }

    // ---- picked, held, gold: ONE value, Pick's -----------------------------------------------------------------

    @Test fun `what is picked held and gold is one value and every event that changes it asks Pick`() {
        val c = code(sps)
        assertEquals(1, count(c, "var pick by remember { mutableStateOf(Pick.NONE) }"))
        // (the scene is the room as the layer switch shows it -- seen(), Layers.shown -- since Layers on a photo)
        assertEquals(1, count(c, "fun scene() = Pick.Scene(seen(), quoteStage, mode) { s -> ab(s) }"))
        // the events of the design's table, each asked of Pick
        for (call in listOf("Pick.tap(scene(), pick, hit, line)", "Pick.handle(pick, pt)", "Pick.longPress(scene(), pick, mid)",
            "Pick.placed(scene(), ", "Pick.duplicated(scene(), c.id)", "Pick.locked(scene(), pick, mid)", "Pick.deleted(pick, mid)",
            "Pick.undone(scene(), pick)", "Pick.tab(pick, tab, t)", "Pick.step(pick, mode, m, tab, ask)", "Pick.next(scene(), pick, tab)",
            "Pick.settle(scene(), pick)", "Pick.shaped(scene(), pick, mid)", "Pick.empty(pick)"))
            assertTrue(count(c, call) >= 1, "the screen asks $call")
        // the keypad is shut or opened as the answer says, AFTER Pick was asked
        val took = body(c, "fun took(o: Pick.Out, face: String = tab, body: Boolean = false)")
        assertTrue(took.indexOf("if (o.stay) return") in 0 until took.indexOf("padDoes(o.pad)"))
        assertTrue(took.indexOf("padDoes(o.pad)") < took.indexOf("pick = o.state"))
        // only the HELD item moves: the gesture asks Pick.drag, and only the held item's handles are handed to the hit test
        assertEquals(1, count(c, "when (Pick.drag(sceneS, pickS, e.id)) {"))
        assertEquals(3, count(c, "Pick.handleId(pickS)"), "the hit test, the body grab and the ends")
        // a press picks nothing until it lifts: the tap is the one place the press acts on 2 - Mark
        assertEquals(2, count(c, "if (selecting) { if (!endGrabbed) onTapS(pressHit, pressLine) }\n"), "a tap, and a double tap until slice I4 -- and a tap on an END of the held item is that end's, never one on empty photo")
        // the pure half: a mark the walk reached is not held, and a drag on it pans
        val p = wall(); val walked = Pick.next(sc(p), Pick.NONE, "front").state
        assertEquals(State("d1", false, "FD1.w"), walked)
        assertEquals(Pick.Drag.PAN, Pick.drag(sc(p), walked, "d1"))
        assertEquals(Pick.Drag.MOVE, Pick.drag(sc(p), Pick.body(sc(p), walked, "d1").state, "d1"), "one tap gives the handles back")
    }

    // ---- nothing under the photo shows a measurement, deletes, or fires the laser -----------------------------

    @Test fun `nothing stands under the photo but the keypad - the toolbar is the screen's foot - no figure text but the keypad's own display line, and the picked item's row is gone`() {
        val c = code(sps)
        val panel = body(c, "val markPanel: @Composable () -> Unit =")
        // what stands there is StepRoute's answer, and WHAT IS PICKED OR HELD IS NOT ASKED: the keypad while it is open,
        // and otherwise nothing -- the ONE TOOLBAR is the screen's own foot, in every phase (Amit, 1 Dec 2026)
        assertEquals(1, count(panel, "when (StepRoute.underMark(keypad = padOpen && pick.gold != null)) {"))
        assertEquals(1, count(panel, "StepRoute.Under.TOOLS -> Unit")); assertEquals(1, count(panel, "StepRoute.Under.KEYPAD ->"))
        assertEquals(1, count(panel, "SpMeasurePad(land,")); assertEquals(0, count(c, "Under.NOTHING")); assertEquals(0, count(c, "SpPlusRow"))
        // nothing of the picked item is drawn there: no label, no code, no nudge, no padlock, no way to its sheet
        for (gone in listOf("Row(", "Text(", "SpButton(", "SpPadlock(", "SpToolBar(", "selNow()", "openPanel(", "toggleLock(", "sm.code", "PhotoFigures.nameOf", "Pick."))
            assertEquals(0, count(panel, gone), "under the photo: $gone")
        // the toolbar is drawn ONCE, by the one lambda, which each layout calls where barUp says it stands
        // (its first argument is the tile on since §37: an armed wish type's own, else the tool's -- PlusBar.keyOf)
        assertEquals(1, count(c, "SpToolBar(tab, PlusBar.keyOf(tool, wishOn), land,")); assertEquals(2, count(c, "if (barUp) toolBar()"), "portrait's foot and landscape's far right")
        assertEquals(1, count(c, "StepRoute.underMark(keypad = padOpen && pick.gold != null) == StepRoute.Under.TOOLS"), "barUp: not while the keypad is up")
        // none of it reads a reading, a figure or an estimate
        for (figure in listOf("prep.actual", "rowValue", "MarkDims", "MeasurePad.live", "SurveyChain.vals", "SurveyMeas.plen", "MeasureText",
            "PhotoFigures.ofMark"))
            assertEquals(0, count(panel, figure), "the panel under the photo reads $figure")
        // THE KEYPAD'S DIGITS ARE READ THERE ONCE, AND ONLY TO BE HANDED TO THE KEYPAD FOR ITS OWN DISPLAY LINE (Amit,
        // 16 Dec 2026, his phone test of 0.3.387: "when i am keying in measurements using keyboard, it was not showing
        // real time numbers"; DESIGN-imagemeter §34 -- until then this pinned that the panel never read them)
        assertEquals(1, count(panel, "padNow()")); assertEquals(1, count(panel, "padName()"))
        assertEquals(1, count(panel, "SpMeasurePad(land, padName(), padNow(), onKey = { k -> padPress(k) },"))
        assertEquals(1, count(c, "fun padName(): String = pick.gold?.let { g -> MeasurePad.name(tx, prep, g) { s -> ab(s) } }.orEmpty()"))
        for (gone in listOf("fun nudgeMark(", "heldRowDp", "Under.HELD", "Under.ROW", "row.nudges", "row.padlock", "row.sheet")) assertEquals(0, count(c, gone), "SurveyPrepScreen.kt still has $gone")
        // THE KEYPAD HAS ONE DISPLAY LINE, over its keys and as tall as StepRoute says: the figure's NAME, the pad's OWN
        // TEXT -- the stored reading until a key is pressed, then the digits typed: MeasurePad.State, never an estimate --
        // and the unit, mm. It reads nothing of the room itself. The tool row's `▸` carries no number
        val k = code(pad)
        assertEquals(1, count(k, "Text(name,"), "the figure's name"); assertEquals(1, count(k, "Text(now.text,"), "the digits being typed")
        assertEquals(1, count(k, "name: String,")); assertEquals(1, count(k, "now: MeasurePad.State,"))
        assertEquals(1, count(k, ".height(StepRoute.padLineDp(land).dp)"), "its height is the one the photo's arithmetic counts")
        assertTrue(k.indexOf("Text(now.text,") in 0 until k.indexOf("MbKey("), "the line stands OVER the keys")
        assertEquals(1, count(text(pad), "Text(\"mm\", Modifier.padding(start = 6.dp), color = MB_GOLD, fontSize = 12.sp) // text:value unit"), "always mm")
        for (never in listOf("MeasurePad.live", "prep.", ".est", "PhotoUnit", "inch")) assertEquals(0, count(k, never), "the keypad reads $never")
        val t = code(tools)
        assertEquals(1, count(t, "Text(SurveyPrepPalette.NEXT_GLYPH,"), "`▸` is the glyph alone")
        assertEquals(1, count(t, "ToolBar.NEXT -> next.label ?: word"), "its count is in its description only")
        // the pure half, in every state: the toolbar stands whatever is picked, held or gold, and the photo keeps its
        // 518 dp -- "picking a mark changes nothing under the photo" (§14 I2)
        val p = wall(); p.actual["FD1.w"] = 905.0
        for (st in listOf(Pick.NONE, State("d1", true, "FD1.h"), State("d1", false, "FD1.h"), State("m1", true, "F-M1.len"))) {
            val under = StepRoute.underMark(keypad = false)
            assertEquals(StepRoute.Under.TOOLS, under, "$st"); assertEquals(518, StepRoute.markPhotoDp(under), "$st")
            val next = SurveyPrepPalette.nextSlot(Tx.EN, p, "front", st.gold, 0, StepRoute.MARK, ::ab)
            assertFalse(next.label.orEmpty().isEmpty() && next.shown, "$st")
        }
        assertEquals(listOf("TOOLS", "KEYPAD"), StepRoute.Under.values().map { it.name })
        assertEquals(SurveyPrepPalette.NEXT_GLYPH, "▸")
    }

    @Test fun `no delete control anywhere but the toolbar - no disc on the photo or the 360, no menu, no act in the sheet - and there it is after the divider`() {
        val c = code(sps); val p3 = code(s360); val sheet = code(app + "MarkSheet.kt")
        val panel = body(c, "val markPanel: @Composable () -> Unit =")
        assertEquals(0, count(panel, "deleteMark("), "a row under the photo deletes"); assertEquals(0, count(panel, "SP_DELETE"))
        assertEquals(0, count(code(pad), "elete"))
        // THE FLOATING TRASH AND THE LONG-PRESS MENU ARE GONE from every source of the app (port 63 slice I2b)
        for (rel in appSources()) for (gone in listOf("trashAt", "trashSpot(", "Pick.trash(", "onDeleteS", "SpCtxMenu", "ctxPick(", "DeleteGuard.menuTop(", "trashOf("))
            assertEquals(0, count(code(rel), gone), "$rel still has $gone")
        assertEquals(0, count(p3, "elete("), "the 360 deletes nothing by itself")
        // ONE WAY IN: the toolbar's Delete cell, where ToolBar.delete answers what it is -- red and one tap, or grey with
        // its reason -- and the sheet has no delete at all (Amit, 1 Dec 2026: "Delete in the bar")
        assertEquals(3, count(c, "deleteMark("), "its declaration, the model's own call, and the toolbar's Delete")
        val bar = body(c, "val toolBar: @Composable () -> Unit =")
        assertEquals(1, count(bar, "val del = ToolBar.delete(tx, prep, pick.picked, quoteStage)"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.READY -> pick.picked?.let { id -> deleteMark(id) }"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.GUARDED -> del.reason?.let { t -> say(t) }"))
        assertEquals(1, count(bar, "ToolBar.DeleteState.NONE -> Unit"))
        for (gone in listOf("deleteMark", "onPanelAct", "MsActs", "MS_DEL", "DeleteGuard")) assertEquals(0, count(sheet, gone), "the sheet still has $gone")
        assertEquals(0, count(c, "fun panelAct(")); assertEquals(0, count(c, "onPanelAct"))
        // the pure half: for every kind of item Delete is the cell AFTER the divider, apart from everything pressed
        // often, and red -- one tap -- for an item the model lets go
        val p = wall()
        assertEquals(ToolBar.DELETE, ToolBar.DIVIDER_BEFORE); assertTrue(ToolBar.DIVIDER_DP > DeleteGuard.CLEAR_DP)
        // ... and LAST and ALONE since 3 Dec 2026: More went to the end of the second row, Tools stands before the divider
        for (next in listOf(false, true)) assertEquals(listOf(ToolBar.TOOLS, ToolBar.DELETE), ToolBar.items(next).takeLast(2), "$next")
        for (id in listOf("d1", "m1", "t1")) assertEquals(ToolBar.DeleteState.READY, ToolBar.delete(Tx.EN, p, id, 0).state, id)
        assertEquals(ToolBar.DeleteState.NONE, ToolBar.delete(Tx.EN, p, null, 0).state)
        val past = ToolBar.delete(Tx.EN, p, "d1", 1)
        assertEquals(ToolBar.DeleteState.GUARDED, past.state, "a surveyed mark after Survey is the phase's"); assertFalse(past.reason.isNullOrEmpty())
    }

    @Test fun `Done is in the panel's head - no close glyph and no foot Done - and the panel rests half way in portrait, whole in landscape and while typing`() {
        val sheet = code(app + "MarkSheet.kt"); val st = text(app + "MarkSheet.kt"); val c = code(sps)
        // DONE AT THE RIGHT END OF THE HEAD, where no fold can hide it; the foot's Done and the ✕ are gone
        val head = body(sheet, "private fun MsHead(h: MarkSheet.Head, tall: Dp, onDone: () -> Unit)")
        assertEquals(1, count(head, "Text(h.done, color = MS_INK,")); assertEquals(1, count(head, ".clickable(enabled = h.doneEnabled, role = Role.Button) { onDone() }"))
        assertTrue(head.indexOf("Text(buildAnnotatedString {") in 0 until head.indexOf("Text(h.done,"), "the name first, Done last in the row")
        assertEquals(1, count(sheet, "Text(h.done,"), "ONE Done"); assertEquals(0, count(sheet, "MsDone")); assertEquals(0, count(sheet, "v.close")); assertEquals(0, count(st, "\"✕\""))
        assertEquals(2, count(sheet, "MsHead(v.head, MarkSheet.HEAD"), "portrait and landscape, each its head")
        // the head and what the sheet said are OUTSIDE what scrolls: in each layout MsHead and MsSaid come before the
        // scrolling column -- and the sheet has NO row of acts: they are the toolbar's and its second row's
        val port = "private fun MsPortrait(v: MarkSheet.PanelView, a: MarkSheetActions, cap: Double?, typing: () -> Unit, pulled: () -> Unit)"
        for ((layout, scrolls) in listOf(port to "verticalScroll(scroll)", "private fun MsLandscape(v: MarkSheet.PanelView, a: MarkSheetActions, typing: () -> Unit)" to "verticalScroll(rememberScrollState())")) {
            val b = body(sheet, layout)
            assertTrue(b.indexOf("MsHead(") in 0 until b.indexOf("MsSaid(v.said)")); assertTrue(b.indexOf("MsSaid(v.said)") < b.indexOf(scrolls), layout)
            assertEquals(1, count(b, "verticalScroll("), layout); assertEquals(1, count(b, scrolls), layout)
        }
        // WHERE IT RESTS is MarkSheet's answer, asked once as it opens; the grip is the sheet's own handle in portrait only
        val sp = body(sheet, "internal fun SpMarkSheet(v: MarkSheet.PanelView, land: Boolean, a: MarkSheetActions)")
        assertEquals(1, count(sp, "var whole by remember(land) { mutableStateOf(MarkSheet.opensWhole(land, v)) }"))
        assertEquals(1, count(sp, "val grip: (@Composable () -> Unit)? = if (MarkSheet.hasGrip(land)) { { MsGrip { y -> onTopS(y) } } } else null")); assertEquals(1, count(sp, "dragHandle = grip,"))
        // THE HALF REST IS THE PANEL'S OWN, NEVER THE LIBRARY'S ANCHOR (the review of I2, finding 1): material3 1.3 sends an
        // expanded sheet back to its half anchor at every resize -- the keyboard coming up above all -- so the library's sheet
        // is given NO half anchor, nothing here asks it to expand, and the half rest is a cap on the content, lifted when
        // a box takes the keyboard or the blocks are pulled up
        assertEquals(1, count(sp, "rememberModalBottomSheetState(skipPartiallyExpanded = MarkSheet.SKIPS_LIBRARY_HALF, confirmValueChange = mayHide)"))
        assertEquals(1, count(sheet, "skipPartiallyExpanded"), "one sheet state, and its half anchor is :pano's to switch")
        for (gone in listOf("sheet.expand(", "partialExpand(", "rememberCoroutineScope", "scope.launch")) assertEquals(0, count(sheet, gone), "the sheet composable still has $gone")
        assertEquals(1, count(sp, "val cap = MarkSheet.contentCapDp(LocalConfiguration.current.screenHeightDp.toDouble(), land, whole)"))
        assertEquals(1, count(sp, "val boxFocused: () -> Unit = { whole = MarkSheet.wholeAfter(land, whole, typing = true) }"))
        assertEquals(1, count(sp, "val pulled: () -> Unit = { whole = MarkSheet.wholeAfter(land, whole, pulled = true) }"))
        assertEquals(1, count(sp, "if (land) MsLandscape(v, a, boxFocused) else MsPortrait(v, a, cap, boxFocused, pulled)"))
        val pb = body(sheet, port)
        assertEquals(1, count(pb, "val rest = if (cap != null) Modifier.heightIn(max = cap.toFloat().dp) else Modifier"))
        assertEquals(1, count(pb, "Column(rest.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) {"), "the cap is on the head and the blocks together")
        assertEquals(1, count(pb, "val up by remember { derivedStateOf { scroll.value > 0 } }")); assertEquals(1, count(pb, "LaunchedEffect(up) { if (up) pulled() }"))
        // a box that takes the keyboard makes it whole: both boxes say so
        assertEquals(2, count(sheet, ".onFocusChanged { f -> if (f.isFocused) typing() }"), "a Why box and the note")
        // IT TAKES NO TAP FOR ITS FIRST 300 MS: the sheet asks before it lets itself be closed, the screen before everything else
        assertEquals(1, count(sp, "remember { { to: SheetValue -> to != SheetValue.Hidden || answersS() } }"))
        assertEquals(1, count(c, "if (MarkSheet.answers(cur, SystemClock.uptimeMillis())) panel = cur.with(f)"))
        assertEquals(9, count(c, " typed { cur -> MarkSheet."), "every chip, box and keystroke of the blocks goes through the one gate")
        assertEquals(1, count(body(c, "fun barAct(slot: ToolBar.Slot)"), "if (!slot.on || panel != null) return"), "no act of the second row runs under an open sheet")
        assertEquals(1, count(c, "onDone = { if (panel?.let { cur -> MarkSheet.answers(cur, SystemClock.uptimeMillis()) } == true) panelDone() },"))
        assertEquals(1, count(c, "panel = MarkSheet.openPanel(prep, mid, SystemClock.uptimeMillis(), longPress, focusMove, fresh, hist.size)"), "the one place it opens, by the clock it is asked by")
        // the pure half: where Done is, and where the panel rests
        val p = wall()
        assertTrue(MarkSheet.GRIP_DP + MarkSheet.HEAD_DP < MarkSheet.halfRestDp(756.0), "Done, in the head, is above the half rest")
        val view = MarkSheet.panel(Tx.EN, p, MarkSheet.openPanel(p, "d1", 0L)!!, 0, null)!!
        assertEquals("Done", view.head.done); assertTrue(view.head.doneEnabled)
        assertFalse(MarkSheet.opensWhole(false, view), "portrait: half way"); assertTrue(MarkSheet.opensWhole(true, view), "landscape: whole")
        assertTrue(MarkSheet.standsWhole(false, typing = true)); assertFalse(MarkSheet.standsWhole(false, typing = false))
        assertEquals(378.0, MarkSheet.GRIP_DP + MarkSheet.contentCapDp(756.0, land = false, whole = false)!!, "half way: the grip and the capped content")
        assertEquals(null, MarkSheet.contentCapDp(756.0, land = false, whole = MarkSheet.wholeAfter(false, false, typing = true)), "typing: no cap, whatever the keyboard does to the window")
        assertTrue(MarkSheet.wholeAfter(false, false, pulled = true)); assertTrue(MarkSheet.wholeAfter(false, true), "and it never falls back to half")
    }

    @Test fun `the picked item's code is a chip - a tap on it, and a long press when the finger lifts, open the panel - and the photo lifts under it`() {
        val c = code(sps); val d = code(spd); val p3 = code(s360)
        // THE CHIP: placed by SurveyPrepTouch before the figures, its tap box kept clear by their layout, drawn over everything
        val marks = body(d, "fun drawMarks(c: Canvas, tx: Tx, audience: SheetMarks.Audience, s: String, o: Marks, m: (Double, Double) -> FloatArray, u: Float)")
        // (port 63 slice Q2 moved this pin: the chip keeps clear of the held mark's FOUR CORNERS where they are free --
        //  `freeAt`, Quad.freeCorners through the painter's mapping -- and of its eight tabs or a spot's middle otherwise)
        assertEquals(1, count(marks, "chipOf = SurveyPrepTouch.codeChip(bb, SurveyPrepTouch.handlesOf(bb, spot, freeAt), pen(chipFs, true).measureText(chipSays).toDouble(),"))
        assertEquals(1, count(marks, "val freeAt = Quad.freeCorners(sm, isFree)?.map { q -> m(sq.x(q[0]), sq.y(q[1])).let { at -> doubleArrayOf(at[0].toDouble(), at[1].toDouble()) } }"))
        assertEquals(1, count(marks, "cw, ch, dpx, SurveyPrepTouch.chipLift(hand, chipFs, u.toDouble(), dpx), o.keep)"))
        assertEquals(1, count(marks, "chipOf = SurveyPrepTouch.codeChipOfLine(scr, pen(chipFs, true).measureText(chipSays).toDouble(), cw, ch, dpx, o.keep)"))
        assertEquals(1, count(marks, "val name = PhotoFigures.nameOf(o.prep, o.pick ?: Pick.State(o.selId, false, o.active))"), "its words are the item's name, P4's one place")
        assertEquals(2, count(marks, "SurveyPrepTouch.chipText("))
        assertTrue(marks.indexOf("chipOf?.let { k -> codes.add(k.tap) }") in 0 until marks.indexOf("val laid = if (PhotoFigures.laysOut(o.mode))"), "placed before the figures, and handed to their layout")
        assertTrue(marks.indexOf("drawGuide(c, g, o.a, o.b, ::face, o.guideAlpha, o.dp)") < marks.indexOf("chipOf?.let { k -> codeChip(c, k, chipSays, chipInk, chipFs, o.dp) }"), "drawn last")
        assertEquals(2, count(marks, "val chipped = sel && chipOf != null"), "a box mark and a point: its code is not drawn inside as well")
        // it is drawn for the PICKED item, held or not, on 2 - Mark with no tool on -- and the press finds it after the handles
        assertEquals(1, count(c, "chip = mode == StepRoute.MARK && !SurveyPrepPalette.armed(tool),"))
        assertEquals(1, count(text(sps), "shown = if (which == \"main\") shown else null,"), "the loupe fills nothing")
        assertEquals(1, count(c, "nodes, SurveyChain.NODE_HIT_DP * density.density, body = bodyGrab(sx, sy) != null, chip = shown.chip?.tap)"))
        assertEquals(1, count(c, "if (o.options) pick.picked?.let { pid -> openPanel(pid) }"), "Pick row 7")
        // A LONG PRESS takes the item at the press and opens its panel WHEN THE FINGER LIFTS -- not after a pinch or a cancel
        assertEquals(1, count(c, "if (onLongPressS(gid)) longId = gid")); assertEquals(1, count(c, "if (opens != null && lifted && !pinch) onOptionsS(opens)"))
        assertTrue(c.indexOf("if (onLongPressS(gid)) longId = gid") < c.indexOf("if (opens != null && lifted && !pinch) onOptionsS(opens)"))
        assertEquals(1, count(c, "fun longLifted(mid: String) { if (pick.picked == mid) openPanel(mid, longPress = true) }"))
        assertEquals(1, count(p3, "if (actS.longPress(gid)) longId = gid")); assertEquals(1, count(p3, "if (opens != null && lifted && !pinch) actS.options(opens)"))
        // THE PHOTO LIFTS UNDER THE PANEL by what PhotoLift answers -- a layout offset of the whole photo, so every touch
        // maps through it -- from the panel's top edge as the panel's own grip reports it
        assertEquals(1, count(c, "PhotoLift.lift(y0, y0 + boxH, top.toDouble(), y0 + min(item.t, tap?.t ?: item.t), y0 + max(item.b, tap?.b ?: item.b),"))
        assertEquals(1, count(c, "PhotoLift.MARGIN_DP * density.density, land).roundToInt()"))
        assertEquals(1, count(c, "Box(Modifier.fillMaxSize().offset { IntOffset(0, -liftPx()) }.background(Color.Black)"))
        assertEquals(1, count(c, "onTop = { y -> panelTop = y }))")); assertEquals(1, count(c, "shown = shown, panelTop = { panelTop },"))
        assertEquals(1, count(code(app + "MarkSheet.kt"), "onTop(at[1] + c.positionInRoot().y)"))
        // FINE MOVE: the pad is NudgePad's, over the photo, and it follows every Pick event
        // (port 63 slice Q2 moved this pin: Fine move is told whether the mark's corners are free, by the screen's one rule --
        //  a tab pressed before `Four corners` is then the whole mark, never an edge with no handle on screen)
        assertEquals(1, count(c, "pad = NudgePad.start(prep, mid, quoteStage, last, box, shown.w, shown.h, pxPerDp,\n" +
            "            free = Quad.freeIn(prep, mid, freeId, pick.picked, last))"))
        // FINE MOVE IS THE SECOND ROW'S (Amit, 1 Dec 2026): the row closes and the pad opens; the sheet is not in its way
        // any more, so there is no step of Done's for it to share
        assertEquals(1, count(c, "MarkSheet.FINE -> { rowOpen = false; fineMove(id) }")); assertEquals(1, count(c, "fun fineMove(mid: String) {"))
        assertEquals(2, count(c, "fineMove("), "its declaration and the second row's act: nothing starts one any other way")
        assertEquals(1, count(c, "val r = NudgePad.press(prep, st, key, a[0], a[1]) { snapshot() }"))
        assertEquals(1, count(c, "pad = NudgePad.afterEvent(prep, pad, pick, quoteStage, o.nudge, body)")); assertEquals(1, count(c, "part = NudgePad.touched(part, before, o, body)"))
        assertEquals(1, count(c, "val fineNow = if (marking) NudgePad.after(prep, pad, pick, quoteStage) else null"))
        assertEquals(1, count(c, "for (row in NudgePad.GRID) {")); assertEquals(1, count(c, "eh?.i?.let { pi -> onHandleS(NudgePad.pointPart(pi)) }"))
        // NOTHING ON THE PAD IS THE PHOTO'S (the review of I2, finding 5; NudgePad.swallows): the pad's whole box -- edge and
        // empty cells -- takes the press before the photo does, and a key takes its press over its whole 40 dp cell: the
        // press comes BEFORE the 2 dp the key is drawn inside, so there is no gutter between two keys
        val np = body(c, "private fun SpNudgePad(st: NudgePad.State, modifier: Modifier, onKey: (NudgePad.Key) -> Unit)")
        assertEquals(1, count(np, "Column(modifier.pointerInput(Unit) { detectTapGestures { } }.padding(NudgePad.EDGE_DP.toFloat().dp)) {"))
        assertEquals(1, count(np, "Box(cell.clickable(role = Role.Button) { onKey(k) }")); assertEquals(1, count(np, ".clickable("))
        assertTrue(np.indexOf("Box(cell.clickable(role = Role.Button) { onKey(k) }") < np.indexOf(".padding(2.dp).clip(shape)"), "the press is on the cell, the inset is how it is drawn")
        assertEquals(0, count(np, "cell.padding(")); assertEquals(1, count(np, "val cell = Modifier.size(NudgePad.CELL_DP.toFloat().dp)"))
        // THE PART IT NUDGES IS DRAWN SOLID (finding 6; NudgePad.solid): the photo is handed the Fine move, the editing photo
        // alone draws it, and each handle asks the one rule -- a mark's tabs by their own keys, a Line's and a Tape's ends
        assertEquals(1, count(c, "fine = fineNow,")); assertEquals(1, count(text(sps), "nudge = if (which == \"main\") fine else null), mm, u)"), "the loupe draws none solid")
        assertEquals(1, count(d, "val solid = NudgePad.solid(o.nudge, e.id, k)")); assertEquals(1, count(d, "for (k in SurveyPrepTouch.TABS) {"))
        assertEquals(1, count(d, "val at = SurveyPrepTouch.tabAt(k, p[0].toDouble(), q[0].toDouble(), p[1].toDouble(), q[1].toDouble())"))
        assertEquals(2, count(d, "solid = { i -> NudgePad.solid(o.nudge, q.id, NudgePad.pointPart(i)) })"), "a Line or an area, and a Tape")
        // (port 63 slice Q2 moved this count 3 -> 4: a mark whose corners are free shows four round corner handles in the
        //  tabs' place, and each asks the same one rule by its own key, q0 … q3 -- a branch BESIDE the eight tabs)
        assertEquals(1, count(d, "val solid = NudgePad.solid(o.nudge, e.id, Quad.PARTS[i])"), "a free mark's four corners")
        assertEquals(4, count(d, "NudgePad.solid("))
        // (the layer sheets hold a reading back as the panel does: Layers on a photo; and so does the colour sheet -- it
        //  names the picked mark's type, so the gold must not move on beneath it: DESIGN-imagemeter §29, choice 8; and
        //  so does the room export's sheet, which covers the photo: DESIGN-imagemeter §32)
        // moved, DESIGN-imagemeter §37: and so does the list of the marks with figures missing that a held ✓ Save opens
        //  -- it covers the photo too
        assertEquals(1, count(c, "fun sheetOrFinger(): Boolean = photoBusy || panel != null || moreOpen || itemSheet != null || roomSheet || colourOf != null || expOpen || missingOpen\n"), "the pad holds no reading back: it is no sheet")
        // the pure half: the wall's window, long-pressed, then lifted over a half-open panel
        val p = wall(); val o = Pick.longPress(sc(p), Pick.NONE, "d1")
        assertTrue(o.options && o.state.held); assertTrue(MarkSheet.openPanel(p, "d1", 0L, longPress = true) != null)
        assertEquals(0.0, PhotoLift.lift(180.0, 694.0, 378.0, 200.0, 330.0, 12.0), "an item high on the wall is left where it is")
        assertEquals(134.0, PhotoLift.lift(180.0, 694.0, 378.0, 400.0, 500.0, 12.0), "one under the panel comes up 12 dp clear of it")
        assertEquals(0.0, PhotoLift.lift(180.0, 694.0, 378.0, 400.0, 500.0, 12.0, land = true), "nothing lifts in landscape")
    }

    // ---- the toolbar's second row (Amit, 1 Dec 2026: it replaces the grip on the photo's bottom edge) -----------------

    @Test fun `Tools opens the second row over the photo's foot - eight cells that never move, Colour before More, More last - and no handle and no grip is left`() {
        val c = code(sps)
        // ONE WAY IN, AND IT IS VISIBLE: the row is drawn once, only while the toolbar stands and Tools has opened it
        assertEquals(1, count(c, "if (barUp && rowOpen) {"))
        assertEquals(1, count(c, "SpToolRow2(ToolBar.second(tx, prep, pick.picked, quoteStage, asPicked), land, m) { slot -> barAct(slot) }"))
        // Tools' act is ONE tap (Amit, 2 Dec 2026, of the handle: "not easy to pull"): the row comes up alone -- the +
        // strip and the menu shut -- and the same tap puts it away; the bar is told when the strip is open, to light +
        assertEquals(1, count(c, "ToolBar.TOOLS -> { if (!rowOpen) { moreOpen = false; menuOpen = false }; rowOpen = !rowOpen }"))
        assertEquals(1, count(c, "plusOpen = moreOpen,"))
        // THE THIN HANDLE IS GONE, with its 48 dp touch area and everything written for it: nothing in the app names it
        for (src in appSources()) for (gone in listOf("barHandle", "SpBarHandle", "HANDLE_STRIP_DP", "LAND_HANDLE_DP", "HANDLE_HIT_ALONG_DP",
            "handleReachDp", "ToolBar.pulled", "PULL_DP", "ROW2_DP")) assertEquals(0, count(code(src), gone), "$src names $gone")
        // More, the row's last cell, opens the menu and puts the row away -- with or without a pick
        assertEquals(1, count(c, "if (slot.id == ToolBar.MORE) { rowOpen = false; moreOpen = false; menuOpen = true; return }"))
        assertTrue(c.indexOf("if (slot.id == ToolBar.MORE) {") < c.indexOf("val id = pick.picked ?: return\n        if (slot.id == ToolBar.DETAILS)"), "More is asked before the pick is")
        assertEquals(0, count(c, "ToolBar.MORE ->"), "More is no cell of the bar")
        // a sheet is up: the bar under it does not undo, redo or delete behind it (the guard barAct has)
        assertEquals(1, count(c, "val held = panel != null && (item == ToolBar.UNDO || item == ToolBar.REDO || item == ToolBar.DELETE)"))
        // Save in landscape: the bar stays 32 dp and what is short of 48 dp is taken over and under it
        assertEquals(1, count(c, "val below = ToolBar.reachBelowDp(above, own)"))
        assertEquals(2, count(c, "SpTapReach(Modifier.align(Alignment.TopEnd)"))
        // directly above the toolbar in portrait; in landscape a second column directly left of the toolbar's column
        assertEquals(1, count(c, "toolRow2(if (land) Modifier.align(Alignment.CenterEnd).padding(end = (8 + ToolBar.landTakesDp()).dp)\n" +
            "                    else Modifier.align(Alignment.BottomCenter).padding(bottom = ToolBar.heightDp().dp))"))
        // THE GRIP IS GONE, with everything that was written for it: nothing in the app names it
        for (src in appSources()) for (gone in listOf("PanelGrip", "SpPanelGrip", "gripAt", "pinching", "notesPx")) assertEquals(0, count(code(src), gone), "$src names $gone")
        // EIGHT CELLS IN ONE ORDER whatever is picked, so nothing moves under the finger (Amit, 13 Dec 2026, on the
        // pictures of the Colour button: "s good" -- Colour stands after Details and before More); with nothing picked
        // the six that act on a pick and Colour are grey and More alone is live
        val p = wall()
        val ids = listOf(SurveyPrepEdit.LOCK, SurveyPrepEdit.DUPLICATE, MarkSheet.FINE, ToolBar.SHAPE, SurveyPrepEdit.LOCK_ALL, ToolBar.DETAILS,
            ToolBar.COLOUR, ToolBar.MORE)
        assertEquals(ids, ToolBar.ROW2)
        for (id in listOf<String?>(null, "d1", "w1", "m1", "t1")) assertEquals(ids, ToolBar.second(Tx.EN, p, id, 0, null).map { it.id }, "$id")
        assertEquals(listOf(ToolBar.MORE), ToolBar.second(Tx.EN, p, null, 0, null).filter { it.on }.map { it.id })
        assertTrue(ToolBar.second(Tx.EN, p, "d1", 0, null).all { it.on }, "a mark at Survey has every one")
        // eight EQUAL cells across the 360 dp phone: 45 dp each, as the approved picture has them -- 3 dp under a
        // finger's width ACROSS, in a row a finger's width and more HIGH (ToolBarTest holds the arithmetic)
        assertEquals(45, ToolBar.row2CellDp(ToolBar.PHONE_DP)); assertTrue(ToolBar.ROW2_ROW_DP >= ToolBar.HIT_DP)
        assertTrue(ToolBar.ROW2.size * ToolBar.row2CellDp(ToolBar.PHONE_DP) <= ToolBar.PHONE_DP)
        // COLOUR, the cell before More (DESIGN-imagemeter §29): it is no act on the mark, so it is asked after the pick
        // and Details and BEFORE the act and its refusal -- a lock and the phase do not refuse it; it puts the row away
        // and opens the sheet of colours for the picked mark's TYPE
        assertEquals(1, count(c, "if (slot.id == ToolBar.COLOUR) { rowOpen = false; colourOf = ToolBar.colourType(prep, id); return }"))
        val asked = c.indexOf("if (slot.id == ToolBar.COLOUR) {")
        assertTrue(c.indexOf("val id = pick.picked ?: return\n        if (slot.id == ToolBar.DETAILS)") in 0 until asked, "Colour is asked after the pick is")
        assertTrue(asked < c.indexOf("val act = slot.act ?: return\n        ToolBar.refusal(tx, prep, id, act, quoteStage)"), "and before a lock or the phase can refuse")
        // THE SHEET STANDS ON THE BAR, UPRIGHT ONLY: drawn once, only while the bar is up and the phone upright, 6 dp
        // above the bar; where the bar goes down or the phone is turned it is CLOSED, not hidden, so it never comes
        // back by itself; and the phone's Back shuts it alone -- after the menu, before the + strip and the row
        assertEquals(1, count(c, "colourOf?.let { type ->\n                if (barUp && !land) {"))
        assertEquals(1, count(c, "SpColourSheet(type, Modifier.align(Alignment.BottomCenter).padding(bottom = (ToolBar.heightDp() + 6).dp)\n"))
        assertEquals(1, count(c, "LaunchedEffect(barUp, land) { if (!barUp || land) colourOf = null }"))
        // THE PHOTO LIFTS UNDER IT AS UNDER THE PANEL (the third of the pictures approved on 13 Dec 2026 has the picked
        // mark in view above the sheet): the sheet reports its own top edge on the SCREEN into the state the panel's
        // grip reports into -- so PhotoLift's one rule answers for both -- and takes it back when it goes, or the
        // photo would stay up after the sheet has shut
        assertEquals(1, count(c, ".onGloballyPositioned { c -> val at = IntArray(2); window.getLocationOnScreen(at); panelTop = at[1] + c.positionInRoot().y },"))
        assertEquals(1, count(c, "DisposableEffect(Unit) { onDispose { panelTop = null } }"))
        val sheetAt = c.indexOf("colourOf?.let { type ->\n                if (barUp && !land) {")
        assertTrue(c.indexOf("DisposableEffect(Unit) { onDispose { panelTop = null } }") in sheetAt until c.indexOf("SpColourSheet(type, "), "inside the sheet's own block: it goes when the sheet does")
        assertEquals(4, count(c, "panelTop = "), "handed to the photo once; set by the panel's grip, by the sheet of colours and by its going -- nothing else moves the lift")
        assertEquals(1, count(c, "else if (menuOpen) menuOpen = false\n            else if (colourOf != null) colourOf = null\n            else if (moreOpen) moreOpen = false\n"))
        // a tap anywhere outside the sheet -- the photo, the bar -- shuts it and does nothing else: one box under the
        // sheet takes it, the whole screen wide, with no ripple
        assertEquals(1, count(c, ".clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = tx.common_close) { colourOf = null })"))
        // IN LANDSCAPE THE COLUMN KEEPS ITS SEVEN CELLS: the row asks the rule which cells it draws (ToolBar.drawn),
        // and the swatch with the tick is the one that IS the colour in force -- none when that is not one of the twelve
        val t = code(tools)
        assertEquals(1, count(t, "val cells = ToolBar.drawn(slots, land)"))
        assertEquals(1, count(t, "val now = type.colour"))
        assertEquals(1, count(t, "SpSwatch(c, tx.sp_bar_colour + \" \" + (r * 6 + i + 1), c == now) { onPick(c) }"))
    }

    @Test fun `no Tape tool is offered - not in the row, not as the tool that is on - and a Tape a room already has is drawn by the rules as its plain band with its code`() {
        val c = code(sps); val d = code(spd); val p3 = code(s360); val t = code(tools)
        // THE ROW IS THE RULE'S, and the rule offers no Tape: Line, three types, More and the next figure
        // (since 1 Dec 2026 the + panel lists them: its tools are PlusBar.tools(), and that list has no Tape either;
        // since 3 Dec 2026 the panel is the strip, whose first group carries those tools and no other; since 18 Dec 2026,
        // DESIGN-imagemeter §37, its trade blocks, PlusBar.groups, whose keys are each block's tools and then its tiles)
        assertEquals(1, count(t, "for (key in group.keys.drop(r * cols).take(cols)) SpStripKey(s, key, on, last, onPick)"), "the strip leads with what the rule gives")
        for (s in SurveyPrep.SURFACES) assertEquals(PlusBar.tools(), PlusBar.groups(Tx.EN, s).flatMap { it.tools }, s)
        assertFalse(SurveyPrepPalette.TAPE in PlusBar.tools()); for (s in SurveyPrep.SURFACES) assertFalse(SurveyPrepPalette.TAPE in PlusBar.keys(s), s)
        for (kind in listOf("wall", "floor", "ceil")) {
            val row = SurveyPrepPalette.row(kind)
            assertEquals(6, row.size, kind); assertFalse(row.any { it.key == SurveyPrepPalette.TAPE }, kind); assertEquals(SurveyPrepPalette.LINE, row.first().key, kind)
        }
        assertEquals(listOf(SurveyPrepPalette.LINE), SurveyPrepPalette.offered())
        // ONE TOOL IS ON, the rule's answer -- never the Tape's, whatever was last picked, at every stage
        assertEquals(1, count(c, "val tool = PhaseTools.toolFor(toolSet, quoteStage)"))
        for (st in stages) assertEquals(SurveyPrepPalette.SEL, PhaseTools.toolFor(SurveyPrepPalette.TAPE, st), "at $st")
        // A TAPE THAT IS THERE: no graduation and no length on the screen's two painters -- each asks the rule, and no app
        // source asks the old names (FeaturesTest holds every line) -- and since slice M3 a saved picture has none either
        assertEquals(1, count(d, "for (tk in SurveyMeas.ticksOf(len, screen = SurveyMeas.onScreen(o.mode))) {")); assertEquals(1, count(p3, "for (tk in SurveyMeas.ticksOf(len, screen = true)) {"))
        assertEquals(1, count(d, "val txt = if (quiet) SurveyMeas.tapeFigure(len) else SurveyMeas.tapeTag(if (draft) null else code, len)"))
        assertEquals(1, count(p3, "val txt = SurveyMeas.tapeSays(if (draft) null else code, len)"))
        for (rel in appSources()) for (old in listOf("tapeTicks(", "tapeShown(")) assertEquals(0, count(code(rel), old), "$rel asks $old by itself")
        val p = wall(); val t1 = p.measById("t1")!!.second; val len = SurveyMeas.plen(t1.pts)
        assertTrue(SurveyMeas.ticksOf(len, screen = true).isEmpty(), "on the photo and the 360: its plain band"); assertTrue(SurveyMeas.ticksOf(len, screen = false).isEmpty(), "a saved picture's: none (slice M3)")
        assertEquals("", SurveyMeas.tapeFigure(len)); assertEquals("", PhotoFigures.tape(t1), "no length")
        // ITS CODE is its one label: along the band while it is not picked (placed with every other label, no tap target),
        // on its chip while it is; on the 360, which draws no chip, past its far end
        assertEquals("F-T1", PhotoFigures.tapeLabel(t1, picked = false)); assertEquals("", PhotoFigures.tapeLabel(t1, picked = true))
        assertEquals("F-T1", SurveyMeas.tapeSays(t1.code, len)); assertEquals("", SurveyMeas.tapeSays(null, len), "one being pulled: nothing -- and none can be")
        assertEquals("F-T1 ▾", SurveyPrepTouch.chipText(PhotoFigures.nameOf(p, State("t1", true, null))!!))
        val toPx: (Double, Double) -> DoubleArray = { x, y -> doubleArrayOf(x / 10, (H - y) / 10) }
        val textW = { s: String, fs: Double, _: Boolean -> s.length * fs * 0.6 }
        val shown = DimLayout.placeShown(PhotoFigures.items(p, "front", W, H, Pick.NONE, toPx, 1.0, textW), W / 10, H / 10, emptyList(), 1.0, 1.0)
        assertEquals(listOf("F-T1"), shown.plates.filter { it.markId == "t1" }.map { it.fig.text }); assertTrue(shown.tags.none { it.code.startsWith("t1") }, "its name takes no tap")
        assertTrue(PhotoFigures.items(p, "front", W, H, State("t1", true, null), toPx, 1.0, textW).none { it.id == "t1" }, "picked: its chip names it")
        // STILL PICKED, MOVED AND DELETED: a tap on its line picks and holds it, the second row lights Lock, Fine move and
        // Lock all for it -- no Duplicate -- and the toolbar's Delete is ready
        val held = Pick.tap(sc(p), Pick.NONE, null, "t1").state
        assertEquals(State("t1", true, null), held)
        assertEquals(listOf(SurveyPrepEdit.LOCK, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL, SurveyPrepEdit.DELETE), MarkSheet.acts(Tx.EN, p, "t1", 0, null).all.map { it.id })
        assertEquals(listOf(SurveyPrepEdit.LOCK, MarkSheet.FINE, SurveyPrepEdit.LOCK_ALL), ToolBar.second(Tx.EN, p, "t1", 0, null).filter { it.on && it.act != null }.map { it.id })
        assertEquals(ToolBar.DeleteState.READY, ToolBar.delete(Tx.EN, p, "t1", 0).state)
        assertTrue(PhaseTools.editable(p, "t1", 0) && MarkSheet.fineOk(p, "t1", 0))
        assertTrue(p.deleteMark("t1")); assertTrue(p.measById("t1") == null)
    }

    /** Until 4 Dec 2026 nothing on 2 - Mark fired the laser. Amit, that day: "I want D2 fire laser meter as well to record
     *  measurements on selected mark line" -- FIRE on the photo does, and it alone (AimFire; DESIGN-imagemeter §28).
     *  The review of that build, the same day: ONE holder of AimFire.State, moved by aimDo alone, so a FIRE in flight
     *  is the rule's to refuse; a clock for the beam and one for the shot; and the screen's leaving -- the ONE laser
     *  command that is not aimDo's -- has the client put the beam out before it lets the link go. */
    @Test fun `on 2 Mark only FIRE fires the laser - by AimFire's rule - the meter's own button reads too, and the chip in the top bar only connects`() {
        val c = code(sps)
        assertEquals(2, count(c, "disto.measure()"), "1 - Lines' reference D2 (until slice I4), and FIRE: no third")
        assertEquals(1, count(body(c, "fun fireRef(k: String)"), "disto.measure()"))
        // FIRE and AIM: what is sent to the meter is AimFire.on's, done in one place
        val aim = body(c, "fun aimDo(e: AimFire.Event)")
        assertEquals(1, count(aim, "val step = AimFire.on(aim, e)")); assertEquals(1, count(aim, "aim = step.state"))
        // where the buttons are is ONE holder of AimFire.State -- lit and in flight are not two flags that could disagree --
        // and aimDo alone moves it: a tap in flight comes to the rule, which sends nothing
        assertEquals(1, count(c, "var aim by remember { mutableStateOf(AimFire.State.IDLE) }"))
        assertEquals(1, Regex("""\baim\s*=[^=]""").findAll(c).count(), "one assignment to `aim` in the whole screen: aimDo's")
        assertEquals(1, count(c, "AimFire.on("))
        for (gone in listOf("aimLit", "aimFiring")) assertEquals(0, count(c, gone), gone)
        assertEquals(1, count(aim, "AimFire.Send.MEASURE -> disto.measure()"))
        assertEquals(1, count(aim, "AimFire.Send.BEAM_ON -> disto.laser(true)")); assertEquals(1, count(aim, "AimFire.Send.BEAM_OFF -> disto.laser(false)"))
        assertEquals(2, count(c, "disto.laser("), "the beam is turned on and off by aimDo alone")
        // every event of AimFire is told once: the two buttons, a reading, a refusal, the link, the buttons going, the
        // beam's time and the shot's time -- and aimDo is called with nothing but a named event
        assertEquals(8, AimFire.Event.values().size)
        for (e in AimFire.Event.values()) assertEquals(1, count(c, "aimDo(AimFire.Event.${e.name})"), e.name)
        assertEquals(AimFire.Event.values().size, count(c, "aimDo(AimFire.Event."))
        assertEquals(AimFire.Event.values().size, count(c, "aimDo(") - count(c, "fun aimDo("))
        // the two clocks: one effect keyed on the state, so each starts afresh when the state changes -- the beam's while
        // AIM is lit, the shot's while a FIRE is in flight, none at rest
        val clocks = body(c, "LaunchedEffect(aim)")
        assertEquals(1, count(clocks, "when (aim) {"))
        assertEquals(1, count(clocks, "AimFire.State.LIT -> { delay(AimFire.BEAM_MS); aimDo(AimFire.Event.TIMED_OUT) }"))
        assertEquals(1, count(clocks, "AimFire.State.FIRING -> { delay(AimFire.FIRE_MS); aimDo(AimFire.Event.FIRE_TIMED_OUT) }"))
        assertEquals(1, count(clocks, "AimFire.State.IDLE -> Unit"))
        assertEquals(1, count(c, "AimFire.BEAM_MS")); assertEquals(1, count(c, "AimFire.FIRE_MS"))
        assertEquals(1, count(c, "LaunchedEffect(aimShown) { if (!aimShown) { aimAt = null; aimDo(AimFire.Event.HIDDEN) } }"))
        // they stand only where AimFire.shown says, and their own drawing sends nothing; the sheet of colours covers
        // their corner as the second row, the + strip, the panel and the menu do, so they are away under it too
        assertEquals(1, count(c, "marking && AimFire.shown(link(), scene(), pick, keypad = padOpen,"))
        assertEquals(1, count(c, "covered = rowOpen || moreOpen || colourOf != null || panel != null || menuOpen || NudgePad.after(prep, pad, pick, quoteStage) != null)"))
        assertEquals(1, count(c, "if (aimShown) SpAimFire(aim, Modifier.align(Alignment.BottomEnd), { at -> aimAt = at },"))
        assertEquals(1, count(c, "onAim = { aimDo(AimFire.Event.AIM) }, onFire = { aimDo(AimFire.Event.FIRE) })"))
        val drawn = body(c, "private fun SpAimFire(st: AimFire.State, modifier: Modifier, onPlaced: (Rect) -> Unit, onAim: () -> Unit, onFire: () -> Unit)")
        for (no in listOf("disto", "measure(", "laser(", "aimDo", "AimFire.on(")) assertEquals(0, count(drawn, no), "SpAimFire names $no")
        assertEquals(1, count(drawn, "AimFire.aim(tx)")); assertEquals(1, count(drawn, "AimFire.fire(tx)"))
        // while a FIRE is in flight FIRE is drawn dimmed and neither button takes a press (the rule refuses it anyway)
        assertEquals(1, count(drawn, "val lit = st == AimFire.State.LIT")); assertEquals(1, count(drawn, "val firing = st == AimFire.State.FIRING"))
        assertEquals(1, count(drawn, ".clickable(enabled = !firing, role = Role.Button) { onAim() }"))
        assertEquals(1, count(drawn, ".clickable(enabled = !firing, role = Role.Button) { onFire() }"))
        assertEquals(2, count(drawn, ".clickable("))
        assertEquals(1, count(drawn, "background(if (firing) SP_GOLD.copy(alpha = 0.45f) else SP_GOLD)"))
        // LEAVING WITH AIM LIT: the beam is put out before the link is let go. The one laser command that is not aimDo's:
        // it is the client's (stop(beamOff)), asked with the state as it is WHEN THE SCREEN GOES -- `aim` is the holder,
        // declared before the effect, read inside onDispose -- and the screen lets the link go nowhere else
        assertEquals(1, count(c, "DisposableEffect(Unit) { onDispose { disto.stop(beamOff = AimFire.beamOn(aim)) } }"))
        assertEquals(1, count(c, "disto.stop(")); assertEquals(1, count(c, "AimFire.beamOn("))
        assertTrue(c.indexOf("var aim by remember { mutableStateOf(AimFire.State.IDLE) }") < c.indexOf("onDispose { disto.stop(beamOff"))
        assertEquals(listOf(sps), appSources().filter { count(code(it), "beamOff") > 0 && !it.endsWith("DistoClient.kt") }, "no other screen leaves that way")
        val d = code(app + "DistoClient.kt")
        val leave = body(d, "fun stop(beamOff: Boolean)")
        assertEquals(1, count(leave, "if (!beamOff || gatt == null || state != State.READY) { stop(); return }"), "nothing to put out, or nobody to tell: the plain stop")
        assertEquals(1, count(leave, "write(Disto.CMD_LASER_OFF)"))
        assertEquals(1, count(leave, "main.postDelayed({ leaving = false; stop() }, LEAVE_MS)"))
        assertTrue(leave.indexOf("ops.clear()") in 0 until leave.indexOf("write(Disto.CMD_LASER_OFF)"), "what was waiting is dropped BEFORE the laser-off is queued, never after")
        assertTrue(leave.indexOf("write(Disto.CMD_LASER_OFF)") < leave.indexOf("main.postDelayed("), "the laser-off is written before the link is let go")
        assertEquals(2, count(leave, "stop()"), "the link is let go by stop() itself: at once with nothing to send, else from the posted runnable")
        for (no in listOf("disconnect()", "close()", "gatt = null", "sleep", "runBlocking", ".join(", ".await(", ".get(")) assertEquals(0, count(leave, no), "stop(beamOff) names $no: it neither closes the link under the write nor waits on the thread")
        assertEquals(1, count(d, "const val LEAVE_MS = 200L")); assertEquals(0, count(d, "Thread.sleep"))
        // while it leaves, no reading is handed to a screen that has gone and a dropped link is not tried again
        assertEquals(1, count(body(d, "private fun handle(c: BluetoothGattCharacteristic, value: ByteArray?)"), "if (leaving) return"))
        assertEquals(1, count(d, "if (status != BluetoothGatt.GATT_SUCCESS && retries < 3 && !leaving) {"))
        // and the plain stop() is what it was, for this screen without a beam and for every other screen
        val plain = body(d, "fun stop()")
        for (yes in listOf("stopScan()", "it.disconnect()", "it.close()", "gatt = null", "ops.clear()", "busy = false", "moveTo(State.OFF)")) assertEquals(1, count(plain, yes), "stop() $yes")
        for (no in listOf("write(", "postDelayed", "leaving", "LASER")) assertEquals(0, count(plain, no), "stop() names $no")
        for (other in listOf("AnnotateScreen.kt", "FacePrepScreen.kt", "LaserTestScreen.kt")) assertTrue(count(code(app + other), "disto.stop()") >= 1, other)
        assertEquals(2, count(d, "Disto.CMD_LASER_OFF"), "laser(false) and stop(beamOff) write it: no third")
        // no figure is laid under them: their place is one of the photo's keep-outs
        assertEquals(1, count(c, "val figKeep = listOfNotNull(fitAt, keepOut).map { f ->"))
        assertEquals(1, count(c, "inch = inch, keepOut = if (aimShown) aimAt else null,"))
        assertEquals(1, count(c, "if (LaserChip.shown(quoteStage)) SpLaserChip(link(), land) {"))
        // (internal since 13 Dec 2026: the room size sheets draw the same chip -- DESIGN-imagemeter §30)
        assertEquals(0, count(body(c, "internal fun SpLaserChip(link: LaserChip.Link, land: Boolean, onClick: () -> Unit)"), "measure("), "the chip never fires")
        // the link starts when a figure turns gold and when survey prep opens, as LaserChip says
        assertEquals(1, count(c, "LaserChip.gold(laserMem, link(), blePermitted(), quoteStage, System.currentTimeMillis())"))
        assertEquals(1, count(c, "LaserChip.opened(laserMem, link(), blePermitted(), quoteStage, System.currentTimeMillis())"))
        assertEquals(1, count(c, "chipDid(LaserChip.state(laserMem, LaserChip.Link.valueOf(st.name), n))"))
        // a reading goes where Landing says, and nowhere else
        assertEquals(1, count(c, "val route = Landing.route(refShot, scene(), pick, r.mm, System.currentTimeMillis())"))
        assertEquals(1, count(c, "val after = Landing.after(scene(), pick, route.code, sheetOrFinger())"))
    }

    /** Amit, 4 Dec 2026: "need a simple toggle button which will show measurements in plain inches and by 1/8 accuracy
     *  instead of mm"; "Photo labels only" (PhotoUnit; DESIGN-imagemeter §28). */
    @Test fun `the unit switch is one visible pill, remembered, and reaches the figures drawn on the photo only`() {
        val c = code(sps)
        // one pill in the top bar, where figures are drawn on the photo; one tap flips it and it is kept
        assertEquals(1, count(c, "if (marking) SpUnitPill(inch, land) {"))
        assertEquals(1, count(c, "var inch by remember { mutableStateOf(unitPrefs.getBoolean(PhotoUnit.PREF_KEY, false)) }"))
        assertEquals(1, count(c, "inch = !inch; unitPrefs.edit().putBoolean(PhotoUnit.PREF_KEY, inch).apply()"))
        val pill = body(c, "private fun SpUnitPill(inch: Boolean, land: Boolean, onClick: () -> Unit)")
        assertEquals(1, count(pill, "PhotoUnit.label(inch)")); assertEquals(1, count(pill, "PhotoUnit.said(tx, inch)"))
        for (no in listOf("disto", "measure(", "laser(")) assertEquals(0, count(pill, no), "the pill names $no")
        // it goes to the photo's painter and to the 360's, and to nothing that writes a file or a record
        assertEquals(1, count(code(spd), "o.inch"), "the painter hands it to the editing photo's layout alone")
        assertEquals(1, count(code(spd), "PhotoFigures.layout(tx, o.prep, s, o.a, o.b, pk, toPx, du, dp, textW, o.live, o.ready, free = o.free, ask = o.ask, inch = o.inch)"))
        assertEquals(1, count(code(s360), "inch = st.inch)")); assertEquals(1, count(code(s360), "SurveyPrep.isLocked(k), ink, w, st.inch)"))
        for (f in appSources().filter { it != sps && it != spd && it != s360 }) {
            val o = code(f)
            assertEquals(0, count(o, "PhotoUnit"), "$f names PhotoUnit"); assertEquals(0, count(o, "inch = inch"), "$f is handed the switch")
        }
        // the keypad takes and shows mm, whatever the switch
        assertEquals(0, count(code(pad), "inch"))
    }

    // ---- no photo estimate, anywhere -----------------------------------------------------------------------------

    @Test fun `no estimate reaches the editing photo or the 360 - the painter asks PhotoFigures and placeShown alone`() {
        val c = code(spd); val t = text(spd)
        // (port 63 slice M3 moved this pin: the painter is handed the picture's audience, for a saved picture's figures)
        val figs = body(c, "private fun figures(c: Canvas, tx: Tx, audience: SheetMarks.Audience, s: String, o: Marks, m: (Double, Double) -> FloatArray, u: Float,")
        // (port 63 slice Q2 moved this pin: the layout is handed the screen's one `free`, so the held mark's four corners are
        //  kept clear where its eight tabs were; what a figure SAYS is unchanged -- no estimate, QuadScreenTest holds it)
        assertEquals(1, count(figs, "PhotoFigures.layout(tx, o.prep, s, o.a, o.b, pk, toPx, du, dp, textW, o.live, o.ready, free = o.free, ask = o.ask, inch = o.inch)"))
        assertEquals(1, count(figs, "DimLayout.placeShown(laid, o.width.toDouble(), o.height.toDouble(), codes + o.keep, du, dp, times)"))
        assertEquals(0, count(c, "DimLayout.mark("), "the old builder printed estimates"); assertEquals(0, count(c, "OldPlace"))
        // (the wish-size build moved this pin, DESIGN-imagemeter §33: a Client wish's own size is drawn teal, by the same call;
        // and §34 moved it again: an empty box to type into -- a four-corner mark's unread side -- is that call's too;
        // and §37 moved it again: a vendor's suggested size is violet, by the same call)
        assertEquals(1, count(c, "MarkDims.plate(f.state, f.active, f.wish, f.box, f.vendor)"),
            "a plate's look is READ, ASK or GOLD -- teal for a wish, violet for a suggestion, an empty box for a four-corner mark's unread side")
        // a Line's, area's, Tape's and chain's own tag is not drawn on the editing photo: their figures are placed with the rest
        // (the review of F3, finding 1, moved this pin: which painter is the screen's is SurveyMeas.onScreen -- every mode
        //  but a saved picture's -- where the painter said `o.mode == "main"`, which left the magnifier out; FeaturesTest holds why)
        // (port 63 slice M3 moved these pins: a SAVED PICTURE's figures are laid out by the same [figures], from
        //  PhotoFigures.saved -- its read figures only -- so its Lines, Tapes and chains are quiet too, and its old painter,
        //  `dims` with its `≈` estimates and `vtag`, is gone. Quiet is every mode that lays the figures out.)
        // (the review of slice M3 moved them again: quiet is PhotoFigures.quiet, true in EVERY mode -- the magnifier too,
        //  where laysOut is false and which must never show a Line's photo length or a chain's `≈`)
        assertEquals(1, count(t, "val quiet = PhotoFigures.quiet(o.mode)")); assertEquals(0, count(t, "val quiet = o.mode"))
        assertEquals(0, count(t, "quiet = PhotoFigures.laysOut("), "no painter's quiet is laysOut alone")
        assertTrue(PhotoFigures.laysOut("main") && PhotoFigures.laysOut("sheet") && !PhotoFigures.laysOut("loupe"))
        assertTrue(PhotoFigures.quiet("main") && PhotoFigures.quiet("sheet") && PhotoFigures.quiet("loupe"))
        assertEquals(2, count(t, "quiet = PhotoFigures.quiet(o.mode))"), "a plotted chain and one being drawn")
        assertEquals(0, count(t, "quiet = o.mode == \"main\")"))
        assertEquals(1, count(figs, "PhotoFigures.saved(tx, o.prep, s, o.a, o.b, toPx, du, dp, textW, audience)"), "a saved picture's: its read figures only")
        assertEquals(1, count(t, "val laid = if (PhotoFigures.laysOut(o.mode)) figures(c, tx, audience, s, o, m, u, codes) else null"))
        for (gone in listOf("dims(c, s, e, o, m", "private fun dims(", "private fun vtag(", "private fun sgn(")) assertEquals(0, count(t, gone), "the saved pictures' old painter: $gone")
        val w = code(writer)
        for (new in listOf("PhotoFigures", "Pick.", "ready =", "ring = ring")) assertEquals(0, count(w, new), "FaceWriter.kt names $new")
        // THE 360: the number alone, no `≈`, no code -- PhotoFigures' 360 tags
        val p3 = code(s360); val p3t = text(s360)
        for (gone in listOf("SurveyMeas.lineTag(", "SurveyMeas.tapeTag(", "SurveyChain.segFigure(", "SurveyChain.totalTag(")) assertEquals(0, count(p3, gone), "the 360 still asks $gone")
        assertEquals(0, count(p3t, "\"≈\""), "a ≈ written on the 360")
        // (each takes the photo's unit, PhotoUnit: mm the number alone, or plain inches -- DESIGN-imagemeter §28)
        assertEquals(1, count(p3, "PhotoFigures.chainSeg360(it, i - 1, inch)")); assertEquals(1, count(p3, "PhotoFigures.chainTotal360(vals, inch)"))
        assertEquals(1, count(p3, "SurveyMeas.shownTag(code, kind, reading, ask = false, inch = inch)"))
        // the pure half: a wall nobody has measured is outlines and codes -- no figure on any unpicked mark, and none of
        // what the photo draws for its Lines and Tapes carries an estimate's glyph
        val p = wall()
        for ((_, figs2) in PhotoFigures.onFace(Tx.EN, p, "front", W, H, Pick.NONE)) assertTrue(figs2.isEmpty())
        for (f in PhotoFigures.ofMark(Tx.EN, p.actual, "front", p.markById("d1")!!.second, W, H, true, null)) assertFalse("≈" in f.text, f.text)
        for (m in p.surface("front").meas) assertFalse("≈" in PhotoFigures.line(m, p.actual, Pick.NONE).text + PhotoFigures.tape(m) + PhotoFigures.line360(m, p.actual))
    }

    @Test fun `every read figure is drawn on an unpicked mark - its size and where it sits`() {
        val p = wall(); p.actual["FD1.w"] = 905.0; p.actual["FD1.l"] = 300.0
        val figs = PhotoFigures.ofMark(Tx.EN, p.actual, "front", p.markById("d1")!!.second, W, H, picked = false, gold = null)
        assertEquals(listOf("FD1.w", "FD1.l"), figs.map { it.code }, "its width and its distance from the corner, read: both shown")
        assertTrue(figs.all { it.look == PhotoFigures.Look.READ })
        assertEquals(listOf("905", "300"), figs.map { it.text })
        // picked, the unread ones are the quiet `?`; the screen hands the painter the pick as it is, never a scope
        val picked = PhotoFigures.ofMark(Tx.EN, p.actual, "front", p.markById("d1")!!.second, W, H, picked = true, gold = null)
        assertTrue(picked.any { it.look == PhotoFigures.Look.ASK && it.text == MarkDims.ASK_TEXT })
        assertEquals(1, count(code(sps), "live = live, keep = figKeep, pick = pick, ready = laserReady, ring = ring,"))
        // ... and after Survey it asks nothing: the phase's own rule, never a `?` that cannot be acted on (the review of I1, finding 5)
        assertEquals(1, count(code(sps), "ask = MeasureFlow.canRead(scene.stage),\n"))
    }

    @Test fun `a Line's label is the number alone - its code only on its chip - and runs along a slanted Line`() {
        val p = wall(); p.actual["F-M1.len"] = 1240.0
        val m = p.measById("m1")!!.second
        assertEquals("1240", PhotoFigures.line(m, p.actual, Pick.NONE).text, "not F-M1 1240 mm")
        assertEquals("F-M1", PhotoFigures.nameOf(p, State("m1", true, null)), "its code names it on its chip")
        assertEquals("F-M1 ▾", SurveyPrepTouch.chipText(PhotoFigures.nameOf(p, State("m1", false, null))!!), "picked by the walk too")
        assertEquals(1, count(code(spd), "val name = PhotoFigures.nameOf(o.prep, o.pick ?: Pick.State(o.selId, false, o.active))")); assertEquals(0, count(code(sps), "PhotoFigures.nameOf("))
        // TURNED TO ITS LINE: the Line runs from (500, 1600) to (1300, 2200) mm on the face -- up and to the right
        val toPx: (Double, Double) -> DoubleArray = { x, y -> doubleArrayOf(x / 10, (H - y) / 10) }
        val items = PhotoFigures.items(p, "front", W, H, Pick.NONE, toPx, 1.0, { s, fs, _ -> s.length * fs * 0.6 })
        val out = DimLayout.placeShown(items, W / 10, H / 10, emptyList(), 1.0, 1.0)
        val plate = out.of("F-M1.len")!!
        val want = LabelAngle.of(50.0, (H - 1600) / 10, 130.0, (H - 2200) / 10)
        assertEquals(want, plate.angle, 1e-9); assertNotEquals(0.0, plate.angle); assertTrue(LabelAngle.upright(plate.angle))
        // the painter turns the plate by that angle, about its own middle
        assertEquals(1, count(code(spd), "if (turned) { c.save(); c.rotate(p.angle.toFloat(), cx, cy) }"))
    }

    // ---- the face opens on Mark; Save saves and stays -------------------------------------------------------------

    @Test fun `the face opens on Mark once its lines are set - on opening and on a face tab - and 1 Lines is one tap away`() {
        val c = code(sps)
        assertEquals(1, count(c, "mutableStateOf(PhaseTools.openedStep(tab, quoteStage, PhaseTools.linesSet(prep, tab, roomSize[0], roomSize[1], roomSize[2])))"))
        assertEquals(1, count(body(c, "fun showTab(t: String)"), "modeSet = PhaseTools.openStep(t, mode, quoteStage, linesSetOf(t))"))
        assertEquals(0, count(c, "mutableStateOf(\"lines\")"), "survey prep no longer opens on 1 - Lines by itself")
        // the pure half
        val p = SurveyPrep.fresh(L, W, H)
        assertEquals(StepRoute.LINES, PhaseTools.openedStep("front", 0, PhaseTools.linesSet(p, "front", L, W, H)), "a fresh capture")
        for (k in SurveyPrep.SLOTS) p.surface("front").set[k] = true
        assertEquals(StepRoute.MARK, PhaseTools.openedStep("front", 0, PhaseTools.linesSet(p, "front", L, W, H)), "its lines set")
        for (st in stages) assertEquals(PhaseTools.Ask.OPEN, PhaseTools.routeAsk(StepRoute.LINES, st) { true }, "1 - Lines at $st")
    }

    @Test fun `Save does not close the screen - it saves, uploads, keeps the size and rewrites the pictures once a press, and only back leaves`() {
        val c = code(sps)
        val save = body(c, "fun saveNow()")
        assertEquals(0, count(save, "onCancel("), "Save leaves"); assertEquals(0, count(save, "onDone"))
        assertEquals(1, count(save, "val fx = SaveStay.effects(done, ok, SaveStay.flow(saveMem))"))
        assertEquals(1, count(save, "if (SaveStay.Effect.UPLOAD in fx) { AsIsUpload.enqueue(context, id); webState = AsIsUpload.status(context, id) }"))
        assertEquals(1, count(save, "onSaved(prep.copy(), roomSize.copyOf()) { n, why ->"))
        assertEquals(1, count(c, "onCancel(prep.copy(), roomSize.copyOf())"), "← is the one way out")
        assertEquals(1, count(body(c, "fun back()"), "onCancel(prep.copy(), roomSize.copyOf())"))
        assertEquals(1, count(body(c, "fun back()"), "if (SaveStay.Effect.UPLOAD in l.then) AsIsUpload.enqueue(context, id)"))
        assertEquals(1, count(c, "Text(SaveStay.bar(tx, saveMem, dirty, savedMsg),"), "the bar says it was saved")
        // MainActivity: the kept capture's save keeps survey prep open and serialises the picture rewrite
        val m = code(main)
        assertEquals(2, count(m, "onSaved = { p, size, report ->"), "the kept capture's, and (port 63 P2N) the new capture's")
        val kept = m.substringAfter("onSaved = { p, size, report ->").substringBefore("onCancel = { _, size -> surveyKept = null;")
        assertEquals(0, count(kept, "keepNew("), "the first of the two is the kept capture's own")
        assertEquals(0, count(kept, "surveyKept = null"), "a save closes survey prep")
        assertEquals(1, count(kept, "keepRoomSize(row.deviceId, size)")); assertEquals(1, count(kept, "FaceWriter.rewriteSurvey("))
        assertEquals(1, count(kept, "surveyWrite.withLock {")); assertEquals(1, count(m, "val surveyWrite = remember { Mutex() }"))
        assertEquals(0, count(m, "onSaved = null"), "a new capture's press files it (port 63 P2N, below)")
        assertEquals(0, count(m, "onDone = { p, size ->"))
        // the pure half: each effect once, in order, and leaving is none of them
        assertEquals(listOf(SaveStay.Effect.SAVE, SaveStay.Effect.UPLOAD, SaveStay.Effect.KEEP_SIZE, SaveStay.Effect.PICTURES), SaveStay.effects(6, true))
        assertEquals(listOf(SaveStay.Effect.SAVE, SaveStay.Effect.FILE), SaveStay.effects(6, true, SaveStay.Flow.NEW))
        assertTrue(SaveStay.leave(SaveStay.saved(SaveStay.OPENED, 3, true), 3).repeats.isEmpty())
    }

    @Test fun `P2N a new capture's Save files it on the press and stays - one keep, one at a time, is the only place that files`() {
        // Port 63 P2N (DESIGN-imagemeter section 23.1; the review of I1, finding 2): the rule is SaveStay's and is tested in
        // SaveStayTest; these pins hold that the screen and MainActivity ASK it, each in one place, in the order it needs.
        val c = code(sps)
        // THE SCREEN. It opens knowing whether the capture is filed; the flow is asked at EVERY press (it changes under
        // the open screen); the press goes to the caller's keep; the upload a press held back is queued by the answer
        assertEquals(1, count(c, "mutableStateOf(SaveStay.opened(filed))")); assertEquals(0, count(c, "mutableStateOf(SaveStay.OPENED)"))
        assertEquals(0, count(c, "onSaved == null")); assertEquals(0, count(c, "onSaved?."))
        val save = body(c, "fun saveNow()")
        assertEquals(1, count(save, "saveMem = SaveStay.saved(saveMem, dirty, ok)"))
        assertEquals(1, count(save, "if (SaveStay.toKeep(fx))"))
        assertEquals(1, count(save, "val a = SaveStay.answered(saveMem, seq, n, why)")); assertEquals(1, count(save, "saveMem = a.mem"))
        assertEquals(1, count(save, "if (SaveStay.Effect.UPLOAD in a.then) { AsIsUpload.enqueue(context, id); webState = AsIsUpload.status(context, id) }"))
        assertEquals(2, count(save, "AsIsUpload.enqueue("), "at the press on a filed capture, or at the answer that files -- nowhere else")
        assertEquals(0, count(save, "FaceWriter")); assertEquals(0, count(save, "SaveStay.keep("), "the screen never decides to file")
        // ←: what was held is taken ONCE and forgotten before the keep is asked, so a late answer queues no second upload
        val back = body(c, "fun back()")
        assertEquals(1, count(back, "val l = SaveStay.leave(saveMem, dirty)")); assertEquals(1, count(back, "saveMem = SaveStay.left(saveMem)"))
        assertTrue(back.indexOf("val l = SaveStay.leave(") < back.indexOf("saveMem = SaveStay.left(") && back.indexOf("saveMem = SaveStay.left(") < back.indexOf("onCancel("))
        assertTrue(back.indexOf("onCancel(") < back.indexOf("AsIsUpload.enqueue("))
        // Discard this 360 (and the new-360 note) only while the capture is not filed and nothing is filing it
        assertEquals(2, count(c, "if (onDiscard != null && SaveStay.mayDiscard(saveMem)) {")); assertEquals(0, count(c, "if (onDiscard != null) {"))
        assertEquals(1, count(c, "onDiscard()"))

        // MAINACTIVITY. Both callers say whether the capture is filed; the new capture's press and its ← both come to keepNew
        val m = code(main)
        assertEquals(1, count(m, "filed = true,")); assertEquals(1, count(m, "filed = false,"))
        assertEquals(1, count(m, "onSaved = { p, size, report -> keepNew(p, size, leaving = false, report = report) },"))
        assertEquals(1, count(m, "onKeep = { p, size -> keepNew(p, size, leaving = true, report = null) })"))
        assertEquals(1, count(m, "onCancel = { p, size -> onKeep(p, size) },")); assertEquals(0, count(m, "fun keepWith("))
        val keep = body(m, "fun keepNew(")
        // one at a time, in the order asked: taken on the main thread (a plain scope.launch), the heavy work off it
        assertEquals(1, count(keep, "scope.launch {")); assertEquals(0, count(keep, "scope.launch(Dispatchers"))
        assertEquals(1, count(keep, "newKeep.lock.withLock {")); assertEquals(1, count(m, "val newKeep = remember(ps) { NewKeep() }"))
        assertEquals(2, count(keep, "withContext(Dispatchers.Default) {"))
        // what to do is asked UNDER the lock, of the row as it is THEN
        assertEquals(1, count(keep, "val fx = SaveStay.keep(filed = newKeep.row != null, leaving = leaving)"))
        val lock = body(keep, "newKeep.lock.withLock")
        assertEquals(1, count(lock, "val fx = SaveStay.keep("))
        // THE FILING: the six faces and the row, in the FILE branch and nowhere else in the app; the row remembered only on success
        val file = body(lock, "if (SaveStay.Effect.FILE in fx)")
        assertEquals(1, count(m, "FaceWriter.commit(")); assertEquals(1, count(file, "FaceWriter.commit(context, ps.session)"))
        assertEquals(1, count(file, "store.insert(row)")); assertEquals(1, count(keep, "store.insert("))
        assertEquals(1, count(keep, "newKeep.row = row")); assertEquals(1, count(file, "newKeep.row = row"))
        assertEquals(1, count(m, "newKeep.row = "), "nothing else ever says the capture is filed")
        assertTrue(file.indexOf("ps.session.survey = p; ps.session.surveySize = size; ps.session.heightMm = size[2]") in 0 until file.indexOf("FaceWriter.commit("),
            "the session takes THIS call's prep and size under the lock, before the faces are written")
        assertTrue(file.indexOf("FaceWriter.commit(") < file.indexOf("store.insert(row)") && file.indexOf("store.insert(row)") < file.indexOf("newKeep.row = row"))
        // a filed capture: the size, and for a press the pictures -- a kept capture's rewrite, from its row
        assertEquals(1, count(lock, "if (kept != null && SaveStay.Effect.KEEP_SIZE in fx) keepRoomSize(kept.deviceId, size)"))
        val pics = body(lock, "if (kept != null && SaveStay.Effect.PICTURES in fx)")
        assertEquals(1, count(pics, "FaceWriter.rewriteSurvey(context, File(kept.panoPath), kept.deviceId, kept.room,"))
        assertEquals(2, count(m, "FaceWriter.rewriteSurvey("), "the kept capture's and this one")
        assertTrue(lock.indexOf(file) < lock.indexOf("val kept = newKeep.row") && lock.indexOf("val kept = newKeep.row") < lock.indexOf("if (kept != null && SaveStay.Effect.KEEP_SIZE"))
        // every call is answered inside its turn (so the answers come in the order of the presses): four reports, all under the lock
        assertEquals(4, count(lock, "report?.invoke(")); assertEquals(4, count(keep, "report?.invoke("))
        // A PRESS STAYS: the dialog is closed by ← alone
        assertEquals(1, count(keep, "pending = null")); assertEquals(0, count(lock, "pending = null"))
        assertEquals(1, count(keep, "if (leaving) pending = null")); assertTrue(keep.indexOf("if (leaving) pending = null") in 0 until keep.indexOf("scope.launch {"))
        // the pure half, as the three places ask it
        assertEquals(listOf(SaveStay.Effect.FILE), SaveStay.keep(filed = false, leaving = false)); assertEquals(listOf(SaveStay.Effect.FILE), SaveStay.keep(filed = false, leaving = true))
        assertEquals(listOf(SaveStay.Effect.KEEP_SIZE, SaveStay.Effect.PICTURES), SaveStay.keep(filed = true, leaving = false))
        assertEquals(listOf(SaveStay.Effect.KEEP_SIZE), SaveStay.keep(filed = true, leaving = true))
        assertEquals(SaveStay.Flow.NEW, SaveStay.flow(SaveStay.opened(false))); assertEquals(SaveStay.Flow.KEPT, SaveStay.flow(SaveStay.opened(true)))
    }

    // ---- a reading is written in one place ----------------------------------------------------------------------

    @Test fun `a reading is assigned in one place and removed in one place, the removal where MmBox commit says so`() {
        val assign = Regex("""prep\.actual\[[^\]\n]*\]\s*=(?!=)""")
        val both = code(sps) + "\n" + code(pad)
        assertEquals(1, assign.findAll(both).count(), "prep.actual is assigned in one place on the measuring screen")
        assertEquals(1, count(both, "prep.actual.remove("), "and a reading is removed in one place")
        val c = code(sps)
        assertEquals(1, count(body(c, "fun reading(code: String, v: Double)"), "prep.actual[code] = v"))
        val commit = body(c, "fun commitPad(): Boolean")
        assertEquals(1, count(c, "MeasurePad.commit("), "the keypad's text is committed in one place")
        assertEquals(1, count(commit, "val c = MeasurePad.commit(prep.actual[code], typed) ?: return false"))
        assertTrue(commit.indexOf("padKey = null") in 0 until commit.indexOf("MeasurePad.commit("))
        assertEquals(1, count(code(pano + "MeasurePad.kt"), "fun commit(stored: Double?, state: State): MmBox.Commit? = MmBox.commit(stored, state.text)"))
        // whatever changes the gold commits what was typed for the figure it was typed for
        assertEquals(1, count(c, "LaunchedEffect(pick.gold) { commitPad() }"))
        for (head in listOf("fun showTab(t: String)", "fun back()", "fun saveNow()"))
            assertTrue(count(body(c, head), "commitPad()") + count(body(c, head), "took(o)") >= 1, "`$head` leaves the figure without committing what was typed")
        for (rel in appSources()) if (rel != sps) {
            assertEquals(0, assign.findAll(code(rel)).count(), "$rel assigns prep.actual")
            assertEquals(0, count(code(rel), "prep.actual.remove("), "$rel removes a reading")
        }
    }

    // ---- what the hand feels ------------------------------------------------------------------------------------

    @Test fun `what the hand feels is Landing's pattern, played through Compose's haptics - no Vibrator and no vibrate permission`() {
        val c = code(sps)
        assertEquals(1, count(c, "for (p in Landing.pulses(h)) {"))
        assertEquals(1, count(c, "performHapticFeedback("), "one place plays every pulse")
        for (rel in appSources()) assertEquals(0, count(code(rel), "Vibrator"), "$rel reaches for the Vibrator")
        assertFalse(I18n.android.resolve("app/src/main/AndroidManifest.xml").readText().contains("VIBRATE"))
        assertEquals(1, Landing.pulses(Landing.Haptic.TICK).size); assertEquals(2, Landing.pulses(Landing.Haptic.DOUBLE).size)
        assertTrue(Landing.pulses(Landing.Haptic.LONG).single().strong)
    }

    // ---- Capture 360: always with layers on, by the phase with them off --------------------------------------

    // (the slice that hides the old project stages, 7 Dec 2026, moved this pin: the room screen asked the phase's
    // `capture` row itself, PhaseTools.can for Tool.CAPTURE; it now asks OldStages.capture, which answers yes in every
    // phase while layers are on and asks that very row with them off -- OldStagesTest holds the rule and its entries)
    @Test fun `the room screen draws Capture 360 always with layers on and by the phase with them off, asked in one place`() {
        val m = code(main)
        assertEquals(1, count(m, "OldStages.capture("))
        assertEquals(1, count(m, "val captureShown = OldStages.capture("))
        assertEquals(1, count(m, "ExtendedFloatingActionButton("), "the one opener of the capture sheet")
        assertEquals(1, count(m, "if (captureShown) ExtendedFloatingActionButton("))
        for (rel in appSources()) {
            assertEquals(0, count(code(rel), "PhaseTools.Tool.CAPTURE"), "$rel reads the phase's capture row itself")
            if (rel != main) assertEquals(0, count(code(rel), "OldStages.capture("), "$rel asks the capture rule too")
        }
        assertEquals(1, count(code(pano + "OldStages.kt"), "layers || PhaseTools.can(PhaseTools.Tool.CAPTURE, stage)"), "with layers off the rule asks the phase's row")
        assertEquals("1000011", stages.joinToString("") { if (PhaseTools.can(PhaseTools.Tool.CAPTURE, it)) "1" else "0" })
        assertEquals("1000011", stages.joinToString("") { if (OldStages.capture(it, layers = false)) "1" else "0" })
        assertEquals("1111111", stages.joinToString("") { if (OldStages.capture(it, layers = true)) "1" else "0" })
    }

    // ---- the tour: off, and all of it kept -------------------------------------------------------------------

    @Test fun `the survey tour is off with this screen and nothing of it is deleted`() {
        assertFalse(Features.HELP_TOURS)
        val c = code(sps)
        assertEquals(4, count(c, "tourAnchor("), "the four tour anchors in survey prep")
        assertEquals(1, count(c, "TourBindSurvey(tab, mode,"))
        assertEquals(1, count(code(app + "TourOverlay.kt"), "object TourSeed"), "the Demo Client's seeding is kept")
        assertTrue(I18n.android.resolve(pano + "Tour.kt").isFile)
        assertTrue(TourFlows.shipped(Tx.EN).isEmpty())
        assertTrue(TourFlows.shipped(Tx.EN, tours = true).any { it.id == "survey" })
    }
}

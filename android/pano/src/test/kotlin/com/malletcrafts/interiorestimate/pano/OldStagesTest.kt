package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.LiteralScan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * THE OLD PROJECT STAGES ARE HIDDEN WHILE LAYERS ARE ON, AND NOTHING IS DELETED (port 63, 7 Dec 2026). Amit, 7 Dec 2026,
 * on 0.3.374, the first build with the layers: "the earlier project stages like survey, whish list till revisions  etc
 * should be discontinued as its of no use and it will confuse users. but layers is what the new thing should be
 * available to end user" -- and of how: "Hide, code kept"; the project's 12-service Wish list: "Hide it too"; Approve
 * the estimate and its scope: "Hide with site progress".
 *
 * Three things are held here. (1) What [OldStages]' three rules answer -- every call states the switch, so these pass
 * whichever way [Features.LAYERS] stands; one test alone reads the constant as shipped. (2) :app read as source, since
 * only CI compiles it: every entry asks the rule and hands it no answer of its own, the entries are these and no others,
 * and what they hide has no other way in -- each flag that opens a hidden screen is set only inside a block that is not
 * built, and is plain remembered state, so no rotation and no restart brings one back. (3) Nothing is deleted and
 * nothing the phone sends by itself changes: every screen of the stages is still declared, their own tests still run,
 * and S5's list GET and the Wish list's sync are still called.
 *
 * TO TURN LAYERS OFF: `LAYERS = false` in Features.kt; the as-shipped test here and FeaturesTest's pin of the
 * declaration follow it. Nothing else moves.
 *
 * Test names are plain ASCII: this container's Kotlin daemon cannot write a class file for a local function or a
 * lambda of a method whose name carries a middle dot or a long dash.
 */
class OldStagesTest {

    // ---- (1) what the three rules answer ---------------------------------------------------------------------

    /** The six quote stages, Survey to Client approved, then a project whose stage has not been read. */
    private val stages: List<Int?> = listOf(0, 1, 2, 3, 4, 5, null)

    /** Numbers S5 names no stage by: the rules are asked of whatever the phone's store holds. */
    private val strays: List<Int?> = listOf(-1, 6, 99)

    private fun bits(answers: List<Boolean>): String = answers.joinToString("") { if (it) "1" else "0" }

    @Test fun `the old stages are drawn only with layers off`() {
        assertFalse(OldStages.shown(layers = true))
        assertTrue(OldStages.shown(layers = false))
    }

    @Test fun `the wish chip is never drawn with layers on, and with them off wherever the stage shows it`() {
        assertEquals("0000000", bits(stages.map { OldStages.wishChip(it, layers = true) }))
        assertEquals("0111111", bits(stages.map { OldStages.wishChip(it, layers = false) }), "everywhere but Survey")
        for (s in stages) assertEquals(WishList.chipShown(s), OldStages.wishChip(s, layers = false), "stage $s: the stage's own rule, untouched")
    }

    @Test fun `Capture 360 is always drawn with layers on, and with them off in a phase that captures`() {
        assertEquals("1111111", bits(stages.map { OldStages.capture(it, layers = true) }))
        assertEquals("1000011", bits(stages.map { OldStages.capture(it, layers = false) }), "Survey, Client approved and unread")
        for (s in stages) assertEquals(PhaseTools.can(PhaseTools.Tool.CAPTURE, s), OldStages.capture(s, layers = false), "stage $s: the phase's own row, untouched")
    }

    @Test fun `a number that is no stage is answered as the old rules answer it, and hides and shows the same`() {
        assertEquals("000", bits(strays.map { OldStages.wishChip(it, layers = true) }), "no chip with layers on, whatever the store holds")
        assertEquals("111", bits(strays.map { OldStages.capture(it, layers = true) }), "and Capture 360 all the same")
        assertEquals("111", bits(strays.map { OldStages.wishChip(it, layers = false) }), "not Survey, so the chip (WishList.chipShown)")
        assertEquals("111", bits(strays.map { OldStages.capture(it, layers = false) }), "no phase, so no tool is hidden (PhaseTools.can)")
        for (s in strays) {
            assertEquals(WishList.chipShown(s), OldStages.wishChip(s, layers = false), "stage $s")
            assertEquals(PhaseTools.can(PhaseTools.Tool.CAPTURE, s), OldStages.capture(s, layers = false), "stage $s")
        }
    }

    @Test fun `each rule takes the Layers switch as the default of its last parameter`() {
        assertEquals(OldStages.shown(Features.LAYERS), OldStages.shown())
        for (s in stages + strays) {
            assertEquals(OldStages.wishChip(s, Features.LAYERS), OldStages.wishChip(s), "stage $s")
            assertEquals(OldStages.capture(s, Features.LAYERS), OldStages.capture(s), "stage $s")
        }
    }

    /** THE ONE TEST THAT READS THE SWITCH AS SHIPPED: it follows `LAYERS` in Features.kt, and nothing else here does. */
    @Test fun `as shipped, with layers on, no stage is drawn, no wish chip, and Capture 360 always`() {
        assertTrue(Features.LAYERS, "the build that ships has the layers on")
        assertFalse(OldStages.shown())
        for (s in stages + strays) {
            assertFalse(OldStages.wishChip(s), "stage $s")
            assertTrue(OldStages.capture(s), "stage $s")
        }
    }

    /** A project S5 lists, at each of its six stages; and one S5 does not list. */
    private val listed = QuoteStage.STAGES.map { QuoteStage.Cache(listed = true, stage = it) }
    private val notListed = QuoteStage.Cache(listed = false)

    @Test fun `the wish chip, asked as the app asks it, is gone for every project with layers on`() {
        // MainActivity: WishList.stageIndex(wishCache) -- a listed project's stage; no cache while its stage is unread and
        // for a project only on this phone (it has no key to read one by); and no stage for one S5 does not list
        val asked = listed.map { WishList.stageIndex(it) } + listOf(WishList.stageIndex(null), WishList.stageIndex(notListed))
        assertEquals(listOf(0, 1, 2, 3, 4, 5, null, null), asked)
        assertEquals("00000000", bits(asked.map { OldStages.wishChip(it, layers = true) }), "no project has the chip")
        assertEquals("01111111", bits(asked.map { OldStages.wishChip(it, layers = false) }), "as before: every project but a listed one at Survey")
        assertEquals(null, WishList.stageIndex(QuoteStage.Cache(listed = true, stage = "")), "a listed project with no stage word reads as unread")
    }

    @Test fun `Capture 360, asked as the app asks it, is there for every project with layers on`() {
        // MainActivity: QuoteStageSync.prepStage -> PhaseTools.stageOf -- a listed project's stage; unread while there is no
        // cache; Survey for a project only on this phone, and for one S5 does not list
        val asked = listed.map { PhaseTools.stageOf(it, phoneOnly = false) } + listOf(
            PhaseTools.stageOf(null, phoneOnly = false), PhaseTools.stageOf(null, phoneOnly = true), PhaseTools.stageOf(notListed, phoneOnly = false))
        assertEquals(listOf(0, 1, 2, 3, 4, 5, null, 0, 0), asked)
        assertEquals("111111111", bits(asked.map { OldStages.capture(it, layers = true) }), "every project can be shot")
        assertEquals("100001111", bits(asked.map { OldStages.capture(it, layers = false) }), "as before: not from Client wish list to Revisions")
        assertEquals(null, PhaseTools.stageOf(QuoteStage.Cache(listed = true, stage = ""), phoneOnly = false), "a listed project with no stage word reads as unread")
    }

    // ---- (2) :app, read as source (only CI compiles it) ------------------------------------------------------

    private val app = "app/src/main/kotlin/com/malletcrafts/interiorestimate/"
    private val pano = "pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/"
    private val tests = "pano/src/test/kotlin/com/malletcrafts/interiorestimate/pano/"
    private val main = app + "MainActivity.kt"
    private val browse = app + "BrowseScreens.kt"
    private val rules = pano + "OldStages.kt"

    private companion object {
        /** Lexed once for the class: several tests here walk every source of the app. */
        val lexed = HashMap<String, String>()
    }

    /** One source under android/ with its comments and the bodies of its string literals blanked (the scanner's own lexer): CODE alone. */
    private fun code(rel: String): String = lexed.getOrPut(rel) {
        val f = I18n.android.resolve(rel)
        assertTrue(f.isFile, "$rel is there (${f.absolutePath})")
        LiteralScan.scan(I18n.android, rel).masked
    }

    private fun count(hay: String, needle: String): Int = Regex.fromLiteral(needle).findAll(hay).count()

    private fun count(hay: String, pattern: Regex): Int = pattern.findAll(hay).count()

    /** Every Kotlin source under [root], as its path under android/. */
    private fun sources(root: String): List<String> = I18n.android.resolve(root).walkTopDown()
        .filter { it.isFile && it.name.endsWith(".kt") }.map { it.relativeTo(I18n.android).invariantSeparatorsPath }.sorted().toList()

    /** Every Kotlin source of the app and the camera module: all that only CI compiles. */
    private fun appSources(): List<String> = (sources("app/src/main/kotlin") + sources("camera/src/main/kotlin"))
        .also { assertTrue(it.size > 40 && main in it && browse in it, "the app's tree was walked (${it.size} sources)") }

    /**
     * From the bracket that ends the ONE [head] in [src] to the bracket that closes it: the arguments of a call ([head]
     * ends with its `(`) or a block ([head] ends with its `{`). [src] is masked code ([code]): comments and the bodies
     * of strings are blank, so only a character literal can still hold a bracket that is not code, and it is stepped
     * over as the lexer steps over it.
     */
    private fun span(src: String, head: String): String {
        assertEquals(1, count(src, head), "one `$head`")
        val open = src.indexOf(head) + head.length - 1
        val opens = src[open]
        val closes = when (opens) { '(' -> ')'; '{' -> '}'; else -> throw AssertionError("`$head` ends with no bracket") }
        var depth = 0
        var i = open
        while (i < src.length) {
            val c = src[i]
            when {
                c == '\'' -> { i++; while (i < src.length && src[i] != '\'' && src[i] != '\n') { if (src[i] == '\\') i++; i++ } }
                c == opens -> depth++
                c == closes -> { depth--; if (depth == 0) return src.substring(open, i + 1) }
            }
            i++
        }
        throw AssertionError("`$head`: its bracket never closes")
    }

    @Test fun `the span of a call and of a block is read bracket to bracket`() {
        val src = "a = f(1, g(2), '(', { x -> h(x) }) ; b = k(3) ; if (p) { q('}'); { r() } } else { s() }"
        assertEquals("(1, g(2), '(', { x -> h(x) })", span(src, "f("))
        assertEquals("(2)", span(src, "g("))
        assertEquals("{ q('}'); { r() } }", span(src, "if (p) {"))
    }

    @Test fun `MainActivity asks the rules at six entries and hands them no answer of its own`() {
        val m = code(main)
        // (a) no project row leads with its stage: the map the rows read is empty
        assertEquals(1, count(m, Regex("""val projectLines = remember\(client, site, cs, dataTick, quoteTick, wishTick, istDay, tx\) \{\s*if \(client == null \|\| site == null \|\| !OldStages\.shown\(\)\) emptyMap<String, String>\(\)""")),
            "the rows' lines are not derived while the stages are hidden")
        // (b) no stage line on the Rooms screen
        assertEquals(1, count(m, "line = if (OldStages.shown()) projectLine else null,"), "the Rooms screen is handed the line, or none")
        // (c) no quote view, with its APPROVED SCOPE row and its two ways into the scope sheet
        assertEquals(1, count(m, Regex("""val quoteArgs = if \(!OldStages\.shown\(\) \|\| proj == null \|\| stageKey == null \|\| projectLine\.kind != QuoteStage\.LineKind\.EXEC\) null\s+else QuoteViewArgs\(""")),
            "the quote view's arguments are built behind the rule, or not at all")
        // (d) no phase strip, with its moves and its Approve the estimate
        assertEquals(1, count(m, "val stripArgs = if (!OldStages.shown() || proj == null || projectLine.kind == QuoteStage.LineKind.EXEC) null else PhaseStripArgs("),
            "the strip's arguments are built behind the rule, or not at all")
        // (e) no Wish list chip
        assertEquals(1, count(m, "onWish = if (!OldStages.wishChip(WishList.stageIndex(wishCache))) null else ({"), "the chip's tap is handed over behind the rule, or none")
        // (f) Capture 360, asked of the stage a new capture's survey prep is handed
        assertEquals(1, count(m, Regex("""val captureShown = OldStages\.capture\(\s*remember\(fileKey, dataTick, quoteTick\) \{ QuoteStageSync\.prepStage\(context, fileKey\) \}\)""")),
            "Capture 360 is the rule's answer for this project's stage")
        // these and no others, and every one with the rule's own default: the needles above close each argument list
        assertEquals(4, count(m, "OldStages.shown()"))
        assertEquals(4, count(m, "OldStages.shown("), "never with an answer of the app's")
        assertEquals(1, count(m, "OldStages.wishChip("))
        assertEquals(1, count(m, "OldStages.capture("))
        assertEquals(6, count(m, "OldStages."), "six entries")
        assertEquals(1, count(m, "import com.malletcrafts.interiorestimate.pano.OldStages\n"), "and the object is imported (no test stands in for the compiler's import check)")
        for (rel in appSources()) if (rel != main) assertEquals(0, count(code(rel), "OldStages"), "$rel asks the rules too")
    }

    @Test fun `what MainActivity builds behind the rules is all the two screens are handed`() {
        val m = code(main)
        val rooms = span(m, "proj != null -> RoomsScreen(")
        assertEquals(1, count(rooms, "line = if (OldStages.shown()) projectLine else null,"))
        assertEquals(1, count(rooms, "quote = quoteArgs,"))
        assertEquals(1, count(rooms, "strip = stripArgs,"))
        assertEquals(1, count(rooms, "onWish = if (!OldStages.wishChip(WishList.stageIndex(wishCache))) null else ({"))
        assertEquals(2, count(m, "quoteArgs"), "the quote view's arguments are built once and handed over once")
        assertEquals(2, count(m, "stripArgs"), "and so are the strip's")
        assertEquals(1, count(m, "QuoteViewArgs("), "built in one place")
        assertEquals(1, count(m, "PhaseStripArgs("))
        val projects = span(m, "site != null && client != null -> ProjectsScreen(")
        assertEquals(1, count(projects, "lineOf = { p -> projectLines[p.key].orEmpty() },"), "a row's line is read from the map, blank when it is empty")
        assertEquals(2, count(m, "projectLines"), "the map is built once and read once")
        for (rel in appSources()) if (rel != main) {
            assertEquals(0, count(code(rel), "-> RoomsScreen("), "$rel opens the Rooms screen too")
            assertEquals(0, count(code(rel), "-> ProjectsScreen("), "$rel opens the project list too")
            assertEquals(if (rel == browse) 1 else 0, count(code(rel), "QuoteViewArgs("), "$rel builds a quote view")
            assertEquals(if (rel == app + "PhaseStrip.kt") 1 else 0, count(code(rel), "PhaseStripArgs("), "$rel builds a phase strip")
        }
    }

    @Test fun `the Rooms screen draws no line, no strip and no chip when it is handed none, and a row no stage`() {
        val b = code(browse)
        assertEquals(1, count(b, "line: QuoteStage.ProjectLine?,"), "the line may be none")
        assertEquals(1, count(b, "line?.let { ProjectLineBox(it, quote) }"), "and then its box is not drawn")
        assertEquals(2, count(b, "ProjectLineBox("), "the box is drawn there alone (the other is its declaration)")
        assertEquals(1, count(b, "if (quote != null) QuoteStrip(quote) else if (strip != null) PhaseStrip(strip)"), "a strip is drawn only from arguments")
        assertEquals(2, count(b, "QuoteStrip("), "the quote view is drawn there alone (the other is its declaration)")
        assertEquals(1, count(b, "PhaseStrip("), "and the phase strip there alone")
        val box = b.indexOf("line?.let { ProjectLineBox(it, quote) }")
        val chips = b.indexOf("onSite?.let {", box)
        assertTrue(box > 0 && chips > box, "the chips follow")
        assertEquals(1, count(b, "onWish?.let {"), "no tap, no chip")
        assertEquals(2, count(b, "onWish"), "the tap is declared and read there alone")
        assertEquals(2, count(b, "wishLabel"), "and the chip's words are declared and read once")
        val chip = b.indexOf("onWish?.let {")
        assertTrue(b.indexOf("Text(wishLabel") in chip until b.indexOf("onChooseRooms?.let {", chip), "inside the chip")
        assertEquals(1, count(b, "lineOf(p).ifBlank { null },"), "a blank line leaves a project's row its job type and its dates")
        assertEquals(2, count(b, "lineOf"), "the row's line is declared and read there alone")
        for (rel in appSources()) if (rel != browse) {
            val c = code(rel)
            assertEquals(0, count(c, "ProjectLineBox("), "$rel draws the stage line too")
            assertEquals(0, count(c, "QuoteStrip("), "$rel draws the quote view too")
            assertEquals(if (rel == app + "PhaseStrip.kt") 1 else 0, count(c, "PhaseStrip("), "$rel draws the phase strip too")
        }
    }

    @Test fun `the project wish list is opened by the tap on its chip alone`() {
        val m = code(main)
        val tap = span(m, "onWish = if (!OldStages.wishChip(WishList.stageIndex(wishCache))) null else (")
        assertEquals(3, count(m, "wishFor = "), "the open list is named in three places")
        assertEquals(1, count(m, "wishFor = null"), "left in one")
        assertEquals(1, count(m, "if (now != null && oldKey != null && oldKey != now.key && wishFor == oldKey) wishFor = now.key"),
            "re-keyed in one, and only a list that is already open")
        assertEquals(1, count(m, "wishFor = proj.key"), "and opened in one")
        assertEquals(1, count(tap, "wishFor = proj.key"), "the chip's tap, which is not handed over")
        assertEquals(1, count(m, "WishSync.enter("))
        assertEquals(1, count(tap, "WishSync.enter(context, k)"), "and a visit begins there alone")
        assertEquals(1, count(m, "var wishFor by remember { mutableStateOf<String?>(null) }"), "plain remembered state: closed after a rotation and after a restart")
        assertEquals(1, count(m, Regex("""if \(proj != null && wishFor != null && proj\.key == wishFor\) \{\s*BackHandler \{ leaveWish\(\) \}\s*WishListScreen\(""")),
            "the screen is composed for the project whose list is open, and for no other reason")
        assertEquals(1, count(m, "WishListScreen("))
        for (rel in appSources()) if (rel != main)
            assertEquals(if (rel == app + "WishListScreen.kt") 1 else 0, count(code(rel), "WishListScreen("), "$rel composes the project wish list too")
    }

    @Test fun `the quote view and the scope sheet are opened only from what is not built`() {
        val m = code(main)
        val quote = span(m, "QuoteViewArgs(")
        val strip = span(m, "PhaseStripArgs(")
        // the quote view opens by its line's tap
        assertEquals(2, count(m, "quoteOpen = "), "the open quote view is named in two places")
        assertEquals(1, count(m, "quoteOpen = null"), "closed in one")
        assertEquals(1, count(quote, "onToggle = { quoteOpen = if (quoteOpen == proj.key) null else proj.key },"), "and opened by the line's tap, which is not built")
        assertEquals(1, count(m, "var quoteOpen by remember { mutableStateOf<String?>(null) }"), "plain remembered state")
        // the scope sheet opens by three taps
        assertEquals(7, count(m, "scopeSheet = "), "the sheet's mode is set in seven places")
        assertEquals(4, count(m, "scopeSheet = null"), "four close it")
        assertEquals(3, count(m, "scopeSheet = QuoteView.Mode."), "three open it")
        assertEquals(1, count(quote, "scopeSheet = QuoteView.Mode.VIEW"), "the quote view's View")
        assertEquals(1, count(quote, "scopeSheet = QuoteView.Mode.RECORD"), "the quote view's Record")
        assertEquals(1, count(strip, "scopeSheet = QuoteView.Mode.APPROVE"), "the strip's Approve the estimate")
        assertEquals(1, count(m, "var scopeSheet by remember { mutableStateOf<QuoteView.Mode?>(null) }"), "plain remembered state")
        // and the sheet is composed only while a mode is set
        assertEquals(1, count(m, Regex("""val sheetMode = scopeSheet\s+if \(sheetMode != null && proj != null && stageKey != null\) \{""")))
        assertEquals(1, count(m, "ScopeSheet("))
        assertEquals(1, count(span(m, "if (sheetMode != null && proj != null && stageKey != null) {"), "ScopeSheet("), "the one sheet, inside that test")
        for (rel in appSources()) if (rel != main)
            assertEquals(if (rel == app + "ScopeSheet.kt") 1 else 0, count(code(rel), "ScopeSheet("), "$rel composes the scope sheet too")
    }

    @Test fun `a stage move, an approve and a scope record are sent only from what is not built`() {
        val m = code(main)
        assertEquals(1, count(m, "QuoteStageSync.move("))
        assertEquals(1, count(span(m, "PhaseStripArgs("), "QuoteStageSync.move(context, key, to)"), "a move is the strip's")
        val sheet = span(m, "ScopeSheet(")
        assertEquals(1, count(m, "QuoteStageSync.approve("))
        assertEquals(1, count(sheet, "QuoteStageSync.approve(context, key, works, scopeBase)"), "an approve is the sheet's")
        assertEquals(1, count(m, "QuoteStageSync.recordScope("))
        assertEquals(1, count(sheet, "QuoteStageSync.recordScope(context, key, works, scopeBase)"), "and so is a scope record")
        for (rel in appSources()) if (rel != main) for (write in listOf("QuoteStageSync.move(", "QuoteStageSync.approve(", "QuoteStageSync.recordScope("))
            assertEquals(0, count(code(rel), write), "$rel calls $write too")
    }

    // ---- (3) nothing is deleted, and nothing the phone sends by itself changes -------------------------------

    @Test fun `nothing is deleted - every screen of the stages is still declared and its rules are still tested`() {
        val b = code(browse)
        assertEquals(1, count(b, "private fun ProjectLineBox(line: QuoteStage.ProjectLine, quote: QuoteViewArgs?) {"), "the stage line")
        assertEquals(1, count(b, "private fun QuoteStrip(q: QuoteViewArgs) {"), "the quote view")
        assertEquals(1, count(b, "class QuoteViewArgs("))
        assertEquals(1, count(code(app + "PhaseStrip.kt"), "fun PhaseStrip(s: PhaseStripArgs) {"), "the phase strip")
        assertEquals(1, count(code(app + "PhaseStrip.kt"), "class PhaseStripArgs("))
        assertEquals(1, count(code(app + "ScopeSheet.kt"), "fun ScopeSheet("), "the scope sheet")
        assertEquals(1, count(code(app + "WishListScreen.kt"), "fun WishListScreen("), "the project wish list")
        val sync = code(app + "QuoteStageSync.kt")
        assertEquals(1, count(sync, "fun move(context: Context, project: String, to: String,"), "the stage move")
        assertEquals(1, count(sync, "fun approve(context: Context, project: String, works: Collection<Int>, scopeBase: String): MoveOutcome"), "the approve")
        assertEquals(1, count(sync, "fun recordScope(context: Context, project: String, works: Collection<Int>, scopeBase: String): ScopeOutcome"), "the scope record")
        for (t in listOf("PhasesTest.kt", "PhaseToolsTest.kt", "QuoteStageTest.kt", "QuoteMoveTest.kt", "QuoteViewTest.kt", "WishListTest.kt"))
            assertTrue(I18n.android.resolve(tests + t).isFile, "$t still runs")
    }

    @Test fun `the stage is still read from S5 and the wish list still synced, unseen`() {
        val m = code(main)
        assertEquals(1, count(m, "QuoteStageSync.refresh(context, known)"), "S5's list GET, which carries the site and client names as well as the stage")
        assertEquals(1, count(m, "WishSync.pull(context, p)"), "the project's wish list is still fetched")
        assertEquals(1, count(m, Regex("""val projectLine = remember\(stageKey, dataTick, quoteTick, istDay, tx\) \{\s*QuoteStageSync\.lineFor\(context, stageKey, tx\)\s*\}""")),
            "and the line is still derived: what else reads it is not this slice's")
        val worker = code(app + "SyncWorker.kt")
        assertEquals(1, count(worker, "QuoteStageSync.refresh(applicationContext, projects.map { it.serverId })"), "the same GET on every sync")
        assertEquals(1, count(worker, "WishSync.rekey(applicationContext, projects)"))
        assertEquals(1, count(worker, "WishSync.push(applicationContext)"), "what was typed in the wish list is still sent")
    }

    @Test fun `the Layers switch is read by the three rules, and in the app by survey prep alone`() {
        val r = code(rules)
        assertEquals(3, count(r, "layers: Boolean = Features.LAYERS"), "the default of each rule's last parameter")
        assertEquals(3, count(r, "Features."), "and the rules read no other switch")
        assertEquals(1, count(r, "fun shown(layers: Boolean = Features.LAYERS): Boolean = !layers"))
        assertEquals(1, count(r, "fun wishChip(stageIdx: Int?, layers: Boolean = Features.LAYERS): Boolean = shown(layers) && WishList.chipShown(stageIdx)"))
        assertEquals(1, count(r, "fun capture(stage: Int?, layers: Boolean = Features.LAYERS): Boolean = layers || PhaseTools.can(PhaseTools.Tool.CAPTURE, stage)"))
        val panoMain = sources("pano/src/main/kotlin")
        assertTrue(rules in panoMain && panoMain.size > 40, "the rules' tree was walked (${panoMain.size} sources)")
        for (rel in panoMain) if (rel != rules) assertEquals(0, count(code(rel), "Features.LAYERS"), "$rel reads the Layers switch itself")
        // the app's entries ask the rules; the one screen that reads the switch itself is survey prep, whose layer gate
        // is the layers slice's own (DESIGN-layers) and is not this test's to count
        val prep = app + "SurveyPrepScreen.kt"
        assertTrue(count(code(prep), "Features.LAYERS") > 0, "survey prep runs on the layer gate")
        for (rel in appSources()) if (rel != prep) assertEquals(0, count(code(rel), "Features.LAYERS"), "$rel reads the Layers switch itself")
    }
}

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.LiteralScan
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * NOTHING OF THE CAMERA SDK RUNS IN A PUBLIC COPY BEFORE THE PERSON'S YES (28 Dec 2026; DESIGN-public-signin.md section
 * 28). The rule itself; and, read as source because only CI compiles :app and :camera, that there is ONE way to the SDK,
 * that the rule stands on it, that a yes is said by one button alone, and that a no takes nothing else away. What a
 * library could start by itself is not in the sources: the workflow asks the manifest that is shipped (the last test).
 */
class CameraConsentTest {

    private fun file(path: String): String {
        val f = File("../$path")
        assertTrue(f.isFile, "$path is there (${f.absolutePath})")
        return f.readText()
    }

    private fun app(name: String): String = file("app/src/main/kotlin/com/malletcrafts/interiorestimate/$name")
    private fun count(s: String, needle: String): Int = s.split(needle).size - 1

    /** [name]'s code with its comments and its strings blanked. */
    private fun code(name: String): String =
        LiteralScan.scan(I18n.android, "app/src/main/kotlin/com/malletcrafts/interiorestimate/$name").masked

    /** Every Kotlin source that goes into an app, whichever copy it is. */
    private val sources by lazy {
        listOf("app/src", "camera/src", "selfupdate/src", "pano/src/main").flatMap { File("../$it").walkTopDown().filter { f -> f.isFile && f.extension == "kt" } }
    }

    private fun files(needle: String): List<String> = sources.filter { needle in it.readText() }.map { it.name }

    @Test fun `in a public copy only a yes lets the SDK run, and the staff build is asked nothing`() {
        for (answer in listOf(null, false, true)) {
            assertEquals(answer == true, CameraConsent.mayRun(publicCopy = true, answered = answer), "public copy, answered $answer")
            assertTrue(CameraConsent.mayRun(publicCopy = false, answered = answer), "staff build, whatever is stored: as before")
            assertFalse(CameraConsent.asks(publicCopy = false, answered = answer), "staff build: no question")
        }
        assertTrue(CameraConsent.asks(publicCopy = true, answered = null), "no answer yet: asked as the app starts, on an update as on a new phone")
        assertFalse(CameraConsent.asks(publicCopy = true, answered = false), "a no is an answer: not asked at every start")
        assertFalse(CameraConsent.asks(publicCopy = true, answered = true))
    }

    @Test fun `there is one way to the SDK, and the rule stands on it`() {
        assertTrue(sources.size > 60, "the walk found the sources (${sources.size})")
        assertEquals(listOf("X3Bridge.kt"), files("com.arashivision"), "one file names the SDK")
        assertEquals(listOf("CameraCapability.kt"), files("camera.X3Bridge"), "and one file, by its name, reaches that one")
        val seam = app("CameraCapability.kt"); val lines = code("CameraCapability.kt")
        assertEquals(1, count(seam, "val port: CameraPort? get() = if (CameraConsent.mayRun(BuildConfig.PUBLIC_SIGNIN, answered)) bridge else null"))
        assertEquals(2, Regex("""\bbridge\b""").findAll(lines).count(), "the bridge is made in one place and handed out in one: behind the rule")
        assertEquals(1, count(seam, "private val bridge: CameraPort? by lazy {"), "made when it is first handed out, not before")
        // whether the build has the bridge at all is asked without initialising it
        assertEquals(1, count(seam, "Class.forName(BRIDGE).")); assertEquals(1, count(seam, "Class.forName(BRIDGE, false, javaClass.classLoader)"))
        assertEquals(2, count(lines, "Class.forName("))
    }

    @Test fun `the SDK is started as the app starts, after the answer was read, or by the yes - and nowhere else`() {
        val seam = app("CameraCapability.kt")
        assertEquals(2, count(seam, "port?.init(")); assertEquals(listOf("CameraCapability.kt"), files("port?.init("))
        val start = seam.substringAfter("fun start(app: Application) {").substringBefore("\n    }\n")
        assertTrue(start.indexOf("answered = if (kept.contains(KEY)) kept.getBoolean(KEY, false) else null") in 0 until start.indexOf("port?.init(app)"), start)
        assertTrue("asking = CameraConsent.asks(BuildConfig.PUBLIC_SIGNIN, answered)" in start)
        val answer = seam.substringAfter("fun answer(context: Context, yes: Boolean) {").substringBefore("\n    }\n")
        val steps = listOf("if (!asking) return", ".putBoolean(KEY, yes)", "answered = yes", "asking = false", "port?.init(context.applicationContext)").map { answer.indexOf(it) }
        assertTrue(steps.first() >= 0 && steps == steps.sorted(), "a second tap starts nothing twice, and the answer stands before the rule is asked: $steps")
        assertEquals(2, Regex("""\banswered = """).findAll(code("CameraCapability.kt")).count(), "nothing else writes an answer")
        assertEquals(1, count(app("SitePhotosApp.kt"), "CameraCapability.start(this)")); assertFalse("CameraCapability.port" in app("SitePhotosApp.kt"))
        // in the file every backup and device transfer leaves out (PublicSigninTest holds them to it), so a new phone asks;
        // and beside the sign-in and the notes on rooms, none of which it touches
        assertTrue("private const val PREFS = \"public_signin\"" in seam); assertFalse("clear()" in seam || ".remove(" in seam)
    }

    @Test fun `the question stands before every screen, one button says yes, and Back is a no`() {
        val m = app("MainActivity.kt")
        val gate = m.indexOf("if (CameraCapability.asking) {\n        CameraConsentPage()\n        return\n    }\n")
        assertTrue(gate in m.indexOf("PublicSigninGate(pub, signinPage)") until m.indexOf("if (laserTest) {"), "after the welcome page, before the app")
        val ui = app("PublicSigninUi.kt")
        val page = ui.substringAfter("fun CameraConsentPage() {").substringBefore("\n}\n")
        assertEquals(1, sources.sumOf { count(it.readText(), "CameraCapability.answer(context, true)") })
        assertTrue("PsButton(tx.ask_camera_allow, fill = PS_TEXT, ink = PS_BG) { CameraCapability.answer(context, true) }" in page)
        assertTrue("BackHandler { CameraCapability.answer(context, false) }" in page && "PsButton(tx.export_not_now, fill = null, ink = PS_TEXT) { CameraCapability.answer(context, false) }" in page)
        // the policies are pointed to before the buttons, as the licence asks
        assertTrue(page.indexOf("CameraConsent.POLICY") in 0 until page.indexOf("CameraConsent.MAKER_POLICY") && page.indexOf("CameraConsent.MAKER_POLICY") < page.indexOf("tx.ask_camera_allow"))
        assertTrue(listOf(CameraConsent.POLICY, CameraConsent.MAKER_POLICY).all { it.startsWith("https://") })
        assertTrue(File("../../docs/" + CameraConsent.POLICY.substringAfterLast('/')).isFile, "Mallet Crafts' policy is the page this repository publishes")
        assertTrue("if (!CameraCapability.carried) PsNote(tx.ask_camera_not_in_copy, PS_AMBER)" in page, "a copy without the SDK does not say that it starts one")
    }

    @Test fun `after a no the Capture 360 sheet asks again, and nothing else in it waits`() {
        val m = app("MainActivity.kt")
        assertEquals(1, count(m, "onAllowCamera = if (CameraCapability.waits) ({ CameraCapability.ask() }) else null,")); assertEquals(listOf("MainActivity.kt"), files("CameraCapability.ask()"))
        assertTrue("val waits: Boolean get() = !CameraConsent.mayRun(BuildConfig.PUBLIC_SIGNIN, answered)" in app("CameraCapability.kt"))
        val tree = app("TreeShell.kt")
        val sheet = tree.substring(tree.indexOf("fun CaptureSheet("), tree.indexOf("fun WorkSheet("))
        val line = sheet.indexOf("if (onAllowCamera != null) ListItem(")
        assertTrue(line in sheet.indexOf("if (hasCamera) {") until sheet.indexOf("onClick = onPick,"), "in the camera's own place")
        assertEquals(2, count(sheet.substringAfter("\n) {\n"), "onAllowCamera"), "its line and its tap: no button of the sheet looks at it")
    }

    @Test fun `the question asked from the sheet gives the app back without asking for the gallery a second time`() {
        // the page stands in place of the app, so whatever the app asks for on its way in is started anew behind it
        val m = app("MainActivity.kt")
        assertEquals(1, count(m, "if (!(BuildConfig.PUBLIC_SIGNIN && showCaptureSheet) && !StampScan.canRead(context)) askMedia.launch(StampScan.MEDIA_PERMISSION)"),
            "not with the sheet open; and a staff build asks as it did")
        assertEquals(2, count(m, "askMedia.launch("), "on the way in, and by the import that the person taps")
        // the sheet is held above the page, and its line leaves it asked for (the test above), so it says where the app came back from
        assertTrue(m.indexOf("var showCaptureSheet by remember { mutableStateOf(false) }") in 0 until m.indexOf("if (CameraCapability.asking) {"))
    }

    @Test fun `the words promise nothing that nobody has established`() {
        val tx = Tx.EN
        val page = listOf(tx.ask_camera_title, tx.ask_camera_body, tx.ask_camera_stats, tx.ask_camera_policy, tx.ask_camera_policy_maker,
            tx.ask_camera_not_in_copy, tx.ask_camera_allow, tx.ask_camera_without, tx.ask_camera_off, tx.ask_camera_off_sub)
        for (t in page) assertFalse(Regex("(?i)\\bnever\\b|nothing leaves|stays on this phone|not sent|anonym|\\bsafe\\b").containsMatchIn(t), t)
        assertTrue(tx.ask_camera_stats.startsWith("Insta360 says "), "what the SDK collects is said as its maker's own word, and no claim of ours")
        // the welcome page stands just before this one: it speaks of the rooms alone, which this app sends or does not
        assertFalse(Regex("(?i)nothing leaves|\\bnever\\b").containsMatchIn(tx.signin_welcome_note), tx.signin_welcome_note)
        assertTrue(tx.signin_welcome_note.endsWith("none of your rooms is sent to Mallet Crafts."), tx.signin_welcome_note)
        assertTrue("Capture 360" in tx.ask_camera_without && tx.common_capture_360 in tx.ask_camera_without, "it names the button by its own words")
    }

    @Test fun `CI asks the shipped manifest what starts by itself, after the public bundle is built and before anything keeps or sends it`() {
        val y = File("../../.github/workflows/android-app.yml").readLines().filterNot { it.trimStart().startsWith("#") }.joinToString("\n")
        val apk = y.substring(0, y.indexOf("\n  stage:"))
        val steps = apk.split("\n      - ")
        val guard = steps.single { it.startsWith("name: Nothing of the camera SDK starts by itself in the Play bundle") }
        val at = steps.indexOf(guard)
        assertTrue(steps.indexOfFirst { ":app:bundleRelease" in it } in 0 until at, "it reads the manifest of the public copy: the last one built")
        assertTrue(steps.drop(at + 1).none { "gradle -P" in it }, "and nothing is built after it")
        for (out in listOf("name: mcft-interior-estimate-camera-aab", "upload-google-play", "camera-latest.json")) assertTrue(steps.indexOfFirst { out in it } > at, out)
        assertTrue("if: steps.sdk.outputs.present == 'true'\n" in guard && "refs/heads/main" !in guard, "on every branch CI builds, so it is known before main")
        assertTrue("part.tag in (\"provider\", \"receiver\") or part.get(A + \"exported\") == \"true\"" in guard && "\"androidx.startup\"" in guard && "raise SystemExit(1)" in guard)
        assertTrue("known = (\"com.malletcrafts.\", \"androidx.\", \"com.google.\")" in guard, "whose parts may start by themselves")
    }
}

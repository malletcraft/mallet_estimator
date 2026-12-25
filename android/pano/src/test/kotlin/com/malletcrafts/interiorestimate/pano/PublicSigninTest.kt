package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.PublicSignin.Phase
import com.malletcrafts.interiorestimate.pano.PublicSignin.Status
import com.malletcrafts.interiorestimate.pano.PublicSignin.Tone
import com.malletcrafts.interiorestimate.pano.PublicSignin.Verdict
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * GOOGLE SIGN-IN FOR THE PUBLIC APP, THE STAGE SLICE (port 63, 19 Dec 2026; android/docs/port63/DESIGN-public-signin.md):
 * every answer S5 gives on `/api/public/signin` and `/api/public/me` read into its verdict, what the phone keeps
 * after it, where the person stands, who may send (APPROVED only), the banner and the waiting card in the words of
 * the approved pictures -- and, read as source because only CI compiles :app, that the stage copy has an id of its
 * own and talks to stage only, that CI builds it in a job of its own whose one way to Google Play is the stage copy's
 * OWN listing, behind a switch (22 Dec 2026, section 25 of that file), that Play's in-app update comes only with a
 * public copy, that no Google client id is committed, and that the whole sign-in stays behind one switch. Invented
 * data only.
 */
class PublicSigninTest {
    private val tx = Tx.EN
    private val mira = "mira" + "@" + "example.org"

    private fun json(s: String): Any? = MiniJson.parse(s)
    private fun verdict(code: Int?, body: String?): Verdict = PublicSignin.verdict(MiniRead, code, body?.let { json(it) })

    @Test fun `a 200 is S5's answer when it carries one of S5's status words`() {
        for (s in Status.values().filter { it != Status.FULL }) {
            val v = assertIs<Verdict.Answered>(verdict(200, """{"status":"${s.wire}","email":"$mira","name":"Mira","cap":20}"""))
            assertEquals(s, v.me.status)
            assertEquals(mira, v.me.email)
        }
        assertEquals("", assertIs<Verdict.Answered>(verdict(200, """{"status":"pending"}""")).me.email, "an e-mail S5 did not send reads as none")
    }

    @Test fun `a sign-in hands the phone S5's own session, and anything else under the key is none`() {
        val session = "s5p_" + "0123456789abcdef".repeat(4)
        fun of(s: String?) = assertIs<Verdict.Answered>(verdict(200, """{"status":"approved","email":"$mira","name":"Mira"${if (s == null) "" else ",\"session\":" + s}}""")).me
        assertEquals(session, of("\"$session\"").session); assertEquals("Mira", of(null).name)
        assertNull(of(null).session, "an S5 from before sessions: Google's token goes on")
        for (no in listOf("\"\"", "7", "\"s5p_\"", "\"" + session.dropLast(1) + "\"", "\"" + session.uppercase() + "\"", "\"mie_" + session.drop(4) + "\"", "\"" + session + "0\""))
            assertNull(of(no).session, no)
        assertFalse(of("\"$session\"").toString().contains("s5p_"), "nothing that prints the answer prints the session")
    }

    @Test fun `only an account S5 already knows is signed in without its Send to MCFT`() {
        assertFalse(PublicSignin.known(null)); assertFalse(PublicSignin.known(Status.NEW), "signin would put it on MCFT's list")
        for (s in Status.values().filter { it != Status.NEW }) assertTrue(PublicSignin.known(s), "$s")
    }

    @Test fun `a Google sign-in that gives no account says so in one line, whatever ended it`() {
        val said = PublicSignin.NoAccount.values().map { PublicSignin.message(it, tx) }
        assertEquals(said.size, said.toSet().size, "each its own")
        assertEquals("Google sign-in closed before it finished. Tap to try again.", PublicSignin.message(PublicSignin.NoAccount.CLOSED, tx))
        assertTrue(said.none { it.isBlank() || "\n" in it })
    }

    @Test fun `an approved account's banner says its space is full, or that its rooms are coming back`() {
        fun of(p: Phase, news: PublicSignin.News) = PublicSignin.banner(p, mira, tx, news)!!
        val full = of(Phase.APPROVED, PublicSignin.News(back = 1 to 3, full = "199.9" to "200"))
        assertEquals(Tone.AMBER, full.tone); assertEquals("Your space with MCFT is full", full.title)
        assertTrue("199.9 MB of 200 MB used" in full.sub); assertNull(full.button)
        val back = of(Phase.APPROVED, PublicSignin.News(back = 2 to 5))
        assertEquals(Tone.GREEN, back.tone); assertEquals("Your rooms are coming back from MCFT: 2 of 5", back.sub)
        for (p in listOf(Phase.NOT_ASKED, Phase.PENDING, Phase.CLOSED))
            assertEquals(PublicSignin.banner(p, mira, tx)!!.sub, of(p, PublicSignin.News(back = 2 to 5, full = "1" to "2")).sub, "$p: nothing of it is an approved account's")
    }

    @Test fun `a 200 that is not S5's is no answer`() {
        assertIs<Verdict.Offline>(verdict(200, """{"status":"maybe","email":"$mira"}"""))
        assertIs<Verdict.Offline>(verdict(200, """{"email":"$mira"}"""))
        assertIs<Verdict.Offline>(verdict(200, """["pending"]"""))
        assertIs<Verdict.Offline>(verdict(200, null))
        assertIs<Verdict.Offline>(verdict(null, """{"status":"approved"}"""), "no code is no answer, whatever the body")
    }

    @Test fun `a refusal is read by its code, and only when S5 gave its error`() {
        assertIs<Verdict.NotReady>(verdict(503, """{"error":"Sign-in is not set up"}"""))
        assertIs<Verdict.SignInAgain>(verdict(401, """{"error":"Sign in again"}"""))
        assertIs<Verdict.Full>(verdict(409, """{"error":"All 20 places are taken"}"""))
        assertEquals(404, assertIs<Verdict.Refused>(verdict(404, """{"error":"No such endpoint"}""")).code)
        assertEquals(500, assertIs<Verdict.Refused>(verdict(500, """{"error":"x"}""")).code)
        // a 503 from a proxy or an outage page is not S5 saying sign-in is off
        assertIs<Verdict.Offline>(verdict(503, null))
        assertIs<Verdict.Offline>(verdict(503, "{}"))
        assertIs<Verdict.Offline>(verdict(401, """{"detail":"x"}"""))
    }

    @Test fun `what is kept after a call is what S5 said, else what was kept`() {
        val pending = Verdict.Answered(PublicSignin.Me(Status.PENDING, mira))
        assertEquals(Status.PENDING, PublicSignin.next(null, pending))
        assertEquals(Status.PENDING, PublicSignin.next(Status.APPROVED, pending), "S5's word wins, a removal included")
        assertEquals(Status.FULL, PublicSignin.next(Status.PENDING, Verdict.Full))
        for (v in listOf(Verdict.NotReady, Verdict.SignInAgain, Verdict.Offline, Verdict.Refused(500))) {
            assertEquals(Status.APPROVED, PublicSignin.next(Status.APPROVED, v), "a call that gave no status changes nothing")
            assertNull(PublicSignin.next(null, v))
        }
    }

    @Test fun `the phone stamps the request when it first sees it pending, and S5 sends no date`() {
        assertEquals(500L, PublicSignin.requestedAt(null, null, Status.PENDING, 500L))
        assertEquals(500L, PublicSignin.requestedAt(null, Status.NEW, Status.PENDING, 500L))
        assertEquals(500L, PublicSignin.requestedAt(500L, Status.PENDING, Status.PENDING, 900L), "still pending: the first stamp stays")
        assertEquals(500L, PublicSignin.requestedAt(500L, Status.PENDING, Status.APPROVED, 900L))
        assertNull(PublicSignin.requestedAt(500L, Status.PENDING, null, 900L), "signed out or unknown: nothing to show")
        assertNull(PublicSignin.requestedAt(500L, Status.PENDING, Status.NEW, 900L))
        assertNull(PublicSignin.requestedAt(null, Status.APPROVED, Status.APPROVED, 900L), "approved on another phone: no stamp is invented")
    }

    @Test fun `where the person stands`() {
        for (s in listOf(null) + Status.values()) assertEquals(Phase.SIGNED_OUT, PublicSignin.phase(false, s), "signed out is signed out, whatever was kept")
        assertEquals(Phase.NOT_ASKED, PublicSignin.phase(true, null))
        assertEquals(Phase.NOT_ASKED, PublicSignin.phase(true, Status.NEW))
        assertEquals(Phase.PENDING, PublicSignin.phase(true, Status.PENDING))
        assertEquals(Phase.APPROVED, PublicSignin.phase(true, Status.APPROVED))
        for (s in listOf(Status.DECLINED, Status.REMOVED, Status.FULL)) assertEquals(Phase.CLOSED, PublicSignin.phase(true, s), "$s reads as the one calm screen")
    }

    @Test fun `only an approved account may send, and nothing else passes the gate`() {
        for (p in Phase.values()) assertEquals(p == Phase.APPROVED, PublicSignin.canSend(p), "$p")
        // the asking itself is not a send: it is the one call a not-yet-approved account makes (the banner's button)
        assertFalse(PublicSignin.canSend(PublicSignin.phase(true, Status.PENDING)))
        assertFalse(PublicSignin.canSend(PublicSignin.phase(true, Status.REMOVED)), "an approval taken back closes the gate again")
    }

    @Test fun `the e-mail is shown as the pictures show it`() {
        assertEquals("mi•••@example.org", PublicSignin.masked(mira))
        assertEquals("a•••@example.org", PublicSignin.masked("a" + "@" + "example.org"))
        assertEquals("", PublicSignin.masked(""))
        assertEquals("", PublicSignin.masked("not an address"))
        assertEquals("", PublicSignin.masked("@" + "example.org"))
        assertFalse(mira in PublicSignin.masked(mira), "the shortened form never holds the whole name")
    }

    @Test fun `the banner says what is true of each state, in the pictures' words`() {
        assertNull(PublicSignin.banner(Phase.SIGNED_OUT, mira, tx))
        val ask = PublicSignin.banner(Phase.NOT_ASKED, mira, tx)!!
        assertEquals(Tone.AMBER, ask.tone); assertEquals("Saved on this phone only", ask.title)
        assertEquals("Signed in as mi•••@example.org", ask.sub); assertEquals("Send to MCFT", ask.button)
        val wait = PublicSignin.banner(Phase.PENDING, mira, tx)!!
        assertEquals(Tone.AMBER, wait.tone); assertEquals("Waiting for approval", wait.title); assertNull(wait.button)
        val open = PublicSignin.banner(Phase.APPROVED, mira, tx)!!
        assertEquals(Tone.GREEN, open.tone); assertEquals("Sync is open for you", open.title); assertNull(open.button)
        val shut = PublicSignin.banner(Phase.CLOSED, mira, tx)!!
        assertEquals(Tone.GREY, shut.tone); assertEquals("Sync is not open for you", shut.title); assertNull(shut.button)
        for (p in Phase.values()) PublicSignin.banner(p, mira, tx)?.let {
            assertFalse("Syncing" in it.title || "Last sent" in it.sub, "nothing is sent in this slice, so no banner says it is: $p")
        }
    }

    @Test fun `a call that gave no status says why in one calm line`() {
        assertNull(PublicSignin.message(Verdict.Answered(PublicSignin.Me(Status.PENDING, mira)), tx))
        assertNull(PublicSignin.message(Verdict.Full, tx))
        assertEquals("Mallet Crafts has not switched sign-in on yet. Try again later.", PublicSignin.message(Verdict.NotReady, tx))
        assertEquals("The sign-in did not go through. Sign in again.", PublicSignin.message(Verdict.SignInAgain, tx))
        assertTrue("The app keeps working on this phone." in PublicSignin.message(Verdict.Offline, tx)!!)
        assertEquals("Mallet Crafts answered 418. Try again later.", PublicSignin.message(Verdict.Refused(418), tx))
    }

    @Test fun `the waiting card holds who, when this phone asked, and the status`() {
        val at = Instant.parse("2026-12-19T15:52:00Z").toEpochMilli()
        assertEquals("19 Dec, 15:52", PublicSignin.stamp(at, ZoneId.of("UTC")))
        assertEquals("19 Dec, 21:22", PublicSignin.stamp(at, ZoneId.of("Asia/Kolkata")), "the stamp is in the zone it is given (the phone's)")
        assertEquals(
            listOf("Signed in as" to "mi•••@example.org", "Requested" to "19 Dec, 15:52", "Status" to "Pending"),
            PublicSignin.rows(mira, at, ZoneId.of("UTC"), tx),
        )
        assertEquals(
            listOf("Signed in as" to "mi•••@example.org", "Status" to "Pending"),
            PublicSignin.rows(mira, null, ZoneId.of("UTC"), tx), "a phone that never saw the request has no time to show, and invents none",
        )
    }

    // ---- :app, read as source (only CI compiles :app) ------------------------------------------------------

    private fun android(path: String): String {
        val f = File("../$path")
        assertTrue(f.isFile, "$path is beside :pano (${f.absolutePath})")
        return f.readText()
    }

    private fun app(name: String): String = android("app/src/main/kotlin/com/malletcrafts/interiorestimate/$name")

    private fun count(s: String, needle: String): Int = s.split(needle).size - 1

    /** build.gradle.kts without its `//` comment lines: a comment that names an address or a flag is no pin. */
    private fun gradleLines(): List<String> = android("app/build.gradle.kts").lines().filterNot { it.trimStart().startsWith("//") }

    /** The same on one line, every run of blanks one space, so a pin does not care how the file is wrapped. */
    private fun gradleFlat(): String = gradleLines().joinToString(" ") { it.trim() }.replace(Regex("\\s+"), " ")

    /** The workflow without its `#` comment lines (its header comment names `-PappEnv=prod` on purpose). */
    private fun workflow(): String {
        val f = File("../../.github/workflows/android-app.yml")
        assertTrue(f.isFile, "the workflow is two levels above android/ (${f.absolutePath})")
        return f.readLines().filterNot { it.trimStart().startsWith("#") }.joinToString("\n")
    }

    @Test fun `the stage copy has an id of its own and talks to stage only, and production's address is the prod identity's alone`() {
        val lines = gradleLines()
        val prodAt = lines.indices.filter { "https://estimate.woodugift.com" in lines[it] }
        assertEquals(1, prodAt.size, "production's address is named once in the build")
        val at = prodAt.single()
        assertTrue("appEnv == \"prod\"" in lines[at], "that one place is the prod identity's: ${lines[at]}")
        assertTrue("else" in lines[at + 1] && "https://stage.estimate.woodugift.com" in lines[at + 1], "every other build, the default one too, gets stage's: ${lines[at + 1]}")
        val g = gradleFlat()
        assertTrue("check(appEnv == null || appEnv == \"stage\" || appEnv == \"prod\")" in g, "any other -PappEnv stops the build")
        assertTrue("applicationId = if (appEnv == \"stage\") \"com.malletcrafts.interiorestimate.stage\" else \"com.malletcrafts.interiorestimate\"" in g,
            "only the stage copy has an id of its own; the prod identity and the default build keep today's")
        assertTrue("\"stage\" -> \"Mallet Estimator (Stage)\"" in g, "the stage copy says so on the launcher")
        assertTrue("else -> \"MCFT Interior Estimate\"" in g, "the default build keeps the label it has today")
    }

    @Test fun `the Google libraries and the real sign-in come only with a public copy, and no client id is committed`() {
        val g = gradleFlat()
        assertTrue("val publicCopy = appEnv != null" in g, "a public copy is one that was given an identity")
        assertTrue("buildConfigField(\"boolean\", \"PUBLIC_SIGNIN\", if (publicCopy) \"true\" else \"false\")" in g, "the sign-in screens stand behind that one switch")
        assertTrue("java.srcDir(if (publicCopy) \"src/google/kotlin\" else \"src/nogoogle/kotlin\")" in g, "the real Google file for a public copy, the stub for every other build")
        assertTrue(
            "val googleWebClientId: String = if (!publicCopy) \"\" else providers.gradleProperty(\"GOOGLE_WEB_CLIENT_ID\").orNull ?: System.getenv(\"GOOGLE_WEB_CLIENT_ID\") ?: \"\"" in g,
            "the id comes from a property or the environment, and is empty otherwise",
        )
        val blocks = Regex("if \\(publicCopy\\) \\{([^}]*)\\}").findAll(g).map { it.groupValues[1] }.toList()
        assertEquals(1, blocks.size, "one dependency block is for public copies")
        for (lib in listOf("androidx.credentials:credentials:", "androidx.credentials:credentials-play-services-auth:", "com.google.android.libraries.identity.googleid:googleid:",
            "com.google.android.play:app-update:")) {
            assertEquals(1, count(g, lib), "$lib is declared once")
            assertEquals(1, count(blocks[0], lib), "$lib comes with a public copy only")
        }
        val idShaped = Regex("\\d{6,}-[a-z0-9]{20,}\\.apps\\.googleusercontent\\.com")
        val files = File("../app/src").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "kts", "xml", "yml", "json", "md", "tsv") }.toList() +
            File("../app/build.gradle.kts") + File("../../.github/workflows/android-app.yml")
        assertTrue(files.size > 20, "the walk found the sources (${files.size})")
        assertEquals(emptyList<String>(), files.filter { idShaped.containsMatchIn(it.readText()) }.map { it.name }, "a client id shaped string is never committed")
    }

    /**
     * THE STAGE COPY ON PLAY (Amit, 22 Dec 2026: "Stage copy on Play internal"; DESIGN-public-signin section 25).
     * Until that day the stage job's only way out was an Actions artifact, and this test refused every bundle, key and
     * Play step in it. The rule now: the debug APK artifact as before; the JVM tests, run in this job itself before any
     * key is unpacked (the apk job runs them too, but the two jobs do not wait for each other); ONE signed bundle of the
     * stage identity, without the camera and without the self-updater; ONE Play upload, to the stage copy's own listing
     * and no other, on main, and only while the repository variable PLAY_STAGE_ENABLED says `true`. Still never a
     * release asset, an OTA channel, a Drive step, the production identity or the production listing.
     */
    @Test fun `CI builds the stage copy in a job of its own, sends it to its own Play listing only behind a switch, and the Play build keeps its id`() {
        val y = workflow()
        val cut = y.indexOf("\n  stage:")
        assertTrue(cut > 0, "the stage copy is a top-level job of its own")
        assertTrue(y.indexOf("\n  apk:") in 0 until cut, "the apk job comes first")
        val apk = y.substring(0, cut)
        val stage = y.substring(cut)
        assertTrue("-PappEnv=stage" in stage && "assembleDebug" in stage, "the stage job assembles the stage identity as a debug APK")
        assertTrue("path: android/app/build/outputs/apk/debug/app-debug.apk" in stage, "and keeps it as an Actions artifact, as before")
        val never = listOf("assembleRelease", "gh release", "android-latest", "googleapis.com", "MCFT_GDRIVE_SA_JSON", "contents: write",
            "-PwithSelfUpdate", "-PwithCamera", "-PappEnv=prod")
        assertEquals(emptyList<String>(), never.filter { it in stage },
            "the stage job holds no release asset, no OTA channel, no Drive step, no self-updater, no camera and never the production identity")
        val secrets = Regex("secrets\\.([A-Z0-9_]+)").findAll(stage).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("GOOGLE_WEB_CLIENT_ID", "I18N_DENY_NAMES", "ANDROID_KEYSTORE_B64", "ANDROID_KEYSTORE_PASSWORD", "PLAY_SERVICE_ACCOUNT_JSON"), secrets,
            "the stage job reads the stage web client id, the client-name list its tests check the texts against, the upload key the prod bundle is signed with, and Play's service account -- and nothing else")
        val uses = Regex("uses:[ \\t]*(\\S+)").findAll(stage).map { it.groupValues[1] }.toList()
        assertEquals(listOf("actions/checkout@v4", "actions/setup-java@v4", "gradle/actions/setup-gradle@v4", "actions/upload-artifact@v4",
            "actions/upload-artifact@v4", "r0adkll/upload-google-play@v1.1.5"), uses, "its ways out are two artifacts (the APK, the bundle) and ONE Play upload")
        assertEquals(1, count(apk, "r0adkll/upload-google-play@v1.1.5"), "the same action the apk job sends the prod bundle with")

        val builds = stage.lineSequence().filter { "gradle -P" in it }.toList()
        assertEquals(2, builds.size, "the stage job builds twice: the debug APK, then the bundle")
        assertTrue(builds.all { "-PwithApp" in it && "-PappEnv=stage" in it }, "both carry the stage identity")
        val stageBundle = builds.single { ":app:bundleRelease" in it }
        assertTrue("-PwithCamera" !in stageBundle && "-PwithSelfUpdate" !in stageBundle, "the stage bundle has no camera kit and no self-updater")
        assertTrue(stage.indexOf("app-debug.apk") in 0 until stage.indexOf("ANDROID_KEYSTORE_B64"), "the debug APK is built and kept before any key is unpacked")

        val listing = Regex("packageName:[ \\t]*(\\S+)")
        assertEquals(listOf("com.malletcrafts.interiorestimate.stage"), listing.findAll(stage).map { it.groupValues[1] }.toList(),
            "the stage job's one Play upload is to the stage copy's OWN listing")
        assertEquals(listOf("com.malletcrafts.interiorestimate"), listing.findAll(apk).map { it.groupValues[1] }.toList(), "and the apk job's is to today's listing only")
        assertFalse("PLAY_STAGE_ENABLED" in apk, "the apk job does not know the stage switch")

        val steps = stage.split("\n      - ")
        val tested = steps.single { "run: gradle :pano:test" in it }
        assertTrue("I18N_DENY_NAMES: \${{ secrets.I18N_DENY_NAMES }}" in tested && "if:" !in tested,
            "the stage job runs the JVM tests itself, on every run and with the client-name list the apk job's tests have: the two jobs do not wait for each other")
        val early = steps.take(steps.indexOf(tested)).joinToString("\n")
        assertEquals(emptyList<String>(), listOf("ANDROID_KEYSTORE", "bundleRelease", "id: play", "upload-google-play").filter { it in early },
            "and before them no key is unpacked, nothing is signed and nothing is sent: a commit whose tests fail in this job reaches neither the bundle nor Play")
        val gate = steps.single { "id: play" in it }
        assertTrue("if: github.ref == 'refs/heads/main'\n" in gate, "the switch is read on main, and on nothing else")
        assertTrue("ENABLED: \${{ vars.PLAY_STAGE_ENABLED }}" in gate && "if [ \"\$ENABLED\" != \"true\" ]; then" in gate,
            "the switch is the repository VARIABLE PLAY_STAGE_ENABLED, and only the word true turns it on")
        assertEquals(1, count(stage, "vars.PLAY_STAGE_ENABLED"), "it is read in one place")
        val off = gate.substringBefore("elif")
        assertTrue("echo \"enabled=false\" >> \"\$GITHUB_OUTPUT\"" in off && "::notice::" in off, "switched off, the run says so in a notice")
        assertTrue("exit 1" !in off && "::error::" !in off, "and stays green: the listing is made by hand first")
        val unready = gate.substringAfter("elif").substringBefore("else")
        assertTrue("-z \"\$SA\"" in unready && "MCFT_RELEASE_KEYSTORE" in unready && "::error::" in unready && "exit 1" in unready,
            "switched on without the service account or the upload key it is an error, never a wrongly-signed upload")
        assertEquals(1, count(gate, "enabled=true"), "yes is said once, when the switch is on and both are there")
        assertTrue(gate.indexOf("exit 1") in 0 until gate.indexOf("enabled=true"), "and last")
        val upload = steps.single { "upload-google-play" in it }
        assertTrue("if: github.ref == 'refs/heads/main' && steps.play.outputs.enabled == 'true'" in upload, "the upload runs on main, and only after that yes")
        assertTrue("releaseFiles: android/app/build/outputs/bundle/release/app-release.aab" in upload && "tracks: internal" in upload,
            "what goes up is the stage bundle, to internal testing")
        assertTrue(stage.indexOf("id: play") in 0 until stage.indexOf("upload-google-play"), "the switch is read before the upload")

        val appEnvs = Regex("-PappEnv=([a-z]+)").findAll(apk).map { it.groupValues[1] }.toList()
        assertEquals(listOf("prod"), appEnvs, "Amit, 21 Dec 2026, Prod copy to Play: the only copy the apk job builds with an identity is the Play bundle, and it is the prod one")
        val bundle = apk.lineSequence().first { "bundleRelease" in it }
        assertTrue("-PappEnv=prod" in bundle && "-PwithCamera" in bundle && "-PwithSelfUpdate" !in bundle, "the Play bundle is the public prod copy with the camera and no self-update")
        assertTrue("secrets.GOOGLE_WEB_CLIENT_ID_PROD" in apk, "the prod web client id comes from a secret, never from the sources")
        assertTrue("contents: write" in apk, "the apk job keeps the rights its release step needs")
        assertTrue(Regex("packageName:[ \\t]*com\\.malletcrafts\\.interiorestimate[ \\t]*(\\n|\\z)").containsMatchIn(apk), "Play's upload is still to today's listing")
    }

    @Test fun `the sign-in sits behind one switch in MainActivity, ahead of every screen, and a public copy never opens the staff sign-in on its own`() {
        val m = app("MainActivity.kt")
        assertTrue("val pub: PublicSigninState? = if (BuildConfig.PUBLIC_SIGNIN) remember { PublicSigninState(context) } else null" in m, "no sign-in state exists in any other build")
        assertTrue("mutableStateOf(!BuildConfig.PUBLIC_SIGNIN &&" in m, "choice 14: the staff ERP sign-in does not open by itself on a public copy")
        assertTrue(m.indexOf("PublicSigninGate(pub, signinPage)") in 0 until m.indexOf("if (laserTest) {"), "the sign-in pages stand before every other screen")
        assertTrue(m.indexOf("SigninBanner(pub)") in 0 until m.indexOf("Banner(tx.app_sign_erp_email_password)"), "this banner stands before the ERP sign-in one")
        assertTrue("signin = signinDrawerLines(pub, tx," in m, "the drawer has its rows for it")
    }

    @Test fun `the client calls the three routes with a bearer, and keeps no Google token`() {
        val c = app("PublicSigninClient.kt")
        // (until 24 Dec 2026: two routes; S5's own session, and the way to end it, came that day -- DESIGN-public-signin section 26)
        assertEquals(setOf("/api/public/signin", "/api/public/me", "/api/public/signout"), Regex("\"(/api/[^\"]*)\"").findAll(c).map { it.groupValues[1] }.toSet(), "the only three routes of the sign-in")
        assertTrue("BuildConfig.WEB_URL" in c, "the address is the build's one constant")
        assertTrue("\"Bearer \$credential\"" in c, "what is held goes out as a bearer header and nowhere else")
        assertTrue("private const val PREFS = \"public_signin\"" in c, "the phone's file for it")
        val kept = Regex("put(?:String|Boolean|Long|Int)\\(\"([^\"]*)\"").findAll(c).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("welcomed", "email", "status", "requested_at", "who", "asking"), kept, "what the phone keeps; who: a mark of the account (PublicSignin.account); asking: Google's sheet is open")
        assertFalse(kept.any { "token" in it.lowercase() }, "no token is kept")
        assertFalse(c.lines().any { "Log." in it && ("idToken" in it || "credential" in it || "session" in it) }, "neither a token nor the session is logged")
    }

    @Test fun `an account is known by Google's own id of it - under a new e-mail too, and by a mark that names nobody`() {
        fun token(claims: String) = listOf("""{"alg":"RS256"}""", claims, "signature").joinToString(".") { java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray()) }
        val one = PublicSignin.account(token("""{"iss":"x","sub":"110022","email":"mira@example.test","name":"Mira"}"""))
        assertEquals(24, one?.length); assertFalse("110022" in one!!, "it lies beside the rooms, which a backup carries")
        assertEquals(one, PublicSignin.account(token("""{ "email" : "mira.rao@example.test" , "sub" : "110022" }""")), "the same account, whatever its e-mail is now")
        assertEquals(one, PublicSignin.account(token("""{"name":"\"sub\":\"9\"","sub":"110022"}""")), "a name cannot pass for the id")
        assertTrue(PublicSignin.account(token("""{"sub":"110023"}""")) != one)
        for (no in listOf("", "x", "a.b.c", token("""{"email":"mira@example.test"}"""), token("{}"))) assertNull(PublicSignin.account(no), no)
    }

    @Test fun `a room is kept under the account's own mark, and under its e-mail's until Google has named the account`() {
        val named = PublicSignin.marks("one", "Mira@Example.test"); val before = PublicSignin.marks(null, " mira@example.TEST ")
        assertEquals("one", named.first(), "the mark that is noted"); assertEquals(1, before.size)
        assertEquals(before.single(), named.last(), "a room saved before Google named her is hers afterwards, however the address was written")
        assertFalse("mira" in before.single() || "@" in before.single(), "it lies beside the rooms, which a backup carries")
        assertTrue(before.single() !in PublicSignin.marks("two", "asha@example.test")); assertEquals(emptyList(), PublicSignin.marks(null, " "), "nobody is signed in")
        // the phone has no other word for it, and no job runs that does not know its account: a mark that is there is never blanked
        assertEquals(1, count(app("PublicSigninClient.kt"), "val marks: List<String> get() = PublicSignin.marks(who, email)"))
        val rooms = app("PublicRooms.kt")
        assertEquals(1, count(rooms, "private fun marks(context: Context): List<String> = PublicAccount.read(context).marks")); assertFalse("PublicAccount.read(context).who" in rooms)
        assertFalse(Regex("""\.account = null""").containsMatchIn(rooms)); assertTrue("if (who == null || who != account.who ||" in app("AsIsUpload.kt"))
    }

    @Test fun `a credential and its account are one thing - whose it is is noted before anything is asked with it`() {
        val holder = app("PublicToken.kt"); val state = app("PublicSigninClient.kt"); val home = app("PublicSession.kt")
        // the one door a Google token comes in by: another account's session goes, the account is noted, then the token is held -- all of it, or nothing after a sign-out
        val hold = holder.substringAfter("fun hold(context: Context, token: GoogleResult.Token, at: Int): Boolean = PublicSession.during(at) {").substringBefore("} != null")
        val steps = listOf("PublicSession.drop(it)", "PublicAccount.named(context, token.email, who)", "held = token.idToken").map { hold.indexOf(it) }
        assertTrue(steps[0] in 0 until steps[1] && steps[1] < steps[2], "$steps")
        assertEquals(1, Regex("""\bheld = (?!null)""").findAll(holder).count(), "nothing else puts one there")
        assertEquals(2, listOf(holder, state).sumOf { count(it, "hold(a, token, at)") + count(it, "PublicToken.hold(context, it, at)") }, "after the silent ask and after the tap")
        val fresh = holder.substringAfter("suspend fun fresh("); assertTrue(fresh.indexOf("if (!hold(a, token, at)) return null") in 0 until fresh.indexOf("PublicSession.begin(token.idToken, at)"))
        val talk = state.substringAfter("private suspend fun talk() = once {").substringBefore("\n    }\n")
        assertTrue(talk.indexOf("token(silentFirst = true, at)") in 0 until talk.indexOf("PublicSession.begin(t.idToken, at)"), "\"Sign in again\" with another account: the phone is that one's whether S5 answers or not")
        // another account starts with no status, so nothing of the one before goes with its token
        val named = state.substringAfter("fun named(context: Context, email: String, who: String?) {").substringBefore("\n        }\n")
        assertTrue("if (who != null && was.who != null) who == was.who else was.email.equals(email, ignoreCase = true)" in named && "(if (same) was else PublicAccount()).copy(welcomed = true, email = email, who = who)" in named, named)
        // the session keeps the account Google named as it was begun; whose a credential is, is read from it alone
        assertEquals(1, count(home, "me.session?.let { put(it, account) }")); assertTrue("fun whose(session: String): String? = synchronized(LOCK) { who.takeIf { session == held } }" in home)
        assertTrue("fun whose(credential: String): String? = PublicSession.whose(credential) ?: PublicSignin.account(credential)" in holder)
        // and what S5 answers is about the account it was asked with, or it is dropped
        assertTrue("if (who == null || who != was.who) return false" in state.substringAfter("fun heard(context: Context, v: PublicSignin.Verdict, who: String?): Boolean {"))
        assertTrue("!PublicAccount.heard(context, v, account)) me.session" in home, "a session begun for one account is not kept for another: S5 is told to end it")
    }

    @Test fun `S5's session has one home, which no backup carries, no log prints and only a 401 or a sign-out empties`() {
        val home = app("PublicSession.kt")
        assertTrue("private const val PREFS = \"public_signin\"" in home, "the file every backup and device transfer leaves out (the last test of this file)")
        val users = File("../app/src").walkTopDown().filter { it.isFile && it.extension == "kt" && "\"session\"" in it.readText() }.map { it.name }.toList()
        assertEquals(listOf("PublicSession.kt"), users, "one file reads and writes it")
        assertFalse(home.lines().any { "Log." in it && ("held" in it || "session" in it || "token" in it.lowercase()) }, "and prints nothing of it")
        assertEquals(1, count(home, "fun drop(session: String) = synchronized(LOCK) { if (held == session) put(null) }"), "a 401 ends the session it was the answer to, never a newer one")
        // who ends it: the holder, for a 401 it was handed, and the state's own 401 -- nothing else, so no failed call does
        val drops = File("../app/src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }
            .associate { it.name to count(it.readText(), "PublicSession.drop(") }.filterValues { it > 0 }
        // (and one place where another account takes the phone over: its predecessor's session goes with it, 25 Dec 2026)
        assertEquals(mapOf("PublicToken.kt" to 3, "PublicSigninClient.kt" to 1), drops)
        val state = app("PublicSigninClient.kt")
        assertTrue(state.indexOf("if (v == null || v === PublicSignin.Verdict.SignInAgain) {") in 0 until state.indexOf("session?.let { PublicSession.drop(it) }"), "on a 401 alone")
        // a sign-out empties the phone first, then tells S5 -- whatever it answers -- and an answer still on its way writes nothing back
        val out = state.substringAfter("suspend fun signOut() {")
        assertTrue(out.indexOf("val session = PublicSession.forget()") in 0 until out.indexOf("if (session != null) PublicApi.signout(session)"))
        assertTrue("if (epoch != at || context == null || " in home && "if (during(at) { PublicAccount.heard(context, v, who) } != true) return null" in home)
        // it is there before anything can ask for it, in a public copy only
        assertEquals(1, count(app("SitePhotosApp.kt"), "if (BuildConfig.PUBLIC_SIGNIN) PublicSession.load(this)"))
    }

    @Test fun `a new sign-in is one ask of Google and one of S5, never a loop, and an account S5 does not know is asked for nothing`() {
        val t = app("PublicToken.kt")
        val fresh = t.substringAfter("suspend fun fresh(refused: String? = null): String? {")
        assertTrue(fresh.indexOf("ONE.withLock {") in 0 until fresh.indexOf("current()?.takeIf { it != refused }?.let { return it }"), "two calls refused together get the one new session")
        assertEquals(1, count(t, "GoogleIdentity.idToken("), "Google is asked in one place, once"); assertEquals(1, count(t, "PublicSession.begin("), "and S5 once")
        assertFalse(Regex("""\b(while|repeat|for)\b\s*\(""").containsMatchIn(fresh), "nothing here goes round")
        val state = app("PublicSigninClient.kt")
        val signIn = state.substringAfter("suspend fun signIn() = once {").substringBefore("/** \"Send to MCFT\"")
        assertTrue("if (v is PublicSignin.Verdict.Answered && PublicSignin.known(v.me.status)) heard(PublicSession.begin(t.idToken, at), at)" in signIn,
            "Continue with Google signs in an account S5 knows; signin is never called for one it does not")
        assertEquals(1, count(signIn, "PublicSession.begin(")); assertFalse("PublicApi.signin(" in state.substringAfter("class PublicSigninState"), "the session is begun in one place")
        val home = app("PublicSession.kt")
        for (guard in listOf("PublicToken.current() ?: (if (knows) PublicToken.fresh() else null) ?: return null", "if (v === PublicSignin.Verdict.SignInAgain && knows)",
            "if (held == null && google != null && PublicSignin.known(me.status)) begin(google)"))
            assertEquals(1, count(home, guard), "the quiet look puts nobody on MCFT's list: $guard")
    }

    @Test fun `a sign-out stands, whatever was still on its way - nothing is kept, Google is not asked, no session is begun`() {
        val home = app("PublicSession.kt"); val state = app("PublicSigninClient.kt")
        assertEquals(1, count(home, "fun turn(): Int = synchronized(LOCK) { epoch }")); assertTrue("epoch++" in home.substringAfter("fun forget(): String? = synchronized(LOCK) {").substringBefore("\n    }\n"), "a sign-out moves it")
        val begin = home.substringAfter("suspend fun begin(").substringBefore("\n    }\n")
        assertTrue(begin.indexOf("if (turn() != at) return") in 0 until begin.indexOf("PublicApi.signin(idToken)"), "S5 is told nothing of somebody who has left")
        // each tap takes the turn before anything else, and hands it to every step after a wait
        for (op in listOf("suspend fun signIn() = once {", "private suspend fun talk() = once {"))
            assertTrue(state.substringAfter(op).trimStart().startsWith("val at = PublicSession.turn()"), op)
        assertFalse(Regex("""PublicSession\.begin\([^,)]*\)""").containsMatchIn(state), "no session is begun without it"); assertFalse(Regex("""token\(silentFirst = (true|false)\)""").containsMatchIn(state))
        val token = state.substringAfter("private suspend fun token(").substringBefore("\n    }\n")
        assertEquals(2, count(token, "if (PublicSession.turn() != at) return null"), "before Google is asked, and before its answer is held")
        assertTrue(token.lastIndexOf("if (PublicSession.turn() != at) return null") in token.lastIndexOf("GoogleIdentity.idToken(") until token.indexOf("PublicToken.hold("))
        // what is kept of a sign-in is kept while it stands, in one step with the check: a sign-out comes before it or after it
        assertEquals(1, count(home, "fun <T> during(at: Int, what: () -> T): T? = synchronized(LOCK) { if (epoch == at) what() else null }"))
        assertTrue("PublicApi.me(session).also { PublicSession.heard(context, it, who, at) }" in state)
        assertTrue("val at = PublicSession.turn()" in app("PublicToken.kt").substringAfter("suspend fun fresh(").substringBefore("GoogleIdentity.idToken("), "the silent ask takes its turn before Google is asked")
        assertTrue(state.substringAfter("private fun heard(v: PublicSignin.Verdict, at: Int) {").trimStart().startsWith("if (PublicSession.turn() != at) return"))
    }

    @Test fun `an approval is noticed by itself - as the app opens, when the network is back, before a send`() {
        val sync = app("SyncWorker.kt")
        val leg = sync.substringAfter("private suspend fun publicLeg(store: CaptureStore) {").substringBefore("\n    }\n")
        assertTrue(leg.indexOf("PublicSession.look()") in 0 until leg.indexOf("PublicRooms.queue(ctx, store)"), "S5 is asked first, and what waited goes in the same pass")
        val m = app("MainActivity.kt")
        val start = m.substringAfter("override fun onStart() {").substringBefore("override fun onStop() {")
        assertTrue("SyncWorker.syncNow(this)" in start && "registerDefaultNetworkCallback(online)" in start, "on coming on screen, and from then on when the network returns")
        assertEquals(1, count(m, "unregisterNetworkCallback(online)")); assertEquals(1, count(m, "override fun onAvailable(network: Network) = SyncWorker.syncNow(this@MainActivity)"))
        val up = app("AsIsUpload.kt")
        val look = up.indexOf("PublicSession.look() != null) account = PublicAccount.read(ctx)")
        assertTrue(look in 0 until up.indexOf("if (!PublicSignin.canSend(phase)) {"), "a room is told to wait only after S5 was asked")
        // the waiting page goes when the approval comes
        assertTrue("if (screen == Screen.WAITING && PublicSignin.canSend(phase)) screen = null" in app("PublicSigninClient.kt"))
    }

    @Test fun `a public copy has no Sync now and no Wi-Fi only, and a Wi-Fi choice of an earlier build holds nothing back`() {
        val m = app("MainActivity.kt")
        val group = m.indexOf("if (!BuildConfig.PUBLIC_SIGNIN) DrawerGroup(tx.app_sync, listOf(")
        assertTrue(group > 0, "the group stands behind the build's switch")
        val end = m.indexOf(")) else null,", group)
        for (row in listOf("DrawerLine(tx.common_sync_now,", "DrawerLine(tx.app_upload_wi_fi_only,")) {
            assertEquals(1, count(m, row)); assertTrue(m.indexOf(row) in group until end, "$row is in it")
        }
        val sync = app("SyncWorker.kt")
        assertTrue(Regex("""val wifiOnly = !BuildConfig\.PUBLIC_SIGNIN && context\s+\.getSharedPreferences\("capture", Context\.MODE_PRIVATE\)\s+\.getBoolean\("wifi_only", false\)""").containsMatchIn(sync))
        assertTrue("ExistingPeriodicWorkPolicy.UPDATE" in sync && "SyncWorker.schedule(this)" in m, "scheduled again at every start, so the hourly pass lets go of Wi-Fi at the first")
        assertEquals(1, count(app("TreeShell.kt"), "fun BottomBar("), "the Queue stays"); assertTrue("QueueScreen(" in m)
    }

    @Test fun `every way a Google sign-in can end without an account is said, in the state's line`() {
        val real = android("app/src/google/kotlin/com/malletcrafts/interiorestimate/GoogleIdentity.kt")
        for (w in PublicSignin.NoAccount.values()) assertTrue("GoogleResult.None(PublicSignin.NoAccount.$w)" in real, "$w")
        val state = app("PublicSigninClient.kt")
        assertTrue("fun line(tx: Tx): String? = none?.let { PublicSignin.message(it, tx) } ?: verdict?.let { PublicSignin.message(it, tx) }" in state)
        assertTrue("none = r.why" in state)
        // the sheet's answer can be lost with the screen it was for (a turned phone, an app the phone ended): said when the screen starts anew
        assertTrue("PublicAccount.asking(context, true)" in state && "if (PublicAccount.wasAsking(context)) PublicSignin.NoAccount.CLOSED else null" in state)
    }

    @Test fun `only the real Google file touches the Google libraries, and the stub has the same two functions`() {
        val libs = Regex("^import (androidx\\.credentials|com\\.google\\.android\\.libraries\\.identity|com\\.google\\.android\\.gms)", RegexOption.MULTILINE)
        val users = File("../app/src").walkTopDown().filter { it.isFile && it.extension == "kt" && libs.containsMatchIn(it.readText()) }
            .map { it.invariantSeparatorsPath.substringAfter("app/src/") }.toList()
        assertEquals(listOf("google/kotlin/com/malletcrafts/interiorestimate/GoogleIdentity.kt"), users, "one file imports them, and only a public copy compiles it")
        val idToken = "suspend fun idToken(context: Context, serverClientId: String, silent: Boolean): GoogleResult"
        val forget = "suspend fun forget(context: Context)"
        for (dir in listOf("google", "nogoogle")) {
            val s = android("app/src/$dir/kotlin/com/malletcrafts/interiorestimate/GoogleIdentity.kt")
            assertTrue(idToken in s && forget in s, "$dir/GoogleIdentity.kt has the two functions the app calls")
        }
    }

    // ---- Google Play's in-app update (22 Dec 2026, DESIGN-public-signin section 25) ------------------------

    @Test fun `the Play in-app update comes only with a public copy, the staff build has an inert stub, and no public copy may install packages`() {
        val play = Regex("^import com\\.google\\.android\\.play", RegexOption.MULTILINE)
        val users = File("../app/src").walkTopDown().filter { it.isFile && it.extension == "kt" && play.containsMatchIn(it.readText()) }
            .map { it.invariantSeparatorsPath.substringAfter("app/src/") }.toList()
        assertEquals(listOf("google/kotlin/com/malletcrafts/interiorestimate/PlayUpdate.kt"), users, "one file imports Play's update library, and only a public copy compiles it")
        val real = android("app/src/google/kotlin/com/malletcrafts/interiorestimate/PlayUpdate.kt")
        val stub = android("app/src/nogoogle/kotlin/com/malletcrafts/interiorestimate/PlayUpdate.kt")
        for ((dir, s) in listOf("google" to real, "nogoogle" to stub)) {
            assertTrue("object PlayUpdate {" in s && "fun check(a: Activity)" in s && "fun act(onStarted: () -> Unit = {})" in s,
                "$dir/PlayUpdate.kt has the two functions the app calls, declared alike")
        }
        assertTrue("val state: PlayUpdatePrompt.State get() = PlayUpdatePrompt.State.NONE" in stub, "the staff build's stub never has anything to say")
        assertFalse("com.google" in stub, "and has no Google library behind it")
        assertTrue("AppUpdateType.FLEXIBLE" in real && "IMMEDIATE" !in real, "the flexible flow only: nothing of it blocks the app")
        assertTrue(".addOnFailureListener" in real, "a copy Play did not install, or a phone without Play, is a quiet failure")
        assertTrue("m.completeUpdate()" in real, "a finished download is taken by the restart the person tapped")
        assertEquals(2, count(real, "heard(info)"), "the tap's fresh answer is taken as the one on coming on screen is, so the banner and the drawer line stay true")
        assertTrue("runCatching { m.startUpdateFlowForResult(info, AppUpdateType.FLEXIBLE, a, REQUEST) }.getOrDefault(false)" in real && count(real, "onStarted()") == 1,
            "and the caller hears of a start only when Play said its flow did start")

        // No public copy carries the right to install packages: it is :selfupdate's alone, and :selfupdate comes
        // only with -PwithSelfUpdate, which neither Play build has (the workflow test above).
        val right = "<uses-permission android:name=\"android.permission.REQUEST_INSTALL_PACKAGES\""
        assertEquals(listOf("selfupdate"), listOf("app", "camera", "selfupdate").filter { right in android("$it/src/main/AndroidManifest.xml") }, "one manifest asks for it")
        val only = "if (providers.gradleProperty(\"withSelfUpdate\").isPresent) {"
        assertTrue("$only include(\":selfupdate\") }" in android("settings.gradle.kts").replace(Regex("\\s+"), " "), ":selfupdate is a module only with -PwithSelfUpdate")
        assertTrue("$only implementation(project(\":selfupdate\")) }" in gradleFlat(), "and :app takes it only then")
    }

    @Test fun `Play is asked when a public copy comes on screen, and its prompt stands in the drawer and at the top of the tree only`() {
        val m = app("MainActivity.kt")
        assertEquals(1, count(m, "PlayUpdate.check(this)"), "Play is asked in one place")
        val start = m.indexOf("override fun onStart()")
        val gate = m.indexOf("if (BuildConfig.PUBLIC_SIGNIN) {", start)
        assertTrue(start in 0 until gate && m.indexOf("PlayUpdate.check(this)") in gate until m.indexOf("}", gate), "when the app comes on screen, in a public copy only")
        assertTrue("playUpdate = if (BuildConfig.PUBLIC_SIGNIN) PlayUpdatePrompt.drawerLabel(PlayUpdate.state, tx) else null," in m, "the drawer line of a public copy says what Play said")
        assertTrue("onUpdate = if (BuildConfig.PUBLIC_SIGNIN) { { PlayUpdate.act() } } else startUpdate," in m, "one tap on it is Play's flow there; the staff build keeps its own updater")
        assertTrue("playUpdate?.let { DrawerLine(it, icon = R.drawable.ic_mcft_cloud, onClick = onUpdate) }," in m, "the line stands where the staff build's update line stands")
        assertEquals(1, count(m, "PlayUpdateBanner()"), "the prompt is drawn in one place")
        assertTrue(m.indexOf("SigninBanner(pub)") in 0 until m.indexOf("if (client == null && proj == null) PlayUpdateBanner()"),
            "choice 5: under the sign-in banner and at the top of the tree only (Amit, 21 Sep 2026: an update is not a client / project thing)")
        val ui = app("PublicSigninUi.kt")
        assertTrue("private var updatePutAway by mutableStateOf(emptySet<PlayUpdatePrompt.State>())" in ui, "what was put away is kept in memory: once per app start, and again after the next start")
        assertTrue("if (!PlayUpdatePrompt.banner(s, updatePutAway)) return" in ui, "whether the prompt is still due is :pano's rule (PlayUpdatePromptTest)")
        assertTrue("PlayUpdate.act(onStarted = { updatePutAway = updatePutAway + PlayUpdatePrompt.State.AVAILABLE })" in ui && count(ui, "updatePutAway = updatePutAway + ") == 2,
            "a line is put away by Not now, or the Update one once Play's flow has started -- never by a tap that started nothing")
    }

    @Test fun `the queue header says how much is waiting and never Wi-Fi only, because a send goes on any connection`() {
        val h = app("HomeScreens.kt")
        assertTrue("fun QueueScreen(waiting: List<QueueRow>, sent: List<QueueRow>) {" in h, "the Queue page is not told about the Wi-Fi switch")
        assertFalse("tx.app_wi_fi_only" in h, "section 25, choice 9: it never says Wi-Fi only over a send that goes on mobile data too")
        val unmetered = File("../app/src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" && "NetworkType.UNMETERED" in it.readText() }.map { it.name }.toList()
        assertEquals(listOf("SyncWorker.kt"), unmetered, "one file keeps a job to Wi-Fi")
        val sync = app("SyncWorker.kt")
        assertTrue(count(sync, "NetworkType.UNMETERED") == 1 && "if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED" in sync,
            "and there the switch holds the hourly background pass alone -- an upload and a Sync run on any connection; if that changes, the header changes with it")
    }

    @Test fun `the launcher label, the file provider and the backups follow the identity`() {
        val mf = android("app/src/main/AndroidManifest.xml")
        assertTrue("android:label=\"\${appLabel}\"" in mf, "the launcher label is the build's")
        assertTrue("android:authorities=\"\${applicationId}.fileprovider\"" in mf, "choice 4: the provider's authority follows the application id")
        assertTrue("val FILE_AUTHORITY: String = BuildConfig.APPLICATION_ID + \".fileprovider\"" in app("AppIdentity.kt"), "and so does the one place the code spells it")
        val spelled = File("../app/src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" && it.name != "AppIdentity.kt" && "fileprovider" in it.readText() }.map { it.name }.toList()
        assertEquals(emptyList<String>(), spelled, "no other file spells the authority")
        assertEquals(1, count(android("app/src/main/res/xml/backup_rules.xml"), "public_signin.xml"), "the sign-in prefs stay out of the backup")
        assertEquals(2, count(android("app/src/main/res/xml/data_extraction_rules.xml"), "public_signin.xml"), "and out of the cloud backup and the device transfer both")
    }
}

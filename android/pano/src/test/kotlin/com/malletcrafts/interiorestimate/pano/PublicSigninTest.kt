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
 * own and talks to stage only, that CI builds it as an artifact and never publishes it, that no Google client id is
 * committed, and that the whole sign-in stays behind one switch. Invented data only.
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
        for (lib in listOf("androidx.credentials:credentials:", "androidx.credentials:credentials-play-services-auth:", "com.google.android.libraries.identity.googleid:googleid:")) {
            assertEquals(1, count(g, lib), "$lib is declared once")
            assertEquals(1, count(blocks[0], lib), "$lib comes with a public copy only")
        }
        val idShaped = Regex("\\d{6,}-[a-z0-9]{20,}\\.apps\\.googleusercontent\\.com")
        val files = File("../app/src").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "kts", "xml", "yml", "json", "md", "tsv") }.toList() +
            File("../app/build.gradle.kts") + File("../../.github/workflows/android-app.yml")
        assertTrue(files.size > 20, "the walk found the sources (${files.size})")
        assertEquals(emptyList<String>(), files.filter { idShaped.containsMatchIn(it.readText()) }.map { it.name }, "a client id shaped string is never committed")
    }

    @Test fun `CI builds the stage copy as an artifact only, in a job of its own, and the Play build keeps its id`() {
        val y = workflow()
        val cut = y.indexOf("\n  stage:")
        assertTrue(cut > 0, "the stage copy is a top-level job of its own")
        assertTrue(y.indexOf("\n  apk:") in 0 until cut, "the apk job comes first")
        val apk = y.substring(0, cut)
        val stage = y.substring(cut)
        assertTrue("-PappEnv=stage" in stage && "assembleDebug" in stage, "the stage job assembles the stage identity as a debug APK")
        assertTrue("actions/upload-artifact@v4" in stage, "its only way out is an Actions artifact")
        val never = listOf("assembleRelease", "bundle", "gh release", "android-latest", "upload-google-play", "PLAY_SERVICE_ACCOUNT_JSON", "googleapis.com",
            "MCFT_GDRIVE_SA_JSON", "contents: write", "-PwithSelfUpdate", "-PappEnv=prod", "ANDROID_KEYSTORE", "MCFT_RELEASE_KEYSTORE")
        assertEquals(emptyList<String>(), never.filter { it in stage }, "the stage job holds no release, no AAB, no Play step, no OTA channel and no signing key")
        val secrets = Regex("secrets\\.([A-Z0-9_]+)").findAll(stage).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("GOOGLE_WEB_CLIENT_ID"), secrets, "the one secret the stage job reads is the web client id")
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

    @Test fun `the client calls the two routes with the token as a bearer and keeps no token`() {
        val c = app("PublicSigninClient.kt")
        assertEquals(setOf("/api/public/signin", "/api/public/me"), Regex("\"(/api/[^\"]*)\"").findAll(c).map { it.groupValues[1] }.toSet(), "the only two routes this slice calls")
        assertTrue("BuildConfig.WEB_URL" in c, "the address is the build's one constant")
        assertTrue("\"Bearer \$idToken\"" in c, "the token goes out as a bearer header and nowhere else")
        assertTrue("private const val PREFS = \"public_signin\"" in c, "the phone's file for it")
        val kept = Regex("put(?:String|Boolean|Long|Int)\\(\"([^\"]*)\"").findAll(c).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("welcomed", "email", "status", "requested_at"), kept, "what the phone keeps")
        assertFalse(kept.any { "token" in it.lowercase() }, "no token is kept")
        assertFalse(c.lines().any { "Log." in it && "idToken" in it }, "no token is logged")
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

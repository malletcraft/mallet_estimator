package com.malletcrafts.interiorestimate

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * THE TWO CALLS A GOOGLE ACCOUNT MAKES TO S5 QUOTE (port 63, the public sign-in STAGE slice, 19 Dec 2026;
 * android/docs/port63/DESIGN-public-signin.md). One Google ID token goes out as `Authorization: Bearer`, to one of
 * `POST /api/public/signin` (ask MCFT for sync; S5 records the account as pending, once) or `GET /api/public/me`
 * (read the status; writes nothing). What each answer means is :pano's ([PublicSignin.verdict]); this makes the call.
 *
 * The token is the only secret here and it is NEVER kept or logged: it is fetched from the phone's Google account
 * for one call and dropped. Nothing else of a room, a photo or a project goes to these two routes.
 *
 * Blocking work runs on the IO dispatcher; never throws (a failed call is [PublicSignin.Verdict.Offline]).
 */
object PublicApi {

    private const val TAG = "PublicApi"

    suspend fun signin(idToken: String): PublicSignin.Verdict = call("POST", "/api/public/signin", idToken)

    suspend fun me(idToken: String): PublicSignin.Verdict = call("GET", "/api/public/me", idToken)

    private suspend fun call(method: String, path: String, idToken: String): PublicSignin.Verdict = withContext(Dispatchers.IO) {
        try {
            val url = BuildConfig.WEB_URL.trimEnd('/') + path
            val a = AsIsUpload.exchange(method, url, "Bearer $idToken", null, null) // text:value the HTTP scheme, a wire value
            PublicSignin.verdict(JsonRead, a.code, runCatching { JSONObject(a.body) }.getOrNull())
        } catch (e: Exception) {
            // the message of a failed call, never the token (it travels in a header, not in the URL)
            Log.w(TAG, "S5 did not answer: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
            PublicSignin.Verdict.Offline
        }
    }
}

/**
 * WHAT THIS PHONE REMEMBERS OF ITS GOOGLE ACCOUNT, in its own file (`public_signin`, left out of every backup):
 * whether the welcome page was seen, the e-mail, the status S5 last gave, and when this phone first saw it pending.
 * NO token is ever stored: the one Google gave is held in memory only (PublicToken) and serves the sends that follow;
 * Google is asked again, silently and through the screen, only when none is held or S5 refuses it (401).
 */
data class PublicAccount(
    val welcomed: Boolean = false,
    val email: String = "",
    val status: PublicSignin.Status? = null,
    val requestedAt: Long? = null,
) {
    val signedIn: Boolean get() = email.isNotBlank()

    companion object {
        private const val PREFS = "public_signin"

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun read(context: Context): PublicAccount {
            val p = prefs(context)
            return PublicAccount(
                welcomed = p.getBoolean("welcomed", false),
                email = p.getString("email", "") ?: "",
                status = PublicSignin.Status.of(p.getString("status", null)),
                requestedAt = if (p.contains("requested_at")) p.getLong("requested_at", 0L) else null,
            )
        }

        fun write(context: Context, a: PublicAccount) {
            val status = a.status
            val at = a.requestedAt
            val e = prefs(context).edit()
            e.putBoolean("welcomed", a.welcomed)
            e.putString("email", a.email)
            if (status != null) e.putString("status", status.wire) else e.remove("status")
            if (at != null) e.putLong("requested_at", at) else e.remove("requested_at")
            e.apply()
        }

        /** Tells [l] of every [write], whoever made it. The store holds a listener weakly: the caller keeps it. */
        fun watch(context: Context, l: SharedPreferences.OnSharedPreferenceChangeListener) =
            prefs(context).registerOnSharedPreferenceChangeListener(l)
    }
}

/**
 * THE SIGN-IN, AS THE SCREENS SEE IT (P1-P5 of docs/s2-proposals/2026-12-19-public-release/): which page stands over
 * the app ([screen], null = none), what the phone knows of the account ([account], [phase]), and the one thing
 * running ([busy]). The rules are :pano's (PublicSignin); this holds the state and calls Google and S5.
 *
 *  - "Continue with Google" ([signIn]) only learns WHO the person is, from Google, on the phone: no call to S5, so S5
 *    hears nothing of anyone who has not asked.
 *  - "Send to MCFT" ([ask]) posts `signin` once; "Check again" ([check]) reads `me`. The page that follows is
 *    S5's word: pending → waiting, declined / removed (or a full house) → the calm closed page, approved → none.
 *  - A call that gave no status ([PublicSignin.Verdict.Offline], 503, 401 …) changes nothing but the line under the
 *    button ([line]); the app, the export and Share never wait on any of it.
 *
 * The operations run from the UI's scope and are guarded against a second tap while one is running.
 */
class PublicSigninState(private val context: Context) {

    /** The full pages: the welcome page (P1), the waiting page (P3) and the closed page (P5). */
    enum class Screen { WELCOME, WAITING, CLOSED }

    var account by mutableStateOf(PublicAccount.read(context))
        private set

    // The upload job writes the status S5 gave a send (its 403: pending, declined, removed) to the same store:
    // read again here, so that the banner never goes on saying sync is open for an account S5 has closed.
    private val stored = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> account = PublicAccount.read(context) }

    init {
        PublicAccount.watch(context, stored)
    }

    /** The page over the app now; the welcome page until the person has chosen once. */
    var screen by mutableStateOf<Screen?>(if (account.welcomed) null else Screen.WELCOME)
        private set

    var busy by mutableStateOf(false)
        private set

    private var verdict by mutableStateOf<PublicSignin.Verdict?>(null)
    private var unavailable by mutableStateOf(false)

    val phase: PublicSignin.Phase get() = PublicSignin.phase(account.signedIn, account.status)

    /** The line under a button when the last call or the Google account gave no answer; null when there is nothing to say. */
    fun line(tx: Tx): String? = if (unavailable) tx.signin_err_unavailable else verdict?.let { PublicSignin.message(it, tx) }

    private fun save(a: PublicAccount) {
        account = a
        PublicAccount.write(context, a)
    }

    /**
     * A Google ID token from the phone's Google account: [silentFirst] tries the account this app was already
     * signed in with, without a page; the chooser opens only when that finds none, or when the person tapped
     * "Continue with Google". Null when the person cancelled, or when Google gave nothing ([unavailable]).
     */
    private suspend fun token(silentFirst: Boolean): GoogleResult.Token? {
        unavailable = false
        val id = BuildConfig.GOOGLE_WEB_CLIENT_ID
        val first: GoogleResult? = if (silentFirst) GoogleIdentity.idToken(context, id, silent = true) else null
        val r: GoogleResult =
            if (first == null || first === GoogleResult.Unavailable) GoogleIdentity.idToken(context, id, silent = false) else first
        return when (r) {
            // Kept in memory for the sends that follow (PublicToken): a send asks Google itself only silently.
            is GoogleResult.Token -> r.also { PublicToken.hold(it.idToken) }
            GoogleResult.Cancelled -> null
            GoogleResult.Unavailable -> {
                unavailable = true
                null
            }
        }
    }

    /** "Continue with Google": learns the account, asks S5 nothing. The same e-mail keeps the status this phone knows. */
    suspend fun signIn() {
        if (busy) return
        busy = true
        try {
            val t = token(silentFirst = false) ?: return
            val same = account.email.equals(t.email, ignoreCase = true)
            verdict = null
            save(PublicAccount(
                welcomed = true,
                email = t.email,
                status = if (same) account.status else null,
                requestedAt = if (same) account.requestedAt else null,
            ))
            screen = null
        } finally {
            busy = false
        }
    }

    /** "Send to MCFT": asks S5 for sync, once; S5 answers with the account's status. */
    suspend fun ask() = talk { PublicApi.signin(it) }

    /** "Check again": reads the status S5 holds; writes nothing there. */
    suspend fun check() = talk { PublicApi.me(it) }

    private suspend fun talk(call: suspend (String) -> PublicSignin.Verdict) {
        if (busy) return
        busy = true
        try {
            val t = token(silentFirst = true) ?: return
            apply(call(t.idToken), t)
        } finally {
            busy = false
        }
    }

    /** What S5 said, kept; and, when it gave a status, the page that status calls for. */
    private fun apply(v: PublicSignin.Verdict, t: GoogleResult.Token) {
        verdict = v
        val same = account.email.equals(t.email, ignoreCase = true)
        val before = if (same) account.status else null
        val after = PublicSignin.next(before, v)
        val said = (v as? PublicSignin.Verdict.Answered)?.me?.email ?: ""
        save(PublicAccount(
            welcomed = true,
            email = said.ifBlank { t.email },
            status = after,
            requestedAt = PublicSignin.requestedAt(if (same) account.requestedAt else null, before, after, System.currentTimeMillis()),
        ))
        if (v is PublicSignin.Verdict.Answered || v === PublicSignin.Verdict.Full) {
            screen = when (PublicSignin.phase(true, after)) {
                PublicSignin.Phase.PENDING -> Screen.WAITING
                PublicSignin.Phase.CLOSED -> Screen.CLOSED
                else -> null
            }
        }
        // Approved, with a token just given: the rooms that were waiting on either go out now.
        if (PublicSignin.canSend(phase)) SyncWorker.syncNow(context)
    }

    /** "Use without signing in": the welcome page is not shown again at the start; the app is whole without it. */
    fun skip() {
        if (!account.welcomed) save(account.copy(welcomed = true))
        screen = null
    }

    /** "Sign out": Google forgets this app's account on the phone, and so does the phone. No room is touched. */
    suspend fun signOut() {
        GoogleIdentity.forget(context)
        PublicToken.forget()
        save(PublicAccount(welcomed = true))
        verdict = null
        unavailable = false
        screen = null
    }

    fun open(s: Screen) {
        verdict = null
        unavailable = false
        screen = s
    }

    fun close() {
        screen = null
    }
}

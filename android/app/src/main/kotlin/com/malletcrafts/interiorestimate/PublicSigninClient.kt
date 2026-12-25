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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * THE THREE CALLS A GOOGLE ACCOUNT MAKES TO S5 QUOTE (port 63, the public sign-in STAGE slice, 19 Dec 2026, and the
 * session of 24 Dec; android/docs/port63/DESIGN-public-signin.md): `POST /api/public/signin` (ask MCFT for sync; S5
 * records the account as pending, once, and answers its own session), `GET /api/public/me` (read the status; writes
 * nothing of the account) and `POST /api/public/signout` (end that session). What each answer means is :pano's
 * ([PublicSignin.verdict]); this makes the call.
 *
 * What goes out is one `Authorization: Bearer` and nothing else: Google's ID token to `signin`, which is NEVER kept or
 * logged, and S5's session ([PublicSession]) to the other two -- or Google's token to `me`, where there is no session.
 *
 * Blocking work runs on the IO dispatcher; never throws (a failed call is [PublicSignin.Verdict.Offline]).
 */
object PublicApi {

    private const val TAG = "PublicApi"

    suspend fun signin(idToken: String): PublicSignin.Verdict = call("POST", "/api/public/signin", idToken)

    suspend fun me(credential: String): PublicSignin.Verdict = call("GET", "/api/public/me", credential)

    /** The session is gone from the phone whatever S5 answers; one it is never told about ends 90 days after its last use. */
    suspend fun signout(session: String) {
        call("POST", "/api/public/signout", session)
    }

    private suspend fun call(method: String, path: String, credential: String): PublicSignin.Verdict = withContext(Dispatchers.IO) {
        try {
            val url = BuildConfig.WEB_URL.trimEnd('/') + path
            val a = AsIsUpload.exchange(method, url, "Bearer $credential", null, null) // text:value the HTTP scheme, a wire value
            PublicSignin.verdict(JsonRead, a.code, runCatching { JSONObject(a.body) }.getOrNull())
        } catch (e: Exception) {
            // the message of a failed call, never what it carried (that travels in a header, not in the URL)
            Log.w(TAG, "S5 did not answer: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
            PublicSignin.Verdict.Offline
        }
    }
}

/**
 * WHAT THIS PHONE REMEMBERS OF ITS GOOGLE ACCOUNT, in its own file (`public_signin`, left out of every backup):
 * whether the welcome page was seen, the e-mail, the status S5 last gave, and when this phone first saw it pending.
 * S5's session lies in the same file and is PublicSession's alone to read and write. Google's own token is never
 * stored: it is held in memory only (PublicToken), and Google is asked again only when S5 ends the session (401).
 */
data class PublicAccount(
    val welcomed: Boolean = false,
    val email: String = "",
    val status: PublicSignin.Status? = null,
    val requestedAt: Long? = null,
    /** Which account it is (PublicSignin.account). Null until Google has named it to this build, for one signed in under an earlier build. */
    val who: String? = null,
) {
    val signedIn: Boolean get() = email.isNotBlank()

    /** What its rooms are kept under on this phone, the one to note first; none when nobody is signed in. */
    val marks: List<String> get() = PublicSignin.marks(who, email)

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
                who = p.getString("who", null),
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
            if (a.who != null) e.putString("who", a.who) else e.remove("who")
            e.apply()
        }

        /**
         * GOOGLE HAS NAMED THE ACCOUNT, by its [email] and by its own id ([who], PublicSignin.account): it is this phone's
         * from here on, whatever S5 answers next (PublicToken.hold). The one that is held keeps its status, under a new
         * e-mail too; another one starts with none -- and with no delete at MCFT still waiting (PublicRooms.keepAll).
         */
        fun named(context: Context, email: String, who: String?) {
            val was = read(context)
            val same = if (who != null && was.who != null) who == was.who else was.email.equals(email, ignoreCase = true)
            // no delete at MCFT that the account before it asked for, or that a backup carried to this phone, waits under this one
            if (!same) PublicRooms.keepAll(context)
            write(context, (if (same) was else PublicAccount()).copy(welcomed = true, email = email, who = who))
        }

        /**
         * S5's answer [v] to a call made for the account [who] (PublicToken.whose), kept: its status, its e-mail as S5 has
         * it, and when this phone first saw it pending. An answer that gave no status changes nothing (PublicSignin.next).
         * False, and nothing is kept, where another account is signed in by now.
         */
        fun heard(context: Context, v: PublicSignin.Verdict, who: String?): Boolean {
            val was = read(context)
            if (who == null || who != was.who) return false
            val after = PublicSignin.next(was.status, v)
            val said = (v as? PublicSignin.Verdict.Answered)?.me?.email ?: ""
            write(context, was.copy(email = said.ifBlank { was.email }, status = after,
                requestedAt = PublicSignin.requestedAt(was.requestedAt, was.status, after, System.currentTimeMillis())))
            return true
        }

        /** Set while Google's own sheet is open, and found still set when the screen starts anew: the sheet's answer was lost with the old one. */
        fun asking(context: Context, on: Boolean) = prefs(context).edit().putBoolean("asking", on).apply()

        fun wasAsking(context: Context): Boolean = prefs(context).getBoolean("asking", false)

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
 *  - "Continue with Google" ([signIn]) learns WHO the person is, from Google, on the phone. S5 is then asked what it
 *    holds of the account, which writes nothing there: one it knows already -- the app was installed again -- is
 *    signed in for good by that one tap, and one it does not know is put on no list.
 *  - "Send to MCFT" ([ask]) posts `signin`: S5 records the request, once. "Check again" and "Sign in again to send"
 *    ([check]) read what S5 says. The page that follows is S5's word: pending → waiting, declined / removed (or a full
 *    house) → the calm closed page, approved → none.
 *  - A call that gave no status ([PublicSignin.Verdict.Offline], 503, 401 …), and a Google sign-in that gave no
 *    account, change nothing but the line under the button ([line]); the app, the export and Share never wait on it.
 *
 * The operations run from the UI's scope and are guarded against a second tap while one is running. "Sign out" waits for
 * none of them: what is still on its way then ends where it is (PublicSession.turn) -- its answer is not kept, Google is
 * not asked, and no session is begun.
 */
class PublicSigninState(private val context: Context) {

    /** The full pages: the welcome page (P1), the waiting page (P3) and the closed page (P5). */
    enum class Screen { WELCOME, WAITING, CLOSED }

    var account by mutableStateOf(PublicAccount.read(context))
        private set

    /** The page over the app now; the welcome page until the person has chosen once. */
    var screen by mutableStateOf<Screen?>(if (account.welcomed) null else Screen.WELCOME)
        private set

    var busy by mutableStateOf(false)
        private set

    private var verdict by mutableStateOf<PublicSignin.Verdict?>(null)

    /** Why Google's sign-in last gave no account; also said when its sheet was open and the screen it would have answered is gone. */
    private var none by mutableStateOf(if (PublicAccount.wasAsking(context)) PublicSignin.NoAccount.CLOSED else null)

    // The upload job, and the quiet look (PublicSession.look), write what S5 says of the account to the same store:
    // read again here, so that the banner follows it -- a removal, and an approval, which also ends the waiting page.
    private val stored = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        account = PublicAccount.read(context)
        if (screen == Screen.WAITING && PublicSignin.canSend(phase)) screen = null
    }

    init {
        PublicAccount.asking(context, false)
        PublicAccount.watch(context, stored)
    }

    val phase: PublicSignin.Phase get() = PublicSignin.phase(account.signedIn, account.status)

    /** The line under a button when the last call or the Google account gave no answer; null when there is nothing to say. */
    fun line(tx: Tx): String? = none?.let { PublicSignin.message(it, tx) } ?: verdict?.let { PublicSignin.message(it, tx) }

    private fun save(a: PublicAccount) {
        account = a
        PublicAccount.write(context, a)
    }

    private suspend fun once(what: suspend () -> Unit) {
        if (busy) return
        busy = true
        try {
            what()
        } finally {
            busy = false
        }
    }

    /**
     * A Google ID token from the phone's Google account: [silentFirst] tries the account this app was already
     * signed in with, without a page; the chooser opens only when that finds none, or when the person tapped
     * "Continue with Google". Null when Google gave no account, and [line] then says why -- or when the person signed out
     * since [at].
     */
    private suspend fun token(silentFirst: Boolean, at: Int): GoogleResult.Token? {
        if (PublicSession.turn() != at) return null
        none = null
        val id = BuildConfig.GOOGLE_WEB_CLIENT_ID
        val first: GoogleResult? = if (silentFirst) GoogleIdentity.idToken(context, id, silent = true) else null
        val r: GoogleResult = if (first == null || (first is GoogleResult.None && first.why != PublicSignin.NoAccount.CLOSED)) {
            PublicAccount.asking(context, true)
            GoogleIdentity.idToken(context, id, silent = false).also { PublicAccount.asking(context, false) }
        } else first
        if (PublicSession.turn() != at) return null
        return when (r) {
            // Kept in memory (PublicToken), its account with it: it begins S5's session, and stands in for it with an S5 that gives none.
            is GoogleResult.Token -> r.takeIf { PublicToken.hold(context, it, at) }
            is GoogleResult.None -> {
                none = r.why
                null
            }
        }
    }

    /** "Continue with Google": learns the account (PublicAccount.named), and asks MCFT nothing. */
    suspend fun signIn() = once {
        val at = PublicSession.turn()
        val t = token(silentFirst = false, at) ?: return@once
        verdict = null
        account = PublicAccount.read(context)
        RoomsBack.signedIn(context)
        screen = null
        // An account S5 knows already is signed in now, by this one tap; one it does not is on nobody's list until "Send to MCFT".
        val v = PublicApi.me(t.idToken)
        if (v is PublicSignin.Verdict.Answered && PublicSignin.known(v.me.status)) heard(PublicSession.begin(t.idToken, at), at)
    }

    /** "Send to MCFT": asks S5 for sync, once; S5 answers with the account's status. */
    suspend fun ask() = talk()

    /** "Check again", and "Sign in again to send": reads the status S5 holds. */
    suspend fun check() = talk()

    /**
     * What this phone holds is asked with first: S5's session reads the status, Google's own token begins a session.
     * Only when S5 refuses it, or nothing is held, is Google asked -- silently, then with its sheet, for this is a
     * tap -- and S5 once more.
     */
    private suspend fun talk() = once {
        val at = PublicSession.turn()
        val session = PublicSession.held
        var v: PublicSignin.Verdict? =
            if (session != null) PublicToken.whose(session).let { who -> PublicApi.me(session).also { PublicSession.heard(context, it, who, at) } }
            else PublicToken.google()?.let { PublicSession.begin(it, at) }
        if (v == null || v === PublicSignin.Verdict.SignInAgain) {
            session?.let { PublicSession.drop(it) }
            val t = token(silentFirst = true, at) ?: return@once
            v = PublicSession.begin(t.idToken, at)
        }
        heard(v, at)
    }

    /** What S5 said (it is kept already); and, when it gave a status, the page that status calls for. Nothing, where the person signed out since [at]. */
    private fun heard(v: PublicSignin.Verdict, at: Int) {
        if (PublicSession.turn() != at) return
        verdict = v
        account = PublicAccount.read(context)
        if (v === PublicSignin.Verdict.Full) save(account.copy(status = PublicSignin.next(account.status, v)))
        if (v is PublicSignin.Verdict.Answered || v === PublicSignin.Verdict.Full) {
            screen = when (phase) {
                PublicSignin.Phase.PENDING -> Screen.WAITING
                PublicSignin.Phase.CLOSED -> Screen.CLOSED
                else -> null
            }
        }
        // Approved, with a session just given: the rooms that were waiting on either go out now.
        if (PublicSignin.canSend(phase)) SyncWorker.syncNow(context)
    }

    /** "Use without signing in": the welcome page is not shown again at the start; the app is whole without it. */
    fun skip() {
        if (!account.welcomed) save(account.copy(welcomed = true))
        none = null
        screen = null
    }

    /**
     * "Sign out": the phone forgets S5's session and its Google account at once, Google forgets this app's sign-in, and
     * S5 is told to end the session, whatever it answers. No room is touched -- but a capture that was to be deleted here and at
     * MCFT, and that MCFT has not answered for, stays: that delete is taken back first (PublicRooms.keepAll).
     */
    suspend fun signOut() {
        // A SIGN-OUT THAT WAS TAPPED IS DONE: the page it was tapped on may close while the deletes are taken back (S5's answer
        // to "Check again" arriving, a Back press), and its scope ending must not leave the person signed in.
        withContext(NonCancellable) {
            withContext(Dispatchers.IO) { PublicRooms.keepAll(context) }
            val session = PublicSession.forget()
            PublicToken.forget()
            RoomsBack.forget(context)
            save(PublicAccount(welcomed = true))
            verdict = null
            none = null
            screen = null
            GoogleIdentity.forget(context)
            if (session != null) PublicApi.signout(session)
        }
    }

    fun open(s: Screen) {
        verdict = null
        none = null
        screen = s
    }

    fun close() {
        screen = null
    }
}

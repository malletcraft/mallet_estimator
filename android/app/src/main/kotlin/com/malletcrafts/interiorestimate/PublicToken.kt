package com.malletcrafts.interiorestimate

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.malletcrafts.interiorestimate.pano.PublicSignin
import java.io.IOException
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * THE PUBLIC COPY: what a call to S5 carries (S5 QUOTE's `docs/public-send.md`, "Every request"): S5's own session
 * ([PublicSession]), which is kept, and before there is one -- or with an S5 that gives none -- Google's ID token,
 * which is NOT: it is held IN MEMORY ONLY, never written anywhere and never put in a log line, and lives about an hour.
 *
 * A BACKGROUND JOB CANNOT ASK GOOGLE BY ITSELF. Google's sign-in sheet is drawn over an Activity
 * ([GoogleIdentity.idToken]); asked from the upload job's own context it may open nothing and never answer.
 * So a fresh token is asked for only through the Activity on screen ([attach], [detach]), silently — the account
 * this app was already signed in with, never the chooser page. With no Activity on screen the send waits for the
 * app to be opened; and when one silent ask gives nothing, [signInAgain] turns on and NOTHING asks again until
 * the person taps the banner's sign-in-again pill — one ask, never a loop.
 */
internal object PublicToken {
    /** How long one silent ask may take: a sheet nobody answers must not hold the upload queue. */
    private const val ASK_MS = 60_000L

    @Volatile private var held: String? = null
    @Volatile private var activity: WeakReference<Activity>? = null

    /** One sign-in at a time: two calls refused together are both answered by the one new session. */
    private val ONE = Mutex()

    /** True once a silent ask gave nothing, or S5 refused a token Google had just given: the banner asks for a tap. */
    var signInAgain by mutableStateOf(false)
        private set

    /** The Activity came on screen: a fresh token can be asked for through it. */
    fun attach(a: Activity) {
        activity = WeakReference(a)
    }

    /** The Activity left the screen: nothing is asked of Google until one is back. */
    fun detach(a: Activity) {
        if (activity?.get() === a) activity = null
    }

    /** What a call carries now: S5's session, else the Google token held; null when there is neither. S5's 401 says when it is over. */
    fun current(): String? = PublicSession.held ?: held

    /** Google's own token alone, which is what begins a session; null when none is held. */
    fun google(): String? = held

    /**
     * WHICH ACCOUNT [credential] IS FOR (PublicSignin.account), as S5 reads it: the one whose sign-in began the session, or the
     * one Google's token names -- never what this phone says of itself by now. A room goes to its own account's project alone,
     * so this is what a job asks before it sends one. Null for one that is no longer held.
     */
    fun whose(credential: String): String? = PublicSession.whose(credential) ?: PublicSignin.account(credential)

    /**
     * A TOKEN GOOGLE JUST GAVE, on a tap or silently, is held together with its account: this phone is signed in with that one
     * from here on (PublicAccount.named), before anything is asked with the token, and the session of another one goes. False,
     * and nothing is held, when the person has signed out since [at] (PublicSession.turn).
     */
    fun hold(context: Context, token: GoogleResult.Token, at: Int): Boolean = PublicSession.during(at) {
        val who = PublicSignin.account(token.idToken)
        PublicSession.held?.let { if (PublicSession.whose(it) != who) PublicSession.drop(it) }
        PublicAccount.named(context, token.email, who)
        held = token.idToken
        signInAgain = false
    } != null

    /** Sign out: nothing is held and nothing is owed. */
    fun forget() {
        held = null
        signInAgain = false
    }

    /**
     * S5 answered 401 to the send's last try. When something is still held it was given a moment ago, so asking Google
     * again would change nothing: it is dropped and the person is asked to sign in again. When nothing is held the
     * fresh token could not be asked for (no Activity on screen), and the send simply waits for the app.
     */
    fun refused() {
        current()?.let { PublicSession.drop(it) } ?: return
        held = null
        signInAgain = true
    }

    /** Whether a send can go now: something is held, or the app is on screen and a silent ask is still allowed. */
    val ready: Boolean get() = current() != null || (activity?.get() != null && !signInAgain)

    /**
     * A NEW CREDENTIAL IN PLACE OF [refused], the one S5 answered 401 to (null: none was held). The refused one is
     * dropped; Google is asked silently through the Activity on screen; and S5 begins a session with its answer
     * (PublicSession.begin), which says what the account's status is now -- a removed account gets a session too, and
     * the next call's 403 says so, so nothing goes round. Null when no Activity is on screen, when the person must sign
     * in again, or when Google gave nothing, gave another account than the one this phone is signed in with, or did
     * not answer in [ASK_MS]. S5 not answering the sign-in is a failed call like any other: it throws, and is tried later.
     */
    suspend fun fresh(refused: String? = null): String? {
        ONE.withLock {
            current()?.takeIf { it != refused }?.let { return it }   // another call has signed in meanwhile
            if (refused != null) PublicSession.drop(refused)
            held = null
            val a = activity?.get() ?: return null
            if (signInAgain) return null
            val at = PublicSession.turn()
            val r = withTimeoutOrNull(ASK_MS) {
                withContext(Dispatchers.Main) { GoogleIdentity.idToken(a, BuildConfig.GOOGLE_WEB_CLIENT_ID, silent = true) }
            }
            val token = (r as? GoogleResult.Token)
                ?.takeIf { it.email.equals(PublicAccount.read(a).email, ignoreCase = true) }
            if (token == null) {
                signInAgain = true
                return null
            }
            if (!hold(a, token, at)) return null
            return when (PublicSession.begin(token.idToken, at)) {
                is PublicSignin.Verdict.Answered -> current()
                PublicSignin.Verdict.SignInAgain -> {
                    refused()
                    null
                }
                else -> throw IOException("S5 did not answer the sign-in") // text:value a failed call's note, tried again later
            }
        }
    }
}

package com.malletcrafts.interiorestimate

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * THE PUBLIC COPY: the Google ID token a send carries (S5 QUOTE's `docs/public-send.md`, "Every request").
 *
 * It is kept IN MEMORY ONLY, never written anywhere and never put in a log line: Google's token lives about an
 * hour, so one that outlived the app's process would be refused anyway.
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

    /** The token held now; null when there is none. It may be past its hour — S5's 401 says so. */
    fun current(): String? = held

    /** A token Google just gave, on a tap or silently. */
    fun hold(token: String) {
        held = token
        signInAgain = false
    }

    /** Sign out: nothing is held and nothing is owed. */
    fun forget() {
        held = null
        signInAgain = false
    }

    /**
     * S5 answered 401 to the send's last try. When a token is still held it was a FRESH one, so asking Google
     * again would change nothing: it is dropped and the person is asked to sign in again. When none is held the
     * fresh token could not be asked for (no Activity on screen), and the send simply waits for the app.
     */
    fun refused() {
        if (held != null) {
            held = null
            signInAgain = true
        }
    }

    /** Whether a send can have a token now: one is held, or the app is on screen and a silent ask is still allowed. */
    val ready: Boolean get() = held != null || (activity?.get() != null && !signInAgain)

    /**
     * A FRESH token, asked of Google silently through the Activity on screen; the one held is dropped first.
     * Null when no Activity is on screen, when the person must sign in again, or when Google gave nothing, gave
     * another account than the one this phone is signed in with, or did not answer in [ASK_MS].
     */
    suspend fun fresh(): String? {
        held = null
        val a = activity?.get() ?: return null
        if (signInAgain) return null
        val r = withTimeoutOrNull(ASK_MS) {
            withContext(Dispatchers.Main) { GoogleIdentity.idToken(a, BuildConfig.GOOGLE_WEB_CLIENT_ID, silent = true) }
        }
        val token = (r as? GoogleResult.Token)
            ?.takeIf { it.email.equals(PublicAccount.read(a).email, ignoreCase = true) }
            ?.idToken
        if (token == null) signInAgain = true else hold(token)
        return token
    }
}

package com.malletcrafts.interiorestimate

import android.content.Context
import android.util.Log
import com.malletcrafts.interiorestimate.pano.PublicSignin
import kotlinx.coroutines.CancellationException

/**
 * THE PUBLIC COPY SIGNS IN ONCE (Amit, 22 Dec 2026: "fone apk demands lot of logins. it should not happen."; the
 * contract: mcft-interior-estimate docs/public-signin.md, "The phone's session"; DESIGN-public-signin.md §26). Google's
 * ID token lives about an hour; one sign-in with it makes S5 answer a session of its own, which stands in for that
 * token on every public call from then on: 90 days from its last use, a year at most.
 *
 * KEPT AS THE STAFF BUILD KEEPS ITS PASSWORD (S5Session): plain app-private preferences -- in the sign-in's own file,
 * `public_signin`, which every backup and device transfer leaves out. It goes out in the `Authorization` header alone,
 * to the S5 that gave it, and into no log, no screen, no export and no address. S5 says it once and keeps only its hash.
 *
 * It says WHO asks, never what the account may do: S5 reads the account's status on every call, so an approval or a
 * removal counts from the next one. ONLY A 401 ENDS IT here ([drop]); no network, a 5xx, a 408 or a 429 leaves it.
 */
internal object PublicSession {

    private const val TAG = "PublicSession"
    private const val PREFS = "public_signin" // text:value a prefs file name, never shown
    private const val KEY = "session" // text:value a stored key, never shown
    private const val KEY_WHO = "session_who" // text:value a stored key, never shown

    private val LOCK = Any()
    private var app: Context? = null

    /** Moves with every sign-out: a sign-in still on its way then writes nothing back. */
    private var epoch = 0

    /** The sign-in as it stands, to be handed back by what takes a while ([begin]): another one means that somebody signed out meanwhile. */
    fun turn(): Int = synchronized(LOCK) { epoch }

    /** [what] is done where nobody has signed out since [at], and nobody can while it is done: a sign-out comes after it, and takes away what it kept. Else null. */
    fun <T> during(at: Int, what: () -> T): T? = synchronized(LOCK) { if (epoch == at) what() else null }

    /** The session held now, or null. */
    @Volatile var held: String? = null
        private set

    /** The account [held] is for (PublicSignin.account): the one Google named as it was begun, whoever is signed in by now. */
    private var who: String? = null

    /** The account [session] is for, while it is the one held. */
    fun whose(session: String): String? = synchronized(LOCK) { who.takeIf { session == held } }

    private fun prefs() = app?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** As the process of a public copy starts (SitePhotosApp), and at the head of each of its jobs: WorkManager may start one before that. */
    fun load(context: Context) = synchronized(LOCK) {
        app = context.applicationContext
        who = prefs()?.getString(KEY_WHO, null)
        held = prefs()?.getString(KEY, null)?.takeIf { it.isNotBlank() && who != null } // whose it is not known: it is none
    }

    private fun put(session: String?, account: String? = null) {
        held = session
        who = account
        prefs()?.edit()?.apply { if (session == null) remove(KEY).remove(KEY_WHO) else putString(KEY, session).putString(KEY_WHO, account) }?.apply()
    }

    /** S5 refused [session] with a 401: it is over. Another one, begun meanwhile, stays. */
    fun drop(session: String) = synchronized(LOCK) { if (held == session) put(null) }

    /** Sign out: the session goes from the phone at once, and is answered so that S5 can be told. */
    fun forget(): String? = synchronized(LOCK) {
        epoch++
        held.also { put(null) }
    }

    /**
     * ONE GOOGLE SIGN-IN: S5 is told who the person is by Google's [idToken], whose account is noted already
     * (PublicToken.hold), and answers what it holds of the account and a session, both kept. An S5 from before sessions
     * answers none, and Google's token goes on being sent. S5 records an account it does not know as asking for approval,
     * so this is called for one it knows (PublicSignin.known) or on the person's own tap to ask. A sign-out meanwhile stands
     * -- since [at], where the tap was -- and so does a sign-in with another account: nothing is asked any more, nothing of
     * an answer is kept, and S5 is told to end it.
     */
    suspend fun begin(idToken: String, at: Int = turn()): PublicSignin.Verdict {
        if (turn() != at) return PublicSignin.Verdict.SignInAgain
        val v = PublicApi.signin(idToken)
        val me = (v as? PublicSignin.Verdict.Answered)?.me ?: return v
        val stale = synchronized(LOCK) {
            val context = app
            val account = PublicSignin.account(idToken)
            if (epoch != at || context == null || !PublicAccount.heard(context, v, account)) me.session
            else {
                me.session?.let { put(it, account) }
                null
            }
        }
        if (stale != null) PublicApi.signout(stale)
        return v
    }

    private const val LOOK_MS = 10L * 60 * 1000
    /** Every waiting room asks before it goes, and one answer does for them all. */
    private const val WAITING_LOOK_MS = 15_000L
    @Volatile private var looked = 0L

    /**
     * THE QUIET LOOK at what S5 says of the account (Amit, 22 Dec 2026: "Notice approval itself"): when the app comes on
     * screen, when the network is back, and before a send. No tap, no Google sheet, nothing said: what S5 answers is
     * kept, and the banner follows it. An approved account is looked at once in ten minutes at most, a waiting one once
     * in a quarter of a minute, unless [now].
     *
     * An account S5 knows whose session is over, or was never given (it signed in under an earlier build), is signed in
     * again through [PublicToken.fresh] -- which asks Google silently, with the app on screen, once. Returns what S5
     * said, or null when it said nothing; never throws.
     */
    suspend fun look(now: Boolean = false): PublicSignin.Me? {
        val context = app ?: return null
        val a = PublicAccount.read(context)
        if (!a.signedIn) return null
        val approved = PublicSignin.canSend(PublicSignin.phase(true, a.status))
        if (!now && System.currentTimeMillis() - looked < if (approved) LOOK_MS else WAITING_LOOK_MS) return null
        return try {
            val at = turn()
            val knows = PublicSignin.known(a.status)
            val with = PublicToken.current() ?: (if (knows) PublicToken.fresh() else null) ?: return null
            var account = PublicToken.whose(with)
            var v = PublicApi.me(with)
            if (v === PublicSignin.Verdict.SignInAgain && knows) PublicToken.fresh(with)?.let {
                account = PublicToken.whose(it)
                v = PublicApi.me(it)
            }
            val me = heard(context, v, account, at) ?: return null
            // S5 knows the account and Google's own token is still in hand: the session is begun now, for good
            val google = PublicToken.google()
            if (held == null && google != null && PublicSignin.known(me.status)) begin(google)
            me
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "the account was not read: " + e.javaClass.simpleName) // text:value log line, the type alone
            null
        }
    }

    /** What S5 answered about the account [who], kept (PublicAccount.heard) -- unless the person signed out since [at], or signed in with another account: then null, as for no answer. */
    fun heard(context: Context, v: PublicSignin.Verdict, who: String?, at: Int): PublicSignin.Me? {
        val me = (v as? PublicSignin.Verdict.Answered)?.me ?: return null
        if (during(at) { PublicAccount.heard(context, v, who) } != true) return null
        looked = System.currentTimeMillis()
        return me
    }
}

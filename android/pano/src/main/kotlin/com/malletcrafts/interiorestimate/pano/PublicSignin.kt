package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * GOOGLE SIGN-IN FOR THE PUBLIC APP: what S5 QUOTE says of a Google account, and what the phone shows for it
 * (port 63, the STAGE slice, 19 Dec 2026; android/docs/port63/DESIGN-public-signin.md, its choices numbered; the
 * pictures docs/s2-proposals/2026-12-19-public-release/ P1-P5, approved by Amit the same day; the server:
 * mcft-interior-estimate docs/public-signin.md, on stage since 19:02 IST).
 *
 * The phone sends S5 ONE thing, an `Authorization: Bearer`, to three routes: `POST /api/public/signin` (asks MCFT for
 * sync, once; S5 records the account as pending), `GET /api/public/me` (reads the status, writes nothing) and
 * `POST /api/public/signout`. The answer is `{status, email, name, cap}`; an error is `{error}`. Everything else, the
 * token checks and the cap of 20, is S5's: the phone only shows what S5 says, and sends nothing until S5 says approved.
 *
 * SIGN IN ONCE (24 Dec 2026; §26): a sign-in with a Google ID token also answers `session`, S5's own, which stands in
 * for Google's token on every call from then on. An answer without one is an S5 from before that: Google's token goes on.
 *
 * Signing in is optional: the app, the export and Share work without it, and nothing here moves a byte of a room.
 * The pure decisions live here, out of the UI, so they are tested ([Verdict], [phase], [next], [banner], [rows]).
 */
object PublicSignin {

    /**
     * S5's word for an account. [FULL] is the phone's own, for the day S5 answers 409 on these routes (today only
     * the staff's approve route does, "All N places are taken"): it reads like [DECLINED], calmly, never as blame.
     */
    enum class Status(val wire: String) {
        NEW("new"), PENDING("pending"), APPROVED("approved"), DECLINED("declined"), REMOVED("removed"), FULL("full");

        companion object {
            fun of(wire: String?): Status? = values().firstOrNull { it.wire == wire }
        }
    }

    /**
     * What S5 said of the account: its status, the e-mail and the name it knows it by ('' when it did not say), and --
     * after a Google sign-in alone -- the phone's own [session]. That is kept as a password is: never put in a text.
     */
    class Me(val status: Status, val email: String, val name: String = "", val session: String? = null)

    /** What S5's session looks like: 68 characters. Anything else under the key is no session. */
    private fun sessionOf(v: Any?): String? = (v as? String)?.takeIf { x ->
        x.length == 68 && x.startsWith("s5p_") && x.drop(4).all { it in '0'..'9' || it in 'a'..'f' } // text:value S5's own prefix, never shown
    }

    sealed class Verdict {
        class Answered(val me: Me) : Verdict()
        /** 409: the places are taken (not sent by S5 on these routes today). */
        object Full : Verdict()
        /** 503: S5 has no Google client id configured yet, or no database. */
        object NotReady : Verdict()
        /** 401: the token was refused (expired, for another app, not Google's, e-mail not verified). */
        object SignInAgain : Verdict()
        /** No answer, or an answer that is not S5's. */
        object Offline : Verdict()
        class Refused(val code: Int) : Verdict()
    }

    /**
     * An answer is S5's only when its body is an object carrying what S5 sends with that status: a `status` that is
     * one of S5's words with a 200, an `error` with a refusal. Anything else is [Verdict.Offline].
     */
    fun verdict(r: AlbumWire.Read, code: Int?, body: Any?): Verdict {
        if (code == null || !r.isObject(body)) return Verdict.Offline
        if (code == 200) {
            val status = Status.of(r.field(body, "status") as? String) ?: return Verdict.Offline // text:value S5's wire key
            return Verdict.Answered(Me(status, r.field(body, "email") as? String ?: "", // text:value S5's wire key
                r.field(body, "name") as? String ?: "", sessionOf(r.field(body, "session")))) // text:value S5's wire keys
        }
        if (r.field(body, "error") !is String) return Verdict.Offline // text:value S5's wire key
        return when (code) {
            409 -> Verdict.Full
            503 -> Verdict.NotReady
            401 -> Verdict.SignInAgain
            else -> Verdict.Refused(code)
        }
    }

    /** The status to keep after a call: what S5 said, else what was kept. */
    fun next(was: Status?, v: Verdict): Status? = when (v) {
        is Verdict.Answered -> v.me.status
        Verdict.Full -> Status.FULL
        else -> was
    }

    /**
     * WHETHER S5 HOLDS A ROW FOR THE ACCOUNT, so a sign-in for its session asks MCFT nothing new: `signin` records an
     * account it does not know as pending, which only the person's own "Send to MCFT" may do.
     */
    fun known(s: Status?): Boolean = s != null && s != Status.NEW

    /**
     * WHICH GOOGLE ACCOUNT [idToken] IS FOR, as a mark this phone tells its accounts apart by: every room is kept under the
     * one it was saved or sent with (PublicSend.mine). Made of Google's own id of the account, never of its e-mail, which
     * may change while S5 goes on giving the account its rooms; and a digest, for it lies beside the rooms, which a backup
     * carries. Null for a token that cannot be read.
     */
    fun account(idToken: String): String? = runCatching { String(java.util.Base64.getUrlDecoder().decode(idToken.split('.')[1]), Charsets.UTF_8) }.getOrNull()
        ?.let { Regex("\"sub\"\\s*:\\s*\"([^\"]+)\"").find(it) }?.let { ClientNames.digest(it.groupValues[1]) } // text:value a claim of Google's token

    /**
     * WHAT THE ROOMS OF THE ACCOUNT THAT IS SIGNED IN ARE KEPT UNDER ON THIS PHONE (PublicSend.mine), the mark to note first:
     * [who], as [account] gives it; and one made of its [email], for one that signed in under an earlier build and that
     * Google has not named to this one yet: a room saved meanwhile is that person's all the same. None: nobody is signed in.
     */
    fun marks(who: String?, email: String): List<String> =
        listOfNotNull(who, email.trim().lowercase().ifEmpty { null }?.let { ClientNames.digest(it) })

    /** When this phone first saw its account pending: the moment it enters PENDING, else what was kept; S5 sends no date. */
    fun requestedAt(was: Long?, before: Status?, after: Status?, now: Long): Long? = when {
        after == Status.PENDING && before != Status.PENDING -> now
        after == null || after == Status.NEW -> null
        else -> was
    }

    /** The line under a button when a call gave no status; null when it did (or S5 only said the places are taken). */
    fun message(v: Verdict, tx: Tx): String? = when (v) {
        is Verdict.Answered, Verdict.Full -> null
        Verdict.NotReady -> tx.signin_err_not_ready
        Verdict.SignInAgain -> tx.signin_err_again
        Verdict.Offline -> tx.signin_err_offline
        is Verdict.Refused -> tx.signin_err_refused_x(code = v.code.toString())
    }

    /**
     * WHY GOOGLE'S SIGN-IN ENDED WITH NO ACCOUNT (GoogleResult in :app), each said in one line -- never nothing (Amit,
     * 22 Dec 2026: a sign-in that ends without a word is asked for again and again). [CLOSED]: the sheet went away
     * before it finished; Google's answer is the same for the person's own Back, a tap beside it and a sheet the phone
     * put away, so all three get the one calm line. [NONE]: this phone has no Google account to offer. [UNAVAILABLE]:
     * Google refused or has no service here.
     */
    enum class NoAccount { CLOSED, NONE, UNAVAILABLE }

    fun message(n: NoAccount, tx: Tx): String = when (n) {
        NoAccount.CLOSED -> tx.signin_err_closed
        NoAccount.NONE -> tx.signin_err_no_account
        NoAccount.UNAVAILABLE -> tx.signin_err_unavailable
    }

    /** Where the person stands, which is what decides the banner and the screens. */
    enum class Phase { SIGNED_OUT, NOT_ASKED, PENDING, APPROVED, CLOSED }

    fun phase(signedIn: Boolean, status: Status?): Phase = when {
        !signedIn -> Phase.SIGNED_OUT
        status == null || status == Status.NEW -> Phase.NOT_ASKED
        status == Status.PENDING -> Phase.PENDING
        status == Status.APPROVED -> Phase.APPROVED
        else -> Phase.CLOSED
    }

    /** THE GATE: S5 takes a phone's data only once staff have approved the account. Nothing but APPROVED passes. */
    fun canSend(p: Phase): Boolean = p == Phase.APPROVED

    /** The e-mail as the pictures show it: two letters, three dots, the rest from the @. Not an address: nothing. */
    fun masked(email: String): String {
        val at = email.indexOf('@')
        return if (at < 1) "" else email.substring(0, minOf(2, at)) + "•••" + email.substring(at)
    }

    enum class Tone { AMBER, GREEN, GREY }

    /** The slim banner: [title] bold, [sub] small, a [button] only where there is something to ask. */
    class BannerText(val tone: Tone, val title: String, val sub: String, val button: String?)

    /**
     * WHAT AN APPROVED ACCOUNT'S BANNER HAS TO SAY BESIDES (§26): [back] -- rooms coming back from S5, how many of how
     * many are here -- and [full], S5's last word that the account's space is full, as `used` and `quota` in MB
     * (UploadNote.storage). Neither: nothing more to say.
     */
    class News(val back: Pair<Int, Int>? = null, val full: Pair<String, String>? = null)

    fun banner(p: Phase, email: String, tx: Tx, news: News = News()): BannerText? {
        val sub = tx.signin_banner_signed_in_as_x(who = masked(email))
        return when (p) {
            Phase.SIGNED_OUT -> null
            Phase.NOT_ASKED -> BannerText(Tone.AMBER, tx.signin_banner_local_only, sub, tx.signin_banner_send)
            Phase.PENDING -> BannerText(Tone.AMBER, tx.signin_pending_title, sub, null)
            Phase.APPROVED -> when {
                news.full != null -> BannerText(Tone.AMBER, tx.signin_banner_full,
                    tx.signin_banner_full_x_x(used = news.full.first, quota = news.full.second), null)
                news.back != null -> BannerText(Tone.GREEN, tx.signin_banner_approved,
                    tx.signin_banner_back_x_x(here = news.back.first.toString(), all = news.back.second.toString()), null)
                else -> BannerText(Tone.GREEN, tx.signin_banner_approved, sub, null)
            }
            Phase.CLOSED -> BannerText(Tone.GREY, tx.signin_closed_title, sub, null)
        }
    }

    /** "19 Dec, 15:52": the phone's own stamp, in English for now (English first, Amit 16 Nov 2026). */
    fun stamp(millis: Long, zone: ZoneId): String =
        DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH).format(Instant.ofEpochMilli(millis).atZone(zone)) // text:value date pattern

    /** The card of the waiting screen (P3): who, when asked (only when this phone knows), and the status. */
    fun rows(email: String, requestedAt: Long?, zone: ZoneId, tx: Tx): List<Pair<String, String>> = listOfNotNull(
        tx.signin_row_signed_in_as to masked(email),
        requestedAt?.let { tx.signin_row_requested to stamp(it, zone) },
        tx.signin_row_status to tx.signin_status_pending,
    )
}

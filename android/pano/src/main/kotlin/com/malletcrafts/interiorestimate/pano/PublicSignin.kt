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
 * The phone sends S5 ONE thing, a Google ID token as `Authorization: Bearer`, to two routes: `POST /api/public/signin`
 * (asks MCFT for sync, once; S5 records the account as pending) and `GET /api/public/me` (reads the status, writes
 * nothing). The answer is `{status, email, name, cap}`; an error is `{error}`. Everything else, the token checks
 * and the cap of 20, is S5's: the phone only shows what S5 says, and sends nothing to S5 until S5 says approved.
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

    /** What S5 said of the account: its status, and the e-mail it knows it by ('' when it did not say). */
    class Me(val status: Status, val email: String)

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
            return Verdict.Answered(Me(status, r.field(body, "email") as? String ?: "")) // text:value S5's wire key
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

    fun banner(p: Phase, email: String, tx: Tx): BannerText? {
        val sub = tx.signin_banner_signed_in_as_x(who = masked(email))
        return when (p) {
            Phase.SIGNED_OUT -> null
            Phase.NOT_ASKED -> BannerText(Tone.AMBER, tx.signin_banner_local_only, sub, tx.signin_banner_send)
            Phase.PENDING -> BannerText(Tone.AMBER, tx.signin_pending_title, sub, null)
            Phase.APPROVED -> BannerText(Tone.GREEN, tx.signin_banner_approved, sub, null)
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

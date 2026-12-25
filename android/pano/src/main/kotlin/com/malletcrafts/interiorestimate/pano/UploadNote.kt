package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE AS-IS UPLOAD'S STORED NOTES, AND THE LINES THEY ARE DRAWN AS (port 61c slice M2).
 *
 * AsIsUpload keeps each capture's state in asisupload/<id>.json with an English `error` note, and
 * SyncWorker stamps CaptureStore rows the same way and COMPARES the stamp back by equality
 * (`c.error == notPhoto`) — and old files on the phone already hold these bytes. So the constants
 * cannot translate and cannot move a byte (the M4 REPLACED / NOT_SENT rule: stored in English, drawn
 * through a key). They live HERE, in :pano, because the conflictText and PlanSave lesson (M3b
 * finding 4, M3c critic 2) is that a words-home in :app cannot be pinned where the suite runs — and
 * TWO readers share the rendering (survey prep's web line and the queue's rows), so the mapper
 * exists once or the two drift.
 *
 * [line] renders ONE stored note in the live language; [statusLine] renders the whole web line from
 * a capture's [Status]. Any note neither an exact constant nor a known prefix is DRAWN AS STORED —
 * a bench exception's words, ServerMessage's output, S5's own sentences — never guessed at
 * (M4: "Any other stored note is drawn as stored").
 */
object UploadNote {

    // ---- the stored notes, byte for byte what 0.3.299 and every earlier build wrote.
    // A moved constant that changed a byte orphans every state file on the phone.

    const val NOT_SIGNED_IN = "not signed in - open the menu and sign in" // text:value a stored note, shown through tx.app_note_not_signed_in_open_menu
    const val NO_PREP = "no survey prep saved for this capture" // text:value a stored note, shown through tx.app_note_no_survey_prep_saved
    const val NO_MEMORY = "not enough memory to square the 360 — will try again" // text:value a stored note, shown through tx.app_note_not_enough_memory
    const val CAPTURE_GONE = "this capture is no longer on the phone" // text:value a stored note, shown through tx.app_note_capture_no_longer_phone
    const val WAITING_FILED = "waiting for the capture to be filed" // text:value a stored note, shown through tx.app_note_waiting_capture_filed
    const val WAITING_PROJECT = "waiting for the project to reach ERP" // text:value a stored note, shown through tx.app_note_waiting_project_erp
    const val WEB_REFUSED_PASSWORD = "the web refused the saved password" // text:value a stored note, shown through tx.app_note_web_refused_password
    const val SESSION_EXPIRED = "web session expired - renewing when the web answers" // text:value a stored note, shown through tx.app_note_web_session_expired
    const val SESSION_RENEWED = "web session renewed" // text:value a stored note, shown through tx.app_note_web_session_renewed
    const val SESSION_TO_RENEW = "web session to be renewed when the web answers" // text:value a stored note, shown through tx.app_note_web_session_to_renew
    const val SIGNIN_REFUSED_KEY = "web sign-in refused - sending with the ERP key" // text:value a stored note, shown through tx.app_note_web_signin_refused_key

    // SyncWorker's stamps (compared back by equality: the BYTES are the contract)
    const val PHONE_ONLY_SAVE_PREP = "on this phone only - save its survey prep to send it to the web" // text:value a stored note, shown through tx.app_note_phone_only_save_prep
    const val PHONE_ONLY_NOT_PHOTO = "on this phone only - the web takes a 360's survey prep, not a photo" // text:value a stored note, shown through tx.app_note_phone_only_not_photo
    const val PANO_MISSING = "pano file missing on device" // text:value a stored note, shown through tx.app_note_pano_file_missing

    // the three prefixes: the tail is run back through [line] (sign-in, readings) or kept as S5's own words (web answered)
    const val SIGN_AGAIN_PREFIX = "sign in again (menu → Server) - " // text:value a stored note's head, shown through tx.app_note_sign_again_x
    const val READINGS_NOT_SENT_PREFIX = "readings not sent: " // text:value a stored note's head, shown through tx.app_note_readings_not_sent_x
    const val WEB_ANSWERED_PREFIX = "web answered " // text:value a stored note's head, shown through tx.app_note_web_answered_x

    // ---- THE S5 SIGN-IN REFUSALS (port 61c slice M6), S5Session's error strings moved HOME.
    // relogin writes one into prefs (`refused`), AsIsUpload folds it into a capture's note as
    // SIGN_AGAIN_PREFIX + it, and old phones already hold these bytes — so they are stored English
    // (the M4 rule), byte for byte what 0.3.303 and every earlier build wrote, drawn through their
    // app.note.* keys by [line]. S5's OWN error sentence (its /api/auth/login body's text) is never
    // a constant here: data, drawn as stored.
    const val EMAIL_PASSWORD_NEEDED = "Email and password are needed" // text:value a stored note, shown through tx.app_note_email_password_needed
    const val WEB_UNREACHABLE = "web unreachable" // text:value a stored note, shown through tx.app_note_web_unreachable
    const val ERP_NOT_ACCEPT = "ERP did not accept that email and password" // text:value a stored note, shown through tx.app_note_erp_not_accept_email_password
    const val WEB_NO_SESSION = "the web did not start a session" // text:value a stored note, shown through tx.app_note_web_no_session
    const val SIGNED_OUT_MEANWHILE = "signed out meanwhile" // text:value a stored note, shown through tx.app_note_signed_out_meanwhile

    // the PUBLIC copy's notes (PublicSend; DESIGN-public-signin.md §24): why a Google account's room
    // is on this phone only. Which one holds is PublicSend.waiting's and PublicSend.end's to say.
    const val PUBLIC_SIGN_IN = "sign in with Google to send it to MCFT" // text:value a stored note, shown through tx.app_note_public_sign_in
    const val PUBLIC_ASK = "tap Send to MCFT to ask for sync" // text:value a stored note, shown through tx.app_note_public_ask
    const val PUBLIC_PENDING = "waiting for MCFT's approval" // text:value a stored note, shown through tx.app_note_public_pending
    const val PUBLIC_DECLINED = "MCFT declined the request to sync" // text:value a stored note, shown through tx.app_note_public_declined
    const val PUBLIC_REMOVED = "MCFT has ended sync for this account" // text:value a stored note, shown through tx.app_note_public_removed
    const val PUBLIC_FULL = "MCFT is not taking more accounts right now" // text:value a stored note, shown through tx.app_note_public_full
    const val PUBLIC_SIGN_IN_AGAIN = "sign in again to send" // text:value a stored note, shown through tx.app_note_public_sign_in_again
    const val PUBLIC_ROOM_NAME = "the room's name cannot be sent - 140 characters at most" // text:value a stored note, shown through tx.app_note_public_room_name
    const val PUBLIC_RECORD_LARGE = "this room's record is too large to send" // text:value a stored note, shown through tx.app_note_public_record_large
    const val PUBLIC_IMAGE_LARGE = "a picture of this room is too large to send" // text:value a stored note, shown through tx.app_note_public_image_large

    // what S5 holds of the room decides these three (PublicSend.record; DESIGN-public-signin.md §26)
    const val PUBLIC_NEWER = "MCFT has a different copy of this room. Open the room to choose which copy stays" // text:value a stored note, shown through tx.app_note_public_newer
    const val PUBLIC_LEFT = "you left MCFT's copy of this room as it is" // text:value a stored note, shown through tx.app_note_public_left
    const val PUBLIC_GONE = "MCFT does not have this room under this Google account. Open the room and save it to send it" // text:value a stored note, shown through tx.app_note_public_gone

    // why S5 did not delete a capture (PublicSend.undeleted; DESIGN-public-signin.md §27)
    const val PUBLIC_STAYS_HELD = "MCFT has worked on this capture, so only MCFT can delete it" // text:value a stored note, shown through tx.app_note_public_stays_held
    const val PUBLIC_STAYS_FROZEN = "MCFT has frozen this room for the estimate, so this capture cannot be deleted now. Ask MCFT to open the room first" // text:value a stored note, shown through tx.app_note_public_stays_frozen

    // the storage refusal: ONE composer and ONE parser, both here, over the same constants
    private const val STORAGE_FULL_HEAD = "storage full: " // text:value a stored note's head, shown through tx.app_note_public_storage_full_x
    private const val STORAGE_FULL_MID = " MB of " // text:value the stored note's middle, shown through tx.app_note_public_storage_full_x
    private const val STORAGE_FULL_TAIL = " MB used" // text:value the stored note's end, shown through tx.app_note_public_storage_full_x

    /** [bytes] in MB to one decimal, cut not rounded, a whole number without its `.0`: 209715200 is `200`. */
    internal fun mb(bytes: Long): String {
        val tenths = bytes.coerceAtLeast(0) * 10 / 1_048_576
        val whole = (tenths / 10).toString()
        return if (tenths % 10 == 0L) whole else whole + "." + tenths % 10 // text:value the decimal point of a figure
    }

    /** The whole stored storage refusal, from S5's `used` and `quota` in bytes. */
    fun storageFull(used: Long, quota: Long): String =
        STORAGE_FULL_HEAD + mb(used) + STORAGE_FULL_MID + mb(quota) + STORAGE_FULL_TAIL

    /** The figures of a stored storage refusal, `used` and `quota` in MB as they are shown; null for any other note. */
    fun storage(note: String?): Pair<String, String>? {
        if (note == null || !note.startsWith(STORAGE_FULL_HEAD) || !note.endsWith(STORAGE_FULL_TAIL)) return null
        val parts = note.removePrefix(STORAGE_FULL_HEAD).removeSuffix(STORAGE_FULL_TAIL).split(STORAGE_FULL_MID)
        return if (parts.size != 2 || parts.any { it.isEmpty() }) null else parts[0] to parts[1]
    }

    // the only-staff refusal: ONE composer and ONE parser, both here, over the same constants —
    // S5Session calls [onlyStaff]; [line] matches the tails back to the two app.note.only_staff keys
    const val ONLY_STAFF_IS = "Only MCFT staff can send captures from this app; this ERP account is " // text:value a stored note's head, shown through the two app.note.only_staff keys
    private const val ONLY_STAFF_NOT = "not staff" // text:value the stored tail, shown through tx.app_note_only_staff_not_staff
    private const val ACCOUNT_HEAD = "a " // text:value the stored tail's head around S5's own kind word
    private const val ACCOUNT_TAIL = " account" // text:value the stored tail's end around S5's own kind word

    /** The whole stored only-staff refusal: blank [kind] is the `not staff` tail, else `a {kind}
     *  account` with S5's own kind word as given — byte for byte what 0.3.303 composed. */
    fun onlyStaff(kind: String): String =
        ONLY_STAFF_IS + (if (kind.isBlank()) ONLY_STAFF_NOT else ACCOUNT_HEAD + kind + ACCOUNT_TAIL)

    /**
     * One capture's upload state, read from asisupload/<id>.json (AsIsUpload.status): the raw
     * [state] ("waiting" / "done" / "error" / "refused" — stored values, compared, never shown),
     * the done time [hm] ("14:05", a figure), the stored English [note] (or null), whether any
     * photo went ([image]), and [ok] — the one flag the colours and the sync read, never a string.
     */
    class Status(val state: String, val hm: String, val note: String?, val image: Boolean, val ok: Boolean)

    /**
     * One stored note in the live language (the M4 noteLine idiom): an exact constant renders its
     * key; `sign in again (menu → Server) - {why}` and `readings not sent: {why}` match by prefix
     * and render their key with the TAIL run back through [line] (so a nested
     * `the web refused the saved password` or `web answered 401: …` translates too);
     * `web answered {code}` keeps S5's own `: {clean}` tail as given (data); the only-staff
     * refusal matches [ONLY_STAFF_IS] and renders its two composed tails, the kind as given
     * (port 61c slice M6 — [onlyStaff] is the composer, [onlyStaffLine] the parser, one file).
     * ANY OTHER NOTE IS DRAWN AS STORED.
     */
    fun line(tx: Tx, note: String): String = when (note) {
        NOT_SIGNED_IN -> tx.app_note_not_signed_in_open_menu
        NO_PREP -> tx.app_note_no_survey_prep_saved
        NO_MEMORY -> tx.app_note_not_enough_memory
        CAPTURE_GONE -> tx.app_note_capture_no_longer_phone
        WAITING_FILED -> tx.app_note_waiting_capture_filed
        WAITING_PROJECT -> tx.app_note_waiting_project_erp
        WEB_REFUSED_PASSWORD -> tx.app_note_web_refused_password
        SESSION_EXPIRED -> tx.app_note_web_session_expired
        SESSION_RENEWED -> tx.app_note_web_session_renewed
        SESSION_TO_RENEW -> tx.app_note_web_session_to_renew
        SIGNIN_REFUSED_KEY -> tx.app_note_web_signin_refused_key
        PHONE_ONLY_SAVE_PREP -> tx.app_note_phone_only_save_prep
        PHONE_ONLY_NOT_PHOTO -> tx.app_note_phone_only_not_photo
        PANO_MISSING -> tx.app_note_pano_file_missing
        EMAIL_PASSWORD_NEEDED -> tx.app_note_email_password_needed
        WEB_UNREACHABLE -> tx.app_note_web_unreachable
        ERP_NOT_ACCEPT -> tx.app_note_erp_not_accept_email_password
        WEB_NO_SESSION -> tx.app_note_web_no_session
        SIGNED_OUT_MEANWHILE -> tx.app_note_signed_out_meanwhile
        PUBLIC_SIGN_IN -> tx.app_note_public_sign_in
        PUBLIC_ASK -> tx.app_note_public_ask
        PUBLIC_PENDING -> tx.app_note_public_pending
        PUBLIC_DECLINED -> tx.app_note_public_declined
        PUBLIC_REMOVED -> tx.app_note_public_removed
        PUBLIC_FULL -> tx.app_note_public_full
        PUBLIC_SIGN_IN_AGAIN -> tx.app_note_public_sign_in_again
        PUBLIC_ROOM_NAME -> tx.app_note_public_room_name
        PUBLIC_RECORD_LARGE -> tx.app_note_public_record_large
        PUBLIC_IMAGE_LARGE -> tx.app_note_public_image_large
        PUBLIC_NEWER -> tx.app_note_public_newer
        PUBLIC_LEFT -> tx.app_note_public_left
        PUBLIC_GONE -> tx.app_note_public_gone
        PUBLIC_STAYS_HELD -> tx.app_note_public_stays_held
        PUBLIC_STAYS_FROZEN -> tx.app_note_public_stays_frozen
        else -> when {
            note.startsWith(ONLY_STAFF_IS) -> onlyStaffLine(tx, note)
            note.startsWith(STORAGE_FULL_HEAD) -> storage(note)?.let { tx.app_note_public_storage_full_x(used = it.first, quota = it.second) } ?: note
            note.startsWith(SIGN_AGAIN_PREFIX) ->
                tx.app_note_sign_again_x(line(tx, note.substring(SIGN_AGAIN_PREFIX.length)))
            note.startsWith(READINGS_NOT_SENT_PREFIX) ->
                tx.app_note_readings_not_sent_x(line(tx, note.substring(READINGS_NOT_SENT_PREFIX.length)))
            note.startsWith(WEB_ANSWERED_PREFIX) -> webAnswered(tx, note) ?: note
            // the done state's tail is ReadingsSync.push's stored conflict note (conflictText(Tx.EN, …)):
            // its owner re-renders it, and a note that matches nothing comes back AS STORED
            else -> Readings.conflictNoteLine(tx, note)
        }
    }

    /** The stored only-staff refusal through its key: the `not staff` tail and the `a {kind}
     *  account` tail (the kind as given, data — the M4 reasonLine rule); any other tail is drawn
     *  AS STORED, never guessed at. */
    private fun onlyStaffLine(tx: Tx, note: String): String {
        val tail = note.substring(ONLY_STAFF_IS.length)
        if (tail == ONLY_STAFF_NOT) return tx.app_note_only_staff_not_staff
        if (tail.startsWith(ACCOUNT_HEAD) && tail.endsWith(ACCOUNT_TAIL) &&
            tail.length > ACCOUNT_HEAD.length + ACCOUNT_TAIL.length) {
            val kind = tail.substring(ACCOUNT_HEAD.length, tail.length - ACCOUNT_TAIL.length)
            if (kind.isNotBlank()) return tx.app_note_only_staff_x_account(kind)
        }
        return note
    }

    /** `web answered {code}` through its key, S5's `: {clean}` tail as given — or null when what
     *  follows the prefix is not a status code (drawn as stored, never guessed at). */
    private fun webAnswered(tx: Tx, note: String): String? {
        val rest = note.substring(WEB_ANSWERED_PREFIX.length)
        val code = rest.takeWhile { it.isDigit() }
        if (code.isEmpty()) return null
        val tail = rest.substring(code.length)
        if (tail.isNotEmpty() && !tail.startsWith(":")) return null
        return tx.app_note_web_answered_x(code) + tail
    }

    /**
     * The web line itself, rendered at DRAW time with the live tx (M3b's readingsMsg rule: a
     * long-lived message is drawn in the language on when it is drawn). Byte-equal under Tx.EN to
     * the strings AsIsUpload.status composed before M2. A blank or absent note on an error or
     * refused state renders `app.note.upload_failed` — the render default "upload failed", a
     * state whose file carries no note, not a stored note (the M2 critic's second round).
     */
    fun statusLine(tx: Tx, s: Status): String = when (s.state) {
        "done" -> tx.app_on_web_x(s.hm) +
            (if (s.image) "" else tx.app_no_photos_360_not_phone) +
            (s.note?.takeIf { it.isNotBlank() }?.let { " · " + line(tx, it) } ?: "") // text:value the " · " join
        "error", "refused" -> tx.app_not_on_web_x(
            s.note?.takeIf { it.isNotBlank() }?.let { line(tx, it) } ?: tx.app_note_upload_failed)
        else -> tx.common_waiting_upload +
            (s.note?.takeIf { it.isNotBlank() }?.let { " · " + line(tx, it) } ?: "") // text:value the " · " join
    }

    /**
     * WHAT A PUBLIC COPY'S ROOM SAYS OF ITSELF beyond its upload state (DESIGN-public-signin.md §26): how many of its
     * pictures S5 has, and for a face that cannot go why, by the face's own name; that MCFT has worked on it ([held]);
     * how many of its figures S5 does not have ([figures]); and that no client is named for it ([noClient]) -- which MCFT
     * reads as "not given", and which this phone never fills in by itself. [part]: S5 has something of the room, so a send
     * that ended early, or waits out a failure, is not told as one of which nothing is there. [waits]: why the account
     * cannot send as it stands NOW (PublicSend.waiting), which a refused room says in place of what it was told then.
     * [stays]: why S5 did not delete it when it was asked, which is said first.
     */
    class Room(val photos: PublicSend.Photos?, val held: Boolean = false, val figures: Int = 0, val noClient: Boolean = false, val part: Boolean = false,
               val waits: String? = null, val stays: String? = null)

    private fun photosLine(tx: Tx, p: PublicSend.Photos): String {
        val one = p.of == 1
        val head = if (one) emptyList() else listOf(tx.send_photos_x_x(sent = p.sent.toString(), all = p.of.toString()))
        val why = p.why.map { (w, faces) ->
            val names = if (one) tx.common_photo_2 else faces.joinToString(", ") { Masters.surface(tx, SurveyPrep.NAME.getValue(it)) } // text:value the list separator
            when (w) {
                PublicSend.Why.LINES -> tx.send_why_lines_x(names)
                PublicSend.Why.SHAPE -> tx.send_why_shape_x(names)
                PublicSend.Why.LARGE -> tx.send_why_large_x(names)
                PublicSend.Why.GONE -> tx.send_why_gone_x(names)
            }
        }
        return (head + why).joinToString(" · ") // text:value the " · " join
    }

    /** The whole line of a public copy's room: its upload state as [statusLine] draws it ([s]; null: never queued), then what [Room] adds. '' when there is nothing to say. */
    fun roomLine(tx: Tx, s: Status?, room: Room): String = listOfNotNull(
        room.stays?.let { tx.send_not_deleted_x(why = line(tx, it)) },
        s?.let {
            val note = if (it.state == "refused") room.waits ?: it.note else it.note // text:value an upload state, compared, never shown
            if (room.part && (it.state == "refused" || it.state == "error")) tx.send_part_x(why = note?.let { n -> line(tx, n) }.orEmpty()) // text:value upload states, compared, never shown
            else statusLine(tx, Status(it.state, it.hm, note, image = true, ok = it.ok))
        },
        room.photos?.takeIf { s != null }?.let { photosLine(tx, it) }?.takeIf { it.isNotEmpty() },
        tx.app_note_public_mcft.takeIf { room.held },
        room.figures.takeIf { it > 0 }?.let { tx.send_figures_here_x(it) },
        tx.send_no_client.takeIf { room.noClient },
    ).joinToString(" · ") // text:value the " · " join

    /** The line of a room that is being deleted here and at MCFT, in place of all that: what was sent of it is no longer the question. [waits]: why S5 cannot be asked now, as a stored note. */
    fun dropLine(tx: Tx, waits: String?): String = tx.send_drop + waits?.let { " · " + line(tx, it) }.orEmpty() // text:value the " · " join
}

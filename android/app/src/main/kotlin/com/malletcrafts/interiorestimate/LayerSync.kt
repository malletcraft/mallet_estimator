package com.malletcrafts.interiorestimate

import android.content.Context
import android.util.Log
import com.malletcrafts.interiorestimate.pano.AsIsPath
import com.malletcrafts.interiorestimate.pano.RoomFreeze
import com.malletcrafts.interiorestimate.pano.TourDemo
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import org.json.JSONObject
import java.io.IOException

/**
 * A ROOM'S FREEZE ON S5, AS THE PHONE ASKS FOR IT AND KEEPS IT (S2 "Layers on a photo" and its numbered revisions;
 * Amit, 6 Dec 2026: "Yes, build this"; the contract is `mcft-interior-estimate` docs/layers-revisions.md). Every
 * rule -- what an answer means, what is said, how two revisions differ -- is RoomFreeze's in :pano, where it is
 * tested; this file only sends, reads and keeps.
 *
 * ONE READ: `GET …/<project>/<room>/revisions` (staff only) gives the room's freeze, its revisions and the project's
 * estimates, so the room's state and the project's `Estimate E<n>` come from one call. A 404 is a room S5 has never
 * been sent: Not frozen. What was read is KEPT in preferences per project and room, with the project's latest
 * estimate number, so survey prep opens on the last state read when the phone is offline, and the room's tile can
 * say it. Any other refusal or no network keeps the copy as it was.
 *
 * TWO WRITES, ONLINE AND NEVER QUEUED (Amit's rule as the contract states it): Freeze (`PUT …/freeze {base}`) and
 * Unfreeze (`PUT …/unfreeze {base, reason}`), each sent ONCE. No network is said as such
 * (RoomFreeze.NO_NETWORK) and nothing is kept to send later. Whatever S5 answers, the freeze it carries is kept --
 * a 409's included, so the screen shows the room as S5 has it now. After an Unfreeze the capture's upload is queued
 * again, so a record S5 refused while the room was frozen goes up now.
 *
 * A demo project ([TourDemo]) and a capture with no S5 project yet (it is filed by its first upload) are never sent.
 */
object LayerSync {

    private const val TAG = "LayerSync"
    private const val PREFS = "room_freeze"

    /** The preferences the copies live in; a screen listens on them to redraw a room's state. */
    fun prefs(context: Context): android.content.SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Where a capture's room is on S5: its project and its room name AS S5 KNOWS IT (CaptureStore.Capture.webRoom --
     *  a single photo is a room of its own there, 16 Dec 2026). */
    class Where(val project: String, val room: String)

    /**
     * The S5 project and room of the capture [deviceId], or null when it has none yet -- a capture not filed, or
     * one whose project only its first upload settles -- or when it is a demo project, which never reaches S5.
     */
    fun where(context: Context, deviceId: String): Where? = try {
        CaptureStore(context).all().firstOrNull { it.deviceId == deviceId }
            ?.takeIf { it.project.isNotBlank() && it.room.isNotBlank() && !TourDemo.isDemoKey(it.project) }
            ?.let { Where(it.project, it.webRoom) }
    } catch (e: Exception) {
        null
    }

    private fun roomKey(w: Where) = "f\u0001" + w.project + "\u0001" + w.room
    private fun estimateKey(project: String) = "e\u0001" + project

    /** The room's freeze as last read, [RoomFreeze.NONE] when never read. */
    fun cached(context: Context, w: Where): RoomFreeze.Freeze {
        val raw = prefs(context).getString(roomKey(w), null) ?: return RoomFreeze.NONE
        return try {
            RoomFreeze.parse(SurveyPrepStore.toMap(JSONObject(raw)))
        } catch (e: Exception) {
            RoomFreeze.NONE
        }
    }

    /** The room's freeze as last read, for a room named by project and room (the room tiles). */
    fun cached(context: Context, project: String, room: String): RoomFreeze.Freeze =
        if (project.isBlank() || room.isBlank()) RoomFreeze.NONE else cached(context, Where(project, room))

    /** The project's latest estimate number as last read; 0 when it has none (or was never read). */
    fun estimate(context: Context, project: String): Int =
        if (project.isBlank()) 0 else prefs(context).getInt(estimateKey(project), 0)

    private fun keep(context: Context, w: Where, f: RoomFreeze.Freeze) {
        val e = prefs(context).edit().putString(roomKey(w), JSONObject(f.toMap() as Map<*, *>).toString())
        // the estimate a Freeze made is the project's latest at that moment; a later read says otherwise if it is not
        if (f.estimate > estimate(context, w.project)) e.putInt(estimateKey(w.project), f.estimate)
        e.apply()
    }

    /**
     * S5 REFUSED A RECORD OF A FROZEN ROOM (the upload's 409, RoomFreeze.frozenRefusal): the freeze its body carries
     * is kept, so survey prep shows the room Frozen without waiting for the next read, and the refusal is handed
     * back (null for anything else, which is left alone). Never throws; called from the upload worker.
     */
    fun keepRefused(context: Context, project: String, room: String, body: String): RoomFreeze.Refusal? {
        if (project.isBlank() || room.isBlank()) return null
        return runCatching {
            val r = RoomFreeze.frozenRefusal(409, bodyMap(body)) ?: return null
            keep(context, Where(project, room), r.freeze)
            r
        }.getOrNull()
    }

    /** An answer's body as a map, or null when it is not a JSON object. Never throws. */
    fun bodyMap(body: String): Map<String, Any?>? =
        runCatching { SurveyPrepStore.toMap(JSONObject(body)) }.getOrNull()

    /**
     * THE ROOM IS OPEN AGAIN (the behaviour review of 7 Dec 2026, finding 4): every capture of [w] on this phone
     * whose upload a frozen room's 409 ended is queued again -- not only the one on the screen. Never throws.
     */
    fun requeueFrozenRefused(context: Context, w: Where) {
        runCatching {
            val ids = CaptureStore(context).all().filter { it.project == w.project && it.webRoom == w.room }.map { it.deviceId }
            AsIsUpload.requeueFrozenRefused(context, ids)
        }
    }

    /** The device ids of every other capture of [w] on this phone than [deviceId]. Never throws. */
    fun others(context: Context, w: Where, deviceId: String): List<String> = runCatching {
        CaptureStore(context).all().filter { it.project == w.project && it.webRoom == w.room && it.deviceId != deviceId }
            .map { it.deviceId }
    }.getOrDefault(emptyList())

    private fun keepEstimate(context: Context, project: String, n: Int) {
        prefs(context).edit().putInt(estimateKey(project), n).apply()
    }

    private fun url(w: Where, vararg tail: String): String =
        BuildConfig.WEB_URL.trimEnd('/') + AsIsPath.path(listOf(w.project, w.room) + tail.toList()) { AsIsUpload.seg(it) }

    private fun bodyOf(a: AsIsUpload.Answer): Map<String, Any?>? =
        runCatching { SurveyPrepStore.toMap(JSONObject(a.body)) }.getOrNull()

    // ONE request, with the ONE 401 retry every S5 call makes after renewing the session (QuoteStageSync.exchange)
    private fun send(context: Context, method: String, url: String, fields: Map<String, Any?>?): AsIsUpload.Answer? {
        val auth = S5Auth.fresh(context) ?: return null
        val body = fields?.let { JSONObject(it as Map<*, *>).toString().toByteArray(Charsets.UTF_8) }
        val type = if (body != null) "application/json; charset=utf-8" else null // text:value a wire value, the body's content type
        var a = AsIsUpload.exchange(method, url, auth, body, type)
        if (a.code == 401 && S5Session.signedIn(context) && S5Session.relogin(context)) {
            a = AsIsUpload.exchange(method, url, S5Auth.current(context) ?: auth, body, type)
        }
        return a
    }

    /** What a read of the revisions came to: S5's [revisions], or what to [say] (null [say] with null [revisions]: not signed in). */
    class Read(val revisions: RoomFreeze.Revisions?, val say: Msg?)

    /** `GET …/revisions`: read, keep, and hand back. BLOCKING; never throws. */
    fun read(context: Context, w: Where): Read = try {
        val a = send(context, "GET", url(w, "revisions"), null)
        when {
            a == null -> Read(null, null)
            a.code == 404 -> {
                val was = cached(context, w)
                keep(context, w, RoomFreeze.NONE)
                if (was.frozen) requeueFrozenRefused(context, w)
                Read(RoomFreeze.Revisions(RoomFreeze.NONE, emptyList(), emptyList()), null)
            }
            !a.ok -> Read(null, RoomFreeze.notRead(a.code, bodyOf(a)))
            else -> {
                val r = RoomFreeze.revisions(bodyOf(a))
                val was = cached(context, w)
                keep(context, w, r.freeze)
                // seen open after it was frozen (an Unfreeze from another phone, or S5's own): what it refused goes up now
                if (was.frozen && !r.freeze.frozen) requeueFrozenRefused(context, w)
                keepEstimate(context, w.project, r.estimates.maxOfOrNull { it.estimate } ?: 0)
                Read(r, null)
            }
        }
    } catch (e: IOException) {
        Read(null, { tx -> tx.layer_s5_not_read })
    } catch (e: Exception) {
        Log.w(TAG, "revisions not read: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
        Read(null, { tx -> tx.layer_s5_not_read })
    }

    // what S5 answered to a write, kept whatever it was
    private fun outcome(context: Context, w: Where, a: AsIsUpload.Answer?, judge: (Int, Map<String, Any?>?) -> RoomFreeze.Outcome): RoomFreeze.Outcome {
        if (a == null) return RoomFreeze.Outcome(false, null, { tx -> tx.app_sign_first_menu_server }, signIn = true)
        val o = judge(a.code, bodyOf(a))
        o.freeze?.let { keep(context, w, it) }
        return o
    }

    /** FREEZE R<base+1>: `PUT …/freeze {base}`, sent once. BLOCKING; never throws. */
    fun freeze(context: Context, w: Where, base: Int): RoomFreeze.Outcome = try {
        outcome(context, w, send(context, "PUT", url(w, "freeze"), linkedMapOf("base" to base)), RoomFreeze::afterFreeze)
    } catch (e: IOException) {
        RoomFreeze.Outcome(false, null, RoomFreeze.NO_NETWORK)
    } catch (e: Exception) {
        Log.w(TAG, "freeze not sent: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
        RoomFreeze.Outcome(false, null, { tx -> tx.layer_s5_not_read })
    }

    /**
     * UNFREEZE R<base>: `PUT …/unfreeze {base, reason}`, sent once, the reason folded as S5 folds it. On S5's yes the
     * capture [deviceId]'s upload is queued, and every other capture of the room whose upload a frozen 409 ended
     * (requeueFrozenRefused), so what S5 refused while the room was frozen goes up now. BLOCKING.
     */
    fun unfreeze(context: Context, w: Where, base: Int, reason: String, deviceId: String): RoomFreeze.Outcome = try {
        val o = outcome(context, w, send(context, "PUT", url(w, "unfreeze"),
            linkedMapOf("base" to base, "reason" to RoomFreeze.reason(reason))), RoomFreeze::afterUnfreeze)
        if (o.ok) {
            runCatching { AsIsUpload.enqueue(context, deviceId) }
            requeueFrozenRefused(context, w)
        }
        o
    } catch (e: IOException) {
        RoomFreeze.Outcome(false, null, RoomFreeze.NO_NETWORK)
    } catch (e: Exception) {
        Log.w(TAG, "unfreeze not sent: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
        RoomFreeze.Outcome(false, null, { tx -> tx.layer_s5_not_read })
    }

    /** What a read of a revision's changes or marks came to. */
    class Got<T>(val value: T?, val say: Msg?)

    /** `GET …/revisions/<n>/changes[?from=m]`: what R<n> changed against R<n-1> (or R<from>). BLOCKING. */
    fun changes(context: Context, w: Where, n: Int, from: Int? = null): Got<RoomFreeze.Changes> = fetch(context,
        url(w, "revisions", n.toString(), "changes") + (from?.let { "?from=$it" } ?: "")) { RoomFreeze.changes(it) }

    /** `GET …/revisions/<n>`: R<n>'s marks as frozen -- what the open revision is set against. BLOCKING. */
    fun snapshot(context: Context, w: Where, n: Int): Got<RoomFreeze.Snapshot> =
        fetch(context, url(w, "revisions", n.toString())) { RoomFreeze.snapshot(it) }

    /**
     * `GET …/c/<capture>` (staff): the capture as S5 stores it -- its marks and its readings, which hold the room's
     * frozen Wish-list and Vendor layers ([RoomFreeze.stored]); a null value with no [Got.say] is a body without
     * them. Read for "Take S5's frozen marks" (the behaviour review of 7 Dec 2026, finding 2). BLOCKING.
     */
    fun storedCapture(context: Context, w: Where, deviceId: String): Got<RoomFreeze.Stored> =
        fetch(context, BuildConfig.WEB_URL.trimEnd('/') +
            AsIsPath.path(AsIsPath.record(w.project, w.room, deviceId)) { AsIsUpload.seg(it) }) { RoomFreeze.stored(it) }

    private fun <T> fetch(context: Context, url: String, read: (Map<String, Any?>?) -> T?): Got<T> = try {
        val a = send(context, "GET", url, null)
        when {
            a == null -> Got(null, { tx -> tx.app_sign_first_menu_server })
            !a.ok -> Got(null, RoomFreeze.notRead(a.code, bodyOf(a)))
            else -> Got(read(bodyOf(a)), null)
        }
    } catch (e: Exception) {
        Got(null, { tx -> tx.layer_s5_not_read })
    }
}

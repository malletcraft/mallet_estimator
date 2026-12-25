package com.malletcrafts.interiorestimate

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.malletcrafts.interiorestimate.pano.AsIsPath
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.FaceFile
import com.malletcrafts.interiorestimate.pano.Features
import com.malletcrafts.interiorestimate.pano.PublicRestore
import com.malletcrafts.interiorestimate.pano.PublicSend
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.RoomFreeze
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.TourDemo
import com.malletcrafts.interiorestimate.pano.UploadNote
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * AS-IS CAPTURE, END TO END (contract of 2026-10-11, slice 1): a saved survey
 * prep goes to the web half of MCFT Interior Estimate, where staff, the
 * project's vendors and its client open project -> room -> the room as it is.
 *
 * EVERY 360 IS ITS OWN S5 CAPTURE (port 61c slice AS1, 3 Nov 2026; S5's "ONE
 * SERVER ROOM PER CAPTURE", 14 Oct 2026): after "Save survey prep", one unique
 * job per capture sends, under the capture's DEVICE ID on S5's explicit routes
 * (AsIsPath in :pano, where the addresses and the record are pinned):
 *  1. the room record, PUT …/<project>/<room>/c/<deviceId> -- with the phone's
 *     own filing (`work`), and `captured_at` byte for byte as 0.3.212 sent it,
 *     so S5's C3 renames the capture it may hold under the ERP name
 *     (MEST-PH-…) onto this id, readings and photos with it. S5 answering
 *     `created: true` (new on the web, or deleted there and back) forgets AT
 *     ONCE what this phone last saw synced of its readings, so the push sends
 *     every reading as a first write -- before anything that can fail, since a
 *     failed job runs again from the record and the second PUT is never
 *     `created` (the AS1 review, 3 Nov 2026);
 *  2. each of the six surfaces squared to size from the kept 360 -- NO margin,
 *     the picture is the surface rectangle, long side 2000 px
 *     (SurveyPrep.asisSquare) -- PUT …/c/<deviceId>/img/<surface>: S5 keeps
 *     no photo that no record owns, so a 404 here is the record not being on
 *     the web, and the job runs again from the record (RecordMissing). A photo
 *     S5 REFUSES ends the job, so the record goes once more first, naming only
 *     the surfaces that landed: the web never keeps a record that claims a
 *     photo R2 does not hold;
 *  3. the site readings, PATCH …/c/<deviceId>/readings (ReadingsSync): a 404
 *     here is the photo's 404 -- the capture gone from the web since the record
 *     went -- and runs the job again the same way, never "On web ✓".
 * The 360 gone: the record alone, every image false. Saving again REPLACES
 * the queued job, so the web always ends on the latest.
 *
 * Auth is S5Auth.current: the phone's S5 session (S5Session, ERP email and
 * password exchanged once for S5's own cookie) when it has one, else the
 * legacy ERP key (FrappeClient) -- the web asks ERP who either is. The S5
 * session wins when both exist (Amit, 22 Oct 2026: "remove the erp key pair
 * dependency and let S5 be store for apk"). Never logged or stored here.
 *
 * The state lives at filesDir/asisupload/<captureId>.json so survey prep can
 * say "On web ✓ hh:mm", "Waiting to upload" or what went wrong.
 */
object AsIsUpload {

    private const val KEY_ID = "capture"
    private const val QUALITY = 85
    internal const val TAG = "AsIsUpload"

    /**
     * THE PUBLIC COPY SENDS ONE REQUEST AT A TIME (S5 QUOTE's docs/public-send.md, "Notes for the phone"):
     * S5's storage count for a Google account is not atomic, so two captures of one user never send
     * together. One job holds this for its whole run -- record, pictures, figures. The staff build never
     * takes it.
     */
    internal val PUBLIC_GATE = Mutex()

    fun workName(captureId: String) = "mcft-asis-$captureId"

    /** Queue (or re-queue) the upload of one capture's survey prep. [saved]: for a Save; false when the public copy's
     *  sync completes a send by itself (PublicRooms.queue), which sends only what S5 does not have. */
    fun enqueue(context: Context, captureId: String, saved: Boolean = true) {
        // THE DEMO NEVER REACHES S5 (port 61c §31, TourDemo's one rule). SyncWorker's prep
        // sweep comes through this enqueue too, so this one line covers both.
        if (TourDemo.isDemoCapture(captureId)) return
        // one the person deletes here and at MCFT is sent by nothing but a Save, which takes the delete back (PublicRooms.drop)
        if (BuildConfig.PUBLIC_SIGNIN && !saved && PublicRooms.read(context, captureId)?.drop == true) return
        if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.queued(context, captureId, saved)
        setState(context, captureId, "waiting", null)
        start(context, captureId)
    }

    /** The job of [captureId], in the place of the one it has: a send still queued goes, and one that runs ends with the request it is in. */
    internal fun start(context: Context, captureId: String) {
        val req = OneTimeWorkRequestBuilder<AsIsUploadWorker>()
            .setConstraints(Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(Data.Builder().putString(KEY_ID, captureId).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(workName(captureId), ExistingWorkPolicy.REPLACE, req)
    }

    // ---- the state, per capture

    private fun file(context: Context, id: String) =
        File(File(context.filesDir, "asisupload").apply { mkdirs() }, "$id.json")

    /**
     * What S5 was last TOLD of this capture's filing (port 61c slice FW2): the `work` its record PUT carried,
     * or the work a re-file sent (WorkRefile). The sweep's done-mark, kept in the same file across every state
     * change (`told`, JSON null for not filed to a work), so a record that went up again or a job that waited
     * never loses it; absent for an upload from before FW2, whose record carried no `work` and which S5 filed
     * at 0. Null [work] is a filing (unfiled); a missing mark is [told] answering null. A re-file S5 REFUSED
     * moves no mark (FW2 review): the refusal is kept beside it as `refile`, S5's own words ([refileRefused]),
     * shown on survey prep's web line and cleared by the next re-file S5 takes.
     */
    class Told(val work: Int?)

    private fun toldOf(o: JSONObject): Told? =
        if (!o.has("told")) null else Told(if (o.isNull("told")) null else o.optInt("told"))

    /** The done-mark of [id], or null when S5 was never told its filing (or the capture was never queued). */
    fun told(context: Context, id: String): Told? = runCatching<Told?> {
        val f = file(context, id)
        if (!f.exists()) null else toldOf(JSONObject(f.readText()))
    }.getOrNull()

    /**
     * S5 holds [work] for this capture now (a re-file's 200, or a refusal nothing a retry changes): the mark
     * moves, the state stays. Nothing is written for a capture that was never queued or has been forgotten.
     */
    fun markTold(context: Context, id: String, work: Int?) {
        runCatching {
            val f = file(context, id)
            if (!f.exists()) return
            val o = JSONObject(f.readText()).put("told", work ?: JSONObject.NULL)
            o.remove("refile")
            f.writeText(o.toString())
        }
    }

    /**
     * S5 REFUSED a re-file of this capture with [why] (WorkRefile, nothing a retry changes): the mark stays as
     * it was, so the sweep asks again at the next sync, and the refusal is shown ([refileRefused]) instead of
     * living only in logcat. Nothing is written for a capture that was never queued or has been forgotten.
     */
    fun markRefileRefused(context: Context, id: String, why: String) {
        runCatching {
            val f = file(context, id)
            if (!f.exists()) return
            f.writeText(JSONObject(f.readText()).put("refile", why).toString())
        }
    }

    /**
     * S5's words for the re-file it last refused of [id], or null: none refused, or one taken since. NULL WITH SITE
     * PROGRESS OFF (Features.SITE_PROGRESS, port 63 slice SP0): the re-file by work is execution's and its sweep is
     * waiting (WorkRefile), so survey prep's web line does not go on showing a refusal nothing will ask about again
     * until the flag is on; the words stay stored beside the mark.
     */
    fun refileRefused(context: Context, id: String): String? = if (!Features.SITE_PROGRESS) null else runCatching<String?> {
        val f = file(context, id)
        if (!f.exists()) null else JSONObject(f.readText()).optString("refile", "").ifBlank { null }
    }.getOrNull()

    /** [signIn]: a "refused" that ended for want of a sign-in, so the sync re-queues it once one
     *  is held (requeueSignInRefused) -- unlike a refusal of the room itself, which waits for the
     *  person to save the survey prep again. [told]: the filing this state's record carried; null
     *  keeps the mark the file has. A refused re-file (`refile`) is dropped with every state change:
     *  the record going up again carries the work and writes the mark afresh. [frozen]: a "refused" that a FROZEN
     *  room's 409 ended -- S5's kind of it ([RoomFreeze.Refusal.What]'s name) -- re-queued once the room is open
     *  again (requeueFrozenRefused), and a CHANGED one offers S5's frozen marks back (frozenRefusal). */
    internal fun setState(context: Context, id: String, state: String, error: String?, image: Boolean? = null,
                          signIn: Boolean = false, told: Told? = null, frozen: String? = null) {
        // what an earlier build left of a room is noted before anything is written over it (PublicRooms.change)
        if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.read(context, id) == null) runCatching { PublicRooms.change(context, id) { } }
        runCatching {
            val f = file(context, id)
            val kept = told ?: runCatching { toldOf(JSONObject(f.readText())) }.getOrNull()
            val o = JSONObject().put("state", state).put("at", System.currentTimeMillis())
            if (error != null) o.put("error", error)
            if (image != null) o.put("image", image)
            if (signIn) o.put("signin", true)
            if (frozen != null) o.put("frozen", frozen) // text:value a stored state's key, never shown
            if (kept != null) o.put("told", kept.work ?: JSONObject.NULL)
            f.writeText(o.toString())
        }
        if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.moved()
    }

    /**
     * The capture's upload state for the screens; null when this capture was never queued. The LINE
     * is rendered at DRAW time with the live tx (UploadNote.statusLine — port 61c slice M2);
     * [UploadNote.Status.ok] is the one flag the colours and the sync read, never a string.
     */
    fun status(context: Context, id: String): UploadNote.Status? = runCatching<UploadNote.Status?> {
        val f = file(context, id)
        if (!f.exists()) return@runCatching null
        val o = JSONObject(f.readText())
        val state = o.optString("state")
        val hm = Instant.ofEpochMilli(o.optLong("at")).atZone(ZoneId.systemDefault())
            .toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ROOT))
        UploadNote.Status(state, hm, o.optString("error", "").ifBlank { null },
            image = o.optBoolean("image", true), ok = state == "done")
    }.getOrNull()

    /**
     * The raw state, or null when never queued. "waiting" and "error" are jobs STILL IN
     * WorkManager (queued, running or backing off after a transient failure: no signal, a
     * 5xx, S5's 503 for crossed photos, memory); "done" and "refused" are jobs that ENDED.
     * So the S5-only sync re-queues only null -- re-queueing "error" REPLACEd live jobs mid
     * upload (review, 22 Oct 2026) -- plus the sign-in refusals (requeueSignInRefused).
     */
    internal fun stateOf(context: Context, id: String): String? = runCatching<String?> {
        val f = file(context, id)
        if (!f.exists()) null else JSONObject(f.readText()).optString("state").ifBlank { null }
    }.getOrNull()

    /** The moment of [id]'s state, in ms, when [is_] says it is the one asked about; null otherwise. */
    private fun since(context: Context, id: String, is_: (JSONObject) -> Boolean): Long? = runCatching<Long?> {
        file(context, id).takeIf { it.exists() }?.let { JSONObject(it.readText()) }?.takeIf(is_)?.optLong("at") // text:value a stored state's key, never shown
    }.getOrNull()

    /** When S5 last said it has no space for [id] (UploadNote.storage), or null when its upload did not end so. The public copy. */
    fun fullSince(context: Context, id: String): Long? =
        since(context, id) { it.optString("state") == "refused" && UploadNote.storage(it.optString("error")) != null } // text:value upload state and keys, never shown

    /** When [id]'s upload last changed its state, or 0: it never had one. The public copy. */
    fun at(context: Context, id: String): Long = since(context, id) { true } ?: 0L

    /** When [id]'s upload was last done, or 0. The public copy. */
    fun doneAt(context: Context, id: String): Long = since(context, id) { it.optString("state") == "done" } ?: 0L // text:value upload state, never shown

    /** THE PUBLIC COPY can send now: MCFT has let the account in, and there is something to send with, no tap needed. */
    fun publicCanSend(context: Context): Boolean =
        PublicToken.ready && PublicAccount.read(context).let { PublicSignin.canSend(PublicSignin.phase(it.signedIn, it.status)) }

    /**
     * Re-queue every upload that ended for want of a sign-in, once a credential is held. In the PUBLIC copy
     * (DESIGN-public-signin.md §24) the credential is an approved Google account AND a way to a token without
     * a tap ([PublicToken.ready]); with neither, nothing is queued and the banner asks for a sign-in.
     */
    fun requeueSignInRefused(context: Context, ids: Collection<String>) {
        val can = if (BuildConfig.PUBLIC_SIGNIN) publicCanSend(context) else S5Auth.current(context) != null
        if (!can) return
        for (id in ids) {
            val signIn = runCatching {
                val f = file(context, id)
                f.exists() && JSONObject(f.readText()).let {
                    it.optString("state") == "refused" && it.optBoolean("signin")
                }
            }.getOrDefault(false)
            if (signIn) enqueue(context, id, saved = false)
        }
    }

    /**
     * S5's kind of the FROZEN room's refusal that ended this capture's upload ([RoomFreeze.Refusal.What]'s name), or
     * null when its upload did not end so. CHANGED: S5 refused this capture's own Wish-list or Vendor edit -- survey
     * prep offers S5's frozen marks back (the behaviour review of 7 Dec 2026, finding 2).
     */
    fun frozenRefusal(context: Context, id: String): String? = runCatching<String?> {
        val f = file(context, id)
        if (!f.exists()) return@runCatching null
        val o = JSONObject(f.readText())
        if (o.optString("state") == "refused") o.optString("frozen").ifBlank { null } else null // text:value upload state and key, never shown
    }.getOrNull()

    /**
     * RE-QUEUE every upload of [ids] that a frozen room's 409 ended (the behaviour review of 7 Dec 2026, finding 4):
     * called when the room is seen open again -- after an Unfreeze, or a read that finds it so -- for every capture
     * of that room on this phone, not only the one on the screen.
     */
    fun requeueFrozenRefused(context: Context, ids: Collection<String>) {
        for (id in ids) if (frozenRefusal(context, id) != null) enqueue(context, id)
    }

    /** Nothing is kept of [id]'s upload any more; in the public copy its job is ended too, for the capture is gone from this phone. */
    fun forget(context: Context, id: String) {
        runCatching { file(context, id).delete() }
        if (!BuildConfig.PUBLIC_SIGNIN) return
        WorkManager.getInstance(context).cancelUniqueWork(workName(id))
        PublicRooms.forget(context, id)
    }

    /**
     * WHETHER THIS PHONE HAS A PICTURE TO SQUARE A SURFACE OF [c] FROM, by the phone's own name of the surface: the kept 360,
     * or a single photo's ([SurveyPrep.isPhoto]). A room S5 gave back has no 360 but a picture for each surface that S5
     * had one of (FaceFile, the public copy; DESIGN-public-signin.md §26), so it has one for those alone.
     */
    fun pictured(c: CaptureStore.Capture, prep: SurveyPrep.Prep): (String) -> Boolean {
        val pano = File(c.panoPath)
        val kept = (c.kind == "360" || SurveyPrep.isPhoto(prep)) && pano.exists()
        val own = if (kept) FaceFile.names(pano) else null
        return { s -> kept && (own == null || s in own) }
    }

    // ---- the request

    /** One path segment, encoded the way the web decodes it (encodeURIComponent). */
    internal fun seg(s: String): String = Uri.encode(s)

    internal fun captureId(input: Data): String? = input.getString(KEY_ID)

    internal const val JPEG_QUALITY = QUALITY

    /** The web answered with an error status; [code] says whether retrying can help. */
    class HttpError(val code: Int, message: String, val body: String = "") : Exception(message) {
        /** 4xx is the web saying no to THIS request (not signed in, not staff, too
         *  big): retrying the same thing cannot help. 408/429 are waits. */
        val refused: Boolean get() = code in 400..499 && code != 408 && code != 429
    }

    /**
     * S5 answered 404 to a surface photo or to the readings PATCH: the capture's record is not on the web, though
     * this very job put it there moments ago (deleted there meanwhile -- S5 keeps no photo and no reading that no
     * record owns). Not done, and not a refusal of the room: the next run sends the record again, which puts the
     * capture back, and then its photos and readings. The message is S5's own text, as [HttpError] carried it.
     */
    class RecordMissing(e: HttpError) : Exception(e.message)

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    /** The web's answer, whatever its status: the status, the body, and every set-cookie
     *  header joined with \n (null when there was none) -- S5Session reads its mie_s from it. */
    internal class Answer(val code: Int, val body: String, val setCookie: String? = null) {
        val ok: Boolean get() = code in 200..299
    }

    /**
     * One request to the web, returning the answer WITHOUT judging its status -- for the
     * caller that has to read a refusal's body (the wish list's 409 carries S5's rows).
     * [method] is GET, POST, PUT, PATCH or DELETE. A network failure still throws (IOException).
     *
     * [auth] is either an ERP key ("token key:secret", sent as Authorization) or an S5
     * session ("mie_s=<id>", sent as Cookie) -- S5's identify() tries the header first,
     * then the cookie (Amit, 22 Oct 2026: "remove the erp key pair dependency and let S5
     * be store for apk"). Blank sends neither: the sign-in itself has nothing to send yet.
     */
    internal fun exchange(method: String, url: String, auth: String, body: ByteArray?, contentType: String?): Answer {
        val b = authorized(Request.Builder().url(url), auth)
        val rb = body?.toRequestBody((contentType ?: "application/octet-stream").toMediaType())
        when (method) {
            "POST" -> b.post(rb ?: ByteArray(0).toRequestBody(null))
            "PUT" -> b.put(rb ?: ByteArray(0).toRequestBody(null))
            "PATCH" -> b.patch(rb ?: ByteArray(0).toRequestBody(null))
            "DELETE" -> b.delete()
            else -> b.get()
        }
        return http.newCall(b.build()).execute().use { resp ->
            val cookies = resp.headers("Set-Cookie")
            Answer(resp.code, resp.body?.string() ?: "",
                if (cookies.isEmpty()) null else cookies.joinToString("\n"))
        }
    }

    /**
     * [b] with [auth] as the web reads it: an ERP key as Authorization, an S5 session as Cookie, blank as neither.
     * A Google ID token (the public sign-in, PublicSigninClient) is "Bearer <jwt>", also as Authorization -- the
     * public sign-in routes of S5 read nothing else.
     */
    private fun authorized(b: Request.Builder, auth: String): Request.Builder {
        when {
            auth.startsWith("Bearer ") -> b.header("Authorization", auth) // text:value the HTTP scheme, a wire value
            auth.startsWith("token ") -> b.header("Authorization", auth)
            auth.isNotBlank() -> b.header("Cookie", auth)
        }
        return b
    }

    /** An image's answer ([fetchBytes]): the status, and the body's bytes only for a 200 within the cap. */
    internal class Bytes(val code: Int, val bytes: ByteArray?)

    /**
     * One GET of an image from the web, its body as BYTES -- [exchange] reads a body as a String, which a JPEG cannot be
     * (port 61c slice K3, the album's JPEG cache, AlbumImages). [auth] as for [exchange]. A body over [max] bytes is not
     * read on: its answer carries no bytes. CANCELLABLE (the K3 critic, finding 9): the call is enqueued on the same client
     * and cancelled when the coroutine that waits for it is -- a card scrolled away, the album left -- so a slot is never
     * held by a picture nobody is looking at. A network failure throws (IOException), as [exchange]'s does.
     */
    internal suspend fun fetchBytes(url: String, auth: String, max: Int): Bytes = suspendCancellableCoroutine { cont ->
        val call = http.newCall(authorized(Request.Builder().url(url), auth).get().build())
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val out = try {
                    response.use { r ->
                        val src = r.body?.byteStream()
                        if (r.code != 200 || src == null) Bytes(r.code, null)
                        else {
                            val buf = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(64 * 1024)
                            var total = 0
                            var over = false
                            while (true) {
                                val n = src.read(chunk)
                                if (n < 0) break
                                total += n
                                if (total > max) { over = true; break }
                                buf.write(chunk, 0, n)
                            }
                            if (over) Bytes(r.code, null) else Bytes(r.code, buf.toByteArray())
                        }
                    }
                } catch (e: java.io.IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                    return
                }
                if (cont.isActive) cont.resume(out)
            }
        })
    }

    /** The [HttpError] for a refused [a]: its status and S5's own error text, never more than 160 characters. */
    internal fun errorOf(a: Answer): HttpError {
        val text = runCatching { JSONObject(a.body).optString("error").ifBlank { null } }.getOrNull()
            ?: a.body
        val clean = text.replace(Regex("\\s+"), " ").take(160)
        return HttpError(a.code, UploadNote.WEB_ANSWERED_PREFIX + a.code + if (clean.isNotBlank()) ": $clean" else "", a.body)
    }

    /** One request to the web; the answer's body. [method] as for [exchange]. A refusal throws [HttpError]. */
    internal fun send(method: String, url: String, auth: String, body: ByteArray?, contentType: String?): String {
        val a = exchange(method, url, auth, body, contentType)
        if (a.ok) return a.body
        throw errorOf(a)
    }

    internal fun put(url: String, auth: String, body: ByteArray, contentType: String) {
        send("PUT", url, auth, body, contentType)
    }
}

class AsIsUploadWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    // THE PUBLIC COPY SENDS ONE CAPTURE AT A TIME (AsIsUpload.PUBLIC_GATE); the staff build runs as it always did.
    override suspend fun doWork(): Result =
        if (BuildConfig.PUBLIC_SIGNIN) AsIsUpload.PUBLIC_GATE.withLock { work() } else work()

    private suspend fun work(): Result {
        val ctx = applicationContext
        val id = AsIsUpload.captureId(inputData) ?: return Result.failure()

        fun waitWith(why: String): Result {
            AsIsUpload.setState(ctx, id, "waiting", why)
            return Result.retry()
        }

        // ONE TRANSPORT SEAM, CHOSEN BY BUILD (DESIGN-public-signin.md §24, §26). The PUBLIC copy sends to S5's public
        // routes with S5's own session, or Google's ID token where there is none (PublicToken.current), and only for an
        // account MCFT has approved (PublicSignin.canSend): anyone else's room STAYS ON THE PHONE and the job ENDS
        // saying why in plain words -- no retry, the sync re-queues it once the account can send
        // (requeueSignInRefused). With neither, and no screen to ask Google through, it ends "sign in again to send".
        var who: String? = null   // the public copy: the Google account this job sends for
        var auth: String = if (BuildConfig.PUBLIC_SIGNIN) {
            PublicSession.load(ctx)
            var account = PublicAccount.read(ctx)
            // not approved as far as this phone knows: S5 is asked, quietly, before the room is told to wait (section 26)
            if (!PublicSignin.canSend(PublicSignin.phase(account.signedIn, account.status)) && PublicSession.look() != null) account = PublicAccount.read(ctx)
            val phase = PublicSignin.phase(account.signedIn, account.status)
            if (!PublicSignin.canSend(phase)) {
                AsIsUpload.setState(ctx, id, "refused", PublicSend.waiting(phase, account.status), signIn = true)
                return Result.failure()
            }
            // S5 not answering the sign-in is a failed call like any other: it is tried again. Thrown out of here the job
            // would end for good, and the room go on saying that it waits (WorkManager tries no job again that threw)
            val token = try { PublicToken.current() ?: PublicToken.fresh() } catch (e: java.io.IOException) {
                AsIsUpload.setState(ctx, id, "error", UploadNote.WEB_UNREACHABLE)
                return Result.retry()
            } ?: run {
                AsIsUpload.setState(ctx, id, "refused", UploadNote.PUBLIC_SIGN_IN_AGAIN, signIn = true)
                return Result.failure()
            }
            // WHOSE CREDENTIAL IT IS SAYS WHERE THE ROOM GOES (PublicToken.whose), so it is this room's own account's or none goes:
            // saved or sent under another Google account, it waits for that one, or for the person's yes (PublicRooms.question)
            who = PublicToken.whose(token)
            account = PublicAccount.read(ctx)
            if (who == null || who != account.who || !PublicRooms.mine(ctx, id, account)) {
                AsIsUpload.setState(ctx, id, "refused", UploadNote.PUBLIC_SIGN_IN_AGAIN, signIn = true)
                return Result.failure()
            }
            PublicSend.BEARER + token
        } else {
            // A session near its 12 h end is renewed BEFORE the first JPEG goes out, rather than
            // discovered by a 401 on a 2000 px upload. Blocking, like every request below.
            if (S5Session.signedIn(ctx)) S5Session.ensureFresh(ctx)
            S5Auth.current(ctx) ?: run {
                // Still signed in, the renewal just could not reach the web: a wait, not a refusal.
                if (S5Session.signedIn(ctx)) return waitWith(UploadNote.SESSION_TO_RENEW)
                // Nothing to send with: the job ENDS (no endless retry) and the sync re-queues it once
                // the person signs in (requeueSignInRefused).
                AsIsUpload.setState(ctx, id, "refused",
                    S5Session.refusal(ctx)?.let { UploadNote.SIGN_AGAIN_PREFIX + it }
                        ?: UploadNote.NOT_SIGNED_IN, signIn = true)
                return Result.failure()
            }
        }
        // A 401 IN THE PUBLIC COPY: ONE fresh token from Google, the same request ONCE more (PublicSend.freshOnce).
        // The staff build never takes this road (its 401 is the session's, handled where the job ends).
        fun expired(e: Exception): Boolean = BuildConfig.PUBLIC_SIGNIN && (e as? AsIsUpload.HttpError)?.code == 401
        suspend fun fresh(): Boolean {
            val t = PublicToken.fresh(auth.removePrefix(PublicSend.BEARER)) ?: return false
            if (PublicToken.whose(t) != who) throw java.io.IOException("another account signed in meanwhile") // text:value a failed call's note; the next run sees whose room it is
            auth = PublicSend.BEARER + t
            return true
        }
        // What a public refusal means for the job (401, a 403 naming the account's state, the storage 413), or null.
        fun publicEnd(e: AsIsUpload.HttpError): PublicSend.End? =
            if (BuildConfig.PUBLIC_SIGNIN) PublicSend.end(JsonRead, e.code, runCatching { JSONObject(e.body) }.getOrNull()) else null

        // ... and the job's end for it; null: none of those, and the uploader's own rule holds
        fun ended(e: AsIsUpload.HttpError): Result? {
            val end = publicEnd(e) ?: return null
            if (e.code == 401) PublicToken.refused()
            end.status?.let { s -> PublicAccount.read(ctx).let { if (it.who == who) PublicAccount.write(ctx, it.copy(status = s)) } }
            AsIsUpload.setState(ctx, id, "refused", end.note, signIn = end.again)
            return Result.failure()
        }

        // THE PERSON DELETES THE CAPTURE HERE AND AT MCFT (PublicRooms.drop): S5 is asked for that, and nothing is sent. No answer
        // of S5's, and it is asked again. Where it will not, the capture stays, and this job is the send again whose place it took
        fun drops(): Boolean = BuildConfig.PUBLIC_SIGNIN && PublicRooms.read(ctx, id)?.drop == true
        if (drops()) try {
            if (PublicRooms.dropped(ctx, id) { method, address -> PublicSend.freshOnce({ expired(it) }, { fresh() }) { AsIsUpload.send(method, address, auth, null, null) } }) return Result.success()
        } catch (e: AsIsUpload.HttpError) {
            return ended(e) ?: Result.retry()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.retry()
        }

        // THE PUBLIC COPY: the Save this job answers to (PublicRooms.saved), read before anything it sends is read
        val saved = if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.saved(ctx, id) else 0L

        val c0 = CaptureStore(ctx).all().firstOrNull { it.deviceId == id }
        if (c0 == null) {
            // A NEW capture's row is written just after its survey prep; give it a moment.
            if (runAttemptCount < 5) return waitWith(UploadNote.WAITING_FILED)
            AsIsUpload.setState(ctx, id, "refused", UploadNote.CAPTURE_GONE)
            return Result.failure()
        }
        var c: CaptureStore.Capture = c0
        // A capture from a new site has no ERP project id until the sync resolves it --
        // unless there is no ERP leg at all (S5 sign-in, no stored pair: migration slices A+C,
        // 22 Oct 2026). Then S5 IS the store, and a project on S5 is settled by the upload
        // itself, so the site takes the project the masters hold for it, else its deterministic
        // phone key (S5Auth.keyFor), here, and goes now: two captures of one new site land on
        // one S5 project, and nothing waits on a bench this phone cannot reach.
        // The PUBLIC copy has no project to settle: its address carries none and S5 names the
        // project from the Google account, so a blank one neither waits nor is made up here.
        if (c.project.isBlank() && !BuildConfig.PUBLIC_SIGNIN) {
            if (FrappeClient.load(ctx) == null && S5Session.signedIn(ctx)) {
                val key = S5Auth.keyFor(ctx, c.customerName, c.projectTitle)
                CaptureStore(ctx).setProject(c.deviceId, key)
                c = c.copy(project = key)
            } else return waitWith(UploadNote.WAITING_PROJECT)
        }
        // S5 refuses a room name over 140 characters and never cuts one (public-send.md): checked HERE, so
        // nothing of such a room is sent and the room says why.
        if (BuildConfig.PUBLIC_SIGNIN && !PublicSend.roomOk(c.webRoom)) {
            AsIsUpload.setState(ctx, id, "refused", UploadNote.PUBLIC_ROOM_NAME)
            return Result.failure()
        }

        val text = SurveyPrepStore(ctx).loadText(id)
        val prepJson = text?.let { runCatching { JSONObject(it) }.getOrNull() }
        val prep = prepJson?.let { SurveyPrepStore.decode(it) }
        if (prepJson == null || prep == null) {
            AsIsUpload.setState(ctx, id, "refused", UploadNote.NO_PREP)
            return Result.failure()
        }
        val l = prepJson.optDouble("L"); val w = prepJson.optDouble("W"); val h = prepJson.optDouble("H")

        // Every address is the capture's own (AsIsPath): …/<project>/<room>/c/<deviceId>, then /img/<surface>
        // or /readings. Each segment is encoded ONCE, here, the way the web decodes it.
        // The PUBLIC copy's address is the same list without its project (PublicSend.path): …/rooms/<room>/c/<deviceId>.
        fun url(segments: List<String>): String =
            BuildConfig.WEB_URL.trimEnd('/') +
                if (BuildConfig.PUBLIC_SIGNIN) PublicSend.path(segments) { AsIsUpload.seg(it) }
                else AsIsPath.path(segments) { AsIsUpload.seg(it) }

        return try {
            val pano = File(c.panoPath)
            // A SINGLE PHOTO IS ONE SURFACE (16 Dec 2026; DESIGN-imagemeter §35): its prep says so (SurveyPrep.isPhoto),
            // and it goes to S5 as the one surface `photo` (AsIsPath.PHOTO) under a room name of its own (c.webRoom) --
            // the phone's own surface for it (SurveyPrep.PHOTO_SURFACE) and its five unused ones never leave the phone.
            val photo = SurveyPrep.isPhoto(prep)
            val pictured = AsIsUpload.pictured(c, prep)
            // ONE FRAME AND ONE SIZE (v52 slice 12): every surface's a x b, exactly as the phone squared the face --
            // through its reference rectangle when that is on -- so the web draws every mark (in mm) where the phone
            // placed it; and the frame of each surface that carries a photo (the kept 360 through a done surface).
            // `image` names the surfaces THIS job sends, before they go: the record goes first now, and a job that
            // dies between the record and a photo runs again from the record, so a record whose photos are not
            // coming never stays on the web -- and a photo S5 REFUSES, which ends the job, re-sends the record with
            // only the surfaces that landed (the photo loop below), so the flag never stays claiming a photo R2 does
            // not hold (the AS1 review, 3 Nov 2026).
            // `frames` and `surfaces` are keyed by the name S5 knows a surface by: the phone's own for a room, `photo`
            // for a single photo -- whose a x b is its frame's own, in no unit S5 prints (SurveyPrep.photoSize).
            val frames = LinkedHashMap<String, SurveyPrep.Frame>()
            val surfaces: JSONObject
            if (photo) {
                val s = SurveyPrep.PHOTO_SURFACE
                val ab = SurveyPrep.sizeOf(s, prep, l, w, h)
                val f = if (pictured(s) && prep.surface(s).done()) SurveyPrep.frameOf(s, prep, l, w, h) else null
                if (f != null) frames[AsIsPath.PHOTO] = f
                surfaces = JSONObject(AsIsPath.photoSurfaces(ab[0], ab[1], f != null) as Map<*, *>)
            } else {
                surfaces = JSONObject()
                for (s in SurveyPrep.SURFACES) {
                    val ab = SurveyPrep.sizeOf(s, prep, l, w, h)
                    val f = if (pictured(s) && prep.surface(s).done()) SurveyPrep.frameOf(s, prep, l, w, h) else null
                    if (f != null) frames[s] = f
                    surfaces.put(s, JSONObject().put("a", ab[0]).put("b", ab[1]).put("image", f != null))
                }
            }

            // A public copy names no ERP customer: an id equal to the client's own name would leave the name out of the
            // record, and the sync would then queue the room without end (DESIGN-public-signin §26).
            val customer = if (BuildConfig.PUBLIC_SIGNIN) "" else runCatching {
                val ps = CaptureStore(ctx).masters()?.optJSONArray("projects")
                var found = ""
                if (ps != null) for (i in 0 until ps.length()) {
                    val p = ps.optJSONObject(i) ?: continue
                    if (p.optString("project") == c.project) { found = p.optString("customer"); break }
                }
                found
            }.getOrDefault("")
            val appVersion = runCatching {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
            }.getOrDefault("")
            // THE RECORD FIRST, under the capture's device id (port 61c slice AS1; port items 1 and 2). The body is
            // AsIsPath's -- S5's keys and JSON types, the phone's own filing as `work`, `captured_at` byte for byte
            // as every build sent it (S5's C3 renames an older MEST-PH-… row onto this id by that text), ERP's name
            // beside it as information -- and JSONObject(map) writes a null `work` as JSON null (AlbumQueue's rule:
            // `put(k, null)` would DROP the key, and with the key absent S5 files the capture at 0, the quote
            // journey, which the client sees -- not as "not filed", which the client does not; asis.js workOfRecord).
            // `site` (port 62 slice A2): the phone's name for this capture's site, as the tree shows its project. S5
            // keeps the site name on the project and takes a record's ONLY WHILE IT HOLDS NONE, so a new project
            // reaches the web named and an upload never renames one (that is PUT …/site, the rename dialog's).
            val body = AsIsPath.body(
                project = c.project, customer = customer,
                // a public copy's project may be filed here under another title than S5 has for it (PublicRooms.title; section 26)
                projectTitle = if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.title(ctx, c) else c.projectTitle,
                site = Catalogue(ctx).siteFor(CaptureStore(ctx).masters(), c.project, c.customerName, c.projectTitle),
                // the room as S5 knows it: the record's `room` is its address's (S5 refuses a record that names another)
                room = c.webRoom,
                capture = c.deviceId, erpCapture = c.serverName,
                capturedAt = AsIsPath.capturedAt(c.createdAt, ZoneId.systemDefault()),
                // a single photo's prep goes with its one surface under `photo`, and nothing of the five it does not have
                appVersion = appVersion, l = l, w = w, h = h,
                // the PUBLIC copy sends the Survey and Wish list layers only (PublicSend.prep): no vendor's mark, no answers
                prep = if (BuildConfig.PUBLIC_SIGNIN) SurveyPrepStore.toJson(PublicSend.prep(
                    if (photo) AsIsPath.photoPrep(SurveyPrepStore.toMap(prepJson)) else SurveyPrepStore.toMap(prepJson)))
                else if (photo) SurveyPrepStore.toJson(AsIsPath.photoPrep(SurveyPrepStore.toMap(prepJson))) else prepJson,
                surfaces = surfaces,
                work = c.work, stage = c.stage,
                // `client_name` (port 63 slice 5): the client's name as this phone holds it for the capture's project. S5
                // takes it ONLY WHILE IT HOLDS NONE -- an upload never renames (that is PUT …/client) -- and never as
                // `customer`, the ERP Customer id above (ClientNames.recordName leaves the key out where there is no name).
                clientName = c.customerName,
            )
            val recordUrl = url(AsIsPath.record(c.project, c.webRoom, c.deviceId))
            // THE PUBLIC COPY LOOKS BEFORE IT SENDS (S5 QUOTE's docs/public-send.md, "Notes for the phone"; section 26): what
            // S5 holds of this capture NOW says whether this record may take its place, which pictures are missing there,
            // and -- where MCFT has worked on it -- which figures still go. What S5's record had and this build does not
            // write goes back with it (PublicRestore.Room.extra). A capture whose figures alone wait sends those alone.
            suspend fun look(): PublicSend.Plan {
                val figures = PublicSend.figures(prep.actual.toMap(), PublicSend.vendorCodes(SurveyPrepStore.toMap(prepJson)))
                val unsent = !PublicSend.going(ReadingsSync.unsent(ctx, id, figures), PublicRooms.read(ctx, id)?.still.orEmpty(), null).isEmpty()
                return PublicRooms.look(ctx, c, who, recordUrl, BuildConfig.WEB_URL.trimEnd('/') + PublicSend.LIST, body,
                    surfaces, frames.mapValues { it.value.key() }, unsent) { address ->
                    PublicSend.freshOnce({ expired(it) }, { fresh() }) { AsIsUpload.send("GET", address, auth, null, null) }
                }
            }
            if (BuildConfig.PUBLIC_SIGNIN) body.putAll(PublicRooms.read(ctx, id)?.rest.orEmpty())
            var go: PublicSend.Plan? = if (BuildConfig.PUBLIC_SIGNIN) look() else null
            // S5 has nothing of a room that was sent before, and no Save waits: nothing of it goes, and the room says so
            if (go?.may == PublicSend.Record.GONE) {
                AsIsUpload.setState(ctx, id, "refused", UploadNote.PUBLIC_GONE)
                return Result.failure()
            }
            if (go?.ask == true) {
                AsIsUpload.setState(ctx, id, "refused", UploadNote.PUBLIC_NEWER)
                return Result.failure()
            }
            // PUT the record as `body` stands NOW: first of all, and once more after a refused photo, with the surfaces
            // that did not land marked false (`surfaces` is the body's own object).
            // `created`: S5 had no row of this id before and it is no rename (C3) -- the capture is new on the web, or
            // was deleted there and is back. What this phone last saw synced of its readings is of a capture that is
            // gone, so it is forgotten HERE, before a photo can fail, and every reading goes as a first write (port
            // item 4). Not after the photos (the AS1 review, 3 Nov 2026): a failure there -- no signal mid-JPEG, memory,
            // the photo's own 404 -- runs the job again from the record, whose second PUT answers `created: false`, so
            // a forget left until then would never happen, the push would send only the keys that changed, and the
            // next pull would delete the rest on the phone as "gone from the web". Forgetting early costs nothing: every
            // key then goes with no base, which S5 writes where it has no row and answers as a conflict where it has
            // one (the web's value wins, as always). What stays open, and is not patched over here: a record PUT that
            // lands but whose answer is lost (a timeout) is `created: false` on the retry too; telling that case apart
            // needs a signal of its own (a GET by both names before the first PUT) -- a design choice for Amit.
            // THE CLIENT'S NAME IS READ WHEN THE RECORD IS SENT (the review of port 63 slice 5, fault 4): from the
            // capture's own row as it stands NOW, not from the copy this job took when it started. A client rename
            // moves that row (ClientRename.finish, S5Clients), and a job already running used to send the old name
            // after it -- as the first name of a project S5 had not listed, so the client came back under it.
            fun putRecord() {
                val named = CaptureStore(ctx).all().firstOrNull { it.deviceId == id }?.customerName ?: c.customerName
                val sent = ClientNames.recordName(named, customer)
                if (sent == null) body.remove(ClientNames.KEY) else body[ClientNames.KEY] = sent
                val whole = JSONObject(body as Map<*, *>)
                val record = whole.toString().toByteArray(Charsets.UTF_8)
                // the PUBLIC routes take a record of 2,097,152 characters at most: a larger one is not sent, and the room says so
                if (BuildConfig.PUBLIC_SIGNIN && record.size > PublicSend.RECORD_MAX) throw AsIsUpload.HttpError(413, UploadNote.PUBLIC_RECORD_LARGE)
                fun send() = JSONObject(AsIsUpload.send("PUT", recordUrl, auth, record, "application/json; charset=utf-8"))
                val answer = if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.recorded(ctx, c, who, whole) { send() } else send()
                val created = answer.optBoolean("created", false)
                if (created) ReadingsSync.forget(ctx, id)
            }
            // THE PERSON DELETES IT AT MCFT WHILE THIS JOB RUNS: the request on its way was answered, and no other follows it -- not
            // the record, no picture and no figure. The job that asks S5 for the delete waits behind this one (AsIsUpload.PUBLIC_GATE)
            if (drops()) return Result.success()
            // ...and the first PUT, the one that can CREATE the project on S5, waits for a client's Save in flight and
            // holds off the next (ClientRename.GATE): either this record lands before that Save reads S5's list -- and
            // its project is renamed with the rest -- or its name is read after the phone's rows moved. The PUT after
            // a refused photo needs no gate: the project is on S5 by then, and S5 takes a record's name only while it
            // holds none.
            if (go == null || go.record) try {
                PublicSend.freshOnce({ expired(it) }, { fresh() }) { ClientRename.GATE.withLock { putRecord() } }
            } catch (e: AsIsUpload.HttpError) {
                // THE PUBLIC COPY: MCFT began to work on this capture since the look. Its record stays as MCFT has it, and
                // that ends the RECORD alone: the pictures S5 has none of and the figures of its own marks go on.
                if (go == null || !PublicSend.mcft409(JsonRead, e.code, runCatching { JSONObject(e.body) }.getOrNull())) throw e
                go = look()
                if (go.codes == null) throw e
            }

            // THEN THE PHOTOS, each under the capture. S5 keeps no photo that no record owns, so a 404 here means the
            // record is not on the web (deleted there since the PUT above): not done, not refused -- the job runs
            // again from the record (RecordMissing, below).
            // A FROZEN ROOM'S PHOTOS (the behaviour review of 7 Dec 2026, finding 1): S5 refuses every photo of a capture
            // that carries a Wish-list or Vendor item or an answer while its room is frozen -- the photos it holds are
            // what it froze. They are not sent (RoomFreeze.sendsPhotos, on the freeze as last read), and a refusal of
            // one under a freeze read stale is HELD, not the job's end (RoomFreeze.photoHeld): no surface is marked
            // missing, the record is not sent again, and the job goes on to the Survey figures, which S5 still takes.
            // THE PUBLIC COPY keeps no freeze (S5 does not tell it of one): its pictures are always sent, and a
            // frozen room's 409 ends the job with S5's own sentence (PublicSend).
            var held = !BuildConfig.PUBLIC_SIGNIN && !RoomFreeze.sendsPhotos(LayerSync.cached(ctx, c.project, c.webRoom), prep)
            // the public copy: the pictures S5 has already are landed, and are not sent again (PublicSend.faces)
            val landed = LinkedHashSet<String>(if (go != null) PublicRooms.read(ctx, id)?.faces?.keys.orEmpty() else emptySet())
            var larger = false
            if (frames.isNotEmpty() && !held && go?.faces?.isEmpty() != true) {
                val full = FaceWriter.fullPano(pano, photo)
                for ((s, f) in frames) {
                    if (go != null && s !in go.faces) continue
                    if (drops()) return Result.success()
                    // `s` is S5's name for the surface; the picture is squared on the phone's own (a photo's: its one)
                    val own = if (photo) SurveyPrep.PHOTO_SURFACE else s
                    val jpeg = FaceWriter.jpegOf(SurveyPrep.renderAsIs(full, own, f), AsIsUpload.JPEG_QUALITY)
                    // S5's public route takes a picture of 8 MB at most: a larger one is not sent, the room's line names it,
                    // and the others go on without it (until 24 Dec 2026 it ended the job, and they never went).
                    if (go != null && jpeg.size > PublicSend.IMAGE_MAX) {
                        PublicRooms.tooLarge(ctx, id, s, f.key())
                        surfaces.optJSONObject(s)?.put("image", false)
                        larger = true
                        continue
                    }
                    try {
                        PublicSend.freshOnce({ expired(it) }, { fresh() }) {
                            AsIsUpload.put(url(AsIsPath.image(c.project, c.webRoom, c.deviceId, s)), auth, jpeg, "image/jpeg")
                        }
                    } catch (e: AsIsUpload.HttpError) {
                        if (e.code == 404) throw AsIsUpload.RecordMissing(e)
                        // THE PUBLIC COPY: a sign-in that no longer holds (401), an account not let in (403) and a
                        // room S5 holds (409) are the whole job's end -- the record would be refused the same way,
                        // so it is not sent again; the handler below says which.
                        if (BuildConfig.PUBLIC_SIGNIN && (e.code == 401 || e.code == 403 || e.code == 409)) throw e
                        // ... and where MCFT's record stays there is none of this phone's to send again.
                        if (go?.codes != null) throw e
                        if (RoomFreeze.photoHeld(e.code, LayerSync.bodyMap(e.body))) {
                            LayerSync.keepRefused(ctx, c.project, c.webRoom, e.body)
                            held = true
                            break
                        }
                        // REFUSED (413, 415, a 403: nothing retries it, the job ends): the record on the web says this
                        // surface and the rest are coming, and they are not. The record goes once more, naming only
                        // the surfaces that landed, before the refusal ends the job (the AS1 review, 3 Nov 2026). The
                        // failure stays the photo's -- unless that PUT is itself refused, waiting or without signal,
                        // which the handlers below judge as they judge any record PUT.
                        if (e.refused) {
                            for (t in frames.keys) if (t !in landed) surfaces.optJSONObject(t)?.put("image", false)
                            putRecord()
                        }
                        throw e
                    }
                    landed += s
                    if (go != null) PublicRooms.landed(ctx, id, s, f.key())
                }
            }
            // the record named a picture that was too large to send: once more, without it
            if (larger && go?.codes == null) PublicSend.freshOnce({ expired(it) }, { fresh() }) { putRecord() }

            // THEN THE SITE READINGS, per key, against what the web last said of THIS capture (ReadingsSync, by the
            // device id). A refusal of the readings alone never blocks the room: the job ends done, with the note.
            if (drops()) return Result.success()
            // READ AT PUSH TIME (the as-is audit's finding 9): squaring and sending six 2000 px surfaces takes a
            // while, and a reading typed into survey prep meanwhile is saved to the prep file at once -- so the
            // readings sent are the file's NOW, not the copy taken for the record. A prep that cannot be read any
            // more (the capture removed from the phone meanwhile) sends the readings the record carried, which
            // are this capture's own and already on the web in `prep.actual`.
            val actual: Map<String, Double> = SurveyPrepStore(ctx).load(id)?.actual?.toMap() ?: prep.actual.toMap()
            // THE PUBLIC COPY sends no figure of a mark its record left out (a vendor's suggestion: S5 refuses
            // the whole request for one such key and does not check a code against the record -- PublicSend).
            val figures = if (BuildConfig.PUBLIC_SIGNIN)
                PublicSend.figures(actual, PublicSend.vendorCodes(SurveyPrepStore.toMap(prepJson))) else actual
            // (S5's record is another one than this phone's, and nothing here is asked about yet: no figure goes to its marks either)
            val readingsNote: String? = if (go?.may == PublicSend.Record.ASK) null else try {
                PublicSend.freshOnce({ expired(it) }, { fresh() }) {
                    ReadingsSync.push(ctx, id, auth, c.project, c.webRoom, c.deviceId, figures, go?.codes)
                }
            } catch (e: AsIsUpload.HttpError) {
                // A 404 is the photo's 404 (S5: "This capture is not on the web: deleted, or never uploaded"): the
                // capture this job put on the web is gone again, and the job runs again from the record -- never
                // "On web ✓ · web readings not available yet" for a capture that is not on the web at all (the AS1
                // review, 3 Nov 2026). Until AS1 a 404 or 405 here was a web without the readings endpoint yet; the
                // explicit routes landed on S5 together, so a web that took the record above has this one, and that
                // reading of a 404 is now the pull's alone (survey prep, through ReadingsSync's notAvailable).
                if (e.code == 404) throw AsIsUpload.RecordMissing(e)
                // THE PUBLIC COPY: a sign-in that no longer holds, an account not let in and a full store are the
                // job's end, said in the phone's own words by the handler below -- never "done" with a note.
                if (publicEnd(e) != null) throw e
                // ... and so is any other refusal of them: the room is not done while S5 has refused its figures.
                if (BuildConfig.PUBLIC_SIGNIN && e.refused) throw e
                if (e.code == 409 && !BuildConfig.PUBLIC_SIGNIN) LayerSync.keepRefused(ctx, c.project, c.webRoom, e.body) // a frozen room's figures
                if (e.refused) UploadNote.READINGS_NOT_SENT_PREFIX + e.message else throw e
            }
            // DONE, and S5 was told the filing the record carried (the sweep's done-mark, FW2): the body's own
            // `work`, so the mark and the record cannot disagree. A pick moved on the phone while this job ran is
            // the sweep's to send (Album.needsRefile), not this job's to guess.
            if (go != null && !PublicRooms.done(ctx, id, saved)) return Result.success()
            AsIsUpload.setState(ctx, id, "done", readingsNote, image = landed.isNotEmpty() || (held && frames.isNotEmpty()),
                told = AsIsUpload.Told(body["work"] as Int?))
            // THE PUBLIC COPY: nothing else runs a sync after a send, so this one does -- its public leg marks the
            // capture SYNCED, and the screen re-reads the queue when that sync ends: the Queue badge drops at once.
            if (BuildConfig.PUBLIC_SIGNIN) SyncWorker.syncNow(ctx)
            Result.success()
        } catch (e: AsIsUpload.HttpError) {
            // THE PUBLIC COPY (S5 QUOTE's docs/public-send.md, "What the phone does"): a 401 that one fresh token
            // did not cure, a 403 naming the account's state and the storage 413 end the job in the phone's own
            // words. The 403's state is kept, so nothing is sent again until the account reads as let in; the 401 and
            // the 403 are queued again by the sync once the phone may send (requeueSignInRefused), the full store when
            // S5 may have space again (PublicSend.full) or by a Save. Every other refusal is S5's sentence, below.
            ended(e)?.let { return it }
            if (BuildConfig.PUBLIC_SIGNIN && e.code == 400) Log.w(AsIsUpload.TAG, "$id: S5 refused a public send: " + e.message?.take(160)) // text:value log line
            // A FROZEN ROOM (S2 layers and revisions, 7 Dec 2026): S5's 409 `frozen` carries the room's freeze as it
            // stands; it is kept, so survey prep shows the room Frozen at once and says why the upload stopped.
            // Its kind is kept with a refusal, so the upload is queued again once the room is open (requeueFrozenRefused)
            // and a refused edit of this capture's own locked layers offers S5's marks back (frozenRefusal).
            // The public copy keeps no freeze: it never reads one back, so nothing would ever open it again.
            val frozen = if (e.code == 409 && !BuildConfig.PUBLIC_SIGNIN) LayerSync.keepRefused(ctx, c.project, c.webRoom, e.body)?.what?.name else null
            // An EXPIRED S5 SESSION is not a refusal of this room: sign in again with the
            // stored email and password and let WorkManager run the job again. Only a 401
            // while signed in to S5 -- a 401 on the legacy ERP key stays a refusal, as before.
            if (e.code == 401 && S5Session.signedIn(ctx)) {
                if (S5Session.relogin(ctx)) return waitWith(UploadNote.SESSION_RENEWED)
                // Not renewed but still signed in: the web could not be reached -- try later.
                if (S5Session.signedIn(ctx)) return waitWith(UploadNote.SESSION_EXPIRED)
                // REFUSED: relogin signed the phone out of S5 rather than post that password to
                // ERP again. A legacy pair still held is used from the next run (S5Auth.current);
                // with none, the job ends and asks for a sign-in, and is re-queued after one.
                if (FrappeClient.authorization(ctx) != null)
                    return waitWith(UploadNote.SIGNIN_REFUSED_KEY)
                AsIsUpload.setState(ctx, id, "refused", UploadNote.SIGN_AGAIN_PREFIX +
                    (S5Session.refusal(ctx) ?: UploadNote.WEB_REFUSED_PASSWORD), signIn = true)
                return Result.failure()
            }
            // "refused" ENDS the job; "error" is a job WorkManager will run again (stateOf).
            AsIsUpload.setState(ctx, id, if (e.refused) "refused" else "error", e.message ?: "refused", frozen = frozen) // text:value a stored note; HttpError always carries a message, so unreachable in practice — if ever stored it draws as stored
            if (e.refused) Result.failure() else Result.retry()
        } catch (e: AsIsUpload.RecordMissing) {
            // A photo's or the readings PATCH's 404: the record this job sent is not on the web any more. "error" is a
            // job WorkManager runs again (stateOf), and the next run starts with the record, which puts the capture back.
            AsIsUpload.setState(ctx, id, "error", e.message)
            Result.retry()
        } catch (e: OutOfMemoryError) {
            AsIsUpload.setState(ctx, id, "error", UploadNote.NO_MEMORY)
            Result.retry()
        } catch (e: kotlinx.coroutines.CancellationException) {
            // The job was stopped while it waited its turn at ClientRename.GATE -- the one place in here that
            // suspends (the public copy: also while Google is asked for a fresh token): that is not an upload's
            // failure, and no note is written for it. WorkManager runs it again.
            throw e
        } catch (e: Exception) {
            AsIsUpload.setState(ctx, id, "error", (e.message ?: e.javaClass.simpleName).take(200))
            Result.retry()
        }
    }
}

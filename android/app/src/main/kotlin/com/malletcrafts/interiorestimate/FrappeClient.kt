package com.malletcrafts.interiorestimate

import com.malletcrafts.interiorestimate.pano.ServerMessage
import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * The same three-call sequence the PWA performs, with the same endpoints —
 * the app is a different shell over one server contract, which is what keeps
 * web and Android functionally identical.
 *
 * Auth is an API key pair, not a session: Frappe sessions expire in hours and
 * a site visit is longer, so the phone holds `token key:secret` and sync
 * works after any number of offline days.
 */
class FrappeClient(private val baseUrl: String, private val key: String,
                   private val secret: String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)      // the pano is tens of MB
        .build()

    private val json = "application/json; charset=utf-8".toMediaType()

    open class ApiException(val code: Int, message: String) : Exception(message)

    /** The OTA download's refusal (port 61c slice M6). A SUBCLASS, so SyncWorker's typed catch and
     *  every `is ApiException` keep working, and the update flow can tell a download refusal apart
     *  and render it keyed: the shown line is app.msg.update_failed_x over app.download_http_x from
     *  [code]. The message stays this file's diagnostic — a logcat line reads exactly as before. */
    class Download(code: Int) : ApiException(code, "download: HTTP $code") // text:value a diagnostic — the shown line renders app.download_http_x from [code]

    private fun call(req: Request): JSONObject {
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                // What this used to do was read `exception` and cut it at 200
                // characters. Amit photographed the result on 2026-08-24: the
                // dialog showed "frappe.exceptions.LinkExistsError: Cannot
                // delete or cancel because Site Photo 360 <a href="https://…">
                // MEST-PH-2026-00027</a> is linked with S" — a Python class
                // name, raw markup, a URL nobody wants, and the cut landing
                // exactly where the sentence was about to name the thing
                // standing in the way.
                //
                // ServerMessage lives in :pano because that is the module CI
                // tests, and an error path is precisely the code nobody
                // exercises by hand until the day it matters.
                throw ApiException(resp.code, ServerMessage.humanise(body, resp.code))
            }
            return JSONObject(body)
        }
    }

    /**
     * A whitelisted call, ALREADY UNWRAPPED.
     *
     * Frappe wraps every reply as {"message": ...} and this returns the
     * inside, not the envelope. Said here because forgetting it does not
     * fail loudly: a second .optJSONObject("message") yields null, every
     * caller has a graceful path for null, and the feature simply never
     * works. Five call sites had it, and the cross-device annotation pull
     * was one of them — it had been returning an empty map since the day it
     * was written.
     */
    private fun post(method: String, payload: JSONObject): JSONObject {
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/method/$method")
            .header("Authorization", "token $key:$secret")
            .post(payload.toString().toRequestBody(json))
            .build()
        return call(req).getJSONObject("message")
    }

    fun bootstrap(): JSONObject =
        post("mallet_estimator.sitephoto.bootstrap", JSONObject())

    fun createCapture(project: String, room: String, captureDate: String,
                      stage: String, deviceCaptureId: String,
                      appVersion: String = "", sku: String = "",
                      workStage: String = "", captureKind: String = "360",
                      fov: Double = 0.0,
                      roomLengthIn: Double = 0.0,
                      roomWidthIn: Double = 0.0,
                      roomHeightIn: Double = 0.0): JSONObject =
        post("mallet_estimator.sitephoto.create_capture", JSONObject()
            .put("project", project)
            .put("room", room)
            .put("capture_date", captureDate)
            // Two fields, on purpose. work_stage is one of the thirty-nine and
            // is what the server files against; stage is the PHASE, and is the
            // only thing a bench without the stage master can understand. Send
            // the phone's choice as work_stage or it is silently replaced by
            // whatever the project happened to be at.
            .put("work_stage", workStage)
            .put("capture_kind", captureKind)
            .put("stage", stage)
            // A SKU tagged on the phone before the capture ever left it. Sent
            // blank rather than omitted so an older bench, which ignores the
            // argument entirely, behaves the same either way.
            .put("sku", sku)
            .put("device_capture_id", deviceCaptureId)
            // The fleet's version ledger: the server records which build
            // synced this capture, so "did the phone update?" is a server
            // query instead of a hands-on-device check.
            .put("app_version", appVersion)
            // THE ANGLE THIS PHONE SPLIT AT, so the bench splits the same
            // pano the same way.
            //
            // Until now the app chose an FOV, split its own faces with it,
            // and told the server nothing — so create_capture fell back to
            // its default and re-split every upload at 110 degrees. The
            // faces in the phone's gallery and the faces on the bench were
            // therefore different pictures of the same room, and only the
            // phone's obeyed the room's dimensions. 110 is the exact value
            // CaptureGeometry blames for truncated walls, so the desk copy
            // was the truncated one every time.
            //
            // Omitted rather than sent as 0 when unknown: a queued capture
            // from an older build, or a flat Photo, must keep getting the
            // bench default it would have got anyway.
            .apply { if (fov > 0) put("fov", fov) }
            // THE MEASURED ROOM, in inches, from which the bench derives the
            // per-face FOV itself.
            //
            // The room and not the six angles, deliberately: one source of
            // truth means the phone and the bench cannot disagree about a
            // capture, and a fix to the geometry reaches old captures on the
            // next re-split instead of being frozen into them. Omitted when
            // unmeasured, so a queued capture from an older build still gets
            // exactly the single-FOV treatment it expects.
            .apply {
                if (roomLengthIn > 0 && roomWidthIn > 0 && roomHeightIn > 0) {
                    put("room_length_in", roomLengthIn)
                    put("room_width_in", roomWidthIn)
                    put("room_height_in", roomHeightIn)
                }
            })

    /** Resolve — or create — a room on the bench.
     *
     *  Deliberately a SERVER call rather than a local list edit. The room is
     *  half of every SKU code (YS_MB_WAR), so a room minted on this phone
     *  would mint a second, differently spelled one on the next phone and the
     *  code prefix would fork. The bench matches insensitively first and
     *  refuses a name whose abbreviation collides with a room that already
     *  exists — "Powder Room" clashes with "Pooja Room", both PR — and that
     *  refusal arrives here as the server's own message, which is the one
     *  worth showing.
     */
    fun ensureRoom(roomName: String): JSONObject =
        post("mallet_estimator.sitephoto.ensure_room", JSONObject()
            .put("room_name", roomName))

    fun saveAnnotations(docname: String, face: String, data: JSONObject): JSONObject =
        post("mallet_estimator.sitephoto.save_annotations", JSONObject()
            .put("name", docname)
            .put("face", face)
            .put("data", data.toString()))

    /** Every face's annotations for one capture — what somebody else's
     *  phone measured. Keyed by face name. */
    fun getAnnotations(docname: String): JSONObject =
        post("mallet_estimator.sitephoto.get_annotations", JSONObject()
            .put("name", docname))

    fun appUpdateInfo(): JSONObject =
        post("mallet_estimator.app_update.app_update_info", JSONObject())

    /** Streams a private site file to [dest] over the same token auth —
     *  the OTA download; the APK is far too big for a string body. */
    fun downloadPrivate(fileUrl: String, dest: java.io.File) {
        val req = Request.Builder().url("$baseUrl$fileUrl")
            .header("Authorization", "token $key:$secret").get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw Download(resp.code)
            dest.parentFile?.mkdirs()
            dest.outputStream().use { out ->
                resp.body!!.byteStream().copyTo(out)
            }
        }
    }

    /** Returns the private file_url the server stored the pano under. */
    fun uploadPano(docname: String, pano: File): String {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", pano.name,
                pano.asRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("is_private", "1")
            .addFormDataPart("doctype", "Site Photo 360")
            .addFormDataPart("docname", docname)
            .addFormDataPart("fieldname", "pano")
            .build()
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/method/upload_file")
            .header("Authorization", "token $key:$secret")
            .post(body)
            .build()
        return call(req).getJSONObject("message").getString("file_url")
    }

    /** A voice note, attached to its capture. Multipart like the pano and
     *  for the same reason: audio is binary, and base64 in a JSON body is
     *  a third bigger for no gain. Returns the private file_url the pin
     *  will point at. */
    fun uploadAudioNote(docname: String, clip: File): String {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", clip.name,
                clip.asRequestBody("audio/mp4".toMediaType()))
            .addFormDataPart("is_private", "1")
            .addFormDataPart("doctype", "Site Photo 360")
            .addFormDataPart("docname", docname)
            .build()
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/method/upload_file")
            .header("Authorization", "token $key:$secret")
            .post(body)
            .build()
        return call(req).getJSONObject("message").getString("file_url")
    }

    /**
     * A marked-up copy home, and filed against the face it belongs to.
     *
     * Two calls because Frappe splits them: upload_file stores the bytes,
     * sitephoto.annotate appends the row that says which face they are. The
     * generated face itself is never overwritten — annotation is a LAYER, so
     * a re-split at a different FOV cannot destroy somebody's markup.
     *
     * This is the leg the Drive round trip could not do. ImageMeter renames
     * what it exports, so the bench had no way to tell which capture a
     * returned file belonged to and 88 of them queued for a human to guess.
     * The phone knows, because it read its own stamp out of the picture.
     */
    fun uploadAnnotation(docname: String, face: String, image: File,
                         note: String? = null): JSONObject {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", image.name,
                image.asRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("is_private", "1")
            .addFormDataPart("doctype", "Site Photo 360")
            .addFormDataPart("docname", docname)
            .build()
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/method/upload_file")
            .header("Authorization", "token $key:$secret")
            .post(body)
            .build()
        val fileUrl = call(req).getJSONObject("message").getString("file_url")
        return post("mallet_estimator.sitephoto.annotate", JSONObject()
            .put("photo", docname)
            .put("face", face)
            .put("file_url", fileUrl)
            .put("note", note))
    }

    /** Correct a client, site or project name. kind is "client" | "site" |
     *  "project"; name is the ERP docname. The server refuses a name another
     *  record already holds, so a clash comes back as a message rather than
     *  as two customers quietly becoming one. */
    fun renameNode(kind: String, name: String, newName: String): JSONObject =
        post("mallet_estimator.sitephoto.rename_node", JSONObject()
            .put("kind", kind).put("name", name).put("new_name", newName))

    /** Remove a capture, a SKU, a project or a site from the bench.
     *
     *  kind is "capture" | "sku" | "project" | "site"; name is the ERP
     *  docname. The server refuses rather than guessing: a SKU that sits on
     *  an estimate, or a project that still holds photographs, comes back as
     *  a message. Pass cascade=true only after a person has been told what is
     *  in the way and said yes to it anyway.
     *
     *  The reply lists what actually went, which is worth showing — deleting
     *  one capture can also take the SKU nobody else was using. */
    fun deleteNode(kind: String, name: String, cascade: Boolean = false): JSONObject =
        post("mallet_estimator.sitephoto.delete_node", JSONObject()
            .put("kind", kind).put("name", name)
            .put("cascade", if (cascade) 1 else 0))

    /** What work is expected on ONE face. Blank clears it. A 360 is a whole
     *  room and cannot be one article; each of its faces is one wall, and
     *  that is what a SKU describes. */
    fun setFaceSku(docname: String, face: String, sku: String): JSONObject =
        post("mallet_estimator.sitephoto.set_face_sku", JSONObject()
            .put("name", docname).put("face", face).put("sku", sku))

    fun bindPano(docname: String, fileUrl: String): JSONObject =
        post("mallet_estimator.sitephoto.bind_pano", JSONObject()
            .put("name", docname)
            .put("file_url", fileUrl))

    // imagemeterSync() and imagemeterStatus() USED TO LIVE HERE. They asked
    // the bench to run its Drive round trip and then asked what it found.
    // Removed 2026-09-04: ImageMeter and this app are on the same phone now,
    // so annotated faces come back through the gallery — identified by the QR
    // this app stamps into the caption bar, which is certain, where the Drive
    // route never could be (ImageMeter renames its exports and the capture id
    // does not survive).
    //
    // The bench's sync is untouched and still runs on its own schedule. What
    // is gone is the phone's ability to trigger it, because a button that
    // reports a second verdict on work already finished makes a success look
    // like a partial failure.

    /** One capture in full, including the annotated images ImageMeter
     *  returned, keyed by face. */
    fun captureDetail(docname: String): JSONObject =
        post("mallet_estimator.sitephoto.detail", JSONObject().put("name", docname))

    /** Re-file one capture: its stage, its SKU, or both.
     *
     *  Null means "leave alone", "" means "clear". Both distinctions matter:
     *  moving a photo's stage must not silently drop its SKU, and untagging
     *  a photo is a real thing to want. */
    /** Tag a capture on the bench to an Estimate SKU ("" untags it). The
     *  `work_stage` half went with the phone's last stage picker (port 61c
     *  slice FW2): the bench keeps the stage a capture was created with. */
    fun setCaptureTags(name: String, sku: String): JSONObject {
        val body = JSONObject().put("name", name).put("sku", sku)
        return post("mallet_estimator.sitephoto.set_capture_tags", body)
    }

    /** Record work the SITE says is needed.
     *
     *  deviceSkuId is what makes this safe to retry: the bench returns the
     *  SAME SKU for an id it has seen. It cannot key on the code, because two
     *  wardrobes in one room legitimately compute the same one. */
    fun createSku(
        project: String,
        room: String,
        articleCode: String,
        deviceSkuId: String,
        qty: Double? = null,
        widthMm: Int? = null,
        heightMm: Int? = null,
        depthMm: Int? = null,
        note: String = "",
    ): JSONObject {
        val body = JSONObject()
            .put("project", project)
            .put("room", room)
            .put("article_code", articleCode)
            .put("device_sku_id", deviceSkuId)
        qty?.let { body.put("qty", it) }
        widthMm?.let { body.put("width_mm", it) }
        heightMm?.let { body.put("height_mm", it) }
        depthMm?.let { body.put("depth_mm", it) }
        if (note.isNotBlank()) body.put("note", note)
        return post("mallet_estimator.sitephoto.create_sku", body)
    }

    /** Turn a client/site/project typed offline at a NEW site into real
     *  masters — or, far more often, match them against masters that already
     *  exist. The server matches insensitively before it ever creates.
     *
     *  The site and job type are optional so an older bench, which knows
     *  neither, still answers instead of erroring on an unexpected argument. */
    fun ensureSite(
        customerName: String,
        projectTitle: String,
        siteName: String = "",
        jobType: String = "",
        siteType: String = "",
        siteAddress: String = "",
    ): JSONObject = post("mallet_estimator.sitephoto.ensure_site", JSONObject()
        .put("customer_name", customerName)
        .put("project_title", projectTitle)
        .apply {
            if (siteName.isNotBlank()) put("site_name", siteName)
            if (jobType.isNotBlank()) put("job_type", jobType)
            // Blank is omitted, not sent: the server FILLS blanks rather than
            // overwriting, and sending "" would ask it to fill nothing while
            // still looking like an answer.
            if (siteType.isNotBlank()) put("site_type", siteType)
            if (siteAddress.isNotBlank()) put("site_address", siteAddress)
        })

    /** Set a site's type and address deliberately — an edit, not a guess
     *  carried by a capture, so the server overwrites what is there. */
    fun setSiteDetails(site: String, siteType: String?, siteAddress: String?): JSONObject =
        post("mallet_estimator.sitephoto.set_site_details", JSONObject()
            .put("site", site)
            .apply {
                if (siteType != null) put("site_type", siteType)
                if (siteAddress != null) put("site_address", siteAddress)
            })

    companion object {
        private const val PREFS = "mcft_settings"

        /** Stored app-private; the process is the trust boundary on a work
         *  profile phone, and a wrong abstraction here (half-configured
         *  encrypted prefs) fails at first sync in a way plain prefs never
         *  do. Revisit when technicians bring their own devices. */
        fun save(context: Context, url: String, key: String, secret: String) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("url", url.trim().trimEnd('/'))
                .putString("key", key.trim())
                .putString("secret", secret.trim())
                .apply()
        }

        fun load(context: Context): FrappeClient? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val url = p.getString("url", null) ?: return null
            val key = p.getString("key", null) ?: return null
            val secret = p.getString("secret", null) ?: return null
            if (url.isBlank() || key.isBlank() || secret.isBlank()) return null
            return FrappeClient(url, key, secret)
        }

        fun configured(context: Context): Boolean = load(context) != null

        /** The saved ERP key as an Authorization header value, or null when
         *  signed out. MCFT Interior Estimate's web half asks ERP who this is
         *  with the same header, so the phone needs no second login. Never log it. */
        fun authorization(context: Context): String? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val key = p.getString("key", null) ?: return null
            val secret = p.getString("secret", null) ?: return null
            if (key.isBlank() || secret.isBlank()) return null
            return "token $key:$secret"
        }

        /** Sign out: drop the credentials, keep the queue. A technician
         *  handing the phone on should not take unsent captures with them. */
        fun forget(context: Context) {
            forgetKey(context)
            // S5 also takes this key, and the client names it read there are its owner's (the review of port 63
            // slice 5): they go with the key (S5Clients.forgetAll). Not on a phone signed in to S5 -- there the names
            // were read by the S5 session, which wins over the key (S5Auth.current), and they are still that login's.
            if (!S5Session.signedIn(context)) S5Clients.forgetAll(context)
        }

        /** The key pair and its refusal flag go, and NOTHING else: the server address and every stored name stay
         *  (the public copy's S5Session.forgetStaff; [forget] is the sign-out, which also drops the client names). */
        fun forgetKey(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove("key").remove("secret").remove("refused").apply()
        }

        /** THE STORED ERP KEY WAS REFUSED (401/403), set by SyncWorker's ERP
         *  leg on the one bootstrap probe it runs first. 23 Oct 2026: a dead
         *  pair used to run the whole capture loop and stamp every row
         *  "HTTP 401", AND it starved the S5 leg, which never ran while a pair
         *  was stored — so a phone signed in to S5 could not send a single
         *  capture while a long-dead key sat in prefs. Now the probe decides:
         *  a refused key is treated as absent for this pass (the S5 leg runs
         *  instead), and this flag lets the Server screen say the key is dead
         *  rather than leaving the person to read "HTTP 401" on each row. It is
         *  cleared the moment the key works again, or on sign-out. */
        fun setRefused(context: Context, refused: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("refused", refused).apply()
        }

        fun refused(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("refused", false)

        fun savedUrl(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("url", "https://mcft-stg.frappe.cloud") ?: ""
    }
}

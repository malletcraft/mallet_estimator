package com.malletcrafts.interiorestimate.pano

import java.time.Instant
import java.time.ZoneId

/**
 * THE AS-IS UPLOAD'S ADDRESSES AND RECORD (port 61c slice AS1, 3 Nov 2026): every 360 is its own S5
 * capture, named by the phone's device id, on S5 QUOTE's explicit capture routes (mcft-interior-estimate
 * 9a51733, functions/_lib/asis.js, "ONE SERVER ROOM PER CAPTURE", migration 0006):
 *
 *  - PUT   /api/asis/<project>/<room>/c/<capture>                 the record ([record], [body]); answers `created`
 *  - PUT   /api/asis/<project>/<room>/c/<capture>/img/<surface>   a squared surface ([image]); 404 until the record
 *  - GET | PATCH /api/asis/<project>/<room>/c/<capture>/readings  its readings ([readings])
 *
 * in that order: the record first, then the photos, then the readings -- S5 stores no photo that no record
 * owns, so a photo's 404 now means its record is not on the web. The old room address (no capture: the room's
 * CURRENT capture, the `_pending` photo slot, the readings of the room's only capture) is 0.3.212's and goes
 * with AS2; nothing here builds it.
 *
 * NAMING. The capture is `deviceId`, stable from the shutter and needing no ERP: the record's `capture` (S5
 * requires it to equal the address), and `erp_capture` is the name ERP filed it under (MEST-PH-…), information
 * only, sent when there is one. `captured_at` is BYTE-IDENTICAL to what every build since 0.3.212 sent
 * ([capturedAt]: the same expression, on the phone's own zone), because S5's rule C3 renames a capture it holds
 * under an older name (MEST-PH-…, or MCAP-… from a phone that uploaded before ERP filed it) onto the id of a
 * record whose `captured_at` equals it: the row, its readings, its photos and the room's current pointer follow,
 * and nothing is lost on the first upload after this build. A changed byte would make S5 see a NEW capture and
 * leave the old one beside it.
 *
 * FILING. The record carries `work`: [Album.workOfCapture] of the row's `work` (0 the quote journey, else one
 * of the sixteen; null for a row from before schema 6) and its legacy `stage` -- the phone's own filing, through
 * the same 39-stage table S5 holds (STAGE_WORK, asis.js workOfRecord), so the two cannot disagree and a capture
 * re-filed on the phone (FW2) is never filed back by its stage. It is sent as JSON null when the table says
 * null ("not filed to a work"), never left out: with the key absent, S5 files the capture at 0, the quote
 * journey (asis.js workOfRecord reads a `stage` the record does not carry, finds none, and answers 0) -- which
 * the client SEES, where a null, "not filed", it does not (canSee). The explicit null is what keeps S5's filing
 * equal to the phone's [Album.workOfCapture]; a reader who "tidies" it away makes every unfiled capture a
 * client-visible one.
 *
 * Pure JVM, so [AsIsPathTest] pins the three addresses, the single encoding of each segment, the body's keys
 * and S5 types, and the exact `captured_at` text. The percent-encoding is the caller's ([path]'s `enc`: :app's
 * `AsIsUpload.seg`, android.net.Uri.encode, which S5's `seg` decodes with decodeURIComponent), applied to each
 * segment exactly once and never to the fixed parts. No Tx anywhere: what is sent stays as S5 reads it
 * (MastersTest, the wire check).
 */
object AsIsPath {

    /** Where every as-is address starts, before the project. */
    const val PREFIX = "/api/asis/"

    /** The record's address: the segments after [PREFIX], each still to be encoded by [path]. */
    fun record(project: String, room: String, capture: String): List<String> = listOf(project, room, "c", capture)

    /** One squared surface's address (S5's SURFACES: ceiling, front, left, floor, right, back). */
    fun image(project: String, room: String, capture: String, surface: String): List<String> =
        listOf(project, room, "c", capture, "img", surface)

    // ------------------------------------- A SINGLE PHOTO (16 Dec 2026; DESIGN-imagemeter §35)
    // S5's contract: mcft-interior-estimate docs/layers-revisions.md, "A single photo, marked like one face". The record
    // goes to the SAME address as a room's, names ONE surface, `photo`, under `surfaces` and under `prep.w` and none of
    // a room's six; its picture goes to `…/img/photo` AFTER the record. ONE ROOM NAME, ONE KIND: S5 refuses (409) a
    // single photo under a room name whose current capture is a 360, and the other way round -- so the phone files a
    // single photo on S5 under a room name of ITS OWN ([roomOf]).

    /** S5's name for a single photo's one surface; the phone keeps it under [SurveyPrep.PHOTO_SURFACE]. */
    const val PHOTO = "photo" // text:value S5's surface name, a wire value
    /** The capture row's kind for a single photo (CaptureStore: `360` or `Photo`). */
    const val KIND_PHOTO = "Photo" // text:value the store's kind, a wire value
    /** S5 cuts a path segment at 140 UTF-16 units (asis.js `seg`): a longer room name would be filed under its cut. */
    const val ROOM_MAX = 140
    /** How much of the END of the capture's id names a single photo's room on S5. */
    const val PHOTO_TAIL = 6

    /**
     * THE ROOM NAME A CAPTURE IS FILED UNDER ON S5. A 360: the room's own name, as always. A single photo: a name of
     * its own, `<room> · photo <the last six characters of its capture id>` -- the SAME text every time the photo is
     * saved (it reads nothing but the row's room and id, so a re-save, a deleted neighbour or another phone cannot move
     * it), and never over [ROOM_MAX]: the ROOM's part is cut, the tail never, and no surrogate pair is cut in half.
     * Every S5 address of the capture and the record's own `room` use it; ERP and the phone's tree keep the room's name.
     */
    fun roomOf(kind: String, room: String, capture: String): String {
        if (kind != KIND_PHOTO) return room
        val tail = " · photo " + capture.takeLast(PHOTO_TAIL) // text:value S5's room name of a single photo, a wire value
        var head = room.take(maxOf(0, ROOM_MAX - tail.length))
        if (head.isNotEmpty() && Character.isHighSurrogate(head.last())) head = head.dropLast(1)
        return head + tail
    }

    /**
     * A single photo's `prep` AS SENT, from its prep FILE (the map SurveyPrepFile.encode writes): every key as it is,
     * but `w` names `photo` alone -- the phone's one surface, kept under [SurveyPrep.PHOTO_SURFACE] -- and the phone's
     * own marker ([SurveyPrep.KEY_PHOTO]) stays on the phone. The five surfaces a photo never has are not sent.
     */
    fun photoPrep(file: Map<String, Any?>): LinkedHashMap<String, Any?> {
        val o = LinkedHashMap<String, Any?>()
        for ((k, v) in file) {
            if (k == SurveyPrep.KEY_PHOTO) continue
            o[k] = if (k == "w") LinkedHashMap<String, Any?>().also { it[PHOTO] = (v as? Map<*, *>)?.get(SurveyPrep.PHOTO_SURFACE) } else v
        }
        return o
    }

    /** THE WAY BACK of [photoPrep]: a single photo's `prep` as S5 gives it, as the phone's own file has it -- its one
     *  surface under [SurveyPrep.PHOTO_SURFACE], with the phone's marker, every other key as it came. */
    fun photoFile(sent: Map<String, Any?>): LinkedHashMap<String, Any?> {
        val o = LinkedHashMap(sent)
        o["w"] = LinkedHashMap<String, Any?>().also { it[SurveyPrep.PHOTO_SURFACE] = (sent["w"] as? Map<*, *>)?.get(PHOTO) }
        o[SurveyPrep.KEY_PHOTO] = true
        return o
    }

    /** THE WAY BACK of [roomOf]: the phone's name of the room S5 files [capture] under -- a single photo's without exactly
     *  the tail [roomOf] put there. Null when [roomOf] would not give [sent] again: such a name could not be sent back. */
    fun phoneRoom(kind: String, sent: String, capture: String): String? {
        val room = if (kind == KIND_PHOTO) sent.removeSuffix(roomOf(kind, "", capture)) else sent
        return room.takeIf { it.isNotBlank() && roomOf(kind, it, capture) == sent }
    }

    /**
     * A single photo's `surfaces` AS SENT: `photo` alone, with the frame its lines and marks are placed in -- [a] across
     * and [b] up, each above 0 (S5 refuses a photo without them) -- and `image`, as a face's. [a] and [b] are the
     * frame's own units and NO measure ([SurveyPrep.photoSize]) unless a reference rectangle squared the photo in mm.
     */
    fun photoSurfaces(a: Double, b: Double, image: Boolean): LinkedHashMap<String, Any?> =
        LinkedHashMap<String, Any?>().also { o ->
            o[PHOTO] = LinkedHashMap<String, Any?>().also { it["a"] = a; it["b"] = b; it["image"] = image }
        }

    /** THE WAY BACK: the phone's own name of a surface S5 names [s] -- a single photo's `photo` is the phone's
     *  [SurveyPrep.PHOTO_SURFACE]; a room's six are the same on both. What S5 answers by surface (a capture as stored,
     *  a revision's marks, its changes) is read through it, so the phone finds a photo's marks where it keeps them. */
    fun ownSurface(s: String): String = if (s == PHOTO) SurveyPrep.PHOTO_SURFACE else s

    /** The capture's readings: GET to pull, PATCH to push. */
    fun readings(project: String, room: String, capture: String): List<String> = listOf(project, room, "c", capture, "readings")

    /**
     * S5-R, the re-file of ONE capture by work without re-uploading it (port 61c slice FW2; mcft-interior-estimate
     * 9a51733, "A CAPTURE IS RE-FILED BY ITS OWN SMALL WRITE"): `PUT /api/asis/<project>/<room>/c/<capture>/work`
     * with [workBody]. Staff only; 404 for a capture not on the web, 409 for a row whose stored record is not a JSON
     * object (a pre-0006 legacy row, nothing a retry changes), 503 when a record landed meanwhile (sent again);
     * no approval lock -- the sweep re-files pre-approval captures by their old stage too.
     */
    fun work(project: String, room: String, capture: String): List<String> = listOf(project, room, "c", capture, "work")

    /**
     * S5-R's body: `{"work": …}` -- 0 the quote journey, one of the sixteen, or JSON NULL for not filed to a work
     * (S5's validWork takes all three; the key is never left out, as [body]'s `work` is never left out). A map, so
     * :app serialises it whole (`JSONObject(map)` writes a null as JSON null; `put(k, null)` would DROP the key).
     */
    fun workBody(work: Int?): LinkedHashMap<String, Any?> = LinkedHashMap<String, Any?>().also { it["work"] = work }

    /**
     * The URL path for [segments]: [PREFIX] and each segment through [enc] ONCE, joined by `/`. A project, a room
     * or a capture is one segment whatever it holds (a space, a slash, a `%`): the encoding is what keeps it one,
     * and encoding a segment twice would send `%2520` for a space, which S5 decodes to `%20` and never matches.
     */
    fun path(segments: List<String>, enc: (String) -> String): String = PREFIX + segments.joinToString("/") { enc(it) }

    /**
     * `captured_at`, byte for byte as every build since 0.3.212 wrote it: the shutter instant at the phone's own
     * [zone], as `OffsetDateTime.toString()` prints it -- `2023-11-15T03:43:20+05:30`, with the milliseconds when
     * there are any and WITHOUT the seconds when they are zero (java.time's own rule). S5's C3 matches it as a
     * string, so the expression is pinned by a test and must never be "tidied".
     */
    fun capturedAt(createdAt: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(createdAt).atZone(zone).toOffsetDateTime().toString()

    /**
     * The record's body, in S5's order and S5's JSON types, as a map :app serialises whole (`JSONObject(map)`,
     * which writes a null as JSON null; `put(k, null)` would DROP the key). [prep] and [surfaces] are passed
     * through as the caller built them (org.json objects in :app). [work] and [stage] are the capture row's;
     * the body carries the ONE filing, [Album.workOfCapture] of the two. [erpCapture] is sent only when ERP has
     * named the capture. [capturedAt] is [AsIsPath.capturedAt]'s text, built by the caller on the phone's zone.
     *
     * [site] (port 62 slice A2, 11 Nov 2026) is the phone's name for the capture's site, as the tree shows it. S5
     * keeps the site name on the project since slice A1 and takes a record's `site` ONLY WHILE IT HOLDS NONE (the
     * first value; an upload never renames, PUT …/site does), so a new project reaches the web with its site named
     * and nothing a phone still holding an old name sends can write it back. Sent only when the phone has a name
     * ([Renames.recordSite]: never blank, never the "(no site)" bucket); S5 reads an absent key as "not named here".
     *
     * [clientName] (port 63 slice 5, 24 Nov 2026) is the client's name as the phone holds it for the capture's
     * project. S5 keeps it on the project by the same rule -- a record's `client_name` is taken ONLY WHILE S5 HOLDS
     * NONE, a rename is PUT …/client -- and gives it to staff alone. Sent only when the phone has a name
     * ([ClientNames.recordName]: never blank, never the "(no client)" bucket, never the ERP Customer id standing in
     * for a name). It is a LABEL: `customer`, the id S5 grants a client's own login by, is untouched by it.
     */
    fun body(
        project: String, projectTitle: String, customer: String, site: String?, room: String, capture: String, erpCapture: String?,
        capturedAt: String, appVersion: String, l: Double, w: Double, h: Double, prep: Any?, surfaces: Any?,
        work: Int?, stage: String?, clientName: String? = null,
    ): LinkedHashMap<String, Any?> {
        val b = LinkedHashMap<String, Any?>()
        b["v"] = 1
        b["project"] = project
        b["project_title"] = projectTitle
        b["customer"] = customer
        Renames.recordSite(site)?.let { b["site"] = it }
        ClientNames.recordName(clientName, customer)?.let { b[ClientNames.KEY] = it }
        b["room"] = room
        b["capture"] = capture
        if (erpCapture != null) b["erp_capture"] = erpCapture
        b["captured_at"] = capturedAt
        b["app_version"] = appVersion
        // a single photo's room size is optional (S5: "each left out, or `null`, or a number of mm"): a size nobody gave
        // goes as JSON null -- a NaN cannot be written as JSON at all, and no figure is invented in its place
        b["L"] = l.takeIf { it.isFinite() }
        b["W"] = w.takeIf { it.isFinite() }
        b["H"] = h.takeIf { it.isFinite() }
        b["prep"] = prep
        b["surfaces"] = surfaces
        b["work"] = Album.workOfCapture(work, stage)
        return b
    }
}

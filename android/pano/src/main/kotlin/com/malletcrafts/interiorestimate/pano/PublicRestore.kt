package com.malletcrafts.interiorestimate.pano

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * A GOOGLE ACCOUNT'S OWN ROOMS COME BACK FROM S5 (Amit, 24 Dec 2026: "when i reinstalled the apk app (stage) i can not
 * see the data which is available on s5 on apk"; the contract: mcft-interior-estimate docs/public-send.md section 4 and
 * its "Notes for the phone"; DESIGN-public-signin §26). S5 gives an approved account its captures as a list, and for each
 * its record, its figures and one JPEG for each surface. This object says WHAT IS ASKED FOR ([wanted]) and WHAT ONE
 * CAPTURE BECOMES on the phone ([room]); :app makes the calls, one at a time, and files the room.
 *
 * What never comes back: the 360 itself, which S5 never held. A JPEG is the surface already squared, so its four lines
 * lie at its own corners, whatever the record's say, and its size is the record's `a` x `b`.
 *
 * Pure: plain maps in, plain values out.
 */
object PublicRestore {

    /** One capture as S5's list names it: the room name it was sent under, its id, and the surfaces S5 has a picture of. */
    class Row(val room: String, val capture: String, val images: List<String>, val at: Instant?)

    private const val ID_MAX = 80

    /** S5's rule for a capture's id, which is also what makes it a safe file name here: a letter or a digit, then those, `.`, `_` and `-`. */
    fun idOk(id: String): Boolean {
        fun plain(c: Char) = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9'
        return id.length in 1..ID_MAX && plain(id[0]) && id.all { plain(it) || it == '.' || it == '_' || it == '-' }
    }

    private fun map(v: Any?): Map<String, Any?>? {
        val m = v as? Map<*, *> ?: return null
        return LinkedHashMap<String, Any?>().also { o -> for ((k, x) in m) if (k is String) o[k] = x }
    }

    private fun instant(v: Any?): Instant? = (v as? String)?.let { t ->
        runCatching { OffsetDateTime.parse(t).toInstant() }.getOrNull() ?: runCatching { Instant.parse(t) }.getOrNull()
    }

    /** The list as S5 gave it; null when [body] is not S5's list. A row the phone could not ask for or file is left out. */
    fun rows(body: Map<String, Any?>?): List<Row>? = (body?.get("rooms") as? List<*>)?.mapNotNull { v -> // text:value S5's wire key
        val m = map(v) ?: return@mapNotNull null
        val room = m["room"] as? String ?: return@mapNotNull null // text:value S5's wire key
        val capture = m["capture"] as? String ?: return@mapNotNull null // text:value S5's wire key
        if (!PublicSend.roomOk(room) || !idOk(capture)) return@mapNotNull null
        val images = (m["images"] as? List<*>).orEmpty().filterIsInstance<String>().filter { it == AsIsPath.PHOTO || it in SurveyPrep.SURFACES } // text:value S5's wire key
        Row(room, capture, images.distinct(), instant(m["captured_at"])) // text:value S5's wire key
    }

    /**
     * The captures to bring back, the newest first: those whose id no capture on this phone has ([here]) -- WHAT IS ON THE
     * PHONE STAYS, not even partly replaced -- and that were not deleted on this phone since the person last asked for all
     * of them ([gone]; RoomsBack.start).
     */
    fun wanted(rows: List<Row>, here: Set<String>, gone: Set<String>): List<Row> =
        rows.filter { it.capture !in here && it.capture !in gone }.distinctBy { it.capture }
            .sortedByDescending { it.at ?: Instant.EPOCH }

    /**
     * WHETHER THEY COME BY THEMSELVES, or are offered: they come when the person [asked] for them or has just [signedIn],
     * and to a phone that holds none ([empty]). On an update over a phone that holds rooms already, what is not here may
     * have been deleted here before anything noted it.
     */
    fun comes(asked: Boolean, signedIn: Boolean, empty: Boolean): Boolean = asked || signedIn || empty

    /**
     * WHOSE ROOM IT IS NOW, where its client was renamed on this phone and the room stayed behind under the old name: until
     * 25 Dec 2026 a room S5 had did not follow a rename. That is known where the room's [client] has no project here any
     * more, and one project alone has its [title] at the site S5's [record] has for it. Null: it is not known -- the project
     * may have been deleted here -- and nothing is changed.
     */
    fun renamed(client: String, title: String, record: Map<String, Any?>, projects: List<TreeNav.P>): String? {
        fun same(a: String, b: String) = Renames.key(a) == Renames.key(b)
        val site = Renames.recordSite(record["site"] as? String) ?: return null // text:value the record's key
        if (!ClientNames.named(client) || projects.any { same(it.client, client) }) return null
        return projects.filter { same(it.title, title) }.singleOrNull { same(it.site, site) }?.client?.takeIf { ClientNames.named(it) }
    }

    /**
     * UNTIL THIS MOMENT S5 COULD WRITE THE SENDER AS THE CLIENT (22:26 IST, 23 Dec 2026): a record stored before it whose
     * client is the account's own Google name or e-mail may never have had one from the phone.
     */
    val CLIENT_TRUSTED: Instant = Instant.parse("2026-12-23T16:56:00Z") // text:value a moment, never shown

    /** Whether the client of a record stored at [version] is the phone's own word ([CLIENT_TRUSTED]); a version that cannot be read says nothing. */
    fun clientTrusted(version: String): Boolean = instant(version)?.isBefore(CLIENT_TRUSTED) == false

    /** The client a record names, or null -- it names none, or one S5 may have put there itself ([CLIENT_TRUSTED]): the phone then says so and asks, and never files the room under the sender. */
    fun client(record: Map<String, Any?>, version: String, name: String, email: String): String? {
        val said = ClientNames.recordName(record[ClientNames.KEY] as? String, "") ?: return null
        val sender = listOf(name, email).any { it.isNotBlank() && ClientNames.fold(it).equals(said, ignoreCase = true) }
        return said.takeUnless { sender && !clientTrusted(version) }
    }

    /** The folder of a room whose record names no project: a bucket, as the client's is; never sent as a title. */
    const val NO_TITLE = "(no project)" // text:value a stored bucket value

    /**
     * THE TITLE A PROJECT IS FILED UNDER BESIDE [others], each a title and its site: its own [title], and where another
     * site's project has that one already, the title with its [site]. A room knows its project by the title alone, and no
     * client has two projects of one title on a phone -- so two sites under one title, where no client is named, are two
     * clients', and one answer to "which client" must not take both. What S5 calls it is kept beside the room
     * (PublicRooms.Kept.titles) and goes on being sent.
     */
    fun apart(title: String, site: String, others: List<Pair<String, String>>): String {
        fun same(a: String, b: String) = Renames.key(a) == Renames.key(b)
        val at = if (Renames.named(site)) "($site)" else site
        return generateSequence(1) { it + 1 }.map { n -> if (n == 1) title else if (n == 2) "$title $at" else "$title $at $n" }
            .first { t -> others.filter { same(it.first, t) }.let { r -> r.isEmpty() || r.any { same(it.second, site) } } }
    }

    /** The keys of a record this build writes itself (AsIsPath.body, and S5's own project and customer). */
    private val WRITTEN = setOf("v", "project", "project_title", "customer", "site", ClientNames.KEY, "room", "capture", "captured_at", // text:value the record's keys
        "app_version", "L", "W", "H", "prep", "surfaces", "work") // text:value the record's keys

    /**
     * ONE CAPTURE AS IT IS FILED ON THE PHONE. [client] null: none to trust; [site] '' when the record names none.
     * [l] [w] [h] are mm, NaN for a single photo's. [prep] lies on the pictures that came. [seen] is each figure with its
     * `at`, the base of the next PATCH. [unsure] are the figures that are in the record's own copy and not among S5's:
     * never taken, or taken out since -- kept, shown as not sent, asked about. [version] is null when this build could
     * not read the whole record: the two are then not the same (PublicSend.record), and a Save asks before it replaces S5's.
     * [extra] is what the record holds that this build does not write, to go back with the next one.
     */
    class Room(
        val room: String, val kind: String, val client: String?, val site: String, val title: String,
        val taken: Instant, val date: String, val l: Double, val w: Double, val h: Double, val work: Int?,
        val prep: SurveyPrep.Prep, val seen: Map<String, Readings.Seen>, val unsure: Map<String, Double>,
        val version: String?, val held: Boolean, val extra: Map<String, Any?>,
    )

    /** A single photo is a capture whose one surface is `photo`. */
    fun isPhoto(record: Map<String, Any?>): Boolean = map(record["surfaces"])?.keys == setOf(AsIsPath.PHOTO) // text:value the record's key

    /**
     * What S5 gave of the capture [row] -- its [stored] answer and the pictures that came, by S5's surface name with their
     * size in pixels ([pictures]) -- as the phone files it. [name] and [email] are the account's own, as S5 knows them.
     * Null when it is no capture this build can show, or one it could not send back to the same place.
     */
    fun room(row: Row, stored: PublicSend.Stored, pictures: Map<String, IntArray>, name: String, email: String, zone: ZoneId): Room? {
        val record = stored.record
        val photo = isPhoto(record)
        val kind = if (photo) AsIsPath.KIND_PHOTO else "360" // text:value the store's kind, a wire value
        val room = AsIsPath.phoneRoom(kind, row.room, row.capture) ?: return null
        fun mm(k: String) = (record[k] as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: Double.NaN
        val l = mm("L"); val w = mm("W"); val h = mm("H")
        if (!photo && !listOf(l, w, h).all { SurveyPrep.valid(it) }) return null
        val sent = map(record["prep"]) ?: return null // text:value the record's key
        val file = SurveyPrepFile.decode(LinkedHashMap(if (photo) AsIsPath.photoFile(sent) else sent).also { it["L"] = l; it["W"] = w; it["H"] = h }) ?: return null
        val prep = file.prep
        lay(prep, photo, pictures, map(record["surfaces"]).orEmpty(), l, w, h) // text:value the record's key
        // a figure S5 says was taken out ("v": null) is gone here too, and its `at` is the base of one typed anew
        val seen = stored.readings.mapValues { (_, r) -> Readings.Seen(r.v, r.at) }
        val unsure = prep.actual.filterKeys { it !in seen }
        prep.actual.clear()
        for ((k, s) in seen) s.v?.let { prep.actual[k] = it }
        prep.actual.putAll(unsure)
        val taken = instant(record["captured_at"]) ?: instant(stored.version) ?: Instant.EPOCH // text:value the record's key
        val extra = LinkedHashMap(record.filterKeys { it !in WRITTEN })
        // byte for byte as it was sent, whatever zone this phone is in; and a capture filed to no work goes back so
        if (record["captured_at"] is String) extra["captured_at"] = record["captured_at"] // text:value the record's key
        if ("work" in record && record["work"] == null) extra["work"] = null // text:value the record's key
        // a photo's file never has the five faces a photo never had; any other line of what could not be read is a loss
        val whole = file.problems.size == if (photo) SurveyPrep.SURFACES.size - 1 else 0
        return Room(room, kind, client(record, stored.version, name, email),
            Renames.recordSite(record["site"] as? String).orEmpty(), // text:value the record's key
            (record["project_title"] as? String)?.trim()?.ifEmpty { null } ?: NO_TITLE, // text:value the record's key
            taken, taken.atZone(zone).toLocalDate().toString(), l, w, h, (record["work"] as? Number)?.toInt(), // text:value the record's key
            prep, seen, unsure, stored.version.takeIf { whole }, stored.held, extra)
    }

    /**
     * THE FOUR LINES LIE AT EACH PICTURE'S OWN CORNERS, set and locked, and the old reference goes: the record's lines and
     * its reference are pixels of a view of the 360 that S5 never held. The face's size is the record's `a` x `b`: the
     * laser's own where they agree, else held by a reference that is the whole picture (SurveyRef.ofPicture). A surface
     * with no picture has nothing to lay a line on: its marks stay, its lines are not set.
     */
    private fun lay(prep: SurveyPrep.Prep, photo: Boolean, pictures: Map<String, IntArray>, surfaces: Map<String, Any?>, l: Double, w: Double, h: Double) {
        val fresh = SurveyPrep.fresh(l, w, h)
        for (s in SurveyPrep.SURFACES) {
            val sf = prep.surface(s)
            // a single photo's frame is a measure only when a reference squared it on the phone that sent it
            val measured = SurveyRef.frameFromReference(sf.lines, SurveyRef.of(sf)) != null
            var extra: Map<String, Any?> = sf.extra - SurveyRef.KEY - SurveyPrep.LINES_LOCK
            val own = if (photo && s == SurveyPrep.PHOTO_SURFACE) AsIsPath.PHOTO else s
            val px = pictures[own]
            val ab = map(surfaces[own])
            val a = (ab?.get("a") as? Number)?.toDouble()
            val b = (ab?.get("b") as? Number)?.toDouble()
            if (px == null || a == null || b == null || !(a > 0) || !(b > 0)) {
                sf.lines.putAll(fresh.surface(s).lines)
                for (k in SurveyPrep.SLOTS) sf.set[k] = false
                sf.extra = extra
                continue
            }
            val size = SurveyPrep.size(s, l, w, h)
            val held = if (photo) measured else Math.abs(size[0] - a) > 0.5 || Math.abs(size[1] - b) > 0.5
            // a photo with no measure is `a` x `b` by its lines alone (SurveyPrep.photoSize), so they take that shape to the unit
            val r = if (photo && !held) SurveyPrep.photoRect(a, b, s) else SurveyPrep.photoRect(px[0].toDouble(), px[1].toDouble(), s)
            sf.lines.putAll(SurveyPrep.edgeLines(r))
            for (k in SurveyPrep.SLOTS) sf.set[k] = true
            extra = SurveyPrep.withKey(extra, SurveyPrep.LINES_LOCK, true)
            sf.extra = if (held) SurveyPrep.withKey(extra, SurveyRef.KEY, SurveyRef.ofPicture(r, a, b)) else extra
        }
    }
}

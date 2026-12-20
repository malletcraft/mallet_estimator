package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Msg
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * S2 APK -- THE PHOTO PACK (Amit, 20 Dec 2026): a room's photos with EMPTY, LOCKED marks, in one file the client opens
 * (tap it in WhatsApp or mail, or Import pack), fills in -- figures and notes, and marks of their own -- and sends back
 * as the same kind of file, which Amit imports into the same room. No server, no sign-in; the file travels by share.
 *
 * THE FILE (`.mcftpack`, `application/x-mcftpack`) is a zip of `pack.json` and one `pN.jpg` per photo. The picture is
 * the squared elevation of the face, WITHOUT marks, with the app's usual border around it; a mark's box is stored as
 * FRACTIONS of the face (u = across, v = up, 0..1), so it lands the same whatever size the receiver draws it at.
 * `pack.json`: format, v (the version; a newer one is refused with a message), pack (the id), back (true on a pack
 * sent back by the client), room, customer, title, photos [entry, src, face, marks]; a mark carries id, t, code, x0 x1
 * y0 y1, and when set quad, sub, cat, note, figures {measure key: mm}, and either `locked` (the pack's own) or
 * `client` (added by the client). The pack's own marks are blank on the way out; the client's file carries what they
 * read and wrote.
 *
 * WHERE EACH PART LIVES: this object is pure logic (nothing here touches Android); the zip and the JSON text are the
 * only outside things, and the JSON conversion is handed in. The phone's part -- the picture, the share sheet, the
 * intent filters, the rows it writes -- is app code that calls this.
 *
 * A PACK COMES FROM OUTSIDE, so [open] treats it as untrusted: entry names are checked (no path, no `..`, nothing
 * but the manifest and `.jpg` pictures), every size is counted WHILE it is read, the manifest's nesting is bounded
 * before it is parsed, and a refusal leaves nothing behind.
 *
 * A PROJECT PACK AND A CLIENT PACK (Amit, 20 Dec 2026: "project level / client level import / export pack") are the same
 * file with `scope` "project" or "client" and, in place of the one room, `rooms`: a list of ordinary room packs, each
 * with its own id, back flag and names, whose pictures are re-keyed `r1_p1.jpg` ... so that no two entries meet. It is
 * still version 1 (a room pack is written exactly as before and never carries `scope`); a phone of 0.3.404 reads a
 * project or client pack as "not a pack". The limits are raised only for a file whose FIRST entry, `pack.json`, says it
 * is one of these ([MULTI_ENTRIES] .. [MULTI_MANIFEST]); every other file keeps the room limits.
 */
object RoomPack {
    const val EXT = "mcftpack"
    const val MIME = "application/x-mcftpack"
    /** The format's version; [open] refuses a newer file. */
    const val VERSION = 1
    const val MANIFEST = "pack.json"
    const val FORMAT = "mcftpack"

    /** The mark key that says where a mark came from: [OWN] (it came in the pack, locked) or [CLIENT] (added by the client). */
    const val KEY = "pack"
    const val OWN = "own"
    const val CLIENT = "client"
    /** A client's mark, on Amit's side: the pack id and the mark's id there, so a second import fills the same mark. */
    const val FROM = "packFrom"
    /** The face of a single photo in a pack; a wall's face is its surface name. */
    const val FACE_PHOTO = "photo"
    /** The inset of the pack picture's four lines: the picture is the face with a border of 0.06 of the face on every
     *  side (the app's `FaceWriter.ELEV_MARGIN`), so the face is 1 / 1.12 of the picture and each border 0.06 / 1.12 of it. */
    const val MARGIN_INSET = 0.06 / 1.12

    const val MAX_ENTRIES = 64
    const val MAX_PICTURE = 6 * 1024 * 1024
    const val MAX_TOTAL = 48L * 1024 * 1024
    const val MAX_MANIFEST = 2 * 1024 * 1024
    const val MAX_PHOTOS = 40
    const val MAX_MARKS = 400
    const val MAX_FIGURES = 40
    const val MAX_DEPTH = 12
    const val NAME_MAX = 120
    /** The least a box may span, in millionths of the face: smaller than that is not a box. */
    const val MIN_UNITS = 100L
    const val MAX_FIGURE_MM = 1e6

    /** The manifest keys of a project or client pack: [SCOPE] (absent on a room pack) and [ROOMS], a list of room packs. */
    const val SCOPE = "scope"
    const val ROOMS = "rooms"
    const val SCOPE_ROOM = "room"
    const val SCOPE_PROJECT = "project"
    const val SCOPE_CLIENT = "client"

    /** The limits of a project or client pack, raised from the room's: rooms and pictures in all, entries (the pictures
     *  and `pack.json`), bytes in all and the manifest. The room pack's own caps on one picture, one room's photos, one
     *  picture's marks and the nesting still hold for every picture and every room inside. */
    const val MULTI_ROOMS = 120
    const val MULTI_PICTURES = 600
    const val MULTI_ENTRIES = MULTI_PICTURES + 1
    const val MULTI_TOTAL = 256L * 1024 * 1024
    const val MULTI_MANIFEST = 8 * 1024 * 1024

    // ---- the shape of a pack ------------------------------------------------------------------------------------

    /** A mark: its box and its four-corner shape as fractions of the face, [own] when it came in the pack. */
    class PMark(
        val id: String, val t: String, val code: String,
        val x0: Double, val x1: Double, val y0: Double, val y1: Double,
        val own: Boolean,
        val quad: List<List<Double>>? = null,
        val sub: String? = null,
        val cat: String? = null,
        val note: String = "",
        val figures: Map<String, Double> = emptyMap(),
    )

    /** One picture: its entry in the zip, the capture it comes from ([src], the sender's id), its [face], its marks. */
    class PPhoto(val entry: String, val src: String, val face: String, val marks: List<PMark>)

    /** A pack. A room pack has [photos] and no [rooms]; a project or client pack ([scope]) has [rooms], each a room pack,
     *  and its own [photos] are empty -- its [customer] and [title] are the first room's (the title only for a project). */
    class Pack(
        val id: String, val back: Boolean, val room: String, val customer: String, val title: String, val photos: List<PPhoto>,
        val scope: String = SCOPE_ROOM, val rooms: List<Pack> = emptyList(),
    )

    /** A pack too big for the file's limits; thrown while it is WRITTEN, so no file is left half made. */
    class TooBig : Exception()

    /** Where a pack's picture came to this phone from; kept beside the capture so a return pack can say so. */
    class Origin(val pack: String, val src: String, val face: String, val room: String, val customer: String, val title: String) {
        fun matches(packId: String, ph: PPhoto): Boolean = pack == packId && src == ph.src && face == ph.face
    }

    /** A capture the phone holds, as the importer needs to see it. */
    class Held(val id: String, val origin: Origin? = null)

    /** A capture and its prep, as [build] needs to see it ([l], [w], [h] the room's size in mm, NaN when unset). */
    class Capt(val id: String, val photo: Boolean, val prep: SurveyPrep.Prep, val l: Double, val w: Double, val h: Double, val origin: Origin? = null)

    /** Which capture's picture an entry is, and how it is made: [reuse] says the capture's own stored picture IS the pack picture. */
    class Pick(val captureId: String, val surface: String, val photo: Boolean, val reuse: Boolean)

    class Built(val pack: Pack, val picks: Map<String, Pick>)

    class Merged(val filled: Int = 0, val added: Int = 0, val kept: Int = 0) {
        operator fun plus(o: Merged): Merged = Merged(filled + o.filled, added + o.added, kept + o.kept)
        fun any(): Boolean = filled + added + kept > 0
    }

    /** What importing does with one picture of a pack. */
    sealed class Act(val photo: PPhoto) {
        class New(photo: PPhoto) : Act(photo)
        class Merge(photo: PPhoto, val heldId: String) : Act(photo)
        class Skip(photo: PPhoto) : Act(photo)
    }

    sealed class Opened {
        class Ok(val pack: Pack, val files: Map<String, File>) : Opened()
        class Refused(val why: Msg) : Opened()
    }

    private class Refusal(val why: Msg) : Exception()

    private class Budget(var left: Long)

    private val NOT_A_PACK: Msg = { tx -> tx.app_msg_pack_not_a_pack }
    private val UNSAFE: Msg = { tx -> tx.app_msg_pack_unsafe }
    private val NEWER: Msg = { tx -> tx.app_msg_pack_newer }
    private val ALREADY: Msg = { tx -> tx.app_msg_pack_already_here }
    private val NOTHING: Msg = { tx -> tx.app_msg_pack_nothing_new }

    /** A mark that came in a pack stays where it was drawn: moved, resized, retyped and deleted never; measured and noted, yes. */
    fun owns(e: SurveyPrep.Mark): Boolean = e.extra[KEY] == OWN

    // ---- small checks, written by hand so that no pattern literal stands in this file ----------------------------

    private fun alnum(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9'

    private fun idOk(s: String, max: Int): Boolean = s.isNotEmpty() && s.length <= max && s.all { alnum(it) || it == '_' || it == '-' }

    private fun entryOk(n: String): Boolean =
        n.isNotEmpty() && n.length <= 64 && alnum(n[0]) && !n.contains("..") && n.all { alnum(it) || it == '.' || it == '_' || it == '-' }

    private fun codeOk(c: String): Boolean {
        var i = 0
        while (i < c.length && c[i] in 'A'..'Z') i++
        val digits = c.length - i
        return i in 1..12 && digits in 1..5 && c.substring(i).all { it in '0'..'9' }
    }

    private fun keyOk(k: String): Boolean = k.isNotEmpty() && k.length <= 24 && k.all { alnum(it) || it == '_' }

    /** A mark type of a wall: a pack's picture is a wall's, whatever face it came from. */
    private fun typeOk(t: String): Boolean = SurveyPrep.types(SurveyPrep.PHOTO_SURFACE).any { it.letter == t }

    private fun faceOk(face: String): Boolean = face == FACE_PHOTO || face in SurfaceOrder.WALLS

    private fun plain(cp: Int): Boolean {
        if (Character.isISOControl(cp)) return false
        val ty = Character.getType(cp)
        return ty != Character.FORMAT.toInt() && ty != Character.LINE_SEPARATOR.toInt() &&
            ty != Character.PARAGRAPH_SEPARATOR.toInt() && ty != Character.SURROGATE.toInt() && ty != Character.UNASSIGNED.toInt()
    }

    /** [s] without what a line of text must not hold, cut to [max] code points and trimmed; a newline stays when [keepNewlines]. */
    private fun scrub(s: String, max: Int, keepNewlines: Boolean): String {
        val out = StringBuilder()
        var n = 0
        var i = 0
        while (i < s.length && n < max) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            if ((keepNewlines && cp == 10) || plain(cp)) { out.appendCodePoint(cp); n++ }
        }
        return out.toString().trim()
    }

    private fun fit(s: String): String = scrub(s, NAME_MAX, false)

    private fun clean(v: Any?, max: Int): String = (v as? String)?.let { scrub(it, max, true) }.orEmpty()

    /** A name as written, or null: a name is refused, never cut. */
    private fun name(v: Any?): String? {
        val s = (v as? String)?.trim() ?: return null
        return if (s.isNotEmpty() && scrub(s, NAME_MAX, false) == s) s else null
    }

    private fun num(v: Any?): Double? = (v as? Number)?.toDouble()?.takeIf { it.isFinite() }

    private fun micro(v: Double): Long = Math.round(v.coerceIn(-1.0, 2.0) * 1e6)

    /** A box in whole millionths: ordered, and [MIN_UNITS] across unless it is a spot (a spot is re-centred when placed). */
    private fun box(x0: Double, x1: Double, y0: Double, y1: Double, spot: Boolean): DoubleArray? {
        val p0 = micro(x0); val p1 = micro(x1); val q0 = micro(y0); val q1 = micro(y1)
        val lx = minOf(p0, p1); val hx = maxOf(p0, p1); val ly = minOf(q0, q1); val hy = maxOf(q0, q1)
        if (!spot && (hx - lx < MIN_UNITS || hy - ly < MIN_UNITS)) return null
        return doubleArrayOf(lx / 1e6, hx / 1e6, ly / 1e6, hy / 1e6)
    }

    private fun jpeg(b: ByteArray): Boolean = b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()

    /** False when the manifest nests deeper than [MAX_DEPTH]: looked at BEFORE the text is parsed, strings skipped. */
    private fun shallow(text: String): Boolean {
        var depth = 0
        var inStr = false
        var esc = false
        for (c in text) {
            if (inStr) {
                if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false
            } else if (c == '"') inStr = true
            else if (c == '[' || c == '{') { depth++; if (depth > MAX_DEPTH) return false }
            else if (c == ']' || c == '}') depth--
        }
        return true
    }

    private fun asMap(v: Any?): Map<String, Any?>? {
        if (v !is Map<*, *>) return null
        val out = LinkedHashMap<String, Any?>()
        v.forEach { (k, x) -> if (k is String) out[k] = x }
        return out
    }

    private fun quadOf(v: Any?, t: String): List<List<Double>>? {
        if (!Quad.mayHave(t)) return null
        return Quad.read(v)?.map { listOf(it[0], it[1]) }
    }

    /** The figures a mark carries: null when the object is not one or holds too many; a bad entry is left out. */
    private fun figuresOf(v: Any?): Map<String, Double>? {
        if (v == null) return emptyMap()
        val m = asMap(v) ?: return null
        if (m.size > MAX_FIGURES) return null
        val out = LinkedHashMap<String, Double>()
        m.forEach { (k, x) ->
            val d = num(x)
            if (keyOk(k) && d != null && d > 0.0 && d <= MAX_FIGURE_MM) out[k] = d
        }
        return out
    }

    // ---- the manifest, to and from plain maps --------------------------------------------------------------------

    private fun markMap(k: PMark): Map<String, Any?> {
        val m = linkedMapOf<String, Any?>("id" to k.id, "t" to k.t, "code" to k.code, "x0" to k.x0, "x1" to k.x1, "y0" to k.y0, "y1" to k.y1)
        if (k.quad != null) m[Quad.KEY] = k.quad
        if (k.sub != null) m[Trades.KEY_SUB] = k.sub
        if (k.cat != null) m[Trades.KEY_CAT] = k.cat
        if (k.note.isNotEmpty()) m[MarkLife.KEY_NOTE] = k.note
        if (k.figures.isNotEmpty()) m["figures"] = k.figures
        if (k.own) { m[SurveyPrep.LOCKED] = true } else { m[CLIENT] = true }
        return m
    }

    /** One room pack as plain maps: what a room pack's manifest holds after `format` and `v`, and what each of `rooms` is. */
    private fun roomMap(pack: Pack): Map<String, Any?> {
        val photos = pack.photos.map { ph ->
            linkedMapOf<String, Any?>("entry" to ph.entry, "src" to ph.src, "face" to ph.face, "marks" to ph.marks.map { markMap(it) })
        }
        return linkedMapOf<String, Any?>(
            "pack" to pack.id, "back" to pack.back,
            "room" to pack.room, "customer" to pack.customer, "title" to pack.title, "photos" to photos,
        )
    }

    /** The pack as plain maps and lists, ready for the JSON text. A project or client pack names its [SCOPE] and lists its [ROOMS]. */
    fun manifest(pack: Pack): Map<String, Any?> {
        val m = linkedMapOf<String, Any?>("format" to FORMAT, "v" to VERSION)
        if (pack.rooms.isEmpty()) {
            m.putAll(roomMap(pack))
        } else {
            m[SCOPE] = pack.scope
            m[ROOMS] = pack.rooms.map { roomMap(it) }
        }
        return m
    }

    /** The pictures of [pack], in order: a room pack's own, a project or client pack's across its rooms. */
    fun photosOf(pack: Pack): List<PPhoto> = if (pack.rooms.isEmpty()) pack.photos else pack.rooms.flatMap { it.photos }

    private fun markOf(v: Any?): PMark? {
        val m = asMap(v) ?: return null
        val id = m["id"] as? String ?: return null
        val t = m["t"] as? String ?: return null
        val code = m["code"] as? String ?: return null
        if (!idOk(id, 32) || !typeOk(t) || !codeOk(code)) return null
        val x0 = num(m["x0"]) ?: return null
        val x1 = num(m["x1"]) ?: return null
        val y0 = num(m["y0"]) ?: return null
        val y1 = num(m["y1"]) ?: return null
        val b = box(x0, x1, y0, y1, SurveyPrep.isSpot(t)) ?: return null
        val figures = figuresOf(m["figures"]) ?: return null
        return PMark(
            id, t, code, b[0], b[1], b[2], b[3], own = m[CLIENT] != true,
            quad = quadOf(m[Quad.KEY], t),
            sub = (m[Trades.KEY_SUB] as? String)?.takeIf { idOk(it, 24) },
            cat = (m[Trades.KEY_CAT] as? String)?.takeIf { idOk(it, 24) },
            note = clean(m[MarkLife.KEY_NOTE], MarkLife.NOTE_MAX),
            figures = figures,
        )
    }

    private fun photoOf(v: Any?): PPhoto? {
        val m = asMap(v) ?: return null
        val entry = m["entry"] as? String ?: return null
        val src = m["src"] as? String ?: return null
        val face = m["face"] as? String ?: return null
        if (!entryOk(entry) || !entry.endsWith(".jpg") || !idOk(src, 64) || !faceOk(face)) return null
        val raw = m["marks"] as? List<*> ?: return null
        if (raw.size > MAX_MARKS) return null
        val ids = HashSet<String>()
        val codes = HashSet<String>()
        val marks = ArrayList<PMark>()
        for (x in raw) {
            val k = markOf(x) ?: continue
            if (ids.add(k.id) && codes.add(k.code)) marks.add(k)
        }
        return PPhoto(entry, src, face, marks)
    }

    /** The pack a manifest map describes, or null when it is not one: a malformed picture spoils the pack, a malformed mark only itself. */
    fun pack(m: Map<String, Any?>): Pack? {
        val id = m["pack"] as? String ?: return null
        if (!idOk(id, 64)) return null
        val room = name(m["room"]) ?: return null
        val title = name(m["title"]) ?: return null
        val customer = name(m["customer"]) ?: title
        val raw = m["photos"] as? List<*> ?: return null
        if (raw.isEmpty() || raw.size > MAX_PHOTOS) return null
        val photos = ArrayList<PPhoto>()
        val entries = HashSet<String>()
        val sources = HashSet<String>()
        for (x in raw) {
            val ph = photoOf(x) ?: return null
            if (!entries.add(ph.entry.lowercase()) || !sources.add(ph.src + ":" + ph.face)) return null
            photos.add(ph)
        }
        return Pack(id, m["back"] == true, room, customer, title, photos)
    }

    /**
     * The project or client pack a manifest map describes ([scope] says which), or null when it is not one: `rooms` is a
     * list of room packs (at least one, at most [MULTI_ROOMS]), no two with the same id or the same picture entry, and
     * [MULTI_PICTURES] pictures at most in all. The container's customer is the first room's; its title too, for a project.
     */
    private fun multi(m: Map<String, Any?>, scope: String): Pack? {
        val raw = m[ROOMS] as? List<*> ?: return null
        if (raw.isEmpty() || raw.size > MULTI_ROOMS) return null
        val rooms = ArrayList<Pack>()
        val ids = HashSet<String>()
        val entries = HashSet<String>()
        for (x in raw) {
            val r = pack(asMap(x) ?: return null) ?: return null
            if (!ids.add(r.id)) return null
            for (ph in r.photos) if (!entries.add(ph.entry.lowercase())) return null
            rooms.add(r)
        }
        if (entries.size > MULTI_PICTURES) return null
        val first = rooms[0]
        return Pack("", false, "", first.customer, if (scope == SCOPE_PROJECT) first.title else "", emptyList(), scope, rooms)
    }

    // ---- the zip --------------------------------------------------------------------------------------------------

    /**
     * The file, written to [out]: `pack.json` first, then each picture named in [pack], got one at a time from [picture]
     * (one it cannot give is a bug of the caller's). A project or client pack is held to its limits as it is written --
     * the manifest, one picture, the total -- and [TooBig] is thrown when one is passed; a room pack is written as it
     * always was, with no check.
     */
    fun writeTo(out: OutputStream, pack: Pack, encode: (Map<String, Any?>) -> String, picture: (String) -> ByteArray) {
        val many = pack.rooms.isNotEmpty()
        val head = encode(manifest(pack)).toByteArray(Charsets.UTF_8)
        if (many && head.size > MULTI_MANIFEST) throw TooBig()
        var total = head.size.toLong()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry(MANIFEST))
            z.write(head)
            z.closeEntry()
            for (ph in photosOf(pack)) {
                val bytes = picture(ph.entry)
                total += bytes.size
                if (many && (bytes.size > MAX_PICTURE || total > MULTI_TOTAL)) throw TooBig()
                z.putNextEntry(ZipEntry(ph.entry))
                z.write(bytes)
                z.closeEntry()
            }
        }
    }

    /** The file: `pack.json` first, then each picture named in [pack] (a picture missing from [pictures] is a bug of the caller's). */
    fun write(pack: Pack, pictures: Map<String, ByteArray>, encode: (Map<String, Any?>) -> String): ByteArray {
        val out = ByteArrayOutputStream()
        writeTo(out, pack, encode) { pictures.getValue(it) }
        return out.toByteArray()
    }

    private fun readBounded(zin: InputStream, max: Int, budget: Budget): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = zin.read(buf)
            if (n < 0) break
            total += n
            budget.left -= n
            if (total > max || budget.left < 0) throw Refusal(UNSAFE)
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun fail(made: List<File>, why: Msg): Opened {
        made.forEach { runCatching { it.delete() } }
        return Opened.Refused(why)
    }

    /** Whether a manifest map says its file is a project or client pack of a version this phone reads; only that raises the limits. */
    private fun manyOf(map: Map<String, Any?>?): Boolean {
        if (map == null || map["format"] != FORMAT) return false
        val v = map["v"]
        val version = if (v is Int) v.toLong() else if (v is Long) v else return false
        if (version < 1 || version > VERSION) return false
        return (map[SCOPE] == SCOPE_PROJECT || map[SCOPE] == SCOPE_CLIENT) && map[ROOMS] is List<*>
    }

    /**
     * Opens a pack from [input], writing its pictures into [dir] (a new, empty folder of the caller's) and reading
     * its manifest through [parse] (JSON text to a map, null when it is not JSON). Any refusal leaves [dir] as it was.
     */
    fun open(input: InputStream, dir: File, parse: (String) -> Map<String, Any?>?): Opened {
        val made = ArrayList<File>()
        try {
            var manifest: ByteArray? = null
            var parsed: Map<String, Any?>? = null
            val seen = HashSet<String>()
            val budget = Budget(MAX_TOTAL)
            var maxEntries = MAX_ENTRIES
            var count = 0
            ZipInputStream(input).use { zin ->
                while (true) {
                    val e = zin.nextEntry ?: break
                    count++
                    val n = e.name
                    if (count > maxEntries || e.isDirectory || !entryOk(n) || !seen.add(n.lowercase())) throw Refusal(UNSAFE)
                    if (n == MANIFEST) {
                        // Read at the project pack's bound, looked at once (its nesting first, then the reader, once): only
                        // a manifest that says it is a project or client pack lifts the entry and byte limits for the rest.
                        val data = readBounded(zin, MULTI_MANIFEST, budget)
                        val text = String(data, Charsets.UTF_8)
                        if (!shallow(text)) throw Refusal(UNSAFE)
                        val map = parse(text)
                        if (manyOf(map)) {
                            maxEntries = MULTI_ENTRIES
                            budget.left += MULTI_TOTAL - MAX_TOTAL
                        } else if (data.size > MAX_MANIFEST) throw Refusal(UNSAFE)
                        manifest = data
                        parsed = map
                    } else if (n.endsWith(".jpg")) {
                        val bytes = readBounded(zin, MAX_PICTURE, budget)
                        if (!jpeg(bytes)) throw Refusal(UNSAFE)
                        val f = File(dir, n)
                        made.add(f)
                        f.writeBytes(bytes)
                    } else throw Refusal(UNSAFE)
                }
            }
            if (manifest == null) throw Refusal(NOT_A_PACK)
            val map = parsed ?: throw Refusal(NOT_A_PACK)
            if (map["format"] != FORMAT) throw Refusal(NOT_A_PACK)
            val v = map["v"]
            val version = if (v is Int) v.toLong() else if (v is Long) v else throw Refusal(NOT_A_PACK)
            if (version > VERSION) throw Refusal(NEWER)
            if (version < 1) throw Refusal(NOT_A_PACK)
            val scope = map[SCOPE]
            val pack = (
                if (scope == null || scope == SCOPE_ROOM) pack(map)
                else if (scope == SCOPE_PROJECT || scope == SCOPE_CLIENT) multi(map, scope as String)
                else null
                ) ?: throw Refusal(NOT_A_PACK)
            val files = LinkedHashMap<String, File>()
            for (ph in photosOf(pack)) files[ph.entry] = made.firstOrNull { it.name == ph.entry } ?: throw Refusal(NOT_A_PACK)
            made.filter { it.name !in files.keys }.forEach { runCatching { it.delete() } }
            return Opened.Ok(pack, files)
        } catch (r: Refusal) {
            return fail(made, r.why)
        } catch (e: Exception) {
            return fail(made, UNSAFE)
        }
    }

    // ---- making a pack from a room ---------------------------------------------------------------------------------

    /** A figure the prep holds for [e], keyed by its measure key alone; only what the mark asks for, only a real reading. */
    private fun readings(prep: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark, f: SurveyPrep.Frame): Map<String, Double> {
        val out = LinkedHashMap<String, Double>()
        val head = e.code + "."
        for (key in prep.keysOf(s, e, f.a, f.b)) {
            if (out.size >= MAX_FIGURES) break
            if (!key.startsWith(head)) continue
            val k = key.substring(head.length)
            val v = prep.actual[key] ?: continue
            if (keyOk(k) && v.isFinite() && v > 0.0 && v <= MAX_FIGURE_MM) out[k] = v
        }
        return out
    }

    private fun carry(c: Capt, s: String, e: SurveyPrep.Mark, f: SurveyPrep.Frame, back: Boolean): PMark? {
        if (!idOk(e.id, 32) || !typeOk(e.t) || !codeOk(e.code)) return null
        val b = box(e.x0 / f.a, e.x1 / f.a, e.y0 / f.b, e.y1 / f.b, SurveyPrep.isSpot(e.t)) ?: return null
        return PMark(
            e.id, e.t, e.code, b[0], b[1], b[2], b[3], own = !back || owns(e),
            quad = Quad.of(e)?.map { listOf(it[0], it[1]) },
            sub = Trades.subOf(e.extra)?.takeIf { idOk(it, 24) },
            cat = Trades.catOf(e.extra)?.takeIf { idOk(it, 24) },
            note = if (back) scrub(MarkLife.noteOf(e.extra), MarkLife.NOTE_MAX, true) else "",
            figures = if (back) readings(c.prep, s, e, f) else emptyMap(),
        )
    }

    /** The survey marks of surface [s] that go in a pack, or null when its picture cannot be squared. A room's own export is blank; [back] carries what the client read and wrote, and Notes. */
    private fun marksOf(c: Capt, s: String, back: Boolean): List<PMark>? {
        val sf = c.prep.surfaces[s] ?: return null
        val f = SurveyPrep.frameOf(s, c.prep, c.l, c.w, c.h) ?: return null
        if (!(f.a.isFinite() && f.b.isFinite() && f.a > 0.0 && f.b > 0.0)) return null
        val out = ArrayList<PMark>()
        for (e in sf.marks) {
            if (out.size >= MAX_MARKS) break
            if (Layers.of(e.extra) != Layers.SURVEY || MarkLife.lifeOf(e) != MarkLife.EXIST) continue
            if (!back && MarkLife.isNote(e)) continue
            val k = carry(c, s, e, f, back) ?: continue
            out.add(k)
        }
        return out
    }

    private fun entryName(n: Int): String = "p" + n + ".jpg"

    /** A pack made from what the client holds of a pack: every picture of that pack, as they now stand, marked [Pack.back]. */
    private fun rebuild(origin: Origin, captures: List<Capt>): Built? {
        val photos = ArrayList<PPhoto>()
        val picks = LinkedHashMap<String, Pick>()
        val seen = HashSet<String>()
        for (c in captures.filter { it.origin?.pack == origin.pack }.asReversed()) {
            val o = c.origin ?: continue
            if (!seen.add(o.src + ":" + o.face)) continue
            val marks = marksOf(c, SurveyPrep.PHOTO_SURFACE, true) ?: continue
            val entry = entryName(photos.size + 1)
            photos.add(PPhoto(entry, o.src, o.face, marks))
            picks[entry] = Pick(c.id, SurveyPrep.PHOTO_SURFACE, true, true)
        }
        if (photos.isEmpty()) return null
        return Built(Pack(origin.pack, true, origin.room, origin.customer, origin.title, photos), picks)
    }

    /** A pack made from a room of the phone's own: its walls (the newest 360 capture's, those with four lines set), then its single photos. */
    private fun fresh(room: String, customer: String, title: String, captures: List<Capt>, packId: String): Built? {
        if (!idOk(packId, 64)) return null
        val roomName = name(fit(room)) ?: return null
        val titleName = name(fit(title)) ?: return null
        val customerName = name(fit(customer)) ?: titleName
        val mine = captures.filter { it.origin == null && idOk(it.id, 64) }
        val photos = ArrayList<PPhoto>()
        val picks = LinkedHashMap<String, Pick>()
        val tour = mine.firstOrNull { !it.photo }
        if (tour != null) {
            for (s in SurfaceOrder.WALLS) {
                val sf = tour.prep.surfaces[s] ?: continue
                if (!sf.done()) continue
                val marks = marksOf(tour, s, false) ?: continue
                val entry = entryName(photos.size + 1)
                photos.add(PPhoto(entry, tour.id, s, marks))
                picks[entry] = Pick(tour.id, s, false, false)
            }
        }
        for (c in mine.filter { it.photo }.asReversed()) {
            if (photos.size >= MAX_PHOTOS) break
            val marks = marksOf(c, SurveyPrep.PHOTO_SURFACE, false) ?: continue
            val entry = entryName(photos.size + 1)
            photos.add(PPhoto(entry, c.id, FACE_PHOTO, marks))
            picks[entry] = Pick(c.id, SurveyPrep.PHOTO_SURFACE, true, false)
        }
        if (photos.isEmpty()) return null
        return Built(Pack(packId, false, roomName, customerName, titleName, photos), picks)
    }

    /**
     * The pack of one room. [captures] are the room's, newest first. On the client's phone (any capture came from a
     * pack) it is the pack sent BACK; on the phone that makes packs it is a new one under [packId]. Null when there is
     * nothing to pack.
     */
    fun build(room: String, customer: String, title: String, captures: List<Capt>, packId: String): Built? {
        val origin = captures.firstNotNullOfOrNull { it.origin }
        return if (origin != null) rebuild(origin, captures) else fresh(room, customer, title, captures, packId)
    }

    /**
     * Every pack of one room, for a project or client pack. A room of the phone's own is one pack under [packId]; a
     * room that holds pictures taken in from packs is one pack sent BACK for each pack they came from -- two when two
     * packs were merged into one room -- in the order the packs first appear. Empty when there is nothing to pack.
     */
    fun buildAll(room: String, customer: String, title: String, captures: List<Capt>, packId: String): List<Built> {
        val origins = captures.mapNotNull { it.origin }.distinctBy { it.pack }
        if (origins.isNotEmpty()) return origins.mapNotNull { rebuild(it, captures) }
        return listOfNotNull(fresh(room, customer, title, captures, packId))
    }

    /** Whether the packs of these rooms fit one project or client pack: [MULTI_ROOMS] rooms and [MULTI_PICTURES] pictures at most. */
    fun fits(builts: List<Built>): Boolean = builts.size <= MULTI_ROOMS && builts.sumOf { it.pack.photos.size } <= MULTI_PICTURES

    /**
     * One project or client pack ([scope]) from the room packs [builts], in the order they are to travel. Each room
     * keeps its own pack, id and names; its pictures are re-keyed `r1_p1.jpg` ... so that no two rooms' entries meet,
     * and the picks follow. A room pack whose id is already in is left out (the same pack twice would be one). Null when
     * [scope] is neither project nor client, nothing is left, or the rooms do not [fits].
     */
    fun assemble(scope: String, builts: List<Built>): Built? {
        if (scope != SCOPE_PROJECT && scope != SCOPE_CLIENT) return null
        if (!fits(builts)) return null
        val ids = HashSet<String>()
        val rooms = ArrayList<Pack>()
        val picks = LinkedHashMap<String, Pick>()
        for (b in builts) {
            if (!ids.add(b.pack.id)) continue
            val prefix = "r" + (rooms.size + 1) + "_"
            val photos = b.pack.photos.map { ph -> PPhoto(prefix + ph.entry, ph.src, ph.face, ph.marks) }
            for (i in photos.indices) picks[photos[i].entry] = b.picks.getValue(b.pack.photos[i].entry)
            rooms.add(Pack(b.pack.id, b.pack.back, b.pack.room, b.pack.customer, b.pack.title, photos))
        }
        if (rooms.isEmpty()) return null
        val first = rooms[0]
        val title = if (scope == SCOPE_PROJECT) first.title else ""
        return Built(Pack("", false, "", first.customer, title, emptyList(), scope, rooms), picks)
    }

    // ---- taking a pack in ----------------------------------------------------------------------------------------

    /** Puts a mark in its place on the face: a spot is re-centred to the usual spot size, any other box is the fractions times the face. */
    private fun place(e: SurveyPrep.Mark, k: PMark, f: SurveyPrep.Frame) {
        if (SurveyPrep.isSpot(k.t)) {
            val cx = (k.x0 + k.x1) / 2.0 * f.a
            val cy = (k.y0 + k.y1) / 2.0 * f.b
            val r = SurveyPrep.SPOT / 2.0
            e.x0 = cx - r; e.x1 = cx + r; e.y0 = cy - r; e.y1 = cy + r
        } else {
            e.x0 = k.x0 * f.a; e.x1 = k.x1 * f.a; e.y0 = k.y0 * f.b; e.y1 = k.y1 * f.b
        }
    }

    /**
     * The client's capture of one pack picture: a single photo with its four lines set and locked at the picture's
     * margin, the pack's marks laid on it -- the pack's own LOCKED, a client's own mark (a pack sent back) not -- and
     * their figures in. [w] and [h] are the picture's size in pixels.
     */
    fun toPrep(photo: PPhoto, w: Int, h: Int): SurveyPrep.Prep? {
        if (w < 1 || h < 1) return null
        val s = SurveyPrep.PHOTO_SURFACE
        val prep = SurveyPrep.freshPhoto(w, h, MARGIN_INSET)
        val sf = prep.surface(s)
        for (slot in SurveyPrep.SLOTS) sf.set[slot] = true
        sf.extra = SurveyPrep.withKey(sf.extra, SurveyPrep.LINES_LOCK, true)
        val f = SurveyPrep.frameOf(s, prep, Double.NaN, Double.NaN, Double.NaN) ?: return null
        for (k in photo.marks) {
            var extra: Map<String, Any?> = MarkTypes.withSub(emptyMap(), k.t, s, k.sub)
            extra = SurveyPrep.withKey(extra, KEY, if (k.own) OWN else CLIENT)
            if (k.own) extra = SurveyPrep.withKey(extra, SurveyPrep.LOCKED, true)
            if (k.quad != null && Quad.mayHave(k.t)) extra = SurveyPrep.withKey(extra, Quad.KEY, k.quad)
            extra = MarkLife.withNote(extra, k.note, false)
            val e = SurveyPrep.Mark(k.id, k.t, k.code, 0.0, 0.0, 0.0, 0.0, extra)
            place(e, k, f)
            if (k.cat != null && Trades.takesCat(e)) Trades.setCat(e, k.cat)
            sf.marks.add(e)
            val asked = prep.keysOf(s, e, f.a, f.b).toSet()
            for ((key, v) in k.figures) {
                val full = k.code + "." + key
                if (full in asked) prep.actual[full] = v
            }
        }
        return prep
    }

    /** What importing [pack] does with each of its pictures, given the captures [held] on this phone. */
    fun plan(pack: Pack, held: List<Held>): List<Act> = pack.photos.map { ph ->
        val original = if (pack.back) held.firstOrNull { it.id == ph.src && it.origin == null } else null
        if (original != null) Act.Merge(ph, original.id)
        else if (held.any { it.origin?.matches(pack.id, ph) == true }) Act.Skip(ph)
        else Act.New(ph)
    }

    /**
     * [plan] for a room pack inside a project or client pack, which asks nothing and makes no copy: a picture already
     * on this phone -- one of its own captures the pack was made from, or one taken in from a pack of ANY id with the
     * same sender id and face -- is a [Act.Skip], not made twice; a pack sent back still merges into its original.
     */
    fun planIn(pack: Pack, held: List<Held>): List<Act> = plan(pack, held).map { act ->
        if (act is Act.New && held.any { h -> here(h, act.photo) }) Act.Skip(act.photo) else act
    }

    private fun here(h: Held, ph: PPhoto): Boolean {
        val o = h.origin
        return if (o == null) h.id == ph.src else o.src == ph.src && o.face == ph.face
    }

    /** Fills [e] with what [k] carries and the mark has not got: a figure or note it holds already is KEPT, whatever [k] says. */
    private fun fill(prep: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark, k: PMark, f: SurveyPrep.Frame): Merged {
        var filled = 0
        var kept = 0
        val asked = prep.keysOf(s, e, f.a, f.b).toSet()
        for ((key, v) in k.figures) {
            val full = e.code + "." + key
            if (full !in asked) continue
            val have = prep.actual[full]
            if (have == null || !(have > 0.0)) { prep.actual[full] = v; filled++ }
            else if (Math.abs(have - v) > 0.5) kept++
        }
        if (k.note.isNotEmpty()) {
            val want = MarkLife.noteOf(MarkLife.withNote(emptyMap(), k.note, false))
            val have = MarkLife.noteOf(e.extra)
            if (have.isEmpty()) { MarkLife.setNote(e, k.note, false); filled++ }
            else if (have != want) kept++
        }
        return Merged(filled, 0, kept)
    }

    /**
     * Merges one picture of a pack sent back into [prep], the capture it came from ([photo]'s face is the wall, or the
     * single photo). The pack's own marks are matched by id and only FILLED -- never moved, never overwritten -- and the
     * client's marks are added with a fresh id and this prep's own code, tagged [CLIENT]; a mark added by an earlier
     * import of the same pack is found again by [FROM] and filled, never added twice. [newId] hands out the ids.
     */
    fun merge(prep: SurveyPrep.Prep, l: Double, w: Double, h: Double, photo: PPhoto, packId: String, newId: () -> String = { FacePrep.newId() }): Merged {
        val wantPhoto = photo.face == FACE_PHOTO
        if (SurveyPrep.isPhoto(prep) != wantPhoto) return Merged()
        val s = if (wantPhoto) SurveyPrep.PHOTO_SURFACE else photo.face
        val sf = prep.surfaces[s] ?: return Merged()
        if (!wantPhoto && !sf.done()) return Merged()
        val f = SurveyPrep.frameOf(s, prep, l, w, h) ?: return Merged()
        if (!(f.a.isFinite() && f.b.isFinite() && f.a > 0.0 && f.b > 0.0)) return Merged()
        var total = Merged()
        for (k in photo.marks) {
            if (k.own) {
                val e = sf.marks.firstOrNull { it.id == k.id && it.t == k.t } ?: continue
                total += fill(prep, s, e, k, f)
                continue
            }
            val from = packId + ":" + k.id
            val have = sf.marks.firstOrNull { it.extra[FROM] == from }
            if (have != null) {
                total += fill(prep, s, have, k, f)
                continue
            }
            var id = newId()
            var tries = 0
            while (prep.markById(id) != null && tries < 1000) { id = newId(); tries++ }
            if (prep.markById(id) != null) continue
            val e = prep.addMark(s, k.t, f.a, f.b, id, k.sub)
            place(e, k, f)
            val x = LinkedHashMap<String, Any?>(e.extra)
            x[KEY] = CLIENT
            x[FROM] = from
            if (k.quad != null && Quad.mayHave(k.t)) x[Quad.KEY] = k.quad
            e.extra = x
            if (k.cat != null && Trades.takesCat(e)) Trades.setCat(e, k.cat)
            fill(prep, s, e, k, f)
            total += Merged(0, 1, 0)
        }
        return total
    }

    /** The name an imported room takes: [room] itself when no room of the project has it, else its [copy] form, numbered while that is taken too. */
    fun copyName(room: String, taken: Collection<String>, copy: (String) -> String): String {
        val used = taken.map { it.trim().lowercase() }.toSet()
        if (room.trim().lowercase() !in used) return room
        val first = copy(room)
        if (first.trim().lowercase() !in used) return first
        for (n in 2..taken.size + 2) {
            val c = first + " " + n
            if (c.trim().lowercase() !in used) return c
        }
        return first + " " + (taken.size + 3)
    }

    // ---- where a capture came from -------------------------------------------------------------------------------

    fun originOf(pack: Pack, photo: PPhoto): Origin = Origin(pack.id, photo.src, photo.face, pack.room, pack.customer, pack.title)

    fun originMap(o: Origin): Map<String, Any?> =
        linkedMapOf<String, Any?>("pack" to o.pack, "src" to o.src, "face" to o.face, "room" to o.room, "customer" to o.customer, "title" to o.title)

    /** The origin a sidecar map holds, or null when it is not a good one. */
    fun origin(m: Map<String, Any?>): Origin? {
        val pack = m["pack"] as? String ?: return null
        val src = m["src"] as? String ?: return null
        val face = m["face"] as? String ?: return null
        if (!idOk(pack, 64) || !idOk(src, 64) || !faceOk(face)) return null
        val room = name(m["room"]) ?: return null
        val title = name(m["title"]) ?: return null
        return Origin(pack, src, face, room, name(m["customer"]) ?: title, title)
    }

    // ---- what the banner says ------------------------------------------------------------------------------------

    /** The line shown when an import is done: what was merged first (a kept figure must be seen), else the room taken in, else why nothing was. */
    fun said(room: String, imported: Int, merged: Merged, skipped: Int): Msg {
        if (merged.any()) return { tx -> tx.app_msg_pack_merged_x_x_x(filled = merged.filled.toString(), added = merged.added.toString(), kept = merged.kept.toString()) }
        if (imported > 0) return { tx -> tx.app_msg_pack_imported_x_x(room = room, n = imported.toString()) }
        if (skipped > 0) return ALREADY
        return NOTHING
    }

    /**
     * The banner shown when a project or client pack is done, up to two lines. Line one: what was NEW (projects, rooms,
     * photos added) and what was already here; it is left out when nothing was new and nothing was skipped. Line two,
     * the room pack's own merged line: figures and notes filled in, marks added, and what was KEPT as it stood because
     * it differed; it is left out when nothing merged. Nothing is asked: a conflict is kept and counted on line two.
     * Neither line: the room pack's "already here" or "nothing new" line.
     */
    fun saidMany(projects: Int, rooms: Int, photos: Int, merged: Merged, skipped: Int): Msg {
        val fresh = projects + rooms + photos > 0
        if (!fresh && !merged.any()) return if (skipped > 0) ALREADY else NOTHING
        return { tx ->
            val lines = ArrayList<String>(2)
            if (fresh || skipped > 0) {
                lines.add(
                    tx.app_msg_pack_many_x_x_x_x(
                        projects = projects.toString(), rooms = rooms.toString(), photos = photos.toString(),
                        skipped = skipped.toString(),
                    ),
                )
            }
            if (merged.any()) {
                lines.add(tx.app_msg_pack_merged_x_x_x(filled = merged.filled.toString(), added = merged.added.toString(), kept = merged.kept.toString()))
            }
            lines.joinToString("\n")
        }
    }
}

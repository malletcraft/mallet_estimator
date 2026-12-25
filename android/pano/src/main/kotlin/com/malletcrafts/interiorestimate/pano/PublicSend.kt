package com.malletcrafts.interiorestimate.pano

/**
 * What the PUBLIC copy of the app sends to S5 QUOTE, and how it reads S5's answer
 * (the contract: mcft-interior-estimate docs/public-send.md; DESIGN-public-signin.md §24).
 *
 * The public copy uses the staff uploader, its queue and its back-off; this object is the ONE place
 * where the two differ: the address (no project in it - S5 makes the project from the Google account),
 * the limits S5 states, what is left out (only Survey and Wish list go), and what a refusal means.
 * Pure: no Android, no network, no text table - the notes it names are stored English, rendered by
 * [UploadNote.line].
 */
object PublicSend {
    const val PREFIX = "/api/public/rooms/" // text:value S5's public address, never shown
    /** The account's own captures, as a list. */
    const val LIST = "/api/public/rooms" // text:value S5's public address, never shown
    const val BEARER = "Bearer " // text:value the Authorization header's scheme, never shown

    /** The record as sent: S5 refuses a longer one (413). Checked in BYTES here, the stricter count. */
    const val RECORD_MAX = 2_097_152

    /** One picture: S5 refuses a larger JPEG (413). */
    const val IMAGE_MAX = 8_388_608

    /** Reading keys in one PATCH: S5 refuses more (400). */
    const val READINGS_MAX = 500

    private const val KEY_W = "w" // text:value a key of the prep file, never shown
    private const val KEY_ACTUAL = "actual" // text:value a key of the prep file, never shown
    private const val KEY_CODE = "code" // text:value a key of a mark, never shown
    private const val KEY_T = "t" // text:value a key of a mark, never shown
    private const val KEY_ID = "id" // text:value a key of a mark, never shown
    private const val KEY_STATUS = "status" // text:value S5's wire key
    private const val KEY_QUOTA = "quota" // text:value S5's wire key
    private const val KEY_USED = "used" // text:value S5's wire key
    private const val KEY_PREP = "prep" // text:value the record's key
    private const val KEY_VERSION = "updated_at" // text:value S5's wire key
    private const val KEY_HELD = "held" // text:value S5's wire key
    private const val KEY_RECORD = "record" // text:value S5's wire key
    private const val KEY_READINGS = "readings" // text:value S5's wire key
    private val LISTS = listOf(Layers.ELS, Layers.MEAS, Layers.CHAIN_LIST)

    /**
     * The public address of the staff address [segments] ([AsIsPath.record], [AsIsPath.image],
     * [AsIsPath.readings]): the same list WITHOUT its first segment, the project.
     */
    fun path(segments: List<String>, enc: (String) -> String): String =
        PREFIX + segments.drop(1).joinToString("/") { enc(it) } // text:value an address separator, never shown

    /**
     * S5's rule for a room name, checked before anything is sent: 1 to [AsIsPath.ROOM_MAX] UTF-16
     * units and no lone surrogate. A longer name is refused, never cut.
     */
    fun roomOk(room: String): Boolean {
        if (room.isEmpty() || room.length > AsIsPath.ROOM_MAX) return false
        var i = 0
        while (i < room.length) {
            val ch = room[i]
            if (ch.isHighSurrogate()) {
                if (i + 1 >= room.length || !room[i + 1].isLowSurrogate()) return false
                i += 2
            } else {
                if (ch.isLowSurrogate()) return false
                i++
            }
        }
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private fun asMap(v: Any?): Map<String, Any?>? = v as? Map<String, Any?>

    /**
     * A mark as it goes out: without the keys S5 takes off a public account's record - and without the
     * words of an Office only note, which S5 would keep with their marker gone.
     */
    private fun clean(m: Map<String, Any?>): Map<String, Any?> {
        val out = LinkedHashMap(m)
        out.remove(MarkLife.KEY_ACT)
        out.remove(MarkLife.KEY_WHY)
        val life = out[MarkLife.KEY_LIFE]
        if (life != MarkLife.EXIST && life != MarkLife.WISH && life != MarkLife.DROP) out.remove(MarkLife.KEY_LIFE)
        if (MarkLife.isOffice(out)) { out.remove(MarkLife.KEY_VIS); out.remove(MarkLife.KEY_NOTE) }
        return out
    }

    /** An Office only Note: a Note mark is nothing but its words, so it is left out whole. */
    private fun officeNote(m: Map<String, Any?>): Boolean = m[KEY_T] == MarkLife.NOTE_TYPE && MarkLife.isOffice(m)

    private fun kept(list: List<*>): List<Any?> {
        val out = ArrayList<Any?>(list.size)
        for (e in list) {
            val m = asMap(e)
            if (m == null) out.add(e) else if (Layers.of(m) != Layers.VENDOR && !officeNote(m)) out.add(clean(m))
        }
        return out
    }

    /**
     * The prep file as the public copy sends it - Survey and Wish list only: no mark, line or chain of
     * the Vendor review layer, no vendor's answers, no figure of a Vendor review mark in the file's own
     * `actual` (S5 neither checks nor strips that map), and none of the keys S5 takes off (a mark's `act`,
     * its `why`, a `life` that is not exist / wish / drop, `vis: office`). AN OFFICE ONLY NOTE STAYS ON
     * THE PHONE: the words go with the marker (S5 takes off the marker alone), the mark and its figures
     * still go, and a Note mark that is Office only is left out whole. Everything else goes as it is.
     * [file] is not changed.
     */
    fun prep(file: Map<String, Any?>): LinkedHashMap<String, Any?> {
        val out = LinkedHashMap(file)
        val w = asMap(file[KEY_W]) ?: return out
        val surfaces = LinkedHashMap<String, Any?>()
        for ((name, v) in w) {
            val s = asMap(v)
            if (s == null) { surfaces[name] = v; continue }
            val t = LinkedHashMap<String, Any?>()
            for ((k, x) in s) {
                if (k == Layers.KEY_ANSWERS) continue
                t[k] = if (k in LISTS && x is List<*>) kept(x) else x
            }
            surfaces[name] = t
        }
        out[KEY_W] = surfaces
        asMap(file[KEY_ACTUAL])?.let { out[KEY_ACTUAL] = figures(it, vendorCodes(file)) }
        return out
    }

    /** The codes of the Vendor review marks in [file]: their figures are not sent either. */
    fun vendorCodes(file: Map<String, Any?>): Set<String> {
        val out = LinkedHashSet<String>()
        val w = asMap(file[KEY_W]) ?: return out
        for (v in w.values) {
            val s = asMap(v) ?: continue
            for (k in LISTS) for (e in (s[k] as? List<*>).orEmpty()) {
                val m = asMap(e) ?: continue
                if (Layers.of(m) == Layers.VENDOR) (m[KEY_CODE] as? String)?.let { out.add(it) }
            }
        }
        return out
    }

    // ---- what S5 holds of a capture, read before its record is sent (docs/public-send.md §4; DESIGN-public-signin §26)

    /** S5's answer to a capture's GET: the record's [version], whether S5 would refuse a new one ([held]: MCFT has worked
     *  on it), the [record] as stored and the figures, S5's own. */
    class Stored(val version: String, val held: Boolean, val record: Map<String, Any?>, val readings: Map<String, Readings.Remote>) {
        val prep: Map<String, Any?> get() = asMap(record[KEY_PREP]) ?: emptyMap()
    }

    /** [body], as plain maps, read as that answer; null when it is not one. */
    fun stored(body: Map<String, Any?>?): Stored? {
        val version = body?.get(KEY_VERSION) as? String ?: return null
        val record = asMap(body[KEY_RECORD]) ?: return null
        val figures = LinkedHashMap<String, Readings.Remote>()
        for ((k, v) in asMap(body[KEY_READINGS]).orEmpty()) {
            val m = asMap(v) ?: continue
            figures[k] = Readings.Remote((m["v"] as? Number)?.toDouble(), m["by"] as? String ?: "", m["at"] as? String ?: continue) // text:value S5's wire keys
        }
        return Stored(version, body[KEY_HELD] == true, record, figures)
    }

    /** Every mark, line and chain of a prep [file], its id and its code. An item without an id is under '', which no phone's file has. */
    fun marks(file: Map<String, Any?>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (v in asMap(file[KEY_W])?.values.orEmpty()) {
            val s = asMap(v) ?: continue
            for (k in LISTS) for (e in (s[k] as? List<*>).orEmpty()) {
                val m = asMap(e) ?: continue
                out[m[KEY_ID] as? String ?: ""] = m[KEY_CODE] as? String ?: ""
            }
        }
        return out
    }

    // ---- whose a room is, and what it says

    /**
     * WHETHER A ROOM MAY GO TO S5 BY ITSELF UNDER THE ACCOUNT THAT IS SIGNED IN, whose [marks] these are (PublicSignin.marks),
     * from the one it is kept under on this phone ([account]: of the account signed in when it was last saved or sent). Each
     * account has its own project at S5, so what was saved under one person's sign-in never goes to the next one's without a
     * yes. Null: nobody was signed in, or an earlier build did not note it -- the account that is signed in takes it.
     */
    fun mine(account: String?, marks: Collection<String>): Boolean = account == null || account in marks

    /** [v] as one text, however it was written: 5 and 5.0 are one number, to a millionth as a figure is (Readings.same), a key that holds nothing is not there, and the keys are in one order. */
    private fun plain(v: Any?): String = when (v) {
        is Number -> Math.round(v.toDouble() * 1e6).toString()
        is Map<*, *> -> v.entries.filter { it.value != null }.map { plain(it.key) + plain(it.value) }.sorted().joinToString(",", "{", "}") // text:value marks between values, never shown
        is List<*> -> v.joinToString(",", "[", "]") { plain(it) } // text:value marks between values, never shown
        is String -> v.length.toString() + "'" + v // text:value a mark between values, never shown
        else -> v.toString()
    }

    /**
     * WHAT A [record] SAYS OF ITS ROOM, as one text: the room's three sizes, each surface's own, and every mark, line and
     * chain whole -- where it lies, its corners, its note, whatever it carries. Not the four lines nor what holds them:
     * they are pixels of the picture they were set on, and what they come to is the surface's size. Not the figures, which
     * S5 keeps one by one (ReadingsSync), and not which pictures are there.
     */
    private fun content(record: Map<String, Any?>): String {
        val surfaces = asMap(record["surfaces"]).orEmpty().mapValues { (_, v) -> asMap(v).orEmpty().filterKeys { it == "a" || it == "b" } } // text:value the record's keys
        val marks = asMap(asMap(record[KEY_PREP])?.get(KEY_W)).orEmpty().mapValues { (_, v) ->
            LISTS.associateWith { k -> (asMap(v)?.get(k) as? List<*>).orEmpty().map { plain(it) }.sorted() }.filterValues { it.isNotEmpty() }
        }.filterValues { it.isNotEmpty() }
        return plain(listOf(record["L"], record["W"], record["H"], surfaces, marks)) // text:value the record's keys
    }

    private val NAMES = listOf(ClientNames.KEY, "site", "project_title") // text:value the record's keys

    /** What a [record] calls its room, as one text: the client, the site and the project, '' where it says none. */
    fun names(record: Map<String, Any?>): String = NAMES.joinToString("\n") { line(record[it]) } // text:value a separator no name holds

    /** WHETHER THE ROOM IS CALLED SOMETHING ELSE on this phone ([here]) than at S5 ([there]), both as [names] gives them. A name this phone does not have is no difference. */
    fun renamed(here: String, there: String): Boolean = here.split("\n").zip(there.split("\n")).any { (a, b) -> a.isNotEmpty() && a != b } // text:value the separator of [names]

    /** What a [record] says, its names included, as a mark to know it by when it comes back from S5 (PublicRooms.Kept.sending). */
    fun print(record: Map<String, Any?>): String = ClientNames.digest(content(record) + names(record))

    /**
     * WHETHER S5'S RECORD SAYS WHAT [mine] DOES, so that nothing is lost when mine takes its place: its content is the same,
     * and no name of the room is another. A name that only one of the two has is no difference; nor is a client that S5 may
     * have put there itself (PublicRestore.clientTrusted).
     */
    private fun same(stored: Stored, mine: Map<String, Any?>): Boolean = content(stored.record) == content(mine) && NAMES.all { k ->
        val a = line(mine[k]); val b = line(stored.record[k])
        a == b || a.isEmpty() || b.isEmpty() || k == ClientNames.KEY && !PublicRestore.clientTrusted(stored.version)
    }

    /** The last build that could bring no room back from S5: run 417 of android-app.yml, 23 Dec 2026. A build is called 0.3.<run>, and every later one has a higher run. */
    private const val LAST_BEFORE = 417

    /** How far the phone's clock may run behind S5's before the person is asked once more than they need be ([earlier]). */
    private const val CLOCKS_MS = 10L * 60 * 1000

    /**
     * WHETHER AN EARLIER BUILD OF THIS PHONE SENT WHAT S5 HAS, one from before rooms came back. No such build could put a room
     * on another phone, so of a room this phone holds that record is its own last word: what it has now is the same, or newer.
     * THE BUILD'S NUMBER IS WHAT TELLS another phone's record, whatever either clock says; one that cannot be read is no
     * earlier build's. The moment tells one thing more: Android itself can have copied the rooms here, out of a backup or from
     * the phone they were taken with, and what was sent AFTER the last that an earlier build here had to do with the room's
     * upload ([before]) was not sent from here.
     */
    fun earlier(stored: Stored, before: Long): Boolean {
        val run = (stored.record["app_version"] as? String)?.let { Regex("0\\.3\\.(\\d{1,6})").matchEntire(it) }?.groupValues?.get(1)?.toInt() ?: return false // text:value the record's key
        val at = PublicRestore.instant(stored.version)?.toEpochMilli() ?: return false
        return run <= LAST_BEFORE && at <= before + CLOCKS_MS
    }

    /**
     * Whether S5's record is this phone's own last one: the version it knows; what it was [Known.sending] when no answer
     * came; or, before its first look at S5 ([Known.faces] null), the one an [earlier] build here sent.
     */
    private fun own(stored: Stored, known: Known): Boolean = stored.version == known.version ||
        known.sending != null && known.sending == print(stored.record) || known.faces == null && earlier(stored, known.before)

    /**
     * WHETHER A RECORD WHOSE ANSWER NEVER CAME IS AT S5 AFTER ALL: S5's is no longer the version this phone knew, and it says
     * what that record said ([Known.sending]). As it landed it made its capture the room's current one, and nothing here could
     * note that: where it went by itself, the newer captures of the room still owe the send that puts the newest back.
     */
    fun arrived(stored: Stored?, known: Known): Boolean =
        stored != null && known.sending != null && stored.version != known.version && known.sending == print(stored.record)

    /**
     * What becomes of a capture's record: it goes; MCFT's work keeps S5's, and the pictures and figures alone go on; the
     * person is asked before anything does; or nothing goes, for S5 has nothing of a room it was given before.
     */
    enum class Record { SEND, MCFT, ASK, GONE }

    /**
     * MAY THIS PHONE'S RECORD [mine] TAKE THE PLACE OF WHAT S5 HOLDS NOW ([stored]; null: nothing it gives)? A record
     * replaces the stored one whole, so one that is not this phone's own ([own]) and says anything else ([same]) -- another
     * phone's of the account, or MCFT's -- is never replaced without a yes: [Known.allowed] is the version the person said
     * may go, that one and no later one.
     *
     * And a job without a Save never PUTS A ROOM BACK that S5 was given before and does not have: MCFT deleted it there, or
     * it was sent under another Google account, which an earlier build did not note. Only a Save sends it again.
     */
    fun record(stored: Stored?, known: Known, mine: Map<String, Any?>): Record = when {
        stored == null -> if (known.sent && !known.saved) Record.GONE else Record.SEND
        stored.held -> Record.MCFT
        own(stored, known) || stored.version == known.allowed || same(stored, mine) -> Record.SEND
        else -> Record.ASK
    }

    /** The names S5's [stored] record has and [mine] has none for: they go back with it, so that no Save takes a site off a room. Not the client's, which only a person names. */
    fun kept(mine: Map<String, Any?>, stored: Map<String, Any?>): Map<String, Any?> =
        (NAMES - ClientNames.KEY).filter { line(mine[it]).isEmpty() && line(stored[it]).isNotEmpty() }.associateWith { stored[it] }

    /**
     * What this phone last saw synced ([seen]), beside what S5 has now ([stored]): a figure S5 has no more keeps its value
     * and loses its `at`, so that the same mark measured anew goes as a new figure -- on the old `at` S5 would take none. Of a
     * mark that S5's record does not have it was never taken out there: it was seen under another account, or before another
     * phone's record. That one is forgotten, and goes with its mark.
     */
    fun bases(seen: Map<String, Readings.Seen>, stored: Stored): Map<String, Readings.Seen> {
        val codes = marks(stored.prep).values
        return seen.filterKeys { it in stored.readings || it.substringBefore('.') in codes }.mapValues { (k, s) -> if (k in stored.readings) s else Readings.Seen(s.v, null) }
    }

    /** A face's picture that S5 holds from a build that did not note which lines it was cut by. */
    const val UNKNOWN = "?" // text:value a stored marker, never shown

    /**
     * THE FACES WHOSE PICTURE GOES, of those that can be cut now ([keys]: face -> what it is cut by, SurveyPrep.Frame.key).
     * Always each S5 holds none of ([there]: face -> what the picture there was cut by). After a SAVE ([saved]) each cut by
     * other lines too, [UNKNOWN] being other than any. BY ITSELF lines moved since the last Save wait for the next -- unless
     * the record goes ([record]), which says how the faces lie now: a picture and its record always agree. A picture that
     * was over S5's limit ([large]) is not made again until its lines move.
     */
    fun faces(keys: Map<String, String>, there: Map<String, String>, large: Map<String, String>, saved: Boolean = false, record: Boolean = false): Set<String> =
        keys.filter { (s, key) -> large[s] != key && there[s].let { it == null || it != key && (saved || record && it != UNKNOWN) } }.keys

    /**
     * WHICH ROOMS THAT S5 HAD NO SPACE FOR ARE TRIED AGAIN NOW. [refused]: each such room and when S5 said so, the oldest
     * room first; [taken]: when S5 last took a room of this phone's. Taken one since: there is space again, so all of
     * them. Else one, after [FULL_WAIT_MS], to find out -- nobody tells the phone when MCFT makes room, and the rest
     * wait for its answer.
     */
    fun full(refused: Map<String, Long>, taken: Long, now: Long): List<String> {
        val last = refused.values.maxOrNull() ?: return emptyList()
        return if (taken > last) refused.keys.toList() else if (now - last > FULL_WAIT_MS) refused.keys.take(1) else emptyList()
    }

    /** What WorkManager still has of a room's upload: nothing, a job that waits -- for the internet, or out a failure -- or one that runs. */
    enum class Job { NONE, WAITS, RUNS }

    /**
     * WHETHER THE SYNC STARTS A ROOM'S UPLOAD BY ITSELF, from its [state] (null: never queued) and what is left of its
     * [job], asked for only where it counts. One that waits starts with the internet, without the sync -- but where no job
     * is left, nothing would ever start it: a job that ended in the middle left it waiting. One that failed starts now,
     * unless it runs already. One that ended, done or refused, starts when it is [short] of something.
     */
    inline fun due(state: String?, short: Boolean, job: () -> Job): Boolean = when (state) {
        null -> true
        "waiting" -> job() == Job.NONE // text:value an upload state, never shown
        "error" -> job() != Job.RUNS // text:value an upload state, never shown
        "done", "refused" -> short // text:value upload states, never shown
        else -> false
    }

    private fun line(v: Any?): String = ClientNames.fold(v as? String ?: "").take(ClientNames.MAX)

    /**
     * WHETHER A RECORD THAT GOES BY ITSELF HAS ANYTHING TO SAY: S5's [stored] record calls the room otherwise than [mine]
     * does ([renamed]), or its surfaces are not the ones [mine] carries (their size, and which have a picture). A record sent
     * makes its capture the room's current one, so nothing else sends one unasked.
     */
    fun differs(mine: Map<String, Any?>, surfaces: Map<String, Any?>, stored: Map<String, Any?>): Boolean {
        if (renamed(names(mine), names(stored))) return true
        val theirs = asMap(stored["surfaces"]).orEmpty() // text:value the record's key
        fun size(m: Map<String, Any?>?, k: String) = (m?.get(k) as? Number)?.toDouble()
        return surfaces.any { (s, v) ->
            val a = asMap(v); val b = asMap(theirs[s])
            !Readings.same(size(a, "a"), size(b, "a")) || !Readings.same(size(a, "b"), size(b, "b")) ||
                (a?.get("image") == true) != (b?.get("image") == true) // text:value the record's keys
        }
    }

    /**
     * WHERE S5 KEEPS MCFT'S RECORD ([stored]), the codes whose figures may still go: a mark that is the same mark, by its
     * id AND its code, on both. A mark drawn here since has a code that may be another mark's there.
     */
    fun shared(mine: Map<String, Any?>, stored: Map<String, Any?>): Set<String> {
        val theirs = marks(stored)
        return marks(mine).filter { (id, code) -> id.isNotEmpty() && code.isNotEmpty() && theirs[id] == code }.values.toSet()
    }

    /**
     * [p] WITHOUT WHAT DOES NOT GO BY ITSELF: a figure of [still] that reads as it did when it was put there (one S5 may
     * have taken out, or keeps another figure for and does not tell: §26) -- changed since, it goes -- and, with [codes],
     * every figure of another mark.
     */
    fun going(p: Readings.Push, still: Map<String, Double?>, codes: Set<String>?): Readings.Push {
        val keys = p.set.keys.filter { k ->
            !(k in still && Readings.same(still[k], p.set[k])) && (codes == null || k.substringBefore('.') in codes)
        }
        return if (keys.size == p.set.size) p else Readings.Push(keys.associateWith { p.set[it] }, keys.associateWith { p.base[it] })
    }

    /**
     * WHAT THIS PHONE KNOWS OF A CAPTURE AT S5 before it looks (PublicRooms in :app keeps it): whether S5 was ever given it
     * ([sent]); the record's [version], the one the person said may be replaced ([allowed]), and the [print] of a record
     * whose answer never came ([sending]); the pictures there, by what each was cut by ([faces]; null: never noted), and
     * those that were too [large]; whether a Save of the person's waits ([saved]); whether the record goes once more
     * though nothing changed ([last]: an older capture of the room was sent after it); and when an earlier build last had
     * to do with its upload ([before]; ms, 0: it never did).
     */
    class Known(val version: String? = null, val allowed: String? = null, val faces: Map<String, String>? = null,
                val large: Map<String, String> = emptyMap(), val saved: Boolean = false, val last: Boolean = false,
                val sent: Boolean = false, val sending: String? = null, val before: Long = 0L)

    /**
     * WHICH PICTURES S5 HAS OF THE CAPTURE, where this phone can say it: none, when S5 has no such capture ([absent]); those
     * it noted, while the record there is this phone's own last one -- or S5 gives nothing back to compare. Null when only
     * S5's list can say it: an earlier build sent them, somebody else sent the record since, or MCFT has worked on it. The
     * list says which there are, never what they were cut by ([UNKNOWN]).
     */
    fun pictures(absent: Boolean, stored: Stored?, known: Known): Map<String, String>? = when {
        absent -> emptyMap()
        stored == null -> known.faces.orEmpty()
        stored.held || !own(stored, known) -> null
        else -> known.faces
    }

    /**
     * WHAT A JOB SENDS OF A CAPTURE: its [record] or not; the [faces] whose picture goes; and, where S5 keeps MCFT's record,
     * the [codes] whose figures still may. Where [may] is [Record.ASK] or [Record.GONE] nothing at all goes; [ask]: the
     * person decides. [without]: the faces that can be cut and will have no picture there, which the record must not claim.
     * [ours]: S5's version may be noted as the one this phone knows -- its own, or one that says the same.
     */
    class Plan(val may: Record, val record: Boolean, val faces: Set<String>, val without: Set<String>, val codes: Set<String>?, val ask: Boolean, val ours: Boolean)

    /**
     * THE PLAN, from what S5 holds now ([stored]; null: no such capture, or an S5 that gives nothing back), what this phone
     * [known], and the pictures [there]. [mine] is this phone's record as it would go, [keys] what each face can be cut
     * by; [unsent]: it has figures S5 was not sent.
     *
     * A Save sends the record; without one it goes only where S5's says something else ([differs]). Where S5's is another
     * one, a Save asks, and so does a room that has another name here than there ([renamed]): which of the two is the later
     * one only the person can say. Whatever else waits here asks once this phone knew a version of it; when it never did, the
     * difference may be marks of its own that are not saved yet: nothing goes and nothing is asked until the Save. Where
     * MCFT's record stays, a picture that is there stays with it: only those S5 has none of go.
     */
    fun plan(stored: Stored?, known: Known, there: Map<String, String>, mine: Map<String, Any?>, keys: Map<String, String>, unsent: Boolean): Plan {
        val may = record(stored, known, mine)
        val missing = faces(keys, there, known.large)
        val without = keys.keys - missing - there.keys
        val surfaces = asMap(mine["surfaces"]).orEmpty().mapValues { (s, v) -> if (s in without) asMap(v).orEmpty() + ("image" to false) else v } // text:value the record's keys
        val says = stored == null || known.saved || known.last || differs(mine, surfaces, stored.record)
        val ours = stored != null && (own(stored, known) || same(stored, mine))
        return when (may) {
            Record.SEND -> Plan(may, says, faces(keys, there, known.large, known.saved, says), without, null, false, ours)
            Record.MCFT -> Plan(may, false, missing, without, shared(asMap(mine[KEY_PREP]).orEmpty(), stored!!.prep), false, ours)
            Record.ASK -> Plan(may, false, emptySet(), without, null, known.saved || renamed(names(mine), names(stored!!.record)) || known.version != null && (missing.isNotEmpty() || unsent), false)
            Record.GONE -> Plan(may, false, emptySet(), without, null, false, false)
        }
    }

    // ---- how much of a room is there ----

    /** Why a face has no picture on S5: its four lines are not set, they enclose nothing that can be squared, its picture is over S5's limit, or this phone has none to cut it from. */
    enum class Why { LINES, SHAPE, LARGE, GONE }

    /** [sent] of the room's [of] faces have a picture on S5; [why] names the faces that cannot go as they are, by reason. */
    class Photos(val sent: Int, val of: Int, val why: Map<Why, List<String>>)

    /**
     * How much of a room is on S5, face by face in the one surface order. [faces]: the room's (six, or a single photo's
     * one). [done]: its four lines are set. [keys]: what each can be cut by now. [there] and [large]: what S5 holds, and
     * what was too large, by what it was cut by. [has]: this phone has a picture to cut it from.
     */
    fun photos(faces: List<String>, done: (String) -> Boolean, keys: Map<String, String>, there: Map<String, String>,
               large: Map<String, String>, has: (String) -> Boolean): Photos {
        val why = LinkedHashMap<Why, MutableList<String>>()
        for (s in faces) {
            if (s in there) continue
            val w = when {
                !has(s) -> Why.GONE
                !done(s) -> Why.LINES
                keys[s] == null -> Why.SHAPE
                large[s] == keys[s] -> Why.LARGE
                else -> continue
            }
            why.getOrPut(w) { ArrayList() }.add(s)
        }
        return Photos(faces.count { it in there }, faces.size, why)
    }

    /** [local] without the figures of the [vendor] marks (a reading's key is `<mark code>.<measure>`). */
    fun <V> figures(local: Map<String, V>, vendor: Set<String>): Map<String, V> =
        if (vendor.isEmpty()) local else local.filterKeys { it.substringBefore('.') !in vendor }

    /** [p] in parts of at most [READINGS_MAX] keys, each with its own `base`; [p] itself when it fits. */
    fun chunks(p: Readings.Push): List<Readings.Push> =
        if (p.set.size <= READINGS_MAX) listOf(p)
        else p.set.keys.chunked(READINGS_MAX).map { keys ->
            Readings.Push(keys.associateWith { p.set[it] }, keys.associateWith { p.base[it] })
        }

    /**
     * Why a public copy's room is not being sent, as a stored note. An APPROVED account waits for one
     * thing only: a Google token.
     */
    fun waiting(p: PublicSignin.Phase, status: PublicSignin.Status?): String = when (p) {
        PublicSignin.Phase.SIGNED_OUT -> UploadNote.PUBLIC_SIGN_IN
        PublicSignin.Phase.NOT_ASKED -> UploadNote.PUBLIC_ASK
        PublicSignin.Phase.PENDING -> UploadNote.PUBLIC_PENDING
        PublicSignin.Phase.APPROVED -> UploadNote.PUBLIC_SIGN_IN_AGAIN
        PublicSignin.Phase.CLOSED -> when (status) {
            PublicSignin.Status.DECLINED -> UploadNote.PUBLIC_DECLINED
            PublicSignin.Status.REMOVED -> UploadNote.PUBLIC_REMOVED
            else -> UploadNote.PUBLIC_FULL
        }
    }

    /**
     * How a send ends on an answer only a public account gets. [note] is stored and shown; [again]
     * says the job is taken up again by itself once the account may send (after MCFT approves, after
     * a new sign-in) - never the storage refusal, which a new Save sends again; [status] is the
     * account's state as S5 named it, when it did.
     */
    class End(val note: String, val again: Boolean, val status: PublicSignin.Status? = null)

    /**
     * The end of a send for S5's answer [code] / [body], or null where the uploader's own rule holds
     * (a 4xx but 408 and 429 is final and shows S5's sentence; the rest is tried again later).
     * 401: the Google token was refused. 403 with a `status`: the account is not approved (any more).
     * 413 with `quota` and `used`: the account's storage with MCFT is full.
     */
    fun end(r: AlbumWire.Read, code: Int, body: Any?): End? = when (code) {
        401 -> End(UploadNote.PUBLIC_SIGN_IN_AGAIN, again = true)
        403 -> PublicSignin.Status.of(r.field(body, KEY_STATUS) as? String)
            ?.takeIf { it != PublicSignin.Status.APPROVED }
            ?.let { End(waiting(PublicSignin.phase(true, it), it), again = true, status = it) }
        413 -> {
            val quota = AlbumWire.long(r.field(body, KEY_QUOTA))
            val used = AlbumWire.long(r.field(body, KEY_USED))
            if (quota == null || used == null) null else End(UploadNote.storageFull(used, quota), again = false)
        }
        else -> null
    }

    /**
     * A record's 409 THAT MAY BE MCFT'S OWN WORK (docs/public-send.md, "Every answer"): it names no freeze. With
     * `layer` it is MCFT's vendor review for certain; with neither key the capture is read again, and its `held` says
     * whether it is MCFT's work -- the record alone ends then, its pictures and figures go on -- or a refusal of the room.
     */
    fun mcft409(r: AlbumWire.Read, code: Int, body: Any?): Boolean = code == 409 && r.field(body, "frozen") != true // text:value S5's wire key

    /**
     * WHY S5 WILL NOT DELETE A CAPTURE (docs/public-send.md, "for a delete"), as a stored note: MCFT has worked on it (`held`),
     * MCFT has frozen its room, or -- any other 4xx -- S5's own words, [said]. Nothing is gone then, and asking again gets the
     * same answer. Null: S5 is asked again, once it can be reached, the sign-in holds or the account is let in.
     */
    fun undeleted(r: AlbumWire.Read, code: Int, body: Any?, said: String): String? = when {
        code !in 400..499 || code == 408 || code == 429 || end(r, code, body) != null -> null
        r.field(body, KEY_HELD) == true -> UploadNote.PUBLIC_STAYS_HELD
        r.field(body, "frozen") == true -> UploadNote.PUBLIC_STAYS_FROZEN // text:value S5's wire key
        else -> said
    }

    /** How long a room S5 had no space for waits before it is tried again by itself: MCFT makes the room, and nobody says when. */
    const val FULL_WAIT_MS = 6L * 60 * 60 * 1000

    /**
     * ONE fresh token for a 401, then the same request ONCE more - never a loop: [call] runs; when it
     * fails with what [is401] names and [fresh] brought a new token, [call] runs a second time and
     * whatever that gives is the answer. Inline, so that [fresh] may wait for Google.
     */
    inline fun <T> freshOnce(is401: (Exception) -> Boolean, fresh: () -> Boolean, call: () -> T): T =
        try {
            call()
        } catch (e: Exception) {
            if (!is401(e) || !fresh()) throw e
            call()
        }
}

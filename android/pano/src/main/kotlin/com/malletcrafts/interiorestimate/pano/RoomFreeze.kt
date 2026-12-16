package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Msg
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * A ROOM'S FREEZE AND ITS NUMBERED REVISIONS, as S5 keeps them (port 63 slice L1; Amit, 6 Dec 2026: "Yes, numbered
 * revisions"). Pure: every answer of S5 arrives here as the plain maps and lists [SurveyPrepFile.plain] makes of its
 * JSON, and every text leaves through [Tx]. The contract is `mcft-interior-estimate` `docs/layers-revisions.md`.
 *
 * S5 holds the state; the phone only reads it and asks: `PUT …/freeze {base}`, `PUT …/unfreeze {base, reason}`,
 * `GET …/revisions`, `GET …/revisions/<n>` and `GET …/revisions/<n>/changes`. A Freeze and an Unfreeze NEED THE
 * NETWORK -- nothing here queues one. What S5 has no route for, the phone works out itself: the changes of an OPEN
 * revision, from the last frozen one ([snapshot]) to the room as the phone holds it ([snapshotOf]), with S5's own
 * rule of what a change is ([diff], `revisionChanges` in `functions/_lib/asis.js`, mirrored key by key).
 */
object RoomFreeze {

    // ------------------------------------------------------------------ the freeze object

    /** S5's `freeze` of a room: its newest revision. [revision] 0 = never frozen. */
    class Freeze(val revision: Int, val frozen: Boolean, val estimate: Int, val frozenAt: String, val frozenBy: String,
                 val unfrozenAt: String, val unfrozenBy: String, val reason: String) {
        /** Whether the room was ever frozen. */
        val ever: Boolean get() = revision > 0
        /** The revision the room stands in: R<revision> while frozen, else the one that is open (R1 for a room never frozen). */
        val current: Int get() = if (frozen) revision else revision + 1
        /** The `base` the next Freeze or Unfreeze sends: the revision number as last seen. */
        val base: Int get() = revision
        /** As S5 writes it, for the phone's own small store. */
        fun toMap(): LinkedHashMap<String, Any?> = linkedMapOf("revision" to revision, "frozen" to frozen, "estimate" to estimate,
            "frozen_at" to frozenAt, "frozen_by" to frozenBy, "unfrozen_at" to unfrozenAt, "unfrozen_by" to unfrozenBy, "reason" to reason)
    }

    /** A room S5 never froze -- also what a missing `freeze` key means. */
    val NONE = Freeze(0, false, 0, "", "", "", "", "")

    private fun int(v: Any?): Int = (v as? Number)?.toInt() ?: 0
    private fun str(v: Any?): String = v as? String ?: ""
    private fun obj(v: Any?): Map<*, *>? = v as? Map<*, *>
    private fun list(v: Any?): List<*> = v as? List<*> ?: emptyList<Any?>()

    /** The `freeze` object [o] read; anything that is none is [NONE]. */
    fun parse(o: Any?): Freeze {
        val m = obj(o) ?: return NONE
        val n = int(m["revision"])
        if (n <= 0) return NONE
        return Freeze(n, m["frozen"] == true, int(m["estimate"]), str(m["frozen_at"]), str(m["frozen_by"]),
            str(m["unfrozen_at"]), str(m["unfrozen_by"]), str(m["reason"]))
    }

    /** The `freeze` an answer of S5 carries ([body] = the answer), or null when it carries none. */
    fun freezeIn(body: Map<String, Any?>?): Freeze? = if (body != null && body.containsKey("freeze")) parse(body["freeze"]) else null

    /** The room's state in words: Not frozen, Frozen · R1, Open · R2. */
    fun state(tx: Tx, f: Freeze): String = when {
        !f.ever -> tx.layer_state_not_frozen
        f.frozen -> tx.layer_state_frozen_rx(f.revision.toString())
        else -> tx.layer_state_open_rx(f.current.toString())
    }

    /** The cell that opens the Freeze sheet, or the frozen room's: Freeze, Freeze R2, Frozen R1. */
    fun cell(tx: Tx, f: Freeze): String = when {
        f.frozen -> tx.layer_frozen_rx(f.revision.toString())
        f.ever -> tx.layer_freeze_rx(f.current.toString())
        else -> tx.layer_freeze
    }

    /** "Estimate E2" for the project's latest estimate number; null while the project has none. */
    fun estimate(tx: Tx, n: Int): String? = if (n > 0) tx.layer_estimate_ex(n.toString()) else null

    /**
     * S5's moment [iso] (UTC, ISO) as the phone shows it, in India's time: "4 Dec 2026, 16:20" -- the day and the
     * time as [QuoteStage] spells them everywhere else, with the year between. What cannot be read is shown as it came.
     */
    fun at(iso: String): String {
        val t = QuoteStage.instantOf(iso) ?: return iso
        return QuoteStage.day(t) + " " + t.atZone(QuoteStage.IST).year + ", " + QuoteStage.hm(t)
    }

    // ------------------------------------------------------------------ the reason an Unfreeze needs

    const val REASON_MAX = 500

    /** The reason as S5 folds it: its lines trimmed and joined by one space (S5's `oneLine`). */
    fun reason(raw: String): String = raw.split('\r', '\n').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")

    private fun control(c: Char): Boolean = c.code < 0x20 || c.code in 0x7f..0x9f || c.code == 0x2028 || c.code == 0x2029 || c.isSurrogate()

    /**
     * Why the typed reason [raw] cannot be sent, or null when it can: S5 wants 1 to [REASON_MAX] characters once
     * folded, none of them a control character -- and refuses, never tidies. A reason the keyboard cannot have typed
     * (a control character) is asked for again.
     */
    fun reasonError(tx: Tx, raw: String): String? {
        val r = reason(raw)
        return when {
            r.isEmpty() || r.any { control(it) } -> tx.layer_fr_reason_needed
            r.length > REASON_MAX -> tx.layer_fr_reason_long
            else -> null
        }
    }

    // ------------------------------------------------------------------ what S5 answered to a Freeze or an Unfreeze

    /**
     * What a Freeze or an Unfreeze came to. [ok]: S5 did it (or had done it for this login already). [freeze]: the
     * room's state as S5 gave it WITH the answer, to be stored whatever [ok] is -- null when the answer carried none.
     * [say]: the one line for the person. [signIn]: S5 does not know this phone's login any more.
     */
    class Outcome(val ok: Boolean, val freeze: Freeze?, val say: Msg, val signIn: Boolean = false)

    private fun errorOf(body: Map<String, Any?>?): String = str(body?.get("error")).trim()

    private fun refused(status: Int, body: Map<String, Any?>?): Outcome {
        val f = freezeIn(body)
        val text = errorOf(body)
        return when {
            status == 401 -> Outcome(false, f, { tx -> tx.app_sign_first_menu_server }, signIn = true)
            status == 403 && body?.containsKey("pm") == true -> Outcome(false, f, { tx -> tx.layer_s5_pm_only })
            status == 404 -> Outcome(false, f, { tx -> tx.layer_fz_save_first })
            // the room moved on S5 since the phone read it: what S5 holds now is taken, and the person looks again
            status == 409 -> Outcome(false, f, { tx -> tx.layer_s5_changed_meanwhile })
            status == 503 -> Outcome(false, f, { tx -> tx.layer_s5_send_again })
            text.isEmpty() -> Outcome(false, f, { tx -> tx.layer_s5_not_read })
            else -> Outcome(false, f, { tx -> tx.layer_s5_refused_x(text) })
        }
    }

    /** S5's answer to `PUT …/freeze`: [status] and the answer's JSON ([body]; null when it was none). */
    fun afterFreeze(status: Int, body: Map<String, Any?>?): Outcome {
        if (status != 200) return refused(status, body)
        val f = freezeIn(body) ?: return Outcome(false, null, { tx -> tx.layer_s5_not_read })
        val un = int(obj(body?.get("counts"))?.get("unanswered"))
        val n = f.revision.toString(); val e = f.estimate.toString()
        return if (un > 0) Outcome(true, f, { tx -> tx.layer_fz_done_unanswered(n = n, e = e, count = un.toString()) })
        else Outcome(true, f, { tx -> tx.layer_fz_done_rx_ex(n = n, e = e) })
    }

    /** S5's answer to `PUT …/unfreeze`. */
    fun afterUnfreeze(status: Int, body: Map<String, Any?>?): Outcome {
        if (status != 200) return refused(status, body)
        val f = freezeIn(body) ?: return Outcome(false, null, { tx -> tx.layer_s5_not_read })
        val n = f.current.toString()
        return Outcome(true, f, { tx -> tx.layer_fr_opened_rx(n) })
    }

    /** A Freeze or an Unfreeze that never reached S5: nothing is queued. */
    val NO_NETWORK: Msg = { tx -> tx.layer_fz_no_network }

    /** What a GET of the revisions that S5 refused says ([status], [body]). */
    fun notRead(status: Int, body: Map<String, Any?>?): Msg = refused(status, body).say

    // ------------------------------------------------------------------ a frozen room refusing an upload

    /**
     * A FROZEN ROOM'S REFUSAL of a record, a photo, a readings PATCH or a delete: S5's 409 with `frozen: true`.
     * [freeze] is the room's state as S5 gave it; [error] S5's own sentence; [what] says which refusal it is.
     */
    class Refusal(val freeze: Freeze, val error: String, val what: What) {
        enum class What { CHANGED, OTHER_CAPTURE, PHOTOS, FIGURES, PLAIN }
    }

    /** The frozen room's refusal in S5's answer, or null when the answer is none (any other status, any other 409). */
    fun frozenRefusal(status: Int, body: Map<String, Any?>?): Refusal? {
        if (status != 409 || body == null || body["frozen"] != true) return null
        val what = when {
            body.containsKey("changed") -> Refusal.What.CHANGED
            body.containsKey("frozen_capture") -> Refusal.What.OTHER_CAPTURE
            body.containsKey("images") -> Refusal.What.PHOTOS
            body.containsKey("frozen_keys") -> Refusal.What.FIGURES
            else -> Refusal.What.PLAIN
        }
        return Refusal(parse(body["freeze"]), errorOf(body), what)
    }

    // ------------------------------------------------------------------ the project's rooms and its estimate

    /** `GET /api/asis/<project>`: each room's freeze by room name (a room never frozen has no entry), and the latest estimate number. */
    class Project(val rooms: Map<String, Freeze>, val estimate: Int)

    fun project(body: Map<String, Any?>?): Project {
        val rooms = LinkedHashMap<String, Freeze>()
        for (r in list(body?.get("rooms"))) {
            val m = obj(r) ?: continue
            val name = str(m["room"]).ifEmpty { str(m["name"]) }
            val f = parse(m["freeze"])
            if (name.isNotEmpty() && f.ever) rooms[name] = f
        }
        return Project(rooms, int(body?.get("estimate")))
    }

    /** The pill beside a frozen or reopened room's state: "in E2" -- the estimate its last Freeze made. Null for a room never frozen. */
    fun inEstimate(tx: Tx, f: Freeze): String? = if (f.ever && f.estimate > 0) tx.layer_in_ex(f.estimate.toString()) else null

    // ------------------------------------------------------------------ the revisions of a room

    /** What a revision counted when it was frozen. */
    class Counts(val wish: Int, val vendor: Int, val answers: Int, val unanswered: Int)

    /** One revision of the list. [unkept]: its marks are not on record yet, and its [counts] say nothing. */
    class Revision(val freeze: Freeze, val capture: String, val counts: Counts, val unkept: Boolean)

    /** One estimate of the project: its number, when and by whom, the room whose Freeze made it, and every room's revision in it. */
    class Estimate(val estimate: Int, val madeAt: String, val madeBy: String, val room: String, val revision: Int,
                   val rooms: List<Pair<String, Int>>)

    /** `GET …/revisions`: the room's state, its revisions newest first, the project's estimates newest first. */
    class Revisions(val freeze: Freeze, val revisions: List<Revision>, val estimates: List<Estimate>)

    private fun revision(m: Map<*, *>): Revision {
        val c = obj(m["counts"])
        return Revision(parse(m), str(m["capture"]), Counts(int(c?.get("wish")), int(c?.get("vendor")), int(c?.get("answers")),
            int(c?.get("unanswered"))), m["unkept"] == true)
    }

    fun revisions(body: Map<String, Any?>?): Revisions {
        val revs = list(body?.get("revisions")).mapNotNull { obj(it) }.map { revision(it) }.filter { it.freeze.ever }
        val ests = list(body?.get("estimates")).mapNotNull { obj(it) }.map { m ->
            Estimate(int(m["estimate"]), str(m["made_at"]), str(m["made_by"]), str(m["room"]), int(m["revision"]),
                list(m["rooms"]).mapNotNull { obj(it) }.map { str(it["room"]) to int(it["revision"]) })
        }.filter { it.estimate > 0 }
        return Revisions(freezeIn(body) ?: revs.firstOrNull()?.freeze ?: NONE, revs, ests)
    }

    /** A revision's card, line by line under its "R2 · Frozen" head: when and by whom, the reason it was opened again, what it counted. */
    fun card(tx: Tx, r: Revision): List<String> {
        val f = r.freeze
        val out = ArrayList<String>()
        out.add(tx.layer_rev_frozen_at_by(at = at(f.frozenAt), by = f.frozenBy))
        if (f.unfrozenAt.isNotEmpty()) out.add(tx.layer_rev_unfrozen_at_by(at = at(f.unfrozenAt), by = f.unfrozenBy))
        if (f.reason.isNotEmpty()) out.add(tx.layer_rev_reason_x(f.reason))
        if (!r.unkept) {
            out.add(tx.layer_rev_wishes_x(n = r.counts.wish.toString(), done = (r.counts.wish - r.counts.unanswered).coerceAtLeast(0).toString()))
            if (r.counts.vendor > 0) out.add(tx.layer_rev_vendor_marks_x(r.counts.vendor.toString()))
        }
        return out
    }

    // ------------------------------------------------------------------ what a revision froze

    /** A revision's marks as frozen -- or the room as the phone holds it, in the same shape: per surface the lists `els`, `meas`, `chains`, `answers`; and the figures. */
    class Snapshot(val surfaces: Map<String, Map<String, List<Map<String, Any?>>>>, val readings: Map<String, Any?>)

    private val LISTS = listOf(Layers.ELS, Layers.MEAS, Layers.CHAIN_LIST)
    private const val ANSWERS = Layers.KEY_ANSWERS

    @Suppress("UNCHECKED_CAST")
    private fun items(v: Any?): List<Map<String, Any?>> = list(v).filter { it is Map<*, *> }.map { it as Map<String, Any?> }

    /** `GET …/revisions/<n>`: its `surfaces` (a list, each naming its `surface`) and its `readings`. */
    fun snapshot(body: Map<String, Any?>?): Snapshot {
        val out = LinkedHashMap<String, Map<String, List<Map<String, Any?>>>>()
        for (x in list(body?.get("surfaces"))) {
            val m = obj(x) ?: continue
            val s = AsIsPath.ownSurface(str(m["surface"]))
            if (s.isEmpty()) continue
            out[s] = (LISTS + ANSWERS).associateWith { items(m[it]) }
        }
        @Suppress("UNCHECKED_CAST")
        val readings = (obj(body?.get("readings")) as? Map<String, Any?>) ?: emptyMap()
        return Snapshot(out, readings)
    }

    /**
     * THE ROOM AS THE PHONE HOLDS IT, in a revision's shape -- S5's `lockedLayers` and `snapshotOf` on the record
     * the phone would upload ([SurveyPrepFile.encode]): per surface the items that are not Survey, exactly as
     * written, and the surface's answers; the readings of their codes. A surface with none is left out.
     */
    fun snapshotOf(p: SurveyPrep.Prep): Snapshot {
        val w = SurveyPrepFile.encode(p, 0.0, 0.0, 0.0)["w"] as? Map<*, *> ?: emptyMap<String, Any?>()
        val out = LinkedHashMap<String, Map<String, List<Map<String, Any?>>>>()
        val codes = HashSet<String>()
        for (s in SurfaceOrder.DISPLAY) {
            val so = obj(w[s]) ?: continue
            val x = LinkedHashMap<String, List<Map<String, Any?>>>()
            for (k in LISTS) x[k] = items(so[k]).filter { Layers.of(it) != Layers.SURVEY }
            val a = so[ANSWERS]
            x[ANSWERS] = when (a) { null -> emptyList(); is List<*> -> items(a); else -> items(listOf(a)) }
            if (x.values.all { it.isEmpty() }) continue
            for (k in LISTS) for (e in x[k]!!) (e["code"] as? String)?.takeIf { it.isNotEmpty() }?.let { codes.add(it) }
            out[s] = x
        }
        val readings = LinkedHashMap<String, Any?>()
        for ((k, v) in p.actual) { val i = k.indexOf('.'); if (i > 0 && k.substring(0, i) in codes) readings[k] = v }
        return Snapshot(out, readings)
    }

    // ------------------------------------------------------------------ added / changed / removed

    const val PLACE = "place"
    const val SIZE = "size"
    const val TYPE = "type"
    const val FIGURES = "figures"
    const val LAYER = "layer"
    const val DETAILS = "details"

    /** One side of a change: the item as it stood, its figures (reading key: mm), and the vendor's answer to it. */
    class Side(val item: Map<String, Any?>, val figures: Map<String, Any?>, val answer: Map<String, Any?>?)

    /**
     * One item of a revision's changes. [tag]: [Layers.TAG_NEW], [Layers.TAG_CHANGED], [Layers.TAG_REMOVED], or ""
     * for one that is as it was. [what]: S5's words of a change ([PLACE], [SIZE], [TYPE], [FIGURES], [LAYER],
     * [DETAILS]). [from] is null for an added item, [to] for a removed one; an unchanged one has only [to]'s answer.
     */
    class Change(val tag: String, val surface: String, val list: String, val layer: String, val id: String, val code: String,
                 val layerFrom: String?, val what: List<String>, val from: Side?, val to: Side?)

    /** A revision's changes. [count]: added, changed and removed together -- "R2 open · changes: 3". */
    class Changes(val added: List<Change>, val changed: List<Change>, val removed: List<Change>, val unchanged: List<Change>) {
        val count: Int get() = added.size + changed.size + removed.size
    }

    @Suppress("UNCHECKED_CAST")
    private fun side(m: Map<*, *>?): Side? = if (m == null) null else Side((obj(m["item"]) as? Map<String, Any?>) ?: emptyMap(),
        (obj(m["figures"]) as? Map<String, Any?>) ?: emptyMap(), obj(m["answer"]) as? Map<String, Any?>)

    /** `GET …/revisions/<n>/changes`, read. */
    fun changes(body: Map<String, Any?>?): Changes {
        fun head(tag: String, m: Map<*, *>, from: Side?, to: Side?) = Change(tag, AsIsPath.ownSurface(str(m["surface"])), str(m["list"]), str(m["layer"]),
            str(m["id"]), str(m["code"]), (m["layer_from"] as? String), list(m["what"]).filterIsInstance<String>(), from, to)
        fun each(k: String) = list(body?.get(k)).mapNotNull { obj(it) }
        return Changes(
            each("added").map { head(Layers.TAG_NEW, it, null, side(it)) },
            each("changed").map { head(Layers.TAG_CHANGED, it, side(obj(it["from"])), side(obj(it["to"]))) },
            each("removed").map { head(Layers.TAG_REMOVED, it, side(it), null) },
            each("unchanged").map { head("", it, null, side(it)) })
    }

    private class Item(val surface: String, val list: String, val layer: String, val id: String, val code: String,
                       val item: Map<String, Any?>, val answer: Map<String, Any?>?, val figures: Map<String, Any?>) {
        fun side() = Side(item, figures, answer)
    }

    private val NOT = setOf("life", "lifeAt", "lifeAs", "locked")
    private val CH_TYPE = mapOf(Layers.ELS to listOf("t", "sub", "code"), Layers.MEAS to listOf("kind", "code"), Layers.CHAIN_LIST to listOf("axis", "code"))
    private val CH_PLACE = mapOf(Layers.ELS to emptyList(), Layers.MEAS to listOf("pts"), Layers.CHAIN_LIST to listOf("nodes"))
    private val CH_BOX = listOf("x0", "x1", "y0", "y1", Quad.KEY)

    private fun keyOf(e: Map<String, Any?>, k: String): String = if (e.containsKey(k)) Layers.canon(e[k]) else ""
    private fun span(e: Map<String, Any?>, a: String, b: String): String {
        val x = e[a]; val y = e[b]
        return if (x is Number && y is Number) "n" + (y.toDouble() - x.toDouble()) else keyOf(e, a) + "|" + keyOf(e, b)
    }

    private fun itemKey(e: Map<String, Any?>): String {
        val id = e["id"] as? String ?: ""; val code = e["code"] as? String ?: ""
        return when {
            id.isNotEmpty() -> "id\u0000$id"
            code.isNotEmpty() -> "c\u0000$code"
            else -> "j\u0000" + Layers.canon(e.filterKeys { it !in NOT })
        }
    }

    private fun itemsOf(snap: Snapshot): LinkedHashMap<String, Item> {
        val out = LinkedHashMap<String, Item>()
        for (s in SurfaceOrder.DISPLAY) {
            val x = snap.surfaces[s] ?: continue
            val answers = x[ANSWERS].orEmpty()
            for (l in LISTS) for (e in x[l].orEmpty()) {
                val base = s + "\u0001" + l + "\u0001" + itemKey(e)
                var k = base; var n = 1
                while (out.containsKey(k)) { n++; k = base + "\u0001" + n }
                val id = e["id"] as? String ?: ""; val code = e["code"] as? String ?: ""
                val answer = if (id.isEmpty()) null else answers.firstOrNull { it["on"] == id }
                val figures = snap.readings.filterKeys { code.isNotEmpty() && it.startsWith("$code.") }.toSortedMap()
                out[k] = Item(s, l, Layers.of(e), id, code, e, answer, figures)
            }
        }
        return out
    }

    private fun itemChange(a: Item, b: Item): List<String> {
        val what = ArrayList<String>()
        val x = a.item; val y = b.item; val l = b.list; val moved = a.layer != b.layer
        fun differs(keys: Collection<String>) = keys.any { keyOf(x, it) != keyOf(y, it) }
        if (if (l == Layers.ELS) keyOf(x, "x0") != keyOf(y, "x0") || keyOf(x, "y0") != keyOf(y, "y0") else differs(CH_PLACE[l].orEmpty())) what.add(PLACE)
        if (l == Layers.ELS && (span(x, "x0", "x1") != span(y, "x0", "x1") || span(x, "y0", "y1") != span(y, "y0", "y1") ||
                keyOf(x, Quad.KEY) != keyOf(y, Quad.KEY))) what.add(SIZE)
        if (differs(CH_TYPE[l].orEmpty())) what.add(TYPE)
        if (Layers.canon(a.figures) != Layers.canon(b.figures)) what.add(FIGURES)
        if (moved) what.add(LAYER)
        val named = HashSet<String>(CH_TYPE[l].orEmpty() + CH_PLACE[l].orEmpty() + (if (l == Layers.ELS) CH_BOX else emptyList()) + NOT +
            (if (moved) listOf(Layers.KEY_BORN) else emptyList()))
        if (differs((x.keys + y.keys).filter { it !in named })) what.add(DETAILS)
        return what
    }

    /**
     * THE CHANGES FROM ONE SNAPSHOT TO ANOTHER -- S5's `revisionChanges`, to the letter: an item is the same item by
     * its `id` on its surface; added, changed (with what), removed, and the ones that are as they were; a new vendor
     * answer alone is no change. [from] null = since nothing: everything is added. The phone uses it for the OPEN
     * revision (from the last frozen one to the room as it stands), for which S5 has no route.
     */
    fun diff(from: Snapshot?, to: Snapshot): Changes {
        val a = if (from == null) LinkedHashMap() else itemsOf(from)
        val b = itemsOf(to)
        val added = ArrayList<Change>(); val changed = ArrayList<Change>(); val removed = ArrayList<Change>(); val same = ArrayList<Change>()
        for ((k, y) in b) {
            val x = a[k]
            if (x == null) { added.add(Change(Layers.TAG_NEW, y.surface, y.list, y.layer, y.id, y.code, null, emptyList(), null, y.side())); continue }
            val what = itemChange(x, y)
            if (what.isNotEmpty()) changed.add(Change(Layers.TAG_CHANGED, y.surface, y.list, y.layer, y.id, y.code,
                if (x.layer != y.layer) x.layer else null, what, x.side(), y.side()))
            else same.add(Change("", y.surface, y.list, y.layer, y.id, y.code, null, emptyList(), null, Side(emptyMap(), emptyMap(), y.answer)))
        }
        for ((k, x) in a) if (!b.containsKey(k)) removed.add(Change(Layers.TAG_REMOVED, x.surface, x.list, x.layer, x.id, x.code, null, emptyList(), x.side(), null))
        return Changes(added, changed, removed, same)
    }

    /** The tags the photo draws while a revision is open: + new and ~ changed, by item id. A removed item is not on the photo. */
    fun tags(c: Changes): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (x in c.added) if (x.id.isNotEmpty()) out[x.id] = Layers.TAG_NEW
        for (x in c.changed) if (x.id.isNotEmpty()) out[x.id] = Layers.TAG_CHANGED
        return out
    }

    private fun answered(a: Map<String, Any?>?): Boolean = a != null && a["ans"] in Layers.ANSWERS

    /** Whether the changed item [c] LOST its vendor answer: it had one of the three, and has none now. */
    fun lostAnswer(c: Change): Boolean = c.tag == Layers.TAG_CHANGED && answered(c.from?.answer) && !answered(c.to?.answer)

    /** The ids of the wishes that lost their answer since the last frozen revision: "Vendor answer cleared" on the photo. */
    fun cleared(c: Changes): Set<String> = c.changed.filter { lostAnswer(it) && it.id.isNotEmpty() }.map { it.id }.toSet()

    // ------------------------------------------------------------------ a change in words

    /** A figure in mm as the phone shows one: the number alone. */
    fun mm(v: Any?): String = when (v) {
        is Number -> Math.round(v.toDouble()).toString()
        null -> ""
        else -> v.toString()
    }

    private fun answerText(tx: Tx, a: Map<String, Any?>): String {
        val word = Layers.answerWord(tx, a["ans"] as String)
        val note = (a["note"] as? String ?: "").trim()
        return if (note.isEmpty()) word else "$word, “$note”"
    }

    /** The word of one of S5's `what`. */
    fun whatWord(tx: Tx, what: String): String = when (what) {
        PLACE -> tx.layer_chg_what_place
        SIZE -> tx.layer_chg_what_size
        TYPE -> tx.layer_chg_what_type
        FIGURES -> tx.layer_chg_what_figures
        LAYER -> tx.layer_chg_what_layer
        else -> tx.layer_chg_what_details
    }

    /**
     * THE LINES UNDER A CHANGE'S CODE on the changes page. Added, removed or as it was: its measured figures (key and
     * number -- never a figure nobody measured) and the vendor's answer. Changed: what changed, in S5's words; each
     * figure that differs as `key  from → to`; and the answer it lost ("Vendor answer cleared. It was: Change, …")
     * or has.
     */
    fun lines(tx: Tx, c: Change): List<String> {
        val out = ArrayList<String>()
        if (c.tag == Layers.TAG_CHANGED) {
            if (c.what.isNotEmpty()) out.add(c.what.joinToString(", ") { whatWord(tx, it) })
            val was = c.from?.figures.orEmpty(); val now = c.to?.figures.orEmpty()
            for (k in (was.keys + now.keys).toSortedSet()) {
                if (Layers.canon(was[k]) == Layers.canon(now[k]) && was.containsKey(k) == now.containsKey(k)) continue
                out.add(k + "  " + mm(was[k]) + " → " + mm(now[k]))
            }
            val before = c.from?.answer
            if (lostAnswer(c)) out.add(tx.layer_chg_cleared_was_x(answerText(tx, before!!)))
            else c.to?.answer?.takeIf { answered(it) }?.let { out.add(tx.layer_chg_answer_x(answerText(tx, it))) }
            return out
        }
        val side = c.to ?: c.from
        side?.figures.orEmpty().toSortedMap().forEach { (k, v) -> out.add(k + "  " + mm(v)) }
        side?.answer?.takeIf { answered(it) }?.let { out.add(tx.layer_chg_answer_x(answerText(tx, it))) }
        return out
    }

    // ------------------------------------------------------------------ a frozen room and this phone's upload

    /**
     * WHETHER AN UPLOAD SENDS THIS CAPTURE'S PHOTOS (the behaviour review of 7 Dec 2026, finding 1). S5 refuses every
     * photo of a capture whose STORED record carries a Wish-list or Vendor item or an answer while its room is frozen
     * (409 `frozen`, `images`), and the upload sends its record first -- which S5 takes only while those locked layers
     * are as frozen, so they are the phone's ([Layers.carries]). Such a capture's photos are what S5 froze: they are
     * not sent. [cached] is the room's freeze as the phone last read it; a stale one is caught by [photoHeld].
     */
    fun sendsPhotos(cached: Freeze, p: SurveyPrep.Prep): Boolean = !(cached.frozen && Layers.carries(p))

    /**
     * A PHOTO PUT S5 REFUSED FOR THE FROZEN ROOM ([status], [body]): not the upload's failure. The photos S5 holds stay
     * as frozen -- none is marked missing, the record is not sent again -- and the upload goes on to the Survey
     * figures, which a frozen room still takes. Any other refusal of a photo still ends the job as before.
     */
    fun photoHeld(status: Int, body: Map<String, Any?>?): Boolean = frozenRefusal(status, body) != null

    /** The code of a figure's key ("FW2.w" is FW2's); "" for a key with none. */
    fun codeOfKey(k: String): String { val i = k.indexOf('.'); return if (i > 0) k.substring(0, i) else "" }

    /** The codes of the items a Freeze locks in [p]: its Wish-list and Vendor items. A figure of one is a locked figure. */
    fun lockedCodes(p: SurveyPrep.Prep): Set<String> =
        Layers.entries(p).filter { it.layer != Layers.SURVEY && it.code.isNotEmpty() }.map { it.code }.toSet()

    /**
     * WHETHER S5 REFUSES A READINGS PATCH of the figures [keys] while the room is [cached] -- refused WHOLE when any key
     * is a figure of a locked item; the Survey figures alone go through, frozen room or not.
     */
    fun figuresRefused(cached: Freeze, p: SurveyPrep.Prep, keys: Collection<String>): Boolean {
        if (!cached.frozen) return false
        val locked = lockedCodes(p)
        return keys.any { codeOfKey(it) in locked }
    }

    // ------------------------------------------------------------------ taking S5's frozen marks back

    /**
     * A capture AS S5 STORES IT (`GET /api/asis/<project>/<room>/c/<capture>`, staff): its prep's `w` -- per surface
     * the lists and the answers -- and its figures, the number of each key.
     */
    class Stored(val w: Map<String, Any?>, val readings: Map<String, Double>)

    /** The stored capture in S5's answer; null when it holds no prep. */
    fun stored(body: Map<String, Any?>?): Stored? {
        val prep = obj(body?.get("prep")) ?: return null
        @Suppress("UNCHECKED_CAST")
        val w = (obj(prep["w"]) as? Map<String, Any?> ?: return null).mapKeys { AsIsPath.ownSurface(it.key) }
        val readings = LinkedHashMap<String, Double>()
        for ((k, x) in obj(body?.get("readings")) ?: emptyMap<String, Any?>()) {
            val v = (x as? Number) ?: (obj(x)?.get("v") as? Number) ?: continue
            if (k is String && v.toDouble().isFinite()) readings[k] = v.toDouble()
        }
        return Stored(w, readings)
    }

    /**
     * TAKE S5'S FROZEN MARKS (the behaviour review of 7 Dec 2026, finding 2): the room [p] with its locked layers put
     * back as S5 holds them for this capture ([s]), so a Wish-list or Vendor edit S5 refused -- made while the phone
     * still read the room as open -- no longer blocks the capture's upload. Per surface and list: the phone's Survey
     * items stay (one whose id S5 holds as a locked item gives way to it), the phone's Wish-list and Vendor items go,
     * and S5's locked items come back as stored; the answers are S5's. The figures of every locked code, and of every
     * item that went, become S5's (none where S5 has none); every other figure -- the Survey's -- stays the phone's.
     * [l], [w], [h]: the room's size, as the prep is saved with it. Null when the room cannot be rebuilt.
     */
    fun takeLocked(p: SurveyPrep.Prep, s: Stored, l: Double, w: Double, h: Double): SurveyPrep.Prep? {
        val enc = SurveyPrepFile.encode(p, l, w, h)
        val mine = enc["w"] as? Map<*, *> ?: return null
        val out = LinkedHashMap<String, Any?>()
        val locked = HashSet<String>(); val gone = HashSet<String>()
        for ((key, v) in mine) {
            val sname = key as? String ?: continue
            @Suppress("UNCHECKED_CAST")
            val so = LinkedHashMap((obj(v) as? Map<String, Any?>) ?: emptyMap())
            val theirsW = obj(s.w[sname])
            for (k in LISTS) {
                val theirs = items(theirsW?.get(k)).filter { Layers.of(it) != Layers.SURVEY }
                val ids = theirs.mapNotNull { (it["id"] as? String)?.takeIf { id -> id.isNotEmpty() } }.toSet()
                val ours = items(so[k])
                val keep = ours.filter { Layers.of(it) == Layers.SURVEY && (it["id"] as? String) !in ids }
                for (e in ours) if (e !in keep) (e["code"] as? String)?.takeIf { it.isNotEmpty() }?.let { gone.add(it) }
                for (e in theirs) (e["code"] as? String)?.takeIf { it.isNotEmpty() }?.let { locked.add(it) }
                if (so.containsKey(k) || theirs.isNotEmpty()) so[k] = keep + theirs
            }
            if (theirsW != null && theirsW.containsKey(ANSWERS) && theirsW[ANSWERS] != null) so[ANSWERS] = theirsW[ANSWERS] else so.remove(ANSWERS)
            out[sname] = so
        }
        val back = LinkedHashMap<String, Any?>(enc); back["w"] = out
        val taken = SurveyPrepFile.decode(back)?.prep ?: return null
        val codes = locked + gone
        val figures = LinkedHashMap<String, Double>()
        for ((k, v) in p.actual) if (codeOfKey(k) !in codes) figures[k] = v
        for ((k, v) in s.readings) if (codeOfKey(k) in locked) figures[k] = v
        taken.actual.clear(); taken.actual.putAll(figures)
        return taken
    }
}

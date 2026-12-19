package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * LAYERS ON A PHOTO (port 63, 7 Dec 2026; Amit, 2 Dec 2026: "Mark types are the stages. Like survey , Wishlist,
 * vendor reviewed , wish list freeze for estimates. Its applicable for every foto"; his eight answers of 6 Dec 2026;
 * the approved pictures in mcft-workspace docs/s2-proposals/2026-12-04-layers and 2026-12-06-revisions; the server's
 * contract, mcft-interior-estimate docs/layers-revisions.md).
 *
 * THERE IS NO STAGE TO MOVE. Every mark, Line, area and chain belongs to ONE layer -- Survey, the Wish list or Vendor
 * review -- and the layer is the key `born` the record already carries: absent or `exist` is Survey, `vadd` is Vendor
 * review, `wish` AND EVERY OTHER PRESENT VALUE is the Wish list ([of], exactly S5's `layerOf`). A record made before
 * this slice has no such key on anything that was surveyed, so it reads as it always did. The photo has a switch that
 * shows one layer or all ([shows], [shown]); a new item joins the layer shown ([joins]); a wish may be TIED to the
 * surveyed mark it is about (`tied`, the mark's id on the same surface); the vendor's answer to a wish is one entry
 * `{id, on, ans, note}` of the surface's `answers` list ([setAnswer]); and a wish that changes loses its answer ON THE
 * PHONE ([afterChange]) -- the server does not clear it.
 *
 * Freeze locks THE ROOM: while it is frozen the Wish-list and Vendor items are read-only and Survey stays open
 * ([hold]). What a frozen room is, its revision R and the project's estimate E are [RoomFreeze].
 *
 * HOW THE SCREEN ASKS: the survey-prep screen hands every rule its stage. With [Features.LAYERS] on it hands a GATE
 * instead ([gate]) -- a number no phase has, so [PhaseTools.phaseOf] answers null and every tool, step and palette
 * rule takes the path it has always taken while the stage is unread -- and the few rules that differ ask [isGate].
 */
object Layers {

    const val SURVEY = "survey"
    const val WISH = "wish"
    const val VENDOR = "vendor"
    const val ALL = "all"

    /** The three layers, in the order the switch shows them. */
    val LAYERS: List<String> = listOf(SURVEY, WISH, VENDOR)

    /** What the switch can show: every layer, or one. */
    val VIEWS: List<String> = listOf(ALL, SURVEY, WISH, VENDOR)

    const val KEY_BORN = MarkLife.KEY_BORN
    const val KEY_TIED = "tied"
    /**
     * `tied` of a wish that is tied to THE SURFACE IT IS ON -- its wall, the floor or the ceiling -- in place of a
     * surveyed mark's id (Amit, 16 Dec 2026: "a cabinet to be tied to a wall … door tied to a wall or opening tied to
     * a wall"; DESIGN-imagemeter §34). A reserved word of the record, sent to S5 as it is; a person is shown the
     * surface's name ([tiedName]).
     */
    const val TIE_SURFACE = "@surface" // text:value a reserved word of the record, never shown
    const val KEY_ANSWERS = "answers"

    const val AGREE = "agree"
    const val CHANGE = "change"
    const val CANNOT = "cannot"

    /** The three answers a vendor gives to a wish, as S5 stores them. */
    val ANSWERS: List<String> = listOf(AGREE, CHANGE, CANNOT)

    /** The three lists of a surface, by the names the record and S5 use. */
    const val ELS = "els"
    const val MEAS = "meas"
    const val CHAIN_LIST = "chains"

    // ------------------------------------------------------------------ which layer

    /**
     * The layer of an item with these keys -- S5's `layerOf`, to the letter: no `born` key, or `exist`, is Survey;
     * `vadd` is Vendor review; `wish` and ANY other present value (a null too) is the Wish list. [MarkLife.bornOf]
     * reads an odd value as Existing; the frozen lock on S5 does not, so this is the rule the layers follow.
     */
    fun of(extra: Map<String, Any?>): String = when {
        !extra.containsKey(KEY_BORN) || extra[KEY_BORN] == MarkLife.EXIST -> SURVEY
        extra[KEY_BORN] == MarkLife.VADD -> VENDOR
        else -> WISH
    }

    /** The `born` a new item of [layer] carries; Survey's is [MarkLife.EXIST], which is written as NO key ([stamp]). */
    fun bornFor(layer: String): String = when (layer) {
        WISH -> MarkLife.WISH
        VENDOR -> MarkLife.VADD
        else -> MarkLife.EXIST
    }

    /** The layer a stored `born` choice names (the capture's remembered "a new mark goes to"); anything else is Survey. */
    fun layerOfBorn(born: String?): String = when (born) {
        MarkLife.WISH -> WISH
        MarkLife.VADD -> VENDOR
        else -> SURVEY
    }

    /**
     * WHETHER A MARK OF [layer] HAS ITS OWN SIZE, A TIE AND A WISH TYPE'S NAME: the Wish list (a client's wish) and,
     * since mark types go by trade (Amit, 18 Dec 2026: "while reviewing vendor also can suggest … a taller grill";
     * DESIGN-imagemeter §37), Vendor review (a vendor's suggestion, `V+`). A Survey mark has measured figures alone.
     */
    fun sized(layer: String): Boolean = layer == WISH || layer == VENDOR

    /**
     * [extra] with the layer changed to [layer], as a NEW map: Survey removes `born`; the Wish list writes `wish`;
     * Vendor review writes `vadd`. `tied` and a wish type's name ([WishTypes.KEY]) are the keys of a [sized] layer and
     * leave with it -- S5 refuses the name on a survey mark. Nothing else is touched -- a layered item carries NO
     * `life`, `lifeAt` or `lifeAs` (those are the old stage's keys, and stay on a record that has them).
     */
    fun stamp(extra: Map<String, Any?>, layer: String): Map<String, Any?> {
        val x = LinkedHashMap(extra)
        if (layer == SURVEY) x.remove(KEY_BORN) else x[KEY_BORN] = bornFor(layer)
        if (!sized(layer)) { x.remove(KEY_TIED); x.remove(WishTypes.KEY) }
        return x
    }

    // ------------------------------------------------------------------ the gate the screen hands the rules

    private const val GATE = 100
    private const val FROZEN = 10

    /** The gate for the layer [view] shown and the room [frozen] or not: a number no phase has ([PhaseTools.STAGES]). */
    fun gate(view: String, frozen: Boolean): Int = GATE + VIEWS.indexOf(view).coerceAtLeast(0) + if (frozen) FROZEN else 0

    /** Whether [stage] is a gate made by [gate] -- never a phase, never the unread stage (null). */
    fun isGate(stage: Int?): Boolean =
        stage != null && stage >= GATE && stage < GATE + 2 * FROZEN && (stage - GATE) % FROZEN < VIEWS.size

    /** The layer the gate [stage] shows; [ALL] for anything that is no gate. */
    fun viewOf(stage: Int?): String = if (isGate(stage)) VIEWS[(stage!! - GATE) % FROZEN] else ALL

    /** Whether the gate [stage] is a frozen room's; false for anything that is no gate. */
    fun frozenOf(stage: Int?): Boolean = isGate(stage) && stage!! - GATE >= FROZEN

    // ------------------------------------------------------------------ what is shown, and what a new item joins

    /**
     * Whether the switch on [view] shows an item of [layer]: All shows all; Survey and the Wish list show their own
     * and HIDE the others; the Vendor view shows the wishes too -- they are what the vendor answers -- and they cannot
     * be moved there ([hold]); since §37 they ARE deleted there, any mark until Freeze ([PhaseTools.delOk]).
     */
    fun shows(view: String, layer: String): Boolean = when (view) {
        SURVEY -> layer == SURVEY
        WISH -> layer == WISH
        VENDOR -> layer == WISH || layer == VENDOR
        else -> true
    }

    /**
     * The layer a NEW item joins: Survey while the room is frozen (the other two are locked); the layer shown when one
     * is shown alone; with All shown, the layer last used ([last], a layer) -- Survey at a room's first opening.
     */
    fun joins(view: String, last: String?, frozen: Boolean): String = when {
        frozen -> SURVEY
        view in LAYERS -> view
        else -> last?.takeIf { it in LAYERS } ?: SURVEY
    }

    /** [joins] for a gate: what [PhaseTools.asFor] answers there, as a `born` ([picked] is the capture's remembered one). */
    fun bornAt(stage: Int?, picked: String?): String = bornFor(joins(viewOf(stage), layerOfBorn(picked), frozenOf(stage)))

    /**
     * [joins] for a gate, as a LAYER: what an item drawn there without a type tool (a Line, an area, a chain) joins.
     * Survey for anything that is no gate -- the old stage stamps those as it always did.
     */
    fun joinsAt(stage: Int?, picked: String?): String =
        if (!isGate(stage)) SURVEY else joins(viewOf(stage), layerOfBorn(picked), frozenOf(stage))

    /**
     * [extra] in the layer of [from] -- a copy stays in its source's layer ("the box alone" copies only the shape's
     * keys). Unchanged when [from] is Survey, so a copy of an old record's mark is exactly as it always was. A copy
     * of a NAMED wish is the same wish type: it keeps the name ([WishTypes.KEY]) and the kind (`sub`) it was placed
     * with (DESIGN-imagemeter §35).
     */
    fun stampLike(extra: Map<String, Any?>, from: Map<String, Any?>): Map<String, Any?> {
        val layer = of(from)
        if (layer == SURVEY) return extra
        val x = stamp(extra, layer)
        val name = WishTypes.nameOf(from) ?: return x
        return LinkedHashMap(x).apply { put(WishTypes.KEY, name); Trades.subOf(from)?.let { put(Trades.KEY_SUB, it) } }
    }

    /**
     * A NEW Line, area or chain [id] of [p] JOINS [layer] (as [joinsAt] answers): Survey writes nothing, so on an old
     * stage the item is exactly as it always was. False when nothing was written.
     */
    fun joinNew(p: SurveyPrep.Prep, id: String, layer: String): Boolean =
        layer in LAYERS && layer != SURVEY && setExtra(p, id) { stamp(it, layer) }

    /** A COPY [id] of [p] joins the layer of its source, whose keys were [from] ([stampLike]). */
    fun copyJoins(p: SurveyPrep.Prep, id: String, from: Map<String, Any?>): Boolean =
        of(from) != SURVEY && setExtra(p, id) { stampLike(it, from) }

    /**
     * Whether the gate [stage] leaves only Select to the type tools: the room frozen with the Wish list or the Vendor
     * view shown -- every item there is held, and a new one would join Survey, which that view hides.
     */
    fun selectOnly(stage: Int?): Boolean = frozenOf(stage) && (viewOf(stage) == WISH || viewOf(stage) == VENDOR)

    /**
     * The room with only what [view] shows: [p] ITSELF with All shown or when nothing is hidden, else a prep whose
     * surfaces hold the shown items alone. The items, the readings, the lines and every `extra` are the SAME objects
     * as [p]'s ([SheetMarks.prep] is the precedent), so a drag on what is drawn moves the real item; anything that
     * adds or removes an item works on [p], never on this.
     */
    fun shown(p: SurveyPrep.Prep, view: String): SurveyPrep.Prep {
        if (view !in LAYERS) return p
        var hid = false
        val out = LinkedHashMap<String, SurveyPrep.Surface>()
        for ((k, sf) in p.surfaces) {
            val els = sf.marks.filter { shows(view, of(it.extra)) }
            val meas = sf.meas.filter { shows(view, of(it.extra)) }
            val chains = sf.chains.filter { shows(view, of(it.extra)) }
            if (els.size == sf.marks.size && meas.size == sf.meas.size && chains.size == sf.chains.size) { out[k] = sf; continue }
            hid = true
            out[k] = SurveyPrep.Surface(sf.lines, sf.set, els.toMutableList(), sf.extra, meas.toMutableList(), sf.measKey,
                chains.toMutableList(), sf.chainsKey)
        }
        return if (hid) SurveyPrep.Prep(out, p.actual, p.extra, p.extraSurfaces) else p
    }

    // ------------------------------------------------------------------ every item, whatever it is

    /** One item of a surface: which [list] of the record it stands in, and its keys. [note]: a Note among the marks. */
    class Entry(val surface: String, val list: String, val id: String, val code: String, val extra: Map<String, Any?>,
                val note: Boolean) {
        val layer: String get() = of(extra)
    }

    /** Every item of [p] -- or of the surface [s] alone -- in the one surface order, marks, then Lines and areas, then chains. */
    fun entries(p: SurveyPrep.Prep, s: String? = null): List<Entry> {
        val out = ArrayList<Entry>()
        for (k in SurfaceOrder.DISPLAY) {
            if (s != null && s != k) continue
            val sf = p.surfaces[k] ?: continue
            sf.marks.forEach { out.add(Entry(k, ELS, it.id, it.code, it.extra, MarkLife.isNote(it))) }
            sf.meas.forEach { out.add(Entry(k, MEAS, it.id, it.code, it.extra, false)) }
            sf.chains.forEach { out.add(Entry(k, CHAIN_LIST, it.id, it.code, it.extra, false)) }
        }
        return out
    }

    /** The item of [p] with the id [id], or null. */
    fun entry(p: SurveyPrep.Prep, id: String): Entry? = entries(p).firstOrNull { it.id == id }

    /** How many items the surface [s] has in each layer, and under [ALL] in all of them: the figures on the switch. */
    fun counts(p: SurveyPrep.Prep, s: String): Map<String, Int> {
        val es = entries(p, s)
        return linkedMapOf(ALL to es.size, SURVEY to es.count { it.layer == SURVEY }, WISH to es.count { it.layer == WISH },
            VENDOR to es.count { it.layer == VENDOR })
    }

    private fun setExtra(p: SurveyPrep.Prep, id: String, f: (Map<String, Any?>) -> Map<String, Any?>): Boolean {
        p.markById(id)?.let { it.second.extra = f(it.second.extra); return true }
        p.measById(id)?.let { it.second.extra = f(it.second.extra); return true }
        p.chainById(id)?.let { it.second.extra = f(it.second.extra); return true }
        return false
    }

    /**
     * MOVE TO LAYER: the item [id] joins [layer]. A wish that leaves the Wish list loses its vendor answer and its
     * tie when it leaves for Survey; a surveyed mark that leaves Survey unties the wishes tied to it. A MARK THAT MOVES
     * INTO OR OUT OF A [sized] LAYER DROPS ITS FIGURES, in this same step (DESIGN-imagemeter §33, wish-size choice 3;
     * §37): a measured figure never becomes a wished or a suggested one, nor a wished one suggested. A Line, an area
     * and a chain keep theirs. False, with nothing changed, when there is no such item or it is in [layer] already.
     */
    fun moveTo(p: SurveyPrep.Prep, id: String, layer: String): Boolean {
        if (layer !in LAYERS) return false
        val e = entry(p, id) ?: return false
        if (e.layer == layer) return false
        setExtra(p, id) { stamp(it, layer) }
        if (e.list == ELS && (sized(e.layer) || sized(layer))) p.actual.keys.removeAll { it.startsWith(e.code + ".") }
        if (e.layer == WISH) p.surfaces[e.surface]?.let { clearAnswer(it, id) }
        prune(p)
        return true
    }

    // ------------------------------------------------------------------ a wish tied to its surface or a surveyed mark

    /**
     * The surveyed marks of the wish's own surface it may be tied to: marks of the Survey layer, never a Note. The
     * SURFACE ITSELF is offered before them ([TIE_SURFACE]): it is there for every wish mark, so it is not in this list.
     * A vendor's suggestion is tied as a wish is ([sized]; DESIGN-imagemeter §37); a survey mark is tied to nothing.
     */
    fun tieable(p: SurveyPrep.Prep, wishId: String): List<SurveyPrep.Mark> {
        val (s, e) = p.markById(wishId) ?: return emptyList()
        if (!sized(of(e.extra))) return emptyList()
        return p.surfaces[s]?.marks.orEmpty().filter { it.id != wishId && of(it.extra) == SURVEY && !MarkLife.isNote(it) }
    }

    /** The surveyed mark the wish [wishId] is tied to, on its own surface; null when it is tied to none that is there. */
    fun tiedTo(p: SurveyPrep.Prep, wishId: String): SurveyPrep.Mark? {
        val (s, e) = p.markById(wishId) ?: return null
        val to = e.extra[KEY_TIED] as? String ?: return null
        return p.surfaces[s]?.marks?.firstOrNull { it.id == to && of(it.extra) == SURVEY }
    }

    /** True when the wish [wishId] is tied to the surface it is on ([TIE_SURFACE]). */
    fun tiedToSurface(p: SurveyPrep.Prep, wishId: String): Boolean =
        p.markById(wishId)?.second?.let { sized(of(it.extra)) && it.extra[KEY_TIED] == TIE_SURFACE } == true

    /**
     * WHAT THE WISH [wishId] IS TIED TO, AS A PERSON READS IT: the surface's name in the language ("Front wall",
     * surface.* through Masters) when it is tied to its surface, the surveyed mark's code when it is tied to one, null
     * when it is tied to nothing that is there.
     */
    fun tiedName(tx: Tx, p: SurveyPrep.Prep, wishId: String): String? =
        if (tiedToSurface(p, wishId)) surfaceName(tx, p, p.markById(wishId)!!.first) else tiedTo(p, wishId)?.code

    /** The surface [s] of [p] by the name a person reads, in the language: what the Tie sheet offers first, and the tag
     *  says -- a single photo's one surface is "Photo" ([SurveyPrep.photoName]; DESIGN-imagemeter §35). */
    fun surfaceName(tx: Tx, p: SurveyPrep.Prep, s: String): String =
        SurveyPrep.photoName(tx, p, s) ?: SurveyPrep.NAME[s]?.let { Masters.surface(tx, it) } ?: s

    /**
     * TIE the wish [wishId] to the surveyed mark [toId] of the same surface (`tied` = that mark's id), or, with
     * [TIE_SURFACE], to the surface it is on (`tied` = that word). ONE tie: the new one takes the old one's place.
     * False when it may not be.
     */
    fun tie(p: SurveyPrep.Prep, wishId: String, toId: String): Boolean {
        val e = p.markById(wishId)?.second ?: return false
        if (if (toId == TIE_SURFACE) !sized(of(e.extra)) else tieable(p, wishId).none { it.id == toId }) return false
        e.extra = SurveyPrep.withKey(e.extra, KEY_TIED, toId)
        return true
    }

    /** UNTIE: the key leaves the wish. False when it carried none. */
    fun untie(p: SurveyPrep.Prep, wishId: String): Boolean {
        val e = p.markById(wishId)?.second ?: return false
        if (!e.extra.containsKey(KEY_TIED)) return false
        e.extra = LinkedHashMap(e.extra).apply { remove(KEY_TIED) }
        return true
    }

    /**
     * What an edit can leave behind, taken away: a `tied` that names no surveyed mark of its surface (the mark was
     * deleted or moved to another layer), and an answer `on` an id that is no wish of its surface any more. A tie to
     * the surface ([TIE_SURFACE]) has nothing that can go, and stays.
     */
    fun prune(p: SurveyPrep.Prep) {
        for ((_, sf) in p.surfaces) {
            val surveyed = sf.marks.filter { of(it.extra) == SURVEY }.map { it.id }.toSet()
            for (e in sf.marks) {
                val to = e.extra[KEY_TIED] ?: continue
                if (!sized(of(e.extra)) || to != TIE_SURFACE && to !in surveyed) e.extra = LinkedHashMap(e.extra).apply { remove(KEY_TIED) }
            }
            val list = sf.extra[KEY_ANSWERS] as? List<*> ?: continue
            val wishes = (sf.marks.filter { of(it.extra) == WISH }.map { it.id } + sf.meas.filter { of(it.extra) == WISH }.map { it.id } +
                sf.chains.filter { of(it.extra) == WISH }.map { it.id }).toSet()
            val kept = list.filter { a -> a !is Map<*, *> || a["on"] !is String || a["on"] in wishes }
            if (kept.size != list.size) sf.extra = SurveyPrep.withKey(sf.extra, KEY_ANSWERS, kept)
        }
    }

    // ------------------------------------------------------------------ the vendor's answer to a wish

    /** One answer as the record keeps it: `{id, on, ans, note}`. */
    class Answer(val id: String, val on: String, val ans: String, val note: String)

    /**
     * The vendor's answer to the wish [id] on [sf]: the FIRST entry `on` that id, as S5 reads it, and only when its
     * `ans` is one of the three -- anything else is no answer yet.
     */
    fun answerOn(sf: SurveyPrep.Surface, id: String): Answer? {
        val list = sf.extra[KEY_ANSWERS] as? List<*> ?: return null
        val a = list.firstOrNull { it is Map<*, *> && it["on"] == id } as? Map<*, *> ?: return null
        val ans = a["ans"] as? String ?: return null
        if (ans !in ANSWERS) return null
        return Answer(a["id"] as? String ?: "", id, ans, a["note"] as? String ?: "")
    }

    /**
     * RECORD the vendor's answer [ans] (one of [ANSWERS]) with its [note] on the wish [wishId] of [sf]: the entry
     * `on` it is rewritten, keeping its id and every key it has; else a new `{id, on, ans, note}` with the id [newId]
     * joins the list. Nothing is ever ADDED to an entry -- S5's frozen lock compares an answer whole. False, with
     * nothing written, for an answer that is none of the three, for a Change or a Cannot with no note ([needsNote]),
     * and for a stored `answers` that is no list (kept as it is; S5 reads it as one entry).
     */
    fun setAnswer(sf: SurveyPrep.Surface, wishId: String, ans: String, note: String, newId: String): Boolean {
        if (ans !in ANSWERS || needsNote(ans, note)) return false
        val stored = sf.extra[KEY_ANSWERS]
        if (stored != null && stored !is List<*>) return false
        val list = ArrayList<Any?>((stored as? List<*>).orEmpty())
        val i = list.indexOfFirst { it is Map<*, *> && it["on"] == wishId }
        if (i >= 0) {
            val m = LinkedHashMap<String, Any?>()
            (list[i] as Map<*, *>).forEach { (k, v) -> m[k.toString()] = v }
            m["ans"] = ans; m["note"] = note
            list[i] = m
        } else list.add(linkedMapOf<String, Any?>("id" to newId, "on" to wishId, "ans" to ans, "note" to note))
        sf.extra = SurveyPrep.withKey(sf.extra, KEY_ANSWERS, list)
        return true
    }

    /** CLEAR the answer to [wishId] on [sf]: every entry `on` it leaves the list. False when there was none. */
    fun clearAnswer(sf: SurveyPrep.Surface, wishId: String): Boolean {
        val list = sf.extra[KEY_ANSWERS] as? List<*> ?: return false
        val kept = list.filter { it !is Map<*, *> || it["on"] != wishId }
        if (kept.size == list.size) return false
        sf.extra = SurveyPrep.withKey(sf.extra, KEY_ANSWERS, kept)
        return true
    }

    /** The word of an answer: Agree, Change, Cannot. */
    fun answerWord(tx: Tx, ans: String): String = when (ans) {
        AGREE -> tx.layer_ans_agree
        CHANGE -> tx.layer_ans_change
        else -> tx.layer_ans_cannot
    }

    /**
     * WHETHER THE ANSWER [ans] MAY NOT BE KEPT WITH THE NOTE [note] (Amit, 18 Dec 2026: "if vendor is not agree, he must
     * comment with his notes there"; DESIGN-imagemeter §37): Change and Cannot need a note, Agree none. S5 QUOTE stage
     * keeps an answer with an empty note (5ea8ff7, 19 Dec 2026), so the phone is the only guard: the screen asks this
     * first, to say why, and [setAnswer] refuses what it says. An answer S5 sends back is read as it is ([answerOn]).
     */
    fun needsNote(ans: String, note: String): Boolean = (ans == CHANGE || ans == CANNOT) && note.isBlank()

    /**
     * WHETHER THE VENDOR'S SHEET SENDS THE ANSWER [picked] WITH THE NOTE [note] AS IT IS LEFT -- by the note's Done, by
     * Close, by Back or by a tap outside it (the review of the trades build, 19 Dec 2026: a note typed was lost on Back):
     * an answer picked that may be kept ([needsNote]) and is not the answer [was] already kept with that note. A Change
     * or a Cannot left with no note sends nothing, and the answer that was stays.
     */
    fun answerSends(picked: String?, note: String, was: Answer?): Boolean =
        picked != null && !needsNote(picked, note) && (was == null || picked != was.ans || note.trim() != was.note)

    // ------------------------------------------------------------------ a changed wish loses its answer

    /** A value as one text, the same for 100 and 100.0, with a map's keys in order: what two readings of a record are compared by. */
    fun canon(v: Any?): String = when (v) {
        null -> "null"
        is Number -> v.toDouble().let { d -> if (d == Math.rint(d) && Math.abs(d) < 1e15) d.toLong().toString() else d.toString() }
        is String -> "\"" + v + "\""
        is Boolean -> v.toString()
        is DoubleArray -> v.joinToString(",", "[", "]") { canon(it) }
        is Array<*> -> v.joinToString(",", "[", "]") { canon(it) }
        is Map<*, *> -> v.entries.sortedBy { it.key.toString() }.joinToString(",", "{", "}") { it.key.toString() + ":" + canon(it.value) }
        is Iterable<*> -> v.joinToString(",", "[", "]") { canon(it) }
        else -> v.toString()
    }

    /**
     * What a wish IS, for the rule "a changed wish loses its vendor answer": its PLACE, its SIZE, its TYPE and its
     * FIGURES (the approved notes' reading of "changed"), as one text. A mark: `t`, `sub`, `code`, its box and its
     * four corners; a Line or an area: its kind, code and points; a chain: its axis, code and nodes; and for each the
     * readings keyed under its code. NOT its note, its tie or its lock: writing a note on a wish, or tying it, keeps
     * the vendor's answer.
     */
    fun signature(p: SurveyPrep.Prep, id: String): String? {
        val own: String; val code: String
        val m = p.markById(id)?.second
        if (m != null) {
            code = m.code
            own = canon(listOf(m.t, m.extra["sub"], m.code, m.x0, m.x1, m.y0, m.y1, m.extra[Quad.KEY]))
        } else {
            val me = p.measById(id)?.second
            if (me != null) { code = me.code; own = canon(listOf(me.kind, me.code, me.pts)) } else {
                val c = p.chainById(id)?.second ?: return null
                code = c.code; own = canon(listOf(c.axis, c.code, c.nodes))
            }
        }
        val figures = p.actual.filterKeys { it.startsWith("$code.") }
        return own + canon(figures)
    }

    private fun wishKeys(p: SurveyPrep.Prep): List<Entry> = entries(p).filter { it.layer == WISH }

    /**
     * AFTER EVERY CHANGE to the room: what an edit left behind is taken away ([prune]), and every wish whose
     * [signature] is no longer the one remembered in [sigs] LOSES ITS VENDOR ANSWER. [sigs] is the screen's memory,
     * by surface and id; it is brought up to date. The codes of the wishes whose answer was cleared, for
     * "Vendor answer cleared: …". The first call, with an empty memory, clears nothing.
     */
    fun afterChange(p: SurveyPrep.Prep, sigs: MutableMap<String, String>): List<String> {
        prune(p)
        val cleared = ArrayList<String>()
        val now = LinkedHashMap<String, String>()
        for (e in wishKeys(p)) {
            val key = e.surface + "/" + e.id
            val sig = signature(p, e.id) ?: continue
            now[key] = sig
            val was = sigs[key]
            if (was != null && was != sig && p.surfaces[e.surface]?.let { clearAnswer(it, e.id) } == true) cleared.add(e.code)
        }
        sigs.clear(); sigs.putAll(now)
        return cleared
    }

    /**
     * AFTER AN UNDO OR A REDO: [back] is the room as the step [step] held it -- but the readings are never undone
     * ([SurveyPrepEdit.undoTo]; save those of a mark that crossed into or out of the Wish list, DESIGN-imagemeter §33),
     * so a wish may come back with the answer the vendor gave to OTHER figures. Every wish
     * of [back] whose [signature] differs from its signature in [step] loses that answer; [sigs] is then set to what
     * [back] is, so the next [afterChange] compares with this state and not with the one that was undone. The codes
     * cleared.
     */
    fun reconcile(back: SurveyPrep.Prep, step: SurveyPrep.Prep, sigs: MutableMap<String, String>): List<String> {
        prune(back)
        val cleared = ArrayList<String>()
        sigs.clear()
        for (e in wishKeys(back)) {
            val sig = signature(back, e.id) ?: continue
            sigs[e.surface + "/" + e.id] = sig
            val was = signature(step, e.id)
            if (was != null && was != sig && back.surfaces[e.surface]?.let { clearAnswer(it, e.id) } == true) cleared.add(e.code)
        }
        return cleared
    }

    /**
     * THE SCREEN'S MEMORY SET TO THE ROOM AS IT IS, clearing nothing and pruning nothing: on opening a room, after
     * a Freeze or an Unfreeze, and after a change made while the room is frozen (which never clears an answer).
     */
    fun seed(p: SurveyPrep.Prep, sigs: MutableMap<String, String>) {
        sigs.clear()
        for (e in wishKeys(p)) signature(p, e.id)?.let { sigs[e.surface + "/" + e.id] = it }
    }

    /** The ids of the wishes of [p] that carry a vendor answer: taken before and after a change, the ones that lost it. */
    fun answeredIds(p: SurveyPrep.Prep): Set<String> =
        wishKeys(p).filter { e -> p.surfaces[e.surface]?.let { answerOn(it, e.id) } != null }.map { it.id }.toSet()

    // ------------------------------------------------------------------ read-only: the frozen room, the Vendor view

    /** Why an item is held: the room is frozen; or it is a wish and the Vendor view is shown. */
    enum class Hold { FROZEN, VENDOR_VIEW }

    /**
     * Whether an item with these keys is READ-ONLY at the gate [stage], and why: a Wish-list or Vendor item while
     * the room is frozen; a wish while the Vendor view is shown (it is answered there, never moved -- but since
     * DESIGN-imagemeter §37, "Any mark until Freeze", it is DELETED there: [PhaseTools.delOk] asks only [Hold.FROZEN]).
     * SURVEY IS NEVER HELD. Null for anything that is no gate.
     */
    fun hold(extra: Map<String, Any?>, stage: Int?): Hold? {
        if (!isGate(stage)) return null
        val l = of(extra)
        return when {
            l == SURVEY -> null
            frozenOf(stage) -> Hold.FROZEN
            l == WISH && viewOf(stage) == VENDOR -> Hold.VENDOR_VIEW
            else -> null
        }
    }

    /** [hold] for the item of [p] with the id [id]; null for an id that is no item. */
    fun hold(p: SurveyPrep.Prep, id: String, stage: Int?): Hold? = entry(p, id)?.let { hold(it.extra, stage) }

    /**
     * THE VENDOR VIEW'S "No answer yet" LEADS TO THE ANSWER (Amit, 16 Dec 2026: "I am not sure how vendor is answering
     * to wish list ?" -- staff key it in on the phone; DESIGN-imagemeter §34): whether PICKING the item [id] at the
     * gate [stage] opens its ONE sheet at once, laid out for the vendor -- the wish's size and tie, the client's note,
     * the answer (DESIGN-imagemeter §37). True for a wish seen in the Vendor view of an OPEN room -- the one place
     * where nothing else of a wish can be changed -- that has no answer yet. An answered wish is picked as ever (its
     * gold box opens the same sheet, where the answer is changed), and a frozen room holds the answer itself.
     */
    fun answerWaits(p: SurveyPrep.Prep, id: String, stage: Int?): Boolean {
        val e = entry(p, id) ?: return false
        return !e.note && hold(e.extra, stage) == Hold.VENDOR_VIEW && p.surfaces[e.surface]?.let { answerOn(it, id) } == null
    }

    /**
     * [hold] for a READING: the key `<code>.<measure>` is held when the item that owns the code is. A figure of a
     * frozen wish is one S5 refuses (its `frozen_keys`), so the phone does not take it.
     */
    fun heldKey(p: SurveyPrep.Prep, key: String, stage: Int?): Hold? {
        if (!isGate(stage)) return null
        val code = key.substringBefore('.')
        return entries(p).firstOrNull { it.code == code }?.let { hold(it.extra, stage) }
    }

    /** What a refused act on a held item says. */
    fun refuse(tx: Tx, code: String, h: Hold): String = when (h) {
        Hold.FROZEN -> tx.layer_refuse_frozen_x(code.ifEmpty { tx.phase_this })
        Hold.VENDOR_VIEW -> tx.layer_refuse_vendor_view_x(code.ifEmpty { tx.phase_this })
    }

    /**
     * Whether Clear, Lock all and Start over may run at the gate [stage]: they act on every layer's items, so only
     * with All shown and the room not frozen.
     */
    fun bulk(stage: Int?): Boolean = !frozenOf(stage) && viewOf(stage) == ALL

    /** What a refused Clear or Lock all says at a gate. */
    fun refuseBulk(tx: Tx, stage: Int?): String = if (frozenOf(stage)) tx.layer_refuse_bulk_frozen else tx.layer_refuse_bulk_view

    // ------------------------------------------------------------------ the words

    /** A layer's full name: All, Survey, Wish list, Vendor review. */
    fun name(tx: Tx, layer: String): String = when (layer) {
        SURVEY -> tx.layer_survey
        WISH -> tx.layer_wish
        VENDOR -> tx.layer_vendor_review
        else -> tx.layer_all
    }

    /** The second half of a type tool's chip at a gate: "to Wish list". */
    fun chipTo(tx: Tx, stage: Int?, picked: String?): String = tx.layer_to_x(name(tx, layerOfBorn(bornAt(stage, picked))))

    // ------------------------------------------------------------------ the count a Freeze shows

    /** One photo's line of the Freeze sheet: its wishes, how many the vendor answered, and its Vendor marks. */
    class Row(val surface: String, val wishes: Int, val answered: Int, val vendor: Int)

    /** The room's count for the Freeze sheet. [unanswered]: the codes of the wishes with no vendor answer, in order. */
    class Tally(val rows: List<Row>, val wishes: Int, val answered: Int, val vendor: Int, val unanswered: List<String>)

    /**
     * What a Freeze would lock, photo by photo in the one surface order -- S5's `snapshotCounts` on the phone's own
     * record: a wish is every Wish-list item (a mark, a Line, an area, a chain) that is no Note; it is answered when
     * [answerOn] reads an answer; a Vendor mark is counted, never asked for an answer. A photo with neither has no
     * line.
     */
    fun tally(p: SurveyPrep.Prep): Tally {
        val rows = ArrayList<Row>(); val open = ArrayList<String>()
        for (s in SurfaceOrder.DISPLAY) {
            val sf = p.surfaces[s] ?: continue
            val es = entries(p, s).filter { !it.note }
            val wishes = es.filter { it.layer == WISH }
            val vendor = es.count { it.layer == VENDOR }
            if (wishes.isEmpty() && vendor == 0) continue
            val un = wishes.filter { answerOn(sf, it.id) == null }
            open.addAll(un.map { it.code })
            rows.add(Row(s, wishes.size, wishes.size - un.size, vendor))
        }
        return Tally(rows, rows.sumOf { it.wishes }, rows.sumOf { it.answered }, rows.sumOf { it.vendor }, open)
    }

    /** Whether the room carries anything a frozen room locks: a Wish-list or Vendor item, or a stored answer. */
    fun carries(p: SurveyPrep.Prep): Boolean =
        entries(p).any { it.layer != SURVEY } || p.surfaces.values.any { (it.extra[KEY_ANSWERS] as? List<*>)?.isNotEmpty() ?: (it.extra[KEY_ANSWERS] != null) }

    // ------------------------------------------------------------------ how a layered item is drawn

    const val TAG_NEW = "new"
    const val TAG_CHANGED = "changed"
    const val TAG_REMOVED = "removed"

    /** The colours of the two layers that are not Survey (the Wish list's teal, the Vendor's violet) and of the tags. */
    const val WISH_COLOUR = 0x0F766E
    const val VENDOR_COLOUR = 0x6741d9
    const val NEW_COLOUR = 0x2f9e44
    const val CHANGED_COLOUR = 0xe67700
    const val REMOVED_COLOUR = 0xc92a2a

    /** The frozen snowflake and the arrow of a tie: glyphs, the same in every language. */
    const val FROZEN_GLYPH = "❄"
    const val TIE_GLYPH = "→"

    /**
     * What the painter needs beside the room: the layer [view] shown, whether the room is [frozen], the revision
     * [tags] by item id ([TAG_NEW] / [TAG_CHANGED]; empty unless a revision is open and S5's last frozen one was
     * read), the ids of the wishes whose answer was [cleared] and not given again, and whether its wishes and
     * suggestions are drawn [strong] -- the client's file alone (RoomExport.look; [STRONG_W]).
     */
    class Look(val view: String, val frozen: Boolean, val tags: Map<String, String> = emptyMap(), val cleared: Set<String> = emptySet(),
               val strong: Boolean = false)

    /**
     * THE CLIENT'S FILE DRAWS ITS WISHES STRONG (Amit, 18 Dec 2026: "client wish list is very dim on export. it should
     * be visible."; docs/s2-proposals/2026-12-18-trades/ choice 19 and its picture `t12`; DESIGN-imagemeter §37): a
     * wish's or a suggestion's line [STRONG_W] u wide -- twice a mark's -- in its type's colour over a dark casing
     * ([STRONG_CASE] at [STRONG_CASE_ALPHA], [STRONG_CASE_W] u), a fill of about a fifth ([STRONG_FILL_ALPHA]), and
     * its number on a disc of that colour ([STRONG_DISC_R] u, edged white [STRONG_DISC_EDGE] u and ringed dark
     * [STRONG_RING_W] u), the number bold in [STRONG_FS] u, in [discInk]. A wish is solid; a vendor's suggestion keeps
     * its dots ([STRONG_DOT], round, each one cased); in a frozen room both are solid.
     */
    const val STRONG_W = 5.0
    const val STRONG_CASE = 0x1b1c19
    const val STRONG_CASE_ALPHA = 0xb3
    const val STRONG_CASE_W = 8.75
    const val STRONG_FILL_ALPHA = 0x38
    val STRONG_DOT: List<Double> = listOf(0.2, 9.2)
    const val STRONG_DISC_R = 18.0
    const val STRONG_DISC_EDGE = 3.6
    const val STRONG_RING_W = 2.0
    const val STRONG_FS = 24.0
    /** How far a number's disc reaches from its centre, u: its dark ring's outer edge. */
    const val STRONG_DISC_REACH = STRONG_DISC_R + STRONG_DISC_EDGE / 2 + STRONG_RING_W

    /** The ink of a number on a disc of [rgb]: dark on a light colour (its luma over .6, as `t12` reads it), else white. */
    fun discInk(rgb: Int): Int {
        val r = (rgb shr 16) and 0xff; val g = (rgb shr 8) and 0xff; val b = rgb and 0xff
        return if ((.299 * r + .587 * g + .114 * b) / 255 > .6) STRONG_CASE else 0xffffff
    }

    /** The colour of a layer's outline; null for Survey, which keeps the colour it always had. */
    fun colour(layer: String): Int? = when (layer) {
        WISH -> WISH_COLOUR
        VENDOR -> VENDOR_COLOUR
        else -> null
    }

    /**
     * The stroke of a layered item's outline: the Wish list dashed, the Vendor dotted, and BOTH SOLID while the room
     * is frozen (the snowflake says the rest). Null for Survey, and for a mark that carries an old `life` past
     * Existing -- that one is drawn by its state, as before. [strong], the client's file: [STRONG_W] wide, a wish
     * solid and a suggestion in [STRONG_DOT]'s round dots (both solid while frozen).
     */
    fun stroke(extra: Map<String, Any?>, frozen: Boolean, strong: Boolean = false): MarkLife.Stroke? {
        val l = of(extra)
        if (l == SURVEY) return null
        if (strong) return if (frozen || l == WISH) MarkLife.Stroke(emptyList(), STRONG_W) else MarkLife.Stroke(STRONG_DOT, STRONG_W, round = true)
        if (frozen) return MarkLife.Stroke(emptyList(), null)
        return MarkLife.stroke(if (l == WISH) MarkLife.WISH else MarkLife.VADD)
    }

    /**
     * THE TAG AFTER A LAYERED MARK'S CODE, with [look]: null -- nothing beyond what [MarkLife.tag] draws -- for a
     * Survey mark, a Note, and a mark with an old `life` past Existing. Else: in the glyph slot the snowflake of a
     * frozen room and the tie ("→FD1"; "→Front wall" for a wish or a suggestion tied to its surface); the ✎ of a
     * note; the Vendor badge; and ONE pill, the first that applies --
     * the revision tag (+ new, ~ changed), the vendor's answer, "Vendor answer cleared", and, in the Vendor view
     * only, "No answer yet". In All an unanswered wish carries no pill. THE WISH LIST VIEW SHOWS NO VENDOR ANSWER
     * (Amit, 18 Dec 2026; DESIGN-imagemeter §37): neither the answer nor "cleared" there. [crowded] keeps a pill's
     * first word.
     */
    fun tag(tx: Tx, p: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark, crowded: Boolean, look: Look): MarkLife.Tag? {
        if (MarkLife.isNote(e) || MarkLife.lifeOf(e) != MarkLife.EXIST) return null
        val l = of(e.extra)
        if (l == SURVEY) return null
        val sf = p.surfaces[s]
        val tied = if (sized(l)) tiedName(tx, p, e.id) else null
        val act = listOfNotNull(if (look.frozen) FROZEN_GLYPH else null, tied?.let { TIE_GLYPH + it }).joinToString(" ").ifEmpty { null }
        val note = MarkLife.noteOf(e.extra).trim().isNotEmpty()
        val answers = look.view != WISH
        val answer = if (l == WISH && answers && sf != null) answerOn(sf, e.id) else null
        var colour = colour(l)!!
        val pill: String? = when {
            look.tags[e.id] == TAG_NEW -> { colour = NEW_COLOUR; tx.layer_tag_new }
            look.tags[e.id] == TAG_CHANGED -> { colour = CHANGED_COLOUR; tx.layer_tag_changed }
            answer != null -> { colour = VENDOR_COLOUR; answerWord(tx, answer.ans) }
            l == WISH && answers && e.id in look.cleared -> { colour = VENDOR_COLOUR; tx.layer_ans_cleared }
            l == WISH && look.view == VENDOR -> { colour = VENDOR_COLOUR; tx.layer_ans_none }
            else -> null
        }
        val shownPill = if (crowded) pill?.substringBefore(' ') else pill
        val vplus = if (l == VENDOR) tx.life_vadd_badge else null
        if (act == null && !note && vplus == null && shownPill == null) return null
        return MarkLife.Tag(act, note, vplus, shownPill, colour, 1.0)
    }
}

package com.malletcrafts.interiorestimate.pano

/**
 * WHICH MARKS A DRAWING OF A FACE SHOWS, BY WHO IT IS FOR (port 62 slice L2, 11 Nov 2026; DESIGN-port62 section 3.2 and
 * the plan critic's finding 3).
 *
 * Survey prep's painter (the app's SurveyPrepDraw.drawMarks) has two kinds of caller. The screen is the OFFICE's:
 * staff see every mark with its state. FaceWriter's saved "<face> survey marks" pictures are for [Audience.OTHERS]:
 * they go to the gallery for the handover folder, "documents other parties consume". Drawn like the screen, every Save
 * would write a wish's state and act into that JPEG -- and, once the Note exists (slice L6), the first words of an
 * OFFICE-ONLY note. So the painter is HANDED its marks by [marks], and for anyone but the office that is THE ROOM AS
 * SURVEYED, until Amit rules what such a picture carries once wishes exist (DESIGN-port62 Q-list 7):
 *  - a mark born a Client wish or Vendor added is left out: it is not in the room;
 *  - a Note is left out, whatever its audience;
 *  - every other mark is given WITHOUT its state, act, why, note and audience -- so a surveyed window the client wants
 *    replaced, or a wish since Dropped, reads as the window that is there.
 * It is the rule S5 answers a vendor or a client login with (slice RD, DESIGN-port62 section 3.11), so outside the
 * office the phone's files and the web give one answer.
 *
 * AN ALLOW-LIST, NOT A DENY-LIST: [asSurveyed] keeps a mark's seven own fields and the keys [KEPT] names, and nothing
 * else. A key a later build adds to a mark is therefore office-only until this list names it; and since the painter
 * reads a mark's state from the mark it is handed, a sheet for others CANNOT draw one -- there is no second switch in
 * the painter to forget. `born` is read the same way: anything but absent or "exist" is not in the room, a value a
 * later build writes included.
 *
 * A Tape, a Line, an area and a chain are drawn as they are for the office and for the room as surveyed: no painter
 * draws their note or their trade, and they carry no state. Pure, and it takes no language: what an EXPORT draws is
 * decided here.
 *
 * THE ROOM EXPORT'S TWO FILES OF THE WISH ROUND (14 Dec 2026) are the first documents that carry a wish OUT of the
 * office, so each has an audience of its own -- [Audience.VENDOR] for the vendor-review file and the frozen scope,
 * [Audience.CLIENT] for the client's wish list -- and an allow-list of its own, read exactly: see "the two files of
 * the wish round" below. Neither shows anything of the room as surveyed; the Mark file is [Audience.OTHERS].
 *
 * THE PLAN TAB'S A4 SHEET IS SUCH A DOCUMENT TOO (the L2 review, finding 1): SurveyExport.sheet is saved to Downloads
 * and shared, and SurveyPlan draws every mark it is handed as v52 does -- on the floor plan a door, a window or an
 * opening on a wall as A GAP THROUGH THE WALL BAND. Until the six drawings draw a wish as a wish (slice L8), a mark born
 * a wish would be on that sheet as if it were in the room. So the sheet is drawn from [prep] for [Audience.OTHERS]:
 * the room as surveyed, by the one rule above. The Plan tab ON SCREEN is the office's and draws the prep itself.
 */
object SheetMarks {

    /** Who a drawing of a face's marks is for. The painter takes it with NO default: every call site names its audience. */
    enum class Audience {
        /** The office: the screen staff work on. Every mark, with its state. */
        OFFICE,
        /** Anyone else: a saved picture, a document that leaves the phone. The room as surveyed. */
        OTHERS,
        /**
         * THE VENDOR-REVIEW FILE of the room export, and the frozen scope of an estimate, which lists the same items
         * (port 63, the room export, 14 Dec 2026): the wishes and what a vendor added, with the vendor's answers --
         * and nothing of the room as surveyed. What it keeps of each is [VENDOR_KEPT]; the rule is [leaves].
         */
        VENDOR,
        /**
         * THE CLIENT'S WISH-LIST FILE of the room export: the client's own wishes with the vendor's answers, then what a
         * vendor suggested on review (DESIGN-imagemeter §37; until then never a mark the vendor added) -- never the room
         * as surveyed. What it keeps of each is [CLIENT_KEPT]; the rule is [leaves].
         */
        CLIENT,
    }

    /**
     * The keys of a mark a sheet for others keeps besides its box: the lock, which moves nothing and says nothing, and
     * the sub-kind, which is what the thing IS. S5's own list for a caller who is not staff (slice RD, as it stands
     * on stage: `SEEN_MARK` in `functions/_lib/asis.js`) is id, t, code, x0, x1, y0, y1, locked, quad -- WITHOUT `sub`,
     * which the review of RD took out on 11 Nov 2026 (office-only on S5 until Amit rules on what a vendor and a client
     * see of the wish round). So the phone's sheets keep `sub` where S5 withholds it: the one key on which the two
     * differ. Whether the sheets for others should drop it too is that same open question (DESIGN-port62 Q-list 7),
     * not a slice's to decide. (Corrected in the review of Q2, 23 Nov 2026: this comment still gave S5's list as
     * ending in `sub`.)
     *
     * AND ITS FOUR CORNERS (port 63 slice Q1; DESIGN-quad §3.8, decided by Claude): a surveyed opening's SHAPE is the
     * room as surveyed, as its box is, so the A4 sheet and the saved pictures draw it in its real shape. Nothing of the
     * wish round can be written into it: a corner is reshaped only where the phase lets the mark be edited, and a
     * surveyed mark is edited at Survey alone. S5's SEEN_MARK gains the same key in slice Q3, on stage before the phone
     * build that carries the screen (Q2), so the phone's documents and the web never give two answers.
     */
    val KEPT: Set<String> = setOf(SurveyPrep.LOCKED, Trades.KEY_SUB, Quad.KEY)

    /** Whether the mark is IN THE ROOM AS SURVEYED: it was there (`born` absent or "exist") and it is not a Note. */
    fun surveyed(e: SurveyPrep.Mark): Boolean {
        if (MarkLife.isNote(e)) return false
        val born = e.extra[MarkLife.KEY_BORN]
        return born == null || born == MarkLife.EXIST
    }

    /**
     * The mark as it was surveyed: its id, type, code and box, and of its other keys only [KEPT] -- no state, stamp,
     * act, why, note or audience, and no key this build does not know. The mark itself when it carries nothing else
     * (every mark of a v52 prep the prototype wrote); else a NEW mark, so the prep is never changed.
     */
    fun asSurveyed(e: SurveyPrep.Mark): SurveyPrep.Mark =
        if (e.extra.keys.all { it in KEPT }) e
        else SurveyPrep.Mark(e.id, e.t, e.code, e.x0, e.x1, e.y0, e.y1, e.extra.filterKeys { it in KEPT })

    /**
     * The marks a drawing for [audience] shows, in the surface's own order: for the office [marks] as they are -- the
     * same list, so the screen's painter draws exactly what it drew; for others the [surveyed] ones, each [asSurveyed].
     */
    fun marks(marks: List<SurveyPrep.Mark>, audience: Audience): List<SurveyPrep.Mark> = when (audience) {
        Audience.OFFICE -> marks
        Audience.OTHERS -> marks.filter(::surveyed).map(::asSurveyed)
        Audience.VENDOR, Audience.CLIENT -> marks.filter { leaves(it, audience) }.map { leaving(it, audience) }
    }

    // ------------------------------------------------------------------ the two files of the wish round

    /**
     * THE TWO FILES OF THE WISH ROUND (the room export; Amit, 14 Dec 2026: "1: Yes, build this", and on the client's
     * file "1,2,3" -- each wish numbered, with its mark code and the vendor's answer). They are the first documents
     * that carry a wish OUT of the office, so each is an allow-list of its own, read EXACTLY:
     *  - an item is in the file only when its `born` is the word this build writes for a wish ("wish") or for a
     *    vendor-added mark ("vadd") -- in the vendor's file alone until DESIGN-imagemeter §37, in both since (asked
     *    whether the vendor's suggestions go into the client's file, Amit, 18 Dec 2026: "Yes, after the wishes"). The
     *    room as surveyed (no `born`, or "exist"), a Note, and a `born` a later build writes are in neither --
     *    stricter than [Layers.of], which reads any unknown `born` as a wish for the office's screen; nor is a mark
     *    whose stored state is Dropped ([leaves]);
     *  - of its other keys an item keeps the ones named here and nothing else, each only as the text it should be:
     *    never its state, stamp, act, why, lock or audience, and never a key this build does not know;
     *  - a note travels only where the file prints it and only when it is FOR EVERYONE -- it has no `vis` key at all
     *    (MarkLife.withNote removes the key for such a note), so an office-only note, and a `vis` a later build
     *    writes, stays in the office. The client's file prints a wish's own note and a vendor's suggestion's; the
     *    vendor's prints the note of a mark the vendor added, and a wish's only as the client's file has it, read from
     *    the CLIENT's copy (RoomExport.vendorRow, DESIGN-imagemeter §36) -- the vendor's own copy still keeps no wish's
     *    note;
     *  - the client's COPY has no trade (`cat` stays behind); since DESIGN-imagemeter §37 the client's file prints a
     *    wish's trade all the same, read from the office's own record by RoomExport, never from this copy.
     * `born` stays on every copy: it is what keeps a wish from being asked the room's figures (MarkDims.asked), what
     * says it is asked its own size instead (MarkDims.wished, a vendor's suggestion's too since §37 -- the only
     * readings [wishRound] carries), and what makes the rule hold when it is applied to its own answer, as the
     * painter and PhotoFigures.saved both do.
     */
    // a wish type's name (WishTypes.KEY, DESIGN-imagemeter §35) travels in both: S5 gives it to a vendor and a client too
    val VENDOR_KEPT: Set<String> = setOf(MarkLife.KEY_BORN, Trades.KEY_SUB, Trades.KEY_CAT, Quad.KEY, WishTypes.KEY)
    val CLIENT_KEPT: Set<String> = setOf(MarkLife.KEY_BORN, Trades.KEY_SUB, Quad.KEY, Layers.KEY_TIED, WishTypes.KEY)

    /** The keys of one vendor's answer both files keep, each only as text: which answer, on which wish, and its note. */
    val ANSWER_KEPT: Set<String> = setOf("id", "on", "ans", "note")

    /** Whether an item with this `extra` is in the file for [audience]: a wish and a vendor-added one, in both (§37). */
    private fun inFile(extra: Map<String, Any?>, audience: Audience): Boolean = when (extra[MarkLife.KEY_BORN]) {
        MarkLife.WISH, MarkLife.VADD -> audience == Audience.VENDOR || audience == Audience.CLIENT
        else -> false
    }

    /**
     * Whether the mark LEAVES THE OFFICE in the file of the wish round for [audience]: never a Note, never the room as
     * surveyed -- and for the two audiences that are not such a file, never at all. NEVER A DROPPED ONE either (the
     * review of the room export, 15 Dec 2026, finding F7): a record from before the layers (0.3.374, 7 Dec 2026) may
     * hold a mark that was placed as a wish, or added by a vendor, and whose stored state is Dropped ([MarkLife.DROP]).
     * Its `born` still says what it was placed as, and it is no live wish, so it is neither listed nor drawn. A copy
     * this rule has made carries no state at all, so the rule still holds when it is applied to its own answer.
     */
    fun leaves(e: SurveyPrep.Mark, audience: Audience): Boolean =
        !MarkLife.isNote(e) && MarkLife.lifeOf(e) != MarkLife.DROP && inFile(e.extra, audience)

    /** What an item's `extra` keeps in the file for [audience]; [note] whether its own note may travel at all. */
    private fun kept(extra: Map<String, Any?>, audience: Audience, note: Boolean): Map<String, Any?> {
        val keys = if (audience == Audience.CLIENT) CLIENT_KEPT else VENDOR_KEPT
        val words = note && !extra.containsKey(MarkLife.KEY_VIS) &&
            (audience == Audience.CLIENT || extra[MarkLife.KEY_BORN] == MarkLife.VADD)
        return extra.filter { (k, v) ->
            when (k) {
                Quad.KEY -> k in keys
                MarkLife.KEY_NOTE -> words && v is String
                else -> k in keys && v is String
            }
        }
    }

    /** The mark as the file for [audience] carries it: a NEW mark unless it holds nothing else, so the prep is never changed. */
    private fun leaving(e: SurveyPrep.Mark, audience: Audience): SurveyPrep.Mark {
        val x = kept(e.extra, audience, note = true)
        return if (x.size == e.extra.size) e else SurveyPrep.Mark(e.id, e.t, e.code, e.x0, e.x1, e.y0, e.y1, x)
    }

    /** The vendor's answers of [sf] that are `on` one of [wishes], in their own order, each reduced to [ANSWER_KEPT]. */
    private fun answers(sf: SurveyPrep.Surface, wishes: Set<String>): Map<String, Any?> {
        val list = sf.extra[Layers.KEY_ANSWERS] as? List<*> ?: return emptyMap()
        val kept = list.filterIsInstance<Map<*, *>>().filter { it["on"] in wishes }
            .map { a -> ANSWER_KEPT.filter { a[it] is String }.associateWith { a[it] } }
        return if (kept.isEmpty()) emptyMap() else mapOf(Layers.KEY_ANSWERS to kept)
    }

    /**
     * The prep a file of the wish round is made from: [p]'s surfaces with their own four lines, and of everything
     * else only what [audience] may read -- the marks by [marks]; a Line, an area, a Tape or a chain only when it is
     * itself a wish (or vendor-added), with its `born` and, for the vendor, its trade, and never its note; of a
     * surface's own keys only the vendor's `answers` to the wishes kept, so neither the reference rectangle nor a
     * lock travels. OF THE READINGS ONLY A WISH'S OWN SIZE travels (Amit, 15 Dec 2026: "A wish should have its own
     * size"; DESIGN-imagemeter §33): a wished mark's figures under the keys it is asked ([SurveyPrep.Prep.keysOf] --
     * its width, height and depth, never a place), and since §37 a vendor's suggestion's the same way. No reading of
     * the room, or of a Line, an area or a chain travels: the room's figures are the Mark file's. The prep's own
     * top-level keys stay behind too.
     * Always a NEW prep; [p] is never changed.
     */
    private fun wishRound(p: SurveyPrep.Prep, audience: Audience): SurveyPrep.Prep {
        val surfaces = LinkedHashMap<String, SurveyPrep.Surface>()
        val actual = LinkedHashMap<String, Double>()
        for ((s, sf) in p.surfaces) {
            val marks = marks(sf.marks, audience)
            // a wish's size keys never hang on the face's size (only a place figure does), so none is given
            for (e in marks) if (MarkDims.wished(e)) for (k in p.keysOf(s, e, 0.0, 0.0)) p.actual[k]?.let { actual[k] = it }
            val meas = sf.meas.filter { inFile(it.extra, audience) }
                .map { SurveyPrep.Meas(it.id, it.kind, it.code, it.pts, kept(it.extra, audience, note = false)) }
            val chains = sf.chains.filter { inFile(it.extra, audience) }
                .map { SurveyPrep.Chain(it.id, it.code, it.axis, it.nodes, it.snaps, kept(it.extra, audience, note = false)) }
            val wishes = (marks.map { it.id to it.extra } + meas.map { it.id to it.extra } + chains.map { it.id to it.extra })
                .filter { it.second[MarkLife.KEY_BORN] == MarkLife.WISH }.map { it.first }.toSet()
            surfaces[s] = SurveyPrep.Surface(sf.lines, sf.set, marks.toMutableList(), answers(sf, wishes),
                meas.toMutableList(), sf.measKey, chains.toMutableList(), sf.chainsKey)
        }
        return SurveyPrep.Prep(surfaces, actual, emptyMap(), emptyMap())
    }

    /**
     * The prep a DRAWING OF THE ROOM for [audience] is made from (the Plan tab's six drawings, SurveyPlan): for the
     * office [p] itself; for others [p] with each surface's marks replaced by [marks] -- the room as surveyed. A v52
     * prep, and any prep whose every mark is surveyed and carries no key but [KEPT], is answered as ITSELF, so its
     * sheet is what it always was. Else a NEW prep that SHARES everything but the lists of marks -- the lines, the
     * readings, the Tapes, Lines, areas and chains, the reference -- and is only ever READ: [p] is never changed, and
     * the readings of a mark that is left out stay in the map, where no drawing asks for them.
     */
    fun prep(p: SurveyPrep.Prep, audience: Audience): SurveyPrep.Prep {
        if (audience == Audience.OFFICE) return p
        if (audience != Audience.OTHERS) return wishRound(p, audience)
        val shown = p.surfaces.mapValues { (_, sf) -> marks(sf.marks, audience) }
        if (p.surfaces.all { (s, sf) -> shown.getValue(s).let { m -> m.size == sf.marks.size && m.indices.all { m[it] === sf.marks[it] } } }) return p
        val surfaces = LinkedHashMap<String, SurveyPrep.Surface>()
        for ((s, sf) in p.surfaces)
            surfaces[s] = SurveyPrep.Surface(sf.lines, sf.set, shown.getValue(s).toMutableList(), sf.extra, sf.meas, sf.measKey, sf.chains, sf.chainsKey)
        return SurveyPrep.Prep(surfaces, p.actual, p.extra, p.extraSurfaces)
    }

    /**
     * Whether a marked picture of the surface has anything on it for [audience]: a mark it shows ([marks]), a Tape, a
     * Line, an area or a chain. A surface that holds only wishes has no "survey marks" picture for others -- as a
     * surface with nothing marked never had one.
     */
    fun any(sf: SurveyPrep.Surface, audience: Audience): Boolean = when (audience) {
        Audience.OFFICE, Audience.OTHERS -> marks(sf.marks, audience).isNotEmpty() || sf.meas.isNotEmpty() || sf.chains.isNotEmpty()
        // A file of the wish round: only what that file shows -- a surveyed Line or chain is not on it.
        Audience.VENDOR, Audience.CLIENT -> sf.marks.any { leaves(it, audience) } ||
            sf.meas.any { inFile(it.extra, audience) } || sf.chains.any { inFile(it.extra, audience) }
    }
}

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE 2 · MARK PALETTE (prototype v52, sp.js 1356-1399; v52 slice 7). One row at the bottom, within thumb
 * reach, exactly one tool on; the first is Select and it is the default. A type tool is STICKY: every tap on
 * empty photo places one more, the new one selected, while a touch on an existing mark still picks and moves
 * it. Tapping another tool switches at once; tapping the one already on goes back to Select (as ✕ on its
 * chip does). The types that do not fit are in More ▸, a sheet of every type of the surface with its name.
 *
 * Amit, 14 Oct 2026 11:48 IST (item 5): "i am getting confused between measure. add one more tool called as
 * Tape which act as a actual tape and can plot measurements like a real tape measure"; 20:45: "i had requested
 * two separate tools. one tape measure like anothr is actual marking simple line." -- so v52's palette is
 * Select, Tape, Line, Chain, THREE types and More ▸: eight slots, every name whole at 360 dp. On walls the
 * types are Window, Door and Electric (Loft moved into More); on the floor Column, Step and Electric (Bulb into
 * More); on the ceiling Beam, Electric and Bulb (Column into More).
 *
 * A SLOT APPEARS ONLY WHEN ITS TOOL WORKS (no dead buttons): Tape and Line joined in slice 9 and Chain in slice 11
 * (v52 slice 11: the palette is COMPLETE -- Select, Tape, Line, Chain, three types, More ▸: exactly eight slots).
 *
 * THE CHAIN'S SLOT IS GONE AGAIN (port 63 slice F1, 16 Nov 2026; Amit, with build 0.3.337 on his phone: "chain mark is
 * rarely used. get rid of it."): [offered] is what the palette draws -- Select, Tape, Line, three types, More ▸, SEVEN
 * slots while [Features.CHAINS] is off, each a seventh of the row, so nothing is left where the eighth stood. The
 * Chain is still one of the drawing [TOOLS] -- its key is never a mark type -- and its code is all kept: one line in
 * Features brings the slot back.
 *
 * AND THE TAPE'S SLOT IS GONE TOO (port 63 slice F3, 23 Nov 2026; Amit, with build 0.3.350 on his phone: "does tape tool
 * make any sense now? as we don't want any foto measured dimensions on fone."): while [Features.TAPES] is off [offered]
 * is the Line alone, and the row Line, three types, More ▸ and `▸` -- SIX slots, each a sixth of the row. The Tape is
 * still one of the drawing [TOOLS], with its code all kept; a room that already has one keeps it.
 *
 * Pure, so the slots, the More order, the labels and the sticky rule are tested here; SpPalette only draws.
 */
object SurveyPrepPalette {

    /** The Select tool's key; a type tool's key is its letter. */
    const val SEL = "sel"

    /** The dead space over the palette's row of slots, dp (.tools.pal: 6 dp over the row). The slots fill the row's
     *  height under it, so this is how far the nearest slot is from whatever stands over the palette
     *  ([DeleteGuard.rowToPaletteDp]). */
    const val TOP_DP = 6

    /** The drawing tools, in palette order: Tape "T" and Line "M" (v52 slice 9), Chain "K" (v52 slice 11). EVERY
     *  drawing tool there is, offered or not: what tells a tool's key from a mark type's ([isType]). What the palette
     *  OFFERS is [offered]. */
    const val TAPE = "T"
    const val LINE = "M"
    const val CHAIN = "K"
    val TOOLS: List<String> = listOf(TAPE, LINE, CHAIN)

    /**
     * THE DRAWING TOOLS THE PALETTE OFFERS, in its order: the Line -- the Chain only while [chains] is on (port 63
     * slice F1; [Features.CHAINS], off: Amit, 16 Nov 2026, "chain mark is rarely used. get rid of it.") and THE TAPE
     * ONLY WHILE [tapes] IS ON (port 63 slice F3; [Features.TAPES], off: Amit, 23 Nov 2026, "does tape tool make any
     * sense now? as we don't want any foto measured dimensions on fone."). Each switch is the DEFAULT of its
     * parameter, so both sides of each stay tested whichever way it stands.
     */
    fun offered(chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): List<String> =
        TOOLS.filter { (it != CHAIN || chains) && (it != TAPE || tapes) }

    /** Tape or Line -- the two that pull a figure by a drag (SurveyMeas); the Chain is tapped point by point. */
    fun isMeasTool(tool: String) = tool == TAPE || tool == LINE

    /** A drawing tool's name on its slot (sp.js 1381): never "Measure" -- the v46 Measure tool is the Line (item 6). */
    fun toolName(tx: Tx, key: String) = when (key) { TAPE -> tx.common_tape; LINE -> tx.common_line; CHAIN -> tx.common_chain; else -> key }

    /** A drawing tool's colour: tape yellow, Line blue, chain rose (sp.js TC, MC, KC). */
    fun toolColour(key: String) = when (key) {
        TAPE -> SurveyMeas.TAPE_COLOUR; LINE -> SurveyMeas.LINE_COLOUR; CHAIN -> SurveyChain.COLOUR; else -> 0xcfd3cb }

    /** Whether [tool] is a mark type (a tap places one), not Select nor a drawing tool. */
    fun isType(tool: String) = tool != SEL && tool !in TOOLS

    /** The colour the tool chip is ringed in with [tool] on, on [s]. */
    fun chipColour(s: String, tool: String) = if (tool in TOOLS) toolColour(tool) else SurveyPrep.typeOf(s, tool).colour

    /** A type's short name, by its name (sp.js SHORT): the identity its slot and its More tile show through
     *  [Masters.type_short] (port 61c slice M3a). The ten new types' follow (port 62 slice L5; index61c2.html 6608,
     *  `Object.assign(SHORT, T53.SHORT53)`): Note, Grill, AC, Drop, Plumbing, Track, Unit, LV point, Sanitary, Defect. */
    val SHORT = mapOf("Window" to "Window", "Door" to "Door", "Column" to "Column", "Beam" to "Beam", // text:value identity, shown through Masters.type_short
        "Opening" to "Opening", "Niche" to "Niche", "Loft" to "Loft", "Electric point" to "Electric", // text:value identity, shown through Masters.type_short
        "Bulb point" to "Bulb", "Other" to "Other", "Step" to "Step", "Switch plate" to "Switch", "Fan" to "Fan") + // text:value identity, shown through Masters.type_short
        MarkTypes.SHORT

    /** A type's short name as its slot and its More tile print it, in the language. */
    fun short(tx: Tx, name: String) = Masters.type_short(tx, SHORT[name] ?: name)

    /** The three types on the palette itself, per kind of surface (sp.js MAINT). */
    val MAIN = mapOf("wall" to listOf("W", "D", "E"), "floor" to listOf("C", "S", "E"), "ceil" to listOf("B", "E", "P"))

    /** [main]: the three slots, in [MAIN] order; [more]: the rest, in TYPES order; [all]: every type, which the
     *  More sheet lists ("Every mark type · Front wall"). */
    class Palette(val main: List<SurveyPrep.MarkType>, val more: List<SurveyPrep.MarkType>, val all: List<SurveyPrep.MarkType>)

    fun paletteFor(kind: String): Palette {
        val all = SurveyPrep.TYPES.getValue(kind); val m = MAIN.getValue(kind)
        return Palette(m.map { t -> all.first { it.letter == t } }, all.filter { it.letter !in m }, all)
    }

    fun forSurface(s: String) = paletteFor(SurveyPrep.kind(s))

    /** The tool after a tap on [picked] with [current] on: that tool armed -- or, tapped while it is already on, OFF
     *  ([SEL]: no tool armed, a touch selects). Since slice I1 a tool is not sticky: it goes off once it has placed its
     *  item ([afterPlaced]). */
    fun next(current: String, picked: String): String = if (picked != SEL && picked == current) SEL else picked

    /** The More type now on, or null: the More slot is then lit in that type's colour and names it. */
    fun moreArmed(kind: String, tool: String): SurveyPrep.MarkType? =
        if (tool == SEL || tool in TOOLS) null else paletteFor(kind).more.firstOrNull { it.letter == tool }

    /** The More slot's name: "More ▸" (common.more), or the armed More type's short name and ▾ after a NARROW NO-BREAK
     *  SPACE (U+202F), so "Opening ▾" fits its slot (sp.js 1453, ct52 FX8). */
    fun moreLabel(tx: Tx, kind: String, tool: String): String = moreArmed(kind, tool)?.let { short(tx, it.name) + " ▾" } ?: tx.common_more

    /**
     * Whether the More slot's name is drawn TIGHT (port 62 slice L6; index61c2.html 6697, `long53`, CSS 993): an armed
     * type's name longer than v52's longest, "Opening ▾" -- "Plumbing ▾", "Sanitary ▾", "LV point ▾" -- is whole in
     * its slot only at a letter spacing of -1. More than nine characters as drawn, the ▾ and its space counted.
     */
    fun moreLong(tx: Tx, kind: String, tool: String): Boolean = moreArmed(kind, tool) != null && moreLabel(tx, kind, tool).length > MORE_LONG

    /** The longest armed More name drawn at the slot's own spacing: "Opening ▾", nine characters. */
    const val MORE_LONG = 9

    // ------------------------------------------------------------------ More ▸, one row per trade (port 62 slice L6)

    /**
     * ONE ROW OF MORE ▸ (the prototype's renderMore, index61c2.html 2688-2694, CSS 953-968): a [trade], its short name
     * [label] in its own [colour] (0xRRGGBB), and its [tiles] -- the trade's OWN types on that kind of surface, in its
     * own order ([Trades.ownOn]). Amit, 16 Oct 2026, 06:37 IST: "Make mark type categories better by service vendor
     * point of view."
     */
    class MoreRow(val trade: String, val label: String, val colour: Int, val tiles: List<SurveyPrep.MarkType>)

    /**
     * MORE ▸ ON SURFACE [s]: one row per trade that has a type there, GENERAL FIRST -- the Note is its first tile -- then
     * the trades in their order ([Trades.moreRows]): eleven rows on a wall, six on the floor, eight on the ceiling,
     * and every type of the surface on exactly one of them (the three on the palette itself too, as the prototype
     * lists them). With the Trade chip off the phone (DESIGN-port62 Q-list 3) no row is the "picked" one.
     */
    fun moreRows(tx: Tx, s: String): List<MoreRow> = Trades.moreRows(s).map { r ->
        MoreRow(r.trade, Trades.short(tx, r.trade), Trades.byId(r.trade)?.dot ?: 0xadb5bd, r.types.map { SurveyPrep.typeOf(s, it) })
    }

    // ------------------------------------------------------------------ the tool's remembered sub-kind (port 62 slice L6)

    /**
     * THE TOOL REMEMBERS THE LAST KIND PICKED, PER TYPE AND KIND OF SURFACE (T53's subMem, index61c2.html 2470-2473:
     * `subMem[t+'@'+kind]`): the key a memory keeps type [t]'s sub-kind under for surface (or kind) [s]. A wall's
     * Plumbing point and the floor's are two tools -- `cold` is the wall's first sub-kind and the floor's third.
     */
    fun subKey(t: String, s: String): String = t + "@" + MarkTypes.kindOf(s) // text:value a memory's key, never shown

    /**
     * The sub-kind a tap places type [t] as on surface [s] (subFor): the one [mem] remembers for that type AND that
     * kind of surface, while it is still one of the type's there; else the type's first; null for a type with no
     * sub-kinds there. THE SURFACE IS THE ONE THE MARK LANDS ON -- on the 360 that need not be the open tab's (the L5
     * review, finding 2): [PhaseTools.place] is handed this, asked with the surface under the finger.
     */
    fun subFor(mem: Map<String, String>, t: String, s: String): String? {
        val l = MarkTypes.subsOf(t, s); val m = mem[subKey(t, s)]
        return if (m != null && l.any { it.id == m }) m else l.firstOrNull()?.id
    }

    /**
     * A kind picked -- on the tool chip's list, or in the Mark sheet's KIND (setSub; index61c2.html 6823 and 7059, "the
     * tool remembers the last kind used"): [mem] remembers [sub] for type [t] on [s]'s kind of surface. An id that is
     * not one of the type's sub-kinds there is not remembered.
     */
    fun rememberSub(mem: MutableMap<String, String>, t: String, s: String, sub: String?) {
        if (sub != null && MarkTypes.subsOf(t, s).any { it.id == sub }) mem[subKey(t, s)] = sub
    }

    /** One kind on the tool chip's list: its stored [id], its [label] in the language, and whether it is the one a tap places ([on]). */
    class KindOption(val id: String, val label: String, val on: Boolean)

    /**
     * THE TOOL CHIP'S LIST OF KINDS (the prototype's t53subList, index61c2.html 6637-6640, CSS 997-1002): under the
     * chip, inside the photo, [title] "Carpentry unit · kind" over the type's sub-kinds on that surface, two to a
     * row, the one a tap places ringed in the type's [colour] (0xRRGGBB).
     */
    class KindList(val title: String, val colour: Int, val options: List<KindOption>)

    /**
     * The list for type [tool] on surface [s] with [sub] the kind remembered ([subFor]); null with Select or a drawing
     * tool on, and for a type that has no sub-kinds there -- its chip has no kind button either. A kind is named by
     * its own label ("Cold"), where the chip's button says the mark's whole name ("Plumbing point · Cold").
     */
    fun kindList(tx: Tx, s: String, tool: String, sub: String?): KindList? {
        if (!isType(tool)) return null
        val l = MarkTypes.subsOf(tool, s)
        if (l.isEmpty()) return null
        val cur = MarkTypes.subInfo(tool, s, sub)?.id
        return KindList(tx.sp_x_kind(v = MarkTypes.typeName(tx, tool)), chipColour(s, tool), l.map { KindOption(it.id, MarkTypes.subLabel(tx, it), it.id == cur) })
    }

    /** What the tool chip over the photo says with a type on (sp.js 1454); null with Select, which shows no chip.
     *  [where]: "photo" on 2 · Mark, "360" on 4 · 360 (v52 slice 17, ct52 G: "Placing Window · tap the 360"). */
    fun chipText(tx: Tx, s: String, tool: String, where: String = "photo"): String? =
        if (tool == SEL || tool in TOOLS) null
        // "photo" or "360" is an English word chosen in code, so each is its own whole key (the card's group 2)
        else if (where == "360") tx.sp_placing_x_tap_360(tool = SurveyPrep.typeName(tx, s, tool))
        else tx.sp_placing_x_tap_photo(tool = SurveyPrep.typeName(tx, s, tool))

    // ------------------------------------------------------------------ the chip's second half, "· as Client wish"

    /** The separator before the chip's second half, as the prototype joins it. */
    private const val AS_SEP = " · " // text:value the prototype's separator, the same in both languages
    /** After the cycling button's words: it opens nothing, each tap goes to the next. */
    private const val AS_MORE = " ▾" // text:value a glyph, the same in both languages
    /** After the kind button's words: it opens the list of kinds. */
    private const val KIND_MORE = " ▾" // text:value a glyph, the same in both languages
    /** Stands where the type's name goes while the chip's sentence is laid out, to find where the kind button sits in it. */
    private const val KIND_AT = "\u0000" // text:value a marker no text holds, never shown

    /**
     * THE TOOL CHIP WITH A TYPE ON (port 62 slice L4; the prototype's chip and asChipHTML, index61c2.html 6698 and
     * 2860): [main], "Placing Door · tap the photo", and after it what a tap places the mark AS -- [asText], or null
     * when the chip has no second half. [cycles]: the second half is a BUTTON, "as Existing ▾", and a tap on it goes
     * to the next ([PhaseTools.nextAs]); else it is plain words, nothing to pick. [asLabel] is what a screen reader
     * says for the second half ("Marks are placed as Client wish in this phase" / "Place marks as Existing — tap to
     * change").
     *
     * ITS KIND BUTTON (port 62 slice L6; the prototype's t53subBtn, index61c2.html 6635-6636, CSS 996): for a type
     * that has sub-kinds on the surface, [main] names the KIND a tap places in place of the type -- "Placing Wardrobe ▾
     * · tap the photo", "Placing Plumbing point · Cold ▾ · tap the photo" -- and those words, from [kindFrom] up to
     * [kindTo] in [text], are a button that opens the list of kinds ([kindList]); -1: the type has none, and the chip
     * names the type as before. [kindLabel] is what a screen reader says for it ("Kind: Wardrobe — tap to change").
     */
    class Chip(val main: String, val asText: String?, val asLabel: String?, val cycles: Boolean,
               val kindFrom: Int = -1, val kindTo: Int = -1, val kindLabel: String? = null) {
        /** The chip's words as drawn: "Placing Door · tap the photo · as Client wish". */
        val text: String get() = if (asText == null) main else main + AS_SEP + asText
        /** Where the second half starts in [text] -- it is drawn bold from there, and a cycling one takes the tap; -1: none. */
        val asFrom: Int get() = if (asText == null) -1 else main.length + AS_SEP.length
        /** The chip as a screen reader says it: [main] -- its kind button by its own label -- then the second half's own label. */
        val spoken: String get() {
            val head = if (kindLabel == null || kindFrom < 0) main else main.substring(0, kindFrom) + kindLabel + main.substring(kindTo)
            return if (asLabel == null) head else head + AS_SEP + asLabel
        }
    }

    /** "as Existing", "as Client wish", "as Vendor added" (AS_NAME), by the state a mark is placed as. */
    fun asName(tx: Tx, asId: String?): String = when (asId) {
        MarkLife.WISH -> tx.sp_toolchip_as_wish
        MarkLife.VADD -> tx.sp_toolchip_as_vadd
        else -> tx.sp_toolchip_as_existing
    }

    /**
     * The chip with [tool] on, on [s], at quote stage [stage] ([PhaseTools.stageOf]); null with Select or a drawing
     * tool, whose chips say other things. Its second half is [PhaseTools.asChip]'s, exactly as asChipHTML gives it:
     * NONE at Survey -- every mark there is Existing -- and for a project S5 does not list, which is given Survey's
     * stage; the phase's own "as Client wish" (the Wish list) or "as Vendor added" (Vendor review, Revisions) in
     * PLAIN WORDS where the phase fixes it; and only while the stage is unread the BUTTON, on what this capture's was
     * last cycled to ([picked]; Existing until then). At Estimation and at Client approved there is no palette, so no
     * type is on and no chip is drawn at all. A Note's chip has no second half: a Note has no state. [where] as
     * [chipText]'s: "photo" on 2 · Mark, "360" on 4 · 360.
     *
     * [sub] (slice L6): the kind the tool remembers for [tool] on [s]'s kind of surface ([subFor]); a type with
     * sub-kinds there names that kind, as a button ([Chip.kindFrom]); absent or unknown, its first.
     *
     * [wish] (DESIGN-imagemeter §35): the wish type armed from the + strip's Wish types ([WishTypes]) -- the chip names
     * it ("Placing Wardrobe") with no kind button, its name being its kind.
     */
    fun chip(tx: Tx, s: String, tool: String, stage: Int?, picked: String?, where: String = "photo", sub: String? = null,
             wish: String? = null): Chip? {
        if (!isType(tool)) return null
        val named = if (wish != null || MarkTypes.subsOf(tool, s).isEmpty()) null else MarkTypes.displayName(tx, tool, s, sub)
        // "photo" or "360" is an English word chosen in code, so each is its own whole key (the card's group 2)
        fun placing(v: String) = if (where == "360") tx.sp_placing_x_tap_360(tool = v) else tx.sp_placing_x_tap_photo(tool = v)
        val main = when {
            wish != null -> placing(WishTypes.label(tx, wish))
            named == null -> chipText(tx, s, tool, where) ?: return null
            else -> placing(named + KIND_MORE)
        }
        // where the kind button sits: found with a marker no text holds, so a kind whose name is also a word of the
        // sentence is never mistaken for it, in either language's word order
        val from = if (named == null) -1 else placing(KIND_AT).indexOf(KIND_AT)
        val to = if (from < 0 || named == null) -1 else from + named.length + KIND_MORE.length
        val label = if (from < 0 || named == null) null else tx.sp_aria_kind_x_tap_change(nm = named)
        // LAYERS ON A PHOTO (Features.LAYERS; Layers.gate): the chip names the LAYER the item joins, "to Wish list", for
        // every tool -- a Note, a Line and an area join a layer as a mark does; with All shown and the room open it
        // opens the choice of layer ("A new mark goes to")
        if (Layers.isGate(stage)) {
            val lay = Layers.chipTo(tx, stage, picked)
            return if (PhaseTools.asChip(stage) == PhaseTools.AsChip.CYCLE) Chip(main, lay + AS_MORE, tx.layer_new_mark_goes_to, true, from, to, label)
                   else Chip(main, lay, lay, false, from, to, label)
        }
        val face = if (tool == MarkLife.NOTE_TYPE) PhaseTools.AsChip.NONE else PhaseTools.asChip(stage)
        if (face == PhaseTools.AsChip.NONE) return Chip(main, null, null, false, from, to, label)
        val name = asName(tx, PhaseTools.asFor(stage, picked))
        return if (face == PhaseTools.AsChip.FIXED) Chip(main, name, tx.life_aria_marks_are_placed_x(name), false, from, to, label)
               else Chip(main, name + AS_MORE, tx.life_aria_place_marks_x_tap(name), true, from, to, label)
    }

    // ------------------------------------------------------------------ one item, then off; no Select slot; ▸ last (port 63 slice I1a)

    /*
     * FROM SLICE I1 HE MEASURES ON THE SCREEN WHERE HE PLACES (DESIGN-imagemeter §7, the plan critic's finding C2). With
     * a type left on, a tap on empty photo -- which now only lets the pick go -- would place another Door; with Tape or
     * Line left on, nothing under the finger is picked, so a tap on a figure would add an area corner and no figure
     * could be measured until he found the lit slot. So A TOOL PLACES ONE ITEM AND GOES OFF, and with no tool armed a
     * touch selects: Select is no longer a tool with a slot of its own (the old slot list went in slice I1b).
     */

    /**
     * THE TOOL AFTER IT HAS PLACED ITS ITEM -- a mark placed, a Tape or a Line plotted, an area closed: OFF ([SEL]: no
     * tool armed). [keep]: the tool was kept on by a long press on its slot, which arrives in slice I3 -- until then
     * nothing passes it, and six sockets are six taps on the slot.
     */
    fun afterPlaced(tool: String, keep: Boolean = false): String = if (keep) tool else SEL

    /** A tool is armed: a type or a drawing tool is on. With none ([SEL]), a touch on the photo selects. */
    fun armed(tool: String): Boolean = tool != SEL

    /** What a slot of the row is: a drawing tool, a type, More ▸, or `▸` -- the next unread figure. No Select. */
    enum class RowKind { TOOL, TYPE, MORE, NEXT }

    /** One slot of the row: what it is, the tool it arms (a tool's key, a type's letter; "" for More and for `▸`), its type. */
    class RowSlot(val kind: RowKind, val key: String, val type: SurveyPrep.MarkType? = null)

    /** `▸`, the row's last slot: it carries NO number -- the open face's tab already shows the count, in amber, and the
     *  same number in the row would be a figure about measurements under the photo. */
    const val NEXT_GLYPH = "▸" // text:value the next-figure glyph, the same in every language

    /**
     * THE ROW UNDER THE PHOTO FROM SLICE I1 UNTIL I3, left to right: the drawing [tools] it offers ([offered]: the
     * Line -- and the Tape and the Chain while their switches are on), the three types, More ▸, and `▸` LAST -- SIX
     * equal slots with both switches off (seven with the Tape, eight with the Chain too), each the same share of the
     * row, so nothing is left where a slot stood. `▸` is ALWAYS a slot of the row: when it is not drawn ([nextSlot])
     * its place stays empty and no other slot moves. Nothing in the row fires the laser and nothing in it deletes.
     */
    fun row(kind: String, tools: List<String> = offered()): List<RowSlot> {
        val p = paletteFor(kind)
        return tools.map { RowSlot(RowKind.TOOL, it) } + p.main.map { RowSlot(RowKind.TYPE, it.letter, it) } +
            (if (p.more.isEmpty()) emptyList() else listOf(RowSlot(RowKind.MORE, ""))) + RowSlot(RowKind.NEXT, "")
    }

    /** Is [slot] lit with [tool] on? `▸` never is: it arms nothing. */
    fun rowOn(slot: RowSlot, kind: String, tool: String): Boolean = when (slot.kind) {
        RowKind.TOOL, RowKind.TYPE -> slot.key == tool
        RowKind.MORE -> moreArmed(kind, tool) != null
        RowKind.NEXT -> false
    }

    /** `▸` as drawn: whether it is [shown], and what it is read out as ([label]; null while it is not shown). */
    class NextSlot(val shown: Boolean, val label: String?)

    /**
     * `▸` ON THE OPEN TAB [face], with [gold] the figure being measured (DESIGN-imagemeter §2.1, §9): DRAWN in 2 · Mark,
     * at Survey (where readings are keyed: [MeasureFlow.canRead]), while the open face has a figure LEFT or a figure
     * is gold -- so a reading that failed the check on a wall's last figure can still be accepted. NOT drawn after
     * Survey, on 3 · 360, in 1 · Lines or on the Plan. Read out as "Next figure to measure · 7 left" -- the count is
     * in its description only -- or, with nothing left, "Keep this reading · nothing else left on this wall".
     */
    fun nextSlot(tx: Tx, prep: SurveyPrep.Prep, face: String, gold: String?, stage: Int?, step: String, ab: (String) -> DoubleArray): NextSlot {
        if (step != StepRoute.MARK || !StepRoute.isFace(face) || !MeasureFlow.canRead(stage)) return NextSlot(false, null)
        val left = ab(face).let { z -> MeasureWalk.count(prep, face, z[0], z[1]).left }
        if (left == 0 && gold == null) return NextSlot(false, null)
        return NextSlot(true, if (left > 0) tx.sp_measure_aria_next_x(left.toString()) else tx.sp_measure_aria_keep)
    }

    /** The More sheet's heading: "Every mark type · Front wall". */
    fun sheetTitle(tx: Tx, s: String) = tx.sp_every_mark_type_x(T = Masters.surface(tx, SurveyPrep.NAME.getValue(s)))
}

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE 24 WISH TYPES (Amit, 16 Dec 2026, on `docs/s2-proposals/2026-12-16-wish-types/`: "2: Eighteen plus six";
 * "1: Wish types, with switch"; "2: Today's code + name"; "1: Wall or floor"; DESIGN-imagemeter §35). In the Wish
 * list layer **+** opens these tiles first, with a switch to today's mark types. A wish is placed AS TODAY'S MARK
 * TYPE nearest to it ([Type.t], with the kind [Type.subs] where that type has kinds), so it keeps today's code, and
 * it carries its name under [KEY] beside the code: `FCRP1 · Wardrobe`.
 *
 * THE NAME IS AN IDENTITY VALUE, the wire's: exactly one of S5's `WISH_NAMES` (`mcft-interior-estimate`
 * functions/_lib/asis.js), case-sensitive English, never translated -- it is SHOWN through [Masters.wish]. S5
 * refuses the WHOLE record (400 BAD_WISH_NAME) for any other value under the key, null and "" included, and for the
 * key on a mark not born a Client wish (`born` exactly "wish"); so [nameOf] reads only that, the file writes only
 * what [nameOf] reads (SurveyPrepFile), and a mark that leaves the Wish list loses it ([Layers.stamp]). A record
 * from before the key has none, and loads as it always did.
 */
object WishTypes {
    /** The mark key S5 keeps a wish type's name under. */
    const val KEY = "wishName"

    /**
     * A wish type: its [name] (the identity S5 checks), the [short] its tile shows (an identity too, shown through
     * [Masters.wish]), today's type [t] it is placed as, and the kinds [subs] of [t] it takes, nearest first.
     */
    class Type(val name: String, val short: String, val t: String, val subs: List<String> = emptyList())

    private const val CRP = "CRP"
    private const val GRL = "GRL"

    /** The kind every Carpentry unit and Sanitary list ends with: what a wish takes where its own kind is not there. */
    private const val OTHER_SUB = "other"

    /** The 24, in S5's order (`WISH_NAMES`): Amit's eighteen, then the six added on 16 Dec. */
    val ALL: List<Type> = listOf(
        Type("Wardrobe", "Wardrobe", CRP, listOf("wardrobe")), // text:value identity, shown through Masters.wish
        Type("Bed", "Bed", CRP, listOf("bed")), // text:value identity, shown through Masters.wish
        Type("Study table", "Study", CRP, listOf("study")), // text:value identity, shown through Masters.wish
        Type("Dressing table", "Dressing", CRP, listOf(OTHER_SUB)), // text:value identity, shown through Masters.wish
        Type("TV unit", "TV unit", CRP, listOf("tv")), // text:value identity, shown through Masters.wish
        Type("Kitchen cabinets", "Cabinets", CRP, listOf("kwall")), // text:value identity, shown through Masters.wish
        Type("Kitchen trolleys", "Trolleys", CRP, listOf("kbase")), // text:value identity, shown through Masters.wish
        Type("Mirror", "Mirror", CRP, listOf(OTHER_SUB)), // text:value identity, shown through Masters.wish
        Type("Photo frame", "Frame", Trades.OTHER), // text:value identity, shown through Masters.wish
        Type("Curtains", "Curtains", "CTR"), // text:value identity, shown through Masters.wish
        Type("Air conditioner", "AC", "AC"), // text:value identity, shown through Masters.wish
        Type("New window", "Window", "W"), // text:value identity, shown through Masters.wish
        Type("UPVC window", "UPVC", "W"), // text:value identity, shown through Masters.wish
        Type("Window grill", "Grill", GRL, listOf("window")), // text:value identity, shown through Masters.wish
        Type("Balcony cover", "Balcony", GRL, listOf("balcony")), // text:value identity, shown through Masters.wish
        Type("Staircase railing", "Railing", GRL, listOf("railing")), // text:value identity, shown through Masters.wish
        Type("Indian swing", "Swing", CRP, listOf(OTHER_SUB)), // text:value identity, shown through Masters.wish
        Type("Other wish", "Other wish", Trades.OTHER), // text:value identity, shown through Masters.wish
        Type("Door", "Door", "D"), // text:value identity, shown through Masters.wish
        Type("Loft", "Loft", "L"), // text:value identity, shown through Masters.wish
        Type("Shoe rack", "Shoe rack", CRP, listOf("shoe")), // text:value identity, shown through Masters.wish
        Type("Vanity", "Vanity", CRP, listOf("vanity")), // text:value identity, shown through Masters.wish
        Type("Kitchen platform", "Platform", CRP, listOf("platform", "kbase")), // text:value identity, shown through Masters.wish
        Type("Ceiling drop", "Drop", "CDP"), // text:value identity, shown through Masters.wish
    )

    /** The 24 names, in order: the values S5 takes under [KEY], and nothing else. */
    val NAMES: List<String> = ALL.map { it.name }

    private val BY_NAME: Map<String, Type> = ALL.associateBy { it.name }

    /** The wish type named [name] exactly, or null. */
    fun typeOf(name: String?): Type? = BY_NAME[name]

    /**
     * Today's type a wish [name] is placed as on surface [s]: its own [Type.t] where [s] takes that type, else Other
     * ([Trades.OTHER]), which every surface takes -- so every tile places on every photo (Amit's "the same tiles on
     * every photo"), a Ceiling drop on a wall as an Other mark.
     */
    fun typeOn(name: String, s: String): String {
        val t = typeOf(name)?.t ?: return Trades.OTHER
        return if (SurveyPrep.types(s).any { it.letter == t }) t else Trades.OTHER
    }

    /**
     * The kind a wish [name] placed as type [t] on [s] takes: the first of its [Type.subs] that [t] has on that kind
     * of surface; else [t]'s Other unit, where the wish names a kind and [t] has that one; else null -- the caller's
     * usual one, as for any mark of [t] (a Curtains wish takes the Curtain track's kind last used).
     */
    fun subOn(name: String, t: String, s: String): String? {
        val want = typeOf(name)?.takeIf { it.t == t }?.subs ?: return null
        val ids = MarkTypes.subsOf(t, s).map { it.id }
        return want.firstOrNull { it in ids } ?: OTHER_SUB.takeIf { want.isNotEmpty() && it in ids }
    }

    /** The name of the wish type of a mark with this `extra`: only a mark born a Client wish, and only one of [NAMES]. */
    fun nameOf(extra: Map<String, Any?>): String? =
        (extra[KEY] as? String)?.takeIf { extra[MarkLife.KEY_BORN] == MarkLife.WISH && it in BY_NAME }

    /** A wish type's name in the language ([Masters.wish]). */
    fun label(tx: Tx, name: String): String = Masters.wish(tx, name)

    /** What a wish type's tile shows: its short name in the language. */
    fun short(tx: Tx, name: String): String = Masters.wish(tx, typeOf(name)?.short ?: name)

    /** A mark's code as the photo and its chip show it: `FCRP1 · Wardrobe` for a named wish, the code alone otherwise. */
    fun codeOf(tx: Tx, e: SurveyPrep.Mark): String = nameOf(e.extra)?.let { e.code + MarkSheet.SEP + label(tx, it) } ?: e.code

    /** Gives a just-placed mark [e] the wish type [name] -- only one of [NAMES], and only on a mark born a Client wish. */
    fun stampName(e: SurveyPrep.Mark, name: String?) {
        if (name == null || name !in BY_NAME || e.extra[MarkLife.KEY_BORN] != MarkLife.WISH) return
        e.extra = SurveyPrep.withKey(e.extra, KEY, name)
    }

    /** Whether the wish types are offered: a type tool's mark would be born a Client wish here ([PhaseTools.asFor]). */
    fun shown(stage: Int?, picked: String?): Boolean = PhaseTools.asFor(stage, picked) == MarkLife.WISH

    /**
     * A tap on the tile of wish type [name] on surface [s], with [tool] on and the wish [armed] (null: none): the tool
     * and the wish to arm -- the tile's type and its name; the same tile tapped again while it is armed, Select and
     * none ([SurveyPrepPalette.next]'s rule for a type tile).
     */
    fun pick(s: String, tool: String, armed: String?, name: String): Pair<String, String?> =
        if (armed == name && tool == typeOn(name, s)) SurveyPrepPalette.SEL to null else typeOn(name, s) to name

    /**
     * The strip's two rows of wish tiles: the nine of each row of the approved pictures (w1a, w2), then the six
     * added, with Other wish last of all.
     */
    fun rows(): List<List<String>> = listOf(
        listOf("Wardrobe", "Bed", "Study table", "Dressing table", "TV unit", "Kitchen cabinets", "Kitchen trolleys", // text:value identity
            "Mirror", "Photo frame", "Door", "Loft", "Shoe rack"), // text:value identity
        listOf("Curtains", "Air conditioner", "New window", "UPVC window", "Window grill", "Balcony cover", // text:value identity
            "Staircase railing", "Indian swing", "Vanity", "Kitchen platform", "Ceiling drop", "Other wish")) // text:value identity
}

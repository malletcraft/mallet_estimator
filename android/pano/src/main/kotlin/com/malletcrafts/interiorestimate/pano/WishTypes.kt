package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * THE 24 WISH TYPES (Amit, 16 Dec 2026, on `docs/s2-proposals/2026-12-16-wish-types/`: "2: Eighteen plus six";
 * "2: Today's code + name"; "1: Wall or floor"; DESIGN-imagemeter §35). A wish is placed AS TODAY'S MARK TYPE
 * nearest to it ([Type.t], with the kind [Type.subs] where that type has kinds), so it keeps today's code, and it
 * carries its name under [KEY] beside the code: `FCRP1 · Wardrobe`.
 *
 * SINCE 18 DEC 2026 THEY ARE TILES OF THE ONE LIST BY TRADE ([PlusBar.blocks]; Amit: "so mark type should be
 * classified by trade and not by layer"; DESIGN-imagemeter §37), in every layer, and the switch of §35 is gone. A
 * client's wish AND a vendor's suggestion carry the name (a suggestion is a wish the vendor adds); a survey mark never.
 *
 * THE NAME IS AN IDENTITY VALUE, the wire's: exactly one of S5's `WISH_NAMES` (`mcft-interior-estimate`
 * functions/_lib/asis.js), case-sensitive English, never translated -- it is SHOWN through [Masters.wish]. S5
 * refuses the WHOLE record (400 BAD_WISH_NAME) for any other value under the key, null and "" included, and for the
 * key on a mark born neither a Client wish nor a vendor's suggestion (`vadd`, taken on S5 QUOTE stage since 5ea8ff7,
 * 19 Dec 2026); so [nameOf] reads only a wish's or a suggestion's, the file writes only what [nameOf] reads
 * (SurveyPrepFile), and a mark moved into the Survey layer loses it ([Layers.stamp]). A record from before the key has
 * none, and loads as it always did.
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
     * ([Trades.OTHER]), which every surface takes. The strip lists a wish's tile only where its own type goes
     * ([PlusBar.blocks]); the fallback is for a tile armed on one face of the 360 and tapped onto another.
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

    /** Whether a mark with this `extra` may carry a wish type's name: born a Client wish or Vendor added (§37). */
    private fun named(extra: Map<String, Any?>): Boolean =
        extra[MarkLife.KEY_BORN] == MarkLife.WISH || extra[MarkLife.KEY_BORN] == MarkLife.VADD

    /** The name of the wish type of a mark with this `extra`: only a client's wish or a vendor's suggestion, and only
     *  one of [NAMES]. */
    fun nameOf(extra: Map<String, Any?>): String? =
        (extra[KEY] as? String)?.takeIf { named(extra) && it in BY_NAME }

    /** A wish type's name in the language ([Masters.wish]). */
    fun label(tx: Tx, name: String): String = Masters.wish(tx, name)

    /** What a wish type's tile shows: its short name in the language. */
    fun short(tx: Tx, name: String): String = Masters.wish(tx, typeOf(name)?.short ?: name)

    /** A mark's code as the photo and its chip show it: `FCRP1 · Wardrobe` for a named wish, the code alone otherwise. */
    fun codeOf(tx: Tx, e: SurveyPrep.Mark): String = nameOf(e.extra)?.let { e.code + MarkSheet.SEP + label(tx, it) } ?: e.code

    /** Gives a just-placed mark [e] the wish type [name] -- only one of [NAMES], and only on a client's wish or a
     *  vendor's suggestion. */
    fun stampName(e: SurveyPrep.Mark, name: String?) {
        if (name == null || name !in BY_NAME || !named(e.extra)) return
        e.extra = SurveyPrep.withKey(e.extra, KEY, name)
    }
}

package com.malletcrafts.interiorestimate.pano

/**
 * THE COLOUR OF A MARK TYPE, CHOSEN ON THIS PHONE (Amit, 13 Dec 2026, on the static pictures of the Colour button:
 * "s good"; "Every mark of that type"; "On this phone only"; "Yes, build it" -- the "easy colour change of a mark type"
 * of his points of 1 Dec 2026; DESIGN-imagemeter §29).
 *
 *  - EVERY MARK OF THAT TYPE takes the colour, on every wall, the floor and the ceiling. A choice is kept under the
 *    type's NAME ([SurveyPrep.MarkType.name], the identity the tables repeat for each kind of surface) and never under
 *    its token: a Column is a Column on a wall, on the floor and on the ceiling, so the three change together, while
 *    the token `S` is a Switch plate on a wall and a Step on the floor, and those two do not.
 *  - ONE POINT OF TRUTH: [SurveyPrep.MarkType.colour] asks [inForce], so the photo's painter, the 360 step, the +
 *    strip, the last-type cell, the tool chip, the kinds list, the room Plan with its SVG and PDF, and a picture saved
 *    afterwards all take the colour in force with no call of their own.
 *  - WITH NOTHING CHOSEN every colour is the type's usual one, exactly as before this rule. The colours of a layer, of
 *    a mark's state, of a trade's dot, of a Line, a Tape and a chain, and the gold of what is picked are not a type's
 *    colour and never come through here.
 *  - ON THIS PHONE ONLY, for every project on it: the choices are ONE text ([stored]) under [PREF_KEY] of the phone's
 *    `capture` preferences, where the mm / in switch is kept ([PhotoUnit.PREF_KEY]). Nothing of a colour is in a
 *    mark's record, in the survey file or in what is sent to S5.
 *  - A SETTING OF THE PHONE, NOT A CHANGE OF THE ROOM: a choice is no Undo step and marks nothing as changed.
 *
 * Pure, so the rule and the reading of a bad stored text are tested here. The phone (compiled only by CI) replaces
 * [chosen] at its start by a map its screens observe, filled from [read], so a choice repaints at once.
 */
object MarkColours {

    /**
     * THE TWELVE a type's colour is chosen from, in the sheet's order -- two rows of six. Each is the usual colour of a
     * type the app already has (Window, Fan, Plumbing point, Niche, Opening, Grill, Electric point, Door, Defect,
     * Switch plate, Column, Low-voltage point), so nothing new is on the photo. The gold of what is picked
     * ([MarkDims.ACTIVE_COLOUR]) is NOT among them: a type in that gold could not be told from the picked mark.
     */
    val SWATCHES: List<Int> = listOf(
        0x4dabf7, 0x74c0fc, 0x15aabf, 0x20c997, 0x69db7c, 0x82c91e,
        0xffd43b, 0xff8a3d, 0xf03e3e, 0xf783ac, 0xb197fc, 0x7048e8)

    /** The choices are remembered across app starts under this key of the phone's `capture` preferences. */
    const val PREF_KEY = "mark_colours" // text:value a preference's key, never shown

    /** What has been chosen: a type's name to its colour (0xRRGGBB). A type that is not in it has its usual colour. */
    var chosen: MutableMap<String, Int> = mutableMapOf()

    /** THE COLOUR IN FORCE of the type named [name], whose usual colour is [usual]: the one chosen, else [usual]. */
    fun inForce(name: String, usual: Int): Int = chosen[name] ?: usual

    /** Every mark of the type named [name] takes [colour] from now on; null takes the choice away -- back to the usual
     *  colour. */
    fun choose(name: String, colour: Int?) {
        if (colour == null) chosen.remove(name) else chosen[name] = colour and 0xFFFFFF
    }

    /** [chosen] as the ONE text the phone keeps: `name=rrggbb` for each choice, in the names' order, joined by `;`. No
     *  type's name holds either sign. Nothing chosen is the empty text. */
    fun stored(): String = chosen.entries.sortedBy { it.key }
        .joinToString(";") { it.key + "=" + (it.value and 0xFFFFFF).toString(16).padStart(6, '0') }

    /**
     * [stored] read back. A STORED TEXT THAT CANNOT BE READ IS IGNORED, never a failure: null or empty is nothing
     * chosen, and a part that is not a name, `=` and exactly six hexadecimal digits is left out while the parts
     * beside it are kept.
     */
    fun read(stored: String?): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        for (part in (stored ?: "").split(";")) {
            val at = part.lastIndexOf('=')
            val hex = part.substring(at + 1)
            if (at < 1 || hex.length != 6 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) continue
            out[part.substring(0, at)] = hex.toInt(16)
        }
        return out
    }
}

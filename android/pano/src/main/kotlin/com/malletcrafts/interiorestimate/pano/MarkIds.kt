package com.malletcrafts.interiorestimate.pano

/**
 * THE IDS OF A ROOM'S FACES, SURVEY MARKS AND WISHES (Amit, 17 Dec 2026: "each wall or face have unique id per
 * project … survey mark type will have a unique id. Wish list will also have unique ids which must tie to some survey
 * mark. Top level survey mark would be face of a room."; DESIGN-imagemeter §36). WORKED OUT ON THE PHONE from what
 * is stored -- never stored, never sent: nothing of it goes to S5.
 *
 *  - A ROOM'S CODE ([codes]): the code staff typed for it on this phone, else its name's initials as [RoomToken.of]
 *    makes them (`Master bedroom` -> `MB`; one word, its first three letters: `Kitchen` -> `KIT`); a clash in the
 *    project gives the later room a digit (`MB2`).
 *  - A FACE'S ID ([face]): the room's code, the face, its place in the one surface order -- `MB-FR-1` … `MB-CL-6`;
 *    a single photo's one face `MB-PH-1`.
 *  - A MARK'S ID ([of]): what it is, its count of that word on the face, the face's id -- `DOOR-1-MB-FR-1`,
 *    `WARDROBE-1-MB-FR-1`. Counted Survey first, then the Wish list, then the vendor's, each in stored order, so a
 *    wish added or deleted never moves a surveyed mark's id. A Note, and a surveyed Line, area or chain, has none.
 */
object MarkIds {
    /** The code of a room whose name gives no letter or digit. */
    const val NO_CODE = "RM"

    /** The face of a single photo. */
    const val PHOTO = "PH"

    /** What a wished or vendor-added chain is called in its id. */
    const val CHAIN = "CHAIN"

    /** The longest room code staff can type. */
    const val MAX = 6

    private val FACE = mapOf("front" to "FR", "right" to "RT", "left" to "LT", "back" to "BK", "floor" to "FL", "ceil" to "CL")
    private val NOT_A_WORD = Regex("[^A-Z0-9]+")

    /** A typed room code as it is kept: capitals and digits only, at most [MAX]. */
    fun clean(typed: String): String = typed.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(MAX)

    /** A room's code before any clash: its name's initials, else [NO_CODE]. */
    fun base(room: String): String = clean(RoomToken.of(room)).ifEmpty { NO_CODE }

    /**
     * The code of every room of a project, [rooms] in a stable order (the phone's: by when each was first captured).
     * A code staff typed ([own], by room) is kept first; every other room takes its [base], and where that is taken,
     * the base with the first free digit from 2.
     */
    fun codes(rooms: List<String>, own: Map<String, String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val used = HashSet<String>()
        for (r in rooms) {
            val c = clean(own[r].orEmpty())
            if (c.isNotEmpty() && used.add(c)) out[r] = c
        }
        for (r in rooms) {
            if (r in out) continue
            val b = base(r)
            var c = b
            var n = 2
            while (c in used) { c = b + n; n += 1 }
            used.add(c)
            out[r] = c
        }
        return rooms.associateWith { out.getValue(it) }
    }

    /** True when [typed], as it would be kept, is the code another room of the project has now: it is refused. */
    fun clash(rooms: List<String>, own: Map<String, String>, room: String, typed: String): Boolean {
        val c = clean(typed)
        return c.isNotEmpty() && codes(rooms, own).any { (r, code) -> r != room && code == c }
    }

    /** The id of the face [s] of the room [code]; [photo] above 0: a single photo's one face, that photo's number. */
    fun face(code: String, s: String, photo: Int = 0): String =
        if (photo > 0) "$code-$PHOTO-$photo" else "$code-${FACE[s] ?: s.uppercase()}-${SurfaceOrder.DISPLAY.indexOf(s) + 1}"

    /** The id of the face [s] of [p]: a single photo's one face by its number ([photo], at least 1), a 360's by its place. */
    fun faceOf(p: SurveyPrep.Prep, code: String, s: String, photo: Int = 0): String =
        face(code, s, if (SurveyPrep.isPhoto(p)) maxOf(photo, 1) else 0)

    /** A name as it stands in an id: capitals, its words joined by hyphens (`Electric point` -> `ELECTRIC-POINT`). */
    fun word(name: String): String = name.uppercase().split(NOT_A_WORD).filter { it.isNotEmpty() }.joinToString("-")

    /**
     * The id of every item of [p] that has one, by its record id, for the room [code]; [photo]: the single photo's
     * number (a single photo's prep is always [PHOTO], its number at least 1). Worked out on the WHOLE record, so
     * every file and the screen give a mark the same id whoever the file is for.
     */
    fun of(p: SurveyPrep.Prep, code: String, photo: Int = 0): Map<String, String> {
        val out = HashMap<String, String>()
        for (s in if (SurveyPrep.isPhoto(p)) listOf(SurveyPrep.PHOTO_SURFACE) else SurfaceOrder.DISPLAY) {
            val sf = p.surfaces[s] ?: continue
            val face = faceOf(p, code, s, photo)
            val seen = HashMap<String, Int>()
            for (layer in Layers.LAYERS) {
                fun put(id: String, w: String) {
                    val k = (seen[w] ?: 0) + 1
                    seen[w] = k
                    out[id] = "$w-$k-$face"
                }
                for (e in sf.marks) if (Layers.of(e.extra) == layer && !MarkLife.isNote(e))
                    put(e.id, word(WishTypes.nameOf(e.extra) ?: SurveyPrep.typeOf(s, e.t).name))
                if (layer == Layers.SURVEY) continue
                for (m in sf.meas) if (Layers.of(m.extra) == layer) put(m.id, word(m.kind))
                for (c in sf.chains) if (Layers.of(c.extra) == layer) put(c.id, CHAIN)
            }
        }
        return out
    }
}

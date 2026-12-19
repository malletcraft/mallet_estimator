package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Msg
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * A MARK'S DIMENSIONS ON THE PHOTO (port 63 slice M1, 16 Nov 2026; DESIGN-port63 §1.1, §1.2 and §4). Amit, 15 Nov 2026,
 * after his first use of the app on a client site: "Having both measurements foto and measured and both is very
 * confusing while using app. The laundry list of measurements shown below screen is also frustrating. … imagemeter
 * shows all dimensions on the annotation there itself which is easy to use." -- and: "But do not drop our industry
 * standard mark items like door window electrical plate etc."
 *
 * So every dimension a mark asks for is drawn ON the mark, with ONE figure, and this object says which dimensions
 * those are, where each one's line runs on the face, and what its one figure is. There is NO TABLE OF DRAWINGS PER
 * TYPE: [of] turns whatever [SurveyPrep.measures] returns for the mark into lines BY ITS KEY, so no type, sub-kind or
 * later addition can be left out and no key is invented or renamed -- the reading keys, S5's key grammar and a
 * point's c-keys are exactly what they were.
 *
 * Pure: nothing here draws, nothing is stored, and nothing is on screen yet (slice M2 draws from it). Millimetres on
 * the face, as everywhere in survey prep: x from its left edge, y UP from its bottom edge.
 */
object MarkDims {

    /** What a dimension IS on the mark, which decides how it is drawn ([DimLayout]). */
    enum class Role {
        /** `w`: across the mark, on its top edge. */
        WIDTH,
        /** `h`: up the mark, on its right edge. */
        HEIGHT,
        /** `l` / `r`, a point's `cl` / `cr`: from a corner of the wall (a plan: a side wall) to the mark. */
        OFF_H,
        /** `s` / `t`, a plan's `k` / `f`, a point's `cs` `ct` `ck` `cf`: from the floor or the ceiling (a plan: the back
         *  or the front wall) to the mark. */
        OFF_V,
        /** `d`: a Beam's drop, from its underside up to the ceiling. */
        DROP,
        /** `p`: what the photo cannot show -- reveal depth, projection, a drop below the slab. No line: a chip at the
         *  mark's lower-right corner. */
        DEPTH,
        /** `bottom` `right` `top` `left`: one side of a mark with four free corners, from one corner to the next
         *  (port 63 slice Q1; DESIGN-quad §2.1, §3.5). Its line runs parallel to the side, outside the shape. */
        SIDE,
        /** `diag`: a four-corner mark's diagonal, from its bottom-left corner to its top-right, inside the shape. */
        DIAG,
        /** NOT A MARK'S (port 63 slice I1c; DESIGN-imagemeter §21, P5): the one figure of a Tape, a Line, an area or a
         *  chain's segment or total, placed by [DimLayout.placeShown] with the marks' plates so that no two labels lie
         *  on each other ([DimLayout.item]). Along its own line, or at an area's middle; never asked by [of]. */
        ITEM,
    }

    /**
     * ONE DIMENSION OF A MARK: its [key] (`w`) and reading key [code] (`FD1.w`), its [role], its name ([what], the
     * checklist's own [Msg]), the photo's estimate ([est]; null: site only) and its line on the face, mm, from
     * ([x1], [y1]) to ([x2], [y2]). A [Role.DEPTH] has no line ([line] false): both ends are its anchor, the mark's
     * lower-right corner. [known] false: a key this build has no drawing for, shown as a chip rather than dropped --
     * MarkDimsTest proves no key of today's types is one. ([nx], [ny]): for a [Role.SIDE], the unit normal pointing OUT
     * of the shape, on the face (y up), which is the way its line stands off the side; 0, 0 for every other role.
     */
    class Dim(val key: String, val code: String, val role: Role, val what: Msg, val est: Double?,
              val x1: Double, val y1: Double, val x2: Double, val y2: Double,
              val line: Boolean = true, val known: Boolean = true, val nx: Double = 0.0, val ny: Double = 0.0) {
        /** The line's length on the face, mm: for every key the photo can estimate, its [est]. */
        val length: Double get() = hypot(x2 - x1, y2 - y1)
    }

    /**
     * THE DIMENSIONS OF THE MARK [e] ON SURFACE [s] of [a] x [b] mm: one [Dim] per [SurveyPrep.measures], in the same
     * order. By key:
     *  - `w` along the top edge, corner to corner; `h` up the right edge;
     *  - `l` from the left corner (a plan: the left wall) to the mark's left edge, `r` from its right edge to the right
     *    corner, both at mid-height;
     *  - `s` / `k` from the floor (a plan: the back wall) up to its bottom edge, `t` / `f` from its top edge up to the
     *    ceiling (the front wall), both at mid-width;
     *  - `d` from its underside up to the ceiling;
     *  - `p` no line: anchored at its lower-right corner.
     * A POINT'S offsets run to its CENTRE, under its own keys (`cl` `cr` `cs` `ct` `cf` `ck`; a plan's Electric point
     * keeps `l` `r` `f` `k`: [SurveyPrep.ckey]) -- which key it is called decides nothing here, only that the mark is a
     * point. A Note asks nothing and has none.
     *
     * A MARK WITH FOUR FREE CORNERS ([Quad.of]; port 63 slice Q1, DESIGN-quad §2.3 and §3.5) is drawn by the same rule,
     * by key, from its real corners ([quad]): each SIDE from one corner to the next, with the normal its line stands
     * off by; the DIAGONAL from q0 to q2; and its position lines to the corner that touches that edge of its box.
     * A WISHED one ([wished]) is drawn the same: its own size is of these -- its four sides and its depth
     * ([SurveyPrep.wishMeasures]; DESIGN-imagemeter §34, which turns §33 w20 round).
     */
    fun of(s: String, e: SurveyPrep.Mark, a: Double, b: Double): List<Dim> =
        if (Quad.of(e) == null) box(e, SurveyPrep.measures(s, e, a, b), a, b) else quad(s, e, a, b)

    /** The rectangle's rule, by key, over the measures [ms] of the mark [e] -- [of]'s list for a mark with no `quad`. */
    private fun box(e: SurveyPrep.Mark, ms: List<SurveyPrep.Measure>, a: Double, b: Double): List<Dim> {
        val pt = SurveyPrep.isPoint(e.t)
        val xm = (e.x0 + e.x1) / 2; val ym = (e.y0 + e.y1) / 2
        return ms.map { m ->
            val code = e.code + "." + m.key
            val k = if (pt && m.key.length == 2 && m.key[0] == 'c') m.key.substring(1) else m.key
            when (k) {
                "w" -> Dim(m.key, code, Role.WIDTH, m.what, m.est, e.x0, e.y1, e.x1, e.y1)
                "h" -> Dim(m.key, code, Role.HEIGHT, m.what, m.est, e.x1, e.y0, e.x1, e.y1)
                "l" -> Dim(m.key, code, Role.OFF_H, m.what, m.est, 0.0, ym, if (pt) xm else e.x0, ym)
                "r" -> Dim(m.key, code, Role.OFF_H, m.what, m.est, if (pt) xm else e.x1, ym, a, ym)
                "s", "k" -> Dim(m.key, code, Role.OFF_V, m.what, m.est, xm, 0.0, xm, if (pt) ym else e.y0)
                "t", "f" -> Dim(m.key, code, Role.OFF_V, m.what, m.est, xm, if (pt) ym else e.y1, xm, b)
                "d" -> Dim(m.key, code, Role.DROP, m.what, m.est, xm, e.y0, xm, b)
                "p" -> Dim(m.key, code, Role.DEPTH, m.what, m.est, e.x1, e.y0, e.x1, e.y0, line = false)
                else -> Dim(m.key, code, Role.DEPTH, m.what, m.est, e.x1, e.y0, e.x1, e.y0, line = false, known = false)
            }
        }
    }

    /**
     * THE DIMENSIONS OF A FOUR-CORNER MARK, one per [SurveyPrep.measures], in the same order, from its real corners
     * ([Quad.corners]). By key:
     *  - `bottom` `right` `top` `left`: the side from corner i to corner i + 1, its length the photo's estimate, with
     *    the unit normal pointing out of the shape (the corners run counter-clockwise, so that is to the RIGHT of the
     *    way the side runs);
     *  - `diag`: from q0 to q2;
     *  - `l` / `r` / `s` `k` / `t` `f`: from the corner of the wall, the floor or the ceiling to the corner of the MARK
     *    that touches that edge of its box -- level with it (`l`, `r`) or plumb under or over it (`s`, `t`). Where two
     *    corners touch it (that side is straight) the line ends at their midpoint, which is where a rectangle's ends
     *    ([Quad.touch]);
     *  - `d`: a Beam's drop, from its lowest corner up to the ceiling;
     *  - `p`: no line, anchored at q1, the bottom-right corner.
     * The position figures' estimates are the box's own, as on every reader: the box's edge IS the shape's outermost
     * corner there.
     */
    private fun quad(s: String, e: SurveyPrep.Mark, a: Double, b: Double): List<Dim> {
        val c = Quad.corners(e)
        // where the corners that touch one edge of the box stand, along that edge: one corner, or the midpoint of two
        val at = Quad.touch(e); val yL = at.yLeft; val yR = at.yRight; val xB = at.xBottom; val xT = at.xTop
        return SurveyPrep.measures(s, e, a, b).map { m ->
            val code = e.code + "." + m.key
            val side = Quad.SIDES.indexOf(m.key)
            if (side >= 0) {
                val p = c[side]; val n = c[(side + 1) % 4]; val len = hypot(n[0] - p[0], n[1] - p[1]).takeIf { it > 0 } ?: 1.0
                return@map Dim(m.key, code, Role.SIDE, m.what, m.est, p[0], p[1], n[0], n[1], nx = (n[1] - p[1]) / len, ny = (p[0] - n[0]) / len)
            }
            when (m.key) {
                Quad.DIAG -> Dim(m.key, code, Role.DIAG, m.what, m.est, c[0][0], c[0][1], c[2][0], c[2][1])
                "l" -> Dim(m.key, code, Role.OFF_H, m.what, m.est, 0.0, yL, e.x0, yL)
                "r" -> Dim(m.key, code, Role.OFF_H, m.what, m.est, e.x1, yR, a, yR)
                "s", "k" -> Dim(m.key, code, Role.OFF_V, m.what, m.est, xB, 0.0, xB, e.y0)
                "t", "f" -> Dim(m.key, code, Role.OFF_V, m.what, m.est, xT, e.y1, xT, b)
                "d" -> Dim(m.key, code, Role.DROP, m.what, m.est, xB, e.y0, xB, b)
                "p" -> Dim(m.key, code, Role.DEPTH, m.what, m.est, c[1][0], c[1][1], c[1][0], c[1][1], line = false)
                else -> Dim(m.key, code, Role.DEPTH, m.what, m.est, c[1][0], c[1][1], c[1][0], c[1][1], line = false, known = false)
            }
        }
    }

    /**
     * ONLY A MARK THAT IS IN THE ROOM TAKES A READING OF THE ROOM ([SheetMarks.surveyed]): a mark born a Client wish or
     * Vendor added is not there to laser, and a Note is only words. Such a mark is not in the walk or the counts
     * ([MeasureWalk]) and never [done]; a reading it already holds from an earlier build is never removed. A Client
     * wish is asked its OWN SIZE instead ([wished]), and that alone.
     */
    fun asked(e: SurveyPrep.Mark): Boolean = SheetMarks.surveyed(e)

    /**
     * A CLIENT WISH HAS ITS OWN SIZE (Amit, 15 Dec 2026: "A wish should have its own size and also to what survey mark
     * its tied to"; "1: Typed or lasered"; DESIGN-imagemeter §33): a mark born a Client wish, not a Note, takes the
     * figures somebody GIVES for what is wished -- on the keypad, or by the meter -- and only its size
     * ([SurveyPrep.wishMeasures]), never a place. Never read off the photo: no estimate and no check stand by them. It
     * stays out of the room's walk and counts, and out of [done]. SINCE 18 DEC 2026 A VENDOR'S SUGGESTION TOO (the trade
     * pictures Amit approved, "Yes, build this"; DESIGN-imagemeter §37): a mark born Vendor added has its own size the
     * same way, drawn in the Vendor review's violet ([plate]'s `vendor`).
     */
    fun wished(e: SurveyPrep.Mark): Boolean = !MarkLife.isNote(e) &&
        (e.extra[MarkLife.KEY_BORN] == MarkLife.WISH || e.extra[MarkLife.KEY_BORN] == MarkLife.VADD)

    /** Whether [wished] mark [e] is a VENDOR'S SUGGESTION: its figures are drawn violet, not teal. */
    fun suggested(e: SurveyPrep.Mark): Boolean = e.extra[MarkLife.KEY_BORN] == MarkLife.VADD

    // ------------------------------------------------------------------ the one figure

    /** What a dimension's one figure is. */
    enum class State {
        /** A reading, by laser or typed: `1198`. */
        MEASURED,
        /** No reading, and the photo can estimate it: `≈1203`. */
        ESTIMATE,
        /** No reading, and the photo cannot show it (a `p`): `?`. */
        UNKNOWN,
    }

    /** A dimension's one figure: its [text] ([SurveyPlan.figure]'s, the rule the Plan tab draws by), its [state], and
     *  whether it carries the check mark ([check]). */
    class Value(val text: String, val state: State, val check: Boolean)

    /**
     * THE ONE FIGURE of the reading key [code] of the mark [e] on [s], whose photo estimate is [est]: the reading when
     * there is one, else `≈` and the estimate, else `?` -- from [SurveyPlan.figure], so the photo, the Plan tab and
     * (later) the saved pictures cannot disagree. Never the photo's figure BESIDE the reading.
     */
    fun value(actual: Map<String, Double>, s: String, e: SurveyPrep.Mark, code: String, est: Double?, a: Double, b: Double): Value {
        val read = actual[code]
        val state = if (read != null) State.MEASURED else if (est == null) State.UNKNOWN else State.ESTIMATE
        // ... and on a four-corner mark's SLOPING side, the `!` of the closing check too: its three straight sides'
        // readings and its own do not close (Quad.closing; DESIGN-quad §2.4) -- on that plate alone
        val open = Quad.closing(actual, e)?.let { it.fails && it.code == code } == true
        return Value(SurveyPlan.figure(actual, code, est).t, state, photoCheck(actual, s, e, code, est, a, b) || open)
    }

    /** THE PHOTO'S HALF OF [value]'s CHECK, alone: the reading under [code] against the photo's estimate ([check]), on
     *  a mark that lies in the squared plane. What "The photo says ≈640 mm" is said for ([MeasureFlow.checkEst]). */
    fun photoCheck(actual: Map<String, Double>, s: String, e: SurveyPrep.Mark, code: String, est: Double?, a: Double, b: Double): Boolean =
        check(actual[code], est, inPlane(s, e, a, b))

    // ------------------------------------------------------------------ the one check that stays

    /** A reading is checked against the photo only when it is this far from the estimate, mm ... */
    const val CHECK_MM = 150.0
    /** ... or this part of the estimate, whichever is LARGER. Deliberately wide: it should fire on a shot at the wrong
     *  target, not on an ordinary estimate. Claude's starting figures, to be tuned from Amit's first rooms. */
    const val CHECK_PART = 0.15

    /** The types whose `p` is a depth INTO the wall -- a wall's Door, Window, Opening and Niche: the thing still lies
     *  in the wall's plane, so its box on the squared photo is its size. */
    val INTO_WALL: Set<String> = setOf("D", "W", "O", "N")

    /**
     * The types whose `p` is a projection, a depth FROM the wall, a drop or a height, by kind of surface: the thing
     * STANDS OFF the squared plane. MarkDimsTest holds this list and [INTO_WALL] together to be exactly the types that
     * ask a `p`, so a type added later with a `p` is a red test until it is put in one of the two.
     */
    val STAND_OFF: Map<String, Set<String>> = mapOf(
        MarkTypes.WALL to setOf("C", "B", "L", "GRL", "AC", "CTR", "CRP", "SAN"),
        MarkTypes.FLOOR to setOf("S", "CRP", "SAN"),
        MarkTypes.CEIL to setOf("B", "AC", "CDP"))

    /**
     * WHETHER THE MARK LIES IN THE SQUARED PLANE. A face is squared to the wall's (the floor's, the ceiling's) own
     * plane, so a thing that stands off that plane is nearer the camera and its box on the squared photo is LARGER
     * than the thing: a 600 mm deep wardrobe on the wall of a 2.7 m room, seen from the middle, reads about 1.8 times
     * its width. In plane: a mark that asks no `p`, and a wall's `D` `W` `O` `N`, whose `p` goes into the wall.
     * Anything else that asks a `p` stands off it.
     */
    fun inPlane(s: String, e: SurveyPrep.Mark, a: Double, b: Double): Boolean {
        if (SurveyPrep.measures(s, e, a, b).none { it.key == "p" }) return true
        return !SurveyPrep.isPlan(s) && e.t in INTO_WALL
    }

    /**
     * THE CHECK: a reading that differs from the photo by more than the larger of [CHECK_MM] and [CHECK_PART] of the
     * estimate -- on a mark that lies in the squared plane ([inPlane]) ONLY. On a mark that stands off the plane it is
     * always false, for every one of its keys, its position figures included: a check there would flag the TRUE
     * reading of every wardrobe, loft and beam, and a warning that fires every time teaches the reader to skip it.
     * Computed from the reading and the box as it is now, so it also catches a mark moved after it was lasered;
     * nothing is stored.
     */
    fun check(read: Double?, est: Double?, inPlane: Boolean): Boolean {
        if (!inPlane || read == null || est == null) return false
        return abs(read - est) > max(CHECK_MM, CHECK_PART * est)
    }

    /**
     * EVERYTHING THE MARK ASKS IS MEASURED: the `✓` after its code. False for a mark that asks nothing (a Note) and for
     * one that is not in the room ([asked]), which is never asked for a reading.
     */
    fun done(prep: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark, a: Double, b: Double): Boolean {
        if (!asked(e)) return false
        val keys = prep.keysOf(s, e, a, b)
        return keys.isNotEmpty() && keys.all { prep.actual[it] != null }
    }

    // ------------------------------------------------------------------ how a figure is drawn

    /** The glyph before the figure being measured now, the chip's before a `p`, and the check's after a reading. */
    const val ACTIVE_GLYPH = "▶" // text:value the active-reading glyph, the same in every language
    const val DEPTH_GLYPH = "⊥ " // text:value the site-only chip's glyph, the same in every language
    const val CHECK_GLYPH = "!" // text:value the check mark after a reading, the same in every language
    /** The tick after a mark's code once everything it asks is measured ([done]). */
    const val DONE_GLYPH = "✓" // text:value the measured tick, the same in every language

    /** The figure as its plate prints it: `▶` before the one being measured, `⊥ ` before a `p`'s. The `!` is drawn
     *  after it, in its own colour ([CHECK_COLOUR]), when [Value.check]. */
    fun shown(v: Value, role: Role, active: Boolean): String =
        (if (active) ACTIVE_GLYPH else "") + (if (role == Role.DEPTH) DEPTH_GLYPH else "") + v.text

    /** A dimension line: white at alpha 0xcc. */
    const val LINE_COLOUR = 0xffffff
    const val LINE_ALPHA = 0xcc
    /** The `!` after a reading that fails the check, and a `?` nobody has measured: amber. */
    const val CHECK_COLOUR = 0xffc46b

    /**
     * THE ONE BEING MEASURED IS GOLD, AND CANNOT BE MISSED (Amit, 16 Nov 2026, on 0.3.337: "highlight of mark which we
     * aer measuring is not correct . i cant see which mark is being measured as its no highlighted on foto"). Until
     * then the mark's own outline was a little heavier, the rest of the photo 20 % darker, and the figure's plate a
     * dark brown with a thin gold ring -- nothing an eye finds on a bright photo. Now: the mark is FRAMED in gold
     * ([ACTIVE_COLOUR]) over a dark casing ([ACTIVE_CASE] at [ACTIVE_CASE_ALPHA]), its dimension's line is drawn the
     * same way, three times as heavy as any other, and its plate is SOLID gold with dark bold text ([ACTIVE_INK]).
     * The casing is what makes gold read on white: a line that is only light vanishes on a blown-out window.
     */
    const val ACTIVE_COLOUR = 0xe0b040
    const val ACTIVE_INK = 0x14160f
    const val ACTIVE_CASE = 0x000000
    const val ACTIVE_CASE_ALPHA = 0xcc
    /** The gold frame stands this many dp outside the mark it frames, and is this heavy over a casing this heavy. */
    const val ACTIVE_GAP_DP = 3.0
    const val ACTIVE_FRAME_DP = 3.5
    const val ACTIVE_FRAME_CASE_DP = 6.5
    /** The active dimension's line: this many times [DimLayout.LINE_U], over a casing this many times. */
    const val ACTIVE_LINE_X = 3.0
    const val ACTIVE_LINE_CASE_X = 5.5
    /** How dark the rest of the photo goes while one mark is picked (alpha of black; it was 0x33, 20 %). */
    const val DIM_ALPHA = 0x59

    /** The `!` on a plate: amber, but on the gold plate the plate's own dark ink -- amber on gold cannot be read. */
    fun checkInk(active: Boolean): Int = if (active) ACTIVE_INK else CHECK_COLOUR

    /**
     * How a plate is painted: its text's colour [ink] and whether it is [bold]; its [fill] at [fillAlpha]; its
     * [outline] colour (null: none) and whether that outline is [dashed].
     */
    class Style(val ink: Int, val bold: Boolean, val fill: Int, val fillAlpha: Int, val outline: Int?, val dashed: Boolean)

    /**
     * A PLATE'S STYLE, by what its figure is (DESIGN-port63 §1.1): a reading white and bold on solid black; an
     * estimate grey on half-black inside a dashed grey outline; a `?` amber inside a dashed amber outline; and the one
     * being measured now ([active]) SOLID GOLD with dark bold text inside a white edge, whatever its state -- its `≈`
     * or `?` still says what it is (Amit, 16 Nov 2026: it could not be seen; see [ACTIVE_COLOUR]).
     */
    fun style(state: State, active: Boolean): Style {
        val ink = when (state) { State.MEASURED -> 0xffffff; State.ESTIMATE -> 0xcfd3cb; State.UNKNOWN -> CHECK_COLOUR }
        if (active) return Style(ACTIVE_INK, true, ACTIVE_COLOUR, 0xff, 0xffffff, false)
        return when (state) {
            State.MEASURED -> Style(ink, true, 0x000000, 0xdd, null, false)
            State.ESTIMATE -> Style(ink, false, 0x000000, 0x88, ink, true)
            State.UNKNOWN -> Style(ink, false, 0x000000, 0x88, ink, true)
        }
    }

    // ------------------------------------------------------------------ NO PHOTO ESTIMATE, ANYWHERE (port 63 slice I1a)

    /*
     * Amit, 16 Nov 2026, shown the pictures of the one-step screen: "No foto estimation at all. It confuses user"
     * (DESIGN-imagemeter §18, which overrides every `≈` before it). So a dimension has TWO looks only -- READ, its
     * figure, and NOT READ -- and the functions below are the screen's path from slice I1b on: [read] in [value]'s
     * place, [plate] in [style]'s, [figureText] in [shown]'s, [guard] in [photoCheck]'s. They stand BESIDE the old
     * ones, which the screen still calls until I1b switches it over and the saved pictures' painter until slice M3.
     * The photo's estimate lives on in the model ([Dim.est]) for the gross guard alone, and for nothing a person reads.
     */

    /** What a plate shows for a dimension nobody has read: `?`. The same in every language. */
    const val ASK_TEXT = "?" // text:value the not-read glyph, the same in every language
    /** The glyph before the figure being measured while the laser is NOT ready: hollow, so at the figure he is looking
     *  at he can see that a press of the meter will not arrive (DESIGN-imagemeter §2.2, §4.2). Ready: [ACTIVE_GLYPH]. */
    const val WAIT_GLYPH = "▷" // text:value the gold figure's glyph while the laser is not ready, the same in every language

    /**
     * THE ONE FIGURE of the reading key [code] of the mark [e] on [s], WITH NO ESTIMATE (§18 rule 1): the reading as
     * [SurveyPlan.figure] rounds it, [State.MEASURED] -- else `?`, [State.UNKNOWN], whether or not the photo could
     * estimate it. Never [State.ESTIMATE]. [Value.check]: the gross guard ([guard]) on a reading, or a four-corner
     * mark's closing check on its sloping side ([Quad.closing]), as [value] carries it. [d] is the dimension itself
     * ([of]'s), which names its role and what the mark is drawn as. [scaled]: the frame's [a] x [b] are mm, so the
     * mark as drawn is a measure of its side. False on a single photo's nominal frame ([SurveyPrep.photoNominal];
     * DESIGN-imagemeter §35): there the gross guard is left out -- it would hold a true reading against a side drawn
     * in no unit -- and the closing check, readings against readings, stays.
     */
    fun read(actual: Map<String, Double>, s: String, e: SurveyPrep.Mark, d: Dim, a: Double, b: Double, inch: Boolean = false,
             scaled: Boolean = true): Value {
        val v = actual[d.code] ?: return Value(ASK_TEXT, State.UNKNOWN, false)
        val open = Quad.closing(actual, e)?.let { it.fails && it.code == d.code } == true
        return Value(PhotoUnit.figure(v, inch, Math.round(v).toString()), State.MEASURED, (scaled && guard(actual, s, e, d, a, b)) || open)
    }

    /** A reading more than this many times the side as the mark is drawn fails the gross guard ... */
    const val GROSS_OVER = 2.0
    /** ... and so does one less than this part of it. */
    const val GROSS_UNDER = 0.5

    /**
     * THE GROSS GUARD (§18 rule 5): a reading more than TWICE, or less than HALF, the side as the mark is drawn -- on a
     * mark that lies in the squared plane ([inPlane]) only, for the reason [check] gives. It is the guard against a
     * shot that landed on the wrong thing while the gold moved by itself (a door's width into its height), and it
     * quotes no number: nobody sees the estimate it is compared with. The 150 mm / 15 % rule ([check]) goes with the
     * screen's old path: with loosely drawn marks it would cry wolf. Exactly twice and exactly half pass.
     */
    fun gross(read: Double?, drawn: Double?, inPlane: Boolean): Boolean {
        if (!inPlane || read == null || drawn == null || !(drawn > 0)) return false
        return read > GROSS_OVER * drawn || read < GROSS_UNDER * drawn
    }

    /**
     * WHICH DIMENSIONS THE GUARD READS: a mark's SIDES -- its `w` and `h`, and a four-corner mark's four sides and its
     * diagonal. "The side as the mark is drawn" (§18 rule 5) is the mark's own size; a position figure (from the
     * corner, the floor, the ceiling) is a distance to a wall, where a mark drawn 40 mm from a corner that is really
     * 90 mm away would cry wolf at every door. A `p` has no estimate at all.
     */
    fun guarded(role: Role): Boolean = role == Role.WIDTH || role == Role.HEIGHT || role == Role.SIDE || role == Role.DIAG

    /** [gross] for the dimension [d] of the mark [e]: its reading against what it is drawn as, where [guarded]. */
    fun guard(actual: Map<String, Double>, s: String, e: SurveyPrep.Mark, d: Dim, a: Double, b: Double): Boolean =
        guarded(d.role) && gross(actual[d.code], d.est, inPlane(s, e, a, b))

    /**
     * The figure as its plate prints it, WITH NO ESTIMATE: the gold glyph before the one being measured -- [ACTIVE_GLYPH]
     * while the laser is [ready], [WAIT_GLYPH] while it is not -- then `⊥ ` before a `p`'s, then the reading or `?`
     * ([read]): `898`, `?`, `⊥ ?`, `▶?`, `▷?`. The `!` is drawn after it, in [checkInk], when [Value.check].
     *
     * A `⊥` CHIP THAT IS GOLD CARRIES ITS OWN NAME WHILE IT IS GOLD ([name]: the checklist's own words for it, in the
     * language), `▶⊥ reveal depth ?` -- the photo cannot draw what a depth is, and with the measure bar gone nothing
     * else on the screen says which figure the next shot is for (DESIGN-imagemeter §2.2). Every other figure is drawn
     * on the thing it measures and takes no name.
     */
    fun figureText(v: Value, role: Role, gold: Boolean, ready: Boolean = true, name: String? = null): String =
        (if (gold) (if (ready) ACTIVE_GLYPH else WAIT_GLYPH) else "") + (if (role == Role.DEPTH) DEPTH_GLYPH else "") +
            (if (gold && role == Role.DEPTH && !name.isNullOrEmpty()) "$name " else "") + v.text

    /** What is not read is written in this grey, inside a dashed outline of the same: "the old estimate's plate with
     *  `?` in it" (§18 rule 2). There is ONE "not read", so a `⊥ ?` is this grey too, not amber. */
    const val ASK_INK = 0xcfd3cb

    /**
     * A PLATE'S STYLE WITH NO ESTIMATE (§18 rule 2): READ white and bold on solid black; NOT READ the quiet `?` --
     * grey on half-black inside a dashed grey outline; and the one being measured ([gold]) SOLID GOLD with dark bold
     * text inside a white edge, whatever it holds ([style]'s own gold, H1 as built). [state] is [read]'s: never
     * [State.ESTIMATE] -- handed one, it is painted as not read.
     *
     * [wish]: the figure is a Client wish's OWN SIZE ([wished]; DESIGN-imagemeter §33) -- a figure somebody GAVE, so
     * it is never painted as one measured: given, white and bold on the Wish list's solid teal ([Layers.WISH_COLOUR])
     * inside a white edge; not given, the `?` in a light teal ([WISH_ASK_INK]) on half-black inside a dashed outline
     * of the same. Gold is gold.
     *
     * [box]: the figure is an EMPTY BOX to type into ([boxed]; DESIGN-imagemeter §34) -- nothing written in it, a
     * SOLID outline, white (a wish's: its light teal), round a darker black than the `?` has: what a box to type into
     * looks like, where the dashed `?` read as a note.
     *
     * [vendor]: the [wish] figure is a VENDOR'S SUGGESTION's own size ([suggested]; DESIGN-imagemeter §37) -- the same
     * plates in the Vendor review's violet ([Layers.VENDOR_COLOUR], [VENDOR_ASK_INK]) where a wish's are teal.
     */
    fun plate(state: State, gold: Boolean, wish: Boolean = false, box: Boolean = false, vendor: Boolean = false): Style {
        val ask = if (vendor) VENDOR_ASK_INK else WISH_ASK_INK
        return when {
            gold -> Style(ACTIVE_INK, true, ACTIVE_COLOUR, 0xff, 0xffffff, false)
            box -> Style(if (wish) ask else ASK_INK, false, 0x000000, 0xcc, if (wish) ask else 0xffffff, false)
            wish && state == State.MEASURED -> Style(0xffffff, true, if (vendor) Layers.VENDOR_COLOUR else Layers.WISH_COLOUR, 0xff, 0xffffff, false)
            wish -> Style(ask, false, 0x000000, 0x88, ask, true)
            state == State.MEASURED -> Style(0xffffff, true, 0x000000, 0xdd, null, false)
            else -> Style(ASK_INK, false, 0x000000, 0x88, ASK_INK, true)
        }
    }

    /** A Client wish's size not given yet: the `?` and its dashed outline in this light teal ([plate]). */
    const val WISH_ASK_INK = 0x8fe0d6

    /** A vendor's suggested size not given yet: the same in this light violet ([plate]'s `vendor`). */
    const val VENDOR_ASK_INK = 0xd0bfff

    /**
     * THE FIGURES OF A PICKED MARK THAT ARE EMPTY BOXES WHILE NOT READ (Amit, 16 Dec 2026, his phone test of 0.3.387:
     * "when windows four corners is not rectangle , edges does not show any inputable text box which will accept
     * measurements"; DESIGN-imagemeter §34): a four-corner mark's four SIDES and its DIAGONAL -- the figures its shape
     * asks. Such a box is never a dot ([DimLayout]) and ONE tap on it opens the keypad ([Pick.figure]).
     */
    fun boxed(role: Role): Boolean = role == Role.SIDE || role == Role.DIAG

    /** The digits an empty box ([boxed]) is as wide as: a four-figure reading. Never drawn. */
    const val BOX_ROOM = "0000" // text:value a width in digits, never shown
}

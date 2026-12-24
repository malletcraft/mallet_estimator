package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * THE REFERENCE RECTANGLE ON SURVEY PREP (prototype v52, sp.js 400-447, 750-824, 1511-1520; v52 slice 12, item 13).
 * Pure, so the frame, the defaults, the words and the hit order are tested here; SurveyPrepScreen only dispatches and
 * SurveyPrepDraw only draws.
 *
 * Amit, 14 Oct 2026 06:45 IST: "does edges or reference serve same purpose? if so, keep only one. still i should be
 * able to feed any mark type measurements by a human knowing distinctly what is calculated and what is actually
 * measured at site." and "Ref is currently treated as Mark Type list. Its not like that. it should be controlled only
 * from lines screen. also it can be visible or invisible but can not be deleted."
 *
 * They square a face two different ways, so both are kept and one is picked per face in 1 · Lines' Size from row:
 * EDGES · LASER squares it from its four lines and the laser's room size (right when all four corners are in the
 * photo); REFERENCE ▭ squares it from a rectangle on that plane whose size is known -- a door 905 × 2053 -- (right when
 * a corner is hidden by furniture or cut off). The reference is NOT A MARK: it is never in 3 · List, the List tab or
 * the chips, it is picked only in 1 · Lines, and nothing deletes it -- every delete path answers [noDelete]. Its eye,
 * "Show on faces", hides its outline on the faces; hidden, it still squares the face.
 *
 * STORED where the prototype keeps it, the surface's `ref` -- {on, q: [[x, y] × 4] view px (bottom-left, bottom-right,
 * top-right, top-left), w, h mm, shown, locked} -- in [SurveyPrep.Surface.extra], which SurveyPrepFile already keeps
 * and writes back as it came; absent means none, so an older file is unchanged. The map is REPLACED on every change,
 * never changed in place (an undo copy may share it), and the keys this build does not read are kept.
 *
 * THE RISK THIS FILE GUARDS (PLAN.md slice 12: "high, quietly"): a phone that placed marks in one frame and wrote or
 * uploaded them in another would misplace every mark with no error at all. So there is ONE [SurveyPrep.frameOf] and ONE
 * [SurveyPrep.sizeOf], and the screen, the saved pictures and the upload all square a face through them.
 */
object SurveyRef {

    /** The surface key it is stored under. */
    const val KEY = "ref"
    /** A reference squares its face only with both sides at least this, mm (sp.js refOn). */
    const val MIN_MM = 50.0
    /** Cyan (sp.js RC). */
    const val COLOUR = 0x22d3ee
    /** A box's figure as it is typed: digits only, at most five (sp.js refin maxlength 5). */
    const val MAX_DIGITS = 5
    /** The face size measured through a reference is believed between these, mm (sp.js frameRef). */
    const val FACE_MIN = 100.0
    const val FACE_MAX = 40000.0
    /** A corner is grabbed within 20 dp (sp.js hitRef); a line end within 18 dp, a line's body within 20 dp. */
    const val CORNER_DP = 20.0
    const val END_DP = 18.0
    const val BODY_DP = 20.0
    /** The measured face differing from the laser's by more than this, mm, is said in amber (sp.js reftxt). */
    const val OFF_MM = 20.0

    // ------------------------------------------------------------ the words (sp.js, exactly; keyed in port 61c slice M3b)

    /** Every delete path, with no undo entry (sp.js refNoDelete). */
    fun noDelete(tx: Tx) = tx.sp_msg_reference_stays_hide_eye
    /** The eye's screen-reader label (sp.js aria-label). */
    fun eyeLabel(tx: Tx) = tx.sp_aria_show_faces
    fun edges(tx: Tx) = tx.sp_edges_laser
    fun reference(tx: Tx) = tx.sp_reference
    fun sizeFrom(tx: Tx) = tx.sp_size_from
    fun placeHint(tx: Tx) = tx.sp_drag_four_cyan_corners

    /** What the eye says (sp.js setRefShown) on the three-step route (port 63 slice I1a; DESIGN-imagemeter §11): on,
     *  "Reference shown on 2 · Mark and 3 · 360"; off, that the faces still square. It took the old `shownSaid`'s place
     *  in slice I1b, which deleted it with its key, sp.reference_shown_measure (it named 3 · Measure). The prototype's own
     *  sentence, sp.reference_shown_2_mark, stays in the tables with no phone reader. English first: its Marathi is
     *  pending (android/i18n/mr-pending.tsv). */
    fun shownOnRoute(tx: Tx, s: String, shown: Boolean) =
        if (shown) tx.sp_reference_shown_mark
        else tx.sp_reference_hidden_faces_still(Masters.surface(tx, SurveyPrep.NAME.getValue(s)).lowercase())

    /** What it is called: "Front wall reference" (the menu's head, a refusal). */
    fun name(tx: Tx, s: String) = tx.sp_x_reference(Masters.surface(tx, SurveyPrep.NAME.getValue(s)))

    /** A locked reference's corner dragged (sp.js hitLines): "Front wall reference is locked — unlock first" -- the
     *  prototype's own whole key, keyed with SurveyPrepEdit.refusal in port 61c slice M3a. */
    fun lockedSaid(tx: Tx, s: String) = tx.refuse_sp_x_reference_locked_unlock(Masters.surface(tx, SurveyPrep.NAME.getValue(s)))

    /** The long-press menu's head: "Front wall reference", "🔒 Front wall reference". */
    fun menuHeader(tx: Tx, s: String, locked: Boolean) = (if (locked) "🔒 " else "") + name(tx, s) // text:value the padlock glyph

    /** The menu on it: Lock (or Unlock) · Cancel -- no Delete, no Duplicate, no Lock all (ct52 X4). */
    fun menuItems(tx: Tx, locked: Boolean): List<Pair<String, String>> =
        listOf(SurveyPrepEdit.LOCK to if (locked) tx.common_unlock else tx.common_lock, SurveyPrepEdit.CANCEL to tx.common_cancel)

    /** Its padlock's screen-reader label: "Lock the front wall reference" -- sp.aria.lock_x / unlock_x over
     *  sp.the_x_reference, the card's own pairing (its where-note names it). */
    fun lockLabel(tx: Tx, s: String, locked: Boolean): String {
        val what = tx.sp_the_x_reference(Masters.surface(tx, SurveyPrep.NAME.getValue(s)).lowercase())
        return if (locked) tx.sp_aria_unlock_x(what) else tx.sp_aria_lock_x(what)
    }

    private fun fig(v: Double?): String = v?.let { if (it == Math.rint(it)) it.toLong().toString() else it.roundToInt().toString() } ?: "?" // text:value the unknown-size glyph

    /** Its label on the photo: "Ref 905 × 2053" / "संदर्भ 905 × 2053", "Ref ? × ?" before its size is typed (sp.js drawRef). */
    fun label(tx: Tx, r: Ref) = tx.sp_ref_x_x(fig(r.w), fig(r.h))

    /**
     * ITS LABEL IN THE PAINTER'S [mode] (the review of port 63 slice M3): on a SAVED PICTURE ([SurveyMeas.SAVED_MODE])
     * it never prints `?` -- Amit, 16 Nov 2026: "Measured figures only" -- so a reference whose size is not typed on
     * both sides is named by its plain label, "Reference ▭", with no size; one typed on both sides is [label]. Every
     * other mode (the editing photo, the 360) is [label], `?` and all: there the size can be typed.
     */
    fun label(tx: Tx, r: Ref, mode: String): String =
        if (mode == SurveyMeas.SAVED_MODE && (r.w == null || r.h == null)) reference(tx) else label(tx, r)

    /** The face tab's subtitle while it squares that face, 9 sp in cyan: "Ref 905 × 2053"; null otherwise. */
    fun tabText(tx: Tx, sf: SurveyPrep.Surface): String? = of(sf)?.takeIf { on(it) }?.let { label(tx, it) }

    // ------------------------------------------------------------ the record

    /** A face's reference as stored: [q] its corners in the face's view px (null until placed), [w] × [h] its size,
     *  mm (null until typed), [shown] its eye (absent is on), [locked] its padlock; [raw] the map as it came. */
    class Ref(val on: Boolean, val q: List<DoubleArray>?, val w: Double?, val h: Double?, val shown: Boolean,
              val locked: Boolean, val raw: Map<String, Any?>)

    private fun num(v: Any?): Double? = when (v) {
        is Number -> v.toDouble().takeIf { it.isFinite() }
        is String -> v.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
        else -> null
    }

    private fun flag(v: Any?): Boolean = v == true || (v is String && v.equals("true", ignoreCase = true))

    private fun quad(v: Any?): List<DoubleArray>? {
        val l = v as? List<*> ?: return null
        val out = l.map { p -> (p as? List<*>)?.takeIf { it.size == 2 }?.let { xy ->
            val x = num(xy[0]); val y = num(xy[1]); if (x != null && y != null) doubleArrayOf(x, y) else null } }
        return if (out.size == 4 && out.all { it != null }) out.map { it!! } else null
    }

    /** A surface's reference; null when it has none (or what is there is no object). */
    fun of(sf: SurveyPrep.Surface): Ref? {
        @Suppress("UNCHECKED_CAST")
        val m = (sf.extra[KEY] as? Map<*, *>)?.let { mm -> LinkedHashMap<String, Any?>().apply { for ((k, v) in mm) if (k is String) put(k, v) } }
            ?: return null
        return Ref(flag(m["on"]), quad(m["q"]), num(m["w"]), num(m["h"]), m["shown"] != false && m["shown"] != "false",
            flag(m["locked"]), m)
    }

    /** It squares its face: on, four corners, and both sides at least [MIN_MM] (sp.js refOn). */
    fun on(r: Ref?): Boolean = r != null && r.on && r.q != null && r.q.size == 4 &&
        (r.w ?: 0.0) >= MIN_MM && (r.h ?: 0.0) >= MIN_MM

    fun on(sf: SurveyPrep.Surface): Boolean = on(of(sf))

    /** Its corners are drawn and picked in 1 · Lines: on, and placed (sp.js drawRef / hitRef). */
    fun placed(r: Ref?): Boolean = r != null && r.on && r.q != null

    /** [sf]'s reference with [k] set to [v] -- a NEW map, the other keys kept as they came, in their order. A surface with
     *  none gets the prototype's {on: false, q: null, w: null, h: null} first (sp.js setRefMode). */
    private fun put(sf: SurveyPrep.Surface, vararg kv: Pair<String, Any?>) {
        val m = LinkedHashMap<String, Any?>()
        val old = sf.extra[KEY] as? Map<*, *>
        if (old == null) { m["on"] = false; m["q"] = null; m["w"] = null; m["h"] = null }
        else for ((k, v) in old) if (k is String) m[k] = v
        for ((k, v) in kv) m[k] = v
        sf.extra = SurveyPrep.withKey(sf.extra, KEY, m)
    }

    private fun qList(q: List<DoubleArray>) = q.map { listOf(it[0], it[1]) }

    /**
     * THE REFERENCE OF A FACE THAT CAME BACK FROM S5 ALREADY SQUARED (DESIGN-public-signin §26), as stored: the whole
     * picture -- [r] is where it lies in the face's view, left, top, right, bottom -- is [a] x [b] mm, as S5's record
     * says. It holds a size the laser's L, W and H do not give (the face was squared through a reference on the phone
     * that sent it). Hidden and locked: there is nothing on this picture for a hand to lay it on.
     */
    fun ofPicture(r: DoubleArray, a: Double, b: Double): Map<String, Any?> = linkedMapOf(
        "on" to true, "q" to listOf(listOf(r[0], r[3]), listOf(r[2], r[3]), listOf(r[2], r[1]), listOf(r[0], r[1])),
        "w" to a, "h" to b, "shown" to false, "locked" to true)

    // ------------------------------------------------------------ the frame

    private fun mul3(a: DoubleArray, b: DoubleArray): DoubleArray = DoubleArray(9) { k ->
        val i = k / 3; val j = k % 3
        a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j]
    }

    /**
     * THE FACE SQUARED FROM ITS REFERENCE (sp.js frameRef): Hr takes the reference's corners onto its w × h; the four
     * crossings of the face's lines go through Hr, then a rigid T turns them so the face's bottom-left is (0, 0) and its
     * bottom edge runs along x. A and B are the means of the opposite edges -- the face's size MEASURED through the
     * reference -- and m2p is the homography from those mm crossings back to the view, so no inverse is needed. Null
     * when the reference does not square ([on]), a crossing is missing, or the size is past [FACE_MIN]..[FACE_MAX].
     */
    fun frameFromReference(lines: Map<String, Array<DoubleArray>>, r: Ref?): SurveyPrep.Frame? {
        if (!on(r)) return null
        val ref = r!!; val w = ref.w!!; val h = ref.h!!
        val q0 = listOf(SurveyPrep.cross(lines.getValue("bottom"), lines.getValue("left")),
            SurveyPrep.cross(lines.getValue("bottom"), lines.getValue("right")),
            SurveyPrep.cross(lines.getValue("top"), lines.getValue("right")),
            SurveyPrep.cross(lines.getValue("top"), lines.getValue("left")))
        if (q0.any { it == null }) return null
        val q = q0.map { it!! }
        val hr = SurveyPrep.homography(ref.q!!, listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(w, 0.0), doubleArrayOf(w, h), doubleArrayOf(0.0, h)))
            ?: return null
        val m = q.map { SurveyPrep.apply(hr, it) }
        if (!m.all { it[0].isFinite() && it[1].isFinite() }) return null
        val dx = m[1][0] - m[0][0]; val dy = m[1][1] - m[0][1]
        val len = hypot(dx, dy).takeIf { it > 0 } ?: 1.0
        val u = doubleArrayOf(dx / len, dy / len); val v = doubleArrayOf(-u[1], u[0])
        val t = doubleArrayOf(u[0], u[1], -(u[0] * m[0][0] + u[1] * m[0][1]),
            v[0], v[1], -(v[0] * m[0][0] + v[1] * m[0][1]), 0.0, 0.0, 1.0)
        val p2m = mul3(t, hr)
        val mm = q.map { SurveyPrep.apply(p2m, it) }
        fun d(a: DoubleArray, b: DoubleArray) = hypot(a[0] - b[0], a[1] - b[1])
        val a = (d(mm[0], mm[1]) + d(mm[3], mm[2])) / 2; val b = (d(mm[0], mm[3]) + d(mm[1], mm[2])) / 2
        if (!(a > FACE_MIN && b > FACE_MIN && a < FACE_MAX && b < FACE_MAX)) return null
        // THE SAME WAY ROUND AS THE FACE (slice 12 review): a quad whose corners were dragged out of order -- top swapped
        // with bottom, left with right, or crossed into a bow-tie -- would square the face mirrored, its crossings at
        // negative y, and every picture would sample the floor below the wall with no error. So the reference must be
        // convex, wound the same way as the face's crossings in the view, and the mm crossings must come out positive;
        // else null, and the face is squared by its edges and the laser as if it had none
        if (!convex(ref.q) || area(ref.q) * area(q) <= 0 || area(mm) <= 0) return null
        val m2p = SurveyPrep.homography(mm, q) ?: return null
        return SurveyPrep.Frame(q, a, b, p2m, m2p, key(ref), mm)
    }

    /** Shoelace signed area of a quad (its sign is its winding). */
    fun area(q: List<DoubleArray>): Double {
        var s = 0.0
        for (i in q.indices) { val p = q[i]; val n = q[(i + 1) % q.size]; s += p[0] * n[1] - n[0] * p[1] }
        return s / 2
    }

    /** Every turn of the quad the same way, none flat: convex, and not crossed into a bow-tie. */
    fun convex(q: List<DoubleArray>): Boolean {
        if (q.size != 4) return false
        var sign = 0.0
        for (i in 0 until 4) {
            val a = q[i]; val b = q[(i + 1) % 4]; val c = q[(i + 2) % 4]
            val z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0])
            if (z == 0.0 || !z.isFinite()) return false
            if (sign == 0.0) sign = z else if (z * sign < 0) return false
        }
        return true
    }

    /** What makes a reference frame different from another with the same crossings and size: its w × h and corners. */
    fun key(r: Ref): String = "${r.w}x${r.h}:" + r.q!!.joinToString(";") { "%.3f,%.3f".format(java.util.Locale.ROOT, it[0], it[1]) }

    /**
     * WHERE A NEW REFERENCE IS PLACED (sp.js setRefMode): with the face's EDGES · LASER frame, the rectangle 35-65 % across
     * and 30-70 % up the face in mm, through that frame into the view; without one, 38-62 % of the view each way.
     * Bottom-left, bottom-right, top-right, top-left.
     */
    fun refDefaultQuad(s: String, laserFrame: SurveyPrep.Frame?): List<DoubleArray> {
        if (laserFrame != null) return listOf(.35 to .3, .65 to .3, .65 to .7, .35 to .7).map { (fx, fy) ->
            SurveyPrep.apply(laserFrame.m2p, doubleArrayOf(laserFrame.a * fx, laserFrame.b * fy)) }
        val d = SurveyPrep.dimOf(s); val w = d[0].toDouble(); val h = d[1].toDouble()
        return listOf(doubleArrayOf(w * .38, h * .62), doubleArrayOf(w * .62, h * .62), doubleArrayOf(w * .62, h * .38), doubleArrayOf(w * .38, h * .38))
    }

    // ------------------------------------------------------------ changes (each the caller's one undo step)

    /**
     * THE SIZE FROM ROW (sp.js setRefMode): Reference ▭ ([on] true) the first time places [refDefaultQuad]; Edges · laser
     * keeps the corners, the size and the eye stored, so Reference ▭ again brings them back as they were. False: nothing
     * to change (already so, or Edges · laser on a face with no reference) -- the caller takes no undo step.
     */
    fun setMode(sf: SurveyPrep.Surface, s: String, on: Boolean, laserFrame: SurveyPrep.Frame?): Boolean {
        val r = of(sf)
        if (r == null && !on) return false
        if (r != null && r.on == on && (!on || r.q != null)) return false
        if (on && r?.q == null) put(sf, "q" to qList(refDefaultQuad(s, laserFrame)), "on" to true)
        else put(sf, "on" to on)
        return true
    }

    /** [setMode] on face [s] of [prep] at the laser size [l] x [w] x [h]: the laser frame a first Reference ▭ is placed
     *  through is found HERE, so the app never squares a face by anything but SurveyPrep.frameOf / sizeOf. */
    fun setMode(prep: SurveyPrep.Prep, s: String, on: Boolean, l: Double, w: Double, h: Double): Boolean =
        setMode(prep.surface(s), s, on, SurveyPrep.laserFrame(s, prep, l, w, h))

    /** A W or H box set (sp.js setRefDim): [k] "w" or "h"; a figure over 0 is kept rounded to the mm, else none (null).
     *  False: no reference, or nothing changes -- no undo step. NEVER a reading: prep.actual is not touched. */
    fun setDim(sf: SurveyPrep.Surface, k: String, v: Double?): Boolean {
        val r = of(sf) ?: return false
        if (k != "w" && k != "h") return false
        val n: Double? = v?.takeIf { it > 0 && it.isFinite() }?.let { Math.round(it).toDouble() }
        val cur = if (k == "w") r.w else r.h
        if (cur == n) return false
        put(sf, k to n)
        return true
    }

    /** What a box's text becomes as it is typed: digits only, at most [MAX_DIGITS]. */
    fun boxText(t: String): String = t.filter { it in '0'..'9' }.take(MAX_DIGITS)

    /** The figure a box's [text] commits, against what is stored ([cur]): null when nothing changes (sp.js fires `change`
     *  only on a change); else a holder with the new figure, null inside when the box was emptied. */
    class Typed(val value: Double?)

    fun typed(cur: Double?, text: String): Typed? {
        val n = text.toIntOrNull()?.takeIf { it > 0 }?.toDouble()
        val c = cur?.let { Math.round(it).toDouble() }
        return if (n == c) null else Typed(n)
    }

    /** The eye (sp.js setRefShown): [on] null toggles. The new state; null when there is no reference (no undo step). */
    fun setShown(sf: SurveyPrep.Surface, on: Boolean?): Boolean? {
        val r = of(sf) ?: return null
        val v = on ?: !r.shown
        if (v != r.shown) put(sf, "shown" to v)
        return v
    }

    /** Its padlock (sp.js setLock 'ref:'): [on] null toggles. The new state; null when there is none. */
    fun setLocked(sf: SurveyPrep.Surface, on: Boolean?): Boolean? {
        val r = of(sf) ?: return null
        val v = on ?: !r.locked
        if (v != r.locked) put(sf, "locked" to v)
        return v
    }

    /** Corner [i] dragged to ([x], [y]) view px (sp.js hitRef's move); false when locked or not placed. */
    fun moveCorner(sf: SurveyPrep.Surface, i: Int, x: Double, y: Double): Boolean {
        val r = of(sf) ?: return false
        val q = r.q ?: return false
        if (r.locked || i !in 0..3) return false
        put(sf, "q" to qList(q.mapIndexed { j, p -> if (j == i) doubleArrayOf(x, y) else p }))
        return true
    }

    // ------------------------------------------------------------ its id: picked, never an item

    /** The id the selection and the long-press menu hold it by (sp.js refId): "ref:front". */
    fun id(s: String) = "$KEY:$s"
    fun isId(id: String?) = id != null && id.startsWith("$KEY:") && id.removePrefix("$KEY:") in SurveyPrep.SURFACES
    fun surfaceOf(id: String): String? = id.takeIf { isId(it) }?.removePrefix("$KEY:")

    /** The reference [id] names, while it is on and placed (sp.js itemById: a reference turned off is no item). */
    fun byId(p: SurveyPrep.Prep, id: String?): Pair<String, Ref>? {
        val s = id?.let { surfaceOf(it) } ?: return null
        val r = p.surfaces[s]?.let { of(it) } ?: return null
        return if (placed(r)) s to r else null
    }

    // ------------------------------------------------------------ on the faces

    /** Its corners in the face's mm through [f] -- what 2 · Mark, 3 · List and the saved pictures draw (sp.js drawRefSq):
     *  only while it is on, placed and SHOWN; null otherwise, or without a frame. */
    fun faceQuad(sf: SurveyPrep.Surface, f: SurveyPrep.Frame?): List<DoubleArray>? {
        val r = of(sf) ?: return null
        if (!placed(r) || !r.shown || f == null) return null
        return r.q!!.map { SurveyPrep.apply(f.p2m, it) }
    }

    /**
     * The line under the W × H boxes (sp.js reftxt): with the face squared from the reference, "Measured W 2678 × H 2677
     * · laser 2678 × 2677" and " ✓", or " · differs by +12 / −30 mm" in amber past [OFF_MM]; else the placing hint.
     * [laser] the face's laser size. Second: amber.
     */
    fun refText(tx: Tx, s: String, f: SurveyPrep.Frame?, laser: DoubleArray): Pair<String, Boolean> {
        if (f == null || f.ref == null) return placeHint(tx) to false
        val t = SurveyPrep.sizeTag(s)
        // no laser size to hold it against (a single photo has no room size, DESIGN-imagemeter §35): the measured half
        // alone, no tick and no amber -- and no roundToInt() on a NaN, which throws
        if (!laser[0].isFinite() || !laser[1].isFinite())
            return (tx.common_measured + " " + t.first + " " + f.a.roundToInt() + " × " + t.second + " " + f.b.roundToInt()) to false
        val dA = f.a - laser[0]; val dB = f.b - laser[1]
        val off = abs(dA) > OFF_MM || abs(dB) > OFF_MM
        fun sgn(d: Double): String { val r = d.roundToInt(); return (if (r > 0) "+" else if (r < 0) "−" else "±") + abs(r) } // text:value sign glyphs on a figure
        return (tx.sp_measured_x_x_x(ta = t.first, A = f.a.roundToInt().toString(), tb = t.second, B = f.b.roundToInt().toString(),
            LS0 = laser[0].roundToInt().toString(), LS1 = laser[1].roundToInt().toString()) +
            (if (off) tx.sp_differs_x_x_mm(sgn(dA), sgn(dB)) else " ✓")) to off // text:value the agreement glyph
    }

    /** [refText] for face [s] of [prep] at the laser size [l] x [w] x [h] (what 1 · Lines shows under the boxes). */
    fun refText(tx: Tx, s: String, prep: SurveyPrep.Prep, l: Double, w: Double, h: Double): Pair<String, Boolean> {
        val sf = prep.surfaces[s] ?: return placeHint(tx) to false
        return refText(tx, s, frameFromReference(sf.lines, of(sf)), SurveyPrep.size(s, l, w, h))
    }

    // ------------------------------------------------------------ the D2 into a reference box

    /**
     * A REFERENCE BOX'S D2 THAT IS OUT (slice 12 review): face [s], box [k] ("w" / "h"), fired at [at] ms. [left]: the
     * box was left -- a face or step change, Size from switched, an undo -- before its reading came. Where a reading goes
     * is decided by this when it ARRIVES, so a reading aimed at a reference box never lands as a mark's reading.
     */
    data class Shot(val s: String, val k: String, val at: Long, val left: Boolean = false)

    /** How long, ms, a reading after a reference box's D2 is still that shot's once its box is left (a DISTO answers in
     *  about a second). */
    const val SHOT_MS = 5000L

    /** A reference box's D2 pressed: the next reading is that box's. */
    fun arm(s: String, k: String, now: Long) = Shot(s, k, now)

    /** The box shows armed (gold): its shot is out and the box is still in front of the finger. */
    fun armed(shot: Shot?, s: String, k: String) = shot != null && !shot.left && shot.s == s && shot.k == k

    /** The box was left (a face or step change, Size from switched, an undo): the shot is kept, not armed, so a reading
     *  that was already on its way is set aside, never taken as a mark's. */
    fun leave(shot: Shot?): Shot? = shot?.copy(left = true)

    /** Where a reading goes. */
    sealed class Route {
        /** Into reference box [k] of face [s]: its W or H, never a reading key. */
        class Ref(val s: String, val k: String) : Route()
        /** Set aside: the caller says [leftSaid] of [mm]. */
        class Drop(val mm: Int) : Route()
        /** As if no reference box were armed: the active measurement's, or "tap a measurement first". */
        object Normal : Route()
    }

    /** What a set-aside reading says (rendered at say() time with the live tx, port 61c slice M3b). */
    fun leftSaid(tx: Tx, mm: Int) = tx.sp_msg_d2_x_ref_left(mm.toString())

    /**
     * A reading of [mm] arriving at [now] with [shot] out: into its box while that box is in front and its face still has
     * a placed reference; set aside, said, when the box was left within [SHOT_MS] of the shot; otherwise [Route.Normal]
     * -- a stale shot, or a reference undone away, never takes it. The caller clears the shot whatever comes back.
     */
    fun route(shot: Shot?, prep: SurveyPrep.Prep, mm: Int, now: Long): Route {
        if (shot == null) return Route.Normal
        if (shot.left) return if (now - shot.at in 0..SHOT_MS) Route.Drop(mm) else Route.Normal
        val r = prep.surfaces[shot.s]?.let { of(it) }
        return if (placed(r) && (shot.k == "w" || shot.k == "h")) Route.Ref(shot.s, shot.k) else Route.Normal
    }

    // ------------------------------------------------------------ 1 · Lines: what a finger takes

    /** Point in a polygon (sp.js inQuad), even-odd. */
    fun inside(x: Double, y: Double, q: List<DoubleArray>): Boolean {
        var c = false; var j = q.size - 1
        for (i in q.indices) {
            val xi = q[i][0]; val yi = q[i][1]; val xj = q[j][0]; val yj = q[j][1]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) c = !c
            j = i
        }
        return c
    }

    /** What a finger down on 1 · Lines takes. */
    sealed class LinesHit {
        /** Corner [i] of the (unlocked) reference: it moves. */
        class Corner(val i: Int) : LinesHit()
        /** A corner of the LOCKED reference: it is picked, nothing moves, and a drag says [lockedSaid]. */
        object RefLocked : LinesHit()
        /** End [j] of line [slot] (its grip). */
        class End(val slot: String, val j: Int) : LinesHit()
        /** Line [slot]'s body. */
        class Body(val slot: String) : LinesHit()
        /** The lines are locked and the finger is on one: said, nothing picked (a drag pans). */
        object LinesLocked : LinesHit()
        /** Inside the reference: it is picked, nothing grabbed (a drag pans). */
        object Inside : LinesHit()
    }

    /**
     * THE HIT ORDER ON 1 · LINES (sp.js hitLines), canvas px: the reference's corner within [CORNER_DP] (the nearest);
     * a LOCKED reference's corner; a line's end within [END_DP] (the nearest); with the lines locked, a finger on an end
     * or within [BODY_DP] of a line is refused -- else inside the reference picks it; a line's body within [BODY_DP]
     * (the nearest); inside the reference. [corners]: the reference's corners on the canvas while it is on and placed,
     * else null; [ends] every line's two ends on the canvas; [bodyDist] a line's distance from the finger, canvas px;
     * [insideRef] the finger is inside the reference; [dp] px per dp. Null: nothing -- the press pans.
     */
    fun linesHit(corners: List<DoubleArray>?, refLocked: Boolean, ends: Map<String, List<DoubleArray>>,
                 bodyDist: (String) -> Double, insideRef: Boolean, linesLocked: Boolean,
                 x: Double, y: Double, dp: Double): LinesHit? {
        if (corners != null) {
            val near = corners.indices.map { it to hypot(corners[it][0] - x, corners[it][1] - y) }
                .filter { it.second < CORNER_DP * dp }.minByOrNull { it.second }
            if (near != null) return if (refLocked) LinesHit.RefLocked else LinesHit.Corner(near.first)
        }
        var best: Triple<String, Int, Double>? = null
        for (slot in SurveyPrep.SLOTS) ends[slot]?.forEachIndexed { j, p ->
            val d = hypot(p[0] - x, p[1] - y)
            if (d < END_DP * dp && (best == null || d < best!!.third)) best = Triple(slot, j, d)
        }
        val inRef = corners != null && insideRef
        if (linesLocked) {
            val onLine = best != null || SurveyPrep.SLOTS.any { bodyDist(it) < BODY_DP * dp }
            return if (onLine) LinesHit.LinesLocked else if (inRef) LinesHit.Inside else null
        }
        best?.let { return LinesHit.End(it.first, it.second) }
        val body = SurveyPrep.SLOTS.map { it to bodyDist(it) }.filter { it.second < BODY_DP * dp }.minByOrNull { it.second }
        if (body != null) return LinesHit.Body(body.first)
        return if (inRef) LinesHit.Inside else null
    }
}

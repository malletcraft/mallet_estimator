package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * SURVEY PREP: bound each surface, square it to size, mark what is on it.
 * The maths of the room-setup screen as Amit approved it in mock-up v33
 * (2026-10-10), replacing the four-floor-corners-and-a-ceiling-line flow.
 *
 * SIX SURFACES, EACH ON ITS OWN (Amit, 2026-10-10: "keeping relation of each
 * foto ... shared among foto is making things complicated"). Front, right,
 * back and left are level 120-degree views along yaw 0 / 90 / 180 / 270; the
 * floor looks straight down and the ceiling straight up, both 150 degrees
 * square with the FRONT wall at the top and the LEFT wall on the left.
 * Nothing on one surface moves anything on another.
 *
 *  1 Lines -- four boundary lines per surface. Where they cross are the
 *    surface's corners, and a surface is a plane, so those four points and
 *    the laser size (walls: W or L across, H up; floor and ceiling: W by L)
 *    fix a homography between photo pixels and millimetres exactly.
 *  2 Mark -- the surface squared to size, and axis-aligned boxes on it in mm,
 *    each with its own short list of measurements for the site engineer.
 *
 * Millimetres on a surface: x from its left edge, y UP from its bottom edge
 * (walls: the floor line; floor and ceiling: the back edge). The laser L, W
 * and H come from the room capture, and can be changed on the screen (v51).
 *
 * Frame: Panorama's -- x right, y up, z forward (the front wall). Pure JVM,
 * so all of it is tested in this module; the screen only draws and listens.
 */
object SurveyPrep {

    val SURFACES = listOf("front", "right", "back", "left", "floor", "ceil")
    /** A surface's name and its tab's short name: identity values (the export labels, the salvage notes, the keys of
     *  every reading), shown through [Masters.surface] and [Masters.surface_tab] (port 61c slice M3a). */
    val NAME = mapOf("front" to "Front wall", "right" to "Right wall", "back" to "Back wall", // text:value identity, shown through Masters.surface
        "left" to "Left wall", "floor" to "Floor", "ceil" to "Ceiling") // text:value identity, shown through Masters.surface
    val TAB = mapOf("front" to "Front", "right" to "Right", "back" to "Back", // text:value identity, shown through Masters.surface_tab
        "left" to "Left", "floor" to "Floor", "ceil" to "Ceiling") // text:value identity, shown through Masters.surface_tab
    /** The first letter of every mark's code: G for the floor (ground). */
    val CODE = mapOf("front" to "F", "right" to "R", "back" to "B", "left" to "L", "floor" to "G", "ceil" to "C")

    fun isPlan(s: String) = s == "floor" || s == "ceil"

    /** Panorama's face name for a surface, which is what files are labelled by. */
    fun panoFace(s: String) = when (s) { "floor" -> "down"; "ceil" -> "up"; else -> s }

    /** The four boundary lines of every surface. */
    val SLOTS = listOf("bottom", "top", "left", "right")

    /** A boundary line's name in the language (edge.*): a plan's four edges, a wall's floor and ceiling lines and its
     *  two corners (port 61c slice M3a). */
    fun lineName(tx: Tx, s: String, slot: String): String = when (slot) {
        "bottom" -> if (isPlan(s)) tx.edge_back_edge else tx.edge_floor_line
        "top" -> if (isPlan(s)) tx.edge_front_edge else tx.edge_ceiling_line
        "left" -> if (isPlan(s)) tx.edge_left_edge else tx.edge_left_corner
        "right" -> if (isPlan(s)) tx.edge_right_edge else tx.edge_right_corner
        else -> slot
    }

    /** The two lines each line crosses: its corners are there. */
    val CROSSES = mapOf("bottom" to listOf("left", "right"), "top" to listOf("left", "right"),
        "left" to listOf("bottom", "top"), "right" to listOf("bottom", "top"))

    /** A site reading within this of the photo estimate, mm, is shown green. */
    const val TOL = 20.0
    /** Within this of a boundary, mm, a DRAGGED mark snaps onto it. */
    const val SNAP = 25.0
    /** The smallest a mark may be resized to, mm. */
    const val MIN_SIZE = 20.0
    /** An offset under this, mm, is a mark touching that side: nothing to measure. */
    const val ZERO = 1.0
    /** The keys of the position offsets, which drop out when a mark touches. */
    val OFFS = setOf("l", "r", "s", "t", "f", "k")

    // -------------------------------------------------------------- the views

    /** A wall view: 960 x 800, 120 degrees across, level. */
    const val VW = 960
    const val VH = 800
    val TH: Double = tan(PI / 3)
    val TV: Double = TH * VH / VW
    /** Floor and ceiling: 960 square, 150 degrees across. */
    const val PS = 960
    val PT: Double = tan(Math.toRadians(75.0))
    val YAW = mapOf("front" to 0.0, "right" to 90.0, "back" to 180.0, "left" to 270.0)

    /** Width and height of a surface's view, px. */
    fun dimOf(s: String): IntArray = if (isPlan(s)) intArrayOf(PS, PS) else intArrayOf(VW, VH)

    /** The direction through a view pixel (continuous px, 0..width). */
    fun ray(s: String, px: Double, py: Double): DoubleArray {
        if (isPlan(s)) {
            val a = (2 * px / PS - 1) * PT; val b = (1 - 2 * py / PS) * PT
            return doubleArrayOf(a, if (s == "ceil") 1.0 else -1.0, b)
        }
        val p = Math.toRadians(YAW.getValue(s))
        val fx = sin(p); val fz = cos(p); val rx = cos(p); val rz = -sin(p)
        val u = (2 * px / VW - 1) * TH; val v = (1 - 2 * py / VH) * TV
        return doubleArrayOf(fx + u * rx, v, fz + u * rz)
    }

    /** A point (any scale, camera at the origin) to its view pixel; null when behind. */
    fun proj(s: String, x: Double, y: Double, z: Double): DoubleArray? {
        if (isPlan(s)) {
            val k = abs(y); if (k < 1e-6) return null
            return doubleArrayOf((x / k / PT + 1) / 2 * PS, (1 - z / k / PT) / 2 * PS)
        }
        val p = Math.toRadians(YAW.getValue(s))
        val fx = sin(p); val fz = cos(p); val rx = cos(p); val rz = -sin(p)
        val d = x * fx + z * fz
        if (d < 1e-3) return null
        return doubleArrayOf(((x * rx + z * rz) / d / TH + 1) / 2 * VW, (1 - y / d / TV) / 2 * VH)
    }

    /** A surface's BARE view, 0..width x 0..height, cut from the 360 at pixel centres. The screen shows the extended
     *  cut instead ([cutView] over [baseExt] / [needExt]), which holds exactly these pixels at its offset. */
    fun cutView(pano: Panorama.Image, s: String): Panorama.Image {
        val (w, h) = dimOf(s).let { it[0] to it[1] }
        val out = IntArray(w * h)
        val flat = flatOf(pano, s)
        for (y in 0 until h) for (x in 0 until w) {
            out[y * w + x] = if (flat != null) flat.at(x + 0.5, y + 0.5) else WallCorners.sample(pano, ray(s, x + 0.5, y + 0.5))
        }
        return Panorama.Image(w, h, out)
    }

    // ------------------------------------- A SINGLE PHOTO (16 Dec 2026; DESIGN-imagemeter §35)
    // Amit, 16 Dec 2026: "single picture markable should be no different than the face fotos from 360". A single captured
    // photo is ONE surface, kept under the token `front` (so every mark code, its letter F and a wall's keys work as
    // they are) and sent to S5 as `photo` (AsIsPath.photoPrep). It is a FLAT picture: where a 360 is read by direction,
    // the photo is laid WHOLE into the wall view, centred, one scale both ways, and whatever is beside it is black.

    /** Where a flat picture of [w] x [h] lies in the view of [s] -- a single photo's is the wall view -- in view px: left, top, right, bottom. */
    fun photoRect(w: Double, h: Double, s: String = PHOTO_SURFACE): DoubleArray {
        val vw = dimOf(s)[0].toDouble()
        val vh = dimOf(s)[1].toDouble()
        val k = fitScale(vw, vh, w, h)
        val x0 = (vw - w * k) / 2
        val y0 = (vh - h * k) / 2
        return doubleArrayOf(x0, y0, x0 + w * k, y0 + h * k)
    }

    fun photoRect(w: Int, h: Int): DoubleArray = photoRect(w.toDouble(), h.toDouble())

    /** What a surface of [pano] is read from when it is no sphere: the single photo, or the picture S5 gave back for [s]
     *  (Panorama.Image.faces) -- one black pixel where it gave none. Null: a 360, read by direction. */
    private fun flatOf(pano: Panorama.Image, s: String): Flat? = when {
        pano.faces != null -> Flat(pano.faces[s] ?: Panorama.Image(1, 1, IntArray(1)), s)
        pano.flat -> Flat(pano, PHOTO_SURFACE)
        else -> null
    }

    /** A flat picture read at a point of the view of [s]: bilinear, the edge pixel held at the edge, black beside it. */
    private class Flat(val p: Panorama.Image, s: String) {
        private val r = photoRect(p.width.toDouble(), p.height.toDouble(), s)
        private val k = (r[2] - r[0]) / p.width
        fun at(px: Double, py: Double): Int {
            if (px < r[0] || py < r[1] || px >= r[2] || py >= r[3]) return 0
            val x = ((px - r[0]) / k - 0.5).coerceIn(0.0, p.width - 1.0)
            val y = ((py - r[1]) / k - 0.5).coerceIn(0.0, p.height - 1.0)
            val xa = Math.floor(x).toInt()
            val ya = Math.floor(y).toInt()
            val xb = minOf(xa + 1, p.width - 1)
            val yb = minOf(ya + 1, p.height - 1)
            val fx = x - xa
            val fy = y - ya
            val p00 = p.pixels[ya * p.width + xa]
            val p10 = p.pixels[ya * p.width + xb]
            val p01 = p.pixels[yb * p.width + xa]
            val p11 = p.pixels[yb * p.width + xb]
            var packed = 0
            for (shift in intArrayOf(16, 8, 0)) {
                val v = (p00 ushr shift and 0xFF) * (1 - fx) * (1 - fy) + (p10 ushr shift and 0xFF) * fx * (1 - fy) +
                    (p01 ushr shift and 0xFF) * (1 - fx) * fy + (p11 ushr shift and 0xFF) * fx * fy
                packed = packed or ((v + 0.5).toInt().coerceIn(0, 255) shl shift)
            }
            return packed
        }
    }

    /** The key, in a prep's own top level, that says the prep is a single photo's: one surface, [PHOTO_SURFACE]. */
    const val KEY_PHOTO = "photo" // text:value a key of the prep file, never shown
    /** The token a single photo's one surface is kept under on the phone; S5 is sent `photo` (AsIsPath.PHOTO). */
    const val PHOTO_SURFACE = "front" // text:value identity, a surface token
    /** The longer side of a single photo's frame, in the frame's own units -- NOT a measure of anything ([photoSize]). */
    const val PHOTO_LONG = 3000.0

    /** Is this prep a single photo's? (the marker rides in [Prep.extra], so it survives a copy, a save and a reopen) */
    fun isPhoto(prep: Prep): Boolean = prep.extra[KEY_PHOTO] == true

    /**
     * A single photo's first prep: the six surfaces of [fresh] -- five of them never shown, never set, never sent -- with
     * the ONE surface's four lines lying 10 % inside the photo as it lies in the view, none of them set, and the marker.
     * [inset] is that 10 % -- a photo pack's picture (RoomPack, 20 Dec 2026) is a squared face with its own margin, so
     * its lines lie where the face's corners are in the picture, not 10 % in.
     */
    fun freshPhoto(w: Int, h: Int, inset: Double = 0.1): Prep {
        val base = fresh(Double.NaN, Double.NaN, Double.NaN)
        val r = photoRect(w, h)
        val dx = (r[2] - r[0]) * inset
        val dy = (r[3] - r[1]) * inset
        base.surface(PHOTO_SURFACE).lines.putAll(edgeLines(doubleArrayOf(r[0] + dx, r[1] + dy, r[2] - dx, r[3] - dy)))
        return Prep(base.surfaces, base.actual, mapOf(KEY_PHOTO to true))
    }

    /** The four lines along the edges of [r] (left, top, right, bottom, view px), each held by two points inside its edge. */
    fun edgeLines(r: DoubleArray): Map<String, Array<DoubleArray>> {
        val x0 = r[0]; val y0 = r[1]; val x1 = r[2]; val y1 = r[3]
        fun at(ax: Double, ay: Double, bx: Double, by: Double, t: Double) = doubleArrayOf(ax + (bx - ax) * t, ay + (by - ay) * t)
        return mapOf(
            "bottom" to arrayOf(at(x0, y1, x1, y1, .25), at(x0, y1, x1, y1, .75)),
            "top" to arrayOf(at(x0, y0, x1, y0, .25), at(x0, y0, x1, y0, .75)),
            "left" to arrayOf(at(x0, y1, x0, y0, .3), at(x0, y1, x0, y0, .7)),
            "right" to arrayOf(at(x1, y1, x1, y0, .3), at(x1, y1, x1, y0, .7)),
        )
    }

    /**
     * THE FRAME OF A SINGLE PHOTO HAS NO MEASURE: nobody typed a room size for it and none is invented. Its a x b is read
     * from the four lines ALONE -- the longer side of what they enclose is [PHOTO_LONG], the other in proportion, never
     * under [SIZE_MIN], whole numbers -- so that a mark has a place on it. It is a place and never a figure: nothing
     * prints it (S5: "`a` and `b` need NOT be mm ... for S5 prints no figure worked out from them").
     */
    fun photoSize(lines: Map<String, Array<DoubleArray>>): DoubleArray {
        val b = lines["bottom"]; val t = lines["top"]; val l = lines["left"]; val r = lines["right"]
        val bl = if (b != null && l != null) cross(b, l) else null
        val br = if (b != null && r != null) cross(b, r) else null
        val tr = if (t != null && r != null) cross(t, r) else null
        val tl = if (t != null && l != null) cross(t, l) else null
        if (bl == null || br == null || tr == null || tl == null) return doubleArrayOf(PHOTO_LONG, PHOTO_LONG)
        fun len(p: DoubleArray, q: DoubleArray) = Math.hypot(q[0] - p[0], q[1] - p[1])
        val across = (len(bl, br) + len(tl, tr)) / 2
        val up = (len(bl, tl) + len(br, tr)) / 2
        if (!(across > 0) || !(up > 0)) return doubleArrayOf(PHOTO_LONG, PHOTO_LONG)
        val short = maxOf(SIZE_MIN, Math.rint(PHOTO_LONG * minOf(across, up) / maxOf(across, up)))
        return if (across >= up) doubleArrayOf(PHOTO_LONG, short) else doubleArrayOf(short, PHOTO_LONG)
    }

    /**
     * Is [s] a single photo's surface squared in the frame WITHOUT A MEASURE ([photoSize])? Then nothing may print its
     * a x b, nor a scale read off it -- no caption, no heading, no scale bar (the owner, 16 Nov 2026: "No foto
     * estimation at all"). A reference rectangle somebody measured squares it in true mm ([frameOf]), and it is nominal
     * no more.
     */
    fun photoNominal(prep: Prep, s: String): Boolean {
        if (s != PHOTO_SURFACE || !isPhoto(prep)) return false
        val sf = prep.surfaces[s] ?: return true
        return SurveyRef.frameFromReference(sf.lines, SurveyRef.of(sf)) == null
    }

    /**
     * WHAT A SINGLE PHOTO'S ONE SURFACE IS CALLED where a face says "Front wall" or "Front": "Photo", in [tx]. Null for
     * every other surface and every other prep -- the caller then says the face's own name, as it always did.
     */
    fun photoName(tx: Tx, prep: Prep, s: String): String? = if (s == PHOTO_SURFACE && isPhoto(prep)) tx.common_photo_2 else null

    // ------------------------------------- THE EXTENDED CUT (sp.js 60-97, v41 / v43)

    /*
     * A WALL'S VIEW REACHES ITS CORNERS (Amit, 11 Oct 2026: "right side of wall is cropped. i cant see both right side
     * corners." and "right side corners not visible in foto"; again on 19 Oct on the htu Living Room right face). A
     * wall's view is a flat picture looking straight at it, and its sideways reach is an ANGLE: the bare 960 x 800 view
     * stops 60 degrees off centre, so a corner the camera stood near (the htu Right wall's sits past 60) was simply not
     * in the picture. As the prototype does, every surface is cut with a 30 % border of the SAME projection all round,
     * and a wall is cut as wide as its own lines need: 15 degrees beyond the furthest of them, rounded out to 5, at
     * least 70 and at most 84 degrees each side. The coordinates do not change -- (0, 0) is still the 960 x 800 view's
     * corner, and a point keeps its 360 direction -- so saved lines load exactly where they were; the picture is
     * simply drawn [Cut.ox], [Cut.oy] up and left of it.
     */

    /** The narrowest cut a wall takes each side, degrees off its centre (sp.js AMIN). */
    const val AMIN = 70.0
    /** The widest (sp.js AMAX): as far as a wall's view is ever cut, or panned, or squared. */
    const val AMAX = 84.0
    /** How far beyond the outermost line point a wall is cut (sp.js ABEYOND). */
    const val ABEYOND = 15.0
    /** How far beyond the outermost line point a wall's fit reaches (sp.js fitRectFor's 12). */
    const val AFIT = 12.0
    /** The 30 % border every cut starts with, of each side (sp.js needExt / cutView). */
    const val BORDER = 0.3

    /** View x of a horizontal angle [a] degrees off a wall's centre (sp.js xAt). */
    fun xAt(a: Double): Double = VW / 2.0 * (1 + tan(Math.toRadians(a)) / TH)

    /** The horizontal angle, degrees off a wall's centre, of view x [x] (sp.js aAt). */
    fun aAt(x: Double): Double = Math.toDegrees(atan((2 * x / VW - 1) * TH))

    /** As far as a surface's view coordinates reach (sp.js lim): a plan's 30 % border, a wall's ±[AMAX] across and 30 %
     *  up and down -- x0, y0, x1, y1. Where a line's junction counts as in view, and what a squared face is drawn from. */
    fun lim(s: String): DoubleArray {
        val d = dimOf(s); val w0 = d[0].toDouble(); val h0 = d[1].toDouble()
        return if (isPlan(s)) doubleArrayOf(-BORDER * w0, -BORDER * h0, (1 + BORDER) * w0, (1 + BORDER) * h0)
               else doubleArrayOf(xAt(-AMAX), -BORDER * h0, xAt(AMAX), (1 + BORDER) * h0)
    }

    /** The cut every surface starts with (sp.js cutView's default): its view and a 30 % border all round, view px,
     *  x0, y0, x1, y1. */
    fun baseExt(s: String): IntArray {
        val d = dimOf(s); val ox = (d[0] * BORDER).roundToInt(); val oy = (d[1] * BORDER).roundToInt()
        return intArrayOf(-ox, -oy, d[0] + ox, d[1] + oy)
    }

    /**
     * THE CUT A WALL NEEDS (sp.js needExt): its lines' points and its frame's corners ([frameQ], when it has one),
     * [ABEYOND] beyond the outermost each side, rounded out to 5 degrees, between [AMIN] and [AMAX]; never narrower than
     * [baseExt]. A plan, or a surface with no lines, is its base.
     */
    fun needExt(s: String, lines: Map<String, Array<DoubleArray>>?, frameQ: List<DoubleArray>?): IntArray {
        val base = baseExt(s)
        if (isPlan(s) || lines == null) return base
        val xs = SLOTS.flatMap { k -> lines[k]?.map { it[0] }.orEmpty() } + frameQ?.map { it[0] }.orEmpty()
        val angles = xs.filter { it.isFinite() }.map { aAt(it) }
        if (angles.isEmpty()) return base
        fun r5(a: Double) = ceil(a / 5) * 5
        val aL = min(AMAX, max(AMIN, r5(-angles.min() + ABEYOND)))
        val aR = min(AMAX, max(AMIN, r5(angles.max() + ABEYOND)))
        return intArrayOf(min(base[0], floor(xAt(-aL)).toInt()), base[1], max(base[2], ceil(xAt(aR)).toInt()), base[3])
    }

    /**
     * A CUT GROWS, NEVER SHRINKS (sp.js ensureCut): the cut to make when a surface's lines need [need] and it has
     * [have] -- the two together, across -- or null when [have] already holds it (half a pixel's grace). The screen
     * asks only after a change, never during a drag.
     */
    fun growExt(have: IntArray?, need: IntArray): IntArray? {
        if (have != null && have[0] <= need[0] + .5 && have[2] >= need[2] - .5) return null
        return if (have == null) need.copyOf() else intArrayOf(min(have[0], need[0]), need[1], max(have[2], need[2]), need[3])
    }

    /** A cut of a surface's view: [img] covers view px [ext] (x0, y0, x1, y1), so view (x, y) is picture
     *  (x + [ox], y + [oy]). */
    class Cut(val img: Panorama.Image, val ext: IntArray) {
        val ox: Int get() = -ext[0]
        val oy: Int get() = -ext[1]
    }

    /** A surface's view cut over [ext], view px, at pixel centres (sp.js cutView): the same projection as the bare
     *  view, so a point keeps its 360 direction however wide the cut. [onRow] runs before every row: the screen passes
     *  its coroutine's ensureActive, so a cut nobody wants any more (a newer nudge restarted it) stops at the next row
     *  instead of running a full-width cut to the end and being thrown away (review). */
    fun cutView(pano: Panorama.Image, s: String, ext: IntArray, onRow: () -> Unit = {}): Cut {
        val w = ext[2] - ext[0]; val h = ext[3] - ext[1]
        require(w > 0 && h > 0) { "empty cut ${ext.joinToString()}" }
        val out = IntArray(w * h)
        val flat = flatOf(pano, s)
        for (y in 0 until h) {
            onRow()
            for (x in 0 until w) out[y * w + x] =
                if (flat != null) flat.at(ext[0] + x + 0.5, ext[1] + y + 0.5) else WallCorners.sample(pano, ray(s, ext[0] + x + 0.5, ext[1] + y + 0.5))
        }
        return Cut(Panorama.Image(w, h, out), ext.copyOf())
    }

    /**
     * WHAT THE PHOTO BOX FITS AT ZOOM 1 in 1 · Lines (sp.js fitRectFor): the view itself and the whole surface its
     * lines enclose -- its frame's corners when it has a frame, else every line point -- with a margin: 4 % of the
     * longer span up and down (and across on a plan), and on a wall [AFIT] degrees beyond each outermost point
     * sideways (at most [AMAX]), so the room on the far side of a corner is in the picture. Never past the cut [ext]
     * (null: the base border). View px, x0, y0, x1, y1.
     */
    fun fitRectFor(s: String, lines: Map<String, Array<DoubleArray>>?, frameQ: List<DoubleArray>?, ext: IntArray?): DoubleArray {
        val d = dimOf(s); val w0 = d[0].toDouble(); val h0 = d[1].toDouble()
        val e = ext?.let { x -> DoubleArray(4) { x[it].toDouble() } }
            ?: doubleArrayOf(-BORDER * w0, -BORDER * h0, (1 + BORDER) * w0, (1 + BORDER) * h0)
        var x0 = 0.0; var y0 = 0.0; var x1 = w0; var y1 = h0
        val pts = frameQ ?: SLOTS.flatMap { k -> lines?.get(k)?.toList().orEmpty() }
        val fx = pts.map { it[0] }.filter { it.isFinite() }; val fy = pts.map { it[1] }.filter { it.isFinite() }
        if (fx.isNotEmpty() && fy.isNotEmpty()) {
            val m = .04 * max(fx.max() - fx.min(), fy.max() - fy.min())
            if (isPlan(s)) { x0 = min(x0, fx.min() - m); x1 = max(x1, fx.max() + m) }
            else { x0 = min(x0, xAt(max(-AMAX, aAt(fx.min()) - AFIT))); x1 = max(x1, xAt(min(AMAX, aAt(fx.max()) + AFIT))) }
            y0 = min(y0, fy.min() - m); y1 = max(y1, fy.max() + m)
        }
        return doubleArrayOf(max(e[0], x0), max(e[1], y0), min(e[2], x1), min(e[3], y1))
    }

    // ------------------------------------------------ the photo box (sp.js Viewer, v43)

    /** Zoom OUT below fit, to a third of it (sp.js ZMIN), and in to 8x. */
    const val ZMIN = 1.0 / 3
    const val ZMAX = 8.0

    /** A centre, along one axis, once the view is zoomed or panned (sp.js V.clamp): anywhere over the picture, whose
     *  view coordinates run from -[o] to [extent] - [o]. */
    fun clampOver(c: Double, o: Double, extent: Double): Double = c.coerceIn(-o, extent - o)

    /**
     * THE PHOTO BOX'S GEOMETRY (sp.js Viewer: cv.width / height, V.FR, V.ox / oy, V.IW / IH): the box, [w] x [h] px;
     * what zoom 1 fits, [fr] (view px x0, y0, x1, y1); and the picture, [iw] x [ih] px, with view (0, 0) at ([ox], [oy])
     * in it. The screen builds one from what it shows NOW, so a wider cut that lands between two gestures is simply the
     * next one's geometry -- everything a [PhotoView] holds is in view coordinates and means the same place.
     */
    class PhotoBox(val w: Double, val h: Double, val fr: DoubleArray, val ox: Double, val oy: Double, val iw: Double, val ih: Double) {
        /** A dragged point is kept on the picture (sp.js 936), which in 1 · Lines reaches past the 960 x 800 view. */
        fun keepX(x: Double): Double = x.coerceIn(-ox, iw - ox)
        fun keepY(y: Double): Double = y.coerceIn(-oy, ih - oy)
    }

    /**
     * THE PHOTO BOX'S VIEW (sp.js Viewer, v43: V.fitted, V.z, V.cx, V.cy and V.k / toS / fromS / clamp / zoomAt / fit),
     * in view coordinates. FITTED, zoom is 1 and the centre is the fit rect's, so the view follows the lines as they move;
     * a pinch or a pan leaves it, and zoom then runs from a third of fit ([ZMIN]) to [ZMAX] with the centre anywhere
     * over the picture. The screen's gesture and its drawing both map through this, so the mapping exists once.
     */
    data class PhotoView(val fitted: Boolean = true, val z: Double = 1.0, val cx: Double = 0.0, val cy: Double = 0.0) {
        /** The zoom in force (sp.js V.clamp holds it at 1 while fitted). */
        fun zoom(): Double = if (fitted) 1.0 else z
        /** The centre in force, view px (while fitted, the fit rect's). */
        fun centreX(b: PhotoBox): Double = if (fitted) (b.fr[0] + b.fr[2]) / 2 else cx
        fun centreY(b: PhotoBox): Double = if (fitted) (b.fr[1] + b.fr[3]) / 2 else cy
        /** Box px per view px (sp.js V.k): the FIT RECT in the box at zoom 1, letterboxed, times the zoom. */
        fun k(b: PhotoBox): Double = fitScale(b.w, b.h, b.fr[2] - b.fr[0], b.fr[3] - b.fr[1]) * zoom()
        /** View px to box px (sp.js V.toS). */
        fun toS(b: PhotoBox, x: Double, y: Double): DoubleArray {
            val kk = k(b); return doubleArrayOf((x - centreX(b)) * kk + b.w / 2, (y - centreY(b)) * kk + b.h / 2)
        }
        /** Box px to view px (sp.js V.fromS). */
        fun fromS(b: PhotoBox, sx: Double, sy: Double): DoubleArray {
            val kk = k(b); return doubleArrayOf((sx - b.w / 2) / kk + centreX(b), (sy - b.h / 2) / kk + centreY(b))
        }
        /** Out of fit, from where the fitted view is now (sp.js zoomAt and a pan set V.fitted = false). */
        fun unfit(b: PhotoBox): PhotoView = if (fitted) PhotoView(false, 1.0, centreX(b), centreY(b)) else this
        /** sp.js V.clamp: zoom a third of fit to 8x; the centre anywhere over the picture, no further. */
        fun clamp(b: PhotoBox): PhotoView =
            if (fitted) this else PhotoView(false, z.coerceIn(ZMIN, ZMAX), clampOver(cx, b.ox, b.iw), clampOver(cy, b.oy, b.ih))
        /** sp.js V.zoomAt: zoom to [nz] about box point ([sx], [sy]), which keeps its place under the finger. */
        fun zoomAt(b: PhotoBox, nz: Double, sx: Double, sy: Double): PhotoView {
            val u = unfit(b)
            val before = u.fromS(b, sx, sy)
            val v = u.copy(z = nz.coerceIn(ZMIN, ZMAX))
            val after = v.fromS(b, sx, sy)
            return v.copy(cx = v.cx + before[0] - after[0], cy = v.cy + before[1] - after[1]).clamp(b)
        }
        /** A drag on empty photo (sp.js 938): out of fit, the centre [cx0], [cy0] at the press moved against the finger's
         *  [dx], [dy] box px -- at any zoom. */
        fun pan(b: PhotoBox, cx0: Double, cy0: Double, dx: Double, dy: Double): PhotoView {
            val u = unfit(b); val kk = u.k(b)
            return u.copy(cx = cx0 - dx / kk, cy = cy0 - dy / kk).clamp(b)
        }
        /** Two fingers (sp.js 933): zoom by [ratio] about their last midpoint ([m0x], [m0y]), then follow it to
         *  ([mx], [my]). */
        fun pinch(b: PhotoBox, ratio: Double, m0x: Double, m0y: Double, mx: Double, my: Double): PhotoView {
            val v = zoomAt(b, zoom() * ratio, m0x, m0y); val kk = v.k(b)
            return v.copy(cx = v.cx - (mx - m0x) / kk, cy = v.cy - (my - m0y) / kk).clamp(b)
        }
        /** sp.js V.fit: zoom 1 on the fit rect, fitted again -- it follows the lines from here. */
        fun fit(): PhotoView = PhotoView(true, 1.0, cx, cy)
        /** The zoom label (sp.js zl): hidden while fitted, two places below 1. */
        fun label(): String? = if (fitted) null else String.format(java.util.Locale.ROOT, if (z < 1) "%.2f×" else "%.1f×", z)
    }

    // ------------------------------------------------ the laser size of a surface

    /** The room sizes believed, mm: the size sheet's range (v51, Amit, 14 Oct
     *  2026: "i should be able to edit room outer dimensions details as well";
     *  15 Oct: "Yes, with slice 2"). It was 500 to 20000 before. */
    const val SIZE_MIN = 300.0
    const val SIZE_MAX = 30000.0

    /** A laser reading is believed between these, mm. */
    fun valid(v: Double?): Boolean = v != null && !v.isNaN() && v >= SIZE_MIN && v <= SIZE_MAX

    /** The size sheet's caption: what L, W and H are -- or, with a figure refused ([bad]), the range it must be in. */
    fun sizeHint(tx: Tx, bad: Boolean): String = if (bad) tx.refuse_lwh_range else tx.sp_lwh_axes

    /**
     * The size sheet's verdict on its three boxes (L, W, H as typed) against
     * the size in use. Each must be a WHOLE number from 300 to 30000 mm;
     * [bad] lists the boxes that are not (0 = L, 1 = W, 2 = H), and then
     * nothing changes. A box left at its prefill (the current figure rounded)
     * keeps the current figure unrounded, so a 3319.5 is not rounded by an
     * Apply that changed something else. [same]: nothing would change.
     */
    class SizeEdit(val size: DoubleArray?, val bad: List<Int>, val same: Boolean)

    fun sizeEdit(typed: List<String>, current: DoubleArray): SizeEdit {
        val out = DoubleArray(3); val bad = mutableListOf<Int>()
        for (i in 0 until 3) {
            val t = typed.getOrElse(i) { "" }.trim()
            val n = if (t.isNotEmpty() && t.all { it in '0'..'9' } && t.length <= 6) t.toInt().toDouble() else Double.NaN
            if (!(n >= SIZE_MIN && n <= SIZE_MAX)) { bad.add(i); continue }
            out[i] = if (n == current[i].roundToInt().toDouble()) current[i] else n
        }
        if (bad.isNotEmpty()) return SizeEdit(null, bad, false)
        return SizeEdit(out, bad, (0 until 3).all { out[it] == current[it] })
    }

    /** A size box's text as it is typed: digits only, at most five. */
    fun sizeText(t: String): String = t.filter { it in '0'..'9' }.take(5)

    /** mm to the inches the capture queue keeps (room_l_in, room_w_in, room_h_in). */
    fun inches(mm: DoubleArray): DoubleArray = DoubleArray(mm.size) { mm[it] / MM_PER_IN }

    /** A mark this far past its face's edge, mm, is outside it. */
    const val OUT_TOL = 0.5

    /** A mark reaching past its face (the room made smaller under it): flagged, never moved. */
    fun outOf(e: Mark, a: Double, b: Double): Boolean =
        e.x0 < -OUT_TOL || e.y0 < -OUT_TOL || e.x1 > a + OUT_TOL || e.y1 > b + OUT_TOL

    fun outNote(tx: Tx, code: String) = tx.refuse_sp_x_outside_face_edit(code)

    /** The size a surface squares to: across (A) and up (B), mm. */
    fun size(s: String, l: Double, w: Double, h: Double): DoubleArray =
        if (isPlan(s)) doubleArrayOf(w, l)
        else doubleArrayOf(if (s == "front" || s == "back") w else l, h)

    /** Which laser figure each of A and B is: the axis letters L, W and H, the prototype's own in every language. */
    fun sizeTag(s: String): Pair<String, String> =
        if (isPlan(s)) "W" to "L" else (if (s == "front" || s == "back") "W" else "L") to "H" // text:value the laser's axis letters

    // ---------------------------------------------- squaring a surface to size

    /** Where two lines (each two points) cross; null when parallel. */
    fun cross(l1: Array<DoubleArray>, l2: Array<DoubleArray>): DoubleArray? {
        val p = l1[0]; val q = l1[1]; val r = l2[0]; val t = l2[1]
        val d1x = q[0] - p[0]; val d1y = q[1] - p[1]; val d2x = t[0] - r[0]; val d2y = t[1] - r[1]
        val den = d1x * d2y - d1y * d2x
        if (abs(den) < 1e-9) return null
        val k = ((r[0] - p[0]) * d2y - (r[1] - p[1]) * d2x) / den
        return doubleArrayOf(p[0] + k * d1x, p[1] + k * d1y)
    }

    /** The homography taking four points onto four, as 9 numbers (h33 = 1); null when degenerate. */
    fun homography(src: List<DoubleArray>, dst: List<DoubleArray>): DoubleArray? {
        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) {
            val x = src[i][0]; val y = src[i][1]; val u = dst[i][0]; val v = dst[i][1]
            a[2 * i] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u)
            a[2 * i + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v)
        }
        for (c in 0 until 8) {
            var p = c
            for (r in c + 1 until 8) if (abs(a[r][c]) > abs(a[p][c])) p = r
            val tmp = a[c]; a[c] = a[p]; a[p] = tmp
            if (abs(a[c][c]) < 1e-12) return null
            for (r in 0 until 8) if (r != c) {
                val f = a[r][c] / a[c][c]
                for (k in c until 9) a[r][k] -= f * a[c][k]
            }
        }
        return DoubleArray(9) { i -> if (i == 8) 1.0 else a[i][8] / a[i][i] }
    }

    /** A homography applied to a point. */
    fun apply(hm: DoubleArray, p: DoubleArray): DoubleArray {
        val w = hm[6] * p[0] + hm[7] * p[1] + hm[8]
        return doubleArrayOf((hm[0] * p[0] + hm[1] * p[1] + hm[2]) / w, (hm[3] * p[0] + hm[4] * p[1] + hm[5]) / w)
    }

    /**
     * A surface's corners in its view (bottom-left, bottom-right, top-right,
     * top-left) and the two maps between view pixels and mm on the surface.
     */
    class Frame(val q: List<DoubleArray>, val a: Double, val b: Double, val p2m: DoubleArray, val m2p: DoubleArray,
                /** Squared from its reference rectangle (v52 slice 12): what makes it differ from another frame with the
                 *  same crossings and size (SurveyRef.key); null for Edges · laser. */
                val ref: String? = null,
                /** ... and then the crossings in the face's mm, which a reference measures rather than assumes. */
                val mm: List<DoubleArray>? = null) {
        /** What a squared picture of this face was made for: redrawn whenever it changes. */
        fun key(): String = q.joinToString(";") { "%.3f,%.3f".format(java.util.Locale.ROOT, it[0], it[1]) } + "|" + a + "x" + b + (ref?.let { "|$it" } ?: "")
    }

    fun frame(lines: Map<String, Array<DoubleArray>>, a: Double, b: Double): Frame? {
        if (!valid(a) || !valid(b)) return null
        val q = listOf(cross(lines.getValue("bottom"), lines.getValue("left")), cross(lines.getValue("bottom"), lines.getValue("right")),
            cross(lines.getValue("top"), lines.getValue("right")), cross(lines.getValue("top"), lines.getValue("left")))
        if (q.any { it == null }) return null
        val qq = q.map { it!! }
        val mm = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(a, 0.0), doubleArrayOf(a, b), doubleArrayOf(0.0, b))
        val p2m = homography(qq, mm) ?: return null
        val m2p = homography(mm, qq) ?: return null
        return Frame(qq, a, b, p2m, m2p)
    }

    // ------------------------------------------- ONE FRAME, ONE SIZE (v52 slice 12)

    /**
     * THE FRAME A FACE IS SQUARED IN -- the only one (v52 slice 12, item 13): from its REFERENCE RECTANGLE when that is
     * on and valid (SurveyRef.on: four corners, w and h at least 50 mm, and a size it can measure), otherwise from its
     * EDGES and the LASER size [l] x [w] x [h], as before. The screen places and lists marks in it, the saved pictures
     * are drawn in it and the as-is upload squares and sizes the face in it -- one frame, so a mark is never placed in
     * one and written in another (PLAN.md slice 12: "mixed frames would misplace marks with no error at all").
     */
    fun frameOf(s: String, prep: Prep, l: Double, w: Double, h: Double): Frame? {
        val sf = prep.surfaces[s] ?: return null
        SurveyRef.frameFromReference(sf.lines, SurveyRef.of(sf))?.let { return it }
        return laserFrame(s, prep, l, w, h)
    }

    /** THE SIZE A FACE IS SQUARED TO, across (A) and up (B), mm -- the only one: measured through its reference when that
     *  squares it ([frameOf]), else the laser's ([size]). Every mark's checklist, its "outside the face" and its D2 flow
     *  read it. */
    fun sizeOf(s: String, prep: Prep, l: Double, w: Double, h: Double): DoubleArray {
        val sf = prep.surfaces[s]
        if (sf != null) SurveyRef.frameFromReference(sf.lines, SurveyRef.of(sf))?.let { return doubleArrayOf(it.a, it.b) }
        // a single photo has no room size to read: its one surface's size is its lines' own ([photoSize])
        if (sf != null && s == PHOTO_SURFACE && isPhoto(prep)) return photoSize(sf.lines)
        return size(s, l, w, h)
    }

    /** A face's EDGES · LASER frame whatever its Size from says: where a new reference is first placed, and what the
     *  reference's measured size is compared against (SurveyRef.refDefaultQuad, refText). Never for placing a mark --
     *  INTERNAL to :pano (slice 12 review), so the app cannot square a face by it: the app has SurveyRef.setMode(prep, …). */
    internal fun laserFrame(s: String, prep: Prep, l: Double, w: Double, h: Double): Frame? {
        val sf = prep.surfaces[s] ?: return null
        val ab = if (s == PHOTO_SURFACE && isPhoto(prep)) photoSize(sf.lines) else size(s, l, w, h)
        return frame(sf.lines, ab[0], ab[1])
    }

    /**
     * A picture of a surface squared to size: [mX] / [mY] mm of margin beyond
     * its edges, [mpp] mm per pixel the same both ways, [width] x [height] px.
     * Pixel coordinates are continuous: pixel i's centre is at i + 0.5.
     */
    class Square(val a: Double, val b: Double, val mX: Double, val mY: Double, val mpp: Double, val width: Int, val height: Int) {
        fun x(mm: Double) = (mm + mX) / mpp
        fun y(mm: Double) = (b + mY - mm) / mpp
        fun mmX(px: Double) = px * mpp - mX
        fun mmY(py: Double) = b + mY - py * mpp

        companion object {
            /**
             * On screen: a margin of 4% of the longer side all round, and the
             * WHOLE surface in the picture -- 960 wide, or 1600 high when the
             * surface is so deep that 960 wide would need more. (The mock-up
             * kept 960 and cut the picture at 1600, which cut off the back of a
             * long room's floor: Amit, 2026-10-11, "does not show full foto".)
             */
            fun screen(a: Double, b: Double): Square {
                val m = 0.04 * max(a, b)
                val mpp = max((a + 2 * m) / SCREEN_W, (b + 2 * m) / SCREEN_H_MAX)
                return Square(a, b, m, m, mpp, ((a + 2 * m) / mpp).roundToInt().coerceAtLeast(1),
                    ((b + 2 * m) / mpp).roundToInt().coerceAtLeast(1))
            }

            const val SCREEN_W = 960
            const val SCREEN_H_MAX = 1600

            /** A saved elevation: [margin] of EACH side beyond it, as Face Prep reads one. */
            fun elevation(a: Double, b: Double, widthPx: Int, margin: Double): Square {
                val mx = margin * a; val my = margin * b; val mpp = (a + 2 * mx) / widthPx
                return Square(a, b, mx, my, mpp, widthPx, max(1, ((b + 2 * my) / mpp).roundToInt()))
            }
        }
    }

    /**
     * The surface squared to size, sampled straight from the 360 (so a saved
     * elevation is as sharp as the pano allows). Outside [clip] -- view px
     * x0, y0, x1, y1 -- is black. It is [lim] for every caller (sp.js rectify:
     * "as far as a wall can be cut, ±84°", its one squaring rule), so a corner
     * past the bare view is in the squared face on screen, in the saved
     * elevations (FaceWriter) and in the as-is upload ([renderAsIs]) alike --
     * never drawn on one and black on another (review).
     * [flipY] turns it upside down -- the ceiling saved the way the split's
     * "up" face looks, back wall at the top.
     */
    fun render(pano: Panorama.Image, s: String, f: Frame, sq: Square, flipY: Boolean = false,
               clip: DoubleArray = lim(s)): Panorama.Image {
        val out = IntArray(sq.width * sq.height)
        val pt = DoubleArray(2)
        val flat = flatOf(pano, s)
        for (row in 0 until sq.height) {
            val my = sq.mmY((if (flipY) sq.height - 1 - row else row) + 0.5)
            for (col in 0 until sq.width) {
                pt[0] = sq.mmX(col + 0.5); pt[1] = my
                val p = apply(f.m2p, pt)
                if (p[0] >= clip[0] && p[1] >= clip[1] && p[0] < clip[2] && p[1] < clip[3]) out[row * sq.width + col] =
                    if (flat != null) flat.at(p[0], p[1]) else WallCorners.sample(pano, ray(s, p[0], p[1]))
            }
        }
        return Panorama.Image(sq.width, sq.height, out)
    }

    // ------------------------------------------- the as-is picture for the web

    /** The longer side, px, of a surface as uploaded to MCFT Interior Estimate. */
    const val ASIS_LONG_PX = 2000

    /**
     * A surface squared to size with NO MARGIN, for the web (MCFT Interior
     * Estimate's as-is view, contract 2026-10-11): the picture IS the surface
     * rectangle. Pixel (0, 0) is mm (0, [b]) -- its top-left -- and the far
     * corner (width, height) is mm ([a], 0); the same mm per pixel both ways,
     * the longer side [longPx]. Floor and ceiling come out as on the phone:
     * front wall at the top, left wall on the left. The web draws the marks
     * (mm boxes) straight onto it, so nothing here may add a border.
     */
    fun asisSquare(a: Double, b: Double, longPx: Int = ASIS_LONG_PX): Square {
        val mpp = max(a, b) / longPx
        return Square(a, b, 0.0, 0.0, mpp, (a / mpp).roundToInt().coerceAtLeast(1),
            (b / mpp).roundToInt().coerceAtLeast(1))
    }

    /**
     * The direction to sample the 360 at for picture point ([px], [py]) of
     * [sq] (continuous: pixel i's centre is i + 0.5), through the surface's
     * frame; null where that point falls outside what the surface's view can
     * be cut to ([lim]). The same mapping [render] uses, one point at a time.
     */
    fun asisDirection(s: String, f: Frame, sq: Square, px: Double, py: Double): DoubleArray? {
        val p = apply(f.m2p, doubleArrayOf(sq.mmX(px), sq.mmY(py)))
        val l = lim(s)
        if (p[0].isNaN() || p[1].isNaN() || p[0] < l[0] || p[1] < l[1] || p[0] > l[2] || p[1] > l[3]) return null
        return ray(s, p[0], p[1])
    }

    /** A surface as uploaded: squared, no margin, sampled from the 360. */
    fun renderAsIs(pano: Panorama.Image, s: String, f: Frame): Panorama.Image =
        render(pano, s, f, asisSquare(f.a, f.b))

    // ------------------------------------------------------------- lines

    /** Distance, px, from a point to a line through two points. */
    fun distToLine(p: DoubleArray, l: Array<DoubleArray>): Double {
        val a = l[0]; val b = l[1]; val dx = b[0] - a[0]; val dy = b[1] - a[1]
        return abs((p[0] - a[0]) * dy - (p[1] - a[1]) * dx) / (hypot(dx, dy).takeIf { it > 0 } ?: 1.0)
    }

    /** Where a line meets the two it crosses, when both are inside what its view can be cut to ([lim], sp.js
     *  junctions); else null. */
    fun junctions(s: String, lines: Map<String, Array<DoubleArray>>, slot: String): List<DoubleArray>? {
        val l = lim(s)
        val f = CROSSES.getValue(slot).map { o ->
            cross(lines.getValue(slot), lines.getValue(o))?.takeIf { it[0] >= l[0] && it[0] <= l[2] && it[1] >= l[1] && it[1] <= l[3] }
        }
        return if (f.all { it != null }) f.map { it!! } else null
    }

    /** The unit direction across a line that a + nudge moves it: UP the
     *  picture for bottom/top lines, RIGHT for left/right. */
    fun normalOf(l: Array<DoubleArray>, slot: String): DoubleArray {
        val dx = l[1][0] - l[0][0]; val dy = l[1][1] - l[0][1]; val n = hypot(dx, dy).takeIf { it > 0 } ?: 1.0
        var nx = -dy / n; var ny = dx / n
        if (slot == "bottom" || slot == "top") { if (ny > 0) { nx = -nx; ny = -ny } }
        else if (nx < 0) { nx = -nx; ny = -ny }
        return doubleArrayOf(nx, ny)
    }

    /** mm on the surface per view pixel at [at], along [dir]. */
    fun mmPerPx(f: Frame, at: DoubleArray, dir: DoubleArray): Double {
        val p = apply(f.p2m, at); val q = apply(f.p2m, doubleArrayOf(at[0] + dir[0], at[1] + dir[1]))
        return hypot(p[0] - q[0], p[1] - q[1])
    }

    /** A line moved [mm] across itself (+ up or right), through the surface's own scale; null without a frame. */
    fun nudgeLine(l: Array<DoubleArray>, slot: String, f: Frame?, mm: Double): Array<DoubleArray>? {
        if (f == null) return null
        val mid = doubleArrayOf((l[0][0] + l[1][0]) / 2, (l[0][1] + l[1][1]) / 2)
        val n = normalOf(l, slot)
        val mpp = mmPerPx(f, mid, n)
        if (!(mpp > 0) || mpp.isNaN() || mpp.isInfinite()) return null
        val px = mm / mpp
        return Array(2) { i -> doubleArrayOf(l[i][0] + n[0] * px, l[i][1] + n[1] * px) }
    }

    /** A line turned [deg] about its middle (positive turns clockwise on the picture). */
    fun turnLine(l: Array<DoubleArray>, deg: Double): Array<DoubleArray> {
        val mx = (l[0][0] + l[1][0]) / 2; val my = (l[0][1] + l[1][1]) / 2
        val c = cos(Math.toRadians(deg)); val sn = sin(Math.toRadians(deg))
        return Array(2) { i ->
            val x = l[i][0] - mx; val y = l[i][1] - my
            doubleArrayOf(mx + x * c - y * sn, my + x * sn + y * c)
        }
    }

    // ------------------------------------------------------------- marks

    /** A mark type: its token ([letter]) -- one of v52's twelve LETTERS, or one of the ten abbreviations NOTE, GRL … DEF
     *  ([MarkTypes], port 62 slice L5) -- its name, its USUAL colour (0xRRGGBB). Its [colour] is THE COLOUR IN FORCE:
     *  the one chosen on this phone for every mark of the type with this name, else [usual] ([MarkColours], the Colour
     *  button of 13 Dec 2026). Whatever shows a type's colour reads [colour], and reads it when it draws. */
    class MarkType(val letter: String, val name: String, val usual: Int) {
        val colour: Int get() = MarkColours.inForce(name, usual)
    }

    /**
     * The mark types of each KIND of surface (prototype v52, sp.js TYPES). Letters repeat
     * across kinds with different meanings -- a wall's S is a Switch plate, the floor's S a
     * Step -- so every lookup goes through [kind]. v52 (Amit, 11 Oct 2026 20:36: "electric
     * control panels plate are rectangle. add mark type for it. also add seprate mark type
     * for fan"): S Switch plate on walls only; F Fan on walls and the ceiling. P Bulb point
     * (v40) on every surface.
     *
     * THEN THE TEN OF v53, where each may go, in their own order (port 62 slice L5; index61c2.html 4926,
     * `TYPES[k].push(...T53.TYPES53[k])`): NOTE GRL AC CDP PLB CTR CRP LV SAN DEF, from [MarkTypes.typesOn] -- 21 types
     * on a wall, 11 on the floor, 13 on the ceiling. A type's token is the WHOLE letter run of a code after its surface
     * letter (FPLB1 is a Plumbing point, never a Bulb), and every lookup here is by the whole token.
     */
    val TYPES: Map<String, List<MarkType>> = mapOf(
        // A TYPE'S NAME IS AN IDENTITY VALUE (port 61c slice M3a): the `when` key of its icon, the English every menu,
        // refusal and list composes from, and what Pano360.placeRefusal compares. It is SHOWN through Masters.type, and
        // its short form through SurveyPrepPalette.short -> Masters.type_short.
        "wall" to listOf(MarkType("W", "Window", 0x4dabf7), MarkType("D", "Door", 0xff8a3d), MarkType("C", "Column", 0xb197fc), // text:value identity, shown through Masters.type
            MarkType("B", "Beam", 0xe0b040), MarkType("O", "Opening", 0x69db7c), MarkType("N", "Niche", 0x20c997), // text:value identity, shown through Masters.type
            MarkType("L", "Loft", 0xff922b), MarkType("E", "Electric point", 0xffd43b), MarkType("P", "Bulb point", 0xffa8a8), // text:value identity, shown through Masters.type
            MarkType("S", "Switch plate", 0xf783ac), MarkType("F", "Fan", 0x74c0fc), MarkType("X", "Other", 0xadb5bd)) + // text:value identity, shown through Masters.type
            MarkTypes.typesOn("wall"),
        "floor" to listOf(MarkType("C", "Column", 0xb197fc), MarkType("S", "Step", 0xff8a3d), MarkType("O", "Opening", 0x69db7c), // text:value identity, shown through Masters.type
            MarkType("E", "Electric point", 0xffd43b), MarkType("P", "Bulb point", 0xffa8a8), MarkType("X", "Other", 0xadb5bd)) + // text:value identity, shown through Masters.type
            MarkTypes.typesOn("floor"),
        "ceil" to listOf(MarkType("B", "Beam", 0xe0b040), MarkType("C", "Column", 0xb197fc), MarkType("E", "Electric point", 0xffd43b), // text:value identity, shown through Masters.type
            MarkType("P", "Bulb point", 0xffa8a8), MarkType("F", "Fan", 0x74c0fc), MarkType("O", "Opening", 0x69db7c), // text:value identity, shown through Masters.type
            MarkType("X", "Other", 0xadb5bd)) + MarkTypes.typesOn("ceil")) // text:value identity, shown through Masters.type

    /** A type's name in the language: [Masters.type] over its identity (`"Switch plate"` -> स्विच प्लेट). */
    fun typeName(tx: Tx, s: String, t: String): String = Masters.type(tx, typeOf(s, t).name)

    fun kind(s: String) = if (isPlan(s)) s else "wall"
    fun types(s: String): List<MarkType> = TYPES.getValue(kind(s))
    fun typeOf(s: String, t: String): MarkType = types(s).firstOrNull { it.letter == t } ?: MarkType(t, t, 0xadb5bd)

    /**
     * PLACING A TYPE ON ANOTHER SURFACE compares what the type IS, not its letter (v52 fix):
     * a Switch plate dragged onto the floor would otherwise become a Step. Null when [t], as
     * it is on [from], may go on [to]; else the refusal the screen shows, as sp.js words it.
     * The ONE rule is Pano360.placeRefusal, by type NAME, which the 4 · 360 step calls (slice 17),
     * where a tap may land on another surface than the tab the type was picked on; 2 · Mark adds
     * only to the surface it shows.
     */
    fun placeRefusal(tx: Tx, from: String, to: String, t: String): String? = Pano360.placeRefusal(tx, from, to, t)

    /** Whether it may go at all: the rule, not its words, so no language enters it. */
    fun canPlace(from: String, to: String, t: String): Boolean = placeRefusal(Tx.EN, from, to, t) == null

    /**
     * POINTS ARE SPOTS (v52; Amit, 11 Oct 2026 20:35: "electric points are spots . dont let
     * them resize. have its da 50 mm."): an Electric point, a Bulb and a Fan are stored as a
     * [SPOT] x [SPOT] box centred where the point is, never resized, and measured to their
     * CENTRE on every surface. v53 adds two (port 62 slice L5; index61c2.html 4934, `ISPOINT` grows by
     * `T53.isPoint53`): a Plumbing point (PLB) and a Low-voltage point (LV). A Note is NOT a point: it is a pin
     * ([MarkTypes.isPin]).
     */
    fun isPoint(t: String) = t == "E" || t == "P" || t == "F" || MarkTypes.isPoint(t)

    /**
     * DRAWN AND TOUCHED AS A SPOT (port 62 slice L6; index61c2.html 5082, 5791, 5809, 5960 and 5984, each
     * `ISPOINT(e.t)||L53.isNote(e)`): a point -- and THE NOTE'S PIN, which is picked round its centre, moved whole,
     * never resized and has no tabs, exactly as a point is. A Note is still no POINT: it has no measures, no reading
     * and no symbol, and its [SPOT] box is only where the pin stands ([MarkTypes.isPin]). Every screen that asks
     * "is this grabbed round its centre?" asks this; every rule about a point's figures asks [isPoint].
     */
    fun isSpot(t: String) = isPoint(t) || MarkTypes.isPin(t)

    /** A spot's box, mm across and up. */
    const val SPOT = 50.0

    /**
     * The key a point's figure to its centre is stored under: its OWN key (cl, cr, cs, ct,
     * cf, ck) wherever APK 0.3.212 and S5 measured that type to its EDGE under l, r, s, t
     * -- the same name meaning edge on one device and centre on another would put a reading
     * on the wrong line. A plan's Electric point keeps l, r, f, k: it was always measured
     * to its centre. (sp.js ckey.)
     */
    fun ckey(plan: Boolean, t: String, k: String) = if (plan && t == "E") k else "c$k"

    /**
     * A box on a surface, mm: x0..x1 from its left edge, y0..y1 up from its
     * bottom edge. [extra]: what the prep file carried for it that this build
     * does not read as a field, written back as it came (SurveyPrepFile) -- among them its
     * [LOCKED] flag (v52 slice 8), read through [isLocked]. NEVER CHANGED IN PLACE, only
     * REPLACED by a new map, so copies may share it: [normPoints] writes its [WAS] and [CONV]
     * into a NEW map on a new Mark, and a lock replaces the map ([SurveyPrepEdit.setLocked]).
     */
    class Mark(val id: String, val t: String, val code: String,
               var x0: Double, var x1: Double, var y0: Double, var y1: Double,
               var extra: Map<String, Any?> = emptyMap()) {
        fun copy() = Mark(id, t, code, x0, x1, y0, y1, extra)
    }

    // ------------------------------------------------------------- locks (v52 slice 8)

    /**
     * LOCKS (v52 slice 8; Amit, 14 Oct 2026 02:39 IST: "Give locking lines for reference and outer box
     * lines so it won't move accidentally. In fact each mark type should also be locked."). A mark's
     * lock is its `locked` key and a surface's four lines' lock is its `lock` key -- exactly where the
     * prototype keeps them (sp.js 229-234), so the file needs no new shape: SurveyPrepFile already keeps
     * both as unknown keys. Locked means nothing moves and nothing is deleted; readings stay usable.
     */
    const val LOCKED = "locked"
    /** A surface's four lines locked (sp.js st.w[s].lock). */
    const val LINES_LOCK = "lock"
    /**
     * The highest number each type's code has ever had on a surface ({"W": 3, ...}), kept with the
     * surface, so a code is NEVER handed out twice -- not even after its mark was deleted: the web keeps
     * a deleted mark's readings under its code, and a new mark with the same code would inherit them.
     */
    const val SEQ = "seq"

    private fun flag(v: Any?): Boolean = v == true || (v is String && v.equals("true", ignoreCase = true))

    /** Whether a mark is locked. */
    fun isLocked(e: Mark): Boolean = flag(e.extra[LOCKED])

    /** Whether a Tape, a Line or an area is locked. */
    fun isLocked(m: Meas): Boolean = flag(m.extra[LOCKED])

    /** Whether a chain is locked (v52 slice 11). */
    fun isLocked(c: Chain): Boolean = flag(c.extra[LOCKED])

    /** Whether a surface's four lines are locked. */
    fun linesLocked(sf: Surface): Boolean = flag(sf.extra[LINES_LOCK])

    /** [m] with [k] set to [v], as a NEW map (the old one may be shared by an undo copy). */
    fun withKey(m: Map<String, Any?>, k: String, v: Any?): Map<String, Any?> = LinkedHashMap(m).apply { put(k, v) }

    /**
     * Where a new mark of type [t] starts on a surface [a] x [b]: x0, x1, y0, y1. A NEW type's box -- and a DB / MCB
     * board's and a Meter board's, S's two new sub-kinds -- is its sub-kind [sub]'s ([MarkTypes.defaults], asked FIRST
     * as index61c2.html 4972 asks T53.defaults53; absent or unknown: the type's first sub-kind); every v52 letter, and
     * S with no sub-kind or `switch`, starts where v52 put it, below.
     */
    fun defaults(s: String, t: String, a: Double, b: Double, sub: String? = null): DoubleArray {
        MarkTypes.defaults(s, t, sub, a, b)?.let { return it }
        fun c(w: Double, h: Double, x: Double, y: Double) = doubleArrayOf(x, x + w, y, y + h)
        if (!isPlan(s)) return when (t) {
            "W" -> c(1200.0, 1200.0, (a - 1200) / 2, 900.0)
            "D" -> c(900.0, 2100.0, 300.0, 0.0)
            "C" -> c(300.0, b, a - 450, 0.0)
            "B" -> c(a, 400.0, 0.0, b - 400)
            "O" -> c(900.0, 2100.0, (a - 900) / 2, 0.0)
            "N" -> c(900.0, 1200.0, (a - 900) / 2, 750.0)
            "E" -> c(SPOT, SPOT, 350.0, 350.0)
            "P" -> c(SPOT, SPOT, 650.0, 350.0)
            "L" -> c(a, 600.0, 0.0, b - 600)
            // a Switch plate, 200 x 90, low on the left -- kept on a wall narrower or lower than that
            "S" -> c(200.0, 90.0, min(150.0, max(0.0, a - 200)), min(1100.0, max(0.0, b - 90)))
            // a Fan, centred across, its centre 450 mm under the ceiling
            "F" -> c(SPOT, SPOT, (a - SPOT) / 2, max(0.0, b - 450 - SPOT / 2))
            else -> c(600.0, 600.0, (a - 600) / 2, (b - 600) / 2)
        }
        return when (t) {
            "C" -> c(300.0, 300.0, 150.0, b - 450)
            "S" -> c(900.0, 300.0, (a - 900) / 2, 150.0)
            "B" -> c(230.0, b, (a - 230) / 2, 0.0)
            "E", "P", "F" -> c(SPOT, SPOT, (a - SPOT) / 2, (b - SPOT) / 2)
            else -> c(600.0, 600.0, (a - 600) / 2, (b - 600) / 2)
        }
    }

    /**
     * WHERE A TAPPED MARK GOES (v52 slice 7, sp.js addElAt; Amit, 11 Oct 2026 20:35: "electric points are spots
     * . dont let them resize. have its da 50 mm." -- "a 50 mm spot centred where Amit taps"): the type's
     * [defaults] size, no wider than the face ([a]) nor taller ([b]), CENTRED ON THE TAP at ([x], [y]) mm and
     * then slid back inside the face where it would reach past an edge. A point stays [SPOT] square, centred on
     * the tap unless that is within 25 mm of an edge. A Column (full height), a Beam or a Loft (full width) keeps
     * the side that spans the face. Returns x0, x1, y0, y1. [sub]: the sub-kind whose size it takes ([defaults]) --
     * a Wardrobe's 1200 x 2100, a Kitchen base's 1800 x 850; a Note is a 50 mm pin where the finger is.
     */
    fun placeAt(t: String, s: String, x: Double, y: Double, a: Double, b: Double, sub: String? = null): DoubleArray {
        val d = defaults(s, t, a, b, sub)
        val w = min(a, d[1] - d[0]); val h = min(b, d[3] - d[2])
        val x0 = (x - w / 2).coerceIn(0.0, max(0.0, a - w)); val y0 = (y - h / 2).coerceIn(0.0, max(0.0, b - h))
        return doubleArrayOf(x0, x0 + w, y0, y0 + h)
    }

    /**
     * Is ([x], [y]) mm on an [a] x [b] face? Within max(25 mm, 1 % of its longer side) past an edge still counts
     * (sp.js onFace): a finger on the boundary line itself is on the face, and [placeAt] slides the mark inside.
     */
    fun onFace(a: Double, b: Double, x: Double, y: Double): Boolean {
        if (x.isNaN() || y.isNaN()) return false
        val t = max(25.0, 0.01 * max(a, b))
        return x >= -t && y >= -t && x <= a + t && y <= b + t
    }

    /** What a tap off the face says (sp.js placeAt): "Tap inside the front wall to place it". */
    fun placeMiss(tx: Tx, s: String) = tx.sp_msg_tap_inside_x_place(v = Masters.surface(tx, NAME.getValue(s)).lowercase())

    /**
     * One line of a mark's checklist: its key, what it is -- drawn in the language, so a [Msg] over the measure.* keys
     * (port 61c slice M3a; a Line's and a chain's joined M3b) -- and the photo's estimate (null: site only).
     */
    class Measure(val key: String, val what: Msg, val est: Double?)

    /**
     * Everything a mark asks the engineer to measure, before dropping what is
     * zero. MEASURE FROM THE NEARER SIDE (Amit, 2026-10-10, choosing "measure
     * from the nearer corner"): a position is taken from whichever corner
     * (left / right) and whichever line (floor / ceiling; front / back wall on
     * a plan) is closer -- a shorter laser shot. A window always gives its
     * sill: it decides what fits under it. A POINT (E, P, F) is measured to its
     * CENTRE on every surface, under its own keys ([ckey]), and never asks for a
     * width or a height (v52). A Switch plate is measured like a window: width,
     * height, the nearer corner and its height FROM THE FLOOR, never from the
     * ceiling, wherever it sits. Line for line sp.js measures0.
     *
     * A mark of one of the ten NEW types has its own checklist, asked FIRST (port 62 slice L5; index61c2.html 4977,
     * T53.measures53 -- [MarkTypes.measures]): a Note none at all, a Plumbing point and a Low-voltage point their
     * two offsets to the centre, the rest what their trade needs.
     *
     * A MARK WITH FOUR FREE CORNERS asks its four sides instead of a width and a height (port 63 slice Q1; DESIGN-quad
     * §2.1-2.3): [Quad.asked] over the type's own checklist, [rect0] -- which it answers AS IT IS, the very list, for
     * every mark that carries no `quad`.
     */
    fun measures0(s: String, e: Mark, a: Double, b: Double): List<Measure> = Quad.asked(s, e, a, b, rect0(s, e, a, b))

    /** What the mark's type asks of its BOX: [measures0]'s body as it has always been, line for line sp.js measures0. */
    private fun rect0(s: String, e: Mark, a: Double, b: Double): List<Measure> {
        MarkTypes.measures(s, e, a, b)?.let { return it }
        val w = e.x1 - e.x0; val h = e.y1 - e.y0; val plan = isPlan(s); val cE = isPoint(e.t)
        val cx = (e.x0 + e.x1) / 2; val cy = (e.y0 + e.y1) / 2
        // ", to centre" after a point's two offsets, joined as sp.js measures0 joins measure.to_centre (the card, 28 Oct 2026)
        val to: Msg = if (cE) { tx -> tx.measure_to_centre } else { _ -> "" }
        val l = if (cE) cx else e.x0; val r = if (cE) a - cx else a - e.x1
        val bo = if (cE) cy else e.y0; val tp = if (cE) b - cy else b - e.y1
        val hx = if (l <= r) Measure("l", { tx -> (if (plan) tx.measure_left_wall else tx.measure_left_corner) + to(tx) }, l)
                 else Measure("r", { tx -> (if (plan) tx.measure_right_wall else tx.measure_right_corner) + to(tx) }, r)
        val vy = if (plan) (if (tp <= bo) Measure("f", { tx -> tx.measure_front_wall + to(tx) }, tp)
                            else Measure("k", { tx -> tx.measure_back_wall + to(tx) }, bo))
                 else if (e.t == "W" || bo <= tp) Measure("s", { tx -> (if (e.t == "W") tx.measure_sill_floor else tx.measure_from_floor) + to(tx) }, bo)
                 else Measure("t", { tx -> tx.measure_from_ceiling + to(tx) }, tp)
        if (cE) return listOf(hx, vy).map { Measure(ckey(plan, e.t, it.key), it.what, it.est) }
        val width = Measure("w", { tx -> tx.measure_width }, w)
        val height = Measure("h", { tx -> tx.measure_height }, h)
        if (!plan) return when (e.t) {
            "D" -> listOf(width, height, hx, Measure("p", { tx -> tx.measure_reveal_depth }, null))
            "C" -> listOf(width, hx, Measure("p", { tx -> tx.measure_projection_wall }, null))
            "B" -> listOf(Measure("d", { tx -> tx.measure_drop_below_ceiling }, b - e.y0), hx, Measure("p", { tx -> tx.measure_projection_wall }, null))
            "N" -> listOf(width, height, hx, vy, Measure("p", { tx -> tx.measure_depth_into_wall }, null))
            // a loft hangs from the ceiling: what matters is how high its underside is
            "L" -> listOf(width, Measure("h", { tx -> tx.measure_loft_height }, h), hx,
                Measure("s", { tx -> tx.measure_underside_floor }, e.y0), Measure("p", { tx -> tx.measure_loft_depth }, null))
            // a Switch plate (a WALL's S): from the floor, never from the ceiling, even in the upper half
            "S" -> listOf(width, height, hx, Measure("s", { tx -> tx.measure_from_floor }, bo))
            else -> listOf(width, height, hx, vy) +
                (if (e.t == "W" || e.t == "O") listOf(Measure("p", { tx -> tx.measure_reveal_depth }, null)) else emptyList())
        }
        val base = listOf(Measure("w", { tx -> tx.measure_width_left_right }, w), Measure("h", { tx -> tx.measure_depth_front_back }, h), hx, vy)
        return when (e.t) {
            // the FLOOR's S is a Step
            "S" -> base + Measure("p", { tx -> tx.measure_height }, null)
            "B" -> base + Measure("p", { tx -> tx.measure_drop_below_ceiling }, null)
            else -> base
        }
    }

    /**
     * The checklist: A MARK TOUCHING A BOUNDARY HAS NOTHING TO MEASURE THERE
     * (Amit, 2026-10-10: "any measurement when touching line or floor should
     * not have from floor or from left corner etc as it will be zero by
     * default"). A point keeps its offsets: they run to its centre.
     */
    fun measures(s: String, e: Mark, a: Double, b: Double): List<Measure> {
        val cE = isPoint(e.t)
        return measures0(s, e, a, b).filter { m -> !(m.key in OFFS && m.est != null && m.est < ZERO && !cE) }
    }

    /**
     * WHAT A CLIENT WISH IS ASKED ([MarkDims.wished]; Amit, 15 Dec 2026, "1: Its size only"; DESIGN-imagemeter §33):
     * of its type's BOX checklist ([rect0]), the width, the height and the depth -- the keys S5 shows as a wish's size
     * (`asis_view.js` `wishSize`: `w` `h` `p`, never a drop, so not a ceiling's `p`) -- and a Curtain track's width
     * alone. Never a place figure. For every other mark [rect0] is what [measures] filters, and none of the three is
     * a place it drops.
     *
     * A FOUR-CORNER WISH IS ASKED ITS FOUR SIDES (Amit, 16 Dec 2026, his phone test of 0.3.387: its "edges does not
     * show any inputable text box which will accept measurements"; DESIGN-imagemeter §34, which turns §33 w20 round):
     * the sides in the place of its box's width and height, under the keys a Survey four-corner mark's sides have
     * ([Quad.SIDES]), and its depth where its type has one -- as [Quad.asked] asks a Survey mark, without the diagonal
     * (how a surveyed shape is closed, no part of a wished size) and without a place. A width or a height its box was
     * given before stays in the record and is asked again when it is made a Rectangle.
     *
     * A VENDOR'S SUGGESTION ([MarkDims.suggested]) is asked as a wish is, and A SUGGESTED POINT ASKS NO FIGURE
     * (DESIGN-imagemeter §37 choice 7: "a suggested point (electric, light, switch, LV, plumbing) asks no figure"): a
     * point's checklist holds offsets alone, so it is asked nothing already; a wall's Switch (S), drawn as a box, is
     * asked nothing when suggested. A wished S keeps its width and height, as before.
     */
    fun wishMeasures(s: String, e: Mark, a: Double, b: Double): List<Measure> {
        if (e.t == "S" && MarkTypes.kindOf(s) == MarkTypes.WALL && MarkDims.suggested(e)) return emptyList()
        val size = rect0(s, e, a, b).filter { m ->
            m.key == "w" || e.t != "CTR" && (m.key == "h" || m.key == "p" && MarkTypes.kindOf(s) != MarkTypes.CEIL)
        }
        if (Quad.of(e) == null) return size
        return measures0(s, e, a, b).filter { it.key in Quad.SIDES } + size.filter { it.key == "p" }
    }

    /**
     * A mark dragged: [part] "body" moves it whole (kept on the surface);
     * otherwise any of l r t b resize that edge (never under [MIN_SIZE]).
     * [o] is the mark as it was when the drag started.
     *
     * A CORNER PART, q0 … q3 ([Quad.PARTS]; port 63 slice Q1, DESIGN-quad §3.2), moves that one corner of the mark's
     * four -- the box's own four on a mark with no `quad` -- with no snap at all ([Quad.drag], tol 0: a nudge never
     * snaps, and a drag snaps in [snapMark]); false, and the corner where it last was, when the shape would be refused.
     * On a four-corner mark "body" and l r t b work on the BOX as ever: its shape is stored as parts of the box and
     * rides (or stretches) with it.
     */
    fun moveMark(e: Mark, o: Mark, part: String, dx: Double, dy: Double, a: Double, b: Double): Boolean {
        // A LOCKED MARK DOES NOT MOVE (v52 slice 8): neither a drag, a nudge nor a tab; the caller says why
        if (isLocked(e)) return false
        Quad.cornerOf(part)?.let { i -> return Quad.drag(e, o, i, dx, dy, a, b, 0.0) != null }
        if (part == "body") {
            val w = o.x1 - o.x0; val h = o.y1 - o.y0
            e.x0 = max(0.0, min(a - w, o.x0 + dx)); e.x1 = e.x0 + w
            e.y0 = max(0.0, min(b - h, o.y0 + dy)); e.y1 = e.y0 + h
            return true
        }
        if ('l' in part) e.x0 = max(0.0, min(o.x1 - MIN_SIZE, o.x0 + dx))
        if ('r' in part) e.x1 = min(a, max(o.x0 + MIN_SIZE, o.x1 + dx))
        if ('b' in part) e.y0 = max(0.0, min(o.y1 - MIN_SIZE, o.y0 + dy))
        if ('t' in part) e.y1 = min(b, max(o.y0 + MIN_SIZE, o.y1 + dy))
        return true
    }

    /** On a DRAG only (never a button nudge): within [SNAP] of a boundary, onto it. A corner part (q0 … q3) snaps as a
     *  dragged corner does ([Quad.drag]) with [SNAP] as its snapping distance: straight onto a neighbour's line within
     *  5°, else onto the face's edge -- and stays where it is if that would break the shape. */
    fun snapMark(e: Mark, part: String, a: Double, b: Double) {
        if (isLocked(e)) return
        Quad.cornerOf(part)?.let { i -> Quad.drag(e, e.copy(), i, 0.0, 0.0, a, b, SNAP); return }
        val w = e.x1 - e.x0; val h = e.y1 - e.y0
        if (part == "body") {
            if (e.x0 < SNAP) { e.x0 = 0.0; e.x1 = w } else if (a - e.x1 < SNAP) { e.x1 = a; e.x0 = a - w }
            if (e.y0 < SNAP) { e.y0 = 0.0; e.y1 = h } else if (b - e.y1 < SNAP) { e.y1 = b; e.y0 = b - h }
            return
        }
        if ('l' in part && e.x0 < SNAP) e.x0 = 0.0
        if ('r' in part && a - e.x1 < SNAP) e.x1 = a
        if ('b' in part && e.y0 < SNAP) e.y0 = 0.0
        if ('t' in part && b - e.y1 < SNAP) e.y1 = b
    }

    // ------------------------------------------------------------- the whole room

    /** One surface: its four lines (two view-pixel points each), which were set by hand, and its marks.
     *  [extra]: the surface's keys this build does not read as fields (a later build's `ref`; and this
     *  build's [LINES_LOCK] and [SEQ]), kept and written back as they came -- replaced by a
     *  new map, never changed in place, as a Mark's. */
    class Surface(val lines: MutableMap<String, Array<DoubleArray>>, val set: MutableMap<String, Boolean>,
                  val marks: MutableList<Mark>, var extra: Map<String, Any?> = emptyMap(),
                  /** The Tapes, Lines and areas on it (v52 slice 9), in the order drawn: the file's `meas`. */
                  val meas: MutableList<Meas> = mutableListOf(),
                  /** The file carried a `meas` key (even an empty one): it is written back whether or not any are left. */
                  var measKey: Boolean = false,
                  /** The dimension chains on it (v52 slice 11), in the order drawn: the file's `chains`. */
                  val chains: MutableList<Chain> = mutableListOf(),
                  /** The file carried a `chains` key (even an empty one): written back whether or not any are left. */
                  var chainsKey: Boolean = false) {
        fun done() = SLOTS.all { set[it] == true }
        fun copy() = Surface(lines.mapValues { (_, l) -> Array(2) { l[it].copyOf() } }.toMutableMap(),
            set.toMutableMap(), marks.map { it.copy() }.toMutableList(), extra, meas.map { it.copy() }.toMutableList(), measKey,
            chains.map { it.copy() }.toMutableList(), chainsKey)
    }

    /**
     * A TAPE, A LINE OR AN AREA ON A SURFACE (v52 slice 9; Amit, 14 Oct 2026 11:48 IST: "add one more tool called as
     * Tape which act as a actual tape and can plot measurements like a real tape measure . keep this measure tool as
     * marking and as usual its measurements can be given by disto or manual"; 20:45: "one tape measure like anothr is
     * actual marking simple line"). [kind] is "tape", "line" or "area" (SurveyMeas); [pts] its points in the surface's
     * mm -- two for a tape or a Line, three or more corners for an area; [code] F-T1 (a tape) or F-M1 (a Line or an
     * area), numbered apart per prefix. [extra]: its `locked` flag and whatever else the file carried, kept as it came
     * and REPLACED, never changed in place, as a [Mark]'s. Saved in the surface's `meas`, exactly the prototype's shape.
     */
    class Meas(val id: String, val kind: String, val code: String, val pts: MutableList<DoubleArray>,
               var extra: Map<String, Any?> = emptyMap()) {
        fun copy() = Meas(id, kind, code, pts.map { it.copyOf() }.toMutableList(), extra)
    }

    /**
     * A DIMENSION CHAIN ON A SURFACE (v52 slice 11, items 7 and 14; Amit, 13 Oct 2026 19:20 IST: "where is simple line
     * measure tool and divider?" -- the divider being a chain "along with capacity for derived measurements and entered
     * measurements via disto or keyboard entry"). [axis] "x" (along the face) or "y" (up it), fixed by its first two
     * taps; [nodes] its points in the surface's mm, in order along that axis, sharing the other coordinate; [snaps] what
     * each point snapped onto ("FD1 right", "left corner", or null). Its code is CODE + "K" + n (FK1), never handed out
     * twice; its readings are <code>.1 … <code>.n, one per segment, and <code>.t, the total (SurveyChain). [extra]: its
     * `locked` flag and whatever else the file carried, REPLACED, never changed in place, as a [Mark]'s. Saved in the
     * surface's `chains` -- exactly the prototype's {id, code, axis, locked, nodes, snaps}.
     */
    class Chain(val id: String, val code: String, val axis: String, val nodes: MutableList<DoubleArray>,
                val snaps: MutableList<String?> = MutableList(nodes.size) { null },
                var extra: Map<String, Any?> = emptyMap()) {
        fun copy() = Chain(id, code, axis, nodes.map { it.copyOf() }.toMutableList(), snaps.toMutableList(), extra)
    }

    /** Every surface, and the site readings keyed "<code>.<measure key>", mm. [extra] and
     *  [extraSurfaces]: the file's top-level keys and its surfaces this build does not read,
     *  kept and written back as they came (SurveyPrepFile). */
    class Prep(val surfaces: MutableMap<String, Surface>, val actual: MutableMap<String, Double>,
               val extra: Map<String, Any?> = emptyMap(), val extraSurfaces: Map<String, Any?> = emptyMap()) {
        fun surface(s: String): Surface = surfaces.getValue(s)
        fun done(): Boolean = SURFACES.all { surfaces[it]?.done() == true }
        fun copy() = Prep(surfaces.mapValues { it.value.copy() }.toMutableMap(), actual.toMutableMap(), extra, extraSurfaces)

        /** Every mark now reaching past its face, at the room size [l] x [w] x [h], IN THE ORDER THE SURFACES ARE SHOWN
         *  ([SurfaceOrder.DISPLAY]: front, right, left, back, floor, ceiling) -- the list is only ever read for the
         *  screen ([outsideNote] names its first), so it follows the tabs and not the stored order. */
        fun outside(l: Double, w: Double, h: Double): List<Pair<String, Mark>> = SurfaceOrder.DISPLAY.flatMap { s ->
            // in the face's own size: measured through its reference when that squares it (v52 slice 12)
            val ab = sizeOf(s, this, l, w, h)
            (surfaces[s]?.marks ?: emptyList<Mark>()).filter { outOf(it, ab[0], ab[1]) }.map { s to it }
        }

        /** The one line the screen shows for them: the first, and how many more. Null when none. */
        fun outsideNote(tx: Tx, l: Double, w: Double, h: Double): String? {
            val o = outside(l, w, h); if (o.isEmpty()) return null
            val code = o[0].second.code
            return if (o.size > 1) tx.sp_x_outside_face_more(code = code, n = (o.size - 1).toString()) else outNote(tx, code)
        }

        /** The surface and mark a reading key belongs to. */
        fun markOf(code: String): Pair<String, Mark>? {
            for (s in SURFACES) surfaces[s]?.marks?.firstOrNull { code.startsWith(it.code + ".") }?.let { return s to it }
            return null
        }

        fun markById(id: String): Pair<String, Mark>? {
            for (s in SURFACES) surfaces[s]?.marks?.firstOrNull { it.id == id }?.let { return s to it }
            return null
        }

        /** The surface and Tape / Line / area a reading key belongs to (F-M1.len, F-M2.per). */
        fun measOf(code: String): Pair<String, Meas>? {
            for (s in SURFACES) surfaces[s]?.meas?.firstOrNull { code.startsWith(it.code + ".") }?.let { return s to it }
            return null
        }

        fun measById(id: String): Pair<String, Meas>? {
            for (s in SURFACES) surfaces[s]?.meas?.firstOrNull { it.id == id }?.let { return s to it }
            return null
        }

        /** The surface and chain a reading key belongs to (FK1.2, FK1.t; v52 slice 11). */
        fun chainOf(code: String): Pair<String, Chain>? {
            for (s in SURFACES) surfaces[s]?.chains?.firstOrNull { code.startsWith(it.code + ".") }?.let { return s to it }
            return null
        }

        fun chainById(id: String): Pair<String, Chain>? {
            for (s in SURFACES) surfaces[s]?.chains?.firstOrNull { it.id == id }?.let { return s to it }
            return null
        }

        /**
         * WHAT OWNS A READING KEY, A MARK OR A LINE (v52 slice 9): FD1.w is FD1's, F-M1.len is F-M1's. Null when
         * nothing here does -- the test ↶ and the readings sync use to keep a reading only while its owner is there.
         */
        fun ownerOf(code: String): Item? {
            markOf(code)?.let { (s, e) -> return Item(s, e.id, e.code, "mark", isLocked(e), past = MarkLife.pastExisting(e)) }
            measOf(code)?.let { (s, m) -> return Item(s, m.id, m.code, "meas", isLocked(m), m.kind) }
            // a chain owns FK1.1 … FK1.n and FK1.t (v52 slice 11): ↶ and the readings sync keep them while it is there
            chainOf(code)?.let { (s, c) -> return Item(s, c.id, c.code, SurveyChain.KIND, isLocked(c)) }
            return null
        }

        /** Any item by its id: a mark, a Tape / Line / area, or a chain. */
        fun itemById(id: String): Item? {
            markById(id)?.let { (s, e) -> return Item(s, e.id, e.code, "mark", isLocked(e), past = MarkLife.pastExisting(e)) }
            measById(id)?.let { (s, m) -> return Item(s, m.id, m.code, "meas", isLocked(m), m.kind) }
            chainById(id)?.let { (s, c) -> return Item(s, c.id, c.code, SurveyChain.KIND, isLocked(c)) }
            return null
        }

        /**
         * A reading key's line of the checklist, wherever it is: its surface and its [Measure] -- a mark's (with the
         * surface's size from [ab]) or a Line's / an area's ([SurveyMeas.measures]). Null for a key nothing asks for.
         */
        fun readingOf(code: String, ab: (String) -> DoubleArray): Pair<String, Measure>? {
            markOf(code)?.let { (s, e) -> val z = ab(s)
                return measures(s, e, z[0], z[1]).firstOrNull { e.code + "." + it.key == code }?.let { s to it } }
            measOf(code)?.let { (s, m) -> return SurveyMeas.measures(m).firstOrNull { m.code + "." + it.key == code }?.let { s to it } }
            chainOf(code)?.let { (s, c) -> return SurveyChain.measures(c).firstOrNull { c.code + "." + it.key == code }?.let { s to it } }
            return null
        }

        /** After a reading under [code], the next one still missing on the same thing (a mark's, or null for a Line). */
        fun nextAfter(code: String, ab: (String) -> DoubleArray): String? {
            markOf(code)?.let { (s, e) -> val z = ab(s); return nextOpen(s, e, code, z[0], z[1]) }
            measOf(code)?.let { (_, m) -> return nextOpen(m, code) }
            // a chain's segments in order, then its total -- unless the laser gives the total (v52 slice 11)
            chainOf(code)?.let { (s, c) -> val z = ab(s); return nextOpen(c, code, z[0], z[1]) }
            return null
        }

        /**
         * A NEW TAPE, LINE OR AREA on [s] through [pts] (mm, kept to 0.1 mm), unlocked, with the next code of its
         * prefix -- F-T… for a tape, F-M… for a Line or an area, counted apart and never handed out twice
         * ([claimCode] with [SurveyMeas.seqKey]).
         */
        fun addMeas(s: String, kind: String, pts: List<DoubleArray>, id: String): Meas {
            val m = Meas(id, kind, claimCode(s, SurveyMeas.seqKey(kind)),
                pts.map { doubleArrayOf(Math.round(it[0] * 10) / 10.0, Math.round(it[1] * 10) / 10.0) }.toMutableList(),
                linkedMapOf<String, Any?>(LOCKED to false))
            surface(s).meas.add(m)
            return m
        }

        /**
         * A new mark on [s]: its type's default box, and the next code -- see [nextCode]: a code is
         * never handed out twice, not even after its mark was deleted. [sub] (port 62 slice L5; index61c2.html 5864,
         * `...T53.newFields(t, kind)`): the sub-kind it is placed as -- its box is that sub-kind's, and it is STORED
         * only when it is not the type's first ([MarkTypes.subToStore]), so a mark of the default kind has no `sub`.
         */
        fun addMark(s: String, t: String, a: Double, b: Double, id: String, sub: String? = null): Mark {
            val d = defaults(s, t, a, b, sub)
            return Mark(id, t, claimCode(s, t), d[0], d[1], d[2], d[3], MarkTypes.withSub(emptyMap(), t, s, sub)).also { surface(s).marks.add(it) }
        }

        /** The highest number type [t]'s code has had on [s]: the surface's [SEQ], or a code still there. COUNTED PER
         *  TOKEN (port 62 slice L5; T53.nextCode): [t] is the WHOLE letter run, so FP1 and FPLB1, FL1 and FLV1, FS1 and
         *  FSAN1, FC1 and FCRP1 never share a number -- only marks whose type IS [t] are read, never a code by its
         *  first letter. */
        fun highest(s: String, t: String): Int {
            val head = CODE.getValue(s) + t; val sf = surface(s)
            // a mark type's letter, or a Tape's "-T" / a Line's "-M" (v52 slice 9): those count the surface's meas; "K"
            // (v52 slice 11, never a mark letter -- SurveyChainTest asserts it) counts its chains
            val codes = if (t.startsWith("-")) sf.meas.filter { SurveyMeas.seqKey(it.kind) == t }.map { it.code }
                        else if (t == SurveyChain.LETTER) sf.chains.map { it.code }
                        else sf.marks.filter { it.t == t }.map { it.code }
            val there = codes.filter { it.startsWith(head) }.mapNotNull { it.removePrefix(head).toIntOrNull() }.maxOrNull() ?: 0
            val seen = ((sf.extra[SEQ] as? Map<*, *>)?.get(t)).let { v ->
                when (v) { is Number -> v.toDouble(); is String -> v.toDoubleOrNull(); else -> null } }?.takeIf { it.isFinite() }?.toInt() ?: 0
            return max(there, seen)
        }

        /**
         * The next code of type [t] on [s] (FW1, FW2 …): one past the highest EVER handed out there
         * ([highest]), so a deleted mark's code -- and the readings the web may still hold under it --
         * never comes back on a new mark (v52 slice 8). Only looks; [claimCode] takes it.
         */
        fun nextCode(s: String, t: String): String = CODE.getValue(s) + t + (highest(s, t) + 1)

        /** [nextCode], recorded in the surface's [SEQ] so it is never handed out again. */
        fun claimCode(s: String, t: String): String {
            val n = highest(s, t) + 1; val sf = surface(s)
            val seq = LinkedHashMap<String, Any?>().apply { (sf.extra[SEQ] as? Map<*, *>)?.forEach { (k, v) -> if (k is String) put(k, v) } }
            seq[t] = n
            sf.extra = withKey(sf.extra, SEQ, seq)
            return CODE.getValue(s) + t + n
        }

        /**
         * A NEW CHAIN on [s] along [axis] through [nodes] (mm, kept to 0.01 mm as sp.js kFinish), each with what it snapped
         * onto, unlocked, with the next chain code there -- FK1, FK2 …, never handed out twice ([claimCode] with "K").
         */
        fun addChain(s: String, axis: String, nodes: List<DoubleArray>, snaps: List<String?>, id: String): Chain {
            val c = Chain(id, claimCode(s, SurveyChain.LETTER), if (axis == "y") "y" else "x",
                nodes.map { n -> doubleArrayOf(Math.round(n[0] * 100) / 100.0, Math.round(n[1] * 100) / 100.0) }.toMutableList(),
                MutableList(nodes.size) { snaps.getOrNull(it) }, linkedMapOf<String, Any?>(LOCKED to false))
            surface(s).chains.add(c)
            return c
        }

        /** A new mark of type [t] on [s] where the finger is, ([x], [y]) mm: [placeAt], numbered as [addMark], and of
         *  the sub-kind [sub] as [addMark]'s. [sub] IS THE SUB-KIND REMEMBERED FOR THE KIND OF SURFACE [s] IS -- the
         *  surface the mark LANDS on, which on the 360 need not be the open tab's (the L5 review, finding 2; the
         *  page's addElAt, index61c2.html 5922-5926, asks `T53.newFields(t, tkind(s))` and `defaults(s, …)` with the
         *  landed surface). It is read against [s] alone, and an id can be a sub-kind of two kinds of surface (a
         *  Plumbing point's `cold`: the wall's first, the floor's third), so another kind's id is stored if it
         *  happens to be one of this kind's too: the caller asks its memory with [s] ([PhaseTools.place]). */
        fun addMarkAt(s: String, t: String, x: Double, y: Double, a: Double, b: Double, id: String, sub: String? = null): Mark {
            val d = placeAt(t, s, x, y, a, b, sub)
            return Mark(id, t, claimCode(s, t), d[0], d[1], d[2], d[3], MarkTypes.withSub(emptyMap(), t, s, sub)).also { surface(s).marks.add(it) }
        }

        /** A mark -- or a Tape, a Line, an area (v52 slice 9), a chain (slice 11) -- and its readings go together: F-M1
         *  takes F-M1.len and nothing else. A LOCKED one is not deleted (v52 slice 8): false, nothing changed. NOR IS A
         *  MARK PAST EXISTING, EVER (port 62 slice L2; the prototype's interceptDelete, index61c2.html 2940-2946): a wish
         *  is dropped through its sheet, with its why, and a Dropped mark is restored -- [MarkLife.deleteAct] says which,
         *  and no path through here takes one away. A Note has no state and is deleted like an Existing mark. UNDER
         *  LAYERS ([stage] a gate, [Layers.isGate]) A MARK IS DELETED UNTIL FREEZE, whatever state an older build
         *  stored (Amit, 18 Dec 2026: "Any mark until Freeze"; DESIGN-imagemeter §37): only the lock refuses here, a
         *  frozen room is refused before the call ([PhaseTools.delOk]). */
        fun deleteMark(id: String, stage: Int? = null): Boolean {
            for (s in SURFACES) {
                val sf = surfaces[s] ?: continue
                val m = sf.marks.firstOrNull { it.id == id }
                if (m != null) {
                    if (isLocked(m) || (!Layers.isGate(stage) && MarkLife.pastExisting(m))) return false
                    recordCodes(s, listOf(m))
                    sf.marks.remove(m)
                    actual.keys.removeAll { it.startsWith(m.code + ".") }
                    return true
                }
                val q = sf.meas.firstOrNull { it.id == id }
                if (q != null) {
                    if (isLocked(q)) return false
                    recordTypes(s, listOf(SurveyMeas.seqKey(q.kind)))
                    sf.meas.remove(q)
                    actual.keys.removeAll { it.startsWith(q.code + ".") }
                    return true
                }
                // a chain (v52 slice 11) takes FK1.1 … FK1.n and FK1.t, and nothing of FK10's or FD1's
                val c = sf.chains.firstOrNull { it.id == id } ?: continue
                if (isLocked(c)) return false
                recordTypes(s, listOf(SurveyChain.LETTER))
                sf.chains.remove(c)
                actual.keys.removeAll { it.startsWith(c.code + ".") }
                return true
            }
            return false
        }

        /**
         * EVERYTHING DRAWN ON A SURFACE, AS ONE LIST (v52 slice 8): what a clear, a count, Lock all and
         * Start over walk: the marks, then the Tapes, Lines and areas (slice 9); the chains (slice 11) join
         * here and in [dropUnlocked], and nothing that walks them changes.
         */
        fun itemsOf(s: String): List<Item> = surface(s).let { sf ->
            sf.marks.map { Item(s, it.id, it.code, "mark", isLocked(it), past = MarkLife.pastExisting(it)) } +
                sf.meas.map { Item(s, it.id, it.code, "meas", isLocked(it), it.kind) } +
                sf.chains.map { Item(s, it.id, it.code, SurveyChain.KIND, isLocked(it)) } }

        /** Every UNLOCKED item on [s] taken away (its readings are the caller's: [SurveyPrepEdit.clearItems]) -- but
         *  never a mark past Existing (port 62 slice L2; the prototype's spared, index61c2.html 2789): a wish is dropped
         *  one by one, with its why, never swept away. What stays is what [MarkLife.spared] says. */
        fun dropUnlocked(s: String) {
            val sf = surface(s)
            recordCodes(s, sf.marks.filter { !MarkLife.spared(it) })
            sf.marks.removeAll { !MarkLife.spared(it) }
            recordTypes(s, sf.meas.filter { !isLocked(it) }.map { SurveyMeas.seqKey(it.kind) })
            sf.meas.removeAll { !isLocked(it) }
            recordTypes(s, sf.chains.filter { !isLocked(it) }.map { SurveyChain.LETTER })
            sf.chains.removeAll { !isLocked(it) }
        }

        /**
         * Before marks go, their codes are written into the surface's [SEQ] where it does not already
         * hold them (a file from before slice 8 has no [SEQ]), so the next [nextCode] still runs past them.
         * Writes nothing when it already does.
         */
        fun recordCodes(s: String, gone: Collection<Mark>) = recordTypes(s, gone.map { it.t })

        /** [recordCodes] by the [SEQ] keys themselves: mark letters, or "-T" / "-M" for Tapes and Lines. */
        fun recordTypes(s: String, types: Collection<String>) {
            val sf = surface(s)
            val seq = LinkedHashMap<String, Any?>().apply { (sf.extra[SEQ] as? Map<*, *>)?.forEach { (k, v) -> if (k is String) put(k, v) } }
            var any = false
            for (t in types.distinct()) {
                val n = highest(s, t)
                val had = (seq[t] as? Number)?.toInt() ?: (seq[t] as? String)?.toDoubleOrNull()?.toInt() ?: 0
                if (n > had) { seq[t] = n; any = true }
            }
            if (any) sf.extra = withKey(sf.extra, SEQ, seq)
        }

        /** The reading keys of a mark, in checklist order -- a Client wish's, its own size alone ([wishMeasures]). */
        fun keysOf(s: String, e: Mark, a: Double, b: Double): List<String> =
            (if (MarkDims.wished(e)) wishMeasures(s, e, a, b) else measures(s, e, a, b)).map { e.code + "." + it.key }

        /** The next of a mark's readings still missing after [after] (wrapping), or null when all are in. */
        fun nextOpen(s: String, e: Mark, after: String?, a: Double, b: Double): String? = nextOf(keysOf(s, e, a, b), after)

        /** A Line's reading key (F-M1.len), an area's (F-M2.per); a tape has none (v52 slice 9). */
        fun keysOf(m: Meas): List<String> = SurveyMeas.measures(m).map { m.code + "." + it.key }

        /** [nextOpen] for a Tape, a Line or an area: its one key while unread, else null. */
        fun nextOpen(m: Meas, after: String?): String? = nextOf(keysOf(m), after)

        /** A chain's reading keys, FK1.1 … FK1.n then FK1.t (v52 slice 11). */
        fun keysOf(c: Chain): List<String> = SurveyChain.measures(c).map { c.code + "." + it.key }

        /** THE D2 FLOW ON A CHAIN (sp.js nextOpen): its segments in order, then its total -- skipped when the chain runs
         *  edge to edge on the [a] x [b] face, where the laser gives the total (SurveyChain.laser). */
        fun nextOpen(c: Chain, after: String?, a: Double, b: Double): String? = nextOf(SurveyChain.openKeys(c, a, b), after)

        private fun nextOf(ks: List<String>, after: String?): String? {
            val i = if (after != null) ks.indexOf(after) else -1
            return ks.drop(i + 1).firstOrNull { actual[it] == null } ?: ks.firstOrNull { actual[it] == null }
        }
    }

    /** One thing drawn on a surface, as a clear or a lock sees it: where, which, its code, what kind ("mark", "meas",
     *  "chain" -- v52 slice 11), whether it is locked, and for a "meas" whether it is a "tape", a "line" or an "area".
     *  [past] (port 62 slice L2): a mark past Existing, which no delete and no clear takes; [spared]: what a clear and
     *  Start over keep -- every locked item and every mark past Existing ([MarkLife.spared]). */
    class Item(val s: String, val id: String, val code: String, val kind: String, val locked: Boolean, val measKind: String? = null,
               val past: Boolean = false) {
        val spared: Boolean get() = locked || past
    }

    // ------------------------------------------------------ older points made spots

    /** What [normPoints] did: the prep converted (a copy), how many points it re-centred, one log line per
     *  change, and whether anything at all changed (a re-centred box, or a reading converted or removed). */
    class Recentred(val prep: Prep, val points: Int, val log: List<String>, val changed: Boolean = points > 0)

    /** The mark extra holding the size a point's edge readings are converted with (its measured, else its
     *  box's, width and height when it was re-centred), so an edge reading arriving LATER still converts. */
    const val WAS = "was"
    /** The mark extra holding the centre figures this phone itself made from an edge reading, so a newer
     *  edge reading for the same point replaces the phone's own conversion and nothing else. */
    const val CONV = "conv"

    private fun mmText(v: Double): String = if (v == Math.rint(v)) v.toLong().toString() else (Math.round(v * 10) / 10.0).toString()

    private fun numOf(v: Any?): Double? = when (v) {
        is Number -> v.toDouble().takeIf { it.isFinite() }
        is String -> v.toDoubleOrNull()?.takeIf { it.isFinite() }
        else -> null
    }

    /**
     * AN OLDER POINT BECOMES A SPOT, AND ITS READINGS GO WITH IT (v52, sp.js normPoints; Amit,
     * 11 Oct 2026 20:35: "electric points are spots . dont let them resize. have its da 50 mm.").
     * APK 0.3.212 stored a point as a 150 x 150 box (S5 may hold any size) and measured a wall
     * point to its EDGE under l, r, s, t, w, h. Every point whose box is not [SPOT] square is
     * made a [SPOT] square at its own centre, and the size its readings convert with is kept on
     * the mark as [WAS]. Then, FOR EVERY POINT THAT STILL CARRIES AN EDGE KEY -- whatever its box,
     * because an edge reading can arrive after the box was converted (a web reading pulled later,
     * a conflict handing the server's value back, a second phone still on 0.3.212):
     *  - on a wall, a reading to its edge becomes the figure to its centre under its own key:
     *    l / r plus half its MEASURED width (else [WAS], else the box's), s / t plus half its
     *    measured height (else [WAS], else the box's) -- l to cl, r to cr, s to cs, t to ct;
     *  - on the floor or ceiling a Bulb or a Fan was already measured to its centre, so its
     *    l, r, f, k move to cl, cr, cf, ck UNCHANGED; an Electric point keeps l, r, f, k;
     *  - on the floor or ceiling EVERY OTHER POINT -- a Plumbing point, a Low-voltage point (port 62 slice L5,
     *    its review) -- converts as on a wall, l / r plus half its width and f / k plus half its height: no build
     *    ever measured one to its centre under l, r, f, k, so such a reading is an edge reading, and that is what
     *    the prototype's normPoints (`toC=plan&&e.t==='P'`, index61c2.html 4950) and S5's /projects make of it;
     *  - its w and h, which a spot does not have, are taken out;
     *  - A FIGURE ALREADY UNDER THE CENTRE KEY IS NEVER OVERWRITTEN (staff on S5 typing to the
     *    centre while an old phone still sent the edge): the edge reading is then only removed --
     *    UNLESS that figure is still exactly the one this phone made from an earlier edge reading
     *    (recorded as [CONV]): the edge reading in hand is newer than that one, so it replaces it.
     * Pure, on a copy; the edge keys are consumed, so running it again changes nothing.
     */
    fun normPoints(p: Prep): Recentred {
        val out = p.copy(); val act = out.actual; val log = mutableListOf<String>(); var n = 0; var any = false
        for (s in SURFACES) {
            val sf = out.surfaces[s] ?: continue
            for (i in sf.marks.indices) {
                val e = sf.marks[i]
                if (!isPoint(e.t)) continue
                val bw = e.x1 - e.x0; val bh = e.y1 - e.y0
                val boxed = !(abs(bw - SPOT) < .01 && abs(bh - SPOT) < .01)
                val plan = isPlan(s)
                fun key(k: String) = e.code + "." + k
                val wasL = e.extra[WAS] as? List<*>
                val was = if (wasL != null && wasL.size == 2) { val a = numOf(wasL[0]); val b = numOf(wasL[1]); if (a != null && b != null) doubleArrayOf(a, b) else null } else null
                val conv = LinkedHashMap<String, Double>()
                (e.extra[CONV] as? Map<*, *>)?.forEach { (k, v) -> val d = numOf(v); if (k is String && d != null) conv[k] = d }
                val mw = act[key("w")] ?: (if (!boxed) was?.get(0) else null) ?: bw
                val mh = act[key("h")] ?: (if (!boxed) was?.get(1) else null) ?: bh
                val changes = mutableListOf<String>()
                if (e.code.isNotEmpty()) {
                    // already to its centre on a plan: the page's Bulb (`toC`), and the phone's own Fan (v52 slice 4)
                    val toC = plan && (e.t == "P" || e.t == "F")
                    if (!(plan && e.t == "E")) for (k in if (plan) listOf("l", "r", "f", "k") else listOf("l", "r", "s", "t")) {
                        val v0 = act[key(k)] ?: continue
                        val v = Math.round((v0 + (if (toC) 0.0 else (if (k == "l" || k == "r") mw else mh) / 2)) * 10) / 10.0
                        val ck = ckey(plan, e.t, k); val to = key(ck)
                        val kept = act[to]
                        val own = kept != null && conv[ck]?.let { abs(it - kept) < 1e-6 } == true
                        if (kept == null || own) { act[to] = v; conv[ck] = v }
                        act.remove(key(k))
                        changes.add(when {
                            kept == null -> "${key(k)} ${mmText(v0)} -> $to ${mmText(v)}"
                            own -> "${key(k)} ${mmText(v0)} -> $to ${mmText(v)}, replacing this phone's earlier ${mmText(kept!!)}"
                            else -> "${key(k)} ${mmText(v0)} removed, $to ${mmText(kept!!)} kept"
                        })
                    }
                    for (k in listOf("w", "h")) act.remove(key(k))?.let { changes.add("${key(k)} ${mmText(it)} removed") }
                }
                if (!boxed && changes.isEmpty()) continue
                any = true
                val cx = (e.x0 + e.x1) / 2; val cy = (e.y0 + e.y1) / 2
                val extra = LinkedHashMap<String, Any?>(e.extra)
                if (boxed) extra[WAS] = listOf(mw, mh)
                if (conv.isNotEmpty()) extra[CONV] = LinkedHashMap<String, Any?>(conv)
                sf.marks[i] = if (boxed) Mark(e.id, e.t, e.code, cx - SPOT / 2, cx + SPOT / 2, cy - SPOT / 2, cy + SPOT / 2, extra)
                              else Mark(e.id, e.t, e.code, e.x0, e.x1, e.y0, e.y1, extra)
                if (boxed) {
                    n++
                    log.add("$s ${e.code}: ${bw.roundToInt()} x ${bh.roundToInt()} re-centred to a 50 mm spot at (${mmText(cx)}, ${mmText(cy)})" +
                        (if (changes.isEmpty()) "" else "; " + changes.joinToString("; ")))
                } else log.add("$s ${e.code}: a later edge reading converted; " + changes.joinToString("; "))
            }
        }
        return Recentred(out, n, log, any)
    }

    // ------------------------------------------------------ the photo box

    /**
     * Screen pixels per picture pixel at zoom 1: the WHOLE picture inside a
     * [bw] x [bh] box, letterboxed along whichever side has room to spare.
     */
    fun fitScale(bw: Double, bh: Double, iw: Double, ih: Double): Double =
        if (iw <= 0 || ih <= 0 || bw <= 0 || bh <= 0) 1.0 else min(bw / iw, bh / ih)

    // ------------------------------------------------- reopening a kept capture

    const val MM_PER_IN = 25.4

    /**
     * The laser L, W, H to reopen a KEPT capture's survey prep with, mm. The
     * sizes saved with the prep win: they are what its lines were squared to,
     * and reopening on anything else would move every mark's numbers. A
     * capture with no saved prep falls to the sizes stored on the capture
     * (inches, as the queue keeps them). Null when either gives no valid size.
     */
    fun reopenSize(saved: DoubleArray?, lengthIn: Double, widthIn: Double, heightIn: Double): DoubleArray? {
        if (saved != null && saved.size == 3 && saved.all { valid(it) }) return saved.copyOf()
        val mm = doubleArrayOf(lengthIn * MM_PER_IN, widthIn * MM_PER_IN, heightIn * MM_PER_IN)
        return if (mm.all { valid(it) }) mm else null
    }

    /**
     * Whether a capture's kept 360 (and its survey prep) may be removed from
     * the phone to free space: only once the bench has its own copy. Before
     * that, the local file is the ONLY copy and the upload still needs it.
     */
    fun localCopyRemovable(state: String): Boolean = state == "SYNCED"

    /**
     * A fresh room: every surface's four lines on a guess from the laser sizes
     * (camera 1300 mm up, in the middle), none of them yet set by hand, no marks.
     */
    fun fresh(l: Double, w: Double, h: Double): Prep {
        val x = (if (valid(w)) w else 2600.0) / 2 / 1300; val z = (if (valid(l)) l else 3000.0) / 2 / 1300
        val c = (if (valid(h)) h else 2600.0) / 1300 - 1
        fun lerp(p: DoubleArray, q: DoubleArray, t: Double) = doubleArrayOf(p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t)
        fun four(bl: DoubleArray, br: DoubleArray, tr: DoubleArray, tl: DoubleArray) = Surface(
            mutableMapOf("bottom" to arrayOf(lerp(bl, br, .25), lerp(bl, br, .75)), "top" to arrayOf(lerp(tl, tr, .25), lerp(tl, tr, .75)),
                "left" to arrayOf(lerp(bl, tl, .3), lerp(bl, tl, .7)), "right" to arrayOf(lerp(br, tr, .3), lerp(br, tr, .7))),
            SLOTS.associateWith { false }.toMutableMap(), mutableListOf())
        fun box(s: String): Surface {
            val (vw, vh) = dimOf(s).let { it[0].toDouble() to it[1].toDouble() }
            return four(doubleArrayOf(vw * .2, vh * .8), doubleArrayOf(vw * .8, vh * .8), doubleArrayOf(vw * .8, vh * .2), doubleArrayOf(vw * .2, vh * .2))
        }
        val fl = doubleArrayOf(-x, z); val fr = doubleArrayOf(x, z); val br = doubleArrayOf(x, -z); val bl = doubleArrayOf(-x, -z)
        val seen = mapOf("front" to (fl to fr), "right" to (fr to br), "back" to (br to bl), "left" to (bl to fl))
        val out = mutableMapOf<String, Surface>()
        for (s in SURFACES) {
            out[s] = if (!isPlan(s)) {
                val (pa, pb) = seen.getValue(s)
                val pts = listOf(proj(s, pa[0], -1.0, pa[1]), proj(s, pb[0], -1.0, pb[1]), proj(s, pb[0], c, pb[1]), proj(s, pa[0], c, pa[1]))
                if (pts.all { it != null }) four(pts[0]!!, pts[1]!!, pts[2]!!, pts[3]!!) else box(s)
            } else {
                val y = if (s == "ceil") c else -1.0
                // plan: bottom = back edge, top = front edge
                val pts = listOf(bl, br, fr, fl).map { proj(s, it[0], y, it[1]) }
                if (pts.all { it != null } && abs(y) > 1e-6) four(pts[0]!!, pts[1]!!, pts[2]!!, pts[3]!!) else box(s)
            }
        }
        return Prep(out, mutableMapOf())
    }
}

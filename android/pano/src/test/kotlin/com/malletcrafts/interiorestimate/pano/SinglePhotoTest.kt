package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A SINGLE PHOTO IS MARKED LIKE A 360'S FACE (Amit, 16 Dec 2026: "single picture markable should be no different than
 * the face fotos from 360"; room size "should not be mandatory"; DESIGN-imagemeter §35): the flat source, the ONE
 * surface, the frame that is a place and no measure, and the prep file with no room size in it.
 */
class SinglePhotoTest {

    private val nan = Double.NaN

    /** A flat photo of four plain quarters: red and green above, blue and white below. */
    private fun quarters(w: Int, h: Int, flat: Boolean = true): Panorama.Image =
        Panorama.Image(w, h, IntArray(w * h) { i ->
            val x = i % w; val y = i / w
            if (y < h / 2) (if (x < w / 2) 0xFF0000 else 0x00FF00) else (if (x < w / 2) 0x0000FF else 0xFFFFFF)
        }, flat)

    private fun near(want: DoubleArray, got: DoubleArray) {
        assertEquals(want.size, got.size)
        for (i in want.indices) assertEquals(want[i], got[i], 1e-6, "[$i] of ${got.joinToString()}")
    }

    /** A photo's prep with its four lines ON the photo's own edges, all four set. */
    private fun edged(w: Int, h: Int): SurveyPrep.Prep {
        val prep = SurveyPrep.freshPhoto(w, h)
        val r = SurveyPrep.photoRect(w, h)
        val sf = prep.surface(SurveyPrep.PHOTO_SURFACE)
        sf.lines["bottom"] = arrayOf(doubleArrayOf(r[0] + 10, r[3]), doubleArrayOf(r[2] - 10, r[3]))
        sf.lines["top"] = arrayOf(doubleArrayOf(r[0] + 10, r[1]), doubleArrayOf(r[2] - 10, r[1]))
        sf.lines["left"] = arrayOf(doubleArrayOf(r[0], r[3] - 10), doubleArrayOf(r[0], r[1] + 10))
        sf.lines["right"] = arrayOf(doubleArrayOf(r[2], r[3] - 10), doubleArrayOf(r[2], r[1] + 10))
        for (k in SurveyPrep.SLOTS) sf.set[k] = true
        return prep
    }

    @Test fun `a flat photo lies whole in the wall view - centred, one scale both ways`() {
        assertFalse(Panorama.Image(4, 2, IntArray(8)).flat, "a source is a 360 unless it says it is flat")
        // landscape: the whole 960 across, a band above and below
        near(doubleArrayOf(0.0, 40.0, 960.0, 760.0), SurveyPrep.photoRect(4000, 3000))
        // portrait: the whole 800 up, a band each side
        near(doubleArrayOf(180.0, 0.0, 780.0, 800.0), SurveyPrep.photoRect(3000, 4000))
        // a small photo is enlarged to fit, never left small in a corner
        near(doubleArrayOf(0.0, 40.0, 960.0, 760.0), SurveyPrep.photoRect(8, 6))
    }

    @Test fun `a flat photo is read as a picture and never by direction - the bare view, and the extended cut at its offset`() {
        val p = quarters(8, 6)
        val v = SurveyPrep.cutView(p, SurveyPrep.PHOTO_SURFACE)
        assertEquals(SurveyPrep.VW, v.width); assertEquals(SurveyPrep.VH, v.height)
        fun at(x: Int, y: Int) = v.pixels[y * v.width + x] and 0xFFFFFF
        assertEquals(0, at(480, 10), "above the photo is black")
        assertEquals(0, at(480, 790), "below the photo is black")
        assertEquals(0xFF0000, at(100, 100)); assertEquals(0x00FF00, at(860, 100))
        assertEquals(0x0000FF, at(100, 700)); assertEquals(0xFFFFFF, at(860, 700))
        // the edge pixel is held at the photo's edge: no black is blended in
        assertEquals(0xFF0000, at(0, 40)); assertEquals(0xFFFFFF, at(959, 759))
        // the extended cut holds exactly the bare view's pixels at its offset, and black in its border
        val c = SurveyPrep.cutView(p, SurveyPrep.PHOTO_SURFACE, SurveyPrep.baseExt(SurveyPrep.PHOTO_SURFACE))
        for ((x, y) in listOf(100 to 100, 860 to 100, 100 to 700, 860 to 700, 480 to 10, 0 to 40, 959 to 759))
            assertEquals(at(x, y), c.img.pixels[(y + c.oy) * c.img.width + (x + c.ox)] and 0xFFFFFF, "($x, $y)")
        assertEquals(0, c.img.pixels[0] and 0xFFFFFF)
        // the SAME pixels read as a 360 are read by direction: another picture altogether
        val sphere = SurveyPrep.cutView(quarters(8, 6, flat = false), SurveyPrep.PHOTO_SURFACE)
        assertTrue(sphere.pixels[10 * sphere.width + 480] and 0xFFFFFF != 0, "a 360 has no black band")
    }

    @Test fun `a photo's first prep - one surface's lines inside the photo, none set, the marker kept through a copy`() {
        val prep = SurveyPrep.freshPhoto(4000, 3000)
        assertTrue(SurveyPrep.isPhoto(prep))
        assertTrue(SurveyPrep.isPhoto(prep.copy()), "the marker rides in the prep's own keys")
        assertFalse(SurveyPrep.isPhoto(SurveyPrep.fresh(3000.0, 2600.0, 2600.0)), "a room's prep is no photo's")
        assertEquals(SurveyPrep.SURFACES.toSet(), prep.surfaces.keys, "the prep file wants all six; five are never shown")
        val sf = prep.surface(SurveyPrep.PHOTO_SURFACE)
        assertFalse(sf.done()); assertTrue(sf.set.values.none { it }); assertTrue(sf.marks.isEmpty())
        val r = SurveyPrep.photoRect(4000, 3000)
        for (k in SurveyPrep.SLOTS) for (pt in sf.lines.getValue(k)) {
            assertTrue(pt[0] > r[0] && pt[0] < r[2] && pt[1] > r[1] && pt[1] < r[3], "$k ${pt.joinToString()} lies inside the photo")
        }
        // the four lines cross at four corners 10 % inside the photo
        val bl = SurveyPrep.cross(sf.lines.getValue("bottom"), sf.lines.getValue("left"))
        val tr = SurveyPrep.cross(sf.lines.getValue("top"), sf.lines.getValue("right"))
        near(doubleArrayOf(96.0, 688.0), bl!!); near(doubleArrayOf(864.0, 112.0), tr!!)
    }

    @Test fun `a photo's frame is its lines' own - the longer side 3000, the other in proportion, and no room size read`() {
        near(doubleArrayOf(3000.0, 2250.0), SurveyPrep.photoSize(edged(8, 6).surface("front").lines))
        near(doubleArrayOf(2250.0, 3000.0), SurveyPrep.photoSize(edged(6, 8).surface("front").lines))
        // a sliver is still a frame S5 can keep: the short side never under the smallest size there is
        val thin = edged(8, 6).surface("front").lines
        thin["top"] = arrayOf(doubleArrayOf(10.0, 740.0), doubleArrayOf(950.0, 740.0))
        near(doubleArrayOf(3000.0, SurveyPrep.SIZE_MIN), SurveyPrep.photoSize(thin))
        // lines that do not cross give a place all the same, never a throw
        val flat = edged(8, 6).surface("front").lines
        flat["top"] = flat.getValue("bottom")
        near(doubleArrayOf(3000.0, 3000.0), SurveyPrep.photoSize(flat))
        near(doubleArrayOf(3000.0, 3000.0), SurveyPrep.photoSize(emptyMap()))

        val prep = edged(8, 6)
        val f = assertNotNull(SurveyPrep.frameOf("front", prep, nan, nan, nan), "a photo is squared with no room size at all")
        assertEquals(3000.0, f.a); assertEquals(2250.0, f.b)
        near(doubleArrayOf(3000.0, 2250.0), SurveyPrep.sizeOf("front", prep, nan, nan, nan))
        // a room size somebody did give changes nothing about the photo's own frame
        near(doubleArrayOf(3000.0, 2250.0), SurveyPrep.sizeOf("front", prep, 4000.0, 3500.0, 2700.0))
        assertTrue(PhaseTools.linesSet(prep, "front", nan, nan, nan), "four set lines open Mark")
        assertFalse(PhaseTools.linesSet(SurveyPrep.freshPhoto(8, 6), "front", nan, nan, nan), "not before they are set")
        // a ROOM's face with no room size is still not squared: nothing is invented for it
        val room = SurveyPrep.fresh(nan, nan, nan)
        for (k in SurveyPrep.SLOTS) room.surface("front").set[k] = true
        assertNull(SurveyPrep.frameOf("front", room, nan, nan, nan))
        // and only the photo's ONE surface is its own: the five others stay unsquared
        assertNull(SurveyPrep.frameOf("right", prep, nan, nan, nan))
    }

    @Test fun `the picture sent for a photo is the frame's own - its whole width a, its whole height b, the photo in it`() {
        val p = quarters(8, 6)
        val f = assertNotNull(SurveyPrep.frameOf("front", edged(8, 6), nan, nan, nan))
        val img = SurveyPrep.renderAsIs(p, "front", f)
        assertEquals(SurveyPrep.ASIS_LONG_PX, img.width); assertEquals(1500, img.height)
        fun at(x: Int, y: Int) = img.pixels[y * img.width + x] and 0xFFFFFF
        assertEquals(0xFF0000, at(500, 375)); assertEquals(0x00FF00, at(1500, 375))
        assertEquals(0x0000FF, at(500, 1125)); assertEquals(0xFFFFFF, at(1500, 1125))
    }

    @Test fun `a photo's prep file carries no room size nobody gave, and reads back as a photo's`() {
        val prep = edged(8, 6)
        val file = SurveyPrepFile.encode(prep, nan, nan, nan)
        for (k in listOf("L", "W", "H")) assertFalse(file.containsKey(k), "$k is left out, never written as a figure nobody measured")
        assertEquals(true, file[SurveyPrep.KEY_PHOTO])
        assertNull(SurveyPrepFile.sizeOf(file))
        val back = assertNotNull(SurveyPrepFile.decode(file))
        assertTrue(back.problems.isEmpty(), "nothing had to be dropped")
        assertNull(back.size)
        assertTrue(SurveyPrep.isPhoto(back.prep))
        assertTrue(back.prep.surface("front").done())
        assertNotNull(SurveyPrep.frameOf("front", back.prep, nan, nan, nan))
        // a size somebody DID give is written and read as ever
        val sized = SurveyPrepFile.encode(prep, 3000.0, 2600.0, 2700.0)
        assertEquals(3000.0, sized["L"]); assertEquals(2600.0, sized["W"]); assertEquals(2700.0, sized["H"])
        near(doubleArrayOf(3000.0, 2600.0, 2700.0), SurveyPrepFile.sizeOf(sized)!!)
        // and a room's file is byte for byte what it was: all three, in their old place
        assertEquals(listOf("v", "L", "W", "H"), SurveyPrepFile.encode(SurveyPrep.fresh(3000.0, 2600.0, 2700.0), 3000.0, 2600.0, 2700.0).keys.take(4))
    }

    // ------------------------------------------------ a place and no measure: what follows from the nominal frame

    /** The reference rectangle on the photo's one surface, placed and given its two measured sides, 1200 x 900. */
    private fun squared(photo: SurveyPrep.Prep) {
        val sf = photo.surface(SurveyPrep.PHOTO_SURFACE)
        assertTrue(SurveyRef.setMode(photo, SurveyPrep.PHOTO_SURFACE, true, nan, nan, nan))
        assertTrue(SurveyRef.setDim(sf, "w", 1200.0)); assertTrue(SurveyRef.setDim(sf, "h", 900.0))
    }

    /** A door drawn 900 x 2100 on [p]'s front, its height (2100) shot into its width. */
    private fun doorReadWrong(p: SurveyPrep.Prep): SurveyPrep.Mark {
        val door = SurveyPrep.Mark("d1", "D", "FD1", 300.0, 1200.0, 0.0, 2100.0, emptyMap())
        p.surface("front").marks.add(door)
        p.actual["FD1.w"] = 2100.0
        return door
    }

    @Test fun `a photo's frame is nominal until a measured reference squares it`() {
        val photo = edged(8, 6)
        assertTrue(SurveyPrep.photoNominal(photo, "front"))
        assertFalse(SurveyPrep.photoNominal(photo, "right"), "only the photo's one surface")
        assertFalse(SurveyPrep.photoNominal(SurveyPrep.fresh(3000.0, 2600.0, 2700.0), "front"), "a room's face is the laser's")
        // placed and not yet measured, the reference squares nothing: still a place and no measure
        assertTrue(SurveyRef.setMode(photo, "front", true, nan, nan, nan))
        assertTrue(SurveyPrep.photoNominal(photo, "front"))
        val sf = photo.surface("front")
        assertTrue(SurveyRef.setDim(sf, "w", 1200.0)); assertTrue(SurveyRef.setDim(sf, "h", 900.0))
        assertFalse(SurveyPrep.photoNominal(photo, "front"))
        // the default rectangle is 900 x 900 of the nominal 3000 x 2250, so 1200 x 900 measured makes it 4000 x 2250 mm
        val f = assertNotNull(SurveyPrep.frameOf("front", photo, nan, nan, nan))
        assertNotNull(f.ref, "squared from its reference")
        assertEquals(4000.0, f.a, 1e-6); assertEquals(2250.0, f.b, 1e-6)
    }

    @Test fun `a photo's one surface is called Photo, and nothing else is renamed`() {
        val photo = edged(8, 6)
        assertEquals("Photo", SurveyPrep.photoName(Tx.EN, photo, "front"))
        assertNull(SurveyPrep.photoName(Tx.EN, photo, "right"))
        assertNull(SurveyPrep.photoName(Tx.EN, SurveyPrep.fresh(3000.0, 2600.0, 2700.0), "front"))
    }

    @Test fun `the measured line under a photo's reference boxes has no laser half and never throws`() {
        val photo = edged(8, 6)
        // no reference yet: the hint, as on a face
        assertEquals(SurveyRef.placeHint(Tx.EN) to false, SurveyRef.refText(Tx.EN, "front", photo, nan, nan, nan))
        squared(photo)
        // a room size nobody gave is NaN, and a NaN rounded throws: the line is the measured half alone, never amber
        val (text, amber) = SurveyRef.refText(Tx.EN, "front", photo, nan, nan, nan)
        assertEquals("Measured W 4000 × H 2250", text); assertFalse(amber)
        // a room's face still says both halves
        val room = SurveyPrep.fresh(3000.0, 2600.0, 2700.0)
        assertTrue(SurveyRef.setMode(room, "front", true, 3000.0, 2600.0, 2700.0))
        val rs = room.surface("front"); SurveyRef.setDim(rs, "w", 780.0); SurveyRef.setDim(rs, "h", 1080.0)
        assertTrue(SurveyRef.refText(Tx.EN, "front", room, 3000.0, 2600.0, 2700.0).first.endsWith("✓"))
    }

    @Test fun `no reading is held against a photo's drawn side until the photo has a measure`() {
        // on a room's face the door's height shot into its width is the wrong thing, and says so
        val room = SurveyPrep.fresh(3319.0, 2678.0, 2677.0); doorReadWrong(room)
        assertTrue(MeasureFlow.flagged(room, "FD1.w") { SurveyPrep.size(it, 3319.0, 2678.0, 2677.0) })
        // on a photo's nominal frame the drawn side is a place, not mm: the same reading is nobody's mistake
        val photo = edged(8, 6); val door = doorReadWrong(photo)
        val f = assertNotNull(SurveyPrep.frameOf("front", photo, nan, nan, nan))
        assertFalse(MeasureFlow.flagged(photo, "FD1.w") { doubleArrayOf(f.a, f.b) })
        val w = MarkDims.of("front", door, f.a, f.b).first { it.key == "w" }
        assertTrue(MarkDims.read(photo.actual, "front", door, w, f.a, f.b).check, "the guard itself is unchanged where a x b are mm")
        assertFalse(MarkDims.read(photo.actual, "front", door, w, f.a, f.b, scaled = false).check)
        assertEquals("2100", MarkDims.read(photo.actual, "front", door, w, f.a, f.b, scaled = false).text, "the reading is shown all the same")
        // a measured reference gives the photo its measure, and the guard comes back with it
        squared(photo)
        val g = assertNotNull(SurveyPrep.frameOf("front", photo, nan, nan, nan))
        assertTrue(MeasureFlow.flagged(photo, "FD1.w") { doubleArrayOf(g.a, g.b) })
    }

    @Test fun `a photo's files name its one surface - the five never taken are neither offered nor called left out`() {
        val photo = edged(8, 6)
        assertEquals(listOf("front"), RoomExport.surfacesOf(photo))
        assertEquals(emptyList<String>(), RoomExport.leftOut(photo, nan, nan, nan))
        assertEquals(listOf("front"), RoomExport.leftOut(SurveyPrep.freshPhoto(8, 6), nan, nan, nan), "its four lines are not set yet")
        val room = SurveyPrep.fresh(3000.0, 2600.0, 2700.0)
        assertEquals(SurfaceOrder.DISPLAY, RoomExport.surfacesOf(room))
        assertEquals(SurfaceOrder.DISPLAY, RoomExport.leftOut(room, 3000.0, 2600.0, 2700.0))
    }

    @Test fun `what S5 files under photo is read back under the phone's own surface`() {
        assertEquals("front", AsIsPath.ownSurface("photo"))
        for (s in SurveyPrep.SURFACES) assertEquals(s, AsIsPath.ownSurface(s))
        // a revision, its changes and the stored capture each name the surface: all three come back as the phone's
        val snap = RoomFreeze.snapshot(mapOf("surfaces" to listOf(mapOf("surface" to "photo")), "readings" to emptyMap<String, Any?>()))
        assertEquals(listOf("front"), snap.surfaces.keys.toList())
        val ch = RoomFreeze.changes(mapOf("added" to listOf(mapOf("surface" to "photo", "id" to "w1", "code" to "FCRP1"))))
        assertEquals(listOf("front"), ch.added.map { it.surface })
        val stored = assertNotNull(RoomFreeze.stored(mapOf("prep" to mapOf("w" to mapOf("photo" to mapOf("els" to emptyList<Any?>()))))))
        assertEquals(listOf("front"), stored.w.keys.toList())
    }

    @Test fun `start over on a photo lays the photo's own first lines again - and keeps lines that are locked`() {
        val photo = edged(8, 6); doorReadWrong(photo)
        val r = SurveyPrepEdit.startOverPhoto(photo, 8, 6)
        assertTrue(SurveyPrep.isPhoto(r.prep), "it is still a single photo")
        val first = SurveyPrep.freshPhoto(8, 6).surface("front"); val sf = r.prep.surface("front")
        for (k in SurveyPrep.SLOTS) {
            near(first.lines.getValue(k)[0], sf.lines.getValue(k)[0]); near(first.lines.getValue(k)[1], sf.lines.getValue(k)[1])
            assertFalse(sf.set[k] == true, "$k is to be set again")
        }
        assertTrue(sf.marks.isEmpty()); assertTrue(r.prep.actual.isEmpty())
        // lines that are locked stay where they are, as on a face
        val locked = edged(8, 6); locked.surface("front").extra = mapOf(SurveyPrep.LINES_LOCK to true)
        val kept = SurveyPrepEdit.startOverPhoto(locked, 8, 6)
        val was = locked.surface("front"); val now = kept.prep.surface("front")
        for (k in SurveyPrep.SLOTS) {
            near(was.lines.getValue(k)[0], now.lines.getValue(k)[0]); near(was.lines.getValue(k)[1], now.lines.getValue(k)[1])
            assertTrue(now.set[k] == true, "$k stays set")
        }
        assertEquals(1, kept.kept)
    }

    @Test fun `the strip, the Tie sheet and the tag call a photo's surface Photo`() {
        val photo = edged(8, 6)
        assertEquals("Photo", Layers.surfaceName(Tx.EN, photo, "front"))
        assertEquals("Front wall", Layers.surfaceName(Tx.EN, SurveyPrep.fresh(3000.0, 2600.0, 2700.0), "front"))
        assertEquals("Photo ·", StepRoute.stripFace(Tx.EN, "front", "Photo"))
        assertEquals("Front wall ·", StepRoute.stripFace(Tx.EN, "front"))
    }
}

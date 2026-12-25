package com.malletcrafts.interiorestimate.pano

import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A Google account's own rooms come back from S5 (24 Dec 2026; the contract: mcft-interior-estimate docs/public-send.md
 * section 4 and "Notes for the phone"; DESIGN-public-signin §26). The records here are MADE AS THE PHONE MAKES THEM
 * (AsIsPath.body over PublicSend.prep), from a room squared out of a synthetic 360, so what is tested is the way back.
 */
class PublicRestoreTest {
    private val ist = ZoneId.of("Asia/Kolkata")
    private val l = 3319.0; private val w = 2678.0; private val h = 2677.0
    private val after = "2026-12-24T05:00:00.000Z"
    private val before = "2026-12-23T16:55:59.999Z"
    private val sender = "Mira Test"
    private val mail = "mira" + "@" + "example.test"

    private fun near(e: Double, g: Double, tol: Double, what: String) = assertTrue(abs(e - g) <= tol, "$what: expected $e, got $g")

    /**
     * A 360 whose colour is its direction, smooth over the whole sphere, its poles included: a pixel read a fraction off
     * is nearly the same. (A JPEG's shorter side is rounded to whole pixels when it is sent, and S5's rule is that its
     * whole width is `a` all the same: up to half a pixel, which the comparison below allows for.)
     */
    private val sphere = Panorama.Image(720, 360, IntArray(720 * 360) { i ->
        val lam = ((i % 720 + 0.5) / 720 - 0.5) * 2 * Math.PI; val phi = (0.5 - (i / 720 + 0.5) / 360) * Math.PI
        fun c(v: Double) = (127 + 120 * v).toInt()
        (c(Math.cos(phi) * Math.sin(lam)) shl 16) or (c(Math.sin(phi)) shl 8) or c(Math.cos(phi) * Math.cos(lam))
    })

    private fun set(p: SurveyPrep.Prep, vararg faces: String) { for (s in faces) for (k in SurveyPrep.SLOTS) p.surface(s).set[k] = true }

    private fun mark(id: String, t: String, code: String, x0: Double, x1: Double, y0: Double, y1: Double, extra: Map<String, Any?> = emptyMap()) =
        SurveyPrep.Mark(id, t, code, x0, x1, y0, y1, extra)

    /** What S5 answers for the capture [id] whose phone holds [prep] now: the body the upload builds, with S5's own project and customer. */
    private fun record(prep: SurveyPrep.Prep, id: String, room: String, photo: Boolean = false, faces: Set<String>,
                       client: String? = "Asha", site: String? = "Flat 9", title: String = "2 BHK", work: Int? = 0): LinkedHashMap<String, Any?> {
        val size = if (photo) doubleArrayOf(Double.NaN, Double.NaN, Double.NaN) else doubleArrayOf(l, w, h)
        val file = SurveyPrepFile.encode(prep, size[0], size[1], size[2])
        val surfaces = LinkedHashMap<String, Any?>()
        for (s in if (photo) listOf(SurveyPrep.PHOTO_SURFACE) else SurveyPrep.SURFACES) {
            val ab = SurveyPrep.sizeOf(s, prep, size[0], size[1], size[2])
            surfaces[if (photo) AsIsPath.PHOTO else s] = linkedMapOf<String, Any?>("a" to ab[0], "b" to ab[1], "image" to (s in faces))
        }
        val b = AsIsPath.body("G-1", title, "", site, AsIsPath.roomOf(if (photo) AsIsPath.KIND_PHOTO else "360", room, id), id, null,
            AsIsPath.capturedAt(1_766_500_000_123L, ist), "0.3.420", size[0], size[1], size[2],
            PublicSend.prep(if (photo) AsIsPath.photoPrep(file) else file), surfaces, work, "", client)
        if (work == null) b["work"] = null
        return b
    }

    private fun stored(record: Map<String, Any?>, version: String = after, held: Boolean = false, readings: Map<String, Readings.Remote> = emptyMap()) =
        PublicSend.Stored(version, held, record, readings)

    private fun row(record: Map<String, Any?>, images: Collection<String>) =
        PublicRestore.Row(record["room"] as String, record["capture"] as String, images.toList(), null)

    /** The surface [s] as uploaded, its longer side [px]. */
    private fun sent(pano: Panorama.Image, p: SurveyPrep.Prep, s: String, px: Int = 240): Panorama.Image {
        val f = assertNotNull(SurveyPrep.frameOf(s, p, l, w, h), s)
        return SurveyPrep.render(pano, s, f, SurveyPrep.asisSquare(f.a, f.b, px))
    }

    private fun back(record: Map<String, Any?>, pictures: Map<String, Panorama.Image>, s5: PublicSend.Stored = stored(record)): PublicRestore.Room? =
        PublicRestore.room(row(record, pictures.keys), s5, pictures.mapValues { intArrayOf(it.value.width, it.value.height) }, sender, mail, ist)

    private fun same(want: Panorama.Image, got: Panorama.Image, what: String) {
        assertEquals(want.width to want.height, got.width to got.height, "$what: its size")
        var worst = 0
        for (i in want.pixels.indices) for (shift in listOf(16, 8, 0))
            worst = maxOf(worst, abs((want.pixels[i] ushr shift and 0xFF) - (got.pixels[i] ushr shift and 0xFF)))
        assertTrue(worst <= 2, "$what: a pixel is off by $worst")
    }

    // ---- the pictures and the marks on them ----

    @Test fun `a room comes back as it was seen - every face squares to the picture S5 gave, and every mark lies where it lay`() {
        val p = SurveyPrep.fresh(l, w, h)
        set(p, "front", "left", "floor", "ceil")
        p.surface("front").marks.add(mark("m1", "D", "FD1", 300.0, 1200.0, 0.0, 2053.0))
        p.surface("floor").marks.add(mark("m2", "C", "GC1", 100.0, 400.0, 200.0, 600.0, mapOf("born" to "wish")))
        // the right wall is not set: it has a mark and no picture
        p.surface("right").marks.add(mark("m3", "W", "RW1", 500.0, 1700.0, 900.0, 2100.0))
        val faces = setOf("front", "left", "floor", "ceil")
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = faces)
        val jpegs = faces.associateWith { sent(sphere, p, it) }
        val r = assertNotNull(back(rec, jpegs))
        assertEquals("360", r.kind); assertEquals("Hall", r.room)
        // no 360 is there: each surface is read from its own picture, and one with none is black
        val room = Panorama.Image(1, 1, IntArray(1), faces = jpegs)
        for (s in SurveyPrep.SURFACES) {
            val sf = r.prep.surface(s)
            assertEquals(s in faces, sf.done(), "$s: its lines are set where there is a picture, and only there")
            assertEquals(s in faces, SurveyPrep.linesLocked(sf), "$s: a picture already squared is not cut again by a slip of the hand")
            if (s !in faces) continue
            val f = assertNotNull(SurveyPrep.frameOf(s, r.prep, r.l, r.w, r.h), s)
            val was = SurveyPrep.size(s, l, w, h)
            near(was[0], f.a, 1e-6, "$s across"); near(was[1], f.b, 1e-6, "$s up")
            same(jpegs.getValue(s), SurveyPrep.render(room, s, f, SurveyPrep.asisSquare(f.a, f.b, 240)), s)
            // the whole picture lies in the view, whatever the surface's view is (a wall's is wide, a floor's square)
            val v = SurveyPrep.cutView(room, s)
            for (q in f.q) assertTrue(q[0] >= -1e-6 && q[1] >= -1e-6 && q[0] <= v.width + 1e-6 && q[1] <= v.height + 1e-6, "$s: a corner at ${q.joinToString()}")
        }
        val none = SurveyPrep.cutView(room, "right")
        assertTrue(none.pixels.all { it == 0 }, "a surface S5 has no picture of is black")
        // the marks: the same ids, codes, places and layers, on the picture or without one
        val d = r.prep.surface("front").marks.single()
        assertEquals(listOf("m1", "D", "FD1"), listOf(d.id, d.t, d.code)); assertEquals(300.0, d.x0); assertEquals(2053.0, d.y1)
        assertEquals("wish", r.prep.surface("floor").marks.single().extra["born"])
        assertEquals("RW1", r.prep.surface("right").marks.single().code, "a mark stays where there is no picture")
    }

    @Test fun `a face squared through a reference keeps the size S5 has, not the laser's`() {
        val p = SurveyPrep.fresh(l, w, h)
        set(p, "back", "right")
        // the back wall measured through a door: the wall is 2500 across, where the laser said 2678
        val f0 = assertNotNull(SurveyPrep.laserFrame("back", p, l, w, h))
        val q = listOf(doubleArrayOf(300.0, 0.0), doubleArrayOf(1200.0, 0.0), doubleArrayOf(1200.0, 2000.0), doubleArrayOf(300.0, 2000.0)).map { SurveyPrep.apply(f0.m2p, it) }
        p.surface("back").extra = mapOf(SurveyRef.KEY to linkedMapOf("on" to true, "q" to q.map { listOf(it[0], it[1]) }, "w" to 840.0, "h" to 1870.0))
        val measured = assertNotNull(SurveyPrep.frameOf("back", p, l, w, h))
        assertTrue(abs(measured.a - w) > 50, "the reference says another size: ${measured.a}")
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("back", "right"))
        val jpegs = listOf("back", "right").associateWith { sent(sphere, p, it) }
        val r = assertNotNull(back(rec, jpegs))
        val f = assertNotNull(SurveyPrep.frameOf("back", r.prep, r.l, r.w, r.h))
        near(measured.a, f.a, 1e-6, "across"); near(measured.b, f.b, 1e-6, "up")
        same(jpegs.getValue("back"), SurveyPrep.render(Panorama.Image(1, 1, IntArray(1), faces = jpegs), "back", f, SurveyPrep.asisSquare(f.a, f.b, 240)), "back")
        val ref = assertNotNull(SurveyRef.of(r.prep.surface("back")))
        assertFalse(ref.shown, "nothing is drawn over the picture for it"); assertTrue(ref.locked)
        assertNull(SurveyRef.of(r.prep.surface("right")), "a face the laser's size squares has no reference left")
        // sent again, it says the same size
        val ab = SurveyPrep.sizeOf("back", r.prep, r.l, r.w, r.h)
        near(measured.a, ab[0], 1e-6, "sent again")
    }

    @Test fun `a single photo is filed under its room's own name, as a photo, with a frame that is no measure`() {
        val flat = Panorama.Image(8, 6, IntArray(48) { it * 5000 }, flat = true)
        val p = SurveyPrep.freshPhoto(8, 6)
        set(p, SurveyPrep.PHOTO_SURFACE)
        p.surface(SurveyPrep.PHOTO_SURFACE).marks.add(mark("m1", "W", "FW1", 100.0, 900.0, 100.0, 2000.0))
        val id = "MCAP-0a1b2c3d4e5f"
        val rec = record(p, id, "Hall", photo = true, faces = setOf(SurveyPrep.PHOTO_SURFACE))
        assertEquals("Hall · photo 3d4e5f", rec["room"], "as it was sent")
        val pic = sent(flat, p, SurveyPrep.PHOTO_SURFACE)
        val r = assertNotNull(back(rec, mapOf(AsIsPath.PHOTO to pic)))
        assertEquals("Hall", r.room); assertEquals(AsIsPath.KIND_PHOTO, r.kind)
        assertTrue(SurveyPrep.isPhoto(r.prep), "the phone's own marker, which is not in the record")
        assertTrue(r.l.isNaN() && r.w.isNaN() && r.h.isNaN(), "no room size is asked or invented")
        val was = SurveyPrep.photoSize(p.surface(SurveyPrep.PHOTO_SURFACE).lines)
        val now = SurveyPrep.sizeOf(SurveyPrep.PHOTO_SURFACE, r.prep, r.l, r.w, r.h)
        assertEquals(was.toList(), now.toList(), "the frame is the record's to the unit: a mark at its edge is still on it")
        assertTrue(SurveyPrep.photoNominal(r.prep, SurveyPrep.PHOTO_SURFACE), "nobody measured it, so nothing prints it")
        assertEquals("FW1", r.prep.surface(SurveyPrep.PHOTO_SURFACE).marks.single().code)
        // the way to S5 and back is the same place, a name that was cut at 140 included
        val long = "x".repeat(200)
        val cut = AsIsPath.roomOf(AsIsPath.KIND_PHOTO, long, id)
        val head = assertNotNull(AsIsPath.phoneRoom(AsIsPath.KIND_PHOTO, cut, id))
        assertEquals(cut, AsIsPath.roomOf(AsIsPath.KIND_PHOTO, head, id)); assertTrue(head.length < 140)
        assertNull(AsIsPath.phoneRoom(AsIsPath.KIND_PHOTO, "Hall", id), "a photo under a name this phone would not send it to is not filed")
        assertEquals("Hall · photo 3d4e5f", AsIsPath.phoneRoom("360", "Hall · photo 3d4e5f", id), "a room's six faces keep the name as it is")
    }

    @Test fun `a photo a reference squared comes back in true mm`() {
        val flat = Panorama.Image(8, 6, IntArray(48) { it * 5000 }, flat = true)
        val p = SurveyPrep.freshPhoto(8, 6)
        set(p, SurveyPrep.PHOTO_SURFACE)
        val s = SurveyPrep.PHOTO_SURFACE
        val f0 = assertNotNull(SurveyPrep.frameOf(s, p, Double.NaN, Double.NaN, Double.NaN))
        val q = listOf(doubleArrayOf(500.0, 500.0), doubleArrayOf(1500.0, 500.0), doubleArrayOf(1500.0, 1500.0), doubleArrayOf(500.0, 1500.0)).map { SurveyPrep.apply(f0.m2p, it) }
        p.surface(s).extra = mapOf(SurveyRef.KEY to linkedMapOf("on" to true, "q" to q.map { listOf(it[0], it[1]) }, "w" to 420.0, "h" to 420.0))
        val f = assertNotNull(SurveyPrep.frameOf(s, p, Double.NaN, Double.NaN, Double.NaN))
        val pic = SurveyPrep.render(flat, s, f, SurveyPrep.asisSquare(f.a, f.b, 240))
        val r = assertNotNull(back(record(p, "MCAP-0a1b2c3d4e5f", "Hall", photo = true, faces = setOf(s)), mapOf(AsIsPath.PHOTO to pic)))
        assertFalse(SurveyPrep.photoNominal(r.prep, s))
        val ab = SurveyPrep.sizeOf(s, r.prep, r.l, r.w, r.h)
        near(f.a, ab[0], 1e-6, "across"); near(f.b, ab[1], 1e-6, "up")
    }

    // ---- the figures ----

    @Test fun `each figure is S5's with its at, and one only the record has is kept and asked about, never sent by itself`() {
        val p = SurveyPrep.fresh(l, w, h); set(p, "front")
        p.surface("front").marks.add(mark("m1", "D", "FD1", 300.0, 1200.0, 0.0, 2053.0))
        p.actual.putAll(mapOf("FD1.w" to 905.0, "FD1.h" to 2053.0, "FD1.l" to 300.0))
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"))
        val s5 = mapOf("FD1.w" to Readings.Remote(910.0, "", "t9"), "FD1.h" to Readings.Remote(2053.0, mail, "t2"), "FD1.p" to Readings.Remote(null, "", "t3"))
        val r = assertNotNull(back(rec, mapOf("front" to sent(sphere, p, "front")), stored(rec, readings = s5)))
        assertEquals(mapOf("FD1.w" to 910.0, "FD1.h" to 2053.0, "FD1.l" to 300.0), r.prep.actual.toMap(), "MCFT's corrected figure, not the record's old copy")
        assertEquals(mapOf("FD1.w" to "t9", "FD1.h" to "t2", "FD1.p" to "t3"), r.seen.mapValues { it.value.at }, "one taken out keeps its at, for the figure typed there next")
        assertEquals(mapOf("FD1.l" to 300.0), r.unsure, "S5 cannot say whether it was never taken or taken out")
        // nothing goes by itself: the push it would make is all of it unsure
        val push = Readings.push(r.prep.actual, r.seen)
        assertEquals(setOf("FD1.l"), push.set.keys)
        assertTrue(PublicSend.going(push, r.unsure, null).isEmpty())
        // a yes sends it with no base
        val yes = PublicSend.going(push, emptyMap(), null)
        assertEquals(300.0, yes.set["FD1.l"]); assertNull(yes.base["FD1.l"])
        // and a figure the person changes since goes without being asked about
        val changed = Readings.push(r.prep.actual + ("FD1.l" to 320.0), r.seen)
        assertEquals(setOf("FD1.l"), PublicSend.going(changed, r.unsure, null).set.keys)
    }

    // ---- where it is filed ----

    @Test fun `the client, the site and the project are the record's own, and the sender is never made the client`() {
        fun named(client: String?, version: String) =
            PublicRestore.client(LinkedHashMap<String, Any?>().also { if (client != null) it["client_name"] = client }, version, sender, mail)
        assertEquals("Asha", named("Asha", after)); assertEquals("Asha", named("Asha", before))
        assertNull(named(null, after)); assertNull(named("  ", after)); assertNull(named(TreeNav.NO_CLIENT, after))
        // S5 could write the sender's own name or e-mail there until 22:26 IST on 23 Dec 2026
        for (v in listOf(sender, " mira  test".trim().replace("  ", " "), mail)) assertNull(named(v, before), v)
        assertEquals(sender, named(sender, after), "from then on the phone alone names the client, a sender who is one included")
        assertNull(named(sender, "not a date"), "a version that cannot be read is not trusted")
        val p = SurveyPrep.fresh(l, w, h); set(p, "front")
        val pic = mapOf("front" to sent(sphere, p, "front"))
        val r = assertNotNull(back(record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front")), pic))
        assertEquals(listOf("Asha", "Flat 9", "2 BHK"), listOf(r.client, r.site, r.title))
        val bare = assertNotNull(back(record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"), client = null, site = null, title = " "), pic))
        assertNull(bare.client); assertEquals("", bare.site); assertEquals(PublicRestore.NO_TITLE, bare.title)
    }

    @Test fun `two sites under one title are two projects - so no site is lost, and one answer to whose they are never takes both`() {
        fun f(title: String, site: String, called: String = title) = PublicRestore.Filed(title, site, called)
        val others = listOf(f("2BHK", "Sea View 4"), f("Shop", Renames.NO_SITE))
        fun at(called: String, site: String, vararg more: PublicRestore.Filed) = PublicRestore.apart(called, site, others + more)
        assertEquals("Villa", at("Villa", "Flat 17")); assertEquals("2BHK", at("2BHK", " sea view 4"), "the same project's next room, as the tree compares names")
        assertEquals("2BHK (Flat 17)", at("2BHK", "Flat 17"), "a room knows its project by client and title alone")
        assertEquals("2BHK (Flat 17)", at("2BHK", "Flat 17", f("2BHK (Flat 17)", "Flat 17", "2BHK")), "and that flat's next room joins it")
        // it is known by what S5 calls it, wherever the person has moved or however renamed the others: a title typed here is somebody's own
        assertEquals("Old flat", at("2BHK", "Flat 17", f("Old flat", "Flat 17", "2BHK")))
        assertEquals("2BHK (Flat 17) 3", at("2BHK", "Flat 17", f("2BHK (Flat 17)", "Flat 17")), "S5 calls that one 2BHK (Flat 17): it is another project")
        assertEquals("2BHK (Flat 17) 3", at("2BHK", "Flat 17", f("2BHK (Flat 17)", "Elsewhere", "2BHK")), "never another site's")
        assertEquals("2BHK (no site)", at("2BHK", Renames.NO_SITE), "a room S5 has no site for is not known to be the other's"); assertEquals("Shop", at("Shop", Renames.NO_SITE))
        assertEquals("${PublicRestore.NO_TITLE} (Flat 17)", at(PublicRestore.NO_TITLE, "Flat 17", f(PublicRestore.NO_TITLE, "Flat 2")))
    }

    @Test fun `when it was taken, how it is filed and what this build does not write go back as they came`() {
        val p = SurveyPrep.fresh(l, w, h); set(p, "front")
        val pic = mapOf("front" to sent(sphere, p, "front"))
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"), work = 20)
        rec["later"] = listOf(1L, 2L)
        val r = assertNotNull(back(rec, pic))
        assertEquals(1_766_500_000_123L, r.taken.toEpochMilli()); assertEquals("2025-12-23", r.date)
        assertEquals(20, r.work)
        assertEquals(setOf("later", "captured_at"), r.extra.keys)
        assertEquals(rec["captured_at"], r.extra["captured_at"], "byte for byte, whatever zone the phone is in now")
        val unfiled = assertNotNull(back(record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"), work = null), pic))
        assertNull(unfiled.work); assertTrue("work" in unfiled.extra && unfiled.extra["work"] == null, "not filed to a work stays so")
    }

    @Test fun `MCFT's work is said, and a record this build cannot read whole keeps no version to be replaced by`() {
        val p = SurveyPrep.fresh(l, w, h); set(p, "front")
        p.surface("front").marks.add(mark("m1", "D", "FD1", 300.0, 1200.0, 0.0, 2053.0))
        val pic = mapOf("front" to sent(sphere, p, "front"))
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"))
        assertEquals(after, assertNotNull(back(rec, pic)).version)
        assertTrue(assertNotNull(back(rec, pic, stored(rec, held = true))).held)
        // a mark of a kind this build cannot read is left out here, so a record of this phone's would take it off S5
        @Suppress("UNCHECKED_CAST")
        val els = ((((rec["prep"] as Map<String, Any?>)["w"] as Map<String, Any?>)["front"] as Map<String, Any?>)["els"] as List<Any?>)
        val odd = MiniJson.parse("""{"id":"m9","t":"Z","code":"FZ9"}""")
        @Suppress("UNCHECKED_CAST")
        val rec2 = LinkedHashMap(rec).also { o -> o["prep"] = LinkedHashMap(rec["prep"] as Map<String, Any?>).also { pp ->
            pp["w"] = LinkedHashMap(pp["w"] as Map<String, Any?>).also { ww -> ww["front"] = LinkedHashMap(ww["front"] as Map<String, Any?>).also { it["els"] = els + odd } } } }
        val part = assertNotNull(back(rec2, pic))
        assertNull(part.version)
        assertEquals(PublicSend.Record.ASK, PublicSend.record(stored(rec2), PublicSend.Known(part.version, sent = true, saved = true),
            record(part.prep, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"))), "and so the person is asked before it is replaced")
    }

    @Test fun `what is no capture this phone can show is not filed at all`() {
        val p = SurveyPrep.fresh(l, w, h); set(p, "front")
        val pic = mapOf("front" to sent(sphere, p, "front"))
        val rec = record(p, "MCAP-0a1b2c3d4e5f", "Hall", faces = setOf("front"))
        assertNull(back(LinkedHashMap(rec).also { it.remove("prep") }, pic))
        assertNull(back(LinkedHashMap(rec).also { it["prep"] = mapOf("v" to 1L) }, pic))
        assertNull(back(LinkedHashMap(rec).also { it["L"] = null }, pic), "a room of six faces needs its three sizes")
        val none = assertNotNull(back(rec, emptyMap()), "a room S5 has no picture of still has its marks")
        assertTrue(SurveyPrep.SURFACES.none { none.prep.surface(it).done() })
    }

    // ---- which rooms are asked for ----

    @Test fun `the list is read, and only what is not here and was not deleted here is asked for - the newest first`() {
        @Suppress("UNCHECKED_CAST")
        fun list(s: String) = PublicRestore.rows(MiniJson.parse(s) as Map<String, Any?>)
        val rows = assertNotNull(list("""{"rooms":[
            {"room":"Hall","capture":"MCAP-1","captured_at":"2026-12-20T10:00:00+05:30","updated_at":"x","images":["front","photo","roof",7]},
            {"room":"Hall","capture":"MCAP-2","captured_at":null,"updated_at":"x","images":[]},
            {"room":"Bed","capture":"MCAP-3","captured_at":"2026-12-20T04:31:00Z","updated_at":"x","images":["left"]},
            {"room":"Bed","capture":"../../etc","images":[]},{"room":"","capture":"MCAP-4"},{"capture":"MCAP-5"},"x"]}"""))
        assertEquals(listOf("MCAP-1", "MCAP-2", "MCAP-3"), rows.map { it.capture }, "a row that could not be asked for, or whose id is no file name, is left out")
        assertEquals(listOf("front", "photo"), rows[0].images)
        fun want(here: Set<String> = emptySet(), gone: Set<String> = emptySet()) = PublicRestore.wanted(rows, here, gone).map { it.capture }
        assertEquals(listOf("MCAP-3", "MCAP-1", "MCAP-2"), want(), "10:01 IST before 10:00 IST: the moments are compared, not their text")
        assertEquals(listOf("MCAP-3", "MCAP-2"), want(here = setOf("MCAP-1")), "what is on the phone stays")
        assertEquals(listOf("MCAP-1", "MCAP-2"), want(gone = setOf("MCAP-3")), "what was deleted here does not come back by itself")
        assertEquals(listOf("MCAP-2"), want(here = setOf("MCAP-1"), gone = setOf("MCAP-3", "MCAP-1")), "asking empties that list (the pin below), so one deleted since stays away though the run still goes on")
        assertNull(list("""{"error":"No such endpoint"}"""), "an S5 that does not read back gives no list")
        assertNull(PublicRestore.rows(null))
        assertEquals(emptyList(), list("""{"rooms":[]}"""))
    }

    @Test fun `rooms come by themselves after a sign-in and to an empty phone - over rooms that are here an update only offers them`() {
        assertTrue(PublicRestore.comes(asked = false, signedIn = true, empty = false)); assertTrue(PublicRestore.comes(asked = false, signedIn = false, empty = true))
        assertTrue(PublicRestore.comes(asked = true, signedIn = false, empty = false), "the person asked")
        assertFalse(PublicRestore.comes(asked = false, signedIn = false, empty = false), "one of them may have been deleted here, by a build that noted no deletes")
    }

    @Test fun `a capture's id is a safe file name`() {
        for (ok in listOf("MCAP-0a1b2c3d4e5f", "a", "7", "x".repeat(80), "a.b_c-d")) assertTrue(PublicRestore.idOk(ok), ok)
        for (no in listOf("", ".", "..", "../x", "a/b", "a b", "-a", "_a", "x".repeat(81), "é1", "a\u0000")) assertFalse(PublicRestore.idOk(no), no)
    }

    @Test fun `the moment S5 stopped writing the sender is the contract's`() {
        assertEquals(Instant.parse("2026-12-23T16:56:00Z"), PublicRestore.CLIENT_TRUSTED)
    }
}

/**
 * The half of it that is in :app (RoomsBack, PublicRooms), read as text: what a phone would have to be filled, crashed and
 * filled again to see. What each step is for is DESIGN-public-signin §26.
 */
class RoomsBackPinsTest {
    private fun app(name: String): String = java.io.File("../app/src/main/kotlin/com/malletcrafts/interiorestimate/$name").readText()
    private fun count(text: String, needle: String): Int = text.split(needle).size - 1
    /** The needles stand in [text], each after the one before. */
    private fun order(text: String, vararg needles: String) {
        var at = -1
        for (n in needles) { val i = text.indexOf(n, at + 1); assertTrue(i > at, "'$n' does not follow (at $i, after $at)"); at = i }
    }

    @Test fun `a room is filed whole or not at all - its row goes in last, and one that is there is never touched`() {
        val src = app("RoomsBack.kt")
        val file = src.substringAfter("private suspend fun file(").substringBefore("/** A small black picture")
        order(file, "if (there()) return@withContext false", "preps.save(id, room.prep, room.l, room.w, room.h)", "if (!part.renameTo(pano))",
            "withContext(Dispatchers.Main) {", "Catalogue(context).place(", "PublicRooms.restored(", "withContext(Dispatchers.Main) {", "store.insert(row)", "catch (e: Exception)", "if (shell != null || !there()) {", "pano.delete()")
        // a row that had lost both its picture and its marks (an earlier build's "Remove local copy") is given them, at its own
        // place: it is no room that is there, and no second row is made of it
        assertTrue("fun there() = store.all().any { it.deviceId == id && whole(context, it) }" in file && "val shell = store.all().firstOrNull { it.deviceId == id }" in file)
        assertTrue("shell?.let { File(it.panoPath) } ?:" in file && "if (shell == null) store.insert(row) else store.setNames(" in file)
        // cut off half way it is filled again: noted before its first file, and whole when the picture is there, which goes in last
        order(file, "if (shell != null) PublicRooms.change(context, id) { it.filling = true }", "preps.save(", "if (!part.renameTo(pano))"); assertEquals(1, count(app("PublicRooms.kt"), "filling = it["))
        assertTrue("File(c.panoPath).exists() || SurveyPrepStore(context).exists(c.deviceId) && PublicRooms.read(context, c.deviceId)?.filling != true\n" in src.substringAfter("private fun whole("))
        // it is this account's room, read for it: another one that signed in meanwhile is given none of it
        val bring = src.substringAfter("private suspend fun bring(").substringBefore("\n    }\n")
        assertTrue(bring.indexOf("val who = PublicAccount.read(context).who") in 0 until bring.indexOf("get(address(")); order(file, "if (PublicAccount.read(context).who != who) throw Shut()", "PublicRooms.restored(context, id, who,")
        // the project's row is on disk before the capture's is, so no kill in between leaves a room the tree does not list
        assertEquals(1, count(app("Catalogue.kt"), "prefs.edit().putString(\"local_sites\", arr.toString()).let { if (BuildConfig.PUBLIC_SIGNIN) it.commit() else it.apply() }"))
        assertEquals(1, count(src, "store.insert("), "one row for each room, in one place")
        assertFalse(Regex("""store\.(setState|setRoomSize|setWork|setProject|delete)\(""").containsMatchIn(src), "no row that is there is changed")
        assertTrue("captureDate = room.date" in file && "createdAt = room.taken.toEpochMilli()" in file, "at the moment it was taken, not the moment it came")
        assertTrue("room.client ?: TreeNav.NO_CLIENT\n" in file && "customerName = client" in file, "a room without a client is filed under none -- never under the sender")
        // the catalogue is read, changed and written whole: only the main thread writes it, as for every row typed by hand
        assertTrue(file.indexOf("withContext(Dispatchers.Main) {") < file.indexOf("Catalogue(context)"))
    }

    @Test fun `a room stands in the project S5 has it in, whoever's it is, and every record takes title and site from that project's row`() {
        val file = app("RoomsBack.kt").substringAfter("private suspend fun file(").substringBefore("/** A small black picture")
        val rooms = app("PublicRooms.kt"); val cat = app("Catalogue.kt"); val back = app("RoomsBack.kt")
        // one rule for a room with a client and for one without: S5's title and site are the project's own, kept with its row
        val place = cat.substringAfter("fun place(masters: JSONObject?, client: String, site: String, called: String): String {").substringBefore("\n    }\n")
        order(place, "PublicRestore.apart(called, at, projects(masters).filter { same(it.client, client) }", "titleFor(it.client, it.title) ?: it.title", "addLocal(client, at, title, siteType = \"\", s5Title = called)", "return title")
        order(file, "val title = Catalogue(context).place(store.masters(), client, room.site, room.title)", "projectTitle = title, customerName = client,")
        assertEquals(0, count(rooms + back, "addLocal("), "no other row is made for them")
        // an emptied row alone keeps the names it has here, and only where S5's record is this phone's own last one; what S5 calls it is noted, so that the sync sees the difference
        order(file, "val own = shell?.takeIf { PublicSend.earlier(stored, PublicRooms.read(context, id)?.before ?: 0L) }", "if (own != null && hidden(context).none { it.deviceId == id }) return@withContext own", "val client = own?.customerName ?: room.client", "if (own != null) PublicSend.names(stored.record) else PublicRooms.names(context, row)")
        assertEquals(1, count(app("AsIsUpload.kt"), "projectTitle = if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.title(ctx, c) else c.projectTitle,"))
        assertEquals(1, count(app("AsIsUpload.kt"), "val customer = if (BuildConfig.PUBLIC_SIGNIN) \"\" else runCatching {"), "no ERP customer in a public copy, or a client of the same name never goes")
        assertTrue("\"project_title\" to title(context, c)" in rooms.substringAfter("fun names(context: Context, c: CaptureStore.Capture): String = PublicSend.names("), "and what is compared with S5's is what the record says")
        order(rooms.substringAfter("fun called(context: Context, c: CaptureStore.Capture): String ="), "Catalogue(context).titleFor(c.customerName, c.projectTitle)", "?: read(context, c.deviceId)?.names?.substringAfterLast(\"\\n\")?.ifEmpty { null }", "?: c.projectTitle")
        // the row says it for every room of the project, one taken since too, until the person gives the project a title of their own
        assertEquals(1, count(cat, "touched = true; l.copy(project = n, s5Title = if (n == l.project) l.s5Title else \"\")"))
        // a staff build's rows are written as ever: the key is there only where the two titles are not one
        assertEquals(1, count(cat, ".apply { if (it.s5Title.isNotEmpty()) put(\"s5_title\", it.s5Title) }")); assertEquals(1, count(cat, "if (same(s5Title, p)) \"\" else s5Title.trim()")); assertTrue("s5Title: String = project)" in cat)
        // rooms no project lists are listed again under what S5 calls them, and the screens' own way to list a room (isIn) says which those are
        assertTrue("listed.none { c.isIn(it) }" in back.substringAfter("private fun hidden(")); assertEquals(1, count(back, "private fun hidden("))
        val list = back.substringAfter("private fun list(").substringBefore("\n    }\n")
        order(list, "val client = c.customerName.ifBlank { TreeNav.NO_CLIENT }", "store.setNames(c.deviceId, client, Catalogue(context).place(store.masters(), client, PublicRooms.placed(context, c), PublicRooms.called(context, c)))")
        assertEquals(1, count(back, "hidden(context).filter { whole(context, it) }.also { list(context, it) }.size"))
    }

    @Test fun `a room that only its title showed is listed under its own client, once, before anything is drawn`() {
        val back = app("RoomsBack.kt"); val cat = app("Catalogue.kt")
        val split = back.substringAfter("fun split(context: Context) {").substringBefore("\n    }\n")
        // BY THE TREE A PUBLIC COPY LISTS: a staff sign-in that a staff build left is forgotten before the tree is read -- with it a project stands under the
        // client S5 names, without it under the phone's own list's, and the screens' own forgetting comes too late for a step that runs once. AND ONCE MORE
        // WHERE ONE IS FOUND: a staff build ran here since, which lists rooms by the title alone -- noted before the sign-in goes, so a start cut off there finds it again.
        // Then the rooms no project lists by its client, of those a title lists: a project deleted here showed none of its rooms, and stays deleted
        order(split, "if (S5Session.staffHeld(context)) cat.split = false", "S5Session.forgetStaff(context)", "if (cat.split) return", "val titles = cat.projects(CaptureStore(context).masters()).map { it.title }",
            "list(context, hidden(context).filter { c -> titles.any { it.equals(c.projectTitle, true) } })", "cat.split = true")
        assertEquals(1, count(back, "cat.split = false")); assertEquals(1, count(back, "cat.split = true"))
        // found: whatever forgetStaff forgets -- anything in the staff sign-in's file but its count of sign-outs, or a key pair
        val session = app("S5Session.kt")
        assertTrue("fun staffHeld(context: Context): Boolean =\n        synchronized(lock) { prefs(context).all.keys.any { it != \"epoch\" } } || FrappeClient.authorization(context) != null\n" in session)
        val forget = session.substringAfter("fun forgetStaff(context: Context) {").substringBefore("\n    }\n")
        assertTrue("if (p.all.keys.any { it != \"epoch\" }) p.edit().clear()" in forget && "FrappeClient.forgetKey(context)" in forget, "the same two")
        assertTrue(".remove(\"key\").remove(\"secret\")" in app("FrappeClient.kt").substringAfter("fun forgetKey(context: Context) {").substringBefore("\n        }\n"))
        // once for each phone's rows, so that a project deleted later is not listed again: noted with the rows, on disk, after the last of them, and a backup carries it with them
        assertTrue("get() = prefs.getBoolean(\"split\", false)" in cat && "prefs.edit().putBoolean(\"split\", v).commit()" in cat); assertTrue("context.getSharedPreferences(\"catalogue\", Context.MODE_PRIVATE)" in cat)
        // as the process of a public copy starts, whoever started it, and a failure there never keeps the app from starting
        val start = app("SitePhotosApp.kt").substringAfter("override fun onCreate() {")
        order(start, "if (BuildConfig.PUBLIC_SIGNIN) PublicSession.load(this)", "if (BuildConfig.PUBLIC_SIGNIN) runCatching { RoomsBack.split(this) }")
        assertEquals(0, count(app("MainActivity.kt") + app("SyncWorker.kt") + app("PublicRooms.kt"), "RoomsBack.split(")); assertEquals(1, count(back, "fun split("))
    }

    @Test fun `an answer names the client of the rooms that are ticked, and wherever it is cut off every room is in a project of the tree`() {
        val rooms = app("PublicRooms.kt"); val main = app("MainActivity.kt"); val ui = app("PublicRoomsUi.kt")
        // the rooms the question lists are the ones the answer moves, less those the person unticked
        assertEquals(1, count(main, "NameClientDialog(title, cat.localSiteFor(TreeNav.NO_CLIENT, title), PublicRooms.unnamed(queue, title),")); assertEquals(1, count(main, "PublicRooms.nameClient(context, cat, store, title, name, ids)"))
        assertTrue("mutableStateOf(rooms.map { it.deviceId }.toSet())" in ui && "name?.let { onSave(it, ticked) }" in ui && "enabled = name != null && ticked.isNotEmpty()" in ui)
        val name = rooms.substringAfter("fun nameClient(").substringBefore("\n    }\n")
        assertEquals(1, count(name, "val rooms = unnamed(store.all(), title).filter { it.deviceId in ids }"))
        // their new project is there before the first of them moves, and the old one goes after the last: nothing is remembered room by room
        order(name, "val now = cat.place(masters, to, site, called(context, rooms.firstOrNull() ?: return))", "for (c in rooms) store.setNames(c.deviceId, to, now)",
            "if (unnamed(store.all(), title).isEmpty()) cat.removeLocal(\"project\", TreeNav.NO_CLIENT, site, title)")
        assertFalse("change(" in name)
    }

    @Test fun `what is asked for is the pure rule's, one request at a time, and a 401 is answered once`() {
        val src = app("RoomsBack.kt")
        assertEquals(1, count(src, "PublicRestore.wanted(rows, here, gone(context))"))
        assertEquals(1, count(src, "val here = all.filter { whole(context, it) }.map { it.deviceId }.toSet()"), "every room that is on the phone and can be opened there")
        assertEquals(1, count(src, "AsIsUpload.PUBLIC_GATE.withLock { call(PublicSend.BEARER + with) }"), "on the line the uploads take")
        for (call in listOf("AsIsUpload.send(", "AsIsUpload.fetchBytes(")) {
            assertEquals(1, count(src, call), call)
            assertTrue(src.substring(0, src.indexOf(call)).substringAfterLast("\n    /**").contains("ask {"), "$call goes through ask")
        }
        assertEquals(1, count(src, "PublicSend.freshOnce("))
        assertTrue("if (e.code == 401 || e.code == 403) throw Shut()" in src, "a sign-in that is over or an account not let in stops it")
        // the account's own name is S5's word of this moment: a client that equals it may be S5's doing
        order(src, "val me = PublicSession.look(now = true)", "PublicRestore.room(row, stored, sizes, me.name, me.email,")
    }

    @Test fun `what was deleted on this phone is noted before its row goes, in the file no backup carries`() {
        val main = app("MainActivity.kt")
        val del = main.substringAfter("onDelete = {\n                        // The row and the files, then back to the room.").substringBefore("navCapture = null; navFace = null")
        order(del, "RoomsBack.deleted(context, cap.deviceId)", "AsIsUpload.forget(context, cap.deviceId)", "store.delete(cap.deviceId)", "deleteCaptureFiles(context, cap.deviceId, q?.panoPath ?: \"\")")
        // what lies beside the row goes after it, in one place for a delete here alone and for one at MCFT too (section 27)
        order(app("CaptureFiles.kt"), "FacePrepStore(context).delete(id)", "SurveyPrepStore(context).delete(id)", "File(pano).delete()", "context.contentResolver.delete(", "arrayOf(\"\$id%\")")
        val src = app("RoomsBack.kt")
        assertTrue("private const val PREFS = \"public_signin\"" in src, "a new phone has deleted nothing, and asks for its rooms")
        assertTrue("putStringSet(KEY_GONE, gone(context) + id)" in src && "putStringSet(KEY_GONE, gone(context) - id)" in src, "until it was brought back on purpose")
        // a sign-out ends a run and lets the next sign-in ask again; what was deleted stays deleted
        val forget = src.substringAfter("fun forget(context: Context) {").substringBefore("\n    }\n")
        assertTrue("remove(KEY_DONE)" in forget && "KEY_GONE" !in forget)
        // a tap asks for them all: the list starts again, so one deleted while the run waits stays away -- and the request stays until it is answered
        val start = src.substringAfter("fun start(context: Context, asked: Boolean = false) {").substringBefore("\n    }\n")
        assertTrue("putBoolean(KEY_ASKED, true).remove(KEY_DONE).remove(KEY_GONE)" in start.substringBefore("} else if (")); assertEquals(2, count(src, "remove(KEY_ASKED)"), "answered, or signed out")
        assertTrue("RoomsBack.forget(context)" in app("PublicSigninClient.kt").substringAfter("suspend fun signOut() {"))
    }

    @Test fun `it starts by itself once for each sign-in, and when the person asks`() {
        val leg = app("SyncWorker.kt").substringAfter("private suspend fun publicLeg(store: CaptureStore) {").substringBefore("\n    }\n")
        order(leg, "PublicSession.look()", "PublicRooms.queue(ctx, store)", "if (AsIsUpload.publicCanSend(ctx)) RoomsBack.start(ctx)")
        val src = app("RoomsBack.kt")
        assertTrue("if (prefs(context).getString(KEY_DONE, null) == PublicAccount.read(context).email) return" in src)
        assertTrue("if (asked) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP" in src)
        // over rooms that are here an update counts and offers, before anything of a room is asked for; the person's own sign-in brings them
        val run = src.substringAfter("private suspend fun run(context: Context): Boolean {").substringBefore("\n    }\n")
        order(run, "PublicRestore.wanted(", "val offered = closed(context, rows.map { it.capture }.toSet())",
            "if (!PublicRestore.comes(asked, prefs(context).getBoolean(KEY_DUE, false), all.isEmpty()) && offered.isNotEmpty()) {", "putStringSet(KEY_OFFER, offered)", "return true", "bring(context, row, me)")
        assertEquals(1, count(app("PublicSigninClient.kt"), "RoomsBack.signedIn(context)")); assertTrue("RoomsBack.signedIn(context)" in app("PublicSigninClient.kt").substringAfter("suspend fun signIn() = once {").substringBefore("/** \"Send to MCFT\""))
        assertEquals(1, count(app("MainActivity.kt"), "if (client == null && proj == null && PublicSignin.canSend(pub.phase)) RoomsOfferBanner()"), "offered over the list of clients")
        // rooms that are here and listed nowhere are listed again only when the person asks for their rooms: the project may have been deleted
        assertEquals(1, count(run, "if (asked) relist(context) else 0"))
        val ui = app("PublicSigninUi.kt")
        assertTrue("if (PublicSignin.canSend(pub.phase)) DrawerLine(tx.signin_drawer_bring_back," in ui, "a row in the drawer, for an account that is let in")
        assertTrue("RoomsBack.start(context, asked = true)" in app("MainActivity.kt"))
    }

    @Test fun `a room that came back counts as sent, by the same measure the sync asks again with`() {
        val rooms = app("PublicRooms.kt")
        val restored = rooms.substringAfter("fun restored(").substringBefore("\n    }\n")
        assertTrue("k.faces = LinkedHashMap(keys(prep, size) { it in pictured })" in restored, "what each picture is cut by, from the prep as it was read back")
        assertTrue("k.version = room.version" in restored && "k.held = room.held" in restored && "k.still.putAll(room.unsure)" in restored && "\"done\"" in restored)
        assertFalse("enqueue" in restored, "nothing of it is sent")
        order(app("RoomsBack.kt"), "preps.save(id, room.prep, room.l, room.w, room.h)", "val prep = preps.load(id)", "PublicRooms.restored(context, id, who, ", "room, prep, preps.loadSize(id),")
        // the picture of a face is squared only where there is one: the job and the sync ask the same function
        assertEquals(1, count(app("AsIsUpload.kt"), "val pictured = AsIsUpload.pictured(c, prep)")); assertEquals(2, count(rooms, "AsIsUpload.pictured(c, prep)"))
    }

    @Test fun `a question is asked with the safe answer first, and a room's 360 is not thrown away for a copy S5 does not have`() {
        val ui = app("PublicRoomsUi.kt")
        order(ui.substringAfter("private fun Choice("), "TextButton(onClick = onSafe)", "TextButton(onClick = onOther)")
        assertTrue("safe = tx.ask_room_newer_leave, other = tx.ask_room_newer_replace" in ui && "safe = tx.ask_room_figures_leave, other = tx.ask_room_figures_send" in ui)
        assertEquals(1, count(app("MainActivity.kt"), "if (!BuildConfig.PUBLIC_SIGNIN && keptRow != null && keptFile != null && SurveyPrep.localCopyRemovable(keptRow.state)) ({"))
        // a room with no 360 shows no step that turns one
        val prep = app("SurveyPrepScreen.kt")
        assertEquals(1, count(prep, "val turns = !single && previewPano.faces == null")); assertEquals(2, count(prep, ".filter { turns || it != StepRoute.PANO }"))
        assertEquals(1, count(prep, "if (!turns && m == StepRoute.PANO) return"))
    }
}

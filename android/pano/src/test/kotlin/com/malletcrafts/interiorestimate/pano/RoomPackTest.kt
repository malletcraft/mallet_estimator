package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The photo pack (Amit, 20 Dec 2026): a room's photos with its survey marks
 * left blank, sent to a client who fills in the figures and may add marks of
 * their own, then sent back and merged into the same room. These tests build
 * a whole room (a 360 tour with walls, a window with four corners, spots, a
 * wish, a vendor mark and a scope mark, two single photos), pack it, open it
 * as the client would, fill it in, send it back and merge it.
 */
class RoomPackTest : RoomPackBase() {

    private val tourId = "MCAP-000000000001"
    private val p1Id = "MCAP-000000000002"
    private val p2Id = "MCAP-000000000003"
    private val fourCorners = listOf(listOf(0.0, 0.496774), listOf(1.0, 0.0), listOf(1.0, 1.0), listOf(0.0, 1.0))
    private val encode: (Map<String, Any?>) -> String = { jsonOf(it) }

    private class Fx(val tour: RoomPack.Capt, val p1: RoomPack.Capt, val p2: RoomPack.Capt) {
        /** Newest first, the way the capture store lists them. */
        fun all(): List<RoomPack.Capt> = listOf(p2, p1, tour)
    }

    private class Back(val bytes: ByteArray, val client: List<RoomPack.Capt>)

    private fun trio(m: RoomPack.Merged): List<Int> = listOf(m.filled, m.added, m.kept)

    private fun fx(): Fx {
        val tp = SurveyPrep.fresh(L, W, H)
        for (s in SurveyPrep.SURFACES) for (k in SurveyPrep.SLOTS) tp.surface(s).set[k] = true
        tp.surface("left").set["top"] = false
        tp.addMarkAt("front", "W", 1000.0, 1500.0, W, H, "w1")
        val d1 = tp.addMarkAt("front", "D", 2000.0, 1000.0, W, H, "d1")
        tp.addMarkAt("front", "E", 500.0, 2000.0, W, H, "e1")
        val s1 = tp.addMarkAt("front", "S", 1500.0, 500.0, W, H, "s1", "db")
        assertEquals("db", Trades.subOf(s1.extra))
        val n1 = tp.addMarkAt("front", "NOTE", 1300.0, 1200.0, W, H, "n1")
        MarkLife.setNote(n1, "check the sill", false)
        val ww1 = tp.addMarkAt("front", "W", 1800.0, 1800.0, W, H, "ww1")
        ww1.extra = SurveyPrep.withKey(ww1.extra, Layers.KEY_BORN, MarkLife.WISH)
        assertEquals(Layers.WISH, Layers.of(ww1.extra))
        val v1 = tp.addMarkAt("front", "D", 900.0, 900.0, W, H, "v1")
        v1.extra = SurveyPrep.withKey(v1.extra, Layers.KEY_BORN, MarkLife.VADD)
        assertEquals(Layers.VENDOR, Layers.of(v1.extra))
        val sc1 = tp.addMarkAt("front", "C", 2400.0, 1200.0, W, H, "sc1")
        sc1.extra = SurveyPrep.withKey(sc1.extra, MarkLife.KEY_LIFE, MarkLife.SCOPE)
        assertEquals(MarkLife.SCOPE, MarkLife.lifeOf(sc1))
        val ff = assertNotNull(SurveyPrep.frameOf("front", tp, L, W, H))
        tp.actual[keyOf(tp, "front", d1, ff)] = 2100.0
        MarkLife.setNote(d1, "keep this", false)
        tp.addMarkAt("right", "C", 700.0, 1000.0, L, H, "c1")
        val rq = tp.addMarkAt("right", "W", 2000.0, 1200.0, L, H, "rq")
        rq.extra = SurveyPrep.withKey(rq.extra, Quad.KEY, fourCorners)
        assertNotNull(Quad.of(rq))
        val x1 = tp.addMarkAt("back", "X", 1000.0, 1000.0, W, H, "x1")
        Trades.setCat(x1, Trades.CIVIL)
        assertEquals(Trades.CIVIL, Trades.catOf(x1.extra))
        val pp1 = SurveyPrep.freshPhoto(1600, 1200)
        val f1 = assertNotNull(SurveyPrep.frameOf("front", pp1, nan, nan, nan))
        pp1.addMarkAt("front", "W", f1.a * 0.3, f1.b * 0.4, f1.a, f1.b, "pw1")
        pp1.addMarkAt("front", "D", f1.a * 0.7, f1.b * 0.6, f1.a, f1.b, "pd1")
        val pp2 = SurveyPrep.freshPhoto(1200, 1600)
        val f2 = assertNotNull(SurveyPrep.frameOf("front", pp2, nan, nan, nan))
        pp2.addMarkAt("front", "E", f2.a * 0.5, f2.b * 0.5, f2.a, f2.b, "pe1")
        return Fx(
            RoomPack.Capt(tourId, false, tp, L, W, H),
            RoomPack.Capt(p1Id, true, pp1, nan, nan, nan),
            RoomPack.Capt(p2Id, true, pp2, nan, nan, nan),
        )
    }

    private fun built(fx: Fx = fx()): RoomPack.Built =
        assertNotNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", fx.all(), "PK1"))

    private fun pictures(b: RoomPack.Built): Map<String, ByteArray> = b.pack.photos.associate { it.entry to jpg(it.entry) }

    /** The surfaces and frames the five photos of `fx()` were cut from. */
    private fun surfaces(): List<String> = listOf("front", "right", "back", "front", "front")

    private fun preps(fx: Fx): List<SurveyPrep.Prep> = listOf(fx.tour.prep, fx.tour.prep, fx.tour.prep, fx.p1.prep, fx.p2.prep)

    private fun frames(fx: Fx): List<SurveyPrep.Frame> = listOf(
        assertNotNull(SurveyPrep.frameOf("front", fx.tour.prep, L, W, H)),
        assertNotNull(SurveyPrep.frameOf("right", fx.tour.prep, L, W, H)),
        assertNotNull(SurveyPrep.frameOf("back", fx.tour.prep, L, W, H)),
        assertNotNull(SurveyPrep.frameOf("front", fx.p1.prep, nan, nan, nan)),
        assertNotNull(SurveyPrep.frameOf("front", fx.p2.prep, nan, nan, nan)),
    )

    /** The client's side: open the pack, fill a figure and a note, add two marks, pack it back. */
    private fun sendBack(fx: Fx): Back {
        val b = built(fx)
        val out = RoomPack.write(b.pack, pictures(b), encode)
        return withBox { _, box ->
            val o = ok(openIn(out, box))
            val client = o.pack.photos.mapIndexed { i, ph ->
                val prep = assertNotNull(RoomPack.toPrep(ph, 1000, 800), ph.entry)
                RoomPack.Capt("MCAP-C00000000" + (i + 1), true, prep, nan, nan, nan, RoomPack.originOf(o.pack, ph))
            }
            val c1 = client[0].prep
            val f1 = assertNotNull(SurveyPrep.frameOf("front", c1, nan, nan, nan))
            val w1 = c1.surface("front").marks.first { it.id == "w1" }
            c1.actual[keyOf(c1, "front", w1, f1)] = 905.0
            MarkLife.setNote(w1, "painted over", false)
            val cl = c1.addMarkAt("front", "W", f1.a * 0.5, f1.b * 0.5, f1.a, f1.b, "cl1")
            c1.actual[keyOf(c1, "front", cl, f1)] = 640.0
            val c2 = client[1].prep
            val f2 = assertNotNull(SurveyPrep.frameOf("front", c2, nan, nan, nan))
            val cn = c2.addMarkAt("front", "NOTE", f2.a * 0.5, f2.b * 0.5, f2.a, f2.b, "cn1")
            MarkLife.setNote(cn, "tile is cracked here", false)
            val back = assertNotNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", client.asReversed(), "ignored"))
            Back(RoomPack.write(back.pack, pictures(back), encode), client)
        }
    }

    // ---- building the pack -----------------------------------------------------

    @Test
    fun `a room is packed as its finished walls then its single photos`() {
        val b = built()
        val pk = b.pack
        assertEquals("PK1", pk.id)
        assertFalse(pk.back)
        assertEquals("Kitchen", pk.room)
        assertEquals("Mr Shah", pk.customer)
        assertEquals("Flat 17", pk.title)
        assertEquals(listOf("p1.jpg", "p2.jpg", "p3.jpg", "p4.jpg", "p5.jpg"), pk.photos.map { it.entry })
        assertEquals(listOf("front", "right", "back", "photo", "photo"), pk.photos.map { it.face })
        assertEquals(listOf(tourId, tourId, tourId, p1Id, p2Id), pk.photos.map { it.src })
        assertEquals(listOf("d1", "e1", "s1", "w1"), pk.photos[0].marks.map { it.id }.sorted())
        assertEquals(listOf("c1", "rq"), pk.photos[1].marks.map { it.id }.sorted())
        assertEquals(listOf("x1"), pk.photos[2].marks.map { it.id })
        assertEquals(listOf("pd1", "pw1"), pk.photos[3].marks.map { it.id }.sorted())
        assertEquals(listOf("pe1"), pk.photos[4].marks.map { it.id })
        assertEquals(setOf("p1.jpg", "p2.jpg", "p3.jpg", "p4.jpg", "p5.jpg"), b.picks.keys)
        val want = listOf(
            Triple(tourId, "front", false), Triple(tourId, "right", false), Triple(tourId, "back", false),
            Triple(p1Id, "front", true), Triple(p2Id, "front", true),
        )
        for ((i, ph) in pk.photos.withIndex()) {
            val pick = assertNotNull(b.picks[ph.entry])
            assertEquals(want[i].first, pick.captureId)
            assertEquals(want[i].second, pick.surface)
            assertEquals(want[i].third, pick.photo)
            assertFalse(pick.reuse, "Amit's own pictures are drawn again, never reused")
        }
    }

    @Test
    fun `every mark goes out blank and locked, and the wish, vendor, scope and note marks stay home`() {
        val b = built()
        val ids = b.pack.photos.flatMap { ph -> ph.marks.map { it.id } }
        for (stay in listOf("n1", "ww1", "v1", "sc1")) assertFalse(ids.contains(stay), stay + " must not travel")
        for (ph in b.pack.photos) for (pm in ph.marks) {
            assertTrue(pm.own, pm.id)
            assertTrue(pm.figures.isEmpty(), pm.id + " carries no figure")
            assertEquals("", pm.note, pm.id + " carries no note")
        }
        val d1 = b.pack.photos[0].marks.first { it.id == "d1" }
        assertTrue(d1.figures.isEmpty() && d1.note.isEmpty(), "what Amit already knows stays with Amit")
    }

    @Test
    fun `a mark goes out as fractions of its face with its code, sub kind, trade and four corners`() {
        val fx = fx()
        val b = built(fx)
        val frs = frames(fx)
        val ps = preps(fx)
        for ((i, ph) in b.pack.photos.withIndex()) {
            val fr = frs[i]
            for (pm in ph.marks) {
                val e = assertNotNull(ps[i].surface(surfaces()[i]).marks.firstOrNull { it.id == pm.id }, pm.id)
                assertEquals(e.t, pm.t)
                assertEquals(e.code, pm.code)
                assertEquals(frac(e.x0 / fr.a), pm.x0, 1e-9, pm.id + " x0")
                assertEquals(frac(e.x1 / fr.a), pm.x1, 1e-9, pm.id + " x1")
                assertEquals(frac(e.y0 / fr.b), pm.y0, 1e-9, pm.id + " y0")
                assertEquals(frac(e.y1 / fr.b), pm.y1, 1e-9, pm.id + " y1")
                assertTrue(pm.x1 > pm.x0 && pm.y1 > pm.y0, pm.id)
                assertTrue(pm.x0 >= 0.0 && pm.x1 <= 1.0 && pm.y0 >= 0.0 && pm.y1 <= 1.0, pm.id + " lies inside its face")
                assertEquals(pm.id == "rq", pm.quad != null, pm.id + " quad")
                assertEquals(if (pm.id == "s1") "db" else null, pm.sub, pm.id + " sub")
                assertEquals(if (pm.id == "x1") Trades.CIVIL else null, pm.cat, pm.id + " trade")
            }
        }
        val q = assertNotNull(b.pack.photos[1].marks.first { it.id == "rq" }.quad)
        for (i in 0..3) for (j in 0..1) assertEquals(fourCorners[i][j], q[i][j], 1e-5)
    }

    @Test
    fun `a room of single photos only is packed too, and nothing is packed without photos`() {
        val fx = fx()
        val only = assertNotNull(RoomPack.build("Hall", "Mr Shah", "Flat 17", listOf(fx.p1), "PK2")).pack
        assertEquals(listOf("photo"), only.photos.map { it.face })
        assertEquals(listOf(p1Id), only.photos.map { it.src })
        assertNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", emptyList(), "PK1"))
        val bare = RoomPack.Capt(tourId, false, SurveyPrep.fresh(L, W, H), L, W, H)
        assertNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", listOf(bare), "PK1"), "no finished wall, no photo")
    }

    @Test
    fun `a pack needs a room name, a project title and a safe id`() {
        val fx = fx()
        assertNull(RoomPack.build("  ", "Mr Shah", "Flat 17", fx.all(), "PK1"))
        assertNull(RoomPack.build("Kitchen", "Mr Shah", "  ", fx.all(), "PK1"))
        assertNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", fx.all(), "bad id"))
        assertNotNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", fx.all(), "PK1"))
    }

    @Test
    fun `a written pack opens again with the same manifest and the same pictures`() {
        val b = built()
        val pics = pictures(b)
        val bytes = RoomPack.write(b.pack, pics, encode)
        withBox { root, box ->
            val o = ok(openIn(bytes, box))
            assertEquals(jsonOf(RoomPack.manifest(b.pack)), jsonOf(RoomPack.manifest(o.pack)))
            assertEquals(b.pack.photos.map { it.entry }.sorted(), leftIn(box))
            assertEquals(b.pack.photos.map { it.entry }.sorted(), o.files.keys.sorted())
            for (ph in o.pack.photos) {
                val f = assertNotNull(o.files[ph.entry])
                assertTrue(f.readBytes().contentEquals(pics.getValue(ph.entry)), ph.entry)
            }
            assertEquals(listOf("in"), leftIn(root), "nothing is written outside the folder it was given")
        }
        val m = RoomPack.manifest(b.pack)
        assertEquals("mcftpack", m["format"])
        assertEquals(1, m["v"])
    }

    // ---- opening it on the client's phone -----------------------------------------

    @Test
    fun `an opened photo becomes a locked single photo with its frame and its marks in place`() {
        val b = built()
        for (ph in b.pack.photos) {
            val prep = assertNotNull(RoomPack.toPrep(ph, 1000, 800), ph.entry)
            assertTrue(SurveyPrep.isPhoto(prep), ph.entry)
            val sf = prep.surface("front")
            for (k in SurveyPrep.SLOTS) assertEquals(true, sf.set[k], ph.entry + " " + k)
            assertEquals(true, sf.extra[SurveyPrep.LINES_LOCK], ph.entry + " lines are locked")
            assertTrue(sf.done(), ph.entry)
            val fr = assertNotNull(SurveyPrep.frameOf("front", prep, nan, nan, nan))
            assertEquals(ph.marks.map { it.id }.sorted(), sf.marks.map { it.id }.sorted(), ph.entry)
            for (pm in ph.marks) {
                val e = sf.marks.first { it.id == pm.id }
                assertEquals(pm.t, e.t)
                assertEquals(pm.code, e.code, "the sender's code is kept")
                assertTrue(SurveyPrep.isLocked(e), pm.id)
                assertTrue(RoomPack.owns(e), pm.id)
                assertEquals(RoomPack.OWN, e.extra[RoomPack.KEY])
                if (SurveyPrep.isSpot(pm.t)) {
                    val cx = (pm.x0 + pm.x1) / 2 * fr.a
                    val cy = (pm.y0 + pm.y1) / 2 * fr.b
                    assertEquals(cx - SurveyPrep.SPOT / 2, e.x0, 1e-6, pm.id)
                    assertEquals(cx + SurveyPrep.SPOT / 2, e.x1, 1e-6, pm.id)
                    assertEquals(cy - SurveyPrep.SPOT / 2, e.y0, 1e-6, pm.id)
                    assertEquals(cy + SurveyPrep.SPOT / 2, e.y1, 1e-6, pm.id)
                } else {
                    assertEquals(pm.x0 * fr.a, e.x0, 1e-6, pm.id)
                    assertEquals(pm.x1 * fr.a, e.x1, 1e-6, pm.id)
                    assertEquals(pm.y0 * fr.b, e.y0, 1e-6, pm.id)
                    assertEquals(pm.y1 * fr.b, e.y1, 1e-6, pm.id)
                }
            }
        }
        val right = assertNotNull(RoomPack.toPrep(b.pack.photos[1], 1000, 800)).surface("front")
        assertNotNull(Quad.of(right.marks.first { it.id == "rq" }), "four corners survive")
        val front = assertNotNull(RoomPack.toPrep(b.pack.photos[0], 1000, 800)).surface("front")
        assertEquals("db", Trades.subOf(front.marks.first { it.id == "s1" }.extra))
        val back = assertNotNull(RoomPack.toPrep(b.pack.photos[2], 1000, 800)).surface("front")
        assertEquals(Trades.CIVIL, Trades.catOf(back.marks.first { it.id == "x1" }.extra))
    }

    @Test
    fun `a mark the client sent back opens unlocked and tagged client-added`() {
        val pm = RoomPack.PMark("cx1", "W", "FW9", 0.2, 0.4, 0.2, 0.4, false)
        val prep = assertNotNull(RoomPack.toPrep(RoomPack.PPhoto("p1.jpg", tourId, "front", listOf(pm)), 1000, 800))
        val e = prep.surface("front").marks.single()
        assertEquals(RoomPack.CLIENT, e.extra[RoomPack.KEY])
        assertFalse(SurveyPrep.isLocked(e))
        assertFalse(RoomPack.owns(e))
    }

    @Test
    fun `what came in the pack cannot be moved off its lock, deleted or retyped, the client's own can`() {
        val b = built()
        val prep = assertNotNull(RoomPack.toPrep(b.pack.photos[0], 1000, 800))
        val own = prep.surface("front").marks.first { it.id == "w1" }
        assertTrue(SurveyPrep.isLocked(own))
        assertFalse(MarkLife.unlockable(own))
        assertEquals(own.code + " came in the pack and stays locked", MarkLife.unlockRefusal(Tx.EN, own))
        assertEquals(true, SurveyPrepEdit.setLocked(prep, "w1", false), "still locked afterwards")
        assertTrue(SurveyPrep.isLocked(own))
        assertFalse(prep.deleteMark("w1"))
        assertNotNull(prep.markById("w1"))
        val f = assertNotNull(SurveyPrep.frameOf("front", prep, nan, nan, nan))
        val cl = prep.addMarkAt("front", "W", f.a * 0.5, f.b * 0.5, f.a, f.b, "cl1")
        assertFalse(RoomPack.owns(cl))
        assertNull(MarkLife.unlockRefusal(Tx.EN, cl))
        assertEquals(true, SurveyPrepEdit.setLocked(prep, "cl1", true))
        assertEquals(false, SurveyPrepEdit.setLocked(prep, "cl1", false))
        assertEquals(1, SurveyPrepEdit.lockAll(prep, "front", null, true), "only the client's mark was not locked")
        assertEquals(1, SurveyPrepEdit.lockAll(prep, "front", null, false), "only the client's mark may be unlocked")
        assertTrue(prep.surface("front").marks.filter { RoomPack.owns(it) }.all { SurveyPrep.isLocked(it) })
        assertTrue(prep.deleteMark("cl1"))
        assertNull(prep.markById("cl1"))
    }

    // ---- sending it back and merging it ------------------------------------------

    @Test
    fun `a filled pack merges into the room it came from`() {
        val fx = fx()
        val tp = fx.tour.prep
        val back = sendBack(fx)
        withBox { _, box ->
            val o = ok(openIn(back.bytes, box))
            val pk = o.pack
            assertTrue(pk.back)
            assertEquals("PK1", pk.id)
            assertEquals(listOf("front", "right", "back", "photo", "photo"), pk.photos.map { it.face })
            val client = pk.photos[0].marks.first { it.id == "cl1" }
            assertFalse(client.own)
            assertTrue(pk.photos[0].marks.filter { it.id != "cl1" }.all { it.own })
            val acts = RoomPack.plan(pk, listOf(RoomPack.Held(tourId), RoomPack.Held(p1Id), RoomPack.Held(p2Id)))
            val merges = acts.map { it as? RoomPack.Act.Merge ?: fail("expected a merge into a held room") }
            assertEquals(listOf(tourId, tourId, tourId, p1Id, p2Id), merges.map { it.heldId })
            val targets = listOf(fx.tour, fx.tour, fx.tour, fx.p1, fx.p2)
            var n = 0
            val newId: () -> String = {
                n += 1
                "NEW" + n
            }
            val got = merges.mapIndexed { i, a ->
                RoomPack.merge(targets[i].prep, targets[i].l, targets[i].w, targets[i].h, a.photo, pk.id, newId)
            }
            assertEquals(
                listOf(listOf(2, 1, 0), listOf(0, 1, 0), listOf(0, 0, 0), listOf(0, 0, 0), listOf(0, 0, 0)),
                got.map { trio(it) },
            )
            assertEquals(2, got.fold(RoomPack.Merged()) { a, b -> a + b }.filled)
            assertEquals(2, got.fold(RoomPack.Merged()) { a, b -> a + b }.added)
            val ff = assertNotNull(SurveyPrep.frameOf("front", tp, L, W, H))
            val front = tp.surface("front")
            val w1 = front.marks.first { it.id == "w1" }
            assertEquals(905.0, tp.actual.getValue(keyOf(tp, "front", w1, ff)), 1e-9)
            assertEquals("painted over", MarkLife.noteOf(w1.extra))
            val d1 = front.marks.first { it.id == "d1" }
            assertEquals(2100.0, tp.actual.getValue(keyOf(tp, "front", d1, ff)), 1e-9, "Amit's own figure stays")
            assertEquals("keep this", MarkLife.noteOf(d1.extra))
            val added = front.marks.first { it.extra[RoomPack.FROM] == "PK1:cl1" }
            assertEquals(RoomPack.CLIENT, added.extra[RoomPack.KEY])
            assertFalse(SurveyPrep.isLocked(added))
            assertEquals("W", added.t)
            assertTrue(added.id.startsWith("NEW"), "a fresh id from the id scheme, not the client's")
            assertEquals(client.x0 * ff.a, added.x0, 1e-6)
            assertEquals(client.x1 * ff.a, added.x1, 1e-6)
            assertEquals(client.y0 * ff.b, added.y0, 1e-6)
            assertEquals(client.y1 * ff.b, added.y1, 1e-6)
            assertEquals(640.0, tp.actual.getValue(keyOf(tp, "front", added, ff)), 1e-9)
            assertEquals(front.marks.size, front.marks.map { it.code }.distinct().size, "codes stay unique on the wall")
            val rf = tp.surface("right")
            val note = rf.marks.first { it.extra[RoomPack.FROM] == "PK1:cn1" }
            assertTrue(MarkLife.isNote(note))
            assertEquals("tile is cracked here", MarkLife.noteOf(note.extra))
            val countBefore = front.marks.size + rf.marks.size
            val again = merges.mapIndexed { i, a ->
                RoomPack.merge(targets[i].prep, targets[i].l, targets[i].w, targets[i].h, a.photo, pk.id, newId)
            }
            assertTrue(again.none { it.any() }, "merging the same file twice changes nothing")
            assertEquals(countBefore, front.marks.size + rf.marks.size)
        }
    }

    @Test
    fun `a figure or a note Amit already has is kept, counted and never overwritten`() {
        val fx = fx()
        val tp = fx.tour.prep
        val fr = assertNotNull(SurveyPrep.frameOf("front", tp, L, W, H))
        val d1 = tp.surface("front").marks.first { it.id == "d1" }
        val full = keyOf(tp, "front", d1, fr)
        val key = full.removePrefix(d1.code + ".")
        val theirs = RoomPack.PMark("d1", "D", d1.code, 0.1, 0.2, 0.1, 0.2, true, note = "theirs", figures = mapOf(key to 777.0))
        val photo = RoomPack.PPhoto("p1.jpg", tourId, "front", listOf(theirs))
        assertEquals(listOf(0, 0, 2), trio(RoomPack.merge(tp, L, W, H, photo, "PK1")))
        assertEquals(2100.0, tp.actual.getValue(full), 1e-9)
        assertEquals("keep this", MarkLife.noteOf(d1.extra))
        val near = RoomPack.PMark("d1", "D", d1.code, 0.1, 0.2, 0.1, 0.2, true, note = "keep this", figures = mapOf(key to 2100.2))
        val same = RoomPack.PPhoto("p1.jpg", tourId, "front", listOf(near))
        assertEquals(listOf(0, 0, 0), trio(RoomPack.merge(tp, L, W, H, same, "PK1")), "within half a millimetre is the same figure")
        val gone = RoomPack.PMark("zz9", "D", "FD9", 0.1, 0.2, 0.1, 0.2, true, note = "x")
        val missing = RoomPack.PPhoto("p1.jpg", tourId, "front", listOf(gone))
        assertEquals(listOf(0, 0, 0), trio(RoomPack.merge(tp, L, W, H, missing, "PK1")), "a mark Amit deleted is skipped quietly")
    }

    @Test
    fun `a wall photo does not merge into a single photo, nor a photo into a wall`() {
        val fx = fx()
        val wall = RoomPack.PPhoto("p1.jpg", tourId, "front", listOf(RoomPack.PMark("cx1", "W", "FW9", 0.2, 0.4, 0.2, 0.4, false)))
        assertEquals(listOf(0, 0, 0), trio(RoomPack.merge(fx.p1.prep, nan, nan, nan, wall, "PK1")))
        val photo = RoomPack.PPhoto("p4.jpg", p1Id, "photo", listOf(RoomPack.PMark("cx1", "W", "FW9", 0.2, 0.4, 0.2, 0.4, false)))
        assertEquals(listOf(0, 0, 0), trio(RoomPack.merge(fx.tour.prep, L, W, H, photo, "PK1")))
    }

    // ---- deciding what a pack is on a phone --------------------------------------

    @Test
    fun `a pack is new, skipped or merged by what the phone already holds`() {
        val pk = built().pack
        fun kinds(acts: List<RoomPack.Act>): List<String> = acts.map {
            when (it) {
                is RoomPack.Act.New -> "new"
                is RoomPack.Act.Merge -> "merge"
                is RoomPack.Act.Skip -> "skip"
            }
        }
        assertEquals(List(5) { "new" }, kinds(RoomPack.plan(pk, emptyList())))
        val held = pk.photos.mapIndexed { i, ph -> RoomPack.Held("HELD" + i, RoomPack.originOf(pk, ph)) }
        assertEquals(List(5) { "skip" }, kinds(RoomPack.plan(pk, held)), "the same pack twice is not imported twice")
        assertEquals(listOf("skip", "skip", "skip", "new", "new"), kinds(RoomPack.plan(pk, held.take(3))))
        assertEquals(List(5) { "new" }, kinds(RoomPack.plan(pk, listOf(RoomPack.Held(tourId)))), "a first pack never merges")
        val back = RoomPack.Pack("PK1", true, pk.room, pk.customer, pk.title, pk.photos)
        assertEquals(List(5) { "new" }, kinds(RoomPack.plan(back, emptyList())))
        assertEquals(
            listOf("merge", "merge", "merge", "new", "new"),
            kinds(RoomPack.plan(back, listOf(RoomPack.Held(tourId)))),
        )
        assertEquals(List(5) { "merge" }, kinds(RoomPack.plan(back, listOf(RoomPack.Held(p2Id), RoomPack.Held(p1Id), RoomPack.Held(tourId)))))
        assertEquals(List(5) { "skip" }, kinds(RoomPack.plan(back, held)), "a returned pack already opened as a room is skipped")
        val stranger = RoomPack.Pack("PK9", true, "Hall", "Mr Shah", "Flat 17", pk.photos.map { RoomPack.PPhoto(it.entry, "MCAP-0000000000ZZ", it.face, it.marks) })
        assertEquals(List(5) { "new" }, kinds(RoomPack.plan(stranger, listOf(RoomPack.Held(tourId)))), "an unknown room is never overwritten")
    }

    @Test
    fun `an imported room gets a name of its own when the name is taken`() {
        val add: (String) -> String = { it + " (pack)" }
        assertEquals("Kitchen", RoomPack.copyName("Kitchen", emptyList(), add))
        assertEquals("Kitchen (pack)", RoomPack.copyName("Kitchen", listOf("kitchen"), add))
        assertEquals("Kitchen (pack)", RoomPack.copyName("Kitchen", listOf(" Kitchen "), add))
        assertEquals("Kitchen (pack) 3", RoomPack.copyName("Kitchen", listOf("Kitchen", "Kitchen (pack)", "Kitchen (pack) 2"), add))
    }

    @Test
    fun `the banner says what the pack did`() {
        assertEquals(
            "Pack merged \u2014 figures and notes filled in: 2, marks added: 1, kept as they were: 0",
            RoomPack.said("Kitchen", 0, RoomPack.Merged(2, 1, 0), 0)(Tx.EN),
        )
        assertEquals(
            "Pack merged \u2014 figures and notes filled in: 0, marks added: 0, kept as they were: 2",
            RoomPack.said("Kitchen", 5, RoomPack.Merged(0, 0, 2), 0)(Tx.EN),
        )
        assertEquals(
            "Pack imported as Kitchen. Photos: 5.",
            RoomPack.said("Kitchen", 5, RoomPack.Merged(), 0)(Tx.EN),
        )
        assertEquals("This pack is already on this phone.", RoomPack.said("Kitchen", 0, RoomPack.Merged(), 3)(Tx.EN))
        assertEquals("Nothing new in this pack.", RoomPack.said("Kitchen", 0, RoomPack.Merged(), 0)(Tx.EN))
        val sum = RoomPack.Merged(1, 2, 3) + RoomPack.Merged(4, 5, 6)
        assertEquals(listOf(5, 7, 9), trio(sum))
        assertFalse(RoomPack.Merged().any())
        assertTrue(RoomPack.Merged(0, 0, 1).any())
    }

    @Test
    fun `where a room came from is kept in a small record and read back safely`() {
        val pk = built().pack
        val o = RoomPack.originOf(pk, pk.photos[3])
        assertEquals("PK1", o.pack)
        assertEquals(p1Id, o.src)
        assertEquals("photo", o.face)
        assertTrue(o.matches("PK1", pk.photos[3]))
        assertFalse(o.matches("PK2", pk.photos[3]))
        assertFalse(o.matches("PK1", pk.photos[0]))
        val m = RoomPack.originMap(o)
        val back = assertNotNull(RoomPack.origin(m))
        assertEquals(listOf(o.pack, o.src, o.face, o.room, o.customer, o.title), listOf(back.pack, back.src, back.face, back.room, back.customer, back.title))
        assertEquals(o.title, assertNotNull(RoomPack.origin(m - "customer")).customer, "no customer means the title")
        assertNull(RoomPack.origin(m + ("pack" to "bad id")))
        assertNull(RoomPack.origin(m + ("face" to "floor")))
        assertNull(RoomPack.origin(m + ("room" to "  ")))
        assertNull(RoomPack.origin(m - "src"))
    }
}

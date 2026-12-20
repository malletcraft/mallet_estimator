package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * THE PROJECT PACK AND THE CLIENT PACK (Amit, 20 Dec 2026; DESIGN-imagemeter section 41): the room pack of 0.3.404, many
 * rooms in one file. A project pack holds every room of a project, a client pack every room of every project of a client.
 * The file keeps `format` and `v` 1 and adds `scope` and `rooms`; a room pack is written byte for byte as 0.3.404 wrote it.
 *
 * These tests are the rules that live in `:pano` -- the shape, the raised limits, the planner, the banner. What the phone
 * does with them (which button, which catalogue row) is pinned in [RoomPackManyAppPinsTest]; the room pack's own rules
 * are in [RoomPackTest] and [RoomPackSafetyTest], which are not touched.
 */
class RoomPackManyTest : RoomPackBase() {

    private val encode: (Map<String, Any?>) -> String = { jsonOf(it) }
    private val mib = 1024 * 1024

    // ---- fixtures ---------------------------------------------------------------------------------------------------

    /** A 360 capture whose four walls are all set, with one window on its front wall. */
    private fun tour(id: String): RoomPack.Capt {
        val tp = SurveyPrep.fresh(L, W, H)
        for (s in SurveyPrep.SURFACES) for (k in SurveyPrep.SLOTS) tp.surface(s).set[k] = true
        tp.addMarkAt("front", "W", 1000.0, 1500.0, W, H, "w1")
        return RoomPack.Capt(id, false, tp, L, W, H)
    }

    /** A single photo with one window, optionally one that was taken in from a pack. */
    private fun single(id: String, origin: RoomPack.Origin? = null): RoomPack.Capt {
        val pp = SurveyPrep.freshPhoto(1600, 1200)
        val f = assertNotNull(SurveyPrep.frameOf("front", pp, nan, nan, nan))
        pp.addMarkAt("front", "W", f.a * 0.3, f.b * 0.4, f.a, f.b, "pw1")
        return RoomPack.Capt(id, true, pp, nan, nan, nan, origin)
    }

    private fun roomOf(room: String, packId: String, captures: List<RoomPack.Capt>, customer: String = "Mr Shah", title: String = "Flat 17"): RoomPack.Built =
        assertNotNull(RoomPack.build(room, customer, title, captures, packId))

    private fun origin(pack: String, src: String, face: String = "photo", room: String = "Kitchen"): RoomPack.Origin =
        RoomPack.Origin(pack, src, face, room, "Mr Shah", "Flat 17")

    private fun pictures(entries: List<String>): Map<String, ByteArray> = entries.associateWith { jpg(it) }

    private fun entriesOf(b: RoomPack.Built): List<String> = RoomPack.photosOf(b.pack).map { it.entry }

    /** A hand-built manifest map of a pack of [scope] listing `counts[i]` pictures in room i + 1, entries `r<room>_p<n>.jpg`. */
    private fun listing(counts: List<Int>, scope: String = RoomPack.SCOPE_PROJECT): MutableMap<String, Any?> {
        val rooms = ArrayList<Any?>()
        for ((i, n) in counts.withIndex()) {
            val r = i + 1
            val photos = (1..n).map { j ->
                ph("r${r}_p$j.jpg", "MCAP-" + (r * 100 + j).toString().padStart(12, '0'), "front", mm("w1", "W", "FW1"))
            }
            rooms.add(pkMap(photos, id = "PK$r", room = "Room $r"))
        }
        return linkedMapOf("format" to "mcftpack", "v" to 1, "scope" to scope, "rooms" to rooms)
    }

    private fun namesIn(map: Map<String, Any?>): List<String> =
        (map["rooms"] as List<*>).flatMap { r -> ((r as Map<*, *>)["photos"] as List<*>).map { p -> (p as Map<*, *>)["entry"] as String } }

    /** The file of a hand-built manifest: `pack.json` first, then each listed picture as [picture] gives it. */
    private fun fileOf(map: Map<String, Any?>, picture: (String) -> ByteArray = { jpg(it) }): ByteArray =
        packZip(jsonOf(map), *namesIn(map).map { it to picture(it) }.toTypedArray())

    /** A picture of [n] bytes that passes the JPEG check and deflates to almost nothing, so a byte limit can be crossed cheaply. */
    private fun heavy(n: Int): ByteArray = ByteArray(n).also { it[0] = 0xFF.toByte(); it[1] = 0xD8.toByte(); it[2] = 0xFF.toByte() }

    /** A pack of [n] bare pictures in rooms of at most 40, for the writer. */
    private fun bare(n: Int, scope: String = RoomPack.SCOPE_PROJECT): RoomPack.Pack {
        val rooms = ArrayList<RoomPack.Pack>()
        var left = n
        var r = 0
        while (left > 0) {
            r++
            val here = minOf(left, RoomPack.MAX_PHOTOS)
            val photos = (1..here).map { j -> RoomPack.PPhoto("r${r}_p$j.jpg", "MCAP-" + (r * 100 + j).toString().padStart(12, '0'), "front", emptyList()) }
            rooms.add(RoomPack.Pack("PK$r", false, "Room $r", "Mr Shah", "Flat 17", photos))
            left -= here
        }
        return RoomPack.Pack("", false, "", "Mr Shah", "Flat 17", emptyList(), scope, rooms)
    }

    private fun built(id: String): RoomPack.Built {
        val photo = RoomPack.PPhoto("p1.jpg", "MCAP-000000000001", "front", emptyList())
        return RoomPack.Built(RoomPack.Pack(id, false, "Room $id", "Mr Shah", "Flat 17", listOf(photo)), emptyMap())
    }

    private fun unsafe(): String = Tx.EN.app_msg_pack_unsafe
    private fun notAPack(): String = Tx.EN.app_msg_pack_not_a_pack

    // ---- the shape --------------------------------------------------------------------------------------------------

    @Test
    fun `a project pack holds every room, keeps its names and opens with its scope`() {
        val kitchen = roomOf("Kitchen", "PK1", listOf(single("MCAP-000000000002"), tour("MCAP-000000000001")))
        val hall = roomOf("Hall", "PK2", listOf(tour("MCAP-000000000003")))
        assertEquals(5, kitchen.pack.photos.size, "four walls and one single photo")
        assertEquals(4, hall.pack.photos.size)
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, listOf(kitchen, hall)))
        assertEquals(RoomPack.SCOPE_PROJECT, one.pack.scope)
        assertEquals(listOf("Kitchen", "Hall"), one.pack.rooms.map { it.room })
        assertEquals(9, one.picks.size)
        val entries = entriesOf(one)
        assertEquals(entries.size, entries.toSet().size, "no two rooms share a picture name")
        assertEquals("r1_p1.jpg", entries.first())
        assertTrue("r2_p4.jpg" in entries)
        assertEquals(entries.toSet(), one.picks.keys, "every picture has its pick")
        val bytes = RoomPack.write(one.pack, pictures(entries), encode)
        withBox { _, box ->
            val opened = ok(openIn(bytes, box))
            val p = opened.pack
            assertEquals(RoomPack.SCOPE_PROJECT, p.scope)
            assertEquals(listOf("Kitchen", "Hall"), p.rooms.map { it.room })
            assertEquals(listOf("PK1", "PK2"), p.rooms.map { it.id })
            assertEquals("Flat 17", p.title)
            assertEquals("Mr Shah", p.customer)
            assertEquals(entries.toSet(), opened.files.keys)
            assertEquals(entries.sorted(), leftIn(box))
            assertEquals(entries, RoomPack.photosOf(p).map { it.entry })
        }
    }

    @Test
    fun `a project pack's pictures keep the pick each came from, so the writer finds the right picture`() {
        val kitchen = roomOf("Kitchen", "PK1", listOf(single("MCAP-000000000002"), tour("MCAP-000000000001")))
        val hall = roomOf("Hall", "PK2", listOf(tour("MCAP-000000000003")))
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, listOf(kitchen, hall)))
        val single = one.picks.getValue("r1_p5.jpg")
        assertEquals("MCAP-000000000002", single.captureId)
        assertEquals(SurveyPrep.PHOTO_SURFACE, single.surface)
        assertTrue(single.photo)
        val wall = one.picks.getValue("r2_p1.jpg")
        assertEquals("MCAP-000000000003", wall.captureId)
        assertEquals("front", wall.surface)
        assertFalse(wall.photo)
        // and a room's own pack is not changed by being put in one
        assertEquals(listOf("p1.jpg", "p2.jpg", "p3.jpg", "p4.jpg"), hall.pack.photos.map { it.entry })
    }

    @Test
    fun `a client pack holds the rooms of every project of the client and names no project`() {
        val a = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")), title = "Flat 17")
        val b = roomOf("Hall", "PK2", listOf(tour("MCAP-000000000002")), title = "Flat 17")
        val c = roomOf("Study", "PK3", listOf(single("MCAP-000000000003")), title = "Villa 3")
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_CLIENT, listOf(a, b, c)))
        val entries = entriesOf(one)
        withBox { _, box ->
            val p = ok(openIn(RoomPack.write(one.pack, pictures(entries), encode), box)).pack
            assertEquals(RoomPack.SCOPE_CLIENT, p.scope)
            assertEquals("", p.title, "a client pack belongs to no one project")
            assertEquals("Mr Shah", p.customer)
            assertEquals(listOf("Flat 17", "Flat 17", "Villa 3"), p.rooms.map { it.title })
            assertEquals(listOf("Kitchen", "Hall", "Study"), p.rooms.map { it.room })
        }
    }

    @Test
    fun `a room pack is written as 0_3_404 wrote it, with no scope and no rooms`() {
        val b = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        val m = RoomPack.manifest(b.pack)
        assertEquals(listOf("format", "v", "pack", "back", "room", "customer", "title", "photos"), m.keys.toList())
        assertEquals(1, m["v"])
        assertEquals(RoomPack.SCOPE_ROOM, b.pack.scope)
        assertTrue(b.pack.rooms.isEmpty())
        // ... and a project pack is the same two first keys, then its scope and its rooms
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, listOf(b)))
        assertEquals(listOf("format", "v", "scope", "rooms"), RoomPack.manifest(one.pack).keys.toList())
        assertEquals(1, RoomPack.manifest(one.pack)["v"], "the version stays 1; a newer phone reads both, an older phone reads only the room pack")
    }

    @Test
    fun `a pack of 0_3_404 still opens, and so does one that names its scope room`() {
        withBox { _, box ->
            val o = ok(openIn(packZip(jsonOf(tiny()), "p1.jpg" to jpg("a")), box))
            assertEquals(RoomPack.SCOPE_ROOM, o.pack.scope)
            assertTrue(o.pack.rooms.isEmpty())
            assertEquals(listOf("p1.jpg"), RoomPack.photosOf(o.pack).map { it.entry })
        }
        val named = tiny()
        named["scope"] = "room"
        withBox { _, box -> assertEquals(RoomPack.SCOPE_ROOM, ok(openIn(packZip(jsonOf(named), "p1.jpg" to jpg("a")), box)).pack.scope) }
        // a stray `rooms` key on a room pack is not a project pack: no scope, no change
        val stray = tiny()
        stray["rooms"] = listOf("x")
        withBox { _, box ->
            val o = ok(openIn(packZip(jsonOf(stray), "p1.jpg" to jpg("a")), box))
            assertEquals(RoomPack.SCOPE_ROOM, o.pack.scope)
            assertTrue(o.pack.rooms.isEmpty())
        }
    }

    // ---- what is refused ------------------------------------------------------------------------------------------------

    @Test
    fun `a project pack of a newer version is refused as newer, never opened`() {
        val m = listing(listOf(1, 1))
        m["v"] = 2
        withBox { _, box ->
            assertEquals("This pack was made by a newer version of the app. Update the app, then open it again.", refused(openIn(fileOf(m), box)))
            assertTrue(leftIn(box).isEmpty(), "a refusal leaves the folder as it was")
        }
    }

    @Test
    fun `a scope that is not room, project or client, or a project pack with no usable rooms, is not a pack`() {
        val world = listing(listOf(1))
        world["scope"] = "world"
        val none = listing(listOf(1))
        none["rooms"] = emptyList<Any?>()
        val absent = listing(listOf(1))
        absent.remove("rooms")
        val notList = listing(listOf(1))
        notList["rooms"] = "x"
        val notMap = listing(listOf(1))
        notMap["rooms"] = listOf("x")
        for (m in listOf(world, none, absent, notList, notMap)) {
            withBox { _, box ->
                val bytes = packZip(jsonOf(m), "r1_p1.jpg" to jpg("a"))
                assertEquals(notAPack(), refused(openIn(bytes, box)), m.toString().take(80))
                assertTrue(leftIn(box).isEmpty())
            }
        }
    }

    @Test
    fun `two rooms of one file with the same pack id or the same picture name are not a pack`() {
        val same = listing(listOf(1, 1))
        ((same["rooms"] as List<*>)[1] as MutableMap<String, Any?>)["pack"] = "PK1"
        withBox { _, box -> assertEquals(notAPack(), refused(openIn(fileOf(same), box))) }
        val clash = listing(listOf(1, 1))
        val second = (clash["rooms"] as List<*>)[1] as MutableMap<String, Any?>
        (((second["photos"] as List<*>)[0]) as MutableMap<String, Any?>)["entry"] = "r1_p1.jpg"
        withBox { _, box -> assertEquals(notAPack(), refused(openIn(packZip(jsonOf(clash), "r1_p1.jpg" to jpg("a")), box))) }
    }

    @Test
    fun `a picture a project pack names but the file lacks is not a pack and leaves nothing behind`() {
        val m = listing(listOf(2, 2))
        val names = namesIn(m)
        withBox { _, box ->
            val bytes = packZip(jsonOf(m), *names.drop(1).map { it to jpg(it) }.toTypedArray())
            assertEquals(notAPack(), refused(openIn(bytes, box)))
            assertTrue(leftIn(box).isEmpty())
        }
    }

    @Test
    fun `a picture nobody names is dropped from a project pack and the named ones stay`() {
        val m = listing(listOf(1, 1))
        withBox { _, box ->
            val bytes = packZip(jsonOf(m), "r1_p1.jpg" to jpg("a"), "r2_p1.jpg" to jpg("b"), "extra.jpg" to jpg("c"))
            val o = ok(openIn(bytes, box))
            assertEquals(setOf("r1_p1.jpg", "r2_p1.jpg"), o.files.keys)
            assertEquals(listOf("r1_p1.jpg", "r2_p1.jpg"), leftIn(box))
        }
    }

    @Test
    fun `a project pack is as safe as a room pack in its zip`() {
        val m = listing(listOf(1))
        val head = jsonOf(m)
        val bad = listOf(
            "a path out of the folder" to packZip(head, "../r1_p1.jpg" to jpg("a")),
            "a name that differs only in case" to packZip(head, "r1_p1.jpg" to jpg("a"), "R1_P1.jpg" to jpg("b")),
            "a file that is not a picture" to packZip(head, "r1_p1.jpg" to jpg("a"), "notes.txt" to "hello".toByteArray()),
            "a picture that is not a JPEG" to packZip(head, "r1_p1.jpg" to "not a picture".toByteArray()),
            "a folder" to packZip(head, "r1_p1.jpg" to jpg("a"), "sub/" to ByteArray(0)),
        )
        for ((why, bytes) in bad) {
            withBox { _, box ->
                assertEquals(unsafe(), refused(openIn(bytes, box)), why)
                assertTrue(leftIn(box).isEmpty(), why)
            }
        }
    }

    // ---- the limits ---------------------------------------------------------------------------------------------------------

    @Test
    fun `the limits of a project pack are written down`() {
        assertEquals(120, RoomPack.MULTI_ROOMS)
        assertEquals(600, RoomPack.MULTI_PICTURES)
        assertEquals(601, RoomPack.MULTI_ENTRIES, "the manifest and every picture")
        assertEquals(256L * mib, RoomPack.MULTI_TOTAL)
        assertEquals(8 * mib, RoomPack.MULTI_MANIFEST)
        // a room pack's own are what 0.3.404 had
        assertEquals(64, RoomPack.MAX_ENTRIES)
        assertEquals(6 * mib, RoomPack.MAX_PICTURE)
        assertEquals(48L * mib, RoomPack.MAX_TOTAL)
        assertEquals(2 * mib, RoomPack.MAX_MANIFEST)
        assertEquals(40, RoomPack.MAX_PHOTOS)
    }

    @Test
    fun `a project pack may hold 600 pictures, and 601 is too many`() {
        val ok600 = listing(List(15) { 40 })
        withBox { _, box ->
            val o = ok(openIn(fileOf(ok600), box))
            assertEquals(600, o.files.size)
            assertEquals(15, o.pack.rooms.size)
        }
        // 601 pictures and the manifest are 602 entries: refused as unsafe before the manifest is judged
        val many = listing(List(15) { 40 } + 1)
        withBox { _, box ->
            assertEquals(unsafe(), refused(openIn(fileOf(many), box)))
            assertTrue(leftIn(box).isEmpty())
        }
        // a manifest that names 601 while the file holds 600 is not a pack
        withBox { _, box ->
            val bytes = packZip(jsonOf(many), *namesIn(many).take(600).map { it to jpg(it) }.toTypedArray())
            assertEquals(notAPack(), refused(openIn(bytes, box)))
            assertTrue(leftIn(box).isEmpty())
        }
    }

    @Test
    fun `a project pack may hold 120 rooms, and 121 is too many`() {
        withBox { _, box -> assertEquals(120, ok(openIn(fileOf(listing(List(120) { 1 })), box)).pack.rooms.size) }
        withBox { _, box ->
            assertEquals(notAPack(), refused(openIn(fileOf(listing(List(121) { 1 })), box)))
            assertTrue(leftIn(box).isEmpty())
        }
    }

    @Test
    fun `a room of a project pack is still held to 40 pictures`() {
        withBox { _, box -> assertEquals(40, ok(openIn(fileOf(listing(listOf(40))), box)).pack.rooms[0].photos.size) }
        withBox { _, box -> assertEquals(notAPack(), refused(openIn(fileOf(listing(listOf(41))), box))) }
    }

    @Test
    fun `a project pack's manifest may be 8 MiB and no more, a room pack's stays 2 MiB`() {
        val m = listing(listOf(1))
        m["pad"] = ""
        val base = jsonOf(m).toByteArray(Charsets.UTF_8).size
        m["pad"] = "x".repeat(RoomPack.MULTI_MANIFEST - base)
        assertEquals(RoomPack.MULTI_MANIFEST, jsonOf(m).toByteArray(Charsets.UTF_8).size)
        withBox { _, box -> ok(openIn(fileOf(m), box)) }
        m["pad"] = "x".repeat(RoomPack.MULTI_MANIFEST - base + 1)
        withBox { _, box ->
            assertEquals(unsafe(), refused(openIn(fileOf(m), box)))
            assertTrue(leftIn(box).isEmpty())
        }
        // a manifest of 3 MiB is fine for a project pack ...
        m["pad"] = "x".repeat(3 * mib)
        withBox { _, box -> ok(openIn(fileOf(m), box)) }
        // ... and not for a room pack
        val room = tiny()
        room["pad"] = "x".repeat(2 * mib + 1)
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(packZip(jsonOf(room), "p1.jpg" to jpg("a")), box))) }
        // a room pack that claims to be a project pack with no rooms list does not get the larger manifest either
        val liar = tiny()
        liar["scope"] = "project"
        liar["pad"] = "x".repeat(3 * mib)
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(packZip(jsonOf(liar), "p1.jpg" to jpg("a")), box))) }
    }

    @Test
    fun `a room pack keeps its entry and byte limits`() {
        // 64 entries (the manifest and 63 pictures) is the most; one more is unsafe
        val pics = (1..63).map { "x$it.jpg" to jpg("$it") }
        withBox { _, box ->
            val o = ok(openIn(packZip(jsonOf(tiny()), "p1.jpg" to jpg("a"), *pics.take(62).toTypedArray()), box))
            assertEquals(listOf("p1.jpg"), leftIn(box), "pictures nobody names are dropped")
            assertEquals(setOf("p1.jpg"), o.files.keys)
        }
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(packZip(jsonOf(tiny()), "p1.jpg" to jpg("a"), *pics.toTypedArray()), box))) }
        // one picture over 6 MiB is unsafe, in a room pack and in a project pack
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(packZip(jsonOf(tiny()), "p1.jpg" to heavy(RoomPack.MAX_PICTURE + 1)), box))) }
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(fileOf(listing(listOf(1))) { heavy(RoomPack.MAX_PICTURE + 1) }, box))) }
        withBox { _, box -> ok(openIn(fileOf(listing(listOf(1))) { heavy(RoomPack.MAX_PICTURE) }, box)) }
        // 48 MiB in all: seven pictures of 6 MiB (42 MiB) pass, nine (54 MiB) do not
        val six = heavy(RoomPack.MAX_PICTURE)
        withBox { _, box ->
            val extra = (1..6).map { "x$it.jpg" to six }
            ok(openIn(packZip(jsonOf(tiny()), "p1.jpg" to six, *extra.toTypedArray()), box))
            assertEquals(listOf("p1.jpg"), leftIn(box))
        }
        withBox { _, box ->
            val extra = (1..8).map { "x$it.jpg" to six }
            assertEquals(unsafe(), refused(openIn(packZip(jsonOf(tiny()), "p1.jpg" to six, *extra.toTypedArray()), box)))
            assertTrue(leftIn(box).isEmpty())
        }
    }

    @Test
    fun `a project pack may be larger than 48 MiB, and 256 MiB is the most`() {
        val six = heavy(RoomPack.MAX_PICTURE)
        // nine pictures of 6 MiB are 54 MiB: too much for a room pack, fine for a project pack
        val nine = listing(listOf(9))
        withBox { _, box ->
            val o = ok(openIn(fileOf(nine) { six }, box))
            assertEquals(9, o.files.size)
        }
        // the manifest counts too: 42 pictures of 6 MiB and one that brings the total to exactly 256 MiB pass, one byte more does not
        val m = listing(listOf(40, 3))
        val head = jsonOf(m).toByteArray(Charsets.UTF_8).size
        val last = (RoomPack.MULTI_TOTAL - 42L * RoomPack.MAX_PICTURE - head).toInt()
        val names = namesIn(m)
        assertEquals(43, names.size)
        val exact = heavy(last)
        withBox { _, box ->
            val o = ok(openIn(fileOf(m) { if (it == names.last()) exact else six }, box))
            assertEquals(43, o.files.size)
        }
        val over = heavy(last + 1)
        withBox { _, box ->
            assertEquals(unsafe(), refused(openIn(fileOf(m) { if (it == names.last()) over else six }, box)))
            assertTrue(leftIn(box).isEmpty(), "every picture already unpacked is removed")
        }
    }

    @Test
    fun `the larger limits are given only after the manifest, and only to a pack of a version this phone reads`() {
        val six = heavy(RoomPack.MAX_PICTURE)
        val nine = listing(listOf(9))
        // the manifest after the pictures: the pictures meet the room pack's 48 MiB first
        withBox { _, box ->
            val late = zip(*namesIn(nine).map { it to six }.toTypedArray(), "pack.json" to jsonOf(nine).toByteArray(Charsets.UTF_8))
            assertEquals(unsafe(), refused(openIn(late, box)))
            assertTrue(leftIn(box).isEmpty())
        }
        // a newer version is refused as unsafe here, not as newer: it has not earned the larger limits
        val newer = listing(listOf(9))
        newer["v"] = 2
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(fileOf(newer) { six }, box))) }
        // a scope without a rooms list, and a scope that is not one, get nothing either
        val noRooms = listing(listOf(9))
        noRooms["rooms"] = "x"
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(packZip(jsonOf(noRooms), *namesIn(nine).map { it to six }.toTypedArray()), box))) }
        val world = listing(listOf(9))
        world["scope"] = "world"
        withBox { _, box -> assertEquals(unsafe(), refused(openIn(fileOf(world) { six }, box))) }
        // a version that is not a number reads as not a pack, as for a room pack
        val text = listing(listOf(1))
        text["v"] = "1"
        withBox { _, box -> assertEquals(notAPack(), refused(openIn(fileOf(text), box))) }
    }

    // ---- writing ------------------------------------------------------------------------------------------------------------

    @Test
    fun `writing a project pack that is too big stops with TooBig, and a pack within its limits is written`() {
        val six = heavy(RoomPack.MAX_PICTURE)
        // a picture over 6 MiB
        assertFailsWith<RoomPack.TooBig> { RoomPack.writeTo(ByteArrayOutputStream(), bare(1), encode) { heavy(RoomPack.MAX_PICTURE + 1) } }
        // 43 pictures of 6 MiB are over 256 MiB, 42 are not
        assertFailsWith<RoomPack.TooBig> { RoomPack.writeTo(ByteArrayOutputStream(), bare(43), encode) { six } }
        val out = ByteArrayOutputStream()
        RoomPack.writeTo(out, bare(42), encode) { six }
        assertTrue(out.size() > 0, "42 pictures of 6 MiB are written (reading them back is the reader's tests)")
        // a manifest over 8 MiB
        assertFailsWith<RoomPack.TooBig> { RoomPack.writeTo(ByteArrayOutputStream(), bare(1), { "x".repeat(RoomPack.MULTI_MANIFEST + 1) }) { jpg("a") } }
    }

    @Test
    fun `a room pack written through writeTo opens as the one write makes`() {
        // the zip bytes differ by their time stamps, so what is compared is what each file holds when it is opened
        val b = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        val pics = pictures(entriesOf(b))
        val out = ByteArrayOutputStream()
        RoomPack.writeTo(out, b.pack, encode) { pics.getValue(it) }
        val viaWriteTo = withBox { _, box -> ok(openIn(out.toByteArray(), box)).let { RoomPack.manifest(it.pack) to it.files.keys } }
        val viaWrite = withBox { _, box -> ok(openIn(RoomPack.write(b.pack, pics, encode), box)).let { RoomPack.manifest(it.pack) to it.files.keys } }
        assertEquals(viaWrite, viaWriteTo)
        assertEquals(entriesOf(b).toSet(), viaWriteTo.second)
    }

    @Test
    fun `fits holds a project pack to 120 rooms and 600 pictures`() {
        assertTrue(RoomPack.fits(List(120) { built("R$it") }))
        assertFalse(RoomPack.fits(List(121) { built("R$it") }))
        val fat = { id: String ->
            val photos = (1..40).map { RoomPack.PPhoto("p$it.jpg", "MCAP-" + it, "front", emptyList()) }
            RoomPack.Built(RoomPack.Pack(id, false, "Room $id", "Mr Shah", "Flat 17", photos), emptyMap())
        }
        assertTrue(RoomPack.fits(List(15) { fat("R$it") }))
        assertFalse(RoomPack.fits(List(15) { fat("R$it") } + built("X")))
    }

    @Test
    fun `assemble says no to a scope that is not project or client, to nothing, and to too much`() {
        val b = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        assertNull(RoomPack.assemble(RoomPack.SCOPE_ROOM, listOf(b)))
        assertNull(RoomPack.assemble("world", listOf(b)))
        assertNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, emptyList()))
        assertNull(RoomPack.assemble(RoomPack.SCOPE_CLIENT, List(121) { built("R$it") }))
        assertNotNull(RoomPack.assemble(RoomPack.SCOPE_CLIENT, listOf(b)))
    }

    @Test
    fun `assemble leaves out a room pack whose id is already in, as the same pack twice is one`() {
        val b = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        val again = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, listOf(b, again)))
        assertEquals(1, one.pack.rooms.size)
        assertEquals(4, one.picks.size)
    }

    // ---- which room packs a room makes -------------------------------------------------------------------------------------

    @Test
    fun `a room of the phone's own is one pack, a room taken in from two packs is two packs sent back`() {
        val own = RoomPack.buildAll("Kitchen", "Mr Shah", "Flat 17", listOf(single("MCAP-000000000002"), tour("MCAP-000000000001")), "PK1")
        assertEquals(1, own.size)
        assertFalse(own[0].pack.back)
        assertEquals("PK1", own[0].pack.id)
        val a1 = single("MCAP-000000000011", origin("PKA", "MCAP-000000000001"))
        val a2 = single("MCAP-000000000012", origin("PKA", "MCAP-000000000002"))
        val b1 = single("MCAP-000000000013", origin("PKB", "MCAP-000000000005"))
        val back = RoomPack.buildAll("Kitchen", "Mr Shah", "Flat 17", listOf(b1, a2, a1), "PKX")
        assertEquals(listOf("PKB", "PKA"), back.map { it.pack.id }, "in the order the packs first appear, newest picture first")
        assertTrue(back.all { it.pack.back })
        assertEquals(listOf(1, 2), back.map { it.pack.photos.size })
        // a room export of the same captures is the first pack alone, as in 0.3.404
        assertEquals("PKB", assertNotNull(RoomPack.build("Kitchen", "Mr Shah", "Flat 17", listOf(b1, a2, a1), "PKX")).pack.id)
        // a project pack of them is both, one room each, and opens as such
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, back))
        assertEquals(listOf("PKB", "PKA"), one.pack.rooms.map { it.id })
        assertTrue(one.pack.rooms.all { it.back })
    }

    @Test
    fun `a room that holds pictures taken in from a pack and one of its own sends the packs back and nothing else`() {
        val a1 = single("MCAP-000000000011", origin("PKA", "MCAP-000000000001"))
        val mine = tour("MCAP-000000000001")
        val back = RoomPack.buildAll("Kitchen", "Mr Shah", "Flat 17", listOf(a1, mine), "PKX")
        assertEquals(listOf("PKA"), back.map { it.pack.id })
        assertTrue(RoomPack.buildAll("Kitchen", "Mr Shah", "Flat 17", emptyList(), "PKX").isEmpty())
    }

    // ---- what an import does with a picture -----------------------------------------------------------------------------

    private fun room(back: Boolean = false, vararg faces: String): RoomPack.Pack {
        val photos = faces.mapIndexed { i, f -> RoomPack.PPhoto("p${i + 1}.jpg", "MCAP-000000000001", f, emptyList()) }
        return RoomPack.Pack("PK1", back, "Kitchen", "Mr Shah", "Flat 17", photos)
    }

    @Test
    fun `a picture no held capture is the source of is new`() {
        val acts = RoomPack.planIn(room(false, "front", "right"), emptyList())
        assertEquals(2, acts.size)
        assertTrue(acts.all { it is RoomPack.Act.New })
        assertEquals(listOf("p1.jpg", "p2.jpg"), acts.map { it.photo.entry })
    }

    @Test
    fun `a picture of a capture the pack was made from is already here, where a room pack would make a copy`() {
        val pack = room(false, "front")
        val held = listOf(RoomPack.Held("MCAP-000000000001"))
        assertTrue(RoomPack.plan(pack, held)[0] is RoomPack.Act.New, "a room import takes it in again as a copy")
        assertTrue(RoomPack.planIn(pack, held)[0] is RoomPack.Act.Skip, "a project import leaves it")
    }

    @Test
    fun `a picture already taken in from a pack of any id, the same wall of the same sender, is already here`() {
        val pack = room(false, "front", "right")
        val held = listOf(RoomPack.Held("MCAP-000000000099", origin("OLD", "MCAP-000000000001", "front")))
        val acts = RoomPack.planIn(pack, held)
        assertTrue(acts[0] is RoomPack.Act.Skip, "the same wall, a pack sent again with a new id")
        assertTrue(acts[1] is RoomPack.Act.New, "another wall of it is new")
        // the same pack again is what plan itself calls skipped
        val same = listOf(RoomPack.Held("MCAP-000000000099", origin("PK1", "MCAP-000000000001", "front")))
        assertTrue(RoomPack.plan(pack, same)[0] is RoomPack.Act.Skip)
        assertTrue(RoomPack.planIn(pack, same)[0] is RoomPack.Act.Skip)
    }

    @Test
    fun `a pack sent back merges into the capture it came from, in a project pack as in a room pack`() {
        val pack = room(true, "front", "right")
        val held = listOf(RoomPack.Held("MCAP-000000000001"))
        for (acts in listOf(RoomPack.plan(pack, held), RoomPack.planIn(pack, held))) {
            val first = acts[0] as RoomPack.Act.Merge
            assertEquals("MCAP-000000000001", first.heldId)
            assertTrue(acts[1] is RoomPack.Act.Merge)
        }
        // a client's own copy of the pack, taken in from another pack, is not the original to merge into
        val theirs = listOf(RoomPack.Held("MCAP-000000000077", origin("OTHER", "MCAP-000000000001", "front")))
        assertTrue(RoomPack.planIn(pack, theirs)[0] is RoomPack.Act.Skip)
        assertTrue(RoomPack.planIn(pack, theirs)[1] is RoomPack.Act.New)
    }

    // ---- what the banner says ---------------------------------------------------------------------------------------------------

    private fun many(projects: Int, rooms: Int, photos: Int, skipped: Int): String =
        Tx.EN.app_msg_pack_many_x_x_x_x(projects = projects.toString(), rooms = rooms.toString(), photos = photos.toString(), skipped = skipped.toString())

    private fun merged(m: RoomPack.Merged): String =
        Tx.EN.app_msg_pack_merged_x_x_x(filled = m.filled.toString(), added = m.added.toString(), kept = m.kept.toString())

    @Test
    fun `the banner of a project pack counts what was new on one line`() {
        val said = RoomPack.saidMany(1, 2, 7, RoomPack.Merged(), 3)(Tx.EN)
        assertEquals(many(1, 2, 7, 3), said)
        assertEquals("Pack imported — new projects: 1, new rooms: 2, photos added: 7, already here: 3", said)
        assertFalse(said.contains("\n"))
        for (word in listOf("1", "2", "7", "3")) assertTrue(said.contains(word))
    }

    @Test
    fun `the banner of a project pack that merged adds a line counting what was filled, added and kept`() {
        val m = RoomPack.Merged(filled = 4, added = 2, kept = 1)
        assertEquals(merged(m), RoomPack.saidMany(0, 0, 0, m, 0)(Tx.EN), "only a merge: its line alone")
        assertEquals("Pack merged — figures and notes filled in: 4, marks added: 2, kept as they were: 1", merged(m))
        assertEquals(listOf(many(0, 1, 3, 0), merged(m)), RoomPack.saidMany(0, 1, 3, m, 0)(Tx.EN).split("\n"))
        assertEquals(listOf(many(0, 0, 0, 4), merged(m)), RoomPack.saidMany(0, 0, 0, m, 4)(Tx.EN).split("\n"), "pictures already here are counted beside the merge")
    }

    @Test
    fun `the banner of a project pack that brought nothing says so`() {
        assertEquals("This pack is already on this phone.", RoomPack.saidMany(0, 0, 0, RoomPack.Merged(), 2)(Tx.EN))
        assertEquals("Nothing new in this pack.", RoomPack.saidMany(0, 0, 0, RoomPack.Merged(), 0)(Tx.EN))
    }

    @Test
    fun `a conflict is kept and counted, never asked`() {
        // the merge keeps a figure that differs by more than half a millimetre and counts it in kept; the banner shows the count
        val m = RoomPack.Merged(filled = 0, added = 0, kept = 3)
        assertTrue(m.any())
        val said = RoomPack.saidMany(0, 0, 0, m, 0)(Tx.EN)
        assertEquals(merged(m), said)
        assertTrue(said.contains("3"))
    }

    @Test
    fun `a pack's pictures can be listed whatever its scope`() {
        val b = roomOf("Kitchen", "PK1", listOf(tour("MCAP-000000000001")))
        assertEquals(b.pack.photos, RoomPack.photosOf(b.pack))
        val one = assertNotNull(RoomPack.assemble(RoomPack.SCOPE_PROJECT, listOf(b, roomOf("Hall", "PK2", listOf(tour("MCAP-000000000002"))))))
        assertEquals(8, RoomPack.photosOf(one.pack).size)
        assertTrue(one.pack.photos.isEmpty(), "the container itself holds no pictures; its rooms do")
    }
}

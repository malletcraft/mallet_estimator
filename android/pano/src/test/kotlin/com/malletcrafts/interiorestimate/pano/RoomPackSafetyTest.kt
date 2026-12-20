package com.malletcrafts.interiorestimate.pano

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A pack arrives from outside the phone, in a message or a mail, so it is treated as hostile until it has opened:
 * the zip is read with limits on what it holds and how much it inflates to, nothing is written outside the folder
 * it is given, a refusal leaves that folder as it was, and a manifest is read only as far as it is valid.
 */
class RoomPackSafetyTest : RoomPackBase() {
    // The three refusals as the person reads them, written out by hand.
    private val unsafe = "This pack could not be opened safely, so nothing was imported."
    private val notAPack = "This is not a Mallet Crafts photo pack."
    private val newer = "This pack was made by a newer version of the app. Update the app, then open it again."

    private val picture = jpg("one")
    private val gone = Any()

    /** The pack in [bytes] is refused with [expect], the folder is as it was and nothing was made beside it. */
    private fun untouched(bytes: ByteArray, expect: String, p: (String) -> Map<String, Any?>? = parse) {
        withBox { root, box ->
            assertEquals(expect, refused(openIn(bytes, box, p)))
            assertEquals(emptyList<String>(), leftIn(box), "the folder is as it was")
            assertEquals(listOf("in"), leftIn(root), "nothing was written beside it")
        }
    }

    /** The smallest valid manifest as text, with [changes] made; a value of [gone] takes the key out. */
    private fun mani(vararg changes: Pair<String, Any?>): String {
        val m = tiny()
        for ((k, v) in changes) if (v === gone) m.remove(k) else m[k] = v
        return jsonOf(m)
    }

    private fun withPicture(text: String): ByteArray = packZip(text, "p1.jpg" to picture)

    private fun withPictureBytes(b: ByteArray): ByteArray = packZip(jsonOf(tiny()), "p1.jpg" to b)

    /** [n] bytes that pass for a picture: the three bytes every JPEG starts with, then zeros. */
    private fun sized(n: Int): ByteArray = ByteArray(n).also {
        it[0] = 0xFF.toByte()
        it[1] = 0xD8.toByte()
        it[2] = 0xFF.toByte()
    }

    private fun many(n: Int): ByteArray =
        packZip(jsonOf(tiny()), *(1..n).map { i -> ("p" + i + ".jpg") to picture }.toTypedArray())

    // ---- the zip ----------------------------------------------------------------------------------

    @Test
    fun `a manifest nested too deep is refused before it is read`() {
        var read = false
        val deep = "{\"a\":" + "[".repeat(13) + "]".repeat(13) + "}"
        untouched(withPicture(deep), unsafe) {
            read = true
            null
        }
        assertFalse(read, "the reader never saw it")
        val edge = "{\"a\":" + "[".repeat(11) + "]".repeat(11) + "}"
        untouched(withPicture(edge), notAPack)
    }

    @Test
    fun `brackets inside a text do not count as nesting`() {
        val m = pkMap(
            listOf(ph("p1.jpg", "MCAP-000000000001", "front", mm("w1", "W", "FW1").also { it[MarkLife.KEY_NOTE] = "[".repeat(30) })),
        )
        withBox { _, box ->
            val o = ok(openIn(withPicture(jsonOf(m)), box))
            assertEquals("[".repeat(30), o.pack.photos[0].marks[0].note)
        }
    }

    @Test
    fun `more than sixty four entries are refused`() {
        withBox { _, box ->
            val o = ok(openIn(many(63), box))
            assertEquals(setOf("p1.jpg"), o.files.keys)
            assertEquals(listOf("p1.jpg"), leftIn(box), "a picture the manifest does not name is removed")
        }
        untouched(many(64), unsafe)
    }

    @Test
    fun `a picture over six megabytes is refused however small it is zipped`() {
        // zeros zip to a few kilobytes: the limit is on what the entry inflates to, not on the file
        untouched(withPictureBytes(sized(6 * 1024 * 1024 + 1)), unsafe)
        withBox { _, box -> ok(openIn(withPictureBytes(sized(6 * 1024 * 1024)), box)) }
    }

    @Test
    fun `a manifest over two megabytes is refused`() {
        val spaces = ByteArray(2 * 1024 * 1024 + 1) { ' '.code.toByte() }
        untouched(zip("pack.json" to spaces, "p1.jpg" to picture), unsafe)
    }

    @Test
    fun `the pictures together are bounded too`() {
        val five = sized(5 * 1024 * 1024)
        val ten = (1..10).map { i -> ("p" + i + ".jpg") to five }.toTypedArray()
        untouched(packZip("{}", *ten), unsafe)
    }

    @Test
    fun `a name that could leave the folder or is not ours is refused`() {
        val names = listOf(
            "p1.JPG", "../x.jpg", "a/p1.jpg", "/p1.jpg", "..\\x.jpg", "a..b.jpg", ".hidden.jpg",
            "x".repeat(61) + ".jpg", "evil.exe", "pack.JSON", "p 1.jpg", "p1.jpg.exe", "caf\u00e9.jpg",
        )
        for (n in names) untouched(packZip(jsonOf(tiny()), n to picture, "p1.jpg" to picture), unsafe)
        untouched(zip("pack.json" to jsonOf(tiny()).toByteArray(), "p1.jpg" to picture, "dir/" to ByteArray(0)), unsafe)
        untouched(zip("pack.json" to jsonOf(tiny()).toByteArray(), "p1.jpg" to picture, "readme.txt" to "hi".toByteArray()), unsafe)
    }

    @Test
    fun `two names that differ only in case are refused`() {
        untouched(packZip(jsonOf(tiny()), "P1.jpg" to picture, "p1.jpg" to picture), unsafe)
    }

    @Test
    fun `a sixty four character name is the longest that passes`() {
        withBox { _, box ->
            val o = ok(openIn(packZip(jsonOf(tiny()), "p1.jpg" to picture, ("x".repeat(60) + ".jpg") to picture), box))
            assertEquals(setOf("p1.jpg"), o.files.keys)
            assertEquals(listOf("p1.jpg"), leftIn(box))
            assertTrue(picture.contentEquals(o.files.getValue("p1.jpg").readBytes()), "the picture is what was packed")
        }
    }

    @Test
    fun `a picture that is not a jpeg is refused`() {
        untouched(withPictureBytes("hello, this is not a picture".toByteArray()), unsafe)
        untouched(withPictureBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())), unsafe)
        untouched(withPictureBytes(ByteArray(0)), unsafe)
    }

    @Test
    fun `a file that is not a pack is not a pack`() {
        untouched(zip("p1.jpg" to picture), notAPack)
        untouched("this is a note, not a zip file".toByteArray(), notAPack)
        untouched(ByteArray(0), notAPack)
    }

    @Test
    fun `a pack cut short is refused and leaves nothing`() {
        val full = packZip(
            jsonOf(tiny()), "p1.jpg" to noise(4000, 1), "p2.jpg" to noise(4000, 2), "p3.jpg" to noise(4000, 3),
        )
        for (tenths in listOf(2, 4, 6, 8)) untouched(full.copyOf(full.size * tenths / 10), unsafe)
    }

    @Test
    fun `a reader that fails refuses the pack as unsafe`() {
        untouched(withPicture(jsonOf(tiny())), unsafe) { throw IllegalStateException("boom") }
    }

    // ---- the manifest as a whole ------------------------------------------------------------------

    @Test
    fun `a manifest that is not one of ours is not a pack`() {
        untouched(withPicture(jsonOf(tiny())), notAPack) { null }
        untouched(withPicture("not json at all"), notAPack)
        untouched(withPicture("[1,2,3]"), notAPack)
        val changes = listOf<Pair<String, Any?>>(
            "format" to "other", "format" to gone, "format" to 1, "v" to 0, "v" to -3, "v" to 1.5, "v" to "1",
            "v" to gone, "v" to null, "pack" to gone, "photos" to emptyList<Any?>(),
        )
        for (c in changes) untouched(withPicture(mani(c)), notAPack)
    }

    @Test
    fun `a pack from a newer version says so`() {
        untouched(withPicture(mani("v" to 2)), newer)
        untouched(withPicture(mani("v" to 9_000_000_000L)), newer)
        untouched(packZip(jsonOf(linkedMapOf("format" to "mcftpack", "v" to 2))), newer)
        untouched(packZip(jsonOf(linkedMapOf("v" to 2))), notAPack)
        withBox { _, box -> ok(openIn(withPicture(mani("v" to 1)), box)) }
    }

    @Test
    fun `every picture the manifest names must be in the file`() {
        untouched(packZip(jsonOf(tiny())), notAPack)
        untouched(packZip(jsonOf(tiny()), "p2.jpg" to picture), notAPack)
    }

    @Test
    fun `a picture the manifest does not name is dropped`() {
        withBox { _, box ->
            val o = ok(openIn(packZip(jsonOf(tiny()), "p1.jpg" to picture, "extra.jpg" to jpg("extra")), box))
            assertEquals(setOf("p1.jpg"), o.files.keys)
            assertEquals(listOf("p1.jpg"), leftIn(box))
        }
    }

    // ---- what a manifest may say ------------------------------------------------------------------

    private fun one(vararg marks: Map<String, Any?>): Map<String, Any?> =
        pkMap(listOf(ph("p1.jpg", "MCAP-000000000001", "front", *marks)))

    private fun marksOf(m: Map<String, Any?>): List<RoomPack.PMark> =
        assertNotNull(RoomPack.pack(m), "the pack stands").photos[0].marks

    private fun oneWall(): List<Any?> = listOf(ph("p1.jpg", "MCAP-000000000001", "front", mm("w1", "W", "FW1")))

    @Test
    fun `a valid manifest reads as a pack`() {
        val p = assertNotNull(RoomPack.pack(tiny()))
        assertEquals("PK1", p.id)
        assertEquals("Kitchen", p.room)
        assertEquals("Flat 17", p.title)
        assertEquals("Mr Shah", p.customer)
        assertFalse(p.back)
        assertEquals(1, p.photos.size)
        assertEquals("p1.jpg", p.photos[0].entry)
        assertEquals("MCAP-000000000001", p.photos[0].src)
        assertEquals("front", p.photos[0].face)
        assertEquals(listOf("w1"), p.photos[0].marks.map { it.id })
        assertTrue(assertNotNull(RoomPack.pack(tiny().also { it["back"] = true })).back)
        assertFalse(assertNotNull(RoomPack.pack(tiny().also { it["back"] = "true" })).back)
    }

    @Test
    fun `a bad mark is left out and the pack stands`() {
        val ids = marksOf(
            one(
                mm("bad id!", "W", "FW1"), mm("a".repeat(33), "W", "FW2"), mm("t1", "ZZ", "FW3"),
                mm("c1", "W", "bad code!"), mm("c2", "W", "fw4"), mm("c3", "W", "FW123456"), mm("c4", "W", "FW"),
                mm("c5", "W", ""),
                mm("n1", "W", "FW5", nan, 0.3, 0.1, 0.3),
                mm("n2", "W", "FW6").also { it["x1"] = "0.3" },
                mm("n3", "W", "FW7").also { it.remove("y0") },
                mm("ok1", "W", "FW9"),
            ),
        ).map { it.id }
        assertEquals(listOf("ok1"), ids)
    }

    @Test
    fun `a box too thin to see is left out but a spot may be a point`() {
        val k = marksOf(
            one(
                mm("w1", "W", "FW1", 0.1, 0.10005, 0.1, 0.3),
                mm("w2", "W", "FW2", 0.1, 0.3, 0.2, 0.20005),
                mm("e1", "E", "FE1", 0.2, 0.20005, 0.2, 0.20005),
                mm("w3", "W", "FW3", 0.1, 0.1001, 0.1, 0.3),
            ),
        )
        assertEquals(listOf("e1", "w3"), k.map { it.id })
    }

    @Test
    fun `coordinates are put in order and kept within the margin`() {
        val k = marksOf(one(mm("w1", "W", "FW1", 0.3, 0.1, 0.4, 0.2), mm("w2", "W", "FW2", -3.0, 7.0, 0.1, 0.3)))
        assertEquals(0.1, k[0].x0, 1e-9)
        assertEquals(0.3, k[0].x1, 1e-9)
        assertEquals(0.2, k[0].y0, 1e-9)
        assertEquals(0.4, k[0].y1, 1e-9)
        assertEquals(-1.0, k[1].x0, 1e-9)
        assertEquals(2.0, k[1].x1, 1e-9)
    }

    @Test
    fun `the first of two marks with one id or one code stays`() {
        val k = marksOf(one(mm("w1", "W", "FW1"), mm("w1", "W", "FW2"), mm("w2", "W", "FW1"), mm("w3", "W", "FW3")))
        assertEquals(listOf("w1", "w3"), k.map { it.id })
        assertEquals(listOf("FW1", "FW3"), k.map { it.code })
    }

    @Test
    fun `figures are read only as far as they are sane`() {
        val f = linkedMapOf<String, Any?>(
            "w" to 905.0, "h" to 0.0, "d" to -5.0, "bad key" to 10.0, "x" to "ten", "big" to 1_000_000.5,
            "edge" to 1_000_000.0, "ok2" to 640, "nan" to nan, "nul" to null,
        )
        val k = marksOf(one(mm("w1", "W", "FW1").also { it["figures"] = f }))
        assertEquals(mapOf("w" to 905.0, "edge" to 1_000_000.0, "ok2" to 640.0), k[0].figures)
    }

    @Test
    fun `a mark whose figures are not an object or are too many is left out`() {
        val forty = (1..40).associate { i -> ("k" + i) to 100.0 }
        val fortyOne = (1..41).associate { i -> ("k" + i) to 100.0 }
        val k = marksOf(
            one(
                mm("a1", "W", "FW1").also { it["figures"] = listOf(1, 2) },
                mm("a2", "W", "FW2").also { it["figures"] = "905" },
                mm("a3", "W", "FW3").also { it["figures"] = fortyOne },
                mm("a4", "W", "FW4").also { it["figures"] = forty },
                mm("a5", "W", "FW5"),
            ),
        )
        assertEquals(listOf("a4", "a5"), k.map { it.id })
        assertEquals(40, k[0].figures.size)
        assertEquals(emptyMap<String, Double>(), k[1].figures)
    }

    @Test
    fun `a note is cleaned and cut to its limit`() {
        val k = marksOf(
            one(
                mm("a1", "W", "FW1").also { it[MarkLife.KEY_NOTE] = " keep\nthis \u0007line\u202e " },
                mm("a2", "W", "FW2").also { it[MarkLife.KEY_NOTE] = "n".repeat(300) },
                mm("a3", "W", "FW3").also { it[MarkLife.KEY_NOTE] = 5 },
            ),
        )
        assertEquals("keep\nthis line", k[0].note)
        assertEquals(MarkLife.NOTE_MAX, k[1].note.length)
        assertEquals("", k[2].note)
    }

    @Test
    fun `only a true client flag makes a mark the client's`() {
        val k = marksOf(
            one(
                mm("a1", "W", "FW1"),
                mm("a2", "W", "FW2").also { it["client"] = true },
                mm("a3", "W", "FW3").also { it["client"] = "true" },
                mm("a4", "W", "FW4").also { it["client"] = false },
            ),
        )
        assertEquals(listOf(true, false, true, true), k.map { it.own })
    }

    @Test
    fun `a trade or a kind with odd characters is dropped`() {
        val k = marksOf(
            one(
                mm("a1", "W", "FW1").also {
                    it[Trades.KEY_SUB] = "fixed"
                    it[Trades.KEY_CAT] = Trades.CIVIL
                },
                mm("a2", "W", "FW2").also {
                    it[Trades.KEY_SUB] = "a b"
                    it[Trades.KEY_CAT] = "x".repeat(25)
                },
            ),
        )
        assertEquals("fixed", k[0].sub)
        assertEquals(Trades.CIVIL, k[0].cat)
        assertNull(k[1].sub)
        assertNull(k[1].cat)
    }

    @Test
    fun `a bad picture spoils the whole pack`() {
        val m = mm("w1", "W", "FW1")
        fun photos(vararg p: Any?): Map<String, Any?> = pkMap(p.toList())
        assertNotNull(RoomPack.pack(photos(ph("p1.jpg", "MCAP-000000000001", "front", m))))
        assertNotNull(RoomPack.pack(photos(ph("p1.jpg", "MCAP-000000000001", "photo", m))))
        val bad = listOf(
            ph("p1.jpg", "MCAP-000000000001", "floor", m),
            ph("p1.jpg", "MCAP-000000000001", "x", m),
            ph("p1.png", "MCAP-000000000001", "front", m),
            ph("../p1.jpg", "MCAP-000000000001", "front", m),
            ph("P1.JPG", "MCAP-000000000001", "front", m),
            ph("", "MCAP-000000000001", "front", m),
            ph("a/p1.jpg", "MCAP-000000000001", "front", m),
            ph("p1.jpg", "bad src!", "front", m),
            ph("p1.jpg", "s".repeat(65), "front", m),
            linkedMapOf("entry" to "p1.jpg", "src" to "S1", "face" to "front"),
            linkedMapOf("entry" to "p1.jpg", "src" to "S1", "face" to "front", "marks" to "none"),
        )
        for (p in bad) assertNull(RoomPack.pack(photos(p)), "picture " + p)
        assertNull(RoomPack.pack(photos("p1.jpg")), "a picture that is no object")
        assertNull(RoomPack.pack(photos(ph("p1.jpg", "S1", "front", m), "p2.jpg")), "one bad one among good")
    }

    @Test
    fun `two pictures may not claim one entry or one source and face`() {
        val m = mm("w1", "W", "FW1")
        assertNull(RoomPack.pack(pkMap(listOf(ph("p1.jpg", "S1", "front", m), ph("p2.jpg", "S1", "front", m)))))
        assertNull(RoomPack.pack(pkMap(listOf(ph("p1.jpg", "S1", "front", m), ph("P1.jpg", "S2", "front", m)))))
        val both = assertNotNull(RoomPack.pack(pkMap(listOf(ph("p1.jpg", "S1", "front", m), ph("p2.jpg", "S1", "right", m)))))
        assertEquals(listOf("front", "right"), both.photos.map { it.face })
    }

    @Test
    fun `how many pictures and marks a pack may hold`() {
        fun photos(n: Int): Map<String, Any?> =
            pkMap((1..n).map { i -> ph("p" + i + ".jpg", "S" + i, "front", mm("w1", "W", "FW1")) })
        fun marks(n: Int): Map<String, Any?> = one(*(1..n).map { i -> mm("m" + i, "W", "FW" + i) }.toTypedArray())
        assertNull(RoomPack.pack(photos(0)))
        assertEquals(40, assertNotNull(RoomPack.pack(photos(40))).photos.size)
        assertNull(RoomPack.pack(photos(41)))
        assertEquals(400, marksOf(marks(400)).size)
        assertNull(RoomPack.pack(marks(401)))
    }

    @Test
    fun `a name is kept as written or refused`() {
        fun named(room: Any?, title: Any? = "Flat 17", customer: Any? = "Mr Shah"): Map<String, Any?> {
            val m = tiny()
            m["room"] = room
            m["title"] = title
            m["customer"] = customer
            return m
        }
        assertEquals("Kitchen", assertNotNull(RoomPack.pack(named(" Kitchen "))).room)
        assertEquals(120, assertNotNull(RoomPack.pack(named("k".repeat(120)))).room.length)
        val bad = listOf<Any?>("", "   ", "k".repeat(121), "Kit\u0007chen", "Kit\nchen", "Kit\u202echen", "Kit\u200bchen", 5, null)
        for (b in bad) assertNull(RoomPack.pack(named(b)), "room " + b)
        assertNull(RoomPack.pack(named("Kitchen", title = " ")))
        assertNull(RoomPack.pack(named("Kitchen", title = "t".repeat(121))))
        assertEquals("Flat 17", assertNotNull(RoomPack.pack(named("Kitchen", customer = "Mr\u0007Shah"))).customer)
        assertEquals("Flat 17", assertNotNull(RoomPack.pack(named("Kitchen", customer = null))).customer)
        assertEquals("Mr Shah", assertNotNull(RoomPack.pack(named("Kitchen", customer = " Mr Shah "))).customer)
    }

    @Test
    fun `a pack id is a plain identifier`() {
        for (bad in listOf("", "bad id", "a/b", "x".repeat(65))) assertNull(RoomPack.pack(pkMap(oneWall(), id = bad)), "id " + bad)
        assertNotNull(RoomPack.pack(pkMap(oneWall(), id = "x".repeat(64))))
        assertNotNull(RoomPack.pack(pkMap(oneWall(), id = "A_b-9")))
        assertNull(RoomPack.pack(tiny().also { it.remove("pack") }))
        assertNull(RoomPack.pack(tiny().also { it["pack"] = 7 }))
        assertNull(RoomPack.pack(tiny().also { it.remove("photos") }))
        assertNull(RoomPack.pack(tiny().also { it["photos"] = "p1.jpg" }))
    }
}

package com.malletcrafts.interiorestimate.pano

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The one picture file of a room that came back from S5 (24 Dec 2026; DESIGN-public-signin §26): every face's JPEG as S5
 * gave it, the first one what any picture reader sees, and nothing else ever taken for such a file.
 */
class FaceFileTest {
    private fun <T> inDir(body: (File) -> T): T {
        val d = Files.createTempDirectory("faces").toFile()
        try { return body(d) } finally { d.deleteRecursively() }
    }

    /** Bytes shaped like a JPEG: its start and end marks, and something of its own between. */
    private fun jpeg(seed: Int, n: Int): ByteArray =
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) + ByteArray(n) { ((it * 31 + seed) and 0x7F).toByte() } + byteArrayOf(0xFF.toByte(), 0xD9.toByte())

    private fun faces(d: File, vararg names: String): List<Pair<String, File>> =
        names.mapIndexed { i, s -> s to File(d, "$s.part").also { it.writeBytes(jpeg(i * 7 + 1, 100 + i * 1000)) } }

    @Test fun `every face comes out byte for byte as it went in, and the first stands at the head of the file`() = inDir { d ->
        val made = faces(d, "front", "right", "ceil")
        val out = File(d, "MCAP-1.jpg")
        FaceFile.write(out, made)
        assertEquals(listOf("front", "right", "ceil"), FaceFile.names(out))
        val back = FaceFile.read(out)!!
        assertEquals(made.map { it.first }, back.keys.toList())
        for ((s, f) in made) assertContentEquals(f.readBytes(), back[s], s)
        // a picture reader stops at the end of the first JPEG: the file opens as the front wall
        assertContentEquals(made[0].second.readBytes(), out.readBytes().copyOf(made[0].second.length().toInt()))
    }

    @Test fun `an ordinary picture is no such file - a 360, a photo, an empty file, none at all`() = inDir { d ->
        val pano = File(d, "pano.jpg").also { it.writeBytes(jpeg(3, 5000)) }
        for (f in listOf(pano, File(d, "empty.jpg").also { it.writeBytes(ByteArray(0)) }, File(d, "short.jpg").also { it.writeBytes(ByteArray(7)) }, File(d, "gone.jpg"))) {
            assertNull(FaceFile.names(f), f.name)
            assertNull(FaceFile.read(f), f.name)
        }
    }

    @Test fun `a file cut short, or one whose index does not add up, gives nothing rather than half a room`() = inDir { d ->
        val out = File(d, "a.jpg")
        FaceFile.write(out, faces(d, "front", "back"))
        val whole = out.readBytes()
        for (cut in listOf(1, 8, 16, 40, whole.size / 2)) {
            val f = File(d, "cut$cut.jpg").also { it.writeBytes(whole.copyOf(whole.size - cut)) }
            assertNull(FaceFile.read(f), "cut by $cut")
        }
        // a byte more at the head: the lengths no longer reach the index
        assertNull(FaceFile.read(File(d, "more.jpg").also { it.writeBytes(byteArrayOf(0) + whole) }))
        // an index that names a surface nobody has
        val text = String(whole, Charsets.ISO_8859_1).replace("back=", "bock=")
        assertNull(FaceFile.read(File(d, "name.jpg").also { it.writeBytes(text.toByteArray(Charsets.ISO_8859_1)) }))
    }

    @Test fun `a room S5 has no picture of is a file with no face in it, not an ordinary picture`() = inDir { d ->
        val out = File(d, "a.jpg")
        FaceFile.write(out, listOf(FaceFile.NONE to faces(d, "front")[0].second))
        assertEquals(emptyList(), FaceFile.names(out)); assertEquals(emptyMap(), FaceFile.read(out))
    }

    @Test fun `only surfaces are written, and at least one`() = inDir { d ->
        assertFailsWith<IllegalArgumentException> { FaceFile.write(File(d, "x.jpg"), emptyList()) }
        assertFailsWith<IllegalArgumentException> { FaceFile.write(File(d, "x.jpg"), listOf("photo" to faces(d, "front")[0].second)) }
        assertTrue(SurveyPrep.SURFACES.all { s -> FaceFile.write(File(d, "$s.jpg"), faces(d, s)); FaceFile.names(File(d, "$s.jpg")) == listOf(s) })
        // the file is read by position: a reader that is still open does not matter
        RandomAccessFile(File(d, "front.jpg"), "r").use { assertEquals(listOf("front"), FaceFile.names(File(d, "front.jpg"))) }
    }
}

package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.fail

/**
 * What the photo-pack tests share: a JSON writer that exists only here (the
 * pack code takes its JSON conversion as a parameter), zip and temporary
 * folder helpers, and hand-built pack maps. A pack comes from outside the
 * phone, so every test of it opens the file into a fresh folder of its own.
 */
abstract class RoomPackBase {
    protected val nan = Double.NaN
    protected val L = 3319.0
    protected val W = 2678.0
    protected val H = 2677.0

    /** The reader the app hands to the pack code, minus Android. A broken text gives null. */
    protected val parse: (String) -> Map<String, Any?>? = { text ->
        val v = runCatching { MiniJson.parse(text) }.getOrNull()
        if (v is Map<*, *>) v.entries.associate { e -> (e.key as String) to e.value } else null
    }

    protected fun jsonOf(v: Any?): String = StringBuilder().also { jw(v, it) }.toString()

    private fun jw(v: Any?, out: StringBuilder) {
        when (v) {
            null -> out.append("null")
            is String -> quoteTo(v, out)
            is Boolean, is Int, is Long -> out.append(v.toString())
            is Double -> {
                if (!v.isFinite()) fail("a number that is not finite")
                out.append(v.toString())
            }
            is Map<*, *> -> {
                out.append('{')
                var first = true
                for ((k, x) in v) {
                    if (!first) out.append(',')
                    first = false
                    quoteTo(k as String, out)
                    out.append(':')
                    jw(x, out)
                }
                out.append('}')
            }
            is List<*> -> {
                out.append('[')
                var first = true
                for (x in v) {
                    if (!first) out.append(',')
                    first = false
                    jw(x, out)
                }
                out.append(']')
            }
            else -> fail("cannot write a " + v::class.java.name)
        }
    }

    private fun quoteTo(s: String, out: StringBuilder) {
        out.append('"')
        for (c in s) {
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\n' -> out.append("\\n")
                c.code < 0x20 -> out.append("\\u").append(Integer.toHexString(c.code).padStart(4, '0'))
                else -> out.append(c)
            }
        }
        out.append('"')
    }

    /** A picture that passes the JPEG magic check and carries a tag, so two differ. */
    protected fun jpg(tag: String): ByteArray =
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + tag.toByteArray()

    protected fun noise(n: Int, seed: Long): ByteArray {
        val b = ByteArray(n)
        Random(seed).nextBytes(b)
        b[0] = 0xFF.toByte()
        b[1] = 0xD8.toByte()
        b[2] = 0xFF.toByte()
        return b
    }

    protected fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((name, data) in entries) {
                z.putNextEntry(ZipEntry(name))
                if (!name.endsWith("/")) z.write(data)
                z.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    protected fun packZip(manifestText: String, vararg more: Pair<String, ByteArray>): ByteArray =
        zip("pack.json" to manifestText.toByteArray(Charsets.UTF_8), *more)

    protected fun <T> inDir(body: (File) -> T): T {
        val d = Files.createTempDirectory("roompack").toFile()
        try {
            return body(d)
        } finally {
            d.deleteRecursively()
        }
    }

    /** A fresh folder holding one empty folder, `in`, where a pack is unpacked. */
    protected fun <T> withBox(body: (File, File) -> T): T = inDir { root ->
        val box = File(root, "in")
        box.mkdirs()
        body(root, box)
    }

    protected fun leftIn(d: File): List<String> = (d.list() ?: emptyArray<String>()).sorted()

    protected fun openIn(bytes: ByteArray, box: File, p: (String) -> Map<String, Any?>? = parse): RoomPack.Opened =
        RoomPack.open(ByteArrayInputStream(bytes), box, p)

    protected fun ok(o: RoomPack.Opened): RoomPack.Opened.Ok =
        o as? RoomPack.Opened.Ok ?: fail("expected a pack that opens, it was refused: " + refusal(o))

    protected fun refusal(o: RoomPack.Opened): String =
        if (o is RoomPack.Opened.Refused) o.why(Tx.EN) else "(it opened)"

    protected fun refused(o: RoomPack.Opened): String =
        ((o as? RoomPack.Opened.Refused) ?: fail("expected a refusal, but the pack opened")).why(Tx.EN)

    protected fun keyOf(prep: SurveyPrep.Prep, s: String, e: SurveyPrep.Mark, f: SurveyPrep.Frame): String =
        prep.keysOf(s, e, f.a, f.b).first { it.startsWith(e.code + ".") }

    /** A fraction the way a pack writes it: millionths, kept within minus one and two. */
    protected fun frac(v: Double): Double = Math.round(v.coerceIn(-1.0, 2.0) * 1e6) / 1e6

    // ---- hand-built pack maps ------------------------------------------------

    protected fun mm(
        id: String, t: String, code: String,
        x0: Double = 0.1, x1: Double = 0.3, y0: Double = 0.1, y1: Double = 0.3,
    ): MutableMap<String, Any?> =
        linkedMapOf("id" to id, "t" to t, "code" to code, "x0" to x0, "x1" to x1, "y0" to y0, "y1" to y1)

    protected fun ph(entry: String, src: String, face: String, vararg marks: Map<String, Any?>): MutableMap<String, Any?> =
        linkedMapOf("entry" to entry, "src" to src, "face" to face, "marks" to marks.toList())

    protected fun pkMap(
        photos: List<Any?>, id: String = "PK1", room: String = "Kitchen", title: String = "Flat 17",
    ): MutableMap<String, Any?> =
        linkedMapOf(
            "format" to "mcftpack", "v" to 1, "pack" to id, "back" to false, "room" to room,
            "customer" to "Mr Shah", "title" to title, "photos" to photos,
        )

    /** The smallest pack that is valid: one wall photo with one window. */
    protected fun tiny(): MutableMap<String, Any?> =
        pkMap(listOf(ph("p1.jpg", "MCAP-000000000001", "front", mm("w1", "W", "FW1"))))
}

package com.malletcrafts.interiorestimate.pano

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Locale

/**
 * THE ONE PICTURE FILE OF A ROOM THAT CAME BACK FROM S5 (24 Dec 2026; DESIGN-public-signin §26).
 *
 * A capture has ONE picture file on the phone (CaptureStore's `pano_path`): it is asked for by name, drawn as the room's
 * tile, decoded for survey prep, and deleted with the capture. A room S5 gives back has no 360, only up to six squared
 * pictures, so its one file holds them all: the JPEGs one after another, byte for byte as S5 gave them, then an index of
 * their names and lengths and a mark that says so. A JPEG reader stops at the end of the first, so whatever opens the
 * file as an ordinary picture shows the first face; survey prep reads the index (FaceWriter.decodePano in :app).
 */
object FaceFile {
    private const val MARK = "MCFTFACE" // text:value the file's own mark, never shown
    /** A picture that is no face's, for a room S5 has no picture of: something for a tile to draw. */
    const val NONE = "none" // text:value a name in the file's index, never shown
    /** The index's length in eight hex digits, then [MARK]. */
    private const val FOOT = 16
    private const val INDEX_MAX = 512
    private val CS = Charsets.US_ASCII

    /** Writes [faces] (a surface's name, or [NONE], and its JPEG), in that order, to [out] and does not return before the phone's storage has them. */
    fun write(out: File, faces: List<Pair<String, File>>) {
        require(faces.isNotEmpty() && faces.all { it.first in SurveyPrep.SURFACES || it.first == NONE }) { "no face, or not a surface" } // text:value a programming error, never shown
        FileOutputStream(out).use { file ->
            val index = faces.joinToString(";") { (s, f) ->
                val n = f.inputStream().use { it.copyTo(file) }
                s + "=" + n // text:value the index's separator
            }.toByteArray(CS)
            file.write(index)
            file.write("%08x".format(Locale.ROOT, index.size).toByteArray(CS))
            file.write(MARK.toByteArray(CS))
            file.fd.sync()
        }
    }

    /** Where each face lies in the file: its name, its first byte and its length. Null when [f] is any other file. */
    private fun index(r: RandomAccessFile): List<Triple<String, Long, Int>>? {
        val end = r.length() - FOOT
        if (end <= 0) return null
        val foot = ByteArray(FOOT)
        r.seek(end); r.readFully(foot)
        val said = String(foot, CS)
        if (!said.endsWith(MARK)) return null
        val n = said.take(FOOT - MARK.length).toIntOrNull(16) ?: return null
        if (n !in 1..INDEX_MAX || n >= end) return null
        val text = ByteArray(n)
        r.seek(end - n); r.readFully(text)
        val out = ArrayList<Triple<String, Long, Int>>()
        var at = 0L
        for (part in String(text, CS).split(";")) {
            val name = part.substringBefore("=")
            val size = part.substringAfter("=", "").toIntOrNull() ?: return null
            if (name !in SurveyPrep.SURFACES && name != NONE || out.any { it.first == name } || size <= 0 || at + size > end - n) return null
            out.add(Triple(name, at, size))
            at += size
        }
        return out.takeIf { at == end - n }
    }

    private fun <T> open(f: File, how: (RandomAccessFile, List<Triple<String, Long, Int>>) -> T): T? = try {
        RandomAccessFile(f, "r").use { r -> index(r)?.let { how(r, it.filter { (name, _, _) -> name != NONE }) } }
    } catch (e: IOException) {
        null
    }

    /** The faces [f] holds, by name; null when it is an ordinary picture (a 360, a photo) or cannot be read. */
    fun names(f: File): List<String>? = open(f) { _, faces -> faces.map { it.first } }

    /** The JPEG of each face [f] holds; null when it is an ordinary picture or cannot be read. */
    fun read(f: File): Map<String, ByteArray>? = open(f) { r, faces ->
        faces.associate { (name, at, size) -> name to ByteArray(size).also { r.seek(at); r.readFully(it) } }
    }
}

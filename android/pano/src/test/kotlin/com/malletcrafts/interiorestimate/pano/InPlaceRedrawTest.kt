package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * A TAP MOVES THE SCREEN AT ONCE (Amit, his phone test of 0.3.394, 17 Dec 2026: "many places its observed that click
 * of button does not change the UI like Vendors answer to wish list, even if i click Agree, change, cannot, nothing
 * moves on UI. its a bug fix it."; DESIGN-imagemeter §36).
 *
 * Survey prep edits ONE Prep in place -- an answer, a tie, a move to another layer -- and counts its edits in `rev`.
 * Compose skips a composable whose used arguments are all unchanged, and after an edit the Prep is the same object,
 * so the same argument: every composable handed the Prep must be handed `rev` as well AND READ IT (an argument the
 * body never reads is left out of Compose's check). The item's sheet, the layer row and the export sheet were not.
 */
class InPlaceRedrawTest {

    private val WISH = mapOf<String, Any?>("born" to "wish")

    /** Front: a surveyed window s1 and a wish w1. */
    private fun room(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        val f = p.surface("front")
        f.marks.add(SurveyPrep.Mark("s1", "W", "FW1", 0.1, 0.3, 0.2, 0.5, emptyMap()))
        f.marks.add(SurveyPrep.Mark("w1", "W", "FW2", 0.4, 0.6, 0.2, 0.5, WISH))
        return p
    }

    @Test fun `every tap of the item's sheet changes what the sheet reads, and the Prep, its surface and its mark stay the same objects`() {
        val p = room(); val f = p.surface("front"); val w1 = p.markById("w1")!!.second
        // Agree, Change, Cannot: the chip lit is the one just tapped
        for (ans in Layers.ANSWERS) {
            // moved, DESIGN-imagemeter §37: a Change and a Cannot are kept only with a note (Layers.needsNote)
            assertTrue(Layers.setAnswer(f, "w1", ans, "450 deep", "a1"), ans)
            assertEquals(ans, Layers.answerOn(f, "w1")?.ans, "the chip lit after $ans")
        }
        assertTrue(Layers.clearAnswer(f, "w1")); assertNull(Layers.answerOn(f, "w1"), "Clear lights none")
        // a tie, the surface, Untie
        assertTrue(Layers.tie(p, "w1", "s1")); assertEquals("s1", Layers.tiedTo(p, "w1")?.id)
        assertTrue(Layers.tie(p, "w1", Layers.TIE_SURFACE)); assertTrue(Layers.tiedToSurface(p, "w1"))
        assertTrue(Layers.untie(p, "w1")); assertFalse(Layers.tiedToSurface(p, "w1")); assertNull(Layers.tiedTo(p, "w1"))
        // Move to: the layer lit and the counts on the row
        assertEquals(1, Layers.counts(p, "front")[Layers.WISH])
        assertTrue(Layers.moveTo(p, "w1", Layers.VENDOR))
        assertEquals(Layers.VENDOR, Layers.entry(p, "w1")?.layer)
        assertEquals(0, Layers.counts(p, "front")[Layers.WISH]); assertEquals(1, Layers.counts(p, "front")[Layers.VENDOR])
        // ... and nothing a composable is handed became another object: identity cannot tell Compose that anything changed
        assertSame(f, p.surfaces["front"]); assertSame(w1, p.markById("w1")!!.second)
    }

    @Test fun `every composable handed the Prep is handed rev and reads it`() {
        val app = I18n.android.resolve("app/src/main/kotlin/com/malletcrafts/interiorestimate")
        val seen = mutableMapOf<String, String>()   // "File.kt Name" -> what is wrong, "" when nothing
        for (file in app.walkTopDown().filter { it.isFile && it.extension == "kt" }) {
            val src = file.readText()
            for (m in COMPOSABLE.findAll(src)) {
                val open = m.range.last
                var depth = 0; var close = open
                while (close < src.length) {
                    when (src[close]) { '(' -> depth++; ')' -> depth-- }
                    if (depth == 0) break
                    close++
                }
                val params = src.substring(open + 1, close)
                if (!PREP.containsMatchIn(params)) continue
                // a top-level function's body ends at the first brace in the first column
                val from = src.indexOf('{', close)
                val body = src.substring(from + 1, src.indexOf("\n}", from).let { if (it < 0) src.length else it })
                    .replace(LINE_COMMENT, "").replace(BLOCK_COMMENT, "")
                seen[file.name + " " + m.groupValues[1]] = when {
                    !REV_PARAM.containsMatchIn(params) -> "is handed the Prep and no `rev: Int`"
                    !REV_READ.containsMatchIn(body) -> "is handed `rev` and never reads it, so Compose leaves it out of its check"
                    else -> ""
                }
            }
        }
        val bad = seen.filterValues { it.isNotEmpty() }
        assertTrue(bad.isEmpty(), bad.entries.joinToString("\n") { it.key + " " + it.value })
        for (n in listOf("SpLayerRow", "SpItemSheet", "SpExportSheet", "SpPhoto", "SpPlanPane", "Sp360"))
            assertTrue(seen.keys.any { it.endsWith(" $n") }, "$n is handed the Prep and the scan did not find it: the scan is broken")
    }

    private companion object {
        val COMPOSABLE = Regex("""(?m)^@Composable\s+(?:(?:internal|private|public)\s+)?fun\s+(\w+)\s*\(""")
        val PREP = Regex("""\w+\s*:\s*SurveyPrep\.Prep\b""")
        val REV_PARAM = Regex("""\brev\s*:\s*Int\b""")
        val REV_READ = Regex("""\brev\b""")
        val LINE_COMMENT = Regex("""//[^\n]*""")
        val BLOCK_COMMENT = Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL)
    }
}

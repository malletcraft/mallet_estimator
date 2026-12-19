package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.I18n
import com.malletcrafts.interiorestimate.pano.i18n.LiteralScan
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * THE COLOUR OF A MARK TYPE, CHOSEN ON THIS PHONE (Amit, 13 Dec 2026, on the pictures of the Colour button: "s good";
 * "Every mark of that type"; "On this phone only"; "Yes, build it" -- the "easy colour change of a mark type" of his
 * points of 1 Dec 2026; DESIGN-imagemeter §29) -- [MarkColours], pure.
 *
 * Held here: with nothing chosen every type has its usual colour, value by value; a chosen colour is the type's colour
 * until it is taken back; the types that share a NAME across the wall's, the floor's and the ceiling's tables change
 * TOGETHER, and two types that share only a token or only a usual colour do not; the text the phone keeps and reads
 * back, and that a text it cannot read is nothing chosen and never a failure; the twelve colours offered; that the
 * survey file is the same text whatever is chosen and that only the screen, the app's start, the type and the rule
 * itself name the choice; and that every place of the rules that shows a type's colour -- the tool chip, the last-type
 * cell, the kinds list, the + strip's tiles, the palette, the room Plan and its SVG -- shows the one in force, while a
 * tool's, a trade's and a layer's colour and the gold of what is picked stay.
 *
 * The Colour CELL -- its place in the second row, when it is lit, landscape -- is ToolBarTest's.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class MarkColoursTest {

    private val en = Tx.EN
    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0

    private fun SurveyPrep.Prep.put(s: String, t: String, n: Int, x0: Double, x1: Double, y0: Double, y1: Double): SurveyPrep.Mark =
        SurveyPrep.Mark("id-$s-$t$n", t, SurveyPrep.CODE.getValue(s) + t + n, x0, x1, y0, y1, emptyMap()).also { surface(s).marks.add(it) }

    /** Every type's USUAL colour by its name, written out: the colours the phone had before a colour could be chosen. */
    private val USUAL = mapOf(
        "Window" to 0x4dabf7, "Door" to 0xff8a3d, "Column" to 0xb197fc, "Beam" to 0xe0b040, "Opening" to 0x69db7c,
        "Niche" to 0x20c997, "Loft" to 0xff922b, "Electric point" to 0xffd43b, "Bulb point" to 0xffa8a8,
        "Switch plate" to 0xf783ac, "Fan" to 0x74c0fc, "Other" to 0xadb5bd, "Step" to 0xff8a3d,
        "Note" to 0xffffff, "Grill" to 0x82c91e, "AC unit" to 0x99e9f2, "Ceiling drop" to 0x96f2d7,
        "Plumbing point" to 0x15aabf, "Curtain track" to 0xc2255c, "Carpentry unit" to 0xa0522d,
        "Low-voltage point" to 0x7048e8, "Sanitary ware" to 0xd0ebff, "Defect" to 0xf03e3e)

    private val walls = SurveyPrep.SURFACES.filter { !SurveyPrep.isPlan(it) }

    /** Every type of the three tables, with the kind of surface whose table lists it. */
    private fun everyType(): List<Pair<String, SurveyPrep.MarkType>> =
        MarkTypes.KINDS.flatMap { k -> SurveyPrep.TYPES.getValue(k).map { k to it } }

    /** Runs [block] with NOTHING chosen, and puts back whatever was chosen before it. */
    private fun choosing(block: () -> Unit) {
        val before = HashMap(MarkColours.chosen)
        MarkColours.chosen.clear()
        try { block() } finally { MarkColours.chosen.clear(); MarkColours.chosen.putAll(before) }
    }

    private fun count(hay: String, needle: String): Int = Regex.fromLiteral(needle).findAll(hay).count()

    // ------------------------------------------------------------------ the colour in force

    @Test fun `with nothing chosen every type has its usual colour - all twenty-three, value by value`() = choosing {
        assertEquals(MarkTypes.KINDS.toSet(), SurveyPrep.TYPES.keys)
        assertEquals(listOf(21, 11, 13), MarkTypes.KINDS.map { SurveyPrep.TYPES.getValue(it).size })
        for ((k, ty) in everyType()) {
            assertEquals(USUAL.getValue(ty.name), ty.usual, "$k ${ty.name}")
            assertEquals(ty.usual, ty.colour, "$k ${ty.name}")
        }
        assertEquals(USUAL.keys, everyType().map { it.second.name }.toSet())
        assertEquals(23, USUAL.size)
        // ... and by the look-up every painter uses, on every surface
        for (s in SurveyPrep.SURFACES) for (ty in SurveyPrep.types(s))
            assertEquals(USUAL.getValue(ty.name), SurveyPrep.typeOf(s, ty.letter).colour, "$s ${ty.letter}")
    }

    @Test fun `a chosen colour is the type's colour on every wall - a second choice replaces it - and back is the usual one`() = choosing {
        assertEquals(4, walls.size)
        MarkColours.choose("Window", 0x69db7c)
        for (s in walls) {
            assertEquals(0x69db7c, SurveyPrep.typeOf(s, "W").colour, s)
            assertEquals(0x4dabf7, SurveyPrep.typeOf(s, "W").usual, "the usual colour stands beside it, untouched")
        }
        for ((k, ty) in everyType()) if (ty.name != "Window") assertEquals(ty.usual, ty.colour, "$k ${ty.name}")
        MarkColours.choose("Window", 0xf03e3e)
        assertEquals(mapOf("Window" to 0xf03e3e), HashMap(MarkColours.chosen), "one choice a type, the later one")
        for (s in walls) assertEquals(0xf03e3e, SurveyPrep.typeOf(s, "W").colour, s)
        MarkColours.choose("Window", null)
        for (s in walls) assertEquals(0x4dabf7, SurveyPrep.typeOf(s, "W").colour, s)
        assertTrue(MarkColours.chosen.isEmpty(), "back leaves nothing behind")
        MarkColours.choose("Window", null)
        assertTrue(MarkColours.chosen.isEmpty(), "back with nothing chosen is nothing")
        for ((k, ty) in everyType()) assertEquals(ty.usual, ty.colour, "$k ${ty.name}")
    }

    @Test fun `the types that share a name on the wall, the floor and the ceiling change together - by name, never by token or by usual colour`() = choosing {
        val kindsOf = everyType().groupBy({ it.second.name }, { it.first })
        val shared = kindsOf.filterValues { it.size > 1 }.keys
        assertEquals(setOf("Column", "Beam", "Opening", "Electric point", "Bulb point", "Fan", "Other", "Note", "AC unit",
            "Plumbing point", "Curtain track", "Carpentry unit", "Low-voltage point", "Sanitary ware", "Defect"), shared)
        for (name in shared) {
            MarkColours.choose(name, 0x123456)
            for ((k, ty) in everyType()) assertEquals(if (ty.name == name) 0x123456 else ty.usual, ty.colour, "$name chosen: $k ${ty.name}")
            MarkColours.choose(name, null)
        }
        // a Column is a Column on a wall, on the floor and on the ceiling
        assertEquals(MarkTypes.KINDS, kindsOf.getValue("Column"))
        MarkColours.choose("Column", 0x20c997)
        for (s in listOf("front", "right", "back", "left", "floor", "ceil")) assertEquals(0x20c997, SurveyPrep.typeOf(s, "C").colour, s)
        MarkColours.choose("Column", null)
        // ONE TOKEN, TWO TYPES: S is a Switch plate on a wall and a Step on the floor
        assertEquals("Switch plate", SurveyPrep.typeOf("front", "S").name); assertEquals("Step", SurveyPrep.typeOf("floor", "S").name)
        MarkColours.choose("Switch plate", 0x7048e8)
        assertEquals(0x7048e8, SurveyPrep.typeOf("front", "S").colour)
        assertEquals(0xff8a3d, SurveyPrep.typeOf("floor", "S").colour, "a Step is not a Switch plate")
        MarkColours.choose("Switch plate", null)
        // ONE USUAL COLOUR, TWO TYPES: a Step and a Door
        assertEquals(SurveyPrep.typeOf("floor", "S").usual, SurveyPrep.typeOf("front", "D").usual)
        MarkColours.choose("Step", 0x15aabf)
        assertEquals(0x15aabf, SurveyPrep.typeOf("floor", "S").colour)
        assertEquals(0xff8a3d, SurveyPrep.typeOf("front", "D").colour, "a Door is not a Step")
    }

    @Test fun `a token the tables do not know keeps its grey - no choice reaches it`() = choosing {
        val odd = SurveyPrep.typeOf("front", "ZZ")
        assertEquals("ZZ", odd.name); assertEquals(0xadb5bd, odd.usual); assertEquals(0xadb5bd, odd.colour)
        MarkColours.choose("Other", 0xf03e3e)
        assertEquals(0xf03e3e, SurveyPrep.typeOf("front", "X").colour)
        assertEquals(0xadb5bd, SurveyPrep.typeOf("front", "ZZ").colour, "it has Other's grey, not Other's name")
    }

    // ------------------------------------------------------------------ what the phone keeps

    @Test fun `what the phone keeps is one text - a name, an equals sign and six hex digits for each choice, in the names' order - and it reads back the same`() = choosing {
        assertEquals("", MarkColours.stored(), "nothing chosen is the empty text")
        assertEquals(emptyMap<String, Int>(), MarkColours.read(""))
        MarkColours.choose("Window", 0x69db7c); MarkColours.choose("Column", 0x000a0b); MarkColours.choose("Low-voltage point", 0xFFD43B)
        assertEquals("Column=000a0b;Low-voltage point=ffd43b;Window=69db7c", MarkColours.stored())
        assertEquals(mapOf("Column" to 0x000a0b, "Low-voltage point" to 0xffd43b, "Window" to 0x69db7c), MarkColours.read(MarkColours.stored()))
        assertEquals(mapOf("Window" to 0x69db7c), MarkColours.read("Window=69DB7C"), "capital digits are read too")
        // only the colour's 24 bits are kept, whatever stands above them
        MarkColours.choose("Door", 0xFF123456.toInt())
        assertEquals(0x123456, SurveyPrep.typeOf("front", "D").colour)
        assertTrue("Door=123456" in MarkColours.stored().split(";"))
        // no type's name holds either sign, so every choice of every type comes back as it went
        for (name in USUAL.keys) assertFalse(';' in name || '=' in name, name)
        MarkColours.chosen.clear()
        USUAL.keys.forEachIndexed { i, name -> MarkColours.choose(name, MarkColours.SWATCHES[i % 12]) }
        assertEquals(23, MarkColours.chosen.size)
        assertEquals(HashMap(MarkColours.chosen), MarkColours.read(MarkColours.stored()))
    }

    @Test fun `a stored text that cannot be read is nothing chosen - never a failure - and the parts that can be read still count`() {
        assertEquals(emptyMap<String, Int>(), MarkColours.read(null))
        val bad = listOf("", " ", ";", ";;;", "=", "==", "Window", "Window=", "=4dabf7", "4dabf7", "Window=4dabf", "Window=4dabf7a",
            "Window=4dabg7", "Window=-4dabf", "Window=+4dabf", "Window= 4dabf", "Window=0x4dab", "Window=#4dabf", "Window=4dabf७",
            "{\"Window\":\"4dabf7\"}", "true", "null", "Window:4dabf7", "Window=4dabf7=")
        for (b in bad) assertEquals(emptyMap<String, Int>(), MarkColours.read(b), "[$b]")
        assertEquals(mapOf("Window" to 0x69db7c, "Door" to 0x7048e8), MarkColours.read("Window=69db7c;rubbish;Column=12345;=ffffff;Door=7048e8;"))
        assertEquals(mapOf("Window" to 0xf03e3e), MarkColours.read("Window=69db7c;Window=f03e3e"), "said twice, the later one stands")
    }

    @Test fun `a name no type has is kept and colours nothing`() = choosing {
        MarkColours.chosen.putAll(MarkColours.read("Skylight=123456;Window=69db7c"))
        assertEquals(setOf("Skylight", "Window"), MarkColours.chosen.keys.toSet())
        for ((k, ty) in everyType()) assertEquals(if (ty.name == "Window") 0x69db7c else ty.usual, ty.colour, "$k ${ty.name}")
    }

    @Test fun `the choices live in whatever map the phone puts there - the rule reads it, writes it and spells it`() {
        val mine = MarkColours.chosen
        try {
            val other = LinkedHashMap<String, Int>()
            MarkColours.chosen = other
            assertEquals(0x4dabf7, SurveyPrep.typeOf("front", "W").colour)
            MarkColours.choose("Window", 0x82c91e)
            assertEquals(mapOf("Window" to 0x82c91e), other)
            assertEquals(0x82c91e, SurveyPrep.typeOf("front", "W").colour)
            assertEquals("Window=82c91e", MarkColours.stored())
            other.clear()
            assertEquals(0x4dabf7, SurveyPrep.typeOf("front", "W").colour, "a change made in the map itself is seen at the next read")
        } finally { MarkColours.chosen = mine }
    }

    // ------------------------------------------------------------------ the twelve

    @Test fun `twelve colours are offered - type colours the app already has, in the picture's order - and the gold of what is picked is not one`() {
        assertEquals(listOf(0x4dabf7, 0x74c0fc, 0x15aabf, 0x20c997, 0x69db7c, 0x82c91e, 0xffd43b, 0xff8a3d, 0xf03e3e, 0xf783ac, 0xb197fc, 0x7048e8),
            MarkColours.SWATCHES)
        assertEquals(12, MarkColours.SWATCHES.toSet().size, "no colour twice")
        assertEquals(listOf("Window", "Fan", "Plumbing point", "Niche", "Opening", "Grill", "Electric point", "Door", "Defect",
            "Switch plate", "Column", "Low-voltage point").map { USUAL.getValue(it) }, MarkColours.SWATCHES)
        for (c in MarkColours.SWATCHES) assertEquals(c, c and 0xFFFFFF)
        assertFalse(MarkDims.ACTIVE_COLOUR in MarkColours.SWATCHES)
        // THE TICK is on the swatch that equals the colour in force. With nothing chosen thirteen types have one -- a
        // Step shares a Door's -- and the other ten have none: a Beam's usual colour is the gold of what is picked.
        assertEquals(setOf("Window", "Door", "Column", "Opening", "Niche", "Electric point", "Switch plate", "Fan", "Step", "Grill",
            "Plumbing point", "Low-voltage point", "Defect"), USUAL.filterValues { it in MarkColours.SWATCHES }.keys)
        assertEquals(MarkDims.ACTIVE_COLOUR, USUAL.getValue("Beam"))
        assertEquals(MarkColours.SWATCHES[0], USUAL.getValue("Window"))
    }

    // ------------------------------------------------------------------ on this phone only

    @Test fun `the survey file is the same text whatever is chosen - and its rule knows no colour at all`() = choosing {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "W", 1, 782.0, 1953.0, 919.0, 2100.0); p.put("floor", "C", 1, 200.0, 500.0, 200.0, 500.0); p.put("ceil", "B", 1, 600.0, 830.0, 0.0, 3319.0)
        val file = SurveyPrepFile.encode(p, L, W, H).toString()
        MarkColours.choose("Window", 0x7048e8); MarkColours.choose("Column", 0x20c997); MarkColours.choose("Beam", 0xf03e3e)
        assertEquals(file, SurveyPrepFile.encode(p, L, W, H).toString(), "the survey file is byte for byte the one before")
        val rule = I18n.android.resolve("pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/SurveyPrepFile.kt").readText()
        assertFalse(Regex("(?i)colou?r").containsMatchIn(rule), "what writes and reads the survey file never says colour")
    }

    @Test fun `only the screen, its bar, the app's start, the type and the rule itself name the choice - nothing that files, saves or sends`() {
        val naming = LiteralScan.sources(I18n.android).filter { "MarkColours" in LiteralScan.scan(I18n.android, it).masked }.toSet()
        assertEquals(setOf(
            "app/src/main/kotlin/com/malletcrafts/interiorestimate/SitePhotosApp.kt",
            "app/src/main/kotlin/com/malletcrafts/interiorestimate/SurveyPrepScreen.kt",
            "app/src/main/kotlin/com/malletcrafts/interiorestimate/SurveyPrepTools.kt",
            "pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/MarkColours.kt",
            "pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/SurveyPrep.kt"), naming)
    }

    @Test fun `the phone reads the choices once at its start, from the store of the mm and in switch, into a map its screens observe - and a choice writes them there and is no undo step`() {
        assertEquals("mark_colours", MarkColours.PREF_KEY)
        assertNotEquals(PhotoUnit.PREF_KEY, MarkColours.PREF_KEY)
        val app = I18n.android.resolve("app/src/main/kotlin/com/malletcrafts/interiorestimate/SitePhotosApp.kt").readText()
        val screen = I18n.android.resolve("app/src/main/kotlin/com/malletcrafts/interiorestimate/SurveyPrepScreen.kt").readText()
        // AT THE APP'S START, before any screen or saved picture asks a colour; a stored value that is no text is nothing
        // chosen (runCatching), and so is a text that cannot be read (MarkColours.read)
        assertEquals(1, count(app, "val kept = runCatching { getSharedPreferences(\"capture\", Context.MODE_PRIVATE).getString(MarkColours.PREF_KEY, null) }.getOrNull()"))
        assertEquals(1, count(app, "MarkColours.chosen = mutableStateMapOf<String, Int>().apply { putAll(MarkColours.read(kept)) }"))
        assertTrue(app.indexOf("override fun onCreate()") in 0 until app.indexOf("MarkColours.chosen = "))
        // THE SAME STORE as the mm / in switch: the screen's one handle on the phone's `capture` preferences
        assertEquals(1, count(screen, "val unitPrefs = remember { context.getSharedPreferences(\"capture\", android.content.Context.MODE_PRIVATE) }"))
        assertEquals(1, count(screen, "unitPrefs.edit().putBoolean(PhotoUnit.PREF_KEY, inch).apply()"))
        // A CHOICE: the rule, the store, the sheet shut, and one repaint -- those four lines and NOTHING ELSE. No
        // snapshot() and no changed(): it is a setting of the phone, so no undo step and nothing of the room to save.
        assertEquals(1, count(screen, "    fun colourPick(type: SurveyPrep.MarkType, colour: Int?) {\n"))
        val body = screen.substringAfter("    fun colourPick(type: SurveyPrep.MarkType, colour: Int?) {\n").substringBefore("\n    }\n")
        assertEquals(listOf("MarkColours.choose(type.name, colour)",
            "unitPrefs.edit().putString(MarkColours.PREF_KEY, MarkColours.stored()).apply()",
            "colourOf = null",
            "rev++"), body.lines().map { it.trim() })
        assertEquals(2, count(screen, "colourPick("), "and it is called from one place: the sheet")
        assertEquals(1, count(screen, "onPick = { c -> colourPick(type, c) }, onClose = { colourOf = null })"))
    }

    // ------------------------------------------------------------------ every place that shows a type's colour

    @Test fun `every place of the rules that shows a type's colour shows the one in force - and a tool's, a trade's and a layer's colour and the gold stay`() = choosing {
        fun shown() = listOf(
            SurveyPrepPalette.chipColour("front", "CRP"), SurveyPrepPalette.chipColour("floor", "CRP"),     // the tool chip
            PlusBar.colour("front", "CRP"),                                                                 // the last-type cell
            SurveyPrepPalette.kindList(en, "front", "CRP", null)!!.colour,                                  // the kinds list
            PlusBar.groups(en, "front").flatMap { it.tiles }.single { it.key == "CRP" }.type.colour,      // the + strip's tile (§37)
            SurveyPrepPalette.paletteFor("wall").all.single { it.letter == "CRP" }.colour,                  // the palette
            SurveyPrep.typeOf("left", "CRP").colour)                                                        // the painters' look-up
        fun stay() = listOf<Any?>(
            SurveyPrepPalette.toolColour(SurveyPrepPalette.LINE), SurveyPrepPalette.toolColour(SurveyPrepPalette.TAPE),
            SurveyPrepPalette.toolColour(SurveyPrepPalette.CHAIN), SurveyPrepPalette.chipColour("front", SurveyPrepPalette.LINE),
            SurveyPrep.SURFACES.map { s -> PlusBar.groups(en, s).map { it.dot } },                          // the trades' dots (§37: the tabs')
            Layers.colour(Layers.SURVEY), Layers.colour(Layers.WISH), Layers.colour(Layers.VENDOR), MarkDims.ACTIVE_COLOUR)
        val before = stay()
        assertEquals(List(7) { 0xa0522d }, shown())
        MarkColours.choose("Carpentry unit", 0x20c997)
        assertEquals(List(7) { 0x20c997 }, shown())
        assertEquals(before, stay())
        // ... and with EVERY type given a colour, what is not a type's colour still stands
        for (name in USUAL.keys) MarkColours.choose(name, 0xf03e3e)
        assertEquals(before, stay())
        MarkColours.chosen.clear()
        assertEquals(List(7) { 0xa0522d }, shown())
    }

    @Test fun `the room Plan and its SVG draw a mark in its type's colour in force - and nothing else of the sheet moves`() = choosing {
        val p = SurveyPrep.fresh(L, W, H)
        p.put("front", "W", 1, 782.0, 1953.0, 919.0, 2100.0); p.put("ceil", "B", 1, 600.0, 830.0, 0.0, 3319.0)
        val meta = SurveyExport.Meta("", "", "", "", "19 Oct 2026")
        fun box(view: String, code: String) =
            SurveyPlan.drawing(en, view, p, L, W, H).items.filterIsInstance<SurveyPlan.Poly>().single { it.role == "el" && it.key == code }
        fun svg(view: String) = SvgWriter.write(SurveyExport.sheet(view, p, L, W, H, meta))
        assertEquals(0x4dabf7, box("front", "FW1").fill); assertEquals(0x4dabf7, box("front", "FW1").stroke)
        assertEquals(0xe0b040, box("ceil", "CB1").fill)
        val front = svg("front"); val ceil = svg("ceil")
        assertTrue(SvgWriter.hex(0x4dabf7) in front); assertFalse(SvgWriter.hex(0x7048e8) in front)

        MarkColours.choose("Window", 0x7048e8); MarkColours.choose("Beam", 0x15aabf)
        assertEquals(0x7048e8, box("front", "FW1").fill); assertEquals(0x7048e8, box("front", "FW1").stroke)
        assertEquals(0x15aabf, box("ceil", "CB1").fill)
        assertTrue(SvgWriter.hex(0x7048e8) in svg("front")); assertFalse(SvgWriter.hex(0x4dabf7) in svg("front"))
        assertEquals(front.replace(SvgWriter.hex(0x4dabf7), SvgWriter.hex(0x7048e8)), svg("front"), "the Window's colour is all that moved on the front wall's sheet")
        assertEquals(ceil.replace(SvgWriter.hex(0xe0b040), SvgWriter.hex(0x15aabf)), svg("ceil"), "and the Beam's on the ceiling's")

        MarkColours.choose("Window", null); MarkColours.choose("Beam", null)
        assertEquals(front, svg("front")); assertEquals(ceil, svg("ceil"))
    }
}

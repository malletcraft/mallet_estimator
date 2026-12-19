package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Lang
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * THE 24 WISH TYPES (Amit, 16 Dec 2026: "2: Eighteen plus six"; "1: Wish types, with switch"; "2: Today's code + name";
 * "1: Wall or floor"; DESIGN-imagemeter §35): a wish is placed as today's nearest mark type, keeps today's code, and
 * carries its name under `wishName` -- exactly one of S5's `WISH_NAMES`, or S5 refuses the whole record (400
 * BAD_WISH_NAME). A record from before the key loads as it always did.
 *
 * SINCE 18 DEC 2026 (Amit: "so mark type should be classified by trade and not by layer"; DESIGN-imagemeter §37) the 24
 * are tiles of the ONE list by trade ([PlusBar]) in every layer, the switch is gone, and a VENDOR'S SUGGESTION carries
 * the name as a wish does -- S5 QUOTE stage takes `wishName` on a `vadd` mark since 5ea8ff7 (19 Dec 2026), and still
 * refuses the whole room upload for the key on any other mark or with any other value.
 */
class WishTypesTest {

    private val tx = Tx.EN
    private val WISHES = Layers.gate(Layers.WISH, false)

    /** S5's `WISH_NAMES` (`mcft-interior-estimate` functions/_lib/asis.js), copied letter for letter, in its order. */
    private val S5_WISH_NAMES = listOf(
        "Wardrobe", "Bed", "Study table", "Dressing table", "TV unit", "Kitchen cabinets", "Kitchen trolleys", "Mirror",
        "Photo frame", "Curtains", "Air conditioner", "New window", "UPVC window", "Window grill", "Balcony cover",
        "Staircase railing", "Indian swing", "Other wish", "Door", "Loft", "Shoe rack", "Vanity", "Kitchen platform",
        "Ceiling drop")

    private fun wish(name: Any?, t: String = "CRP", code: String = "FCRP1", born: Any? = "wish", sub: String? = null): SurveyPrep.Mark {
        val x = LinkedHashMap<String, Any?>()
        if (born != null) x["born"] = born
        x["wishName"] = name
        if (sub != null) x["sub"] = sub
        return SurveyPrep.Mark("a", t, code, 0.1, 0.3, 0.2, 0.5, x)
    }

    private fun prepWith(vararg marks: SurveyPrep.Mark): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        for (m in marks) p.surface("front").marks.add(m)
        return p
    }

    @Suppress("UNCHECKED_CAST")
    private fun els(file: Map<String, Any?>): List<Map<String, Any?>> =
        (file["w"] as Map<String, Map<String, Any?>>).getValue("front")["els"] as List<Map<String, Any?>>

    // ------------------------------------------------------------------ the 24 and the map

    @Test fun `the 24 names are S5's, letter for letter and in its order`() {
        assertEquals(S5_WISH_NAMES, WishTypes.NAMES)
        assertEquals(24, WishTypes.NAMES.toSet().size)
        assertEquals("wishName", WishTypes.KEY)
    }

    @Test fun `each wish type is placed as today's nearest type, with the kind it names -- the map, pinned`() {
        assertEquals(listOf(
            "Wardrobe=CRP/wardrobe", "Bed=CRP/bed", "Study table=CRP/study", "Dressing table=CRP/other", "TV unit=CRP/tv",
            "Kitchen cabinets=CRP/kwall", "Kitchen trolleys=CRP/kbase", "Mirror=CRP/other", "Photo frame=X/",
            "Curtains=CTR/", "Air conditioner=AC/", "New window=W/", "UPVC window=W/", "Window grill=GRL/window",
            "Balcony cover=GRL/balcony", "Staircase railing=GRL/railing", "Indian swing=CRP/other", "Other wish=X/",
            "Door=D/", "Loft=L/", "Shoe rack=CRP/shoe", "Vanity=CRP/vanity", "Kitchen platform=CRP/platform,kbase",
            "Ceiling drop=CDP/"),
            WishTypes.ALL.map { "${it.name}=${it.t}/${it.subs.joinToString(",")}" })
        assertEquals(listOf("Wardrobe", "Bed", "Study", "Dressing", "TV unit", "Cabinets", "Trolleys", "Mirror", "Frame",
            "Curtains", "AC", "Window", "UPVC", "Grill", "Balcony", "Railing", "Swing", "Other wish", "Door", "Loft",
            "Shoe rack", "Vanity", "Platform", "Drop"), WishTypes.ALL.map { it.short })
        // every type is one of today's, and every kind named is one that type has on some surface
        for (w in WishTypes.ALL) {
            assertTrue(listOf("front", "floor", "ceil").any { s -> SurveyPrep.types(s).any { it.letter == w.t } }, w.name)
            for (k in w.subs) assertTrue(listOf("front", "floor", "ceil").any { s -> MarkTypes.subsOf(w.t, s).any { it.id == k } }, "${w.name}: $k")
        }
    }

    @Test fun `on a surface without its type a wish is placed as an Other mark, so every tile places on every photo`() {
        assertEquals("CDP", WishTypes.typeOn("Ceiling drop", "ceil"))
        assertEquals("X", WishTypes.typeOn("Ceiling drop", "front"))
        assertEquals("CRP", WishTypes.typeOn("Bed", "floor"))
        assertEquals("CRP", WishTypes.typeOn("Bed", "left"))
        assertEquals("X", WishTypes.typeOn("Bed", "ceil"))
        assertEquals("W", WishTypes.typeOn("New window", "photo"))
        assertEquals("X", WishTypes.typeOn("Curtains", "floor"))
        assertEquals("CTR", WishTypes.typeOn("Curtains", "ceil"))
        assertEquals("X", WishTypes.typeOn("not a wish", "front"))
        for (n in WishTypes.NAMES) for (s in SurveyPrep.SURFACES + "photo") {
            val t = WishTypes.typeOn(n, s)
            assertTrue(SurveyPrep.types(s).any { it.letter == t }, "$n on $s: $t")
            WishTypes.subOn(n, t, s)?.let { k -> assertTrue(MarkTypes.subsOf(t, s).any { it.id == k }, "$n on $s: $k") }
        }
        // and nothing refuses it there: the 360 asks Pano360.placeRefusal of the surface tapped (a single photo is "front")
        for (n in WishTypes.NAMES) for (s in SurveyPrep.SURFACES) assertNull(Pano360.placeRefusal(tx, s, s, WishTypes.typeOn(n, s)), "$n on $s")
    }

    @Test fun `the kind a wish takes is its own where its type has it there, else that type's Other unit`() {
        assertEquals("bed", WishTypes.subOn("Bed", "CRP", "floor"))
        assertEquals("other", WishTypes.subOn("Bed", "CRP", "front"))
        assertEquals("platform", WishTypes.subOn("Kitchen platform", "CRP", "floor"))
        assertEquals("kbase", WishTypes.subOn("Kitchen platform", "CRP", "front"))
        assertEquals("kwall", WishTypes.subOn("Kitchen cabinets", "CRP", "front"))
        assertEquals("other", WishTypes.subOn("Wardrobe", "CRP", "floor"))
        assertEquals("window", WishTypes.subOn("Window grill", "GRL", "front"))
        assertNull(WishTypes.subOn("Curtains", "CTR", "front"), "no kind named: the Curtain track's usual one")
        assertNull(WishTypes.subOn("Bed", "X", "ceil"), "placed as another type: that type's usual kind")
        assertNull(WishTypes.subOn("not a wish", "CRP", "front"))
    }

    // ------------------------------------------------------------------ the name on the mark

    @Test fun `the name is read only off a client's wish or a vendor's suggestion, and only as one of the 24 exactly`() {
        assertEquals("Bed", WishTypes.nameOf(mapOf("born" to "wish", "wishName" to "Bed")))
        assertNull(WishTypes.nameOf(mapOf("wishName" to "Bed")), "a surveyed mark")
        assertNull(WishTypes.nameOf(mapOf("born" to "exist", "wishName" to "Bed")))
        // moved, DESIGN-imagemeter §37: a vendor's suggestion (`vadd`) is a wish the vendor adds, and carries the name
        assertEquals("Bed", WishTypes.nameOf(mapOf("born" to "vadd", "wishName" to "Bed")))
        assertNull(WishTypes.nameOf(mapOf("born" to "vadd", "wishName" to "bed")), "still only one of the 24 exactly")
        assertNull(WishTypes.nameOf(mapOf("born" to "something else", "wishName" to "Bed")), "S5 checks `born` exactly")
        for (v in listOf("bed", "Bed ", "", null, 7, "पलंग")) assertNull(WishTypes.nameOf(mapOf("born" to "wish", "wishName" to v)), "$v")
        assertNull(WishTypes.nameOf(mapOf("born" to "wish")), "a wish from before the key")
    }

    @Test fun `a just-placed Client wish or vendor's suggestion takes the name, and a survey mark never does`() {
        val w = wish(null).also { it.extra = mapOf("born" to "wish") }
        WishTypes.stampName(w, "Wardrobe")
        assertEquals(mapOf("born" to "wish", "wishName" to "Wardrobe"), w.extra)
        val survey = wish(null, born = null).also { it.extra = emptyMap() }
        WishTypes.stampName(survey, "Wardrobe")
        assertEquals(emptyMap(), survey.extra)
        // moved, DESIGN-imagemeter §37: a vendor's suggestion of one of the 24 is named as a wish is
        val vendor = wish(null, born = "vadd").also { it.extra = mapOf("born" to "vadd") }
        WishTypes.stampName(vendor, "Wardrobe")
        assertEquals(mapOf("born" to "vadd", "wishName" to "Wardrobe"), vendor.extra)
        val existing = wish(null, born = "exist").also { it.extra = mapOf("born" to "exist") }
        WishTypes.stampName(existing, "Wardrobe")
        assertEquals(mapOf("born" to "exist"), existing.extra)
        val odd = wish(null).also { it.extra = mapOf("born" to "wish") }
        WishTypes.stampName(odd, "wardrobe"); WishTypes.stampName(odd, null); WishTypes.stampName(odd, "")
        assertEquals(mapOf("born" to "wish"), odd.extra)
    }

    @Test fun `a named wish shows today's code with its name beside it, and is named by it`() {
        assertEquals("FCRP1 · Wardrobe", WishTypes.codeOf(tx, wish("Wardrobe", sub = "wardrobe")))
        assertEquals("FX2 · Photo frame", WishTypes.codeOf(tx, wish("Photo frame", t = "X", code = "FX2")))
        assertEquals("FCRP1", WishTypes.codeOf(tx, wish("Wardrobe", born = null)))
        assertEquals("FCRP1", WishTypes.codeOf(tx, wish("wardrobe")))
        val cab = wish("Kitchen cabinets", sub = "kwall")
        assertEquals("Kitchen cabinets", MarkTypes.displayName(tx, "front", cab))
        cab.extra = mapOf("born" to "wish", "sub" to "kwall")
        assertFalse(MarkTypes.displayName(tx, "front", cab) == "Kitchen cabinets", "an unnamed wish is named by its kind, as before")
    }

    @Test fun `the sheet names a named wish by its type and offers no kind -- its name is its kind`() {
        val p = prepWith(wish("Kitchen cabinets", sub = "kwall"))
        val v = assertNotNull(MarkSheet.view(tx, p, MarkSheet.open(p, "a")!!, WISHES))
        assertEquals(listOf("FCRP1", "Kitchen cabinets"), listOf(v.code, v.name))
        assertNull(v.kind)
        val q = prepWith(wish(null, sub = "kwall").also { it.extra = mapOf("born" to "wish", "sub" to "kwall") })
        assertNotNull(assertNotNull(MarkSheet.view(tx, q, MarkSheet.open(q, "a")!!, WISHES)).kind, "an unnamed wish keeps its KIND")
    }

    // ------------------------------------------------------------------ the wire

    @Test fun `the file carries the name only as S5 takes it, and an old record loads as it always did`() {
        val ok = wish("Wardrobe", sub = "wardrobe")
        assertEquals("Wardrobe", els(SurveyPrepFile.encode(prepWith(ok), 3000.0, 4000.0, 2700.0)).single()["wishName"])
        // moved, DESIGN-imagemeter §37: a vendor's suggestion sends its name with the SAME key a wish uses -- S5 QUOTE
        // stage takes it on a `vadd` mark since 5ea8ff7 (19 Dec 2026)
        val suggested = wish("Wardrobe", born = "vadd", sub = "wardrobe")
        assertEquals("Wardrobe", els(SurveyPrepFile.encode(prepWith(suggested), 3000.0, 4000.0, 2700.0)).single()["wishName"])
        for (bad in listOf(wish("Wardrobe", born = null), wish("Wardrobe", born = "exist"), wish("wardrobe", born = "vadd"),
                           wish("Wardrobe", born = "something else"), wish("wardrobe"), wish(""), wish(null))) {
            val e = els(SurveyPrepFile.encode(prepWith(bad), 3000.0, 4000.0, 2700.0)).single()
            assertFalse(e.containsKey("wishName"), "${bad.extra}: never sent, so S5 never refuses the record")
            assertEquals(bad.extra["born"], e["born"], "everything else of the mark goes as before")
        }
        // a round trip keeps the name; a record from before the key has none and loads whole
        val back = assertNotNull(SurveyPrepFile.decode(SurveyPrepFile.encode(prepWith(ok), 3000.0, 4000.0, 2700.0)))
        assertEquals("Wardrobe", WishTypes.nameOf(back.prep.surface("front").marks.single().extra))
        val old = wish(null).also { it.extra = mapOf("born" to "wish", "sub" to "wardrobe") }
        val before = assertNotNull(SurveyPrepFile.decode(SurveyPrepFile.encode(prepWith(old), 3000.0, 4000.0, 2700.0)))
        assertTrue(before.problems.isEmpty())
        assertEquals(mapOf("born" to "wish", "sub" to "wardrobe"), before.prep.surface("front").marks.single().extra)
        assertNull(WishTypes.nameOf(before.prep.surface("front").marks.single().extra))
    }

    @Suppress("UNCHECKED_CAST")
    private fun allEls(file: Map<String, Any?>): List<Map<String, Any?>> =
        (file["w"] as Map<String, Map<String, Any?>>).values.flatMap { (it["els"] as? List<Map<String, Any?>>).orEmpty() }

    // S5 QUOTE stage takes a vendor's suggestion since 5ea8ff7 (19 Dec 2026) and refuses the WHOLE room upload (400) for
    // a `wishName` on a mark born neither `wish` nor `vadd`, or for any value that is not one of the 24 full names, null
    // and "" included. The room goes up as SurveyPrepFile writes it (AsIsUpload sends the stored file, a single photo
    // through AsIsPath.photoPrep), so every mark of every surface is walked.
    @Test fun `the upload never carries a wish name on a mark that is neither a wish nor a suggestion, nor an empty or short one`() {
        val absent = Any()
        val borns = listOf(null, "exist", "wish", "vadd", "later", "something else")
        val names = listOf<Any?>("Window grill", "Grill", "window grill", "", null, 7, absent)
        val walls = listOf("front", "right", "left")
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        var n = 0
        for (born in borns) for (name in names) {
            val x = LinkedHashMap<String, Any?>()
            if (born != null) x["born"] = born
            if (name !== absent) x["wishName"] = name
            p.surface(walls[n % walls.size]).marks.add(SurveyPrep.Mark("m$n", "GRL", "XGRL$n", 0.1, 0.3, 0.2, 0.5, x))
            n += 1
        }
        val file = SurveyPrepFile.encode(p, 3000.0, 4000.0, 2700.0)
        val els = allEls(file)
        assertEquals(borns.size * names.size, els.size, "every mark goes up")
        val named = els.filter { it.containsKey("wishName") }
        for (e in named) {
            assertTrue(e["born"] == "wish" || e["born"] == "vadd", "$e: a name only on a wish or a suggestion")
            assertTrue(e["wishName"] in WishTypes.NAMES, "$e: one of the 24 full names, never empty, short or null")
        }
        assertEquals(setOf("wish", "vadd"), named.map { it["born"] }.toSet())
        assertEquals(2, named.size, "the full name, on a wish and on a suggestion, and nowhere else")
        assertTrue(allEls(AsIsPath.photoPrep(file)).none { it.containsKey("wishName") && it["born"] != "wish" && it["born"] != "vadd" })
        // S5's own example of a suggestion, key for key -- the same as a single photo's one surface `photo`
        val q = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        q.surface("front").marks.add(SurveyPrep.Mark("v1", "GRL", "FGRL2", 0.1, 0.3, 0.2, 0.5,
            linkedMapOf<String, Any?>("born" to "vadd", "wishName" to "Window grill", "tied" to Layers.TIE_SURFACE)))
        val example = mapOf<String, Any?>("id" to "v1", "t" to "GRL", "code" to "FGRL2", "x0" to 0.1, "x1" to 0.3, "y0" to 0.2,
            "y1" to 0.5, "born" to "vadd", "wishName" to "Window grill", "tied" to "@surface")
        val up = SurveyPrepFile.encode(q, 3000.0, 4000.0, 2700.0)
        assertEquals(example, els(up).single())
        assertEquals(example, allEls(AsIsPath.photoPrep(up)).single())
    }

    @Test fun `the name leaves for the Survey layer, and a copy of a named wish is the same wish type`() {
        val named = mapOf<String, Any?>("born" to "wish", "wishName" to "Wardrobe", "sub" to "wardrobe", "tied" to "s1")
        assertEquals(named, Layers.stamp(named, Layers.WISH))
        // moved, DESIGN-imagemeter §37: Vendor review is a sized layer -- a suggestion keeps the name and the tie
        assertEquals(mapOf("born" to "vadd", "wishName" to "Wardrobe", "sub" to "wardrobe", "tied" to "s1"), Layers.stamp(named, Layers.VENDOR))
        assertEquals(mapOf("sub" to "wardrobe"), Layers.stamp(named, Layers.SURVEY))
        assertEquals(mapOf("quad" to listOf(1.0), "born" to "wish", "wishName" to "Wardrobe", "sub" to "wardrobe"),
            Layers.stampLike(mapOf("quad" to listOf(1.0)), named), "the name and the kind go with the copy; the tie does not")
        assertEquals(mapOf("born" to "wish"), Layers.stampLike(emptyMap(), mapOf("born" to "wish", "wishName" to "wardrobe")))
        val box = emptyMap<String, Any?>()
        assertSame(box, Layers.stampLike(box, mapOf("wishName" to "Wardrobe")), "a surveyed source leaves the copy as it was")
    }

    // ------------------------------------------------------------------ the + strip and the chip

    // moved, DESIGN-imagemeter §37 (Amit, 18 Dec 2026: "so mark type should be classified by trade and not by layer"):
    // the two rows of 24 and their switch are gone; the 24 are tiles of the ONE list by trade (PlusBarTest pins its
    // order), each offered once -- as a tile of its own, or as today's type it is (PlusBar.MERGED)
    @Test fun `the 24 are offered once each in the one list by trade, as a tile of their own or as today's type's`() {
        val own = SurveyPrep.SURFACES.flatMap { s -> PlusBar.groups(tx, s).flatMap { it.tiles } }.mapNotNull { it.wish }.toSet()
        assertEquals(WishTypes.NAMES.toSet(), own + PlusBar.MERGED.values)
        assertTrue(own.none { it in PlusBar.MERGED.values }, "no duplicate: a merged one is today's tile")
        for (s in SurveyPrep.SURFACES) PlusBar.keys(s).let { k -> assertEquals(k.size, k.toSet().size, s) }
    }

    // moved, DESIGN-imagemeter §37: the strip is the same in every layer; the LAYER says what a new mark is -- a tile of
    // today's type that is a wish type names it in a sized layer only (a Window is a "New window" in the Wish list and
    // in Vendor review, a Window in the survey), and a survey mark never carries a name (stampName)
    @Test fun `the layer, not the tile, says whether today's type is placed as a wish type`() {
        assertEquals("New window", PlusBar.wishFor(null, "W", "front", Layers.sized(Layers.WISH)))
        assertEquals("New window", PlusBar.wishFor(null, "W", "front", Layers.sized(Layers.VENDOR)))
        assertNull(PlusBar.wishFor(null, "W", "front", Layers.sized(Layers.SURVEY)))
        assertNull(PlusBar.wishFor(null, "CRP", "front", true), "Carpentry is no wish type of its own")
        assertEquals("Wardrobe", PlusBar.wishFor("Wardrobe", "CRP", "front", true))
        val survey = wish(null, born = null).also { it.extra = emptyMap() }
        WishTypes.stampName(survey, PlusBar.wishFor("Wardrobe", "CRP", "front", false))
        assertEquals(emptyMap(), survey.extra, "a Wardrobe tile in the survey places a Carpentry mark, unnamed")
    }

    // moved, DESIGN-imagemeter §37: WishTypes.pick is PlusBar.pick, the same rule for every tile
    @Test fun `a tile arms its type and its name, and the same tile again is Select`() {
        assertEquals("CRP" to "Wardrobe", PlusBar.pick("front", "Wardrobe", "sel", null))
        assertEquals("sel" to null, PlusBar.pick("front", "Wardrobe", "CRP", "Wardrobe"))
        assertEquals("CRP" to "Bed", PlusBar.pick("front", "Bed", "CRP", "Wardrobe"))
        assertEquals("CRP" to "Wardrobe", PlusBar.pick("front", "Wardrobe", "CRP", null), "today's Carpentry tile on: the wish arms")
        assertEquals("X" to "Bed", PlusBar.pick("ceil", "Bed", "W", null))
    }

    @Test fun `the chip names the wish armed, with no kind button`() {
        val c = assertNotNull(SurveyPrepPalette.chip(tx, "front", "CRP", WISHES, null, wish = "Wardrobe"))
        assertEquals("Placing Wardrobe · tap the photo · to Wish list", c.text)
        assertEquals(-1, c.kindFrom); assertNull(c.kindLabel)
        val k = assertNotNull(SurveyPrepPalette.chip(tx, "front", "CRP", WISHES, null, sub = "kwall"))
        assertTrue(k.kindFrom >= 0, "today's Carpentry tile keeps its kind button")
        assertEquals("Placing Photo frame · tap the 360 · to Wish list",
            assertNotNull(SurveyPrepPalette.chip(tx, "front", "X", WISHES, null, "360", wish = "Photo frame")).text)
    }

    // ------------------------------------------------------------------ shown, never a literal

    @Test fun `every name and short name is shown from the tables, and reads in English as the name itself`() {
        val tab = Tx::class.java.getDeclaredField("tab").apply { isAccessible = true }
        val cells = (tab.get(Tx.EN) as Array<*>).size
        val probe = Tx::class.java.getDeclaredConstructor(Lang::class.java, Array<String>::class.java).apply { isAccessible = true }
            .newInstance(Lang.EN, Array(cells) { "⟦$it⟧" })
        val cell = Regex("^⟦\\d+⟧$")
        for (n in WishTypes.NAMES) {
            assertTrue(cell.matches(WishTypes.label(probe, n)), "name of $n: ${WishTypes.label(probe, n)}")
            assertTrue(cell.matches(WishTypes.short(probe, n)), "short of $n: ${WishTypes.short(probe, n)}")
            assertEquals(n, WishTypes.label(tx, n))
        }
        assertEquals(24, WishTypes.NAMES.map { WishTypes.label(probe, it) }.toSet().size)
        assertEquals(24, WishTypes.NAMES.map { WishTypes.short(probe, it) }.toSet().size)
        assertEquals(WishTypes.ALL.map { it.short }, WishTypes.NAMES.map { WishTypes.short(tx, it) })
        // the strip's switch between the wish types and today's (§35) went with mark types by trade (DESIGN-imagemeter §37),
        // and its two cells with it: no table names them now
        for (gone in listOf("getSp_plus_wish_types", "getSp_plus_survey_types")) assertTrue(Tx::class.java.methods.none { it.name == gone }, gone)
    }
}

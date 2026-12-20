package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A SINGLE PHOTO WORKS EXACTLY AS ONE FACE OF A 360 SPLIT (Amit, 20 Dec 2026: "Make sure single foto works exactly as each
 * face of 360 split. Its priority build."; before it, 16 Dec: "single picture markable should be no different than the face
 * fotos from 360"; DESIGN-imagemeter §38).
 *
 * A single photo is a survey prep of ONE surface, [SurveyPrep.PHOTO_SURFACE], and everything that is asked of a face is asked
 * of that key. This class puts the SAME marks and readings on a photo and on the front wall of a room, and pins that the mark
 * types, the figures on the photo, the ids, the layers, the measuring walk and the four export files come out the same -- or
 * differ only by the words and the id token the photo is meant to carry ("Photo", `PH` where a face has `FR`, `photo-1` in
 * the file's name). What is the photo's OWN -- its frame, its name, its reference -- stays in [SinglePhotoTest].
 *
 * The last tests read the phone's source, as [CaptureFilingTest] does, for the three places that decide what a room's screen
 * shows of a marked photo: its Export chip, its tile's survey line and the tap that opens its survey prep.
 */
class SinglePhotoParityTest {
    private val nan = Double.NaN
    private val textW = { t: String, size: Double, _: Boolean -> t.length * size * 0.5 }
    private val frozen = RoomFreeze.Freeze(2, true, 3, "2026-12-06T05:00:00.000Z", "pm-x", "", "", "")
    private val quad = listOf(listOf(0.0, 0.5), listOf(1.0, 0.0), listOf(1.0, 1.0), listOf(0.0, 1.0))

    /** A room's face is [SIDE] mm each way; a photo's frame is NOMINAL, [SurveyPrep.photoNominal], at the same figure. */
    private val side = 3000.0
    private val faceRoom = RoomExport.Room("CA", "f4b", "BED · Bedroom", "2026-12-02", side, side, side, frozen, 3, "B", 0)
    private fun photoRoom(n: Int = 1) = RoomExport.Room("CA", "f4b", "BED · Bedroom", "2026-12-02", nan, nan, nan, frozen, 3, "B", n)

    /** A single photo, 8 x 8, its four lines set on the photo's own edge; the room's size is none. */
    private fun edged(): SurveyPrep.Prep {
        val prep = SurveyPrep.freshPhoto(8, 8)
        val r = SurveyPrep.photoRect(8, 8)
        val sf = prep.surface(SurveyPrep.PHOTO_SURFACE)
        sf.lines["bottom"] = arrayOf(doubleArrayOf(r[0] + 10, r[3]), doubleArrayOf(r[2] - 10, r[3]))
        sf.lines["top"] = arrayOf(doubleArrayOf(r[0] + 10, r[1]), doubleArrayOf(r[2] - 10, r[1]))
        sf.lines["left"] = arrayOf(doubleArrayOf(r[0], r[3] - 10), doubleArrayOf(r[0], r[1] + 10))
        sf.lines["right"] = arrayOf(doubleArrayOf(r[2], r[3] - 10), doubleArrayOf(r[2], r[1] + 10))
        for (k in SurveyPrep.SLOTS) sf.set[k] = true
        return prep
    }

    /** The front wall of a room with the SAME four lines as [photo]'s, so its frame is the same 3000 x 3000. */
    private fun faceLike(photo: SurveyPrep.Prep): SurveyPrep.Prep {
        val room = SurveyPrep.fresh(side, side, side)
        val src = photo.surface(SurveyPrep.PHOTO_SURFACE)
        val dst = room.surface("front")
        for (k in SurveyPrep.SLOTS) {
            dst.lines[k] = arrayOf(src.lines.getValue(k)[0].copyOf(), src.lines.getValue(k)[1].copyOf())
            dst.set[k] = true
        }
        return room
    }

    private fun put(p: SurveyPrep.Prep, t: String, code: String, x0: Double, x1: Double, y0: Double, y1: Double, vararg extra: Pair<String, Any?>) {
        p.surface("front").marks.add(SurveyPrep.Mark("id-$code", t, code, x0, x1, y0, y1, linkedMapOf(*extra)))
    }

    private fun answer(id: String, on: String, ans: Any?, note: String) =
        mapOf("id" to id, "on" to on, "ans" to ans, "note" to note, "by" to "vendor-x", "at" to 5)

    /**
     * One of everything a wall's marks come to: a door that was surveyed, a client's wish with the vendor's Agree, a
     * four-corner wish tied to the door with the vendor's Change, a suggestion of the vendor's, and a Note -- and readings
     * for some of their figures, the rest left to be read.
     */
    private fun fill(p: SurveyPrep.Prep) {
        put(p, "D", "FD1", 100.0, 1000.0, 0.0, 2100.0, "locked" to true, "note" to "opens inward, doornote")
        put(p, "X", "FX1", 0.0, 2600.0, 2100.0, 2600.0, "born" to "wish", "life" to "wish", "lifeAt" to "2026-12-06T10:30:00+05:30",
            "lifeAs" to "client", "cat" to "carpentry", "note" to "Full height please, ownwish")
        put(p, "CRP", "FCRP1", 1200.0, 2300.0, 0.0, 750.0, "born" to "wish", "life" to "vrev", "lifeAs" to "staff", "sub" to "kbase",
            "tied" to "id-FD1", "quad" to quad, "act" to "replace", "why" to "swollen, whyreplace", "locked" to true,
            "note" to "undecided, officeonly", "vis" to "office", "later" to mapOf("by" to "v70"))
        put(p, "E", "FE9", 325.0, 375.0, 325.0, 375.0, "born" to "vadd", "life" to "vadd", "lifeAs" to "vendor", "note" to "For the AC, vaddnote")
        put(p, "NOTE", "FNOTE1", 1000.0, 1050.0, 1000.0, 1050.0, "born" to "wish", "note" to "ring twice, notemark")
        p.surface("front").extra = mapOf("lock" to true, "answers" to listOf(
            answer("a1", "id-FX1", "agree", ""),
            answer("a2", "id-FCRP1", "change", "Make it 1100 wide, to leave room for the curtain, ansnote."),
            answer("a5", "id-FE9", "agree", "")))
        p.actual["FD1.w"] = 898.0
        p.actual["FX1.w"] = 2611.0
        p.actual["FCRP1.bottom"] = 1133.0
        p.actual["FCRP1.w"] = 1166.0
        p.actual["FE9.cs"] = 477.0
    }

    /** The photo and the room's front wall, the one filled as the other. */
    private fun pair(): Pair<SurveyPrep.Prep, SurveyPrep.Prep> {
        val photo = edged(); fill(photo)
        val face = faceLike(photo); fill(face)
        return photo to face
    }

    /** The side the prep's room size stands for: a photo has none ([nan]), a room 3000. */
    private fun sideOf(p: SurveyPrep.Prep): Double = if (SurveyPrep.isPhoto(p)) nan else side
    private fun ab(p: SurveyPrep.Prep): (String) -> DoubleArray = { s -> SurveyPrep.sizeOf(s, p, sideOf(p), sideOf(p), sideOf(p)) }

    // ---------------------------------------------------------------------------------- the gates

    @Test fun `a photo's one surface passes every gate that asks whether a surface is a wall`() {
        val s = SurveyPrep.PHOTO_SURFACE
        assertEquals("front", s)
        assertTrue(s in SurveyPrep.SURFACES)
        assertTrue(s in SurfaceOrder.DISPLAY)
        assertTrue(s in SurfaceOrder.WALLS)
        assertFalse(s in SurfaceOrder.PLATES)
        assertTrue(StepRoute.isFace(s))
        assertFalse(StepRoute.isPlan(s))
        assertFalse(SurveyPrep.isPlan(s))
        assertTrue(StepRoute.showStrip(s), "the + strip stands on a photo")
        assertTrue(StepRoute.TAB_ROWS.any { s in it }, "a tab row holds the photo's surface")
        assertEquals("wall", SurveyPrep.kind(s))
        assertEquals("wall", Trades.kindOf(s))
        assertEquals("wall", MarkTypes.kindOf(s))
        assertEquals(s, AsIsPath.ownSurface(AsIsPath.PHOTO), "what the phone keeps a photo's surface as, S5's `photo`")
    }

    @Test fun `the plus strip, the More rows and the wish types are those of any wall`() {
        val photo = PlusBar.blocks(SurveyPrep.PHOTO_SURFACE)
        assertTrue(photo.isNotEmpty(), "the + strip has trades to offer")
        assertEquals(Trades.GENERAL, photo.first().first)
        for (w in SurfaceOrder.WALLS) {
            assertEquals(PlusBar.blocks(w), photo, "the + strip of $w")
            assertEquals(Trades.moreRows(w), Trades.moreRows(SurveyPrep.PHOTO_SURFACE), "the More rows of $w")
            assertEquals(SurveyPrep.types(w).map { it.letter }, SurveyPrep.types(SurveyPrep.PHOTO_SURFACE).map { it.letter }, "the mark types of $w")
            for (t in SurveyPrep.types(w)) {
                assertEquals(MarkTypes.canGo(t.letter, w), MarkTypes.canGo(t.letter, SurveyPrep.PHOTO_SURFACE), "${t.letter} on $w")
            }
            for (name in WishTypes.NAMES) {
                val t = WishTypes.typeOn(name, w)
                assertEquals(t, WishTypes.typeOn(name, SurveyPrep.PHOTO_SURFACE), "the type of a $name on $w")
                assertEquals(WishTypes.subOn(name, t, w), WishTypes.subOn(name, t, SurveyPrep.PHOTO_SURFACE), "the kind of a $name on $w")
            }
        }
    }

    // ---------------------------------------------------------------------------------- ids and layers

    @Test fun `a photo's marks are numbered as a face's are, with PH where a face has FR`() {
        val (photo, face) = pair()
        val ids = MarkIds.of(photo, "B", 1)
        assertEquals(4, ids.size, "the four marks that take an id; a Note takes none")
        assertFalse("id-FNOTE1" in ids)
        assertEquals(ids.size, ids.values.toSet().size, "every id is its own")
        assertEquals(MarkIds.of(face, "B").mapValues { it.value.replace("-FR-1", "-PH-1") }, ids)
        assertEquals("DOOR-1-B-PH-1", ids["id-FD1"], "a surveyed thing")
        assertEquals("OTHER-1-B-PH-1", ids["id-FX1"], "a wish")
        assertEquals("B-PH-1", MarkIds.faceOf(photo, "B", SurveyPrep.PHOTO_SURFACE))
        assertEquals("B-PH-3", MarkIds.faceOf(photo, "B", SurveyPrep.PHOTO_SURFACE, 3), "the room's third photo")
        assertEquals("B-FR-1", MarkIds.faceOf(face, "B", "front", 3), "a face is no photo, whatever number it is given")
    }

    @Test fun `the layer chip counts and filters a photo's marks as a face's`() {
        val (photo, face) = pair()
        val counts = Layers.counts(photo, SurveyPrep.PHOTO_SURFACE)
        assertEquals(Layers.counts(face, "front"), counts)
        assertTrue(counts.values.any { it > 0 }, "there is something to count")
        for (v in Layers.LAYERS) {
            val mine = Layers.shown(photo, v).surface(SurveyPrep.PHOTO_SURFACE).marks.map { it.id }
            assertEquals(Layers.shown(face, v).surface("front").marks.map { it.id }, mine, "the $v layer")
        }
        assertTrue(Layers.shown(photo, Layers.SURVEY).surface(SurveyPrep.PHOTO_SURFACE).marks.size
            < photo.surface(SurveyPrep.PHOTO_SURFACE).marks.size, "a layer hides the marks that are not its own")
        assertEquals("Photo", Layers.surfaceName(Tx.EN, photo, SurveyPrep.PHOTO_SURFACE))
        assertEquals("Front wall", Layers.surfaceName(Tx.EN, face, "front"))
    }

    // ---------------------------------------------------------------------------------- figures on the photo

    /** What the photo shows of each mark: code, text, look, flag, read, typing, wish, box, vendor -- per figure. */
    private fun figures(p: SurveyPrep.Prep, pick: Pick.State, inch: Boolean = false): List<Pair<String, List<List<Any?>>>> {
        val z = ab(p)(SurveyPrep.PHOTO_SURFACE)
        // `scaled` is stated, so a nominal photo is held to the same account of a wrong reading as a face
        return PhotoFigures.onFace(Tx.EN, p, SurveyPrep.PHOTO_SURFACE, z[0], z[1], pick, inch = inch, scaled = true).map { (m, figs) ->
            m.code to figs.map { listOf(it.code, it.text, it.look, it.check, it.measured, it.typing, it.wish, it.box, it.vendor) }
        }
    }

    @Test fun `the figures on a photo are those of a face, picked or not, gold or not, in inches or in mm`() {
        val (photo, face) = pair()
        val picks = listOf(
            "saved" to PhotoFigures.SAVED_PICK,
            "a door picked" to Pick.State(picked = "id-FD1"),
            "a door's width gold" to Pick.State(picked = "id-FD1", gold = "FD1.w"),
            "a four-corner wish picked" to Pick.State(picked = "id-FCRP1"),
            "a wish picked" to Pick.State(picked = "id-FX1"))
        for ((label, pick) in picks) {
            for (inch in listOf(false, true)) {
                assertEquals(figures(face, pick, inch), figures(photo, pick, inch), "$label, inch=$inch")
            }
        }
        val onPhoto = figures(photo, PhotoFigures.SAVED_PICK)
        val saved = onPhoto.flatMap { it.second }.map { it[1] }
        assertTrue(saved.containsAll(listOf("898", "2611", "1133")), "the readings are on the photo: $saved")
        assertFalse("FNOTE1" in onPhoto.map { it.first }, "a Note carries none: $onPhoto")
        assertTrue(onPhoto.map { it.first }.containsAll(listOf("FD1", "FX1", "FCRP1")), "a door, a wish and a four-corner wish are drawn: $onPhoto")
        assertTrue(figures(photo, Pick.State(picked = "id-FCRP1")).first { it.first == "FCRP1" }.second.any { it[7] == true },
            "a four-corner mark gets its box on every side, a photo's too")
    }

    // ---------------------------------------------------------------------------------- measuring

    /** Every answer the measuring walk and ✓ Save's list give about [p]'s one surface. */
    private fun walk(p: SurveyPrep.Prep): List<Any?> {
        val z = ab(p)(SurveyPrep.PHOTO_SURFACE)
        val stops = MeasureWalk.stops(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1])
        val count = MeasureWalk.count(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1])
        val marks = p.surface(SurveyPrep.PHOTO_SURFACE).marks
        return listOf(stops, count.read, count.total, count.left, count.done,
            MeasureWalk.next(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1], null),
            MeasureWalk.next(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1], stops.firstOrNull()),
            MeasureWalk.previous(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1], stops.lastOrNull()),
            stops.map { MeasureWalk.left(p, SurveyPrep.PHOTO_SURFACE, z[0], z[1], it) },
            MeasureWalk.missing(p, null, ab(p)).map { listOf(it.s, it.id, it.code, it.keys, it.size) },
            marks.map { MeasureFlow.firstOpen(p, it.id, null, ab(p)) },
            marks.map { MeasureFlow.takes(p, it.code, null, ab(p)) },
            MeasureFlow.canRead(null))
    }

    @Test fun `the measuring walk and the Save list answer for a photo as for a face`() {
        val (photo, face) = pair()
        assertEquals(walk(face), walk(photo))
        val z = ab(photo)(SurveyPrep.PHOTO_SURFACE)
        assertEquals(listOf(3000.0, 3000.0), z.toList(), "a photo with four lines set has a frame, though no room size")
        assertTrue(MeasureWalk.stops(photo, SurveyPrep.PHOTO_SURFACE, z[0], z[1]).isNotEmpty(), "the walk has stops")
        val count = MeasureWalk.count(photo, SurveyPrep.PHOTO_SURFACE, z[0], z[1])
        assertTrue(count.read > 0 && count.left > 0, "some read, some left: ${count.read} of ${count.total}")
        val missing = MeasureWalk.missing(photo, null, ab(photo))
        assertTrue(missing.isNotEmpty(), "✓ Save names what is not yet read")
        assertTrue(missing.all { it.s == SurveyPrep.PHOTO_SURFACE }, "and only on the photo's one surface, no room size among them")
    }

    // ---------------------------------------------------------------------------------- the export

    private fun made(doc: String, p: SurveyPrep.Prep, room: RoomExport.Room) = RoomExport.file(doc, p, room, listOf(SurveyPrep.PHOTO_SURFACE), null, textW)
    private fun read(pg: RoomExport.Page): String = pg.runs.sortedWith(compareBy<RoomExport.Run>({ it.y }, { it.x })).joinToString(" ") { it.s }
    private fun text(m: RoomExport.Made): String = m.pages.joinToString(" ") { read(it) }
    private fun slot(pg: RoomExport.Page): List<Any>? = pg.photo?.let { listOf(it.surface, it.x, it.y, it.w, it.h) }

    /** The room's page as the photo's, in the words and the id token the photo carries: "Photo" for "Front wall" and its size. */
    private fun asPhoto(t: String): String = t
        .replace("B-FR-1 · Front wall · 3000 × 3000 mm", "B-PH-1 · Photo")
        .replace("Front wall 3000 3000", "Photo")
        .replace("Front wall", "Photo")
        .replace("-FR-", "-PH-")

    /** The ids a page names, an id cut after its hyphen onto the next line put whole again. */
    private fun idsIn(pg: RoomExport.Page): List<String> =
        Regex("""[A-Z]+(?:-[A-Z]+)*-\d+-B-(?:FR|PH)-\d+""").findAll(read(pg).replace("- ", "-")).map { it.value }.toList()

    @Test fun `the mark, wish list and vendor review files of a photo are a face's, named for the photo`() {
        val (photo, face) = pair()
        for (doc in listOf(RoomExport.MARK, RoomExport.CLIENT, RoomExport.VENDOR)) {
            val p = made(doc, photo, photoRoom())
            val r = made(doc, face, faceRoom)
            assertTrue(p.pages.isNotEmpty(), "$doc has a page")
            assertEquals(r.pages.map { it.tag }, p.pages.map { it.tag }, "$doc: the pages")
            assertEquals(r.pages.map { asPhoto(read(it)) }, p.pages.map { read(it) }, "$doc: what they say")
            // a face's two size cells (a x b) are blank for a photo squared without a measure -- no file prints a figure
            // nobody read ([RoomExport.measured]) -- so a page may hold those two runs fewer, and no other run is missing
            val gap = r.pages.indices.map { r.pages[it].runs.size - p.pages[it].runs.size }
            assertTrue(gap.all { it in 0..2 }, "$doc: the runs on each page, but for a size nobody measured: $gap")
            assertEquals(r.pages.map { it.rules.size }, p.pages.map { it.rules.size }, "$doc: the rules on each")
            assertEquals(r.pages.map { slot(it) }, p.pages.map { slot(it) }, "$doc: where the photo goes")
            assertTrue(text(p).contains("B-PH-1 · Photo"), "$doc names the photo, as a face's names the face")
            assertFalse(text(p).contains("-FR-"), "$doc: no wall's token on a photo")
            assertFalse(text(p).contains("NaN"), "$doc: a photo has no room size to print")
            assertTrue(p.pages.flatMap { idsIn(it) }.isNotEmpty(), "$doc names marks")
            assertTrue(p.pages.flatMap { idsIn(it) }.all { it.endsWith("-B-PH-1") }, "$doc: every id is the photo's")
        }
    }

    @Test fun `the scope of estimate lists a photo's marks as it lists a face's`() {
        val (photo, face) = pair()
        val p = made(RoomExport.ESTIMATE, photo, photoRoom())
        val r = made(RoomExport.ESTIMATE, face, faceRoom)
        assertEquals(r.pages.map { it.tag }, p.pages.map { it.tag })
        val inRoom = idsIn(r.pages.first { it.tag == RoomExport.SCOPE }).map { it.replace("-FR-", "-PH-") }
        assertTrue(inRoom.containsAll(listOf("OTHER-1-B-PH-1", "DOOR-1-B-PH-1")), "the wish and the thing it is tied to are named: $inRoom")
        assertEquals(inRoom, idsIn(p.pages.first { it.tag == RoomExport.SCOPE }))
        assertEquals(asPhoto(read(r.pages.first { it.tag == "front" })), read(p.pages.first { it.tag == "front" }))
        assertFalse(text(p).contains("NaN"))
        assertFalse(text(p).contains("-FR-"))
    }

    @Test fun `the export sheet offers a photo's one surface for every file, as it offers a face`() {
        val (photo, face) = pair()
        for (doc in RoomExport.DOCS) {
            assertEquals(listOf(SurveyPrep.PHOTO_SURFACE), RoomExport.byDefault(doc, photo, null, nan, nan, nan), doc)
            assertEquals(RoomExport.byDefault(doc, face, null, side, side, side), RoomExport.byDefault(doc, photo, null, nan, nan, nan), doc)
            assertEquals(RoomExport.trades(doc, face), RoomExport.trades(doc, photo), "the trades of $doc")
            assertEquals(RoomExport.counts(doc, face, null)["front"], RoomExport.counts(doc, photo, null)["front"], "the rows of $doc")
        }
        assertEquals(RoomExport.allOf(face, frozen, 3, null, side, side, side), RoomExport.allOf(photo, frozen, 3, null, nan, nan, nan), "what All writes")
        assertEquals(listOf(SurveyPrep.PHOTO_SURFACE), RoomExport.surfacesOf(photo))
        assertEquals(SurfaceOrder.DISPLAY, RoomExport.surfacesOf(face))
        assertTrue(RoomExport.isSet(photo, SurveyPrep.PHOTO_SURFACE, nan, nan, nan))
        assertTrue(RoomExport.leftOut(photo, nan, nan, nan).isEmpty(), "nothing of a photo is left out")
    }

    @Test fun `a photo's files are named for the photo, so no two of a room's files share a name`() {
        val docs = mapOf(
            RoomExport.MARK to "mark", RoomExport.CLIENT to "wish-list_E3",
            RoomExport.VENDOR to "vendor-review_R2", RoomExport.ESTIMATE to "estimate-scope_E3")
        for ((doc, tail) in docs) {
            assertEquals("CA_BED_f4b_photo-1_$tail", RoomExport.name(doc, photoRoom(1), null), doc)
            assertEquals("CA_BED_f4b_photo-2_$tail", RoomExport.name(doc, photoRoom(2), null), doc)
            assertEquals("CA_BED_f4b_$tail", RoomExport.name(doc, faceRoom, null), "a 360's file keeps its name")
        }
        // a trade's file: the trade stands where it stands for a face; the photo's number is before it
        assertEquals("CA_BED_f4b_photo-1_mark_carpentry", RoomExport.name(RoomExport.MARK, photoRoom(), "carpentry"))
        assertEquals("CA_BED_f4b_mark_carpentry", RoomExport.name(RoomExport.MARK, faceRoom, "carpentry"))
        val names = RoomExport.DOCS.flatMap { d -> listOf(faceRoom, photoRoom(1), photoRoom(2)).map { RoomExport.name(d, it, null) } }
        assertEquals(names.size, names.toSet().size, "a room's 360 and its photos never write over one another")
        // a saved picture of the photo's page: the file's name and the page's tag
        val m = made(RoomExport.MARK, edged().also { fill(it) }, photoRoom())
        assertEquals("CA_BED_f4b_photo-1_mark_front", RoomExport.pictureName(m, m.pages.first()))
    }

    // ---------------------------------------------------------------------------------- the phone's screens, read

    private fun app(name: String): String {
        val f = File("../app/src/main/kotlin/com/malletcrafts/interiorestimate/$name")
        assertTrue(f.isFile, "the app's $name is beside :pano (${f.absolutePath})")
        return f.readText().replace(Regex("\\s+"), " ")
    }

    @Test fun `the room screen opens a marked photo's survey prep, shows its line and offers its export as a 360's`() {
        val main = app("MainActivity.kt")
        // a photo that has its file here and is not filed to a work is a marked photo
        assertTrue(main.contains("private fun photoMarks(c: CaptureStore.Capture): Boolean ="))
        assertTrue(main.contains("kind == AsIsPath.KIND_PHOTO && !Album.isWork(work) && File(panoPath).exists()"))
        // the tile's tap and the capture screen's survey row open the survey prep for it
        assertTrue(main.contains("if (c.kind == \"360\" || photoMarks(c)) openSurveyFor(c.deviceId)"))
        assertTrue(main.contains("if (cap.kind == \"360\" || photoMarks(cap)) ({ openSurveyFor(cap.deviceId) }) else null"))
        // its tile's survey line
        assertTrue(main.contains("queue.filter { it.room == roomName && (it.kind == \"360\" || photoMarks(it)) }"),
            "a marked photo's tile gets its survey line")
        val line = main.substringAfter("private fun surveyLine(context: android.content.Context, tx: Tx, c: CaptureStore.Capture): String {")
            .substringBefore("if (c.kind != \"360\") return \"\"")
        assertTrue(line.contains("if (c.kind == AsIsPath.KIND_PHOTO) {") && line.contains("if (!photoMarks(c)) return \"\""))
        assertTrue(line.contains("tx.app_photo_not_done_yet_tap") && line.contains("tx.app_photo_x_marks_x_read("),
            "the words are the photo's own screen's row's (§35 choice 6)")
        // the room's Export chip: a room with only photos has one, and a 360 outranks a photo
        assertTrue(main.contains("(it.kind == \"360\" || photoMarks(it)) }.maxWithOrNull(compareBy({ it.kind == \"360\" }, { it.createdAt }))"),
            "the Export chip's capture: a 360 first, else the newest marked photo")
    }

    @Test fun `a room's tile shows a photo's survey line and drops the hint it no longer needs`() {
        val screens = app("CaptureScreens.kt")
        assertTrue(screens.contains("if (c.survey.isNotBlank()) { Text(c.survey,"), "the line is drawn under a photo's caption")
        assertTrue(screens.contains("if (c.sku.isBlank() && c.survey.isBlank()) tx.app_tap_say_what_wall else \"\""),
            "a marked photo is not told to say what its wall needs")
        assertTrue(screens.contains("Text(c.survey.ifBlank { tx.app_tap_bound_square_mark },"), "a 360's own line is unchanged")
    }

    // ------------------------------------------------ the gallery upload of SEVERAL photos at once (DESIGN-imagemeter §39)

    /** The phone's `ingest`, whitespace collapsed: from its signature to the 360's gallery launcher that follows it. */
    private fun ingestBody(): String {
        val main = app("MainActivity.kt")
        return main.substring(main.indexOf("fun ingest("), main.indexOf("val picker = rememberLauncherForActivityResult("))
    }

    @Test fun `the gallery upload of photos stands beside the 360's, needs no room size and takes several at once`() {
        val tree = app("TreeShell.kt")
        val sheet = tree.substring(tree.indexOf("fun CaptureSheet("), tree.indexOf("fun WorkSheet("))
        // the two uploads are ONE row: the 360's (it waits for the room's size) and the photos' (a photo has no size to wait for)
        val beside = sheet.substringAfter("onClick = onPick,").substringBefore("onClick = onPickPhoto,")
        assertTrue(beside.contains("tx.app_pick_360_gallery"), "the 360's button is the one the photos' stands beside")
        assertFalse(beside.contains("Row(") || beside.contains("Column("), "nothing between them: the same row")
        assertTrue(sheet.contains("OutlinedButton( onClick = onPick, enabled = !busy && sizesOk && !noWork,"), "the 360 still waits for its size")
        assertTrue(sheet.contains("OutlinedButton( onClick = onPickPhoto, enabled = !busy && !noWork,"), "a photo never waits for one")
        assertTrue(sheet.contains("{ Text(tx.app_pick_photos_gallery, textAlign = TextAlign.Center) }"))
        // the old single "Gallery" under "A SINGLE PHOTO" was the same route: one gallery path for photos, not two
        assertFalse(sheet.contains("tx.common_gallery"))
        assertEquals(1, Regex("onClick = onPickPhoto").findAll(sheet).count())
        assertTrue(sheet.contains("Button(onClick = onTakePhoto, enabled = !busy && !noWork, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text(tx.common_camera) }"),
            "the camera stays, full width")
        // the launcher takes several; a 360 is one panorama, so its launcher stays single; the camera files one photo
        val main = app("MainActivity.kt")
        assertTrue(main.contains("val photoPicker = rememberLauncherForActivityResult( ActivityResultContracts.PickMultipleVisualMedia() ) { uris: List<Uri> -> if (uris.isNotEmpty()) ingest(uris.first(), kind = \"Photo\", rest = uris.drop(1)) }"))
        assertTrue(main.contains("val picker = rememberLauncherForActivityResult( ActivityResultContracts.PickVisualMedia() ) { uri: Uri? -> if (uri != null) ingest(uri) }"))
        assertTrue(main.contains("onPickPhoto = { showCaptureSheet = false photoPicker.launch(PickVisualMediaRequest( ActivityResultContracts.PickVisualMedia.ImageOnly)) }"))
        assertTrue(main.contains("shotUri?.let { ingest(it, kind = \"Photo\") }"))
    }

    @Test fun `photos picked together are filed one after another in the order picked, each as one photo alone is`() {
        val ingest = ingestBody()
        assertTrue(ingest.contains("fun ingest(uri: Uri, kind: String = \"360\", rest: List<Uri> = emptyList()) {"))
        // ONE pass in ONE coroutine: each photo its own device id, its own decode, its own row and its own album op
        assertTrue(ingest.contains("(listOf(uri) + rest).map { shot -> val id = Handover.mintDeviceId( ByteArray(6).also { SecureRandom().nextBytes(it) }) val (result, pano) = FaceWriter.single( context = context, source = shot, deviceId = id,"))
        assertFalse(ingest.substringAfter("val outcome = runCatching {").substringBefore("if (kind != \"Photo\") {").contains("mintDeviceId"),
            "no id is minted before the branch: the batch would share it")
        assertEquals(2, Regex("Handover.mintDeviceId\\(").findAll(ingest).count(), "one for the 360, one for each photo")
        assertTrue(ingest.contains("if (kind != \"Photo\") { val id = Handover.mintDeviceId("), "the 360's branch mints its own, as it did")
        assertTrue(ingest.contains("val shotAt = System.currentTimeMillis() store.insert(CaptureStore.Capture("), "each row's own time, after its own encode")
        assertTrue(ingest.contains("createdAt = shotAt, state = \"LOCAL\","))
        assertTrue(ingest.contains("val op = AlbumWrite.single(id, workNow, r, shotAt)"), "each photo its own album op")
        // the room's photo numbers count by when each was filed, so the order of the pick is the order of photo-1, photo-2 ...
        assertTrue(app("MainActivity.kt").contains(".sortedBy { it.createdAt }.indexOfFirst { it.deviceId == row.deviceId } + 1"))
        // a failure stops the batch there (the photos before it stay filed), through the one failure line there already was
        assertTrue(ingest.contains(".onFailure { e -> lastResult = { tx -> tx.app_msg_could_not_split_x(why = FaceNote.line(tx, e)) } }"))
    }

    @Test fun `the banner says how many photos went in and where, and one photo keeps its own words`() {
        assertTrue(ingestBody().contains("val path = filed.last().relativePath val n = filed.size lastResult = { tx -> if (n == 1) tx.app_msg_photo_filed_x(path) else tx.app_msg_photos_filed_x(n = n.toString(), v = path) }"))
        assertEquals("Photo filed in CA/BED/Bedroom", Tx.EN.app_msg_photo_filed_x("CA/BED/Bedroom"))
        assertEquals("3 photos filed in CA/BED/Bedroom", Tx.EN.app_msg_photos_filed_x(n = "3", v = "CA/BED/Bedroom"))
        assertEquals("Pick photos from the gallery", Tx.EN.app_pick_photos_gallery)
        assertEquals("Pick a 360 from the gallery", Tx.EN.app_pick_360_gallery)
    }
}

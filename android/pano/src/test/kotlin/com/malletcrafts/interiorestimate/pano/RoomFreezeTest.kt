package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * A ROOM'S FREEZE AND ITS NUMBERED REVISIONS (port 63 slice L1; Amit, 6 Dec 2026: "Yes, numbered revisions"): what S5
 * answers is read as its contract writes it (`mcft-interior-estimate` `docs/layers-revisions.md`), every refusal it
 * names comes to one plain sentence and never to a lost room, and the changes of an OPEN revision -- for which S5 has
 * no route -- are worked out on the phone by S5's own rule of what a change is.
 */
class RoomFreezeTest {

    private val tx = Tx.EN

    private fun freeze(n: Int, frozen: Boolean, e: Int = n, reason: String = "") = mapOf<String, Any?>(
        "revision" to n, "frozen" to frozen, "estimate" to e, "frozen_at" to "2026-12-04T10:50:00.000Z", "frozen_by" to "staff@example.invalid",
        "unfrozen_at" to if (frozen) "" else "2026-12-05T04:00:00.000Z", "unfrozen_by" to if (frozen) "" else "pm@example.invalid", "reason" to reason)

    // ------------------------------------------------------------------ the freeze object

    @Test fun `a room without a freeze, or with revision 0, was never frozen`() {
        assertSame(RoomFreeze.NONE, RoomFreeze.parse(null))
        assertSame(RoomFreeze.NONE, RoomFreeze.parse(mapOf("revision" to 0, "frozen" to false)))
        assertSame(RoomFreeze.NONE, RoomFreeze.parse("odd"))
        assertNull(RoomFreeze.freezeIn(mapOf("ok" to true)), "an answer without the key says nothing about the room")
        assertNull(RoomFreeze.freezeIn(null))
        assertSame(RoomFreeze.NONE, RoomFreeze.freezeIn(mapOf("freeze" to null)))
        assertFalse(RoomFreeze.NONE.ever)
        assertEquals(1, RoomFreeze.NONE.current)
        assertEquals(0, RoomFreeze.NONE.base)
    }

    @Test fun `the three states are read with the revision the next write sends as its base`() {
        val f = RoomFreeze.parse(freeze(1, true, e = 2))
        assertTrue(f.frozen); assertEquals(1, f.revision); assertEquals(1, f.current); assertEquals(1, f.base); assertEquals(2, f.estimate)
        val o = RoomFreeze.parse(freeze(1, false, e = 2, reason = "client moved the wardrobe"))
        assertFalse(o.frozen); assertEquals(2, o.current); assertEquals(1, o.base)
        assertEquals("client moved the wardrobe", o.reason)
        assertEquals("Not frozen", RoomFreeze.state(tx, RoomFreeze.NONE))
        assertEquals("Frozen · R1", RoomFreeze.state(tx, f))
        assertEquals("Open · R2", RoomFreeze.state(tx, o))
        assertEquals("Freeze", RoomFreeze.cell(tx, RoomFreeze.NONE))
        assertEquals("Frozen R1", RoomFreeze.cell(tx, f))
        assertEquals("Freeze R2", RoomFreeze.cell(tx, o))
        assertEquals("in E2", RoomFreeze.inEstimate(tx, f))
        assertEquals("in E2", RoomFreeze.inEstimate(tx, o), "a reopened room is still in the estimate its Freeze made")
        assertNull(RoomFreeze.inEstimate(tx, RoomFreeze.NONE))
        assertEquals("Estimate E2", RoomFreeze.estimate(tx, 2))
        assertNull(RoomFreeze.estimate(tx, 0))
    }

    @Test fun `the phone keeps the freeze as S5 wrote it`() {
        val m = freeze(2, false, e = 3, reason = "r")
        val back = RoomFreeze.parse(RoomFreeze.parse(m).toMap())
        assertEquals(m, back.toMap())
        assertEquals(listOf("revision", "frozen", "estimate", "frozen_at", "frozen_by", "unfrozen_at", "unfrozen_by", "reason"), back.toMap().keys.toList())
    }

    @Test fun `S5's moment is shown in India's time and an unreadable one as it came`() {
        assertEquals("4 Dec 2026, 16:20", RoomFreeze.at("2026-12-04T10:50:00.000Z"))
        assertEquals("1 Jan 2027, 00:15", RoomFreeze.at("2026-12-31T18:45:00Z"))
        assertEquals("yesterday", RoomFreeze.at("yesterday"))
        assertEquals("", RoomFreeze.at(""))
    }

    // ------------------------------------------------------------------ the reason

    @Test fun `the reason is folded to one line as S5 folds it, and is needed`() {
        assertEquals("client moved the wardrobe to the other wall", RoomFreeze.reason("  client moved the wardrobe \r\n\n to the other wall  "))
        assertNull(RoomFreeze.reasonError(tx, "client changed the loft"))
        assertEquals("Write why — a reason is needed", RoomFreeze.reasonError(tx, ""))
        assertEquals("Write why — a reason is needed", RoomFreeze.reasonError(tx, " \n \r\n "))
        assertEquals("Write why — a reason is needed", RoomFreeze.reasonError(tx, "a\u0007b"), "S5 refuses a control character and never tidies")
        assertNull(RoomFreeze.reasonError(tx, "x".repeat(500)))
        assertEquals("The reason is too long — 500 characters at most", RoomFreeze.reasonError(tx, "x".repeat(501)))
    }

    // ------------------------------------------------------------------ Freeze and Unfreeze answered

    @Test fun `a Freeze that S5 made says the revision and the estimate, and how many wishes went in unanswered`() {
        val ok = RoomFreeze.afterFreeze(200, mapOf("ok" to true, "written" to true, "freeze" to freeze(1, true, e = 2),
            "counts" to mapOf("wish" to 5, "vendor" to 1, "answers" to 5, "unanswered" to 0)))
        assertTrue(ok.ok); assertEquals(1, ok.freeze?.revision)
        assertEquals("Frozen · R1 · Estimate E2", ok.say(tx))
        val un = RoomFreeze.afterFreeze(200, mapOf("ok" to true, "freeze" to freeze(2, true, e = 3), "counts" to mapOf("wish" to 5, "unanswered" to 2)))
        assertEquals("Frozen · R2 · Estimate E3 · without a vendor answer: 2", un.say(tx))
        val odd = RoomFreeze.afterFreeze(200, mapOf("ok" to true))
        assertFalse(odd.ok, "a 200 that names no freeze froze nothing the phone can show")
    }

    @Test fun `an Unfreeze that S5 made opens the next revision`() {
        val o = RoomFreeze.afterUnfreeze(200, mapOf("ok" to true, "written" to true, "freeze" to freeze(1, false, e = 2, reason = "r")))
        assertTrue(o.ok); assertFalse(o.freeze!!.frozen)
        assertEquals("R2 is open — what changes is tagged on the photo", o.say(tx))
    }

    @Test fun `every refusal the contract names comes to one plain sentence and carries the state S5 gave`() {
        val pm = RoomFreeze.afterUnfreeze(403, mapOf("error" to "Only the Project Manager unfreezes a room", "album_role" to "editor", "pm" to "PM"))
        assertFalse(pm.ok)
        assertEquals("Only the Project Manager unfreezes a room — S5 refused this sign-in", pm.say(tx))
        val staff = RoomFreeze.afterFreeze(403, mapOf("error" to "Only MCFT staff freeze a room"))
        assertEquals("S5 refused: Only MCFT staff freeze a room", staff.say(tx))
        val bad = RoomFreeze.afterUnfreeze(400, mapOf("error" to "A reason is needed"))
        assertEquals("S5 refused: A reason is needed", bad.say(tx))
        val out = RoomFreeze.afterFreeze(401, mapOf("error" to "Sign in"))
        assertTrue(out.signIn); assertEquals("Sign in first — menu → Server.", out.say(tx))
        assertEquals("Save the room first — S5 freezes what it holds", RoomFreeze.afterFreeze(404, mapOf("error" to "This room has never been uploaded")).say(tx))
        val moved = RoomFreeze.afterFreeze(409, mapOf("error" to "The room is already frozen as R1", "freeze" to freeze(1, true)))
        assertFalse(moved.ok)
        assertEquals(1, moved.freeze?.revision, "what S5 holds now is taken")
        assertTrue(moved.freeze!!.frozen)
        assertEquals("The room changed on S5 meanwhile — its state was read again. Look, then try again.", moved.say(tx))
        val again = RoomFreeze.afterFreeze(503, mapOf("error" to "The room was frozen or unfrozen meanwhile; nothing saved — send it again"))
        assertEquals("S5 saved nothing — send it again", again.say(tx))
        val half = RoomFreeze.afterFreeze(503, mapOf("error" to "The room is frozen as R1, but its marks are not on record yet — send the Freeze again", "freeze" to freeze(1, true)))
        assertEquals(1, half.freeze?.revision)
        assertEquals("S5 could not be read — check the network and try again", RoomFreeze.afterFreeze(502, null).say(tx))
        assertEquals("S5 refused: too large", RoomFreeze.afterFreeze(413, mapOf("error" to " too large ")).say(tx))
        assertEquals("Freeze and Unfreeze need the network — nothing is queued. Try again when the phone is online.", RoomFreeze.NO_NETWORK(tx))
        assertEquals("S5 saved nothing — send it again", RoomFreeze.notRead(503, mapOf("error" to "R1's marks are not on record yet")).invoke(tx))
    }

    // ------------------------------------------------------------------ a frozen room refusing an upload

    @Test fun `a frozen room's refusal of an upload is told from every other 409`() {
        val f = freeze(1, true)
        fun what(body: Map<String, Any?>) = RoomFreeze.frozenRefusal(409, body)?.what
        assertEquals(RoomFreeze.Refusal.What.CHANGED, what(mapOf("error" to "e", "frozen" to true, "freeze" to f,
            "changed" to listOf(mapOf("surface" to "front", "list" to "els", "id" to "w1", "code" to "FW2", "what" to "changed")), "changed_count" to 1)))
        assertEquals(RoomFreeze.Refusal.What.OTHER_CAPTURE, what(mapOf("error" to "e", "frozen" to true, "freeze" to f, "capture" to "a", "frozen_capture" to "b")))
        assertEquals(RoomFreeze.Refusal.What.PHOTOS, what(mapOf("error" to "e", "frozen" to true, "freeze" to f, "images" to listOf("front"))))
        assertEquals(RoomFreeze.Refusal.What.FIGURES, what(mapOf("error" to "e", "frozen" to true, "freeze" to f, "frozen_keys" to listOf("FW2.w"), "frozen_count" to 1)))
        assertEquals(RoomFreeze.Refusal.What.PLAIN, what(mapOf("error" to "e", "frozen" to true, "freeze" to f)))
        val r = RoomFreeze.frozenRefusal(409, mapOf("error" to "The room is frozen as R1", "frozen" to true, "freeze" to f))!!
        assertEquals("The room is frozen as R1", r.error)
        assertTrue(r.freeze.frozen); assertEquals(1, r.freeze.revision)
        assertNull(RoomFreeze.frozenRefusal(409, mapOf("error" to "Someone else saved this room", "stored" to mapOf("x" to 1))), "the old 409 keeps its own handling")
        assertNull(RoomFreeze.frozenRefusal(200, mapOf("frozen" to true)))
        assertNull(RoomFreeze.frozenRefusal(409, null))
    }

    // ------------------------------------------------------------------ the project, the revisions

    @Test fun `the project's rooms carry their freeze and the project its latest estimate`() {
        val p = RoomFreeze.project(mapOf("project" to "P", "estimate" to 2, "rooms" to listOf(
            mapOf("room" to "Bedroom", "freeze" to freeze(1, true, e = 2)),
            mapOf("room" to "Kitchen", "freeze" to freeze(1, false, e = 1, reason = "r")),
            mapOf("room" to "Hall"), mapOf("room" to "Bath", "freeze" to mapOf("revision" to 0, "frozen" to false)))))
        assertEquals(2, p.estimate)
        assertEquals(setOf("Bedroom", "Kitchen"), p.rooms.keys)
        assertEquals("Frozen · R1", RoomFreeze.state(tx, p.rooms.getValue("Bedroom")))
        assertEquals("Open · R2", RoomFreeze.state(tx, p.rooms.getValue("Kitchen")))
        assertEquals(0, RoomFreeze.project(null).estimate)
    }

    @Test fun `the revisions are read newest first, each with what it counted, and an unkept one counts nothing`() {
        val body = mapOf<String, Any?>("project" to "P", "room" to "Bedroom", "freeze" to freeze(2, true, e = 3), "revisions" to listOf(
            freeze(2, true, e = 3) + mapOf("capture" to "c1", "counts" to mapOf("wish" to 5, "vendor" to 1, "answers" to 3, "unanswered" to 2)),
            freeze(1, false, e = 2, reason = "client moved the wardrobe") + mapOf("capture" to "c1", "counts" to mapOf("wish" to 4, "vendor" to 0, "answers" to 4, "unanswered" to 0)),
            freeze(1, false) + mapOf("revision" to 0)),
            "estimates" to listOf(mapOf("estimate" to 3, "made_at" to "2026-12-06T05:30:00Z", "made_by" to "staff@example.invalid", "room" to "Bedroom", "revision" to 2,
                "rooms" to listOf(mapOf("room" to "Bedroom", "revision" to 2), mapOf("room" to "Kitchen", "revision" to 1)))))
        val r = RoomFreeze.revisions(body)
        assertEquals(listOf(2, 1), r.revisions.map { it.freeze.revision })
        assertTrue(r.freeze.frozen)
        assertEquals(listOf("Frozen 4 Dec 2026, 16:20 · staff@example.invalid", "Wishes 5 · vendor answered 3 of 5", "Vendor marks 1"), RoomFreeze.card(tx, r.revisions[0]))
        assertEquals(listOf("Frozen 4 Dec 2026, 16:20 · staff@example.invalid", "Unfrozen 5 Dec 2026, 09:30 · pm@example.invalid",
            "Reason: client moved the wardrobe", "Wishes 4 · vendor answered 4 of 4"), RoomFreeze.card(tx, r.revisions[1]))
        assertEquals(1, r.estimates.size)
        assertEquals(listOf("Bedroom" to 2, "Kitchen" to 1), r.estimates[0].rooms)
        val un = RoomFreeze.revisions(mapOf("revisions" to listOf(freeze(1, true) + mapOf("unkept" to true, "counts" to mapOf("wish" to 0)))))
        assertTrue(un.revisions[0].unkept)
        assertEquals(1, RoomFreeze.card(tx, un.revisions[0]).size, "an unkept revision's counts say nothing, so none is shown")
        assertEquals(1, un.freeze.revision, "with no freeze key the newest revision is the room's state")
        assertEquals(0, RoomFreeze.revisions(null).revisions.size)
    }

    // ------------------------------------------------------------------ what changed

    private val WISH = mapOf<String, Any?>("born" to "wish")

    /** Every place and size here is a binary fraction, so a move is exactly a move: S5 compares the spans to the last bit. */
    private fun mark(id: String, code: String, extra: Map<String, Any?> = emptyMap(), x0: Double = 0.125, t: String = "W") =
        SurveyPrep.Mark(id, t, code, x0, x0 + 0.125, 0.25, 0.5, extra)

    /** Front: a surveyed s1, wishes w1 and w2 (w1 answered Change with a note), a vendor mark v1. FW2.w is 1200. */
    private fun room(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(3000.0, 4000.0, 2700.0)
        val f = p.surface("front")
        f.marks.add(mark("s1", "FW1"))
        f.marks.add(mark("w1", "FW2", WISH, x0 = 0.375))
        f.marks.add(mark("w2", "FW3", WISH, x0 = 0.625))
        f.marks.add(mark("v1", "FW4", mapOf("born" to "vadd"), x0 = 0.75))
        Layers.setAnswer(f, "w1", "change", "450 deep, not 600", "a1")
        p.actual["FW2.w"] = 1200.0
        p.actual["FW1.w"] = 900.0
        return p
    }

    /** The room as S5 hands a frozen revision back: `GET …/revisions/<n>`, numbers as JSON gives them. */
    private fun served(p: SurveyPrep.Prep): Map<String, Any?> {
        val s = RoomFreeze.snapshotOf(p)
        return mapOf("revision" to 1, "readings" to s.readings.mapValues { (_, v) -> (v as Double).toInt() },
            "surfaces" to s.surfaces.map { (name, lists) -> mapOf("surface" to name) + lists })
    }

    @Test fun `a revision counts Wish-list and Vendor marks only, with the figures of their codes`() {
        val s = RoomFreeze.snapshotOf(room())
        assertEquals(setOf("front"), s.surfaces.keys)
        assertEquals(listOf("w1", "w2", "v1"), s.surfaces.getValue("front").getValue("els").map { it["id"] })
        assertEquals(1, s.surfaces.getValue("front").getValue("answers").size)
        assertEquals(mapOf<String, Any?>("FW2.w" to 1200.0), s.readings, "a surveyed figure is no part of a revision")
        val none = RoomFreeze.snapshotOf(SurveyPrep.fresh(3000.0, 4000.0, 2700.0))
        assertTrue(none.surfaces.isEmpty())
    }

    @Test fun `the room as frozen and the room untouched since are the same, whatever JSON made of its numbers`() {
        val p = room()
        val c = RoomFreeze.diff(RoomFreeze.snapshot(served(p)), RoomFreeze.snapshotOf(p))
        assertEquals(0, c.count)
        assertEquals(listOf("w1", "w2", "v1"), c.unchanged.map { it.id })
        assertEquals("change", c.unchanged[0].to?.answer?.get("ans"))
        assertTrue(RoomFreeze.tags(c).isEmpty()); assertTrue(RoomFreeze.cleared(c).isEmpty())
    }

    @Test fun `added, changed and removed are told as S5 tells them`() {
        val p = room()
        val r1 = RoomFreeze.snapshot(served(p))
        val f = p.surface("front")
        f.marks.add(mark("w9", "FW5", WISH, x0 = 0.25))                  // added
        f.marks.removeAll { it.id == "w2" }                             // removed
        p.actual["FW2.w"] = 1500.0                                       // w1's figure changed ...
        Layers.clearAnswer(f, "w1")                                      // ... so the phone cleared its answer
        val c = RoomFreeze.diff(r1, RoomFreeze.snapshotOf(p))
        assertEquals(listOf("w9"), c.added.map { it.id })
        assertEquals(listOf("w1"), c.changed.map { it.id })
        assertEquals(listOf("w2"), c.removed.map { it.id })
        assertEquals(listOf("v1"), c.unchanged.map { it.id })
        assertEquals(3, c.count)
        assertEquals(listOf("figures"), c.changed[0].what)
        assertEquals(mapOf("w9" to "new", "w1" to "changed"), RoomFreeze.tags(c))
        assertEquals(setOf("w1"), RoomFreeze.cleared(c))
        assertEquals(listOf("figures", "FW2.w  1200 → 1500", "Vendor answer cleared. It was: Change, “450 deep, not 600”"), RoomFreeze.lines(tx, c.changed[0]))
        assertEquals(emptyList(), RoomFreeze.lines(tx, c.added[0]), "an unmeasured wish shows no figure")
        assertEquals("wish", c.removed[0].layer)
    }

    @Test fun `each kind of change has its word`() {
        fun whatOf(edit: (SurveyPrep.Prep) -> Unit): List<String> {
            val p = room(); val r1 = RoomFreeze.snapshot(served(p)); edit(p)
            return RoomFreeze.diff(r1, RoomFreeze.snapshotOf(p)).changed.firstOrNull { it.id == "w1" }?.what ?: emptyList()
        }
        assertEquals(listOf("place"), whatOf { p -> p.markById("w1")!!.second.apply { x0 += 0.0625; x1 += 0.0625 } })
        assertEquals(listOf("size"), whatOf { p -> p.markById("w1")!!.second.x1 += 0.0625 })
        assertEquals(listOf("place", "size"), whatOf { p -> p.markById("w1")!!.second.x0 += 0.0625 })
        assertEquals(listOf("layer"), whatOf { p -> Layers.moveTo(p, "w1", Layers.VENDOR) }.filter { it == "layer" })
        assertEquals(listOf("details"), whatOf { p -> p.markById("w1")!!.second.let { it.extra = SurveyPrep.withKey(it.extra, "note", "white") } })
        assertEquals(listOf("details"), whatOf { p -> Layers.tie(p, "w1", "s1") })
        assertEquals(emptyList(), whatOf { p -> p.markById("w1")!!.second.let { it.extra = SurveyPrep.withKey(it.extra, "locked", true) } }, "a lock is never a difference")
        assertEquals(emptyList(), whatOf { p -> p.markById("w1")!!.second.let { it.extra = SurveyPrep.withKey(it.extra, "lifeAt", "2026-12-07T00:00:00Z") } })
        assertEquals(emptyList(), whatOf { p -> p.surface("front").marks.reverse() }, "the order of a list is never a difference")
        assertEquals(emptyList(), whatOf { p -> p.actual["FW1.w"] = 950.0 }, "a surveyed figure is none of a wish's")
    }

    @Test fun `a mark that moved layer says where it came from, and a new answer alone is no change`() {
        val p = room(); val r1 = RoomFreeze.snapshot(served(p))
        Layers.moveTo(p, "v1", Layers.WISH)
        Layers.setAnswer(p.surface("front"), "w2", "agree", "", "a2")
        val c = RoomFreeze.diff(r1, RoomFreeze.snapshotOf(p))
        val v = c.changed.single()
        assertEquals("v1", v.id); assertEquals("wish", v.layer); assertEquals("vendor", v.layerFrom)
        assertEquals(listOf("layer"), v.what)
        assertEquals(listOf("w1", "w2"), c.unchanged.map { it.id })
        assertEquals("agree", c.unchanged[1].to?.answer?.get("ans"))
        assertFalse(RoomFreeze.lostAnswer(v))
    }

    @Test fun `since nothing, everything is added`() {
        val c = RoomFreeze.diff(null, RoomFreeze.snapshotOf(room()))
        assertEquals(listOf("w1", "w2", "v1"), c.added.map { it.id })
        assertEquals(listOf("FW2.w  1200", "Vendor: Change, “450 deep, not 600”"), RoomFreeze.lines(tx, c.added[0]))
    }

    @Test fun `S5's own changes answer is read into the same shape`() {
        val body = mapOf<String, Any?>("project" to "P", "room" to "Bedroom", "revision" to 2, "from" to 1, "estimate" to 3,
            "added" to listOf(mapOf("surface" to "front", "list" to "els", "layer" to "wish", "id" to "w9", "code" to "FW5",
                "item" to mapOf("id" to "w9"), "figures" to mapOf("FW5.w" to 600), "answer" to null)),
            "changed" to listOf(mapOf("surface" to "front", "list" to "els", "layer" to "wish", "id" to "w1", "code" to "FW2", "layer_from" to "vendor",
                "what" to listOf("size", "figures", "layer"),
                "from" to mapOf("item" to mapOf("id" to "w1"), "figures" to mapOf("FW2.w" to 1200), "answer" to mapOf("id" to "a1", "on" to "w1", "ans" to "agree", "note" to "")),
                "to" to mapOf("item" to mapOf("id" to "w1"), "figures" to mapOf("FW2.w" to 1500.4, "FW2.h" to 2100), "answer" to null))),
            "removed" to listOf(mapOf("surface" to "right", "list" to "meas", "layer" to "vendor", "id" to "m1", "code" to "RL1",
                "item" to mapOf("id" to "m1"), "figures" to emptyMap<String, Any?>(), "answer" to null)),
            "unchanged" to listOf(mapOf("surface" to "front", "list" to "els", "layer" to "wish", "id" to "w2", "code" to "FW3",
                "answer" to mapOf("id" to "a2", "on" to "w2", "ans" to "cannot", "note" to "no wall"))))
        val c = RoomFreeze.changes(body)
        assertEquals(3, c.count)
        assertEquals(listOf("new", "changed", "removed", ""), listOf(c.added[0].tag, c.changed[0].tag, c.removed[0].tag, c.unchanged[0].tag))
        assertEquals(listOf("FW5.w  600"), RoomFreeze.lines(tx, c.added[0]))
        assertEquals(listOf("resized, figures, layer", "FW2.h   → 2100", "FW2.w  1200 → 1500", "Vendor answer cleared. It was: Agree"), RoomFreeze.lines(tx, c.changed[0]))
        assertEquals("vendor", c.changed[0].layerFrom)
        assertEquals(emptyList(), RoomFreeze.lines(tx, c.removed[0]))
        assertEquals(listOf("Vendor: Cannot, “no wall”"), RoomFreeze.lines(tx, c.unchanged[0]))
        assertEquals(0, RoomFreeze.changes(null).count)
    }

    @Test fun `a figure is the number alone, and no line shows one nobody measured`() {
        assertEquals("1200", RoomFreeze.mm(1200.0)); assertEquals("1500", RoomFreeze.mm(1500.4)); assertEquals("600", RoomFreeze.mm(600))
        assertEquals("", RoomFreeze.mm(null))
        val c = RoomFreeze.diff(null, RoomFreeze.snapshotOf(room()))
        for (x in c.added) for (l in RoomFreeze.lines(tx, x)) assertFalse(l.contains('≈'), l)
        assertNotNull(c.added.firstOrNull { RoomFreeze.lines(tx, it).isEmpty() }, "a wish without a reading has no figure line at all")
        assertEquals(listOf("moved", "resized", "type", "figures", "layer", "details"),
            listOf("place", "size", "type", "figures", "layer", "details").map { RoomFreeze.whatWord(tx, it) })
    }

    // ------------------------------------------------------------------ a frozen room and this phone's upload

    @Test fun `a frozen 360 capture holding a wish sends no photo, takes a frozen photo refusal in its stride, and still sends its Survey figure`() {
        val p = room()                                      // a wish w1 with its figure FW2.w, a surveyed s1 with FW1.w
        val frozen = RoomFreeze.parse(freeze(1, true)); val open = RoomFreeze.parse(freeze(1, false))
        assertFalse(RoomFreeze.sendsPhotos(frozen, p), "S5 refuses every photo of a frozen capture carrying a wish")
        assertTrue(RoomFreeze.sendsPhotos(open, p))
        assertTrue(RoomFreeze.sendsPhotos(RoomFreeze.NONE, p))
        val survey = SurveyPrep.fresh(3000.0, 4000.0, 2700.0).also { it.surface("front").marks.add(mark("s1", "FW1")) }
        assertTrue(RoomFreeze.sendsPhotos(frozen, survey), "a Survey-only capture's photos are never locked")
        // a freeze read stale: S5's photo refusal is held, not the job's end -- any other refusal still is
        val photo = mapOf<String, Any?>("error" to "frozen", "frozen" to true, "freeze" to freeze(1, true), "images" to listOf("front"))
        assertTrue(RoomFreeze.photoHeld(409, photo))
        assertFalse(RoomFreeze.photoHeld(409, mapOf("error" to "crossed")))
        assertFalse(RoomFreeze.photoHeld(413, photo))
        // the Survey figure edited since the last sync is all the PATCH carries, and a frozen room takes it
        p.actual["FW1.w"] = 950.0
        val seen = mapOf("FW1.w" to Readings.Seen(900.0, "t1"), "FW2.w" to Readings.Seen(1200.0, "t1"))
        val push = Readings.push(p.actual, seen)
        assertEquals(setOf("FW1.w"), push.set.keys)
        assertFalse(RoomFreeze.figuresRefused(frozen, p, push.set.keys))
        assertTrue(RoomFreeze.figuresRefused(frozen, p, listOf("FW1.w", "FW2.w")), "a wish's figure refuses the whole PATCH")
        assertFalse(RoomFreeze.figuresRefused(open, p, listOf("FW2.w")))
        assertEquals(setOf("FW2", "FW3", "FW4"), RoomFreeze.lockedCodes(p))
    }

    /** A capture as S5 stores it: the record's prep and S5's figures, `{v, by, at}` each, numbers as JSON gives them. */
    private fun storedOf(p: SurveyPrep.Prep): Map<String, Any?> = mapOf(
        "capture" to "dev-1", "prep" to mapOf("w" to SurveyPrepFile.encode(p, 3000.0, 4000.0, 2700.0)["w"]),
        "readings" to p.actual.mapValues { (_, v) -> mapOf("v" to v.toInt(), "by" to "staff@example.invalid", "at" to "t1") },
        "freeze" to freeze(1, true))

    @Test fun `S5's frozen marks are taken back over a refused wish edit, and the Survey stays the phone's`() {
        val frozenRoom = room()
        val s = assertNotNull(RoomFreeze.stored(storedOf(frozenRoom)))
        assertEquals(mapOf("FW2.w" to 1200.0, "FW1.w" to 900.0), s.readings)
        assertNull(RoomFreeze.stored(mapOf("capture" to "dev-1")), "no prep, nothing to take")
        // made on the phone while it read the room as open: w1 moved and refigured, w9 added, w2 made Survey;
        // and Survey work: s2 added, s1's figure read
        val p = room()
        val f = p.surface("front")
        val i = f.marks.indexOfFirst { it.id == "w1" }
        f.marks[i] = mark("w1", "FW2", WISH, x0 = 0.5)
        f.marks.add(mark("w9", "FW5", WISH, x0 = 0.25))
        val j = f.marks.indexOfFirst { it.id == "w2" }
        f.marks[j] = mark("w2", "FW3", x0 = 0.625)
        f.marks.add(mark("s2", "FW6", x0 = 0.0))
        Layers.clearAnswer(f, "w1")
        p.actual["FW2.w"] = 1500.0; p.actual["FW5.w"] = 700.0; p.actual["FW1.w"] = 950.0; p.actual["FW6.h"] = 2100.0
        val t = assertNotNull(RoomFreeze.takeLocked(p, s, 3000.0, 4000.0, 2700.0))
        assertEquals(0, RoomFreeze.diff(RoomFreeze.snapshotOf(frozenRoom), RoomFreeze.snapshotOf(t)).count,
            "the locked layers are S5's again, so a frozen room takes the record")
        val ids = t.surface("front").marks.map { it.id }
        assertEquals(setOf("s1", "s2", "w1", "w2", "v1"), ids.toSet(), "the wish added here went; the Survey marks stayed")
        assertEquals(1, ids.count { it == "w2" }, "a wish made Survey here gives way to S5's wish")
        assertEquals(0.375, t.surface("front").marks.first { it.id == "w1" }.x0)
        assertEquals(mapOf("FW1.w" to 950.0, "FW2.w" to 1200.0, "FW6.h" to 2100.0), t.actual.toSortedMap().toMap(),
            "the Survey figures stay the phone's; the wishes' are S5's; the figure of a wish that went goes")
        assertTrue(Layers.carries(t))
        assertFalse(RoomFreeze.sendsPhotos(RoomFreeze.parse(freeze(1, true)), t))
    }
}

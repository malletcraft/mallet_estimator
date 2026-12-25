package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.Album.Photo
import com.malletcrafts.interiorestimate.pano.Album.Source
import com.malletcrafts.interiorestimate.pano.Album.View
import com.malletcrafts.interiorestimate.pano.Album.Viewer
import com.malletcrafts.interiorestimate.pano.Album.WorkState
import com.malletcrafts.interiorestimate.pano.AlbumPage.Local
import com.malletcrafts.interiorestimate.pano.AlbumPage.Me
import com.malletcrafts.interiorestimate.pano.AlbumPage.Pic
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The Project Album, read-only (port 61c slice K3; DESIGN-port61c.md §18): the page's model, against the approved
 * prototype v61c.2 (index61c2.html, the ALB60 core and window.__mcftAlbum60) and S5's own album bodies ([S5Album], what
 * S5 QUOTE 9a51733 answered on its real SQL). Every capture, id and login here is invented (PROJ-T1, MCAP-T…, `pm@x`):
 * mallet_estimator is public. The English and the Marathi a pin expects are written out by hand: a pin is a literal.
 */
class AlbumPageTest {

    private fun view(s: String): View = assertNotNull(AlbumWire.view(MiniRead, MiniJson.parse(s)))

    private val me = Me("pm@x", "P M")
    private val now: Instant = Instant.parse("2026-11-03T06:00:00Z")
    private val read = "2026-11-03T05:20:00.000Z"

    // the album is execution's: its tests draw the line with site progress ON, stated (Features.SITE_PROGRESS, port 63 slice SP0)
    private fun line(cache: QuoteStage.Cache?, phoneOnly: Boolean = false) =
        QuoteStage.projectLine(cache, phoneOnly, emptyList(), Tx.EN, now, siteProgress = true)

    /** The approved project of S5's scenario (PROJ-DEMO, Client approved, 10 Done, a change live on 50, 90's add approved). */
    private val approved = view(S5Album.GET_PM)
    private val approvedCache = QuoteStage.fromAlbum(approved, read)

    /** The project left at Survey (PROJ-LOCK, never moved: no stamp). */
    private val locked = view(S5Album.GET_LOCKED)
    private val lockedCache = QuoteStage.fromAlbum(locked, read)

    private fun local(id: String, room: String = "Kitchen", createdAt: Long = Instant.parse("2026-10-20T05:00:00Z").toEpochMilli(),
                      serverName: String? = null, work: Int? = 0, stage: String? = "", capturedAt: String = "", kind: String = "360") =
        Local(id, serverName, work, stage, createdAt, capturedAt, room, kind)

    private fun page(items: List<Photo>, mirror: View?, cache: QuoteStage.Cache?, phoneOnly: Boolean = false, tx: Tx = Tx.EN,
                     toggled: Map<Int, Boolean> = emptyMap(), logOpen: Boolean = false,
                     queue: List<Album.Op> = emptyList(), who: Me = Me("", "")) =
        AlbumPage.page(tx, "Demo flat", items, mirror, cache, line(cache, phoneOnly), toggled, logOpen, queue, who)

    // ---- THE ONE FILING ------------------------------------------------------------------------------------

    @Test fun `compose files a capture the phone holds by the phone, once - matched by device id, by serverName and by C3's captured_at`() {
        // by device id: S5 holds MCAP-DEMO-1 at 0; the phone re-filed it to Civil & masonry by its legacy stage
        val a = AlbumPage.compose(approved, listOf(local("MCAP-DEMO-1", work = null, stage = "Plaster & waterproofing")), me)
        val one = a.single { it.id == "MCAP-DEMO-1" }
        assertEquals(1, a.count { it.id == "MCAP-DEMO-1" }, "S5's copy is not listed beside the phone's")
        assertEquals(Source.PHONE, one.source)
        assertEquals(20, one.work, "the phone's filing, whatever S5's copy says")
        assertEquals("MCAP-DEMO-1", one.capture, "S5's name for it, for its face")
        assertEquals("2026-11-03T05:16:04.175Z", one.uploadedAt)
        // by its ERP name, which S5 keeps until C3 renames it
        val withName = approved.copy(captures = listOf(approved.captures.single().copy(id = "MEST-PH-T2")))
        val b = AlbumPage.compose(withName, listOf(local("MCAP-T2", serverName = "MEST-PH-T2")), me)
        assertEquals(listOf("MCAP-T2"), b.filter { it.kind == Album.PHOTO_360 }.map { it.id })
        assertEquals("MEST-PH-T2", b.single { it.id == "MCAP-T2" }.capture)
        // by C3's own key (the K3 critic, finding 8): a legacy-… row carries neither name; the same room and S5's
        // captured_at byte for byte the phone's AsIsPath.capturedAt
        val legacy = approved.copy(captures = listOf(approved.captures.single().copy(id = "legacy-20261011083000")))
        val c = AlbumPage.compose(legacy, listOf(local("MCAP-T3", capturedAt = "2026-10-11T08:30:00+05:30")), me)
        assertEquals(listOf("MCAP-T3"), c.filter { it.kind == Album.PHOTO_360 }.map { it.id })
        assertEquals("legacy-20261011083000", c.single { it.id == "MCAP-T3" }.capture)
        // the same captured_at in ANOTHER room is another capture (C3 is per room), and a byte off is no match
        assertEquals(2, AlbumPage.compose(legacy, listOf(local("MCAP-T3", room = "Hall", capturedAt = "2026-10-11T08:30:00+05:30")), me)
            .count { it.kind == Album.PHOTO_360 })
        assertEquals(2, AlbumPage.compose(legacy, listOf(local("MCAP-T3", capturedAt = "2026-10-11T08:30+05:30")), me)
            .count { it.kind == Album.PHOTO_360 })
        // C3 renames the NEWEST twin: that one is the face, and neither twin is listed beside the phone's copy
        val twins = approved.copy(captures = listOf(
            approved.captures.single().copy(id = "legacy-a", uploadedAt = "2026-11-01T05:00:00.000Z"),
            approved.captures.single().copy(id = "legacy-b", uploadedAt = "2026-11-02T05:00:00.000Z")))
        val d = AlbumPage.compose(twins, listOf(local("MCAP-T4", capturedAt = "2026-10-11T08:30:00+05:30")), me)
        assertEquals(listOf("MCAP-T4"), d.filter { it.kind == Album.PHOTO_360 }.map { it.id })
        assertEquals("legacy-b", d.first { it.id == "MCAP-T4" }.capture)
    }

    @Test fun `compose keeps a capture only S5 holds as S5 files it, and an unsent one as the phone's`() {
        val items = AlbumPage.compose(approved, listOf(local("MCAP-T5", work = null, stage = "Floor tiling", kind = "Photo")), me)
        val s5 = items.single { it.id == "MCAP-DEMO-1" }
        assertEquals(Source.CAPTURE, s5.source)
        assertEquals(0, s5.work, "S5's filing")
        val mine = items.single { it.id == "MCAP-T5" }
        assertEquals(Source.PHONE, mine.source)
        assertEquals(70, mine.work)
        assertNull(mine.capture, "not on S5 yet: no S5 name, so no face to fetch")
        assertEquals(Album.PHOTO, mine.kind, "the store's Photo is the album's photo")
        // S5's album photos are themselves
        assertEquals(setOf("ALB-000000000014", "ALB-00000000001e"), items.filter { it.source == Source.ALBUM }.map { it.id }.toSet())
        // no mirror: the phone's own alone
        assertEquals(listOf("MCAP-T5"), AlbumPage.compose(null, listOf(local("MCAP-T5")), me).map { it.id })
    }

    @Test fun `compose orders by instant then key, and two legacy ids in two rooms stay two items`() {
        val cap = approved.captures.single()
        val two = approved.copy(photos = emptyList(), captures = listOf(cap.copy(id = "legacy-20261011083000", room = "Kitchen"),
            cap.copy(id = "legacy-20261011083000", room = "Hall")))
        val items = AlbumPage.compose(two, listOf(local("MCAP-T6", createdAt = Instant.parse("2026-10-01T05:00:00Z").toEpochMilli())), me)
        assertEquals(listOf("PHONE|Kitchen|MCAP-T6", "CAPTURE|Hall|legacy-20261011083000", "CAPTURE|Kitchen|legacy-20261011083000"),
            items.map { AlbumPage.key(it) }, "the oldest first; one instant, then by key")
        val page = page(items, two, approvedCache)
        assertEquals(3, page.order.size)
        assertEquals(3, page.order.toSet().size, "three places in the walk")
    }

    @Test fun `who is the vendor for a vendor photo, by_name for a photo, S5's uploader for a capture it holds, the person signed in for one not on S5 yet`() {
        val items = AlbumPage.compose(approved, listOf(local("MCAP-DEMO-1"), local("MCAP-T7")), me)
        val p = page(items, approved, approvedCache)
        fun who(id: String) = p.cards.values.single { it.key.endsWith("|$id") }
        assertEquals("Demo Waterproofing Co.", who("ALB-00000000001e").who)
        assertTrue(who("ALB-00000000001e").vendor)
        assertEquals("Vendor", who("ALB-00000000001e").whoAria)
        assertEquals("P M", who("ALB-000000000014").who)
        assertEquals("Staff", who("ALB-000000000014").whoAria)
        assertEquals("P M", who("MCAP-DEMO-1").who, "S5's uploader pm@x is this login: its name")
        assertEquals("P M", who("MCAP-T7").who, "not on S5 yet: the person signed in")
        // another login signed in now: S5's uploader stays S5's, shown as its login while S5 sends no name for it
        val other = AlbumPage.compose(approved, listOf(local("MCAP-DEMO-1"), local("MCAP-T7")), Me("d@x", "D N"))
        val q = page(other, approved, approvedCache)
        assertEquals("pm@x", q.cards.values.single { it.key.endsWith("|MCAP-DEMO-1") }.who)
        assertEquals("D N", q.cards.values.single { it.key.endsWith("|MCAP-T7") }.who)
        // the K3 review, finding 3: S5's own name for the uploader, when it sends one, is kept -- for a capture the phone
        // also holds (K3 blanked it, so the pill fell back to the login) and for one only S5 holds
        val named = approved.copy(captures = listOf(approved.captures.single().copy(by = "d@x", byName = "D N")))
        assertEquals("D N", page(AlbumPage.compose(named, listOf(local("MCAP-DEMO-1")), me), named, approvedCache)
            .cards.values.single { it.key.endsWith("|MCAP-DEMO-1") }.who)
        assertEquals("D N", page(AlbumPage.compose(named, emptyList(), me), named, approvedCache)
            .cards.values.single { it.key.startsWith("CAPTURE") }.who)
        // nobody signed in (a legacy ERP key): the prototype's `esc(it.who||'')`, an empty pill whose TalkBack says Staff
        // (the K3 review, finding 2: K3 wrote `Staff` into it, which the prototype does not draw)
        val none = page(AlbumPage.compose(null, listOf(local("MCAP-T7")), Me("", "")), null, null, phoneOnly = true)
        assertEquals("", none.cards.values.single().who)
        assertEquals("Staff", none.cards.values.single().whoAria)
        // S5's own capture taken by another login: its login
        val theirs = AlbumPage.compose(approved.copy(captures = listOf(approved.captures.single().copy(by = "d@x"))), emptyList(), me)
        assertEquals("d@x", page(theirs, approved, approvedCache).cards.values.single { it.key.startsWith("CAPTURE") }.who)
    }

    // ---- the header ----------------------------------------------------------------------------------------

    @Test fun `the header - Viewing as from the mirror, none without it, the PM for a project S5 does not list - Open, No work open yet`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val h = page(items, approved, approvedCache).header
        assertEquals("Viewing as Project Manager", h.viewingAs)
        assertEquals("No work open yet", h.open, "10 is Done, nothing In progress")
        assertEquals("Execution · 1 done", h.line, "the project line's first line, the project screen's own")
        assertEquals("Viewing as Designer", page(items, approved.copy(role = Album.DESIGNER), approvedCache).header.viewingAs)
        // a listed project whose album this phone has not read: the role is not said
        assertNull(page(items, null, approvedCache).header.viewingAs)
        // a project S5 does not list: S5's albumRole answers pm to staff with no project row (D3; the K3 critic, finding 11)
        assertEquals("Viewing as Project Manager", page(emptyList(), null, null, phoneOnly = true).header.viewingAs)
        val notListed = QuoteStage.Cache(listed = false, readAt = read)
        assertEquals("Viewing as Project Manager", page(emptyList(), null, notListed).header.viewingAs)
        // Open
        val open = approvedCache.copy(states = mapOf(50 to WorkState(Album.IN_PROGRESS, 12), 110 to WorkState(Album.IN_PROGRESS, 13)))
        assertEquals("Open: Waterproofing · Sanitaryware & CP fittings", page(items, approved, open).header.open)
        // a copy holding no states: the prototype's openWorks over no state row, `No work open yet` (the K3 review, finding 2)
        assertEquals("No work open yet", page(items, approved, approvedCache.copy(states = null)).header.open)
        assertEquals("No work open yet", page(emptyList(), null, null, phoneOnly = true).header.open, "nothing can be recorded on it")
    }

    @Test fun `To review is the PM's alone and only above zero, Change requests only above zero`() {
        val pendingPhoto = approved.copy(photos = approved.photos.map {
            if (it.party == Album.PARTY_VENDOR) it.copy(review = Album.REVIEW_PENDING, reviewBy = null, reviewByName = null, reviewAt = null) else it
        })
        val items = AlbumPage.compose(pendingPhoto, emptyList(), me)
        assertEquals("To review: 1", page(items, pendingPhoto, approvedCache).header.toReview)
        assertNull(page(items, pendingPhoto.copy(role = Album.DESIGNER), approvedCache).header.toReview, "a Designer reviews nothing")
        assertNull(page(AlbumPage.compose(approved, emptyList(), me), approved, approvedCache).header.toReview, "the vendor's photo is accepted")
        assertEquals("Change requests: 1", page(items, approved, approvedCache).header.changeRequests, "the change live on 50")
        assertNull(page(emptyList(), locked, lockedCache).header.changeRequests)
    }

    @Test fun `Work log counts state rows only, newest first by seq - always the prototype's toggle, (0) with no mirror and for a project S5 does not list`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val closed = page(items, approved, approvedCache).header.log
        assertEquals("Work log (2)", closed.toggle, "the two state rows of 10, not the stage moves, the requests or the review")
        assertFalse(closed.open)
        assertEquals(emptyList(), closed.rows, "folded")
        val open = page(items, approved, approvedCache, logOpen = true).header.log
        assertEquals(listOf(7L, 6L), open.rows.map { it.seq })
        assertEquals("Demolition & site preparation → Done", open.rows[0].head)
        assertEquals("3 Nov, 10:46 · P M", open.rows[0].sub)
        assertEquals("debris out", open.rows[0].remark)
        assertEquals("Demolition & site preparation → In progress", open.rows[1].head)
        assertNull(open.empty)
        // a listed project with no mirror held: the prototype's toggle over the rows the phone holds, none (the K3 review,
        // finding 2: K3's `Work log · not read yet` with no tap is the prototype's to carry first)
        val unread = page(items, null, approvedCache, logOpen = true).header.log
        assertEquals("Work log (0)", unread.toggle)
        assertTrue(unread.open)
        assertEquals(emptyList(), unread.rows)
        assertEquals("No work state recorded yet", unread.empty)
        // a project S5 does not list: none can exist, which is true
        val local = page(emptyList(), null, null, phoneOnly = true, logOpen = true).header.log
        assertEquals("Work log (0)", local.toggle)
        assertEquals("No work state recorded yet", local.empty)
        assertEquals("No work state recorded yet", page(emptyList(), locked, lockedCache, logOpen = true).header.log.empty)
    }

    // ---- chapter 0 and the lock ------------------------------------------------------------------------------

    @Test fun `a project S5 does not list - no group now, none not reached, chapter 0 opens, every capture at Survey, and its works LOCK under the banner`() {
        val items = AlbumPage.compose(null, listOf(local("MCAP-T8", createdAt = Instant.parse("2026-10-01T05:00:00Z").toEpochMilli()),
            local("MCAP-T9", createdAt = Instant.parse("2026-11-01T05:00:00Z").toEpochMilli())), me)
        for (p in listOf(page(items, null, null, phoneOnly = true), page(items, null, QuoteStage.Cache(listed = false, readAt = read)))) {
            assertTrue(p.quote.groups.none { it.now != null })
            assertEquals(listOf("MCAP-T8", "MCAP-T9"), p.quote.groups[0].items.map { it.substringAfterLast('|') }, "at Survey, S5's default")
            assertEquals(listOf("no photos", "no photos", "no photos", "no photos", "no photos"), p.quote.groups.drop(1).map { it.empty })
            assertTrue(p.quote.open)
            assertTrue(page(emptyList(), null, null, phoneOnly = true).quote.open, "opens with no photo too (v61c.2)")
            // the K3 critic, finding 1: the prototype makes such a project at quote 'Survey', so its works lock
            assertEquals("Work starts once the client approves the estimate", p.banner)
            assertTrue(p.works.all { it.locked && !it.open })
            assertTrue(p.works.all { it.line == "locked until the estimate is approved" })
            assertEquals(List(16) { "Not started" }, p.works.map { it.stateText })
            assertTrue(page(items, null, null, phoneOnly = true, toggled = (1..16).associateWith { true }).works.none { it.open }, "a locked chapter takes no tap")
        }
    }

    @Test fun `an unread stage draws the prototype's own rule - Survey reached, the five after it not reached yet, none now - and leaves the works open as its execMode does`() {
        val items = AlbumPage.compose(null, listOf(local("MCAP-T10")), me)
        for (stage in listOf("", "On hold")) {
            val cache = QuoteStage.Cache(listed = true, stage = stage, readAt = read, states = emptyMap())
            val p = page(items, null, cache)
            assertTrue(p.quote.groups.none { it.now != null })
            // index61c2.html 7257 `cur<0?i===0:i<=cur` (the K3 review, finding 2): K3 had drawn `no photos` here
            assertEquals(List(5) { "not reached yet" }, p.quote.groups.drop(1).map { it.empty }, stage)
            assertEquals("1 photo", p.quote.groups[0].count, stage)
            assertNull(p.banner, stage)
            assertTrue(p.works.none { it.locked }, stage)
        }
    }

    @Test fun `the lock - the banner before chapter 1 and locked until the estimate is approved, the chapters taking no tap`() {
        val items = AlbumPage.compose(locked, emptyList(), me)
        for (stage in listOf("Survey", "Client wish list", "Vendor quoted", "Estimated", "Revisions")) {
            val p = page(items, locked, lockedCache.copy(stage = stage), toggled = (0..16).associateWith { true })
            assertEquals("Work starts once the client approves the estimate", p.banner, stage)
            assertTrue(p.works.all { it.locked && !it.open && it.line == "locked until the estimate is approved" }, stage)
            assertFalse(p.quote.locked, "chapter 0 never locks for staff")
        }
        // Survey since creation: S5 never timed it, so the now group says no `since` at all (the K3 critic, finding 6)
        val survey = page(items, locked, lockedCache)
        assertEquals("now", survey.quote.groups[0].now)
        assertNull(survey.quote.groups[0].since)
        assertEquals("1 photo", survey.quote.groups[0].count)
        assertEquals(listOf("not reached yet", "not reached yet", "not reached yet", "not reached yet", "not reached yet"),
            survey.quote.groups.drop(1).map { it.empty })
        // released at Client approved, and by any recorded state (D3)
        assertNull(page(items, locked, lockedCache.copy(stage = "Client approved", at = "2026-11-03T05:16:04.183Z")).banner)
        assertNull(page(items, locked, lockedCache.copy(states = mapOf(10 to WorkState(Album.NOT_STARTED, 3, "2026-11-01T05:00:00.000Z")))).banner)
    }

    @Test fun `since is drawn beside the current group only when the store holds its stamp, never for a stage named without it`() {
        val cap = Instant.parse("2026-11-04T05:00:00Z").toEpochMilli()
        val items = AlbumPage.compose(null, listOf(local("MCAP-T11", createdAt = cap)), me)
        val timed = QuoteStage.Cache(listed = true, stage = "Revisions", at = "2026-11-03T05:16:04.183Z", readAt = read, states = emptyMap())
        assertEquals("since 3 Nov", page(items, null, timed).quote.groups[4].since)
        assertEquals("1 photo", page(items, null, timed).quote.groups[4].count)
        assertEquals("3 Nov पासून", page(items, null, timed, tx = Tx.MR).quote.groups[4].since, "the months stay Jan-Dec in both languages")
        assertNull(page(items, null, timed.copy(atUnknown = true)).quote.groups.firstNotNullOfOrNull { it.since }, "named without its stamp")
        assertNull(page(items, null, timed.copy(at = "")).quote.groups.firstNotNullOfOrNull { it.since }, "never timed")
    }

    // ---- the works -----------------------------------------------------------------------------------------

    @Test fun `a chapter's line, state, change request, payment and decided requests at Client approved`() {
        val p = page(AlbumPage.compose(approved, emptyList(), me), approved, approvedCache)
        val w = p.works.associateBy { it.id }
        assertNull(p.banner)
        assertEquals("1 photo · last photo 3 Nov", w[50]!!.line)
        assertEquals("no photos yet", w[10]!!.line)
        assertEquals("no photos yet", w[10]!!.empty)
        assertEquals(Album.DONE, w[10]!!.state)
        assertEquals("Done", w[10]!!.stateText)
        assertEquals("State of Demolition & site preparation: Done", w[10]!!.stateAria)
        assertEquals("Chapter 1: Demolition & site preparation", w[10]!!.aria)
        assertEquals("change", w[50]!!.crChip)
        assertEquals("Change request · change: Waterproofing", w[50]!!.crAria)
        assertEquals("Change request · raised 3 Nov by P M · second coat", w[50]!!.crNote)
        assertEquals("Payment: Before Waterproofing starts · When Waterproofing is done · When Cleaning & handover is done", w[50]!!.payment)
        assertEquals("Payment milestones of Waterproofing: Before Waterproofing starts · When Waterproofing is done · When Cleaning & handover is done",
            w[50]!!.paymentAria)
        assertEquals(listOf("Change approved by client · 2 Nov · add"), w[90]!!.decided)
        assertNull(w[90]!!.crChip, "answered")
        assertEquals(10, w[90]!!.n)
    }

    @Test fun `a copy holding no states - every chip is the prototype's Not started, nothing is open, the album is not closed`() {
        // the K3 review, finding 2: K3 drew `not read yet` in the chip, a state the prototype does not have
        val cache = approvedCache.copy(states = null)
        val p = page(AlbumPage.compose(approved, emptyList(), me), approved, cache)
        assertTrue(p.works.all { it.state == Album.NOT_STARTED && it.stateText == "Not started" })
        assertTrue(p.works.none { it.now })
        assertFalse(p.end.closed)
        assertEquals("The album closes when Cleaning & handover is Done", p.end.text)
        assertNull(p.banner, "Client approved: the lock is the stage's alone")
        // the store's empty map is a read: Not started
        assertTrue(page(emptyList(), approved, approvedCache.copy(states = emptyMap())).works.all { it.stateText == "Not started" })
    }

    @Test fun `statesFor - the empty map for a project S5 does not list and for a copy holding none, the store's copy otherwise`() {
        assertEquals(emptyMap(), AlbumPage.statesFor(line(null, phoneOnly = true), null))
        assertEquals(emptyMap(), AlbumPage.statesFor(line(QuoteStage.Cache(listed = false, readAt = read)), QuoteStage.Cache(listed = false, readAt = read)))
        assertEquals(emptyMap(), AlbumPage.statesFor(line(approvedCache.copy(states = null)), approvedCache.copy(states = null)))
        assertEquals(emptyMap(), AlbumPage.statesFor(line(null), null), "never read")
        assertEquals(approvedCache.states, AlbumPage.statesFor(line(approvedCache), approvedCache))
    }

    @Test fun `the default open - a photo, now or a work In progress opens a chapter, a tap toggles it for the visit, a locked one never opens`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val cache = approvedCache.copy(states = mapOf(110 to WorkState(Album.IN_PROGRESS, 12)))
        val p = page(items, approved, cache)
        val w = p.works.associateBy { it.id }
        assertTrue(p.quote.open, "a photo")
        assertTrue(w[50]!!.open, "a photo")
        assertTrue(w[110]!!.open, "In progress, no photo")
        assertTrue(w[110]!!.now)
        assertFalse(w[10]!!.open, "Done, no photo")
        val t = page(items, approved, cache, toggled = mapOf(0 to false, 1 to true, 5 to false)).works.associateBy { it.id }
        assertTrue(t[10]!!.open)
        assertFalse(t[50]!!.open)
        assertFalse(page(items, approved, cache, toggled = mapOf(0 to false)).quote.open)
        // chapter 0 with nothing in it and no current group stays folded
        assertFalse(page(emptyList(), locked, lockedCache.copy(stage = "")).quote.open)
    }

    @Test fun `a tap sets only each chapter's open and the log's rows on the model - the chapters, cards, walk and groups are the model's own (the K3 review, finding 4)`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val m = AlbumPage.model(Tx.EN, "Demo flat", items, approved, approvedCache, line(approvedCache))
        assertEquals(page(items, approved, approvedCache), m.base, "the model's base is the page with no tap")
        val taps = mapOf(0 to false, 1 to true, 5 to false)
        val t = AlbumPage.page(m, taps, logOpen = true)
        // the same objects, not equal copies: nothing heavy is rebuilt for a tap
        assertSame(m.base.cards, t.cards)
        assertSame(m.base.items, t.items)
        assertSame(m.base.order, t.order)
        assertSame(m.base.groupOf, t.groupOf)
        assertSame(m.base.quote.groups, t.quote.groups)
        // and it is the page the whole build gives for the same taps
        assertEquals(page(items, approved, approvedCache, toggled = taps, logOpen = true), t)
        assertEquals(listOf(7L, 6L), t.header.log.rows.map { it.seq })
        assertSame(m.base, AlbumPage.page(m), "no tap: the base itself")
        // a locked chapter still takes no tap
        val lm = AlbumPage.model(Tx.EN, "Demo flat", AlbumPage.compose(locked, emptyList(), me), locked, lockedCache, line(lockedCache))
        assertTrue(AlbumPage.page(lm, (1..16).associateWith { true }).works.none { it.open })
    }

    @Test fun `the end line, closed with the day 140 went Done`() {
        val done = approvedCache.copy(states = mapOf(140 to WorkState(Album.DONE, 30, "2026-12-20T05:00:00.000Z")))
        val e = page(emptyList(), approved, done).end
        assertTrue(e.closed)
        assertEquals("Album closed · Cleaning & handover is Done", e.text)
        assertEquals("20 Dec", e.day)
        assertEquals("अल्बम पूर्ण झाला · \"स्वच्छता व हस्तांतरण\" पूर्ण", page(emptyList(), approved, done, tx = Tx.MR).end.text)
    }

    @Test fun `S5's more draws no line of its own, the empty line only when nothing is visible`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        // the K3 review, finding 2: `Showing the newest N photos` is a line the prototype does not have, so it waits for
        // the prototype; S5's `more` changes nothing on the page until then
        assertEquals(page(items, approved, approvedCache), page(items, approved.copy(more = true), approvedCache))
        assertNull(page(items, approved, approvedCache).empty)
        assertEquals("No photos yet — the survey's 360s come first", page(emptyList(), null, null, phoneOnly = true).empty)
    }

    // ---- the cards, the viewer, the tile ---------------------------------------------------------------------

    @Test fun `a card - the 360 tag, the store's kinds, the day alone for a capture and the day and time for an album photo`() {
        val items = AlbumPage.compose(approved, listOf(local("MCAP-T12", kind = "Photo", room = "Living Room")), me)
        val p = page(items, approved, approvedCache)
        fun c(id: String) = p.cards.values.single { it.key.endsWith("|$id") }
        assertTrue(c("MCAP-DEMO-1").tag360)
        assertFalse(c("MCAP-T12").tag360)
        assertEquals("11 Oct", c("MCAP-DEMO-1").whenText, "S5's captured_at, the day alone")
        assertEquals("20 Oct", c("MCAP-T12").whenText, "the shutter instant, the day alone")
        assertEquals("3 Nov, 10:46", c("ALB-000000000014").whenText)
        assertEquals("Quote journey", c("MCAP-DEMO-1").work)
        assertEquals("Onsite carpentry & panelling", c("ALB-000000000014").work)
        assertEquals("Living Room", c("MCAP-T12").room)
        assertEquals("Whole project", c("ALB-00000000001e").room, "no room")
        assertEquals("हॉल", page(items, approved, approvedCache, tx = Tx.MR).cards.values.single { it.key.endsWith("|MCAP-T12") }.room)
        // the badge: a pending vendor photo, never to a client
        val pend = Photo("ALB-p", 50, "2026-11-03T05:00:00.000Z", Album.PARTY_VENDOR, vendor = "Demo Waterproofing Co.", bytes = 9)
        assertEquals("awaiting review", AlbumPage.card(Tx.EN, Viewer(Album.PM), pend).badge)
        assertTrue(AlbumPage.card(Tx.EN, Viewer(Album.PM), pend).pending)
        assertEquals("Not for client", AlbumPage.card(Tx.EN, Viewer(Album.PM), pend.copy(review = Album.REVIEW_INTERNAL)).badge)
        assertNull(AlbumPage.card(Tx.EN, Viewer(Album.CLIENT), pend).badge)
        assertNull(AlbumPage.card(Tx.EN, Viewer(Album.PM), pend.copy(review = Album.REVIEW_ACCEPTED)).badge)
    }

    @Test fun `the viewer walks the order, names the group a quote-journey photo sits in, and draws no review line to a client`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val p = page(items, approved, approvedCache)
        assertEquals(listOf("MCAP-DEMO-1", "ALB-00000000001e", "ALB-000000000014"), p.order.map { it.substringAfterLast('|') }, "chapter 0, then 50, then 95")
        val first = assertNotNull(AlbumPage.shown(Tx.EN, p, p.order[0]))
        assertEquals("Quote journey", first.title)
        assertEquals("Photo 1 of 3", first.count)
        assertEquals("Quote journey · Survey", first.chapterLine, "taken before any logged move")
        assertNull(first.prev)
        assertEquals(p.order[1], first.next)
        assertEquals("No caption", first.caption)
        assertFalse(first.captionIsData)
        assertNull(first.payment)
        assertNull(first.review)
        val v = assertNotNull(AlbumPage.shown(Tx.EN, p, p.order[1]))
        assertEquals("Waterproofing", v.title)
        assertEquals("Photo 2 of 3", v.count)
        assertEquals("Waterproofing", v.chapterLine)
        assertEquals("Change request · change", v.cr)
        assertEquals("Payment: Before Waterproofing starts · When Waterproofing is done · When Cleaning & handover is done", v.payment)
        assertEquals("membrane, second coat", v.caption)
        assertTrue(v.captionIsData)
        assertEquals("Accepted by P M · 3 Nov, 10:46", v.review)
        assertEquals("स्वीकारणारे: P M · 3 Nov, 10:46", assertNotNull(AlbumPage.shown(Tx.MR, page(items, approved, approvedCache, tx = Tx.MR), p.order[1])).review)
        val last = assertNotNull(AlbumPage.shown(Tx.EN, p, p.order[2]))
        assertNull(last.next)
        assertNull(last.cr)
        assertNull(AlbumPage.shown(Tx.EN, p, "ALBUM||ALB-gone"), "a photo gone from the walk closes the viewer")
        // the client: S5 blanks the vendor's names, and no review line or badge is drawn
        val cv = view(S5Album.GET_CLIENT)
        val cp = page(AlbumPage.compose(cv, emptyList(), me), cv, QuoteStage.fromAlbum(cv, read))
        val vp = cp.order.first { it.endsWith("|ALB-00000000001e") }
        assertNull(assertNotNull(AlbumPage.shown(Tx.EN, cp, vp)).review)
        assertEquals("", cp.cards.getValue(vp).who, "the prototype's empty pill: S5 blanked the vendor's names")
        assertEquals("Vendor", cp.cards.getValue(vp).whoAria)
    }

    @Test fun `the tile counts what this person may see, with its TalkBack label`() {
        val items = AlbumPage.compose(approved, listOf(local("MCAP-T13")), me)
        val t = AlbumPage.tile(Tx.EN, "Demo flat", approved, line(approvedCache), items)
        assertEquals(4, t.count)
        assertEquals("Album", t.label)
        assertEquals("Album of Demo flat: 4 photos, survey to handover", t.aria)
        assertEquals("Demo flat चा अल्बम: 4 फोटो, सर्व्हेपासून हस्तांतरणापर्यंत", AlbumPage.tile(Tx.MR, "Demo flat", approved, line(approvedCache), items).aria)
        assertEquals(1, AlbumPage.tile(Tx.EN, "Demo flat", null, line(null, phoneOnly = true), listOf(items.first())).count)
        assertEquals("Album of Demo flat: 1 photo, survey to handover",
            AlbumPage.tile(Tx.EN, "Demo flat", null, line(null, phoneOnly = true), listOf(items.first())).aria)
    }

    @Test fun `the image rule - the phone's file, else S5's front face, else none - an album photo's own address, each segment encoded once`() {
        val items = AlbumPage.compose(approved, listOf(local("MCAP-DEMO-1"), local("MCAP-T14")), me)
        val held = items.single { it.id == "MCAP-DEMO-1" }
        val unsent = items.single { it.id == "MCAP-T14" }
        assertEquals(Pic.OnPhone("MCAP-DEMO-1"), AlbumPage.pic(held, localFile = true))
        assertEquals(Pic.Face("Kitchen", "MCAP-DEMO-1", "2026-11-03T05:16:04.175Z"), AlbumPage.pic(held, localFile = false), "its local copy removed")
        assertEquals(Pic.None, AlbumPage.pic(unsent, localFile = false), "neither")
        val s5Only = AlbumPage.compose(approved, emptyList(), me).single { it.source == Source.CAPTURE }
        assertEquals(Pic.Face("Kitchen", "MCAP-DEMO-1", "2026-11-03T05:16:04.175Z"), AlbumPage.pic(s5Only, localFile = false))
        assertEquals(Pic.None, AlbumPage.pic(s5Only.copy(room = null), localFile = false))
        val photo = items.single { it.id == "ALB-000000000014" }
        assertEquals(Pic.AlbumJpeg("ALB-000000000014"), AlbumPage.pic(photo, localFile = true))
        assertEquals(Pic.None, AlbumPage.pic(photo.copy(bytes = 0), localFile = false))
        // the addresses: AlbumQueue's photo segments and AsIsPath's explicit face route, each segment through enc ONCE
        val enc: (String) -> String = { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        assertEquals("/api/asis/PROJ-T1/album/photos/ALB-000000000014/img", AsIsPath.path(AlbumPage.photoImage("PROJ-T1", "ALB-000000000014"), enc))
        assertEquals("/api/asis/PROJ-T1/Living%20Room/c/MCAP-T1/img/front", AsIsPath.path(AlbumPage.faceImage("PROJ-T1", "Living Room", "MCAP-T1"), enc))
        assertEquals("/api/asis/PROJ%20T1/Room%2F1/c/legacy-1/img/front", AsIsPath.path(AlbumPage.faceImage("PROJ T1", "Room/1", "legacy-1"), enc))
    }

    @Test fun `the cache's trim - a temp file a minute old goes, a younger one stays uncounted, then the oldest drawn down to 192 MB (the K3 review, finding 6)`() {
        val mb = 1024L * 1024
        val now = 1_000_000_000L
        // under the cap: only the orphaned temp file goes
        val small = listOf(AlbumPage.CacheFile("a.jpg", 10 * mb, now - 5_000), AlbumPage.CacheFile("b.jpg.part", 8 * mb, now - 61_000),
            AlbumPage.CacheFile("c.jpg.part", 8 * mb, now - 2_000))
        assertEquals(listOf("b.jpg.part"), AlbumPage.trimmed(small, now))
        // a young temp file is a download in flight: neither deleted nor counted against the cap
        val busy = listOf(AlbumPage.CacheFile("a.jpg", 250 * mb, now - 5_000), AlbumPage.CacheFile("c.jpg.part", 8 * mb, now - 2_000))
        assertEquals(emptyList(), AlbumPage.trimmed(busy, now))
        // over 256 MB: the least recently drawn first, until under 192 MB
        val full = (1..30).map { i -> AlbumPage.CacheFile("f$i.jpg", 9 * mb, now - (31 - i) * 1_000L) } +
            AlbumPage.CacheFile("old.jpg.part", 8 * mb, now - 3_600_000)
        val gone = AlbumPage.trimmed(full, now)
        assertTrue("old.jpg.part" in gone)
        val left = full.filter { !it.name.endsWith(".part") && it.name !in gone }.sumOf { it.bytes }
        assertTrue(left <= AlbumPage.CACHE_TRIM_TO, "left $left")
        assertEquals((1..9).map { "f$it.jpg" }, gone.filter { it.endsWith(".jpg") }, "oldest first, and no more than needed")
    }

    // ---- :app, read as source (only CI compiles :app) ------------------------------------------------------

    private fun app(name: String): String {
        val f = java.io.File("../app/src/main/kotlin/com/malletcrafts/interiorestimate/$name")
        assertTrue(f.isFile, "the app's $name is beside :pano (${f.absolutePath})")
        return f.readText()
    }

    @Test fun `the app wires the album as section 18 says - the widened read, the branch, the Backs, the tile, the forget, and no write`() {
        val main = app("MainActivity.kt")
        assertTrue(main.contains("if (QuoteStageSync.cached(context, id)?.listed == true) {"), "the project open reads every listed project's album")
        assertTrue(app("SyncWorker.kt").contains("Phases.needsMirror(QuoteStageSync.cached(applicationContext, p.serverId)?.stage)"), "the hourly read stays")
        val album = main.indexOf("if (proj != null && albumFor != null && proj.key == albumFor) {")
        val wish = main.indexOf("if (proj != null && wishFor != null && proj.key == wishFor) {")
        assertTrue(album in 0 until wish, "the album's branch before the wish list's (index61c2.html 8271)")
        assertTrue(main.contains("BackHandler { leaveAlbum() }"))
        assertTrue(main.contains("album = albumTile)"))
        val screen = app("AlbumScreen.kt")
        assertTrue(screen.contains("BackHandler(enabled = view != null) { onView(null) }"), "the viewer's Back only while it is open (finding 12)")
        assertFalse(Regex("""import com\.malletcrafts\.interiorestimate\.pano\.AlbumPage\.""").containsMatchIn(screen + main), "AlbumPage's types referenced qualified")
        assertTrue(app("BrowseScreens.kt").contains("album?.let { a -> item { AlbumTile(a) } }"), "the tile, last in the grid")
        assertTrue(app("AlbumSync.kt").contains("AlbumImages.forgetAll(context)"), "a sign-out forgets the pictures with the mirrors")
        // K3 writes nothing: no write method, no outbox, in the code (not the comments) of either new file
        fun code(src: String) = src.replace(Regex("""/\*[\s\S]*?\*/"""), "").lines().joinToString("\n") { it.substringBefore("//") }
        for (src in listOf(screen, app("AlbumImages.kt")).map { code(it) }) {
            assertTrue(src.contains("fun "), "the comment stripper left the code")
            assertFalse(listOf("\"PUT\"", "\"POST\"", "\"PATCH\"", "AlbumQueue", "AlbumSync.take").any { it in src }, "K3 writes nothing")
        }
    }

    @Test fun `the K3 review's app fixes, read as source - no space under a work's grid, the taps on the model, the album held above Search, the cache's trim and sign-out`() {
        val screen = app("AlbumScreen.kt")
        val main = app("MainActivity.kt")
        val images = app("AlbumImages.kt")
        // finding 1: an open work's grid ends at the next chapter; only a quote group and the unfiled photos keep 8 dp
        assertFalse(screen.contains("\"wp\""), "no spacer after a work's grid")
        assertTrue(screen.contains("item(key = \"gp:\" + g.stage) { Spacer(Modifier.height(8.dp)) }"))
        assertTrue(screen.contains("item(key = \"up\") { Spacer(Modifier.height(8.dp)) }"))
        // finding 2: no line of its own for S5's more, and the Work log always the prototype's toggle
        assertFalse(screen.contains("page.more") || screen.contains("toggleable"))
        // finding 4: the model is remembered on the data alone, and a tap applies to it (K4: the queue and who is signed in
        // are data too, and the result line rides on the page as the taps do)
        assertTrue(main.contains("remember(tx, proj.title, albumItems, mirror, wishCache, projectLine, albumQueue, albumMe) {\n                AlbumPage.model("))
        assertTrue(main.contains("remember(albumModel, toggled, albumLog, albumResult) { AlbumPage.page(albumModel, toggled, albumLog, albumResult) }"))
        // finding 5: the mirror, the kept files and the list's scroll are held above the search overlay's early return
        val search = main.indexOf("    if (showSearch) {")
        assertTrue(search > 0)
        for (held in listOf("var heldMirror by remember", "var heldFiles by remember", "var albumList by remember")) {
            assertTrue(main.indexOf(held) in 0 until search, "$held above Search")
        }
        assertFalse(main.contains("var mirror by remember(stageKey)"), "no mirror state below Search")
        assertTrue(main.contains("listState = albumList,"))
        assertTrue(screen.contains("LazyColumn(modifier.fillMaxWidth(), state = listState,"))
        // finding 6: one trim rule (AlbumPage.trimmed, the temp files included), a write that throws takes its temp file,
        // and the sign-out's deletes on a thread of their own
        assertTrue(images.contains("AlbumPage.trimmed("))
        assertFalse(images.contains("!it.name.endsWith(\".part\")"), "the trim no longer skips the temp files")
        assertTrue(images.contains("catch (e: Exception) { tmp.delete(); throw e }"))
        val forget = images.substring(images.indexOf("fun forgetAll("))
        assertTrue(forget.substringBefore("\n    }").contains("Thread {"), "the deletes off the main thread")
    }

    // ---- Marathi -------------------------------------------------------------------------------------------

    @Test fun `every new line and each header line in Marathi`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val mr = page(items, approved, approvedCache, tx = Tx.MR)
        assertEquals("प्रोजेक्ट मॅनेजर म्हणून पाहत आहे", mr.header.viewingAs)
        assertEquals("अजून कोणतेही काम चालू नाही", mr.header.open)
        assertEquals("अजून कोणतेही काम चालू नाही", page(items, approved, approvedCache.copy(states = null), tx = Tx.MR).header.open)
        assertEquals("बदल विनंत्या: 1", mr.header.changeRequests)
        assertEquals("कामांची नोंद (2)", mr.header.log.toggle)
        assertEquals("कामांची नोंद (0)", page(items, null, approvedCache, tx = Tx.MR).header.log.toggle)
        val lockMr = page(emptyList(), locked, lockedCache, tx = Tx.MR)
        assertEquals("अंदाजपत्रक मंजूर होईपर्यंत लॉक", lockMr.works.first().line)
        assertEquals("ग्राहकाने अंदाजपत्रक मंजूर केल्यावर काम सुरू होते", lockMr.banner)
        val pendingPhoto = approved.copy(photos = approved.photos.map { if (it.party == Album.PARTY_VENDOR) it.copy(review = Album.REVIEW_PENDING) else it })
        assertEquals("तपासायचे: 1", page(AlbumPage.compose(pendingPhoto, emptyList(), me), pendingPhoto, approvedCache, tx = Tx.MR).header.toReview)
        assertEquals("अल्बम · Demo flat", mr.title)
        assertEquals("3 फोटो · सर्व्हेपासून हस्तांतरणापर्यंत", mr.sub)
    }

    // ---- K4: the Project Manager's writes (DESIGN-port61c.md §19) ----------------------------------------------

    private val at = Instant.parse("2026-11-09T06:30:00Z")
    private val vendorKey = "ALBUM||ALB-00000000001e"

    private fun model(mirror: View? = approved, cache: QuoteStage.Cache? = approvedCache, queue: List<Album.Op> = emptyList(), who: Me = me,
                      tx: Tx = Tx.EN, phoneOnly: Boolean = false) =
        AlbumPage.model(tx, "Demo flat", AlbumPage.compose(mirror, emptyList(), who), mirror, cache, line(cache, phoneOnly), queue, who)

    private fun op(o: AlbumWrite.Out): Album.Op = (o as AlbumWrite.Out.Queue).op

    /** S5's vendor photo on 50 awaiting review (S5's scenario reviewed it; the review undone for the PM's buttons). */
    private val pendingView = approved.copy(photos = approved.photos.map {
        if (it.party == Album.PARTY_VENDOR) it.copy(review = Album.REVIEW_PENDING, reviewBy = null, reviewByName = null, reviewAt = null) else it
    })

    @Test fun `a queued state shows at once - the chip, Open, the Work log row by this person at the tap's time, the end line closed with its day`() {
        val ip = op(AlbumWrite.state(model(), 20, Album.IN_PROGRESS, "", at))
        val done = op(AlbumWrite.state(model(queue = listOf(ip)), 140, Album.DONE, "", Instant.parse("2026-11-09T07:00:00Z")))
        val items = AlbumPage.compose(approved, emptyList(), me)
        val p = page(items, approved, approvedCache, queue = listOf(ip, done), who = me, logOpen = true)
        assertEquals("In progress", p.works.single { it.id == 20 }.stateText)
        assertEquals("In progress ▾".removeSuffix(" ▾"), p.works.single { it.id == 20 }.stateText, "the caret is the screen's, never the model's text")
        assertEquals("Open: Civil & masonry", p.header.open)
        assertEquals("Work log (4)", p.header.log.toggle)
        assertEquals(listOf("Cleaning & handover → Done", "Civil & masonry → In progress", "Demolition & site preparation → Done"),
            p.header.log.rows.take(3).map { it.head })
        assertEquals("9 Nov, 12:30 · P M", p.header.log.rows[0].sub, "this person, at the tap's own time")
        assertEquals(AlbumPage.End("Album closed · Cleaning & handover is Done", true, "9 Nov"), p.end)
        // the project line every other reader draws lays the same queue over the same store
        assertEquals("Execution · 1 in progress · 2 done", QuoteStage.projectLine(approvedCache, false, listOf(ip, done), Tx.EN, now, siteProgress = true).text)
        assertEquals(Album.IN_PROGRESS, QuoteStage.statesWith(approvedCache, listOf(ip))?.get(20)?.state)
    }

    @Test fun `a queued raise draws the chip, the note and Record at once - a queued answer moves it to the decided list`() {
        val raise = op(AlbumWrite.raise(model(), 80, Album.CrKind.ADD, "countertop added", at))
        val items = AlbumPage.compose(approved, emptyList(), me)
        val p = page(items, approved, approvedCache, queue = listOf(raise), who = me)
        val w = p.works.single { it.id == 80 }
        assertEquals("add", w.crChip)
        assertEquals("Change request · raised 9 Nov by P M · countertop added", w.crNote)
        assertEquals("Record the client's answer", w.answer)
        assertNull(w.raise)
        assertEquals("Change requests: 2", p.header.changeRequests)
        val yes = op(AlbumWrite.answer(model(queue = listOf(raise)), 80, Album.CrOutcome.APPROVED, "2026-11-09", "a call", at))
        val p2 = page(items, approved, approvedCache, queue = listOf(raise, yes), who = me)
        val w2 = p2.works.single { it.id == 80 }
        assertNull(w2.crChip)
        assertNull(w2.answer)
        assertEquals(listOf("Change approved by client · 9 Nov · add"), w2.decided)
        assertEquals("Raise change request", w2.raise, "no live request, and the work is in the amended scope")
        assertEquals("Change requests: 1", p2.header.changeRequests)
    }

    @Test fun `a queued review clears the badge, the ring, To review and the card's buttons, and the viewer says Accepted by this person`() {
        val items = AlbumPage.compose(pendingView, emptyList(), me)
        val p0 = page(items, pendingView, approvedCache, who = me)
        val c0 = p0.cards.getValue(vendorKey)
        assertEquals(listOf("awaiting review", "true", "true", "Accept", "Not for client", "Vendor review"),
            listOf(c0.badge, c0.pending.toString(), c0.review.toString(), c0.accept, c0.keep, c0.reviewGroup))
        assertEquals("To review: 1", p0.header.toReview)
        val acc = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_ACCEPTED, at))
        val p1 = page(items, pendingView, approvedCache, queue = listOf(acc), who = me)
        val c1 = p1.cards.getValue(vendorKey)
        assertEquals(listOf(null, "false", "false", null, null), listOf(c1.badge, c1.pending.toString(), c1.review.toString(), c1.accept, c1.keep))
        assertNull(p1.header.toReview)
        val v = assertNotNull(AlbumPage.shown(Tx.EN, p1, vendorKey))
        assertEquals("Accepted by P M · 9 Nov, 12:00", v.review)
        assertEquals(listOf(null, "Not for client"), listOf(v.accept, v.keep))
    }

    @Test fun `S5's row wins over the provisional one for the same id`() {
        val ip = op(AlbumWrite.state(model(), 20, Album.IN_PROGRESS, "", at))
        val s5 = Album.Entry(12, ip.id, Album.KIND_STATE, 20, Album.IN_PROGRESS, Album.NOT_STARTED, role = Album.PM, by = "pm@x", byName = "P M",
            at = "2026-11-09T07:15:00.000Z", via = "phone")
        val took = approved.copy(log = approved.log + s5)
        val p = page(AlbumPage.compose(took, emptyList(), me), took, approvedCache, queue = listOf(ip), who = me, logOpen = true)
        assertEquals("Work log (3)", p.header.log.toggle, "one row for the id, not two")
        assertEquals(12L, p.header.log.rows[0].seq)
        assertEquals("9 Nov, 12:45 · P M", p.header.log.rows[0].sub, "S5's time, not the tap's")
    }

    @Test fun `the controls per role - the PM's are where the prototype draws them, everyone else gets K3's page, with no queue the same objects`() {
        val items = AlbumPage.compose(pendingView, emptyList(), me)
        val pm = page(items, pendingView, approvedCache, who = me)
        assertTrue(pm.canWrite)
        assertTrue(pm.works.all { it.stateTap }, "every work is open at Client approved")
        assertEquals("Record the client's answer", pm.works.single { it.id == 50 }.answer)
        assertNull(pm.works.single { it.id == 50 }.raise)
        assertEquals("Raise change request", pm.works.single { it.id == 20 }.raise)
        assertTrue(pm.cards.getValue(vendorKey).review)
        assertEquals("Accept", assertNotNull(AlbumPage.shown(Tx.EN, pm, vendorKey)).accept)
        val designer = pendingView.copy(role = Album.DESIGNER, pm = "other@x")
        for ((why, mirror, who, phoneOnly) in listOf(
            Quad("a Designer", designer, me, false), Quad("no mirror", null, me, false), Quad("not on S5", pendingView, me, true),
            Quad("nobody signed in", pendingView, Me("", ""), false), Quad("signed out by a refusal", pendingView, Me("pm@x", "P M", false), false),
        )) {
            val its = AlbumPage.compose(mirror, emptyList(), who)
            val k4 = page(its, mirror, approvedCache, phoneOnly = phoneOnly, who = who)
            assertFalse(k4.canWrite, why)
            assertTrue(k4.works.none { it.stateTap || it.raise != null || it.answer != null }, why)
            assertTrue(k4.cards.values.none { it.review || it.accept != null }, why)
            assertNull(k4.header.result, why)
            // with no queue the page is K3's, field for field -- but the Progress shot button, which a Designer signed in has
            // (port 61c slice K5: staff shoot, the prototype's staff())
            assertEquals(if (why == "a Designer") AlbumPage.Fab("Progress shot", "Take a progress shot") else null, k4.shot, why)
            assertEquals(AlbumPage.page(Tx.EN, "Demo flat", its, mirror, approvedCache, line(approvedCache, phoneOnly)).copy(shot = k4.shot), k4, why)
        }
    }

    private data class Quad(val a: String, val b: View?, val c: Me, val d: Boolean)

    @Test fun `Raise only at Client approved with a baseline and no live request - Record only on a live one - neither while locked`() {
        val items = AlbumPage.compose(approved, emptyList(), me)
        val noBaseline = page(items, approved.copy(scope = null), approvedCache, who = me)
        assertTrue(noBaseline.works.none { it.raise != null }, "no baseline, no raise (scopeOf, 7469)")
        assertEquals("Record the client's answer", noBaseline.works.single { it.id == 50 }.answer)
        val revisions = page(items, approved, approvedCache.copy(stage = "Revisions"), who = me)
        assertTrue(revisions.works.none { it.raise != null || it.answer != null }, "a change request exists only after approval")
        assertTrue(revisions.works.all { it.stateTap }, "the recorded-work exemption keeps the works open")
        val lock = page(emptyList(), locked, lockedCache, who = me)
        assertTrue(lock.works.all { it.locked && !it.stateTap && it.raise == null && it.answer == null })
    }

    @Test fun `the viewer offers the other review state, never the one the photo has`() {
        fun shown(mirror: View, who: Me = me) =
            assertNotNull(AlbumPage.shown(Tx.EN, page(AlbumPage.compose(mirror, emptyList(), who), mirror, approvedCache, who = who), vendorKey))
        val accepted = shown(approved)
        assertEquals(listOf(null, "Not for client"), listOf(accepted.accept, accepted.keep))
        val kept = approved.copy(photos = approved.photos.map { if (it.party == Album.PARTY_VENDOR) it.copy(review = Album.REVIEW_INTERNAL) else it })
        assertEquals(listOf("Accept", null), shown(kept).let { listOf(it.accept, it.keep) })
        assertEquals(listOf("Accept", "Not for client"), shown(pendingView).let { listOf(it.accept, it.keep) })
        val staff = assertNotNull(AlbumPage.shown(Tx.EN, page(AlbumPage.compose(approved, emptyList(), me), approved, approvedCache, who = me),
            "ALBUM|Kitchen|ALB-000000000014"))
        assertEquals(listOf(null, null), listOf(staff.accept, staff.keep), "a staff photo is never reviewed")
        val designer = approved.copy(role = Album.DESIGNER, pm = "other@x")
        assertEquals(listOf(null, null), shown(designer).let { listOf(it.accept, it.keep) })
    }

    @Test fun `the result line after a review, gone when the photo shows another review (the K4 critic, finding 4)`() {
        val acc = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_ACCEPTED, at))
        val res = AlbumPage.Res.Review(Album.REVIEW_ACCEPTED, "ALB-00000000001e")
        val queued = model(pendingView, queue = listOf(acc))
        assertEquals("Accepted · the client sees it now", AlbumPage.resultText(Tx.EN, queued, res))
        assertEquals("Accepted · the client sees it now", AlbumPage.page(queued, result = AlbumPage.resultText(Tx.EN, queued, res)).header.result)
        // taken: S5's row says accepted, the op gone
        assertEquals("Accepted · the client sees it now", AlbumPage.resultText(Tx.EN, model(approved), res))
        // S5 won with Not for client by another PM: the photo shows another review, so the line goes
        val kept = approved.copy(photos = approved.photos.map { if (it.party == Album.PARTY_VENDOR) it.copy(review = Album.REVIEW_INTERNAL) else it })
        assertNull(AlbumPage.resultText(Tx.EN, model(kept), res))
        val keep = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_INTERNAL, at))
        assertEquals("Kept from the client", AlbumPage.resultText(Tx.EN, model(pendingView, queue = listOf(keep)), AlbumPage.Res.Review(Album.REVIEW_INTERNAL, "ALB-00000000001e")))
        assertNull(AlbumPage.resultText(Tx.EN, queued, null))
        assertNull(AlbumPage.page(queued).header.result)
    }

    @Test fun `the three sheets - titles, rows, the selected one, the Done reason only when leaving Done, the kinds and their lines, the answer's head, outcomes, today, the help and the note`() {
        val m = model()
        val st = assertNotNull(AlbumPage.stateSheet(Tx.EN, m, 10))
        assertEquals("State of Demolition & site preparation", st.title)
        assertEquals(listOf("Not started", "In progress", "On hold", "Done", "Abandoned"), st.rows.map { it.text })
        assertEquals(listOf(Album.DONE), st.rows.filter { it.selected }.map { it.state })
        assertEquals("Why change a Done work? (required)", st.reasonLabel)
        assertEquals("A reason is needed to change a Done work", st.need)
        assertEquals("Only the Project Manager sets a work's state", st.footer)
        assertNull(assertNotNull(AlbumPage.stateSheet(Tx.EN, m, 20)).reasonLabel, "only leaving Done asks why")
        val add = assertNotNull(AlbumPage.raiseSheet(Tx.EN, m, 80))
        assertEquals("Change request · Countertops", add.title)
        assertEquals(listOf("add · a work outside the approved scope comes in"), add.kinds.map { it.head + " · " + it.sub })
        assertEquals(listOf("A note the client reads", "Raise change request"), listOf(add.noteLabel, add.button))
        assertEquals(listOf("remove · a work in the approved scope comes out", "change · a work in the approved scope changes"),
            assertNotNull(AlbumPage.raiseSheet(Tx.EN, m, 20)).kinds.map { it.head + " · " + it.sub })
        val ans = assertNotNull(AlbumPage.answerSheet(Tx.EN, m, 50, at))
        assertEquals("Record the client's answer", ans.title)
        assertEquals("Waterproofing · Change request · change · second coat", ans.head)
        assertEquals(listOf("Change approved by client", "Change declined by client", "Change request withdrawn"), ans.outcomes.map { it.text })
        assertEquals(listOf("Date the client answered", "2026-11-09", "How the client answered", "a call, WhatsApp, in person"),
            listOf(ans.dateLabel, ans.today, ans.howLabel, ans.help))
        assertEquals("If approved, an add puts the work into the approved scope, a remove takes it out and a change leaves the scope as it is; declined or withdrawn changes nothing", ans.note)
        assertEquals("Record the client's answer", ans.button)
        assertEquals("client_at must be the date the client answered, as YYYY-MM-DD", Album.Refusal.CLIENT_AT_DAY.text(Tx.EN))
    }

    @Test fun `a sheet whose subject has gone has no model - the screen closes it (the K4 critic, finding 6)`() {
        val designer = model(approved.copy(role = Album.DESIGNER, pm = "other@x"))
        for (s in listOf(AlbumPage.SheetFor.State(10), AlbumPage.SheetFor.Raise(80), AlbumPage.SheetFor.Answer(50))) {
            assertNull(AlbumPage.sheet(Tx.EN, designer, s, at), "$s: not the PM (7578)")
            assertNotNull(AlbumPage.sheet(Tx.EN, model(), s, at), "$s: the PM's")
        }
        val revisions = model(cache = approvedCache.copy(stage = "Revisions"))
        assertNotNull(AlbumPage.sheet(Tx.EN, revisions, AlbumPage.SheetFor.State(10), at))
        assertNull(AlbumPage.sheet(Tx.EN, revisions, AlbumPage.SheetFor.Raise(80), at), "not approved (7520)")
        assertNull(AlbumPage.sheet(Tx.EN, revisions, AlbumPage.SheetFor.Answer(50), at), "not approved (7529)")
        // the request answered (a withdrawal queued, or S5's row from another phone): no live one, the answer sheet goes
        val gone = op(AlbumWrite.answer(model(), 50, Album.CrOutcome.WITHDRAWN, "", "", at))
        assertNull(AlbumPage.sheet(Tx.EN, model(queue = listOf(gone)), AlbumPage.SheetFor.Answer(50), at), "no live request (7529)")
        // a raise still queued is a live request: its answer sheet opens
        val raise = op(AlbumWrite.raise(model(), 80, Album.CrKind.ADD, "", at))
        assertEquals("Countertops · Change request · add", assertNotNull(AlbumPage.answerSheet(Tx.EN, model(queue = listOf(raise)), 80, at)).head)
    }

    @Test fun `every sheet text, the card's buttons and the result line in Marathi (Tx MR)`() {
        val m = model(pendingView, tx = Tx.MR)
        val st = assertNotNull(AlbumPage.stateSheet(Tx.MR, m, 10))
        assertEquals("तोडकाम व साइट तयारी ची स्थिती", st.title)
        assertEquals(listOf("सुरू झाले नाही", "चालू आहे", "थांबवलेले", "पूर्ण", "सोडून दिलेले"), st.rows.map { it.text })
        assertEquals("पूर्ण झालेले काम का बदलायचे? (आवश्यक)", st.reasonLabel)
        assertEquals("पूर्ण झालेले काम बदलण्यासाठी कारण आवश्यक आहे", st.need)
        assertEquals("कामाची स्थिती फक्त प्रोजेक्ट मॅनेजर ठरवतो", st.footer)
        val add = assertNotNull(AlbumPage.raiseSheet(Tx.MR, m, 80))
        assertEquals("बदल विनंती · काउंटरटॉप", add.title)
        assertEquals(listOf("समावेश", "मंजूर स्कोपबाहेरचे काम स्कोपमध्ये येते"), listOf(add.kinds.single().head, add.kinds.single().sub))
        assertEquals(listOf("ग्राहक वाचेल अशी नोंद", "बदल विनंती नोंदवा"), listOf(add.noteLabel, add.button))
        assertEquals(listOf("वगळणे · मंजूर स्कोपमधील काम स्कोपमधून वगळले जाते", "बदल · मंजूर स्कोपमधील कामात बदल होतो"),
            assertNotNull(AlbumPage.raiseSheet(Tx.MR, m, 20)).kinds.map { it.head + " · " + it.sub })
        val ans = assertNotNull(AlbumPage.answerSheet(Tx.MR, m, 50, at))
        assertEquals("ग्राहकाचे उत्तर नोंदवा", ans.title)
        assertEquals("वॉटरप्रूफिंग · बदल विनंती · बदल · second coat", ans.head, "the note as typed")
        assertEquals(listOf("ग्राहकाने बदल मंजूर केला", "ग्राहकाने बदल नाकारला", "बदल विनंती मागे घेतली"), ans.outcomes.map { it.text })
        assertEquals(listOf("ग्राहकाने उत्तर दिल्याची तारीख", "ग्राहकाने उत्तर कसे दिले", "फोन, व्हॉट्सॲप, प्रत्यक्ष भेट"), listOf(ans.dateLabel, ans.howLabel, ans.help))
        assertEquals("मंजूर झाल्यास: समावेशात काम मंजूर स्कोपमध्ये येते, वगळण्यात ते स्कोपमधून जाते आणि बदलात स्कोप तसाच राहतो; नाकारल्यास किंवा मागे घेतल्यास काहीच बदलत नाही", ans.note)
        assertEquals("ग्राहकाने उत्तर दिल्याची तारीख वर्ष-महिना-दिवस या क्रमाने हवी", Album.Refusal.CLIENT_AT_DAY.text(Tx.MR))
        val c = m.base.cards.getValue(vendorKey)
        assertEquals(listOf("स्वीकारा", "ग्राहकासाठी नाही", "व्हेंडर तपासणी"), listOf(c.accept, c.keep, c.reviewGroup))
        val w = m.base.works.single { it.id == 50 }
        assertEquals("ग्राहकाचे उत्तर नोंदवा", w.answer)
        assertEquals("बदल विनंती नोंदवा", m.base.works.single { it.id == 20 }.raise)
        val acc = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_ACCEPTED, at))
        val res = AlbumPage.Res.Review(Album.REVIEW_ACCEPTED, "ALB-00000000001e")
        assertEquals("स्वीकारला · आता ग्राहकाला दिसतो", AlbumPage.resultText(Tx.MR, model(pendingView, queue = listOf(acc), tx = Tx.MR), res))
        val keep = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_INTERNAL, at))
        assertEquals("ग्राहकापासून राखून ठेवला",
            AlbumPage.resultText(Tx.MR, model(pendingView, queue = listOf(keep), tx = Tx.MR), AlbumPage.Res.Review(Album.REVIEW_INTERNAL, "ALB-00000000001e")))
    }

    @Test fun `K4's controls sit in K3's slots, read as source - nothing K3 drew moved`() {
        val screen = app("AlbumScreen.kt")
        // the chip: the prototype's button for the PM, its caret aria-hidden, the plain span for everyone else
        assertTrue(screen.contains("StateChip(w) { onSheet(AlbumPage.SheetFor.State(w.id)) }"))
        assertTrue(screen.contains("if (w.stateTap) Modifier.clickable(role = Role.Button, onClick = onTap) else Modifier"))
        assertTrue(screen.contains("if (w.stateTap) Text(\" ▾\""))
        // an open work's body: Payment, the request's note, Record or Raise, then the decided list
        val body = screen.substring(screen.indexOf("private fun WorkBody("))
        val order = listOf("w.payment", "w.crNote?.let", "w.answer?.let", "w.raise?.let", "if (w.decided.isNotEmpty())").map { body.indexOf(it) }
        assertTrue(order.all { it > 0 } && order == order.sorted(), order.toString())
        // the header: the result line after the project line and before the Work log
        val head = screen.substring(screen.indexOf("private fun AlbumHeader("))
        assertTrue(head.indexOf("Text(h.line") in 0 until head.indexOf("h.result?.let") && head.indexOf("h.result?.let") < head.indexOf("val log = h.log"))
        // the grid stretches its row and the card fills its cell; a pending cell keeps its card above the 40 dp buttons
        assertTrue(screen.contains("Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = 8.dp, end = 8.dp"))
        assertTrue(screen.contains("for (k in row) Box(Modifier.weight(1f).fillMaxHeight()) { card(k) }"))
        assertTrue(screen.contains("CardBody(project, page, key, localPath, onView, Modifier.fillMaxHeight())"))
        assertEquals(2, Regex("""fillMaxWidth\(\)\.height\(40\.dp\)""").findAll(screen).count())
        // the viewer: the other review state after the review line, 32 dp text buttons
        val facts = screen.substring(screen.indexOf("private fun ViewerFacts("))
        assertTrue(facts.indexOf("s.review?.let") in 0 until facts.indexOf("s.accept?.let"))
        assertTrue(facts.contains("Modifier.height(32.dp)"))
        // K3's slots stay: the body's 84 dp for K5's FAB, nothing under a work's grid
        assertTrue(screen.contains("contentPadding = PaddingValues(bottom = 84.dp)"))
        assertFalse(screen.contains("\"wp\""))
        val sheets = app("AlbumSheets.kt")
        for (f in listOf("fun AlbumStateSheet(", "fun AlbumRaiseSheet(", "fun AlbumAnswerSheet(")) assertTrue(sheets.contains(f), f)
        assertTrue(sheets.contains("is AlbumWrite.Out.Refused) need = true"))
        assertTrue(sheets.contains("if (out is AlbumWrite.Out.Refused) err = out.why.text(tx)"))
        // each sheet opens whole, as `.sheet3` is drawn, never material3's half-open default (the K4 review, finding 1)
        // K5 adds Which room? (AlbumRoomSheet), opening whole as the three do
        assertEquals(4, Regex("""ModalBottomSheet\(""").findAll(sheets).count())
        assertEquals(4, Regex("""ModalBottomSheet\(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState\(skipPartiallyExpanded = true\)\)""")
            .findAll(sheets).count())
    }

    @Test fun `the outbox and its drain, read as source - the login's session only, the taps REPLACE, the catch-up spares a running pass, the answer before the removal`() {
        val outbox = app("AlbumOutbox.kt")
        fun code(src: String) = src.replace(Regex("""/\*[\s\S]*?\*/"""), "").lines().joinToString("\n") { it.substringBefore("//") }
        val c = code(outbox)
        assertFalse(c.contains("S5Auth"), "never the legacy ERP key: S5 would store its owner as `by`")
        assertTrue(c.contains("S5Session.cookieFor(context, login, epoch)"))
        assertTrue(c.contains("S5Session.relogin(context, asLogin = login, atEpoch = epoch)"))
        assertTrue(c.contains("stopped = { cancelled() || !pinned() }"))
        assertTrue(c.contains("if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP"))
        assertTrue(c.contains("it.state == WorkInfo.State.RUNNING"))
        assertTrue(c.contains("if (!running) enqueue(context, p, replace = true)"))
        val commit = c.substring(c.indexOf("private fun commit("))
        assertTrue(commit.indexOf("AlbumSync.take(") in 0 until commit.indexOf("AlbumQueue.apply("), "the answer onto the phone before the op leaves")
        assertTrue(commit.indexOf("QuoteStage.workCopy(") in 0 until commit.indexOf("AlbumQueue.apply("))
        assertTrue(c.contains("AlbumWrite.atAdd(op, seen, s.queue, AlbumSync.mirror(context, project))"))
        assertTrue(c.contains("prefs(context).edit().putString(KEY, raw).commit()"))
        assertTrue(app("SyncWorker.kt").let { it.indexOf("WorkRefile.sweep(applicationContext, store)") in 0 until it.indexOf("AlbumOutbox.enqueueAll(applicationContext)") })
        assertTrue(app("QuoteStageSync.kt").contains("if (local) emptyList() else AlbumOutbox.queued(context, stageKey), tx, Instant.now())"))
        // the screen: the queue read first, then the mirror, both held above Search with their key
        val main = app("MainActivity.kt")
        val effect = main.substring(main.indexOf("LaunchedEffect(stageKey, albumTick, dataTick, outboxTick, albumMe.user) {"))
        assertTrue(effect.indexOf("AlbumOutbox.queued(context, k)") in 0 until effect.indexOf("AlbumSync.mirror(context, k)"))
        val search = main.indexOf("    if (showSearch) {")
        for (held in listOf("var heldQueue by remember", "var albumSheet by remember", "var albumRes by remember")) {
            assertTrue(main.indexOf(held) in 0 until search, "$held above Search")
        }
        assertTrue(main.contains("if (out !is AlbumWrite.Out.Refused) albumSheet = null"))
        assertTrue(main.contains("LaunchedEffect(sheetFor, sheetModel == null) { if (sheetFor != null && sheetModel == null) albumSheet = null }"))
        // the mirror file is written whole: a temp file renamed over it
        assertTrue(app("AlbumSync.kt").contains("if (!tmp.renameTo(f)) {"))
        // the five readers of the states take the queue (QuoteStageSync.states), none the store's copy bare
        assertFalse(main.contains("fileCache?.states") || main.contains("capCache?.states"))
    }

    // ---- K5: the progress shot (DESIGN-port61c.md §20) -----------------------------------------------------------

    private val shotAt = Instant.parse("2026-11-09T06:31:00Z")
    private val shot = AlbumWrite.Shot("ALB-00000000a001", 90, "Kitchen", "units in")
    private val shotOp = AlbumWrite.shotOp(shot, shotAt)
    private val shotKey = "ALBUM|Kitchen|ALB-00000000a001"

    /** The model as MainActivity builds it since K5: the items composed WITH this login's queue. */
    private fun shotModel(mirror: View? = approved, cache: QuoteStage.Cache? = approvedCache, queue: List<Album.Op> = emptyList(), who: Me = me,
                          local: List<Local> = emptyList(), tx: Tx = Tx.EN, phoneOnly: Boolean = false) =
        AlbumPage.model(tx, "Demo flat", AlbumPage.compose(mirror, local, who, queue), mirror, cache, line(cache, phoneOnly), queue, who)

    @Test fun `a queued shot shows at once - its card by this person at its shutter, in its work, room and caption, its chapter counting it, the tile counting it`() {
        val items = AlbumPage.compose(approved, emptyList(), me, listOf(shotOp))
        val it = items.single { p -> p.id == shot.id }
        assertEquals(Source.ALBUM, it.source)
        assertTrue(it.queued)
        assertEquals(90, it.work)
        assertEquals("Kitchen", it.room)
        assertEquals("units in", it.caption)
        assertEquals("pm@x", it.by)
        assertEquals("P M", it.byName)
        assertEquals("2026-11-09T06:31:00Z", it.at, "the shutter's instant")
        assertEquals(Album.PARTY_STAFF, it.party)
        assertEquals(Pic.AlbumJpeg(shot.id), AlbumPage.pic(it, false), "its picture is the shot on the phone (AlbumImages looks there first)")
        val p = page(items, approved, approvedCache, queue = listOf(shotOp), who = me)
        val ch = p.works.single { w -> w.id == 90 }
        assertTrue(shotKey in ch.items)
        assertEquals("1 photo · last photo 9 Nov", ch.line)
        val card = p.cards.getValue(shotKey)
        assertEquals("P M", card.who)
        assertEquals(Album.whenOf(Tx.EN, "2026-11-09T06:31:00Z"), card.whenText)
        assertEquals("Kitchen", card.room)
        assertEquals("Modular furniture, factory-made", card.work)
        val before = AlbumPage.tile(Tx.EN, "Demo flat", approved, line(approvedCache), AlbumPage.compose(approved, emptyList(), me))
        assertEquals(before.count + 1, AlbumPage.tile(Tx.EN, "Demo flat", approved, line(approvedCache), items).count, "the tile counts it")
    }

    @Test fun `S5's row with bytes stands for it, and the record answer's row at bytes 0 never doubles it`() {
        val row = Album.Photo(shot.id, 90, "2026-11-09T06:35:00Z", room = "Kitchen", caption = "units in", role = Album.PM, by = "pm@x", byName = "P M",
            via = "phone", clientAt = "2026-11-09T06:31:00Z")
        // the record answered (bytes 0, AlbumSync.take): the queued shot alone, never two
        val recorded = approved.copy(photos = approved.photos + row)
        val a = AlbumPage.compose(recorded, emptyList(), me, listOf(shotOp.copy(recorded = true))).filter { it.id == shot.id }
        assertEquals(1, a.size)
        assertTrue(a.single().queued)
        // the JPEG landed: S5's row stands for it, and the queued op (gone a moment later) never doubles it
        val landed = approved.copy(photos = approved.photos + row.copy(bytes = 10))
        val b = AlbumPage.compose(landed, emptyList(), me, listOf(shotOp.copy(recorded = true))).filter { it.id == shot.id }
        assertEquals(1, b.size)
        assertFalse(b.single().queued)
        assertEquals("2026-11-09T06:31:00Z", b.single().at, "at its client_at, as the queued shot was: no card's time moves")
        // a bytes-0 row with no op behind it (a record whose JPEG was refused) is never listed: S5 lists none
        assertTrue(AlbumPage.compose(recorded, emptyList(), me).none { it.id == shot.id })
    }

    @Test fun `a single photo is one item - claimed by its capture whether S5 or the outbox holds it - and its picture is the album photo once the kept file has gone`() {
        val dev = "MCAP-0a1b2c3d4e5f"
        val pid = "ALB-0a1b2c3d4e5f"
        val row = local(dev, work = 90, kind = "Photo")
        val single = assertNotNull(AlbumWrite.single(dev, 90, "Kitchen", row.createdAt))
        val onS5 = approved.copy(photos = approved.photos + Album.Photo(pid, 90, "2026-11-09T07:00:00Z", room = "Kitchen", role = Album.PM,
            by = "pm@x", byName = "P M", bytes = 10))
        for ((why, mirror, queue) in listOf(Triple("S5 holds it", onS5, emptyList()), Triple("the outbox holds it", approved, listOf(single)),
            Triple("both", onS5, listOf(single)))) {
            val items = AlbumPage.compose(mirror, listOf(row), me, queue)
            val mine = items.filter { it.id == dev || it.id == pid }
            assertEquals(1, mine.size, why)
            val it = mine.single()
            assertEquals(Source.PHONE, it.source, why)
            assertEquals(dev, it.id, why)
            assertEquals(pid, it.album, why)
            assertEquals(90, it.work, "$why: filed by the phone")
            assertEquals(Pic.OnPhone(dev), AlbumPage.pic(it, true), why)
            assertEquals(Pic.AlbumJpeg(pid), AlbumPage.pic(it, false), "$why: the kept file gone (the ERP leg deletes it), the album photo")
        }
        // neither holds it: the phone's alone, and with no kept file the plain block
        val alone = AlbumPage.compose(approved, listOf(row), me).single { it.id == dev }
        assertNull(alone.album)
        assertEquals(Pic.None, AlbumPage.pic(alone, false))
        // a 360's device id claims no album photo
        val pano = AlbumPage.compose(onS5, listOf(local(dev, work = 90, kind = "360")), me)
        assertTrue(pano.any { it.id == pid && it.source == Source.ALBUM }, "a 360 is no single photo")
    }

    @Test fun `an album photo is shown at its client_at, never after S5's at, and a quote-journey shot sits in its shutter's group`() {
        val early = Album.Photo("ALB-00000000a002", 90, "2026-11-09T12:30:00Z", role = Album.PM, by = "pm@x", bytes = 10, clientAt = "2026-11-09T04:30:00Z")
        val ahead = early.copy(id = "ALB-00000000a003", clientAt = "2026-11-10T04:30:00Z")
        val junk = early.copy(id = "ALB-00000000a004", clientAt = "yesterday")
        val items = AlbumPage.compose(approved.copy(photos = approved.photos + early + ahead + junk), emptyList(), me)
        assertEquals("2026-11-09T04:30:00Z", items.single { it.id == early.id }.at, "taken offline at 10:00 IST, received at 18:00")
        assertEquals("2026-11-09T12:30:00Z", items.single { it.id == ahead.id }.at, "a clock ahead of S5 is capped at S5's at")
        assertEquals("2026-11-09T12:30:00Z", items.single { it.id == junk.id }.at, "a client_at that is no instant")
        // a quote-journey shot taken between Vendor quoted (05:16:04.180) and Estimated (.181) and received after approval
        val q = Album.Photo("ALB-00000000a005", 0, "2026-11-09T12:30:00Z", role = Album.PM, by = "pm@x", bytes = 10, clientAt = "2026-11-03T05:16:04.180500Z")
        val its = AlbumPage.compose(approved.copy(photos = approved.photos + q), emptyList(), me)
        val p = page(its, approved, approvedCache)
        assertEquals("Vendor quoted", p.groupOf["ALBUM||ALB-00000000a005"], "quoteAt of the shutter, as the prototype's addShot stamps the shot at the tap")
    }

    @Test fun `the button per person - staff signed in on a project S5 lists, a Designer included - none with no sign-in, after a refused renewal, before the album's first read, on a project S5 does not list, for a vendor or a client`() {
        val fab = AlbumPage.Fab("Progress shot", "Take a progress shot")
        assertEquals(fab, page(AlbumPage.compose(approved, emptyList(), me), approved, approvedCache, who = me).shot)
        val designer = approved.copy(role = Album.DESIGNER, pm = "other@x")
        assertEquals(fab, page(AlbumPage.compose(designer, emptyList(), me), designer, approvedCache, who = me).shot, "the prototype's staff()")
        assertEquals(fab, page(AlbumPage.compose(locked, emptyList(), me), locked, lockedCache, who = me).shot, "before approval too: the Quote journey's")
        for ((why, mirror, who, phoneOnly) in listOf(
            Quad("no sign-in", approved, Me("", ""), false), Quad("a refused renewal", approved, Me("pm@x", "P M", false), false),
            Quad("before the album's first read", null, me, false), Quad("a project S5 does not list", approved, me, true),
            Quad("a vendor", view(S5Album.GET_VENDOR), me, false), Quad("a client", view(S5Album.GET_CLIENT), me, false),
        )) {
            assertNull(page(AlbumPage.compose(mirror, emptyList(), who), mirror, approvedCache, phoneOnly = phoneOnly, who = who).shot, why)
            assertFalse(AlbumPage.canShoot(mirror, phoneOnly, who), why)
        }
    }

    @Test fun `the camera - WORK read-only with the lock while locked, else the work or Pick the work and tap to change - ROOM the room or Whole project - the shutter a tap only with a filing`() {
        val lm = shotModel(locked, lockedCache)
        val lc = assertNotNull(AlbumPage.camera(Tx.EN, lm, assertNotNull(AlbumWrite.openCam(lm))))
        assertEquals(AlbumPage.CamRow("WORK", "Quote journey", "· locked until the client approves the estimate", tap = false, dim = true), lc.work)
        assertEquals(AlbumPage.CamRow("ROOM", "Whole project", null, tap = true, dim = false), lc.room)
        assertTrue(lc.shutter, "the Quote journey takes the shot")
        assertEquals("Progress shot", lc.pane)
        assertEquals("Caption (optional)", lc.captionLabel)
        assertEquals("Take the photo", lc.shutterAria)
        assertEquals("Cancel", lc.cancel)
        val m = shotModel()
        val pick = assertNotNull(AlbumPage.camera(Tx.EN, m, AlbumPage.Cam(null, null)))
        assertEquals(AlbumPage.CamRow("WORK", "Pick the work", "tap to change", tap = true, dim = false), pick.work)
        assertFalse(pick.shutter, "Pick the work: the same circle, no tap")
        assertNull(pick.pick)
        val on90 = assertNotNull(AlbumPage.camera(Tx.EN, m, AlbumPage.Cam(90, "Kitchen", "units in")))
        assertEquals(AlbumPage.CamRow("WORK", "Modular furniture, factory-made", "tap to change", tap = true, dim = false), on90.work)
        assertEquals("Kitchen", on90.room.value)
        assertEquals("units in", on90.caption)
        assertTrue(on90.shutter)
        assertEquals(90, on90.pick)
        assertNull(on90.sheet)
        assertEquals(AlbumPage.CamSheet.WORK, assertNotNull(AlbumPage.camera(Tx.EN, m, AlbumPage.Cam(90, null, sheet = AlbumPage.CamSheet.WORK))).sheet)
        // no camera for anybody who cannot shoot: the screen then closes it (ov(), 7576)
        assertNull(AlbumPage.camera(Tx.EN, shotModel(view(S5Album.GET_VENDOR)), AlbumPage.Cam(90, null)))
        assertNull(AlbumPage.camera(Tx.EN, shotModel(who = Me("pm@x", "P M", false)), AlbumPage.Cam(90, null)))
        // Which work?'s states are the overlaid ones
        val s20 = op(AlbumWrite.state(model(), 20, Album.IN_PROGRESS, "", at))
        assertEquals(Album.IN_PROGRESS, AlbumPage.shootStates(shotModel(queue = listOf(s20)))!![20]?.state)
        assertNull(AlbumPage.shootStates(shotModel(mirror = null)))
    }

    @Test fun `Which room - the rooms in order, Whole project last, the picked one selected`() {
        val rooms = listOf("Living Room", "Kitchen", "Bedroom 4")
        val s = AlbumPage.roomSheet(Tx.EN, AlbumPage.Cam(90, "Kitchen"), rooms)
        assertEquals("Which room?", s.title)
        assertEquals(listOf(AlbumPage.RoomRow("Living Room", "Living Room", false), AlbumPage.RoomRow("Kitchen", "Kitchen", true),
            AlbumPage.RoomRow("Bedroom 4", "Bedroom 4", false), AlbumPage.RoomRow(null, "Whole project", false)), s.rows)
        assertEquals(listOf(false, false, false, true), AlbumPage.roomSheet(Tx.EN, AlbumPage.Cam(90, null), rooms).rows.map { it.selected })
        assertEquals(listOf(AlbumPage.RoomRow(null, "Whole project", true)), AlbumPage.roomSheet(Tx.EN, AlbumPage.Cam(90, null), emptyList()).rows)
    }

    @Test fun `the result line Progress shot filed at the work, the Quote journey for 0, gone when S5 dropped the shot - a review's line still K4's`() {
        val m = shotModel(queue = listOf(shotOp))
        assertEquals("Progress shot filed at Modular furniture, factory-made", AlbumPage.resultText(Tx.EN, m, AlbumPage.Res.Filed(90, shot.id)))
        assertEquals("Progress shot filed at Modular furniture, factory-made", AlbumPage.page(m, result = AlbumPage.resultText(Tx.EN, m, AlbumPage.Res.Filed(90, shot.id))).header.result)
        val q0 = AlbumWrite.shotOp(AlbumWrite.Shot("ALB-00000000a006", 0, null, ""), shotAt)
        assertEquals("Progress shot filed at Quote journey", AlbumPage.resultText(Tx.EN, shotModel(queue = listOf(q0)), AlbumPage.Res.Filed(0, q0.photo)))
        // S5 dropped it (its op gone to `dropped`, no row with bytes): the album no longer holds it -- no line, no words
        assertNull(AlbumPage.resultText(Tx.EN, shotModel(), AlbumPage.Res.Filed(90, shot.id)))
        // landed: S5's row stands for it, and the line stays
        val landed = approved.copy(photos = approved.photos + Album.Photo(shot.id, 90, "2026-11-09T06:35:00Z", by = "pm@x", bytes = 10))
        assertEquals("Progress shot filed at Modular furniture, factory-made", AlbumPage.resultText(Tx.EN, shotModel(landed), AlbumPage.Res.Filed(90, shot.id)))
        // a review's line is K4's, unchanged
        val acc = op(AlbumWrite.review(model(pendingView), vendorKey, Album.REVIEW_ACCEPTED, at))
        assertEquals("Accepted · the client sees it now",
            AlbumPage.resultText(Tx.EN, model(pendingView, queue = listOf(acc)), AlbumPage.Res.Review(Album.REVIEW_ACCEPTED, "ALB-00000000001e")))
    }

    @Test fun `every camera text in Marathi (Tx MR)`() {
        val lm = shotModel(locked, lockedCache, tx = Tx.MR)
        assertEquals(AlbumPage.Fab("कामाचा फोटो", "कामाचा फोटो काढा"), lm.base.shot)
        val lc = assertNotNull(AlbumPage.camera(Tx.MR, lm, AlbumPage.Cam(0, null)))
        assertEquals(AlbumPage.CamRow("काम", "कोटेशनचा प्रवास", "· ग्राहकाने अंदाजपत्रक मंजूर करेपर्यंत लॉक", tap = false, dim = true), lc.work)
        assertEquals(AlbumPage.CamRow("खोली", "संपूर्ण प्रोजेक्ट", null, tap = true, dim = false), lc.room)
        assertEquals("कामाचा फोटो", lc.pane)
        assertEquals("कॅप्शन (हवे असल्यास)", lc.captionLabel)
        assertEquals("फोटो काढा", lc.shutterAria)
        assertEquals("रद्द करा", lc.cancel)
        val m = shotModel(tx = Tx.MR)
        assertEquals(AlbumPage.CamRow("काम", "काम निवडा", "बदलण्यासाठी टॅप करा", tap = true, dim = false), AlbumPage.camera(Tx.MR, m, AlbumPage.Cam(null, null))!!.work)
        val on90 = assertNotNull(AlbumPage.camera(Tx.MR, m, AlbumPage.Cam(90, "Kitchen")))
        assertEquals("मॉड्युलर फर्निचर, कारखान्यात बनवलेले", on90.work.value)
        assertEquals("किचन", on90.room.value)
        val rs = AlbumPage.roomSheet(Tx.MR, AlbumPage.Cam(90, "Kitchen"), listOf("Living Room", "Kitchen"))
        assertEquals("कोणती खोली?", rs.title)
        assertEquals(listOf("हॉल", "किचन", "संपूर्ण प्रोजेक्ट"), rs.rows.map { it.text })
        val q0 = AlbumWrite.shotOp(AlbumWrite.Shot("ALB-00000000a006", 0, null, ""), shotAt)
        assertEquals("कामाचा फोटो \"कोटेशनचा प्रवास\" मध्ये ठेवला",
            AlbumPage.resultText(Tx.MR, shotModel(queue = listOf(q0), tx = Tx.MR), AlbumPage.Res.Filed(0, q0.photo)))
        assertEquals("कामाचा फोटो \"मॉड्युलर फर्निचर, कारखान्यात बनवलेले\" मध्ये ठेवला",
            AlbumPage.resultText(Tx.MR, shotModel(queue = listOf(shotOp), tx = Tx.MR), AlbumPage.Res.Filed(90, shot.id)))
    }

    @Test fun `K5's app, read as source - the button in the end padding, the camera over the album, its sheets over the album, the shot's file and its op`() {
        val screen = app("AlbumScreen.kt")
        fun code(src: String) = src.replace(Regex("""/\*[\s\S]*?\*/"""), "").lines().joinToString("\n") { it.substringBefore("//") }
        // the button over the chapters, bottom end, 16 dp in (12 in landscape), in K3's 84 dp end padding, its TalkBack the aria-label
        assertTrue(screen.contains("contentPadding = PaddingValues(bottom = 84.dp)"))
        assertTrue(screen.contains("shot?.let { ShotFab(it, onShot, Modifier.align(Alignment.BottomEnd).padding(16.dp)) }"))
        assertTrue(screen.contains("shot?.let { ShotFab(it, onShot, Modifier.align(Alignment.BottomEnd).padding(12.dp)) }"))
        assertTrue(screen.contains("icon = { Icon(painterResource(R.drawable.ic_mcft_cam), contentDescription = null) },"))
        assertTrue(screen.contains("clearAndSetSemantics { contentDescription = f.aria; role = Role.Button; onClick { onShot(); true } }"))
        // the camera over the album after the viewer, its Back composed after the viewer's, and NOT while a sheet is open
        val c = code(screen)
        assertTrue(c.indexOf("BackHandler(enabled = view != null)") in 0 until c.indexOf("BackHandler(enabled = camera != null && camera.sheet == null) { onCamCancel() }"))
        assertTrue(c.indexOf("AlbumViewer(project, page, shown") in 0 until c.indexOf("AlbumCamera(camera, landscape,"))
        assertTrue(c.contains("if (camera != null && camera.sheet == null) {"), "the camera is not drawn while its sheet is (the K5 critic, finding 7)")
        // the two sheets, over the album, each opening whole
        assertTrue(c.contains("AlbumPage.CamSheet.WORK -> WorkSheet(current = cam.pick, states = camStates, onPick = onPickWork,"))
        assertTrue(c.contains("onDismiss = onCamSheetGone, skipPartiallyExpanded = true)"))
        assertTrue(c.contains("AlbumPage.CamSheet.ROOM -> roomSheet?.let { AlbumRoomSheet(it, onPick = onPickRoom, onDismiss = onCamSheetGone) }"))
        val tree = app("TreeShell.kt")
        assertTrue(tree.contains("ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)) {"))
        assertTrue(tree.contains("skipPartiallyExpanded: Boolean = false,"), "the Which work? of the Capture 360 sheet's WORK row and of a photo's WORK line keep the default")
        // the camera draws the model and nothing of its own
        val cam = code(app("AlbumCamera.kt"))
        assertFalse(Regex("""Text\("""" ).containsMatchIn(cam), "no literal text in the camera")
        assertTrue(cam.contains("semantics { paneTitle = model.pane }"))
        assertTrue(cam.contains("if (enabled) onClick { onShutter(); true } else disabled()"))
        // MainActivity: the camera's file through the FileProvider's shots/, the pending shot in saved state, filed from it alone
        val main = app("MainActivity.kt")
        assertTrue(main.contains("var albumPending by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }"))
        assertTrue(main.contains("context, AppIdentity.FILE_AUTHORITY, AlbumShots.rawFile(context, shot.id))"))
        assertTrue(main.contains("albumPending = AlbumWrite.Pending(k, albumMe.user, shot).saved()"))
        assertTrue(main.contains("val pend = AlbumWrite.Pending.of(albumPending)"))
        val filed = main.substring(main.indexOf("AlbumShots.file(context, pend, java.time.Instant.now()) { queued ->"))
        assertTrue(filed.indexOf("if (queued) {") in 0 until filed.indexOf("Album.chapterOf(pend.shot.work)?.let { albumOpen[it] = true }"),
            "the chapter opens and the line is set only once the op is queued (finding 2); chapterOf is an Int?, so a ?.let (finding 10)")
        assertFalse(main.contains("albumOpen[Album.chapterOf("), "albumOpen[Album.chapterOf(work)] = true does not compile (finding 10)")
        assertTrue(main.contains("remember(mirror, albumLocal, albumMe, albumQueue) { AlbumPage.compose(mirror, albumLocal, albumMe, albumQueue) }"))
        assertTrue(main.contains("if (key == AlbumOutbox.KEY_ROWS) reload()"), "the drain's row changes reach the screens (finding 6)")
        assertTrue(main.contains("if (w != cap.work || row.state != cap.state) navCapture = cap.copy(work = w, state = row.state)"))
        // the shot written before it is queued, on the process's scope (finding 2)
        val shots = code(app("AlbumShots.kt"))
        val file = shots.substring(shots.indexOf("fun file("))
        assertTrue(file.indexOf("write(app, raw, pending.shot.id)") in 0 until file.indexOf("AlbumOutbox.add("))
        assertTrue(shots.contains("private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)"))
        assertTrue(shots.contains("ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)"))
        assertTrue(shots.contains("b.compress(Bitmap.CompressFormat.JPEG, q, out)"))
        assertTrue(shots.contains("if (!tmp.renameTo(dest))"), "a temp file renamed into place")
        // ingest queues the single photo's album op only after approval, for a project S5 lists, signed in (inside the batch's map: one
        // level deeper than before the gallery upload took several photos at once)
        assertTrue(main.contains("if (fileApproved && albumKey != null && login.isNotEmpty() && S5Session.signedIn(context)) {\n                            val op = AlbumWrite.single(id, workNow, r, shotAt)"))
        // the re-file of a single photo goes through the outbox's lock in tap order; the delete unqueues it
        assertTrue(main.contains("AlbumOutbox.refileSingle(context, key, login, cap.deviceId, from, work, landed)"))
        assertTrue(main.contains("scope.launch(Dispatchers.IO) { AlbumOutbox.unqueuePhoto(context, photoId) }"))
    }

    @Test fun `K5's drain, read as source - every step sent, the JPEG as image-jpeg exactly, NO_FILE, the commit's steps around the apply, forgetAll leaving the shots`() {
        fun code(src: String) = src.replace(Regex("""/\*[\s\S]*?\*/"""), "").lines().joinToString("\n") { it.substringBefore("//") }
        val outbox = code(app("AlbumOutbox.kt"))
        assertFalse(outbox.contains("K4_STEPS") || outbox.contains("pass.held"), "no K4 hold left")
        val send = outbox.substring(outbox.indexOf("private fun send("), outbox.indexOf("private fun commit("))
        assertTrue(send.contains("type = rq.contentType\n"), "the JPEG as image/jpeg exactly, no charset")
        assertTrue(send.contains("return AlbumQueue.Sent(AlbumQueue.NO_FILE, null)"))
        val commit = outbox.substring(outbox.indexOf("private fun commit("))
        val take = commit.indexOf("AlbumSync.take(")
        val rows = commit.indexOf("singlePhotoRow(context, op, landed, AlbumQueue.refiledBack(op, v, reply))")
        val apply = commit.indexOf("AlbumQueue.apply(")
        val adopt = commit.indexOf("if (landed) AlbumImages.adopt(context, project, op.photo)")
        assertTrue(commit.indexOf("AlbumQueue.seeded(op, v, reply0,") in 0 until take, "a landed JPEG's whole row (finding 4)")
        assertTrue(take in 0 until rows && rows < apply, "S5's rows, then the capture row, before the apply")
        assertTrue(apply in 0 until adopt, "the shot moves into the cache AFTER the apply (finding 3)")
        assertTrue(outbox.contains("AlbumShots.trim(context, allOrNull(context)?.let { AlbumQueue.heldPhotos(it) })"), "an unreadable outbox trims nothing (finding 5)")
        assertTrue(outbox.contains("private val serial = java.util.concurrent.Executors.newSingleThreadExecutor()"), "the re-files in tap order (finding 1)")
        // AlbumImages: the shot first, then the cache, then S5
        val images = code(app("AlbumImages.kt"))
        val fetch = images.substring(images.indexOf("suspend fun fetch("))
        assertTrue(fetch.indexOf("AlbumShots.fileOf(context, pic.id)") in 0 until fetch.indexOf("val f = fileOf(context, project, pic)"))
        assertTrue(images.contains("fun adopt(context: Context, project: String, id: String) {"))
        // forgetAll deletes the mirror files, never under album/shots
        assertTrue(app("AlbumSync.kt").contains("runCatching { dir(context).listFiles()?.filter { it.isFile }?.forEach { it.delete() } }"))
        // SyncWorker's (c2) passes over a single photo whose album op is held
        val sync = app("SyncWorker.kt")
        val c2 = sync.substring(sync.indexOf("val notPhoto = "))
        assertTrue(c2.indexOf("if (c.kind != \"360\" && AlbumOutbox.holdsPhoto(ctx, Album.photoIdOf(c.deviceId))) {") in 0 until c2.indexOf("val why = "))
        // K4's hold is gone everywhere in :pano too
        val pano = java.io.File("src/main/kotlin/com/malletcrafts/interiorestimate/pano")
        assertTrue(pano.walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }.none { code(it.readText()).contains("K4_STEPS") })
    }

    @Test fun `the K5 review's app fixes, read as source - the single photo filed from its row at the add, its sync after it, the re-file in the holder's queue, the bare Cancel, the row dimmed whole, the adopted shot drawn now`() {
        fun code(src: String) = src.replace(Regex("""/\*[\s\S]*?\*/"""), "").lines().joinToString("\n") { it.substringBefore("//") }
        // finding 1: the op is added from the capture row as stored, under the outbox's lock; a row gone queues nothing and
        // the shot goes; the capture's delete takes the row out BEFORE it unqueues the photo
        val shots = code(app("AlbumShots.kt"))
        val single = shots.substring(shots.indexOf("fun single("), shots.indexOf("fun delete("))
        assertFalse(single.contains("AlbumOutbox.add("), "never the op as ingest built it")
        val w = single.indexOf("if (write(app, source, op.photo)) {")
        val add = single.indexOf("if (AlbumOutbox.addSingle(app, project, login, op)) AlbumOutbox.enqueue(app, project, replace = true)")
        val gone = single.indexOf("else delete(app, op.photo)")
        val sync = single.indexOf("SyncWorker.syncNow(app)")
        assertTrue(w in 0 until add && add < gone && gone < sync, "the shot written, the op added from the row, else the shot deleted, THEN the sync (finding 4)")
        val outbox = code(app("AlbumOutbox.kt"))
        assertTrue(outbox.indexOf("fun addSingle(") in 0 until outbox.indexOf("fun holdsPhoto("), "AlbumOutbox.addSingle, before holdsPhoto")
        val addSingle = outbox.substring(outbox.indexOf("fun addSingle("), outbox.indexOf("fun holdsPhoto("))
        val lock = addSingle.indexOf("synchronized(LOCK) {")
        val row = addSingle.indexOf("val row = rowsOf(context).all().firstOrNull { it.deviceId == id }")
        val at = addSingle.indexOf("AlbumWrite.singleAtAdd(op, row?.let { Album.workOfCapture(it.work, it.stage) }) ?: return false")
        assertTrue(lock in 0 until row && row < at && at < addSingle.indexOf("write(context, all.with(me, project, s.copy(queue = s.queue + next)))"),
            "the row read again under the lock the re-file and the delete take")
        val main = code(app("MainActivity.kt"))
        val del = main.substring(main.indexOf("onDelete = {\n"), main.indexOf("deleteCaptureFiles(context, cap.deviceId, q?.panoPath ?: \"\")"))
        assertTrue(del.indexOf("store.delete(cap.deviceId)") in 0 until del.indexOf("AlbumOutbox.unqueuePhoto(context, photoId)"), "the row's delete before the unqueue")
        // finding 4: ingest leaves a photo handed to the album to AlbumShots.single's sync; (c2) takes its own stamp off a held photo
        val ingest = main.substring(main.indexOf("fun ingest("), main.indexOf("val picker = rememberLauncherForActivityResult("))
        assertTrue(ingest.indexOf("AlbumShots.single(context, albumKey, login, op, pano)") in 0 until ingest.indexOf("toAlbum = true"))
        assertTrue(ingest.contains("if (!toAlbum) SyncWorker.syncNow(context)"))
        assertFalse(Regex("""\n\s*SyncWorker\.syncNow\(context\)\n""").containsMatchIn(ingest), "no unconditional sync in ingest")
        val c2 = code(app("SyncWorker.kt"))
        assertTrue(c2.indexOf("AlbumOutbox.holdsPhoto(ctx, Album.photoIdOf(c.deviceId))) {") >= 0, "(c2)'s held branch is a block, not a bare continue")
        val held = c2.substring(c2.indexOf("AlbumOutbox.holdsPhoto(ctx, Album.photoIdOf(c.deviceId))) {"))
        assertTrue(held.indexOf("if (c.state == \"ERROR\" && c.error == notPhoto) store.setState(c.deviceId, \"LOCAL\")") in 0 until held.indexOf("continue"))
        // finding 5: the re-file is placed by AlbumWrite.refileSingleAt (the holder's queue, signed in or not); the WORK line
        // asks for it with no sign-in test of its own
        val refile = outbox.substring(outbox.indexOf("fun refileSingle("), outbox.indexOf("private fun trimShots("))
        assertTrue(refile.contains("AlbumWrite.refileSingleAt(all, me, project, AlbumSync.mirror(app, project), deviceId, from, to, landed, now)"))
        assertTrue(refile.contains("write(app, all.with(who, project, s.copy(queue = s.queue + op)))"), "queued in the login AlbumWrite names")
        assertFalse(refile.contains("AlbumWrite.refileSingle("), "never the signed-in login's queue alone")
        assertTrue(main.contains("if (cap.kind == \"Photo\" && key != null) {"))
        assertFalse(main.contains("if (cap.kind == \"Photo\" && key != null && login.isNotEmpty() && S5Session.signedIn(context)) {"))
        // finding 2: Cancel is the prototype's bare button (.alb59x: no padding, the camera's 16/24, start-aligned, 56 dp min)
        val cam = code(app("AlbumCamera.kt"))
        assertFalse(cam.contains("TextButton("), "never an M3 TextButton (12 dp padding, 58 dp minimum, labelLarge)")
        assertTrue(cam.contains("Box(Modifier.widthIn(min = 56.dp).clickable(role = Role.Button, onClick = onCancel), contentAlignment = Alignment.CenterStart) {"))
        assertTrue(cam.contains("Text(model.cancel, style = MaterialTheme.typography.bodyLarge, color = Color.White)"))
        // finding 3: the read-only row dimmed WHOLE -- the alpha before its background, as CSS opacity composites the row
        val camRow = cam.substring(cam.indexOf("private fun CameraRow("), cam.indexOf("private fun Shutter("))
        val alpha = camRow.indexOf(".then(if (row.dim) Modifier.alpha(.85f) else Modifier)")
        assertTrue(alpha in 0 until camRow.indexOf(".background(CAM_ROW)"), "the alpha before the background")
        assertTrue(alpha < camRow.indexOf(".clip(shape)"))
        // finding 6: the adopted shot is marked drawn NOW before the trim, as hit() marks a fetched file
        val images = code(app("AlbumImages.kt"))
        val adopt = images.substring(images.indexOf("fun adopt("), images.indexOf("private fun trim("))
        assertTrue(adopt.indexOf("runCatching { f.setLastModified(System.currentTimeMillis()) }") in 0 until adopt.indexOf("trim(d)"))
    }

    @Test fun `a shot adopted at its encode-time mtime is the first a full cache trims, adopted as drawn now it stays (the K5 review, finding 6)`() {
        val mb = 1024L * 1024
        val now = 1_800_000_000_000L
        val day = 86_400_000L
        // 54 MB not drawn since before the shutter, 200 MB drawn since, and the 3 MB shot just landed: 257 MB, over the cap
        val old = (1..6).map { AlbumPage.CacheFile("old$it.jpg", 9 * mb, now - 2 * day - it) }
        val drawn = (1..20).map { AlbumPage.CacheFile("d$it.jpg", 10 * mb, now - 3_600_000L + it * 60_000L) }
        val asRenamed = AlbumPage.CacheFile("ALB-0a1b2c3d4e5f.jpg", 3 * mb, now - day)
        assertTrue((old + drawn + asRenamed).sumOf { it.bytes } > AlbumPage.CACHE_CAP_BYTES)
        // a rename keeps the mtime the shot was ENCODED at (a shot taken offline, landed a day later): trimmed right after
        // the old files, in the very trim adopt runs -- and the card then downloads from S5 the bytes the phone just sent
        assertTrue(asRenamed.name in AlbumPage.trimmed(old + drawn + asRenamed, now))
        // marked drawn at the adopt: the newest file, kept; the trim takes the least recently drawn instead
        val touched = asRenamed.copy(mtime = now)
        val gone = AlbumPage.trimmed(old + drawn + touched, now)
        assertFalse(touched.name in gone)
        assertTrue(old.all { it.name in gone })
    }
}

package com.malletcrafts.interiorestimate.pano

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * What the public copy sends to S5 QUOTE and how it reads the answer (the public send slice, 21 Dec 2026;
 * the contract: mcft-interior-estimate docs/public-send.md; DESIGN-public-signin.md §24).
 */
class PublicSendTest {
    private fun json(s: String): Any? = MiniJson.parse(s)

    @Suppress("UNCHECKED_CAST")
    private fun map(s: String): Map<String, Any?> = json(s) as Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    private fun surface(prep: Map<String, Any?>, name: String): Map<String, Any?> =
        (prep["w"] as Map<String, Any?>)[name] as Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    private fun list(s: Map<String, Any?>, key: String): List<Map<String, Any?>> = s[key] as List<Map<String, Any?>>

    private fun end(code: Int, body: String?): PublicSend.End? = PublicSend.end(MiniRead, code, body?.let { json(it) })

    // ---- the address and the limits ----

    @Test fun `the public address is the staff address without its project`() {
        val enc: (String) -> String = { it.replace(" ", "%20") }
        assertEquals("/api/public/rooms/Master%20bed/c/cap-1",
            PublicSend.path(AsIsPath.record("PROJ-1", "Master bed", "cap-1"), enc))
        assertEquals("/api/public/rooms/Master%20bed/c/cap-1/img/front",
            PublicSend.path(AsIsPath.image("PROJ-1", "Master bed", "cap-1", "front"), enc))
        assertEquals("/api/public/rooms/Master%20bed/c/cap-1/readings",
            PublicSend.path(AsIsPath.readings("PROJ-1", "Master bed", "cap-1"), enc))
        // a public copy has no project key: whatever stands in its place never reaches the address
        assertEquals(PublicSend.path(AsIsPath.record("PROJ-1", "Hall", "c"), enc),
            PublicSend.path(AsIsPath.record("", "Hall", "c"), enc))
    }

    @Test fun `the limits are the contract's figures`() {
        assertEquals(2_097_152, PublicSend.RECORD_MAX)
        assertEquals(8_388_608, PublicSend.IMAGE_MAX)
        assertEquals(500, PublicSend.READINGS_MAX)
        assertEquals("Bearer ", PublicSend.BEARER)
    }

    @Test fun `a room name is 1 to 140 UTF-16 units with no lone surrogate`() {
        assertTrue(PublicSend.roomOk("Hall"))
        assertTrue(PublicSend.roomOk("a".repeat(140)))
        assertFalse(PublicSend.roomOk("a".repeat(141)), "a longer name is refused, never cut")
        assertFalse(PublicSend.roomOk(""))
        assertTrue(PublicSend.roomOk("Hall \uD83D\uDE00"), "a pair is a character")
        assertFalse(PublicSend.roomOk("Hall \uD83D"), "a lone high surrogate at the end")
        assertFalse(PublicSend.roomOk("\uD83Dx"), "a high surrogate without its low one")
        assertFalse(PublicSend.roomOk("Hall \uDE00"), "a lone low surrogate")
        // a pair counts as two units, as S5 counts it
        assertTrue(PublicSend.roomOk("a".repeat(138) + "\uD83D\uDE00"))
        assertFalse(PublicSend.roomOk("a".repeat(139) + "\uD83D\uDE00"))
        // what the staff copy already makes of a single photo's room fits
        assertTrue(PublicSend.roomOk(AsIsPath.roomOf(AsIsPath.KIND_PHOTO, "a".repeat(300), "cap-0123456789")))
    }

    // ---- Survey and Wish list only ----

    private val prepText = """{"v":2,"note":"kept","w":{
        "front":{"box":[1,2],"answers":[{"code":"W1","a":"agree"}],
          "els":[{"code":"D1","t":"door"},
                 {"code":"W1","born":"wish","life":"wish","act":"x","why":"y","note":"n","vis":"office"},
                 {"code":"V1","born":"vadd","life":"vadd"},
                 {"code":"W2","born":"wish","life":"drop","vis":"all"},
                 {"code":"W3","born":"exist","life":"vok"}],
          "meas":[{"code":"L1"},{"code":"L2","born":"vadd"}],
          "chains":[{"code":"C1","born":"vadd"},{"code":"C2","born":"wish","life":"exist"}]},
        "floor":{"els":[],"answers":[]},
        "left":{"answers":null,"els":[{"code":"V9","born":"vadd"}]},
        "odd":7}}"""

    @Test fun `prep leaves out the vendor layer, the answers and the keys S5 takes off`() {
        val out = PublicSend.prep(map(prepText))
        assertEquals(2L, (out["v"] as Number).toLong())
        assertEquals("kept", out["note"])
        val front = surface(out, "front")
        assertFalse(front.containsKey("answers"), "no vendor's answers, in any form")
        assertEquals(listOf(1L, 2L), (front["box"] as List<*>).map { (it as Number).toLong() }, "the rest of a surface goes as it is")
        assertEquals(listOf("D1", "W1", "W2", "W3"), list(front, "els").map { it["code"] })
        val w1 = list(front, "els")[1]
        assertEquals(setOf("code", "born", "life"), w1.keys, "act and why are taken off, and an Office only note goes with its marker")
        val w2 = list(front, "els")[2]
        assertEquals("drop", w2["life"], "a dropped wish stays dropped")
        assertEquals("all", w2["vis"], "any other vis stays")
        assertFalse(list(front, "els")[3].containsKey("life"), "a life that is not exist / wish / drop is taken off")
        assertEquals(listOf("L1"), list(front, "meas").map { it["code"] })
        assertEquals(listOf("C2"), list(front, "chains").map { it["code"] })
        assertEquals("exist", list(front, "chains")[0]["life"])
        assertFalse(surface(out, "floor").containsKey("answers"))
        assertFalse(surface(out, "left").containsKey("answers"))
        assertEquals(emptyList<Any?>(), surface(out, "left")["els"], "a surface with only vendor marks keeps an empty list")
        @Suppress("UNCHECKED_CAST")
        assertEquals(7L, ((out["w"] as Map<String, Any?>)["odd"] as Number).toLong(), "what is not a surface map goes as it is")
    }

    @Test fun `prep does not change the file it was given, and a file without marks goes whole`() {
        val file = map(prepText)
        val before = file.toString()
        PublicSend.prep(file)
        assertEquals(before, file.toString())
        val plain = map("""{"v":2,"L":3000}""")
        assertEquals(plain, PublicSend.prep(plain))
        // a single photo's prep (AsIsPath.photoPrep) is filtered the same way
        val photo = AsIsPath.photoPrep(map(
            """{"w":{"${SurveyPrep.PHOTO_SURFACE}":{"els":[{"code":"D1"},{"code":"V1","born":"vadd"}],"answers":[1]}}}"""))
        val sent = surface(PublicSend.prep(photo), AsIsPath.PHOTO)
        assertFalse(sent.containsKey("answers"))
        assertEquals(listOf("D1"), list(sent, "els").map { it["code"] })
    }

    @Test fun `nothing S5 refuses as the vendor layer is left in what prep gives`() {
        val out = PublicSend.prep(map(prepText))
        assertFalse(out.toString().contains("vadd"), "no mark, line or chain born as a vendor's suggestion")
        assertTrue(PublicSend.vendorCodes(out).isEmpty())
    }

    @Test fun `the figures of the vendor marks are not sent either`() {
        val vendor = PublicSend.vendorCodes(map(prepText))
        assertEquals(setOf("V1", "L2", "C1", "V9"), vendor)
        val local = mapOf("D1.w" to 900.0, "V1.w" to 10.0, "V1.h" to 20.0, "L2.len" to 5.0, "V10.w" to 1.0, "W1.h" to 2100.0)
        assertEquals(mapOf("D1.w" to 900.0, "V10.w" to 1.0, "W1.h" to 2100.0), PublicSend.figures(local, vendor))
        assertSame(local, PublicSend.figures(local, emptySet()), "nothing to leave out: the same map")
        assertTrue(PublicSend.vendorCodes(map("""{"v":2}""")).isEmpty())
    }

    @Test fun `prep leaves a vendor mark's figures out of the file's own actual`() {
        // the record carries the prep whole (AsIsPath.body) and S5 neither checks nor strips this map
        val file = map("""{"v":2,"w":{"front":{"els":[{"code":"D1","t":"door"},{"code":"V1","born":"vadd"}],
            "chains":[{"code":"C1","born":"vadd"}]}},
            "actual":{"D1.w":900,"V1.w":10,"V1.h":20,"C1.2":300,"C1.t":900,"V10.w":1}}""")
        val before = file.toString()
        val out = PublicSend.prep(file)
        val actual = out["actual"] as Map<*, *>
        assertEquals(setOf<Any?>("D1.w", "V10.w"), actual.keys, "the vendor mark's figures are gone, the survey mark's stays")
        assertEquals(900L, (actual["D1.w"] as Number).toLong())
        assertEquals(before, file.toString(), "the file on the phone keeps them")
        val plain = map("""{"w":{"front":{"els":[{"code":"D1"}]}},"actual":{"D1.w":900}}""")
        assertSame(plain["actual"], PublicSend.prep(plain)["actual"], "no vendor mark: the map goes as it is")
    }

    @Test fun `an Office only note stays on the phone - its words go with its marker, an Office only Note whole`() {
        val out = PublicSend.prep(map("""{"w":{"front":{
            "els":[{"code":"D1","t":"door","note":"for the office","vis":"office"},
                   {"code":"D2","t":"door","note":"for all"},
                   {"code":"N1","t":"${MarkLife.NOTE_TYPE}","note":"office words","vis":"office"},
                   {"code":"N2","t":"${MarkLife.NOTE_TYPE}","note":"shown"},
                   {"code":"D3","t":"door","note":"to the client","vis":"client"}],
            "meas":[{"code":"L1","note":"line, office","vis":"office"}]}},
            "actual":{"D1.w":900}}"""))
        val front = surface(out, "front")
        assertEquals(listOf("D1", "D2", "N2", "D3"), list(front, "els").map { it["code"] }, "a Note is nothing but its words: Office only, it is left out whole")
        assertEquals(setOf("code", "t"), list(front, "els")[0].keys, "the mark still goes, without the note and its marker")
        assertEquals("for all", list(front, "els")[1]["note"], "a note that is not Office only goes")
        assertEquals("shown", list(front, "els")[2]["note"], "and so does a Note that is not")
        assertEquals(setOf("code", "t", "note", "vis"), list(front, "els")[3].keys, "any other vis keeps its note")
        assertEquals(setOf("code"), list(front, "meas")[0].keys, "a Line's Office only note too")
        assertEquals(setOf<Any?>("D1.w"), (out["actual"] as Map<*, *>).keys, "the mark's figures still go")
        assertFalse(out.toString().contains("office"), "neither the words nor the marker")
    }

    @Test fun `readings go in parts of at most 500 keys, each with its own base`() {
        val small = Readings.Push(mapOf("a.w" to 1.0, "b.w" to null), mapOf("a.w" to "t1", "b.w" to null))
        assertSame(small, PublicSend.chunks(small).single(), "what fits goes as it is")
        val exact = Readings.Push((1..500).associate { "m$it.w" to it.toDouble() }, (1..500).associate { "m$it.w" to "t$it" })
        assertSame(exact, PublicSend.chunks(exact).single())
        val set = LinkedHashMap<String, Double?>()
        val base = LinkedHashMap<String, String?>()
        for (i in 1..1201) { set["m$i.w"] = if (i % 7 == 0) null else i.toDouble(); base["m$i.w"] = if (i % 5 == 0) null else "t$i" }
        val parts = PublicSend.chunks(Readings.Push(set, base))
        assertEquals(listOf(500, 500, 201), parts.map { it.set.size })
        assertEquals(set.keys.toList(), parts.flatMap { it.set.keys }, "every key once, in order")
        for (p in parts) {
            assertEquals(p.set.keys, p.base.keys, "a part's base names its own keys")
            for (k in p.set.keys) { assertEquals(set[k], p.set[k], k); assertEquals(base[k], p.base[k], k) }
        }
        assertTrue(PublicSend.chunks(Readings.Push(emptyMap(), emptyMap())).single().isEmpty())
    }

    // ---- who may send, and what a refusal means ----

    @Test fun `only an approved account sends, and every other state has its own plain note`() {
        val notes = LinkedHashMap<String, String>()
        for (signedIn in listOf(false, true)) for (status in listOf<PublicSignin.Status?>(null) + PublicSignin.Status.values()) {
            val phase = PublicSignin.phase(signedIn, status)
            val note = PublicSend.waiting(phase, status)
            notes["$signedIn/$status"] = note
            if (PublicSignin.canSend(phase)) assertEquals(UploadNote.PUBLIC_SIGN_IN_AGAIN, note, "an approved account waits for a token only")
            else assertFalse(note == UploadNote.PUBLIC_SIGN_IN_AGAIN, "$signedIn/$status")
        }
        assertEquals(UploadNote.PUBLIC_SIGN_IN, notes["false/null"])
        assertEquals(UploadNote.PUBLIC_SIGN_IN, notes["false/APPROVED"], "signed out: nothing is sent, whatever was stored")
        assertEquals(UploadNote.PUBLIC_ASK, notes["true/null"])
        assertEquals(UploadNote.PUBLIC_ASK, notes["true/NEW"])
        assertEquals(UploadNote.PUBLIC_PENDING, notes["true/PENDING"])
        assertEquals(UploadNote.PUBLIC_DECLINED, notes["true/DECLINED"])
        assertEquals(UploadNote.PUBLIC_REMOVED, notes["true/REMOVED"])
        assertEquals(UploadNote.PUBLIC_FULL, notes["true/FULL"])
        assertTrue(PublicSignin.canSend(PublicSignin.phase(true, PublicSignin.Status.APPROVED)))
        assertEquals(1, PublicSignin.Phase.values().count { PublicSignin.canSend(it) }, "one phase sends")
    }

    @Test fun `a 401 ends as sign in again and is taken up again`() {
        val e = end(401, """{"error":"Sign in with Google"}""")!!
        assertEquals(UploadNote.PUBLIC_SIGN_IN_AGAIN, e.note)
        assertTrue(e.again)
        assertNull(e.status)
        assertEquals(UploadNote.PUBLIC_SIGN_IN_AGAIN, end(401, null)!!.note, "whatever the body")
    }

    @Test fun `a 403 names the account's state in plain words and stores it`() {
        val want = mapOf(
            "new" to UploadNote.PUBLIC_ASK, "pending" to UploadNote.PUBLIC_PENDING,
            "declined" to UploadNote.PUBLIC_DECLINED, "removed" to UploadNote.PUBLIC_REMOVED,
        )
        for ((wire, note) in want) {
            val e = end(403, """{"error":"MCFT has not approved this account","status":"$wire"}""")!!
            assertEquals(note, e.note, wire)
            assertEquals(PublicSignin.Status.of(wire), e.status, wire)
            assertTrue(e.again, "$wire: sent again by itself once MCFT approves")
        }
        // a 403 that names no state the phone knows is the uploader's own refusal: S5's sentence, final
        assertNull(end(403, """{"error":"Forbidden"}"""))
        assertNull(end(403, """{"error":"x","status":"later"}"""))
        assertNull(end(403, """{"error":"x","status":7}"""))
        assertNull(end(403, null))
        assertNull(end(403, """{"error":"x","status":"approved"}"""), "an approved account is never told to wait")
    }

    @Test fun `the storage 413 shows the figures in MB and is not sent again by itself`() {
        val e = end(413, """{"error":"Storage limit reached: this account may keep 200 MB with MCFT; nothing saved","quota":209715200,"used":209715199}""")!!
        assertEquals("storage full: 199.9 MB of 200 MB used", e.note)
        assertFalse(e.again)
        assertNull(e.status)
        assertEquals("storage full: 0 MB of 200 MB used", end(413, """{"quota":209715200.0,"used":0}""")!!.note)
        // the other 413s (a record or a picture too large) carry no figures: the uploader's own refusal
        assertNull(end(413, """{"error":"Room record too large"}"""))
        assertNull(end(413, """{"error":"x","quota":209715200}"""))
        assertNull(end(413, """{"error":"x","quota":"a lot","used":1}"""))
        assertNull(end(413, null))
    }

    @Test fun `every other answer is left to the uploader's own rule`() {
        for (code in listOf(200, 400, 404, 408, 409, 429, 500, 503))
            assertNull(end(code, """{"error":"x","status":"pending","quota":1,"used":1,"layer":"vendor","frozen":true}"""), "$code")
    }

    // ---- what S5 holds, before a record takes its place (24 Dec 2026; DESIGN-public-signin §26) ----

    private fun s5(version: String, prep: String = "{}", held: Boolean = false, more: String = ""): PublicSend.Stored =
        PublicSend.stored(map("""{"room":"Hall","capture":"c1","updated_at":"$version","held":$held,"record":{"v":1,"prep":$prep$more},"readings":{}}"""))!!

    private fun prepOf(vararg marks: Pair<String, String>): String =
        marks.joinToString(",", """{"w":{"front":{"els":[""", "]}}}") { (id, code) -> """{"id":"$id","code":"$code"}""" }

    @Test fun `S5's answer to a capture is read whole, or it is no answer`() {
        val s = PublicSend.stored(map("""{"updated_at":"v1","held":true,"record":{"v":1,"prep":{"actual":{"D1.w":900}}},
            "readings":{"D1.w":{"v":905,"by":"","at":"t1"},"D1.h":{"v":null,"by":"x","at":"t2"},"bad":7,"none":{"v":1}}}"""))!!
        assertEquals("v1", s.version); assertTrue(s.held); assertEquals(setOf("actual"), s.prep.keys)
        assertEquals(setOf("D1.w", "D1.h"), s.readings.keys, "a figure without its at has no base to be changed by")
        assertEquals(905.0, s.readings["D1.w"]!!.v); assertNull(s.readings["D1.h"]!!.v)
        for (no in listOf("""{"held":false,"record":{}}""", """{"updated_at":"v1"}""", """{"error":"Not found"}""")) assertNull(PublicSend.stored(map(no)), no)
        assertNull(PublicSend.stored(null))
        assertFalse(PublicSend.stored(map("""{"updated_at":"v1","record":{}}"""))!!.held)
    }

    // whose a room is, and what a record says

    @Test fun `a room goes by itself to the account it was saved or sent under, and to no other`() {
        assertTrue(PublicSend.mine("one", listOf("one"))); assertFalse(PublicSend.mine("one", listOf("two")), "each account has its own project at S5")
        assertTrue(PublicSend.mine(null, listOf("two")), "saved while nobody was signed in, or under an earlier build: whoever signs in takes it")
        assertFalse(PublicSend.mine("one", emptyList()), "nobody is signed in"); assertTrue(PublicSend.mine(null, emptyList()))
        // one signed in under an earlier build has the mark of its e-mail until Google names it to this one (PublicSignin.marks)
        assertTrue(PublicSend.mine("by mail", listOf("one", "by mail")), "a room saved meanwhile stays that person's afterwards")
        assertFalse(PublicSend.mine("by mail", listOf("two", "another mail")), "and is not the next one's")
    }

    private val whole = """{"v":1,"L":3319,"W":2678,"H":2677,"client_name":"Asha","site":"Flat 9","project_title":"2 BHK","app_version":"1",
        "surfaces":{"front":{"a":2678,"b":2677,"image":true},"right":{"a":3319,"b":2677,"image":false}},
        "prep":{"v":1,"seqs":{"FD":2},"actual":{"FD1.w":905},"w":{"front":{"t":[[0,0],[9,0]],"set":{"t":true},"lk":true,"ref":{"on":true,"w":840},
          "els":[{"id":"m1","t":"D","code":"FD1","x0":300,"x1":1200,"y0":0,"y1":2053,"note":"damp","quad":[[0,0],[1,0.1],[1,1],[0,1]]},
                 {"id":"m2","t":"W","code":"FW1","x0":1400,"x1":2000,"y0":900,"y1":2100}],
          "meas":[{"id":"l1","code":"F-M1","kind":"line","pts":[[0,0],[1000,0]]}],
          "chains":[{"id":"c1","code":"FK1","axis":"x","nodes":[[0,5],[900,5]]}]},"left":{"els":[],"meas":[]}}}}"""
    private val since = "2026-12-24T10:00:00.000Z"

    /** S5's record of the room, [change]d from the one this phone would send, at [version]. */
    private fun theirs(version: String = since, change: (String) -> String = { it }) =
        PublicSend.stored(map("""{"updated_at":"$version","held":false,"record":${change(whole)},"readings":{}}"""))!!

    @Test fun `a record this phone knows no version of is replaced only when it says the same - all it says`() {
        fun of(stored: PublicSend.Stored, mine: String = whole) = PublicSend.record(stored, PublicSend.Known(sent = true, saved = true), map(mine))
        assertEquals(PublicSend.Record.SEND, of(theirs()))
        // another phone's change of any of these is lost when an older copy takes its place: a comparison of the marks' ids saw none of the first nine
        val said = linkedMapOf("a mark moved" to ("\"x0\":300" to "\"x0\":420"), "made taller" to ("\"y1\":2053" to "\"y1\":2100"), "its note" to ("\"damp\"" to "\"dry\""),
            "its corners, by a millimetre" to ("[1,0.1]" to "[1,0.1005]"), "its code" to ("\"FW1\"" to "\"FW2\""), "a line's end" to ("[1000,0]" to "[1010,0]"), "a chain's point" to ("[900,5]" to "[950,5]"),
            "the room's size" to ("\"L\":3319" to "\"L\":3419"), "a wall's size" to ("\"a\":2678" to "\"a\":2500"),
            "the client" to ("\"Asha\"" to "\"Asha Rao\""), "the site" to ("\"Flat 9\"" to "\"Flat 10\""), "the project" to ("\"2 BHK\"" to "\"3 BHK\""),
            "a mark more" to ("\"left\":{\"els\":[]" to "\"left\":{\"els\":[{\"id\":\"m9\",\"t\":\"D\",\"code\":\"LD1\",\"x0\":1,\"x1\":2,\"y0\":0,\"y1\":3}]"),
            "a mark's own key of a later build" to ("\"t\":\"W\"" to "\"t\":\"W\",\"later\":7"))
        for ((what, x) in said) {
            val change = { s: String -> s.replaceFirst(x.first, x.second).also { assertTrue(it != s, what) } }
            assertEquals(PublicSend.Record.ASK, of(theirs(change = change)), "S5 has it otherwise: $what")
            assertEquals(PublicSend.Record.ASK, of(theirs(), mine = change(whole)), "this phone has it otherwise -- which of the two is newer nobody can tell: $what")
        }
        // and none of these is a difference
        val same = linkedMapOf("a number is a number" to ("\"x0\":300" to "\"x0\":300.0"), "however it was worked out" to ("\"a\":2678" to "\"a\":2677.9999999999995"), "zero has no sign" to ("\"y0\":0" to "\"y0\":-0.0"), "a key that holds nothing" to ("\"t\":\"W\"" to "\"t\":\"W\",\"life\":null"),
            "the order of the keys" to ("\"t\":\"W\",\"code\":\"FW1\"" to "\"code\":\"FW1\",\"t\":\"W\""), "the lines, pixels of another picture" to ("[[0,0],[9,0]]" to "[[5,5],[90,5]]"),
            "their lock" to (",\"lk\":true" to ""), "what squared them" to ("\"w\":840" to "\"w\":2678"), "the figures, which S5 keeps one by one" to ("\"FD1.w\":905" to "\"FD1.w\":910"),
            "which pictures are there" to ("\"image\":false" to "\"image\":true"), "the build" to ("\"app_version\":\"1\"" to "\"app_version\":\"2\""),
            "a site S5 was never told" to ("\"site\":\"Flat 9\"," to ""), "a client named on one line" to ("\"Asha\"" to "\" Asha\\n\""))
        for ((what, x) in same) assertEquals(PublicSend.Record.SEND, of(theirs { s -> s.replaceFirst(x.first, x.second).also { assertTrue(it != s, what) } }), what)
        // until 22:26 IST on 23 Dec 2026 S5 could write the sender in the client's place: that name says nothing of the phone's
        val sender = { s: String -> s.replace("\"Asha\"", "\"Mira Test\"") }
        assertEquals(PublicSend.Record.SEND, of(theirs("2026-12-23T16:55:59.999Z", sender))); assertEquals(PublicSend.Record.ASK, of(theirs("2026-12-23T16:56:00.000Z", sender)))
    }

    @Test fun `what an earlier build sent is this phone's own - told by the build that sent it, and by the moment only where Android copied the rooms`() {
        /** S5's record, sent by the build [v] at [at], with one note another than this phone's now. */
        fun by(v: String?, at: String = since) = theirs(at) { it.replace("damp", "dry").replace("\"app_version\":\"1\",", if (v == null) "" else "\"app_version\":\"$v\",") }
        for (v in listOf("0.3.414", "0.3.416", "0.3.417")) assertTrue(PublicSend.earlier(by(v), Long.MAX_VALUE / 2), "$v brought no room to any phone")
        for (v in listOf("0.3.418", "0.3.4170", "0.3.1000", "0.3.0-local", "0.3.", "1.3.417", "0.4.1", "417", "", null)) assertFalse(PublicSend.earlier(by(v), Long.MAX_VALUE / 2), "$v")
        fun of(stored: PublicSend.Stored, known: PublicSend.Known) = PublicSend.record(stored, known, map(whole))
        fun ms(at: String) = java.time.Instant.parse(at).toEpochMilli()
        // what an update finds: it was sent, a Save waits, the upload last changed its state a little after S5 took the record, and S5 was never looked at
        val before = PublicSend.Known(sent = true, saved = true, before = ms(since) + 4_000)
        assertEquals(PublicSend.Record.SEND, of(by("0.3.416"), before), "one phone: a mark changed here since goes with the Save")
        assertNull(PublicSend.pictures(false, by("0.3.416"), before), "which pictures are there only S5's list says")
        // two phones: only a build that can bring rooms back put it on the other one, and that one sent it since -- whatever the two clocks say
        for (at in listOf("2001-01-01T00:00:00.000Z", since, "2099-01-01T00:00:00.000Z")) assertEquals(PublicSend.Record.ASK, of(by("0.3.418", at), before), at)
        // the clocks need not agree: a phone's that runs ahead changes nothing, one that runs up to ten minutes behind neither, and beyond that it asks, which replaces nothing
        for ((behind, may) in listOf(-365L * 24 * 60 to PublicSend.Record.SEND, 9L to PublicSend.Record.SEND, 11L to PublicSend.Record.ASK))
            assertEquals(may, of(by("0.3.416"), PublicSend.Known(sent = true, saved = true, before = ms(since) - behind * 60_000)), "$behind minutes behind")
        // rooms that Android copied here -- a backup put back, or a new phone set up from the old one -- and the old one, still on its earlier build, sent this one an hour later
        assertEquals(PublicSend.Record.ASK, of(by("0.3.416", "2026-12-24T11:00:00.000Z"), before))
        assertEquals(PublicSend.Record.ASK, of(by("0.3.416"), PublicSend.Known(sent = true, saved = true)), "and one whose upload this phone never had")
        assertEquals(PublicSend.Record.ASK, of(by("0.3.416", "v9"), before), "a version that names no moment says nothing")
        // once this phone has looked it is S5's version that says it: an earlier build on another phone can have sent this one
        assertEquals(PublicSend.Record.ASK, of(by("0.3.417"), PublicSend.Known("v1", faces = cut, saved = true, sent = true, before = before.before)))
        assertEquals(PublicSend.Record.ASK, of(by("0.3.417"), PublicSend.Known(null, faces = cut, saved = true, sent = true, before = before.before)), "a room that came back only in part is not all here")
        assertEquals(PublicSend.Record.MCFT, of(PublicSend.stored(map("""{"updated_at":"v1","held":true,"record":{"app_version":"0.3.416"},"readings":{}}"""))!!, before))
    }

    @Test fun `a record replaces S5's only when this phone knows that one, or the person said so`() {
        fun ask(stored: PublicSend.Stored?, known: PublicSend.Known) = PublicSend.record(stored, known, map(whole))
        fun other(version: String) = theirs(version) { it.replace("damp", "dry") }
        assertEquals(PublicSend.Record.SEND, ask(other("v1"), PublicSend.Known("v1")), "the one this phone read or sent last")
        assertEquals(PublicSend.Record.ASK, ask(other("v2"), PublicSend.Known("v1")), "another phone or MCFT sent it since")
        assertEquals(PublicSend.Record.SEND, ask(other("v2"), PublicSend.Known("v1", allowed = "v2")), "the person said that one may go")
        assertEquals(PublicSend.Record.ASK, ask(other("v3"), PublicSend.Known("v1", allowed = "v2")), "a yes is for one version, never for a later one")
        assertEquals(PublicSend.Record.MCFT, ask(s5("v1", held = true), PublicSend.Known("v1")), "MCFT's work is never replaced")
        assertEquals(PublicSend.Record.MCFT, ask(s5("v2", held = true), PublicSend.Known("v1", allowed = "v2")), "not by a yes either: S5 would refuse it")
    }

    @Test fun `a record whose answer never came is known by what it said, and the version before it is not forgotten`() {
        val sent = whole.replace("damp", "damp here")                       // the Save that was on its way
        val now = sent.replace(Regex(""",\s*\{"id":"m2"[^}]*\}"""), "")      // and then a mark deleted here
        assertTrue(now != sent)
        val known = PublicSend.Known("v1", faces = cut, saved = true, sent = true, sending = PublicSend.print(map(sent)))
        fun of(stored: PublicSend.Stored) = PublicSend.record(stored, known, map(now))
        assertEquals(PublicSend.Record.SEND, of(theirs("v1")), "it never arrived: S5 has the one this phone knows")
        val landed = theirs("v2") { sent }
        assertEquals(PublicSend.Record.SEND, of(landed), "it did arrive: nobody else changed anything")
        assertEquals(cut, PublicSend.pictures(false, landed, known), "and the pictures there are the ones this phone noted")
        assertTrue(PublicSend.plan(landed, known, cut, map(now), cut, false).ours, "so that version is noted as this phone's")
        assertEquals(PublicSend.Record.ASK, of(theirs("v3") { sent.replace("\"x0\":300", "\"x0\":420") }), "another phone moved a mark meanwhile")
        assertEquals(PublicSend.Record.ASK, of(theirs("v3") { sent.replace("\"Asha\"", "\"Asha Rao\"") }), "or gave the room another client")
        assertEquals(PublicSend.Record.ASK, PublicSend.record(landed, PublicSend.Known("v1", saved = true, sent = true), map(now)), "without its mark it would be asked about")
    }

    @Test fun `a room S5 has nothing of goes with a Save, or when it was never sent - and never comes back by itself`() {
        fun may(sent: Boolean, saved: Boolean, last: Boolean = false) =
            PublicSend.record(null, PublicSend.Known(faces = cut, sent = sent, saved = saved, last = last), map(whole))
        assertEquals(PublicSend.Record.GONE, may(sent = true, saved = false), "MCFT deleted it there, or it went under another Google account")
        assertEquals(PublicSend.Record.GONE, may(sent = true, saved = false, last = true), "whatever else the sync found to say")
        assertEquals(PublicSend.Record.SEND, may(sent = true, saved = true), "the person's Save sends it again")
        assertEquals(PublicSend.Record.SEND, may(sent = false, saved = false), "it was never there: it goes, as every room does")
        val p = PublicSend.plan(null, PublicSend.Known(version = "v1", faces = cut, sent = true, last = true), emptyMap(), mine(), cut, unsent = true)
        assertFalse(p.record); assertTrue(p.faces.isEmpty()); assertFalse(p.ask); assertFalse(p.ours)
    }

    @Test fun `a name only S5 has goes back with the record, and a client is only ever a person's`() {
        val there = mapOf("client_name" to "Asha", "site" to "Flat 9", "project_title" to "2 BHK")
        assertEquals(mapOf("site" to "Flat 9"), PublicSend.kept(mapOf("client_name" to "Bela", "project_title" to "Flat"), there), "a room whose project this phone lists nowhere has no site to send")
        assertEquals(mapOf("project_title" to "2 BHK"), PublicSend.kept(mapOf("site" to "Flat 10", "project_title" to " "), there))
        assertEquals(emptyMap(), PublicSend.kept(there, there)); assertEquals(emptyMap(), PublicSend.kept(emptyMap(), mapOf("site" to "", "client_name" to "Asha")))
    }

    @Test fun `a figure S5 has no more is measured anew as a new one`() {
        // S5's own rule for a figure (asis.js): a first write needs no base and no row, a change the row's own `at`
        fun takes(rows: Map<String, Readings.Remote>, p: Readings.Push) = p.set.keys.filter { p.base[it] == rows[it]?.at }
        val rows = mapOf("FD1.h" to Readings.Remote(2050.0, "", "t2"))             // MCFT took FD1.w out
        val there = PublicSend.Stored("v1", false, mapOf("prep" to map(prepOf("m1" to "FD1"))), rows)
        val seen = mapOf("FD1.w" to Readings.Seen(900.0, "t1"), "FD1.h" to Readings.Seen(2050.0, "t2"))
        val measured = mapOf("FD1.w" to 912.0, "FD1.h" to 2060.0)
        assertEquals(listOf("FD1.h"), takes(rows, Readings.push(measured, seen)), "on the old `at` S5 takes none, however often it is measured")
        val now = PublicSend.bases(seen, there)
        assertEquals(listOf("FD1.h", "FD1.w"), takes(rows, Readings.push(measured, now)).sorted())
        assertTrue(Readings.push(mapOf("FD1.w" to 900.0, "FD1.h" to 2050.0), now).isEmpty(), "and nothing goes by itself: the figure reads as it did when MCFT took it out")
        // S5's record has no such mark: it was drawn and measured while the room went to another account, so nobody took it out here, and it goes as it reads
        val two = PublicSend.bases(seen + ("FD2.w" to Readings.Seen(500.0, "t3")), there)
        assertEquals(setOf("FD2.w"), Readings.push(mapOf("FD1.w" to 900.0, "FD1.h" to 2050.0, "FD2.w" to 500.0), two).set.keys)
    }

    @Test fun `a picture goes when S5 has none of the face or, after a Save, one cut by other lines`() {
        val now = mapOf("front" to "a", "right" to "b", "floor" to "c")
        val none = emptyMap<String, String>()
        assertEquals(now.keys, PublicSend.faces(now, none, none), "the two of six that Amit saw: every face that is not there goes, by itself")
        assertEquals(setOf("floor"), PublicSend.faces(now, mapOf("front" to "a", "right" to "b"), none, saved = true), "what is there is not sent again")
        val moved = mapOf("front" to "a", "right" to "old", "floor" to "c")
        assertEquals(setOf("right"), PublicSend.faces(now, moved, none, saved = true), "its lines moved, and the person saved them")
        assertEquals(emptySet(), PublicSend.faces(now, moved, none), "not saved yet: it waits for the Save")
        assertEquals(setOf("right"), PublicSend.faces(now, moved, none, record = true), "unless the record goes, which says how the face lies now")
        val unknown = mapOf("front" to PublicSend.UNKNOWN, "right" to PublicSend.UNKNOWN)
        assertEquals(setOf("floor"), PublicSend.faces(now, unknown, none), "sent by an earlier build: it is there")
        assertEquals(setOf("floor"), PublicSend.faces(now, unknown, none, record = true), "a rename alone does not send six pictures again")
        assertEquals(now.keys, PublicSend.faces(now, unknown, none, saved = true), "a Save sends it, and from then on its lines are known")
        assertEquals(setOf("front", "right"), PublicSend.faces(now, none, mapOf("floor" to "c"), saved = true), "too large: not made again")
        assertEquals(now.keys, PublicSend.faces(now, none, mapOf("floor" to "old"), saved = true), "until its lines move")
        assertEquals(emptySet(), PublicSend.faces(none, unknown, none, saved = true))
    }

    // the whole plan of a job, from what S5 holds now

    private val names = mapOf("client_name" to "Asha", "site" to "Flat 9", "project_title" to "2 BHK")
    private fun walls(vararg image: Pair<String, Boolean>) = image.toMap().mapValues { mapOf<String, Any?>("a" to 2678.0, "b" to 2677.0, "image" to it.value) }
    private val cut = mapOf("front" to "a", "right" to "b")
    private val both = walls("front" to true, "right" to true)

    /** S5's record of the room as this phone would send it, at [version], its [prep] with these marks, sent by the build [by]. */
    private fun holds(version: String, prep: String = prepOf("m1" to "D1", "m2" to "D2"), held: Boolean = false, surfaces: String = """{"front":{"a":2678,"b":2677,"image":true},"right":{"a":2678,"b":2677,"image":true}}""", client: String = "Asha", by: String = "0.3.418") =
        s5(version, prep, held, ""","client_name":"$client","site":"Flat 9","project_title":"2 BHK","app_version":"$by","surfaces":$surfaces""")

    /** This phone's record of the same room. */
    private fun mine(named: Map<String, Any?> = names, prep: String = prepOf("m1" to "D1", "m2" to "D2")): Map<String, Any?> = named + mapOf("prep" to map(prep), "surfaces" to both)

    private fun plan(stored: PublicSend.Stored?, known: PublicSend.Known, there: Map<String, String> = known.faces.orEmpty(), body: Map<String, Any?> = names,
                     unsent: Boolean = false, prep: String = prepOf("m1" to "D1", "m2" to "D2")) = PublicSend.plan(stored, known, there, mine(body, prep), cut, unsent)

    @Test fun `a room that is all there sends nothing by itself, and a figure alone goes without the record`() {
        val done = PublicSend.Known(version = "v1", faces = cut)
        for (unsent in listOf(false, true)) plan(holds("v1"), done, unsent = unsent).let {
            assertFalse(it.record); assertTrue(it.faces.isEmpty()); assertFalse(it.ask); assertNull(it.codes)
        }
        // renamed here: the record once more, and no picture again
        plan(holds("v1"), done, body = names + ("client_name" to "Asha Rao")).let { assertTrue(it.record); assertTrue(it.faces.isEmpty()) }
        // an older capture of the room was sent after it: its record takes the current place back
        assertTrue(plan(holds("v1"), PublicSend.Known(version = "v1", faces = cut, last = true)).record)
        // saved: the record always
        assertTrue(plan(holds("v1"), PublicSend.Known(version = "v1", faces = cut, saved = true)).record)
        // a face whose picture never went
        plan(holds("v1"), PublicSend.Known(version = "v1", faces = mapOf("front" to "a"))).let { assertFalse(it.record, "the record names it already"); assertEquals(setOf("right"), it.faces) }
    }

    @Test fun `a room S5 does not have goes whole with a Save, whatever this phone noted of it`() {
        val known = PublicSend.Known(version = "v1", faces = cut, sent = true, saved = true)
        val p = plan(null, known, there = PublicSend.pictures(true, null, known)!!)
        assertTrue(p.record); assertEquals(cut.keys, p.faces); assertFalse(p.ask)
    }

    @Test fun `a record of another phone's or of MCFT's is asked about before anything goes - and only when something waits`() {
        val known = PublicSend.Known(version = "v1", faces = cut, sent = true)
        val other = holds("v2", prepOf("m1" to "D1", "m7" to "D3"))
        for (it in listOf(plan(other, PublicSend.Known("v1", faces = cut, sent = true, saved = true)), plan(other, known, body = names + ("client_name" to "Asha Rao")),
                plan(other, PublicSend.Known("v1", faces = mapOf("front" to "a"), sent = true)), plan(other, known, unsent = true))) {
            assertEquals(PublicSend.Record.ASK, it.may); assertTrue(it.ask, "a Save, a new name, a picture, a figure")
            assertFalse(it.record); assertTrue(it.faces.isEmpty(), "no picture, no record, no figure"); assertNull(it.codes); assertFalse(it.ours, "and that version is not noted as this phone's")
        }
        assertFalse(plan(other, known).ask, "nothing of this phone's waits: there is nothing to ask")
        // the person's yes sends the room whole: the pictures there are the other phone's
        val yes = PublicSend.Known(version = "v1", allowed = "v2", faces = cut, saved = true, sent = true)
        assertNull(PublicSend.pictures(false, other, yes), "S5's list says which there are")
        plan(other, yes, there = mapOf("front" to PublicSend.UNKNOWN)).let { assertTrue(it.record); assertEquals(cut.keys, it.faces); assertFalse(it.ours, "until the record has gone") }
        // what says the same is no other record, whoever sent it: it is taken for this phone's, and nothing goes
        plan(holds("v2"), known).let { assertEquals(PublicSend.Record.SEND, it.may); assertFalse(it.record); assertTrue(it.ours) }
    }

    @Test fun `after the update a room of this phone's own is completed by itself, and one another phone has sent since is not touched`() {
        val noted = PublicSend.Known(sent = true, before = java.time.Instant.parse(since).toEpochMilli())   // what an update finds: it was sent, and when; no more is known
        assertNull(PublicSend.pictures(false, holds("v9"), noted))
        val there = mapOf("front" to PublicSend.UNKNOWN)                             // and S5 lacks a picture this phone could send
        // an earlier build sent it, so this phone did: a name changed here since, or a picture that never went, goes with no Save and no question
        plan(holds(since, prepOf("m1" to "D1"), by = "0.3.416"), noted, there = there, body = names + ("site" to "Flat 17")).let {
            assertEquals(PublicSend.Record.SEND, it.may); assertTrue(it.record); assertEquals(setOf("right"), it.faces); assertTrue(it.ours, "and its version is known from now on")
        }
        plan(holds(since, by = "0.3.416"), noted, there = cut).let { assertEquals(PublicSend.Record.SEND, it.may); assertFalse(it.record, "where nothing is another way nothing goes"); assertTrue(it.faces.isEmpty()) }
        // a later build sent it: that was another phone, and what is another way here may be the older
        val theirs = holds("v9", prepOf("m1" to "D1"))
        for (unsent in listOf(false, true)) plan(theirs, noted, there = there, unsent = unsent).let {
            assertFalse(it.record); assertTrue(it.faces.isEmpty()); assertFalse(it.ask, "marks not saved yet are nothing to ask about"); assertFalse(it.ours, "and the version stays unknown")
        }
        assertTrue(plan(theirs, PublicSend.Known(sent = true, saved = true), there = there).ask)
        assertTrue(plan(theirs, noted, there = there, body = names + ("site" to "Flat 17")).ask, "it stands at another site here than there: the person says which")
        assertFalse(plan(theirs, noted, there = there, body = names - "site").ask, "a name this phone does not have is no other one")
        // where they say the same it is completed: the picture that is missing goes, and the client S5 had written itself is put right
        plan(holds("2026-12-22T10:00:00.000Z", client = "Mira Test"), noted, there = there).let { assertTrue(it.record); assertEquals(setOf("right"), it.faces); assertTrue(it.ours) }
    }

    @Test fun `MCFT's work keeps its record - the pictures it lacks and the figures of its own marks go on`() {
        val held = holds("v2", prepOf("m1" to "D1", "m9" to "D2"), held = true)
        val known = PublicSend.Known(version = "v1", faces = mapOf("front" to "old"), saved = true)
        assertNull(PublicSend.pictures(false, held, known), "what is there is asked, not assumed")
        val p = plan(held, known, there = mapOf("front" to PublicSend.UNKNOWN), unsent = true)
        assertFalse(p.record); assertFalse(p.ask, "it cannot be replaced, so there is nothing to ask")
        assertEquals(setOf("right"), p.faces, "never one that is there"); assertEquals(setOf("D1"), p.codes)
    }

    @Test fun `a picture that is too large is not claimed by the record, and does not send it round and round`() {
        val known = PublicSend.Known(version = "v1", faces = mapOf("front" to "a"), large = mapOf("right" to "b"))
        val p = plan(holds("v1", surfaces = """{"front":{"a":2678,"b":2677,"image":true},"right":{"a":2678,"b":2677,"image":false}}"""), known)
        assertEquals(setOf("right"), p.without); assertFalse(p.record, "S5's record says so already"); assertTrue(p.faces.isEmpty())
        assertTrue(plan(holds("v1"), known).record, "a record that claims it is put right")
    }

    @Test fun `which pictures are there is this phone's own note only while the record is the one it knows`() {
        val noted = PublicSend.Known(version = "v1", faces = cut, sent = true)
        assertEquals(cut, PublicSend.pictures(false, holds("v1"), noted))
        assertNull(PublicSend.pictures(false, holds("v2"), noted)); assertNull(PublicSend.pictures(false, holds("v1", held = true), noted))
        assertNull(PublicSend.pictures(false, holds("v1"), PublicSend.Known("v1")), "an earlier build sent it")
        assertNull(PublicSend.pictures(false, holds("v1"), PublicSend.Known(null, faces = cut)), "no version of it is known here")
        assertEquals(emptyMap(), PublicSend.pictures(true, null, noted), "S5 has no such capture, so none of its pictures")
        assertEquals(cut, PublicSend.pictures(false, null, noted), "an S5 that gives nothing back: this phone's note is all there is")
        assertEquals(emptyMap(), PublicSend.pictures(false, null, PublicSend.Known()))
    }

    @Test fun `a full store is tried again when a room was taken since, or by one room after six hours - never round and round`() {
        val refused = linkedMapOf("c1" to 1_000L, "c2" to 5_000L, "c3" to 3_000L)
        fun of(taken: Long, now: Long) = PublicSend.full(refused, taken, now)
        assertEquals(emptyList(), of(taken = 4_999, now = 6_000), "S5 said no after the last room it took")
        assertEquals(listOf("c1", "c2", "c3"), of(taken = 5_001, now = 6_000), "it took one since: there is room again")
        assertEquals(emptyList(), of(taken = 0, now = 5_000 + PublicSend.FULL_WAIT_MS))
        assertEquals(listOf("c1"), of(taken = 0, now = 5_001 + PublicSend.FULL_WAIT_MS), "one asks for them all")
        assertEquals(emptyList(), PublicSend.full(emptyMap(), 9, 9_999_999_999))
    }

    @Test fun `the sync starts a room nothing else would start - and none whose job runs, or starts with the internet`() {
        fun due(state: String?, short: Boolean = false) = PublicSend.Job.entries.filter { job -> PublicSend.due(state, short) { job } }
        assertEquals(PublicSend.Job.entries.toList(), due(null), "never queued")
        assertEquals(listOf(PublicSend.Job.NONE), due("waiting"), "its job ended in the middle, or was never kept: without this the room waits for good")
        assertEquals(listOf(PublicSend.Job.NONE, PublicSend.Job.WAITS), due("error"), "there is internet: it does not wait out its half hour")
        assertEquals(emptyList(), due("done")); assertEquals(PublicSend.Job.entries.toList(), due("done", short = true))
        assertEquals(emptyList(), due("refused"), "a refusal waits for a Save, a sign-in or space")
        assertEquals(PublicSend.Job.entries.toList(), due("refused", short = true), "S5 was asked for it under another account than the one signed in now")
    }

    @Test fun `a record goes by itself only when it says something else - a name, a size, a picture`() {
        val there = map("""{"client_name":"Asha","site":"Flat 9","project_title":"2 BHK","surfaces":{
            "front":{"a":2678,"b":2677.0,"image":true},"right":{"a":3319,"b":2677,"image":false}}}""")
        fun mine(client: String? = "Asha", site: String? = "Flat 9", title: String = "2 BHK") = mapOf("client_name" to client, "site" to site, "project_title" to title)
        val surfaces = map("""{"front":{"a":2678.0,"b":2677,"image":true},"right":{"a":3319.0,"b":2677.0,"image":false}}""")
        fun differs(names: Map<String, Any?> = mine(), s: Map<String, Any?> = surfaces) = PublicSend.differs(names, s, there)
        assertFalse(differs(), "2678 and 2678.0 are one size")
        assertTrue(differs(mine(client = "Asha Rao"))); assertTrue(differs(mine(site = "Flat 10"))); assertTrue(differs(mine(title = "3 BHK")))
        assertFalse(differs(mine(client = null, site = "", title = " ")), "a name this phone does not have takes none off S5")
        assertFalse(differs(mine(client = " Asha\n")), "S5 keeps a name on one line")
        assertTrue(differs(s = map("""{"front":{"a":2678,"b":2677,"image":true},"right":{"a":3319,"b":2677,"image":true}}""")), "a picture the record does not name is not shown on the web")
        assertTrue(differs(s = map("""{"front":{"a":2500,"b":2677,"image":true},"right":{"a":3319,"b":2677,"image":false}}""")))
        assertFalse(PublicSend.differs(mine(client = "x".repeat(200)), emptyMap(), mapOf("client_name" to "x".repeat(140), "site" to "Flat 9", "project_title" to "2 BHK")), "S5 keeps 140 characters")
    }

    @Test fun `what a room is called is compared name by name - S5's as its record says it, and one this phone does not have is no difference`() {
        fun n(client: String?, site: String?, title: String?) = PublicSend.names(mapOf("client_name" to client, "site" to site, "project_title" to title))
        val there = n("Asha", "Flat 9", "2 BHK")
        assertEquals(there, PublicSend.names(map(whole)), "a whole record says no more than its three names")
        assertFalse(PublicSend.renamed(n(" Asha\n", "Flat 9", "2 BHK"), there)); assertFalse(PublicSend.renamed(n(null, "", " "), there))
        for (here in listOf(n("Asha Rao", "Flat 9", "2 BHK"), n("Asha", "Flat 17", "2 BHK"), n("Asha", "Flat 9", "2BHK"), n(null, "Flat 17", null))) assertTrue(PublicSend.renamed(here, there), here)
        assertTrue(PublicSend.renamed(there, n(null, "Flat 9", "2 BHK")), "a client S5 was never told")
    }

    @Test fun `where S5 keeps MCFT's record only the figures of its own marks go on`() {
        val mine = map("""{"w":{"front":{"els":[{"id":"m1","code":"D1"},{"id":"m2","code":"D2"},{"id":"m3","code":"W1"}]}}}""")
        val theirs = map("""{"w":{"front":{"els":[{"id":"m1","code":"D1"},{"id":"m9","code":"D2"},{"id":"m3","code":"W7"}]}}}""")
        val codes = PublicSend.shared(mine, theirs)
        assertEquals(setOf("D1"), codes, "D2 is another mark's code there, and W1 was named again")
        val p = Readings.Push(mapOf("D1.w" to 900.0, "D1.h" to null, "D2.w" to 1.0, "D11.w" to 2.0), mapOf("D1.w" to "t1", "D1.h" to "t2", "D2.w" to null, "D11.w" to null))
        val on = PublicSend.going(p, emptyMap(), codes)
        assertEquals(setOf("D1.w", "D1.h"), on.set.keys); assertEquals(mapOf("D1.w" to "t1", "D1.h" to "t2"), on.base)
        assertSame(p, PublicSend.going(p, emptyMap(), null), "nothing held back: the same push")
        assertEquals(setOf("D1.w", "D2.w", "D11.w"), PublicSend.going(p, mapOf("D1.h" to null, "D2.w" to 5.0), null).set.keys,
            "a delete S5 did not take is not sent again, a figure changed since is")
    }

    @Test fun `the room says how much of it is there, and the plain reason for a face that cannot go`() {
        val all = SurveyPrep.SURFACES
        val lined = setOf("front", "right", "back", "floor")
        val keys = mapOf("front" to "a", "right" to "b", "floor" to "c")
        val p = PublicSend.photos(all, { it in lined }, keys, there = mapOf("front" to "a", "right" to "old"), large = mapOf("floor" to "c"), has = { true })
        assertEquals(2, p.sent); assertEquals(6, p.of)
        assertEquals(mapOf(PublicSend.Why.SHAPE to listOf("back"), PublicSend.Why.LINES to listOf("left", "ceil"), PublicSend.Why.LARGE to listOf("floor")), p.why)
        // its lines moved since it was too large: it is tried again, so nothing is wrong with it
        assertTrue(PublicSend.photos(listOf("floor"), { true }, keys, emptyMap(), mapOf("floor" to "old"), { true }).why.isEmpty())
        // a room that came back: what S5 never had, this phone cannot send
        assertEquals(mapOf(PublicSend.Why.GONE to listOf("right")), PublicSend.photos(listOf("front", "right"), { it == "front" }, mapOf("front" to "a"),
            mapOf("front" to "a"), emptyMap(), { it == "front" }).why)
    }

    @Test fun `a 409 of a record is MCFT's own work or a refusal of the room, never a frozen room's`() {
        fun of(code: Int, body: String) = PublicSend.mcft409(MiniRead, code, json(body))
        assertTrue(of(409, """{"error":"MCFT's vendor review has started","layer":"vendor"}"""))
        assertTrue(of(409, """{"error":"MCFT's own work has started"}"""), "it has no key of its own: the capture's `held` settles it")
        assertFalse(of(409, """{"error":"frozen","frozen":true,"freeze":{}}"""))
        assertFalse(of(400, """{"error":"x","layer":"vendor"}"""))
    }

    // ---- a fresh token for a 401, once ----

    private class Http(val code: Int) : Exception("http $code")
    private val is401: (Exception) -> Boolean = { (it as? Http)?.code == 401 }

    @Test fun `a delete S5 refuses is said in plain words, and one it did not answer is asked again`() {
        val s5 = "web answered 409: another sentence of S5's"
        fun of(code: Int, body: String) = PublicSend.undeleted(MiniRead, code, json(body), s5)
        // MCFT's own work, and a room MCFT has frozen: S5's docs/public-send.md, "for a delete"
        assertEquals(UploadNote.PUBLIC_STAYS_HELD, of(409, """{"error": "x", "held": true}"""))
        assertEquals(UploadNote.PUBLIC_STAYS_FROZEN, of(409, """{"error": "x", "frozen": true, "freeze": {"revision": 1}}"""))
        // any other no is S5's own sentence: a project that is not the account's own, a name that is none, an S5 from before deletes
        for (code in listOf(400, 404, 405, 409)) assertEquals(s5, of(code, """{"error": "x"}"""), "$code"); assertEquals(s5, of(409, """{"held": "true"}"""), "the key says it, not a word")
        // no answer to the question: it waits for a sign-in, an approval, or S5 -- nothing is gone from the phone, and it is asked again
        for (code in listOf(408, 429, 500, 502, 503)) assertNull(of(code, """{"error": "x", "held": true}"""), "$code")
        assertNull(of(401, """{"error": "x"}""")); for (s in listOf("new", "pending", "declined", "removed")) assertNull(of(403, """{"error": "x", "status": "$s"}"""), s)
    }

    @Test fun `a capture goes at MCFT first and from this phone after S5 has answered - and its job is the one that would have sent it`() {
        val up = app("AsIsUpload.kt"); val rooms = app("PublicRooms.kt")
        // noted before anything else; the job in the place of its send, through the one queue, and nothing but a Save sends it
        val drop = rooms.substringAfter("fun drop(context: Context, id: String): Boolean = runCatching {").substringBefore("}.isSuccess")
        order(drop, "change(context, id) { it.drop = true; it.stays = null }", "AsIsUpload.start(context, id)")
        val queue = up.substringAfter("fun enqueue(context: Context, captureId: String, saved: Boolean = true) {").substringBefore("\n    }\n")
        order(queue, "if (BuildConfig.PUBLIC_SIGNIN && !saved && PublicRooms.read(context, captureId)?.drop == true) return", "PublicRooms.queued(context, captureId, saved)", "start(context, captureId)")
        assertEquals(1, count(up, ".enqueueUniqueWork(workName(captureId), ExistingWorkPolicy.REPLACE, req)")); assertTrue("if (saved) { k.save = System.currentTimeMillis(); k.not = null; k.drop = false; k.stays = null }" in rooms, "a Save takes the delete back")
        // the job asks S5 to delete it before it reads or sends anything of it, by the same credential and for the same account
        order(up, "if (who == null || who != account.who || !PublicRooms.mine(ctx, id, account)) {", "fun drops(): Boolean = BuildConfig.PUBLIC_SIGNIN && PublicRooms.read(ctx, id)?.drop == true", "if (drops()) try {", "if (PublicRooms.dropped(ctx, id)", "return Result.success()",
            "return ended(e) ?: Result.retry()", "val saved = if (BuildConfig.PUBLIC_SIGNIN) PublicRooms.saved(ctx, id) else 0L")
        // and a send that runs when it is asked for ends with the request it is in: no record, no picture and no figure follows
        val send = up.substringAfter("val recordUrl = ")
        order(send, "if (drops()) return Result.success()", "ClientRename.GATE.withLock { putRecord() }", "for ((s, f) in frames) {", "if (drops()) return Result.success()", "FaceWriter.jpegOf(", "if (drops()) return Result.success()", "ReadingsSync.push(")
        assertEquals(1, count(up, "\"DELETE\" -> b.delete()"))

        val gone = rooms.substringAfter("suspend fun dropped(").substringBefore("\n    }\n")
        // S5 first: until it has answered nothing of the phone's copy is touched, and what S5 has of it is not taken for known
        order(gone, "change(context, id) { k -> k.faces.also { k.faces = null } }", "send(\"DELETE\", host + PublicSend.path(AsIsPath.record(\"\", c.webRoom, id)) { AsIsUpload.seg(it) })",
            // its last record was never answered: the list says whether it landed after all
            "if (read(context, id)?.sending != null && (PublicRestore.rows(", "throw IOException(",
            // then the row, in one step with the last look at what the person wants; then what nothing reads any more; the note last
            "synchronized(LOCK) { (read(context, id)?.drop == true).also { if (it) { RoomsBack.deleted(context, id); store.delete(id) } } }", "if (!goes) return false", "deleteCaptureFiles(context, id,", "AsIsUpload.forget(context, id)", "RoomsBack.moved()")
        // refused for good it stays, and says why; any other failure is thrown, and the job asks again
        order(gone, "PublicSend.undeleted(JsonRead, e.code,", "if (e.refused) change(context, id) { k -> k.faces = faces; if (why != null) { k.drop = false; k.stays = why } }", "if (why == null) throw e\n                return false\n")
        assertEquals(1, count(rooms, "store.delete(")); assertEquals(1, count(rooms, "\"DELETE\""), "one capture at a time, by the person's own tap: no bulk delete anywhere"); assertFalse("\"DELETE\"" in app("RoomsBack.kt") + app("SyncWorker.kt") + app("MainActivity.kt"))
        // the sync asks again for one that waits, and sends nothing of it
        order(rooms.substringAfter("suspend fun queue("), "if (read(context, id)?.drop == true) { if (can && job(context, id) != PublicSend.Job.RUNS) AsIsUpload.start(context, id); continue }", "val prep = preps.load(id) ?: continue")
    }

    @Test fun `the question offers a delete at MCFT only for what the account signed in now has there, last and apart, and says it cannot be undone`() {
        val rooms = app("PublicRooms.kt"); val main = app("MainActivity.kt"); val ui = app("CaptureScreens.kt")
        assertTrue("AsIsUpload.publicCanSend(context) && mine(context, id) && read(context, id)?.let { it.version != null && !it.gone && it.ask == null } == true" in rooms.substringAfter("fun deletable(").substringBefore("\n\n"), "approved, its own, S5 gave its record a version this phone knows, and no question about another copy is open")
        assertEquals(1, count(main, "onDeleteAtMcft = if (BuildConfig.PUBLIC_SIGNIN && remember(cap.deviceId, PublicRooms.tick) { PublicRooms.deletable(context, cap.deviceId) }) ({")); assertEquals(1, count(main, "if (PublicRooms.drop(context, cap.deviceId)) {")); assertEquals(1, count(main, "PublicRooms.keep("))
        val row = ui.substringAfter("private fun DeleteRow(")
        // Cancel, this phone alone, and -- after a gap, in red -- both; without the offer the dialog is the one every build had
        order(row, "Text(if (withMcft) tx.app_goes_phone_mcft_keeps", "if (onDeleteAtMcft != null) {", "Text(tx.app_goes_mcft_too)", "if (onDeleteAtMcft == null) TextButton(onClick = { confirm = false; onDelete() }) {", "Text(tx.common_delete)",
            "Text(tx.common_cancel)", "onDelete() }) { Text(tx.app_delete_phone_only) }", "Spacer(Modifier.height(16.dp))", "onDeleteAtMcft() }", "contentColor = MaterialTheme.colorScheme.error", "Text(tx.app_delete_here_and_mcft)", "dismissButton = if (onDeleteAtMcft != null) null else ({", "Text(tx.common_keep)")
        for (says in listOf("MCFT's copy goes too", "This cannot be undone")) assertTrue(says in com.malletcrafts.interiorestimate.pano.i18n.Tx.EN.app_goes_mcft_too, says)
        // while S5 has not answered the capture is here, says so and can be kept; nothing opens it, and its screen goes with it
        order(row, "if (onKeep != null) {", "Text(tx.send_drop", "onClick = onKeep", "Text(tx.app_keep_capture)", "return", "if (confirm) {")
        assertTrue(main.substringAfter("fun openSurveyFor(").substringBefore("surveyExport = export").contains("if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.dropping(context, deviceId)) { lastResult = { tx -> tx.send_drop }; return }"))
        assertEquals(1, count(main, "if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.dropping(context, c.deviceId)) { navCapture = c; navFace = null }\n                        else if ("), "its tile opens the screen it can be kept on")
        assertTrue("val openSurvey: (() -> Unit)? = if (dropping) null else\n" in main && "navCapture?.let { c -> queue.none { it.deviceId == c.deviceId } } == true) { navCapture = null; navFace = null }" in main.substringAfter("LaunchedEffect(RoomsBack.tick) {").substringBefore("\n    }\n"))
        assertEquals(1, count(rooms, "if (k?.drop == true) return UploadNote.dropLine(tx, if (AsIsUpload.publicCanSend(context)) null else PublicSend.waiting(phase, account.status)) to false"))
    }

    @Test fun `survey prep does not open on a capture that was deleted here and at MCFT while its picture was being read`() {
        val main = app("MainActivity.kt"); val rooms = app("PublicRooms.kt")
        // asked as it is tapped, and said ...
        assertTrue(main.substringAfter("fun openSurveyFor(").substringBefore("surveyExport = export").contains("if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.dropping(context, deviceId)) { lastResult = { tx -> tx.send_drop }; return }"))
        // ... and asked again when its picture is read: that takes a while, and the capture's own screen, with its Delete, is in use meanwhile
        val load = main.substringAfter("fun loadSurvey(row: CaptureStore.Capture, size: DoubleArray) {").substringBefore("\n    }\n")
        order(load, "FaceWriter.previewPano(", "withContext(Dispatchers.Main) {", "surveyLoading = false", "if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.shut(context, row.deviceId)) return@withContext", "surveyKept = KeptSurvey(row, title, it, size)")
        // on its way out it stays shut, and so does one that is gone already: S5 may have answered while the picture was read, and marks saved then would have no capture
        assertTrue("fun shut(context: Context, id: String): Boolean = dropping(context, id) || CaptureStore(context).all().none { it.deviceId == id }\n" in rooms)
        // every way to survey prep on a kept capture ends in that one place: the tile, the capture's own row, the Export chip, the tour's demo, and the room size asked first
        assertEquals(1, count(main, "surveyKept = KeptSurvey(")); assertEquals(3, count(main, "loadSurvey(row, ")); assertEquals(1, count(main, "onOk = { size -> surveyAskDims = null; loadSurvey(row, size) },"))
        assertEquals(4, count(main, "openSurveyFor(") - count(main, "fun openSurveyFor("), "and all of them come through the first question")
    }

    @Test fun `a delete that MCFT has not answered does not wait for its account to come back - a sign-out takes it back, and so does another account's sign-in`() {
        val rooms = app("PublicRooms.kt"); val state = app("PublicSigninClient.kt")
        // left noted it is unseen while its account is away -- the line, the Keep button and the lock on the room are for the account that is
        // signed in -- and is asked of S5 by the first sync after that account is back
        assertTrue("fun dropping(context: Context, id: String): Boolean = mine(context, id) && read(context, id)?.drop == true" in rooms)
        assertEquals(1, count(rooms, "val rows = store.all().asReversed().filter { mine(context, it.deviceId) }"))
        // so every one is taken back, as "Keep this capture" takes one back: the capture stays, here and at MCFT
        assertTrue("for (c in CaptureStore(context).all()) if (read(context, c.deviceId)?.drop == true) runCatching { change(context, c.deviceId) { it.drop = false } }" in
            rooms.substringAfter("fun keepAll(context: Context) {").substringBefore("\n    }\n"))
        // as the person signs out, before anything of the sign-in is forgotten
        order(state.substringAfter("suspend fun signOut() {").substringBefore("\n    }\n"), "PublicRooms.keepAll(context)", "val session = PublicSession.forget()", "save(PublicAccount(welcomed = true))")
        // and a sign-out that was tapped is done, also where the page it was tapped on closes while the deletes are taken back
        order(state.substringAfter("suspend fun signOut() {").substringBefore("\n    }\n"), "withContext(NonCancellable) {", "PublicRooms.keepAll(context)", "screen = null", "if (session != null) PublicApi.signout(session)")
        // and where Google names another account than the one held -- or one to a phone that held none, whose rooms a backup carried there -- before it is this phone's
        order(state.substringAfter("fun named(context: Context, email: String, who: String?) {").substringBefore("\n        }\n"), "val same = ", "if (!same) PublicRooms.keepAll(context)", "write(context, (if (same) was else PublicAccount())")
        // the account that is signed in becomes another one, or nobody, in those two places alone
        assertEquals(2, count(state, "PublicRooms.keepAll(context)")); assertEquals(1, count(state, "save(PublicAccount(")); assertEquals(1, count(state, "else PublicAccount())"))
        assertEquals(setOf("save(PublicAccount(welcomed = true))", "write(context, (if (same) was else PublicAccount()).copy(welcomed = true, email = email, who = who))"),
            Regex("""(?:save|write)\((?:context, )?\(?(?:if \(same\) was else )?PublicAccount\(.*""").findAll(state).map { it.value.trim() }.toSet())
    }

    @Test fun `no 401 - one call and no token asked for`() {
        var calls = 0
        var asked = 0
        assertEquals("ok", PublicSend.freshOnce(is401, { asked++; true }) { calls++; "ok" })
        assertEquals(1, calls)
        assertEquals(0, asked)
    }

    @Test fun `a 401 gets one fresh token and the same request once more`() {
        var calls = 0
        var asked = 0
        val got = PublicSend.freshOnce(is401, { asked++; true }) { if (++calls == 1) throw Http(401) else "second" }
        assertEquals("second", got)
        assertEquals(2, calls)
        assertEquals(1, asked)
    }

    @Test fun `a second 401 is the answer - never a third request`() {
        var calls = 0
        var asked = 0
        val e = assertFailsWith<Http> { PublicSend.freshOnce<String>(is401, { asked++; true }) { calls++; throw Http(401) } }
        assertEquals(401, e.code)
        assertEquals(2, calls)
        assertEquals(1, asked)
    }

    @Test fun `a 401 with no fresh token is not sent again`() {
        var calls = 0
        var asked = 0
        assertFailsWith<Http> { PublicSend.freshOnce<String>(is401, { asked++; false }) { calls++; throw Http(401) } }
        assertEquals(1, calls)
        assertEquals(1, asked)
    }

    @Test fun `any other failure is passed on untouched, with no token asked for`() {
        var calls = 0
        var asked = 0
        assertEquals(503, assertFailsWith<Http> { PublicSend.freshOnce<String>(is401, { asked++; true }) { calls++; throw Http(503) } }.code)
        assertFailsWith<IllegalStateException> { PublicSend.freshOnce<String>(is401, { asked++; true }) { calls++; error("x") } }
        assertEquals(2, calls)
        assertEquals(0, asked)
        // the second request's own failure is the answer
        var n = 0
        assertEquals(409, assertFailsWith<Http> { PublicSend.freshOnce<String>(is401, { true }) { if (++n == 1) throw Http(401) else throw Http(409) } }.code)
    }

    // ---- the notes are keyed ----

    @Test fun `PublicSend holds no client-id-shaped string and reads no text table`() {
        val src = File("src/main/kotlin/com/malletcrafts/interiorestimate/pano/PublicSend.kt").readText()
        assertFalse(src.contains("apps.googleusercontent.com"))
        assertFalse(src.contains("i18n.Tx"), "pure: the notes are stored English, rendered by UploadNote.line")
    }

    // ---- the app's side, read as text (CI compiles :app; these pins say what it must keep) ----

    private fun app(name: String): String =
        File("../app/src/main/kotlin/com/malletcrafts/interiorestimate/$name").readText()

    private fun count(text: String, needle: String): Int = text.split(needle).size - 1

    /** The needles stand in [text], each after the one before. */
    private fun order(text: String, vararg needles: String) {
        var at = -1
        for (n in needles) { val i = text.indexOf(n, at + 1); assertTrue(i > at, "'$n' does not follow (at $i, after $at)"); at = i }
    }

    @Test fun `the uploader sends a public room through the one job - gated, one at a time, in order`() {
        val up = app("AsIsUpload.kt")
        // gated: nothing is sent, and nothing is queued again, for an account staff have not approved
        assertTrue(up.contains("if (!PublicSignin.canSend(phase)) {"))
        assertTrue(up.contains("PublicToken.ready && PublicAccount.read(context).let { PublicSignin.canSend("))
        // one request at a time for a user: the whole job runs under one gate in the public copy only
        assertEquals(1, count(up, "if (BuildConfig.PUBLIC_SIGNIN) AsIsUpload.PUBLIC_GATE.withLock { work() } else work()"))
        // a 401 gets ONE fresh token: the look at what S5 holds, the record, each picture, the record once more without a
        // picture that was too large, the readings (24 Dec 2026, DESIGN-public-signin §26) and the delete at MCFT (25 Dec, §27)
        assertEquals(6, count(up, "PublicSend.freshOnce({ expired(it) }, { fresh() })"))
        assertEquals(1, count(up, "if (e.code == 401) PublicToken.refused()"), "a second 401 waits for a tap, it never loops")
        // the same seam, by build: the public address is made in :pano and nowhere in :app
        assertTrue(up.contains("if (BuildConfig.PUBLIC_SIGNIN) PublicSend.path(segments) { AsIsUpload.seg(it) }"))
        // Survey and Wish list only, checked on the phone before it is sent
        assertTrue(up.contains("SurveyPrepStore.toJson(PublicSend.prep("))
        assertTrue(up.contains("PublicSend.figures(actual, PublicSend.vendorCodes(SurveyPrepStore.toMap(prepJson)))"))
        assertTrue(up.contains("if (BuildConfig.PUBLIC_SIGNIN && !PublicSend.roomOk(c.webRoom)) {"))
        assertTrue(up.contains("record.size > PublicSend.RECORD_MAX"))
        assertTrue(up.contains("jpeg.size > PublicSend.IMAGE_MAX"))
        // the order: the record, then the pictures, then the readings - and the queue is told when it is done
        val record = up.indexOf("ClientRename.GATE.withLock { putRecord() }")
        val image = up.indexOf("url(AsIsPath.image(c.project, c.webRoom, c.deviceId, s))")
        val push = up.indexOf("ReadingsSync.push(ctx, id, auth, c.project, c.webRoom, c.deviceId,")
        val done = up.indexOf("AsIsUpload.setState(ctx, id, \"done\",")
        val told = up.indexOf("if (BuildConfig.PUBLIC_SIGNIN) SyncWorker.syncNow(ctx)")
        assertTrue(record in 0 until image && image < push && push < done && done < told, "$record $image $push $done $told")
        // the staff build's own rules are still read only by the staff build
        assertTrue(up.contains("if (c.project.isBlank() && !BuildConfig.PUBLIC_SIGNIN) {"))
        assertTrue(up.contains("if (e.code == 409 && !BuildConfig.PUBLIC_SIGNIN) LayerSync.keepRefused("))
    }

    @Test fun `a sign-in S5 does not answer is tried again, and no room is left waiting with nothing to start it`() {
        // WorkManager ends a job that throws as FAILED and never runs it again: the credential is taken inside a catch
        val taken = app("AsIsUpload.kt").substringAfter("val token = try { PublicToken.current() ?: PublicToken.fresh() } catch (e: java.io.IOException) {").substringBefore("PublicSend.BEARER + token")
        val again = taken.substringBefore("} ?: run {")
        assertTrue("AsIsUpload.setState(ctx, id, \"error\", UploadNote.WEB_UNREACHABLE)" in again && "return Result.retry()" in again, again)
        assertEquals(1, count(app("PublicRooms.kt"), "if (PublicSend.due(state, short) { job(context, id) }) AsIsUpload.enqueue(context, id, saved = false)"))
        // some phones refuse the callback itself: the app opens and syncs all the same
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "runCatching { getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(online) }"))
        assertEquals(1, count(main, "runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(online) }"))
    }

    @Test fun `the uploader looks at what S5 holds before a record goes, and sends no more than the plan says`() {
        val up = app("AsIsUpload.kt")
        val look = up.indexOf("var go: PublicSend.Plan? = if (BuildConfig.PUBLIC_SIGNIN) look() else null")
        val ask = up.indexOf("if (go?.ask == true) {")
        val record = up.indexOf("if (go == null || go.record) try {")
        assertTrue(look in 0 until ask && ask < record && record < up.indexOf("ClientRename.GATE.withLock { putRecord() }"), "$look $ask $record")
        assertTrue(up.substring(ask, record).contains("UploadNote.PUBLIC_NEWER") && up.substring(ask, record).contains("return Result.failure()"), "asked about: nothing goes")
        assertEquals(1, count(up, "if (go != null && s !in go.faces) continue"), "no picture the plan does not name")
        assertEquals(1, count(up, "c.deviceId, figures, go?.codes)"), "and no figure of another mark")
        assertEquals(1, count(up, "PublicRooms.recorded(ctx, c, who, whole) { send() }"), "what goes is noted around every record PUT, the record as it goes")
        // a room S5 has nothing of any more ends there, before the record; one whose record is another's goes to its end with nothing sent
        val gone = "if (go?.may == PublicSend.Record.GONE) {"
        assertEquals(1, count(up, gone)); assertTrue(up.indexOf(gone) in look until ask && "UploadNote.PUBLIC_GONE" in up.substring(up.indexOf(gone), ask) && "return Result.failure()" in up.substring(up.indexOf(gone), ask))
        assertTrue(up.indexOf("if (go?.may == PublicSend.Record.ASK) null else try {") in record until up.indexOf("ReadingsSync.push(ctx, id, auth,"), "the plan has no record and no picture for it, and here no figure")
        // the Save a job answers to is read before the survey prep it sends, so one made meanwhile is never taken for sent
        assertTrue(up.indexOf("PublicRooms.saved(ctx, id)") in 0 until up.indexOf("SurveyPrepStore(ctx).loadText(id)"))
        assertTrue(up.indexOf("if (go != null && !PublicRooms.done(ctx, id, saved)) return Result.success()") in 0 until up.indexOf("AsIsUpload.setState(ctx, id, \"done\","))
        // a refusal in the middle ends the job as refused, never as done
        assertTrue(up.contains("if (BuildConfig.PUBLIC_SIGNIN && (e.code == 401 || e.code == 403 || e.code == 409)) throw e"), "of a picture")
        assertTrue(up.contains("if (BuildConfig.PUBLIC_SIGNIN && e.refused) throw e"), "of the figures")
        // what S5 has and what goes is :pano's to say: the look only reads, notes and asks it
        val rooms = app("PublicRooms.kt")
        for (rule in listOf("PublicSend.stored(", "PublicSend.pictures(", "PublicSend.plan(", "PublicSend.full(", "PublicSend.going(", "PublicSend.photos("))
            assertEquals(1, count(rooms, rule), rule)
        assertTrue(rooms.contains("if (got.body != null && stored == null) unread()"), "an answer that cannot be read is no 'S5 has none'")
        assertTrue(rooms.contains("if (got.absent) ReadingsSync.forget(context, id)"), "a capture deleted there gets every figure again")
        assertTrue(rooms.indexOf("if (plan.may == PublicSend.Record.GONE) return plan") in 0 until rooms.indexOf("if (got.absent) ReadingsSync.forget(context, id)"), "when it goes again: until then nothing of it is touched")
        // the version this phone knows moves in three places: S5's record is its own, S5 took its record, the room came back
        assertEquals(3, count(rooms, "k.version = ")); assertTrue(rooms.contains("if (plan.ours) { k.version = stored?.version; k.sending = null }"))
        val put = rooms.substringAfter("fun recorded(").substringBefore("\n    }\n")
        assertTrue(put.indexOf("it.sending = PublicSend.print(said)") in put.indexOf("val said = SurveyPrepStore.toMap(record)") until put.indexOf("put()"), "noted before it goes")
        assertEquals(1, count(put, "if (e.refused) change(context, id) { it.sending = null }"), "and only S5's own no takes it away")
        // an older capture's record that went by itself took the newest one's place on staff's page: every newer one goes after it, also
        // when it waits already and has nothing else to say -- so that the next newest is S5's current one when the newest is deleted there
        // (a room's first send with no Save this build knows of is one by itself too: nobody saved it, or an earlier build did -- and
        // that Save, which was only taken for granted, ends with this answer: the test below)
        assertEquals(1, count(put.substringAfter("put()"), "if ((read(context, id)?.save ?: 0L) <= 1L) after(context, c)"))
        assertTrue("for (n in CaptureStore(context).all()) if (n.webRoom == c.webRoom && n.createdAt > c.createdAt && sent(context, n.deviceId)) change(context, n.deviceId) { it.last = true }" in
            rooms.substringAfter("private fun after(context: Context, c: CaptureStore.Capture) {").substringBefore("\n    }\n"))
    }

    @Test fun `a Save that was only taken for granted ends with its record's answer - a send cut short after it completes its pictures and sends no record again`() {
        val rooms = app("PublicRooms.kt")
        // taken for granted: the first note of a room whose send was never done -- nobody saved it, or an earlier build left it waiting
        assertTrue("if (AsIsUpload.stateOf(context, id) == \"done\") it.sent = true else it.save = 1L" in rooms.substringAfter("fun <T> change(").substringBefore("val out = how(k)"))
        // S5's answer to its record ends it, in the one step that notes the answer: no later try takes it for a Save
        order(rooms.substringAfter("fun recorded(").substringBefore("\n    }\n").substringAfter("put()"), "k.version = answer.optString(\"updated_at\")", "k.sending = null", "if (k.save == 1L) k.save = 0L")
        // nothing else ends a Save but the end of its own send, and a room that came back, which nobody has saved here
        assertEquals(3, count(rooms, "k.save = 0")); assertTrue("(k.save <= save).also { if (it) k.save = 0 }" in rooms.substringAfter("fun done(").substringBefore("\n    }\n")); assertTrue("k.save = 0\n" in rooms.substringAfter("fun restored(").substringBefore("\n    }\n"))
        // WHAT THE RULE THEN DOES. The record is there and one picture of two; the other could not go (no signal, memory, a 5xx).
        // While the Save still counted, every try sent the record again -- by itself, so every newer capture of the room went after it again, at every sync
        assertTrue(plan(holds("v1"), PublicSend.Known(version = "v1", faces = mapOf("front" to "a"), sent = true, saved = true)).record)
        // ended, the try that follows completes the picture and says nothing: the newer ones went after it once, and the newest stays S5's current one
        plan(holds("v1"), PublicSend.Known(version = "v1", faces = mapOf("front" to "a"), sent = true)).let { assertEquals(PublicSend.Record.SEND, it.may); assertFalse(it.record); assertEquals(setOf("right"), it.faces) }
        // and the job that read the Save as it began (1) ends through, for none is noted after it (0)
        assertTrue("fun saved(context: Context, id: String): Long = read(context, id)?.save ?: change(context, id) { it.save }" in rooms)
    }

    @Test fun `a record that went by itself and whose answer never came is found at S5 by the next look, and the newer captures go after it then`() {
        // an older capture was renamed: its record went by itself, S5 stored it -- which made that capture the room's current one -- and the answer was lost
        val sent = whole.replace("\"Asha\"", "\"Asha Rao\"")
        val known = PublicSend.Known("v1", faces = cut, sent = true, sending = PublicSend.print(map(sent)))
        val landed = theirs("v2") { sent }
        assertTrue(PublicSend.arrived(landed, known), "S5 has another version than the one this phone knew, and it says what was on its way")
        // the try that follows has nothing left to say, so nothing of it sent the newer ones after it
        PublicSend.plan(landed, known, cut, map(sent), cut, false).let { assertEquals(PublicSend.Record.SEND, it.may); assertFalse(it.record); assertTrue(it.faces.isEmpty()); assertTrue(it.ours) }
        assertFalse(PublicSend.arrived(theirs("v1"), known), "it never arrived: S5 has the version this phone knew")
        assertFalse(PublicSend.arrived(theirs("v1") { sent }, known), "nor did one that says what S5's said already: nothing took the current one's place")
        assertFalse(PublicSend.arrived(theirs("v3") { sent.replace("\"x0\":300", "\"x0\":420") }, known), "another phone's record stands there, which is asked about")
        assertFalse(PublicSend.arrived(landed, PublicSend.Known("v1", faces = cut, sent = true)), "nothing was on its way"); assertFalse(PublicSend.arrived(null, known), "S5 has nothing of it")
        assertTrue(PublicSend.arrived(landed, PublicSend.Known(sending = PublicSend.print(map(sent)))), "a first record's answer: no version was known yet")
        // THE APP'S SIDE. Seen by the look, they are marked -- where it went by itself -- before that version is noted as known: whatever
        // ends the app in between, they are found owing again
        val rooms = app("PublicRooms.kt")
        order(rooms.substringAfter("suspend fun look(").substringBefore("\n    }\n"), "val plan = PublicSend.plan(", "if (PublicSend.arrived(stored, known) && was.save <= 1L) after(context, c)",
            "change(context, id) { k ->", "if (plan.ours) { k.version = stored?.version; k.sending = null }")
        // and after an answer the same way round: the newer ones first, the answer's note after them
        order(rooms.substringAfter("fun recorded(").substringBefore("\n    }\n").substringAfter("put()"), "if ((read(context, id)?.save ?: 0L) <= 1L) after(context, c)", "change(context, id) { k ->",
            "k.version = answer.optString(\"updated_at\")", "k.sending = null")
        assertEquals(2, count(rooms, "after(context, c)")); assertEquals(1, count(rooms, "{ it.last = true }"), "one place marks them, asked from the answer and from the look")
        assertEquals(1, count(rooms, "PublicSend.arrived("))
    }

    @Test fun `what S5 calls a room is noted from its own record alone, so a name that did not go is still another one`() {
        val rooms = app("PublicRooms.kt")
        val noted = Regex("""\.names = (.*?)(?: }|;|\n)""").findAll(rooms).map { it.groupValues[1] }.toList()
        assertEquals(listOf("PublicSend.names(stored.record)", "PublicSend.names(said)", "names", "was?.names"), noted, "as S5 gave it, as S5 took it, as the room came back - and kept when the room goes on to another account")
        assertTrue("k.names = PublicSend.names(stored.record)" in rooms.substringAfter("suspend fun look(").substringBefore("\n    }\n")); assertTrue("k.names = PublicSend.names(said)" in rooms.substringAfter("fun recorded(").substringBefore("\n    }\n").substringAfter("put()"), "after S5 took it, never before")
        assertFalse("names" in rooms.substringAfter("fun done(").substringBefore("\n    }\n"), "the end of a send notes none: it does not know what went")
        // the sync looks again wherever this phone calls it otherwise, and never where MCFT's record stays: none of its names goes
        assertEquals(1, count(rooms, "short = !k.held && k.names?.let { PublicSend.renamed(names(context, c), it) } == true || k.ask == null && ("))
        assertEquals(1, count(rooms, "PublicSend.renamed(")); assertFalse("PublicSend.renamed(" in app("AsIsUpload.kt"), "what goes and what asks is :pano's to say (PublicSend.plan)")
    }

    @Test fun `what an earlier build left of a room, and when, is noted before this one writes over it`() {
        val up = app("AsIsUpload.kt"); val rooms = app("PublicRooms.kt")
        val state = up.substringAfter("internal fun setState(").substringBefore("\n    }\n")
        assertTrue(state.indexOf("if (BuildConfig.PUBLIC_SIGNIN && PublicRooms.read(context, id) == null) runCatching { PublicRooms.change(context, id) { } }") in 0 until state.indexOf("f.writeText("), "a job that ends at once has not looked at it yet")
        val queue = up.substringAfter("fun enqueue(context: Context, captureId: String, saved: Boolean = true) {").substringBefore("\n    }\n")
        assertTrue(queue.indexOf("PublicRooms.queued(context, captureId, saved)") in 0 until queue.indexOf("setState("))
        val first = rooms.substringAfter("fun <T> change(").substringBefore("val out = how(k)")
        assertTrue("it.sent = true else it.save = 1L" in first && "it.before = AsIsUpload.at(context, id)" in first, first)
        assertEquals(1, count(rooms, ".before = "), "and never moved after that"); assertEquals(1, count(rooms, "before = was.before)"))
        // asked for under an account it was not sent with, it was not looked at yet: with the one it was sent with it is this phone's own still
        assertEquals(1, count(rooms, "k.faces = if (plan.may == PublicSend.Record.GONE) null else LinkedHashMap(there)"))
    }

    @Test fun `no room is given another client by itself`() {
        // an earlier build left a renamed client's sent rooms behind under the old name. Which project is theirs cannot be told -- it may have
        // been deleted, moved or renamed twice, and "Main site" is every client's -- so they keep the client they have until the person says otherwise
        val rooms = app("PublicRooms.kt"); val back = app("RoomsBack.kt")
        assertEquals(1, count(rooms, "setNames(")); assertTrue("store.setNames(c.deviceId, to, now)" in rooms.substringAfter("fun nameClient(").substringBefore("\n    }\n"), "the person's own answer")
        assertEquals(2, count(back, "setNames(")); assertTrue("if (shell == null) store.insert(row) else store.setNames(id, row.customerName, row.projectTitle)" in back, "a row with nothing in it, filled with what S5 has")
        val list = back.substringAfter("private fun list(").substringBefore("\n    }\n")
        assertTrue("val client = c.customerName.ifBlank { TreeNav.NO_CLIENT }\n" in list && "store.setNames(c.deviceId, client, " in list, "and one listed again keeps its client; one that never had any is filed under none")
        for (by in listOf("AsIsUpload.kt", "SyncWorker.kt")) assertFalse("setNames(" in app(by), by)
    }

    @Test fun `a room is one account's - in the sync, in its job, in what it says and in who is asked`() {
        val rooms = app("PublicRooms.kt")
        assertEquals(1, count(rooms, "val rows = store.all().asReversed().filter { mine(context, it.deviceId) }"), "the sync goes round the account's own rooms")
        assertEquals(1, count(rooms, "CaptureStore(context).all().filter { mine(context, it.deviceId) }"), "whose space is full")
        assertTrue(rooms.substringAfter("private fun sent(context: Context, id: String): Boolean =").trimStart().startsWith("mine(context, id) && "), "and which capture is the newest one S5 has")
        // noted at the first Save or send, and never moved to another account by a Save: only by the person's own yes
        val queued = rooms.substringAfter("fun queued(").substringBefore("\n    }\n")
        assertTrue("if (k.account == null && (saved || !k.sent)) k.account = marks(context).firstOrNull()" in queued, queued)
        assertEquals(setOf("fun queued(", "suspend fun look(", "fun recorded(", "fun restored(", "fun answerAccount(", "suspend fun queue("), listOf("fun queued(", "suspend fun look(", "fun recorded(", "fun restored(", "fun answerAccount(", "fun answerNewer(", "fun done(", "suspend fun queue(")
            .filter { Regex("""\b(k|it)\.account = """).containsMatchIn(rooms.substringAfter(it).substringBefore("\n    }\n")) }.toSet())
        assertTrue("if (stored != null) { k.sent = true; k.account = who; k.names" in rooms, "S5 gave it to this account: it is this one's")
        assertTrue("if (marks.isNotEmpty() && state != null && state != \"done\" && read(context, id)?.let { it.sent || it.account != null } != true) change(context, id) { it.account = marks.first() }" in rooms, "one that waits and is nobody's yet, and no other")
        // the job goes by whose credential it holds, not by who the phone says is signed in: another account's room -- WorkManager kept
        // its job -- ends before anything is read or sent, and is that account's again when it is back
        val up = app("AsIsUpload.kt")
        val whose = up.indexOf("who = PublicToken.whose(token)"); val other = up.indexOf("if (who == null || who != account.who || !PublicRooms.mine(ctx, id, account)) {")
        assertTrue(whose in up.indexOf("PublicToken.current() ?: PublicToken.fresh()") until other && other < up.indexOf("PublicRooms.saved(ctx, id)"), "$whose $other"); assertEquals(1, count(up, "PublicRooms.mine("))
        assertTrue(up.substring(other).substringAfter("{\n").trimStart().startsWith("AsIsUpload.setState(ctx, id, \"refused\", UploadNote.PUBLIC_SIGN_IN_AGAIN, signIn = true)\n                return Result.failure()"))
        assertEquals(1, count(up, " who = "), "and no other account is ever put in its place")
        // a sign-in of another account while a job runs: its new credential is not this job's
        val fresh = up.substringAfter("suspend fun fresh(): Boolean {").substringBefore("\n        }\n")
        assertTrue(fresh.indexOf("if (PublicToken.whose(t) != who) throw") in 0 until fresh.indexOf("auth = PublicSend.BEARER + t"))
        // the safe answer is the first one, here too
        assertTrue("safe = tx.ask_room_account_leave, other = tx.ask_room_account_send" in app("PublicRoomsUi.kt"))
    }

    @Test fun `the public address stands in pano alone and the token is held in memory only`() {
        val sources = File("../app/src").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(sources.size > 20, "the app's sources are read: ${sources.size}")
        for (f in sources) assertFalse(f.readText().contains("/api/public/rooms"), f.path)
        val token = app("PublicToken.kt")
        for (kept in listOf("getSharedPreferences", "File(", "Log.", "putString", "DataStore"))
            assertFalse(token.contains(kept), "the Google token is never kept or logged: $kept")
        assertTrue(token.contains("silent = true"), "a job never opens Google's chooser")
        assertFalse(token.contains("silent = false"))
        assertTrue(token.contains("if (signInAgain) return null"), "one silent ask that gives nothing, then a tap")
        // readings go in parts of at most 500 in the public copy, the staff build's one PATCH is unchanged
        assertEquals(1, count(app("ReadingsSync.kt"), "for (part in if (BuildConfig.PUBLIC_SIGNIN) PublicSend.chunks(p) else listOf(p)) {"))
    }

    @Test fun `the public copy has no way to the ERP sign-in and its queue clears when a room is sent`() {
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "if (!BuildConfig.PUBLIC_SIGNIN) DrawerLine(tx.app_server,"))
        assertEquals(1, count(main, "if (!BuildConfig.PUBLIC_SIGNIN) DrawerLine(tx.app_sign_out,"))
        assertEquals(1, count(main, "DrawerLine(tx.app_server,"), "the Server row stands once, behind the build's switch")
        assertEquals(1, count(main, "DrawerLine(tx.app_sign_out,"), "the staff Sign out row stands once, behind the build's switch")
        assertEquals(1, count(main, "PublicToken.attach(this)"))
        assertEquals(1, count(main, "if (BuildConfig.PUBLIC_SIGNIN) PublicToken.detach(this)"))
        val sync = app("SyncWorker.kt")
        assertEquals(1, count(sync, "publicLeg(CaptureStore(applicationContext))"))
        // ... but not while it is being deleted at MCFT: the Queue counts it until S5 has answered (section 27)
        assertTrue(sync.contains("AsIsUpload.status(ctx, c.deviceId)?.ok == true && !PublicRooms.dropping(ctx, c.deviceId)) store.setState(c.deviceId, \"SYNCED\")"))
        val ui = app("PublicSigninUi.kt")
        assertTrue(ui.contains("val again = pub.phase == PublicSignin.Phase.APPROVED && PublicToken.signInAgain"))
        assertTrue(ui.contains("scope.launch { if (again) pub.check() else pub.ask() }"))
        val client = app("PublicSigninClient.kt")
        assertTrue(client.contains("is GoogleResult.Token -> r.takeIf { PublicToken.hold(context, it, at) }"))
        assertTrue(client.contains("if (PublicSignin.canSend(phase)) SyncWorker.syncNow(context)"))
        assertTrue(client.contains("PublicToken.forget()"))
    }

    @Test fun `the public copy forgets a staff sign-in before anything reads it and pulls no readings`() {
        // The Play copy installs over the staff builds: an email, password and session typed for STAGE must be
        // gone before a sync or a screen can send them to production - first in a sync, first on the screen.
        val forget = "if (BuildConfig.PUBLIC_SIGNIN) S5Session.forgetStaff("
        val sync = app("SyncWorker.kt")
        assertEquals(1, count(sync, forget + "applicationContext)"))
        assertTrue(sync.indexOf(forget) in 0 until sync.indexOf("FrappeClient.load(applicationContext)"))
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, forget + "this)"))
        assertTrue(main.indexOf(forget) in 0 until main.indexOf("SyncWorker.schedule(this)"))
        // the staff sign-in ALONE: no project, client name, album picture or Google state goes, and nothing is sent
        val body = app("S5Session.kt").substringAfter("fun forgetStaff(context: Context) {").substringBefore("\n    }\n")
        assertTrue(body.contains("p.edit().clear().putLong(\"epoch\", epochOf(context) + 1).apply()"))
        assertTrue(body.contains("FrappeClient.forgetKey(context)"))
        for (kept in listOf("S5Masters", "AlbumSync", "S5Clients", "AsIsUpload", "Thread", "url(", "Public"))
            assertFalse(body.contains(kept), "forgetting the staff sign-in touches nothing else: $kept")
        val key = app("FrappeClient.kt").substringAfter("fun forgetKey(context: Context) {").substringBefore("\n        }\n")
        assertTrue(key.contains(".remove(\"key\").remove(\"secret\").remove(\"refused\").apply()"))
        assertFalse(key.contains("S5Clients"), "the client names stay: only the sign-out drops them")
        // S5's public addresses only take: the public copy asks for no sign-in to pull readings with
        assertTrue(app("SurveyPrepScreen.kt").contains(
            "val auth: String? = if (BuildConfig.PUBLIC_SIGNIN) null else withContext(Dispatchers.IO) { S5Auth.fresh(context) }"))
    }
}

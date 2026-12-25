package com.malletcrafts.interiorestimate.pano

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pins on the app's source for the project pack and the client pack (DESIGN-imagemeter section 41), in the way
 * [RoomPackAppPinsTest] pins the room pack: `:app` cannot be compiled in `:pano`, so what its source must keep is read as
 * text, so that a later edit that drops a handle, a dispatch or a rule fails here and not on Amit's phone.
 */
class RoomPackManyAppPinsTest {

    private fun raw(name: String): String {
        val f = File("../app/src/main/kotlin/com/malletcrafts/interiorestimate/$name")
        assertTrue(f.isFile, "the app's $name is beside :pano (${f.absolutePath})")
        return f.readText()
    }

    /** The file as the other source pins read it: every run of white space is one space. */
    private fun app(name: String): String = raw(name).replace(Regex("\\s+"), " ")

    /** The file's code alone: comment and KDoc lines are dropped before the white space is collapsed. */
    private fun code(name: String): String = raw(name).lines()
        .filterNot { line -> line.trim().let { it.startsWith("//") || it.startsWith("/*") || it.startsWith("*") } }
        .joinToString(" ").replace(Regex("\\s+"), " ")

    private fun count(text: String, part: String): Int = Regex(Regex.escape(part)).findAll(text).count()

    /** [first] is in [text] and stands before [second]. */
    private fun before(text: String, first: String, second: String) {
        val a = text.indexOf(first)
        val b = text.indexOf(second)
        assertTrue(a >= 0, "found: $first")
        assertTrue(b >= 0, "found: $second")
        assertTrue(a < b, "$first stands before $second")
    }

    // ------------------------------------------------------------------------------------------- the two visible handles

    @Test
    fun `a project's rooms screen has an Export project pack chip and, with a second project, an Export client pack chip`() {
        val t = app("BrowseScreens.kt")
        assertEquals(1, count(t, "onExportProject: (() -> Unit)? = null,"))
        assertEquals(1, count(t, "onExportClient: (() -> Unit)? = null,"))
        assertEquals(1, count(t, "onExportProject?.let { AssistChip(onClick = it, label = { Text(tx.app_pack_export_project) }) }"))
        assertEquals(1, count(t, "onExportClient?.let { AssistChip(onClick = it, label = { Text(tx.app_pack_export_client) }) }"))
        // both are drawn after the site chip and the facts, before the wish list: on the first screenful of the chip row
        before(t, "tx.app_site_x_open(Masters.site_name(tx, project.site))", "onExportProject?.let {")
        before(t, "onExportProject?.let {", "onExportClient?.let {")
        before(t, "onExportClient?.let {", "onWish?.let {")
        // and the parameters are the new ones, after the album's and before the site chip's
        before(t, "album: AlbumTileArgs? = null,", "onExportProject: (() -> Unit)? = null,")
        before(t, "onExportProject: (() -> Unit)? = null,", "onExportClient: (() -> Unit)? = null,")
        before(t, "onExportClient: (() -> Unit)? = null,", "onSite: (() -> Unit)? = null,")
    }

    @Test
    fun `the screen hands the handles to the one export function, and the client's only with a second project`() {
        val t = app("MainActivity.kt")
        assertEquals(1, count(t, "fun exportMany(level: String, name: String, projects: List<Catalogue.Project>) {"))
        assertEquals(1, count(t, "onExportProject = { exportMany(RoomPackIo.PROJECT, proj.title, listOf(proj)) },"))
        assertEquals(
            1,
            count(
                t,
                "onExportClient = if (cs.projectCount(proj.client) > 1) ({ " +
                    "exportMany(RoomPackIo.CLIENT, proj.client, cs.projectsOfClient(proj.client)) }) else null,",
            ),
        )
        // after the project's detail handle and before the Site chip's and the album's, the album tile staying last
        before(t, "onDetail = { showDetail = true },", "onExportProject = {")
        before(t, "onExportClient = if", "onSite = { renaming = RenameTarget(")
        before(t, "onExportClient = if", "album = albumTile)")
        assertEquals(1, count(t, "album = albumTile)"))
    }

    @Test
    fun `the project and client chips are named in the browse screen alone, and the room's chip still stands once`() {
        // the room pack's own chip is pinned once as a substring in MainActivity; the new keys must not add to it
        val main = app("MainActivity.kt")
        assertEquals(0, count(main, "app_pack_export_"))
        assertEquals(1, count(main, "tx.app_pack_export"))
        val browse = app("BrowseScreens.kt")
        assertEquals(1, count(browse, "tx.app_pack_export_project"))
        assertEquals(1, count(browse, "tx.app_pack_export_client"))
    }

    @Test
    fun `the export runs off the screen thread, says it is busy, and ends in the share sheet or a banner`() {
        val t = app("MainActivity.kt")
        val from = t.indexOf("fun exportMany(level: String")
        assertTrue(from >= 0)
        val body = t.substring(from, t.indexOf("val packOpener = rememberLauncherForActivityResult", from))
        assertEquals(1, count(body, "busy = RoomPackIo.building"))
        assertEquals(1, count(body, "scope.launch(Dispatchers.IO) {"))
        assertEquals(1, count(body, "RoomPackIo.exportMany(context, level, name, rooms)"))
        assertEquals(1, count(body, "RoomPackIo.share(context, saved, tx)"))
        assertEquals(1, count(body, "RoomPackIo.failed(e)"))
        // the same rows as the room's pack: a 360, or a photo with marks, of this project
        assertEquals(1, count(body, "(c.kind == \"360\" || photoMarks(c))"))
        assertEquals(1, count(body, "projects.distinctBy { p -> p.title.trim().lowercase() }"))
        // and nothing in it reaches the network or the store of a signed-in phone
        for (word in listOf("AsIsUpload", "SyncWorker", "S5Session", "okhttp", "java.net.", "MediaStore")) {
            assertFalse(body.contains(word), "exportMany of the screen does not touch $word")
        }
    }

    // --------------------------------------------------------------------------------------------- the writer and the reader

    @Test
    fun `the writer builds every room, checks the limits, and streams one file to the private copy`() {
        val t = code("RoomPackIo.kt")
        assertEquals(1, count(t, "fun exportMany(context: Context, scope: String, name: String, rooms: List<Room>): Many {"))
        assertEquals(1, count(t, "RoomPack.buildAll(r.room, r.customer, r.title, capts, newPackId())"))
        assertEquals(1, count(t, "if (!RoomPack.fits(builts)) return Many(null, tooBig)"))
        assertEquals(1, count(t, "val built = RoomPack.assemble(scope, builts) ?: return Many(null, nothingToPack)"))
        assertEquals(1, count(t, "PlanExport.keepStream(context, keeper, file, PlanExport.PACK) { out ->"))
        assertEquals(1, count(t, "RoomPack.writeTo(out, built.pack,"))
        assertEquals(1, count(t, "const val PROJECT = RoomPack.SCOPE_PROJECT"))
        assertEquals(1, count(t, "const val CLIENT = RoomPack.SCOPE_CLIENT"))
        // a pack too big for its limits is said, never half written: the stream is the part file's, renamed whole
        val p = code("PlanExport.kt")
        assertEquals(1, count(p, "fun keepStream(context: Context, deviceId: String, name: String, ext: String, write: (java.io.OutputStream) -> Unit): Saved {"))
        assertEquals(2, count(p, "keepWith(context, deviceId, display)"))
    }

    @Test
    fun `a pack that holds rooms goes to its own reader, and a room pack still goes through the one it had`() {
        val t = code("RoomPackIo.kt")
        assertEquals(1, count(t, "if (pack.rooms.isNotEmpty()) return bringMany(context, store, cat, pack, files)"))
        assertEquals(1, count(t, "val acts = RoomPack.planIn(rp, held)"))
        assertEquals(1, count(t, "RoomPack.saidMany(newProjects, newRooms, photos, merges, left)"))
        // the room pack's plan is where it was, once, and its loop is carried out by the one function both readers call
        assertEquals(1, count(t, "val acts = RoomPack.plan(pack, held)"))
        before(t, "if (pack.rooms.isNotEmpty()) return bringMany(", "val acts = RoomPack.plan(pack, held)")
        // an import still queues the photos once, in the place it always did
        assertEquals(1, count(t, "AsIsUpload.enqueue("))
    }

    @Test
    fun `in a public copy a pack's rooms go into the project the tree lists for their client and title, at whatever site - and one is made only where the tree lists none`() {
        // THE RULE (TreeNav.existing, which the New site dialog asks too): by client and title as the catalogue compares names, at whatever site the project stands
        val tower = TreeNav.P("k1", "Asha Rao", "Tower B", "2BHK"); val bela = TreeNav.P("k2", "Bela Nair", "(no site)", "2BHK")
        val tree = listOf(tower, bela)
        assertEquals(tower, TreeNav.existing(" asha_rao", "2bhk ", tree), "not at \"Main site\": a second project of one client and title lists every room of the first, and its site goes into their records")
        assertEquals(bela, TreeNav.existing("Bela Nair", "2BHK", tree), "one that came back without a site is one too")
        assertNull(TreeNav.existing("Chitra Sen", "2BHK", tree), "another client's project of that title is not this client's: one is made")
        assertNull(TreeNav.existing("Asha Rao", "2BHK", listOf(bela)), "nor is the tree's when the person deleted this client's from the list -- whatever captures of it are left on the phone")
        // and what joins is listed there, for that is the one question a capture is listed by (TreeKeep.lists)
        assertTrue(TreeKeep.lists(tower.client, tower.title, " asha_rao", "2bhk ", byClient = true)); assertFalse(TreeKeep.lists(bela.client, bela.title, "Asha Rao", "2BHK", byClient = true))

        val t = code("RoomPackIo.kt")
        // THE TREE IS THE ONE THE SCREENS LIST, the masters' projects with the phone's own rows; a staff build's reader went by the phone's rows alone, and does still
        assertEquals(1, count(t, "private fun treeOf(cat: Catalogue, masters: JSONObject?): List<TreeNav.P> = cat.projects(masters).map { p -> TreeNav.P(p.key, p.client, p.site, p.title) }"))
        assertEquals(1, count(t, "val tree = treeOf(cat, if (BuildConfig.PUBLIC_SIGNIN) store.masters() else null)"))
        assertEquals(1, count(code("MainActivity.kt"), "val cs = remember(masters, dataTick) { cat.snapshot(masters) }"), "the screens' own")
        // A PROJECT PACK: "here" is a project of the tree. A capture that no project lists makes none in a public copy -- its project was deleted
        // from the list, and taken for one that is here, the new photos were filed where nothing showed them; a staff build counts it as ever
        assertEquals(1, count(t, "if (!BuildConfig.PUBLIC_SIGNIN) projectsHere.add(nameKey(c.customerName, c.projectTitle))"))
        assertEquals(1, count(t, "val projectIsHere = projectKey in projectsHere || TreeNav.existing(rp.customer, rp.title, tree) != null"))
        assertEquals(1, count(t, "if (done.imported > 0) { if (!projectIsHere) { runCatching { cat.addLocal(rp.customer, Catalogue.DEFAULT_SITE, rp.title) } newProjects += 1 } projectsHere.add(projectKey)"),
            "made once, when a picture of it came in, and here from then on for the pack's other rooms")
        assertEquals(2, count(t, "projectsHere.add("))
        // A ROOM PACK: the same question before its row is made (RoomPackAppPinsTest pins the line), by the same tree
        assertEquals(1, count(t, "BuildConfig.PUBLIC_SIGNIN && TreeNav.existing(client, title, treeOf(cat, store.masters())) != null"))
        assertEquals(2, count(t, "TreeNav.existing("))
    }

    @Test
    fun `a project is found by its client and title in any site of the catalogue`() {
        val t = code("Catalogue.kt")
        assertEquals(1, count(t, "fun projectsOfClient(client: String): List<Project> = projects.filter { k(it.client) == k(client) }"))
    }
}

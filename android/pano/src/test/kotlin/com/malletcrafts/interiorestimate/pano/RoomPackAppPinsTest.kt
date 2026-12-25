package com.malletcrafts.interiorestimate.pano

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * THE ROOM PACK'S PHONE SIDE, READ AS SOURCE (Amit, 20 Dec 2026; DESIGN-imagemeter section 40).
 *
 * `:app` is not compiled by this module, so what the phone does with a pack -- which files can open the app, how a tapped
 * file waits for a quiet screen, what is kept and what is cleaned up, where a merge saves -- is pinned the way
 * [SinglePhotoParityTest] pins its three screens: the app's own source is read from beside :pano and the lines that carry
 * each rule are looked for. The rules themselves (what a pack holds, what is locked, how a returned pack merges, what is
 * refused) are tested in [RoomPackTest] and [RoomPackSafetyTest]; these tests only keep the phone's glue from drifting.
 *
 * A pin of something ABSENT reads the file's code with its comment lines taken out, so a comment that says why a thing is
 * not there can never trip it.
 */
class RoomPackAppPinsTest {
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

    /** The manifest without its comments, white space collapsed. */
    private fun manifest(): String {
        val f = File("../app/src/main/AndroidManifest.xml")
        assertTrue(f.isFile, "the app's manifest is beside :pano (${f.absolutePath})")
        return f.readText().replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("\\s+"), " ")
    }

    private fun count(text: String, part: String): Int = Regex(Regex.escape(part)).findAll(text).count()

    /** [first] is in [text] and stands before [second]. */
    private fun before(text: String, first: String, second: String) {
        val a = text.indexOf(first)
        val b = text.indexOf(second)
        assertTrue(a >= 0, "found: $first")
        assertTrue(b >= 0, "found: $second")
        assertTrue(a < b, "$first stands before $second")
    }

    // ----------------------------------------------------------------------------------------------- the manifest

    @Test
    fun `the manifest opens the app for a pack by a tapped file or a shared one, and keeps the launcher`() {
        val m = manifest()
        assertTrue(m.contains("android:name=\".MainActivity\""), "the main activity is in the manifest")
        val activity = m.substringAfter("android:name=\".MainActivity\"").substringBefore("</activity>")
        // the launcher, as before, and the pack's three filters -- no fifth
        assertEquals(1, count(activity, "<action android:name=\"android.intent.action.MAIN\" />"))
        assertEquals(1, count(activity, "<category android:name=\"android.intent.category.LAUNCHER\" />"))
        assertEquals(4, count(activity, "<intent-filter>"), "the launcher's filter and the pack's three, no more")
        assertEquals(3, count(activity, "<category android:name=\"android.intent.category.DEFAULT\" />"), "each pack filter is a DEFAULT one")
        // a tapped file is a VIEW, by its type and by its name; a file sent to the app is a SEND
        assertEquals(2, count(activity, "<action android:name=\"android.intent.action.VIEW\" />"))
        assertEquals(1, count(activity, "<action android:name=\"android.intent.action.SEND\" />"))
    }

    @Test
    fun `the manifest takes a content address only, names the pack's own type, and cannot be started from a web page`() {
        val m = manifest()
        val activity = m.substringAfter("android:name=\".MainActivity\"").substringBefore("</activity>")
        assertEquals(1, count(activity, "<data android:scheme=\"content\" />"), "the by-type filter takes a content address")
        assertEquals(
            1,
            count(
                activity,
                "<data android:scheme=\"content\" android:host=\"*\" android:mimeType=\"*/*\" android:pathPattern=\".*\\\\.${RoomPack.EXT}\" />",
            ),
            "the by-name filter takes a content address ending in the pack's extension",
        )
        assertFalse(m.contains("android:scheme=\"file\""), "a plain file address is not asked for")
        assertFalse(m.contains("android.intent.category.BROWSABLE"), "a web page cannot start the import")
        // the pack's own type, then the two generic ones that WhatsApp and Gmail often give an unknown extension
        assertEquals(2, count(activity, "<data android:mimeType=\"${RoomPack.MIME}\" />"), "VIEW and SEND each name the pack's type")
        assertEquals(2, count(activity, "<data android:mimeType=\"application/octet-stream\" />"))
        assertEquals(2, count(activity, "<data android:mimeType=\"application/zip\" />"))
        // the manifest says the constants' words, so the file the app writes is the file the app opens
        assertEquals("mcftpack", RoomPack.EXT)
        assertEquals("application/x-mcftpack", RoomPack.MIME)
    }

    @Test
    fun `the pack is a kind of file the export already writes and shares, with its own type`() {
        val plan = app("PlanExport.kt")
        assertTrue(plan.contains("import com.malletcrafts.interiorestimate.pano.RoomPack "))
        assertEquals(1, count(plan, "const val PACK = RoomPack.EXT"))
        assertEquals(1, count(plan, "PACK -> RoomPack.MIME"))
        // the private copy is kept through the call every export uses, and shared through the same provider
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "PlanExport.keepOnly(context, m.deviceId, m.name, PlanExport.PACK, m.bytes)"))
        assertTrue(main.contains("PlanExport.share(context, sv, tx.export_share_x(sv.file.name))"))
    }

    // -------------------------------------------------------------------------------------------- the inbox

    @Test
    fun `a tapped file waits in the inbox as a content address, and an activity brought back from history does not import it again`() {
        val io = code("RoomPackIo.kt")
        assertEquals(1, count(io, "internal object PackInbox {"))
        assertEquals(1, count(io, "val waiting = mutableStateOf<Uri?>(null)"))
        assertEquals(1, count(io, "if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return"))
        assertEquals(1, count(io, "Intent.ACTION_VIEW -> intent.data"))
        assertEquals(1, count(io, "Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)"))
        assertEquals(1, count(io, "if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) waiting.value = uri"))
    }

    @Test
    fun `the activity offers its first intent once and every later intent as it comes, before any screen is drawn`() {
        val main = app("MainActivity.kt")
        val create = main.substringAfter("class MainActivity : ComponentActivity() {").substringBefore("private data class ProjectRow")
        assertEquals(1, count(create, "if (savedInstanceState == null) PackInbox.offer(intent)"), "a restored activity does not take its old intent again")
        assertEquals(1, count(create, "addOnNewIntentListener { PackInbox.offer(it) }"))
        before(create, "if (savedInstanceState == null) PackInbox.offer(intent)", "setContent {")
        before(create, "addOnNewIntentListener { PackInbox.offer(it) }", "setContent {")
    }

    @Test
    fun `the main screen takes the waiting file once, and only when no survey screen is open`() {
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "val packIdle = surveyKept == null && !surveyLoading && facePrep == null"))
        assertEquals(1, count(main, "LaunchedEffect(PackInbox.waiting.value, packIdle) {"))
        // cleared first, then imported: the same address is never imported twice
        assertEquals(
            1,
            count(main, "if (waitingUri != null && packIdle) { PackInbox.waiting.value = null importPack(waitingUri) }"),
        )
        // the effect stands after the screen's own early returns, so a file tapped during a survey is taken when it closes
        before(main, "val packIdle = surveyKept == null", "LaunchedEffect(PackInbox.waiting.value, packIdle) {")
    }

    // ------------------------------------------------------------------------------------------------- import

    @Test
    fun `the import is one at a time, in a folder of its own that is removed whatever happened, and a failure is one banner`() {
        val io = code("RoomPackIo.kt")
        assertEquals(1, count(io, "@Synchronized fun takeIn(context: Context, store: CaptureStore, cat: Catalogue, uri: Uri, tx: Tx): Msg {"))
        assertEquals(1, count(io, "Files.createTempDirectory(context.cacheDir.toPath(), \"pack-\").toFile()"))
        assertEquals(1, count(io, "} finally { runCatching { dir.deleteRecursively() } }"), "the unpacked folder goes whatever happened")
        assertEquals(2, count(io, "?: return unsafe"), "a folder that cannot be made and a file that cannot be opened are the same banner")
        assertEquals(1, count(io, "context.contentResolver.openInputStream(uri)?.use { input -> RoomPack.open(input, dir) {"))
        assertEquals(1, count(io, "is RoomPack.Opened.Refused -> opened.why"))
        assertEquals(1, count(io, "is RoomPack.Opened.Ok -> bring(context, store, cat, opened.pack, opened.files, tx)"))
        // the screen's side: one banner whatever happens, and the lists reloaded after it
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "busy = { tx -> tx.app_msg_pack_opening }"))
        assertEquals(1, count(main, "runCatching { RoomPackIo.takeIn(context, store, cat, uri, tx) }.getOrElse { RoomPackIo.unsafe }"))
        assertEquals(1, count(main, "busy = null lastResult = said reload() }"), "the banner is set, the capture lists are read again")
    }

    @Test
    fun `a picture of a pack becomes a single photo of the quote journey with its own copy, kept whole or not at all`() {
        val io = code("RoomPackIo.kt")
        assertEquals(1, count(io, "val id = Handover.mintDeviceId(ByteArray(6).also { SecureRandom().nextBytes(it) })"))
        assertEquals(1, count(io, "file.copyTo(dest, overwrite = false)"))
        assertEquals(1, count(io, "check(prepStore.save(id, prep, Double.NaN, Double.NaN, Double.NaN))"))
        assertEquals(
            1,
            count(io, "prepStore.setPackOrigin(id, SurveyPrepStore.toJson(RoomPack.originMap(RoomPack.originOf(pack, photo))).toString())"),
        )
        // filed as a photo of the quote work, with no project, in the room's name
        assertEquals(1, count(io, "deviceId = id, project = \"\", projectTitle = pack.title, customerName = pack.customer, room = room, stage = \"\","))
        assertEquals(1, count(io, "state = \"LOCAL\", serverName = null, error = null,"))
        assertEquals(1, count(io, "kind = AsIsPath.KIND_PHOTO, fov = 0.0, work = Album.QUOTE_WORK,"))
        // a failure leaves nothing behind
        assertEquals(1, count(io, "if (!ok) { runCatching { dest.delete() } prepStore.delete(id) }"))
        // the catalogue row is made only when some picture is new -- and, in a public copy, only where the tree lists no project of that client and
        // title: there the room joins the one that is listed, at the site it stands at (RoomPackManyAppPinsTest has the rule). A staff build as ever
        assertEquals(1, count(io, "if (acts.any { it is RoomPack.Act.New } && !joins(cat, store, pack.customer, pack.title)) runCatching { cat.addLocal(pack.customer, Catalogue.DEFAULT_SITE, pack.title) }"))
        assertEquals(1, count(io, "private fun joins(cat: Catalogue, store: CaptureStore, client: String, title: String): Boolean = BuildConfig.PUBLIC_SIGNIN && TreeNav.existing(client, title, treeOf(cat, store.masters())) != null"))
        assertEquals(2, count(io, "cat.addLocal("), "a room pack's project and a project pack's, each made in one place")
    }

    @Test
    fun `a returned pack is merged into the capture it was made from, saved only when it changed something, and queued again only for a queued room`() {
        val io = code("RoomPackIo.kt")
        assertEquals(1, count(io, "val m = RoomPack.merge(prep, l, w, h, photo, packId)"))
        assertEquals(1, count(io, "is SurveyPrepFile.Opened.Unreadable -> return null"), "a prep that cannot be read is never written over")
        assertEquals(1, count(io, "if (m.filled + m.added == 0) return m"), "a merge that changes nothing is not saved")
        assertEquals(1, count(io, "if (!prepStore.save(row.deviceId, prep, l, w, h)) return null"))
        before(io, "if (m.filled + m.added == 0) return m", "if (!prepStore.save(row.deviceId, prep, l, w, h)) return null")
        assertEquals(1, count(io, "if (AsIsUpload.status(context, row.deviceId) != null) runCatching { AsIsUpload.enqueue(context, row.deviceId) }"))
        before(io, "if (!prepStore.save(row.deviceId, prep, l, w, h)) return null", "AsIsUpload.enqueue(context, row.deviceId)")
        assertEquals(1, count(io, "val acts = RoomPack.plan(pack, held)"))
        assertEquals(1, count(io, "is RoomPack.Act.Skip -> { skipped++ }"))
    }

    @Test
    fun `the pack file adds no way out of the phone and no copy in the gallery`() {
        val io = code("RoomPackIo.kt")
        for (word in listOf("MediaStore", "SyncWorker", "FaceWriter.single(", "java.net.", "okhttp", "S5Session", "getExternalStorage")) {
            assertFalse(io.contains(word), "RoomPackIo.kt never uses $word")
        }
        assertEquals(1, count(io, "AsIsUpload.enqueue("), "the one queue call is the merge's, for a room the office already has")
    }

    // ------------------------------------------------------------------------------------------------- export

    @Test
    fun `the export packs the pictures that are here, in the room export's size, and a picture that cannot be made is no pack`() {
        val io = code("RoomPackIo.kt")
        assertEquals(1, count(io, "val have = rows.filter { File(it.panoPath).isFile }"))
        assertEquals(1, count(io, "val built = RoomPack.build(room, customer, title, capts, newPackId()) ?: return null"))
        assertEquals(1, count(io, "private fun newPackId(): String = FacePrep.newId() + FacePrep.newId() + FacePrep.newId()"))
        assertEquals(1, count(io, "pictures[entry] = pictureOf(row, capt, pick, panos) ?: return null"))
        assertEquals(1, count(io, "val bytes = RoomPack.write(built.pack, pictures) { m -> SurveyPrepStore.toJson(m).toString() }"))
        assertEquals(1, count(io, "if (pick.reuse) return runCatching { File(row.panoPath).readBytes() }.getOrNull()"), "a room that came from a pack goes back with the pack's own pictures")
        assertEquals(1, count(io, "val side = RoomExportWriter.FILE_SIDE"))
        assertEquals(1, count(io, "SurveyPrep.Square.elevation(f.a, f.b, wide, FaceWriter.ELEV_MARGIN)"))
        assertEquals(1, count(io, "RoomExportWriter.JPEG_QUALITY"))
        assertEquals(1, count(io, "if (!panos.containsKey(capt.id)) panos.clear()"), "one decoded picture is held at a time")
        assertEquals(
            1,
            count(io, "fun whyOf(tx: Tx, e: Throwable): String = if (e is PlanSave.Refused) PlanSave.text(tx, e.kind, e.file) else FaceNote.line(tx, e).ifEmpty { e.javaClass.simpleName }"),
        )
    }

    @Test
    fun `the room's Export pack chip stands beside Export under its condition, the row scrolls, and the old chips are as they were`() {
        val main = app("MainActivity.kt")
        assertEquals(1, count(main, "fun exportPack(project: Catalogue.Project, room: String) {"))
        assertEquals(
            1,
            count(
                main,
                "val rows = queue.filter { it.room == room && it.isIn(project) && (it.kind == \"360\" || photoMarks(it)) }",
            ),
            "the same captures the Export chip's room has",
        )
        assertEquals(1, count(main, "RoomPackIo.exportPack(context, room, project.client, project.title, rows)"))
        assertEquals(1, count(main, "busy = { tx -> tx.app_msg_pack_building }"))
        assertEquals(1, count(main, "lastResult = { tx -> tx.app_msg_pack_empty }"))
        assertEquals(1, count(main, ".onFailure { e -> lastResult = { tx -> tx.sp_msg_could_not_share_x_x(file = sv.shown, why = RoomPackIo.whyOf(tx, e)) } }"))
        assertEquals(1, count(main, ".onFailure { e -> lastResult = { tx -> tx.app_msg_could_not_save_x(why = RoomPackIo.whyOf(tx, e)) } }"))
        // the chip, under the Export chip's own condition, in a row that scrolls sideways
        assertEquals(1, count(main, "tx.app_pack_export"))
        assertEquals(
            1,
            count(main, "if (exportOf != null) navProject?.let { p -> FilterChip(selected = false, onClick = { exportPack(p, roomName) }, label = { Text(tx.app_pack_export) }) }"),
        )
        assertEquals(
            1,
            count(main, "Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {"),
        )
        // Export and the room code chips are untouched, and the chip the survey screen pins is still the one that is selected
        assertEquals(
            1,
            count(main, "if (exportOf != null) FilterChip(selected = false, onClick = { openSurveyFor(exportOf.deviceId, export = true) }, label = { Text(tx.common_export) })"),
        )
        assertEquals(1, count(main, "FilterChip(selected = false, onClick = { codeEdit = true }, label = { Text(tx.app_room_code_x(code)) })"))
        assertTrue(main.contains("}.maxWithOrNull(compareBy({ it.kind == \"360\" }, { it.createdAt }))"))
    }

    // ---------------------------------------------------------------------------------------------- the drawer

    @Test
    fun `the drawer's Import pack row opens the document picker and nothing else, in the Capture group`() {
        val main = app("MainActivity.kt")
        assertEquals(
            1,
            count(main, "val packOpener = rememberLauncherForActivityResult( ActivityResultContracts.OpenDocument() ) { uri: Uri? -> if (uri != null) importPack(uri) }"),
        )
        assertEquals(1, count(main, "onImportPack = { packOpener.launch(RoomPackIo.pickTypes) },"))
        // the picker lists every file, and its filter is spelled with the slash escaped: AlbumPageTest strips block comments from
        // MainActivity with a regex, and the plain text of that filter reads there as the opening of one -- it swallowed 1,900 lines
        assertEquals(1, count(app("RoomPackIo.kt"), "val pickTypes: Array<String> = arrayOf(\"*\\u002F*\")"))
        assertFalse(raw("MainActivity.kt").contains("*" + "/" + "*"), "no text in MainActivity reads as a block comment's opening")
        assertEquals(1, count(main, "onImportPack: () -> Unit,"))
        assertEquals(1, count(main, "DrawerLine(tx.app_pack_import, icon = R.drawable.ic_mcft_folder, onClick = onImportPack),"))
        assertEquals(3, count(main, "onImportPack"), "the call site, the parameter and the row, no fourth")
        // the row stands at the end of the Capture group, so the drawer's other rows keep their places
        val capture = main.substringAfter("DrawerGroup(tx.app_capture, listOf(").substringBefore("DrawerGroup(")
        assertTrue(capture.contains("DrawerLine(tx.app_pack_import, icon = R.drawable.ic_mcft_folder, onClick = onImportPack), )),"), "the row ends the Capture group")
        // the rows that were already pinned elsewhere in the drawer are where they were
        assertEquals(1, count(main, "onImageMeterSync = { importFromImageMeter() },"))
        assertEquals(1, count(main, "signin = signinDrawerLines(pub, tx,"))
    }

    // ------------------------------------------------------------------------------------------- the pack's origin

    @Test
    fun `a pack's origin is a sidecar of its capture that goes with the capture and is never part of the prep`() {
        val store = app("SurveyPrepStore.kt")
        assertEquals(1, count(store, "private fun packFile(id: String) = File(dir, \"\$id.pack.json\")"))
        assertEquals(1, count(store, "fun packOrigin(id: String): String? ="))
        assertEquals(1, count(store, "fun setPackOrigin(id: String, text: String) { runCatching { packFile(id).writeText(text) } }"))
        // delete(id) takes the sidecar with the prep, like the readings baseline
        val delete = store.substringAfter("fun delete(id: String) {").substringBefore("synchronized(held) { held.remove(id) }")
        assertTrue(delete.contains("runCatching { packFile(id).delete() }"), "a deleted capture leaves no origin behind")
        // it is not a prep file's key and not an aside copy
        assertFalse(SurveyPrepFile.isAside("MCAP-0123456789ab", "MCAP-0123456789ab.pack.json"))
    }
}

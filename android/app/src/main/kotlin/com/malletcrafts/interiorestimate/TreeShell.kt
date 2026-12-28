package com.malletcrafts.interiorestimate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.malletcrafts.interiorestimate.pano.Album
import com.malletcrafts.interiorestimate.pano.CaptureGeometry
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.RenameRoute
import com.malletcrafts.interiorestimate.pano.RoomToken
import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.LaserChip
import com.malletcrafts.interiorestimate.pano.PhaseTools
import com.malletcrafts.interiorestimate.pano.RoomLaser
import com.malletcrafts.interiorestimate.pano.SurveyPrepEdit
import kotlinx.coroutines.delay

/**
 * The shell every folder level lives in: the three-line settings drawer, a
 * two-line app bar, and the breadcrumb rail under it.
 *
 * The drawer holds ONLY things you set once and forget — which server you
 * are signed into, Wi-Fi-only uploads, capture FOV, the ImageMeter folder,
 * the build version. Nothing you need mid-shoot is behind it, and that is
 * what frees the app bar: the build this replaces spent app-bar width on a
 * "Settings" text button and got a cramped one-line title in exchange.
 */

data class DrawerLine(
    val label: String,
    val value: String? = null,
    val toggled: Boolean? = null,
    /** Every row carries one. A drawer of bare text is a wall of words, and
     *  the icon is what you actually aim at when scanning it one-handed.
     *  A drawable res, not an ImageVector: these are the prototype's own
     *  icons (res/drawable/ic_mcft_*), because the core Material set had no
     *  honest stand-in for Wi-Fi-only, field of view, or keep-the-original. */
    @DrawableRes val icon: Int? = null,
    val onClick: (() -> Unit)? = null,
)

data class DrawerGroup(val title: String, val lines: List<DrawerLine>)

@Composable
fun SettingsDrawerContent(
    user: String,
    server: String,
    groups: List<DrawerGroup>,
) {
    val tx = LocalTx.current
    ModalDrawerSheet(Modifier.width(300.dp)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(20.dp))
            Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
                Text(user.ifBlank { tx.app_not_signed_in },
                    style = MaterialTheme.typography.titleMedium)
                Text(server.ifBlank { tx.app_no_server_set },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(top = 12.dp))
            groups.forEach { g ->
                Text(g.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 6.dp))
                g.lines.forEach { line ->
                    NavigationDrawerItem(
                        icon = line.icon?.let { res ->
                            { Icon(painterResource(res), contentDescription = null,
                                   modifier = Modifier.size(20.dp)) }
                        },
                        label = {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(line.label, Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                when {
                                    line.toggled != null ->
                                        Switch(checked = line.toggled,
                                            onCheckedChange = { line.onClick?.invoke() })
                                    line.value != null ->
                                        Text(line.value,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        selected = false,
                        onClick = { line.onClick?.invoke() },
                        modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * The app bar. Two lines on purpose: the title alone rarely says enough
 * ("Master Bedroom" — whose? which project?), and the subtitle costs nothing
 * because the bar is 64dp either way.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeTopBar(
    title: String,
    subtitle: String,
    /** Unused on a screen that passes [onBack] — there is no hamburger to
     *  press. Defaulted rather than required so those call sites do not have
     *  to hand over a lambda nothing can reach. */
    onMenu: () -> Unit = {},
    onSearch: () -> Unit,
    /** Set on screens that are a VIEW rather than a level — one capture, one
     *  face. They get a back arrow; the hamburger stays the settings drawer
     *  everywhere, which is the only way it means one thing. */
    onBack: (() -> Unit)? = null,
) {
    val tx = LocalTx.current
    TopAppBar(
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_mcft_back),
                        contentDescription = tx.app_aria_back)
                }
            } else {
                IconButton(onClick = onMenu) {
                    Icon(painterResource(R.drawable.ic_mcft_menu),
                        contentDescription = tx.app_aria_settings)
                }
            }
        },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(painterResource(R.drawable.ic_mcft_search),
                    contentDescription = tx.app_aria_search)
            }
        })
}

/** A one-line status strip, used for "no server yet" and "waiting for
 *  masters". Kept out of the list so it never scrolls away. */
@Composable
fun Banner(text: String, warn: Boolean = true) {
    Surface(
        color = if (warn) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (warn) MaterialTheme.colorScheme.onTertiaryContainer
                       else MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
    }
}

/**
 * Tag ONE photo to a SKU, or untag it.
 *
 * The SKUs of the room you are standing in come first, because that is what
 * you almost always want; the rest of the project is under them rather than
 * hidden, because a wardrobe photographed from the passage is a real thing.
 * And "none" is a first-class choice — a room shot filed against a wardrobe
 * is worse than one filed against nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSkuSheet(
    skus: List<Catalogue.Sku>,
    room: String,
    current: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tx = LocalTx.current
    val mine = skus.filter { it.room.equals(room, true) }
    val others = skus.filter { !it.room.equals(room, true) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(tx.app_tag_photo_sku)
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            if (skus.isEmpty()) {
                Text(tx.app_project_has_no_skus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            }
            if (mine.isNotEmpty()) {
                // the token stays Latin inside the fill; SheetGroup's .uppercase() is a Devanagari no-op
                SheetGroup(tx.app_in_x(RoomToken.of(room)))
                mine.forEach { SkuLine(it, current, onPick) }
            }
            if (others.isNotEmpty()) {
                SheetGroup(tx.app_elsewhere_project)
                others.forEach { SkuLine(it, current, onPick) }
            }
            ListItem(
                headlineContent = { Text(tx.app_none) }, // text:value the dashes ride the key
                supportingContent = { Text(tx.app_room_photo_not_tied) },
                colors = if (current.isBlank())
                    ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer)
                else ListItemDefaults.colors(),
                modifier = Modifier.clickableRow { onPick("") })
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SkuLine(s: Catalogue.Sku, current: String, onPick: (String) -> Unit) {
    val tx = LocalTx.current
    ListItem(
        headlineContent = { Text(s.code) },
        // the article and the room as the masters name them in the language; the code is data
        supportingContent = { Text(if (s.article.isBlank()) Masters.room(tx, s.room) else Masters.article(tx, s.article)) },
        trailingContent = { if (s.room.isNotBlank()) Pill(Masters.room(tx, s.room), warn = false) },
        colors = if (s.code == current || s.name == current)
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer)
        else ListItemDefaults.colors(),
        modifier = Modifier.clickableRow { onPick(s.name.ifBlank { s.code }) })
}

@Composable
private fun SheetGroup(title: String) {
    Text(title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, top = 14.dp, bottom = 2.dp))
}

/**
 * Everything the app knows about one project, on one sheet.
 *
 * The projects row and the room grid both had to choose two facts out of
 * ten. This is where the other eight live, so neither of those screens has
 * to grow a third line to carry them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSheet(
    project: Catalogue.Project,
    photos: Int,
    onDismiss: () -> Unit,
) {
    val tx = LocalTx.current
    // v61c: no site stage outside the v53 lens (index61c2.html projectSheet drops At stage, Phase, Phases
    // and Stages), so the ERP site stage is neither shown nor moved on the phone (port 61c slice PL)
    val rows = buildList {
        add(tx.app_job_type to Masters.job(tx, project.jobType))
        add(tx.app_status to when {
            project.local -> tx.app_not_synced_still_only
            project.status.isBlank() -> "—" // text:value a dash for a blank field
            // the Status VALUE "Open" goes through the page's own key (index61c2.html:7915,
            // app.status_open -> चालू); any OTHER stored status is ERP's own word, drawn as stored
            project.status == "Open" -> tx.app_status_open // text:value the stored status, compared
            else -> project.status
        })
        add(tx.app_erp_id to project.serverId.ifBlank { "—" }) // text:value a dash for a blank field
        add(tx.common_site to Masters.site_name(tx, project.site))
        add(tx.common_client to Masters.client_name(tx, project.client))
        add(tx.app_starts to project.start.ifBlank { "—" }) // text:value a dash for a blank field
        add(tx.app_ends to project.end.ifBlank { "—" }) // text:value a dash for a blank field
        add(tx.app_photos to tx.app_x_phone("$photos"))
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetTitle(project.title)
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            rows.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 5.dp)) {
                    Text(k, Modifier.width(96.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(v, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * Work | Browse | Queue.
 *
 * Three destinations, which is where Material's bottom bar stops being a
 * menu and starts being a place: the filing cabinet, today's work, and the
 * honest answer to "did that actually go?". The Queue badge is the only
 * number in the app that must never be optimistic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomBar(current: String, queued: Int, onTab: (String) -> Unit) {
    val tx = LocalTx.current
    NavigationBar {
        NavigationBarItem(
            selected = current == "work",
            onClick = { onTab("work") },
            icon = { Icon(painterResource(R.drawable.ic_mcft_home),
                          contentDescription = null) },
            label = { Text(tx.common_work) }) // text:value "work" is the tab id, wire
        NavigationBarItem(
            selected = current == "browse",
            onClick = { onTab("browse") },
            icon = { Icon(painterResource(R.drawable.ic_mcft_folder),
                          contentDescription = null) },
            label = { Text(tx.common_browse) }) // text:value "browse" is the tab id, wire
        NavigationBarItem(
            selected = current == "queue",
            onClick = { onTab("queue") },
            icon = {
                // The cloud, not a refresh arrow: the queue answers "did that
                // actually go", which is about the server, not about reloading.
                val cloud = @Composable {
                    Icon(painterResource(R.drawable.ic_mcft_cloud),
                        contentDescription = null)
                }
                if (queued > 0) {
                    BadgedBox(badge = { Badge { Text("$queued") } }) { cloud() }
                } else cloud()
            },
            label = { Text(tx.common_queue) }) // text:value "queue" is the tab id, wire
    }
}

/**
 * Everything the shutter needs, behind the FAB.
 *
 * It used to be a third of the room screen: two dropdowns, a paragraph of
 * levelling advice and two buttons, all sitting permanently above the photos
 * you came to look at. The levelling advice is read once ever, and the room
 * dimensions once per room, so both belong in a sheet you open when you are
 * about to shoot and never see when you are not.
 *
 * ITS FIRST ROW IS WORK, NOT A STAGE (v61c §4.3, the prototype's workRow61c;
 * port 61c slice FW2): where the next capture files. Before Client approved
 * it reads `Quote journey` over the stage the project is at and the lock, and
 * takes no tap; after approval it names the work picked for this project (or
 * the first In progress, or `Pick the work`) with its state and `tap to
 * change`, and the tap opens Which work? ([WorkSheet]). The thirty-nine-stage
 * picker that was FILED AT is gone with it: nothing on the phone picks a stage
 * any more. WITH SITE PROGRESS OFF THE ROW IS NOT DRAWN ([workShown] false;
 * Album.workRowShown, port 63 slice SP0 review): every new capture is the
 * Quote journey's then, so the row could say nothing else, and its `locked
 * until the client approves the estimate` promised a pick that never came.
 * Every text is keyed; the camera's own note ([cameraNote]) is the
 * camera module's, a LONG-LIVED note drawn in the language on when it is drawn
 * (the M3b readingsMsg rule; port 61c slice M6).
 *
 * WITH THE LASER (Amit, 13 Dec 2026: "room measurements can be keyed in only manually . i need laser  meter for it as
 * well"; "Photo + laser, one build"; DESIGN-imagemeter §30; every rule of the boxes is RoomLaser, of the chip
 * LaserChip, in :pano): the sheet holds its own link to the D2 while it is open and lets it go as it closes -- a
 * D2 chip at the end of the ROOM SIZE (MM) line shows it, under survey prep's chip rules: grey, a tap connects and
 * asks for the Bluetooth permission; gold, ready. While the link is ready the first BLANK box in the sheet's order
 * -- Height, Length, Width -- is gold over a dark casing, with the keyboard down, and a press of the meter's own
 * button puts the whole-mm reading there through the same setter a typed figure goes through, felt as a reading on
 * the photo is; the gold then moves to the next blank box, and with none nothing is gold and a reading is thrown
 * away. A tap on a box makes it the gold one and brings the keyboard: typed, or read again, a reading replaces what
 * it holds. A reading outside a box's range lands and is shown as wrong, as a typed one is. With no link nothing is
 * gold and the sheet works as before. The line under the boxes says the meter is ready, after a gold dot; what the
 * link says (a refusal, no meter found) stands in its place for 2.6 s. The boxes stay mm.
 *
 * THE KEYBOARD NEVER HIDES THE BOX BEING TYPED INTO (Amit, 14 Dec 2026, his phone test of 0.3.380: "any input
 * measurement using keyboard should not hide the box its inputting the measurements into"; DESIGN-imagemeter §31): the
 * sheet opens whole and has no half rest, so the keys coming up no longer send it back to half with the lower boxes
 * under them; material3 stands the sheet on the keys, and its list scrolls the box being typed into back into view.
 * One Back or one swipe down closes it; the sizes typed stay the room's, as before.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureSheet(
    /** The WORK row's two texts (Album.filingHead, Album.workSub). */
    workHead: String,
    workSub: String,
    /** Opens Which work?; null before approval, where the row is a plain line
     *  (the prototype's li without onClick: no tap, no chevron). */
    onWork: (() -> Unit)?,
    /** Whether the WORK row is drawn at all (Album.workRowShown of the work the
     *  next capture files at): always with site progress on, never with it off. */
    workShown: Boolean,
    /** Approved, and no work to file at yet (Album.newCaptureWork null): Shoot,
     *  Pick, Camera and Gallery wait for a pick -- the album camera's rule. */
    noWork: Boolean,
    /** What he measured, as typed — kept as text so a half-entered "1" is
     *  not silently a 1 ft room while his thumb is still moving. */
    roomLength: String,
    roomWidth: String,
    roomHeight: String,
    /** False in a build without the SDK, and in a public copy whose person has not allowed it ([onAllowCamera]). */
    hasCamera: Boolean,
    /** Asks the person again whether the camera's software may start; null where nothing waits for a yes. */
    onAllowCamera: (() -> Unit)?,
    cameraConnected: Boolean,
    cameraNote: Msg?,
    busy: Boolean,
    onRoomLength: (String) -> Unit,
    onRoomWidth: (String) -> Unit,
    onRoomHeight: (String) -> Unit,
    onPick: () -> Unit,
    onCamera: () -> Unit,
    onShoot: () -> Unit,
    /** A flat photograph, straight off the phone camera. */
    onTakePhoto: () -> Unit,
    /** Flat photographs from the gallery, several at once, filed in this room one after another. */
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tx = LocalTx.current
    // ---- THE D2, FOR THE ROOM'S SIZE (DESIGN-imagemeter §30): this sheet's own link, started and spoken for by
    // LaserChip as survey prep's is, at Survey's rules; let go as the sheet closes. Its said lines stand in the line
    // under the boxes for SurveyPrepEdit.SAY_MS.
    val context = LocalContext.current
    val conf = LocalConfiguration.current
    val land = conf.screenWidthDp > conf.screenHeightDp
    val disto = remember { DistoClient(context) }
    var distoState by remember { mutableStateOf(DistoClient.State.OFF) }
    var laserMem by remember { mutableStateOf(LaserChip.Mem()) }
    var said by remember { mutableStateOf<Msg?>(null) }
    var saidSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(saidSeq) { if (said != null) { delay(SurveyPrepEdit.SAY_MS); said = null } }
    // the box he tapped last, while it holds the focus (RoomLaser.gold): 0 Height, 1 Length, 2 Width
    var tapped by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(Unit) { onDispose { disto.stop() } }
    val blePerms = remember {
        if (android.os.Build.VERSION.SDK_INT >= 31) arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }
    fun link(): LaserChip.Link = LaserChip.Link.valueOf(distoState.name)
    fun blePermitted(): Boolean = blePerms.all { perm ->
        androidx.core.content.ContextCompat.checkSelfPermission(context, perm) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    fun chipDid(step: LaserChip.Step): Boolean {
        laserMem = step.mem
        if (step.start) disto.start()
        step.say?.let { line -> said = line; saidSeq++ }
        return step.askPermission
    }
    val askBle = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        chipDid(LaserChip.permission(laserMem, granted.values.all { it }, System.currentTimeMillis()))
    }
    fun chipDo(step: LaserChip.Step) { if (chipDid(step)) askBle.launch(blePerms) }
    LaunchedEffect(Unit) { chipDo(LaserChip.opened(laserMem, link(), blePermitted(), PhaseTools.SURVEY, System.currentTimeMillis())) }
    disto.onState = { st, n -> distoState = st; chipDid(LaserChip.state(laserMem, LaserChip.Link.valueOf(st.name), n)) }
    disto.onRefused = { why -> said = why; saidSeq++ }
    // whole, never half: material3's half anchor took the sheet back to half as the keys came up (DESIGN-imagemeter
    // §23 finding 1) and the lower boxes went under them
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // read here, in the sheet's own window: the focus a reading clears and the hand it buzzes are the sheet's
        val focus = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        disto.onReading = { r ->
            val box = RoomLaser.gold(listOf(roomHeight, roomLength, roomWidth), LaserChip.ready(link()), tapped)
            var ok = true
            if (box != null) {
                val t = RoomLaser.text(r.mm)
                when (box) { 0 -> onRoomHeight(t); 1 -> onRoomLength(t); else -> onRoomWidth(t) }
                ok = if (box == 0) heightMmValid(t) else mmOrNull(t) != null
                tapped = null
                focus.clearFocus()
            }
            playBuzz(scope, haptic, RoomLaser.felt(box, ok))
        }
        SheetTitle(tx.common_capture_360)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if (workShown) {
                ListItem(
                    headlineContent = { Text(workHead) },
                    overlineContent = { Text(tx.album_work_caps) },
                    supportingContent = { Text(workSub) },
                    modifier = if (onWork != null) Modifier.clickableRow(onWork) else Modifier)
            }

            // the D2 chip at the end of the heading (DESIGN-imagemeter §30): survey prep's own, in every link state --
            // a tap connects; the chip keeps 2 dp of its own each side, so it ends 20 dp in
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, top = 8.dp, end = 18.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(tx.app_room_size_mm,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                SpLaserChip(link(), land) { chipDo(LaserChip.tap(laserMem, link(), blePermitted(), System.currentTimeMillis())) }
            }
            // Amit, 2026-09-21: "capture all 3 sides of a room in inches by
            // the user and decide correct FOV based on the room. that should
            // tell where camera should be in the room by all its axes x,y,z.
            // you can automatically adjust FOV for all 6 faces so that all 4
            // corners of each face is available by just showing 10% of the
            // adjacent walls to distinguish the face being measured."
            //
            // Three numbers, not two: HEIGHT is the term the old maths left
            // out, and it is the one that governs the floor. The floor face
            // needs 2*atan(half-diagonal / camera height), so a hardcoded
            // 9.5 ft ceiling made the same room behave differently on
            // different days. Inches because that is what the tape reads --
            // rounding a room to feet moves the answer by degrees.
            val plan = mmPlan(roomLength, roomWidth, roomHeight)
            // HEIGHT IS THE ONE THAT IS REQUIRED. Amit, 2026-10-08, choosing
            // "height only, L x W optional": the room's eight corners give
            // every proportion from the photo, and the height turns them into
            // millimetres -- it is the scale bar printed on every elevation
            // for ImageMeter's reference scale. Length and width, if typed,
            // are the CHECK on what the photo measured, and with all three the
            // faces are also sized to the room as before.
            // ALL THREE ARE REQUIRED since 2026-10-10 (Amit: "how room length
            // and width can be optional now? we need it to set bounding box").
            // The room is set from four floor corners, and the typed carpet
            // length and width are what give those corners their size.
            val heightOk = heightMmValid(roomHeight)
            val sizesOk = heightOk && mmOrNull(roomLength) != null && mmOrNull(roomWidth) != null
            // THE GOLD BOX (RoomLaser.gold; DESIGN-imagemeter §30): where the meter's next reading goes, only while the
            // link is ready. Its gold band takes the place of the outline -- gold over red too, as on the photo -- and
            // a strip of the sheet's own colour stops the band at its label, as the outline's own gap does. A box
            // takes the gold while it holds the focus, and gives it back as the focus leaves.
            val gold = RoomLaser.gold(listOf(roomHeight, roomLength, roomWidth), LaserChip.ready(link()), tapped)
            val goldEdge = OutlinedTextFieldDefaults.colors(focusedBorderColor = SP_GOLD, unfocusedBorderColor = SP_GOLD, errorBorderColor = SP_GOLD)
            val plainEdge = OutlinedTextFieldDefaults.colors()
            val sheet = MaterialTheme.colorScheme.surfaceContainerLow
            OutlinedTextField(
                value = roomHeight, onValueChange = onRoomHeight,
                label = { Text(tx.app_height_floor_ceiling_required, Modifier.spGoldLabel(gold == 0, sheet)) }, singleLine = true,
                isError = roomHeight.isNotBlank() && !heightOk,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = if (gold == 0) goldEdge else plainEdge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).spGoldBox(gold == 0, 4.dp, top = 8.dp)
                    .onFocusChanged { if (it.isFocused) tapped = 0 else if (tapped == 0) tapped = null })
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = roomLength, onValueChange = onRoomLength,
                    label = { Text(tx.app_length_front_back_carpet, Modifier.spGoldLabel(gold == 1, sheet)) }, singleLine = true,
                    isError = roomLength.isNotBlank() && mmOrNull(roomLength) == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = if (gold == 1) goldEdge else plainEdge,
                    modifier = Modifier.weight(1f).spGoldBox(gold == 1, 4.dp, top = 8.dp)
                        .onFocusChanged { if (it.isFocused) tapped = 1 else if (tapped == 1) tapped = null })
                OutlinedTextField(
                    value = roomWidth, onValueChange = onRoomWidth,
                    label = { Text(tx.app_width_left_right_carpet, Modifier.spGoldLabel(gold == 2, sheet)) }, singleLine = true,
                    isError = roomWidth.isNotBlank() && mmOrNull(roomWidth) == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = if (gold == 2) goldEdge else plainEdge,
                    modifier = Modifier.weight(1f).spGoldBox(gold == 2, 4.dp, top = 8.dp)
                        .onFocusChanged { if (it.isFocused) tapped = 2 else if (tapped == 2) tapped = null })
            }
            // THE D2 LINE (DESIGN-imagemeter §30): while the link is ready, a gold dot in a dark ring and "press the
            // meter's own button"; what the link says (a refusal, no meter found) stands in its place for a while.
            // It wraps rather than run off the sheet in a long saying or a large font.
            val ready = LaserChip.ready(link())
            val d2 = said?.invoke(tx) ?: if (ready) tx.sp_laser_ready else null
            if (d2 != null) Row(Modifier.padding(start = 24.dp, top = 8.dp, end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (ready) Box(Modifier.size(8.dp).drawBehind {
                    drawCircle(SP_CASE, radius = size.minDimension / 2 + 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    drawCircle(SP_GOLD)
                })
                Text(d2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            // "Where to stand" is gone (Amit, 2026-10-08: "i could not
            // understand it"). It placed the tripod at the room's centre for
            // the old FOV maths; with the eight corners measuring the room,
            // where the camera stood no longer matters as long as every
            // corner is in view.
            // The height's range is the prototype's own words, `1829–6096`:
            // mm(CaptureGeometry.MIN_CEILING_IN) and mm(MAX_CEILING_IN), 72 in
            // and 240 in, which the key carries as written (the prototype's
            // English wins, decision 5).
            Text(
                when {
                    !heightOk && roomHeight.isBlank() -> tx.app_type_height_shoot_pick
                    !heightOk -> tx.app_height_mm_1829_6096
                    !sizesOk || plan == null -> tx.app_type_carpet_length_front
                    plan.fitted -> tx.app_walls_x_floor_ceiling(
                        wall = Math.round(plan.wallFovDeg).toString(),
                        floor = Math.round(plan.floorFovDeg).toString())
                    else -> tx.app_room_needs_x_x(
                        floor = Math.round(plan.floorFovDeg).toString(),
                        v = plan.unfittedFaces.joinToString("/")) // text:value the "/" join
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (!sizesOk || (plan != null && !plan.fitted))
                            MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))

            if (hasCamera) {
                ListItem(
                    headlineContent = {
                        Text(if (cameraConnected) tx.app_x3_connected else tx.app_x3_not_connected)
                    },
                    supportingContent = {
                        Text(cameraNote?.invoke(tx) ?: if (cameraConnected) tx.app_ready_shoot
                             else tx.app_join_camera_s_wi)
                    },
                    modifier = Modifier.clickableRow(onCamera))
                Button(
                    onClick = onShoot,
                    enabled = !busy && cameraConnected && sizesOk && !noWork,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) { Text(tx.app_shoot_360_x3) }
                Spacer(Modifier.height(8.dp))
            }
            if (onAllowCamera != null) ListItem(
                headlineContent = { Text(tx.ask_camera_off) },
                supportingContent = { Text(tx.ask_camera_off_sub) },
                modifier = Modifier.clickableRow(onAllowCamera))
            // The two gallery uploads stand side by side: the 360 (it waits for the room's size) and flat photographs,
            // SEVERAL at once (a photo needs no size, so it never waits for one).
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPick,
                    enabled = !busy && sizesOk && !noWork,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) { Text(tx.app_pick_360_gallery, textAlign = TextAlign.Center) }
                OutlinedButton(
                    onClick = onPickPhoto,
                    enabled = !busy && !noWork,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) { Text(tx.app_pick_photos_gallery, textAlign = TextAlign.Center) }
            }

            // Not every capture is a 360. A repair is a close-up of one
            // hinge; a snag list is a dozen of them. These file a single
            // photograph under the same client, site, room and work — the
            // filing is the point, not the projection.
            Text(tx.app_single_photo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 6.dp))
            // the gallery pick of a single photo is the button beside the 360's, above
            Button(onClick = onTakePhoto, enabled = !busy && !noWork,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { Text(tx.common_camera) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * WHICH WORK? (v61c §4.3, the prototype's workSheet61c; port 61c slice FW2):
 * the sixteen works with their states, the current one marked. It never
 * offers the Quote journey -- a photo taken or re-filed after approval
 * belongs to a work, the album camera's rule. Two callers: the capture
 * sheet's WORK row (a pick sets this project's work for new captures and
 * reopens the capture sheet; a dismiss, or ◁, reopens it unchanged) and the
 * photo's WORK line (a pick re-files that one capture). The states are the
 * project-state store's (QuoteStage.Cache.states); a work with none reads
 * Not started, and until K4 nobody can set one from the phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkSheet(
    current: Int?,
    states: Map<Int, Album.WorkState>?,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    /**
     * Open WHOLE, as the prototype draws every sheet (port 61c slice K5: the progress shot camera's Which work? passes
     * true, as the album's sheets open since the K4 review, finding 1); the Which work? of the Capture 360 sheet's WORK
     * row and of a photo's WORK line keep material3's half-open default -- the app-wide item §19 recorded, not K5's. The
     * Capture 360 sheet itself is not one of these calls: it opens whole since DESIGN-imagemeter §31.
     */
    skipPartiallyExpanded: Boolean = false,
) {
    val tx = LocalTx.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)) {
        SheetTitle(tx.album_which_work)
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            Album.WORKS.forEach { w ->
                ListItem(
                    headlineContent = { Text(Album.workName(tx, w.id)) },
                    supportingContent = { Text(Album.stateText(tx, states?.get(w.id)?.state)) },
                    colors = if (w.id == current)
                        ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    else ListItemDefaults.colors(),
                    modifier = Modifier.clickableRow { onPick(w.id) })
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** The same grammar estimator.sku_code uses, shown before you commit. It is a
 *  PREVIEW: the bench is the authority, and it appends a suffix when this
 *  room already holds another of the same article. */
fun previewCode(client: String, room: String, articleCode: String): String =
    listOf(initials(client), RoomToken.of(room), articleCode)
        .filter { it.isNotBlank() }.joinToString("_")

/**
 * Correct a name.
 *
 * Amit, 2026-08-22: "need to have ability to update edit names like client /
 * project / site etc." A name is keyed once, in a hurry, standing in
 * somebody's flat — and it is then the label on every photograph of that job.
 * Until now the only way to fix one was the desk, which is not where the
 * person who typed it is standing.
 *
 * The dialog says whether the change is local or goes to the server, because
 * those have different consequences and the person deserves to know which
 * they are about to do: a local row is words on this phone, an ERP row is the
 * office's record and every other device's view of it.
 *
 * AND IT SAYS WHY A RENAME DID NOT HAPPEN (port 62 slice A2; the prototype's P0,
 * mock-up v62a, approved by Amit on 11 Nov 2026). Until then every refusal of a
 * rename went to a banner drawn on another screen, so Save showed "Saving…",
 * then "Save" again, and nothing else (audit R2). Now: [why] is drawn in red
 * directly under the name, the field outlined in the same red, and the dialog
 * STAYS OPEN -- set on failure, cleared on edit ([onEdit]) and on dismiss. A site
 * that cannot be renamed from this phone at all ([line] is SHUT) shows its name
 * NOT editable, Save off, and the reason ([shut]) in the grey line's place. The
 * grey line itself says where the rename goes ([line]): a site S5 holds no
 * longer claims "ERP and every other device".
 *
 * SINCE PORT 63 SLICE F4b A CLIENT AND A PROJECT CAN BE SHUT TOO (Renames.route):
 * the office's record on a phone with no live ERP pair, and a row S5 holds
 * something of. Nothing here changed for it -- SHUT is drawn for any [what] --
 * but the refusal that used to arrive after Save ("Could not rename: no server
 * configured") is now the reason standing in the grey line's place from the
 * moment the dialog opens.
 *
 * AND A PROJECT'S DIALOG HAS A SITE ROW (port 63 slice F4c; Renames.moveRoute).
 * Amit, 23 Nov 2026, with build 0.3.350: a project of his sat outside its flat's
 * site, and nothing on the phone could put it there. Under the name, a row says
 * the site the project is listed under ([site]); a tap unfolds, in the dialog
 * itself, the client's other sites ([siteChoices]) and a field for a new one. A
 * tap on a site only fills that field; the button under it, Use this site, hands
 * the name to [onMove]. It is a row of its own, live whether or not
 * the NAME can be changed here: every project he has is shut for a rename, and
 * its Site row is what he came for. Where the site cannot be changed from this
 * phone at all the row has no picker and [moveShut] stands under it; a move that
 * did not happen says why under the row ([moveWhy]) and the dialog stays open.
 */
@Composable
fun RenameDialog(
    what: String,          // "client" | "site" | "project"
    current: String,
    /** Where this rename goes (Renames.line): which grey line is drawn, and
     *  whether the name can be edited at all. */
    line: RenameRoute.Line,
    /** For [line] SHUT: why this row cannot be renamed here, in the grey
     *  line's place. */
    shut: String = "",
    /** Why the last Save did not rename, or null. Drawn under the name. */
    why: String? = null,
    /** Bumped with every failure -- the same words twice are still two
     *  failures -- so the body returns to the top each time a reason is set. */
    whyTick: Int = 0,
    /** The name was edited: the reason goes. */
    onEdit: () -> Unit = {},
    busy: Boolean = false,
    /** What stands in the way of deleting this, from the server's last
     *  refusal — "still has 3 capture(s)". Shown in place of the explanation,
     *  and turns Delete into the deliberate second answer. */
    blocker: String? = null,
    /** A refusal this dialog cannot retry its way out of. `blocker` alone
     *  means the SERVER said no and named what is in the way — "still has 3
     *  capture(s)" — so the button becomes the cascade and the next tap can
     *  succeed. A fatal refusal is the app's own: it does not hold the
     *  record's id, so there is nothing to send and no cascade to offer.
     *  Showing the cascade button there would advertise a one-tap action
     *  that cannot work, on the very screen whose last bug was an action
     *  that appeared to work and did nothing. */
    blockerFatal: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    /** Null for a node that cannot be removed here (a client, which is a
     *  Customer and belongs to the office). The flag is "yes, cascade". */
    onDelete: ((Boolean) -> Unit)? = null,
    /** ERP's own name for this row — PROJ-0005, MEST-SITE-0005. Shown before
     *  the delete button, because that is the ONLY thing the server acts on
     *  and it is the only way a person can tell two rows apart when four
     *  sites on this bench are all called "Main site". */
    serverId: String = "",
    /** For a project: the site the tree lists it under, shown on the Site
     *  row. Null draws no Site row (a client, a site). */
    site: String? = null,
    /** The client's other named sites (Renames.siteChoices): a tap fills the
     *  field, and Use this site makes the move. */
    siteChoices: List<String> = emptyList(),
    /** Why this project's site cannot be changed from this phone at all
     *  (Renames.moveShut); blank when it can. */
    moveShut: String = "",
    /** Why the last move did not happen, or null. Drawn under the Site row. */
    moveWhy: String? = null,
    /** A site this dialog OFFERS at once (port 63 slice F4d): the picker opens
     *  unfolded with this name in its field, under a line saying why. New
     *  site was given a client and a title the tree already lists, with
     *  another site typed: the project is opened as itself and the move is
     *  one tap from done -- or from Cancel. Blank otherwise. */
    moveTo: String = "",
    /** Another site was typed: the reason goes. */
    onMoveEdit: () -> Unit = {},
    /** Use this site was tapped, on a site picked or typed: give the project
     *  that site. */
    onMove: ((String) -> Unit)? = null,
) {
    val tx = LocalTx.current
    // the {kind} word: the wire kinds "client" / "site" / "project" through their nouns (EN byte-identical
    // lowercase); the CAPITALISED kind for the field label is the common.* family
    val kindWord = when (what) {
        "client" -> tx.noun_client(1)
        "site" -> tx.noun_site(1)
        else -> tx.noun_project(1)
    }
    val kindCap = when (what) {
        "client" -> tx.common_client
        "site" -> tx.common_site
        else -> tx.common_project
    }
    var text by remember(current) { mutableStateOf(current) }
    val changed = text.trim().isNotEmpty() && text.trim() != current
    val isShut = line == RenameRoute.Line.SHUT
    // THE BODY SCROLLS, AND RETURNS TO THE TOP WHEN A REASON IS SET (the prototype's
    // "Kotlin needs", measured at 780 × 360): in landscape a site's dialog fills its
    // space exactly, so the reason line makes it taller than that space -- by one
    // line of 20 dp for each of the five reasons, more when a long name wraps it --
    // and the Delete half would be cut. Scrolled back to the top, the name and the
    // reason are in view each time one is set, as the page's rn62Top does.
    val scroll = rememberScrollState()
    LaunchedEffect(whyTick) { if (why != null) scroll.scrollTo(0) }
    // The Site row's picker, folded until the row is tapped; and the name typed for a site the client does not have yet.
    var pickSite by remember(current, site) { mutableStateOf(moveTo.isNotBlank()) }
    var newSite by remember(current, site) { mutableStateOf(moveTo) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        // The name is wrong HERE and the thing is unwanted HERE. Sending a
        // person somewhere else to delete what they are already looking at is
        // how a tree fills with the wreckage of every mistyped site.
        //
        // But a client offers no remove, and this title said "Rename or
        // remove client" over a dialog holding only Cancel and Save. Amit,
        // 2026-08-24, photographed exactly that while trying to delete the
        // probe customer. A heading that names a control the dialog does not
        // have reads as a broken button, not as a boundary — so it now says
        // what this particular dialog can actually do.
        title = { Text(if (onDelete != null) tx.app_rename_remove_x(kindWord) else tx.app_rename_x(kindWord)) },
        text = {
            Column(Modifier.verticalScroll(scroll)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onEdit() },
                    singleLine = true,
                    // P0 (c): a name that is shown, not edited -- the outlined field in its disabled tones
                    enabled = !busy && !isShut,
                    isError = why != null,
                    label = { Text(kindCap + tx.app_name) }, // "Client" + " name", byte for byte; MR "ग्राहक नाव", the page's own vis answer
                    modifier = Modifier.fillMaxWidth(),
                )
                // P0 (a) · (d): the reason, under the name, in the page's own place and
                // tones (.bs.errc, padding 4 16 0; role="alert", so it is read out when set)
                if (why != null) {
                    Text(
                        why,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(start = 16.dp, top = 4.dp, end = 16.dp)
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    when (line) {
                        // P0 (c): the reason stands in the grey line's place
                        RenameRoute.Line.SHUT -> shut
                        // P0 (b): a site S5 holds
                        RenameRoute.Line.S5 -> ClientNames.s5Line(tx, what)
                        RenameRoute.Line.SERVER -> tx.app_x_server_so_new(kindWord)
                        RenameRoute.Line.PHONE -> tx.app_x_has_not_synced(kindWord)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Say WHY there is no delete here, rather than leaving its
                // absence to be read as a bug. A missing control with no
                // explanation is indistinguishable from a broken one, which is
                // what sent Amit hunting for it on 2026-08-24.
                if (onDelete == null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tx.app_client_office_s_customer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // THE SITE ROW (port 63 slice F4c): the site this project is listed under, and the way to give it
                // another. Unfolded IN the dialog -- no second window over this one -- and drawn the same whether
                // or not the name above can be edited: a move is not a rename.
                if (site != null && onMove != null) {
                    val canMove = moveShut.isEmpty()
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))
                    Text(tx.common_site, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        (if (canMove && !busy) Modifier.clickableRow { pickSite = !pickSite } else Modifier.fillMaxWidth())
                            .heightIn(min = 48.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        // the site through its master: "(no site)" and "Main site" read in the language shown, a typed name as typed
                        Text(Masters.site_name(tx, site), style = MaterialTheme.typography.titleSmall,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        // the chevron only where a tap opens something
                        if (canMove) Icon(painterResource(R.drawable.ic_mcft_down), contentDescription = tx.app_move_project,
                            modifier = Modifier.size(18.dp))
                    }
                    // OPENED BY NEW SITE: why this dialog opened, said WHENEVER it was (the review of F4) -- with what
                    // the button below does where the project can be moved, and that nothing new was made where it
                    // cannot be moved from this phone (the reason for that follows, as for any row with no picker).
                    if (moveTo.isNotBlank()) Text(
                        if (canMove) tx.app_project_exists_use_site else tx.app_project_exists_opened,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!canMove) Text(moveShut, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (moveWhy != null) Text(
                        moveWhy,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                    if (canMove && pickSite) {
                        Spacer(Modifier.height(6.dp))
                        Text(tx.app_move_project, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        // THE CLIENT'S OTHER SITES. A TAP ONLY FILLS THE FIELD BELOW (the review of F4): the move is
                        // made by the button, "Use this site", and by nothing else -- one tap on a name used to move
                        // the project at once, with no way to look at what had been picked first.
                        siteChoices.forEach { s ->
                            Row(
                                (if (!busy) Modifier.clickableRow { newSite = s; onMoveEdit() } else Modifier.fillMaxWidth())
                                    .heightIn(min = 48.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                Text(Masters.site_name(tx, s), style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        // ...or a site the client does not have yet, typed. The field holds the site the button will use.
                        OutlinedTextField(
                            value = newSite,
                            onValueChange = { newSite = it; onMoveEdit() },
                            singleLine = true,
                            enabled = !busy,
                            label = { Text(tx.common_new_site) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(enabled = newSite.isNotBlank() && !busy,
                            onClick = { onMove(newSite.trim()) }) {
                            Text(if (busy) tx.common_saving else tx.app_use_site)
                        }
                    }
                }
                if (onDelete != null) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))
                    // WHAT IS ABOUT TO GO, BY NAME. 2026-08-24: a delete
                    // aimed at "upvc door gap filling" ended with that project
                    // untouched and Amit's other site — "Main site", and the
                    // Balcony Renovation inside it — destroyed instead. The
                    // dialog that asked for that confirmation named neither.
                    // A label a person reads is not what the server acts on;
                    // the docname is, so the docname is on screen before the
                    // button that sends it, and it is the LAST thing read
                    // before the tap.
                    if (serverId.isNotBlank()) {
                        Text(tx.app_about_delete, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(current, style = MaterialTheme.typography.titleSmall)
                        Text(serverId, style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                    }
                    // The server refused and said why. Repeating its words is
                    // the whole point: "still has 3 capture(s)" is a fact a
                    // person can act on, where "could not delete" is not.
                    Text(
                        blocker
                            ?: tx.app_deleting_removes_erp_everyone,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (blocker != null) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    // No button at all when the refusal is the app's own.
                    // Cancel is still there, and the reason above says what
                    // to do instead — which is a refresh, not another tap.
                    if (!blockerFatal) TextButton(
                        enabled = !busy,
                        onClick = { onDelete(blocker != null) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(when {
                            busy -> tx.common_working
                            // Only after being told what is in the way. A
                            // cascade offered before the refusal would be a
                            // one-tap way to lose a job's whole history.
                            // Both carry the docname. A destructive button
                            // whose text would read the same for any row is a
                            // button nobody can check before pressing.
                            blocker != null -> tx.app_delete_x_everything(serverId.ifBlank { current })
                            // whole keys per kind, the card's own where-note (a client offers no delete)
                            serverId.isNotBlank() -> tx.app_delete_x(serverId)
                            what == "site" -> tx.app_delete_this_site // text:value the wire kind, compared
                            else -> tx.app_delete_this_project
                        })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = changed && !busy && !isShut,
                onClick = { onSave(text.trim()) }) {
                Text(if (busy) tx.common_saving else tx.common_save)
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(tx.common_cancel) }
        },
    )
}


/** Room sizes as typed, in MILLIMETRES, to the inch-based plan the geometry
 *  and the bench use. The one conversion point: mm on every screen, inches
 *  only inside CaptureGeometry and on the wire. */
internal const val MM_PER_IN = 25.4

// Typed sizes follow the room setup (2026-10-10): LENGTH runs front→back and
// WIDTH left→right, both the carpet maximum. CaptureGeometry's own "length" is
// the span of the front and back walls -- left→right -- so the two are handed
// over crossed, and its plan's lengthIn is therefore the typed WIDTH.
internal fun mmPlan(lengthMm: String, widthMm: String, heightMm: String) =
    CaptureGeometry.planForRoom(
        widthMm.trim().toDoubleOrNull()?.div(MM_PER_IN),
        lengthMm.trim().toDoubleOrNull()?.div(MM_PER_IN),
        heightMm.trim().toDoubleOrNull()?.div(MM_PER_IN))

/** Inches back to whole millimetres, for anything shown to a person. */
internal fun mm(inches: Double): Int = Math.round(inches * MM_PER_IN).toInt()

/** A typed millimetre value, or null when blank or not a number. */
internal fun mmOrNull(typed: String): Double? = typed.trim().toDoubleOrNull()?.takeIf { it > 0 }

/** A height the geometry accepts: a real ceiling, not a typo in feet. */
internal fun heightMmValid(typed: String): Boolean {
    val mmv = mmOrNull(typed) ?: return false
    return mmv / MM_PER_IN in CaptureGeometry.MIN_CEILING_IN..CaptureGeometry.MAX_CEILING_IN
}

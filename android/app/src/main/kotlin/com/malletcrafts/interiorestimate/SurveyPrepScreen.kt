package com.malletcrafts.interiorestimate

import android.graphics.Bitmap
import android.graphics.Paint
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.malletcrafts.interiorestimate.pano.AimFire
import com.malletcrafts.interiorestimate.pano.Features
import com.malletcrafts.interiorestimate.pano.GestureClassifier
import com.malletcrafts.interiorestimate.pano.Landing
import com.malletcrafts.interiorestimate.pano.Layers
import com.malletcrafts.interiorestimate.pano.LaserChip
import com.malletcrafts.interiorestimate.pano.MarkColours
import com.malletcrafts.interiorestimate.pano.MarkIds
import com.malletcrafts.interiorestimate.pano.MarkLife
import com.malletcrafts.interiorestimate.pano.MarkSheet
import com.malletcrafts.interiorestimate.pano.MeasureFlow
import com.malletcrafts.interiorestimate.pano.MeasurePad
import com.malletcrafts.interiorestimate.pano.MeasureText
import com.malletcrafts.interiorestimate.pano.MeasureWalk
import com.malletcrafts.interiorestimate.pano.NudgePad
import com.malletcrafts.interiorestimate.pano.Pano360
import com.malletcrafts.interiorestimate.pano.Panorama
import com.malletcrafts.interiorestimate.pano.PhaseTools
import com.malletcrafts.interiorestimate.pano.PhotoLift
import com.malletcrafts.interiorestimate.pano.PhotoFigures
import com.malletcrafts.interiorestimate.pano.PhotoShow
import com.malletcrafts.interiorestimate.pano.PhotoUnit
import com.malletcrafts.interiorestimate.pano.Pick
import com.malletcrafts.interiorestimate.pano.PlanSave
import com.malletcrafts.interiorestimate.pano.PlusBar
import com.malletcrafts.interiorestimate.pano.Quad
import com.malletcrafts.interiorestimate.pano.RoomExport
import com.malletcrafts.interiorestimate.pano.RoomFreeze
import com.malletcrafts.interiorestimate.pano.RoomLaser
import com.malletcrafts.interiorestimate.pano.SaveStay
import com.malletcrafts.interiorestimate.pano.SheetMarks
import com.malletcrafts.interiorestimate.pano.StepRoute
import com.malletcrafts.interiorestimate.pano.SurveyChain
import com.malletcrafts.interiorestimate.pano.SurveyExport
import com.malletcrafts.interiorestimate.pano.SurveyGuide
import com.malletcrafts.interiorestimate.pano.SurveyMeas
import com.malletcrafts.interiorestimate.pano.SurveyPlan
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.SurveyPrepEdit
import com.malletcrafts.interiorestimate.pano.SurveyPrepFile
import com.malletcrafts.interiorestimate.pano.SurveyPrepPalette
import com.malletcrafts.interiorestimate.pano.SurveyPrepTouch
import com.malletcrafts.interiorestimate.pano.SurveyRef
import com.malletcrafts.interiorestimate.pano.ToolBar
import com.malletcrafts.interiorestimate.pano.UndoRedo
import com.malletcrafts.interiorestimate.pano.UploadNote
import com.malletcrafts.interiorestimate.pano.WishTypes
import com.malletcrafts.interiorestimate.pano.i18n.Masters
import com.malletcrafts.interiorestimate.pano.i18n.Msg
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * SURVEY PREP -- bound each surface, square it to size, mark what is on it.
 * Mock-up v33, approved by Amit as the spec for this screen; it replaces the
 * four-floor-corners-and-a-ceiling-line room setup, from the same button.
 *
 *  - Six surfaces, each its own photo: Front / Right / Back / Left are level
 *    120-degree views, Floor and Ceiling straight down and straight up with
 *    the front wall at the top and the left wall on the left. Nothing on one
 *    surface moves anything on another.
 *  - 1 · Lines: four boundary lines per surface. Drag a line to move it, a
 *    diamond grip pivots it, and every line has its own permanent row of
 *    buttons under the photo (1 or 5 mm, 0.1 degree). No numbers on lines.
 *  - 2 · Mark: the surface squared to the laser size; boxes for what is on
 *    it, each with its checklist of measurements. ONE STEP TO MARK AND TO
 *    MEASURE (port 63 slice I1; DESIGN-imagemeter; Amit, 16 Nov 2026, on build
 *    0.3.337: "do we really need two screen now? which is mark and measure? as
 *    we should be measure where marking is done."): there is no 3 · Measure, no
 *    measure bar, no figure box and nothing under the photo that shows a
 *    measurement. A tap on a figure turns it GOLD; the meter's own button --
 *    or FIRE on the photo, which presses it from here (AimFire) -- takes the
 *    reading, which lands on the gold figure, and the gold walks on
 *    by itself -- inside the mark, then along the wall; a tap on the gold
 *    figure brings the keypad up in the column, its digits on the gold plate.
 *    NO PHOTO ESTIMATE IS SHOWN (§18; Amit: "No foto estimation at all. It
 *    confuses user"): a mark that is not picked shows only what has been READ,
 *    the picked one what it still asks as a quiet `?`. What is picked, whether
 *    it is HELD (shows its handles, can move) and which figure is gold is ONE
 *    value, Pick.State, and every event that changes it is a function of Pick
 *    in :pano; where a reading lands is Landing; the laser's link and its chip
 *    in the top bar LaserChip; which figures the photo draws PhotoFigures.
 *    AIM AND FIRE FLOAT ON THE PHOTO, lower right (Amit, 4 Dec 2026: "I want
 *    D2 fire laser meter as well to record measurements on selected mark
 *    line"; DESIGN-imagemeter §28): only while the meter is connected and a
 *    figure is gold to take the reading, the keypad down and nothing open
 *    over the photo's foot (AimFire.shown). AIM keeps the beam on; FIRE
 *    takes the reading exactly as the meter's own button does -- one landing
 *    path (Landing). Nothing else on this screen's 2 · Mark fires the laser:
 *    not the chip in the top bar, not the toolbar, nothing under the photo.
 *    ONE FIRE, ONE READING, AND AIM WAITS FOR IT (the review of 4 Dec 2026):
 *    from a FIRE tap until its reading is back -- or it is refused, the link
 *    drops, the buttons go, or AimFire.FIRE_MS passes -- FIRE is dimmed and
 *    neither button sends anything (AimFire.State.FIRING). Every laser
 *    command leaves through aimDo, WITH ONE EXCEPTION: when the screen is
 *    left with AIM lit, its onDispose has the client put the beam out
 *    before it lets the link go (disto.stop(beamOff), asked of
 *    AimFire.beamOn) -- the screen is gone by then, so no event can be
 *    handed to aimDo, and a laser-off queued before a plain stop() would be
 *    dropped with the queue.
 *    THE FIGURES ON THE PHOTO ARE mm, the number alone, OR -- the `mm` / `in`
 *    switch in the top bar, remembered -- plain inches to the nearest eighth,
 *    `47 3/8"` (PhotoUnit); the keypad, the saved pictures, the record and
 *    what is sent stay mm. The row under the photo: Line,
 *    three types, More ▸ and `▸` (the next unread figure); a tool places
 *    ONE item and goes off, and with no tool on a touch selects.
 *    THE TAPE TOOL IS OFF (port 63 slice F3; Features.TAPES -- Amit, 23 Nov
 *    2026: "does tape tool make any sense now? as we don't want any foto
 *    measured dimensions on fone.", then "Plain band, no figure"): no new Tape
 *    can be laid, and one a room already has is kept as its plain band with
 *    its code -- no ticks, no length -- and is picked, moved and deleted.
 *    THE ONE TOOLBAR (Amit, 1 Dec 2026: "Yes, this layout"; ToolBar): at the foot of 2 · Mark, Add | the type
 *    used last, Undo, Redo, ▲ Tools, a divider, Delete. Tools opens the second row -- Lock, Duplicate, Fine move,
 *    Four corners, Lock all, Details, More (Amit, 3 Dec 2026: "Yes, build this"; the thin handle that pulled the row
 *    up is gone, and + opens an icon strip standing on the bar). It replaces the grip that stood on the photo's foot.
 *    THE CHAIN TOOL IS OFF (port 63 slice F1; Features.CHAINS -- Amit, 16 Nov
 *    2026: "chain mark is rarely used. get rid of it."): no new chain can be
 *    drawn, and one a room already has is kept, drawn, measured (FK1.1 … and
 *    its total FK1.t) and can be deleted. A HELD Tape, Line or area moves
 *    whole by a drag on its body, as a mark does (slice F1; SurveyGuide).
 *  - THE PANEL THAT SLIDES UP (port 63 slice I2b; DESIGN-imagemeter §6; the Mark
 *    sheet of port 62 slice L3 with the acts; SpMarkSheet). Amit, 16 Nov 2026:
 *    "a slide up screen in imagemeter give more options." The picked item's
 *    CODE IS A CHIP on the photo (SurveyPrepTouch.codeChip); a tap on it, and a
 *    long press on any item when the finger lifts, open the panel -- half way
 *    in portrait, the photo lifted under it so the item stays in view
 *    (PhotoLift), whole in landscape. Its head: the code, the name, the trade
 *    and DONE; its ACTS: Lock · Duplicate · Fine move, then Lock all and
 *    DELETE, last and apart -- THE ONE PLACE ANYTHING IS DELETED; then the Mark
 *    sheet's own blocks: the moves the project's quote stage offers the mark
 *    (→ Client wish ...), the four acts, its note, and the trade of an Other, a
 *    Line or an area. A Tape and a chain have the head and the acts. FINE MOVE
 *    puts a small pad over the photo while he is using it (NudgePad). NOTHING
 *    STANDS UNDER THE PHOTO BUT THE TOOL ROW: the picked item's row, the
 *    long-press menu and the floating trash are gone. Every rule and every
 *    write is MarkSheet / MarkLife in :pano.
 *  - The ten new types, their kinds and the Note (port 62 slice L6): More ▸ is
 *    one row per trade; a type with kinds names the kind on its chip ("Placing
 *    Wardrobe ▾ · tap the photo") and a tap on those words lists them; the Mark
 *    sheet's KIND changes a placed mark's; a Note is a pin of words, whose sheet
 *    opens as it is placed. The rows, the chip, the kinds and the tool's memory
 *    are SurveyPrepPalette in :pano; the pin's tag is NotePin.
 *  - The phase (port 62 slice L4): the project's quote stage decides what is
 *    here. A band says which phase it is ("2 · Wish list · every mark you place
 *    is a client wish"); at Estimated and at Client approved 2 · Mark is the
 *    view -- no palette, nothing held; a type tapped in the Wish list stage is BORN a Client
 *    wish (the chip says "· as Client wish"); and a mark of an earlier phase is
 *    read-only -- its controls are hidden, a drag on it says why. Every rule is
 *    PhaseTools in :pano.
 *  - 3 · 360 (v52 slice 17, SurveyPrep360): the same marks, tapes, Lines,
 *    chains and reference on the 360 itself, turned by the finger, and
 *    placed and edited there through the same functions -- one model, two
 *    views; the maths is Pano360 in :pano.
 *  - PLAN, the 7th tab (v52 slice 13): six drawings -- the floor plan, the
 *    reflected ceiling plan and the four wall elevations -- from one pure
 *    display list (SurveyPlan in :pano), painted by SpPlanPane.
 *  - The faces are tabs and the steps a strip under them; the photo takes
 *    every dp the controls leave; ✓ Save is in the bar, and the status, the
 *    laser sizes, the web lines, Start over and Discard are behind ⋮.
 *  - Lines, marks and readings save after each change and come back when
 *    the screen is opened again (SurveyPrepStore).
 *
 * The laser L, W and H come from the room capture (or, once saved, from the
 * prep itself); a tap on the size line changes them (v51). All maths is
 * SurveyPrep in :pano, where it is tested; drawing is SurveyPrepDraw.
 */
@Composable
internal fun SurveyPrepDialog(
    /** The capture the prep belongs to: its file is filesDir/surveyprep/<deviceId>.json. */
    deviceId: String,
    /** The 360 at preview size: the split's own copy, or a kept capture's file decoded again. */
    previewPano: Panorama.Image,
    title: String,
    lengthMm: Double,
    widthMm: Double,
    heightMm: Double,
    /** For the Plan tab's export (v52 slice 14a): the client's INITIALS -- never the name -- the project's code, and the
     *  capture's date. They name the file ("AP_LR_htu_front-elevation") and fill the sheet's title block; no client
     *  name, phone or address is ever handed to this screen for it. */
    clientInitials: String = "",
    projectCode: String = "",
    captureDate: String = "",
    /**
     * THE IDS (Amit, 17 Dec 2026: "MB-FR-1 … DOOR-1-MB-FR-1"; DESIGN-imagemeter §36): the room's code in its project
     * (MarkIds.codes -- its initials, or the code staff typed on the room's screen) and, for a single photo, its number
     * among the room's photos (1, 2 …; 0 for a 360). Worked out on this phone and never sent. NO DEFAULT: a caller that
     * forgot them would give every room of a project the same ids. (`photoNo`: `photo` below is the photo chip's state.)
     */
    roomCode: String,
    photoNo: Int,
    /**
     * THE ROOM EXPORT (14 Dec 2026; DESIGN-imagemeter §32). [exportOnly]: survey prep was opened by the Export chip on
     * the room's own screen, for the export alone -- it opens with the export sheet up, and the sheet's Cancel leaves
     * survey prep the way ← does. [panoPath]: the capture's own 360 on this phone, which a FILE's photos are cut from at
     * its full size; empty for a capture not filed yet, whose files are cut from [previewPano] as the preview always is.
     */
    exportOnly: Boolean = false,
    panoPath: String = "",
    /**
     * THE PROJECT'S QUOTE STAGE, AS SURVEY PREP IS GIVEN IT (port 62 slice L3; PhaseTools.stageOf, through
     * QuoteStageSync.prepStage at both call sites): 0-5 for a project S5 lists; 0, Survey's rules, for a project S5
     * does not list -- "The tools keep following the project's own phase, Survey for a project made on the phone"
     * (index61c2.html 4091-4093); null only while a listed project's stage is unread, when the Mark sheet offers every
     * move and says "Quote stage not read yet". It decides what the Mark sheet offers a mark (MarkSheet.view) and what
     * a Restore answers (deleteMark). NO DEFAULT: a caller that forgot it would open every room under one stage's rules.
     * Since slice L4 it also decides what survey prep itself shows (PhaseTools): the band, 2 · Mark and the palette,
     * what a type tool's tap places a mark as, and which marks may be changed.
     */
    quoteStage: Int?,
    /**
     * WHAT THE BAND SAYS AFTER "Client approved" (port 62 slice L4; QuoteStageSync.prepLine at both call sites): the
     * project's one derived line, "Execution · 1 in progress", or null in every other stage, where the band says the
     * phase's own words. NO DEFAULT, as the stage has none.
     */
    projectLine: String?,
    /**
     * WHETHER THE CAPTURE THIS PREP IS OF IS FILED WHEN SURVEY PREP OPENS (port 63 P2N): true for a kept capture, opened
     * from its room -- it has its row and its pictures; false for a NEW one, straight after the shutter, which its first
     * ✓ Save files (SaveStay.opened, SaveStay.flow). NO DEFAULT: a caller that forgot it would file nothing, or twice.
     */
    filed: Boolean,
    /**
     * ✓ SAVE (port 63 slice I1b, P2; P2N): the prep and the room size it is squared to now (L, W, H mm -- the size line
     * may have changed it), handed to the caller's keep -- which keeps the size on the capture's row and rewrites the
     * room folder's survey pictures, or, for a NEW capture nothing has filed yet, FILES it: its faces, its pictures and
     * its row, once (SaveStay.keep decides, in the caller, one press at a time). SURVEY PREP STAYS OPEN: nothing here
     * leaves. The caller answers through [report] once per call, when the pictures are written -- their count, or
     * (null, why) when they were not -- and the bar says it (SaveStay.answered).
     */
    onSaved: (SurveyPrep.Prep, DoubleArray, (Int?, String?) -> Unit) -> Unit,
    /** ←, the only way out: the work is kept on the phone either way, and handed back as it stands, with its size. */
    onCancel: (SurveyPrep.Prep, DoubleArray) -> Unit,
    /** A NEW capture's way out: drop the 360 altogether. Null on a kept capture. */
    onDiscard: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    // THE LANGUAGE (port 61c slice M3a): every word of the chrome is a tx accessor or a Masters name; the surface names,
    // the mark types and the laser's axis letters stay the English identities they are everywhere else
    val tx = LocalTx.current
    val store = remember { SurveyPrepStore(context) }
    val id = deviceId

    // THE FILE, OPENED TOLERANTLY (v52 slice 2): what cannot be read whole is set aside before anything saves
    val opened = remember { store.open(id) }
    val decoded = when (opened) {
        is SurveyPrepFile.Opened.Restored -> opened.decoded
        is SurveyPrepFile.Opened.Salvaged -> opened.decoded
        is SurveyPrepFile.Opened.Missing, is SurveyPrepFile.Opened.Unreadable -> null
    }
    val loaded = decoded?.prep
    // THE ROOM SIZE IN USE (v51; Amit, 15 Oct 2026: "Yes, with slice 2"): the saved prep's own size, which its
    // lines were squared to, else the capture's; the size sheet changes it, and every face, save and caller follows
    var roomSize by remember { mutableStateOf(decoded?.size ?: doubleArrayOf(lengthMm, widthMm, heightMm)) }
    val prepNote: Msg? = remember { SurveyPrepFile.openedNote(opened) }
    // A SINGLE PHOTO IS MARKED LIKE A 360'S FACE (Amit, 16 Dec 2026: "should be no different  than the face fotos from
    // 360"; room size "should not be mandatory"; DESIGN-imagemeter §35): the picture handed here is FLAT, so the room
    // is ONE surface -- its tab alone, no 3 · 360 step, no Plan, and no room size asked, shown or invented
    // (roomSize is three NaN for it: nothing below may round one).
    val single = previewPano.flat
    // A ROOM S5 GAVE BACK (DESIGN-public-signin.md §26) has its surfaces' own pictures and no 360: its six tabs are a room's,
    // and like a photo it has nothing to turn, and nothing beyond a picture's edge to cut
    val turns = !single && previewPano.faces == null
    var prep by remember {
        mutableStateOf(loaded ?: if (single) SurveyPrep.freshPhoto(previewPano.width, previewPano.height)
            else SurveyPrep.fresh(roomSize[0], roomSize[1], roomSize[2]))
    }
    var rev by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf("front") }
    // LAYERS ON A PHOTO (S2 APK; Amit, 6 Dec 2026: "Yes, build this"; DESIGN-layers): with Features.LAYERS on, NO STAGE
    // MOVES -- every rule that asked the project's phase asks the GATE instead (Layers.gate: the layer shown and whether
    // the room is frozen), so `quoteStage` below shadows the one the dialog was given. What a gate means is :pano's
    // (Layers, PhaseTools at a gate), tested there. The room's freeze is S5's, read by LayerSync and kept per room, so
    // it opens on the last state read when offline; `layerWhere` is null for a demo or a capture not filed yet.
    val stageIn = quoteStage
    var layerWhere by remember { mutableStateOf(if (Features.LAYERS) LayerSync.where(context, id) else null) }
    var layerView by remember { mutableStateOf(Layers.ALL) }
    var roomFreeze by remember { mutableStateOf(layerWhere?.let { LayerSync.cached(context, it) } ?: RoomFreeze.NONE) }
    var projectE by remember { mutableIntStateOf(layerWhere?.let { LayerSync.estimate(context, it.project) } ?: 0) }
    @Suppress("NAME_SHADOWING")
    val quoteStage = if (Features.LAYERS) Layers.gate(layerView, roomFreeze.frozen) else stageIn
    // each wish's signature as last seen: a wish whose place, size, type or figures change loses its vendor answer
    val layerSigs = remember { mutableMapOf<String, String>().also { Layers.seed(prep, it) } }
    // the wishes that lost an answer here since the room was last read or frozen (struck on the photo)
    var lostIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    // R<n>'s marks as S5 froze them, while the room is open again after R<n> -- what the open revision is set against
    // (the phone computes the open changes: S5 has no route for them); null when never frozen, or frozen now
    var baseSnap by remember { mutableStateOf<RoomFreeze.Snapshot?>(null) }
    var revisionsRead by remember { mutableStateOf<RoomFreeze.Revisions?>(null) }
    var itemSheet by remember { mutableStateOf<String?>(null) }
    // what sends the vendor's answer picked on the item's sheet with its note, while that answer is shown (LvAnswer):
    // Back and a tap outside the sheet call it before closing, as Close does (review of the trades build, 19 Dec 2026)
    val itemKeep = remember { arrayOfNulls<() -> Unit>(1) }
    var roomSheet by remember { mutableStateOf(false) }
    var layerBusy by remember { mutableStateOf<String?>(null) }
    var revShown by remember { mutableStateOf<Int?>(null) }
    var revShownChanges by remember { mutableStateOf<RoomFreeze.Changes?>(null) }
    // S5's kind of the frozen room's refusal that ended this capture's upload (AsIsUpload.frozenRefusal), or null;
    // CHANGED is this capture's own Wish-list or Vendor edit, refused: the room sheet offers S5's frozen marks back
    var frozenBlock by remember { mutableStateOf(if (Features.LAYERS) AsIsUpload.frozenRefusal(context, id) else null) }
    /** The room as the switch shows it: [prep] itself under All (Layers.shown shares every item with it). */
    fun seen() = if (Features.LAYERS && layerView != Layers.ALL) Layers.shown(prep, layerView) else prep
    // THE STEP AS IT WAS LAST SET; `mode`, below, is the step survey prep is ON: this, moved on from one the project's
    // phase does not show (port 62 slice L4). Everything reads `mode`; only a step change writes this.
    // IT OPENS ON 2 · MARK ONCE THE OPEN FACE'S LINES ARE SET (port 63 slice I1b, P1; Amit, 23 Nov 2026: "every time i open
    // a foto, it always start from 1 - lines. its annoying. once lines are set, I dont want this as default screen"):
    // PhaseTools.openedStep -- all four placed by hand and closing (PhaseTools.linesSet); else 1 · Lines, as always.
    var modeSet by remember {
        mutableStateOf(PhaseTools.openedStep(tab, quoteStage, PhaseTools.linesSet(prep, tab, roomSize[0], roomSize[1], roomSize[2])))
    }
    // 4 · 360 (v52 slice 17): where the 360 looks -- yaw, pitch and fov; the viewer sizes it to its box. A face tab, the
    // step and fit face the open face again (sp.js P3.face); a look round or a pinch moves it. Not stored with the prep:
    // the 360 is a VIEW of the same marks, and nothing is kept per view.
    var p3Look by remember { mutableStateOf(Pano360.faceView("front", 1.0, 1.0)) }
    // THE PLAN TAB (v52 slice 13): the drawing it shows -- kept while other tabs are open, so List and back keeps it
    // (ct52 DR) -- and a counter bumped each time the tab is opened, which fits the drawing again (sp.js showTab)
    var planV by remember { mutableStateOf("floor") }
    var planFit by remember { mutableIntStateOf(0) }
    // THE EXPORT BAR (v52 slice 14a): open or not, a save running, and the file last saved (what Share hands out)
    var planExp by remember { mutableStateOf(false) }
    var planBusy by remember { mutableStateOf(false) }
    var planSaved by remember { mutableStateOf<PlanExport.Saved?>(null) }
    // THE ROOM EXPORT (14 Dec 2026; DESIGN-imagemeter §32): its one sheet open or not -- open from the start when the
    // room screen's Export chip opened survey prep; the line of a preview or a file in the making; and the preview --
    // the pages with what they were made from, the page shown, and that page's photo (null while it is being drawn)
    var expOpen by remember { mutableStateOf(exportOnly) }
    var expBusy by remember { mutableStateOf<String?>(null) }
    var expView by remember { mutableStateOf<SpExpView?>(null) }
    var expAt by remember { mutableIntStateOf(0) }
    var expPhoto by remember { mutableStateOf<Bitmap?>(null) }
    // the side the preview's photos are squared at: the light one until the page is first zoomed, then the file's own
    // (the export's zoom, 15 Dec 2026; DESIGN-imagemeter §33), until the next preview
    var expSide by remember { mutableIntStateOf(RoomExportWriter.PREVIEW_SIDE) }
    // ✓ SAVE WAITS FOR EVERY FIGURE (Amit, 18 Dec 2026: "Block Save, list them"; DESIGN-imagemeter §37): the list of
    // the marks with figures missing, open or not, and the item its `Measure ▸` goes to -- picked at the next
    // composition, once the view, the face and the step it needs are on screen (goMissing)
    var missingOpen by remember { mutableStateOf(false) }
    var missingGo by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // ---- PICKED, HELD, GOLD (port 63 slice I1; DESIGN-imagemeter §3.1): what is picked, whether it is HELD -- picked by
    // his own hand, so it shows its handles and can move -- and which figure the laser's next reading lands on. ONE
    // value, and every event that changes it is a function of Pick in :pano (one test per row of the design's table of
    // 28): this screen asks, and does what the answer says (took, below). It holds no rule of its own.
    var pick by remember { mutableStateOf(Pick.NONE) }
    // 1 · LINES' OWN SELECTION: a boundary line's slot, or the reference rectangle -- never an item, which is `pick`'s
    var lineSel by remember { mutableStateOf<SpSel?>(null) }
    // the part of the held item LAST TOUCHED -- the tab, corner or end last pressed (Pick.handle), else its body: what
    // Fine move nudges as it starts (NudgePad.touched keeps it from one event to the next)
    var part by remember { mutableStateOf(NudgePad.BODY) }
    // THE MARK WHOSE FOUR CORNERS ARE FREE WITH NO `quad` STORED (port 63 slice Q2; DESIGN-quad §3.1): set by the second
    // row's `Four corners` (MarkSheet.shapeStep) and by a corner grabbed, kept while that mark stays picked, cleared when the
    // selection leaves it. This screen holds no rule for it: after every event that can move the pick or the part it
    // asks Quad.freed, and nothing else writes it but the second row's act (barAct).
    var freeId by remember { mutableStateOf<String?>(null) }
    /** WHETHER A MARK'S FOUR CORNERS ARE FREE -- THE ONE VALUE (Quad.freeOf) the photo's painter, its press, the figures'
     *  layout and the 360 are all handed, so no two of them can work it out differently. Read from state on every call. */
    fun freeNow(): (SurveyPrep.Mark) -> Boolean = Quad.freeOf(freeId, pick.picked, part)
    /** What is selected NOW, as the painters and the 360 take it: the picked item with the part last touched, else
     *  1 · Lines' own selection. Read from state on every call. */
    fun selNow(): SpSel? = pick.picked?.let { pid -> prep.itemById(pid)?.let { o -> SpSel(o.s, id = pid, part = part) } } ?: lineSel
    // THE KEYPAD (DESIGN-imagemeter §5): open or hidden -- opened only by a tap on the gold figure, or on an empty box of
    // the picked four-corner mark, which turns gold with it (Pick.Pad.OPEN; DESIGN-imagemeter §34) -- and
    // the digits typed on it. They belong to ONE reading, [padKey], the one that was gold when the first key was
    // pressed: whatever leaves that reading commits them to IT (commitPad), never to the one gold by then.
    var padOpen by remember { mutableStateOf(false) }
    var padKey by remember { mutableStateOf<String?>(null) }
    var padText by remember { mutableStateOf(MeasurePad.start(null)) }
    // THE LASER'S LINK AS THE CHIP REMEMBERS IT (LaserChip): when it was last started, and whether a tap asked for it
    var laserMem by remember { mutableStateOf(LaserChip.Mem()) }
    // a reading that landed while a sheet was open or a finger was on a grab (Pick row 20): its key, until the release
    var waiting by remember { mutableStateOf<String?>(null) }
    // the plate that has just taken a reading keeps a gold ring for Landing.RING_MS, so the eye sees where it went
    var ring by remember { mutableStateOf<String?>(null) }
    var ringSeq by remember { mutableIntStateOf(0) }
    // THE GOLD MOVED BY ITSELF (a reading, `▸`): bumped, and the photo pans only if the new gold figure is off screen
    var walked by remember { mutableIntStateOf(0) }
    // THE PANEL THAT SLIDES UP (port 63 slice I2b; the Mark sheet of port 62 slice L3 with the acts): open on one item,
    // or null -- declared with the state, because a reading that lands while it is open waits for it to close
    // (sheetOrFinger, below). MarkSheet.Panel in :pano, a value: its draft, when it opened, what it last refused.
    var panel by remember { mutableStateOf<MarkSheet.Panel?>(null) }
    // where the open panel's top edge is on the SCREEN, px, as it moves (null: no panel): the photo lifts from it (PhotoLift)
    var panelTop by remember { mutableStateOf<Float?>(null) }
    // FINE MOVE (the second row's act; NudgePad): the pad over the photo while he is using it, or null
    var pad by remember { mutableStateOf<NudgePad.State?>(null) }
    // what the photo last drew of the picked item -- its box, its code chip, the canvas's size: written by the drawing,
    // read by the press (the chip's tap box), the lift and Fine move's corner. Never read by composition.
    val shown = remember { SurveyPrepDraw.Shown() }
    // px a dp, for Fine move's corner -- read HERE, above the local functions that use it
    val pxPerDp = LocalDensity.current.density.toDouble()
    // what the hand feels when a laser reading lands, fails the guard or is thrown away (Landing.pulses) -- his eyes are
    // on the laser dot, not the phone. Read once, here.
    val haptic = LocalHapticFeedback.current
    val hist = remember { mutableStateListOf<SurveyPrep.Prep>() }
    // UNDO AND REDO ARE ONE PAIR OF STACKS (UndoRedo, tested): every push goes through steps.push -- the one place a
    // new edit empties the redo stack -- and a push that turned out to be no edit is taken back with steps.drop()
    val redoHist = remember { mutableStateListOf<SurveyPrep.Prep>() }
    val steps = remember { UndoRedo(hist, redoHist) }
    // "N points re-centred" (v52 slice 4): said once, on the open that made older points 50 mm spots -- a Msg,
    // rendered with the open-time tx (say() keeps a String: M3a's rule)
    var note by remember { mutableStateOf(SurveyPrepFile.pointsNote(opened)?.invoke(tx)) }
    // a Msg, drawn in whatever language is on when the bar is drawn (design-marathi §2.4); the opened file's own
    // word (SurveyPrepFile.savedText) is a Msg too since port 61c slice M3b
    var savedMsg by remember { mutableStateOf<Msg>(SurveyPrepFile.savedText(opened)) }
    // ✓ SAVE SAVES AND STAYS (port 63 slice I1b, P2): what the last press saved, and where its pictures are -- the bar
    // says the save's own words until the next change (SaveStay.bar), and an older press's late answer is ignored
    // ... and whether the capture is FILED (port 63 P2N): a NEW capture opens not filed, and its first ✓ Save files it
    var saveMem by remember { mutableStateOf(SaveStay.opened(filed)) }
    var dirty by remember { mutableIntStateOf(0) }
    // WHAT THE OPEN REVISION CHANGED SINCE R<n> (RoomFreeze.diff), worked out again after each saved change: + / ~ on
    // the photo, and the list in the room's sheet. Nothing while the room was never frozen or is frozen now.
    val openChanges: RoomFreeze.Changes? = remember(dirty, baseSnap, prep) {
        baseSnap?.let { b -> runCatching { RoomFreeze.diff(b, RoomFreeze.snapshotOf(prep)) }.getOrNull() }
    }
    var armed by remember { mutableStateOf(false) }
    var armedDiscard by remember { mutableStateOf(false) }
    // ⋮ (v52 slice 6): the status, the laser sizes, the web lines, Start over and Discard
    var menuOpen by remember { mutableStateOf(false) }
    // THE PALETTE (v52 slice 7): the tool on in 2 · Mark -- Select, or a type's letter, STICKY until another is
    // picked or the one on is tapped again -- and whether the + strip is open
    // ... as it was last picked; `tool` is the one that is ON: Select wherever the phase has no palette (port 62 slice
    // L4; the prototype's spPre, index61c2.html 4210), so at Estimated and at Client approved nothing is placed or drawn
    var toolSet by remember { mutableStateOf(SurveyPrepPalette.SEL) }
    // THE WISH ARMED FROM THE + STRIP (DESIGN-imagemeter §35) and the type it was armed as: the next mark placed is
    // that type and carries the name (WishTypes.KEY); any other pick, or Select, puts it away
    var armedWish by remember { mutableStateOf<Pair<String, String>?>(null) }
    // a frozen room's Wish or Vendor view shows marks nothing may change: Select only (Layers.selectOnly)
    val tool = PhaseTools.toolFor(toolSet, quoteStage)
    var moreOpen by remember { mutableStateOf(false) }
    // THE TOOLBAR'S SECOND ROW (ToolBar.ROW2), opened by the toolbar's Tools cell and put away by it
    var rowOpen by remember { mutableStateOf(false) }
    // THE COLOUR SHEET (Amit, 13 Dec 2026: "Every mark of that type"): the mark type whose colour is being chosen,
    // set by the second row's Colour cell; null while the sheet is shut
    var colourOf by remember { mutableStateOf<SurveyPrep.MarkType?>(null) }
    // LINE AND TAPE (v52 slice 9): a Tape or a Line being pulled (the Draft changes as the finger moves; rev follows
    // it), and the corners of a Line area tapped so far, on [areaS]
    var mdrag by remember { mutableStateOf<SurveyMeas.Draft?>(null) }
    var area by remember { mutableStateOf<List<DoubleArray>?>(null) }
    var areaS by remember { mutableStateOf<String?>(null) }
    // END POINTS THAT MOVE (v52 slice 10, item 8): while a Line's or a tape's end is dragged, the guide it shows --
    // through the fixed end, on the axis it snapped onto (SurveyGuide.endGuide); null when no end is being dragged
    var endG by remember { mutableStateOf<SurveyGuide.Guide?>(null) }
    // THE PLANE GRID BUTTON (v52 slice 10, in the fit column): the grid on the face whether or not anything is drawn
    var grid by remember { mutableStateOf(false) }
    // THE PHOTO SWITCH (Amit, 13 Dec 2026; PhotoShow; DESIGN-imagemeter §30), under grid in the same column: the photo
    // shown, dimmed or hidden under the marks in 2 · Mark and the 360 -- held as the grid is, for every surface until
    // the screen closes; nothing of it is saved, and the saved pictures, the plan and S5 keep the photo
    var photo by remember { mutableStateOf(PhotoShow.START) }
    // A CHAIN BEING DRAWN (v52 slice 11): its points so far, changed in place as the finger taps and drags (rev follows
    // it); null when none. A tool, a face or a step changed ENDS it -- plotted with two points or more (flushChain);
    // ✕ on the chip, a clear or Start over drops it (sp.js kFlush, d.cancel)
    var kdraft by remember { mutableStateOf<SurveyChain.Draft?>(null) }
    /** No Tape or Line half drawn and no end being dragged: a drag let go of, the area's corners forgotten (a tool, a
     *  face or a step changed -- sp.js gClear, ct52 FX11), so no guide is left on; a chain being drawn dropped (a
     *  caller that should keep it -- a tool, face or step change -- ends it first with flushChain).
     *  Declared here, above every caller -- a local function is visible only below its declaration. */
    fun dropDrafts() { mdrag = null; area = null; areaS = null; endG = null; kdraft = null }
    val views = remember { mutableStateMapOf<String, SpCut>() }
    // a finger is on the photo (SpPhoto, from its first down to its last up): a wider cut waits for it to lift
    var photoBusy by remember { mutableStateOf(false) }
    val rects = remember { mutableStateMapOf<String, SpRect>() }
    // THE SNACKBAR (v52 slice 8, sp.js snack): five seconds, with UNDO -- or, for a refusal, without; a new one
    // replaces the old and restarts the five seconds (the sequence number is the timer's key)
    var snackText by remember { mutableStateOf<String?>(null) }
    var snackUndo by remember { mutableStateOf(true) }
    var snackSeq by remember { mutableIntStateOf(0) }
    // ⋮'s clears, armed by a first tap (SurveyPrepEdit.SURF / ROOM), done by a second within 4 s
    var armedClear by remember { mutableStateOf<String?>(null) }
    // SAY (sp.js say): a note lasts 2.6 s from the LAST time it was said -- the same words said again restart the
    // timer (the sequence number is its key, as the snackbar's), so a second refusal is never cut short
    var noteSeq by remember { mutableIntStateOf(0) }
    // A NOTE THAT STAYS UNTIL THE NEXT TOUCH (Landing.Route.Refused.stays; DESIGN-imagemeter §4.4): a reading thrown
    // away is said for as long as it takes him to look down -- every other note goes after 2.6 s
    var noteStays by remember { mutableStateOf(false) }
    fun say(t: String) { note = t; noteStays = false; noteSeq++ }
    fun sayStay(t: String) { note = t; noteStays = true; noteSeq++ }
    // MCFT HAS WORKED ON THIS ROOM (a public copy; DESIGN-public-signin.md §26): said as it opens, not first when a Save
    // of it could change nothing at S5
    LaunchedEffect(Unit) {
        if (BuildConfig.PUBLIC_SIGNIN && withContext(Dispatchers.IO) { PublicRooms.read(context, id)?.held == true }) sayStay(tx.app_note_public_mcft)
    }
    /** The next touch -- on the photo, the 360 or a tool -- takes a note that stayed. */
    fun touched() { if (noteStays) { noteStays = false; note = null } }
    LaunchedEffect(noteSeq) { if (note != null && !noteStays) { delay(SurveyPrepEdit.SAY_MS); note = null } }
    LaunchedEffect(ringSeq) { if (ring != null) { delay(Landing.RING_MS); ring = null; rev++ } }
    LaunchedEffect(armed) { if (armed) { delay(SurveyPrepEdit.ARM_MS); armed = false } }
    LaunchedEffect(armedDiscard) { if (armedDiscard) { delay(SurveyPrepEdit.ARM_MS); armedDiscard = false } }
    LaunchedEffect(armedClear) { if (armedClear != null) { delay(SurveyPrepEdit.ARM_MS); armedClear = null } }
    LaunchedEffect(snackSeq) { if (snackSeq > 0) { delay(SurveyPrepEdit.SNACK_MS); snackText = null } }
    // hist's size when the snackbar was shown: its UNDO undoes only while nothing has been done since (with
    // snapshot() hiding the snackbar, as sp.js does, this is belt and braces)
    var snackHist by remember { mutableIntStateOf(-1) }
    fun snack(text: String, undo: Boolean = true) { snackText = text; snackUndo = undo; snackSeq++; snackHist = hist.size }
    fun hideSnack() { snackText = null }
    /** A locked mark's move, resize or delete refused: the no-UNDO snackbar, and no undo entry (sp.js refuse). */
    fun refuse(code: String) { snack(SurveyPrepEdit.refusal(tx, code), undo = false) }

    // ---- the size sheet (v51): L, W, H boxes, Cancel / Apply
    var lwhOpen by remember { mutableStateOf(false) }
    val lwhText = remember { mutableStateListOf(TextFieldValue(""), TextFieldValue(""), TextFieldValue("")) }
    var lwhBad by remember { mutableStateOf(emptyList<Int>()) }
    // THE BOX THE LASER FILLS (Amit, 13 Dec 2026; RoomLaser; DESIGN-imagemeter §30): L as the sheet opens, the next
    // after each reading, null once H is read (the ring rests); a box tapped takes it. Ringed in gold only while the D2
    // is ready
    var lwhAt by remember { mutableStateOf<Int?>(null) }

    // ONE FRAME AND ONE SIZE (v52 slice 12): every face is squared, sized, listed, saved and uploaded through
    // SurveyPrep.frameOf / sizeOf -- from its reference rectangle when that is on, else its edges and the laser -- so a
    // mark is never placed in one frame and written in another. Nothing here squares a face any other way.
    fun ab(s: String) = SurveyPrep.sizeOf(s, prep, roomSize[0], roomSize[1], roomSize[2])
    fun frameOf(s: String) = SurveyPrep.frameOf(s, prep, roomSize[0], roomSize[1], roomSize[2])
    fun keyOf(s: String): String? = frameOf(s)?.key()
    /** The face [s]'s four lines are set -- placed by hand and closing (P1): the face opens on 2 · Mark. */
    fun linesSetOf(s: String): Boolean = PhaseTools.linesSet(prep, s, roomSize[0], roomSize[1], roomSize[2])

    // ---- THE PHASE (port 62 slice L4; the prototype's P54.spPre, index61c2.html 4204-4224). The project has ONE phase,
    // its S5 quote stage, and survey prep shows only that phase's tools -- hidden, never greyed. THE STEPS ARE THREE
    // (port 63 slice I1): 1 · Lines, 2 · Mark, 3 · 360, and 2 · Mark is in every phase -- what a phase takes away is what
    // can be DONE in it. The step it is on is the one last set, and 2 · Mark on a face whose four lines do not close
    // falls to 1 · Lines (PhaseTools.routeMode). Read on every recomposition, so a sync that moves the stage while the
    // screen is open takes the tool with it, as the prototype's render does.
    val mode = PhaseTools.routeMode(modeSet, quoteStage) { StepRoute.isFace(tab) && frameOf(tab) != null }
    /** Where Pick's events happen now: the room, the phase, the open step and a face's size. */
    // under LAYERS a layer view shows its own marks only, so a tap picks only what is drawn (Layers.shown shares the
    // items with prep: what Pick moves is moved in the room itself)
    fun scene() = Pick.Scene(seen(), quoteStage, mode) { s -> ab(s) }
    // the band: which phase this is, and with it why a tool is not there
    val band = PhaseTools.band(tx, quoteStage, projectLine)
    // "AS …" WHILE THE STAGE IS UNREAD (the prototype's asMem, 2853-2858): what this capture's chip was last cycled to.
    // Every stage that is read fixes what a mark is placed as, and PhaseTools.asFor reads this only when none is.
    var asPicked by remember { mutableStateOf(store.placeAs(id)) }
    // the armed wish type's name, while the type it is placed as is the tool on -- in every layer since mark types go by
    // trade (DESIGN-imagemeter §37): the layer, not the tile, decides whether the mark carries the name (WishTypes.stampName)
    val wishOn = armedWish?.takeIf { it.second == tool }?.first
    fun cycleAs() {
        val next = PhaseTools.nextAs(quoteStage, asPicked) ?: return
        asPicked = next; store.setPlaceAs(id, next); rev++
    }
    /** An act the phase does not allow on an item (the prototype's spRefuse): said for 2.6 s, nothing changed, no undo
     *  entry. Its control is hidden, so this is only ever reached by a drag, or by a press already on its way. */
    fun phaseRefuse(text: String?) { if (text != null) say(text) }

    // Saved a moment after each change, then read back: the tick is only shown when what is on disk matches.
    val unsaved = remember { booleanArrayOf(false) }
    fun changed() {
        // A CHANGED WISH LOSES ITS VENDOR ANSWER (Amit, 6 Dec 2026; Layers.afterChange): its place, size, type or
        // figures moved since it was last seen. Never while the room is frozen -- nothing of a wish changes then, and
        // the memory is only set to the room as it is. The answers lost are drawn struck until the next Freeze.
        if (Features.LAYERS) {
            if (roomFreeze.frozen) Layers.seed(prep, layerSigs)
            else {
                val before = Layers.answeredIds(prep)
                val cl = Layers.afterChange(prep, layerSigs)
                // a wish that lost its answer and is still a wish (one moved out of the list is no wish to strike)
                val lost = (before - Layers.answeredIds(prep)).filter { Layers.entry(prep, it)?.layer == Layers.WISH }
                if (lost.isNotEmpty()) lostIds = lostIds + lost
                if (cl.isNotEmpty()) say(tx.layer_ans_cleared_x(cl.joinToString(", ")))
            }
        }
        dirty++; rev++; unsaved[0] = true
    }
    LaunchedEffect(dirty) {
        if (dirty == 0) return@LaunchedEffect
        savedMsg = { _: Tx -> "…" } // text:value glyph
        delay(800)
        val ok = store.save(id, prep, roomSize[0], roomSize[1], roomSize[2])
        if (ok) unsaved[0] = false
        val at = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ROOT))
        savedMsg = if (ok) { tx: Tx -> tx.sp_msg_saved + at } else { tx: Tx -> tx.sp_msg_not_saved_did_not }
    }
    // A prep opened for the first time is written at once, so the laser sizes it squares to are kept
    // with it even if nothing is changed (a kept capture reopens on exactly these). So is a prep read
    // in part whose original is SAFELY ASIDE, so the live file heals and the next open is Restored
    // rather than another copy aside. Never one that could not be read, nor a salvaged one whose copy
    // failed (SurveyPrepFile.saveOnOpen; the store refuses those saves anyway). And a prep whose older
    // points were just made spots (v52 slice 4): written once, so the next open finds nothing to convert;
    // for a room already sent to the web the upload is queued again, and its readings sync sends each
    // converted reading as a delete of the edge key and a set of the centre key, each on the `at` this
    // phone last saw (ReadingsSync.push) -- held by WorkManager until there is a network.
    LaunchedEffect(Unit) {
        if (SurveyPrepFile.saveOnOpen(opened)) {
            val ok = store.save(id, prep, roomSize[0], roomSize[1], roomSize[2])
            if (ok && SurveyPrepFile.convertedOf(opened) && AsIsUpload.status(context, id) != null) AsIsUpload.enqueue(context, id, saved = false)
        }
    }
    // Closing the screen inside that moment must not lose the last change.
    DisposableEffect(Unit) { onDispose { if (unsaved[0]) store.save(id, prep, roomSize[0], roomSize[1], roomSize[2]) } }

    // ---- the as-is upload to MCFT Interior Estimate's web half: queued on Save, its state read back here
    var webState by remember { mutableStateOf(AsIsUpload.status(context, id)) }
    // the public copy's own line of the room (PublicRooms.line), or null
    val roomRow = remember(webState?.state) { if (BuildConfig.PUBLIC_SIGNIN) CaptureStore(context).all().filter { it.deviceId == id } else emptyList() }
    val roomLine = roomLines(roomRow)[id]?.takeIf { it.first.isNotEmpty() }
    // S5's words for a re-file by work it refused (WorkRefile; FW2 review), read beside the state, or null
    var refileRefused by remember { mutableStateOf(AsIsUpload.refileRefused(context, id)) }
    // the pull's line and its colour KIND (Readings.NoteKind, port 61c slice M3b): the colour reads the kind
    var readingsMsg by remember { mutableStateOf<Pair<com.malletcrafts.interiorestimate.pano.Readings.NoteKind, Msg>?>(null) }
    // A pull of the web's readings is asked for by bumping this: on open, on resume, and when an upload lands.
    var pullTick by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        var wasDone = webState?.ok == true
        while (true) {
            webState = withContext(Dispatchers.IO) { AsIsUpload.status(context, id) }
            refileRefused = withContext(Dispatchers.IO) { AsIsUpload.refileRefused(context, id) }
            val isDone = webState?.ok == true
            if (isDone && !wasDone) pullTick++
            wasDone = isDone
            // THE ROOM'S FREEZE AS KEPT (LayerSync): a capture filed since the screen opened is found, and a freeze the
            // upload's 409 brought back (LayerSync.keepRefused) is shown without waiting for the next read
            if (Features.LAYERS) {
                if (layerWhere == null) layerWhere = withContext(Dispatchers.IO) { LayerSync.where(context, id) }
                // THIS capture's own locked edit refused (the behaviour review of 7 Dec 2026, finding 2): said once, plainly,
                // when it is seen -- nothing of this photo reaches S5 until S5's frozen marks are taken back
                val fb = withContext(Dispatchers.IO) { AsIsUpload.frozenRefusal(context, id) }
                if (fb != frozenBlock) {
                    frozenBlock = fb
                    if (fb == RoomFreeze.Refusal.What.CHANGED.name) say(tx.layer_take_blocks)
                }
                layerWhere?.let { w ->
                    val f = withContext(Dispatchers.IO) { LayerSync.cached(context, w) }
                    if (f.toMap() != roomFreeze.toMap()) roomFreeze = f
                    val e = withContext(Dispatchers.IO) { LayerSync.estimate(context, w.project) }
                    if (e != projectE) projectE = e
                }
            }
            delay(3000)
        }
    }
    // THE ROOM'S REVISIONS READ FROM S5 (LayerSync.read) whenever the readings are pulled -- on open, on resume, when an
    // upload lands. Not signed in, offline or refused: the freeze kept is shown and nothing is said; the room sheet
    // says it when it is opened. A room open again after R<n> reads R<n>'s marks, what the open revision is set against.
    LaunchedEffect(pullTick) {
        if (!Features.LAYERS || pullTick == 0) return@LaunchedEffect
        val w = layerWhere ?: withContext(Dispatchers.IO) { LayerSync.where(context, id) }?.also { layerWhere = it } ?: return@LaunchedEffect
        val got = withContext(Dispatchers.IO) { LayerSync.read(context, w) }.revisions ?: return@LaunchedEffect
        roomFreeze = got.freeze; revisionsRead = got
        projectE = withContext(Dispatchers.IO) { LayerSync.estimate(context, w.project) }
        baseSnap = if (got.freeze.ever && !got.freeze.frozen)
            withContext(Dispatchers.IO) { LayerSync.snapshot(context, w, got.freeze.revision) }.value
        else null
    }
    // THE ROOM FROZEN OR OPENED AGAIN: the undo steps go (a step taken on the other side would undo across the lock),
    // the snackbar's UNDO with them, and the wishes' memory is set to the room as it is now; the struck answers start
    // again from the new revision
    var frozenSeen by remember { mutableStateOf(roomFreeze.frozen) }
    LaunchedEffect(roomFreeze.frozen) {
        if (!Features.LAYERS || roomFreeze.frozen == frozenSeen) return@LaunchedEffect
        frozenSeen = roomFreeze.frozen
        hist.clear(); redoHist.clear(); hideSnack()
        Layers.seed(prep, layerSigs)
        lostIds = emptySet()
        if (roomFreeze.frozen) baseSnap = null
        pullTick++
        rev++
    }
    val prepLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(prepLifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) pullTick++
        }
        prepLifecycle.addObserver(obs)
        onDispose { prepLifecycle.removeObserver(obs) }
    }

    // A NEW UNDO STEP HIDES THE SNACKBAR (sp.js snapshot: hideSnack() first), so its UNDO can never undo a later,
    // different change than the one it names; deleteMark, lockAllOf and clearTap show theirs after it
    fun snapshot() { hideSnack(); steps.push(prep.copy()) }
    // THE D2 INTO A REFERENCE BOX (v52 slice 12): the face and the box ("w" / "h") its D2 button armed and when; the next
    // reading sets that reference's W or H -- never prep.actual, never a reading key -- with an undo step, as a typed
    // figure. Where a reading goes is decided when it ARRIVES (SurveyRef.route, tested): a box left before its reading
    // came sets the reading aside, so it can never land as a mark's reading
    var refShot by remember { mutableStateOf<SurveyRef.Shot?>(null) }
    /**
     * A LONG PRESS ON A MARK THE FINGER'S DRIFT HAD ALREADY MOVED (v52 slice 8 review): the press's own undo step is
     * taken back off and its geometry put back, so its panel opens on the mark where it was -- nothing moved, nothing
     * snapped, no undo entry, nothing to save (sp.js never opened its menu on a grab that moved). Readings are kept.
     */
    fun revertPress() {
        val old = steps.drop() ?: return
        val back = SurveyPrep.Prep(old.surfaces, mutableMapOf(), old.extra, old.extraSurfaces)
        for ((k, v) in prep.actual) if (back.ownerOf(k) != null) back.actual[k] = v
        SurveyPrepEdit.keepSeq(prep, back)
        prep = back
        // SAVED AGAIN (v52 slice 10 review): the 800 ms save may have written the half-dragged geometry while the press
        // was still down; the reverted prep is marked unsaved so it is written back (one write, no undo entry)
        changed()
    }

    // ---- THE DISTO D2 (port 63 slice I1; DESIGN-imagemeter §4). ON THIS SCREEN'S 2 · MARK ONLY FIRE FIRES IT (aimDo,
    // below; §28): the meter's own button, or FIRE on the photo, takes the reading, which lands on the GOLD figure
    // (Landing) -- the chip and the toolbar never fire. The link is started by itself when a
    // figure turns gold and when survey prep opens at Survey, and the chip in the top bar shows it -- every rule of
    // when it starts, when it asks for the permission and when it speaks is LaserChip in :pano.
    val disto = remember { DistoClient(context) }
    var distoState by remember { mutableStateOf(DistoClient.State.OFF) }
    // where AIM and FIRE are (AimFire.State; aimDo, below, is the one place that moves it). Declared here because the
    // screen's leaving reads it: LEFT WITH AIM LIT, THE BEAM IS PUT OUT BEFORE THE LINK IS LET GO (DESIGN-imagemeter
    // §28) -- the one laser command that does not leave through aimDo. `aim` is the state holder itself, read when
    // onDispose runs, not a value caught when the effect was made.
    var aim by remember { mutableStateOf(AimFire.State.IDLE) }
    DisposableEffect(Unit) { onDispose { disto.stop(beamOff = AimFire.beamOn(aim)) } }
    val blePerms = remember {
        if (android.os.Build.VERSION.SDK_INT >= 31) arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }
    /** The client's state as LaserChip names it: the two enums carry the same four names. */
    fun link(): LaserChip.Link = LaserChip.Link.valueOf(distoState.name)
    fun blePermitted(): Boolean = blePerms.all { perm ->
        androidx.core.content.ContextCompat.checkSelfPermission(context, perm) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    /** What LaserChip answered, done -- its memory kept, the link started, its line said. True: it asks for the
     *  Bluetooth permission, which is the caller's to launch (chipDo; the launcher is declared under this). */
    fun chipDid(step: LaserChip.Step): Boolean {
        laserMem = step.mem
        if (step.start) disto.start()
        step.say?.let { line -> say(line(tx)) }
        return step.askPermission
    }
    val askBle = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        chipDid(LaserChip.permission(laserMem, granted.values.all { it }, System.currentTimeMillis()))
    }
    fun chipDo(step: LaserChip.Step) { if (chipDid(step)) askBle.launch(blePerms) }
    // survey prep opens: the link is tried at once where readings are keyed, silently (LaserChip.opened)
    LaunchedEffect(Unit) { chipDo(LaserChip.opened(laserMem, link(), blePermitted(), quoteStage, System.currentTimeMillis())) }
    // ---- AIM AND FIRE (Amit, 4 Dec 2026; DESIGN-imagemeter §28; every rule is AimFire in :pano): the two buttons on
    // the photo. FIRE presses the meter's button from here -- the reading comes back through disto.onReading and lands
    // by Landing, the one landing path -- and AIM keeps the beam on. What the two buttons become on every event, and
    // what is sent to the meter, is AimFire.on; this does it. THE ONE PLACE 2 · MARK FIRES THE METER. While a FIRE's
    // reading is on its way (AimFire.State.FIRING) a tap on either button comes here and sends nothing.
    fun aimDo(e: AimFire.Event) {
        val step = AimFire.on(aim, e)
        aim = step.state
        when (step.send) {
            AimFire.Send.BEAM_ON -> disto.laser(true)
            AimFire.Send.BEAM_OFF -> disto.laser(false)
            AimFire.Send.MEASURE -> disto.measure()
            AimFire.Send.NONE -> Unit
        }
    }
    // ---- THE UNIT OF THE PHOTO'S FIGURES (Amit, 4 Dec 2026; PhotoUnit; DESIGN-imagemeter §28): mm, the number alone,
    // or plain inches to the nearest eighth. Remembered across app starts; it changes how a READ figure is written on
    // the photo and nothing else -- the record, the keypad, the saved pictures and what is sent stay mm.
    val unitPrefs = remember { context.getSharedPreferences("capture", android.content.Context.MODE_PRIVATE) }
    var inch by remember { mutableStateOf(unitPrefs.getBoolean(PhotoUnit.PREF_KEY, false)) }
    /** WHAT THE HAND FEELS (Landing.pulses): one tick for a reading that landed, a double buzz for one that fails the
     *  guard, a long one for a reading thrown away. The pattern is :pano's; playBuzz, below, plays it. */
    fun buzz(h: Landing.Haptic?) = playBuzz(scope, haptic, h)
    /** A READING IS WRITTEN: the laser's, or a figure typed on the keypad -- THE ONE PLACE THIS SCREEN ASSIGNS
     *  prep.actual. What follows it -- whether the gold moves, what is felt and said -- is Landing's, asked by the caller. */
    /** A HELD ITEM'S FIGURE IS NEVER WRITTEN (Layers.heldKey: a frozen room's wish or vendor mark, a wish in the Vendor
     *  view): said, nothing changed. Survey is never held. True: it may be written. */
    fun mayRead(code: String): Boolean {
        if (!Features.LAYERS) return true
        val h = Layers.heldKey(prep, code, quoteStage) ?: return true
        say(Layers.refuse(tx, code.substringBefore('.'), h))
        return false
    }
    fun reading(code: String, v: Double): Boolean {
        if (!mayRead(code)) return false
        prep.actual[code] = v; changed(); return true
    }
    /** The keypad's text NOW: the digits typed for the gold figure, else that reading as stored -- fresh
     *  (MeasurePad.start: the STORED reading or empty, never a figure nobody measured). */
    fun padNow(): MeasurePad.State =
        if (padKey != null && padKey == pick.gold) padText else MeasurePad.start(pick.gold?.let { g -> prep.actual[g] })
    /** What the keypad's display line calls the gold figure -- "FW1 width" (MeasurePad.name; DESIGN-imagemeter §34). */
    fun padName(): String = pick.gold?.let { g -> MeasurePad.name(tx, prep, g) { s -> ab(s) } }.orEmpty()
    /** A key of the keypad pressed: the digits are the gold figure's from here on. */
    fun padPress(key: MeasurePad.Key) {
        val code = pick.gold ?: return
        val now = padNow()
        padKey = code; padText = MeasurePad.press(now, key); rev++
    }
    /**
     * WHAT WAS TYPED IS WRITTEN, FOR THE READING IT WAS TYPED FOR -- through MmBox.commit alone (MeasurePad.commit), so
     * an untouched keypad writes nothing, the figure already stored writes nothing, and an emptied keypad over a stored
     * reading removes it: THE ONE PLACE THIS SCREEN REMOVES A READING. Called by whatever leaves the figure -- Next ▸,
     * ⌄, a tap on the photo (Pick.Pad.SHUT_STORE), ← and ✓ Save -- and, for every other way the gold changes, by the
     * effect below. Twice is once: the digits are forgotten as they are written. True: a figure was WRITTEN.
     */
    fun commitPad(): Boolean {
        val code = padKey ?: return false
        val typed = padText
        padKey = null
        if (prep.ownerOf(code) == null) return false
        val c = MeasurePad.commit(prep.actual[code], typed) ?: return false
        val v = c.value
        if (v != null) return reading(code, v)
        if (!mayRead(code)) return false
        prep.actual.remove(code); changed()
        return false
    }
    LaunchedEffect(pick.gold) { commitPad() }
    // THE VENDOR VIEW'S "No answer yet" LEADS TO THE ANSWER (16 Dec 2026, DESIGN-imagemeter §34): picking a wish there,
    // where nothing else of it can be changed, opens its ONE sheet at once while it has none -- laid out for the vendor:
    // its size and tie, the client's note, the answer (Layers.answerWaits; 18 Dec 2026, DESIGN-imagemeter §37)
    LaunchedEffect(pick.picked) {
        val id = pick.picked
        if (id != null && Layers.answerWaits(prep, id, quoteStage)) itemSheet = id
    }
    /** What an event does to the keypad (Pick.Pad): opened, shut with what was typed stored, or shut and dropped. */
    fun padDoes(pad: Pick.Pad) {
        when (pad) {
            Pick.Pad.KEEP -> Unit
            Pick.Pad.OPEN -> padOpen = true
            Pick.Pad.SHUT_STORE -> { commitPad(); padOpen = false }
            Pick.Pad.SHUT_DROP -> { padKey = null; padOpen = false }
        }
    }
    /** A figure TURNED gold (Pick.turnedGold): the moment of measuring -- the laser's link is started if it may be. */
    fun goldTurned(before: Pick.State) {
        if (Pick.turnedGold(before, pick)) chipDo(LaserChip.gold(laserMem, link(), blePermitted(), quoteStage, System.currentTimeMillis()))
    }
    /**
     * WHAT A Pick EVENT ANSWERED, DONE (port 63 slice I1; DESIGN-imagemeter §19.2): the keypad as the answer says --
     * AFTER Pick was asked, never before, or a tap on the gold plate would store half a figure -- then picked / held /
     * gold, the part last touched, and what the screen says: the refusal, the wall-finished note, or the check's
     * sentence when the plate that turned gold carries `!`. [face]: the face a wall-finished note names. An answer
     * that says "no change at all" (Pick.Out.stay) changes nothing here either. [body]: the event was a tap or a long
     * press on an item's BODY (NudgePad.onBody) -- the part last touched is the whole item again.
     * FINE MOVE FOLLOWS EVERY EVENT (NudgePad.afterEvent): a handle pressed while its pad is up is the part it nudges
     * now, and the pad goes the moment its item is no longer picked and held.
     */
    fun took(o: Pick.Out, face: String = tab, body: Boolean = false) {
        if (o.stay) return
        val before = pick
        // a tap on an EMPTY BOX turns it gold AND opens the keypad (Pick.figure; DESIGN-imagemeter §34): what was typed
        // for the figure that WAS gold is stored first, as a tap on any other figure stores it. A tap on the gold plate
        // itself changes no gold and stores nothing -- half a figure is never stored
        if (o.pad == Pick.Pad.OPEN && o.state.gold != before.gold) commitPad()
        padDoes(o.pad)
        pick = o.state
        part = NudgePad.touched(part, before, o, body)
        freeId = Quad.freed(freeId, pick.picked, part)
        pad = NudgePad.afterEvent(prep, pad, pick, quoteStage, o.nudge, body)
        // the keypad is the gold figure's: with nothing gold it is not asked for any more
        if (o.state.gold == null) padOpen = false
        if (o.byItself) walked++
        val fin = o.finished
        when (o.refused) {
            MeasureFlow.Refused.NOT_IN_ROOM -> say(MeasureText.notInRoom(tx))
            MeasureFlow.Refused.READ_ONLY -> PhaseTools.readingRefusal(tx, quoteStage)?.let { no -> say(no) }
            null -> if (fin != null) say(Pick.finishedText(tx, scene(), face, fin))
                    else if (Pick.turnedGold(before, o.state)) o.state.gold?.let { g -> MeasureFlow.guardText(tx, prep, g) { s -> ab(s) } }?.let { t -> say(t) }
        }
        goldTurned(before)
        rev++
    }
    /**
     * THE PICKED ITEM WAS MOVED OR RESHAPED UNDER THE PICK (the review of Q2, finding 2): what it asks may have changed
     * -- a corner dragged off its box asks its four sides where it asked `w` and `h`, `Rectangle` the other way, a mark
     * carried to the wall's edge or across its middle another of `l` / `r` -- so the gold is asked again (Pick.reshaped:
     * kept while its figure is still asked, else the item's first unread one). Asked when a drag ends, after a nudge
     * that moved something, and after the second row's `Rectangle`; it changes nothing at all for a move that left the asked
     * figures as they were (Pick.Out.stay).
     */
    fun reshaped() = took(Pick.reshaped(scene(), pick))
    /** WHAT FOLLOWS A READING THAT IS IN (Landing.After), DONE: the keypad, picked / held / gold, what the hand feels,
     *  the note, the plate that rings, and the pan if the gold moved by itself. */
    fun landed(a: Landing.After) {
        val before = pick
        padDoes(a.pad)
        pick = a.state
        // a reading that landed dropped the hold (Pick rows 18, 19): nothing is being touched, and a Fine move ends as
        // ✓ ends it -- every nudge is already written (NudgePad.after; DESIGN-imagemeter §4.3, 6)
        part = NudgePad.BODY
        freeId = Quad.freed(freeId, pick.picked, part)
        pad = NudgePad.after(prep, pad, pick, quoteStage)
        if (a.state.gold == null) padOpen = false
        buzz(a.haptic)
        a.note?.let { line -> say(line(tx)) }
        a.ring?.let { r -> ring = r; ringSeq++ }
        if (a.byItself) walked++
        goldTurned(before)
        rev++
    }
    /** The panel, the + strip or the colour sheet is open, or a finger is on the photo: a reading that lands now is
     *  written, and the gold WAITS for the release (Pick row 20) -- under the colour sheet too, which names the picked
     *  mark's type and must not have the gold move on beneath it, and under the room export's sheet, which covers the
     *  photo. Fine move's pad holds nothing back: it is no sheet (NudgePad.after). */
    fun sheetOrFinger(): Boolean = photoBusy || panel != null || moreOpen || itemSheet != null || roomSheet || colourOf != null || expOpen || missingOpen
    /** The sheet closed, or the finger lifted: a reading that landed meanwhile moves the gold on now (Landing.released). */
    fun released() {
        val code = waiting ?: return
        if (sheetOrFinger()) return
        waiting = null
        landed(Landing.released(scene(), pick, code))
    }
    /** A finger came down on the photo or the 360 with the + strip open: the strip closes and that touch is spent on
     *  closing it -- the gesture asks this at its press and, on true, does nothing else until every finger is up (no
     *  place, no pick, no move, no pan, no zoom). The strip draws nothing over the photo to catch the touch itself. */
    fun stripTouch(): Boolean {
        if (!moreOpen) return false
        touched(); moreOpen = false
        return true
    }
    fun undo() {
        val old = steps.undo(prep.copy()) ?: return
        // Readings are not geometry: the ones taken since stay, and a reading a delete took away comes back with its
        // owner -- a mark, a Line's or an area's (v52 slice 9), a chain's FK1.1 … FK1.t (slice 11); and a code handed
        // out since is not handed out again: the web may hold readings under it (v52 slice 8). SurveyPrepEdit.undoTo, tested
        val back = SurveyPrepEdit.undoTo(prep, old)
        hideSnack()
        // the readings are not undone: a wish that comes back with figures other than the ones its answer was given to
        // loses that answer (Layers.reconcile), and the memory is set to the room as it comes back
        if (Features.LAYERS && !roomFreeze.frozen) Layers.reconcile(back, old, layerSigs).let { cl ->
            if (cl.isNotEmpty()) say(tx.layer_ans_cleared_x(cl.joinToString(", ")))
        }
        prep = back; lineSel = null
        // ↶ (Pick row 23): the gold is kept while its owner is still there, and its owner is then the picked item; else
        // nothing is picked. Never held. What was typed for a reading let go here is written (Pick.Pad.SHUT_STORE).
        took(Pick.undone(scene(), pick))
        // a reference box's D2 still out is LEFT (slice 12 review): its reading is set aside, never a mark's, and a
        // reference undone away never takes one (SurveyRef.route)
        refShot = SurveyRef.leave(refShot)
        changed()
    }
    /** ↷, THE MIRROR OF ↶ (Amit, 1 Dec 2026: "easy undo / redo"): the step ↶ took back is put forward again -- its
     *  geometry, with the readings of now kept exactly as ↶ keeps them (SurveyPrepEdit.undoTo) -- and what stood is one
     *  undo step again. The redo stack is emptied by any new edit (UndoRedo.push). */
    fun redo() {
        val next = steps.redo(prep.copy()) ?: return
        val fwd = SurveyPrepEdit.undoTo(prep, next)
        hideSnack()
        if (Features.LAYERS && !roomFreeze.frozen) Layers.reconcile(fwd, next, layerSigs).let { cl ->
            if (cl.isNotEmpty()) say(tx.layer_ans_cleared_x(cl.joinToString(", ")))
        }
        prep = fwd; lineSel = null
        took(Pick.undone(scene(), pick))
        refShot = SurveyRef.leave(refShot)
        changed()
    }
    /** A REFERENCE'S W OR H SET (v52 slice 12, sp.js setRefDim) -- typed into its box or read by its own D2 -- on face
     *  [s]: the reference's figure, rounded to the mm, never a reading; one undo step, none when nothing changed.
     *  Declared here, above the D2's reading handler that calls it. */
    fun setRefDimS(k: String, v: Double?, s: String) {
        snapshot()
        if (!SurveyRef.setDim(prep.surface(s), k, v)) { steps.drop(); return }
        changed()
    }
    // the laser's words rendered LIVE on the one keyed screen that says them (port 61c slice M6) -- and only when
    // LaserChip lets them be said: an attempt nobody asked for fails silently, the chip alone showing it
    // (a link that is no longer ready puts AIM out: AimFire.Event.LINK_LOST)
    disto.onState = { st, n ->
        distoState = st
        if (st != DistoClient.State.READY) aimDo(AimFire.Event.LINK_LOST)
        chipDid(LaserChip.state(laserMem, LaserChip.Link.valueOf(st.name), n))
    }
    // the METER refused a measurement (its own error code): he pressed its button, so it is always said
    disto.onRefused = { why -> aimDo(AimFire.Event.REFUSED); say(why(tx)) }
    // A READING ARRIVES (Landing; DESIGN-imagemeter §4.3, §4.4): into an armed reference box of 1 · Lines; onto the gold
    // figure; or thrown away -- said, felt, and its note kept until the next touch. Nothing is held back for a later tap.
    disto.onReading = onRead@{ r ->
        // the meter has fired -- its own button or FIRE: AIM is out, whatever becomes of the reading
        aimDo(AimFire.Event.READING)
        // "ROOM SIZE · MM" IS OPEN (Amit, 13 Dec 2026; RoomLaser; DESIGN-imagemeter §30): the reading goes to its ringed
        // box and the ring moves on -- NEVER to the photo behind it, whose gold figure neither takes it nor moves. Once
        // the ring rests the reading is thrown away (the long buzz). One outside the room sizes believed lands and is
        // outlined as wrong at once; nothing changes in the room until Apply.
        if (lwhOpen) {
            val i = lwhAt
            if (i != null) {
                val t = RoomLaser.text(r.mm)
                lwhText[i] = TextFieldValue(t, TextRange(0, t.length))
                lwhBad = if (RoomLaser.wrong(r.mm)) lwhBad - i + i else lwhBad - i
                lwhAt = RoomLaser.next(i)
            }
            buzz(RoomLaser.felt(i, ok = !RoomLaser.wrong(r.mm)))
            return@onRead
        }
        val route = Landing.route(refShot, scene(), pick, r.mm, System.currentTimeMillis())
        refShot = null
        when (route) {
            is Landing.Route.Ref -> setRefDimS(route.k, r.mm.toDouble(), route.s)
            is Landing.Route.Refused -> {
                buzz(route.haptic)
                if (route.stays) sayStay(route.text(tx)) else say(route.text(tx))
            }
            is Landing.Route.Gold -> if (reading(route.code, r.mm.toDouble())) {
                val after = Landing.after(scene(), pick, route.code, sheetOrFinger())
                if (after.waits) waiting = route.code
                landed(after)
            }
        }
    }

    // ---- site readings from the web (ReadingsSync): what changed there is taken, never an unsent edit here
    LaunchedEffect(pullTick) {
        if (pullTick == 0) return@LaunchedEffect
        val row = withContext(Dispatchers.IO) { CaptureStore(context).all().firstOrNull { it.deviceId == id } }
        // Off the main thread: a session past its renewal time is renewed first (S5Auth.fresh). THE PUBLIC COPY pulls
        // nothing: S5's public addresses give back whole rooms and no figures alone, so no request is made here (section 24).
        val auth: String? = if (BuildConfig.PUBLIC_SIGNIN) null else withContext(Dispatchers.IO) { S5Auth.fresh(context) }
        // THIS capture's readings, by its device id -- and by its ERP name while S5 still holds it under that
        // (port 61c slice AS1, ReadingsSync.fetch): never the room's, which could be another 360's
        val fetched: Result<Map<String, com.malletcrafts.interiorestimate.pano.Readings.Remote>>? =
            if (row == null || row.project.isBlank() || auth == null) null
            else withContext(Dispatchers.IO) { runCatching { ReadingsSync.fetch(auth, row.project, row.webRoom, row.deviceId, row.serverName) } }
        val remote = fetched?.getOrNull()
        // a conflict on a reading whose mark was deleted or cleared here is not put back as an orphan: the delete
        // stands and is sent again (Readings.orphans), so the upload is queued for it (v52 slice 8 review)
        val (applied, moved, orphans) = ReadingsSync.merge(context, id, prep.actual, remote) { k -> prep.ownerOf(k) != null }
        if (orphans.isNotEmpty() && AsIsUpload.status(context, id) != null) AsIsUpload.enqueue(context, id, saved = false)
        // AN EDGE READING THAT ARRIVED NOW (a web reading not seen before, or a conflict handing the server's
        // value back) is converted to the centre like the ones on opening -- or it would sit under l / s for
        // good, unasked by the checklist. normPoints converts only what still carries an edge key, so this is
        // nothing on every ordinary pull; when it does convert, the prep is written at once and the upload is
        // queued again so the delete of the edge key and the set of the centre key reach the web.
        val fix = SurveyPrep.normPoints(prep)
        if (fix.changed) {
            for (line in fix.log) android.util.Log.i("SurveyPrep", "$id: $line")
            prep = fix.prep
            val ok = store.save(id, prep, roomSize[0], roomSize[1], roomSize[2])
            if (ok && AsIsUpload.status(context, id) != null) AsIsUpload.enqueue(context, id, saved = false)
        }
        if (moved || fix.changed) changed()
        // readings came or went under the pick: what is gold must still be asked (Pick.settle)
        val kept = Pick.settle(scene(), pick)
        if (kept != pick) { pick = kept; freeId = Quad.freed(freeId, pick.picked, part); pad = NudgePad.after(prep, pad, pick, quoteStage); if (kept.gold == null) padOpen = false; rev++ }
        // what had to be said -- a conflict applied, an orphan re-deleted -- rendered in the language on when ⋮ opens
        // (Readings.conflictText / orphanText, port 61c slice M3b)
        val clean = applied.isEmpty() && orphans.isEmpty()
        val head: (Tx) -> String = { t ->
            if (clean) "" else listOfNotNull(
                applied.takeIf { it.isNotEmpty() }?.let { com.malletcrafts.interiorestimate.pano.Readings.conflictText(t, it) },
                com.malletcrafts.interiorestimate.pano.Readings.orphanText(t, orphans)).joinToString("; ") + " · " // text:value separators
        }
        val e = fetched?.exceptionOrNull()
        // a Msg (port 61c slice M3a), WITH ITS KIND (M3b, critic note 3): the colour reads the kind, never the text --
        // and OK only when the pull succeeded AND nothing had to be said, so a conflict-carrying pull stays amber
        // (the M3b critic's finding 4; today's behaviour exactly). The time is the pull's.
        val at = ReadingsSync.now()
        val kind = com.malletcrafts.interiorestimate.pano.Readings.noteKind(
            ok = fetched != null && e == null, notYet = e != null && ReadingsSync.notAvailable(e), clean = clean)
        readingsMsg = when {
            fetched == null -> if (clean) readingsMsg else kind to { tx: Tx -> head(tx).removeSuffix(" · ") }
            e == null -> kind to { tx: Tx -> head(tx) + tx.sp_readings_web + at }
            ReadingsSync.notAvailable(e!!) -> kind to { tx: Tx -> head(tx) + tx.sp_web_readings_not_yet }
            // the fetch's own words as they come, or common.failed when it had none (the card, 28 Oct 2026)
            else -> kind to { tx: Tx -> head(tx) + tx.sp_readings_web_x((e?.message ?: tx.common_failed).take(160)) }
        }
    }

    // ---- pictures: the six views once, and each surface squared whenever its lines change
    // EVERY VIEW IS CUT WITH A 30 % BORDER of the same projection (sp.js loadPano / cutView, v41), so a corner at or past
    // the edge of the 960 x 800 view is still in the picture; the coordinates do not move -- (0, 0) is still the view's
    // corner and the picture is drawn ox, oy up and left of it
    LaunchedEffect(Unit) {
        // (a single photo is ONE surface: only its own view is cut; DESIGN-imagemeter §35)
        for (s in if (single) listOf(tab) else listOf(tab) + SurveyPrep.SURFACES.filter { it != tab }) {
            val c = withContext(Dispatchers.Default) { SurveyPrep.cutView(previewPano, s, SurveyPrep.baseExt(s)) }
            val bmp = withContext(Dispatchers.Default) { FaceWriter.bitmapOf(c.img) }
            // a cut the wall's lines have already grown (below) is never put back to the border alone
            if (views[s] == null) views[s] = SpCut(bmp, c.ox, c.oy, c.ext)
        }
    }
    // A WALL'S VIEW REACHES ITS CORNERS (sp.js ensureCut, v43; Amit, 11 Oct 2026: "right side of wall is cropped. i cant
    // see both right side corners."): in 1 · Lines the wall on show is cut as wide as its lines need -- 15° beyond the
    // furthest of them, at least ±70°, at most ±84° (SurveyPrep.needExt) -- and cut again, wider, after a line is moved
    // or nudged towards the edge. Never during a drag (dirty moves only when a change is DONE: a drag let go, a nudge, an
    // undo), and never narrower than it was (SurveyPrep.growExt).
    // A cut that lands while a finger is on the photo WAITS for the finger to lift (sp.js 1527: ensureCut only when
    // !surfV.busy()), so a line held near the edge is never re-pictured, nor its fit moved, under the finger (review).
    // A burst of nudges makes ONE cut: the effect restarts on every change, waits 150 ms first, and a cut it no longer
    // wants stops at its next row (cutView's onRow) rather than running full width and being thrown away (review).
    val cutHere = views[tab]
    LaunchedEffect(tab, mode, dirty, cutHere != null) {
        if (mode != StepRoute.LINES || !StepRoute.isFace(tab) || SurveyPrep.isPlan(tab)) return@LaunchedEffect
        // a single photo is flat: there is no angle to reach further into, so its one cut stands (DESIGN-imagemeter §35)
        if (!turns) return@LaunchedEffect
        val s = tab
        delay(150)
        val have = views[s] ?: return@LaunchedEffect
        val need = SurveyPrep.needExt(s, prep.surface(s).lines, frameOf(s)?.q)
        val grow = SurveyPrep.growExt(have.ext, need) ?: return@LaunchedEffect
        val c = withContext(Dispatchers.Default) { val cutting = this; SurveyPrep.cutView(previewPano, s, grow) { cutting.ensureActive() } }
        val bmp = withContext(Dispatchers.Default) { FaceWriter.bitmapOf(c.img) }
        snapshotFlow { photoBusy }.first { !it }
        val now = views[s]
        // a wider one made meanwhile is kept: a cut never shrinks
        if (now == null || SurveyPrep.growExt(now.ext, c.ext) != null) views[s] = SpCut(bmp, c.ox, c.oy, c.ext)
    }
    val need = when {
        !StepRoute.isFace(tab) -> emptyList()   // the Plan tab draws from the marks, not from a squared photo
        mode == StepRoute.MARK -> listOf(tab)
        else -> emptyList()
    }
    val wanted = need.mapNotNull { s -> keyOf(s)?.let { s to it } }
    LaunchedEffect(wanted.joinToString("#") { it.first + "=" + it.second }) {
        for ((s, k) in wanted) {
            if (rects[s]?.key == k) continue
            val f = frameOf(s) ?: continue
            val sq = SurveyPrep.Square.screen(f.a, f.b)
            // drawn as far as a wall can be cut, ±84° (sp.js rectify's lim, render's default), so a corner past the bare
            // view is in the squared face -- and in the saved elevations and the as-is upload, which square it the same way
            val bmp = withContext(Dispatchers.Default) { FaceWriter.bitmapOf(SurveyPrep.render(previewPano, s, f, sq)) }
            rects[s] = SpRect(k, sq, bmp)
        }
    }
    fun rectOf(s: String): SpRect? = rects[s]?.takeIf { it.key == keyOf(s) }

    // ---- selecting and editing
    // WHAT A TAP, A PLACEMENT, A READING OR `▸` PICKS, HOLDS AND TURNS GOLD is Pick everywhere below (port 63 slice I1):
    // each handler asks the one function of its event and hands the answer to took().
    /** The room changed under the pick -- a clear, Start over, a sheet's Done, the stage moved: picked, held and gold as
     *  the room and the phase still allow them (Pick.settle). */
    fun settled() {
        val kept = Pick.settle(scene(), pick)
        if (kept != pick) { pick = kept; part = NudgePad.BODY; freeId = Quad.freed(freeId, pick.picked, part); pad = NudgePad.after(prep, pad, pick, quoteStage); if (kept.gold == null) padOpen = false; rev++ }
    }
    /**
     * THE 360's PRESS (its gestures stay as built, DESIGN-imagemeter §11): a thing pressed there is picked and held as
     * a tap on its body is (Pick.body; nothing is ever gold on the 360), and a tab it was grabbed by is the part last
     * touched (Pick.handle). A press that is no item's (the reference) is 1 · Lines' kind of selection.
     */
    fun grabbed360(g: SpSel) {
        val gid = g.id
        if (gid == null || prep.itemById(gid) == null) { lineSel = g; rev++; return }
        took(Pick.body(scene(), pick, gid), body = true)
        if (g.part != NudgePad.BODY) took(Pick.handle(pick, g.part))
    }
    // ---- THE PANEL THAT SLIDES UP (port 63 slice I2b; DESIGN-imagemeter §6; the prototype's L53 sheet, index61c2.html
    // 3012-3115, with the acts): open on one item, or null. It is MarkSheet.Panel in :pano, a value: every tap and
    // keystroke REPLACES it through MarkSheet's pure functions, and nothing reaches the prep until Done (panelDone) or
    // a shape step (MarkSheet.shapeStep); the acts are the toolbar's (barAct). Its state is declared with the screen's; its opening HERE, above the two placements, which
    // open a new Note's panel -- a local function is visible only below its declaration.
    /**
     * THE PANEL OPENS FOR THE ITEM [mid] -- by a tap on its code chip, when a long press on it lifts ([longPress]), for
     * a Note just placed ([fresh]: it opens on its note field, and knows how many undo steps the screen holds now, the
     * placement's the last), or on a move's Why box ([focusMove]). Every item has one: a mark, a Note, a Line, an area,
     * and a Tape and a chain, with the head and the acts. The reference rectangle is no item: nothing opens. It takes
     * no tap for its first 300 ms (MarkSheet.answers), counted from here.
     */
    fun openPanel(mid: String, focusMove: String? = null, fresh: Boolean = false, longPress: Boolean = false) {
        panel = MarkSheet.openPanel(prep, mid, SystemClock.uptimeMillis(), longPress, focusMove, fresh, hist.size)
    }
    /**
     * A LONG PRESS ON AN ITEM (Pick row 3): it is picked and HELD at once -- its handles are the sign that the press
     * took -- and ITS PANEL OPENS WHEN THE FINGER LIFTS (longLifted): the press is made over the photo, where the
     * half-open panel then stands. True: there is a panel to open at the lift. The reference rectangle is no item and
     * has none -- its padlock stands in 1 · Lines' own row -- so a long press on it is nothing more than the press was.
     */
    fun longPressed(mid: String): Boolean {
        armedClear = null
        if (prep.itemById(mid) == null) return false
        val o = Pick.longPress(scene(), pick, mid)
        took(o, body = true)
        return o.options
    }
    /** ... the finger lifted: the panel, for the item still picked (DESIGN-imagemeter §6, "when the finger LIFTS"). */
    fun longLifted(mid: String) { if (pick.picked == mid) openPanel(mid, longPress = true) }
    /** A mark just placed: A NOTE OPENS ITS PANEL at once, on its note field (L53.placed: `openSheet(e.id,{fresh:true})`). */
    fun notePlaced(e: SurveyPrep.Mark) { if (MarkLife.isNote(e)) openPanel(e.id, fresh = true) }
    /**
     * A TAP WITH A TYPE ON PLACES IT WHERE THE FINGER IS (v52 slice 7; Amit, 11 Oct 2026 20:35: "electric points
     * are spots . dont let them resize. have its da 50 mm." -- a spot centred where he taps): the type's default
     * size centred on ([mx], [my]) mm and kept inside the face (SurveyPrep.placeAt), the new mark picked and HELD, its
     * first unread figure gold at Survey (Pick.placed, row 14), one undo step. Off the face it says "Tap inside the
     * front wall to place it" and places nothing. THE TOOL PLACES ONE ITEM AND GOES OFF (port 63 slice I1;
     * SurveyPrepPalette.afterPlaced): he measures where he places, and a tool left on would place another under the
     * next tap. [t] is the type that was on when the finger went DOWN (the photo's press captures it).
     */
    fun placeMark(t: String, mx: Double, my: Double): SurveyPrep.Mark? {
        val s = tab; val a = ab(s)
        if (mode != StepRoute.MARK || SurveyPrep.types(s).none { it.letter == t }) return null
        if (!SurveyPrep.onFace(a[0], a[1], mx, my)) { say(SurveyPrep.placeMiss(tx, s)); return null }
        // BORN WHAT THE PHASE PLACES (port 62 slice L4; the prototype's L53.placed, index61c2.html 2959): a Client wish in
        // the Wish list stage, Vendor added at Vendor review and Revisions, a v52 mark at Survey -- and NOTHING, with no
        // undo step, where the phase has no palette. PhaseTools.place decides, stamps and takes the one undo step.
        // OF THE KIND THE TOOL REMEMBERS for this type on this kind of surface (port 62 slice L6; T53.newFields): its
        // first until one is picked on the chip or in a Mark sheet. A WISH TYPE -- armed from its own tile, or today's
        // type placed as a wish or a suggestion (PlusBar.wishFor: a Window is a "New window"; DESIGN-imagemeter §37) --
        // is its own kind (WishTypes.subOn), and a wish or a suggestion carries its name.
        val wish = PlusBar.wishFor(wishOn, t, s, Layers.sized(Layers.joinsAt(quoteStage, asPicked)))
        val placed = PhaseTools.place(prep, s, t, mx, my, a[0], a[1], java.util.UUID.randomUUID().toString().take(8),
            quoteStage, asPicked, java.time.Instant.now(), wish?.let { WishTypes.subOn(it, t, s) } ?: SurveyPrepPalette.subFor(spKinds, t, s)) { snapshot() } ?: return null
        val e = placed.mark
        WishTypes.stampName(e, wish); armedWish = null
        took(Pick.placed(scene(), e.id)); toolSet = SurveyPrepPalette.afterPlaced(tool)
        if (placed.amber) say(MarkLife.afterEstimate(tx))
        changed()
        notePlaced(e)
        return e
    }
    /**
     * A TAP ON THE 360 WITH A TYPE ON (v52 slice 17, sp.js addElAt): type [t], picked on the open tab's palette, placed on
     * the surface the finger is on, [s], centred on ([mx], [my]) mm and kept inside it (SurveyPrep.placeAt) -- but only
     * when [s] has a type of that NAME (Pano360.placeRefusal; item 11: "A Switch plate cannot go on the floor", said, and
     * nothing placed). The new mark picked, its first measurement active, the tab following it; one undo step.
     */
    fun place360(s: String, t: String, mx: Double, my: Double): SurveyPrep.Mark? {
        if (mode != StepRoute.PANO || !StepRoute.isFace(tab) || s !in SurveyPrep.SURFACES) return null
        // A WISH ARMED FROM THE + STRIP (DESIGN-imagemeter §35) comes in as its own type for the surface it lands on
        // (the caller maps it, WishTypes.typeOn) -- a Ceiling drop picked on a wall lands on the ceiling as one -- so
        // it is read against that surface alone; today's type placed as a wish or a suggestion is read against the open
        // tab, as any of today's types, and named as on 2 · Mark (PlusBar.wishFor; §37)
        val armed = wishOn?.takeIf { WishTypes.typeOn(it, s) == t }
        Pano360.placeRefusal(tx, if (armed != null) s else tab, s, t)?.let { say(it); return null }
        val wish = PlusBar.wishFor(armed, t, s, Layers.sized(Layers.joinsAt(quoteStage, asPicked)))
        val a = ab(s)
        // born what the phase places, or not placed at all, exactly as on 2 · Mark (PhaseTools.place; slice L4)
        // ... of the kind remembered for THE SURFACE IT LANDS ON, [s], never the open tab's (port 62 slice L6; the L5
        // review, finding 2): a Plumbing point picked on a wall and tapped onto the floor is the floor's kind
        val placed = PhaseTools.place(prep, s, t, mx, my, a[0], a[1], java.util.UUID.randomUUID().toString().take(8),
            quoteStage, asPicked, java.time.Instant.now(), wish?.let { WishTypes.subOn(it, t, s) } ?: SurveyPrepPalette.subFor(spKinds, t, s)) { snapshot() } ?: return null
        val e = placed.mark
        WishTypes.stampName(e, wish); armedWish = null
        tab = s; took(Pick.placed(scene(), e.id)); toolSet = SurveyPrepPalette.afterPlaced(tool)
        if (placed.amber) say(MarkLife.afterEstimate(tx))
        changed()
        notePlaced(e)
        return e
    }
    /**
     * A CHAIN ENDED (v52 slice 11, sp.js kFinish) -- a double tap, ✓ on the chip, or the tool, the face or the step
     * changed with two points or more: its points in order along its axis, plotted as FK1 … (the next K number, never
     * one handed out before), picked, its first segment the one being read; one ↶ step. Fewer than two different points:
     * nothing plotted, and it says why ("A chain needs two points or more").
     */
    fun finishChain(d: SurveyChain.Draft) {
        kdraft = null
        when (val f = SurveyChain.finish(d)) {
            is SurveyChain.Finish.Refused -> f.text?.let { say(it(tx)) }
            is SurveyChain.Finish.Done -> {
                snapshot()
                val c = prep.addChain(d.s, f.axis, f.nodes, f.snaps, java.util.UUID.randomUUID().toString().take(8))
                // JOINS THE LAYER A NEW ITEM JOINS (Layers.joinsAt; Survey on an old stage), before it is picked
                Layers.joinNew(prep, c.id, Layers.joinsAt(quoteStage, asPicked))
                took(Pick.placed(scene(), c.id)); toolSet = SurveyPrepPalette.afterPlaced(tool)
                changed()
            }
        }
        rev++
    }
    /** A tool, a face or a step changed with a chain half drawn (sp.js kFlush): two points or more, it is plotted;
     *  fewer, it goes. */
    fun flushChain() {
        val d = kdraft ?: return
        kdraft = null
        if (d.nodes.size >= 2) finishChain(d)
    }
    /** A tap (or the start of a drag) with Chain on, at [mm] on the open face: a point added -- the first starts a chain,
     *  the second fixes its axis, each after it sits on that axis -- snapped within [tol] mm (SurveyChain.press). The new
     *  point's index, or null when refused (a chain is being drawn on another face: said). */
    fun chainPress(mm: DoubleArray, tol: Double): Int? {
        val s = tab; val a = ab(s)
        return when (val r = SurveyChain.press(kdraft, s, mm, a[0], a[1], prep.surface(s).marks, tol)) {
            is SurveyChain.Press.Busy -> { say(SurveyChain.busyText(tx, r.s)); null }
            is SurveyChain.Press.Added -> { kdraft = r.draft; rev++; r.idx }
        }
    }
    /** The point just added follows the finger (its axis re-decided while it is the second). */
    fun chainMove(idx: Int, mm: DoubleArray, tol: Double) {
        val d = kdraft ?: return
        val a = ab(d.s)
        if (SurveyChain.move(d, idx, mm, a[0], a[1], prep.surface(d.s).marks, tol)) rev++
    }
    /** A second finger: the point this press added is taken back (the draft goes when it is empty). */
    fun chainCancel(idx: Int) {
        val d = kdraft ?: return
        if (SurveyChain.cancel(d, idx)) kdraft = null
        rev++
    }
    /** A tile of the + strip, the last-type cell or the chip's ✕: that tool on, or Select when it was already on. A WISH
     *  TYPE'S TILE (DESIGN-imagemeter §37) puts on the type it is placed as on this surface and arms its name for the next
     *  mark placed (PlusBar.pick, SurveyPrepPalette.next's rule). A Line area half tapped is let go (sp.js setTool:
     *  st.mdraft=null); a chain half drawn is ENDED first -- plotted with two points or more (kFlush). */
    fun pickTool(key: String) {
        touched(); flushChain()
        val (t, w) = PlusBar.pick(tab, key, tool, wishOn)
        toolSet = t; armedWish = w?.let { it to t }; moreOpen = false; dropDrafts()
        if (key != SurveyPrepPalette.SEL) note = null
        // what the + shows on its right half next: the tile picked last on this kind of surface (PlusBar.remember)
        PlusBar.remember(spLastTool, tab, key)
    }
    // THE STEP'S AND THE TOOL'S MOVE IS MADE FOR GOOD (spPre writes st.mode and st.tool, 4208-4210): once a step or a
    // tool has been moved on, the one last set is forgotten -- so a face whose lines did not close keeps 1 · Lines open
    // while its fourth line is dragged into place, and a stage moved back later does not bring a tool back by itself. A
    // chain half drawn is ended as any tool change ends it; the + strip shuts.
    LaunchedEffect(modeSet, toolSet, quoteStage, mode) {
        if (modeSet != mode) modeSet = mode
        if (toolSet != tool) { flushChain(); toolSet = tool; moreOpen = false; dropDrafts() }
        // PICKED, HELD AND GOLD FOLLOW THE PHASE AND THE STEP (Pick.settle): a stage that moves past Survey while the
        // screen is open leaves nothing gold -- no keypad, no chip -- and nothing held where the phase holds nothing
        settled()
    }
    /**
     * A NEW NOTE THAT WENT AGAIN with no words (port 62 slice L6; the prototype's removeFresh, index61c2.html 3068-3070):
     * MarkSheet has taken it off its surface. The placement's own undo step is taken back with it -- when it is still
     * the last one (MarkSheet.takesBackUndo) -- so an empty Note leaves no undo entry; it is no longer picked; and the
     * screen says "Empty note removed", with no UNDO.
     */
    fun noteRemoved(st: MarkSheet.State) {
        if (MarkSheet.takesBackUndo(st, hist.size)) steps.drop()
        took(Pick.deleted(pick, st.id))
        changed()
        snack(MarkSheet.emptyRemoved(tx), undo = false)
    }
    /**
     * DONE, in the panel's head (the prototype's apply, 3071-3088): MarkSheet.panelDone writes through MarkLife, Trades
     * and MarkTypes -- the kind, the trade, the note, then the move or the act -- and takes ONE undo step through the
     * snapshot handed to it, just before its first write (none for a new Note's panel: its placement took the step);
     * nothing changed closes the panel with no undo step at all, and a Tape's and a chain's has nothing to write. A move
     * the office is told of says "After the estimate — tell the office". The panel stays open while the move picked
     * still needs its why, and while a Note has no words -- which it then says in the panel itself (the photo's
     * snackbar is under it). A kind that was changed is remembered by the tool (slice L6); a new Note with no words
     * goes again (noteRemoved). What Done did, or null: no panel was open.
     */
    fun panelDone(): MarkSheet.Outcome? {
        val pn = panel ?: return null
        val done = MarkSheet.panelDone(prep, pn, quoteStage, java.time.Instant.now()) { snapshot() }
        val kept = done.state
        panel = if (kept == null) null
                else pn.copy(draft = kept, said = if (done.outcome == MarkSheet.Outcome.NEEDS_WORDS) MarkSheet.needsWords(tx) else null)
        done.kind?.let { k -> SurveyPrepPalette.rememberSub(spKinds, k.t, k.s, k.sub) }
        when (done.outcome) {
            MarkSheet.Outcome.DONE -> { changed(); settled(); if (done.amber) say(MarkLife.afterEstimate(tx)) }
            MarkSheet.Outcome.REMOVED -> pn.draft?.let { st -> noteRemoved(st) }
            MarkSheet.Outcome.NEEDS_WORDS, MarkSheet.Outcome.GONE, MarkSheet.Outcome.UNCHANGED, MarkSheet.Outcome.STAYS -> Unit
        }
        return done.outcome
    }
    /** THE DIMMED PHOTO, ◁ AND A SWIPE DOWN on the panel (the prototype's cancel, 3065-3067): it closes and what was
     *  typed is lost -- and a Note just placed, still with no words, goes again (MarkSheet.panelCancel removes it). */
    fun panelCancel() {
        val pn = panel ?: return
        panel = null
        if (MarkSheet.panelCancel(prep, pn)) pn.draft?.let { st -> noteRemoved(st) }
    }
    /** DELETE -- THE TOOLBAR'S CELL AFTER THE DIVIDER, AND NOTHING ELSE (Amit, 1 Dec 2026: "Delete in the bar"; the floating trash and
     *  the long-press menu are gone, and no row under the photo deletes): '<code> deleted' with
     *  UNDO, which brings the mark back with its readings; a LOCKED mark is refused, with no undo entry. A Tape, a
     *  Line or an area (v52 slice 9) the same: F-M1 takes F-M1.len with it, and the readings sync deletes it on the web. */
    fun deleteMark(mid: String) {
        // THE REFERENCE IS NEVER DELETED (v52 slice 12; Amit, 14 Oct 2026 06:45 IST: "can not be deleted"): every delete
        // path that reaches it answers so, with no UNDO and no undo entry (sp.js refNoDelete)
        if (SurveyRef.isId(mid)) { snack(SurveyRef.noDelete(tx), undo = false); return }
        val it0 = prep.itemById(mid) ?: return
        val code = it0.code
        // THE PHASE FIRST (port 62 slice L4; sp.js deleteMark's `!P54.spDelOk(e)`, before the lock and before Drop): an
        // item the phase holds read-only is not deleted, dropped or restored -- its control is hidden, and this says why
        if (!PhaseTools.delOk(prep, mid, quoteStage)) { phaseRefuse(PhaseTools.refuseText(tx, prep, mid, quoteStage)); return }
        if (it0.locked) { refuse(code); return }
        // A MARK PAST EXISTING IS NEVER DELETED (port 62 slice L2; the prototype's interceptDelete, index61c2.html
        // 2940-2946): its control reads Drop, or Restore on a Dropped mark (MarkLife.deleteLabel), and
        // MarkLife.deleteAct says what a tap does. RESTORE moves it back at once to what it was born -- one ↶ step,
        // "FW1 restored to Client wish" with UNDO -- or, where the stage offers no move, says why with no UNDO and
        // no undo entry. DROP needs its why, which is typed in the panel: it opens HERE, on Dropped (slice
        // L3; interceptDelete's `openSheet(id,{focusMove:'drop'})`), with no undo step of its own -- its Done takes
        // the one step. Nothing is ever deleted (SurveyPrep.Prep.deleteMark refuses too).
        // (The toolbar's Delete is grey on a mark past Existing (ToolBar.delete) -- Drop and Restore are its
        // STATE moves -- so neither branch is reached from the screen; they stand for a delete that arrives any other way.)
        // UNDER LAYERS NEITHER IS ASKED (Amit, 18 Dec 2026: "Any mark until Freeze"; DESIGN-imagemeter §37): STATE is gone
        // from the screen, a frozen room was refused above (PhaseTools.delOk), and any other mark is deleted, one ↶ step.
        val lifeMark = prep.markById(mid)?.second
        if (lifeMark != null && !Layers.isGate(quoteStage)) when (MarkLife.deleteAct(lifeMark)) {
            MarkLife.DeleteAct.PLAIN -> Unit
            MarkLife.DeleteAct.RESTORE -> {
                // THE PHASE'S GATE ANSWERS BEFORE ANY UNDO STEP (the L2 review, finding 4; interceptDelete asks
                // `stage===0` and says the gate's line BEFORE H.snapshot()): a snapshot taken first and popped again
                // would drop the OLDEST of 40 held steps on every refused tap. The gate's own line, no UNDO.
                val gate = PhaseTools.gate(quoteStage)
                if (gate != null) { snack(PhaseTools.gateText(tx, gate), undo = false); return }
                snapshot()
                val moved = MarkLife.restore(lifeMark, quoteStage, java.time.Instant.now())
                if (!moved.ok) { steps.drop(); snack(MarkLife.refusalText(tx, lifeMark, moved).orEmpty(), undo = false); return }
                snack(MarkLife.restoredText(tx, lifeMark)); changed()
                return
            }
            MarkLife.DeleteAct.DROP_SHEET -> { openPanel(mid, MarkLife.DROP); return }
        }
        // ONE ↶ STEP, AND THE SCREEN SAYS WHAT WENT (port 63 slice F1): the one one-tap delete -- the toolbar's Delete,
        // for an item on the photo or on the 360 -- comes through here, takes exactly this one
        // snapshot and answers "FD1 deleted" with UNDO, so a slip is seen and taken back at once.
        // NO STEP IS TAKEN AND THEN TAKEN BACK (the F1 review, finding 4; the note in RESTORE above): the model refuses
        // a LOCKED item and a mark PAST EXISTING and nothing else (DeleteGuardTest holds it to exactly those), and both
        // were answered above, each in its own words, before any step -- so the one call below always deletes. It is handed
        // the stage: under Layers the model deletes a mark an older build moved past Existing too (§37).
        snapshot(); prep.deleteMark(mid, quoteStage)
        // nothing is picked, held or gold when it was the picked one (Pick row 24); what was typed for it is dropped
        took(Pick.deleted(pick, mid))
        snack(SurveyPrepEdit.deleted(tx, code))
        changed()
    }
    /** Lock or unlock one item (the second row's Lock / Unlock; the reference's padlock in 1 · Lines): one undo step,
     *  nothing said (sp.js setLock). */
    fun toggleLock(mid: String) {
        // ... or the reference rectangle's padlock (v52 slice 12): one undo step, nothing said, as a mark's
        if (prep.itemById(mid) == null && SurveyRef.byId(prep, mid) == null) return
        // an item the phase holds read-only is neither locked nor unlocked (slice L4; sp.js setLock's `!P54.spEdit`) --
        // never the reference's padlock, which is not the phase's (PhaseTools.editable answers true for it)
        if (!PhaseTools.editable(prep, mid, quoteStage)) { phaseRefuse(PhaseTools.refuseText(tx, prep, mid, quoteStage)); return }
        // A MARK IN SCOPE STAYS LOCKED (port 62 slice L2; the prototype's setLock, index61c2.html 5053): its padlock
        // and the second row's Unlock answer "FW1 is in Scope — take it Out of scope in its sheet", with no UNDO and no
        // undo entry (SurveyPrepEdit.setLocked refuses the unlock as well; the second row says it first, ToolBar.refusal)
        val scopeNo = SurveyPrepEdit.unlockRefusal(tx, prep, mid)
        if (scopeNo != null) { snack(scopeNo, undo = false); return }
        snapshot(); SurveyPrepEdit.setLocked(prep, mid, null); changed()
        // Lock or Unlock (Pick row 17): picked, NOT held -- a locked item never is, an unlocked one not until it is tapped
        if (prep.itemById(mid) != null) took(Pick.locked(scene(), pick, mid))
    }
    /** 1 · Lines' padlock: the open face's four lines locked or unlocked, said for 2.6 s. */
    fun toggleLinesLock() {
        snapshot(); val v = SurveyPrepEdit.setLinesLocked(prep, tab, null)
        say(SurveyPrepEdit.linesSaid(tx, tab, v)); changed()
    }
    /**
     * 1 · LINES' SIZE FROM ROW (v52 slice 12, item 13; sp.js setRefMode): Reference ▭ ([on]) squares the open face from its
     * reference rectangle -- placed the first time at SurveyRef.refDefaultQuad -- and Edges · laser from its lines and the
     * laser; switching back and forth keeps the corners, the W × H and the eye. One undo step; none when nothing changes.
     */
    fun setRefMode(on: Boolean) {
        val s = tab
        if (s !in SurveyPrep.SURFACES) return
        snapshot()
        if (!SurveyRef.setMode(prep, s, on, roomSize[0], roomSize[1], roomSize[2])) { steps.drop(); return }
        if (!on && SurveyRef.isId(lineSel?.id)) lineSel = null
        refShot = SurveyRef.leave(refShot)
        changed()
    }
    /** The eye, "Show on faces" (sp.js setRefShown): one undo step, and it says what it did. */
    fun toggleRefShown() {
        val s = tab
        if (s !in SurveyPrep.SURFACES) return
        snapshot()
        val v = SurveyRef.setShown(prep.surface(s), null)
        if (v == null) { steps.drop(); return }
        say(SurveyRef.shownOnRoute(tx, s, v)); changed()
    }
    /** A reference box's own D2 (sp.js data-reffire): the next reading is that box's -- its W or H, never a reading.
     *  THESE TWO BUTTONS OF 1 · LINES STILL FIRE THE METER until slice I4 (DESIGN-imagemeter §4.1) -- 2 · Mark's own
     *  FIRE is aimDo (§28): linked, it measures; not linked,
     *  the link is asked for exactly as a tap on the laser chip asks (LaserChip.tap), and that attempt speaks. */
    fun fireRef(k: String) {
        val s = tab
        if (s !in SurveyPrep.SURFACES || SurveyRef.of(prep.surface(s))?.q == null) return
        refShot = SurveyRef.arm(s, k, System.currentTimeMillis()); rev++
        if (distoState == DistoClient.State.READY) disto.measure()
        else chipDo(LaserChip.tap(laserMem, link(), blePermitted(), System.currentTimeMillis()))
    }
    /** Lock all / Unlock all of type [t] on [s] -- or, with [kind], every tape or every Line mark (v52 slice 9): "Locked
     *  N items · front wall" with UNDO; no change, no undo entry. */
    fun lockAllOf(s: String, t: String?, on: Boolean, kind: String? = null) {
        // LOCK ALL IS A SURVEY TOOL (slice L4; sp.js lockAll's `!P54.spBulk()`): outside Survey -- where the second row
        // still draws it on a mark the phase lets be edited, as the prototype's menu does, and refuses it in one line
        // (ToolBar.refusal) -- it says so and locks nothing
        if (!PhaseTools.bulk(quoteStage)) { phaseRefuse(PhaseTools.refuseBulk(tx, quoteStage)); return }
        snapshot()
        val n = SurveyPrepEdit.lockAll(prep, s, t, on, kind)
        // UNLOCK ALL SKIPS SCOPE MARKS (port 62 slice L2; the prototype's lockAll, index61c2.html 5055-5056): they stay
        // locked, and the snackbar says how many -- after what it unlocked, or alone and with no UNDO when it unlocked nothing
        val scopeKept = SurveyPrepEdit.scopeKept(prep, s, t, on, kind)
        if (n == 0) {
            steps.drop()
            if (scopeKept > 0) snack(MarkLife.scopeKeptText(tx, scopeKept), undo = false)
            return
        }
        snack(SurveyPrepEdit.lockedSnack(tx, on, n, s, scopeKept)); changed()
    }
    /** Duplicate: the copy 100 mm away with the next code, picked and held, its first unread figure gold (Pick row 15). */
    fun duplicateMark(mid: String) {
        val s = prep.itemById(mid)?.s ?: return
        // only what the phase lets be edited is copied (slice L4; sp.js duplicateItem's `!P54.spEdit(it)`). THE COPY IS
        // THE BOX ALONE, as the prototype's is -- never stamped "as …" (SurveyPrepEdit.duplicate; DESIGN-port62 Q-list 8)
        if (!PhaseTools.editable(prep, mid, quoteStage)) { phaseRefuse(PhaseTools.refuseText(tx, prep, mid, quoteStage)); return }
        // ... AND A MARK IS COPIED ONLY WHERE THAT UNSTAMPED BOX IS WHAT A TAP WOULD PLACE (the L4 review, finding 1;
        // PhaseTools.copyOk): at Survey, and while the stage is unread with the chip on "as Existing". Anywhere else the
        // copy of a mark born a wish would leave the office as a thing that is in the room. The act is not in the panel
        // there; a press that still arrives makes nothing, takes no undo step and says nothing -- the prototype has no
        // line for it (Q-list 8)
        if (!PhaseTools.copyOk(prep, mid, quoteStage, asPicked)) { phaseRefuse(null); return }
        val a = ab(s); snapshot()
        if (tab != s) tab = s
        val nid = java.util.UUID.randomUUID().toString().take(8)
        // A COPY STAYS IN ITS SOURCE'S LAYER (Layers.stampLike): the box alone is copied, then put where the source is
        val srcExtra = Layers.entry(prep, mid)?.extra ?: emptyMap()
        if (prep.markById(mid) != null) {
            val c = SurveyPrepEdit.duplicate(prep, mid, a[0], a[1], nid)
            if (c == null) { steps.drop(); return }
            if (Features.LAYERS) Layers.copyJoins(prep, c.id, srcExtra)
            took(Pick.duplicated(scene(), c.id))
        } else if (prep.chainById(mid) != null) {
            // a chain (v52 slice 11): 100 mm across its axis, the next K number, picked, its first segment active
            val c = SurveyPrepEdit.duplicateChain(prep, mid, a[0], a[1], nid)
            if (c == null) { steps.drop(); return }
            if (Features.LAYERS) Layers.copyJoins(prep, c.id, srcExtra)
            took(Pick.duplicated(scene(), c.id))
        } else {
            // a Tape, a Line or an area (v52 slice 9): the next number of its own prefix, picked, its reading active
            val c = SurveyPrepEdit.duplicateMeas(prep, mid, a[0], a[1], nid)
            if (c == null) { steps.drop(); return }
            if (Features.LAYERS) Layers.copyJoins(prep, c.id, srcExtra)
            took(Pick.duplicated(scene(), c.id))
        }
        changed()
    }
    /**
     * FINE MOVE BEGINS (the toolbar's second row; NudgePad; DESIGN-imagemeter §6): the item is HELD (Pick row 16) -- a mark the
     * walk had reached shows the handles the act needs -- and the pad stands over the photo, in the bottom corner
     * farthest from the item, nudging the part last touched. It is there only while he is using it: ✓, a tap on empty
     * photo or a reading that lands ends it (NudgePad.after). Its first nudge takes the one ↶ step.
     */
    fun fineMove(mid: String) {
        val last = part
        took(Pick.shaped(scene(), pick, mid))
        // the item's box as the photo last drew it, on 2 · Mark; on the 360 there is none, and the pad stands on the right
        val box = if (mode == StepRoute.MARK && shown.id == mid) shown.item else null
        // a mark whose corners are free shows four corners and no tab: a tab pressed before `Four corners` is the whole
        // mark, a corner is its own part (port 63 slice Q2; NudgePad.start's `free`, by the screen's one rule)
        pad = NudgePad.start(prep, mid, quoteStage, last, box, shown.w, shown.h, pxPerDp,
            free = Quad.freeIn(prep, mid, freeId, pick.picked, last))
        rev++
    }
    /** A cell of Fine move's pad pressed: an arrow nudges the part by the step and never snaps, the centre cell switches
     *  1 mm and 5 mm, ✓ ends it. ONE ↶ step for a whole Fine move, taken just before its first nudge that moves anything
     *  (NudgePad.press). */
    fun finePress(key: NudgePad.Key) {
        touched()
        val st = NudgePad.after(prep, pad, pick, quoteStage)
        val s = st?.let { cur -> prep.itemById(cur.id)?.s }
        if (st == null || s == null) { pad = null; return }
        val a = ab(s)
        val r = NudgePad.press(prep, st, key, a[0], a[1]) { snapshot() }
        pad = r.state
        // a corner the shape refuses moved nothing and took no ↶ step: it says its one line (port 63 slice Q2; decision 4)
        r.said?.let { m -> say(m(tx)) }
        // a nudge that moved something may have changed what the mark asks (a corner's first mm stores its shape)
        if (r.moved) { changed(); reshaped() } else rev++
    }
    /**
     * ONE CELL OF THE TOOLBAR'S SECOND ROW TAPPED (ToolBar.second; Amit, 1 Dec 2026: "Yes, this layout"). The act runs
     * on the PICKED item, at once and in its own ↶ step: Lock / Unlock, Duplicate, Lock all, Fine move, and FOUR
     * CORNERS / RECTANGLE (port 63 slice Q2; MarkSheet.shapeStep). A lock the model does not open and Lock all in a
     * phase without bulk acts say their one line and change nothing (ToolBar.refusal). DETAILS opens the item's sheet --
     * Kind, Trade, State, Note -- which is all the sheet holds now; Details and Fine move put the second row away, so
     * the sheet and the nudge pad have the photo's foot to themselves. COLOUR puts the row away too and opens the sheet
     * of colours for the picked mark's TYPE (Amit, 13 Dec 2026: "Every mark of that type"); it is no act on the mark, so
     * a lock and the phase do not refuse it. MORE, the row's last cell, needs no pick: it puts the row away and opens
     * the menu the bar's own More opened before (Amit, 3 Dec 2026).
     */
    fun barAct(slot: ToolBar.Slot) {
        if (!slot.on || panel != null) return
        if (slot.id == ToolBar.MORE) { rowOpen = false; moreOpen = false; menuOpen = true; return }
        val id = pick.picked ?: return
        if (slot.id == ToolBar.DETAILS) { rowOpen = false; openPanel(id); return }
        if (slot.id == ToolBar.COLOUR) { rowOpen = false; colourOf = ToolBar.colourType(prep, id); return }
        val act = slot.act ?: return
        ToolBar.refusal(tx, prep, id, act, quoteStage)?.let { t -> say(t); return }
        when (act) {
            SurveyPrepEdit.LOCK -> toggleLock(id)
            SurveyPrepEdit.DUPLICATE -> duplicateMark(id)
            // a mark's type, or every tape, or every Line mark -- never the other (SurveyPrepEdit.lockGroupOf)
            SurveyPrepEdit.LOCK_ALL -> SurveyPrepEdit.lockGroupOf(prep, id)?.let { (s, g) -> lockAllOf(s, g.t, !g.all, g.kind) }
            MarkSheet.FINE -> { rowOpen = false; fineMove(id) }
            // FOUR CORNERS / RECTANGLE (port 63 slice Q2; DESIGN-quad §3.1): ONE step, MarkSheet.shapeStep's --
            // `Four corners` changes nothing in the record, frees the mark's corners and says to drag one;
            // `Rectangle` removes the shape in one ↶ step. It answers the phase and the lock itself. The mark
            // is then HELD (Pick row 16), so it shows the corners or the tabs the act left it with.
            SurveyPrepEdit.SHAPE_FREE, SurveyPrepEdit.SHAPE_BOX -> {
                val r = MarkSheet.shapeStep(tx, prep, id, act, quoteStage, freeId, part) { snapshot() }
                freeId = r.freeId; part = r.part
                r.said?.let { t -> say(t) }
                if (r.hold) took(Pick.shaped(scene(), pick, id))
                if (r.changed) changed()
                // FINE MOVE'S PAD CAN BE UP ACROSS THE ACT: it never nudges a part the mark no longer shows -- a
                // corner after `Rectangle`, whose next arrow would write the shape straight back, or a tab after
                // `Four corners` (the review of Q2, finding 1; NudgePad.reshaped, by the screen's one free)
                pad = NudgePad.reshaped(pad, id, Quad.freeIn(prep, id, freeId, pick.picked, part))
                // ... and after `Rectangle` the mark asks `w` and `h` again: the gold follows (finding 2)
                if (r.changed) reshaped()
            }
            else -> Unit
        }
    }
    /**
     * A COLOUR CHOSEN FOR A MARK TYPE (Amit, 13 Dec 2026: "Every mark of that type"; "On this phone only"): every mark
     * of the type takes it at once, on every surface, and null is back to the usual colour (MarkColours.choose). It is
     * A SETTING OF THIS PHONE, kept beside the mm / in switch in the phone's own preferences: no ↶ step, nothing of the
     * room changed, nothing sent. The sheet is shut by it.
     */
    fun colourPick(type: SurveyPrep.MarkType, colour: Int?) {
        MarkColours.choose(type.name, colour)
        unitPrefs.edit().putString(MarkColours.PREF_KEY, MarkColours.stored()).apply()
        colourOf = null
        rev++
    }
    /**
     * `▸`, AND THE KEYPAD'S NEXT ▸ (Pick rows 21, 22; Landing.keyed): what was typed is stored first. A figure WRITTEN
     * by that -- Next ▸ on typed digits -- moves the gold as a reading that passes does (a typed figure is deliberate:
     * one that fails the guard keeps its `!`, the note says so, and the gold still moves); with nothing written it is
     * `▸`: the face's next unread figure, accepting a `!`. The owner is picked WITHOUT handles.
     */
    fun nextFigure() {
        val g = pick.gold
        val typed = padKey != null && padKey == g
        if (typed && g != null && commitPad()) landed(Landing.keyed(scene(), pick, g))
        else { commitPad(); took(Pick.next(scene(), pick, tab)) }
    }
    /**
     * A TAPE OR A LINE LET GO (v52 slice 9, sp.js measureDown.end): off the surface it is REFUSED -- "Only things on
     * this surface measure correctly.", nothing plotted, NO undo entry; under 20 mm nothing happens; otherwise it is
     * plotted with its next code (F-T1, F-M1 …), picked and held, a Line's reading gold (Pick.placed), and the tool
     * goes off. One ↶ step.
     */
    fun endDrag(d: SurveyMeas.Draft) {
        mdrag = null
        when (SurveyMeas.end(d)) {
            SurveyMeas.End.REFUSED -> snack(SurveyMeas.offRefusal(tx), undo = false)
            SurveyMeas.End.SHORT -> Unit
            SurveyMeas.End.PLOTTED -> {
                snapshot()
                val m = prep.addMeas(d.s, d.kind, d.pts(), java.util.UUID.randomUUID().toString().take(8))
                Layers.joinNew(prep, m.id, Layers.joinsAt(quoteStage, asPicked))
                took(Pick.placed(scene(), m.id)); toolSet = SurveyPrepPalette.afterPlaced(tool)
                changed()
            }
        }
        rev++
    }
    /**
     * A TAP WITH LINE ON BUILDS AN AREA (sp.js polyTap): the first corner starts it, each tap adds one, and a double tap
     * -- or a tap on the first corner ([nearFirst], within 18 dp) -- once it has three closes it as F-M2 …, picked, its
     * perimeter the reading to take. A corner off the surface is refused like a drag. [mm] where the finger went down.
     */
    fun areaTap(mm: DoubleArray, nearFirst: Boolean, double: Boolean) {
        val s = tab; val a = ab(s)
        val pts = if (areaS == s) area ?: emptyList() else emptyList()
        when (SurveyMeas.areaTap(pts, mm, a[0], a[1], double, nearFirst)) {
            SurveyMeas.Tap.REFUSED -> snack(SurveyMeas.offRefusal(tx), undo = false)
            SurveyMeas.Tap.STARTED -> { area = listOf(mm); areaS = s }
            SurveyMeas.Tap.ADDED -> area = pts + listOf(mm)
            SurveyMeas.Tap.IGNORED -> Unit
            SurveyMeas.Tap.CLOSED -> {
                snapshot()
                val m = prep.addMeas(s, SurveyMeas.AREA, pts, java.util.UUID.randomUUID().toString().take(8))
                Layers.joinNew(prep, m.id, Layers.joinsAt(quoteStage, asPicked))
                dropDrafts()
                took(Pick.placed(scene(), m.id)); toolSet = SurveyPrepPalette.afterPlaced(tool)
                changed()
            }
        }
        rev++
    }
    /**
     * ⋮ CLEAR THIS SURFACE / CLEAR WHOLE ROOM (sp.js armClear / clearItems): the first tap arms ("Tap again to clear
     * N items"), a second within 4 s takes every UNLOCKED item and its readings, in one ↶; the snackbar says how
     * many, and how many locked ones were kept.
     */
    fun clearTap(scope: String) {
        // the clears are Survey tools (slice L4; sp.js clearItems' `!P54.spBulk()`): hidden outside Survey, and refused
        if (!PhaseTools.bulk(quoteStage)) { phaseRefuse(PhaseTools.refuseBulk(tx, quoteStage)); return }
        if (SurveyPrepEdit.clearCount(prep, scope, tab) == 0) return
        if (armedClear != scope) { armedClear = scope; return }
        armedClear = null
        snapshot()
        val r = SurveyPrepEdit.clearItems(prep, scope, tab)
        if (r.n == 0) { steps.drop(); return }
        lineSel = null; settled(); menuOpen = false; dropDrafts()
        // a mark past Existing is kept, locked or not, and the snackbar names it (port 62 slice L2; SurveyPrepEdit.clearedSnack)
        snack(SurveyPrepEdit.clearedSnack(tx, r))
        changed()
    }
    fun nudgeLine(slot: String, mm: Double, deg: Double) {
        val s = tab; val sf = prep.surface(s)
        if (SurveyPrep.linesLocked(sf)) { say(SurveyPrepEdit.linesRefusal(tx)); return }
        lineSel = SpSel(s, line = slot)
        if (mm != 0.0) {
            val moved = SurveyPrep.nudgeLine(sf.lines.getValue(slot), slot, frameOf(s), mm)
            if (moved == null) { say(tx.refuse_sp_these_four_lines_do); return }
            snapshot(); sf.lines[slot] = moved
        } else {
            snapshot(); sf.lines[slot] = SurveyPrep.turnLine(sf.lines.getValue(slot), deg)
        }
        sf.set[slot] = true
        changed()
    }
    // a face or a step changed: no tool on, the + strip shut, a chain half drawn ended first (sp.js showTab /
    // setMode: kFlush, then gClear) -- and NOTHING IS PICKED, HELD OR GOLD ON ENTRY (Pick row 25): he may be about to
    // mark; `▸` or a tap on a figure starts the measuring
    fun showTab(t: String) {
        // THE OPEN FACE'S OWN TAB IS NO CHANGE AT ALL (Pick row 26): the figure he chose, the picked mark and what he is
        // typing stay -- restarting there dropped the dimension the laser was about to fill
        val o = Pick.tab(pick, tab, t)
        if (o.stay) return
        flushChain(); refShot = SurveyRef.leave(refShot); if (StepRoute.isPlan(t)) planFit++ else planExp = false
        // on 3 · 360 a face tab turns the 360 to that face (sp.js showTab: P3.face)
        if (mode == StepRoute.PANO && StepRoute.isFace(t)) p3Look = Pano360.faceView(t, 1.0, 1.0)
        // what was typed is stored before the face is left (Pick.Pad.SHUT_STORE)
        took(o)
        // THE FACE OPENS ON 2 · MARK ONCE ITS LINES ARE SET (port 63 slice I1b, P1), on 1 · Lines while they are not; the
        // Plan keeps the step, and 3 · 360 stays 3 · 360 (PhaseTools.openStep). 1 · Lines is one tap away on the strip.
        modeSet = PhaseTools.openStep(t, mode, quoteStage, linesSetOf(t))
        tab = t; lineSel = null; menuOpen = false; toolSet = SurveyPrepPalette.SEL; moreOpen = false; rowOpen = false; armedClear = null; dropDrafts(); rev++
    }
    fun setMode(m: String) {
        // a step the phase does not show cannot be opened, and 2 · MARK ON A FACE WHOSE FOUR LINES DO NOT CLOSE is refused
        // in every phase, in the words it always was (Pick row 28; PhaseTools.routeAsk): nothing changes -- not the step,
        // the pick or the gold. The open step itself, or a thumb under the strip routed to it, is no change at all (row 26).
        // a single photo has no 360 to turn: its strip shows no 3 · 360, and nothing else may open it (DESIGN-imagemeter §35)
        if (!turns && m == StepRoute.PANO) return
        val ask = PhaseTools.routeAsk(m, quoteStage) { StepRoute.isFace(tab) && frameOf(tab) != null }
        if (ask == PhaseTools.Ask.LINES_OPEN) say(PhaseTools.routeRefusal(tx))
        val o = Pick.step(pick, mode, m, tab, ask)
        if (o.stay) return
        flushChain(); refShot = SurveyRef.leave(refShot)
        // 3 · 360 opens facing the open face (sp.js setMode: P3.face)
        if (m == StepRoute.PANO) p3Look = Pano360.faceView(tab, 1.0, 1.0)
        took(o)
        modeSet = m; lineSel = null; toolSet = SurveyPrepPalette.SEL; moreOpen = false; rowOpen = false; dropDrafts(); rev++
    }

    fun openLwh() {
        for (i in 0 until 3) { val t = roomSize[i].roundToInt().toString(); lwhText[i] = TextFieldValue(t, TextRange(0, t.length)) }
        lwhBad = emptyList(); lwhAt = 0; lwhOpen = true
    }
    /** Apply: every face follows the new size; marks keep their mm, and one now past its face is flagged,
     *  not moved. A size change is not an undo step (↶ undoes lines, marks and readings only). */
    fun applyLwh() {
        val r = SurveyPrep.sizeEdit(lwhText.map { it.text }, roomSize)
        val z = r.size
        if (z == null) { lwhBad = r.bad; return }
        lwhOpen = false
        if (r.same) return
        roomSize = z
        say(prep.outsideNote(tx, z[0], z[1], z[2])
            ?: tx.sp_room_size_l_x_2(z0 = z[0].roundToInt().toString(), z1 = z[1].roundToInt().toString(), z2 = z[2].roundToInt().toString()))
        changed()
    }

    val done = SurveyPrep.SURFACES.count { prep.surface(it).done() }
    // where the size line and the screen are, for placing the size sheet under the line
    var rootTop by remember { mutableStateOf(0f) }
    var rootH by remember { mutableStateOf(0) }
    var lwhRowBottom by remember { mutableStateOf(0f) }
    var lwhRowLeft by remember { mutableStateOf(0f) }
    var sheetH by remember { mutableStateOf(0) }

    // ---- v52 slice 6 (item 9): THE FACES ARE TABS, THE STEPS A STRIP UNDER THEM, AND THE PHOTO TAKES THE HEIGHT LEFT.
    // Amit, 14 Oct 2026 06:23 IST: "all having same size confuses me. its actually parent child relation for face and
    // 1 2 3 4."; 20:45 IST: "Why all faces amd 1 2 3 4 have same look and feel. i had requested distinction in them."
    // NOTHING SCROLLS (the list, the one thing that did, went with port 63 slice M2): the photo has weight 1, so it gets
    // every dp the controls leave, in both orientations; the status, the laser sizes, the web lines, Start over and
    // Discard sit behind ⋮ in the bar, with ✓ Save beside it.
    val conf = LocalConfiguration.current
    val land = conf.screenWidthDp > conf.screenHeightDp
    // a FACE has lines, steps, marks and its own clear; the Plan tab has none of them (slice 13)
    val face = StepRoute.isFace(tab)
    // 2 · Mark and 3 · 360 edit the same marks: the tool row, More ▸, the panel and Fine move's pad serve both
    val marking = face && (mode == StepRoute.MARK || mode == StepRoute.PANO)
    val planTab = StepRoute.isPlan(tab)
    val dens = LocalDensity.current
    // Where each step of the strip is, and the strip's own top-left, in root px: a press within 48 dp under a step
    // (the caption, the top of the photo) is that step's -- StepRoute.stepFor, in :pano.
    // Only ever read by the pointer handlers, never by composition, so laying them out recomposes nothing.
    val stepBoxes = remember { mutableStateMapOf<String, Rect>() }
    var stripAt by remember { mutableStateOf(Offset.Zero) }
    var capAt by remember { mutableStateOf(Offset.Zero) }
    var gapAt by remember { mutableStateOf(Offset.Zero) }
    // Where ← and ✓ Save are, in root px, and the ⋮ overlay's own top-left: with ⋮ open a tap outside the menu closes
    // it, and a tap that lands on ← or ✓ Save then goes on to Back or Save (sp.js 1559). Read only by the overlay's
    // tap handler, never by composition.
    var backBox by remember { mutableStateOf(Rect.Zero) }
    var saveBox by remember { mutableStateOf(Rect.Zero) }
    var overlayAt by remember { mutableStateOf(Offset.Zero) }
    fun stepAt(x: Float, y: Float): String? =
        if (!StepRoute.showStrip(tab)) null
        else StepRoute.stepFor(x.toDouble(), y.toDouble(),
            // ... of the steps the strip draws now: a step the phase hides keeps no touch area (slice L4)
            PhaseTools.routeSteps(quoteStage).filter { turns || it != StepRoute.PANO }.mapNotNull { k ->
                stepBoxes[k]?.let { r -> StepRoute.Step(k, r.left.toDouble(), r.top.toDouble(), r.right.toDouble(), r.bottom.toDouble()) } },
            stripAt.y.toDouble(), dens.density.toDouble())
    // The long-lived pointer handlers below read these, so a handler started on an earlier frame acts on this one.
    val routeS by rememberUpdatedState(newValue = { x: Float, y: Float -> stepAt(x, y) })
    val goStepS by rememberUpdatedState(newValue = { k: String -> setMode(k) })

    // ---- 3 · 360 (v52 slice 17): what a press on the 360 does -- the SAME edits 2 · Mark makes, through the same
    // functions, into the same prep fields; only the surface comes from the press (the tab follows it, sp.js st.tab=s)
    val p3Actions = P3Actions(
        grab = { g -> touched(); grabbed360(g) },
        focus = { s -> if (tab != s) { tab = s; rev++ } },
        before = { snapshot() },
        moved = { rev++ },
        // (the one rule at every drag's end; nothing is ever gold on the 360, so there it changes nothing)
        changed = { changed(); reshaped() },
        revert = { revertPress() },
        // a tap on empty 360 lets the picked item go (Pick.empty: nothing is ever gold on the 360)
        deselect = { touched(); lineSel = null; took(Pick.empty(pick)) },
        // an armed wish lands as its own type for the surface under the finger (WishTypes.typeOn; §35)
        place = { s, t, mx, my -> place360(s, wishOn?.takeIf { t == tool }?.let { WishTypes.typeOn(it, s) } ?: t, mx, my) },
        pickChain = { s, cid -> if (tab != s) tab = s; took(Pick.body(scene(), pick, cid)) },
        pickMeas = { s, mid -> if (tab != s) tab = s; took(Pick.body(scene(), pick, mid)) },
        chainPress = { s, mm, tol -> tab = s; chainPress(mm, tol) },
        chainMove = { i, mm, tol -> chainMove(i, mm, tol) },
        chainCancel = { i -> chainCancel(i) },
        chainFinish = { kdraft?.let { finishChain(it) } },
        dragStart = { d -> mdrag = d; rev++ },
        dragMove = { rev++ },
        dragEnd = { d -> endDrag(d) },
        dragCancel = { mdrag = null; rev++ },
        areaTap = { s, mm, near, dbl -> tab = s; areaTap(mm, near, dbl) },
        tapeTap = { say(SurveyMeas.tapeTap(tx)) },
        endGuide = { g -> endG = g; rev++ },
        say = { t -> say(t) },
        refuse = { code -> refuse(code) },
        longPress = { mid -> longPressed(mid) },
        options = { mid -> longLifted(mid) },
        look = { v -> p3Look = v },
        // ✕ on the chip: a chain half drawn is DROPPED, not plotted (sp.js d.cancel), then back to Select
        tool = { t -> kdraft = null; pickTool(t) },
        grid = { grid = !grid; rev++ },
        stepAt = { x, y -> routeS(x, y) },
        step = { k -> goStepS(k) },
        swallow = { stripTouch() },
    )

    val statusText = when {
        planTab -> {
            val marks = SurveyPrep.SURFACES.sumOf { prep.surface(it).marks.size }
            val items = SurveyPrep.SURFACES.sumOf { s -> prep.surface(s).marks.sumOf { e -> SurveyPrep.measures(s, e, ab(s)[0], ab(s)[1]).size } }
            tx.sp_engineer_s_sheet_x(marks = marks, items = items, v = prep.actual.size.toString())
        }
        mode == StepRoute.LINES -> {
            val left = SurveyPrep.SLOTS.filter { prep.surface(tab).set[it] != true }.map { SurveyPrep.lineName(tx, tab, it) }
            // the names are joined with ", " in both languages, as sp.js joins them
            if (left.isNotEmpty()) tx.sp_place_x(left.joinToString(", ")) else tx.sp_all_four_lines_placed
        }
        // "surface" (the floor, the ceiling) or "wall" is an English word chosen in code: one whole key each
        else -> if (SurveyPrep.isPlan(tab)) tx.sp_squared_laser_add_surface else tx.sp_squared_laser_add_wall
    }
    val openShape = face && mode == StepRoute.LINES && frameOf(tab) == null
    // ✓ Save needs ONE bounded surface (port 63 slice M3; Amit, 16 Nov 2026: "Yes, from one surface"), and the line says so
    val boundedText = tx.sp_x_of_6_bounded_save_one(done.toString())

    /**
     * ← LEAVES, AND IS THE ONLY THING THAT DOES (port 63 slice I1b, P2): what was typed is written first, and what ← has
     * always done is done -- onCancel, whose keep files a NEW capture no ✓ Save has filed and never one that is
     * (SaveStay.keep, in the caller). Nothing of a save is run again (SaveStay.leave: no repeats); an upload a press
     * held back because the capture was not filed yet, and no answer has queued since, is queued ONCE here, after the
     * keep has been asked -- and SaveStay.left forgets it, so that press's answer, arriving after this screen has
     * closed, queues no second one.
     */
    fun back() {
        commitPad(); menuOpen = false
        val l = SaveStay.leave(saveMem, dirty)
        saveMem = SaveStay.left(saveMem)
        onCancel(prep.copy(), roomSize.copyOf())
        if (SaveStay.Effect.UPLOAD in l.then) AsIsUpload.enqueue(context, id)
    }
    /**
     * ✓ SAVE SAVES AND STAYS (port 63 slice I1b, P2; Amit, 23 Nov 2026: "Click on save always take me out to room foto.
     * its annoying."): only once ONE surface is bounded (SaveStay.may; port 63 slice M3, Amit, 16 Nov 2026: "Yes, from one
     * surface" -- the pictures are written for the bounded surfaces only, FaceWriter), and every effect of a press exactly once, in
     * SaveStay.effects' order -- the read-back save; the as-is upload when it read back (a save that did not read back
     * queues nothing, so the web never gets a prep this phone does not hold); the room size and the room folder's
     * survey pictures through onSaved, whose answer the bar then says. Survey prep STAYS OPEN on the same face, step and
     * zoom, nothing picked or gold changed; only ← leaves.
     * ON A NEW CAPTURE THE FIRST PRESS FILES IT, AND STAYS (port 63 P2N; SaveStay.flow -- asked at every press, because it
     * changes under this open screen, once): the press is handed to the caller's keep, which files the capture exactly
     * once however many presses are made meanwhile; no upload is queued at such a press (there is no row to upload
     * from) -- SaveStay.answered queues it at the answer that says the capture is filed, and from then on this is a kept
     * capture's screen and every press is a kept capture's.
     */
    fun saveNow() {
        menuOpen = false
        if (!SaveStay.may(done)) return
        commitPad()
        val ok = store.save(id, prep, roomSize[0], roomSize[1], roomSize[2])
        if (ok) unsaved[0] = false
        val fx = SaveStay.effects(done, ok, SaveStay.flow(saveMem))
        saveMem = SaveStay.saved(saveMem, dirty, ok)
        val seq = saveMem.seq
        if (SaveStay.Effect.UPLOAD in fx) { AsIsUpload.enqueue(context, id); webState = AsIsUpload.status(context, id) }
        if (SaveStay.toKeep(fx))
            onSaved(prep.copy(), roomSize.copyOf()) { n, why ->
                val a = SaveStay.answered(saveMem, seq, n, why)
                saveMem = a.mem
                if (SaveStay.Effect.UPLOAD in a.then) { AsIsUpload.enqueue(context, id); webState = AsIsUpload.status(context, id) }
            }
        rev++
    }

    // ---- LAYERS ON A PHOTO (Amit, 6 Dec 2026: "Yes, build this"; DESIGN-layers.md): the switch, the item's sheet and
    // the room's Freeze / Unfreeze. Every rule is Layers' and RoomFreeze's in :pano; these only call them and say.
    /** Show one layer, or all: the pick is settled against what is now drawn, and an item's sheet closes. */
    fun switchView(v: String) {
        if (v == layerView) return
        touched(); layerView = v; itemSheet = null
        settled(); rev++
    }
    // ---- ✓ SAVE WAITS FOR EVERY FIGURE (Amit, 18 Dec 2026: "Block Save, list them"; his answer "Every figure, every
    // layer"; DESIGN-imagemeter §37): while any mark lacks a figure its type asks for (MeasureWalk.missing -- a survey
    // mark's readings, a Line's or an area's, a wish's or a suggestion's own size; never a Note, a Tape or a suggested
    // point), a press of ✓ Save -- or of Freeze, which saves first -- saves nothing more than the autosave already
    // keeps on this phone and opens the list instead. The web and the saved pictures get the room at the next press
    // with the list empty.
    fun missingNow(): List<MeasureWalk.Missing> = MeasureWalk.missing(prep, quoteStage) { ab(it) }
    fun held(): Boolean {
        commitPad()   // a figure being typed is stored first: it may be the last one missing
        if (missingNow().isEmpty()) return false
        menuOpen = false; missingOpen = true; rev++
        return true
    }
    fun savePress() { if (SaveStay.may(done) && !held()) saveNow() }
    /**
     * `Measure ▸` / `Size ▸` OF THE LIST: the mark's own layer is shown when the view hides it or holds it (a wish's
     * size is typed in Wish list, not in Vendor review), its face opened on 2 · Mark, and the mark picked there with
     * its first unread figure gold -- at the next composition (the LaunchedEffect below), when the view, the face and
     * the step this changed are the ones the scene is read from.
     */
    fun goMissing(m: MeasureWalk.Missing) {
        missingOpen = false; itemSheet = null; if (layerBusy == null) roomSheet = false
        val layer = Layers.entry(prep, m.id)?.layer
        if (Features.LAYERS && layer != null && layerView != Layers.ALL && layer != layerView) switchView(layer)
        if (tab != m.s) showTab(m.s)
        if (modeSet != StepRoute.MARK) setMode(StepRoute.MARK)   // refused, and said, where the face's lines are open
        missingGo = m.id; rev++
    }
    LaunchedEffect(missingGo) {
        val g = missingGo ?: return@LaunchedEffect
        missingGo = null
        if (mode == StepRoute.MARK) took(Pick.body(scene(), pick, g))
    }
    /** One act on the item [iid] of the item sheet, as ONE undo step: what [act] returns is said; null is nothing done (the step is dropped). */
    fun itemAct(iid: String, move: Boolean, answer: Boolean, act: (Layers.Entry) -> String?) {
        val e = Layers.entry(prep, iid) ?: return
        val h = Layers.hold(e.extra, quoteStage)
        // a vendor answer is given IN the Vendor view (its hold there is only against moving and tying)
        if (h != null && !(answer && h == Layers.Hold.VENDOR_VIEW)) { say(Layers.refuse(tx, e.code, h)); return }
        if (move && roomFreeze.frozen) { say(Layers.refuse(tx, e.code, Layers.Hold.FROZEN)); return }
        touched(); snapshot()
        val said = act(e)
        if (said == null) { steps.drop(); rev++; return }
        changed()
        if (move) settled()
        if (said.isNotEmpty()) say(said)
    }
    fun moveItem(iid: String, layer: String) = itemAct(iid, move = true, answer = false) { e ->
        if (Layers.moveTo(prep, iid, layer)) tx.layer_moved_x_to_y(code = e.code, layer = Layers.name(tx, layer)) else null
    }
    // [to] is a surveyed mark's id, or Layers.TIE_SURFACE for the wall, floor or ceiling the wish is on (16 Dec 2026):
    // either way it is said by the name a person reads -- the mark's code, the surface's name (Layers.tiedName)
    fun tieItem(iid: String, to: String) = itemAct(iid, move = false, answer = false) { e ->
        if (Layers.tie(prep, iid, to)) Layers.tiedName(tx, prep, iid)?.let { tx.layer_tied_x_to_y(code = e.code, to = it) } else null
    }
    fun untieItem(iid: String) = itemAct(iid, move = false, answer = false) { _ ->
        val was = Layers.tiedName(tx, prep, iid)
        if (was != null && Layers.untie(prep, iid)) tx.layer_untied_x(was) else null
    }
    fun answerItem(iid: String, ans: String, note: String) = itemAct(iid, move = false, answer = true) { e ->
        val sf = prep.surfaces[e.surface]
        if (sf != null && Layers.setAnswer(sf, iid, ans, note.trim(), java.util.UUID.randomUUID().toString().take(8))) "" else null // text:value nothing more to say: the sheet shows the answer
    }
    fun clearItem(iid: String) = itemAct(iid, move = false, answer = true) { e ->
        val sf = prep.surfaces[e.surface]
        if (sf != null && Layers.clearAnswer(sf, iid)) tx.layer_ans_cleared else null
    }
    /**
     * FREEZE R<n+1>, ONLINE ONLY AND SENT ONCE (never queued): S5 freezes what it HOLDS, so the room is saved and its
     * upload waited for first (at most 90 s); an upload that did not end well freezes nothing and says so.
     */
    fun freezeRoom() {
        val w = layerWhere
        if (w == null || !SaveStay.may(done)) { say(tx.layer_fz_save_first); return }
        if (layerBusy != null) return
        // a figure missing holds Freeze as it holds ✓ Save, which Freeze presses first (DESIGN-imagemeter §37): S5 would
        // be sent a room the list says is not whole
        if (held()) return
        // EVERY OTHER PHOTO OF THE ROOM ON THIS PHONE ON S5 FIRST (the behaviour review of 7 Dec 2026, finding 3): S5
        // freezes the whole room as it holds it, so a photo of it still waiting -- or one whose upload ended without
        // reaching S5 -- would be frozen as S5 last had it. One never queued is not waited for: it is not of S5's room.
        val waiting = LayerSync.others(context, w, id).any { o -> AsIsUpload.status(context, o)?.let { !it.ok } == true }
        if (waiting) { say(tx.layer_fz_other_waiting); return }
        saveNow()
        val st = AsIsUpload.status(context, id)?.state
        if (st != "waiting" && st != "error") AsIsUpload.enqueue(context, id) // text:value upload states, never shown
        layerBusy = tx.layer_fz_sending
        scope.launch {
            var s = withContext(Dispatchers.IO) { AsIsUpload.status(context, id) }
            var waited = 0
            while ((s?.state == "waiting" || s?.state == "error") && waited < 90_000) { // text:value upload states, never shown
                delay(2_000); waited += 2_000
                s = withContext(Dispatchers.IO) { AsIsUpload.status(context, id) }
            }
            if (s?.ok != true) { layerBusy = null; say(tx.layer_fz_not_sent); return@launch }
            // THE ROOM'S FIGURES REFUSED (finding 5): the record reached S5 and its readings did not -- a revision frozen
            // now would hold the photo without them, so nothing is frozen
            if (s?.note?.startsWith(UploadNote.READINGS_NOT_SENT_PREFIX) == true) { layerBusy = null; say(tx.layer_fz_figures_not_sent); return@launch }
            val o = withContext(Dispatchers.IO) { LayerSync.freeze(context, w, roomFreeze.base) }
            layerBusy = null
            o.freeze?.let { roomFreeze = it }
            projectE = maxOf(projectE, roomFreeze.estimate)
            say(o.say(tx))
            if (o.ok) roomSheet = false
        }
    }
    /** UNFREEZE R<n>, with a reason (the project manager's, as S5 judges it); sent once. */
    fun unfreezeRoom(reason: String) {
        val w = layerWhere ?: return
        if (layerBusy != null || RoomFreeze.reasonError(tx, reason) != null) return
        layerBusy = tx.app_sending
        scope.launch {
            val o = withContext(Dispatchers.IO) { LayerSync.unfreeze(context, w, roomFreeze.base, reason, id) }
            layerBusy = null
            o.freeze?.let { roomFreeze = it }
            say(o.say(tx))
            if (o.ok) roomSheet = false
        }
    }
    /**
     * TAKE S5'S FROZEN MARKS (the behaviour review of 7 Dec 2026, finding 2): a Wish-list or Vendor edit made while the
     * phone still read the room as open was refused, and with it the whole record -- so not even the Survey reached S5.
     * The capture as S5 stores it is read, its locked layers put back over the phone's (RoomFreeze.takeLocked: the
     * phone's Wish-list and Vendor items and answers go, its Survey stays), and the capture is saved and sent again.
     * The undo steps go with it, as when the room is frozen: a step taken before would undo across the lock.
     */
    fun takeFrozen() {
        val w = layerWhere ?: return
        if (layerBusy != null) return
        layerBusy = tx.layer_take_reading
        scope.launch {
            val g = withContext(Dispatchers.IO) { LayerSync.storedCapture(context, w, id) }
            layerBusy = null
            val said = g.say
            if (said != null) { say(said(tx)); return@launch }
            val taken = g.value?.let { RoomFreeze.takeLocked(prep, it, roomSize[0], roomSize[1], roomSize[2]) }
            if (taken == null) { say(tx.layer_take_none); return@launch }
            hist.clear(); redoHist.clear(); hideSnack()
            itemSheet = null
            prep = taken
            Layers.seed(prep, layerSigs)
            lostIds = emptySet()
            frozenBlock = null
            saveNow()
            AsIsUpload.enqueue(context, id); webState = AsIsUpload.status(context, id)
            roomSheet = false
            say(tx.layer_take_done)
        }
    }
    /** A revision's changes in the room sheet: shown on its tap, hidden on the next. */
    fun showRevision(n: Int) {
        val w = layerWhere ?: return
        if (revShown == n) { revShown = null; revShownChanges = null; return }
        revShown = n; revShownChanges = null
        scope.launch {
            val g = withContext(Dispatchers.IO) { LayerSync.changes(context, w, n) }
            if (revShown == n) revShownChanges = g.value
            g.say?.let { say(it(tx)) }
        }
    }
    fun openRoom() { touched(); itemSheet = null; roomSheet = true; revShown = null; revShownChanges = null; pullTick++ }
    // The ⋮ overlay's tap: closes the menu; on ← or ✓ Save it then does that too
    val outsideTapS by rememberUpdatedState<(Offset) -> Unit>(newValue = { off ->
        val pt = off + overlayAt
        menuOpen = false
        if (backBox.contains(pt)) back()
        else if (saveBox.contains(pt)) savePress()
    })

    // ✓ SAVE: green once ONE surface is bounded (SaveStay.may, port 63 slice M3), and only then does it do anything. ONE
    // button in ONE place: the last thing in the top bar, where the ⋮ stood (Amit, 1 Dec 2026: "Yes, this layout") -- so
    // its box and its tour anchor are always the one on screen. It saves and stays. The pill is 36 dp high; what takes
    // the finger is the bar's whole height and never under 48 dp wide -- and in landscape, where the bar is 32 dp, the
    // screen's overlay adds what is short of 48 dp over and under it (SpTapReach, ToolBar.reachBelowDp).
    // HELD, IT IS AMBER (Amit, 18 Dec 2026: "Block Save, list them"; DESIGN-imagemeter §37): while any mark lacks a
    // figure its type asks for, the pill is amber, the line under the room's name says the room is not saved but on
    // this phone, and a press opens the list (held) -- `rev` is read so that this follows every change of the room
    val holdNow = rev.let { _ -> SaveStay.may(done) && missingNow().isNotEmpty() }
    val saveUi: @Composable () -> Unit = {
        Box(Modifier.onGloballyPositioned { saveBox = it.boundsInRoot() }
            // the guided tour's `save` anchor (port 61c §31): shown, never pressed (a look step)
            .tourAnchor("save", TourState.HOST_SURVEY)
            .height(if (land) 32.dp else 40.dp).widthIn(min = 48.dp)
            .clickable(enabled = SaveStay.may(done)) { savePress() }
            .semantics { contentDescription = tx.sp_save_aria }
            .padding(start = 2.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.height(if (land) 28.dp else 36.dp).clip(RoundedCornerShape(18.dp))
                .background(if (holdNow) Color(0xFF3A3012) else if (SaveStay.may(done)) SP_OK else SP_LINE_BORDER)
                .let { if (holdNow) it.border(1.5.dp, SP_AMB, RoundedCornerShape(18.dp)) else it }
                .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text(tx.sp_save, color = if (holdNow) SP_AMB else if (SaveStay.may(done)) Color(0xFF10210F) else Color(0xFF7D8278), fontWeight = FontWeight.Bold,
                    fontSize = 13.sp, maxLines = 1)
            }
        }
    }
    // WHERE THE ONE TOOLBAR STANDS (Amit, 1 Dec 2026): a wall, the floor or the ceiling in 2 · Mark and 3 · 360, with the
    // keypad down -- IN EVERY PHASE, since the picked item's acts have no other way in (where the phase marks nothing new
    // its Add and its last type are grey). There Undo and the menu are the toolbar's (Undo, More); everywhere else
    // (1 · Lines, the keypad, the Plan tab) they stand in the top bar as before, so neither is ever off the screen and
    // neither is ever on it twice.
    val barUp = !planTab && mode != StepRoute.LINES &&
        StepRoute.underMark(keypad = padOpen && pick.gold != null) == StepRoute.Under.TOOLS
    // THE + STRIP STANDS ON THE BAR AND GOES WITH IT: where the bar is not up (the keypad took its place) the strip is
    // not drawn, and it is CLOSED rather than hidden -- an open strip nobody can see would hold a reading's gold back
    // (sheetOrFinger) and come back by itself when the keypad shuts
    LaunchedEffect(barUp) { if (!barUp) moreOpen = false }
    // THE COLOUR SHEET STANDS ON THE BAR TOO, UPRIGHT ONLY (the column of landscape has no Colour cell: ToolBar.LAND_ROW2):
    // it is CLOSED, not hidden, where the bar goes down and when the phone is turned, so it never comes back by itself
    LaunchedEffect(barUp, land) { if (!barUp || land) colourOf = null }
    // WHETHER AIM AND FIRE STAND ON THE PHOTO (AimFire.shown; DESIGN-imagemeter §28): the meter connected and a figure
    // gold that a reading would land on (Landing.target -- 2 · Mark, at Survey), the keypad down, and NOTHING OPEN OVER
    // THE PHOTO'S FOOT -- the toolbar's second row, the + strip, the colour sheet, the panel, the ⋮ menu, Fine move's
    // pad: under any of them they are hidden rather than moved. `rev` is read so that this follows every change of the
    // room.
    var aimAt by remember { mutableStateOf<Rect?>(null) }
    val aimShown = rev.let { _ ->
        marking && AimFire.shown(link(), scene(), pick, keypad = padOpen,
            covered = rowOpen || moreOpen || colourOf != null || panel != null || menuOpen || NudgePad.after(prep, pad, pick, quoteStage) != null)
    }
    // the buttons went -- the keypad came up, something opened, the gold or the link went: AIM is put out, and the beam
    // with it if it was on; and a beam left on is put out after AimFire.BEAM_MS. AIM is never left lit. And a FIRE whose
    // reading has not come back in AimFire.FIRE_MS is given up, so the two buttons answer again. One clock at a time,
    // started afresh on every change of `aim`.
    LaunchedEffect(aimShown) { if (!aimShown) { aimAt = null; aimDo(AimFire.Event.HIDDEN) } }
    LaunchedEffect(aim) {
        when (aim) {
            AimFire.State.LIT -> { delay(AimFire.BEAM_MS); aimDo(AimFire.Event.TIMED_OUT) }
            AimFire.State.FIRING -> { delay(AimFire.FIRE_MS); aimDo(AimFire.Event.FIRE_TIMED_OUT) }
            AimFire.State.IDLE -> Unit
        }
    }

    // ---- the top bar: ← · title (and the save state under it) · the laser chip · the unit switch (2 · Mark and
    // 3 · 360) · ↶ · ⋮ · ✓ Save (↶ and ⋮ only where the toolbar does not stand)
    val bar: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().height(if (land) 32.dp else 40.dp), verticalAlignment = Alignment.CenterVertically) {
            SpText("←", SP_FG, 20, Modifier.onGloballyPositioned { backBox = it.boundsInRoot() } // text:value glyph
                .clip(CircleShape).clickable { back() }
                .padding(horizontal = 8.dp, vertical = 2.dp))
            Column(Modifier.weight(1f)) {
                // the room's name alone: " · survey prep" went so a long name is not cut (17 Dec 2026; §36)
                Text(title, color = SP_FG, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                // the save's own words after ✓ Save, until the next change; the autosave's line otherwise (SaveStay.bar);
                // while ✓ Save is held, that the room is not saved but kept on this phone (DESIGN-imagemeter §37)
                if (holdNow) Text(tx.sp_save_held, color = SP_AMB, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else Text(SaveStay.bar(tx, saveMem, dirty, savedMsg), color = SP_OK, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // THE LASER CHIP (port 63 slice I1; DESIGN-imagemeter §4.2): grey = off, pulsing = connecting, gold = ready;
            // only where readings are keyed. A tap connects and speaks; it NEVER fires the meter. Out of the thumb's
            // reach while measuring, and beside nothing he presses often. Every rule is LaserChip's.
            if (LaserChip.shown(quoteStage)) SpLaserChip(link(), land) {
                chipDo(LaserChip.tap(laserMem, link(), blePermitted(), System.currentTimeMillis())) }
            // THE UNIT SWITCH (Amit, 4 Dec 2026: "need a simple toggle button"; PhotoUnit; DESIGN-imagemeter §28): `mm`
            // or `in`, the unit the photo's figures are in now -- where figures are drawn on the photo, in every phase;
            // one tap, remembered. Beside the chip, which fires nothing either, and away from AIM / FIRE.
            if (marking) SpUnitPill(inch, land) {
                inch = !inch; unitPrefs.edit().putBoolean(PhotoUnit.PREF_KEY, inch).apply(); rev++ }
            if (!barUp) SpText("↶", if (hist.isEmpty()) SP_DIM else SP_FG, 20, // text:value glyph
                Modifier.clip(CircleShape).clickable(enabled = hist.isNotEmpty()) { undo() }.padding(horizontal = 6.dp, vertical = 2.dp))
            if (!barUp) Text("⋮", color = SP_FG, fontSize = 20.sp, fontWeight = FontWeight.Bold, // text:value glyph
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (menuOpen) SP_LINE_BORDER else Color.Transparent)
                    .clickable { menuOpen = !menuOpen }
                    .semantics { contentDescription = tx.sp_aria_more_status_start_over }
                    .padding(horizontal = 8.dp, vertical = 2.dp))
            saveUi()
        }
    }

    // The line that STAYS on screen when the saved prep could not be read whole (slice 2): never behind ⋮.
    val openedLine: @Composable () -> Unit = {
        prepNote?.let { Text(it(tx), color = SP_AMB, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 4.dp)) }
    }

    // ---- THE PARENT: the faces as text tabs, two rows, the open one white and bold over a 3 dp gold bar
    val tabsUi: @Composable () -> Unit = {
        rev    // read: a drag only bumps rev, and the ✓ on a face that just closed must follow it live
        val rowH = StepRoute.tabRowDp(land).dp
        Column(Modifier.fillMaxWidth()) {
            // (a single photo is ONE surface: its own tab, named Photo, and the room export's handle beside it -- no
            // other face and no Plan; DESIGN-imagemeter §35)
            for (row in if (single) listOf(listOf(SurveyPrep.PHOTO_SURFACE)) else StepRoute.TAB_ROWS) {
                Row(Modifier.fillMaxWidth().height(rowH).drawBehind {
                    drawLine(SP_LINE_BORDER, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), strokeWidth = 1f)
                }) {
                    for (t in row) {
                        val tick = StepRoute.tabTick(t, StepRoute.isFace(t) && prep.surface(t).done())
                        // a face squared from its reference says so under its name, "Ref 905 × 2053" (v52 slice 12) --
                        // shown or hidden on the faces, since it squares the face either way
                        val refT = if (t in SurveyPrep.SURFACES) SurveyRef.tabText(tx, prep.surface(t)) else null
                        // WHAT IS STILL TO MEASURE ON THE FACE (port 63 slice M2; DESIGN-imagemeter §9): a small amber count
                        // after its name, in every step -- the ONE visible count; none when nothing is left, nothing is
                        // asked, or after Survey (MeasureFlow.tabLeft). The ✓ keeps its one meaning: four lines set.
                        val left = if (StepRoute.isFace(t)) ab(t).let { z -> MeasureFlow.tabLeft(prep, t, quoteStage, z[0], z[1]) } else 0
                        // the guided tour's `tab:<tab>` anchor (port 61c §31), in the dialog's own window
                        SpTab(SurveyPrep.photoName(tx, prep, t) ?: StepRoute.tabName(tx, t), tab == t, tick,
                            Modifier.weight(1f).fillMaxHeight().tourAnchor("tab:$t", TourState.HOST_SURVEY),
                            ref = refT, land = land, left = left) { showTab(t) }
                    }
                    // THE ROOM EXPORT'S HANDLE (14 Dec 2026; DESIGN-imagemeter §32): the free fourth place of the second
                    // row, after PLAN. It is no tab of the room -- it opens the export sheet over whichever tab is open,
                    // and fires nothing: a file is written only by a button under the preview
                    if (row.size < StepRoute.TAB_ROWS[0].size)
                        SpTab(tx.common_export, false, false, Modifier.weight(1f).fillMaxHeight(), land = land) { expOpen = true }
                }
            }
        }
    }

    // ---- THE CHILD: the open face's steps, "Front wall ·" then numbered 20 dp circles joined by thin lines. No step
    // has a tap of its own: every press on the strip (and under it, see routeToStep) goes through StepRoute.stepFor.
    val stripUi: @Composable () -> Unit = {
        val ci = StepRoute.routeIndex(mode)
        Row(Modifier.fillMaxWidth().height(StepRoute.stripDp(land).dp)
            .onGloballyPositioned { stripAt = it.positionInRoot() }
            .pointerInput(Unit) { routeToStep({ stripAt }, { x, y -> routeS(x, y) }, { k -> goStepS(k) }) }
            .padding(start = 2.dp, end = 2.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(StepRoute.stripFace(tx, tab, SurveyPrep.photoName(tx, prep, tab)),
                color = SP_MUTED, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false,
                modifier = Modifier.padding(end = 6.dp))
            // THE THREE STEPS (port 63 slice I1): 1 · Lines, 2 · Mark, 3 · 360 -- those the phase shows, each keeping its
            // own number (PhaseTools.routeSteps; port 62 slice L4)
            // (a single photo has no 3 · 360: there is no 360 to turn; DESIGN-imagemeter §35)
            PhaseTools.routeSteps(quoteStage).filter { turns || it != StepRoute.PANO }.forEachIndexed { n, k ->
                val i = StepRoute.routeIndex(k)
                if (n > 0) Box(Modifier.weight(1f).height(1.5.dp).background(SP_JOIN))
                val on = i == ci
                val past = ci >= 0 && i < ci
                val lab = StepRoute.routeLabel(tx, i)
                Row(Modifier.height(if (land) 22.dp else 26.dp)
                    .onGloballyPositioned { stepBoxes[k] = it.boundsInRoot() }
                    // the guided tour's `mode:<step>` anchor (port 61c §31)
                    .tourAnchor("mode:$k", TourState.HOST_SURVEY)
                    .semantics(mergeDescendants = true) {
                        contentDescription = lab
                        role = Role.Tab
                        selected = on
                        onClick(label = lab) { goStepS(k); true }
                    }
                    .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) SP_GOLD else Color.Transparent)
                        .border(1.5.dp, if (on) SP_GOLD else if (past) SP_PAST else SP_RING, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = if (on) Color(0xFF14160F) else if (past) Color(0xFFD9CFA5) else SP_TAB,
                            fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    if (on) Text(StepRoute.routeName(tx, k), color = SP_GOLD, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, softWrap = false)
                }
            }
        }
    }

    // the surface's title is a caption ABOVE the photo, never on it; it takes part in the strip's touch area. The lines'
    // padlock (slice 8) moved from its right end into 1 · Lines' Size from row with slice 12, beside the reference's own
    // padlock and its eye, where the prototype has it (sp.js 1512-1514, ct52 X4)
    val caption: @Composable () -> Unit = {
        rev    // read: the size follows the reference's W × H and corners
        val ab0 = ab(tab); val tags = SurveyPrep.sizeTag(tab)
        val faceName = SurveyPrep.photoName(tx, prep, tab) ?: SurveyPrep.NAME[tab]?.let { Masters.surface(tx, it) } ?: tab
        Row(Modifier.fillMaxWidth().onGloballyPositioned { capAt = it.positionInRoot() }
            .pointerInput(Unit) { routeToStep({ capAt }, { x, y -> routeS(x, y) }, { k -> goStepS(k) }) },
            verticalAlignment = Alignment.CenterVertically) {
            // 2 · Mark's caption is the face, the two axis letters and the size: no word of its own, in either language.
            // A SINGLE PHOTO NOBODY HAS SQUARED says its name alone: its frame is a stand-in, and a size worked out
            // from it would be a figure nobody measured (Amit, 16 Nov 2026; DESIGN-imagemeter §35)
            Text(if (mode == StepRoute.LINES) tx.sp_x_set_four_lines_2(faceName)
                 else if (mode == StepRoute.PANO) Pano360.caption(tx, tab)
                 else if (SurveyPrep.photoNominal(prep, tab)) faceName
                 else "$faceName · ${tags.first} ${ab0[0].roundToInt()} × ${tags.second} ${ab0[1].roundToInt()}",
                color = SP_FG, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 6.dp, top = 3.dp, bottom = 3.dp))
        }
    }

    // THE NOTE AND THE SNACKBAR over the bottom of the photo, the note above the snackbar: neither
    // costs any height (v52 slice 8 keeps slice 7's dp budget). UNDO undoes the change the snackbar names.
    // THE BAND IN LANDSCAPE lies over the foot of the left column -- the photo or the drawing -- so the
    // right-hand column loses no height (port 62 slice L4; phase54.css 1269-1270); the note and the snackbar are drawn
    // after it, over it, as the prototype stacks them. In portrait it is the screen's first line, over the bar.
    // THE LAYER ROW (Layers on a photo) takes the phase band's place: the one layer chip (17 Dec 2026) and the room's
    // state; while an item is picked, the GOLD BOX -- its id and ▸ over `code · name` -- takes the chip's place and the
    // chip shrinks to its dot and count (Amit, 18 Dec 2026: "user should use top golden box of id being displayed";
    // choice 10, DESIGN-imagemeter §37); its tap opens the item's ONE sheet. The picked item's id is MarkIds', worked
    // out here from the room's code (§36). `prep` is edited in place, so rev is read here AND handed in: the row reads
    // it too, or Compose skips it (§36).
    val layerRow: @Composable (Modifier) -> Unit = { m ->
        rev // read on purpose: `prep` is edited in place, so this read is what recomposes the row after every edit
        val picked = pick.picked?.let { Layers.entry(prep, it) }
        SpLayerRow(prep, rev, tab, layerView, picked, picked?.let { MarkIds.of(prep, roomCode, photoNo)[it.id] },
            roomFreeze, projectE, land,
            onView = { switchView(it) },
            onItem = { pick.picked?.let { if (Layers.entry(prep, it) != null) { touched(); itemSheet = it } } },
            onRoom = { openRoom() }, modifier = m)
    }
    val bandOver: @Composable BoxScope.() -> Unit = {
        if (land) {
            if (Features.LAYERS) layerRow(Modifier.align(Alignment.BottomCenter))
            else SpPhaseBand(band, true, Modifier.align(Alignment.BottomCenter))
        }
    }
    val notesOver: @Composable BoxScope.() -> Unit = {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            note?.let { SpNote(it, Modifier) }
            snackText?.let { t -> SpSnack(t, snackUndo, Modifier.fillMaxWidth()) { if (snackText != null && snackUndo && hist.size == snackHist) { hideSnack(); undo() } else hideSnack() } }
            // THE REASON DELETE IS OFF STANDS IN VIEW (Amit, 16 Dec 2026: "its confusing when i can delete and when can
            // not"; ToolBar.deleteLine): while the bar is up and the picked item cannot be deleted, one line says why
            // without a tap -- the lowest line over the photo, next to the bar; in landscape it stands clear of the
            // layer row, which lies over the photo's foot there (36 dp, less this column's 8 dp, and 2 dp of air)
            rev    // read: a lock, a move between layers and a change of state each change the reason
            if (barUp) ToolBar.deleteLine(tx, prep, pick.picked, quoteStage)?.let {
                SpNote(it, Modifier.padding(bottom = if (land && Features.LAYERS) 30.dp else 0.dp))
            }
        }
    }

    // ---- THE PHOTO, with all the height the controls leave (1 · Lines and 2 · Mark; 3 · 360 is the 360 itself)
    val photoPane: @Composable ColumnScope.() -> Unit = {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // FINE MOVE AS IT STANDS THIS FRAME (NudgePad.after): its pad is drawn last, below, and the photo draws the
            // part it nudges SOLID (NudgePad.solid) -- null the moment its item is no longer picked and held
            val fineNow = if (marking) NudgePad.after(prep, pad, pick, quoteStage) else null
            // 1 · Lines: the wall's cut, drawn at its offset, fitted to the surface its lines enclose and 12° beyond its
            // corners (sp.js fitRectFor); 2 · Mark: the squared face, fitted whole
            val cut = if (mode == StepRoute.LINES) views[tab] else null
            val img: Bitmap? = if (mode == StepRoute.LINES) cut?.bmp else rectOf(tab)?.bmp
            val fitTo: DoubleArray? = cut?.let { c -> SurveyPrep.fitRectFor(tab, prep.surface(tab).lines, frameOf(tab)?.q, c.ext) }
            if (mode == StepRoute.PANO) {
                // 3 · 360 (v52 slice 17): the same marks on the 360 itself, edited through the same functions as 2 · Mark.
                // Nothing is ever gold there (Pick.goldOk), so it is handed no reading being taken.
                // ... the layer shown alone, as on 2 · Mark (seen(); the 360 draws no layer colours)
                Sp360(Modifier.fillMaxSize(), previewPano, p3Look, tab, rev, seen(), roomSize, selNow(), pick.gold, tool,
                    mdrag, area, areaS, kdraft, SurveyGuide.now(mdrag, endG, areaS, area, tool, kdraft), grid, p3Actions,
                    // the screen's one freeId: the 360 works a mark's free corners out from it and the selection (slice Q2)
                    freeId = freeId,
                    // the unit its read figures are written in (PhotoUnit; §28)
                    inch = inch,
                    // the photo shown, dimmed or hidden: one switch with 2 · Mark (PhotoShow; §30)
                    photo = photo, onPhoto = { photo = PhotoShow.next(photo); rev++ },
                    // the wish armed from the + strip, named on the chip (§35)
                    wish = wishOn,
                    stage = quoteStage, asPicked = asPicked, onAs = { cycleAs() })
            } else if (mode != StepRoute.LINES && frameOf(tab) == null) {
                // A FACE WHOSE FOUR LINES DO NOT CLOSE CANNOT BE SQUARED: it says so, where a picture that never comes kept
                // a spinner turning. (2 · Mark falls to 1 · Lines on such a face -- PhaseTools.routeMode -- so this is
                // only ever a frame's worth, while the fall is made.)
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                    Text(tx.sp_x_set_four_lines(SurveyPrep.photoName(tx, prep, tab) ?: SurveyPrep.NAME[tab]?.let { Masters.surface(tx, it) } ?: tab), color = SP_MUTED,
                        fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
                }
            } else if (img == null) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                SpPhoto(
                    modifier = Modifier.fillMaxSize(),
                    img = img, ox = (cut?.ox ?: 0).toDouble(), oy = (cut?.oy ?: 0).toDouble(), fitTo = fitTo,
                    tab = tab, mode = mode, rev = rev,
                    // LAYERS: 2 · Mark draws the layer shown (seen()); 1 · Lines draws the room's lines, every mark as before
                    prep = if (mode == StepRoute.LINES) prep else seen(), ab = ab(tab), frame = frameOf(tab), rect = rectOf(tab),
                    sel = selNow(), pick = pick, scene = scene(),
                    // WHETHER A MARK'S FOUR CORNERS ARE FREE (port 63 slice Q2): the one value, for the press and the painter
                    free = freeNow(),
                    // port 63 slice I1: what a TAP on the photo with nothing to place does is Pick.tap's -- a figure turns
                    // gold (the gold one opens the keypad), an item's body is picked and held, a handle of the held item
                    // becomes the part last touched, empty photo lets the pick go or leaves the gold alone -- and, slice
                    // I2b, A TAP ON THE PICKED ITEM'S CODE CHIP OPENS ITS PANEL (Pick row 7: Pick.Out.options)
                    onTap = { hit, line ->
                        val o = Pick.tap(scene(), pick, hit, line)
                        took(o, body = NudgePad.onBody(hit, line))
                        if (o.options) pick.picked?.let { pid -> openPanel(pid) }
                    },
                    // a handle of the held item pressed -- a tab, a corner, an end: that part is the one last touched,
                    // and the one Fine move's pad nudges while it is up (Pick.handle)
                    onHandle = { pt -> took(Pick.handle(pick, pt)) },
                    // what the drawing found of the picked item -- its box, its chip -- and where the open panel's top is,
                    // from which the photo lifts so the item stays in view above it (PhotoLift)
                    shown = shown, panelTop = { panelTop },
                    // Fine move, while its pad is up: the photo draws the part it nudges solid (NudgePad.solid)
                    fine = fineNow,
                    // the keypad's uncommitted digits for the gold plate; the hollow glyph while the laser is not ready;
                    // the plate that has just taken a reading; and the bump that pans to a gold figure off screen
                    live = MeasurePad.live(padNow()),
                    laserReady = LaserChip.ready(link()), ring = ring, walked = walked,
                    onLineGrab = { g -> lineSel = g; rev++ },
                    onBeforeChange = { snapshot() },
                    onMoved = { rev++ },
                    // a drag that ended may have changed what the picked item asks: the gold follows (Pick.reshaped)
                    onChanged = { changed(); reshaped() },
                    stepAt = { x, y -> routeS(x, y) },
                    onStep = { k -> goStepS(k) },
                    tool = tool,
                    onPlace = { t, mx, my -> placeMark(t, mx, my) },
                    // ✕ on the chip: a chain half drawn is DROPPED, not plotted (sp.js d.cancel), then back to Select
                    onTool = { t -> kdraft = null; pickTool(t) },
                    // a long press on an item: picked and held at the press, its panel when the finger lifts
                    onLongPress = { mid -> longPressed(mid) },
                    onOptions = { mid -> longLifted(mid) },
                    onRefuse = { code -> refuse(code) },
                    onLinesLocked = { say(SurveyPrepEdit.linesRefusal(tx)) },
                    onRevert = { revertPress() },
                    drag = mdrag, area = if (areaS == tab) area else null,
                    onDragStart = { d -> mdrag = d; rev++ },
                    onDragMove = { rev++ },
                    onDragEnd = { d -> endDrag(d) },
                    onDragCancel = { mdrag = null; rev++ },
                    onAreaTap = { mm, near, dbl -> areaTap(mm, near, dbl) },
                    onTapeTap = { say(SurveyMeas.tapeTap(tx)) },
                    // v52 slice 11: the chain being drawn, its taps, a second finger, its end (a double tap or ✓), a pick
                    chain = kdraft,
                    onChainPress = { mm, tol -> chainPress(mm, tol) },
                    onChainMove = { i, mm, tol -> chainMove(i, mm, tol) },
                    onChainCancel = { i -> chainCancel(i) },
                    onChainFinish = { kdraft?.let { finishChain(it) } },
                    guide = SurveyGuide.now(mdrag, endG, areaS, area, tool, kdraft),
                    grid = grid,
                    onGrid = { grid = !grid; rev++ },
                    // the photo shown, dimmed or hidden behind the marks, kept as grid is (PhotoShow; §30)
                    photo = photo, onPhoto = { photo = PhotoShow.next(photo); rev++ },
                    onEndGuide = { g -> endG = g; rev++ },
                    onSay = { t -> say(t) },
                    // a finger on the photo: the next touch takes a note that stayed; and when it lifts, a reading that
                    // landed under it moves the gold on (released, through the effect on sheetOrFinger below)
                    onBusy = { b -> photoBusy = b; if (b) touched() },
                    // a finger on the photo with the + strip open closes the strip and does nothing else (stripTouch)
                    swallow = { stripTouch() },
                    // the unit the read figures are written in (PhotoUnit), and where AIM / FIRE stand while they do:
                    // no figure is laid under them (DESIGN-imagemeter §28)
                    inch = inch, keepOut = if (aimShown) aimAt else null,
                    // LAYERS ON A PHOTO: a wish's and a vendor mark's colour, ❄ while frozen, the open revision's + / ~,
                    // and the answers lost (struck) -- an answer given back since is no longer struck
                    look = if (Features.LAYERS) Layers.Look(layerView, roomFreeze.frozen, openChanges?.let { RoomFreeze.tags(it) } ?: emptyMap(),
                        ((openChanges?.let { RoomFreeze.cleared(it) } ?: emptySet()) + lostIds) - Layers.answeredIds(prep)) else null,
                    // the wish armed from the + strip, named on the chip (§35)
                    wish = wishOn,
                    // port 62 slice L4: the phase -- which marks may be changed, and the chip's "as …"
                    stage = quoteStage, asPicked = asPicked, onAs = { cycleAs() })
            }
            bandOver()
            notesOver()
            // AIM AND FIRE (Amit, 4 Dec 2026; AimFire; DESIGN-imagemeter §28): floating on the photo, lower right, lifted
            // clear of the note and the undo line at its foot (AimFire.LIFT_DP) -- above the toolbar, and away from Undo
            // and Delete, which are the toolbar's. Only while AimFire.shown: never with the keypad up, never under the
            // second row, the + strip, the panel or Fine move's pad. Drawn after the photo: they take a press before it.
            if (aimShown) SpAimFire(aim, Modifier.align(Alignment.BottomEnd), { at -> aimAt = at },
                onAim = { aimDo(AimFire.Event.AIM) }, onFire = { aimDo(AimFire.Event.FIRE) })
            // FINE MOVE'S PAD (port 63 slice I2b; NudgePad; DESIGN-imagemeter §6): over the photo -- or the 360 -- in the
            // bottom corner farthest from the item, 8 dp in (NudgePad.box), and only while he is using it: gone the
            // moment its item is no longer picked and held (NudgePad.after -- fineNow, asked at the top of this box as
            // well as at every event), so it is never drawn a frame too long. Drawn LAST: its cells take a press before
            // the photo does.
            if (fineNow != null) {
                SpNudgePad(fineNow, Modifier.align(if (fineNow.corner == NudgePad.Corner.LEFT) Alignment.BottomStart else Alignment.BottomEnd)) { k -> finePress(k) }
            }
        }
    }

    // EXPORT (v52 slice 14a, item 10): the drawing shown, on its own A4 sheet (SurveyExport: 1:50 or the first coarser
    // 1:10n that fits, the title block 'Drawing <DTITLE>', the two footnotes), saved to Downloads as SVG or PDF and
    // shared -- only ever because a button on the export bar was pressed, never on Save or sync. The file is named from
    // the client's initials, the room's token and the project's code (SurveyExport.exportName); the phone says what it
    // saved in the snackbar (the prototype's "On the phone this saves …" note is the prototype's alone).
    fun planName(): String = SurveyExport.exportName(clientInitials, SurveyExport.roomToken(title), projectCode, planV)
    /** The drawing shown, on its sheet, from the prep and the room size as they stand NOW (main thread; it is cheap).
     *  Of the prep's marks the sheet draws THE ROOM AS SURVEYED -- it is saved and shared -- which SurveyExport.sheet
     *  decides (SheetMarks.prep; port 62, the L2 review): this screen's Plan tab draws the prep itself, or the layer
     *  the chip shows (seen(); §37). */
    fun planSheet(): SurveyExport.Sheet =
        SurveyExport.sheet(planV, prep, roomSize[0], roomSize[1], roomSize[2],
            SurveyExport.Meta(clientInitials, projectCode, title, captureDate,
                SurveyExport.drawn(LocalDate.now(ZoneId.of("Asia/Kolkata")))), SurveyPlan.roomName(title))
    /**
     * SVG or PDF: saved to Downloads (and kept privately), the snackbar naming what Downloads called it. Share
     * ([thenShare]): the sheet as it stands now, written to the private copy ONLY -- never an older file, so a mark moved
     * or a figure keyed since the last save is in what is sent, and sharing never piles copies into Downloads.
     */
    /** A save or a share that failed: "Not shared: {why}" (sp.msg.not_shared_x), or the fragment "Not saved: " (sp.msg.not_saved)
     *  and the why -- a PlanSave.Refused rendered with the live tx (M3c), any other Throwable the system's own words,
     *  which stay the system's -- the prototype's fragment carries the colon (the card, 28 Oct 2026). */
    fun exportFailed(thenShare: Boolean, e: Throwable) {
        val why = if (e is PlanSave.Refused) PlanSave.text(tx, e.kind, e.file) else e.message ?: e.javaClass.simpleName
        snack(if (thenShare) tx.sp_msg_not_shared_x(why) else tx.sp_msg_not_saved + why, undo = false)
    }
    fun exportPlan(ext: String, thenShare: Boolean) {
        if (planBusy) return
        // the sheet is built here, on the main thread, from the prep as it stands; only the bytes and the files are not
        val sheet = runCatching { planSheet() }
            .getOrElse { e -> exportFailed(thenShare, e); return }
        planBusy = true
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = if (ext == PlanExport.SVG) PlanExport.svgBytes(sheet) else PlanExport.pdfBytes(sheet)
                    if (thenShare) PlanExport.keepOnly(context, id, sheet.name, ext, bytes)
                    else PlanExport.save(context, id, sheet.name, ext, bytes)
                }
            }
            planBusy = false
            r.onSuccess { sv ->
                if (thenShare) runCatching { PlanExport.share(context, sv, tx.export_share_x(sv.file.name)) }
                    .onFailure { e -> snack(tx.sp_msg_could_not_share_x_x(file = sv.shown, why = e.message ?: e.javaClass.simpleName), undo = false) }
                else { planSaved = sv; snack(tx.sp_msg_saved_x_downloads(sv.shown), undo = false) }
            }.onFailure { e ->
                // a failed save says nothing about what Share should send: forget the last one
                if (!thenShare) planSaved = null
                exportFailed(thenShare, e)
            }
        }
    }
    /** Share: the drawing as it stands now, in the format last saved for it, else as a PDF (SurveyExport.shareExt). */
    fun sharePlan() = exportPlan(SurveyExport.shareExt(planSaved?.file?.name, planName()), thenShare = true)

    // ---- THE ROOM EXPORT (Amit, 1 Dec 2026: "Export is very important"; DESIGN-imagemeter §32): one sheet -- which
    // document, which surfaces, PDF or pictures -- then a preview, and a file only when Save to Downloads or Share is
    // pressed under the preview. Which marks and words a document carries is RoomExport's in :pano; the photos and the
    // bytes are RoomExportWriter's; the files go out through PlanExport like the Plan tab's drawing. Everything here is
    // made from what the phone holds: no S5 read, and nothing is sent.
    /** Leave the export sheet: back to the tab it was opened over, or -- opened by the room screen's chip -- out of
     *  survey prep the way ← goes. Never while a preview or a file is in the making. */
    fun expClose() { if (expBusy == null) { if (exportOnly) back() else expOpen = false } }
    /** Leave the preview for the sheet, whose choices stand. Never while a file is in the making. */
    fun expBack() { if (expBusy == null) { expView = null; expPhoto = null } }
    /** Show page [i] of the preview: its words at once, its photo when it has been squared off the main thread -- one
     *  photo at a time, and only the page still shown gets its photo, at the side still asked for. Where that side
     *  cannot be made the photo is made at the preview's own lighter one, so its place is empty only while it is being
     *  made or where it can be made at neither (DESIGN-imagemeter §33 z3). [keep] leaves the photo shown until the new
     *  one lands: the same page, made again sharper -- and shown still if none can be made. */
    fun expShow(pv: SpExpView, i: Int, keep: Boolean = false) {
        expAt = i
        if (!keep) expPhoto = null
        val slot = pv.made.pages.getOrNull(i)?.photo ?: return
        // the photo is of the file this page belongs to: its document, the marks its reader is shown (All: several)
        val of = pv.fileAt(i)
        val side = expSide
        scope.launch {
            val b = withContext(Dispatchers.Default) {
                fun at(px: Int): Bitmap? = runCatching {
                    RoomExportWriter.photo(previewPano, of.doc, pv.prep, of.shown, pv.room, slot.surface, px)
                }.getOrNull()
                at(side) ?: if (side != RoomExportWriter.PREVIEW_SIDE) at(RoomExportWriter.PREVIEW_SIDE) else null
            }
            if (expView === pv && expAt == i && expSide == side && (b != null || !keep)) expPhoto = b
        }
    }
    /** The page was zoomed (the export's zoom, 15 Dec 2026; DESIGN-imagemeter §33): its photo is made again at the
     *  file's own side -- the marks, codes and figures painted into it as large as the file has them, squared from the
     *  same light 360 so one photo of 4 MB at most is held -- and so is every page turned to until the next preview. */
    fun expZoom(pv: SpExpView) {
        if (expSide == RoomExportWriter.FILE_SIDE) return
        expSide = RoomExportWriter.FILE_SIDE
        expShow(pv, expAt, keep = true)
    }
    /**
     * Preview: the pages of [doc] for the room as it stands, laid out off the main thread. Nothing is written. The
     * pages, every photo and the file itself are made from ONE COPY of the prep, taken here on the main thread: the
     * prep is edited in place, and a laser reading can land while the sheet is up -- so the file is the preview, and
     * nothing read in the background changes under its reader.
     *
     * [RoomExport.ALL] (16 Dec 2026, "One tap, separate files"; §34) is every document that can be made of that same
     * copy, each on the surfaces its own choice starts with: the preview turns through the pages of all of them, and
     * Save or Share writes one file a document. A document with no page is not among them. The set goes by the
     * room's name, as the sheet's head has it; one document by its file's.
     */
    fun expPreview(doc: String, surfaces: List<String>, trade: String?, pictures: Boolean) {
        if (expBusy != null) return
        val room = RoomExport.Room(clientInitials, projectCode, title, captureDate, roomSize[0], roomSize[1], roomSize[2],
            roomFreeze, maxOf(projectE, roomFreeze.estimate), roomCode, photoNo)
        val of = prep.copy()
        val all = doc == RoomExport.ALL
        val parts = if (all) RoomExport.allOf(of, room.freeze, room.estimate, trade, room.l, room.w, room.h) else listOf(doc to surfaces)
        val name = if (all) SurveyPlan.roomName(title) else RoomExport.name(doc, room, trade)
        expBusy = tx.export_making_x(name)
        scope.launch {
            val r = withContext(Dispatchers.Default) {
                runCatching {
                    SpExpView(parts.map { (d, on) ->
                        SpExpFile(RoomExportWriter.made(d, of, room, on, trade), d, RoomExport.photoPrep(d, of, room, on, trade))
                    }.filter { it.made.pages.isNotEmpty() }, name, of, room, pictures)
                }
            }
            expBusy = null
            r.onSuccess { pv ->
                if (pv.made.pages.isEmpty()) snack(tx.refuse_export_nothing_export_no_marks, undo = false)
                else { expView = pv; expSide = RoomExportWriter.PREVIEW_SIDE; expShow(pv, 0) }
            }.onFailure { e -> exportFailed(false, e) }
        }
    }
    /**
     * Save to Downloads, or Share ([thenShare]): the file is made HERE, when its button is pressed, from the same pages
     * the preview shows -- off the main thread, each surface's photo squared from the capture's own 360. A PDF is one
     * file; pictures are one JPEG a page, every one of them made before the first is written. Share writes the private
     * copies only, as the Plan tab's Share does, so sharing never piles copies into Downloads. A SET OF PICTURES IS SAVED
     * WHOLE OR NOT AT ALL (the review of the room export, finding 4; DESIGN-imagemeter §32.5): when one of them will not
     * be written, the pictures this press has already put in Downloads are taken out again before "Not saved" is said.
     *
     * `All` (16 Dec 2026; §34) writes its files ONE DOCUMENT AFTER ANOTHER -- each as its single choice writes it, a
     * document's pictures all made before its first is written -- and the whole press is saved whole or not at all:
     * when a later file will not be made or written, every file this press has already put in Downloads is taken out.
     */
    fun expFile(pv: SpExpView, thenShare: Boolean) {
        if (expBusy != null) return
        expBusy = tx.export_making_x(pv.made.name)
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val pano = RoomExportWriter.pano(panoPath, previewPano)
                    fun keep(name: String, ext: String, bytes: ByteArray): PlanExport.Saved =
                        if (thenShare) PlanExport.keepOnly(context, id, name, ext, bytes)
                        else PlanExport.save(context, id, name, ext, bytes)
                    val kept = mutableListOf<PlanExport.Saved>()
                    try {
                        for (f in pv.files) {
                            fun photoOf(page: RoomExport.Page): Bitmap? = page.photo?.let {
                                RoomExportWriter.photo(pano, f.doc, pv.prep, f.shown, pv.room, it.surface, RoomExportWriter.FILE_SIDE)
                            }
                            if (!pv.pictures)
                                kept.add(keep(f.made.name, PlanExport.PDF, RoomExportWriter.pdfBytes(f.made) { photoOf(it) }))
                            else {
                                val jpegs = f.made.pages.map { page ->
                                    val photo = photoOf(page)
                                    try {
                                        RoomExport.pictureName(f.made, page) to
                                            RoomExportWriter.pictureBytes(page, photo, RoomExportWriter.PICTURE_W, RoomExportWriter.JPEG_QUALITY)
                                    } finally { photo?.recycle() }
                                }
                                for ((name, bytes) in jpegs) kept.add(keep(name, PlanExport.JPG, bytes))
                            }
                        }
                        kept
                    } catch (e: Throwable) {
                        PlanExport.unsave(context, kept)
                        throw e
                    }
                }
            }
            expBusy = null
            r.onSuccess { saved ->
                if (thenShare) runCatching {
                    PlanExport.shareMany(context, saved, tx.export_share_x(if (saved.size == 1) saved[0].file.name else pv.made.name))
                }.onFailure { e ->
                    snack(tx.sp_msg_could_not_share_x_x(file = pv.made.name, why = e.message ?: e.javaClass.simpleName), undo = false)
                }
                else snack(when {
                    saved.size == 1 -> tx.sp_msg_saved_x_downloads(saved[0].shown)
                    // All: the separate files of several documents -- PDFs, or every picture of every one of them
                    pv.files.size > 1 -> tx.export_room_saved_files_x_x(n = saved.size.toString(), name = pv.made.name)
                    else -> tx.export_room_saved_pictures_x_x(n = saved.size.toString(), name = pv.made.name)
                }, undo = false)
            }.onFailure { e -> exportFailed(thenShare, e) }
        }
    }
    // over the drawing: the export overlay when open (the whole pane, as v42.css .planx), and over it the note and the
    // snackbar as over a photo (notesOver), lifted clear of the overlay's buttons
    val planOver: @Composable BoxScope.() -> Unit = {
        bandOver()
        if (planExp) {
            val sheet = remember(planV, rev, prep, roomSize, title, clientInitials, projectCode, captureDate) { runCatching { planSheet() }.getOrNull() }
            SpPlanExport(sheet?.name ?: planName(), sheet, planBusy, Modifier.matchParentSize(),
                onSvg = { exportPlan(PlanExport.SVG, thenShare = false) },
                onPdf = { exportPlan(PlanExport.PDF, thenShare = false) },
                onShare = { sharePlan() },
                onClose = { planExp = false })
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = if (planExp) 56.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            note?.let { SpNote(it, Modifier) }
            snackText?.let { t -> SpSnack(t, snackUndo, Modifier.fillMaxWidth()) { if (snackText != null && snackUndo && hist.size == snackHist) { hideSnack(); undo() } else hideSnack() } }
        }
    }
    // ---- THE PLAN TAB (v52 slice 13, items 10 and 11): the six drawings in one box with all the height the controls
    // leave -- nothing scrolls -- and the line under it naming the drawing. No step strip, no caption, and
    // no Clear this surface behind ⋮ (face is false here); the note and the snackbar sit over the drawing as over a photo.
    // LAYERS (§37; Amit, 18 Dec 2026: "When filtered using survey, why wish list mark type is also shown?"): the layer chip
    // stands over the Plan tab too, so the drawing and its mark count show the layer shown (seen()), as 2 · Mark does --
    // the Plan only draws, it edits nothing. Its Export drawing is still the room as surveyed (planSheet, SheetMarks).
    val planPane: @Composable ColumnScope.() -> Unit = {
        SpPlanPane(Modifier.weight(1f).fillMaxWidth(), seen(), roomSize, SurveyPlan.roomName(title), rev, planV, planFit, land,
            onView = { v -> planV = v }, overlay = planOver)
    }
    val planFoot: @Composable () -> Unit = {
        rev    // read: the mark count follows every change
        SpPlanFoot(SurveyPlan.infoOf(tx, planV, seen(), roomSize[0], roomSize[1], roomSize[2], SurveyPlan.roomName(title)),
            onExport = { planExp = true })
    }

    // ---- under the photo in 1 · Lines: EVERY LINE HAS ITS OWN CONTROLS, always there, in a compact panel (Amit,
    // 2026-10-10: "why not every line ... have its own control. currently i have to select it first ... lines are one
    // time settings"), then what is left to place
    val linesPanel: @Composable () -> Unit = {
        rev    // read: a line dragged into place updates 'Place: ...' and the bounded count while the finger is down
        val sfL = prep.surface(tab)
        val rf = SurveyRef.of(sfL)
        val refOnRow = rf?.on == true
        val boxH = if (land) 28.dp else 32.dp
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // THE SIZE FROM ROW (v52 slice 12, item 13; sp.js 1511-1514, ct52 X4): Edges · laser | Reference ▭, the lines'
            // padlock (icon only in portrait, and beside the eye in landscape, so both pills keep their whole label) and,
            // with the reference on and placed, its eye "Show on faces". "Size from" is dropped in landscape (v42.css).
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!land) Text(SurveyRef.sizeFrom(tx), color = SP_MUTED, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false,
                    modifier = Modifier.padding(start = 2.dp, end = 4.dp))
                SpPill(SurveyRef.edges(tx), !refOnRow, Modifier.weight(1f), square = true, compact = true,
                    padV = if (land) 5.dp else 7.dp) { setRefMode(false) }
                SpPill(SurveyRef.reference(tx), refOnRow, Modifier.weight(1f), square = true, compact = true,
                    padV = if (land) 5.dp else 7.dp) { setRefMode(true) }
                val eye = refOnRow && rf?.q != null
                if (sfL.done()) {
                    val lk = SurveyPrep.linesLocked(sfL)
                    SpLinesLock(lk, SurveyPrepEdit.linesState(tx, lk), SurveyPrepEdit.linesAction(tx, lk), iconOnly = !land || eye,
                        tall = if (land) 24.dp else 30.dp) { toggleLinesLock() }
                }
                if (eye && rf != null) SpRefEye(rf.shown, land) { toggleRefShown() }
            }
            // ITS W AND H (sp.js refrow2): each a box -- digits only, five at most -- with its own D2, whose reading is the
            // reference's figure and never a reading key; then its own padlock, cyan while unlocked
            if (refOnRow && rf != null) {
                // the face these boxes belong to, taken NOW (slice 12 review): a figure committed after a face change --
                // on focus loss, or as the box leaves -- goes to the face it was typed for, never the one now open
                val sRow = tab
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((k, v) in listOf("w" to rf.w, "h" to rf.h)) {
                        Text(k.uppercase(), color = SP_REF, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 14.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.width(14.dp))
                        SpRefField("$sRow|$k", v, SurveyRef.armed(refShot, sRow, k), Modifier.weight(1f).height(boxH)) { t ->
                            SurveyRef.typed(v, t)?.let { c -> setRefDimS(k, c.value, sRow) } }
                        SpD2(Modifier.height(boxH), small = true) { fireRef(k) }
                    }
                    if (rf.q != null) SpPadlock(rf.locked, SurveyRef.lockLabel(tx, tab, rf.locked), Modifier.height(boxH), offColour = SP_REF) {
                        toggleLock(SurveyRef.id(tab)) }
                }
                // what the reference measures the face at, against the laser -- or how to place it
                val (rt, amb) = SurveyRef.refText(tx, tab, prep, roomSize[0], roomSize[1], roomSize[2])
                Text(rt, color = if (amb) SP_AMB else SP_OK, fontSize = if (land) 10.sp else 11.sp, lineHeight = if (land) 12.sp else 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
            }
            for (k in SurveyPrep.SLOTS) {
                val col = Color(SurveyPrepDraw.argb(SurveyPrepDraw.LINE_COLOUR.getValue(k)))
                val h = k == "bottom" || k == "top"
                // the guided tour's `lines:row` anchor (port 61c §31): the FIRST nudge row, as the
                // prototype's resolver takes the first `.lrow`
                Row(Modifier.tourAnchor(if (k == SurveyPrep.SLOTS.first()) "lines:row" else null, TourState.HOST_SURVEY),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.width(74.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(col))
                        Spacer(Modifier.width(4.dp))
                        Text(SurveyPrep.lineName(tx, tab, k), color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp, maxLines = 2)
                    }
                    val bs = if (h) listOf("▼5" to -5.0, "▼1" to -1.0, "▲1" to 1.0, "▲5" to 5.0) // text:value glyphs and mm
                             else listOf("◀5" to -5.0, "◀1" to -1.0, "1▶" to 1.0, "5▶" to 5.0) // text:value glyphs and mm
                    for ((lab, v) in bs) SpButton(lab, Modifier.weight(1f), SP_LINE_BORDER, compact = true) { nudgeLine(k, v, 0.0) }
                    SpButton("↺", Modifier.weight(1f), SP_LINE_BORDER, compact = true) { nudgeLine(k, 0.0, -0.1) } // text:value glyph
                    SpButton("↻", Modifier.weight(1f), SP_LINE_BORDER, compact = true) { nudgeLine(k, 0.0, 0.1) } // text:value glyph
                }
            }
            // in landscape the status lives in ⋮, so the lines and the reference keep their room (tools52.css
            // .spv.land.lnmode #status, v52 slice 12): the right column holds the Size from rows without growing
            if (!land) Text(statusText, color = SP_MUTED, fontSize = 11.sp, lineHeight = 13.sp, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            if (openShape) Text(tx.refuse_sp_these_four_lines_do_3, color = SP_AMB, fontSize = 11.sp, lineHeight = 13.sp,
                modifier = Modifier.padding(start = 4.dp))
            // (a single photo has ONE surface: nothing "of 6" is said of it; DESIGN-imagemeter §35)
            if (!land && !single) Text(boundedText, color = SP_MUTED, fontSize = 10.sp, lineHeight = 12.sp, modifier = Modifier.padding(start = 4.dp))
        }
    }

    // ---- under the photo in 2 · Mark and 3 · 360 (port 63 slices I1 and I2b; DESIGN-imagemeter §2.1, §2.3, §14). NOTHING
    // HERE SHOWS A MEASUREMENT -- no bar, no figure box, no number, no word about a dimension -- BUT THE KEYPAD'S OWN
    // DISPLAY LINE, while he types (§34) -- and nothing here fires
    // the laser. What stands here is StepRoute.underMark's answer: the KEYPAD while it is open, and otherwise nothing --
    // the one toolbar is the screen's own foot (toolBar, below), in every phase. The picked item's name is its code chip on the photo; its Delete is the toolbar's cell after the
    // divider, and its padlock, its copy, its nudges and its shape are the toolbar's second row.
    val markPanel: @Composable () -> Unit = {
        rev    // read: the gold follows every change
        when (StepRoute.underMark(keypad = padOpen && pick.gold != null)) {
            // THE KEYPAD (DESIGN-imagemeter §5), WITH ITS ONE DISPLAY LINE (Amit, 16 Dec 2026: "it was not showing real
            // time numbers"; §34): the gold figure's name and the keypad's own text -- the digits as they are typed, on
            // the gold plate too. It is the ONE thing under the photo that shows a figure. Next ▸ stores and
            // moves the gold on as a reading does; ⌄ stores and hides it.
            StepRoute.Under.KEYPAD ->
                SpMeasurePad(land, padName(), padNow(), onKey = { k -> padPress(k) }, onNext = { nextFigure() }, onHide = { commitPad(); padOpen = false; rev++ })
            // THE ONE TOOLBAR'S PLACE (Amit, 1 Dec 2026: "Yes, this layout"): nothing is drawn HERE -- the toolbar is the
            // screen's own foot (toolBar, below; the far-right column in landscape), so the photo keeps this panel's
            // room. At Estimated and at Client approved nothing new is marked (port 62 slice L4): the band over the
            // screen says so, and the toolbar's Add and last type are grey there.
            StepRoute.Under.TOOLS -> Unit
        }
    }

    // THE ONE TOOLBAR (ToolBar; Amit, 1 Dec 2026): Add | the type used last · Undo · Redo · `▸` while a figure waits ·
    // ▲ Tools · the divider · Delete (the order of 3 Dec 2026: Delete last and alone). Delete takes ONE tap: the picked
    // item goes in one undo step and the line that says what went carries Undo (deleteMark); a Delete the model does not
    // allow is grey, and its tap says why (ToolBar.delete) -- the guard is not one rule weaker for being on the bar; the
    // reason also STANDS over the foot of the photo while such an item is picked (16 Dec 2026; notesOver, ToolBar.deleteLine).
    // Tools opens and shuts the second row with one tap; the row comes up alone, never beside the + strip or the menu.
    val toolBar: @Composable () -> Unit = {
        rev    // read: the cells follow every change
        val del = ToolBar.delete(tx, prep, pick.picked, quoteStage)
        // the last-type cell is lit by the tile on: an armed wish type's own, else the tool's (PlusBar.keyOf; §37)
        SpToolBar(tab, PlusBar.keyOf(tool, wishOn), land,
            last = PlusBar.last(spLastTool, tab),
            next = SurveyPrepPalette.nextSlot(tx, prep, tab, pick.gold, quoteStage, mode) { s -> ab(s) },
            canAdd = PhaseTools.can(PhaseTools.Tool.PALETTE, quoteStage),
            canUndo = hist.isNotEmpty(), canRedo = redoHist.isNotEmpty(), delete = del.state, rowOpen = rowOpen,
            plusOpen = moreOpen,
            onItem = { item ->
                // with a sheet up the bar under it does not undo, redo or delete behind it -- the guard barAct has
                val held = panel != null && (item == ToolBar.UNDO || item == ToolBar.REDO || item == ToolBar.DELETE)
                if (!held) {
                    when (item) {
                        ToolBar.ADD -> { menuOpen = false; rowOpen = false; moreOpen = !moreOpen }
                        ToolBar.LAST -> pickTool(PlusBar.last(spLastTool, tab))
                        ToolBar.UNDO -> undo()
                        ToolBar.REDO -> redo()
                        ToolBar.NEXT -> { moreOpen = false; rowOpen = false; nextFigure() }
                        ToolBar.DELETE -> when (del.state) {
                            ToolBar.DeleteState.READY -> pick.picked?.let { id -> deleteMark(id) }
                            ToolBar.DeleteState.GUARDED -> del.reason?.let { t -> say(t) }
                            ToolBar.DeleteState.NONE -> Unit
                        }
                        ToolBar.TOOLS -> { if (!rowOpen) { moreOpen = false; menuOpen = false }; rowOpen = !rowOpen }
                        else -> Unit
                    }
                }
            })
    }
    // THE SECOND ROW, opened by the toolbar's Tools: Lock · Duplicate · Fine move · Four corners (or Rectangle) ·
    // Lock all · Details · More. Seven cells always; the six that act on a pick are grey with nothing picked, More never.
    val toolRow2: @Composable (Modifier) -> Unit = { m ->
        rev    // read: the cells follow every change
        SpToolRow2(ToolBar.second(tx, prep, pick.picked, quoteStage, asPicked), land, m) { slot -> barAct(slot) }
    }

    // The sizes half: the status, then the laser L/W/H with its caption. Every Text carries its own line height, or it
    // inherits the theme's 24 sp line (bodyLarge) and the menu outgrows a landscape screen.
    val menuSizes: @Composable () -> Unit = {
        // sp.this_360 upper-cased, as the prototype's CSS draws its header (.spv .spmenu .mh text-transform: uppercase): THIS 360 as
        // the phone always drew it; uppercase() is a no-op on Devanagari, so हा 360 is untouched (M3a review)
        // A SINGLE PHOTO (Amit, 16 Dec 2026; DESIGN-imagemeter §35) is headed by its own name, and this half says nothing
        // of a room it does not have: no "squared to the laser size", no "of 6 surfaces", and NO ROOM SIZE -- none is
        // asked, shown or changed for it (his "it should not be mandatory"; its three are NaN, which nothing may round)
        Text((if (single) tx.common_photo_2 else tx.sp_this_360).uppercase(), color = SP_MUTED, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
        // ---- the status
        Column(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp)) {
            if (!single || mode == StepRoute.LINES) Text(statusText, color = SP_MUTED, fontSize = 12.sp, lineHeight = 15.sp)
            if (openShape) Text(tx.refuse_sp_these_four_lines_do_3, color = SP_AMB, fontSize = 12.sp, lineHeight = 15.sp)
            prep.outsideNote(tx, roomSize[0], roomSize[1], roomSize[2])?.let {
                Text(it, color = SP_OUT, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)) }
            if (!single) Text(boundedText, color = SP_MUTED, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 2.dp))
        }
        // ---- the laser sizes: a tap opens the size sheet under them (v51)
        if (!single) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { openLwh() }
            .onGloballyPositioned { c -> val b = c.boundsInRoot(); lwhRowBottom = b.bottom; lwhRowLeft = b.left }
            .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for ((k, v, cap) in listOf(Triple("L", roomSize[0], tx.sp_front_back), Triple("W", roomSize[1], tx.sp_left_right), Triple("H", roomSize[2], tx.sp_floor_ceiling))) { // text:value the laser's axis letters
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(k, color = SP_FG, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(v.roundToInt().toString(), color = SP_FG, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp, lineHeight = 20.sp)
                    }
                    Text(cap, color = SP_MUTED, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1)
                }
            }
            Text("✎", color = SP_MUTED, fontSize = 14.sp, lineHeight = 18.sp) // text:value glyph
        }
        if (!single) Text(tx.sp_laser_d2_readings_room, color = SP_MUTED, fontSize = 11.sp,
            lineHeight = 14.sp, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
    }
    // The actions half: the web lines (two lines at most each -- a list of web conflicts is cut, not grown), the
    // new-360 note, then Start over and Discard this 360, each still two taps.
    val menuActions: @Composable () -> Unit = {
        rev    // read: the clears' counts follow every change
        webState?.let { st ->
            // the line renders in the live language at draw time (UploadNote.statusLine, port 61c slice M2);
            // the colour reads the state and the ok flag, never the rendered string ("waiting" is the stored value)
            // (a public copy says how much of the room is there and why the rest is not, whole; PublicRooms.line)
            Text(roomLine?.first ?: UploadNote.statusLine(tx, st),
                color = if (st.ok && roomLine?.second != true) SP_OK else if (st.state == "waiting") SP_MUTED else SP_AMB, fontSize = 11.sp, lineHeight = 14.sp,
                maxLines = if (roomLine != null) 8 else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        }
        // a re-file by work S5 refused (FW2 review): the phone files the capture one way and S5 another until
        // the sweep's next ask lands -- said here, in S5's own words, not only in logcat
        refileRefused?.let { why ->
            Text(tx.app_not_refiled_web_x(why = why), color = SP_AMB, fontSize = 11.sp, lineHeight = 14.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        }
        readingsMsg?.let { (kind, m) ->
            // THE COLOUR READS THE KIND, never the text (M3b, critic note 3): a string compare against a
            // now-bilingual line is the two-answers fault in miniature
            Text(m(tx), color = when (kind) {
                com.malletcrafts.interiorestimate.pano.Readings.NoteKind.OK -> SP_OK
                com.malletcrafts.interiorestimate.pano.Readings.NoteKind.NOT_YET -> SP_MUTED
                com.malletcrafts.interiorestimate.pano.Readings.NoteKind.FAILED -> SP_AMB
            }, fontSize = 11.sp, lineHeight = 14.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        }
        // A NEW CAPTURE'S NOTE AND ITS DISCARD, ONLY WHILE IT IS NOT FILED (port 63 P2N; SaveStay.mayDiscard): once its first
        // ✓ Save has filed it -- or is filing it -- it is a kept capture, whose 360 file its row points at
        if (onDiscard != null && SaveStay.mayDiscard(saveMem)) {
            Text(tx.sp_new_360_keeps_room,
                color = SP_GOLD, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        }
        // ---- THE CLEARS (v52 slice 8, sp.js 1472-1477): this surface (not on the List tab) and the whole room, each two
        // taps, one ↶; what is locked is never counted and never taken
        val nS = SurveyPrepEdit.clearCount(prep, SurveyPrepEdit.SURF, tab); val kS = SurveyPrepEdit.lockedCount(prep, SurveyPrepEdit.SURF, tab)
        val nR = SurveyPrepEdit.clearCount(prep, SurveyPrepEdit.ROOM, tab); val kR = SurveyPrepEdit.lockedCount(prep, SurveyPrepEdit.ROOM, tab)
        // THE CLEARS AND START OVER ACT ON EVERY PHASE'S MARKS, so they are Survey's -- and an unread stage's (port 62
        // slice L4; the prototype's spBulk, index61c2.html 4239, 4264): in any other phase all three are HIDDEN
        val bulk = PhaseTools.bulk(quoteStage)
        if (bulk) {
            if (face) {
                SpTwoTap(SurveyPrepEdit.clearLabel(tx, SurveyPrepEdit.SURF, nS, kS, armedClear == SurveyPrepEdit.SURF),
                    armedClear == SurveyPrepEdit.SURF, nS > 0, land, SP_AMB) { clearTap(SurveyPrepEdit.SURF) }
                Spacer(Modifier.height(6.dp))
            }
            SpTwoTap(SurveyPrepEdit.clearLabel(tx, SurveyPrepEdit.ROOM, nR, kR, armedClear == SurveyPrepEdit.ROOM),
                armedClear == SurveyPrepEdit.ROOM, nR > 0, land, SP_AMB) { clearTap(SurveyPrepEdit.ROOM) }
            Spacer(Modifier.height(6.dp))
            // ---- start over, discard: each takes two taps. START OVER KEEPS WHAT IS LOCKED (v52 slice 8, sp.js 1683):
            // a locked surface's lines, every locked mark and its readings; everything else starts fresh
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, if (armed) SP_AMB else SP_LINE_BORDER, RoundedCornerShape(12.dp))
                .clickable {
                    if (!PhaseTools.bulk(quoteStage)) { armed = false; phaseRefuse(PhaseTools.refuseStartOver(tx)) }
                    else if (!armed) armed = true
                    else {
                        armed = false
                        // (a single photo starts over on ITS first lines, not on a room's wall lines; DESIGN-imagemeter §35)
                        val r = if (single) SurveyPrepEdit.startOverPhoto(prep, previewPano.width, previewPano.height)
                            else SurveyPrepEdit.startOver(prep, roomSize[0], roomSize[1], roomSize[2])
                        steps.clear(); lineSel = null; toolSet = SurveyPrepPalette.SEL; moreOpen = false
                        armedClear = null; menuOpen = false; hideSnack(); dropDrafts()
                        // ... and every mark past Existing, locked or not (port 62 slice L2): the note names those first
                        prep = r.prep; settled(); SurveyPrepEdit.startedOver(tx, r)?.let { say(it) }; changed()
                    }
                }.padding(if (land) 6.dp else 9.dp), contentAlignment = Alignment.Center) {
                Text(if (armed) SurveyPrepEdit.startOverArmed(tx) else SurveyPrepEdit.startOverLabel(tx),
                    color = if (armed) SP_AMB else SP_MUTED, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center)
            }
        }
        if (onDiscard != null && SaveStay.mayDiscard(saveMem)) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .border(1.dp, if (armedDiscard) Color(0xFFFF9B7A) else SP_LINE_BORDER, RoundedCornerShape(12.dp))
                .clickable { if (!armedDiscard) armedDiscard = true else { armedDiscard = false; onDiscard() } }
                .padding(if (land) 6.dp else 9.dp), contentAlignment = Alignment.Center) {
                Text(if (armedDiscard) tx.sp_tap_again_discard_360 else tx.common_discard_360,
                    color = if (armedDiscard) Color(0xFFFF9B7A) else SP_MUTED, fontSize = 13.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
    // ---- BEHIND ⋮ (sp.js 1412: "The status, the laser notes, Start over and Discard this 360 sit behind ⋮ in the top
    // bar"): what a non-scrolling screen cannot hold above the photo, one tap away. NOTHING IN IT SCROLLS: portrait is one
    // 300 dp column (~550 dp at its tallest with slice 8's two clears, of ~650 under the bar); landscape is two 264 dp
    // columns side by side, the sizes on the left (~258 dp at their tallest) and the web lines with the two clears, Start
    // over and Discard on the right (~260 dp with all armed: the clears' 68 dp paid for by the 20 dp drop and 6 dp
    // instead of 9 round each two-tap text), of the 286 dp under the bar -- so the two-tap actions are never below a fold.
    val menu: @Composable () -> Unit = {
        val shell = Modifier.clip(RoundedCornerShape(12.dp)).background(SP_CHIP)
            .border(1.dp, SP_LINE_BORDER, RoundedCornerShape(12.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }   // a tap inside never closes it
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)
        if (land) {
            Row(Modifier.widthIn(max = 560.dp).then(shell), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { menuSizes() }
                // no 20 dp drop to line up with the sizes since slice 8: the two clears took that height
                Column(Modifier.weight(1f)) { menuActions() }
            }
        } else {
            Column(Modifier.widthIn(max = 300.dp).then(shell)) {
                menuSizes()
                menuActions()
            }
        }
    }

    // A READING THAT LANDED UNDER A SHEET OR A FINGER MOVES THE GOLD ON AT THE RELEASE (Pick row 20; Landing.released):
    // asked whenever the last of them goes -- the panel, the + strip, the colour sheet, the export sheet, the finger on
    // the photo
    val held0 = sheetOrFinger()
    LaunchedEffect(held0) { if (!held0) released() }

    // THE SCREEN STANDS BETWEEN THE SYSTEM BARS ON ANDROID 15 AND LATER (21 Dec 2026, a tester's phone: the toolbar and
    // its + could not be seen; DESIGN-imagemeter §42). A full-size Dialog measures its content against Configuration's
    // screenWidthDp x screenHeightDp, which from API 35 count the status bar, the navigation bar and the cutout IN, while
    // its floating window is still laid out BETWEEN them -- so the foot of the screen, the 52 dp toolbar, fell outside
    // the window. The root is held to what the window gets: the window's bounds less the bars and the cutout. Not an
    // inset padding -- a window that stands clear of the bars is told of none, so it would pad by nothing -- and nothing
    // of the keyboard's (§31 stands as it is). Below API 35, the Mi A3 with them, Configuration already leaves the bars
    // out: nothing is added.
    val inBars: Modifier = remember(conf, dens) {
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            val px = BetweenBars.size(context)
            with(dens) { Modifier.sizeIn(maxWidth = px.width.toDp(), maxHeight = px.height.toDp()) }
        } else Modifier
    }

    // The phone's Back is the screen's own ←: nothing is lost, the work is already saved.
    // ... and with the size sheet open, Back closes the sheet only; with the menu open, the menu only; with the colour
    // sheet open, that sheet only; with the + strip open, the card only; with the toolbar's second row up, the row only.
    // ... and first of all the room export: with its preview up, Back returns to its sheet; with its sheet up, Back
    // closes the sheet only -- or, when the room screen's Export chip opened survey prep for it, leaves as ← does.
    Dialog(onDismissRequest = {
            if (expView != null) expBack()
            else if (expOpen) expClose()
            else if (missingOpen) missingOpen = false
            else if (Features.LAYERS && itemSheet != null) { itemKeep[0]?.invoke(); itemSheet = null }
            else if (Features.LAYERS && roomSheet) { if (layerBusy == null) roomSheet = false }
            else if (lwhOpen) lwhOpen = false
            else if (menuOpen) menuOpen = false
            else if (colourOf != null) colourOf = null
            else if (moreOpen) moreOpen = false
            else if (rowOpen) rowOpen = false
            else back()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(inBars.fillMaxSize(), color = SP_BG) {
          Box(Modifier.fillMaxSize().onGloballyPositioned { rootTop = it.positionInRoot().y }
              .onSizeChanged { rootH = it.height }) {
            rev    // read, so every model change recomposes the screen
            if (!land) {
                // PORTRAIT, 360 x 780: bar 40 · tabs 64 + strip 28 = 92 · caption · THE PHOTO · what works on it
                // ... and since port 62 slice L4 the phase band over them all, 20 dp: the screen's first line. THE ONE
                // TOOLBAR is the screen's foot, the whole 360 dp wide (ToolBar.cellDp is cut from that width), outside
                // the 10 dp the rest of the screen keeps at each side.
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                        if (Features.LAYERS) layerRow(Modifier) else SpPhaseBand(band, false)
                        bar()
                        openedLine()
                        tabsUi()
                        if (face) stripUi()
                        if (planTab) { planPane(); planFoot() }
                        else {
                            caption()
                            photoPane()
                            if (mode == StepRoute.LINES) linesPanel() else markPanel()
                        }
                    }
                    if (barUp) toolBar()
                }
            } else {
                // LANDSCAPE, 780 x 360 (a ~336 dp window under the status bar): the photo on the left at full height;
                // on the right, 318 dp of controls -- bar 32 · tabs 56 + strip 24 = 80 · gap · what works on it (in
                // 2 · Mark the keypad while it is open: StepRoute.landFits holds that it fits); and at the far right
                // THE ONE TOOLBAR as a column (ToolBar.landTakesDp; StepRoute.landBarFits).
                // The salvaged-prep line sits on the left in landscape too, where it shortens the photo rather than
                // clipping the panel under the controls.
                Row(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        openedLine()
                        if (planTab) {
                            planPane()
                        } else {
                            caption()
                            photoPane()
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.width(318.dp).fillMaxHeight()) {
                        bar()
                        tabsUi()
                        if (face) stripUi()
                        // the empty gap under the controls takes part in the strip's touch area (sp.js .spgap)
                        Box(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { gapAt = it.positionInRoot() }
                            .pointerInput(Unit) { routeToStep({ gapAt }, { x, y -> routeS(x, y) }, { k -> goStepS(k) }) })
                        // the Plan tab: the line naming the drawing, at the foot of the controls (sp.html #planfoot in .spfoot)
                        if (planTab) planFoot()
                        else if (mode == StepRoute.LINES) linesPanel() else markPanel()
                    }
                    if (barUp) toolBar()
                }
            }
            // ---- WHAT TAKES THE FINGER FOR ✓ SAVE IN LANDSCAPE: the bar stays 32 dp, and two boxes that draw nothing add
            // what is short of 48 dp -- the 6 dp over the bar, and under it the top of the tab row for Save's own width
            // (ToolBar.reachBelowDp). A tap on either is Save's own tap, and does nothing where Save does nothing.
            if (land) {
                val endDp = 8 + if (barUp) ToolBar.landTakesDp() else 0
                val wide = max(ToolBar.HIT_DP.toFloat(), saveBox.width / dens.density)
                val above = ((saveBox.top - rootTop) / dens.density).coerceAtLeast(0f)
                val own = saveBox.height / dens.density
                val below = ToolBar.reachBelowDp(above, own)
                val saveTap: () -> Unit = { savePress() }
                if (above > 0f) SpTapReach(Modifier.align(Alignment.TopEnd).padding(end = endDp.dp).size(wide.dp, above.dp), saveTap)
                if (below > 0f) SpTapReach(Modifier.align(Alignment.TopEnd).padding(top = (above + own).dp, end = endDp.dp).size(wide.dp, below.dp), saveTap)
            }
            // ---- THE TOOLBAR'S SECOND ROW (ToolBar.ROW2), opened by Tools: directly above the toolbar over the
            // photo's foot in portrait; in landscape a second column directly to the left of the toolbar's column
            if (barUp && rowOpen) {
                toolRow2(if (land) Modifier.align(Alignment.CenterEnd).padding(end = (8 + ToolBar.landTakesDp()).dp)
                    else Modifier.align(Alignment.BottomCenter).padding(bottom = ToolBar.heightDp().dp))
            }
            // ---- THE + STRIP (Amit, 2 Dec 2026: "Icon strip above bar"; 3 Dec: "Yes, build this"; the + panel of 1 Dec,
            // MORE ▸ of v52 slice 7): two rows of icon tiles, the Line first and then every mark type of the surface in
            // the trades' order under a row of trade tabs (PlusBar.groups; Amit, 18 Dec 2026: "Trade tabs on + strip",
            // DESIGN-imagemeter §37) -- the same list in every layer, nothing drawn over the photo above it. A
            // tile, + again, Next ▸, Back or a finger on the photo closes it (that touch does nothing else: stripTouch).
            // It stands on the toolbar and is drawn only while the bar is up, never over the keypad: directly above the
            // bar the whole width in portrait; in landscape at the foot beside the column, 700 dp at most.
            if (barUp && moreOpen && marking && PhaseTools.can(PhaseTools.Tool.PALETTE, quoteStage)) {
                val cardEnd = (8 + ToolBar.landTakesDp()).dp
                val cardFoot = ToolBar.heightDp().dp
                SpPlusStrip(tab, tool, PlusBar.last(spLastTool, tab),
                    if (land) Modifier.align(Alignment.BottomEnd).padding(end = cardEnd).widthIn(max = 700.dp).fillMaxWidth()
                    else Modifier.align(Alignment.BottomCenter).padding(bottom = cardFoot).fillMaxWidth(),
                    onPick = { t -> pickTool(t) },
                    // the wish type armed lights its own tile (PlusBar.keyOf; §37)
                    armed = wishOn)
            }
            // ---- THE COLOUR SHEET (Amit, 13 Dec 2026: "Every mark of that type"; "On this phone only"), opened by the
            // second row's Colour cell: it stands on the toolbar as the + strip does, the photo above it not dimmed. A
            // swatch or "Back to the usual colour" applies at once and shuts it (colourPick); its ✕, Back or a tap
            // anywhere outside it shuts it and changes nothing -- that tap does nothing else, on the photo or on the
            // bar. Upright only: the column of landscape has no Colour cell. THE PHOTO LIFTS UNDER IT AS UNDER THE
            // PANEL (PhotoLift; the third of the pictures he approved on 13 Dec 2026 has the picked mark in view
            // above the sheet): the sheet says where its top edge is on the SCREEN, as the panel's grip does
            // (MarkSheet.kt, MsGrip), and takes that back as it goes -- so the photo comes down again with it.
            colourOf?.let { type ->
                if (barUp && !land) {
                    val window = LocalView.current
                    DisposableEffect(Unit) { onDispose { panelTop = null } }
                    Box(Modifier.fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = tx.common_close) { colourOf = null })
                    SpColourSheet(type, Modifier.align(Alignment.BottomCenter).padding(bottom = (ToolBar.heightDp() + 6).dp)
                        .onGloballyPositioned { c -> val at = IntArray(2); window.getLocationOnScreen(at); panelTop = at[1] + c.positionInRoot().y },
                        onPick = { c -> colourPick(type, c) }, onClose = { colourOf = null })
                }
            }
            // ---- THE MENU (More, the last cell of the toolbar's second row; ⋮ in the top bar where the toolbar does
            // not stand): a tap anywhere
            // outside the menu closes it; one on ← or ✓ Save then goes on to Back or Save
            // (sp.js 1559: `if(!ev.target.closest('#save,#spBack')) return;`), anything else does nothing more
            if (menuOpen) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { overlayAt = it.positionInRoot() }
                    .pointerInput(Unit) { detectTapGestures { off -> outsideTapS(off) } }
                    .semantics { onClick(label = tx.sp_aria_close_menu) { menuOpen = false; true } })
                // Opened from the second row's More it stands over the toolbar's right end in portrait, beside the column in
                // landscape. Opened from ⋮ it hangs under the top bar; in portrait the band has moved the bar, and ⋮ with
                // it, 20 dp down (phase54.css 1283)
                val menuAt = when {
                    !barUp -> Modifier.align(Alignment.TopEnd).padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = if (land) 40.dp else 68.dp)
                    land -> Modifier.align(Alignment.BottomEnd).padding(start = 10.dp, top = 6.dp, bottom = 10.dp, end = (8 + ToolBar.landTakesDp() + 4).dp)
                    else -> Modifier.align(Alignment.BottomEnd).padding(start = 10.dp, top = 6.dp, end = 10.dp, bottom = (ToolBar.heightDp() + 4).dp)
                }
                Box(menuAt) {
                    menu()
                }
            }
            // ---- the size sheet, under the size line, over the screen (nothing scrolls for it). THE KEYBOARD NEVER HIDES THE
            // BOX BEING TYPED INTO (DESIGN-imagemeter §31): while a box of it has the focus the sheet stands where ⋮'s menu
            // hangs from the top bar -- opened from the toolbar's More the size line is low, under the keys. The flag goes
            // with the sheet: it is remembered inside this if, so a closed sheet opens with it false.
            if (lwhOpen) {
                Box(Modifier.fillMaxSize().background(Color(0x66000000))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { lwhOpen = false })
                var lwhTyping by remember { mutableStateOf(false) }
                val gap = with(dens) { 2.dp.toPx() }; val edge = with(dens) { 4.dp.toPx() }
                val left = max(with(dens) { 8.dp.toPx() }, lwhRowLeft).roundToInt()
                val under = if (lwhTyping) with(dens) { (if (land) 40.dp else 68.dp).toPx() } else lwhRowBottom - rootTop + gap
                val top = min(under, rootH - sheetH - edge).coerceAtLeast(edge).roundToInt()
                // the laser (DESIGN-imagemeter §30): the ring is drawn only while the link is ready; the sheet's chip is the
                // top bar's, which the dim layer hides, under the same rules
                SpSizeSheet(
                    texts = lwhText, bad = lwhBad, ring = if (LaserChip.ready(link())) lwhAt else null, link = link(), land = land,
                    modifier = Modifier.offset { IntOffset(0, top) }.padding(start = with(dens) { left.toDp() }, end = 8.dp)
                        .widthIn(max = 344.dp)
                        .onSizeChanged { sheetH = it.height }
                        .onFocusChanged { lwhTyping = it.hasFocus },
                    onText = { i, v ->
                        lwhText[i] = v.copy(text = SurveyPrep.sizeText(v.text))
                        if (i in lwhBad) lwhBad = lwhBad - i
                    },
                    onRing = { lwhAt = it },
                    onChip = if (!LaserChip.shown(quoteStage)) null
                        else { { chipDo(LaserChip.tap(laserMem, link(), blePermitted(), System.currentTimeMillis())) } },
                    onCancel = { lwhOpen = false },
                    onApply = { applyLwh() })
            }
            // ---- THE PANEL THAT SLIDES UP (port 63 slice I2b; DESIGN-imagemeter §6): a bottom sheet over survey prep, in
            // its own window -- the dimmed photo, a swipe down and ◁ cancel it before anything of this screen. What it
            // draws is MarkSheet.panel for the stage this dialog was given: the head with Done, the acts, and the Mark
            // sheet's own blocks. Each tap and keystroke replaces the panel's draft, read as it stands when it lands --
            // and NONE IS TAKEN IN ITS FIRST 300 MS (MarkSheet.answers): it opens under the finger that opened it.
            panel?.let { pn ->
                val drawn = MarkSheet.panel(tx, prep, pn, quoteStage, asPicked, shape = true)
                if (drawn == null) LaunchedEffect(pn.id) { panel = null }   // its item is gone: the panel closes
                else {
                    /** A tap or a keystroke in the panel's blocks: its draft as [f] leaves it -- once the panel answers. */
                    fun typed(f: (MarkSheet.State) -> MarkSheet.State) {
                        val cur = panel ?: return
                        if (MarkSheet.answers(cur, SystemClock.uptimeMillis())) panel = cur.with(f)
                    }
                    SpMarkSheet(drawn, land, MarkSheetActions(
                        onKind = { sub -> typed { cur -> MarkSheet.pickSub(prep, cur, sub) } },
                        onMove = { to -> typed { cur -> MarkSheet.pickMove(prep, cur, quoteStage, to) } },
                        onWhy = { to, text -> typed { cur -> MarkSheet.typeWhy(prep, cur, quoteStage, to, text) } },
                        onAct = { act -> typed { cur -> MarkSheet.pickAct(prep, cur, quoteStage, act) } },
                        onNote = { text -> typed { cur -> MarkSheet.typeNote(cur, text) } },
                        onOffice = { office -> typed { cur -> MarkSheet.pickOffice(cur, office) } },
                        onTrade = { typed { cur -> MarkSheet.togglePicker(prep, cur) } },
                        onCat = { cat -> typed { cur -> MarkSheet.pickCat(cur, cat) } },
                        onBare = { typed { cur -> MarkSheet.closePicker(cur) } },
                        onDone = { if (panel?.let { cur -> MarkSheet.answers(cur, SystemClock.uptimeMillis()) } == true) panelDone() },
                        onCancel = { panelCancel() },
                        answers = { panel?.let { cur -> MarkSheet.answers(cur, SystemClock.uptimeMillis()) } ?: true },
                        onTop = { y -> panelTop = y }))
                }
            }
            // ---- LAYERS ON A PHOTO: the picked item's ONE sheet (its id and layer, its type and trade, its figures, its
            // tie, its note, the vendor's answer; DESIGN-imagemeter §37) and the room's (Freeze / Unfreeze, the
            // revisions), each over a dimmed screen that a tap outside closes
            if (Features.LAYERS && (itemSheet != null || roomSheet)) {
                // read on purpose: `prep` is edited in place, so this read is what recomposes the sheets after every
                // edit -- and rev is handed in, because the item's sheet must read it too or Compose skips it (§36)
                rev
                Box(Modifier.fillMaxSize().background(Color(0x66000000))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        itemKeep[0]?.invoke(); itemSheet = null; if (layerBusy == null) roomSheet = false })
                val at = Modifier.align(Alignment.BottomCenter).padding(8.dp).let { if (land) it.widthIn(max = 440.dp) else it }.fillMaxWidth()
                val iid = itemSheet
                if (iid != null) {
                    if (Layers.entry(prep, iid) == null) LaunchedEffect(iid) { itemSheet = null }   // its item is gone
                    else SpItemSheet(prep, rev, iid, MarkIds.of(prep, roomCode, photoNo)[iid], quoteStage, { ab(it) }, at,
                        onMove = { moveItem(iid, it) }, onTie = { tieItem(iid, it) }, onUntie = { untieItem(iid) },
                        onAnswer = { ans, note -> answerItem(iid, ans, note) }, onClear = { clearItem(iid) },
                        // `code · type · trade` opens Details, as the second row's Details cell did (choice 11)
                        onDetails = { itemSheet = null; rowOpen = false; openPanel(iid) },
                        // a figure's chip turns it gold with the keypad up: Pick.figure golds it, and asked again on
                        // the gold figure opens the keypad -- as two taps on its plate do; an empty box opens at once
                        onFigure = if (mode != StepRoute.MARK) null else { k ->
                            itemSheet = null
                            took(Pick.figure(scene(), pick, k))
                            if (pick.gold == k && !padOpen) took(Pick.figure(scene(), pick, k))
                        },
                        onClose = { itemSheet = null }, keep = itemKeep)
                } else SpRoomSheet(layerWhere?.room ?: "", roomFreeze, projectE, Layers.tally(prep), openChanges, revisionsRead,
                    layerBusy, revShown, revShownChanges, at,
                    onFreeze = { freezeRoom() }, onUnfreeze = { unfreezeRoom(it) }, onRevision = { showRevision(it) },
                    onClose = { if (layerBusy == null) roomSheet = false },
                    blocked = frozenBlock == RoomFreeze.Refusal.What.CHANGED.name, onTake = { takeFrozen() })
            }
            // ---- THE ROOM EXPORT (14 Dec 2026; DESIGN-imagemeter §32): its one sheet over a dimmed screen that a tap
            // outside closes, and over the sheet -- which stays, so its choices stand when the preview is closed -- the
            // preview of the pages, on a ground that lets no touch through to the sheet. What a save or a share has to
            // say is said over both: the snackbar of the pane beneath is covered here. So is the pane's note line, and
            // that is where the take of S5's frozen marks says how it ended (takeFrozen) -- so a note that goes by
            // itself is said here as well, under the snackbar's place, and the sheet waits on the take as it waits on a
            // file: the take's line of progress is `layerBusy` (the review of the room export, finding 3; §32.5)
            if (expOpen) {
                // read on purpose: `prep` is edited in place, so this read is what recomposes the sheet after every
                // edit -- and rev is handed in, because the sheet must read it too or Compose skips it (§36)
                rev
                Box(Modifier.fillMaxSize().background(Color(0x66000000))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { expClose() })
                val at = Modifier.align(Alignment.BottomCenter).padding(8.dp).let { if (land) it.widthIn(max = 440.dp) else it }.fillMaxWidth()
                SpExportSheet(SurveyPlan.roomName(title), prep, rev, roomSize[0], roomSize[1], roomSize[2], roomFreeze,
                    maxOf(projectE, roomFreeze.estimate), expBusy ?: layerBusy,
                    frozenBlock == RoomFreeze.Refusal.What.CHANGED.name, at,
                    onTake = { takeFrozen() },
                    onPreview = { doc, surfaces, trade, pictures -> expPreview(doc, surfaces, trade, pictures) },
                    onClose = { expClose() })
                expView?.let { pv ->
                    Box(Modifier.fillMaxSize().background(SP_BG)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }) {
                        SpRoomExportPreview(pv.made, pv.fileAt(expAt).made.name, expAt, expPhoto, expBusy, Modifier.fillMaxSize().padding(8.dp),
                            onPage = { expShow(pv, it) }, onZoom = { expZoom(pv) },
                            onSave = { expFile(pv, thenShare = false) }, onShare = { expFile(pv, thenShare = true) },
                            onClose = { expBack() })
                    }
                }
                Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!snackUndo) snackText?.let { t -> SpSnack(t, false, Modifier.fillMaxWidth()) { } }
                    if (!noteStays) note?.let { SpNote(it, Modifier) }
                }
            }
            // ---- ✓ SAVE HELD: THE MARKS WITH FIGURES MISSING (Amit, 18 Dec 2026: "Block Save, list them";
            // DESIGN-imagemeter §37), over a dimmed screen that a tap outside closes -- over the room's sheet too, when
            // Freeze opened it. A list that has emptied meanwhile (a reading came in) closes by itself.
            if (missingOpen) {
                rev
                val rows = missingNow()
                Box(Modifier.fillMaxSize().background(Color(0x66000000))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { missingOpen = false })
                val at = Modifier.align(Alignment.BottomCenter).padding(8.dp).let { if (land) it.widthIn(max = 440.dp) else it }.fillMaxWidth()
                if (rows.isEmpty()) LaunchedEffect(Unit) { missingOpen = false }
                else SpMissingSheet(prep, rev, rows, { ab(it) }, at, onGo = { goMissing(it) }, onClose = { missingOpen = false })
            }
            // ---- THE GUIDED TOUR (port 61c §31): survey prep is a Dialog — its OWN window, which
            // the activity's overlay cannot cover — so it hosts the second TourOverlay instance,
            // and the bridge reports the open tab / step / mark count into the tour's world and
            // takes the host's `tab` / `mode` moves. Composed LAST, so the scrim draws over
            // everything, the sheets and menus included. Nothing composes when no tour runs.
            TourBindSurvey(tab, mode,
                marks = SurveyPrep.SURFACES.sumOf { prep.surface(it).marks.size },
                onTab = { showTab(it) }, onMode = { goStepS(it) })
            TourOverlay(TourState.HOST_SURVEY)
          }
        }
    }
}

/**
 * THE ROOM SIZE SHEET (prototype v51): L, W and H in mm, prefilled, each a
 * whole number from 300 to 30000; a wrong one is outlined red and the caption
 * reads "300 to 30000 mm", and nothing changes. Done on the keyboard applies.
 *
 * WITH THE LASER (Amit, 13 Dec 2026: "Photo + laser, one build"; DESIGN-imagemeter §30): the D2 chip stands at the end
 * of the title line while the project's stage allows readings ([onChip] is null otherwise). While the link is ready the
 * box the next reading replaces, [ring], is ringed in gold over a dark casing and the keyboard stays down -- it is not
 * asked for as the sheet opens, and it goes down when a reading moves the ring off the box being typed in. A tap on a
 * box makes it the ringed one and brings the keyboard, as before ([onRing]).
 */
@Composable
private fun SpSizeSheet(
    texts: List<TextFieldValue>, bad: List<Int>, ring: Int?, link: LaserChip.Link, land: Boolean, modifier: Modifier,
    onText: (Int, TextFieldValue) -> Unit, onRing: (Int) -> Unit, onChip: (() -> Unit)?, onCancel: () -> Unit, onApply: () -> Unit,
) {
    val tx = LocalTx.current
    val focus = LocalFocusManager.current
    val first = remember { FocusRequester() }
    // the box the keyboard is in now, if any
    var typing by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { if (!LaserChip.ready(link)) runCatching { first.requestFocus() } }
    LaunchedEffect(ring) { if (LaserChip.ready(link) && typing != null && typing != ring) focus.clearFocus() }
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(SP_SHEET).border(1.5.dp, SP_GOLD, RoundedCornerShape(12.dp))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        .padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tx.sp_lwh_title, color = SP_FG, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (onChip != null) SpLaserChip(link, land, onChip)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, k) in listOf("L", "W", "H").withIndex()) { // text:value the laser's axis letters
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(k, color = SP_GOLD, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(end = 4.dp))
                    BasicTextField(
                        value = texts[i], onValueChange = { v -> onText(i, v) }, singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, textAlign = TextAlign.End),
                        cursorBrush = SolidColor(SP_GOLD),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onApply() }),
                        // the gold ring REPLACES the box's outline (its band covers the gold border); it wins over red
                        modifier = Modifier.weight(1f).let { if (i == 0) it.focusRequester(first) else it }
                            .onFocusChanged { s -> if (s.isFocused) { typing = i; onRing(i) } else if (typing == i) typing = null }
                            .background(Color.Black, RoundedCornerShape(6.dp)).spGoldBox(i == ring, 6.dp)
                            .border(1.5.dp, if (i == ring) SP_GOLD else if (i in bad) SP_OUT else Color(0xFF3A3E35), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 7.dp))
                }
            }
        }
        Text(SurveyPrep.sizeHint(tx, bad.isNotEmpty()),
            color = if (bad.isNotEmpty()) SP_OUT else SP_MUTED, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpButton(tx.common_cancel, Modifier.weight(1f), Color(0xFF3A3E35)) { onCancel() }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(SP_GOLD).clickable { onApply() }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                Text(tx.common_apply, color = Color(0xFF1A1A12), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/** What is selected: a line (in Lines) or a mark and which part of it was grabbed (in Mark). */
internal data class SpSel(val s: String, val line: String? = null, val id: String? = null, val part: String = "body")

/** A surface squared to size, and the frame key it was made for. */
internal class SpRect(val key: String, val sq: SurveyPrep.Square, val bmp: Bitmap)

/** A surface's view as cut (SurveyPrep.Cut): [bmp] covers view px [ext] (x0, y0, x1, y1), so view (x, y) is bitmap
 *  (x + [ox], y + [oy]). */
internal class SpCut(val bmp: Bitmap, val ox: Int, val oy: Int, val ext: IntArray)

/** A drag in progress: where it started on the picture, and what moving it does. [locked]: the mark under the finger
 *  is locked (v52 slice 8) -- it is picked, nothing moves, and a drag says why once: the mark's code. (Locked lines
 *  make no grab at all: they are refused at the press.) */
private class SpGrab(val x0: Double, val y0: Double, val sel: SpSel, val focusSlot: String?, val locked: String? = null,
                     /** v52 slice 10: [locked] is an END's (a Line's, a tape's, an area's corner): its refusal is said,
                      *  "F-M1 is locked — unlock to move it" (SurveyGuide.lockedEnd), not the mark's snackbar. */
                     val endLock: Boolean = false,
                     /** Where the magnifier looks while it is dragged, picture px: the moved end itself, after its snap. */
                     val focus: (() -> DoubleArray)? = null,
                     /** A second finger: what it does besides putting the moved geometry back (an end drag's guide off). */
                     val cancel: (() -> Unit)? = null,
                     /** v52 slice 11: it moves only once the finger has left the dead zone, as an end does (SurveyGuide.EndGate)
                      *  -- a chain's point, which snaps 25 mm, must not jump onto an edge on a tap that picks its chain. */
                     val gate: Boolean = false,
                     /** v52 slice 12: [locked] is said as it is, as a note -- a locked reference's corner: "Front wall
                      *  reference is locked — unlock first" (sp.js hitLines' `say(gr.locked)`). */
                     val said: Boolean = false,
                     /** Port 63 slice I1b (DESIGN-imagemeter §3, §8.1): the HELD item's body -- it moves whole only once the
                      *  finger is Pick.BODY_SLOP_DP from where it went down (it moved from the first pixel), so a press
                      *  that lifts as a tap never nudged the item it tapped. */
                     val slop: Boolean = false,
                     /** Port 63 slice Q2, its review (finding 4): whether the item is where and how it was when this grab
                      *  began (Quad.unmoved) -- a corner's grab says it, so a corner let go where it started takes its
                      *  undo step back. Null: the grab does not say, and its step stays. */
                     val same: (() -> Boolean)? = null,
                     val move: (Double, Double) -> Unit)

/** A press on the selected Line's or tape's end (or an area's corner), v52 slice 10: with Select on, [grab] moves it;
 *  with Tape or Line on ([grab] null), a new one starts from exactly that point, [mm] on the face. [i]: the point a
 *  grab that MOVES is of (port 63 slice I2b) -- the part last touched, and the one Fine move's pad nudges
 *  (NudgePad.pointPart); null for a new one's start and for an end that does not move. */
private class SpEnd(val grab: SpGrab?, val mm: DoubleArray, val i: Int? = null)

/** The magnifier(s) while dragging: picture points to centre on, and the finger, canvas px. */
private class SpLoupe(val points: List<DoubleArray>, val finger: Offset)

/** One file of a room export: its pages, the document they are of, and the marks that document's reader is shown. */
private class SpExpFile(val made: RoomExport.Made, val doc: String, val shown: SurveyPrep.Prep)

/**
 * A room export on preview (14 Dec 2026): its pages, and what they were made from -- the document, the room as the
 * office holds it, the marks that document's reader is shown, the room's facts -- which every photo and the file
 * itself are made from too, so the file is the preview. [pictures]: the file is one picture a page, not a PDF.
 *
 * [files] are what one Save or Share writes: one file, or under the sheet's `All` (16 Dec 2026; DESIGN-imagemeter §34)
 * one for every document that could be made, in the documents' order. [name] is what the set goes by.
 */
private class SpExpView(val files: List<SpExpFile>, name: String, val prep: SurveyPrep.Prep, val room: RoomExport.Room,
                        val pictures: Boolean) {
    /** What the preview turns through: the one file, or the pages of every file in a row. ONE instance for the
     *  life of the preview -- the preview keys its zoom on it. */
    val made: RoomExport.Made = files.singleOrNull()?.made ?: RoomExport.Made(name, files.flatMap { it.made.pages })

    /** The file page [i] of [made] belongs to. */
    fun fileAt(i: Int): SpExpFile {
        var n = i
        for (f in files) {
            if (n < f.made.pages.size) return f
            n -= f.made.pages.size
        }
        return files.last()
    }
}

/**
 * The editing photo: one zoomable picture with the lines (1) or the marks
 * (2) over it. Pinch to zoom (down to a third of fit), one finger off
 * anything pans at any zoom -- in 1 · Lines as far as the wall's cut, past
 * its corners -- "fit" resets; a magnifier follows a drag, and two watch the corners while
 * a line swings. In 2 · Mark a tap with a type on places one where the finger
 * is, and the tool's chip sits top-left (v52 slice 7).
 * ONE STEP TO MARK AND MEASURE (port 63 slice I1b; DESIGN-imagemeter §3): with no
 * tool on, A PRESS PICKS NOTHING -- it acts when it lifts as a tap, and what the
 * tap does is Pick.tap's (onTap): a figure turns gold, an item's body is picked
 * and held, a handle of the held item becomes the part last touched, empty
 * photo lets the pick go or leaves the gold alone. ONLY THE HELD ITEM MOVES
 * (Pick.drag): a drag on anything else pans, so a thumb resting on the photo while
 * the other hand holds the laser cannot drag a mark the walk has reached.
 * THE PICKED ITEM'S CODE IS A CHIP (port 63 slice I2b; DESIGN-imagemeter §2.2):
 * drawn outside the item, a tap on it opens the panel that slides up, and so does
 * a long press on any item, when the finger lifts. NOTHING HERE DELETES: the
 * floating trash is gone. WHILE THE PANEL IS OPEN THE PHOTO IS LIFTED UNDER IT
 * (PhotoLift), moved and not rescaled, so the picked item stays in view above the
 * panel; the lift is a layout offset of the whole photo, so every touch maps
 * through it by construction.
 * A MARK MAY HAVE FOUR CORNERS (port 63 slice Q2; DESIGN-quad §3): one whose
 * corners are [free] -- it has a shape, or the second row's `Four corners` freed it, or
 * a corner of it was grabbed (Quad.freeOf) -- shows, held, four ROUND handles
 * where a rectangle shows eight square tabs; each drags its own corner under the
 * magnifier (Quad.drag: a side near upright or level snaps straight, its guide
 * ray bold; a corner that would break the shape stops), and its body is pressed
 * only inside its shape.
 */
@Composable
private fun SpPhoto(
    /** Its size: the height the controls leave (v52 slice 6), the whole picture letterboxed inside. */
    modifier: Modifier,
    img: Bitmap,
    /** Where view (0, 0) is in [img], px (sp.js c.ox / c.oy): a wall's cut reaches past its 960 x 800 view (v43), and
     *  everything over it -- lines, handles, marks, taps -- stays in VIEW coordinates. 0 for a squared face. */
    ox: Double, oy: Double,
    /** What zoom 1 fits, view px x0, y0, x1, y1 (sp.js fitRectFor); null: the whole picture. */
    fitTo: DoubleArray?,
    tab: String, mode: String, rev: Int,
    prep: SurveyPrep.Prep, ab: DoubleArray, frame: SurveyPrep.Frame?, rect: SpRect?,
    /** What is selected as 1 · Lines takes it: a line's slot, or the reference rectangle; on 2 · Mark the picked item. */
    sel: SpSel?,
    /** Port 63 slice I1b: what is picked, whether it is HELD, and which figure is gold (Pick.State) -- and where Pick's
     *  events happen (the room, the phase, the step), so the gesture asks Pick.drag which press may move anything. */
    pick: Pick.State,
    scene: Pick.Scene,
    /** Port 63 slice Q2 (DESIGN-quad §3.1): whether a mark's FOUR CORNERS ARE FREE -- the dialog's one value
     *  (Quad.freeOf). The held mark then shows four round corners where its eight tabs were and is pressed by them;
     *  every such mark's body counts only inside its shape. */
    free: (SurveyPrep.Mark) -> Boolean,
    /** A TAP ON 2 · MARK WITH NO TOOL ON: what SurveyPrepTouch.hit found under it, and -- when it found nothing -- the
     *  Tape, Line, area or chain whose line the finger is on (12 dp). The dialog asks Pick.tap and does what it says. */
    onTap: (SurveyPrepTouch.Hit?, String?) -> Unit,
    /** A handle of the held item pressed -- a tab, a corner, a chain's point, a Tape's or a Line's end: that part is
     *  the one last touched (Pick.handle), which Fine move nudges. */
    onHandle: (String) -> Unit,
    /** WHAT THE DRAWING FOUND OF THE PICKED ITEM (port 63 slice I2b): its box and its code chip on the canvas, and the
     *  canvas's size -- written here as the photo is drawn, read by the press (the chip's tap box), by the lift below
     *  and by the dialog (Fine move's corner). */
    shown: SurveyPrepDraw.Shown,
    /** Where the open panel's top edge is on the SCREEN, px, as it moves; null: no panel is open. Read only where the
     *  photo is placed, so a panel sliding up moves the photo without recomposing it. */
    panelTop: () -> Float?,
    /** FINE MOVE WHILE ITS PAD IS UP, else null: the part it nudges is drawn SOLID on the held item (NudgePad.solid) --
     *  one tab, corner or end, or every handle when the arrows move the whole item. */
    fine: NudgePad.State?,
    /** 1 · Lines: a press took a line, its end or the reference rectangle -- the lines' own selection. */
    onLineGrab: (SpSel) -> Unit,
    /** The keypad's uncommitted digits (MeasurePad.live), drawn on the gold plate; null: none. */
    live: String?,
    /** The laser chip is gold: the gold plate's `▶` is solid; while it is not, hollow (LaserChip.ready). */
    laserReady: Boolean,
    /** The reading key whose plate has just taken a reading: it rings gold for Landing.RING_MS. */
    ring: String?,
    /** Bumped whenever the gold moved BY ITSELF (a reading, `▸`): the photo pans if the new gold figure is off screen. */
    walked: Int,
    onBeforeChange: () -> Unit,
    onMoved: () -> Unit,
    onChanged: () -> Unit,
    /** Which step of the strip a press at this root position (px) belongs to (StepRoute.stepFor), or null. */
    stepAt: (Float, Float) -> String?,
    /** A press routed to a step: open it. */
    onStep: (String) -> Unit,
    /** The palette's tool (v52 slice 7): SurveyPrepPalette.SEL, or the letter of the type a tap places. */
    tool: String,
    /** Place type t (the letter that was on when the press began) centred at (x, y) mm on this face: the new
     *  mark, or null when refused (off the face, or no longer a type of this face). */
    onPlace: (String, Double, Double) -> SurveyPrep.Mark?,
    /** ✕ on the tool chip: a tool picked (SurveyPrepPalette.SEL). */
    onTool: (String) -> Unit,
    /** A long press on an item with no tool on (Pick row 3): its id -- it is picked and held at the press. True: it
     *  has a panel, which [onOptions] opens when the finger lifts. */
    onLongPress: (String) -> Boolean,
    /** The finger that long-pressed the item lifted: its panel opens (DESIGN-imagemeter §6). */
    onOptions: (String) -> Unit,
    /** A locked mark dragged, resized or nudged: its code (the refusal snackbar, once per gesture). */
    onRefuse: (String) -> Unit,
    /** A locked surface's lines pressed: said at the press, and nothing is picked (sp.js hitLines). */
    onLinesLocked: () -> Unit,
    /** A long press took an item on a grab the finger's drift had moved: put the press's change back. */
    onRevert: () -> Unit,
    /** v52 slice 9: the Tape or Line being pulled (drawn, and named live on the chip), and a Line area's corners so far. */
    drag: SurveyMeas.Draft?,
    area: List<DoubleArray>?,
    /** A drag with Tape or Line on has begun (from where the finger went down) / moved on / been let go / been cancelled. */
    onDragStart: (SurveyMeas.Draft) -> Unit,
    onDragMove: () -> Unit,
    onDragEnd: (SurveyMeas.Draft) -> Unit,
    onDragCancel: () -> Unit,
    /** A tap with Line on, at (x, y) mm: whether it is on the area's first corner (18 dp), and whether a double tap. */
    onAreaTap: (DoubleArray, Boolean, Boolean) -> Unit,
    /** A tap with Tape on and no drag. */
    onTapeTap: () -> Unit,
    /** v52 slice 10: the perspective guide now (SurveyGuide.now) -- a Tape or Line pulled, an end dragged, a Line area
     *  tapped -- or null; drawn on its own surface in 2 · Mark, fading in and out. */
    guide: SurveyGuide.Guide?,
    /** The grid button is on: the plane grid on the face, in 1 · Lines and 2 · Mark, whether or not anything is drawn. */
    grid: Boolean,
    /** The grid button pressed. */
    onGrid: () -> Unit,
    /** THE PHOTO SWITCH (PhotoShow; DESIGN-imagemeter §30): the photo shown, dimmed or hidden behind the marks in
     *  2 · Mark -- 1 · Lines always shows it -- and its chip pressed. */
    photo: PhotoShow.Mode,
    onPhoto: () -> Unit,
    /** An end dragged (its guide), or let go / cancelled (null). */
    onEndGuide: (SurveyGuide.Guide?) -> Unit,
    /** A note to say (sp.js say): a locked end's refusal. */
    onSay: (String) -> Unit,
    /** v52 slice 11: the chain being drawn (drawn dashed; its points counted on the chip), or null. */
    chain: SurveyChain.Draft?,
    /** A tap (or a drag's start) with Chain on at (x, y) mm, with the snapping distance in mm: the point's index, or null. */
    onChainPress: (DoubleArray, Double) -> Int?,
    /** That point follows the finger. */
    onChainMove: (Int, DoubleArray, Double) -> Unit,
    /** A second finger took it back. */
    onChainCancel: (Int) -> Unit,
    /** A double tap with Chain on, or ✓ on its chip: the chain ends. */
    onChainFinish: () -> Unit,
    /** A finger is on the photo (true at the first down, false when the gesture ends however it ends): a wider cut waits
     *  for it to lift (sp.js surfV.busy). */
    onBusy: (Boolean) -> Unit,
    /** Asked once at every press on the photo: true when that touch was spent on closing the + strip, and the whole
     *  gesture then does nothing more. */
    swallow: () -> Boolean,
    /** Port 62 slice L4: the project's quote stage, as the dialog was given it. A mark the phase holds read-only
     *  (PhaseTools.editable) is picked by a press and does not move -- a drag says why, once -- and has no tabs;
     *  the chip's second half says what a tap places a mark as. */
    stage: Int?,
    /** What this capture's chip was last cycled to while the stage is unread, and a tap on that button. */
    asPicked: String?,
    onAs: () -> Unit,
    /** The wish armed from the + strip (WishTypes; DESIGN-imagemeter §35): the chip names it, "Placing Wardrobe". */
    wish: String?,
    /** THE UNIT A READ FIGURE IS WRITTEN IN (Amit, 4 Dec 2026; PhotoUnit; DESIGN-imagemeter §28): false mm, the number
     *  alone; true plain inches to the nearest eighth, `47 3/8"`. Only how it is written: every reading stays mm. */
    inch: Boolean = false,
    /** Where AIM / FIRE stand over the photo, root px, while they do; null: they do not. No figure is laid there. */
    keepOut: Rect? = null,
    /** LAYERS ON A PHOTO (Features.LAYERS; Layers.Look): the layer shown, the room frozen, the revision tags -- how a
     *  layered mark is drawn. Null: every mark as before. */
    look: Layers.Look? = null,
) {
    val density = LocalDensity.current
    // the language (port 61c slice M3a): the chip, the fit and grid buttons; and, through a State, what the gesture says
    val tx = LocalTx.current
    val txS by rememberUpdatedState(tx)
    val iw = img.width.toDouble(); val ih = img.height.toDouble()
    // WHAT ZOOM 1 FITS (sp.js V.FR): the wall and 12° beyond its corners in 1 · Lines, the whole squared face in 2 · Mark.
    // It follows the lines while they move, so it is read through a State by the gesture, which outlives recompositions.
    val fr = fitTo ?: doubleArrayOf(-ox, -oy, iw - ox, ih - oy)
    val frS by rememberUpdatedState(fr)
    // THE PICTURE'S GEOMETRY, read through States too: in 1 · Lines the gesture is not restarted by a wider cut of the
    // same wall (its key has no picture in it), so it must see the cut on show now -- its offset and size -- not the one
    // it started with. Everything it holds is in view coordinates, which a wider cut does not move.
    val oxS by rememberUpdatedState(ox); val oyS by rememberUpdatedState(oy)
    val iwS by rememberUpdatedState(iw); val ihS by rememberUpdatedState(ih)
    val onBusyS by rememberUpdatedState(onBusy)
    val swallowS by rememberUpdatedState(swallow)
    val stageS by rememberUpdatedState(stage)
    // The gesture below outlives recompositions (it restarts only for a new surface, mode or -- off 1 · Lines --
    // squaring), so everything it reads that can change under it is read through these.
    val prepS by rememberUpdatedState(prep)
    val rectS by rememberUpdatedState(rect); val abS by rememberUpdatedState(ab)
    val pickS by rememberUpdatedState(pick); val sceneS by rememberUpdatedState(scene)
    val freeS by rememberUpdatedState(free)
    val onTapS by rememberUpdatedState(onTap); val onHandleS by rememberUpdatedState(onHandle)
    val onLineGrabS by rememberUpdatedState(onLineGrab)
    val onBeforeChangeS by rememberUpdatedState(onBeforeChange); val onMovedS by rememberUpdatedState(onMoved)
    val onChangedS by rememberUpdatedState(onChanged); val onOptionsS by rememberUpdatedState(onOptions)
    val stepAtS by rememberUpdatedState(stepAt); val onStepS by rememberUpdatedState(onStep)
    val toolS by rememberUpdatedState(tool); val onPlaceS by rememberUpdatedState(onPlace)
    val onLongPressS by rememberUpdatedState(onLongPress); val onRefuseS by rememberUpdatedState(onRefuse)
    val onLinesLockedS by rememberUpdatedState(onLinesLocked); val onRevertS by rememberUpdatedState(onRevert)
    val areaS by rememberUpdatedState(area)
    val onDragStartS by rememberUpdatedState(onDragStart); val onDragMoveS by rememberUpdatedState(onDragMove)
    val onDragEndS by rememberUpdatedState(onDragEnd); val onDragCancelS by rememberUpdatedState(onDragCancel)
    val onAreaTapS by rememberUpdatedState(onAreaTap); val onTapeTapS by rememberUpdatedState(onTapeTap)
    val onEndGuideS by rememberUpdatedState(onEndGuide); val onSayS by rememberUpdatedState(onSay)
    val onChainPressS by rememberUpdatedState(onChainPress); val onChainMoveS by rememberUpdatedState(onChainMove)
    val onChainCancelS by rememberUpdatedState(onChainCancel); val onChainFinishS by rememberUpdatedState(onChainFinish)
    val chainS by rememberUpdatedState(chain)
    // THE VIEW (sp.js Viewer, v43), in view coordinates. A new surface or step starts FITTED; the same wall with a wider cut
    // keeps its zoom and centre, which mean the same place in view coordinates. A 2 · Mark face is a new picture whenever
    // it is squared again, as before. While fitted, zoom is 1 and the centre is the fit rect's -- following the lines as
    // they move; a pinch or a pan leaves it, and zoom then goes from a third of fit (ZMIN) to 8x.
    // The view itself -- fitted, zoom, centre and every rule over them -- is SurveyPrep.PhotoView in :pano, where it is
    // tested; the gesture and the drawing below both map through it, so the mapping exists once.
    val viewKey: Any = if (mode == "lines") "lines:$tab" else img
    var view by remember(viewKey) { mutableStateOf(SurveyPrep.PhotoView()) }
    var loupe by remember { mutableStateOf<SpLoupe?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val tags = remember { mutableListOf<SurveyPrepTouch.Tag>() }
    var boxW by remember { mutableStateOf(1f) }
    var boxH by remember { mutableStateOf(1f) }
    // Where the photo and the fit button sit on screen, for keeping the magnifier off the button (v52 item 15)
    var photoAt by remember { mutableStateOf(Offset.Zero) }
    // THE LIFT UNDER THE PANEL (port 63 slice I2b; PhotoLift): where the photo's own place is -- its box BEFORE any
    // lift, in the dialog's root -- and that root's window, to put it on the screen beside the panel's top edge, which
    // is another window's. How far the photo moves up is PhotoLift.lift's answer, asked each time the panel's top
    // moves: nothing while no panel is open, nothing in landscape, and never more than the panel covers.
    var paneAt by remember { mutableStateOf(Offset.Zero) }
    val window = LocalView.current
    val conf = LocalConfiguration.current
    val land = conf.screenWidthDp > conf.screenHeightDp
    val liftPx: () -> Int = {
        val top = panelTop()
        val item = shown.item
        if (top == null || item == null) 0
        else {
            val at = IntArray(2)
            window.getLocationOnScreen(at)
            val y0 = at[1] + paneAt.y.toDouble()
            // the item WITH its code chip: the chip is what he pressed, and it stands over the item's top
            val tap = shown.chip?.tap
            PhotoLift.lift(y0, y0 + boxH, top.toDouble(), y0 + min(item.t, tap?.t ?: item.t), y0 + max(item.b, tap?.b ?: item.b),
                PhotoLift.MARGIN_DP * density.density, land).roundToInt()
        }
    }
    var fitAt by remember { mutableStateOf<Rect?>(null) }
    // ... and off the tool chip (v52 slice 7, ct52 FX14): read only while a chip is shown
    var chipAt by remember { mutableStateOf<Rect?>(null) }
    // THE CHIP'S LIST OF KINDS IS OPEN (port 62 slice L6; sp.js st.subpick). It DIES with the face, the step and the tool
    // it was opened on: a NEW state for each (the L6 review -- setTool: st.subpick=false, index61c2.html 6641), so the
    // same face and tool come back to it SHUT. The first version kept the face and tool it was opened for and compared
    // them, and going away and back found the list open again, unasked. Inside the photo's box a press on the photo, on
    // the chip's plain words (the photo's), on fit or on grid shuts it, as on the page (6811). The photo's press does it
    // through a State, because the gesture outlives recompositions and would otherwise go on shutting the state it
    // started with. More ▸ and the chip's cycling "as …" button do NOT shut it -- nor do they on the page, where each
    // keeps its click to itself (6618, 3091): driven, the list stays open over the More sheet and while "as" cycles.
    val kindOpen = remember(tab, mode, tool) { mutableStateOf(false) }
    val kindOpenS by rememberUpdatedState(kindOpen)
    // With Tape or Line on (v52 slice 9) the chip says what the tool does, live while a drag is pulled, and the
    // caution under it; with a type on, "Placing Door · tap the photo"
    val measTool = SurveyPrepPalette.isMeasTool(tool)
    // With Chain on (v52 slice 11) the chip counts the points, with the caution, and from the second a ✓ ends it
    val chainTool = tool == SurveyPrepPalette.CHAIN
    val chainN = chain?.takeIf { it.s == tab }?.nodes?.size ?: 0
    // THE GUIDE'S FADE (v52 slice 10, sp.js guideState): while a Tape or a Line is drawn, or an end dragged, the grid
    // and the two rays come in at 45 % and reach full in 150 ms; when the drawing ends they go out in 300 ms (the grid
    // stays if its button is on). The last guide is kept for the fade out: what was being drawn has gone by then.
    val guideHere = guide?.takeIf { it.s == tab && mode == "mark" }
    val gAlpha = remember { Animatable(0f) }
    val lastGuide = remember { arrayOfNulls<SurveyGuide.Guide>(1) }
    if (guideHere != null) lastGuide[0] = guideHere
    LaunchedEffect(guideHere != null) {
        if (guideHere != null) {
            gAlpha.snapTo(SurveyGuide.FADE_FROM.toFloat())
            gAlpha.animateTo(1f, tween(SurveyGuide.FADE_IN_MS, easing = LinearEasing))
        } else if (gAlpha.value > 0f) {
            gAlpha.animateTo(0f, tween(SurveyGuide.fadeOutMs(gAlpha.value.toDouble()), easing = LinearEasing))
        }
    }
    // ... and after it what the tap places the mark AS: "· as Client wish" in the Wish list stage (port 62 slice L4;
    // SurveyPrepPalette.chip: none at Survey, plain words where the phase fixes it, the cycling button while unread)
    // ... and, for a type with sub-kinds on this face, the KIND a tap places in the type's place, as a button: "Placing
    // Wardrobe ▾ · tap the photo" (port 62 slice L6; the tool's remembered kind, SurveyPrepPalette.subFor)
    val kindNow = SurveyPrepPalette.subFor(spKinds, tool, tab)
    val typeChip = if (mode != "mark" || chainTool || measTool) null else SurveyPrepPalette.chip(tx, tab, tool, stage, asPicked, sub = kindNow, wish = wish)
    val kinds = if (typeChip == null || typeChip.kindFrom < 0) null else SurveyPrepPalette.kindList(tx, tab, tool, kindNow)
    val chipText = if (mode != "mark") null
                   else if (chainTool) SurveyChain.chipText(tx, chainN)
                   else if (measTool) SurveyMeas.chipText(tx, tool, drag?.takeIf { it.s == tab }, area?.size ?: 0)
                   else typeChip?.text

    // THE FIT RECT IN THE BOX at zoom 1, letterboxed (Amit, 2026-10-11: "does not show full foto for marking"; sp.js
    // V.k): the scale fits both sides of whatever box the screen gives it (v52 slice 6: all the height left). The
    // picture beyond the fit rect -- a wall's cut past its corners -- shows round it and is reached by panning.
    /** The box as it is now: its size, what zoom 1 fits, and the picture on show (SurveyPrep.PhotoBox). */
    fun box() = SurveyPrep.PhotoBox(boxW.toDouble(), boxH.toDouble(), frS, oxS, oyS, iwS, ihS)
    fun k() = view.k(box())
    fun toS(x: Double, y: Double): FloatArray = view.toS(box(), x, y).let { floatArrayOf(it[0].toFloat(), it[1].toFloat()) }
    fun fromS(sx: Float, sy: Float): DoubleArray = view.fromS(box(), sx.toDouble(), sy.toDouble())

    /**
     * WHAT A FINGER TAKES ON 1 · LINES (v52 slice 12, sp.js hitLines; the order is SurveyRef.linesHit, tested in :pano):
     * the reference rectangle's corner within 20 dp -- it moves, like a line end; a LOCKED reference's corner -- picked,
     * nothing moves, and a drag says "Front wall reference is locked — unlock first"; a line's end within 18 dp; a line
     * within 20 dp; else a press INSIDE the reference picks it ([picked] gets its id) and nothing is grabbed -- its
     * padlock is in the row under the photo; it has no long press of its own since the menu went (port 63 slice I2b).
     * LOCKED LINES (v52 slice 8, sp.js 947-950): a grip or a line under the finger says so AT THE PRESS and nothing is
     * picked -- no selection, no nudge row, no grab (a drag then pans).
     */
    fun hitLines(sx: Float, sy: Float, picked: (String) -> Unit = {}): SpGrab? {
        val sf = prepS.surface(tab)
        val r = SurveyRef.of(sf)?.takeIf { SurveyRef.placed(it) }
        fun scr(p: DoubleArray) = toS(p[0], p[1]).let { q -> doubleArrayOf(q[0].toDouble(), q[1].toDouble()) }
        val at = fromS(sx, sy)
        val rq = r?.q
        val h = SurveyRef.linesHit(rq?.map { scr(it) }, r?.locked == true,
            SurveyPrep.SLOTS.associateWith { slot -> sf.lines.getValue(slot).map { scr(it) } },
            { slot -> SurveyPrep.distToLine(at, sf.lines.getValue(slot)) * k() },
            rq != null && SurveyRef.inside(at[0], at[1], rq), SurveyPrep.linesLocked(sf),
            sx.toDouble(), sy.toDouble(), density.density.toDouble())
        val rid = SurveyRef.id(tab)
        return when (h) {
            null -> null
            is SurveyRef.LinesHit.Corner -> {
                val i = h.i; val p0 = rq!![i].copyOf()
                SpGrab(p0[0], p0[1], SpSel(tab, id = rid), null,
                    focus = { SurveyRef.of(sf)?.q?.getOrNull(i) ?: p0 }) { ix, iy -> SurveyRef.moveCorner(sf, i, ix, iy) }
            }
            is SurveyRef.LinesHit.RefLocked -> SpGrab(at[0], at[1], SpSel(tab, id = rid), null, SurveyRef.lockedSaid(txS, tab), said = true) { _, _ -> }
            is SurveyRef.LinesHit.End -> {
                val slot = h.slot; val j = h.j; val p0 = sf.lines.getValue(slot)[j]
                SpGrab(p0[0], p0[1], SpSel(tab, line = slot), slot) { ix, iy ->
                    sf.lines.getValue(slot)[j] = doubleArrayOf(ix, iy); sf.set[slot] = true }
            }
            is SurveyRef.LinesHit.Body -> {
                val slot = h.slot
                val start = sf.lines.getValue(slot).map { it.copyOf() }
                SpGrab(at[0], at[1], SpSel(tab, line = slot), slot) { ix, iy ->
                    sf.lines[slot] = Array(2) { i -> doubleArrayOf(start[i][0] + ix - at[0], start[i][1] + iy - at[1]) }; sf.set[slot] = true }
            }
            is SurveyRef.LinesHit.LinesLocked -> { onLinesLockedS(); null }
            is SurveyRef.LinesHit.Inside -> { onLineGrabS(SpSel(tab, id = rid)); picked(rid); null }
        }
    }

    /** Every chain on this face with its points on the canvas, px (v52 slice 11). */
    fun chainsOnScreen(): List<Pair<String, List<DoubleArray>>> {
        val r = rectS ?: return emptyList(); val sq = r.sq
        return prepS.surface(tab).chains.map { c ->
            c.id to c.nodes.map { p -> toS(sq.x(p[0]), sq.y(p[1])).let { q -> doubleArrayOf(q[0].toDouble(), q[1].toDouble()) } } }
    }

    /**
     * A CHAIN'S POINT PRESSED (v52 slice 11, sp.js kNodeGrab; items 7 and 14): the chain is picked (through the grab's
     * selection) and the point moves ALONG the chain, between its neighbours, snapping onto the face's and the marks'
     * edges within 25 mm or 14 dp (SurveyChain.nodeMove), one ↶ step, once the finger leaves the dead zone ([SpGrab.gate]).
     * A locked chain is picked and nothing moves: "FK1 is locked — unlock to move it". Null: no such point.
     */
    fun nodeGrab(cid: String, i: Int): SpGrab? {
        val r = rectS ?: return null; val sq = r.sq
        val c = prepS.surface(tab).chains.firstOrNull { it.id == cid } ?: return null
        val p0 = c.nodes.getOrNull(i) ?: return null
        val px = sq.x(p0[0]); val py = sq.y(p0[1])
        val pick = SpSel(tab, id = c.id)
        if (SurveyPrep.isLocked(c)) return SpGrab(px, py, pick, null, c.code, endLock = true, gate = true) { _, _ -> }
        // at Estimation a chain is read-only (port 62 slice L4, PhaseTools.editable): picked, nothing moves, and a drag
        // says "FK1 · Estimation changes nothing — …"
        if (!PhaseTools.editable(c, stageS)) return SpGrab(px, py, pick, null, PhaseTools.refuseText(txS, c, stageS), gate = true, said = true) { _, _ -> }
        // 14 dp in face mm at the scale the press was made at
        val tol = SurveyGuide.endTol(density.density.toDouble(), SurveyGuide.mmPerCanvasPx(sq.mpp, k()))
        val s = tab
        return SpGrab(px, py, pick, null, gate = true,
            focus = { c.nodes.getOrNull(i)?.let { q -> doubleArrayOf(sq.x(q[0]), sq.y(q[1])) } ?: doubleArrayOf(px, py) }) { ix, iy ->
            val ab = abS
            SurveyChain.nodeMove(s, c, i, doubleArrayOf(sq.mmX(ix), sq.mmY(iy)), ab[0], ab[1], prepS.surface(s).marks, tol)
        }
    }

    /** With Chain on: a press within 16 dp of a chain's point grabs that point (sp.js hit, before the Chain tool's new
     *  point); null: the press is a new point. */
    fun chainNodeAt(sx: Float, sy: Float): SpGrab? =
        SurveyChain.nodeAt(chainsOnScreen(), sx.toDouble(), sy.toDouble(), SurveyChain.NODE_HIT_DP * density.density)
            ?.let { (cid, i) -> nodeGrab(cid, i) }

    /** HIT-ORDER STEP 9 (v52 slice 11, sp.js kHitLine): with Select on and nothing else under the finger, the chain whose
     *  line is within 12 dp -- before a tape or a Line. Its id, or null. */
    fun hitChain(sx: Float, sy: Float): String? =
        SurveyChain.pick(chainsOnScreen(), sx.toDouble(), sy.toDouble(), SurveyChain.PICK_DP * density.density)

    /** Canvas px ([sx], [sy]) as mm on the squared face, with the chain's snapping distance there (25 mm or 14 dp). */
    fun chainAt(sx: Float, sy: Float): Pair<DoubleArray, Double>? {
        val r = rectS ?: return null; val at = fromS(sx, sy)
        return doubleArrayOf(r.sq.mmX(at[0]), r.sq.mmY(at[1])) to
            SurveyGuide.endTol(density.density.toDouble(), SurveyGuide.mmPerCanvasPx(r.sq.mpp, k()))
    }

    /**
     * THE HIT ORDER (v52 item 14; Amit, 13 Oct 2026 21:06 IST: "Check any mark tools handles , not every
     * handle works as expected like center handles"): the picked mark's eight tabs first, then a number tag
     * (TAP A NUMBER ON THE PHOTO TO MEASURE IT, Amit, 2026-10-10), then the marks topmost first -- MOVE
     * FREELY, THEN SET ITS BOUNDARIES: anywhere on a mark moves it, only the picked mark's tabs resize.
     * The order itself is SurveyPrepTouch.hit, tested in :pano; this only measures and acts.
     */
    /** The open face's marks as drawn on the canvas, for the hit test (SurveyPrepTouch.Drawn); none without a squared face. */
    fun drawnMarks(): List<SurveyPrepTouch.Drawn> {
        val r = rectS ?: return emptyList(); val sq = r.sq
        // a point (v52) is a spot: its 25 mm on screen goes with it, so it is grabbed round its centre and never resized
        // ... and so is a Note's pin (port 62 slice L6; sp.js 5791 and 5809: `ISPOINT(e.t)||L53.isNote(e)`)
        return prepS.surface(tab).marks.map { e ->
            val p = toS(sq.x(e.x0), sq.y(e.y1)); val q = toS(sq.x(e.x1), sq.y(e.y0))
            SurveyPrepTouch.Drawn(e.id, p[0].toDouble(), q[0].toDouble(), p[1].toDouble(), q[1].toDouble(),
                // A MARK WHOSE CORNERS ARE FREE (port 63 slice Q2; DESIGN-quad §3.4): its four corners as drawn, q0 … q3 --
                // the HELD one is pressed by them where the eight tabs stood, and every one's body counts only inside
                // its shape, so the empty corner of its bounding box no longer hides what is under it
                corners = Quad.freeCorners(e, freeS(e))?.map { c -> toS(sq.x(c[0]), sq.y(c[1])).let { at -> doubleArrayOf(at[0].toDouble(), at[1].toDouble()) } },
                spot = if (SurveyPrep.isSpot(e.t)) SurveyPrep.SPOT / 2 / sq.mpp * k() else null)
        }
    }

    /**
     * A TAPE, A LINE AND AN AREA MOVE BY THEIR BODY (port 63 slice F1; Amit, 16 Nov 2026: "tape mark does not move unless
     * its end points are moved. difficult for moving it from one point to other."). A press on the PICKED one's body --
     * within 12 dp of its line, of a tape's band or of an area's outline, and outside its ends' 14 dp -- grabs it whole:
     * a drag moves every point by the same delta, stopped at the face's edge so its shape never changes
     * (SurveyGuide.bodyMove), one ↶ step, once the finger has left the dead zone (SpGrab.gate), so the tap that picks it
     * never nudges it -- since port 63 slice I1b only the HELD one's (Pick.handleId), and only once the finger is
     * Pick.BODY_SLOP_DP from where it went down. As a held mark's body: no tool on, in 2 · Mark; a LOCKED one does not move,
     * and a drag says "F-T1 is locked — unlock to move it"; one the phase holds read-only says the phase's line; a long
     * still press opens its panel. Its reading is not touched. WHETHER the press is on the body at all is
     * SurveyGuide.bodyPress, tested in :pano. Null: it is not -- the press goes on down the hit order.
     */
    fun bodyGrab(sx: Float, sy: Float): SpGrab? {
        val r = rectS ?: return null; val sq = r.sq
        val sid = Pick.handleId(pickS) ?: return null
        val m = prepS.surface(tab).meas.firstOrNull { it.id == sid } ?: return null
        val scr = m.pts.map { p -> toS(sq.x(p[0]), sq.y(p[1])).let { q -> doubleArrayOf(q[0].toDouble(), q[1].toDouble()) } }
        val dpx = density.density.toDouble()
        val bp = SurveyGuide.bodyPress(mode == "mark", toolS, m, !areaS.isNullOrEmpty(), scr, sx.toDouble(), sy.toDouble(),
            SurveyGuide.END_HIT_DP * dpx, SurveyMeas.PICK_DP * dpx,
            if (m.kind == SurveyMeas.TAPE) SurveyMeas.bandHalfPx(k() / sq.mpp, dpx) else 0.0) ?: return null
        val at = fromS(sx, sy); val pick = SpSel(tab, id = m.id)
        if (bp is SurveyGuide.BodyPress.Locked) return SpGrab(at[0], at[1], pick, null, bp.code, endLock = true, gate = true) { _, _ -> }
        // at Estimation a Tape, a Line and an area are read-only (PhaseTools.editable): picked, nothing moves, a drag says why
        if (!PhaseTools.editable(m, stageS)) return SpGrab(at[0], at[1], pick, null, PhaseTools.refuseText(txS, m, stageS), gate = true, said = true) { _, _ -> }
        val start = m.pts.map { it.copyOf() }; val mx0 = sq.mmX(at[0]); val my0 = sq.mmY(at[1])
        return SpGrab(at[0], at[1], pick, null, slop = true) { jx, jy ->
            val ab = abS
            SurveyGuide.bodyMove(m, start, sq.mmX(jx) - mx0, sq.mmY(jy) - my0, ab[0], ab[1])
        }
    }

    /**
     * WHAT IS UNDER A PRESS ON 2 · MARK WITH NO TOOL ON (port 63 slice I1b; DESIGN-imagemeter §3, "The hit order"): the
     * HELD item's handles first -- its tabs, a held chain's points -- then THE PICKED ITEM'S CODE CHIP (slice I2b), then
     * a figure, then the held Tape's, Line's or area's body, then the marks topmost first. Only the held item's handles take a press (Pick.handleId): a mark the
     * walk reached is pressed as any other mark is, by its body. The order is SurveyPrepTouch.hit, tested in :pano.
     * Nothing here picks or moves: the press is the tap's when it lifts (onTap), and only Pick.drag lets a drag move.
     */
    fun markHit(sx: Float, sy: Float): SurveyPrepTouch.Hit? {
        if (rectS == null) return null
        val els = prepS.surface(tab).marks
        val tol = with(density) { 16.dp.toPx() }.toDouble()
        val hid = Pick.handleId(pickS)
        val selId = hid?.takeIf { sid -> els.any { it.id == sid } }
        val nodes = hid?.let { sid -> chainsOnScreen().filter { it.first == sid }.map { (cid, pts) -> SurveyPrepTouch.Nodes(cid, pts) } } ?: emptyList()
        // ... and the picked item's code chip, where the drawing put it: after the handles, before everything else
        return SurveyPrepTouch.hit(drawnMarks(), selId, tags.toList(), sx.toDouble(), sy.toDouble(), tol, density.density.toDouble(),
            nodes, SurveyChain.NODE_HIT_DP * density.density, body = bodyGrab(sx, sy) != null, chip = shown.chip?.tap)
    }

    /** The item a press under [h] is on ([h] what [markHit] found; [line] the line within 12 dp when it found nothing):
     *  the long press's item, and the one Pick.drag is asked about. A figure's is its owner's. */
    fun pressId(h: SurveyPrepTouch.Hit?, line: String?): String? = when (h) {
        is SurveyPrepTouch.Hit.Mark -> h.id
        is SurveyPrepTouch.Hit.Node -> h.id
        is SurveyPrepTouch.Hit.Body -> pickS.picked
        // the picked item's code chip: the picked item's -- a long press on it is a long press on the item
        is SurveyPrepTouch.Hit.Code -> pickS.picked
        is SurveyPrepTouch.Hit.Tag -> prepS.ownerOf(h.code)?.id
        null -> line
    }

    /**
     * THE GRAB A PRESS UNDER [h] MAKES -- ONLY THE HELD ITEM MOVES (Pick.drag; DESIGN-imagemeter §3, §8.1): a held mark by a
     * tab (it resizes, from the first pixel, as built) or by its body (it moves whole after Pick.BODY_SLOP_DP); the held
     * Tape's, Line's or area's body (bodyGrab); a held chain's point (nodeGrab). The PICKED item that is locked, or that
     * the phase holds read-only, makes a grab that moves nothing and says why once the finger has moved. Anything else
     * -- an unpicked mark, a mark the walk reached, a figure, nothing -- makes none: the drag pans.
     */
    fun markGrab(h: SurveyPrepTouch.Hit?, sx: Float, sy: Float): SpGrab? {
        val r = rectS ?: return null; val sq = r.sq; val ab = abS
        return when (h) {
            // a press on the code chip grabs nothing, as one on a figure: a drag from it pans
            null, is SurveyPrepTouch.Hit.Tag, is SurveyPrepTouch.Hit.Code -> null
            is SurveyPrepTouch.Hit.Body -> bodyGrab(sx, sy)
            is SurveyPrepTouch.Hit.Node -> if (Pick.handles(pickS, h.id)) nodeGrab(h.id, h.i) else null
            is SurveyPrepTouch.Hit.Mark -> {
                val e = prepS.surface(tab).marks.firstOrNull { it.id == h.id } ?: return null
                val at = fromS(sx, sy)
                when (Pick.drag(sceneS, pickS, e.id)) {
                    Pick.Drag.PAN -> null
                    Pick.Drag.LOCKED -> SpGrab(at[0], at[1], SpSel(tab, id = e.id), null, e.code) { _, _ -> }
                    // A MARK OF AN EARLIER PHASE IS READ-ONLY (port 62 slice L4; sp.js moveEl's `!P54.spEdit(e)`): nothing
                    // moves, no undo entry, and once the finger has really moved it says why
                    Pick.Drag.READ_ONLY -> SpGrab(at[0], at[1], SpSel(tab, id = e.id), null, PhaseTools.refuseText(txS, e, stageS), said = true) { _, _ -> }
                    Pick.Drag.MOVE -> {
                        val part = h.part
                        val start = e.copy(); val mx0 = sq.mmX(at[0]); val my0 = sq.mmY(at[1])
                        val ci = Quad.cornerOf(part)
                        if (ci != null) {
                            // A CORNER DRAGGED BY ITSELF (port 63 slice Q2; DESIGN-quad §3.2), built as a Line's end is
                            // (endHit): it moves only once the finger has left the dead zone, so a tap on its handle
                            // moves nothing; it starts from the CORNER, not from where the finger missed it; the
                            // magnifier looks at the corner where it has snapped to; a second finger puts it back. Where
                            // it goes is Quad.drag's -- kept on the face, a side within 5° of upright or level snapping
                            // straight within a Line end's snapping distance (25 mm, or 14 dp at this zoom), and STOPPING
                            // where the shape would break (null: nothing moves and nothing is said) -- and its guide's
                            // two rays run through the corner, the ray along a side that is straight drawn bold.
                            val c0 = Quad.corners(start)[ci]; val px = sq.x(c0[0]); val py = sq.y(c0[1])
                            val tol = SurveyGuide.endTol(density.density.toDouble(), SurveyGuide.mmPerCanvasPx(sq.mpp, k()))
                            val s = tab
                            SpGrab(px, py, SpSel(tab, id = e.id, part = part), null,
                                focus = { Quad.corners(e)[ci].let { q -> doubleArrayOf(sq.x(q[0]), sq.y(q[1])) } },
                                cancel = { onEndGuideS(null) }, gate = true, same = { Quad.unmoved(e, start) }) { jx, jy ->
                                Quad.drag(e, start, ci, sq.mmX(jx) - c0[0], sq.mmY(jy) - c0[1], ab[0], ab[1], tol)?.let { went -> onEndGuideS(Quad.guide(s, went)) }
                            }
                        }
                        else SpGrab(at[0], at[1], SpSel(tab, id = e.id, part = part), null, slop = part == "body") { jx, jy ->
                            SurveyPrep.moveMark(e, start, part, sq.mmX(jx) - mx0, sq.mmY(jy) - my0, ab[0], ab[1])
                            SurveyPrep.snapMark(e, part, ab[0], ab[1])
                        }
                    }
                }
            }
        }
    }

    /**
     * A type placed under the finger at ([sx], [sy]) canvas px, and a grab that moves the new mark whole -- a drag
     * that starts on empty photo with a type on places it where the finger went down and carries it (sp.js
     * placeAt, called on the press). [t] is the type captured when the press began. Null when refused (off the
     * face: the note says so) or without a squared face.
     */
    fun placeGrab(sx: Float, sy: Float, t: String): SpGrab? {
        val r = rectS ?: return null; val sq = r.sq; val ab = abS
        val at = fromS(sx, sy); val mx = sq.mmX(at[0]); val my = sq.mmY(at[1])
        val e = onPlaceS(t, mx, my) ?: return null
        val start = e.copy()
        return SpGrab(at[0], at[1], SpSel(tab, id = e.id), null) { jx, jy ->
            SurveyPrep.moveMark(e, start, "body", sq.mmX(jx) - mx, sq.mmY(jy) - my, ab[0], ab[1])
            SurveyPrep.snapMark(e, "body", ab[0], ab[1])
        }
    }

    /** Canvas px ([sx], [sy]) as mm on the squared face; null without one. */
    fun mmAt(sx: Float, sy: Float): DoubleArray? {
        val r = rectS ?: return null; val at = fromS(sx, sy)
        return doubleArrayOf(r.sq.mmX(at[0]), r.sq.mmY(at[1]))
    }

    /** HIT-ORDER STEP 10 (v52 slice 9, sp.js mHit): with Select on and nothing else under the finger, the tape band or
     *  Line within 12 dp of it -- the nearest. Its id, or null. */
    fun hitMeas(sx: Float, sy: Float): String? {
        val r = rectS ?: return null; val sq = r.sq
        val ms = prepS.surface(tab).meas.filter { SurveyMeas.known(it.kind) }
        if (ms.isEmpty()) return null
        val ppm = k() / sq.mpp     // canvas px per face mm
        val dpx = density.density.toDouble()
        val shapes = ms.map { m -> m to m.pts.map { p -> toS(sq.x(p[0]), sq.y(p[1])).let { q -> doubleArrayOf(q[0].toDouble(), q[1].toDouble()) } } }
        return SurveyMeas.pick(shapes, sx.toDouble(), sy.toDouble(), SurveyMeas.PICK_DP * dpx) { m ->
            if (m.kind == SurveyMeas.TAPE) SurveyMeas.bandHalfPx(ppm, dpx) else 0.0 }
    }

    /**
     * END POINTS THAT MOVE (v52 slice 10, item 8; Amit, 14 Oct 2026 06:30 IST: "i can not move measure line once drawn.
     * i should be able to place it by moving its end points."; sp.js endHit / endGrab): a press within 14 dp of the
     * SELECTED Line's or tape's end, or an area's corner, on this face -- first in the hit order, before the marks.
     * Its grab moves that one point (SurveyGuide.endMove: kept on the face, 5° onto the other end's horizontal or
     * vertical, onto the face's and the marks' edges within 25 mm or 14 dp, 0.1 mm), the guide running through the
     * fixed end; a locked one is picked and does not move. Not while a Line area is being tapped (its taps are
     * corners). Null: no end under the finger.
     */
    fun endHit(sx: Float, sy: Float, tool: String): SpEnd? {
        val r = rectS ?: return null; val sq = r.sq
        // the HELD item's ends only (port 63 slice I1b, Pick.handleId): a Line the walk reached shows none
        val sid = Pick.handleId(pickS) ?: return null
        val m = prepS.surface(tab).meas.firstOrNull { it.id == sid } ?: return null
        val scr = m.pts.map { p -> toS(sq.x(p[0]), sq.y(p[1])).let { q -> doubleArrayOf(q[0].toDouble(), q[1].toDouble()) } }
        // WHAT THE PRESS IS -- grab, locked, or a new one from the end -- is decided in :pano, where it is tested
        val ep = SurveyGuide.endPress(mode == "mark", tool, m, !areaS.isNullOrEmpty(), scr, sx.toDouble(), sy.toDouble(),
            SurveyGuide.END_HIT_DP * density.density) ?: return null
        val i = when (ep) {
            is SurveyGuide.EndPress.StartNew -> return SpEnd(null, ep.mm)
            is SurveyGuide.EndPress.Locked -> ep.i
            is SurveyGuide.EndPress.Grab -> ep.i
        }
        val p0 = m.pts[i].copyOf(); val px = sq.x(p0[0]); val py = sq.y(p0[1])
        val pick = SpSel(tab, id = m.id)
        if (ep is SurveyGuide.EndPress.Locked) return SpEnd(SpGrab(px, py, pick, null, ep.code, endLock = true) { _, _ -> }, p0)
        // at Estimation a Tape, a Line and an area are read-only (port 62 slice L4, PhaseTools.editable): the end is
        // picked and does not move, and a drag says "F-M1 · Estimation changes nothing — …"
        if (!PhaseTools.editable(m, stageS)) return SpEnd(SpGrab(px, py, pick, null, PhaseTools.refuseText(txS, m, stageS), said = true) { _, _ -> }, p0)
        // 14 dp in face mm at the scale the press was made at
        val tol = SurveyGuide.endTol(density.density.toDouble(), SurveyGuide.mmPerCanvasPx(sq.mpp, k()))
        val s = tab
        val g = SpGrab(px, py, pick, null,
            focus = { m.pts.getOrNull(i)?.let { q -> doubleArrayOf(sq.x(q[0]), sq.y(q[1])) } ?: doubleArrayOf(px, py) },
            cancel = { onEndGuideS(null) }) { ix, iy ->
            val ab = abS
            SurveyGuide.endMove(s, m, i, doubleArrayOf(sq.mmX(ix), sq.mmY(iy)), ab[0], ab[1], prepS.surface(s).marks, tol)?.let { e ->
                m.pts[i] = e.p
                onEndGuideS(SurveyGuide.endGuide(s, m, e))
            }
        }
        return SpEnd(g, p0, i)
    }

    fun loupeFor(g: SpGrab, ix: Double, iy: Double, finger: Offset): SpLoupe {
        val j = g.focusSlot?.let { SurveyPrep.junctions(tab, prepS.surface(tab).lines, it) }
        // an end being dragged: the magnifier shows the END where it has snapped to, not the finger's pixel (v52 slice 10)
        return SpLoupe(j ?: listOf(g.focus?.invoke() ?: doubleArrayOf(ix, iy)), finger)
    }

    // THE PHOTO PANS ONLY IF THE GOLD FIGURE IS OFF SCREEN (port 63 slice M2; DESIGN-imagemeter §4.3 item 2): when the
    // gold moves BY ITSELF -- a reading, `▸`, the keypad's Next -- and none of what it measures is in the box (the photo
    // is zoomed elsewhere), the view moves, at its own zoom, to centre it. At fit nothing ever moves; a tap that makes a
    // figure gold never pans (he is looking at it). The rule is MeasureFlow.span / panTo, tested in :pano.
    LaunchedEffect(walked) {
        val code = pick.gold
        val r = rect
        if (walked > 0 && mode == StepRoute.MARK && code != null && r != null && boxW > 1f && boxH > 1f && prep.ownerOf(code)?.s == tab) {
            val at = MeasureFlow.span(prep, code) { _ -> ab }
            if (at != null) MeasureFlow.panTo(view, box(), r.sq.x(at[0]), r.sq.y(at[1]), r.sq.x(at[2]), r.sq.y(at[3]))?.let { v -> view = v; tick++ }
        }
    }

    // THE PHOTO'S PLACE, AND THE PHOTO IN IT (port 63 slice I2b): the outer box keeps its place and cuts what leaves it;
    // the photo inside is moved UP by the lift while the panel stands over its foot (liftPx; PhotoLift) -- a layout
    // offset, so everything on the photo, drawn and pressed, moves with it and every touch maps through the lift.
    Box(modifier.clip(RoundedCornerShape(12.dp)).onGloballyPositioned { paneAt = it.positionInRoot() }) {
    Box(Modifier.fillMaxSize().offset { IntOffset(0, -liftPx()) }.background(Color.Black)
        .onSizeChanged { boxW = it.width.toFloat(); boxH = it.height.toFloat() }
        .onGloballyPositioned { photoAt = it.positionInRoot() }
        // NOT KEYED ON THE PICTURE (review): in 1 · Lines a wider cut of the same wall is a new bitmap, and a restart
        // under a held finger dropped the drag; the gesture reads the picture through States instead. Off 1 · Lines a new
        // squaring is a new face (its rect), as before; in 1 · Lines the rect is not read, so it restarts nothing.
        .pointerInput(tab, mode, if (mode == "lines") null else rect) {
            // THE ONE GESTURE LOOP (v52 slice 7). What a finger is doing -- press, drag, tap, long press, double tap,
            // or cancelled by a second finger -- is decided by GestureClassifier in :pano, where it is tested; this
            // only feeds it what the system reports (and the clock, for the long press) and acts on its answers.
            // It outlives gestures, so a double tap is seen across two of them.
            val gc = GestureClassifier(viewConfiguration.touchSlop.toDouble(), GestureClassifier.DOUBLE_TAP_DP.dp.toPx().toDouble(),
                still = GestureClassifier.GRAB_STILL_DP.dp.toPx().toDouble())
            awaitEachGesture {
                val first = awaitFirstDown()
                first.consume()
                // a press anywhere on the photo shuts the chip's list of kinds, and goes on to do its own work (sp.js 6811)
                kindOpenS.value = false
                // WITH THE + STRIP OPEN THE TOUCH CLOSES IT AND IS SPENT (the review of the strip): nothing is placed,
                // picked, moved, panned or zoomed until every finger is up, and no tap is left for a double tap
                if (swallowS()) {
                    gc.reset()
                    do {
                        val ev = awaitPointerEvent()
                        ev.changes.forEach { it.consume() }
                    } while (ev.changes.any { it.pressed })
                    return@awaitEachGesture
                }
                // A PRESS JUST UNDER THE STEP STRIP IS THE STEP'S (v52 slice 6, ct52 X1 / FX3): within 48 dp below a
                // step's top it opens that step, on release, and is never a pan, a grab or a draw; 70 dp down it is the
                // photo's again. The fit button (its own tap) keeps its own.
                val routed = stepAtS(first.position.x + photoAt.x, first.position.y + photoAt.y)
                if (routed != null) {
                    gc.reset()
                    do {
                        val ev = awaitPointerEvent()
                        ev.changes.forEach { it.consume() }
                    } while (ev.changes.any { it.pressed })
                    onStepS(routed)
                    return@awaitEachGesture
                }
                var grab: SpGrab? = null; var pinch = false; var moved = false; var snapped = false
                // a locked thing's refusal is said once per gesture; after a long press took an item the rest of
                // the gesture is spent (nothing drags, pans or places) -- its panel opens when the finger lifts
                var refused = false; var spent = false
                // the item a long press took, whose panel opens at the lift (port 63 slice I2b); and whether the gesture
                // ended as a lift at all -- a system cancel (palm rejection) opens nothing
                var longId: String? = null
                var lifted = false
                // 2 · MARK WITH NO TOOL ON (port 63 slice I1b): what was under the press -- the hit, and when nothing was hit
                // the Tape, Line, area or chain whose line the finger was on -- for the tap it lifts as (onTap)
                var pressHit: SurveyPrepTouch.Hit? = null
                var pressLine: String? = null
                var lastPinch = 0f; var lastMid = Offset.Zero
                val slideCx = view.centreX(box()); val slideCy = view.centreY(box())
                // the tool as the press began: a tap places the type that was on when the finger went down
                val tool0 = toolS
                val placing = mode == "mark" && SurveyPrepPalette.isType(tool0)
                // TAPE OR LINE ON (v52 slice 9): a drag pulls one from where the finger went down; a tap is a Line area's
                // corner (or, with Tape, the hint); nothing under the finger is picked or moved meanwhile (sp.js hit)
                val measOn = mode == "mark" && SurveyPrepPalette.isMeasTool(tool0)
                // CHAIN ON (v52 slice 11, sp.js hit / kGrab): a press on a chain's point grabs it; anything else is a point --
                // a tap adds it where the finger lifts, a drag adds it where the finger went down and carries it; a double
                // tap ends the chain. Nothing else under the finger is picked or moved meanwhile.
                val chainOn = mode == "mark" && tool0 == SurveyPrepPalette.CHAIN
                // 2 · MARK WITH NO TOOL ON (port 63 slice I1b; DESIGN-imagemeter §3): A PRESS PICKS NOTHING when it goes
                // down -- a thumb resting on the photo while the other hand holds the laser must change nothing -- and acts
                // when it lifts as a tap (onTap). Only the HELD item's body or handle moves (Pick.drag); a drag on anything
                // else pans, and a pinch zooms.
                val selecting = mode == StepRoute.MARK && !SurveyPrepPalette.armed(tool0)
                // the finger slid the photo: a press that panned is not a slow tap
                var panned = false
                // the point this press added to the chain being drawn (its index), and whether the press tried to add one
                var chainIdx: Int? = null
                var chainTried = false
                var draft: SurveyMeas.Draft? = null
                var measDragged = false
                // a long still press with Tape or Line on is a slow tap: it acts when the finger lifts without a drag
                var heldTap = false
                var gone = false
                // v52 slice 10: with Tape or Line on, a press on the selected item's end starts the new one from that
                // very point (tapes laid end to end, ct52 FX13); with Select on, the press grabbed an end
                var startAt: DoubleArray? = null
                var endGrabbed = false
                // port 63 slice Q2: the press grabbed a CORNER of the held mark -- its guide goes off when the gesture ends
                var cornerGrabbed = false
                // ... and whether that mark is where and how it was when the corner was grabbed (SpGrab.same)
                var cornerSame: (() -> Boolean)? = null
                // the grab moves only past the dead zone: an end's (slice 10) or a chain's point (slice 11, SpGrab.gate)
                var gated = false
                // v52 slice 10 review: an end moves only once the finger has left the touch slop (4 dp at least), so a
                // press that lifts as a tap never moved it; and a cancel puts it back only for a second finger
                val endGate = SurveyGuide.EndGate(max(SurveyGuide.END_DEAD_DP.dp.toPx().toDouble(), viewConfiguration.touchSlop.toDouble()))
                // ... and the HELD item's body only once the finger is Pick.BODY_SLOP_DP away (port 63 slice I1b, SpGrab.slop)
                val bodyGate = SurveyGuide.EndGate(max(Pick.BODY_SLOP_DP.dp.toPx().toDouble(), viewConfiguration.touchSlop.toDouble()))
                var secondFinger = false

                fun tapAt(x: Double, y: Double) {
                    if (grab == null && placing) placeGrab(x.toFloat(), y.toFloat(), tool0)
                }
                /** A tap with Tape or Line on, at canvas ([x], [y]): the Tape's hint, or a Line area's corner. */
                fun measTap(x: Double, y: Double, dbl: Boolean) {
                    if (tool0 == SurveyPrepPalette.TAPE) { onTapeTapS(); return }
                    val mm = startAt ?: mmAt(x.toFloat(), y.toFloat()) ?: return
                    val a = areaS; val r = rectS
                    val near = a != null && a.isNotEmpty() && r != null &&
                        toS(r.sq.x(a[0][0]), r.sq.y(a[0][1])).let { q ->
                            SurveyMeas.nearFirst(doubleArrayOf(q[0].toDouble(), q[1].toDouble()), x, y, a.size, 1.dp.toPx().toDouble()) }
                    onAreaTapS(mm, near, dbl)
                }
                /** A tap with Chain on at canvas ([x], [y]): a new point there -- unless the press grabbed a chain's point. */
                fun chainTap(x: Double, y: Double) {
                    if (grab != null || chainTried) return
                    chainTried = true
                    chainAt(x.toFloat(), y.toFloat())?.let { (mm, tl) -> onChainPressS(mm, tl) }
                }
                fun act(evs: List<GestureClassifier.Event>) {
                    for (e in evs) if (!spent) when (e) {
                        // the press. 1 · Lines: what is under it is taken now, as sp.js takes it on pointerdown. 2 · Mark with
                        // no tool on (port 63 slice I1b): NOTHING IS PICKED -- what is under it is kept for the tap it lifts as,
                        // and only a press on the HELD item's body or handle grabs it (markGrab, through Pick.drag)
                        is GestureClassifier.Event.Down -> {
                            // FIRST, THE HELD ITEM'S ENDS (v52 slice 10, sp.js hit): with no tool on the press grabs the end;
                            // with Tape or Line on it starts a NEW one there -- it never stretches the old one
                            val eh = endHit(e.x.toFloat(), e.y.toFloat(), tool0)
                            val eg = eh?.grab
                            if (eh != null && eg == null) startAt = eh.mm
                            else if (eg != null) {
                                grab = eg; endGrabbed = true; gated = true; gc.grabbed()
                                // an end of the held item pressed: that end is the part last touched (Pick.handle)
                                eh?.i?.let { pi -> onHandleS(NudgePad.pointPart(pi)) }
                            }
                            // CHAIN ON: a chain's point under the finger is grabbed (and its chain picked); else nothing yet
                            else if (chainOn) chainNodeAt(e.x.toFloat(), e.y.toFloat())?.let { g ->
                                grab = g; gated = true; gc.grabbed() }
                            else if (mode == StepRoute.LINES) {
                                // 1 · Lines: a press inside the reference picks it (v52 slice 12)
                                val h = hitLines(e.x.toFloat(), e.y.toFloat())
                                // a grab follows the finger from the first pixel (no slop dead zone), as sp.js moves it
                                if (h != null) { grab = h; if (h.gate) gated = true; onLineGrabS(h.sel); gc.grabbed() }
                            } else if (selecting) {
                                val h = markHit(e.x.toFloat(), e.y.toFloat())
                                pressHit = h
                                // nothing hit: a chain within 12 dp of its line (v52 slice 11), else a Tape or a Line within 12 dp
                                if (h == null) pressLine = hitChain(e.x.toFloat(), e.y.toFloat()) ?: hitMeas(e.x.toFloat(), e.y.toFloat())
                                val g = markGrab(h, e.x.toFloat(), e.y.toFloat())
                                if (g != null) {
                                    grab = g; if (g.gate) gated = true; gc.grabbed()
                                    // a handle of the held item pressed: that part is the one last touched (Pick.handle)
                                    val pt = g.sel.part
                                    if (g.locked == null && Quad.cornerOf(pt) != null) cornerGrabbed = true
                                    if (cornerGrabbed) cornerSame = g.same
                                    if (g.locked == null && pt != "body") onHandleS(pt)
                                    else if (h is SurveyPrepTouch.Hit.Node && g.locked == null) onHandleS(Pick.nodePart(h.i))
                                }
                            }
                        }
                        // A DRAG WITH TAPE OR LINE ON PULLS ONE (v52 slice 9): from the down point, snapped at 5° to the face's
                        // horizontal or vertical (SurveyMeas.Draft), the magnifier on the finger; let go, it is plotted or
                        // refused by the dialog. With a Line area started, a drag draws nothing (sp.js: taps only).
                        is GestureClassifier.Event.Drag -> if (measOn) {
                            if (draft == null && !(tool0 == SurveyPrepPalette.LINE && !areaS.isNullOrEmpty())) {
                                val m0 = startAt ?: mmAt((e.x - e.dx).toFloat(), (e.y - e.dy).toFloat())
                                val ab0 = abS
                                if (m0 != null) {
                                    val d = SurveyMeas.Draft(tab, if (tool0 == SurveyPrepPalette.TAPE) SurveyMeas.TAPE else SurveyMeas.LINE, m0, ab0[0], ab0[1])
                                    draft = d; measDragged = true; onDragStartS(d)
                                }
                            }
                            val d = draft
                            if (d != null) {
                                // FROM A SELECTED END (review): the end plus the finger's movement (SurveyGuide.dragFrom),
                                // so the finger's miss of the end never reaches the new one; else the finger itself
                                val fin = mmAt(e.x.toFloat(), e.y.toFloat())
                                val st = startAt
                                val dn = if (st != null) mmAt((e.x - e.dx).toFloat(), (e.y - e.dy).toFloat()) else null
                                val p = if (st != null && dn != null && fin != null) SurveyGuide.dragFrom(st, dn, fin) else fin
                                p?.let { d.move(it) }
                                val rq = rectS
                                val look = if (st != null && p != null && rq != null) doubleArrayOf(rq.sq.x(p[0]), rq.sq.y(p[1]))
                                           else fromS(e.x.toFloat(), e.y.toFloat())
                                loupe = SpLoupe(listOf(look), Offset(e.x.toFloat(), e.y.toFloat()))
                                onDragMoveS()
                            }
                        } else if (chainOn && grab == null) {
                            // A DRAG WITH CHAIN ON (v52 slice 11, sp.js kGrab): the point goes where the finger went down
                            // and follows it -- on the chain's axis once two points fix it -- the magnifier on the point
                            if (!chainTried) {
                                chainTried = true
                                chainAt((e.x - e.dx).toFloat(), (e.y - e.dy).toFloat())?.let { (mm, tl) -> chainIdx = onChainPressS(mm, tl) }
                            }
                            val ci = chainIdx
                            if (ci != null) chainAt(e.x.toFloat(), e.y.toFloat())?.let { (mm, tl) ->
                                onChainMoveS(ci, mm, tl)
                                val rq = rectS; val nd = chainS?.nodes?.getOrNull(ci)
                                val look = if (rq != null && nd != null) doubleArrayOf(rq.sq.x(nd[0]), rq.sq.y(nd[1]))
                                           else fromS(e.x.toFloat(), e.y.toFloat())
                                loupe = SpLoupe(listOf(look), Offset(e.x.toFloat(), e.y.toFloat()))
                            }
                        } else {
                            // a drag from empty photo with a type on: placed where the finger went down, then carried
                            if (e.first && grab == null && placing) {
                                val sx0 = (e.x - e.dx).toFloat(); val sy0 = (e.y - e.dy).toFloat()
                                placeGrab(sx0, sy0, tool0)?.let { grab = it; snapped = true }   // placing was its one undo step
                            }
                            val g = grab
                            if (g != null && g.locked != null) {
                                // LOCKED (v52 slice 8): nothing moves, no undo entry; once the finger has really
                                // moved (4 dp, sp.js 935), the refusal -- once per gesture
                                if (!refused && hypot(e.dx, e.dy) > 4.dp.toPx()) {
                                    refused = true
                                    // a locked END says so as a note (sp.js say), a locked mark with its snackbar
                                    if (g.endLock) onSayS(SurveyGuide.lockedEnd(txS, g.locked))
                                    else if (g.said) onSayS(g.locked)
                                    else onRefuseS(g.locked)
                                }
                            } else if (g != null) {
                                // an END stays put (no move, no undo step) until the finger leaves the touch slop: a tap on its
                                // handle must not snap it onto an edge (review); a mark follows from the first pixel
                                if (if (g.slop) bodyGate.move(e.dx, e.dy) else !gated || endGate.move(e.dx, e.dy)) {
                                    if (!snapped) { onBeforeChangeS(); snapped = true }
                                    // kept on the picture, which in 1 · Lines reaches past the view (sp.js 936)
                                    val b = box(); val kk = view.k(b)
                                    val ix = b.keepX(g.x0 + e.dx / kk)
                                    val iy = b.keepY(g.y0 + e.dy / kk)
                                    g.move(ix, iy); moved = true
                                    loupe = loupeFor(g, ix, iy, Offset(e.x.toFloat(), e.y.toFloat()))
                                    onMovedS()
                                }
                            } else {
                                // A DRAG ON EMPTY PHOTO PANS, at any zoom (sp.js v43: "pan anywhere"), so the cut past a
                                // wall's corners can be brought into the box -- and in 3 · Measure every drag does
                                view = view.pan(box(), slideCx, slideCy, e.dx, e.dy)
                                panned = true
                                tick++
                            }
                        }
                        // A TAP: with Select on, the press already picked what was under it; with a type on and
                        // nothing under it, the type goes where the finger went down. A double tap acts as a tap
                        // here: the Line's area and the Chain give it a meaning of its own (slices 9 and 11).
                        // An end that moved and still lifted as a tap is put back, with its undo step (review).
                        is GestureClassifier.Event.Tap -> {
                            if (SurveyGuide.revertOnTap(gated, moved)) { onRevertS(); moved = false; snapped = false }
                            // 2 · Mark with no tool on: the press acts now, as Pick.tap says (port 63 slice I1b) -- but a tap on
                            // an END of the held Tape, Line or area is that end's (Pick row 8: nothing moves, and it was made
                            // the part last touched at the press): it is no tap on empty photo, which would let the item go
                            if (selecting) { if (!endGrabbed) onTapS(pressHit, pressLine) }
                            else if (measOn) measTap(e.x, e.y, false) else if (chainOn) chainTap(e.x, e.y) else tapAt(e.x, e.y)
                        }
                        // a double tap closes a Line area of three corners or more (v52 slice 9), and ENDS a chain (slice 11,
                        // sp.js kDown: the second tap of the pair adds no point -- the first already did)
                        is GestureClassifier.Event.DoubleTap -> {
                            if (SurveyGuide.revertOnTap(gated, moved)) { onRevertS(); moved = false; snapped = false }
                            // (the double tap's zoom is slice I4's; until then it is a second tap, as it always was)
                            if (selecting) { if (!endGrabbed) onTapS(pressHit, pressLine) }
                            else if (measOn) measTap(e.x, e.y, true)
                            else if (chainOn) { if (grab == null) onChainFinishS() }
                            else tapAt(e.x, e.y)
                        }
                        // A LONG PRESS WITH A TYPE ON IS A SLOW TAP: sp.js places on the press however long it is held
                        // (its long-press timer is armed for Select only, sp.js 929 / 1177), so the type goes where
                        // the finger went down and a slide after it carries the mark. With Select on it opens the
                        // menu of the mark under it (below).
                        // with Chain on a long still press is a slow tap: a point where the finger went down, at the lift
                        // 2 · Mark with no tool on (port 63 slices I1b, I2b): held on an item, it is picked and held and its
                        // PANEL opens when the finger lifts (Pick row 3); held on a figure, a slow tap -- it acts at the
                        // lift; on empty photo, nothing
                        is GestureClassifier.Event.LongPress -> if (measOn) { heldTap = true } else if (chainOn) { if (grab == null) heldTap = true }
                        else if (selecting && pressHit is SurveyPrepTouch.Hit.Tag) { heldTap = true } else {
                            val gid = if (selecting) pressId(pressHit, pressLine) else null
                            if (grab == null && placing)
                                placeGrab(e.x.toFloat(), e.y.toFloat(), tool0)?.let { grab = it; snapped = true; gc.grabbed() }
                            // A LONG PRESS ON AN ITEM (v52 slice 8, sp.js openCtx; port 63 slice I2b): with no tool on,
                            // held on an item (locked or not), it is picked and held NOW and its panel opens WHEN THE
                            // FINGER LIFTS; on empty photo, nothing. A grab moved further than GRAB_STILL_DP gets no
                            // long press (GestureClassifier); one the drift moved less is put back first, with its undo
                            // step, so the panel never opens on a mark that has moved. On 1 · Lines a long press is
                            // nothing: the reference rectangle's padlock is in the row under the photo.
                            else if (!placing && gid != null && mode == StepRoute.MARK) {
                                if (moved) { onRevertS(); moved = false; snapped = false }
                                grab = null; loupe = null; spent = true
                                if (onLongPressS(gid)) longId = gid
                            }
                        }
                        is GestureClassifier.Event.DragEnd -> if (measOn) draft?.let { d -> draft = null; loupe = null; onDragEndS(d) }
                        // a second finger: the pinch takes over, and the grab lets go (what it moved stays); a Tape or Line
                        // being pulled is dropped, nothing plotted (sp.js: "a second finger ends the drag, nothing plotted")
                        is GestureClassifier.Event.Cancel -> {
                            val g = grab
                            grab = null; loupe = null; gone = true
                            if (draft != null) { draft = null; onDragCancelS() }
                            // a chain's point this press added goes again with a second finger (sp.js kDown's cancel): the
                            // pinch never leaves a stray point; a system cancel keeps it, as a lift does
                            chainIdx?.let { ci -> if (secondFinger) { chainIdx = null; onChainCancelS(ci) } }
                            // AN END BEING DRAGGED GOES BACK (v52 slice 10, ct52 FX3: "a second finger puts the end
                            // back"): the drag's own undo step is taken back off with its geometry, so the end is where
                            // it was and there is no undo entry; its guide goes off. A SYSTEM cancel (palm rejection)
                            // keeps the end where it was dragged, as a lift does (sp.js pointercancel -> up; review)
                            g?.cancel?.let { c ->
                                if (SurveyGuide.revertOnCancel(secondFinger, moved)) { onRevertS(); moved = false; snapped = false }
                                c()
                            }
                        }
                    }
                }

                // THE CLEAN-UP RUNS HOWEVER THE GESTURE ENDS (review): a pointerInput restarted by a step, mode or face
                // change mid-drag cancels this coroutine, and without the finally the end's guide stayed on and the
                // moved end was never saved
                onBusyS(true)
                try {
                    act(gc.down(first.position.x.toDouble(), first.position.y.toDouble(), first.uptimeMillis))
                    while (true) {
                        // the long press needs the clock: wait for the next event no longer than its deadline
                        val dl = gc.deadline()
                        val ev = if (dl == null) awaitPointerEvent()
                                 else withTimeoutOrNull(max(1L, dl - SystemClock.uptimeMillis())) { awaitPointerEvent() }
                        if (ev == null) { act(gc.timeout(dl!!)); continue }
                        val t = ev.changes.maxOf { it.uptimeMillis }
                        val down = ev.changes.filter { it.pressed }
                        if (down.size >= 2) {
                            secondFinger = true
                            act(gc.move(down[0].position.x.toDouble(), down[0].position.y.toDouble(), t, down.size))
                            // PINCH AND PAN, as before: zoom about where the fingers started, follow their midpoint
                            val a = down[0].position; val b = down[1].position
                            val d = hypot(a.x - b.x, a.y - b.y).coerceAtLeast(1f); val mid = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
                            if (!pinch) { pinch = true; grab = null; loupe = null; lastPinch = d; lastMid = mid }
                            else {
                                view = view.pinch(box(), (d / lastPinch).toDouble(), lastMid.x.toDouble(), lastMid.y.toDouble(),
                                    mid.x.toDouble(), mid.y.toDouble())
                                lastPinch = d; lastMid = mid
                            }
                            tick++
                            ev.changes.forEach { it.consume() }
                        } else if (down.size == 1) {
                            val ch = down[0]; ch.consume()
                            act(gc.move(ch.position.x.toDouble(), ch.position.y.toDouble(), t, 1))
                        } else {
                            // A SYSTEM CANCEL IS NOT A LIFT: Compose delivers ACTION_CANCEL (palm rejection, a system
                            // gesture, the window losing touch) as every pointer up AND already consumed -- the test its
                            // own waitForUpOrCancellation uses. Fed to up() it would be a Tap and place a mark.
                            val cancelled = ev.changes.all { it.isConsumed }
                            ev.changes.forEach { it.consume() }
                            val ch = ev.changes.firstOrNull { it.id == first.id } ?: ev.changes[0]
                            act(if (cancelled) gc.cancel() else gc.up(ch.position.x.toDouble(), ch.position.y.toDouble(), t))
                            lifted = !cancelled
                            break
                        }
                    }
                    // THE FINGER THAT LONG-PRESSED AN ITEM HAS LIFTED: its panel opens now (DESIGN-imagemeter §6) -- not
                    // after a pinch the press turned into, and not after a system cancel
                    val opens = longId
                    if (opens != null && lifted && !pinch) onOptionsS(opens)
                    // a slow tap with Tape or Line on: a corner (or the hint) where the finger went down
                    if (measOn && heldTap && !measDragged && !gone) measTap(first.position.x.toDouble(), first.position.y.toDouble(), false)
                    if (chainOn && heldTap && !gone) chainTap(first.position.x.toDouble(), first.position.y.toDouble())
                    // a slow tap on a figure: it acts at the lift, unless the finger slid on (port 63 slice I1b)
                    if (selecting && heldTap && !panned && !gone) onTapS(pressHit, pressLine)
                } finally {
                    // a drag the loop left (the gesture ended any other way): nothing plotted
                    if (draft != null) { draft = null; onDragCancelS() }
                    // an end let go (or cancelled, or taken by a long press): its guide fades out
                    if (endGrabbed) onEndGuideS(null)
                    // ... and a corner's, the same (port 63 slice Q2)
                    if (cornerGrabbed) onEndGuideS(null)
                    loupe = null
                    // A CORNER LET GO WHERE IT STARTED (the review of Q2, finding 4): it snapped back onto its own two
                    // lines -- every drag shorter than the snapping distance at this zoom does -- so the mark is exactly
                    // as it was (Quad.unmoved). The drag's undo step is taken back off, as for a handle whose press
                    // lifts as a tap: no ↶ entry that does nothing, and nothing new to save
                    if (moved && cornerSame?.invoke() == true) { onRevertS(); moved = false }
                    if (moved) onChangedS() else tick++
                    onBusyS(false)
                }
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            rev; tick; view; loupe; sel; pick; live; laserReady; ring; photoAt; fitAt; chipAt; chipText; drag; area; grid; guide; chain; inch; keepOut; photo
            val fw = fr[2] - fr[0]; val fh = fr[3] - fr[1]
            val u = min(size.width, (size.height * fw / fh).toFloat()) / 480f
            // THE GUIDE AS DRAWN THIS FRAME (v52 slice 10): the one on now, or the last one while it fades out; reading
            // the Animatable's value here redraws the photo on every step of the fade
            val ga = gAlpha.value
            val gNow = (guideHere ?: lastGuide[0])?.takeIf { it.s == tab && mode == "mark" && SurveyGuide.shown(ga.toDouble()) }
            // the plane grid: full with its button on, else with the guide's fade (sp.js `gridOn()?1:G?G.a:0`)
            val gridA = if (grid) 1f else if (gNow != null) ga else 0f
            // the same mapping the gesture uses (SurveyPrep.PhotoView), over the canvas as drawn
            val pb = SurveyPrep.PhotoBox(size.width.toDouble(), size.height.toDouble(), fr, ox, oy, iw, ih)
            val zz = view.zoom(); val vx = view.centreX(pb); val vy = view.centreY(pb)
            val kk = view.k(pb)
            drawIntoCanvas { cv ->
                val nc = cv.nativeCanvas
                nc.save(); nc.clipRect(0f, 0f, size.width, size.height)
                nc.translate((size.width / 2 - vx * kk).toFloat(), (size.height / 2 - vy * kk).toFloat()); nc.scale(kk.toFloat(), kk.toFloat())
                // the picture at its offset: view (0, 0) is bitmap (ox, oy) (sp.js drawImage(V.img, -V.ox, -V.oy))
                nc.drawBitmap(img, (-ox).toFloat(), (-oy).toFloat(), Paint().apply { isFilterBitmap = zz < 2.5 })
                nc.restore()
                // THE PHOTO SWITCH (PhotoShow; §30): black over the photo -- dim or all of it -- and under everything painted
                // after it, which is painted as before; never in 1 · Lines. The magnifier paints the photo itself, bright.
                val wash = PhotoShow.wash(photo, mode)
                if (wash > 0f) drawRect(Color.Black, alpha = wash)
                val m: (Double, Double) -> FloatArray = { x, y -> floatArrayOf(((x - vx) * kk + size.width / 2).toFloat(), ((y - vy) * kk + size.height / 2).toFloat()) }
                // WHICH FIGURES THE PHOTO DRAWS is PhotoFigures' (port 63 slices I1a-I1c): every READ figure of every mark,
                // always, and the picked mark's unread ones as a quiet `?` -- no photo estimate, anywhere -- and the fit /
                // grid column, which no plate may cover (canvas px). There is no `all`: every mark shows what it has.
                // The item the pick names, on THIS face (the 360 can leave it on another)
                val pickedHere = pick.picked?.takeIf { pid -> prep.itemById(pid)?.s == tab }
                val figKeep = listOfNotNull(fitAt, keepOut).map { f ->
                    SurveyPrepTouch.Box((f.left - photoAt.x).toDouble(), (f.top - photoAt.y).toDouble(),
                        (f.right - photoAt.x).toDouble(), (f.bottom - photoAt.y).toDouble()) }
                fun overlay(c: android.graphics.Canvas, mm: (Double, Double) -> FloatArray, which: String) {
                    if (mode == "lines") {
                        // the plane grid in 1 · Lines (its button on), through the face's own mapping, so it leans with
                        // the photo's perspective and shows whether the four lines are set right (sp.js drawLines' grid)
                        if (which == "main" && grid && frame != null)
                            SurveyPrepDraw.drawGrid(c, frame.a, frame.b, { x, y ->
                                SurveyPrep.apply(frame.m2p, doubleArrayOf(x, y)).let { p -> mm(p[0], p[1]) } }, 1f, density.density)
                        SurveyPrepDraw.drawLines(c, tx, tab, prep.surface(tab), frame, mm, u, which == "loupe")
                        // the reference rectangle over the lines, shown or hidden -- Lines is where it is worked on (v52
                        // slice 12, sp.js `if(which!=='loupe') drawRef`)
                        if (which == "main") SurveyPrepDraw.drawRef(c, tx, tab, prep.surface(tab), mm, u)
                    }
                    else rect?.let { r ->
                        // the editing photo and its loupe are the office's own screen (port 62 slice L2)
                        SurveyPrepDraw.drawMarks(c, tx, SheetMarks.Audience.OFFICE, tab, SurveyPrepDraw.Marks(prep, ab[0], ab[1], r.sq, which, false,
                            pickedHere, pick.gold, width = size.width, height = size.height,
                            tags = if (which == "main") tags else null,
                            dp = density.density, drag = drag?.takeIf { it.s == tab }, area = area,
                            gridAlpha = gridA, guide = gNow, guideAlpha = ga,
                            // the picked Line's ends are handles, and the picked mark shows its tabs, ONLY WHILE IT IS HELD
                            // (port 63 slice I1b; Pick.handles): a mark the walk reached, a locked one and one the phase
                            // holds read-only show none -- and none with a tool on
                            ends = mode == StepRoute.MARK && !SurveyPrepPalette.armed(tool) && pick.held,
                            chain = chain?.takeIf { it.s == tab }, frame = frame,
                            tabs = mode == StepRoute.MARK && pick.held,
                            live = live, keep = figKeep, pick = pick, ready = laserReady, ring = ring,
                            // mm, or plain inches to the nearest eighth (PhotoUnit; §28)
                            inch = inch,
                            // after Survey nothing is read here, so the picked item asks nothing: no `?` (the review of I1, finding 5)
                            ask = MeasureFlow.canRead(scene.stage),
                            // WHETHER A MARK'S FOUR CORNERS ARE FREE (port 63 slice Q2; Quad.freeOf): the held mark then
                            // shows four round corners where its eight tabs were, and the chip and every plate keep clear
                            free = free,
                            // THE PICKED ITEM'S CODE IS A CHIP (port 63 slice I2b; SurveyPrepTouch.codeChip): on 2 · Mark,
                            // with no tool on -- held or not, at every stage: it is the way to its panel
                            chip = mode == StepRoute.MARK && !SurveyPrepPalette.armed(tool),
                            shown = if (which == "main") shown else null,
                            // THE PART FINE MOVE NUDGES IS DRAWN SOLID (NudgePad.solid), on the editing photo alone
                            look = look,
                            nudge = if (which == "main") fine else null), mm, u)
                    }
                }
                tags.clear()
                // what this frame draws of the picked item: nothing, until drawMarks says otherwise
                shown.clear(size.width.toDouble(), size.height.toDouble())
                overlay(nc, m, "main")
                // ---- the magnifier(s): three times the photo as it is shown
                loupe?.let { lp ->
                    val dia = 120f * density.density; val sc = kk * 3
                    fun one(p: DoubleArray, left: Float, top: Float) {
                        val ccx = left + dia / 2; val ccy = top + dia / 2
                        nc.save()
                        nc.clipPath(android.graphics.Path().apply { addCircle(ccx, ccy, dia / 2, android.graphics.Path.Direction.CW) })
                        nc.drawColor(android.graphics.Color.BLACK)
                        nc.save(); nc.translate((ccx - p[0] * sc).toFloat(), (ccy - p[1] * sc).toFloat()); nc.scale(sc.toFloat(), sc.toFloat())
                        nc.drawBitmap(img, (-ox).toFloat(), (-oy).toFloat(), Paint()); nc.restore()
                        overlay(nc, { x, y -> floatArrayOf(((x - p[0]) * sc + ccx).toFloat(), ((y - p[1]) * sc + ccy).toFloat()) }, "loupe")
                        val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = android.graphics.Color.BLACK }
                        nc.drawLine(ccx, top, ccx, top + dia, cross); nc.drawLine(left, ccy, left + dia, ccy, cross)
                        cross.strokeWidth = 1f; cross.color = android.graphics.Color.WHITE
                        nc.drawLine(ccx, top, ccx, top + dia, cross); nc.drawLine(left, ccy, left + dia, ccy, cross)
                        nc.restore()
                        nc.drawCircle(ccx, ccy, dia / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * density.density; color = android.graphics.Color.WHITE })
                    }
                    // NEVER BETWEEN THE FINGER AND THE PHOTO (v52 item 15; Amit, 13 Oct 2026 23:50 IST: "Many times
                    // magnifier is getting in between fingers and foto place"): above the finger; with no room
                    // above, the top corner farthest from it -- never below it, never under it, never under the
                    // fit button. The rule is SurveyPrepTouch.loupePlace / loupePair, tested in :pano.
                    val gap = 8f * density.density
                    // the buttons on the photo: fit, and the tool chip while it is shown (v52 slice 7, ct52 FX14)
                    val obst = listOfNotNull(fitAt, if (chipText != null) chipAt else null).map { f ->
                        SurveyPrepTouch.Box((f.left - photoAt.x).toDouble(), (f.top - photoAt.y).toDouble(),
                            (f.right - photoAt.x).toDouble(), (f.bottom - photoAt.y).toDouble()) }
                    val dd = density.density.toDouble()
                    if (lp.points.size == 2) {
                        val pr = SurveyPrepTouch.loupePair(lp.finger.y.toDouble(), size.width.toDouble(), size.height.toDouble(),
                            dia.toDouble(), gap.toDouble(), dd, obst)
                        one(lp.points[0], pr.left1.toFloat(), pr.top.toFloat()); one(lp.points[1], pr.left2.toFloat(), pr.top.toFloat())
                    } else {
                        // NOR OVER THE POINT THE DRAG IS MEASURED FROM (v52 slice 10, sp.js keep): a Tape's or a Line's
                        // start, or the FIXED end while an end is moved -- the guide's start, on screen
                        val anchors = guideHere?.let { g -> rect?.let { r -> m(r.sq.x(g.o[0]), r.sq.y(g.o[1])) } }
                            ?.let { listOf(doubleArrayOf(it[0].toDouble(), it[1].toDouble())) } ?: emptyList()
                        val sp = SurveyPrepTouch.loupePlace(lp.finger.x.toDouble(), lp.finger.y.toDouble(), size.width.toDouble(),
                            size.height.toDouble(), dia.toDouble(), gap.toDouble(), dd, obst, anchors)
                        one(lp.points[0], sp.left.toFloat(), sp.top.toFloat())
                    }
                }
            }
        }
        // THE TOOL CHIP (v52 slice 7): "Placing Door · tap the photo", top-left, as wide as the photo less 70 dp so
        // the fit button stays clear; ✕ goes back to Select. Hidden with Select on.
        if (chipText != null) {
            Column(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = 8.dp, top = 8.dp)) {
                Box(Modifier.fillMaxWidth().padding(end = 62.dp)) {
                    SpToolChip(chipText, SurveyPrepPalette.chipColour(tab, tool),
                        Modifier.onGloballyPositioned { chipAt = it.boundsInRoot() },
                        caution = if (measTool || chainTool) SurveyMeas.caution(tx) else null,
                        onDone = if (chainTool && SurveyChain.showDone(chainN)) ({ onChainFinish() }) else null,
                        asFrom = typeChip?.asFrom ?: -1, cycles = typeChip?.cycles == true, spoken = typeChip?.spoken,
                        onAs = onAs,
                        kindFrom = typeChip?.kindFrom ?: -1, kindTo = typeChip?.kindTo ?: -1, kindLabel = typeChip?.kindLabel,
                        onKind = { kindOpen.value = !kindOpen.value }) { onTool(SurveyPrepPalette.SEL) }
                }
                // THE LIST OF KINDS (port 62 slice L6; the prototype's t53subList): 4 dp under the chip, inside the photo,
                // 280 dp wide at most. A pick is remembered by the tool -- the next tap places that kind -- and shuts it.
                if (kinds != null && kindOpen.value) {
                    SpKindList(kinds, Modifier.padding(top = 4.dp, end = 8.dp).widthIn(max = 280.dp).fillMaxWidth()) { id ->
                        SurveyPrepPalette.rememberSub(spKinds, tool, tab, id); kindOpen.value = false }
                }
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            Column(Modifier.onGloballyPositioned { fitAt = it.boundsInRoot() }, horizontalAlignment = Alignment.End) {
                Text(tx.sp_fit, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xAA000000)).clickable {
                        // sp.js V.fit: zoom 1 on the fit rect, and fitted again -- it follows the lines from here
                        // (and, a press outside the chip's list of kinds, it shuts that list: sp.js 6811)
                        kindOpen.value = false; view = view.fit(); tick++ }.padding(horizontal = 8.dp, vertical = 5.dp))
                // THE GRID BUTTON (v52 slice 10) joins the fit column, so it costs no height: the plane grid on the face
                // with it on (#22d3ee), and still by itself while a Tape or a Line is drawn
                Text(tx.sp_grid, color = if (grid) Color(0xFF06232A) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp))
                        .background(if (grid) Color(0xCC22D3EE) else Color(0xAA000000))
                        .semantics { contentDescription = tx.sp_aria_plane_grid; selected = grid }
                        .clickable(role = Role.Button) { kindOpen.value = false; onGrid() }.padding(horizontal = 8.dp, vertical = 5.dp))
                // THE PHOTO SWITCH (Amit, 13 Dec 2026; PhotoShow; §30) under grid, in grid's look: it names the setting
                // now -- photo, dim, hidden -- and is lit while the photo is not plainly shown. Not in 1 · Lines.
                if (PhotoShow.shown(mode)) {
                    val photoLit = PhotoShow.lit(photo)
                    Text(PhotoShow.word(tx, photo), color = if (photoLit) Color(0xFF06232A) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (photoLit) Color(0xCC22D3EE) else Color(0xAA000000))
                            .semantics { contentDescription = PhotoShow.said(tx); selected = photoLit }
                            .clickable(role = Role.Button) { kindOpen.value = false; onPhoto() }.padding(horizontal = 8.dp, vertical = 5.dp))
                }
                // the zoom, whenever the view is out of fit (sp.js zl: hidden while fitted; two places below 1)
                view.label()?.let { zl -> Text(zl, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xAA000000)).padding(horizontal = 6.dp, vertical = 3.dp)) }
            }
        }
    }
    }
}

/**
 * FINE MOVE'S PAD (port 63 slice I2b; DESIGN-imagemeter §6; every rule is NudgePad in :pano): ▲ ◀ ▶ ▼ round a centre
 * cell that reads the step and switches it between 1 and 5 mm, and ✓ in its top right corner -- 3 x 3 cells of 40 dp
 * (NudgePad.GRID, CELL_DP), 8 dp inside the photo's corner (EDGE_DP; the caller aligns it to the corner NudgePad chose).
 * An arrow the part being nudged does not answer to is drawn dim (NudgePad.live) and still takes its press -- which
 * then moves nothing -- so a thumb a little off never falls through to the photo and lets the item go.
 * NOTHING ON THE PAD IS THE PHOTO'S (NudgePad.swallows; the review of I2, finding 5): a key takes its press over its
 * WHOLE 40 dp cell -- the press is on the cell, the 2 dp inset is only how the key is drawn, so there is no gutter
 * between two keys -- and the pad itself, its three empty cells and the 8 dp round it, takes every press no key took
 * and does nothing with it. A slip between ▶ and ▼ used to land on the photo, let the item go and end Fine move.
 */
@Composable
private fun SpNudgePad(st: NudgePad.State, modifier: Modifier, onKey: (NudgePad.Key) -> Unit) {
    val tx = LocalTx.current
    val shape = RoundedCornerShape(8.dp)
    // a pointer input that does nothing: the pad's whole box, edge included, is hit before the photo under it, so a
    // press no key takes ends here (NudgePad.swallows)
    Column(modifier.pointerInput(Unit) { detectTapGestures { } }.padding(NudgePad.EDGE_DP.toFloat().dp)) {
        for (row in NudgePad.GRID) {
            Row {
                for (k in row) {
                    val cell = Modifier.size(NudgePad.CELL_DP.toFloat().dp)
                    if (k == null) Spacer(cell)
                    else {
                        val step = k == NudgePad.Key.STEP
                        val done = k == NudgePad.Key.DONE
                        val live = NudgePad.live(st, k)
                        val words = if (step) NudgePad.stepText(st) else NudgePad.glyph(k)
                        val said = if (step) NudgePad.stepLabel(tx, st) else if (done) NudgePad.doneLabel(tx) else words
                        Box(cell.clickable(role = Role.Button) { onKey(k) }
                            .semantics { contentDescription = said }
                            .padding(2.dp).clip(shape).background(if (done) SP_GOLD else Color(0xE61E211B))
                            .border(1.dp, if (done) SP_GOLD else if (live) SP_LINE_BORDER else Color(0xFF2A2D25), shape),
                            contentAlignment = Alignment.Center) {
                            Text(words, color = if (done) Color(0xFF1A1A12) else if (live) SP_FG else SP_DIM,
                                fontSize = if (step) 11.sp else 16.sp, lineHeight = if (step) 14.sp else 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

/**
 * A REFERENCE BOX, W or H (v52 slice 12, sp.js .refin): digits only, five at most (SurveyRef.boxText), committed on Done
 * or when it loses focus -- [onCommit] gets the text, and SurveyRef.typed decides whether anything changed. A cyan ring
 * (#22d3ee88), gold while its own D2 is armed ([armed]): the next reading lands here.
 *
 * A FIGURE TYPED AND NOT YET COMMITTED IS NEVER LOST (slice 12 review): tapping a face tab or a step does not take the
 * focus away, so when the box is re-keyed to another face or leaves the screen, what was typed here is committed with
 * THIS box's [onCommit] -- which the caller binds to the face it was typed for -- as the prototype's change-on-blur
 * fires before the tab's click. A figure that arrives meanwhile (its D2's reading) supersedes what was typed.
 */
@Composable
private fun SpRefField(key: String, value: Double?, armed: Boolean, modifier: Modifier, onCommit: (String) -> Unit) {
    val focus = LocalFocusManager.current
    // what was typed into THIS box and not yet committed; dropped when a new figure arrives
    val pending = remember(key) { arrayOfNulls<String>(1) }
    var text by remember(key, value) { pending[0] = null; mutableStateOf(value?.let { Math.round(it).toString() } ?: "") }
    var focused by remember { mutableStateOf(false) }
    fun commit() { val t = pending[0] ?: return; pending[0] = null; onCommit(t) }
    DisposableEffect(key, value) {
        val c = onCommit
        onDispose { val t = pending[0]; if (t != null) { pending[0] = null; c(t) } }
    }
    BasicTextField(
        value = text, onValueChange = { t -> text = SurveyRef.boxText(t); pending[0] = text }, singleLine = true,
        textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.End),
        cursorBrush = SolidColor(SP_REF),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit(); focus.clearFocus() }),
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(Color.Black)
            .border(1.5.dp, if (armed) SP_GOLD else SP_REF_RING, RoundedCornerShape(6.dp))
            .onFocusChanged { fs ->
                if (fs.isFocused) focused = true
                else if (focused) { focused = false; commit() }
            }.padding(horizontal = 5.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
                if (text.isEmpty()) Text("mm", color = SP_DIM, fontSize = 12.sp) // text:value unit
                inner()
            }
        })
}

/** The laser button: a red dot and D2. */
@Composable
private fun SpD2(modifier: Modifier, label: String = "D2", small: Boolean = false, onClick: () -> Unit) { // text:value the laser, DISTO D2
    Row(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF3A1512)).border(1.dp, Color(0xFFFF5A4A), RoundedCornerShape(8.dp))
        .clickable { onClick() }.padding(horizontal = if (small) 5.dp else 8.dp, vertical = if (small) 5.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF3B2F)))
        Spacer(Modifier.width(3.dp))
        Text(label, color = Color(0xFFFFB3A8), fontSize = if (small) 10.sp else 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

/**
 * THE LASER CHIP (port 63 slice I1b; DESIGN-imagemeter §4.2): 44 dp in the top bar, between the title and ↶ -- out of the
 * thumb's reach while measuring, and beside nothing he presses often. Grey while the D2 is not linked, PULSING while it
 * connects, GOLD when it is ready (LaserChip.look). A tap connects -- asking for the Bluetooth permission if it is not
 * held -- or says the link's state; IT NEVER FIRES THE METER: the meter's own button takes the reading, or FIRE on the
 * photo (SpAimFire, below). Every rule of when the link starts and when it speaks is LaserChip in :pano; this only
 * draws it.
 */
@Composable
internal fun SpLaserChip(link: LaserChip.Link, land: Boolean, onClick: () -> Unit) {
    val tx = LocalTx.current
    val look = LaserChip.look(link)
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(look) {
        if (look == LaserChip.Look.PULSING) while (true) { pulse.animateTo(0.35f, tween(600)); pulse.animateTo(1f, tween(600)) }
        else pulse.snapTo(1f)
    }
    val ink = if (look == LaserChip.Look.GOLD) SP_GOLD else SP_MUTED
    val shape = RoundedCornerShape(15.dp)
    Box(Modifier.padding(horizontal = 2.dp).width(LaserChip.WIDTH_DP.dp).height(if (land) 26.dp else 30.dp).clip(shape)
        .background(if (look == LaserChip.Look.GOLD) SP_CHIP_GOLD else Color.Transparent)
        .border(1.5.dp, ink.copy(alpha = pulse.value), shape)
        .clickable(role = Role.Button) { onClick() }
        .semantics { contentDescription = LaserChip.label(tx, link) },
        contentAlignment = Alignment.Center) {
        Text(LaserChip.TEXT, color = ink.copy(alpha = pulse.value), fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

/**
 * WHAT THE HAND FEELS (Landing.pulses), played: one tick for a reading that landed, a double buzz for one that fails the
 * guard, a long one for a reading thrown away. Survey prep's buzz and the Capture 360 sheet's room size (TreeShell,
 * DESIGN-imagemeter §30) play the same :pano pattern through this.
 */
internal fun playBuzz(scope: CoroutineScope, haptic: HapticFeedback, h: Landing.Haptic?) {
    if (h == null) return
    scope.launch {
        var at = 0L
        for (p in Landing.pulses(h)) {
            if (p.atMs > at) { delay(p.atMs - at); at = p.atMs }
            haptic.performHapticFeedback(if (p.strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        }
    }
}

/**
 * THE BOX THE NEXT READING GOES TO (DESIGN-imagemeter §30): gold over a dark casing, as the figure being measured is on
 * the photo -- a dark hairline outside, a 3.5 dp gold band inside, a dark hairline inside that. It is drawn BEHIND the
 * box's content, so a floating label stays on top of the band; [top] skips the room a text field keeps above its outline.
 */
internal fun Modifier.spGoldBox(on: Boolean, corner: Dp, top: Dp = 0.dp): Modifier = if (!on) this else drawBehind {
    val k = 1.dp.toPx()
    val t = top.toPx()
    val w = size.width
    val h = size.height - t
    val r = corner.toPx()
    drawRoundRect(SP_CASE, Offset(-0.75f * k, t - 0.75f * k), Size(w + 1.5f * k, h + 1.5f * k), CornerRadius(r + 0.75f * k), style = Stroke(1.5f * k))
    drawRoundRect(SP_GOLD, Offset(1.75f * k, t + 1.75f * k), Size(w - 3.5f * k, h - 3.5f * k), CornerRadius(max(0f, r - 1.75f * k)), style = Stroke(3.5f * k))
    drawRoundRect(SP_CASE, Offset(4.25f * k, t + 4.25f * k), Size(w - 8.5f * k, h - 8.5f * k), CornerRadius(max(0f, r - 4.25f * k)), style = Stroke(1.5f * k))
}

/**
 * THE LABEL ON A GOLD BOX (DESIGN-imagemeter §30): a 3 dp strip of the sheet's own colour behind the floating label's
 * middle, 4 dp past each end, so the gold band stops at the label as the outline's own gap does. Resting inside an empty
 * box it lies on the sheet's own colour, unseen.
 */
internal fun Modifier.spGoldLabel(on: Boolean, sheet: Color): Modifier = if (!on) this else drawBehind {
    val k = 1.dp.toPx()
    drawRect(sheet, Offset(-4f * k, size.height / 2 - 1.5f * k), Size(size.width + 8f * k, 3f * k))
}

/**
 * THE UNIT SWITCH (Amit, 4 Dec 2026: "need a simple toggle button which will show measurements in plain inches";
 * PhotoUnit; DESIGN-imagemeter §28): a pill in the top bar beside the laser chip, as wide as it, reading the unit the
 * photo's figures are in NOW -- `mm` or `in`, ringed gold while it is inches. One tap flips it. It changes how a read
 * figure is written on the photo and nothing else, and it fires nothing.
 */
@Composable
private fun SpUnitPill(inch: Boolean, land: Boolean, onClick: () -> Unit) {
    val tx = LocalTx.current
    val shape = RoundedCornerShape(15.dp)
    Box(Modifier.padding(horizontal = 2.dp).width(PhotoUnit.WIDTH_DP.dp).height(if (land) 26.dp else 30.dp).clip(shape)
        .background(SP_CHIP)
        .border(1.5.dp, if (inch) SP_GOLD else SP_LINE_BORDER, shape)
        .clickable(role = Role.Button) { onClick() }
        .semantics { contentDescription = PhotoUnit.said(tx, inch) },
        contentAlignment = Alignment.Center) {
        Text(PhotoUnit.label(inch), color = if (inch) SP_GOLD else SP_FG, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

/**
 * AIM AND FIRE (Amit, 4 Dec 2026: "a button named AIM so that when i click it, laser beam will continue to come out of
 * meter so that easy to focus and then fire button will record the measurement"; AimFire in :pano; DESIGN-imagemeter
 * §28): two round buttons floating on the photo, lower right -- AIM, then FIRE, the gold and larger one, nearest the
 * thumb. AIM is drawn LIT while the beam is on, and FIRE DIMMED while its reading is on its way ([st] FIRING): then
 * neither takes a press -- one FIRE, one reading, and AIM waits for it. They stand only while AimFire.shown, and what
 * a press sends to the meter is AimFire.on's, which holds that rule whatever is drawn: this only draws them and says
 * where they are ([onPlaced], root px: no figure is laid under them). A press on them, or in the gap between them,
 * never reaches the photo.
 */
@Composable
private fun SpAimFire(st: AimFire.State, modifier: Modifier, onPlaced: (Rect) -> Unit, onAim: () -> Unit, onFire: () -> Unit) {
    val tx = LocalTx.current
    val lit = st == AimFire.State.LIT
    val firing = st == AimFire.State.FIRING
    Row(modifier.padding(end = AimFire.END_DP.dp, bottom = AimFire.LIFT_DP.dp)
        .onGloballyPositioned { onPlaced(it.boundsInRoot()) }
        .pointerInput(Unit) { detectTapGestures { } },
        horizontalArrangement = Arrangement.spacedBy(AimFire.GAP_DP.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(AimFire.AIM_DP.dp).clip(CircleShape).background(if (lit) Color(0xFF3A1512) else Color(0xE61E211B))
            .border(2.dp, if (lit) Color(0xFFFF5A4A) else SP_GOLD, CircleShape)
            .clickable(enabled = !firing, role = Role.Button) { onAim() }
            .semantics { selected = lit },
            contentAlignment = Alignment.Center) {
            Text(AimFire.aim(tx), color = if (lit) Color(0xFFFFB3A8) else SP_GOLD, fontSize = 13.sp, lineHeight = 15.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
        Box(Modifier.size(AimFire.FIRE_DP.dp).clip(CircleShape).background(if (firing) SP_GOLD.copy(alpha = 0.45f) else SP_GOLD)
            .clickable(enabled = !firing, role = Role.Button) { onFire() },
            contentAlignment = Alignment.Center) {
            Text(AimFire.fire(tx), color = Color(0xFF1A1A12), fontSize = 14.sp, lineHeight = 16.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/** [padV]: its own top and bottom padding in place of compact's 4 / the full 8 dp (the Size from row's 28 / 24 dp pills). */
@Composable
private fun SpPill(text: String, on: Boolean, modifier: Modifier, square: Boolean = false, outline: Boolean = false,
                   compact: Boolean = false, padV: androidx.compose.ui.unit.Dp? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (square) 10.dp else 50.dp)
    val bg = if (on) (if (outline) Color(0xFF3A3E35) else SP_GOLD) else SP_CHIP
    val fg = if (on) (if (outline) Color.White else Color(0xFF1A1A12)) else SP_MUTED
    Box(modifier.clip(shape).background(bg).let { if (on && outline) it.border(1.5.dp, SP_GOLD, shape) else it }
        .clickable { onClick() }.padding(vertical = padV ?: if (compact) 4.dp else 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            lineHeight = if (compact) 14.sp else TextUnit.Unspecified)   // compact: 4 + 14 + 4 = 22 dp, not the theme's 24 sp line
    }
}

/** [enabled] false: drawn dim and does nothing (a locked mark's nudges); [dim]: drawn dim, still answers (its Delete).
 *  [ink]: its word's colour, white by default. */
@Composable
private fun SpButton(text: String, modifier: Modifier, border: Color, compact: Boolean = false, enabled: Boolean = true,
                     dim: Boolean = false, ink: Color = Color.White, onClick: () -> Unit) {
    val faint = !enabled || dim
    Box(modifier.clip(RoundedCornerShape(7.dp)).background(Color.Black)
        .border(1.5.dp, if (faint) border.copy(alpha = 0.35f) else border, RoundedCornerShape(7.dp))
        .clickable(enabled = enabled) { onClick() }.padding(vertical = if (compact) 4.dp else 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (faint) SP_DIM else ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            lineHeight = if (compact) 14.sp else TextUnit.Unspecified)   // compact: 4 + 14 + 4 = 22 dp, not the theme's 24 sp line
    }
}

@Composable
private fun SpText(text: String, color: Color, sizeSp: Int, modifier: Modifier) {
    Text(text, color = color, fontSize = sizeSp.sp, modifier = modifier)
}

/**
 * One face tab (v52 slice 6): plain upper-case text, no fill -- 11 sp, weight 500, letter spacing 0.5, #AEB3AA; the
 * open one white and bold over a 3 dp gold bar inset 12 % each side; a bounded face carries ' ✓' in green.
 * [ref]: a face squared from its reference rectangle carries "Ref 905 × 2053" under its name (v52 slice 12,
 * tools52.css .ftab .refl): 9 sp on a 10 sp line in #22d3ee, 8.5 on 9 in landscape -- inside the row's own height.
 * [left] (port 63 slice M2): how many readings are still to take on the face, a small amber count after its name
 * ("RIGHT ✓ 2") -- none at 0; read out as "2 to measure".
 */
@Composable
private fun SpTab(name: String, on: Boolean, tick: Boolean, modifier: Modifier, ref: String? = null, land: Boolean = false,
                  left: Int = 0, onClick: () -> Unit) {
    val tx = LocalTx.current
    Box(modifier.clickable(role = Role.Tab) { onClick() }
        .semantics { selected = on; if (left > 0) stateDescription = tx.sp_measure_x_to_measure(left.toString()) },
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = if (ref != null && !land) 2.dp else 0.dp)) {
            Text(buildAnnotatedString {
                    append(name.uppercase())
                    if (tick) withStyle(SpanStyle(color = SP_OK, fontWeight = FontWeight.Bold)) { append(" ✓") } // text:value glyph
                    if (left > 0) withStyle(SpanStyle(color = SP_AMB, fontWeight = FontWeight.Bold)) { append(" "); append(left.toString()) }
                },
                // a face tab: one of the four boxes the prototype measured for Devanagari -- 17 sp under मराठी, or the marks above
                // the line (the ॅ of प्लॅन) are cut (design-marathi §4; v61c.2 CSS .ftab .fl)
                color = if (on) Color.White else SP_TAB, fontSize = 11.sp, lineHeight = if (tx.mr) 17.sp else 14.sp, letterSpacing = 0.5.sp,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                modifier = Modifier.padding(horizontal = 2.dp))
            if (ref != null) Text(ref, color = SP_REF, fontSize = if (land) 8.5.sp else 9.sp, lineHeight = if (land) 9.sp else 10.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp))
        }
        if (on) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.76f).height(3.dp)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(SP_GOLD))
    }
}

/** A passing note ("Tap a measurement first", a refusal), over the bottom of the photo or the list for 2.6 s. */
@Composable
private fun SpNote(text: String, modifier: Modifier) {
    Text(text, color = SP_AMB, fontSize = 12.sp, lineHeight = 15.sp,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xE6111311))
            .border(1.dp, SP_LINE_BORDER, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
}

/**
 * THE STEP STRIP'S TOUCH AREA (v52 slice 6): a press here that StepRoute gives to a step (within 48 dp under its top)
 * opens that step when it lifts, and is nobody else's; any other press is left alone. [at] is this element's top-left
 * in root px, read on each press. A press something under it has already taken -- a control's own tap, which
 * consumes its down -- is never routed: awaitFirstDown passes over a consumed down (ct52 FX3).
 */
private suspend fun PointerInputScope.routeToStep(at: () -> Offset, route: (Float, Float) -> String?, go: (String) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val o = at()
        val k = route(down.position.x + o.x, down.position.y + o.y) ?: return@awaitEachGesture
        down.consume()
        do {
            val ev = awaitPointerEvent()
            ev.changes.forEach { it.consume() }
        } while (ev.changes.any { it.pressed })
        go(k)
    }
}

/**
 * WHAT A WINDOW BETWEEN THE SYSTEM BARS GETS, in px (the clamp of survey prep's root, DESIGN-imagemeter §42): the
 * window's bounds less the status bar, the navigation bar and the cutout. The window metrics and the inset types exist
 * from API 30 and the app runs from API 29, so the read stands in an object of its own, out of the composable: a phone
 * below API 30 never loads this class, and the screen's own code holds no call that phone does not know. Called only
 * inside the SDK_INT >= 35 branch.
 */
@androidx.annotation.RequiresApi(30)
private object BetweenBars {
    fun size(context: android.content.Context): android.util.Size {
        val m = context.getSystemService(android.view.WindowManager::class.java).currentWindowMetrics
        val bars = m.windowInsets.getInsets(
            android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
        return android.util.Size(m.bounds.width() - bars.left - bars.right, m.bounds.height() - bars.top - bars.bottom)
    }
}

private val SP_BG = Color(0xFF111311)
private val SP_FG = Color(0xFFECEEE8)
private val SP_MUTED = Color(0xFF9AA096)
private val SP_DIM = Color(0xFF555A50)
private val SP_CHIP = Color(0xFF23261F)
private val SP_SHEET = Color(0xFF1A1C18)
/** Gold: the laser's colour here and on the Capture 360 sheet's room size (TreeShell; DESIGN-imagemeter §30). */
internal val SP_GOLD = Color(0xFFE0B040)
/** The dark casing round a gold box that takes the next reading (spGoldBox), as round the figure being measured. */
internal val SP_CASE = Color(0xCC000000)
/** The laser chip's ground while the D2 is ready. */
private val SP_CHIP_GOLD = Color(0xFF3A3012)
private val SP_OK = Color(0xFF7DFF8A)
private val SP_AMB = Color(0xFFFFC46B)
private val SP_LINE_BORDER = Color(0xFF3A3E35)
/** The face tabs and the step strip (v52 slice 6): tab text, a step's ring, a past step, the joins. */
private val SP_TAB = Color(0xFFAEB3AA)
private val SP_RING = Color(0xFF7E847A)
private val SP_PAST = Color(0xFFB9A35A)
private val SP_JOIN = Color(0xFF4A4E45)
/** A mark past its face, and a refused size (v51). */
private val SP_OUT = Color(0xFFFF5C5C)
/** The chain's rose (v52 slice 11, sp.js KC #fb7185). */
private val SP_CHAIN = Color(0xFFFB7185)
/** The reference rectangle's cyan (v52 slice 12, sp.js RC #22d3ee), its boxes' ring (#22d3ee88). */
private val SP_REF = Color(0xFF22D3EE)
private val SP_REF_RING = Color(0x8822D3EE)

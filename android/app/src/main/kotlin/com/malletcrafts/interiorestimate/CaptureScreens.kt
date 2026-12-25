package com.malletcrafts.interiorestimate

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.Album
import com.malletcrafts.interiorestimate.pano.TourDemo

/**
 * A room's captures, as photographs.
 *
 * They were a list of dates you had to open one at a time to find out which
 * wall you were looking at — which is not how anyone looks for a photo. Every
 * image is already on the phone, so the grid fills with no network: the
 * original 360 is app-private for the sync worker, and the six faces sit in
 * Pictures/MCFT Interior Estimate where ImageMeter browses them.
 */

data class CaptureCard(
    val deviceId: String,
    val date: String,
    val panoPath: String,
    val state: String,
    /** How many of the six faces have come back annotated from ImageMeter. */
    val annotated: Int = 0,
    /** The Estimate SKU code this photo is filed against, or "". */
    val sku: String = "",
    /** The article that SKU names — "Wardrobe", "Study Table". The code alone
     *  identifies the work; the article says what it IS, and a designer
     *  reading a wall off a thumbnail needs the second one. */
    val article: String = "",
    /** "360" or "Photo". A 360 is the record of a whole room and splits into
     *  six faces; a Photo is one wall, floor or ceiling and has none. */
    val kind: String = "360",
    /** A 360's survey prep, in one line ("n of 6 bounded · m marks · k read") -- or a PHOTO marked like a 360's face
     *  ("{marks} marks · {read} read · tap to open", or "Not done yet · tap to set its four lines and mark it";
     *  DESIGN-imagemeter §38). "" for a photo filed to a work. */
    val survey: String = "",
    /** In a public copy, how much of the room is with MCFT and why the rest is not (PublicRooms.line); [amiss]: something of it needs a look. */
    val web: String = "",
    val amiss: Boolean = false,
    /** WHERE THE CAPTURE IS FILED (v61c, Amit 27 Oct 2026: photos are filed by
     *  work): 0 the Quote journey, one of the sixteen work ids, or null for
     *  not filed to a work. Always [Album.workOfCapture] over the stored row --
     *  the one filing rule, which files a row from before the phone filed by
     *  work through its legacy stage -- never the raw column. No stage rides
     *  the card any more: the STG row became the WORK line (port 61c slice
     *  FW2), and nothing on the phone shows or picks a stage. NO DEFAULT: null
     *  is itself a filing (not filed to a work -- its own heading, chip and
     *  bottom group), so a construction site that left it out would compile
     *  and quietly file every card there, the fallback that answers
     *  confidently. Every site states its filing, and the compiler (CI, for
     *  :app) refuses one that does not. */
    val work: Int?,
)

private val YELLOW = Color(0xFFE9FF3A)
private val INK = Color(0xFF1B2000)

@Composable
private fun Scrim() {
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .30f),
            .40f to Color.Transparent,
            1f to Color.Black.copy(alpha = .48f))))
}

@Composable
private fun PenBadge(modifier: Modifier = Modifier, label: String? = null) {
    val tx = LocalTx.current
    Row(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(YELLOW)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_mcft_pen), contentDescription = tx.app_aria_annotated,
            tint = INK, modifier = Modifier.size(12.dp))
        if (label != null) {
            Spacer(Modifier.width(3.dp))
            Text(label, color = INK, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Level 5 — the captures in one room, WORK first and dates under it.
 *
 * A flat grid newest-first was the wrong shape for how a site actually runs.
 * Amit: "stage should come first and then its fotos on a particular date
 * because same stage can linger for many days but foto will keep
 * progressing." Exactly — a flat sits at Civil & masonry for a week and gets
 * photographed every morning, and what you want to see is that week's
 * progress GROUPED under the thing that was happening, not eight dates in a
 * row with the same word stamped on each tile.
 *
 * THE THING THAT WAS HAPPENING IS A WORK, not a 39-stage name (v61c, Amit,
 * 27 Oct 2026: a project has one state, in one place; photos are filed by
 * work, and the 39 site stages survive only as the hidden map that files old
 * photos into works). So the groups are the prototype's room screen
 * (index61c2.html, §4.5): work ids from highest to lowest — where the job is
 * now — then the Quote journey (the survey's 360s), then what is not filed
 * to a work; dates inside a group run newest-first. An old 'Plaster &
 * waterproofing' photo lands under Civil & masonry through the one filing
 * rule ([Album.workOfCapture], applied by the caller into [CaptureCard.work]);
 * no stage name appears here any more.
 *
 * THE QUOTE JOURNEY IS NOT NAMED WHILE SITE PROGRESS IS HIDDEN (Amit, 9 Dec
 * 2026, on the heading "QUOTE JOURNEY": "Hide it"): its heading with the
 * count, its chip and its name in a tile's read-out are not drawn
 * ([Album.filingNamed], [Album.dated]), and nothing stands in their place.
 * Its photos then stand FIRST, above the works: photos with no heading of
 * their own must never read as the work's above them. With site progress
 * back, all of it is as the paragraph above says.
 */
@Composable
fun CapturesScreen(
    captures: List<CaptureCard>,
    /** A capture's own screen (stage, local copy, delete). A 360's tile opens
     *  survey prep, so this is how its details are reached. */
    onDetails: (CaptureCard) -> Unit = {},
    onOpen: (CaptureCard) -> Unit,
) {
    val tx = LocalTx.current
    // Four tiles across at 780 x 360 and two at 360 x 780 -- the prototype's
    // `cols:S.land?4:2` on the room screen (index61c2.html:8183).
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (captures.isEmpty()) {
        Text(tx.app_no_captures_room_yet,
            Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    // The chip picked, as a filing KEY: a work's id, the Quote journey's 0,
    // or "unfiled" for not filed to a work — because null already means "All"
    // here, and the prototype's S.capWork tells the two apart the same way.
    var picked by remember { mutableStateOf<String?>(null) }
    // Only filings that actually have photos in THIS room, in the room
    // screen's order. A chip that filters to nothing is a chip that looks
    // broken.
    val present = Album.filingOrder(captures.map { it.work })
    val shown = picked?.let { k -> captures.filter { filingKey(it.work) == k } }
        ?: captures

    // work -> date -> photos: works high to low, then the Quote journey, then
    // not filed; dates newest first. A filing that is not named has no heading
    // (Album.filingNamed), so its photos go first: under no work's heading.
    val grouped = remember(shown) {
        shown.groupBy { it.work }
            .toList()
            .sortedByDescending { (work, _) -> Album.filingRank(work) }
            .sortedBy { (work, _) -> Album.filingNamed(work) }
            .map { (work, rows) ->
                work to rows.groupBy { it.date }.toList().sortedByDescending { it.first }
            }
    }

    Column(Modifier.fillMaxSize()) {
        if (present.size > 1) {
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                FilterChip(selected = picked == null, onClick = { picked = null },
                    label = { Text(tx.app_all_x(captures.size)) })
                // A filing that is not named has no chip (Album.filingNamed). Of
                // two filings one at least is named, so All never stands alone.
                present.filter { Album.filingNamed(it) }.forEach { w ->
                    val k = filingKey(w)
                    FilterChip(selected = picked == k, onClick = { picked = k },
                        label = { Text(Album.workName(tx, w)) })
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (landscape) 4 else 2),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(2.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            grouped.forEach { (work, byDate) ->
                val total = byDate.sumOf { it.second.size }
                val k = filingKey(work)
                // A filing that is not named has no heading, and nothing stands
                // in its place (Album.filingNamed).
                if (Album.filingNamed(work)) item(key = "work:$k", span = { GridItemSpan(maxLineSpan) }) {
                    WorkHeading(work, total, byDate.size)
                }
                byDate.forEach { (date, rows) ->
                    // The date sub-head is dropped when the work held only
                    // one day: a heading that never varies is furniture.
                    if (byDate.size > 1) {
                        item(key = "date:$k:$date", span = { GridItemSpan(maxLineSpan) }) {
                            Text(date,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 14.dp, top = 8.dp, bottom = 2.dp))
                        }
                    }
                    items(rows, key = { it.deviceId }) { c -> CaptureTile(c, onOpen, onDetails) }
                }
            }
        }
    }
}

/** A filing as a chip and grid key: the work's id, 0 for the Quote journey,
 *  "unfiled" for not filed to a work (the prototype's `gk`). */
private fun filingKey(work: Int?): String = work?.toString() ?: "unfiled"

/** The work a run of photographs belongs to — the Quote journey, one of the
 *  sixteen, or not filed to a work — with how long it ran. Upper-cased as the
 *  prototype's CSS draws the heading (`.stageh .wkh`); a no-op on Devanagari. */
@Composable
private fun WorkHeading(work: Int?, photos: Int, days: Int) {
    val tx = LocalTx.current
    Column(Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.secondaryContainer)
        .padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(Album.workName(tx, work).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(if (days > 1) tx.app_x_over_x(plN = photos, pl2N = days) else tx.pl_photo(photos),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/**
 * One capture: the photograph, and under it the work it is a photograph OF.
 *
 * Amit, 2026-08-23: "every capture should be able to show me sku related to it
 * just below it. currently its just showing as a tag on top which dose not
 * help ... this sku is for designer so that he will understand what is to be
 * designed on the wall for which this foto belongs."
 *
 * It used to be stamped on the image at 10sp against whatever the wall
 * happened to be, and it showed substringAfterLast('_') — the last fragment of
 * the code, not the work. Two failures in one: unreadable, and not the answer
 * anyway. The caption below is on solid ground, carries the whole code and the
 * article beside it, and says so plainly when a wall has no work on it yet —
 * an untagged photo is a question for somebody, and it cannot ask it while it
 * looks exactly like a tagged one.
 */
@Composable
private fun CaptureTile(c: CaptureCard, onOpen: (CaptureCard) -> Unit, onDetails: (CaptureCard) -> Unit) {
    val tx = LocalTx.current
    // the survey tour's step 6 (port 61c §31): the demo capture's tile, `cap:360` — the demo's only,
    // so a real 360's tile never writes the anchor the tour lights
    Column(Modifier
        .tourAnchor(if (TourDemo.isDemoCapture(c.deviceId)) "cap:" + c.kind else null)
        .clickable { onOpen(c) }) {
        Box(
            Modifier
                .aspectRatio(4f / 3f),
        ) {
            // Read out as the capture's own title reads: its date, then where
            // it is filed, for a filing that is named (Album.dated) — never a
            // stage name, which no capture shows now.
            Thumb(ThumbSource.LocalFile(c.panoPath), Modifier.fillMaxSize(),
                target = 400, contentDescription = Album.dated(tx, c.date, c.work))
            Scrim()
            // The work is the HEADING now, so the tile no longer repeats it —
            // it says what kind of capture this is instead, which is the thing
            // you cannot tell from a thumbnail.
            if (c.kind == "Photo") {
                // The noun, upper-cased as the prototype's chip draws it (the card: case only); a no-op on Devanagari.
                // A PHOTO MARKED LIKE A 360'S FACE (16 Dec 2026; DESIGN-imagemeter §35) opens survey prep from its tile,
                // so its chip is also the way to the capture's own screen, as a 360's `Details` is. One filed to a
                // work is the album's: its tile opens that screen itself, and its chip stays the noun alone.
                val marks = !Album.isWork(c.work)
                Text(tx.noun_photo(1).uppercase() + if (marks) " · " + tx.app_details else "", color = Color.White,
                    fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart).padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = .55f))
                        .then(if (marks) Modifier.clickable { onDetails(c) } else Modifier)
                        .padding(horizontal = 5.dp, vertical = 3.dp))
            }
            if (c.kind == "360") {
                // ONE TILE PER 360, and it opens survey prep (Amit, 2026-10-11:
                // "our single screen takes care of all 6 faces"); the capture's
                // own screen is one tap away here.
                Text(tx.app_details, color = Color.White,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart).padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = .6f))
                        .clickable { onDetails(c) }
                        .padding(horizontal = 7.dp, vertical = 4.dp))
            }
            if (c.annotated > 0) {
                PenBadge(Modifier.align(Alignment.TopEnd).padding(6.dp),
                    "${c.annotated}/6")
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(c.date, color = Color.White, fontSize = 10.sp,
                    fontWeight = FontWeight.Medium)
                // The SKU has moved below. What stays on the image is the one
                // thing that is about the FILE rather than about the work.
                Text(if (c.state == "SYNCED") tx.app_synced else tx.app_on_phone,
                    color = Color.White.copy(alpha = .85f), fontSize = 10.sp)
            }
        }
        if (c.kind == "360") {
            Column(Modifier.fillMaxWidth().padding(7.dp, 6.dp, 7.dp, 8.dp)) {
                Text(tx.common_survey_prep, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, maxLines = 1)
                Text(c.survey.ifBlank { tx.app_tap_bound_square_mark },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                WebLine(c)
            }
            return@Column
        }
        Column(Modifier.fillMaxWidth().padding(7.dp, 6.dp, 7.dp, 8.dp)) {
            Text(
                c.sku.ifBlank { tx.app_no_work_tagged },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (c.sku.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface)
            // A PHOTO MARKED LIKE A 360'S FACE (20 Dec 2026; DESIGN-imagemeter §38) opens survey prep from its tile, so
            // the hint to tag it is not the line it needs: its survey line stands here instead, as a 360's tile's does.
            val under = c.article.ifBlank {
                if (c.sku.isBlank() && c.survey.isBlank()) tx.app_tap_say_what_wall else ""
            }
            // Rendered only when it says something. An empty second line would
            // hold its height and make every tagged tile look like it was missing
            // a fact rather than not needing one.
            if (under.isNotBlank()) {
                Text(under,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (c.survey.isNotBlank()) {
                Text(c.survey,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            WebLine(c)
        }
    }
}

/** A public copy's line under a tile, whole: a reason that is cut off is no reason. Nothing in a staff build. */
@Composable
private fun WebLine(c: CaptureCard) {
    if (c.web.isNotBlank()) Text(c.web, style = MaterialTheme.typography.bodySmall,
        color = if (c.amiss) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}

/** One fact about a capture: a square token, a title, a reason -- tappable
 *  when [onClick] is given, else a plain line with no chevron (the
 *  prototype's detailRow57ro, the WORK line before approval). */
@Composable
private fun DetailRow(
    lead: String,
    title: String,
    subtitle: String,
    dim: Boolean = false,
    onClick: (() -> Unit)?,
) {
    Column {
        Row(
            Modifier.fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(lead.take(4), style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (dim) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClick != null) {
                Icon(painterResource(R.drawable.ic_mcft_chev), contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * One capture: the 360 across the top, its six faces below.
 *
 * The 360 stays at this level on purpose — it is the record, and the faces
 * are what get handed to ImageMeter.
 */
@Composable
fun CaptureScreen(
    capture: CaptureCard,
    faces: List<LocalFaces.Face>,
    annotatedFaces: Set<String>,
    folder: String,
    onOpenFace: (Int) -> Unit,
    /** The WORK line's second text (Album.workSub: the work's state, `not
     *  filed to a work`, or for a Quote-journey capture the quote stage it was
     *  taken in -- then the lock, or `tap to change`). */
    workSub: String,
    /** Opens Which work? to re-file this capture; null before Client approved,
     *  where the line is read-only (the prototype's detailRow57ro). */
    onPickWork: (() -> Unit)?,
    /** Whether the WORK line is drawn at all (Album.workRowShown of this
     *  capture's filing): always with site progress on; with it off only for a
     *  capture filed to one of the sixteen works (port 63 slice SP0 review). */
    workShown: Boolean,
    onPickSku: () -> Unit,
    onDelete: (() -> Unit)? = null,
    /** ERP's name for this capture, blank while it is still only on the
     *  phone. The confirm dialog reads it out before destroying it. */
    serverId: String = "",
    /** Opens survey prep on this 360 (its kept copy); null hides the row. */
    onSurveyPrep: (() -> Unit)? = null,
    /** What the survey prep row says under its title. */
    surveyNote: String = "",
    /** Frees the phone of the kept 360 and its survey prep; null hides it
     *  (nothing kept, or the bench does not have its own copy yet). */
    onRemoveLocal: (() -> Unit)? = null,
    /** How much the kept copy takes, for that button. */
    localSize: String = "",
    /** A public copy's room that MCFT has something of: a delete here leaves that with MCFT, and the question says so. */
    withMcft: Boolean = false,
    /** Deletes it here and at MCFT; null where MCFT cannot be asked from this phone, and the question offers it nowhere. */
    onDeleteAtMcft: (() -> Unit)? = null,
    /** Takes that back; not null while MCFT has not answered yet, and it stands in the delete's place. */
    onKeep: (() -> Unit)? = null,
    /** A room S5 gave back has its surfaces' pictures and no 360 (FaceFile), and the picture's title says so. */
    restored: Boolean = false,
) {
    val tx = LocalTx.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // The two rows that make a photo findable a month later, and the two
        // that are most often wrong: the work is whatever was picked when the
        // shutter fired, and the SKU is usually not set at all. Both are one
        // tap from here (the work after approval), because a tag that can
        // only be fixed at a desk is a tag nobody fixes.
        // THE SKU COMES FIRST on a flat photo. Amit, 2026-08-22: "Sku is
        // function of a single foto. We must be able to clearly show on foto
        // screen what sku or service goes on that foto." A photograph of a
        // wall exists to say what work that wall needs; the stage is when,
        // which matters less than what. Below the picture it was something to
        // scroll past.
        if (capture.kind == "Photo") {
            DetailRow(
                lead = capture.sku.substringAfterLast('_').ifBlank { "SKU" }, // text:value the prototype's own lead token, an SKU code's tail
                title = capture.sku.ifBlank { tx.app_not_tagged_sku },
                subtitle = if (capture.sku.isNotBlank()) tx.app_work_expected_wall_tap
                           else tx.app_tap_say_what_work,
                dim = capture.sku.isBlank(),
                onClick = onPickSku)
        }
        // THE WORK LINE (v61c §4.4, the prototype's captureScreen D4; port 61c
        // slice FW2), where the STG row was: where the capture IS filed -- the
        // Quote journey, a work, or `Pick the work` when not filed to one --
        // over the stage it was taken in, the work's state, or `not filed to
        // a work`. Read-only until Client approved (no tap, no chevron);
        // after it a tap opens Which work? and re-files this one capture.
        // With site progress off it is drawn only for a capture filed to a
        // work (workShown, Album.workRowShown): a Quote-journey capture has no
        // WORK line then, and the top bar still names every filing.
        if (workShown) {
            DetailRow(
                lead = tx.album_work_caps,
                title = Album.filingHead(tx, capture.work),
                subtitle = workSub,
                dim = capture.work == null,
                onClick = onPickWork)
        }
        // ONLY on a flat photo. A 360 is the record of a whole ROOM, and a
        // room is not one article — you cannot say "this 360 is the
        // wardrobe". What CAN carry a SKU is a single wall, floor or
        // ceiling, which is what a flat photo is and what each of the six
        // faces is. Per-face tagging is the next batch; until it exists,
        // offering a capture-level SKU on a 360 would teach the wrong model.
        if (capture.kind == "Photo") {
            // Tapping opens the SAME viewer a face opens — which is where
            // Original/Annotated and "Annotate in ImageMeter" live. A photo
            // you cannot annotate is half a feature.
            // A SINGLE PHOTO IS MARKED LIKE A 360'S FACE (Amit, 16 Dec 2026: "should be no different  than the face
            // fotos from 360"; DESIGN-imagemeter §35): where the caller offers survey prep, the picture opens it and
            // the row under it is the 360's own `Survey prep` row. Where it does not -- a photo filed to a work, or
            // one whose file has left the phone -- the viewer and its line stay as they were.
            Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                .clickable { if (onSurveyPrep != null) onSurveyPrep() else onOpenFace(0) }) {
                Thumb(ThumbSource.LocalFile(capture.panoPath), Modifier.fillMaxSize(),
                    target = 1200, contentDescription = tx.app_aria_photograph)
                if (annotatedFaces.isNotEmpty()) {
                    PenBadge(Modifier.align(Alignment.TopEnd).padding(8.dp), tx.app_marked)
                }
            }
            if (onSurveyPrep != null) {
                DetailRow(lead = "SVY", title = tx.common_survey_prep, subtitle = surveyNote, onClick = onSurveyPrep) // text:value the prototype's own lead token
            } else Text(tx.app_tap_open_mark_up,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            // The FOLDER block (SPEC61c §4.4 keeps it): where the faces sit in the gallery.
            Text(tx.app_filed_at, style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
            Text(folder, Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            onDelete?.let { DeleteRow(it, serverId, withMcft, onDeleteAtMcft, onKeep) }
            Spacer(Modifier.height(28.dp))
            return@Column
        }

        // Not clickable: the 360 is the record, and there is nothing useful to
        // open it into yet. A large image that does nothing when tapped reads
        // as a broken app, so it does not invite the tap.
        Box(Modifier.fillMaxWidth().height(140.dp)) {
            Thumb(ThumbSource.LocalFile(capture.panoPath), Modifier.fillMaxSize(),
                target = 900, contentDescription = tx.app_aria_original_360)
            Scrim()
            Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                Text(if (restored) tx.app_original_from_mcft else tx.app_original_360, color = Color.White,
                    style = MaterialTheme.typography.titleSmall)
                Text("${capture.deviceId}.jpg", color = Color.White.copy(alpha = .85f), // text:value the kept 360's file name, as the prototype prints it
                    fontSize = 10.sp)
            }
        }
        // SURVEY PREP ON A KEPT CAPTURE (Amit, 2026-10-10: "Keep a local copy"):
        // the site readings are taken after the capture is kept, so the prep
        // opens again from here, on the 360 the phone keeps for it.
        onSurveyPrep?.let { open ->
            DetailRow(lead = "SVY", title = tx.common_survey_prep, subtitle = surveyNote, onClick = open) // text:value the prototype's own lead token
        }

        // NO SIX-FACE GRID (Amit, 2026-10-11: "currently i see all 6 fotos under
        // that room which would not be the case. our single screen takes care
        // of all 6 faces"). The faces are still written to the gallery for
        // ImageMeter and the upload; survey prep, above, is where they are worked.

        // The FOLDER block (SPEC61c §4.4 keeps it): where the faces sit in the gallery.
        Text(tx.app_filed_at, style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
        Text(folder, Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        onRemoveLocal?.let { RemoveLocalRow(it, localSize) }
        onDelete?.let { DeleteRow(it, serverId, withMcft, onDeleteAtMcft, onKeep) }
        Spacer(Modifier.height(28.dp))
    }
}

/** Frees the phone of a kept 360 and its survey prep, behind a confirm. The
 *  capture, its faces and the bench's copy all stay. */
@Composable
private fun RemoveLocalRow(onRemove: () -> Unit, size: String) {
    val tx = LocalTx.current
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(tx.app_remove_local_copy) },
            text = { Text(tx.app_original_360_survey_prep) },
            confirmButton = {
                TextButton(onClick = { confirm = false; onRemove() }) { Text(tx.common_remove) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(tx.common_keep) }
            })
    }
    Spacer(Modifier.height(20.dp))
    // The size is always known here (the row exists only for a kept file), and the
    // prototype always writes it: `Remove local copy (12.3 MB)`, the unit in the key.
    OutlinedButton(
        onClick = { confirm = true },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) { Text(tx.app_remove_local_copy_x(v = size)) }
}

/** The only way to undo a shutter pressed by accident. Deliberately at the
 *  BOTTOM of the screen and behind a confirm: it is the one control here
 *  that destroys something.
 *
 *  WHERE MCFT CAN BE ASKED TO DELETE ITS COPY TOO ([onDeleteAtMcft]) the
 *  question has three answers, one under the other: Cancel, this phone
 *  alone, and -- last, apart and in red, for nothing undoes it -- both. */
@Composable
private fun DeleteRow(onDelete: () -> Unit, serverId: String, withMcft: Boolean, onDeleteAtMcft: (() -> Unit)?, onKeep: (() -> Unit)?) {
    val tx = LocalTx.current
    var confirm by remember { mutableStateOf(false) }
    if (onKeep != null) {
        Text(tx.send_drop, Modifier.padding(16.dp, 20.dp, 16.dp, 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onKeep, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text(tx.app_keep_capture) }
        return
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(tx.app_delete_capture_2) },
            text = {
                Column {
                    // This used to promise that "a capture that has already
                    // reached the server stays there". It has not been true
                    // since the phone learned to delete on the bench, and a
                    // reassurance that is no longer true is worse than none:
                    // it is the sentence a person reads just before losing
                    // the office's only copy.
                    Text(if (withMcft) tx.app_goes_phone_mcft_keeps
                         else if (serverId.isBlank()) tx.app_goes_phone_queue_row
                         else tx.app_goes_phone_erpnext_everyone)
                    if (onDeleteAtMcft != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(tx.app_goes_mcft_too)
                    }
                    if (serverId.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(serverId,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                if (onDeleteAtMcft == null) TextButton(onClick = { confirm = false; onDelete() }) {
                    Text(tx.common_delete)
                } else Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { confirm = false }) { Text(tx.common_cancel) }
                    TextButton(onClick = { confirm = false; onDelete() }) { Text(tx.app_delete_phone_only) }
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = { confirm = false; onDeleteAtMcft() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(tx.app_delete_here_and_mcft) }
                }
            },
            dismissButton = if (onDeleteAtMcft != null) null else ({
                TextButton(onClick = { confirm = false }) { Text(tx.common_keep) }
            }))
    }
    Spacer(Modifier.height(20.dp))
    OutlinedButton(
        onClick = { confirm = true },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) { Text(tx.app_delete_capture) }
}

/**
 * One face, full screen, with the Original ⇄ Annotated toggle.
 *
 * This is the whole point of pulling annotations back: ImageMeter is where
 * you DRAW, not where you look. The annotated copy comes from the server —
 * the Drive round trip already attaches it to the capture by face — and is
 * cached on disk so a second look costs nothing and works offline.
 *
 * ONE DIRECTION ONLY. There used to be a button here that handed the face to
 * ImageMeter, and it was wrong twice over: it created a fresh copy in
 * ImageMeter on every tap, so one wall accumulated duplicates, and coming
 * back it left the app showing nothing useful. Amit, 2026-08-22: "lets drop
 * any edit in imageter button in apk. and i am ok to import the split /
 * captured stamped (by apk) images in imageter myself."
 *
 * That is the better shape. The app writes stamped images into
 * Pictures/MCFT Interior Estimate, a person adds them to ImageMeter from the
 * gallery once, and the only traffic back this way is an IMPORT that matches
 * on the stamp. Re-annotating the same photograph later just produces a newer
 * export, which the next import picks up — no duplicates, and nothing to keep
 * in step.
 *
 * And it is where you LOOK, which is why the photo zooms. Amit, 2026-08-23:
 * "need pinch zoom on apk annotated fotos. hard to read it currently." What
 * comes back from ImageMeter is dimension text, sized for the photograph
 * rather than for a phone, and this screen was fitting the whole face into a
 * hand and offering no way in.
 */
@Composable
fun FaceViewer(
    title: String,
    subtitle: String,
    source: ThumbSource?,
    annotatedSource: ThumbSource?,
    showAnnotated: Boolean,
    onToggle: (Boolean) -> Unit,
    onImport: (() -> Unit)? = null,
    faceSku: String = "",
    onPickFaceSku: (() -> Unit)? = null,
    faces: List<LocalFaces.Face>,
    current: Int,
    onPickFace: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val tx = LocalTx.current
    val hasAnnotated = annotatedSource != null
    Column(Modifier.fillMaxSize().background(Color(0xFF0B0D0D)).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp, 6.dp, 8.dp, 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text(tx.common_close, color = Color(0xFFEDEFEA)) }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color(0xFFEDEFEA),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Color(0xFF9AA29E), fontSize = 11.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // THE SKU FOR THIS FACE, on the face. Amit, 2026-08-22: "why no sku
        // per foto?" — it was on the capture, and a capture is usually a 360,
        // which is a whole room and cannot be one article. This wall can.
        if (onPickFaceSku != null) {
            Row(Modifier.fillMaxWidth()
                .clickable(onClick = onPickFaceSku)
                .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_mcft_tag), contentDescription = null,
                    tint = if (faceSku.isBlank()) Color(0xFF6B7280) else Color(0xFFB9F227),
                    modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    faceSku.ifBlank { tx.app_no_work_tagged_face },
                    color = if (faceSku.isBlank()) Color(0xFF9AA29E) else Color(0xFFEDEFEA),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val shown = if (showAnnotated && hasAnnotated) annotatedSource else source
            // Zoomable, and the reset is keyed on the FACE rather than on which
            // of its two versions is showing: Original and Annotated are the
            // same wall from the same place, so a person flicking between them
            // to see what was marked keeps the region they were reading.
            ZoomableImage(shown, Modifier.fillMaxSize(),
                contentDescription = title, resetKey = current)
        }

        Column(Modifier.padding(12.dp, 10.dp, 12.dp, 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))) {
                SegButton(tx.app_original, selected = !showAnnotated || !hasAnnotated,
                    enabled = true, modifier = Modifier.weight(1f)) { onToggle(false) }
                SegButton(if (hasAnnotated) tx.app_annotated else tx.app_not_annotated,
                    selected = showAnnotated && hasAnnotated,
                    enabled = hasAnnotated, modifier = Modifier.weight(1f)) {
                    onToggle(true)
                }
            }
            // Where the "Edit in ImageMeter" button used to be, doing the
            // opposite. This is the screen a person is on when they come back
            // from marking something up, so it is the one place the import is
            // worth a tap rather than a trip through the drawer.
            if (onImport != null) {
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_mcft_pen), contentDescription = null,
                        modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(tx.app_import_imagemeter)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                faces.forEachIndexed { i, f ->
                    Box(
                        Modifier.weight(1f).height(38.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { onPickFace(i) },
                    ) {
                        Thumb(ThumbSource.Content(f.uri), Modifier.fillMaxSize(),
                            target = 160, contentDescription = f.name)
                        if (i == current) {
                            Box(Modifier.fillMaxSize()
                                .background(YELLOW.copy(alpha = .28f)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .background(if (selected) YELLOW else Color(0xFF1B1F1E))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label,
            color = when {
                selected -> INK
                !enabled -> Color(0xFF5E6663)
                else -> Color(0xFFC7CCC8)
            },
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp)
    }
}

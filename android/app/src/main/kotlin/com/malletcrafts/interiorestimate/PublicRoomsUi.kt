package com.malletcrafts.interiorestimate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.Renames
import com.malletcrafts.interiorestimate.pano.i18n.Masters
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * THE PUBLIC COPY: what a room says of itself, and the questions only the person can answer (24 Dec 2026;
 * DESIGN-public-signin.md §26). What is true of a room is PublicRooms', the words are :pano's (UploadNote.roomLine).
 */

/** Each room's line in a public copy, and whether something is amiss with it (PublicRooms.line): read off the main thread, and again whenever one changes. Empty in a staff build. */
@Composable
fun roomLines(rows: List<CaptureStore.Capture>): Map<String, Pair<String, Boolean>> {
    if (!BuildConfig.PUBLIC_SIGNIN) return emptyMap()
    val tx = LocalTx.current
    val context = LocalContext.current
    return produceState(emptyMap<String, Pair<String, Boolean>>(), rows, tx, PublicRooms.tick) {
        value = withContext(Dispatchers.IO) { rows.associate { it.deviceId to PublicRooms.line(context, tx, it) } }
    }.value
}

/** What the banner of an approved account has to say besides: its rooms on their way back, or its space with MCFT full. */
@Composable
fun publicNews(): PublicSignin.News {
    val context = LocalContext.current
    val full by produceState<Pair<String, String>?>(null, PublicRooms.tick) { value = withContext(Dispatchers.IO) { PublicRooms.full(context) } }
    return PublicSignin.News(back = RoomsBack.progress, full = full)
}

/**
 * THE QUESTION A ROOM HAS WAITING, asked as it is opened, the safe answer first: it was saved with another Google account
 * than the one signed in now; S5's record of it is not the one this phone knows (docs/public-send.md, "Notes for the
 * phone"); or it has figures that S5 does not. A tap beside it decides nothing, and it is asked again the next time.
 */
@Composable
fun RoomQuestion(row: CaptureStore.Capture) {
    val tx = LocalTx.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val id = row.deviceId
    var later by remember(id) { mutableStateOf(false) }
    val q by produceState<PublicRooms.Question?>(null, id, PublicRooms.tick) { value = withContext(Dispatchers.IO) { PublicRooms.question(context, id) } }
    val ask = q ?: return
    if (later) return
    fun answer(what: () -> Unit) { scope.launch(Dispatchers.IO) { what() } }
    val room = Masters.room(tx, row.room) + " · " + row.captureDate // text:value the glyph and a date
    when (ask.ask) {
        PublicRooms.Ask.ACCOUNT -> Choice(
            title = tx.ask_room_account_title, text = tx.ask_room_account_x(room),
            safe = tx.ask_room_account_leave, other = tx.ask_room_account_send, onDismiss = { later = true },
            onSafe = { answer { PublicRooms.answerAccount(context, id, send = false) } },
            onOther = { answer { PublicRooms.answerAccount(context, id, send = true) } })
        PublicRooms.Ask.NEWER -> Choice(
            title = tx.ask_room_newer_title, text = tx.ask_room_newer_x(room),
            safe = tx.ask_room_newer_leave, other = tx.ask_room_newer_replace, onDismiss = { later = true },
            onSafe = { answer { PublicRooms.answerNewer(context, id, replace = false) } },
            onOther = { answer { PublicRooms.answerNewer(context, id, replace = true) } })
        PublicRooms.Ask.FIGURES -> Choice(
            title = tx.ask_room_figures_title,
            text = tx.ask_room_figures_x_x(room = room, list = ask.figures.joinToString(", ") { (k, v) -> k + " " + v.roundToInt() + " mm" }), // text:value a mark's code, its figure and the unit
            safe = tx.ask_room_figures_leave, other = tx.ask_room_figures_send, onDismiss = { later = true },
            onSafe = { answer { PublicRooms.answerFigures(context, id, send = false) } },
            onOther = { answer { PublicRooms.answerFigures(context, id, send = true) } })
    }
}

@Composable
private fun Choice(title: String, text: String, safe: String, other: String, onDismiss: () -> Unit, onSafe: () -> Unit, onOther: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onSafe) { Text(safe) }
                TextButton(onClick = onOther) { Text(other) }
            }
        })
}

/**
 * WHOSE PROJECT IS IT (Amit, 23 Dec 2026: "there will always be a client as this is how apk is designed"): [project] at
 * [site] came back from S5 with no client this phone may trust (PublicRestore.client), and only the person knows. Never
 * filled in for them, the sender's own name least of all. Its [rooms] take the name, but those the person unticks: two
 * clients' flats of one title at one site cannot be told apart by anything S5 has.
 */
@Composable
fun NameClientDialog(project: String, site: String, rooms: List<CaptureStore.Capture>, onDismiss: () -> Unit, onSave: (String, Set<String>) -> Unit) {
    val tx = LocalTx.current
    var typed by remember(project) { mutableStateOf("") }
    var ticked by remember(project) { mutableStateOf(rooms.map { it.deviceId }.toSet()) }
    val name = ClientNames.typed(typed)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tx.ask_client_title_x(listOf(project, site).filter { Renames.named(it) }.joinToString(" · "))) }, // text:value the glyph between two names
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tx.ask_client_body)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(typed, { typed = it }, label = { Text(tx.common_client) }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                Text(tx.ask_client_rooms)
                for (r in rooms) Row(Modifier.toggleable(r.deviceId in ticked, role = Role.Checkbox) { ticked = if (it) ticked + r.deviceId else ticked - r.deviceId }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(r.deviceId in ticked, onCheckedChange = null, Modifier.padding(8.dp))
                    Text(Masters.room(tx, r.room) + " · " + r.captureDate, Modifier.weight(1f)) // text:value the glyph and a date
                }
            }
        },
        confirmButton = { TextButton(onClick = { name?.let { onSave(it, ticked) } }, enabled = name != null && ticked.isNotEmpty()) { Text(tx.common_save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tx.export_not_now) } })
}

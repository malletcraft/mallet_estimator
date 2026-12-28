package com.malletcrafts.interiorestimate

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malletcrafts.interiorestimate.pano.CameraConsent
import com.malletcrafts.interiorestimate.pano.PlayUpdatePrompt
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/*
 * THE PUBLIC SIGN-IN SCREENS (port 63, the STAGE slice, 19 Dec 2026), drawn to the pictures Amit approved the same
 * day, docs/s2-proposals/2026-12-19-public-release/: P1 the welcome page, P2 the slim banner, P3 the waiting page,
 * P5 the closed page, and the STAGE ribbon of P6. Every choice is numbered in android/docs/port63/DESIGN-public-signin.md.
 *
 * They exist only in a public copy (BuildConfig.PUBLIC_SIGNIN); MainActivity never composes them otherwise. What
 * they show and what a tap does is PublicSigninState's (the calls) and :pano's PublicSignin (the rules); this file
 * only draws. The pages are dark whatever the app's theme: explicit colours of the pictures, not the theme's.
 * Every word is a Tx key (English first: the Marathi value is the English one until Amit has verified the journey).
 *
 * The public copies' other slim line is drawn here too, in the same dress: Google Play's in-app update
 * (PlayUpdateBanner, 22 Dec 2026; DESIGN-public-signin.md section 25). So is their one question that is not about the
 * sign-in: whether the camera maker's software may start (CameraConsentPage, 28 Dec 2026; section 28).
 */

private val PS_BG = Color(0xFF111311)
private val PS_TEXT = Color(0xFFECEEE8)
private val PS_SECOND = Color(0xFFB6BBAF)
private val PS_MUTED = Color(0xFF9AA096)
private val PS_GREEN = Color(0xFF7DFF8A)
private val PS_AMBER = Color(0xFFE0B040)
private val PS_AMBER_BG = Color(0xFF2A2410)
private val PS_GREEN_BG = Color(0xFF12301A)
private val PS_CARD = Color(0xFF1B1D18)
private val PS_DIVIDER = Color(0xFF2A2D26)
private val PS_OUTLINE = Color(0xFF3A3E35)
private val PS_TILE = Color(0xFF23261F)

/**
 * The drawer's Google rows, for the Storage & app group: "Sign in with Google" while the phone has no account (it
 * opens the welcome page), "Sign out of Google" with the shortened e-mail once it has -- and before it, for an approved
 * account, "Bring back my rooms" (DESIGN-public-signin.md section 26), which also brings back what was deleted on this
 * phone. Empty on a staff build ([pub] null), so the drawer there is exactly what it was.
 */
fun signinDrawerLines(pub: PublicSigninState?, tx: Tx, onSignOut: () -> Unit, onRoomsBack: () -> Unit): List<DrawerLine> {
    if (pub == null) return emptyList()
    return if (pub.phase == PublicSignin.Phase.SIGNED_OUT) {
        listOf(DrawerLine(tx.signin_drawer_sign_in, icon = R.drawable.ic_mcft_info,
            onClick = { pub.open(PublicSigninState.Screen.WELCOME) }))
    } else {
        listOfNotNull(
            if (PublicSignin.canSend(pub.phase)) DrawerLine(tx.signin_drawer_bring_back, icon = R.drawable.ic_mcft_down, onClick = onRoomsBack) else null,
            DrawerLine(tx.signin_drawer_sign_out, value = PublicSignin.masked(pub.account.email),
                icon = R.drawable.ic_mcft_out, onClick = onSignOut))
    }
}

/** The page over the app that [screen] names; Back closes it, except the very first welcome page (nothing chosen yet). */
@Composable
fun PublicSigninGate(pub: PublicSigninState, screen: PublicSigninState.Screen) {
    BackHandler(enabled = screen != PublicSigninState.Screen.WELCOME || pub.account.welcomed) { pub.close() }
    when (screen) {
        PublicSigninState.Screen.WELCOME -> WelcomeScreen(pub)
        PublicSigninState.Screen.WAITING -> WaitingScreen(pub)
        PublicSigninState.Screen.CLOSED -> ClosedScreen(pub)
    }
}

/** P1: two ways in. Google is only for asking Mallet Crafts to receive the person's data; the app is whole without it. */
@Composable
private fun WelcomeScreen(pub: PublicSigninState) {
    val tx = LocalTx.current
    val scope = rememberCoroutineScope()
    val stage = BuildConfig.APP_ENV == "stage"
    val ready = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()
    PsPage {
        PsTile("M", if (stage) PS_AMBER else PS_GREEN)
        Spacer(Modifier.height(22.dp))
        PsTitle(if (stage) tx.signin_welcome_title_stage else tx.signin_welcome_title)
        PsBody(tx.signin_welcome_tagline)
        Spacer(Modifier.height(36.dp))
        PsButton(tx.signin_welcome_google, fill = if (ready) PS_TEXT else PS_DIVIDER, ink = PS_BG, enabled = ready && !pub.busy) {
            scope.launch { pub.signIn() }
        }
        Spacer(Modifier.height(10.dp))
        PsButton(tx.signin_welcome_skip, fill = null, ink = PS_TEXT) { pub.skip() }
        if (!ready) PsNote(tx.signin_welcome_not_set_up, PS_AMBER)
        pub.line(tx)?.let { PsNote(it, PS_AMBER) }
        PsNote(tx.signin_welcome_note, PS_MUTED)
    }
}

/** P3: asked, and waiting for staff. Nothing is sent from here; export and Share still work from the app. */
@Composable
private fun WaitingScreen(pub: PublicSigninState) {
    val tx = LocalTx.current
    val scope = rememberCoroutineScope()
    PsPage {
        PsTile("…", PS_AMBER)
        Spacer(Modifier.height(22.dp))
        PsTitle(tx.signin_pending_title)
        PsBody(tx.signin_pending_body)
        Spacer(Modifier.height(28.dp))
        PsCard(PublicSignin.rows(pub.account.email, pub.account.requestedAt, ZoneId.systemDefault(), tx))
        Spacer(Modifier.height(24.dp))
        PsButton(if (pub.busy) tx.signin_checking else tx.signin_pending_check, fill = PS_AMBER, ink = PS_BG, enabled = !pub.busy) {
            scope.launch { pub.check() }
        }
        Spacer(Modifier.height(10.dp))
        PsButton(tx.signin_pending_export, fill = null, ink = PS_TEXT) { pub.close() }
        pub.line(tx)?.let { PsNote(it, PS_AMBER) }
        PsNote(tx.signin_pending_note, PS_MUTED)
        Spacer(Modifier.height(10.dp))
        PsButton(tx.signin_signout, fill = null, ink = PS_SECOND) { scope.launch { pub.signOut() } }
    }
}

/** P5: declined, removed, or the places are taken. Calm, no blame; staff can still approve the same person later. */
@Composable
private fun ClosedScreen(pub: PublicSigninState) {
    val tx = LocalTx.current
    val scope = rememberCoroutineScope()
    PsPage {
        PsTile("i", PS_MUTED)
        Spacer(Modifier.height(22.dp))
        PsTitle(tx.signin_closed_title)
        PsBody(tx.signin_closed_body)
        Spacer(Modifier.height(36.dp))
        PsButton(tx.signin_closed_back, fill = PS_GREEN, ink = PS_BG) { pub.close() }
        Spacer(Modifier.height(10.dp))
        PsButton(tx.signin_signout, fill = null, ink = PS_TEXT) { scope.launch { pub.signOut() } }
    }
}

/**
 * MAY THE CAMERA MAKER'S SOFTWARE START (DESIGN-public-signin.md section 28): asked once, at the first start of a public
 * copy after the welcome page, and again from the Capture 360 sheet after a "Not now" -- which Back is too. Nothing of
 * that software runs before "Allow" (CameraCapability). The words say what is known: who made it, what it is for, what
 * its maker says of it, and that the app is whole without it.
 */
@Composable
fun CameraConsentPage() {
    val tx = LocalTx.current
    val context = LocalContext.current
    BackHandler { CameraCapability.answer(context, false) }
    PsPage {
        PsTitle(tx.ask_camera_title)
        PsBody(tx.ask_camera_body)
        PsBody(tx.ask_camera_stats)
        Spacer(Modifier.height(10.dp))
        PsLink(tx.ask_camera_policy, CameraConsent.POLICY)
        PsLink(tx.ask_camera_policy_maker, CameraConsent.MAKER_POLICY)
        // the stage copy is built without the camera module: its answer starts nothing, and the page says so
        if (!CameraCapability.carried) PsNote(tx.ask_camera_not_in_copy, PS_AMBER)
        Spacer(Modifier.height(24.dp))
        PsButton(tx.ask_camera_allow, fill = PS_TEXT, ink = PS_BG) { CameraCapability.answer(context, true) }
        Spacer(Modifier.height(10.dp))
        PsButton(tx.export_not_now, fill = null, ink = PS_TEXT) { CameraCapability.answer(context, false) }
        PsNote(tx.ask_camera_without, PS_MUTED)
    }
}

/**
 * P2: the slim banner over the room list. Not asked: "Saved on this phone only" with a "Send to MCFT" pill; asked:
 * tapping it opens the waiting page; approved: green, not tappable; declined: grey, tapping it opens the closed page.
 * Nothing at all while the person is not signed in (the welcome page and the drawer's sign-in row cover that).
 */
@Composable
fun SigninBanner(pub: PublicSigninState) {
    val tx = LocalTx.current
    val scope = rememberCoroutineScope()
    val b = PublicSignin.banner(pub.phase, pub.account.email, tx, publicNews()) ?: return
    val bg = when (b.tone) {
        PublicSignin.Tone.AMBER -> PS_AMBER_BG
        PublicSignin.Tone.GREEN -> PS_GREEN_BG
        PublicSignin.Tone.GREY -> PS_CARD
    }
    val dot = when (b.tone) {
        PublicSignin.Tone.AMBER -> if (b.button != null) PS_MUTED else PS_AMBER
        PublicSignin.Tone.GREEN -> PS_GREEN
        PublicSignin.Tone.GREY -> PS_MUTED
    }
    val target: PublicSigninState.Screen? = when (pub.phase) {
        PublicSignin.Phase.PENDING -> PublicSigninState.Screen.WAITING
        PublicSignin.Phase.CLOSED -> PublicSigninState.Screen.CLOSED
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp)).background(bg)
            .then(if (target != null) Modifier.clickable(role = Role.Button) { pub.open(target) } else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(b.title, color = PS_TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Text(b.sub, color = PS_SECOND, fontSize = 11.sp)
            pub.line(tx)?.let { Text(it, color = PS_AMBER, fontSize = 11.sp) }
            // the answer to "Bring back my rooms", for as long as it takes to read
            RoomsBack.said?.let { words ->
                LaunchedEffect(words) { delay(SAID_MS); if (RoomsBack.said === words) RoomsBack.said = null }
                Text(words(tx), color = PS_TEXT, fontSize = 11.sp)
            }
        }
        // AN APPROVED ACCOUNT WHOSE GOOGLE SIGN-IN NO LONGER HOLDS (PublicToken; S5's 401 that one fresh token did not
        // cure, or a silent ask that gave nothing): its rooms wait, and the one way on is this pill -- a tap asks Google
        // again, with its own sheet if it must, and the rooms go out by themselves once a token is held.
        val again = pub.phase == PublicSignin.Phase.APPROVED && PublicToken.signInAgain
        (if (again) tx.signin_banner_sign_again else b.button)?.let { label ->
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(PS_AMBER)
                    .clickable(enabled = !pub.busy, role = Role.Button) { scope.launch { if (again) pub.check() else pub.ask() } }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (pub.busy) tx.signin_checking else label, color = PS_BG, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private const val SAID_MS = 12_000L

/** A room that is filed under no client (DESIGN-public-signin.md section 26), said on the list of clients with the one way on: naming it. */
@Composable
fun NoClientBanner(onName: () -> Unit) {
    val tx = LocalTx.current
    AskBanner(tx.signin_banner_no_client, tx.signin_banner_name_client, onName)
}

/** Rooms MCFT has that are not on this phone, offered after an update and not brought by themselves (RoomsBack.offer): the tap brings them, "Not now" puts the line away for good. */
@Composable
fun RoomsOfferBanner() {
    val tx = LocalTx.current
    val context = LocalContext.current
    val n by produceState(0, RoomsBack.tick, PublicRooms.tick) { value = withContext(Dispatchers.IO) { RoomsBack.offer(context) } }
    if (n > 0) AskBanner(tx.signin_banner_rooms_x(n), tx.signin_banner_bring_back, { RoomsBack.start(context, asked = true) }) { RoomsBack.notNow(context) }
}

/** One amber line with the one thing to tap, and "Not now" where [onNot] can put it away. */
@Composable
private fun AskBanner(text: String, button: String, onButton: () -> Unit, onNot: (() -> Unit)? = null) {
    val tx = LocalTx.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp)).background(PS_AMBER_BG)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(PS_AMBER))
        Spacer(Modifier.width(10.dp))
        Text(text, Modifier.weight(1f), color = PS_TEXT, fontSize = 11.5.sp)
        if (onNot != null) Text(tx.export_not_now, Modifier.clip(RoundedCornerShape(15.dp)).clickable(role = Role.Button, onClick = onNot).padding(horizontal = 8.dp, vertical = 8.dp), color = PS_SECOND, fontSize = 11.5.sp)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(PS_AMBER)
                .clickable(role = Role.Button, onClick = onButton).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(button, color = PS_BG, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** The update lines already put away since the app started: each is said once per start, the drawer keeps it after. */
private var updatePutAway by mutableStateOf(emptySet<PlayUpdatePrompt.State>())

/**
 * Google Play's in-app update, said in one slim line under the sign-in banner (DESIGN-public-signin.md section 25):
 * "Update available" with an Update pill, which starts Play's own flexible flow; the download while it runs, with
 * nothing to tap; "Update downloaded" with "Restart to update". It never stands in the way: "Not now" puts that
 * line away until the app is started again, and so does the Update pill once Play's flow has really started -- a
 * tap that started nothing leaves the line, saying what Play's fresh answer says. The drawer's update line stays
 * for later.
 *
 * MainActivity draws it ONLY on the list of clients -- Amit, 2026-09-21: "update app is not a client / project
 * thing. dont show these kind of banner at places where its not relevant." Which line, in which words and whether
 * it is still due is :pano's (PlayUpdatePrompt); what Play says is PlayUpdate's, which in the staff build is a stub
 * that never has anything to say.
 */
@Composable
fun PlayUpdateBanner() {
    val tx = LocalTx.current
    val s = PlayUpdate.state
    if (!PlayUpdatePrompt.banner(s, updatePutAway)) return
    val w = PlayUpdatePrompt.words(s, tx) ?: return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp)).background(PS_CARD)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(PS_AMBER))
        Spacer(Modifier.width(10.dp))
        Text(w.title, Modifier.weight(1f), color = PS_TEXT, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        val button = w.button
        if (button != null) {
            Text(
                tx.export_not_now,
                Modifier.clip(RoundedCornerShape(15.dp)).clickable(role = Role.Button) { updatePutAway = updatePutAway + s }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                color = PS_SECOND, fontSize = 11.5.sp,
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(PS_AMBER)
                    .clickable(role = Role.Button) {
                        // The Update line is put away only once Play's flow has started; the Restart one restarts the app.
                        PlayUpdate.act(onStarted = { updatePutAway = updatePutAway + PlayUpdatePrompt.State.AVAILABLE })
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(button, color = PS_BG, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A full dark page: centred, scrolls when the text or the phone's font is large; the STAGE ribbon sits over it. */
@Composable
private fun PsPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(PS_BG)) {
        Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
        StageRibbon()
    }
}

/** P6's yellow ribbon across the top-right corner: only in the stage copy, so no one mistakes it for the public app. */
@Composable
private fun BoxScope.StageRibbon() {
    if (BuildConfig.APP_ENV != "stage") return
    val tx = LocalTx.current
    Box(
        Modifier.align(Alignment.TopEnd).offset(x = 34.dp, y = 34.dp).width(130.dp).rotate(40f)
            .background(PS_AMBER).padding(vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(tx.signin_stage, color = PS_BG, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** The 72 dp logo tile: a letter or a mark in a ring of the page's colour. */
@Composable
private fun PsTile(glyph: String, ring: Color) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.size(72.dp).clip(shape).background(PS_TILE).border(2.dp, ring, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = ring, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PsTitle(text: String) {
    Text(text, color = PS_TEXT, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

@Composable
private fun PsBody(text: String) {
    Spacer(Modifier.height(8.dp))
    Text(text, color = PS_SECOND, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
}

@Composable
private fun PsNote(text: String, color: Color) {
    Spacer(Modifier.height(16.dp))
    Text(text, color = color, fontSize = 11.5.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
}

/** A web page by its name, opened in the phone's browser; nothing happens on a phone that has none. */
@Composable
private fun PsLink(label: String, address: String) {
    val browser = LocalUriHandler.current
    Text(label, Modifier.clickable(role = Role.Button) { runCatching { browser.openUri(address) } }.padding(vertical = 12.dp),
        color = PS_TEXT, fontSize = 13.sp, textDecoration = TextDecoration.Underline)
}

/** The 46 dp pill: filled ([fill]) or outlined (null); a dimmed label when it cannot be tapped. */
@Composable
private fun PsButton(label: String, fill: Color?, ink: Color, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(23.dp)
    Box(
        Modifier.fillMaxWidth().height(46.dp).clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier.border(1.5.dp, PS_OUTLINE, shape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) ink else PS_MUTED, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** P3's card: a label and its value on each row; the last row is the status, bold amber. */
@Composable
private fun PsCard(rows: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PS_CARD).padding(12.dp)) {
        rows.forEachIndexed { i, row ->
            val last = i == rows.lastIndex
            Row(
                Modifier.fillMaxWidth().height(34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.first, color = PS_MUTED, fontSize = 12.5.sp)
                Text(
                    row.second, color = if (last) PS_AMBER else PS_TEXT, fontSize = 12.5.sp,
                    fontWeight = if (last) FontWeight.Bold else FontWeight.Normal,
                )
            }
            if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(PS_DIVIDER))
        }
    }
}

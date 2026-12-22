package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.PlayUpdatePrompt.State
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Google Play's in-app update in the public copies (DESIGN-public-signin.md §25): what the phone
 * says for what Play reports, and that it says it once. The wiring -- which builds carry the
 * library, where the banner may stand, what CI does with the stage copy -- is pinned in
 * PublicSigninTest.
 */
class PlayUpdatePromptTest {
    private val tx = Tx.EN

    @Test fun `a finished download outranks a running one, which outranks an offer`() {
        assertEquals(State.NONE, PlayUpdatePrompt.state(offered = false, downloading = false, downloaded = false))
        assertEquals(State.AVAILABLE, PlayUpdatePrompt.state(offered = true, downloading = false, downloaded = false))
        assertEquals(State.DOWNLOADING, PlayUpdatePrompt.state(offered = true, downloading = true, downloaded = false))
        assertEquals(State.DOWNLOADING, PlayUpdatePrompt.state(offered = false, downloading = true, downloaded = false))
        assertEquals(State.DOWNLOADED, PlayUpdatePrompt.state(offered = true, downloading = true, downloaded = true))
        assertEquals(State.DOWNLOADED, PlayUpdatePrompt.state(offered = true, downloading = false, downloaded = true),
            "a finished download outranks an offer: Play may still call the build available while it waits for the restart")
        assertEquals(State.DOWNLOADED, PlayUpdatePrompt.state(offered = false, downloading = false, downloaded = true))
    }

    @Test fun `the banner offers one tap for an update, none while it downloads, and the restart once it is on the phone`() {
        assertNull(PlayUpdatePrompt.words(State.NONE, tx), "nothing from Play is nothing on screen")
        val offer = PlayUpdatePrompt.words(State.AVAILABLE, tx)!!
        assertEquals("Update available" to "Update", offer.title to offer.button)
        val running = PlayUpdatePrompt.words(State.DOWNLOADING, tx)!!
        assertEquals("Downloading update…", running.title)
        assertNull(running.button, "a running download has nothing to tap")
        val done = PlayUpdatePrompt.words(State.DOWNLOADED, tx)!!
        assertEquals("Update downloaded" to "Restart to update", done.title to done.button)
    }

    @Test fun `the drawer line carries the state's own words and no line when there is nothing`() {
        assertNull(PlayUpdatePrompt.drawerLabel(State.NONE, tx))
        assertEquals("Update available", PlayUpdatePrompt.drawerLabel(State.AVAILABLE, tx), "the drawer line the staff build has, reused")
        assertEquals("Downloading update…", PlayUpdatePrompt.drawerLabel(State.DOWNLOADING, tx))
        assertEquals("Restart to update", PlayUpdatePrompt.drawerLabel(State.DOWNLOADED, tx), "the line says what a tap on it does")
        for (s in State.values()) {
            assertEquals(PlayUpdatePrompt.words(s, tx) == null, PlayUpdatePrompt.drawerLabel(s, tx) == null, "$s: the banner and the drawer agree on whether there is anything to say")
        }
    }

    @Test fun `a banner is said once per app start, each state on its own`() {
        assertFalse(PlayUpdatePrompt.banner(State.NONE, emptySet()), "no banner without an update")
        assertTrue(PlayUpdatePrompt.banner(State.AVAILABLE, emptySet()))
        assertFalse(PlayUpdatePrompt.banner(State.AVAILABLE, setOf(State.AVAILABLE)), "put away, by Not now or by an Update tap that started Play's flow: not again in this start")
        assertTrue(PlayUpdatePrompt.banner(State.DOWNLOADING, setOf(State.AVAILABLE)), "the download they started still shows")
        assertTrue(PlayUpdatePrompt.banner(State.DOWNLOADED, setOf(State.AVAILABLE)), "and the restart is still offered once")
        assertFalse(PlayUpdatePrompt.banner(State.DOWNLOADED, setOf(State.AVAILABLE, State.DOWNLOADED)))
    }
}

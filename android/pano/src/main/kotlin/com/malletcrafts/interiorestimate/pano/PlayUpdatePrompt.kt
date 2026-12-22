package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * Google Play's in-app update in the two public copies, stage and prod (the Play in-app update slice,
 * 22 Dec 2026; android/docs/port63/DESIGN-public-signin.md §25). Amit: the stage APK given to a tester
 * is "cumbersome to update from zip install when i update something in stage. how it can be done
 * withing app itself so that user need not to download and install apk. i want it for the playstore
 * internal path as well."
 *
 * The phone side (app/src/google/.../PlayUpdate.kt) asks Play and starts Play's own flexible update;
 * the staff build compiles a stub in its place and keeps its own updater. The pure decisions live
 * here, out of the UI, so they are tested: what there is to say, in which words, and that a banner
 * is said once per app start.
 */
object PlayUpdatePrompt {
    /** What Play has for this copy, as far as the phone knows. */
    enum class State { NONE, AVAILABLE, DOWNLOADING, DOWNLOADED }

    /**
     * One state out of what Play reports. A download that is finished outranks one that runs, which
     * outranks an offer: once the update is on the phone the only thing left to say is "restart".
     */
    fun state(offered: Boolean, downloading: Boolean, downloaded: Boolean): State = when {
        downloaded -> State.DOWNLOADED
        downloading -> State.DOWNLOADING
        offered -> State.AVAILABLE
        else -> State.NONE
    }

    /** The banner's line and its one pill; [button] null = nothing to tap (the download is running). */
    class Words(val title: String, val button: String?)

    fun words(s: State, tx: Tx): Words? = when (s) {
        State.NONE -> null
        State.AVAILABLE -> Words(tx.app_update_available, tx.app_update_now)
        State.DOWNLOADING -> Words(tx.app_update_downloading, null)
        State.DOWNLOADED -> Words(tx.app_update_downloaded, tx.app_update_restart)
    }

    /**
     * The drawer line of a public copy, in the place of the staff build's "Update available" with
     * its version. Play gives no version name to show, and the drawer cuts a label whose small word
     * beside it is long, so the line carries the state's own words and no small word: a tap on it
     * does what it says. Null = no line.
     */
    fun drawerLabel(s: State, tx: Tx): String? = when (s) {
        State.NONE -> null
        State.AVAILABLE -> tx.app_update_available
        State.DOWNLOADING -> tx.app_update_downloading
        State.DOWNLOADED -> tx.app_update_restart
    }

    /**
     * Never more than once per app start: a state's banner is not shown again once it was put away
     * -- by "Not now", or, for the offer, by an Update tap that did start Play's flow ([putAway]
     * lives as long as the process). The drawer line stays, so nothing is lost.
     */
    fun banner(s: State, putAway: Set<State>): Boolean = s != State.NONE && s !in putAway
}

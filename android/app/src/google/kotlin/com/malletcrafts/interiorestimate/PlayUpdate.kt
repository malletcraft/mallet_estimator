package com.malletcrafts.interiorestimate

import android.app.Activity
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.malletcrafts.interiorestimate.pano.PlayUpdatePrompt
import java.lang.ref.WeakReference

/**
 * Google Play's in-app update, the REAL one. It is compiled only into the public copies
 * (`-PappEnv=stage|prod`, which also bring the library imported above); every other build compiles
 * src/nogoogle/.../PlayUpdate.kt, a stub with the same three members that never has anything to say,
 * and keeps its own updater (:selfupdate). Nothing outside this directory may import
 * `com.google.android.play` (PublicSigninTest pins it). docs/port63/DESIGN-public-signin.md §25.
 *
 * Play answers only for a copy that Play itself installed. On a copy put on the phone from a file,
 * or on a phone without Play, the question fails: that is one log line with the failure's type and
 * nothing on the screen. Nothing here blocks the app or downloads by itself -- Play's FLEXIBLE flow
 * starts on the person's tap and asks them again in Play's own sheet.
 *
 * What to say, and in which words, is decided in :pano (PlayUpdatePrompt); this file holds no text.
 */
object PlayUpdate {

    private const val TAG = "PlayUpdate"

    /** The code Play's sheet answers under. Nobody reads that answer: the listener below tells all. */
    private const val REQUEST = 5310

    /** What there is to say: read by the banner and by the drawer line, written on the main thread only. */
    var state by mutableStateOf(PlayUpdatePrompt.State.NONE)
        private set

    private var manager: AppUpdateManager? = null
    private var activity: WeakReference<Activity>? = null

    /** Play's last answer: a newer build is there and may be taken the flexible way. */
    private var offered = false

    /** Registered once, for as long as the process lives: the download's progress arrives here. */
    private val listener = InstallStateUpdatedListener { s -> took(s.installStatus()) }

    /** The app came on screen (MainActivity.onStart of a public copy): ask Play, quietly. */
    fun check(a: Activity) {
        activity = WeakReference(a)
        runCatching {
            val m = manager ?: AppUpdateManagerFactory.create(a.applicationContext).also {
                it.registerListener(listener)
                manager = it
            }
            m.appUpdateInfo
                .addOnSuccessListener { info ->
                    offered = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    took(info.installStatus())
                }
                .addOnFailureListener { e ->
                    // A sideloaded copy, or no Play on the phone. The type only, never the message.
                    Log.i(TAG, "no update from Play: " + e.javaClass.simpleName) // text:value log line
                }
        }
    }

    private fun took(status: Int) {
        // Play's own screen is up while it installs: keep what is shown until the app restarts.
        if (status == InstallStatus.INSTALLING) return
        // Installed: that offer is used up, whatever the last answer said.
        if (status == InstallStatus.INSTALLED) offered = false
        state = PlayUpdatePrompt.state(
            offered = offered,
            downloading = status == InstallStatus.PENDING || status == InstallStatus.DOWNLOADING,
            downloaded = status == InstallStatus.DOWNLOADED,
        )
    }

    /**
     * The one tap, from the banner or the drawer line. An offer starts Play's flexible flow -- with a
     * fresh answer from Play, because one answer starts a flow only once; a finished download restarts
     * the app into the update; a running download has nothing to do.
     */
    @Suppress("DEPRECATION") // the oldest startUpdateFlowForResult: it needs no launcher registered in the Activity
    fun act() {
        val m = manager ?: return
        when (state) {
            PlayUpdatePrompt.State.AVAILABLE -> runCatching {
                m.appUpdateInfo.addOnSuccessListener { info ->
                    val a = activity?.get()
                    if (a != null && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    ) {
                        runCatching { m.startUpdateFlowForResult(info, AppUpdateType.FLEXIBLE, a, REQUEST) }
                    }
                }
            }
            PlayUpdatePrompt.State.DOWNLOADED -> runCatching { m.completeUpdate() }
            else -> Unit
        }
    }
}

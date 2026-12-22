package com.malletcrafts.interiorestimate

import android.app.Activity
import com.malletcrafts.interiorestimate.pano.PlayUpdatePrompt

/**
 * The STUB of Google Play's in-app update, compiled into every build that is not a public copy (the
 * staff build: the sideload APK and its own updater): the same three members as
 * src/google/.../PlayUpdate.kt, with no Play library behind them and never anything to say. Nothing
 * asks it there, because the check and the banner are behind `BuildConfig.PUBLIC_SIGNIN`, which is
 * false in those builds; it exists so the code that does call it compiles in both.
 * docs/port63/DESIGN-public-signin.md §25.
 */
object PlayUpdate {

    val state: PlayUpdatePrompt.State get() = PlayUpdatePrompt.State.NONE

    @Suppress("UNUSED_PARAMETER")
    fun check(a: Activity) {
    }

    @Suppress("UNUSED_PARAMETER")
    fun act(onStarted: () -> Unit = {}) {
    }
}

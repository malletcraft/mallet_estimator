package com.malletcrafts.interiorestimate

import android.content.Context
import com.malletcrafts.interiorestimate.pano.PublicSignin

/**
 * The STUB of Sign in with Google, compiled into every build that is not a public copy (today's Play build and
 * the sideload APK): the same two functions as src/google/.../GoogleIdentity.kt, with none of the Google
 * libraries behind them. Nothing calls it there, because every sign-in screen is behind `BuildConfig.PUBLIC_SIGNIN`,
 * which is false in those builds; it exists so the code that does call it compiles in both.
 * docs/port63/DESIGN-public-signin.md choice 8.
 */
object GoogleIdentity {

    @Suppress("UNUSED_PARAMETER")
    suspend fun idToken(context: Context, serverClientId: String, silent: Boolean): GoogleResult =
        GoogleResult.None(PublicSignin.NoAccount.UNAVAILABLE)

    @Suppress("UNUSED_PARAMETER")
    suspend fun forget(context: Context) {
    }
}

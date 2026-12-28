package com.malletcrafts.interiorestimate

import android.app.Application
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import com.malletcrafts.interiorestimate.pano.MarkColours

class SitePhotosApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The Insta360 SDKs demand Application-time init. A stub-less build
        // resolves no port and this is a no-op, and a public copy starts them
        // only with the person's yes (DESIGN-public-signin.md section 28).
        CameraCapability.start(this)
        // A PUBLIC COPY'S SESSION WITH S5 (DESIGN-public-signin.md section 26), read before any screen or background
        // job asks for it; the staff build has none and reads nothing.
        if (BuildConfig.PUBLIC_SIGNIN) PublicSession.load(this)
        // ... and its rooms, listed by their client from the first start of the build that does so (section 27) -- by the tree
        // a public copy lists, so a staff sign-in that an earlier staff build left is forgotten here already, and not first by a screen
        if (BuildConfig.PUBLIC_SIGNIN) runCatching { RoomsBack.split(this) }
        // THE COLOURS CHOSEN FOR MARK TYPES ON THIS PHONE (the Colour button,
        // 13 Dec 2026): read once, before any screen or saved picture asks a
        // type's colour, into a map the screens OBSERVE -- so a choice repaints
        // at once. They are kept beside the mm / in switch, in the phone's
        // `capture` preferences. A stored text that cannot be read is nothing
        // chosen (MarkColours.read), and so is a value that is not a text.
        val kept = runCatching { getSharedPreferences("capture", Context.MODE_PRIVATE).getString(MarkColours.PREF_KEY, null) }.getOrNull()
        MarkColours.chosen = mutableStateMapOf<String, Int>().apply { putAll(MarkColours.read(kept)) }
    }
}

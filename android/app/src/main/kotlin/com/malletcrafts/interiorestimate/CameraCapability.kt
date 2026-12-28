package com.malletcrafts.interiorestimate

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.malletcrafts.interiorestimate.pano.CameraConsent
import com.malletcrafts.interiorestimate.pano.CameraPort

/**
 * Discovery seam for the optional :camera module (Insta360 X3 direct
 * connection). The implementation class is looked up by NAME, never
 * imported, so every :app build compiles whether or not the camera module
 * (and the proprietary SDK it wraps) is present. The typed surface the app
 * actually talks to is CameraPort, which lives in :pano and is always on
 * the classpath. Gallery-pick remains the capture path whenever the probe
 * comes back empty.
 *
 * A PUBLIC COPY ASKS FIRST (DESIGN-public-signin.md section 28): the SDK's
 * licence wants the person's yes before it is initialised. This is the one
 * place the SDK is reached from and the one that starts it, so the wait is
 * here: until the yes [port] is null and the bridge, the only class that
 * names the SDK, is not initialised -- the app is then what a build without
 * the SDK is. The staff build asks nothing and starts it with the app.
 */
object CameraCapability {

    private const val BRIDGE = "com.malletcrafts.interiorestimate.camera.X3Bridge"
    /** The public copy's own file, which no backup and no device transfer carries: a new phone asks anew. */
    private const val PREFS = "public_signin" // text:value a prefs file name, never shown
    private const val KEY = "camera_sdk" // text:value a stored key, never shown

    private val bridge: CameraPort? by lazy {
        runCatching {
            Class.forName(BRIDGE).getDeclaredField("INSTANCE").get(null) as? CameraPort
        }.getOrNull()
    }

    /** What the person answered on this phone: yes, no, or nothing yet. A public copy's alone. */
    private var answered: Boolean? = null

    /** The camera, where this build carries one and it may run. */
    val port: CameraPort? get() = if (CameraConsent.mayRun(BuildConfig.PUBLIC_SIGNIN, answered)) bridge else null

    /** Whether the SDK waits for a yes: the Capture 360 sheet then has the line that asks again. */
    val waits: Boolean get() = !CameraConsent.mayRun(BuildConfig.PUBLIC_SIGNIN, answered)

    /** Whether this build has the camera module in it. Looked up by name and NOT initialised, so nothing of the SDK runs. */
    val carried: Boolean by lazy { runCatching { Class.forName(BRIDGE, false, javaClass.classLoader) }.isSuccess }

    /** The question stands over the app (CameraConsentPage). */
    var asking by mutableStateOf(false)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** As the app's process starts, which is where the SDK wants to be initialised: with the person's yes, or in a staff build. */
    fun start(app: Application) {
        if (BuildConfig.PUBLIC_SIGNIN) {
            val kept = prefs(app)
            answered = if (kept.contains(KEY)) kept.getBoolean(KEY, false) else null
            asking = CameraConsent.asks(BuildConfig.PUBLIC_SIGNIN, answered)
        }
        port?.init(app)
    }

    /** The person's answer to the question that is up, kept. A [yes] starts the SDK now, and from then on with the app. */
    fun answer(context: Context, yes: Boolean) {
        if (!asking) return // a second tap, on a page that is on its way out
        prefs(context).edit().putBoolean(KEY, yes).apply()
        answered = yes
        asking = false
        port?.init(context.applicationContext)
    }

    /** The question again, after a no. */
    fun ask() {
        if (waits) asking = true
    }

    /** True when this build carries a ready camera bridge. */
    fun available(): Boolean = port?.ready == true
}

plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// THE PUBLIC COPY (S2, 19 Dec 2026; design: docs/port63/DESIGN-public-signin.md §1).
// `-PappEnv=stage` or `-PappEnv=prod` makes the copy that carries Google sign-in; with NO
// property the build is exactly what it was -- same application id, same label, stage
// WEB_URL, no sign-in screens, none of the Google libraries. A property and not a product
// flavor, on purpose: a flavor renames every variant and output path
// (apk/release/app-release.apk, bundle/release/app-release.aab) that the workflow's publish
// steps read, and would change the build that goes to Play today. CI builds the prod copy as
// the Play bundle of the apk job, and the stage copy in a job of its own (a debug APK, and a
// signed bundle that main sends to the stage copy's own Play listing once that is switched
// on -- DESIGN-public-signin.md §25).
val appEnv: String? = providers.gradleProperty("appEnv").orNull
check(appEnv == null || appEnv == "stage" || appEnv == "prod") {
    "appEnv must be stage or prod, not '$appEnv'"
}
val publicCopy = appEnv != null
// The WEB OAuth client id of the Google Cloud project: S5 checks it as the token's audience.
// An id is not a secret but it is not committed either -- it comes from the environment and
// is empty by default, which makes the app say "not set up in this build yet".
val googleWebClientId: String = if (!publicCopy) "" else
    providers.gradleProperty("GOOGLE_WEB_CLIENT_ID").orNull ?: System.getenv("GOOGLE_WEB_CLIENT_ID") ?: ""
check(Regex("[A-Za-z0-9._-]*").matches(googleWebClientId)) {
    "GOOGLE_WEB_CLIENT_ID may hold only letters, digits, dot, dash and underscore"
}

android {
    namespace = "com.malletcrafts.interiorestimate"
    // 36 (Android 16): Play refuses NEW apps targeting below 36 since
    // 31 Aug 2026, and the Play Console listing for this app is created
    // after that date. AGP 8.7.3 predates official 36 support, so
    // gradle.properties carries android.suppressUnsupportedCompileSdk.
    compileSdk = 36

    defaultConfig {
        // The stage copy is a second app beside today's: its own id, so Play, the phone and
        // Google's sign-in client all see it as a different app. namespace (R, BuildConfig)
        // stays put.
        applicationId = if (appEnv == "stage") "com.malletcrafts.interiorestimate.stage"
            else "com.malletcrafts.interiorestimate"
        // 29 = Android 10: MediaStore RELATIVE_PATH exists, and app-owned
        // inserts into Pictures/ need no storage permission at all. A site
        // phone bought for this job will not be older.
        minSdk = 29
        // Play's new-app floor (see compileSdk above). Runtime behaviour
        // changes gated on targetSdk 36 apply only on Android 16 handsets;
        // the site fleet (Mi A3 = Android 10) is untouched.
        targetSdk = 36
        // Play refuses any upload whose versionCode is not strictly higher
        // than the last, and hands-off publishing means nobody is around to
        // bump a number. CI supplies both from the workflow run number, which
        // only ever grows; the fallbacks keep local builds compiling.
        versionCode = (System.getenv("MCFT_VERSION_CODE") ?: "4").toInt()
        versionName = System.getenv("MCFT_VERSION_NAME") ?: "0.3.0-local"

        // arm64 only. The Insta360 SDK ships native stitching libraries for
        // every ABI and the all-ABI camera APK weighed 382 MB (proven at the
        // managed-Play uploader, 2026-08-19, 'APK of size 382715581 is too
        // large'). Insta360 themselves deprecate 32-bit; every site phone is
        // arm64. The stub build carries almost no native code, so this
        // costs it nothing.
        ndk { abiFilters += listOf("arm64-v8a") }

        // ENGLISH-ONLY LIBRARY STRINGS, by decision (design-marathi §2.5, 27 Oct 2026). The
        // app's own words come from the generated Tx table in :pano, chosen by the भाषा ·
        // Language row alone; Compose and material3 bring their own translated strings (the
        // drawer, sheet and drag-handle content descriptions) that would follow the phone's
        // SYSTEM language instead -- a second answer to "which language". Keeping only "en"
        // makes them always English, and drops the libraries' unused translations from the
        // APK and the .aab. The app has no values-* of its own, so nothing of ours moves.
        resourceConfigurations += listOf("en")

        // The web half of MCFT Interior Estimate (S5). This APK IS stage, so it
        // talks to stage: survey prep's as-is upload goes here. One constant,
        // so nothing else in the app spells the host. Only the prod copy
        // (-PappEnv=prod) points anywhere else, and stage never does.
        buildConfigField("String", "WEB_URL",
            if (appEnv == "prod") "\"https://estimate.woodugift.com\""
            else "\"https://stage.estimate.woodugift.com\"")

        // The public copy: which one it is, whether the sign-in screens exist at all,
        // and the Google client id (empty = "not set up in this build yet").
        buildConfigField("String", "APP_ENV", "\"${appEnv ?: ""}\"")
        buildConfigField("boolean", "PUBLIC_SIGNIN", if (publicCopy) "true" else "false")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        // The launcher label. The default build keeps the name it has today.
        manifestPlaceholders["appLabel"] = when (appEnv) {
            "stage" -> "Mallet Estimator (Stage)"
            "prod" -> "Mallet Estimator"
            else -> "MCFT Interior Estimate"
        }

        // The in-app OTA installer exists only in sideload builds; the Play
        // bundle ships without it (Play itself is the updater there, and
        // Play refuses apps carrying REQUEST_INSTALL_PACKAGES — see the
        // :selfupdate module).
        buildConfigField("boolean", "SELF_UPDATE",
            if (providers.gradleProperty("withSelfUpdate").isPresent) "true" else "false")
    }

    signingConfigs {
        getByName("debug") {
            // A COMMITTED keystore, deliberately. Debug keystores are not
            // secrets (storepass "android" is the platform convention); what
            // matters is that every dev build carries the SAME signature, so
            // a new APK installs OVER the old one instead of demanding an
            // uninstall that would wipe the offline queue. This key never
            // touches Play.
            storeFile = file("../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            // The Play upload key. It exists ONLY as GitHub secrets
            // (ANDROID_KEYSTORE_B64 / ANDROID_KEYSTORE_PASSWORD) — never in
            // this public repo. Without the secret, release still compiles
            // using the dev key so local builds work; CI refuses to PUBLISH
            // such a build from main, because a signature that flip-flops
            // between keys strands every installed device.
            val ks = System.getenv("MCFT_RELEASE_KEYSTORE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("MCFT_RELEASE_KEYSTORE_PASSWORD")
                keyAlias = "mcft-upload"
                keyPassword = System.getenv("MCFT_RELEASE_KEYSTORE_PASSWORD")
            } else {
                storeFile = file("../debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures { compose = true; buildConfig = true }

    // Sign in with Google lives in ONE file that exists twice: the real one (Credential
    // Manager) for the public copies, a stub that answers "unavailable" for every other
    // build. Play's in-app update (PlayUpdate.kt) is a second such pair. Only one of the two
    // directories is compiled, so the staff build carries none of the Google libraries
    // below and none of their manifest merges.
    sourceSets {
        getByName("main") {
            java.srcDir(if (publicCopy) "src/google/kotlin" else "src/nogoogle/kotlin")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":pano"))
    // The X3 bridge rides along only when the build asks for it (and the
    // proprietary SDK AAR is parked in android/camera/libs/ — see
    // android/camera/README.md). The app discovers it by reflection
    // (CameraCapability), so this block absent changes nothing at compile.
    if (providers.gradleProperty("withCamera").isPresent) {
        implementation(project(":camera"))
    }
    if (providers.gradleProperty("withSelfUpdate").isPresent) {
        implementation(project(":selfupdate"))
    }
    // Sign in with Google (Credential Manager) and Google Play's in-app update, public copies
    // only -- see sourceSets above. The staff build keeps its own updater (:selfupdate).
    if (publicCopy) {
        implementation("androidx.credentials:credentials:1.3.0")
        implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
        implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
        implementation("com.google.android.play:app-update:2.1.0")
    }

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    // Explicit rather than relied on transitively through material3: a
    // navigation drawer and a breadcrumb rail are made of icons, and an
    // icon dependency that arrives by accident disappears by accident.
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Declared here as well as in :pano, not inherited from it. :pano keeps
    // it on `implementation`, so it is deliberately NOT on this module's
    // compile classpath — and StampScan reads QRs off the gallery here, in
    // the half that needs Android. Same coordinate, same version, stated
    // twice so neither module's dependency is an accident of the other's.
    implementation("com.google.zxing:core:3.5.3")
}

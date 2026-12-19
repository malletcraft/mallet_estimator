package com.malletcrafts.interiorestimate

/**
 * WHICH APP THIS IS, as far as Android is told (port 63, the public copy, 19 Dec 2026;
 * android/docs/port63/DESIGN-public-signin.md §1 and §4).
 *
 * The stage copy is a second app beside the one on Play today -- its own application id -- so the one
 * thing that used to be spelled out as a literal, the FileProvider authority the manifest declares,
 * has to follow the id: the manifest says `${applicationId}.fileprovider`, and every
 * `FileProvider.getUriForFile` asks for the same string from here. A plain `val`, not a `const`: it
 * is built from the generated BuildConfig, which is a constant per build but not a compile-time one.
 * With no `-PappEnv` the id is the one it always was, so the authority is too.
 */
object AppIdentity {
    val FILE_AUTHORITY: String = BuildConfig.APPLICATION_ID + ".fileprovider" // text:value an Android provider authority, a wire value
}

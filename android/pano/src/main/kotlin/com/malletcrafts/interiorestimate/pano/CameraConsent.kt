package com.malletcrafts.interiorestimate.pano

/**
 * THE CAMERA MAKER'S SOFTWARE WAITS FOR THE PERSON'S YES IN A PUBLIC COPY (android/docs/port63/DESIGN-public-signin.md
 * section 28). Its licence wants the person pointed to the privacy policy and asked, on the first start, BEFORE that
 * software is initialised. The rule and the two addresses are here, where they are tested; who asks, keeps the answer
 * and starts the software is :app's CameraCapability.
 */
object CameraConsent {

    /**
     * Whether anything of that software may run, given what the person [answered] on this phone (null: nothing yet). In a
     * [publicCopy] after a yes and nothing else; the staff build is asked nothing and starts it with the app, as ever.
     */
    fun mayRun(publicCopy: Boolean, answered: Boolean?): Boolean = !publicCopy || answered == true

    /** Whether the question comes up as the app starts: in a public copy that has no answer yet, and not again after a no. */
    fun asks(publicCopy: Boolean, answered: Boolean?): Boolean = publicCopy && answered == null

    /** Mallet Crafts' own privacy policy, published from this repository's docs/privacy.html, and the camera maker's. */
    const val POLICY = "https://malletcraft.github.io/mallet_estimator/privacy.html" // text:value a web address
    const val MAKER_POLICY = "https://www.insta360.com/support/supportcourse?post_id=20166" // text:value a web address
}

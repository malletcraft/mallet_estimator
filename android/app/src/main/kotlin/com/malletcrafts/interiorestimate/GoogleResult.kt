package com.malletcrafts.interiorestimate

/**
 * What asking Google for the person's identity came back with (public sign-in, port 63, 19 Dec 2026;
 * docs/port63/DESIGN-public-signin.md choice 9). Kept out of the two `GoogleIdentity` files so the code that
 * uses it compiles the same with or without the Google libraries.
 *
 * [Token.idToken] is a Google ID token. It leaves the phone only as the `Authorization: Bearer` of one call to
 * S5 (PublicApi) and is never stored; [Token.email] is the account's address, which the sign-in screens show
 * masked.
 */
sealed class GoogleResult {
    class Token(val idToken: String, val email: String) : GoogleResult()
    /** The person closed the Google sheet: nothing is said to them. */
    object Cancelled : GoogleResult()
    /** No Google client id in this build, no Google account or service on this phone, or Google refused. */
    object Unavailable : GoogleResult()
}

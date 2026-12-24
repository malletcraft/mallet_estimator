package com.malletcrafts.interiorestimate

import com.malletcrafts.interiorestimate.pano.PublicSignin

/**
 * What asking Google for the person's identity came back with (public sign-in, port 63, 19 Dec 2026;
 * docs/port63/DESIGN-public-signin.md choice 9). Kept out of the two `GoogleIdentity` files so the code that
 * uses it compiles the same with or without the Google libraries.
 *
 * [Token.idToken] is a Google ID token. It leaves the phone only as the `Authorization: Bearer` of a call to
 * S5 (PublicApi) and is never stored; [Token.email] is the account's address, which the sign-in screens show
 * masked.
 */
sealed class GoogleResult {
    class Token(val idToken: String, val email: String) : GoogleResult()
    /** No account came back. [why] is said in one line, never nothing (PublicSignin.message; DESIGN-public-signin.md §26). */
    class None(val why: PublicSignin.NoAccount) : GoogleResult()
}

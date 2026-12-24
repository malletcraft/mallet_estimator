package com.malletcrafts.interiorestimate

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.malletcrafts.interiorestimate.pano.PublicSignin

/**
 * Sign in with Google, the REAL one: Credential Manager and Google's own sheet. It is compiled only into the
 * public copies (`-PappEnv=stage|prod`, which also bring the three libraries imported above); every other build
 * compiles src/nogoogle/.../GoogleIdentity.kt, a stub with the same two functions that always says it is unavailable.
 * Nothing outside this directory may import `androidx.credentials` or `com.google.android.libraries.identity`
 * (PublicSigninTest pins it). docs/port63/DESIGN-public-signin.md choices 8 and 9.
 *
 * [serverClientId] is the WEB OAuth client id of the Google Cloud project, the one S5 lists in its
 * `GOOGLE_CLIENT_ID`: it becomes the `aud` of the token S5 checks. It is not the Android client, which Google
 * finds by this app's package and signing key.
 */
object GoogleIdentity {

    private const val TAG = "GoogleIdentity"

    /**
     * A fresh Google ID token for the person. [silent] first tries the account this app was already allowed to
     * use, with no sheet at all (what "Send to MCFT" and "Check again" want, so an hour-old token is no trouble);
     * otherwise Google's sign-in sheet opens, which only a tap on a button may cause. [context] must be the
     * Activity (the sheet is drawn over it). A suspend call: the caller keeps it off a thread that must not wait.
     *
     * WHAT CAN BE TOLD APART when no account comes back: a phone with no Google account to offer, and Google refusing.
     * A sheet that closed is ONE answer whatever closed it -- the person's Back, a tap beside it, the phone itself, or
     * Google giving up on the account -- so it is one line, said for each of them.
     */
    suspend fun idToken(context: Context, serverClientId: String, silent: Boolean): GoogleResult {
        if (serverClientId.isBlank()) return GoogleResult.None(PublicSignin.NoAccount.UNAVAILABLE)
        val option: CredentialOption = if (silent) {
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(serverClientId)
                .build()
        } else {
            GetSignInWithGoogleOption.Builder(serverClientId).build()
        }
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(context).getCredential(context, request).credential
            if (credential !is CustomCredential) {
                GoogleResult.None(PublicSignin.NoAccount.UNAVAILABLE)
            } else {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleResult.Token(google.idToken, google.id)
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleResult.None(PublicSignin.NoAccount.CLOSED)
        } catch (e: NoCredentialException) {
            GoogleResult.None(PublicSignin.NoAccount.NONE)
        } catch (e: GetCredentialException) {
            // The type only, never the message: nothing that could carry an address or a token goes to the log.
            Log.w(TAG, "Google sign-in sheet gave " + e.javaClass.simpleName) // text:value log line
            GoogleResult.None(PublicSignin.NoAccount.UNAVAILABLE)
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Google answer could not be read") // text:value log line
            GoogleResult.None(PublicSignin.NoAccount.UNAVAILABLE)
        }
    }

    /** Tell Google this app no longer holds the person's sign-in (the next "Continue with Google" asks afresh). */
    suspend fun forget(context: Context) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.w(TAG, "Google sign-in state not cleared: " + e.javaClass.simpleName) // text:value log line
        }
    }
}

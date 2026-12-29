package com.example.snorty.wifi

import android.content.Context
import android.content.Intent
import com.example.snorty.BuildConfig
import com.example.snorty.model.AuthUserSummary
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

/**
 * Optional Google Sign-In helper for showing a signed-in Google account on-device.
 * No private API keys or client secrets are bundled in the app:
 *   - Supply an optional public GOOGLE_WEB_CLIENT_ID in local.properties if you register
 *     this app's package name (com.example.snorty) and signing SHA-1 in Google Cloud Console.
 *   - Without OAuth registration, use the offline Operator Profile and .snorty file backups.
 */
@Suppress("DEPRECATION")
class AccountSyncManager(private val context: Context) {

    private val client by lazy {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isNotEmpty()) {
            builder.requestIdToken(webClientId)
        }
        GoogleSignIn.getClient(context.applicationContext, builder.build())
    }

    fun isPlayServicesAvailable(): Boolean {
        return try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (_: Throwable) {
            false
        }
    }

    fun hasCustomClientId(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    fun getCurrentUser(): AuthUserSummary? {
        return try {
            GoogleSignIn.getLastSignedInAccount(context)?.toSummary()
        } catch (_: Throwable) {
            null
        }
    }

    fun buildSignInIntent(): Intent = client.signInIntent

    fun handleSignInResult(data: Intent?): Result<AuthUserSummary> {
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            if (account != null) {
                Result.success(account.toSummary())
            } else {
                Result.failure(IllegalStateException("Google Sign-In returned no account."))
            }
        } catch (e: ApiException) {
            Result.failure(IllegalStateException(explainStatusCode(e.statusCode), e))
        } catch (e: Throwable) {
            Result.failure(IllegalStateException(e.message ?: "Google Sign-In failed.", e))
        }
    }

    fun explainStatusCode(code: Int): String = when (code) {
        CommonStatusCodes.DEVELOPER_ERROR ->
            "Google Sign-In isn't registered for this build's SHA-1 fingerprint (Error 10). Set your local Operator Alias or export a .snorty backup instead."
        CommonStatusCodes.NETWORK_ERROR ->
            "Network unavailable — check your connection and try again."
        CommonStatusCodes.SIGN_IN_REQUIRED ->
            "Please select a Google account to sign in."
        12500 ->
            "Google Sign-In failed (12500). Confirm Google Play Services is updated and OAuth SHA-1 is registered."
        12501 ->
            "Google Sign-In cancelled."
        12502 ->
            "Sign-In is already in progress."
        else ->
            "Google Sign-In failed (code $code). You can still use offline Operator Alias and .snorty export."
    }

    fun signOut(onDone: () -> Unit) {
        try {
            client.signOut().addOnCompleteListener { onDone() }
        } catch (_: Throwable) {
            onDone()
        }
    }

    private fun GoogleSignInAccount.toSummary(): AuthUserSummary =
        AuthUserSummary(
            uid = id ?: email ?: "google-user",
            email = email,
            displayName = displayName
        )
}

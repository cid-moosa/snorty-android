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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

/**
 * Handles Google Sign-In exchanged into Firebase Authentication (when `google-services.json`
 * is present). Zero private API keys or client secrets are bundled in source code.
 */
@Suppress("DEPRECATION")
class AccountSyncManager(private val context: Context) {

    fun isFirebaseConfigured(): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveWebClientId(): String {
        val fromBuildConfig = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (fromBuildConfig.isNotEmpty()) return fromBuildConfig
        return try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId).trim() else ""
        } catch (_: Throwable) {
            ""
        }
    }

    private val client by lazy {
        val builder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
        val webClientId = resolveWebClientId()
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

    fun hasOAuthClientId(): Boolean = resolveWebClientId().isNotEmpty()

    fun getCurrentUser(): AuthUserSummary? {
        if (isFirebaseConfigured()) {
            try {
                FirebaseAuth.getInstance().currentUser?.let { return it.toSummary() }
            } catch (_: Throwable) {
            }
        }
        return try {
            GoogleSignIn.getLastSignedInAccount(context)?.toSummary()
        } catch (_: Throwable) {
            null
        }
    }

    fun buildSignInIntent(): Intent = client.signInIntent

    suspend fun handleSignInResult(data: Intent?): Result<AuthUserSummary> {
        return try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
                ?: return Result.failure(IllegalStateException("Google Sign-In returned no account."))

            if (isFirebaseConfigured()) {
                val idToken = account.idToken
                if (idToken.isNullOrBlank()) {
                    return Result.failure(
                        IllegalStateException(
                            "Firebase Google Sign-In needs a Web Client ID (default_web_client_id). Enable Google Sign-In in Firebase Console and re-download google-services.json."
                        )
                    )
                }
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = FirebaseAuth.getInstance().signInWithCredential(credential).await()
                val fbUser = authResult.user
                    ?: return Result.failure(IllegalStateException("Firebase returned an empty user."))
                Result.success(fbUser.toSummary())
            } else {
                Result.success(account.toSummary())
            }
        } catch (e: ApiException) {
            Result.failure(IllegalStateException(explainStatusCode(e.statusCode), e))
        } catch (e: Throwable) {
            Result.failure(IllegalStateException(e.message ?: "Google Sign-In failed.", e))
        }
    }

    fun explainStatusCode(code: Int): String = when (code) {
        CommonStatusCodes.DEVELOPER_ERROR ->
            "Google Sign-In isn't registered for this build's SHA-1 fingerprint (Error 10). Add google-services.json for io.github.cidmoosa.snorty and register SHA-1 in Firebase Console."
        CommonStatusCodes.NETWORK_ERROR ->
            "Network unavailable — check your connection and try again."
        CommonStatusCodes.SIGN_IN_REQUIRED ->
            "Please select a Google account to sign in."
        12500 ->
            "Google Sign-In failed (12500). Confirm Google Play Services is updated and Google Sign-In is enabled in Firebase."
        12501 ->
            "Google Sign-In cancelled."
        12502 ->
            "Sign-In is already in progress."
        else ->
            "Google Sign-In failed (code $code). You can still use offline Operator Alias and .snorty export."
    }

    fun signOut(onDone: () -> Unit) {
        if (isFirebaseConfigured()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (_: Throwable) {
            }
        }
        try {
            client.signOut().addOnCompleteListener { onDone() }
        } catch (_: Throwable) {
            onDone()
        }
    }

    private fun FirebaseUser.toSummary(): AuthUserSummary =
        AuthUserSummary(
            uid = uid,
            email = email,
            displayName = displayName
        )

    private fun GoogleSignInAccount.toSummary(): AuthUserSummary =
        AuthUserSummary(
            uid = id ?: email ?: "google-user",
            email = email,
            displayName = displayName
        )
}

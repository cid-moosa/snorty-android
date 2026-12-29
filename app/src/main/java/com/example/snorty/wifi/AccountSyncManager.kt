package com.example.snorty.wifi

import android.content.Context
import android.content.Intent
import com.example.snorty.model.AuthUserSummary
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

/**
 * Optional Google Sign-In integration for the Account Sync card in Vault and Settings.
 */
@Suppress("DEPRECATION")
class AccountSyncManager(private val context: Context) {

    private val client by lazy {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context.applicationContext, gso)
    }

    fun getCurrentUser(): AuthUserSummary? {
        return try {
            val account = GoogleSignIn.getLastSignedInAccount(context)
            account?.toSummary()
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
                Result.failure(IllegalStateException("Google Sign-In returned empty account."))
            }
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: Throwable) {
            Result.failure(e)
        }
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

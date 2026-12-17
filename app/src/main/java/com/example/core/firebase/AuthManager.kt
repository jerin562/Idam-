package com.example.core.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val BOOTSTRAPPED_ADMIN_EMAIL = "JerinThomas562@gmail.com"

data class AuthUser(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
    val emailVerified: Boolean
) {
    val isBootstrappedAdmin: Boolean
        get() = email == BOOTSTRAPPED_ADMIN_EMAIL && emailVerified
}

sealed interface SignInResult {
    data class Success(val user: AuthUser) : SignInResult
    data object Cancelled : SignInResult
    data class Error(val message: String) : SignInResult
}

object AuthManager {
    private const val TAG = "AuthManager"

    fun currentAuthUser(): AuthUser? = Firebase.auth.currentUser?.toAuthUser()

    fun observeAuthState(): Flow<AuthUser?> = callbackFlow {
        val auth = Firebase.auth
        trySend(auth.currentUser?.toAuthUser())
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUser())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun attemptAutoSignIn(context: Context): AuthUser? {
        Firebase.auth.currentUser?.let { return it.toAuthUser() }
        if (!isPlayServicesAvailable(context)) return null
        val clientId = resolveWebClientId(context) ?: return null
        val targetContext = context.findActivity() ?: context
        return try {
            val credentialManager = CredentialManager.create(targetContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val cred = credentialManager.getCredential(targetContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                result.user?.toAuthUser()
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): SignInResult {
        if (!isPlayServicesAvailable(activityContext)) {
            return SignInResult.Error(
                "Google Play Services is unavailable on this device. You can continue browsing as a guest."
            )
        }
        val clientId = resolveWebClientId(activityContext)
            ?: return SignInResult.Error(
                "Google Sign-In configuration missing: default_web_client_id not found"
            )
        val targetContext = activityContext.findActivity() ?: activityContext
        val credentialManager = CredentialManager.create(targetContext)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val cred = credentialManager.getCredential(targetContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                val user = authResult.user?.toAuthUser()
                    ?: return SignInResult.Error("Signed in, but user profile was unavailable.")
                SignInResult.Success(user)
            } else {
                SignInResult.Error("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            SignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            SignInResult.Error(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }

    suspend fun signOut(context: Context, onBeforeSignOut: suspend () -> Unit = {}) {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w(TAG, "Pre-signout cleanup warning: ${e.message}")
            }
            try {
                CredentialManager.create(context.findActivity() ?: context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
            }
        }
    }

    private fun isPlayServicesAvailable(context: Context): Boolean = try {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    } catch (_: Exception) {
        false
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun resolveWebClientId(context: Context): String? = try {
        context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: (email?.substringBefore("@") ?: "Traveler"),
        email = email,
        photoUrl = photoUrl?.toString(),
        emailVerified = isEmailVerified
    )
}

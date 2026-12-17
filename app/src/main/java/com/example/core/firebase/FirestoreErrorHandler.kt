package com.example.core.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String
): String {
    val auth = Firebase.auth
    val user = auth.currentUser
    val firestoreException = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    val payload = JSONObject().apply {
        put("error", firestoreException?.message ?: error.message ?: "Unknown Firestore error")
        put("code", firestoreException?.code?.name ?: "UNKNOWN")
        put("operationType", operationType.name)
        put("path", path)
        put("authInfo", JSONObject().apply {
            put("userId", user?.uid ?: "unauthenticated")
            put("email", user?.email ?: "")
            put("emailVerified", user?.isEmailVerified ?: false)
            put("provider", user?.providerData?.firstOrNull()?.providerId ?: "none")
        })
    }

    Log.e("FirestoreErrorHandler", payload.toString(), error)
    return when (firestoreException?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied while accessing $path. Please verify you are signed in with the right account."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud sync is currently offline. Your local Kerala guide remains available."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Please sign in with Google to sync or post to the IDAM community."
        else -> firestoreException?.localizedMessage ?: error.localizedMessage ?: "Something went wrong."
    }
}

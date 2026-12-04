package com.example.firebase

import android.app.Activity
import android.content.Context

class AuthHelper(private val context: Context? = null) {
    suspend fun signInWithGoogle(activity: Activity? = null): Result<Unit> = Result.failure(Exception("Offline mode"))
    suspend fun attemptAutoSignIn(activity: Activity? = null): Result<Unit> = Result.failure(Exception("Offline mode"))
    suspend fun signOut() {}
    fun isSignedIn(): Boolean = false
    fun getCurrentUserId(): String? = null
}

suspend fun attemptAutoSignIn(context: Context? = null, onComplete: ((Boolean) -> Unit)? = null) {
    onComplete?.invoke(false)
}

suspend fun signInWithGoogle(context: Context? = null, onSuccess: (() -> Unit)? = null, onError: ((String) -> Unit)? = null) {
    onError?.invoke("الوضع المحلي مفعل")
}

suspend fun signOutUser(context: Context? = null, onComplete: (() -> Unit)? = null) {
    onComplete?.invoke()
}

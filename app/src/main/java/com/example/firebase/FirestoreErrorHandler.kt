package com.example.firebase

object FirestoreErrorHandler {
    fun handleError(e: Throwable?): String = e?.localizedMessage ?: ""
    fun isPermissionDenied(e: Throwable?): Boolean = false
    fun isNetworkError(e: Throwable?): Boolean = false
    suspend fun <T> safeCall(block: suspend () -> T): Result<T> = runCatching { block() }
}

fun handleFirestoreError(e: Throwable?): String = e?.localizedMessage ?: ""

package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.room.CurriculumRoomRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SYNC_TAG = "CurriculumSyncManager"

data class CloudSyncSummary(
    val vocabSynced: Int = 0,
    val lessonsSynced: Int = 0,
    val booksSynced: Int = 0,
    val errorMessage: String? = null
)

/**
 * Offline-first curriculum synchronization manager.
 * Refreshes bundled local Room curriculum assets cleanly with zero Firebase dependency.
 */
class CurriculumSyncManager(
    @Suppress("UNUSED_PARAMETER") context: Context,
    private val roomRepo: CurriculumRoomRepository
) {
    suspend fun syncCloudCurriculumAndBooks(): CloudSyncSummary = withContext(Dispatchers.IO) {
        try {
            roomRepo.ensureBundledAssetsImported()
            CloudSyncSummary(
                vocabSynced = 0,
                lessonsSynced = 0,
                booksSynced = 0,
                errorMessage = null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(SYNC_TAG, "Offline curriculum refresh failed: ${e.message}")
            CloudSyncSummary(errorMessage = e.localizedMessage)
        }
    }
}

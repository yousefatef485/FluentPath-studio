package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.data.room.CurriculumRoomRepository
import com.example.data.room.FluentPathRoomDatabase
import com.example.data.room.ShadowingDatabase
import com.example.data.room.ShadowingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val VAULT_TAG = "PermanentVaultStorage"

data class VaultStatusResult(
    val success: Boolean,
    val message: String,
    val itemCount: Int = 0
)

/**
 * Permanent Phone Vault Storage surviving full app uninstallation & reinstallation.
 * Uses Android Scoped Storage (MediaStore.Files -> Documents/FluentPath_Vault/) on API 29+
 * with ZERO broad storage permissions, and safe fallback on API 24-28.
 * Stores:
 * 1) Documents/FluentPath_Vault/fluentpath_permanent_vault.json (full Room + settings snapshot)
 * 2) Documents/FluentPath_Vault/fluentpath_room_backup.db (raw Room SQLite database copy)
 */
object PermanentVaultStorage {

    private const val VAULT_FOLDER = "FluentPath_Vault"
    private const val VAULT_JSON_FILENAME = "fluentpath_permanent_vault.json"
    private const val VAULT_DB_BACKUP_FILENAME = "fluentpath_room_backup.db"
    private const val VAULT_SHADOWING_DB_FILENAME = "fluentpath_shadowing_backup.db"
    private const val PREF_VAULT_META = "fluentpath_vault_meta"
    private const val KEY_RESTORE_CHECKED = "fresh_install_restore_checked"

    const val RESTORE_SUCCESS_MESSAGE =
        "«تم استرجاع قاعدة بياناتك وتقدمك المحفوظ على الهاتف بنجاح»"

    suspend fun backupNow(
        context: Context,
        roomRepo: CurriculumRoomRepository,
        settingsStore: AppSettingsStore,
        shadowingRepo: ShadowingRepository? = null
    ): VaultStatusResult = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val roomJson = roomRepo.exportRoomVaultJson()
            val shadowingJson = shadowingRepo?.exportToVaultJson()
            val settings = settingsStore.getSnapshot()

            val settingsJson = JSONObject().apply {
                put("appTheme", settings.appTheme.id)
                put("themeMode", settings.themeMode.name)
                put("shapeTheme", settings.shapeTheme)
                put("launcherIconId", settings.launcherIconId)
                put("arabicFont", settings.arabicFont.id)
                put("englishFont", settings.englishFont.id)
                put("readerFontSizeSp", settings.readerFontSizeSp)
                put("speechSpeed", settings.speechSpeed.toDouble())
                put("wordBlitzHighScore", settings.wordBlitzHighScore)
                put("dailyGoalMinutes", settings.dailyGoalMinutes)
                put("learningGoal", settings.learningGoal)
                put("studyNotes", JSONObject(settings.studyNotes))
                put("bookProgress", JSONObject(settings.bookProgress))
                put("activityHeatmap", JSONObject(settings.activityHeatmap))
                val bmObj = JSONObject()
                settings.bookmarkedPages.forEach { (k, set) ->
                    val arr = JSONArray()
                    set.sorted().forEach { arr.put(it) }
                    bmObj.put(k, arr)
                }
                put("bookmarkedPages", bmObj)
            }

            val envelope = JSONObject().apply {
                put("schemaVersion", 3)
                put("savedAtMs", System.currentTimeMillis())
                put("room", roomJson)
                if (shadowingJson != null) {
                    put("shadowingTracks", shadowingJson)
                }
                put("settings", settingsJson)
            }

            val jsonBytes = envelope.toString(2).toByteArray(Charsets.UTF_8)
            val jsonSaved = writeBytesToVault(appCtx, VAULT_JSON_FILENAME, "application/json", jsonBytes)

            // Also copy raw Room database files if present
            val dbFile = appCtx.getDatabasePath(FluentPathRoomDatabase.DB_NAME)
            if (dbFile != null && dbFile.exists() && dbFile.length() > 0L) {
                runCatching {
                    val dbBytes = dbFile.readBytes()
                    writeBytesToVault(appCtx, VAULT_DB_BACKUP_FILENAME, "application/octet-stream", dbBytes)
                }
            }
            val shadowDbFile = appCtx.getDatabasePath(ShadowingDatabase.DB_NAME)
            if (shadowDbFile != null && shadowDbFile.exists() && shadowDbFile.length() > 0L) {
                runCatching {
                    val sBytes = shadowDbFile.readBytes()
                    writeBytesToVault(appCtx, VAULT_SHADOWING_DB_FILENAME, "application/octet-stream", sBytes)
                }
            }

            if (jsonSaved) {
                VaultStatusResult(
                    success = true,
                    message = "✅ تم تحديث خزينة الهاتف الدائمة (Documents/$VAULT_FOLDER/$VAULT_JSON_FILENAME)"
                )
            } else {
                VaultStatusResult(
                    success = false,
                    message = "تعذّر الكتابة في مجلد Documents/$VAULT_FOLDER حالياً"
                )
            }
        } catch (e: Exception) {
            Log.w(VAULT_TAG, "Vault backup failed: ${e.message}")
            VaultStatusResult(false, "تعذّر حفظ الخزينة: ${e.localizedMessage}")
        }
    }

    /**
     * Checks on fresh install / first launch if Documents/FluentPath_Vault/fluentpath_permanent_vault.json exists
     * and auto-restores all saved records into Room and DataStore.
     */
    suspend fun restoreOnFreshInstallIfAvailable(
        context: Context,
        roomRepo: CurriculumRoomRepository,
        settingsStore: AppSettingsStore,
        shadowingRepo: ShadowingRepository? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_VAULT_META, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_RESTORE_CHECKED, false)) {
            return@withContext false
        }
        prefs.edit().putBoolean(KEY_RESTORE_CHECKED, true).apply()
        val res = restoreNow(context, roomRepo, settingsStore, shadowingRepo)
        res.success && res.itemCount > 0
    }

    suspend fun restoreNow(
        context: Context,
        roomRepo: CurriculumRoomRepository,
        settingsStore: AppSettingsStore,
        shadowingRepo: ShadowingRepository? = null
    ): VaultStatusResult = withContext(Dispatchers.IO) {
        try {
            val bytes = readBytesFromVault(context.applicationContext, VAULT_JSON_FILENAME)
                ?: return@withContext VaultStatusResult(
                    success = false,
                    message = "لا توجد نسخة محفوظة في Documents/$VAULT_FOLDER بعد."
                )

            val root = JSONObject(String(bytes, Charsets.UTF_8))
            var restoredItems = 0

            val roomObj = root.optJSONObject("room")
            if (roomObj != null) {
                restoredItems += roomRepo.restoreRoomVaultJson(roomObj)
            }

            val shadowArr = root.optJSONArray("shadowingTracks")
            if (shadowArr != null && shadowingRepo != null) {
                restoredItems += shadowingRepo.restoreFromVaultJson(shadowArr)
            }

            val sObj = root.optJSONObject("settings")
            if (sObj != null) {
                settingsStore.update { cur ->
                    val notesObj = sObj.optJSONObject("studyNotes")
                    val restoredNotes = cur.studyNotes.toMutableMap()
                    notesObj?.keys()?.forEach { k -> restoredNotes[k] = notesObj.optString(k) }

                    val progObj = sObj.optJSONObject("bookProgress")
                    val restoredProg = cur.bookProgress.toMutableMap()
                    progObj?.keys()?.forEach { k -> restoredProg[k] = progObj.optInt(k, 0) }

                    val heatObj = sObj.optJSONObject("activityHeatmap")
                    val restoredHeat = cur.activityHeatmap.toMutableMap()
                    heatObj?.keys()?.forEach { k ->
                        val v = heatObj.optInt(k, 0)
                        restoredHeat[k] = maxOf(restoredHeat[k] ?: 0, v)
                    }

                    val bmObj = sObj.optJSONObject("bookmarkedPages")
                    val restoredBm = cur.bookmarkedPages.toMutableMap()
                    bmObj?.keys()?.forEach { k ->
                        val arr = bmObj.optJSONArray(k)
                        val set = restoredBm[k].orEmpty().toMutableSet()
                        if (arr != null) {
                            for (i in 0 until arr.length()) set.add(arr.optInt(i))
                        }
                        if (set.isNotEmpty()) restoredBm[k] = set
                    }

                    cur.copy(
                        appTheme = AppThemeOption.fromId(sObj.optString("appTheme", cur.appTheme.id)),
                        themeMode = ThemeMode.fromName(sObj.optString("themeMode", cur.themeMode.name)),
                        shapeTheme = sObj.optString("shapeTheme", cur.shapeTheme),
                        launcherIconId = sObj.optInt("launcherIconId", cur.launcherIconId),
                        arabicFont = ArabicFontOption.fromId(sObj.optString("arabicFont", cur.arabicFont.id)),
                        englishFont = EnglishFontOption.fromId(sObj.optString("englishFont", cur.englishFont.id)),
                        readerFontSizeSp = sObj.optInt("readerFontSizeSp", cur.readerFontSizeSp).coerceIn(14, 24),
                        speechSpeed = sObj.optDouble("speechSpeed", cur.speechSpeed.toDouble()).toFloat().coerceIn(0.75f, 1.25f),
                        wordBlitzHighScore = maxOf(cur.wordBlitzHighScore, sObj.optInt("wordBlitzHighScore", 0)),
                        dailyGoalMinutes = sObj.optInt("dailyGoalMinutes", cur.dailyGoalMinutes),
                        learningGoal = sObj.optString("learningGoal", cur.learningGoal),
                        studyNotes = restoredNotes,
                        bookProgress = restoredProg,
                        activityHeatmap = restoredHeat,
                        bookmarkedPages = restoredBm
                    )
                }
                restoredItems += 1
            }

            VaultStatusResult(
                success = true,
                message = RESTORE_SUCCESS_MESSAGE,
                itemCount = restoredItems
            )
        } catch (e: Exception) {
            Log.w(VAULT_TAG, "Vault restore failed: ${e.message}")
            VaultStatusResult(false, "تعذّر استرجاع الخزينة: ${e.localizedMessage}")
        }
    }

    private fun writeBytesToVault(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = MediaStore.Files.getContentUri("external")
            val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$VAULT_FOLDER/"

            // Query existing entry first so we overwrite cleanly without duplicate (1), (2) copies
            val existingUri = findMediaStoreFileUri(context, fileName, relativePath)
            val targetUri = existingUri ?: run {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                }
                resolver.insert(collection, values)
            } ?: return false

            resolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } != null
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                VAULT_FOLDER
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            true
        }
    }

    private fun readBytesFromVault(context: Context, fileName: String): ByteArray? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$VAULT_FOLDER/"
            val uri = findMediaStoreFileUri(context, fileName, relativePath) ?: return null
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                VAULT_FOLDER
            )
            val file = File(dir, fileName)
            if (file.exists()) file.readBytes() else null
        }
    }

    private fun findMediaStoreFileUri(
        context: Context,
        fileName: String,
        relativePath: String
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection =
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(fileName, "%$VAULT_FOLDER%")
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                return ContentUris.withAppendedId(collection, id)
            }
        }
        return null
    }
}

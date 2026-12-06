package com.example.data

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import java.io.File

data class VaultStatus(
    val hasStoragePermission: Boolean,
    val sentencesFileFound: Boolean,
    val wordsFileFound: Boolean,
    val isReadable: Boolean,
    val sentenceCount: Long,
    val wordCount: Long,
    val statusMessage: String
)

object VaultDatabaseManager {
    private const val VAULT_DIR = "/sdcard/Documents/FluentPath_Vault"
    private const val SENTENCES_DB = "$VAULT_DIR/fluentpath_10m_sentences.db"
    private const val WORDS_DB = "$VAULT_DIR/fluentpath_10m_words.db"
    private val dbLock = Any()

    fun hasAllFilesPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun requestAllFilesPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }.onFailure {
                runCatching {
                    val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                }
            }
        }
    }

    private inline fun <T> withSentencesDb(block: (SQLiteDatabase) -> T): T? {
        val file = File(SENTENCES_DB)
        if (!file.exists() || !file.canRead() || file.length() < 4096L) return null
        return synchronized(dbLock) {
            runCatching {
                SQLiteDatabase.openDatabase(
                    file.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                ).use { db ->
                    block(db)
                }
            }.getOrNull()
        }
    }

    fun reloadAndInspect(context: Context): VaultStatus {
        val perm = hasAllFilesPermission(context)
        val sFile = File(SENTENCES_DB)
        val wFile = File(WORDS_DB)

        if (!perm) {
            return VaultStatus(
                hasStoragePermission = false,
                sentencesFileFound = sFile.exists(),
                wordsFileFound = wFile.exists() && wFile.length() > 4096L,
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "مطلوب تفعيل إذن (الوصول إلى كل الملفات) لقراءة قاعدة الـ 10 مليون"
            )
        }

        if (!sFile.exists() || sFile.length() < 4096L) {
            return VaultStatus(
                hasStoragePermission = true,
                sentencesFileFound = false,
                wordsFileFound = false,
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "ملف fluentpath_10m_sentences.db غير موجود في Documents/FluentPath_Vault"
            )
        }

        // قراءة فورية O(1) باستخدام MAX(id) بدلاً من COUNT(*) لتجنب تعليق التطبيق
        val sCount = withSentencesDb { db ->
            db.rawQuery("SELECT COALESCE(MAX(id), 0) FROM sentences", null).use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        } ?: 0L

        if (sCount <= 0L) {
            return VaultStatus(
                hasStoragePermission = true,
                sentencesFileFound = true,
                wordsFileFound = false,
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "تعذر فتح قاعدة SQLite — تأكد من سلامة الملف وصلاحية القراءة"
            )
        }

        return VaultStatus(
            hasStoragePermission = true,
            sentencesFileFound = true,
            wordsFileFound = wFile.exists() && wFile.length() > 4096L,
            isReadable = true,
            sentenceCount = sCount,
            wordCount = 0L,
            statusMessage = "متصلة ونشطة بأمان وسرعة عالية (${String.format("%,d", sCount)} جملة)"
        )
    }

    /** بحث خفيف وسريع لا يستهلك الذاكرة */
    fun searchBilingual(query: String, limit: Int = 15): List<Pair<String, String>> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val safeLimit = limit.coerceIn(1, 20)
        return withSentencesDb { db ->
            val out = mutableListOf<Pair<String, String>>()
            val isArabic = q.any { it in '؀'..'ۿ' }
            val sql = if (isArabic) {
                "SELECT en, ar FROM sentences WHERE ar LIKE ? LIMIT ?"
            } else {
                // البحث بالبادئة أولاً لاستغلال الفهرس بسرعة فائقة دون مسح الـ 9M صف
                "SELECT en, ar FROM sentences WHERE en LIKE ? LIMIT ?"
            }
            val pattern = if (isArabic) "%$q%" else "$q%"
            db.rawQuery(sql, arrayOf(pattern, safeLimit.toString())).use { c ->
                while (c.moveToNext()) {
                    out.add(c.getString(0) to c.getString(1))
                }
            }
            // إذا لم نجد بالبادئة الإنجليزية، نبحث في المنتصف بحد أقصى 10 نتائج فقط
            if (out.isEmpty() && !isArabic) {
                db.rawQuery("SELECT en, ar FROM sentences WHERE en LIKE ? LIMIT 10", arrayOf("% $q%")).use { c ->
                    while (c.moveToNext()) {
                        out.add(c.getString(0) to c.getString(1))
                    }
                }
            }
            out
        } ?: emptyList()
    }

    fun translateOffline(text: String): String? {
        val q = text.trim()
        if (q.length < 2) return null
        return searchBilingual(q, 1).firstOrNull()?.let { (en, ar) ->
            val isArabicInput = q.any { it in '؀'..'ۿ' }
            if (isArabicInput) en else ar
        }
    }
}

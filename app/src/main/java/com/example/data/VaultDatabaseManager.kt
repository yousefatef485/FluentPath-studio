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

    @Volatile
    private var cachedSentencesDb: SQLiteDatabase? = null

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
                val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
    }

    private fun openSentencesDb(): SQLiteDatabase? {
        cachedSentencesDb?.let { if (it.isOpen) return it }
        val file = File(SENTENCES_DB)
        if (!file.exists() || !file.canRead()) return null
        return runCatching {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also {
                cachedSentencesDb = it
            }
        }.getOrNull()
    }

    fun reloadAndInspect(context: Context): VaultStatus {
        runCatching { cachedSentencesDb?.close() }
        cachedSentencesDb = null

        val perm = hasAllFilesPermission(context)
        val sFile = File(SENTENCES_DB)
        val wFile = File(WORDS_DB)

        if (!perm) {
            return VaultStatus(
                hasStoragePermission = false,
                sentencesFileFound = sFile.exists(),
                wordsFileFound = wFile.exists(),
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "مطلوب تفعيل إذن (الوصول إلى كل الملفات) لقراءة قاعدة الـ 10 مليون"
            )
        }

        if (!sFile.exists()) {
            return VaultStatus(
                hasStoragePermission = true,
                sentencesFileFound = false,
                wordsFileFound = wFile.exists(),
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "ملف fluentpath_10m_sentences.db غير موجود في Documents/FluentPath_Vault"
            )
        }

        val db = openSentencesDb()
        if (db == null) {
            return VaultStatus(
                hasStoragePermission = true,
                sentencesFileFound = true,
                wordsFileFound = wFile.exists(),
                isReadable = false,
                sentenceCount = 0L,
                wordCount = 0L,
                statusMessage = "تعذر فتح قاعدة SQLite — تأكد من سلامة الملف وصلاحية القراءة"
            )
        }

        val sCount = runCatching {
            db.rawQuery("SELECT COUNT(*) FROM sentences", null).use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        }.getOrDefault(0L)

        val wCount = if (wFile.exists() && wFile.canRead()) {
            runCatching {
                SQLiteDatabase.openDatabase(wFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { wdb ->
                    wdb.rawQuery("SELECT COUNT(*) FROM words", null).use { c ->
                        if (c.moveToFirst()) c.getLong(0) else 0L
                    }
                }
            }.getOrDefault(0L)
        } else 0L

        return VaultStatus(
            hasStoragePermission = true,
            sentencesFileFound = true,
            wordsFileFound = wFile.exists(),
            isReadable = sCount > 0,
            sentenceCount = sCount,
            wordCount = wCount,
            statusMessage = "متصلة ونشطة بالكامل في القاموس والترجمة (${String.format("%,d", sCount)} جملة)"
        )
    }

    private fun normalizeArabic(text: String): String {
        return text
            .replace(Regex("[\u064B-\u065F\u0670]"), "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي')
            .trim()
    }

    /** بحث ثنائي (عربي <-> إنجليزي) في الـ 10 ملايين جملة */
    fun searchBilingual(query: String, limit: Int = 30): List<Pair<String, String>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val db = openSentencesDb() ?: return emptyList()
        val norm = normalizeArabic(q)
        val out = mutableListOf<Pair<String, String>>()
        runCatching {
            val sql = """
                SELECT en, ar FROM sentences
                WHERE en LIKE ? OR ar LIKE ?
                   OR REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(ar, 'أ', 'ا'), 'إ', 'ا'), 'آ', 'ا'), 'ة', 'ه'), 'ى', 'ي') LIKE ?
                LIMIT ?
            """.trimIndent()
            db.rawQuery(sql, arrayOf("%$q%", "%$q%", "%$norm%", limit.toString())).use { c ->
                while (c.moveToNext()) {
                    out.add(c.getString(0) to c.getString(1))
                }
            }
        }
        return out
    }

    /** ترجمة فورية أوفلاين لأي كلمة أو جملة من قاعدة الـ 10 مليون */
    fun translateOffline(text: String): String? {
        val q = text.trim()
        if (q.isEmpty()) return null
        val db = openSentencesDb() ?: return null
        val norm = normalizeArabic(q)
        return runCatching {
            val sql = """
                SELECT en, ar FROM sentences
                WHERE en = ? COLLATE NOCASE OR ar = ?
                   OR en LIKE ? OR ar LIKE ?
                   OR REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(ar, 'أ', 'ا'), 'إ', 'ا'), 'آ', 'ا'), 'ة', 'ه'), 'ى', 'ي') LIKE ?
                LIMIT 1
            """.trimIndent()
            db.rawQuery(sql, arrayOf(q, q, "%$q%", "%$q%", "%$norm%")).use { c ->
                if (c.moveToFirst()) {
                    val en = c.getString(0)
                    val ar = c.getString(1)
                    val isArabicInput = q.any { it in '؀'..'ۿ' }
                    if (isArabicInput) en else ar
                } else null
            }
        }.getOrNull()
    }
}

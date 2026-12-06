package com.example.creative

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

class FluentPathDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "fluentpath_lexicon_v2.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE vocabulary (
                id INTEGER PRIMARY KEY,
                word TEXT NOT NULL UNIQUE,
                lang TEXT NOT NULL,
                translation TEXT NOT NULL,
                level TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_vocab_word ON vocabulary(word COLLATE NOCASE)")
        db.execSQL("CREATE INDEX idx_vocab_trans ON vocabulary(translation COLLATE NOCASE)")

        db.execSQL("""
            CREATE TABLE sentences (
                id INTEGER PRIMARY KEY,
                en TEXT NOT NULL UNIQUE,
                ar TEXT NOT NULL,
                category TEXT NOT NULL,
                level TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_sent_en ON sentences(en COLLATE NOCASE)")
        db.execSQL("CREATE INDEX idx_sent_ar ON sentences(ar COLLATE NOCASE)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS vocabulary")
        db.execSQL("DROP TABLE IF EXISTS sentences")
        onCreate(db)
    }

    fun getStats(): Pair<Int, Int> {
        val db = readableDatabase
        val wCount = db.rawQuery("SELECT COUNT(*) FROM vocabulary", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val sCount = db.rawQuery("SELECT COUNT(*) FROM sentences", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        return Pair(wCount, sCount)
    }

    fun insertFilteredVocabJson(jsonStr: String): Int {
        val arr = JSONArray(jsonStr)
        val db = writableDatabase
        var inserted = 0
        db.beginTransaction()
        try {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val word = o.optString("word").trim().replace(Regex("\\s+"), " ").replace(Regex("\\s+"), " ")
                val trans = o.optString("translation").trim()
                val level = o.optString("level", "B1").trim()

                // تنقية صارمة: تجاهل الكلمات بدون ترجمة حقيقية أو الرموز العشوائية
                if (word.length < 2 || trans.length < 2) continue
                if (trans.equals(word, ignoreCase = true)) continue
                if (trans.contains("N/A", ignoreCase = true) || trans == "-" || trans == "null") continue

                val cv = ContentValues().apply {
                    put("id", o.optInt("id", i + 1))
                    put("word", word)
                    put("lang", o.optString("lang", "en"))
                    put("translation", trans)
                    put("level", level)
                }
                val res = db.insertWithOnConflict("vocabulary", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
                if (res != -1L) inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun insertFilteredSentencesJson(jsonStr: String): Int {
        val arr = JSONArray(jsonStr)
        val db = writableDatabase
        var inserted = 0
        val seenPrefixes = HashSet<String>()
        db.beginTransaction()
        try {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val en = o.optString("en").trim().replace(Regex("\\s+"), " ").replace(Regex("\\s+"), " ")
                val ar = o.optString("ar").trim()

                // تنقية صارمة: تجاهل الجمل القصيرة جداً أو المكررة بنفس القالب
                if (en.length < 10 || ar.length < 6) continue
                if (ar.contains("N/A", ignoreCase = true) || ar == "null") continue

                // كشف القوالب المتكررة (نفس نهاية الجملة مع تغيير الفاعل فقط)
                val tailSignature = en.split(" ").drop(1).joinToString(" ").lowercase()
                if (tailSignature.length > 12 && !seenPrefixes.add(tailSignature)) continue

                val cv = ContentValues().apply {
                    put("id", o.optInt("id", i + 1))
                    put("en", en)
                    put("ar", ar)
                    put("category", o.optString("category", "General"))
                    put("level", o.optString("level", "B1"))
                }
                val res = db.insertWithOnConflict("sentences", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
                if (res != -1L) inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun searchWords(query: String, limit: Int = 30): List<LexiconItem> {
        val db = readableDatabase
        ensureVaultAttached(db)
        val q = query.trim()
        val list = mutableListOf<LexiconItem>()
        val cursor = if (q.isEmpty()) {
            db.rawQuery("SELECT id, word, lang, translation, level FROM vocabulary LIMIT ?", arrayOf(limit.toString()))
        } else {
            val pattern = "%$q%"
            db.rawQuery(
                "SELECT id, word, lang, translation, level FROM vocabulary WHERE word LIKE ? OR translation LIKE ? ORDER BY CASE WHEN word LIKE ? THEN 0 ELSE 1 END LIMIT ?",
                arrayOf(pattern, pattern, "$q%", limit.toString())
            )
        }
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    LexiconItem(
                        id = it.getInt(0),
                        word = it.getString(1),
                        lang = it.getString(2),
                        translation = it.getString(3),
                        level = it.getString(4)
                    )
                )
            }
        }
        return list
    }

    private fun normalizeArabicForSearch(text: String): String {
        return text
            .replace(Regex("[\u064B-\u065F\u0670]"), "") // إزالة التشكيل
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .trim()
    }

    fun searchSentences(query: String, limit: Int = 25): List<BilingualSentence> {
        val db = readableDatabase
        ensureVaultAttached(db)
        val q = query.trim()
        val list = mutableListOf<BilingualSentence>()
        val cursor = if (q.isEmpty()) {
            runCatching {
                db.rawQuery("SELECT id, en, ar, category, level FROM vault_s.sentences LIMIT ?", arrayOf(limit.toString()))
            }.getOrElse {
                db.rawQuery("SELECT id, en, ar, category, level FROM sentences LIMIT ?", arrayOf(limit.toString()))
            }
        } else {
            val pattern = "%$q%"
            val normAr = "%${normalizeArabicForSearch(q)}%"
            val sqlVault = """
                SELECT id, en, ar, category, level FROM vault_s.sentences
                WHERE en LIKE ? OR ar LIKE ?
                   OR REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(ar, 'أ', 'ا'), 'إ', 'ا'), 'آ', 'ا'), 'ة', 'ه'), 'ى', 'ي') LIKE ?
                ORDER BY CASE WHEN en LIKE '${q.replace("'", "''")}%' OR ar LIKE '${q.replace("'", "''")}%' THEN 0 ELSE 1 END
                LIMIT ?
            """.trimIndent()
            val sqlLocal = """
                SELECT id, en, ar, category, level FROM sentences
                WHERE en LIKE ? OR ar LIKE ?
                   OR REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(ar, 'أ', 'ا'), 'إ', 'ا'), 'آ', 'ا'), 'ة', 'ه'), 'ى', 'ي') LIKE ?
                LIMIT ?
            """.trimIndent()
            runCatching {
                db.rawQuery(sqlVault, arrayOf(pattern, pattern, normAr, limit.toString()))
            }.getOrElse {
                db.rawQuery(sqlLocal, arrayOf(pattern, pattern, normAr, limit.toString()))
            }
        }
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    BilingualSentence(
                        id = it.getInt(0),
                        en = it.getString(1),
                        ar = it.getString(2),
                        category = it.getString(3),
                        level = it.getString(4)
                    )
                )
            }
        }
        return list
    }

        private fun isVaultAttached(db: SQLiteDatabase, alias: String = "vault_s"): Boolean {
        return runCatching {
            db.rawQuery("PRAGMA database_list", null).use { c ->
                while (c.moveToNext()) {
                    if (c.getString(1) == alias) return@runCatching true
                }
                false
            }
        }.getOrDefault(false)
    }

    private fun ensureVaultAttached(db: SQLiteDatabase) {
        if (isVaultAttached(db, "vault_s")) return
        runCatching {
            val extFile = java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_sentences.db")
            if (extFile.exists() && extFile.canRead()) {
                val safePath = extFile.absolutePath.replace("'", "''")
                db.execSQL("ATTACH DATABASE '$safePath' AS vault_s")
            }
        }
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        try {
            val extFile = java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_sentences.db")
            if (extFile.exists() && extFile.canRead()) {
                val count = db.compileStatement("SELECT COUNT(*) FROM sentences").simpleQueryForLong()
                if (true) {
                    db.execSQL("ATTACH DATABASE '${extFile.absolutePath}' AS vault_s")
                    // Zero-copy attached as vault_s for instant 9M queries without duplicating 2.8GB
                }
            }
        } catch (_: Exception) {}
    }

}

package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

private const val OFFLINE_DB_TAG = "OfflineDictionaryHelper"
private const val DB_NAME = "fluentpath_offline.db"
private const val ASSET_DB_PATH = "databases/$DB_NAME"
private const val DB_VERSION = 2
private const val PREF_NAME = "fluentpath_offline_db_meta"
private const val KEY_COPIED_VERSION = "copied_asset_version"

data class OfflineWordRow(
    val id: Long,
    val word: String,
    val phonetic: String,
    val pos: String,
    val level: String,
    val arabic: String,
    val definition: String,
    val example: String,
    val sourceTag: String = "core"
) {
    fun toDictionaryEntry(): DictionaryEntry = DictionaryEntry(
        word = word.replaceFirstChar { it.uppercase() },
        phonetic = phonetic,
        arabicMeaning = arabic,
        example = example.ifBlank { definition },
        category = "CEFR $level" + if (pos.isNotBlank()) " · $pos" else ""
    )
}

data class IrregularVerbRow(
    val id: Long,
    val base: String,
    val past: String,
    val pastParticiple: String,
    val arabic: String
)

data class IdiomRow(
    val id: Long,
    val phrase: String,
    val meaningEn: String,
    val meaningAr: String,
    val example: String
)

data class GeoMineralRow(
    val id: Long,
    val nameEn: String,
    val nameAr: String,
    val formula: String,
    val crystalSystem: String,
    val mohsHardness: Double,
    val luster: String,
    val streak: String,
    val cleavage: String,
    val category: String,
    val diagnosticEn: String,
    val diagnosticAr: String,
    val svgIconType: String
)

data class GeoTermRow(
    val id: Long,
    val termEn: String,
    val termAr: String,
    val phonetic: String,
    val domain: String,
    val definitionEn: String,
    val explanationAr: String,
    val formulaOrKey: String,
    val exampleEn: String,
    val isAutoLearned: Boolean = false
)

data class GeoRockRow(
    val id: Long,
    val nameEn: String,
    val nameAr: String,
    val rockType: String,
    val texture: String,
    val mineralComposition: String,
    val environmentEn: String,
    val environmentAr: String
)

data class GeoAnalyticalKbRow(
    val id: Long,
    val sourceTitle: String,
    val sourceType: String,
    val summaryAr: String,
    val summaryEn: String,
    val keyFormulas: String,
    val fullAnalysis: String,
    val createdAt: Long
)

data class CustomAiFeatureRow(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val iconEmoji: String,
    val category: String,
    val htmlBundle: String,
    val moduleStateJson: String,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class ImportedBookRow(
    val id: String,
    val title: String,
    val fileType: String,
    val contentJson: String,
    val totalChapters: Int,
    val extractedWordsCount: Int,
    val status: String,
    val importedAt: Long
)

data class YouTubePlaylistRow(
    val id: Long,
    val playlistId: String,
    val title: String,
    val channelName: String,
    val category: String,
    val autoSyncEnabled: Boolean,
    val lastSyncedAt: Long,
    val videoCount: Int
)

data class PlaylistVideoRow(
    val id: Long,
    val videoId: String,
    val playlistId: String,
    val title: String,
    val description: String,
    val publishedAt: String,
    val summaryAr: String,
    val summaryEn: String,
    val extractedWordsCount: Int,
    val isProcessed: Boolean
)

data class ExtractedVocabInput(
    val word: String,
    val phonetic: String = "",
    val pos: String = "vocab",
    val level: String = "B1",
    val arabic: String,
    val definitionEn: String = "",
    val exampleSentence: String = "",
    val isGeoscience: Boolean = false,
    val domain: String = "Exploration Geophysics"
)

data class OfflineDbStats(
    val wordCount: Int = 0,
    val verbCount: Int = 0,
    val idiomCount: Int = 0,
    val geoMineralCount: Int = 0,
    val geoTermCount: Int = 0,
    val geoRockCount: Int = 0,
    val analyticalKbCount: Int = 0,
    val customFeatureCount: Int = 0,
    val dbSizeKb: Long = 0L
)

class OfflineDictionaryHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    private val appContext: Context = context.applicationContext

    @Volatile
    private var prepared = false

    private fun ensureDatabasePrepared() {
        if (prepared) return
        synchronized(this) {
            if (prepared) return
            val dbFile = appContext.getDatabasePath(DB_NAME)
            val prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val copiedVersion = prefs.getInt(KEY_COPIED_VERSION, 0)

            val shouldCopy = !dbFile.exists() || dbFile.length() == 0L || copiedVersion < DB_VERSION
            if (shouldCopy) {
                val copied = copyPrepackagedAsset(dbFile)
                if (copied) {
                    prefs.edit().putInt(KEY_COPIED_VERSION, DB_VERSION).apply()
                }
            }
            val db = writableDatabase
            ensureSchemaAndSeedFallback(db)
            prepared = true
        }
    }

    private fun copyPrepackagedAsset(targetFile: java.io.File): Boolean {
        return try {
            appContext.assets.open(ASSET_DB_PATH).use { input ->
                val bytes = input.readBytes()
                if (bytes.isEmpty()) {
                    Log.w(OFFLINE_DB_TAG, "Asset $ASSET_DB_PATH is empty; will use fallback seed.")
                    return false
                }
                targetFile.parentFile?.mkdirs()
                FileOutputStream(targetFile).use { output ->
                    output.write(bytes)
                    output.flush()
                }
            }
            Log.d(OFFLINE_DB_TAG, "Copied pre-packaged SQLite DB v$DB_VERSION to ${targetFile.absolutePath}")
            true
        } catch (e: Exception) {
            Log.w(OFFLINE_DB_TAG, "Asset copy skipped (${e.message}); falling back to seed generator.")
            false
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        createTablesAndIndexes(db)
        seedFallbackData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        createTablesAndIndexes(db)
    }

    private fun createTablesAndIndexes(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS words (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                word TEXT NOT NULL,
                phonetic TEXT DEFAULT '',
                pos TEXT DEFAULT '',
                level TEXT DEFAULT 'B1',
                arabic TEXT NOT NULL,
                definition TEXT DEFAULT '',
                example TEXT DEFAULT '',
                source_tag TEXT DEFAULT 'core'
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_en ON words(word COLLATE NOCASE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_ar ON words(arabic)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_level ON words(level)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS irregular_verbs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                base TEXT NOT NULL,
                past TEXT NOT NULL,
                pp TEXT NOT NULL,
                arabic TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_irreg_base ON irregular_verbs(base COLLATE NOCASE)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS idioms (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                phrase TEXT NOT NULL,
                meaning_en TEXT DEFAULT '',
                meaning_ar TEXT NOT NULL,
                example TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_idioms_phrase ON idioms(phrase COLLATE NOCASE)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS geo_minerals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name_en TEXT NOT NULL UNIQUE,
                name_ar TEXT NOT NULL,
                formula TEXT NOT NULL,
                crystal_system TEXT NOT NULL,
                mohs_hardness REAL NOT NULL,
                luster TEXT NOT NULL,
                streak TEXT NOT NULL,
                cleavage TEXT NOT NULL,
                category TEXT NOT NULL,
                diagnostic_en TEXT NOT NULL,
                diagnostic_ar TEXT NOT NULL,
                svg_icon_type TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_geo_minerals_name ON geo_minerals(name_en COLLATE NOCASE)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS geo_terms (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                term_en TEXT NOT NULL UNIQUE,
                term_ar TEXT NOT NULL,
                phonetic TEXT DEFAULT '',
                domain TEXT NOT NULL,
                definition_en TEXT NOT NULL,
                explanation_ar TEXT NOT NULL,
                formula_or_key TEXT DEFAULT '',
                example_en TEXT DEFAULT '',
                is_auto_learned INTEGER DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_geo_terms_en ON geo_terms(term_en COLLATE NOCASE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_geo_terms_domain ON geo_terms(domain)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS geo_rocks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name_en TEXT NOT NULL UNIQUE,
                name_ar TEXT NOT NULL,
                rock_type TEXT NOT NULL,
                texture TEXT NOT NULL,
                mineral_composition TEXT NOT NULL,
                environment_en TEXT NOT NULL,
                environment_ar TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_geo_rocks_type ON geo_rocks(rock_type)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS geo_analytical_kb (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                source_title TEXT NOT NULL,
                source_type TEXT NOT NULL,
                summary_ar TEXT NOT NULL,
                summary_en TEXT NOT NULL,
                key_formulas TEXT DEFAULT '',
                full_analysis TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS custom_ai_features (
                id TEXT PRIMARY KEY,
                title_ar TEXT NOT NULL,
                title_en TEXT NOT NULL,
                description_ar TEXT NOT NULL,
                icon_emoji TEXT DEFAULT '✨',
                category TEXT DEFAULT 'General',
                html_bundle TEXT NOT NULL,
                module_state_json TEXT DEFAULT '{}',
                is_pinned INTEGER DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS imported_books (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                file_type TEXT NOT NULL,
                content_json TEXT NOT NULL,
                total_chapters INTEGER DEFAULT 1,
                extracted_words_count INTEGER DEFAULT 0,
                status TEXT DEFAULT 'Ready',
                imported_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS youtube_playlists (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                playlist_id TEXT NOT NULL UNIQUE,
                title TEXT NOT NULL,
                channel_name TEXT DEFAULT '',
                category TEXT DEFAULT 'General English',
                auto_sync_enabled INTEGER DEFAULT 1,
                last_synced_at INTEGER DEFAULT 0,
                video_count INTEGER DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS playlist_videos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                video_id TEXT NOT NULL UNIQUE,
                playlist_id TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT DEFAULT '',
                published_at TEXT DEFAULT '',
                summary_ar TEXT DEFAULT '',
                summary_en TEXT DEFAULT '',
                extracted_words_count INTEGER DEFAULT 0,
                is_processed INTEGER DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_playlist_videos_pl ON playlist_videos(playlist_id)")
    }

    private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == column) return true
            }
        }
        return false
    }

    private fun ensureSchemaAndSeedFallback(db: SQLiteDatabase) {
        createTablesAndIndexes(db)
        if (!hasColumn(db, "idioms", "meaning_en")) {
            db.execSQL("ALTER TABLE idioms ADD COLUMN meaning_en TEXT DEFAULT ''")
        }
        if (!hasColumn(db, "words", "source_tag")) {
            db.execSQL("ALTER TABLE words ADD COLUMN source_tag TEXT DEFAULT 'core'")
        }
        if (!hasColumn(db, "geo_terms", "is_auto_learned")) {
            db.execSQL("ALTER TABLE geo_terms ADD COLUMN is_auto_learned INTEGER DEFAULT 0")
        }

        val wordsCount = queryCount(db, "words")
        val verbsCount = queryCount(db, "irregular_verbs")
        val idiomsCount = queryCount(db, "idioms")
        if (wordsCount == 0 || verbsCount == 0 || idiomsCount == 0) {
            seedFallbackData(
                db,
                seedWords = wordsCount == 0,
                seedVerbs = verbsCount == 0,
                seedIdioms = idiomsCount == 0
            )
        }
    }

    private fun queryCount(db: SQLiteDatabase, table: String): Int {
        return try {
            db.rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun seedFallbackData(
        db: SQLiteDatabase,
        seedWords: Boolean = true,
        seedVerbs: Boolean = true,
        seedIdioms: Boolean = true
    ) {
        db.beginTransaction()
        try {
            if (seedWords) {
                CurriculumData.miniDictionary.values.forEach { entry ->
                    val inferredLevel = when {
                        entry.category.contains("A1") || entry.category.contains("A2") -> "A2"
                        entry.category.contains("C1") || entry.category.contains("C2") -> "C1"
                        else -> "B1"
                    }
                    val cv = ContentValues().apply {
                        put("word", entry.word)
                        put("phonetic", entry.phonetic)
                        put("pos", "vocab")
                        put("level", inferredLevel)
                        put("arabic", entry.arabicMeaning)
                        put("definition", entry.category)
                        put("example", entry.example)
                        put("source_tag", "core")
                    }
                    db.insertWithOnConflict("words", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
                }
            }

            if (seedVerbs) {
                listOf(
                    arrayOf("be", "was/were", "been", "يكون"),
                    arrayOf("begin", "began", "begun", "يبدأ"),
                    arrayOf("break", "broke", "broken", "يكسر"),
                    arrayOf("do", "did", "done", "يفعل"),
                    arrayOf("go", "went", "gone", "يذهب"),
                    arrayOf("make", "made", "made", "يصنع / يجعل"),
                    arrayOf("speak", "spoke", "spoken", "يتحدث"),
                    arrayOf("write", "wrote", "written", "يكتب")
                ).forEach { row ->
                    val cv = ContentValues().apply {
                        put("base", row[0])
                        put("past", row[1])
                        put("pp", row[2])
                        put("arabic", row[3])
                    }
                    db.insert("irregular_verbs", null, cv)
                }
            }

            if (seedIdioms) {
                listOf(
                    arrayOf("Break the ice", "Initiate conversation smoothly.", "يكسر حاجز الجليد", "He told a joke to break the ice."),
                    arrayOf("Piece of cake", "Very easy to do.", "سهل للغاية", "The quiz was a piece of cake.")
                ).forEach { row ->
                    val cv = ContentValues().apply {
                        put("phrase", row[0])
                        put("meaning_en", row[1])
                        put("meaning_ar", row[2])
                        put("example", row[3])
                    }
                    db.insert("idioms", null, cv)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun getStats(): OfflineDbStats = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val fileSizeKb = appContext.getDatabasePath(DB_NAME).length() / 1024L
        OfflineDbStats(
            wordCount = queryCount(db, "words"),
            verbCount = queryCount(db, "irregular_verbs"),
            idiomCount = queryCount(db, "idioms"),
            geoMineralCount = queryCount(db, "geo_minerals"),
            geoTermCount = queryCount(db, "geo_terms"),
            geoRockCount = queryCount(db, "geo_rocks"),
            analyticalKbCount = queryCount(db, "geo_analytical_kb"),
            customFeatureCount = queryCount(db, "custom_ai_features"),
            dbSizeKb = fileSizeKb
        )
    }

    // --- English Dictionary Queries ---
    suspend fun searchWords(
        query: String,
        level: CefrLevel?,
        limit: Int = PAGE_SIZE,
        offset: Int = 0
    ): List<OfflineWordRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val trimmed = query.trim()

        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (level != null) {
            whereClauses.add("level = ?")
            args.add(level.code)
        }
        if (trimmed.isNotEmpty()) {
            whereClauses.add("(word LIKE ? OR arabic LIKE ? OR definition LIKE ?)")
            val pattern = "%$trimmed%"
            args.add(pattern)
            args.add(pattern)
            args.add(pattern)
        }

        val whereSql = if (whereClauses.isEmpty()) "" else "WHERE ${whereClauses.joinToString(" AND ")}"
        val orderSql = if (trimmed.isNotEmpty()) {
            "ORDER BY CASE WHEN word LIKE ? THEN 0 ELSE 1 END, word COLLATE NOCASE ASC"
        } else {
            "ORDER BY CASE WHEN example != '' THEN 0 ELSE 1 END, word COLLATE NOCASE ASC"
        }
        if (trimmed.isNotEmpty()) args.add("$trimmed%")
        args.add(limit.toString())
        args.add(offset.toString())

        val sql = """
            SELECT id, word, phonetic, pos, level, arabic, definition, example, COALESCE(source_tag, 'core')
            FROM words
            $whereSql
            $orderSql
            LIMIT ? OFFSET ?
        """.trimIndent()

        val results = mutableListOf<OfflineWordRow>()
        db.rawQuery(sql, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    OfflineWordRow(
                        id = cursor.getLong(0),
                        word = cursor.getString(1).orEmpty(),
                        phonetic = cursor.getString(2).orEmpty(),
                        pos = cursor.getString(3).orEmpty(),
                        level = cursor.getString(4).orEmpty().ifBlank { "B1" },
                        arabic = cursor.getString(5).orEmpty(),
                        definition = cursor.getString(6).orEmpty(),
                        example = cursor.getString(7).orEmpty(),
                        sourceTag = cursor.getString(8).orEmpty().ifBlank { "core" }
                    )
                )
            }
        }
        results
    }

    suspend fun getRandomWords(limit: Int = 24, level: CefrLevel? = null): List<OfflineWordRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val args = mutableListOf<String>()
        val where = if (level != null) {
            args.add(level.code)
            "WHERE level = ? AND arabic != ''"
        } else {
            "WHERE arabic != ''"
        }
        args.add(limit.toString())
        val sql = """
            SELECT id, word, phonetic, pos, level, arabic, definition, example, COALESCE(source_tag, 'core')
            FROM words
            $where
            ORDER BY RANDOM()
            LIMIT ?
        """.trimIndent()
        val results = mutableListOf<OfflineWordRow>()
        db.rawQuery(sql, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    OfflineWordRow(
                        id = cursor.getLong(0),
                        word = cursor.getString(1).orEmpty(),
                        phonetic = cursor.getString(2).orEmpty(),
                        pos = cursor.getString(3).orEmpty(),
                        level = cursor.getString(4).orEmpty().ifBlank { "B1" },
                        arabic = cursor.getString(5).orEmpty(),
                        definition = cursor.getString(6).orEmpty(),
                        example = cursor.getString(7).orEmpty(),
                        sourceTag = cursor.getString(8).orEmpty()
                    )
                )
            }
        }
        results
    }

    suspend fun lookupWord(rawToken: String): DictionaryEntry? = withContext(Dispatchers.IO) {
        val cleaned = rawToken.trim().lowercase().replace(Regex("[^a-z\\s-]"), "").trim()
        if (cleaned.isEmpty()) return@withContext null

        CurriculumData.lookupWord(cleaned)?.let { return@withContext it }

        ensureDatabasePrepared()
        val db = readableDatabase
        db.rawQuery(
            """
            SELECT id, word, phonetic, pos, level, arabic, definition, example
            FROM words
            WHERE word = ? COLLATE NOCASE
            LIMIT 1
            """.trimIndent(),
            arrayOf(cleaned)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return@withContext OfflineWordRow(
                    id = cursor.getLong(0),
                    word = cursor.getString(1).orEmpty(),
                    phonetic = cursor.getString(2).orEmpty(),
                    pos = cursor.getString(3).orEmpty(),
                    level = cursor.getString(4).orEmpty().ifBlank { "B1" },
                    arabic = cursor.getString(5).orEmpty(),
                    definition = cursor.getString(6).orEmpty(),
                    example = cursor.getString(7).orEmpty()
                ).toDictionaryEntry()
            }
        }
        // Also check geo_terms if user looks up a geology/geophysics term!
        db.rawQuery(
            """
            SELECT term_en, phonetic, term_ar, example_en, domain
            FROM geo_terms
            WHERE term_en LIKE ? COLLATE NOCASE
            LIMIT 1
            """.trimIndent(),
            arrayOf("%$cleaned%")
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return@withContext DictionaryEntry(
                    word = cursor.getString(0).orEmpty(),
                    phonetic = cursor.getString(1).orEmpty(),
                    arabicMeaning = cursor.getString(2).orEmpty(),
                    example = cursor.getString(3).orEmpty(),
                    category = "GeoPath · ${cursor.getString(4).orEmpty()}"
                )
            }
        }
        null
    }

    suspend fun searchIrregularVerbs(
        query: String,
        limit: Int = PAGE_SIZE,
        offset: Int = 0
    ): List<IrregularVerbRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val trimmed = query.trim()
        val args = mutableListOf<String>()
        val whereSql = if (trimmed.isNotEmpty()) {
            val pattern = "%$trimmed%"
            repeat(4) { args.add(pattern) }
            "WHERE base LIKE ? OR past LIKE ? OR pp LIKE ? OR arabic LIKE ?"
        } else ""
        args.add(limit.toString())
        args.add(offset.toString())
        val results = mutableListOf<IrregularVerbRow>()
        db.rawQuery(
            "SELECT id, base, past, pp, arabic FROM irregular_verbs $whereSql ORDER BY base COLLATE NOCASE ASC LIMIT ? OFFSET ?",
            args.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                results.add(IrregularVerbRow(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getString(3).orEmpty(), c.getString(4).orEmpty()))
            }
        }
        results
    }

    suspend fun searchIdioms(
        query: String,
        limit: Int = PAGE_SIZE,
        offset: Int = 0
    ): List<IdiomRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val trimmed = query.trim()
        val args = mutableListOf<String>()
        val whereSql = if (trimmed.isNotEmpty()) {
            val pattern = "%$trimmed%"
            repeat(4) { args.add(pattern) }
            "WHERE phrase LIKE ? OR meaning_en LIKE ? OR meaning_ar LIKE ? OR example LIKE ?"
        } else ""
        args.add(limit.toString())
        args.add(offset.toString())
        val results = mutableListOf<IdiomRow>()
        db.rawQuery(
            "SELECT id, phrase, meaning_en, meaning_ar, example FROM idioms $whereSql ORDER BY phrase COLLATE NOCASE ASC LIMIT ? OFFSET ?",
            args.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                results.add(IdiomRow(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getString(3).orEmpty(), c.getString(4).orEmpty()))
            }
        }
        results
    }

    // --- Batch Insertion for Automated Vocab & Geo-Term Pipelines ---
    suspend fun insertExtractedVocabulary(
        items: List<ExtractedVocabInput>,
        sourceTag: String
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = writableDatabase
        var addedWords = 0
        var addedGeoTerms = 0
        db.beginTransaction()
        try {
            items.forEach { item ->
                val cleanWord = item.word.trim()
                val cleanArabic = item.arabic.trim()
                if (cleanWord.isBlank() || cleanArabic.isBlank()) return@forEach

                if (item.isGeoscience) {
                    val exists = db.rawQuery(
                        "SELECT 1 FROM geo_terms WHERE term_en = ? COLLATE NOCASE LIMIT 1",
                        arrayOf(cleanWord)
                    ).use { it.moveToFirst() }
                    if (!exists) {
                        val cv = ContentValues().apply {
                            put("term_en", cleanWord)
                            put("term_ar", cleanArabic)
                            put("phonetic", item.phonetic.trim())
                            put("domain", item.domain.ifBlank { "Exploration Geophysics" })
                            put("definition_en", item.definitionEn.trim().ifBlank { cleanWord })
                            put("explanation_ar", cleanArabic)
                            put("formula_or_key", sourceTag)
                            put("example_en", item.exampleSentence.trim())
                            put("is_auto_learned", 1)
                        }
                        if (db.insertWithOnConflict("geo_terms", null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                            addedGeoTerms++
                        }
                    }
                } else {
                    val exists = db.rawQuery(
                        "SELECT 1 FROM words WHERE word = ? COLLATE NOCASE LIMIT 1",
                        arrayOf(cleanWord)
                    ).use { it.moveToFirst() }
                    if (!exists) {
                        val cv = ContentValues().apply {
                            put("word", cleanWord)
                            put("phonetic", item.phonetic.trim())
                            put("pos", item.pos.trim().ifBlank { "vocab" })
                            put("level", CefrLevel.fromCode(item.level).code)
                            put("arabic", cleanArabic)
                            put("definition", item.definitionEn.trim())
                            put("example", item.exampleSentence.trim())
                            put("source_tag", sourceTag)
                        }
                        if (db.insertWithOnConflict("words", null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                            addedWords++
                        }
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Pair(addedWords, addedGeoTerms)
    }

    // --- GeoPath Queries (Minerals, Terms, Rocks, Analytical KB) ---
    suspend fun searchGeoMinerals(
        query: String = "",
        category: String? = null,
        maxHardness: Double = 10.0,
        luster: String? = null
    ): List<GeoMineralRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val where = mutableListOf("mohs_hardness <= ?")
        val args = mutableListOf(maxHardness.toString())
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            where.add("(name_en LIKE ? OR name_ar LIKE ? OR formula LIKE ? OR diagnostic_en LIKE ?)")
            val p = "%$trimmed%"
            repeat(4) { args.add(p) }
        }
        if (!category.isNullOrBlank() && category != "All") {
            where.add("category LIKE ?")
            args.add("%$category%")
        }
        if (!luster.isNullOrBlank() && luster != "All") {
            where.add("luster LIKE ?")
            args.add("%$luster%")
        }
        val sql = """
            SELECT id, name_en, name_ar, formula, crystal_system, mohs_hardness, luster, streak, cleavage, category, diagnostic_en, diagnostic_ar, svg_icon_type
            FROM geo_minerals
            WHERE ${where.joinToString(" AND ")}
            ORDER BY name_en COLLATE NOCASE ASC
        """.trimIndent()
        val out = mutableListOf<GeoMineralRow>()
        db.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                out.add(
                    GeoMineralRow(
                        id = c.getLong(0),
                        nameEn = c.getString(1).orEmpty(),
                        nameAr = c.getString(2).orEmpty(),
                        formula = c.getString(3).orEmpty(),
                        crystalSystem = c.getString(4).orEmpty(),
                        mohsHardness = c.getDouble(5),
                        luster = c.getString(6).orEmpty(),
                        streak = c.getString(7).orEmpty(),
                        cleavage = c.getString(8).orEmpty(),
                        category = c.getString(9).orEmpty(),
                        diagnosticEn = c.getString(10).orEmpty(),
                        diagnosticAr = c.getString(11).orEmpty(),
                        svgIconType = c.getString(12).orEmpty()
                    )
                )
            }
        }
        out
    }

    suspend fun searchGeoTerms(
        query: String = "",
        domain: String? = null,
        onlyAutoLearned: Boolean = false,
        limit: Int = 60,
        offset: Int = 0
    ): List<GeoTermRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            where.add("(term_en LIKE ? OR term_ar LIKE ? OR definition_en LIKE ? OR explanation_ar LIKE ?)")
            val p = "%$trimmed%"
            repeat(4) { args.add(p) }
        }
        if (!domain.isNullOrBlank() && domain != "All") {
            where.add("domain = ?")
            args.add(domain)
        }
        if (onlyAutoLearned) {
            where.add("is_auto_learned = 1")
        }
        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        args.add(limit.toString())
        args.add(offset.toString())
        val sql = """
            SELECT id, term_en, term_ar, phonetic, domain, definition_en, explanation_ar, formula_or_key, example_en, COALESCE(is_auto_learned, 0)
            FROM geo_terms
            $whereSql
            ORDER BY is_auto_learned DESC, term_en COLLATE NOCASE ASC
            LIMIT ? OFFSET ?
        """.trimIndent()
        val out = mutableListOf<GeoTermRow>()
        db.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                out.add(
                    GeoTermRow(
                        id = c.getLong(0),
                        termEn = c.getString(1).orEmpty(),
                        termAr = c.getString(2).orEmpty(),
                        phonetic = c.getString(3).orEmpty(),
                        domain = c.getString(4).orEmpty(),
                        definitionEn = c.getString(5).orEmpty(),
                        explanationAr = c.getString(6).orEmpty(),
                        formulaOrKey = c.getString(7).orEmpty(),
                        exampleEn = c.getString(8).orEmpty(),
                        isAutoLearned = c.getInt(9) == 1
                    )
                )
            }
        }
        out
    }

    suspend fun searchGeoRocks(query: String = "", rockType: String? = null): List<GeoRockRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            where.add("(name_en LIKE ? OR name_ar LIKE ? OR mineral_composition LIKE ?)")
            val p = "%$trimmed%"
            repeat(3) { args.add(p) }
        }
        if (!rockType.isNullOrBlank() && rockType != "All") {
            where.add("rock_type = ?")
            args.add(rockType)
        }
        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        val out = mutableListOf<GeoRockRow>()
        db.rawQuery(
            "SELECT id, name_en, name_ar, rock_type, texture, mineral_composition, environment_en, environment_ar FROM geo_rocks $whereSql ORDER BY name_en COLLATE NOCASE ASC",
            args.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    GeoRockRow(
                        id = c.getLong(0),
                        nameEn = c.getString(1).orEmpty(),
                        nameAr = c.getString(2).orEmpty(),
                        rockType = c.getString(3).orEmpty(),
                        texture = c.getString(4).orEmpty(),
                        mineralComposition = c.getString(5).orEmpty(),
                        environmentEn = c.getString(6).orEmpty(),
                        environmentAr = c.getString(7).orEmpty()
                    )
                )
            }
        }
        out
    }

    // --- Geo Analytical Knowledge Base ---
    suspend fun saveAnalyticalKbEntry(
        sourceTitle: String,
        sourceType: String,
        summaryAr: String,
        summaryEn: String,
        keyFormulas: String,
        fullAnalysis: String
    ): Long = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("source_title", sourceTitle.trim().take(160))
            put("source_type", sourceType)
            put("summary_ar", summaryAr)
            put("summary_en", summaryEn)
            put("key_formulas", keyFormulas)
            put("full_analysis", fullAnalysis)
            put("created_at", System.currentTimeMillis())
        }
        db.insert("geo_analytical_kb", null, cv)
    }

    suspend fun searchAnalyticalKb(query: String = ""): List<GeoAnalyticalKbRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val trimmed = query.trim()
        val args = mutableListOf<String>()
        val whereSql = if (trimmed.isNotEmpty()) {
            val p = "%$trimmed%"
            repeat(4) { args.add(p) }
            "WHERE source_title LIKE ? OR summary_ar LIKE ? OR summary_en LIKE ? OR full_analysis LIKE ?"
        } else ""
        val out = mutableListOf<GeoAnalyticalKbRow>()
        db.rawQuery(
            "SELECT id, source_title, source_type, summary_ar, summary_en, key_formulas, full_analysis, created_at FROM geo_analytical_kb $whereSql ORDER BY created_at DESC LIMIT 50",
            args.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    GeoAnalyticalKbRow(
                        id = c.getLong(0),
                        sourceTitle = c.getString(1).orEmpty(),
                        sourceType = c.getString(2).orEmpty(),
                        summaryAr = c.getString(3).orEmpty(),
                        summaryEn = c.getString(4).orEmpty(),
                        keyFormulas = c.getString(5).orEmpty(),
                        fullAnalysis = c.getString(6).orEmpty(),
                        createdAt = c.getLong(7)
                    )
                )
            }
        }
        out
    }

    // --- Custom AI Features (Parallel Execution & Offline Persistence) ---
    suspend fun upsertCustomFeature(feature: CustomAiFeatureRow) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", feature.id)
            put("title_ar", feature.titleAr)
            put("title_en", feature.titleEn)
            put("description_ar", feature.descriptionAr)
            put("icon_emoji", feature.iconEmoji)
            put("category", feature.category)
            put("html_bundle", feature.htmlBundle)
            put("module_state_json", feature.moduleStateJson)
            put("is_pinned", if (feature.isPinned) 1 else 0)
            put("created_at", feature.createdAt)
            put("updated_at", feature.updatedAt)
        }
        db.insertWithOnConflict("custom_ai_features", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun getCustomFeatures(): List<CustomAiFeatureRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val db = readableDatabase
        val out = mutableListOf<CustomAiFeatureRow>()
        db.rawQuery(
            "SELECT id, title_ar, title_en, description_ar, icon_emoji, category, html_bundle, module_state_json, is_pinned, created_at, updated_at FROM custom_ai_features ORDER BY is_pinned DESC, updated_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    CustomAiFeatureRow(
                        id = c.getString(0).orEmpty(),
                        titleAr = c.getString(1).orEmpty(),
                        titleEn = c.getString(2).orEmpty(),
                        descriptionAr = c.getString(3).orEmpty(),
                        iconEmoji = c.getString(4).orEmpty().ifBlank { "✨" },
                        category = c.getString(5).orEmpty().ifBlank { "General" },
                        htmlBundle = c.getString(6).orEmpty(),
                        moduleStateJson = c.getString(7).orEmpty().ifBlank { "{}" },
                        isPinned = c.getInt(8) == 1,
                        createdAt = c.getLong(9),
                        updatedAt = c.getLong(10)
                    )
                )
            }
        }
        out
    }

    fun saveCustomFeatureModuleStateSync(moduleId: String, jsonState: String) {
        ensureDatabasePrepared()
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("module_state_json", jsonState)
            put("updated_at", System.currentTimeMillis())
        }
        db.update("custom_ai_features", cv, "id = ?", arrayOf(moduleId))
    }

    fun loadCustomFeatureModuleStateSync(moduleId: String): String {
        ensureDatabasePrepared()
        val db = readableDatabase
        return db.rawQuery(
            "SELECT module_state_json FROM custom_ai_features WHERE id = ? LIMIT 1",
            arrayOf(moduleId)
        ).use { c ->
            if (c.moveToFirst()) c.getString(0).orEmpty().ifBlank { "{}" } else "{}"
        }
    }

    suspend fun togglePinCustomFeature(id: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val cv = ContentValues().apply {
            put("is_pinned", if (pinned) 1 else 0)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("custom_ai_features", cv, "id = ?", arrayOf(id))
    }

    suspend fun deleteCustomFeature(id: String) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        writableDatabase.delete("custom_ai_features", "id = ?", arrayOf(id))
    }

    // --- Imported Books ---
    suspend fun saveImportedBook(book: ImportedBookRow) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val cv = ContentValues().apply {
            put("id", book.id)
            put("title", book.title)
            put("file_type", book.fileType)
            put("content_json", book.contentJson)
            put("total_chapters", book.totalChapters)
            put("extracted_words_count", book.extractedWordsCount)
            put("status", book.status)
            put("imported_at", book.importedAt)
        }
        writableDatabase.insertWithOnConflict("imported_books", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun getImportedBooks(): List<ImportedBookRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val out = mutableListOf<ImportedBookRow>()
        readableDatabase.rawQuery(
            "SELECT id, title, file_type, content_json, total_chapters, extracted_words_count, status, imported_at FROM imported_books ORDER BY imported_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    ImportedBookRow(
                        id = c.getString(0).orEmpty(),
                        title = c.getString(1).orEmpty(),
                        fileType = c.getString(2).orEmpty(),
                        contentJson = c.getString(3).orEmpty(),
                        totalChapters = c.getInt(4),
                        extractedWordsCount = c.getInt(5),
                        status = c.getString(6).orEmpty(),
                        importedAt = c.getLong(7)
                    )
                )
            }
        }
        out
    }

    suspend fun deleteImportedBook(id: String) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        writableDatabase.delete("imported_books", "id = ?", arrayOf(id))
    }

    // --- YouTube Playlists & Videos ---
    suspend fun upsertYouTubePlaylist(
        playlistId: String,
        title: String,
        channelName: String,
        category: String,
        autoSyncEnabled: Boolean = true,
        lastSyncedAt: Long = 0L,
        videoCount: Int = 0
    ) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val cv = ContentValues().apply {
            put("playlist_id", playlistId)
            put("title", title)
            put("channel_name", channelName)
            put("category", category)
            put("auto_sync_enabled", if (autoSyncEnabled) 1 else 0)
            put("last_synced_at", lastSyncedAt)
            put("video_count", videoCount)
        }
        writableDatabase.insertWithOnConflict("youtube_playlists", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun getYouTubePlaylists(): List<YouTubePlaylistRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val out = mutableListOf<YouTubePlaylistRow>()
        readableDatabase.rawQuery(
            "SELECT id, playlist_id, title, channel_name, category, auto_sync_enabled, last_synced_at, video_count FROM youtube_playlists ORDER BY id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    YouTubePlaylistRow(
                        id = c.getLong(0),
                        playlistId = c.getString(1).orEmpty(),
                        title = c.getString(2).orEmpty(),
                        channelName = c.getString(3).orEmpty(),
                        category = c.getString(4).orEmpty(),
                        autoSyncEnabled = c.getInt(5) == 1,
                        lastSyncedAt = c.getLong(6),
                        videoCount = c.getInt(7)
                    )
                )
            }
        }
        out
    }

    suspend fun deleteYouTubePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        writableDatabase.delete("playlist_videos", "playlist_id = ?", arrayOf(playlistId))
        writableDatabase.delete("youtube_playlists", "playlist_id = ?", arrayOf(playlistId))
    }

    suspend fun upsertPlaylistVideo(video: PlaylistVideoRow) = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val existing = readableDatabase.rawQuery(
            "SELECT is_processed, summary_ar, summary_en, extracted_words_count FROM playlist_videos WHERE video_id = ? LIMIT 1",
            arrayOf(video.videoId)
        ).use { c ->
            if (c.moveToFirst()) Triple(c.getInt(0) == 1, c.getString(1).orEmpty(), c.getString(2).orEmpty()) else null
        }
        val cv = ContentValues().apply {
            put("video_id", video.videoId)
            put("playlist_id", video.playlistId)
            put("title", video.title)
            put("description", video.description)
            put("published_at", video.publishedAt)
            put("summary_ar", video.summaryAr.ifBlank { existing?.second.orEmpty() })
            put("summary_en", video.summaryEn.ifBlank { existing?.third.orEmpty() })
            put("extracted_words_count", video.extractedWordsCount)
            put("is_processed", if (video.isProcessed || existing?.first == true) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("playlist_videos", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun getPlaylistVideos(playlistId: String): List<PlaylistVideoRow> = withContext(Dispatchers.IO) {
        ensureDatabasePrepared()
        val out = mutableListOf<PlaylistVideoRow>()
        readableDatabase.rawQuery(
            "SELECT id, video_id, playlist_id, title, description, published_at, summary_ar, summary_en, extracted_words_count, is_processed FROM playlist_videos WHERE playlist_id = ? ORDER BY published_at DESC",
            arrayOf(playlistId)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    PlaylistVideoRow(
                        id = c.getLong(0),
                        videoId = c.getString(1).orEmpty(),
                        playlistId = c.getString(2).orEmpty(),
                        title = c.getString(3).orEmpty(),
                        description = c.getString(4).orEmpty(),
                        publishedAt = c.getString(5).orEmpty(),
                        summaryAr = c.getString(6).orEmpty(),
                        summaryEn = c.getString(7).orEmpty(),
                        extractedWordsCount = c.getInt(8),
                        isProcessed = c.getInt(9) == 1
                    )
                )
            }
        }
        out
    }

    companion object {
        const val PAGE_SIZE = 30
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        attachExternalVaultWordsIfPresent(db)
    }

    fun attachExternalVaultWordsIfPresent(db: android.database.sqlite.SQLiteDatabase) {
        try {
            val extFile = java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_words.db")
            if (extFile.exists() && extFile.canRead()) {
                val count = db.compileStatement("SELECT COUNT(*) FROM words").simpleQueryForLong()
                if (count < 50000L) {
                    db.execSQL("ATTACH DATABASE '${extFile.absolutePath.replace("'", "''")}' AS vault_w")
                    db.execSQL("INSERT OR IGNORE INTO words(word, phonetic, pos, level, arabic, definition, example, source_tag) SELECT word, phonetic, pos, level, arabic, definition, example, source_tag FROM vault_w.words")
                    db.execSQL("DETACH DATABASE vault_w")
                }
            }
        } catch (_: Exception) {}
    }


    fun search9MVaultSentences(query: String, limit: Int = 25): List<Pair<String, String>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val extFile = java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_sentences.db")
        if (!extFile.exists() || !extFile.canRead()) return emptyList()
        val results = mutableListOf<Pair<String, String>>()
        val normAr = q.replace(Regex("[\u064B-\u065F\u0670]"), "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي')
        runCatching {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                extFile.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { vdb ->
                val sql = """
                    SELECT en, ar FROM sentences
                    WHERE en LIKE ? OR ar LIKE ?
                       OR REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(ar, 'أ', 'ا'), 'إ', 'ا'), 'آ', 'ا'), 'ة', 'ه'), 'ى', 'ي') LIKE ?
                    LIMIT ?
                """.trimIndent()
                vdb.rawQuery(sql, arrayOf("%$q%", "%$q%", "%$normAr%", limit.toString())).use { c ->
                    while (c.moveToNext()) {
                        results.add(c.getString(0) to c.getString(1))
                    }
                }
            }
        }
        return results
    }

}

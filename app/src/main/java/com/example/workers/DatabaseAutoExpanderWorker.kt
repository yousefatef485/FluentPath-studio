package com.example.workers

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppSettingsStore
import com.example.data.PermanentVaultStorage
import com.example.data.room.CurriculumRoomRepository
import com.example.data.room.GeoExpandedItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val EXPANDER_TAG = "DatabaseAutoExpander"

/**
 * Intelligent background WorkManager worker (runs when internet is available)
 * that incrementally expands FluentPath's local Room database:
 * 1) Fetches real mineral & rock details + real image URLs from Wikipedia PageImages REST API
 *    and Macrostrat API and persists them into Room (`geo_expanded_items`).
 * 2) Fetches real mystery & classic books from Gutendex API and adds them to Room (`books` + `book_chapters`).
 * 3) Automatically syncs the expanded database to PermanentVaultStorage (Documents/FluentPath_Vault/).
 */
class DatabaseAutoExpanderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val roomRepo = CurriculumRoomRepository(applicationContext)
        val settingsStore = AppSettingsStore(applicationContext)

        return try {
            val addedGeo = expandGeoscienceCatalog(roomRepo)
            val addedBooks = expandMysteryBooksCatalog(roomRepo)
            if (addedGeo > 0 || addedBooks > 0) {
                PermanentVaultStorage.backupNow(applicationContext, roomRepo, settingsStore)
            }
            Log.i(EXPANDER_TAG, "Auto-expansion completed: +$addedGeo geo items, +$addedBooks books")
            Result.success()
        } catch (e: Exception) {
            Log.w(EXPANDER_TAG, "DatabaseAutoExpanderWorker retryable failure: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private val SEED_MINERALS_AND_ROCKS = listOf(
            "Quartz" to "mineral",
            "Feldspar" to "mineral",
            "Calcite" to "mineral",
            "Pyrite" to "mineral",
            "Malachite" to "mineral",
            "Fluorite" to "mineral",
            "Olivine" to "mineral",
            "Azurite" to "mineral",
            "Hematite" to "mineral",
            "Obsidian" to "rock",
            "Basalt" to "rock",
            "Granite" to "rock",
            "Marble" to "rock",
            "Sandstone" to "rock"
        )

        suspend fun expandGeoscienceCatalog(
            roomRepo: CurriculumRoomRepository,
            batchLimit: Int = 4
        ): Int = withContext(Dispatchers.IO) {
            val existingNames = roomRepo.getGeoExpandedItemsOnce()
                .map { it.name.lowercase(Locale.US) }
                .toSet()
            val pending = SEED_MINERALS_AND_ROCKS
                .filter { it.first.lowercase(Locale.US) !in existingNames }
                .take(batchLimit)

            val fetched = mutableListOf<GeoExpandedItemEntity>()
            for ((name, type) in pending) {
                val item = fetchGeoItemOnline(name, type)
                if (item != null) fetched.add(item)
            }
            if (fetched.isNotEmpty()) {
                roomRepo.upsertGeoExpandedItems(fetched)
            }
            fetched.size
        }

        /**
         * On-demand search persister: whenever a user searches a mineral/rock online,
         * fetches real Wikipedia PageImages + Macrostrat data and permanently saves it to Room.
         */
        suspend fun expandSingleGeoQuery(
            context: Context,
            query: String,
            itemType: String = "mineral"
        ): GeoExpandedItemEntity? = withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.length < 3) return@withContext null
            val item = fetchGeoItemOnline(clean, itemType) ?: return@withContext null
            val repo = CurriculumRoomRepository(context.applicationContext)
            repo.upsertGeoExpandedItems(listOf(item))
            item
        }

        private fun fetchGeoItemOnline(name: String, itemType: String): GeoExpandedItemEntity? {
            val encoded = URLEncoder.encode(name.replace(" ", "_"), "UTF-8")
            var summaryEn = ""
            var imageUrl = ""
            var formulaOrCat = if (itemType == "rock") "Geological Rock" else "Mineral"

            // 1. Wikipedia REST Summary & PageImages API
            runCatching {
                val wikiText = httpGetText("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded")
                if (!wikiText.isNullOrBlank()) {
                    val obj = JSONObject(wikiText)
                    summaryEn = obj.optString("extract").take(650)
                    imageUrl = obj.optJSONObject("thumbnail")?.optString("source").orEmpty()
                    val desc = obj.optString("description")
                    if (desc.isNotBlank()) formulaOrCat = desc
                }
            }

            // 2. Macrostrat Minerals API (for chemical formula & hardness metadata)
            if (itemType == "mineral") {
                runCatching {
                    val macroQuery = URLEncoder.encode(name, "UTF-8")
                    val macroText = httpGetText("https://macrostrat.org/api/v2/defs/minerals?mineral=$macroQuery")
                    if (!macroText.isNullOrBlank()) {
                        val dataArr = JSONObject(macroText)
                            .optJSONObject("success")
                            ?.optJSONArray("data")
                        if (dataArr != null && dataArr.length() > 0) {
                            val first = dataArr.optJSONObject(0)
                            val formula = first?.optString("formula").orEmpty()
                            val mineralType = first?.optString("mineral_type").orEmpty()
                            val combined = listOf(mineralType, formula).filter { it.isNotBlank() }.joinToString(" · ")
                            if (combined.isNotBlank()) formulaOrCat = combined
                        }
                    }
                }
            }

            if (summaryEn.isBlank() && imageUrl.isBlank()) return null

            val safeId = "geo_exp_${name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}"
            return GeoExpandedItemEntity(
                id = safeId,
                name = name,
                itemType = itemType,
                formulaOrCategory = formulaOrCat,
                summaryEn = summaryEn.ifBlank { "Verified geological entry from Macrostrat & Wikipedia." },
                summaryAr = "تم حفظ بيانات $name تلقائياً في قاعدة بياناتك المحلية ($formulaOrCat).",
                imageUrl = imageUrl,
                sourceApi = "wikipedia+macrostrat"
            )
        }

        /**
         * Fetches classic mystery & literature summaries from Gutendex API and persists them into Room.
         */
        suspend fun expandMysteryBooksCatalog(
            roomRepo: CurriculumRoomRepository,
            limit: Int = 3
        ): Int = withContext(Dispatchers.IO) {
            val raw = runCatching {
                httpGetText("https://gutendex.com/books/?topic=mystery&languages=en")
            }.getOrNull() ?: return@withContext 0

            val results = runCatching { JSONObject(raw).optJSONArray("results") }.getOrNull()
                ?: return@withContext 0

            var added = 0
            for (i in 0 until results.length()) {
                if (added >= limit) break
                val item = results.optJSONObject(i) ?: continue
                val gId = item.optInt("id", 0)
                if (gId <= 0) continue
                val bookId = "gutendex_$gId"
                if (roomRepo.getBookById(bookId) != null) continue

                val title = item.optString("title").trim()
                if (title.isBlank()) continue
                val authorsArr = item.optJSONArray("authors")
                val author = authorsArr?.optJSONObject(0)?.optString("name").orEmpty().ifBlank { "Classic Author" }
                val subjectsArr = item.optJSONArray("subjects")
                val subjects = buildList {
                    if (subjectsArr != null) {
                        for (s in 0 until minOf(3, subjectsArr.length())) {
                            add(subjectsArr.optString(s))
                        }
                    }
                }.joinToString(" · ")

                val summaryIntro = buildString {
                    appendLine("$title by $author.")
                    appendLine()
                    appendLine("This classic mystery title was automatically discovered and added to your offline FluentPath library from Project Gutenberg (Gutendex).")
                    if (subjects.isNotBlank()) {
                        appendLine()
                        appendLine("Key literary themes and mystery elements include: $subjects.")
                    }
                    appendLine()
                    appendLine("Read sentence by sentence, tap any unfamiliar word for instant pronunciation and Arabic translation, or press Play for continuous audio narration with automatic page turns.")
                }

                // Try fetching a clean plain-text opening excerpt if available
                val formats = item.optJSONObject("formats")
                val txtUrl = formats?.optString("text/plain; charset=utf-8").orEmpty()
                    .ifBlank { formats?.optString("text/plain; charset=us-ascii").orEmpty() }
                val chapterText = if (txtUrl.startsWith("https://")) {
                    val excerpt = runCatching { httpGetText(txtUrl, maxChars = 4800) }.getOrNull()
                        ?.replace("\r\n", "\n")
                        ?.trim()
                    if (!excerpt.isNullOrBlank() && excerpt.length > 350) {
                        "$summaryIntro\n\n---\n\n$excerpt"
                    } else summaryIntro
                } else summaryIntro

                val chapters = CurriculumRoomRepository.splitTextIntoChapters(chapterText, maxCharsPerChapter = 2200)
                roomRepo.saveBookWithChapters(
                    title = title.take(72),
                    author = author.take(48),
                    category = "غموض وكلاسيكيات · Gutendex",
                    level = "B2",
                    descriptionAr = "رواية غموض كلاسيكية أُضيفت تلقائياً من مكتبة Gutendex العالمية للقراءة الأوفلاين.",
                    chapters = chapters,
                    source = "gutendex",
                    coverEmoji = "🕵️",
                    customId = bookId
                )
                added++
            }
            added
        }

        private fun httpGetText(urlString: String, maxChars: Int = 64_000): String? {
            var conn: HttpURLConnection? = null
            return try {
                conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "FluentPathAndroid/2.0 (Educational App)")
                    setRequestProperty("Accept", "application/json, text/plain")
                }
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { reader ->
                        val buf = CharArray(2048)
                        val sb = StringBuilder()
                        while (sb.length < maxChars) {
                            val read = reader.read(buf)
                            if (read <= 0) break
                            sb.append(buf, 0, minOf(read, maxChars - sb.length))
                        }
                        sb.toString()
                    }
                } else null
            } catch (e: Exception) {
                Log.d(EXPANDER_TAG, "HTTP GET failed for $urlString: ${e.message}")
                null
            } finally {
                conn?.disconnect()
            }
        }
    }
}

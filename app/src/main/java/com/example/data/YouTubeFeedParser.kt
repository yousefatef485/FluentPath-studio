package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

data class ParsedYouTubePlaylistFeed(
    val playlistId: String,
    val title: String,
    val channelName: String,
    val videos: List<PlaylistVideoRow>
)

object YouTubeFeedParser {

    fun extractPlaylistId(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""
        val match = Regex("[?&]list=([A-Za-z0-9_-]+)").find(trimmed)
        if (match != null) return match.groupValues[1]
        if (Regex("^[A-Za-z0-9_-]{10,64}$").matches(trimmed)) return trimmed
        return ""
    }

    suspend fun fetchPlaylistFeed(rawPlaylistId: String): Result<ParsedYouTubePlaylistFeed> = withContext(Dispatchers.IO) {
        val playlistId = extractPlaylistId(rawPlaylistId)
        if (playlistId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Invalid YouTube Playlist URL or ID."))
        }
        return@withContext try {
            val url = URL("https://www.youtube.com/feeds/videos.xml?playlist_id=$playlistId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "FluentPathAndroid/1.0")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(Exception("YouTube feed returned HTTP $code"))
            }
            val xml = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            Result.success(parseAtomXml(playlistId, xml))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPublicTimedTextCaptions(videoId: String): String = withContext(Dispatchers.IO) {
        return@withContext try {
            val url = URL("https://video.google.com/timedtext?lang=en&v=$videoId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext ""
            }
            val xml = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (!xml.contains("<text")) return@withContext ""
            val plain = xml
                .replace(Regex("<[^>]+>"), " ")
                .replace("&#39;", "'")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace(Regex("\\s+"), " ")
                .trim()
            plain.take(3500)
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseAtomXml(playlistId: String, xml: String): ParsedYouTubePlaylistFeed {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var feedTitle = "YouTube Playlist"
        var feedAuthor = ""
        val videos = mutableListOf<PlaylistVideoRow>()

        var inEntry = false
        var currentTag = ""
        var videoId = ""
        var videoTitle = ""
        var videoDesc = ""
        var published = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "entry") {
                        inEntry = true
                        videoId = ""
                        videoTitle = ""
                        videoDesc = ""
                        published = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        if (!inEntry) {
                            when (currentTag) {
                                "title" -> if (feedTitle == "YouTube Playlist") feedTitle = text
                                "name" -> if (feedAuthor.isBlank()) feedAuthor = text
                            }
                        } else {
                            when (currentTag) {
                                "videoId" -> videoId = text
                                "title" -> if (videoTitle.isBlank()) videoTitle = text
                                "description" -> if (videoDesc.isBlank()) videoDesc = text
                                "published" -> if (published.isBlank()) published = text
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        if (videoId.isNotBlank() && videoTitle.isNotBlank()) {
                            videos.add(
                                PlaylistVideoRow(
                                    id = 0L,
                                    videoId = videoId,
                                    playlistId = playlistId,
                                    title = videoTitle,
                                    description = videoDesc.take(1200),
                                    publishedAt = published,
                                    summaryAr = "",
                                    summaryEn = "",
                                    extractedWordsCount = 0,
                                    isProcessed = false
                                )
                            )
                        }
                        inEntry = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        return ParsedYouTubePlaylistFeed(
            playlistId = playlistId,
            title = feedTitle,
            channelName = feedAuthor,
            videos = videos
        )
    }
}

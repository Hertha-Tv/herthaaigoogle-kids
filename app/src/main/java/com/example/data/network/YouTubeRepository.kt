package com.example.data.network

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.URLEncoder

data class YouTubeVideoItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationOrDate: String,
    val category: String
)

data class YouTubeHistoryItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String
)

class YouTubeRepository {
    private val client = HttpClientProvider.client

    // Public official channel RSS feeds (no API key required)
    private val categoryChannels = mapOf(
        "Empfohlen" to listOf(
            "UC5NOEUbkLheQcaaRldYW5GA" to "tagesschau",
            "UCn0Q39W2k9aR67nM6nZ7g6A" to "ARTEde"
        ),
        "Trends" to listOf(
            "UC5NOEUbkLheQcaaRldYW5GA" to "tagesschau"
        ),
        "Sport" to listOf(
            "UCdR9b7l2d2kY6P4-2nV-4aA" to "Sportschau"
        ),
        "Nachrichten" to listOf(
            "UC5NOEUbkLheQcaaRldYW5GA" to "tagesschau"
        ),
        "Doku" to listOf(
            "UCn0Q39W2k9aR67nM6nZ7g6A" to "ARTEde"
        )
    )

    suspend fun searchOrRecommend(
        query: String,
        category: String,
        recentSearches: List<String> = emptyList()
    ): List<YouTubeVideoItem> = withContext(Dispatchers.IO) {
        if (query.isNotBlank()) {
            return@withContext searchVideos(query.trim(), category)
        }

        if (category == "Empfohlen" && recentSearches.isNotEmpty()) {
            val combined = LinkedHashMap<String, YouTubeVideoItem>()
            for (term in recentSearches.take(2)) {
                val items = searchVideos(term, "Empfohlen")
                for (v in items) {
                    combined.putIfAbsent(v.videoId, v)
                }
            }
            val trending = searchVideos("Top Videos Highlights Technik Musik Doku Deutsch", "Empfohlen")
            for (v in trending) {
                combined.putIfAbsent(v.videoId, v)
            }
            if (combined.isNotEmpty()) {
                return@withContext combined.values.take(18)
            }
        }

        searchVideos("", category)
    }

    suspend fun searchVideos(query: String, category: String): List<YouTubeVideoItem> =
        withContext(Dispatchers.IO) {
            val effectiveQuery = when {
                query.isNotBlank() -> query.trim()
                category == "Empfohlen" -> "Beliebte Videos Technik Musik Kino Doku Deutsch"
                category == "Trends" -> "YouTube Trends Deutschland Polen 2026"
                category == "Musik" -> "Musik Live Session Charts 4K"
                category == "Sport" -> "Sport Highlights Fußball Tennis Motorsport"
                category == "Nachrichten" -> "Aktuelle Nachrichten Live Deutsch"
                category == "Gaming" -> "Gaming Gameplay Reviews 4K Deutsch"
                category == "Doku" -> "Dokumentation HD Deutsch ARTE"
                category == "Filme & Trailer" -> "Neue Kino Trailer 2026 Deutsch"
                else -> "$category Deutsch"
            }

            val ytResults = fetchFromYouTubeWebSearch(effectiveQuery, category)
            if (ytResults.isNotEmpty()) return@withContext ytResults

            val pipedResults = fetchFromPipedSearch(effectiveQuery, category)
            if (pipedResults.isNotEmpty()) return@withContext pipedResults

            val channelId = categoryChannels[category]?.firstOrNull()?.first
                ?: "UC5NOEUbkLheQcaaRldYW5GA"
            fetchFromYouTubeRss(channelId, category)
        }

    private fun fetchFromYouTubeWebSearch(query: String, category: String): List<YouTubeVideoItem> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/results?search_query=$encoded&hl=de&gl=DE")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                )
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val html = resp.body?.string().orEmpty()
                val marker = "var ytInitialData = "
                val startIdx = html.indexOf(marker)
                if (startIdx == -1) return emptyList()
                val jsonStart = startIdx + marker.length
                val endIdx = html.indexOf(";</script>", jsonStart)
                if (endIdx == -1) return emptyList()

                val root = JSONObject(html.substring(jsonStart, endIdx))
                val sections = root
                    .optJSONObject("contents")
                    ?.optJSONObject("twoColumnSearchResultsRenderer")
                    ?.optJSONObject("primaryContents")
                    ?.optJSONObject("sectionListRenderer")
                    ?.optJSONArray("contents")
                    ?: return emptyList()

                val videos = mutableListOf<YouTubeVideoItem>()
                for (s in 0 until sections.length()) {
                    val items = sections.optJSONObject(s)
                        ?.optJSONObject("itemSectionRenderer")
                        ?.optJSONArray("contents") ?: continue
                    for (i in 0 until items.length()) {
                        val vr = items.optJSONObject(i)?.optJSONObject("videoRenderer") ?: continue
                        val vid = vr.optString("videoId")
                        if (vid.isBlank()) continue
                        val title = extractRunsText(vr.optJSONObject("title"))
                        val channel = extractRunsText(vr.optJSONObject("ownerText"))
                            .ifBlank { "YouTube" }
                        val lengthText = vr.optJSONObject("lengthText")
                            ?.optString("simpleText")
                            ?.ifBlank { "Video" } ?: "LIVE"
                        videos.add(
                            YouTubeVideoItem(
                                videoId = vid,
                                title = title.ifBlank { "YouTube Video" },
                                channelName = channel,
                                thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                                durationOrDate = lengthText,
                                category = category
                            )
                        )
                        if (videos.size >= 18) break
                    }
                    if (videos.size >= 18) break
                }
                videos
            }
        }.getOrElse { emptyList() }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString()
    }

    private fun fetchFromPipedSearch(query: String, category: String): List<YouTubeVideoItem> {
        val hosts = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de"
        )
        val encoded = URLEncoder.encode(query, "UTF-8")
        for (host in hosts) {
            val result = runCatching {
                val req = Request.Builder().url("$host/search?q=$encoded&filter=videos").build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val arr = obj.optJSONArray("items") ?: JSONArray()
                    val list = mutableListOf<YouTubeVideoItem>()
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val url = item.optString("url")
                        val vid = url.substringAfter("v=", "").substringBefore("&")
                        if (vid.isBlank()) continue
                        val secs = item.optLong("duration", 0L)
                        val durLabel = if (secs > 0) "${secs / 60}:${(secs % 60).toString().padStart(2, '0')}" else "LIVE"
                        list.add(
                            YouTubeVideoItem(
                                videoId = vid,
                                title = item.optString("title", "YouTube Video"),
                                channelName = item.optString("uploaderName", "YouTube"),
                                thumbnailUrl = item.optString("thumbnail").ifBlank {
                                    "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                                },
                                durationOrDate = durLabel,
                                category = category
                            )
                        )
                    }
                    list
                }
            }.getOrElse { emptyList() }
            if (result.isNotEmpty()) return result
        }
        return emptyList()
    }

    private fun fetchFromYouTubeRss(channelId: String, category: String): List<YouTubeVideoItem> {
        return runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val stream = resp.body?.byteStream() ?: return emptyList()
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, null)

                val list = mutableListOf<YouTubeVideoItem>()
                var inEntry = false
                var tag = ""
                var videoId = ""
                var title = ""
                var author = ""
                var published = ""

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            tag = parser.name ?: ""
                            if (tag == "entry") {
                                inEntry = true
                                videoId = ""
                                title = ""
                                author = ""
                                published = ""
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inEntry) {
                                val text = parser.text?.trim().orEmpty()
                                when (tag) {
                                    "yt:videoId" -> videoId += text
                                    "title" -> title += text
                                    "name" -> author += text
                                    "published" -> published += text
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "entry" && inEntry) {
                                if (videoId.isNotBlank()) {
                                    list.add(
                                        YouTubeVideoItem(
                                            videoId = videoId,
                                            title = title,
                                            channelName = author.ifBlank { "YouTube" },
                                            thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                                            durationOrDate = published.take(10),
                                            category = category
                                        )
                                    )
                                }
                                inEntry = false
                            }
                            tag = ""
                        }
                    }
                    event = parser.next()
                }
                list
            }
        }.getOrElse { emptyList() }
    }
}

package com.example.data.network

import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

data class EnrichedMediaMetadata(
    val imdbId: String = "",
    val imdbRating: String = "",
    val posterUrl: String = "",
    val plot: String = "",
    val releaseYear: String = ""
)

class MetadataEnricher {
    private val client = HttpClientProvider.client

    suspend fun enrichItem(channel: ChannelEntity): EnrichedMediaMetadata? = withContext(Dispatchers.IO) {
        val rawTitle = if (channel.contentType == ContentType.SERIES && channel.seriesName.isNotBlank()) {
            channel.seriesName
        } else {
            channel.name
        }
        val cleanTitle = rawTitle
            .replace(Regex("""\(\d{4}\)"""), "")
            .replace(Regex("""[Ss]\d{1,2}[Ee]\d{1,3}.*"""), "")
            .replace(Regex("""\b(1080p|720p|4K|UHD|HD|HEVC|GER|DE)\b""", RegexOption.IGNORE_CASE), "")
            .trim()

        if (cleanTitle.isBlank()) return@withContext null

        if (channel.contentType == ContentType.SERIES) {
            fetchFromTvMaze(cleanTitle) ?: fetchFromItunes(cleanTitle)
        } else {
            fetchFromItunes(cleanTitle) ?: fetchFromTvMaze(cleanTitle)
        }
    }

    private fun fetchFromTvMaze(query: String): EnrichedMediaMetadata? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://api.tvmaze.com/singlesearch/shows?q=$encoded")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val externals = json.optJSONObject("externals")
                val imdb = externals?.optString("imdb").orEmpty()
                val rating = json.optJSONObject("rating")?.optDouble("average")
                    ?.takeIf { !it.isNaN() && it > 0.0 }
                    ?.let { "%.1f".format(it) }
                    .orEmpty()
                val poster = json.optJSONObject("image")?.optString("medium").orEmpty()
                val summary = json.optString("summary")
                    .replace(Regex("<[^>]*>"), "")
                    .trim()
                val year = json.optString("premiered").take(4)

                EnrichedMediaMetadata(
                    imdbId = imdb,
                    imdbRating = rating,
                    posterUrl = poster,
                    plot = summary,
                    releaseYear = year
                )
            }
        }.getOrNull()
    }

    private fun fetchFromItunes(query: String): EnrichedMediaMetadata? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://itunes.apple.com/search?term=$encoded&media=movie&country=de&limit=1")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return null
                if (results.length() == 0) return null
                val obj = results.getJSONObject(0)
                val poster = obj.optString("artworkUrl100").replace("100x100", "400x400")
                val plot = obj.optString("longDescription").ifBlank { obj.optString("shortDescription") }
                val year = obj.optString("releaseDate").take(4)
                EnrichedMediaMetadata(
                    posterUrl = poster,
                    plot = plot,
                    releaseYear = year
                )
            }
        }.getOrNull()
    }
}

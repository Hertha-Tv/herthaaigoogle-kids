package com.example.data.network

import android.content.Context
import android.net.Uri
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.HerthaDao
import com.example.data.local.IptvProviderEntity
import com.example.data.local.ProviderType
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class IptvRepository(
    private val context: Context,
    private val dao: HerthaDao
) {
    private val client = HttpClientProvider.client

    private val enricher = MetadataEnricher()

    suspend fun ensureInitialData() = withContext(Dispatchers.IO) {
        val existingProviders = dao.getProvidersOnce()
        if (existingProviders.isEmpty()) {
            val starterProviderId = dao.insertProvider(
                IptvProviderEntity(
                    name = "Öffentliche Sender & Mediathek (Starter)",
                    type = ProviderType.STARTER,
                    url = "builtin://public-de-v3",
                    lastSyncMillis = System.currentTimeMillis(),
                    channelCount = 6,
                    vodCount = 2,
                    seriesCount = 1,
                    isEnabled = true
                )
            )
            dao.insertChannels(IptvParser.starterPublicChannels(starterProviderId))
            dao.insertEpgPrograms(IptvParser.starterEpgPrograms())
        } else {
            val oldStarter = existingProviders.firstOrNull {
                it.type == ProviderType.STARTER && it.url != "builtin://public-de-v3"
            }
            if (oldStarter != null) {
                dao.deleteChannelsByProvider(oldStarter.id)
                dao.insertChannels(IptvParser.starterPublicChannels(oldStarter.id))
                dao.updateProvider(
                    oldStarter.copy(
                        url = "builtin://public-de-v3",
                        channelCount = 6,
                        vodCount = 2,
                        seriesCount = 1
                    )
                )
            }
        }
    }

    suspend fun ensureDefaultProfile() = withContext(Dispatchers.IO) {
        // Keine Standard-User mehr vorinstallieren. Falls keine User existieren, wird der Profil-Erstellungsdialog erzwungen.
    }

    suspend fun enrichMissingMetadata(items: List<ChannelEntity>) = withContext(Dispatchers.IO) {
        val candidates = items.filter {
            (it.contentType == ContentType.MOVIE || it.contentType == ContentType.SERIES) &&
                (it.logoUrl.isBlank() || (it.imdbId.isBlank() && it.imdbRating.isBlank()))
        }.take(20)
        for (item in candidates) {
            val meta = enricher.enrichItem(item) ?: continue
            dao.updateChannelMetadata(
                channelId = item.id,
                imdbId = meta.imdbId,
                imdbRating = meta.imdbRating,
                posterUrl = meta.posterUrl,
                plot = meta.plot,
                year = meta.releaseYear
            )
        }
    }

    suspend fun importM3uFromUrl(
        name: String,
        url: String,
        epgUrl: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = url.trim()
            val request = Request.Builder().url(cleanUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: M3U-Download fehlgeschlagen")
                }
                val body = response.body ?: error("Leere Antwort vom M3U-Server")
                val providerId = dao.insertProvider(
                    IptvProviderEntity(
                        name = name.ifBlank { "M3U Playlist" },
                        type = ProviderType.M3U,
                        url = cleanUrl,
                        epgUrl = epgUrl.trim(),
                        lastSyncMillis = System.currentTimeMillis()
                    )
                )
                val parsed = IptvParser.parseM3uStream(body.byteStream(), providerId)
                if (parsed.isEmpty()) {
                    dao.deleteProvider(providerId)
                    error("Keine gültigen Sender in der M3U-Datei gefunden.")
                }
                dao.insertChannels(parsed)
                updateProviderCounts(providerId, parsed)

                if (epgUrl.isNotBlank()) {
                    runCatching { importXmlTvFromUrl(epgUrl.trim()) }
                }
                parsed.size
            }
        }
    }

    suspend fun importM3uFromUri(name: String, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Datei konnte nicht geöffnet werden")
            val providerId = dao.insertProvider(
                IptvProviderEntity(
                    name = name.ifBlank { "Lokale M3U" },
                    type = ProviderType.M3U,
                    url = uri.toString(),
                    lastSyncMillis = System.currentTimeMillis()
                )
            )
            val parsed = input.use { IptvParser.parseM3uStream(it, providerId) }
            if (parsed.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Keine gültigen Sender in der lokalen M3U gefunden.")
            }
            dao.insertChannels(parsed)
            updateProviderCounts(providerId, parsed)
            parsed.size
        }
    }

    suspend fun importXtreamAccount(
        name: String,
        serverUrl: String,
        username: String,
        password: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val base = serverUrl.trim().trimEnd('/')
            val user = username.trim()
            val pass = password.trim()
            val apiBase = "$base/player_api.php?username=$user&password=$pass"

            // 1. Live categories map
            val liveCatMap = fetchCategoryMap("$apiBase&action=get_live_categories")
            val vodCatMap = fetchCategoryMap("$apiBase&action=get_vod_categories")
            val seriesCatMap = fetchCategoryMap("$apiBase&action=get_series_categories")

            val providerId = dao.insertProvider(
                IptvProviderEntity(
                    name = name.ifBlank { "Xtream: $user" },
                    type = ProviderType.XTREAM,
                    url = base,
                    username = user,
                    password = pass,
                    epgUrl = "$base/xmltv.php?username=$user&password=$pass",
                    lastSyncMillis = System.currentTimeMillis()
                )
            )

            val allChannels = mutableListOf<ChannelEntity>()

            // 2. Live streams
            val liveJson = fetchJsonString("$apiBase&action=get_live_streams")
            if (liveJson != null && liveJson.startsWith("[")) {
                val arr = JSONArray(liveJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val streamId = obj.optString("stream_id")
                    if (streamId.isBlank()) continue
                    val catId = obj.optString("category_id")
                    val group = liveCatMap[catId] ?: "Live TV"
                    allChannels.add(
                        ChannelEntity(
                            providerId = providerId,
                            streamId = streamId,
                            name = obj.optString("name", "Sender $streamId"),
                            groupTitle = StreamingWorlds.normalizeCategory(group),
                            isAdultLocked = StreamingWorlds.isAdultContent(group, obj.optString("name")),
                            logoUrl = obj.optString("stream_icon"),
                            streamUrl = "$base/live/$user/$pass/$streamId.ts",
                            epgChannelId = obj.optString("epg_channel_id"),
                            contentType = ContentType.LIVE
                        )
                    )
                }
            }

            // 3. VOD Movies
            val vodJson = fetchJsonString("$apiBase&action=get_vod_streams")
            if (vodJson != null && vodJson.startsWith("[")) {
                val arr = JSONArray(vodJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val streamId = obj.optString("stream_id")
                    if (streamId.isBlank()) continue
                    val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val catId = obj.optString("category_id")
                    allChannels.add(
                        ChannelEntity(
                            providerId = providerId,
                            streamId = streamId,
                            name = obj.optString("name", "Film $streamId"),
                            groupTitle = StreamingWorlds.normalizeCategory(vodCatMap[catId] ?: "Filme"),
                            isAdultLocked = StreamingWorlds.isAdultContent(vodCatMap[catId] ?: "Filme", obj.optString("name")),
                            logoUrl = obj.optString("stream_icon"),
                            streamUrl = "$base/movie/$user/$pass/$streamId.$ext",
                            contentType = ContentType.MOVIE,
                            rating = obj.optString("rating"),
                            releaseYear = obj.optString("year")
                        )
                    )
                }
            }

            // 4. Series catalog (top entries)
            val seriesJson = fetchJsonString("$apiBase&action=get_series")
            if (seriesJson != null && seriesJson.startsWith("[")) {
                val arr = JSONArray(seriesJson)
                val limit = minOf(arr.length(), 120)
                for (i in 0 until limit) {
                    val obj = arr.getJSONObject(i)
                    val seriesId = obj.optString("series_id")
                    if (seriesId.isBlank()) continue
                    val catId = obj.optString("category_id")
                    val seriesTitle = obj.optString("name", "Serie $seriesId")
                    allChannels.add(
                        ChannelEntity(
                            providerId = providerId,
                            streamId = seriesId,
                            name = "$seriesTitle S01E01",
                            groupTitle = StreamingWorlds.normalizeCategory(seriesCatMap[catId] ?: "Serien"),
                            isAdultLocked = StreamingWorlds.isAdultContent(seriesCatMap[catId] ?: "Serien", seriesTitle),
                            logoUrl = obj.optString("cover"),
                            streamUrl = "$base/series/$user/$pass/$seriesId.mp4",
                            contentType = ContentType.SERIES,
                            seriesName = seriesTitle,
                            seasonNumber = 1,
                            episodeNumber = 1,
                            plot = obj.optString("plot"),
                            rating = obj.optString("rating"),
                            releaseYear = obj.optString("releaseDate").take(4)
                        )
                    )
                }
            }

            if (allChannels.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Xtream-Zugang ergab keine Streams. Zugangsdaten prüfen.")
            }

            dao.insertChannels(allChannels)
            updateProviderCounts(providerId, allChannels)
            runCatching { importXmlTvFromUrl("$base/xmltv.php?username=$user&password=$pass") }
            allChannels.size
        }
    }

    suspend fun importStalkerPortal(
        name: String,
        portalUrl: String,
        macAddress: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val base = portalUrl.trim().trimEnd('/')
            val mac = macAddress.trim().uppercase()
            val portalEndpoint = if (base.endsWith(".php")) base else "$base/portal.php"

            val handshakeReq = Request.Builder()
                .url("$portalEndpoint?type=stb&action=handshake&token=&JsHttpRequest=1-xml")
                .header("Cookie", "mac=$mac; stb_lang=de; timezone=Europe/Berlin")
                .build()

            val token = client.newCall(handshakeReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Stalker Handshake fehlgeschlagen (HTTP ${resp.code})")
                val text = resp.body?.string().orEmpty()
                val js = JSONObject(text).optJSONObject("js")
                js?.optString("token").orEmpty()
            }
            if (token.isBlank()) error("Kein Stalker-Token erhalten. MAC/URL prüfen.")

            val channelsReq = Request.Builder()
                .url("$portalEndpoint?type=itv&action=get_all_channels&JsHttpRequest=1-xml")
                .header("Authorization", "Bearer $token")
                .header("Cookie", "mac=$mac; stb_lang=de; timezone=Europe/Berlin")
                .build()

            val providerId = dao.insertProvider(
                IptvProviderEntity(
                    name = name.ifBlank { "Stalker Portal" },
                    type = ProviderType.STALKER,
                    url = base,
                    macAddress = mac,
                    lastSyncMillis = System.currentTimeMillis()
                )
            )

            val parsed = client.newCall(channelsReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val dataArr = JSONObject(text).optJSONObject("js")?.optJSONArray("data") ?: JSONArray()
                val list = mutableListOf<ChannelEntity>()
                for (i in 0 until dataArr.length()) {
                    val obj = dataArr.getJSONObject(i)
                    val cmd = obj.optString("cmd").removePrefix("ffmpeg ").trim()
                    if (cmd.isBlank()) continue
                    list.add(
                        ChannelEntity(
                            providerId = providerId,
                            streamId = obj.optString("id"),
                            name = obj.optString("name", "Stalker TV"),
                            groupTitle = StreamingWorlds.normalizeCategory(obj.optString("tv_genre_id", "Stalker TV")),
                            isAdultLocked = StreamingWorlds.isAdultContent(obj.optString("tv_genre_id", "Stalker TV"), obj.optString("name", "Stalker TV")),
                            logoUrl = obj.optString("logo"),
                            streamUrl = cmd,
                            contentType = ContentType.LIVE
                        )
                    )
                }
                list
            }

            if (parsed.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Keine Sender vom Stalker-Portal erhalten.")
            }
            dao.insertChannels(parsed)
            updateProviderCounts(providerId, parsed)
            parsed.size
        }
    }

    suspend fun importXmlTvFromUrl(epgUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(epgUrl.trim()).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("XMLTV HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Leere EPG-Antwort")
                val programs = IptvParser.parseXmlTvStream(stream)
                if (programs.isNotEmpty()) {
                    dao.deleteOldEpg(System.currentTimeMillis() - 86_400_000L)
                    dao.deleteFutureEpg(System.currentTimeMillis() + 2 * 86_400_000L)
                    dao.insertEpgPrograms(programs)
                }
                programs.size
            }
        }
    }

    suspend fun refreshProvider(provider: IptvProviderEntity): Result<Int> {
        dao.deleteChannelsByProvider(provider.id)
        dao.deleteProvider(provider.id)
        return when (provider.type) {
            ProviderType.M3U -> importM3uFromUrl(provider.name, provider.url, provider.epgUrl)
            ProviderType.XTREAM -> importXtreamAccount(provider.name, provider.url, provider.username, provider.password)
            ProviderType.STALKER -> importStalkerPortal(provider.name, provider.url, provider.macAddress)
            ProviderType.STARTER -> {
                val id = dao.insertProvider(provider.copy(id = 0, lastSyncMillis = System.currentTimeMillis()))
                val starter = IptvParser.starterPublicChannels(id)
                dao.insertChannels(starter)
                dao.insertEpgPrograms(IptvParser.starterEpgPrograms())
                Result.success(starter.size)
            }
        }
    }

    suspend fun deleteProvider(providerId: Long) = withContext(Dispatchers.IO) {
        dao.deleteChannelsByProvider(providerId)
        dao.deleteProvider(providerId)
    }

    private suspend fun updateProviderCounts(providerId: Long, channels: List<ChannelEntity>) {
        val providers = dao.getProvidersOnce()
        val p = providers.firstOrNull { it.id == providerId } ?: return
        dao.updateProvider(
            p.copy(
                lastSyncMillis = System.currentTimeMillis(),
                channelCount = channels.count { it.contentType == ContentType.LIVE },
                vodCount = channels.count { it.contentType == ContentType.MOVIE },
                seriesCount = channels.count { it.contentType == ContentType.SERIES }
            )
        )
    }

    private fun fetchJsonString(url: String): String? {
        return runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()?.trim()
            }
        }.getOrNull()
    }

    private fun fetchCategoryMap(url: String): Map<String, String> {
        val raw = fetchJsonString(url) ?: return emptyMap()
        if (!raw.startsWith("[")) return emptyMap()
        val map = mutableMapOf<String, String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("category_id")
                val name = obj.optString("category_name")
                if (id.isNotBlank() && name.isNotBlank()) {
                    map[id] = name
                }
            }
        }
        return map
    }
}

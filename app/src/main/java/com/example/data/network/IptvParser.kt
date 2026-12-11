package com.example.data.network

import android.util.Xml
import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object IptvParser {

    private val tvgIdRegex = Regex("""tvg-id="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val tvgNameRegex = Regex("""tvg-name="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val tvgLogoRegex = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val groupTitleRegex = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val seasonEpisodeRegex = Regex("""[Ss](\d{1,2})[Ee](\d{1,3})""")

    fun parseM3uStream(
        inputStream: InputStream,
        providerId: Long
    ): List<ChannelEntity> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val results = mutableListOf<ChannelEntity>()

        var currentExtInf: String? = null
        var currentGroupOverride: String? = null

        reader.useLines { lines ->
            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isEmpty()) continue

                when {
                    line.startsWith("#EXTINF:", ignoreCase = true) -> {
                        currentExtInf = line
                    }
                    line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        currentGroupOverride = line.substringAfter(":").trim()
                    }
                    !line.startsWith("#") && (
                        line.startsWith("http://", ignoreCase = true) ||
                            line.startsWith("https://", ignoreCase = true) ||
                            line.startsWith("rtsp://", ignoreCase = true) ||
                            line.startsWith("rtmp://", ignoreCase = true) ||
                            line.startsWith("udp://", ignoreCase = true)
                        ) -> {
                        val extInf = currentExtInf
                        if (extInf != null) {
                            val entity = buildChannelFromExtInf(
                                extInf = extInf,
                                streamUrl = line,
                                providerId = providerId,
                                groupOverride = currentGroupOverride
                            )
                            results.add(entity)
                        }
                        currentExtInf = null
                        currentGroupOverride = null
                    }
                }
            }
        }
        return results
    }

    private fun buildChannelFromExtInf(
        extInf: String,
        streamUrl: String,
        providerId: Long,
        groupOverride: String?
    ): ChannelEntity {
        val displayTitle = extInf.substringAfterLast(",", "").trim()
        val tvgId = tvgIdRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val tvgName = tvgNameRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val tvgLogo = tvgLogoRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val groupTitle = groupOverride?.takeIf { it.isNotBlank() }
            ?: groupTitleRegex.find(extInf)?.groupValues?.getOrNull(1)?.trim()
                ?.takeIf { it.isNotBlank() }
            ?: "Allgemein"

        val finalName = displayTitle.ifBlank { tvgName.ifBlank { "Unbekannter Sender" } }
        val lowerUrl = streamUrl.lowercase(Locale.ROOT)
        val lowerGroup = groupTitle.lowercase(Locale.ROOT)
        val seMatch = seasonEpisodeRegex.find(finalName)

        val contentType = when {
            seMatch != null || lowerUrl.contains("/series/") || lowerGroup.contains("serie") || lowerGroup.contains("series") ->
                ContentType.SERIES
            lowerUrl.contains("/movie/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") ||
                lowerUrl.endsWith(".avi") || lowerGroup.contains("film") || lowerGroup.contains("vod") || lowerGroup.contains("kino") ->
                ContentType.MOVIE
            else -> ContentType.LIVE
        }

        val seriesName = if (contentType == ContentType.SERIES && seMatch != null) {
            finalName.substring(0, seMatch.range.first).trim().trimEnd('-', ':').ifBlank { finalName }
        } else {
            ""
        }
        val seasonNum = seMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val episodeNum = seMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0

        return ChannelEntity(
            providerId = providerId,
            streamId = tvgId.ifBlank { finalName.hashCode().toString() },
            name = finalName,
            groupTitle = StreamingWorlds.normalizeCategory(groupTitle),
            logoUrl = tvgLogo,
            streamUrl = streamUrl,
            epgChannelId = tvgId,
            contentType = contentType,
            seriesName = seriesName,
            seasonNumber = seasonNum,
            episodeNumber = episodeNum,
            isAdultLocked = StreamingWorlds.isAdultContent(groupTitle, finalName)
        )
    }

    fun parseXmlTvStream(inputStream: InputStream): List<EpgProgramEntity> {
        val programs = mutableListOf<EpgProgramEntity>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var currentChannelId = ""
        var currentStart = 0L
        var currentStop = 0L
        var currentTitle = ""
        var currentDesc = ""
        var currentCategory = ""
        var inProgramme = false
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name ?: ""
                    if (currentTag.equals("programme", ignoreCase = true)) {
                        inProgramme = true
                        currentChannelId = parser.getAttributeValue(null, "channel") ?: ""
                        currentStart = parseXmlTvDate(parser.getAttributeValue(null, "start"))
                        currentStop = parseXmlTvDate(parser.getAttributeValue(null, "stop"))
                        currentTitle = ""
                        currentDesc = ""
                        currentCategory = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when {
                                currentTag.equals("title", ignoreCase = true) -> currentTitle += text
                                currentTag.equals("desc", ignoreCase = true) -> currentDesc += text
                                currentTag.equals("category", ignoreCase = true) -> currentCategory += text
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("programme", ignoreCase = true) && inProgramme) {
                        if (currentChannelId.isNotBlank() && currentTitle.isNotBlank() && currentStop > currentStart) {
                            programs.add(
                                EpgProgramEntity(
                                    epgChannelId = currentChannelId,
                                    title = currentTitle,
                                    description = currentDesc,
                                    startTimeMillis = currentStart,
                                    endTimeMillis = currentStop,
                                    category = currentCategory
                                )
                            )
                        }
                        inProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return programs
    }

    private fun parseXmlTvDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        val formats = listOf(
            "yyyyMMddHHmmss Z",
            "yyyyMMddHHmmssZ",
            "yyyyMMddHHmmss"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (!pattern.contains("Z")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    fun starterPublicChannels(providerId: Long): List<ChannelEntity> = listOf(
        ChannelEntity(
            providerId = providerId,
            streamId = "firetv-test-hls",
            name = "HomeTV Diagnose-Stream (1080p HLS)",
            groupTitle = "Sport & Diagnose",
            logoUrl = "",
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            epgChannelId = "test.mux",
            contentType = ContentType.LIVE,
            isFavorite = true
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "ard-das-erste",
            name = "Das Erste HD (ARD)",
            groupTitle = "Öffentlich-Rechtlich",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/Das_Erste-Logo_2014.svg/320px-Das_Erste-Logo_2014.svg.png",
            streamUrl = "https://daserste-live.ard-mcdn.de/daserste/live/hls/de/master.m3u8",
            epgChannelId = "DasErste.de",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "zdf-hd",
            name = "ZDF HD",
            groupTitle = "Öffentlich-Rechtlich",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c1/ZDF_logo.svg/320px-ZDF_logo.svg.png",
            streamUrl = "https://zdf-hls-15.akamaized.net/hls/live/2016498/de/veryhigh/master.m3u8",
            epgChannelId = "ZDF.de",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "tagesschau24",
            name = "tagesschau24 HD",
            groupTitle = "Nachrichten",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e5/Tagesschau24_2014.svg/320px-Tagesschau24_2014.svg.png",
            streamUrl = "https://tagesschau.akamaized.net/hls/live/2020115/tagesschau/tagesschau_1/master.m3u8",
            epgChannelId = "tagesschau24.de",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "arte-de",
            name = "ARTE HD",
            groupTitle = "Kultur & Doku",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/4e/Arte_Logo_2011.svg/320px-Arte_Logo_2011.svg.png",
            streamUrl = "https://artesimulcast.akamaized.net/hls/live/2031003/artelive_de/master.m3u8",
            epgChannelId = "arte.de",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "tos-ismc-hls",
            name = "Sport & Kino Demo (Multibitrate HLS)",
            groupTitle = "Sport & Diagnose",
            logoUrl = "",
            streamUrl = "https://test-streams.mux.dev/tos_ismc/main.m3u8",
            epgChannelId = "test.mux",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "bipbop-fmp4",
            name = "Fire TV 4K/fMP4 Referenz-Stream",
            groupTitle = "Sport & Diagnose",
            logoUrl = "",
            streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            epgChannelId = "test.mux",
            contentType = ContentType.LIVE
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "vod-tears-of-steel",
            name = "Tears of Steel",
            groupTitle = "Mediatheken DE · Sci-Fi Kino",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/Tears_of_Steel_poster.jpg/360px-Tears_of_Steel_poster.jpg",
            streamUrl = "https://test-streams.mux.dev/tos_ismc/main.m3u8",
            contentType = ContentType.MOVIE,
            plot = "Eine Gruppe von Wissenschaftlern und Kriegern kämpft im zukünftigen Amsterdam um das Überleben der Menschheit.",
            rating = "5.7",
            releaseYear = "2012",
            imdbId = "tt2285752",
            imdbRating = "5.7",
            lastWatchedMillis = System.currentTimeMillis() - 1800_000L,
            resumePositionMs = 240_000L,
            durationMs = 734_000L
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "vod-big-buck-bunny",
            name = "Big Buck Bunny",
            groupTitle = "Disney & Animation · Kino",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Big_buck_bunny_poster_big.jpg/360px-Big_buck_bunny_poster_big.jpg",
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            contentType = ContentType.MOVIE,
            plot = "Ein gutmütiges Riesenkaninchen setzt sich gegen drei freche Nagetiere im Wald zur Wehr.",
            rating = "6.5",
            releaseYear = "2008",
            imdbId = "tt1254207",
            imdbRating = "6.5"
        ),
        ChannelEntity(
            providerId = providerId,
            streamId = "series-sintel-s01e01",
            name = "Sintel S01E01",
            groupTitle = "Netflix & Fantasy · Serien",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/8f/Sintel_poster.jpg/360px-Sintel_poster.jpg",
            streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            contentType = ContentType.SERIES,
            seriesName = "Sintel",
            seasonNumber = 1,
            episodeNumber = 1,
            plot = "Eine junge Kriegerin begibt sich auf eine gefährliche Reise, um ihren kleinen Drachenfreund Scales wiederzufinden.",
            rating = "7.4",
            releaseYear = "2010",
            imdbId = "tt1727587",
            imdbRating = "7.4",
            lastWatchedMillis = System.currentTimeMillis() - 900_000L,
            resumePositionMs = 310_000L,
            durationMs = 888_000L
        )
    )

    fun starterEpgPrograms(): List<EpgProgramEntity> {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return listOf(
            EpgProgramEntity(
                epgChannelId = "DasErste.de",
                title = "ARD Live-Programm & Sportschau-Magazin",
                description = "Aktuelle Nachrichten, Sportberichte zur Bundesliga & 2. Bundesliga.",
                startTimeMillis = now - hour / 2,
                endTimeMillis = now + hour,
                category = "Vollprogramm"
            ),
            EpgProgramEntity(
                epgChannelId = "DasErste.de",
                title = "Tagesthemen / Sport-Analyse",
                description = "Zusammenfassungen und Hintergründe des Tages.",
                startTimeMillis = now + hour,
                endTimeMillis = now + hour * 2,
                category = "Nachrichten"
            ),
            EpgProgramEntity(
                epgChannelId = "DasErste.de",
                title = "ARD Themenabend & Kino-Highlight",
                description = "Spielfilm und Diskussionsrunde im Ersten.",
                startTimeMillis = now + hour * 2,
                endTimeMillis = now + hour * 4,
                category = "Kino"
            ),
            EpgProgramEntity(
                epgChannelId = "ZDF.de",
                title = "ZDF heute-journal & Sportstudio Live",
                description = "Nachrichten und Spielberichte aus dem deutschen Fußball.",
                startTimeMillis = now - hour / 3,
                endTimeMillis = now + hour,
                category = "Vollprogramm"
            ),
            EpgProgramEntity(
                epgChannelId = "ZDF.de",
                title = "das aktuelle sportstudio",
                description = "Highlights, Tore und Interviews aus Berlin und der Liga.",
                startTimeMillis = now + hour,
                endTimeMillis = now + hour * 3,
                category = "Sport"
            ),
            EpgProgramEntity(
                epgChannelId = "tagesschau24.de",
                title = "tagesschau24 Live-Nachrichten",
                description = "Durchgehende Live-Berichterstattung und Eilmeldungen.",
                startTimeMillis = now - hour / 4,
                endTimeMillis = now + hour,
                category = "Nachrichten"
            ),
            EpgProgramEntity(
                epgChannelId = "tagesschau24.de",
                title = "Weltspiegel Kompakt & Report",
                description = "Internationale Korrespondentenberichte im Überblick.",
                startTimeMillis = now + hour,
                endTimeMillis = now + hour * 3,
                category = "Nachrichten"
            ),
            EpgProgramEntity(
                epgChannelId = "arte.de",
                title = "ARTE Reportage & Kultur-Abend",
                description = "Europäische Dokumentationen in HD.",
                startTimeMillis = now - hour / 2,
                endTimeMillis = now + hour * 2,
                category = "Dokumentation"
            ),
            EpgProgramEntity(
                epgChannelId = "arte.de",
                title = "Tracks & Kino-Klassiker",
                description = "Kulturmagazin und anschließender Film.",
                startTimeMillis = now + hour * 2,
                endTimeMillis = now + hour * 4,
                category = "Kultur"
            ),
            EpgProgramEntity(
                epgChannelId = "test.mux",
                title = "HomeTV 1080p Diagnose & Live-DVR Teststream",
                description = "Referenz-HLS-Stream zur Überprüfung von Bild, Ton & Aufnahme.",
                startTimeMillis = now - hour,
                endTimeMillis = now + hour * 2,
                category = "Diagnose"
            ),
            EpgProgramEntity(
                epgChannelId = "test.mux",
                title = "Adaptive Bitrate & Multiview Dauerstream",
                description = "24/7 Testsignal für Fire TV Stick & Multiview.",
                startTimeMillis = now + hour * 2,
                endTimeMillis = now + hour * 5,
                category = "Diagnose"
            )
        )
    }
}

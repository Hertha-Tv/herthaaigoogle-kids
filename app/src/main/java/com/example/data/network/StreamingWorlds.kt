package com.example.data.network

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.local.ChannelEntity

enum class ChannelLanguage(val label: String, val shortTag: String) {
    GERMAN("Deutsches TV & Medien", "DE"),
    POLISH("Polnisches TV & Medien", "PL"),
    OTHER("Weitere / International", "INT")
}

data class StreamingPlatformSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentColor: Color,
    @DrawableRes val logoResId: Int,
    val keywords: List<String>
)

data class LinkedStreamingPlatform(
    val spec: StreamingPlatformSpec,
    val matchedItems: List<ChannelEntity>
)

object StreamingWorlds {

    val platforms = listOf(
        StreamingPlatformSpec(
            id = "netflix",
            displayName = "Netflix",
            subtitle = "Serien & Filme via IPTV",
            accentColor = Color(0xFFE50914),
            logoResId = R.drawable.ic_brand_netflix,
            keywords = listOf("netflix", "nf ", "nf-", "nf|")
        ),
        StreamingPlatformSpec(
            id = "disney",
            displayName = "Disney+",
            subtitle = "Disney, Marvel, Star Wars",
            accentColor = Color(0xFF113CCF),
            logoResId = R.drawable.ic_brand_disney,
            keywords = listOf("disney", "marvel", "pixar", "star wars")
        ),
        StreamingPlatformSpec(
            id = "prime",
            displayName = "Prime Video",
            subtitle = "Amazon Originals & Kino",
            accentColor = Color(0xFF00A8E1),
            logoResId = R.drawable.ic_brand_prime,
            keywords = listOf("amazon", "prime")
        ),
        StreamingPlatformSpec(
            id = "sky",
            displayName = "Sky / WOW",
            subtitle = "Bundesliga, Sport & Cinema",
            accentColor = Color(0xFF0072C9),
            logoResId = R.drawable.ic_brand_sky,
            keywords = listOf("sky", "wow", "bundesliga", "cinema")
        ),
        StreamingPlatformSpec(
            id = "dazn",
            displayName = "DAZN",
            subtitle = "Live-Sport & Champions League",
            accentColor = Color(0xFF1F2937),
            logoResId = R.drawable.ic_brand_dazn,
            keywords = listOf("dazn", "sport1", "eurosport", "eleven")
        ),
        StreamingPlatformSpec(
            id = "appletv",
            displayName = "Apple TV+",
            subtitle = "Apple Originals & 4K",
            accentColor = Color(0xFF4B5563),
            logoResId = R.drawable.ic_brand_appletv,
            keywords = listOf("apple", "atv+")
        ),
        StreamingPlatformSpec(
            id = "paramount",
            displayName = "Paramount+",
            subtitle = "Blockbuster & Serien",
            accentColor = Color(0xFF0064FF),
            logoResId = R.drawable.ic_brand_paramount,
            keywords = listOf("paramount", "showtime")
        ),
        StreamingPlatformSpec(
            id = "rtl_ard_zdf",
            displayName = "Mediatheken DE",
            subtitle = "ARD, ZDF, ARTE & RTL+",
            accentColor = Color(0xFF005CA9),
            logoResId = R.drawable.ic_brand_mediathek,
            keywords = listOf("rtl", "ard", "erste", "zdf", "arte", "öffentlich", "mediathek", "tvp", "polsat", "tvn")
        )
    )

    fun matchesAnyStreamingPlatform(item: ChannelEntity): Boolean {
        val hay = "${item.groupTitle} ${item.name} ${item.seriesName}".lowercase()
        return platforms.any { spec -> spec.keywords.any { kw -> hay.contains(kw) } }
    }

    fun filterStreamingPlatformItems(items: List<ChannelEntity>): List<ChannelEntity> =
        items.filter { matchesAnyStreamingPlatform(it) }

    fun linkWithIptvDatabase(allItems: List<ChannelEntity>): List<LinkedStreamingPlatform> {
        return platforms.map { spec ->
            val matched = allItems.filter { item ->
                val hay = "${item.groupTitle} ${item.name} ${item.seriesName}".lowercase()
                spec.keywords.any { kw -> hay.contains(kw) }
            }
            LinkedStreamingPlatform(spec = spec, matchedItems = matched)
        }
    }

    private val polishPrefixes = listOf("pl|", "pl:", "[pl]", "(pl)", "pl -", "pl ")
    private val polishKeywords = listOf(
        "polsk", "polski", "polskie", "poland", "polonia", "tvp", "polsat",
        "tvn", "canal+ pl", "c+ pl", "eleven sports", "kino polska", "ale kino",
        "stopklatka", "fokus tv", "puls ", "tv puls", "ttv", "republica",
        "republika", "trwam", "lektor pl", "dubbing pl", "napisy pl", "bajki pl",
        "lektor", "napisy", "[pl]", "(pl)"
    )

    private val germanPrefixes = listOf("de|", "de:", "[de]", "(de)", "de -", "de ", "ger|", "[ger]")
    private val germanKeywords = listOf(
        "deutsch", "german", "ard", "das erste", "zdf", "rtl", "sat.1", "sat1",
        "prosieben", "pro7", "kabel", "vox", "arte", "3sat", "ndr", "wdr",
        "swr", "mdr", "rbb", "tagesschau", "phoenix", "kika", "sky de",
        "dazn de", "sport1", "tele 5", "mediathek", "öffentlich", "kino", "serien",
        "sport & diagnose", "[de]", "(de)", "deutsche", "synchron"
    )

    private val adultKeywords = listOf("adult", "xxx", "18+", "erotik", "porn", "fsk 18", "ab 18", "erotica")

    fun isAdultContent(groupTitle: String, name: String): Boolean {
        val hay = "$groupTitle $name".lowercase()
        return adultKeywords.any { hay.contains(it) }
    }

    /**
     * Cleans up provider category titles from M3U/Xtream playlists: unifies
     * separators around |, •, ·, :, ; and spaced dashes, collapses whitespace
     * and drops consecutive duplicate segments (e.g. "FILME | Filme").
     */
    fun normalizeCategory(raw: String): String {
        val parts = raw.split(Regex("""\s*[|•·:;/]\s*|\s+-\s+"""))
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
        val deduped = mutableListOf<String>()
        for (part in parts) {
            if (deduped.lastOrNull()?.equals(part, ignoreCase = true) != true) deduped.add(part)
        }
        return deduped.joinToString(" · ").trim(' ', '·', '-', ':', '|', '/')
    }

    fun categoryLanguageRank(category: String): Int {
        val probe = ChannelEntity(providerId = 0, name = category, groupTitle = category, streamUrl = "")
        return when (detectLanguage(probe)) {
            ChannelLanguage.GERMAN -> 0
            ChannelLanguage.POLISH -> 1
            ChannelLanguage.OTHER -> 2
        }
    }

    /** Normalized, de-duplicated categories sorted with German first, then Polish, then international. */
    fun sortedCategories(raw: List<String>): List<String> =
        raw.map { normalizeCategory(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedWith(compareBy<String> { categoryLanguageRank(it) }.thenBy { it.lowercase() })

    fun detectLanguage(channel: ChannelEntity): ChannelLanguage {
        val hay = "${channel.groupTitle} ${channel.name} ${channel.seriesName} ${channel.epgChannelId} ${channel.streamId}".lowercase()
        val groupLower = channel.groupTitle.lowercase().trim()
        val nameLower = channel.name.lowercase().trim()

        if (polishPrefixes.any { groupLower.startsWith(it) || nameLower.startsWith(it) } ||
            polishKeywords.any { hay.contains(it) } ||
            channel.epgChannelId.endsWith(".pl", ignoreCase = true)
        ) {
            return ChannelLanguage.POLISH
        }

        if (germanPrefixes.any { groupLower.startsWith(it) || nameLower.startsWith(it) } ||
            germanKeywords.any { hay.contains(it) } ||
            channel.epgChannelId.endsWith(".de", ignoreCase = true)
        ) {
            return ChannelLanguage.GERMAN
        }

        return ChannelLanguage.OTHER
    }

    fun sortLiveChannelsForTvMenu(channels: List<ChannelEntity>): List<ChannelEntity> {
        return channels.sortedWith(
            compareBy<ChannelEntity>(
                { !it.isFavorite },
                {
                    when (detectLanguage(it)) {
                        ChannelLanguage.GERMAN -> 0
                        ChannelLanguage.POLISH -> 1
                        ChannelLanguage.OTHER -> 2
                    }
                },
                { it.name.lowercase() }
            )
        )
    }
}

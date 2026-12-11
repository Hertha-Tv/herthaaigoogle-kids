package com.example

import com.example.data.local.ChannelEntity
import com.example.data.local.ContentType
import com.example.data.network.ChannelLanguage
import com.example.data.network.IptvParser
import com.example.data.network.StreamingWorlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvParserTest {

    @Test
    fun `parses M3U live movie and series entries accurately`() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="DasErste.de" tvg-logo="https://example.com/ard.png" group-title="Sport & Live",Das Erste HD
            https://example.com/live/ard.m3u8
            #EXTINF:-1 group-title="Kino Filme",Der Hauptmann (2017)
            https://example.com/movie/hauptmann.mp4
            #EXTINF:-1 group-title="Serien",Berlin Babylons S02E04
            https://example.com/series/bb_s02e04.mkv
        """.trimIndent()

        val channels = IptvParser.parseM3uStream(m3u.byteInputStream(), providerId = 7L)
        assertEquals(3, channels.size)

        val live = channels[0]
        assertEquals("Das Erste HD", live.name)
        assertEquals("Sport & Live", live.groupTitle)
        assertEquals("DasErste.de", live.epgChannelId)
        assertEquals(ContentType.LIVE, live.contentType)

        val movie = channels[1]
        assertEquals(ContentType.MOVIE, movie.contentType)

        val series = channels[2]
        assertEquals(ContentType.SERIES, series.contentType)
        assertEquals("Berlin Babylons", series.seriesName)
        assertEquals(2, series.seasonNumber)
        assertEquals(4, series.episodeNumber)
    }

    @Test
    fun `starter public channels link with streaming worlds and include IMDb metadata`() {
        val starter = IptvParser.starterPublicChannels(providerId = 1L)
        assertTrue(starter.size >= 8)
        assertTrue(starter.all { it.streamUrl.startsWith("https://") })

        val linked = StreamingWorlds.linkWithIptvDatabase(starter)
        assertTrue(linked.all { it.spec.logoResId != 0 })
        val netflix = linked.first { it.spec.id == "netflix" }
        val disney = linked.first { it.spec.id == "disney" }
        assertTrue(netflix.matchedItems.isNotEmpty())
        assertTrue(disney.matchedItems.isNotEmpty())
    }

    @Test
    fun `live tv channel menu sorts favorites first then german then polish`() {
        val polish = ChannelEntity(id = 1, providerId = 1, name = "TVP 1 HD", groupTitle = "PL| Ogólne", streamUrl = "https://a/1.m3u8", isFavorite = false)
        val german = ChannelEntity(id = 2, providerId = 1, name = "ZDF HD", groupTitle = "DE| Öffentlich", streamUrl = "https://a/2.m3u8", isFavorite = false)
        val favPolish = ChannelEntity(id = 3, providerId = 1, name = "Polsat Sport", groupTitle = "PL| Sport", streamUrl = "https://a/3.m3u8", isFavorite = true)
        val other = ChannelEntity(id = 4, providerId = 1, name = "CNN International", groupTitle = "News", streamUrl = "https://a/4.m3u8", isFavorite = false)

        assertEquals(ChannelLanguage.POLISH, StreamingWorlds.detectLanguage(polish))
        assertEquals(ChannelLanguage.GERMAN, StreamingWorlds.detectLanguage(german))
        assertEquals(ChannelLanguage.OTHER, StreamingWorlds.detectLanguage(other))

        val sorted = StreamingWorlds.sortLiveChannelsForTvMenu(listOf(other, polish, german, favPolish))
        assertEquals(listOf(favPolish.id, german.id, polish.id, other.id), sorted.map { it.id })
    }
}

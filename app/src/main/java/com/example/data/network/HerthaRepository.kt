package com.example.data.network

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.util.Calendar

data class StandingRow(
    val position: Int,
    val teamName: String,
    val shortName: String,
    val teamIconUrl: String,
    val matchesPlayed: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val points: Int,
    val goalDiff: Int,
    val isHertha: Boolean
)

data class MatchEvent(
    val minute: Int,
    val scoreText: String,
    val playerName: String,
    val isPenalty: Boolean,
    val isOwnGoal: Boolean
)

data class HerthaMatch(
    val matchId: Long,
    val competition: String,
    val matchdayName: String,
    val dateTimeIso: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeIcon: String,
    val awayIcon: String,
    val homeGoals: Int?,
    val awayGoals: Int?,
    val isFinished: Boolean,
    val isLive: Boolean,
    val venue: String,
    val events: List<MatchEvent>,
    val suggestedBroadcastHint: String
)

data class HerthaNewsItem(
    val title: String,
    val summary: String,
    val link: String,
    val pubDate: String
)

data class HerthaMatchcenterData(
    val standings: List<StandingRow>,
    val matches: List<HerthaMatch>,
    val news: List<HerthaNewsItem>,
    val lastUpdatedMillis: Long,
    val errorMessage: String? = null
)

class HerthaRepository {
    private val client = HttpClientProvider.client

    suspend fun fetchMatchcenter(): HerthaMatchcenterData = withContext(Dispatchers.IO) {
        val season = currentBundesligaSeasonYear()
        var errorMsg: String? = null

        val standings = fetchStandings("bl2", season).ifEmpty {
            fetchStandings("bl2", season - 1)
        }

        val bl2Matches = fetchMatches("bl2", season).ifEmpty {
            fetchMatches("bl2", season - 1)
        }
        val dfbMatches = fetchMatches("dfb", season).ifEmpty {
            fetchMatches("dfb", season - 1)
        }

        val combined = (bl2Matches + dfbMatches)
            .sortedByDescending { it.dateTimeIso }

        if (standings.isEmpty() && combined.isEmpty()) {
            errorMsg = "OpenLigaDB aktuell nicht erreichbar – bitte Internet/VPN prüfen."
        }

        val news = fetchHerthaNews()

        HerthaMatchcenterData(
            standings = standings,
            matches = combined,
            news = news,
            lastUpdatedMillis = System.currentTimeMillis(),
            errorMessage = errorMsg
        )
    }

    private fun currentBundesligaSeasonYear(): Int {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0-indexed: July = 6
        return if (month >= Calendar.JULY) year else year - 1
    }

    private fun fetchStandings(league: String, season: Int): List<StandingRow> {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.openligadb.de/getbltable/$league/$season")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val rows = mutableListOf<StandingRow>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("teamName")
                    rows.add(
                        StandingRow(
                            position = i + 1,
                            teamName = name,
                            shortName = obj.optString("shortName", name),
                            teamIconUrl = obj.optString("teamIconUrl"),
                            matchesPlayed = obj.optInt("matches"),
                            won = obj.optInt("won"),
                            draw = obj.optInt("draw"),
                            lost = obj.optInt("lost"),
                            points = obj.optInt("points"),
                            goalDiff = obj.optInt("goalDiff"),
                            isHertha = name.contains("Hertha", ignoreCase = true)
                        )
                    )
                }
                rows
            }
        }.getOrElse { emptyList() }
    }

    private fun fetchMatches(league: String, season: Int): List<HerthaMatch> {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.openligadb.de/getmatchdata/$league/$season")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val list = mutableListOf<HerthaMatch>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val t1 = obj.optJSONObject("team1") ?: continue
                    val t2 = obj.optJSONObject("team2") ?: continue
                    val home = t1.optString("teamName")
                    val away = t2.optString("teamName")
                    if (!home.contains("Hertha", ignoreCase = true) &&
                        !away.contains("Hertha", ignoreCase = true)
                    ) {
                        continue
                    }

                    val resultsArr = obj.optJSONArray("matchResults") ?: JSONArray()
                    var homeGoals: Int? = null
                    var awayGoals: Int? = null
                    for (r in 0 until resultsArr.length()) {
                        val resObj = resultsArr.getJSONObject(r)
                        homeGoals = resObj.optInt("pointsTeam1")
                        awayGoals = resObj.optInt("pointsTeam2")
                        if (resObj.optInt("resultTypeID") == 2) break
                    }

                    val goalsArr = obj.optJSONArray("goals") ?: JSONArray()
                    val events = mutableListOf<MatchEvent>()
                    for (g in 0 until goalsArr.length()) {
                        val gObj = goalsArr.getJSONObject(g)
                        events.add(
                            MatchEvent(
                                minute = gObj.optInt("matchMinute"),
                                scoreText = "${gObj.optInt("scoreTeam1")}:${gObj.optInt("scoreTeam2")}",
                                playerName = gObj.optString("goalGetterName", "Torschütze"),
                                isPenalty = gObj.optBoolean("isPenalty"),
                                isOwnGoal = gObj.optBoolean("isOwnGoal")
                            )
                        )
                    }

                    val isFinished = obj.optBoolean("matchIsFinished")
                    val dateIso = obj.optString("matchDateTimeUTC")
                    val isLive = !isFinished && homeGoals != null && awayGoals != null
                    val groupName = obj.optJSONObject("group")?.optString("groupName").orEmpty()
                    val location = obj.optJSONObject("location")
                    val venue = listOfNotNull(
                        location?.optString("locationStadium")?.takeIf { it.isNotBlank() },
                        location?.optString("locationCity")?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifBlank {
                        if (home.contains("Hertha", ignoreCase = true)) "Olympiastadion Berlin" else "Auswärtsstadion"
                    }

                    val compLabel = if (league == "dfb") "DFB-Pokal" else "2. Bundesliga"
                    val tvHint = if (league == "dfb") "Sky Sport / ARD / ZDF" else "Sky Sport Bundesliga / Sport1 / RTL"

                    list.add(
                        HerthaMatch(
                            matchId = obj.optLong("matchID"),
                            competition = compLabel,
                            matchdayName = groupName.ifBlank { compLabel },
                            dateTimeIso = dateIso,
                            homeTeam = home,
                            awayTeam = away,
                            homeIcon = t1.optString("teamIconUrl"),
                            awayIcon = t2.optString("teamIconUrl"),
                            homeGoals = homeGoals,
                            awayGoals = awayGoals,
                            isFinished = isFinished,
                            isLive = isLive,
                            venue = venue,
                            events = events.sortedBy { it.minute },
                            suggestedBroadcastHint = tvHint
                        )
                    )
                }
                list
            }
        }.getOrElse { emptyList() }
    }

    private fun fetchHerthaNews(): List<HerthaNewsItem> {
        val feeds = listOf(
            "https://newsfeed.kicker.de/team/hertha-bsc",
            "https://www.sportschau.de/fussball/bundesliga2/index~rss2.xml"
        )
        for (feedUrl in feeds) {
            val parsed = runCatching {
                val req = Request.Builder().url(feedUrl).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val stream = resp.body?.byteStream() ?: return@use emptyList()
                    parseRssFeed(stream)
                }
            }.getOrElse { emptyList() }
            if (parsed.isNotEmpty()) return parsed.take(12)
        }
        return emptyList()
    }

    private fun parseRssFeed(inputStream: java.io.InputStream): List<HerthaNewsItem> {
        val items = mutableListOf<HerthaNewsItem>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var inItem = false
        var tag = ""
        var title = ""
        var desc = ""
        var link = ""
        var pubDate = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name ?: ""
                    if (tag.equals("item", ignoreCase = true)) {
                        inItem = true
                        title = ""
                        desc = ""
                        link = ""
                        pubDate = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inItem) {
                        val txt = parser.text?.trim().orEmpty()
                        when {
                            tag.equals("title", ignoreCase = true) -> title += txt
                            tag.equals("description", ignoreCase = true) -> desc += txt
                            tag.equals("link", ignoreCase = true) -> link += txt
                            tag.equals("pubDate", ignoreCase = true) -> pubDate += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true) && inItem) {
                        if (title.isNotBlank()) {
                            items.add(
                                HerthaNewsItem(
                                    title = title.trim(),
                                    summary = desc.replace(Regex("<[^>]*>"), "").trim(),
                                    link = link.trim(),
                                    pubDate = pubDate.trim()
                                )
                            )
                        }
                        inItem = false
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        return items
    }
}

package com.example.data

import com.example.model.LiveMatch
import com.example.model.MatchStatus
import com.example.model.MatchTeam
import com.example.model.SportType
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class EspnScoreboardService(private val client: OkHttpClient) {

  private data class FeedSpec(val sport: SportType, val leagueLabel: String, val url: String)

  private val feeds =
    listOf(
      FeedSpec(
        sport = SportType.CRICKET,
        leagueLabel = "International Cricket",
        url = "https://site.api.espn.com/apis/site/v2/sports/cricket/scoreboard",
      ),
      FeedSpec(
        sport = SportType.FOOTBALL,
        leagueLabel = "Premier League",
        url = "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard",
      ),
      FeedSpec(
        sport = SportType.FOOTBALL,
        leagueLabel = "UEFA Champions League",
        url = "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard",
      ),
      FeedSpec(
        sport = SportType.FOOTBALL,
        leagueLabel = "La Liga",
        url = "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard",
      ),
      FeedSpec(
        sport = SportType.FOOTBALL,
        leagueLabel = "MLS",
        url = "https://site.api.espn.com/apis/site/v2/sports/soccer/usa.1/scoreboard",
      ),
      FeedSpec(
        sport = SportType.FOOTBALL,
        leagueLabel = "International Football",
        url = "https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.world/scoreboard",
      ),
    )

  suspend fun fetchAllMatches(): Result<List<LiveMatch>> = coroutineScope {
    val results =
      feeds
        .map { feed -> async(Dispatchers.IO) { fetchFeed(feed) } }
        .awaitAll()

    val combined = results.flatMap { it.getOrDefault(emptyList()) }
    if (combined.isEmpty() && results.all { it.isFailure }) {
      val firstErr = results.firstNotNullOfOrNull { it.exceptionOrNull() }
      Result.failure(firstErr ?: IOException("Unable to reach live scoreboard feeds"))
    } else {
      val sorted =
        combined.distinctBy { it.id }.sortedWith(
          compareBy<LiveMatch> {
            when (it.status) {
              MatchStatus.LIVE -> 0
              MatchStatus.UPCOMING -> 1
              MatchStatus.COMPLETED -> 2
            }
          }.thenBy { it.sport.ordinal }
        )
      Result.success(sorted)
    }
  }

  private suspend fun fetchFeed(feed: FeedSpec): Result<List<LiveMatch>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val request =
          Request.Builder()
            .url(feed.url)
            .header("User-Agent", "SportCastTV/1.0")
            .build()
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            throw IOException("HTTP ${response.code} for ${feed.leagueLabel}")
          }
          val body = response.body?.string().orEmpty()
          parseScoreboardJson(body, feed)
        }
      }
    }

  private fun parseScoreboardJson(jsonText: String, feed: FeedSpec): List<LiveMatch> {
    if (jsonText.isBlank()) return emptyList()
    val root = JSONObject(jsonText)
    val leaguesArr = root.optJSONArray("leagues")
    val leagueNameFromApi =
      leaguesArr?.optJSONObject(0)?.optString("abbreviation")?.takeIf { it.isNotBlank() }
        ?: leaguesArr?.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() }
        ?: feed.leagueLabel

    val events = root.optJSONArray("events") ?: return emptyList()
    val matches = mutableListOf<LiveMatch>()

    for (i in 0 until events.length()) {
      val event = events.optJSONObject(i) ?: continue
      val id = event.optString("id").ifBlank { "${feed.sport.name}_$i" }
      val title = event.optString("name").ifBlank { event.optString("shortName") }
      val dateIso = event.optString("date")

      val competitions = event.optJSONArray("competitions") ?: JSONArray()
      val comp = competitions.optJSONObject(0) ?: continue

      val statusObj = comp.optJSONObject("status") ?: event.optJSONObject("status")
      val statusType = statusObj?.optJSONObject("type")
      val state = statusType?.optString("state")?.lowercase().orEmpty()
      val status =
        when (state) {
          "in" -> MatchStatus.LIVE
          "post" -> MatchStatus.COMPLETED
          else -> MatchStatus.UPCOMING
        }
      val statusDetail =
        statusType?.optString("shortDetail")?.takeIf { it.isNotBlank() }
          ?: statusType?.optString("detail")?.takeIf { it.isNotBlank() }
          ?: statusObj?.optString("displayClock")?.takeIf { it.isNotBlank() }
          ?: when (status) {
            MatchStatus.LIVE -> "LIVE"
            MatchStatus.COMPLETED -> "Final"
            MatchStatus.UPCOMING -> "Scheduled"
          }

      val venueObj = comp.optJSONObject("venue")
      val venueName = venueObj?.optString("fullName").orEmpty()
      val venueCity = venueObj?.optJSONObject("address")?.optString("city").orEmpty()
      val venue = listOf(venueName, venueCity).filter { it.isNotBlank() }.joinToString(", ")

      val competitors = comp.optJSONArray("competitors") ?: JSONArray()
      if (competitors.length() < 2) continue

      val teamA = parseCompetitor(competitors.optJSONObject(0))
      val teamB = parseCompetitor(competitors.optJSONObject(1))

      val notesArr = comp.optJSONArray("notes")
      val note = notesArr?.optJSONObject(0)?.optString("headline").orEmpty()

      matches.add(
        LiveMatch(
          id = "${feed.sport.name}_$id",
          sport = feed.sport,
          league = leagueNameFromApi,
          title = title,
          status = status,
          statusDetail = statusDetail,
          startTimeLabel = formatIsoDate(dateIso),
          venue = venue.ifBlank { feed.leagueLabel },
          homeTeam = teamA,
          awayTeam = teamB,
          note = note,
        )
      )
    }
    return matches
  }

  private fun parseCompetitor(obj: JSONObject?): MatchTeam {
    if (obj == null) {
      return MatchTeam(name = "TBD", shortName = "TBD", score = "-", logoUrl = null)
    }
    val teamObj = obj.optJSONObject("team")
    val name =
      teamObj?.optString("displayName")?.takeIf { it.isNotBlank() }
        ?: teamObj?.optString("name")?.takeIf { it.isNotBlank() }
        ?: "Team"
    val shortName =
      teamObj?.optString("abbreviation")?.takeIf { it.isNotBlank() }
        ?: name.take(3).uppercase()
    val score = obj.optString("score").takeIf { it.isNotBlank() } ?: "-"
    val logo =
      teamObj?.optString("logo")?.takeIf { it.startsWith("http") }
        ?: teamObj?.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
    val isWinner = obj.optBoolean("winner", false)
    return MatchTeam(
      name = name,
      shortName = shortName,
      score = score,
      logoUrl = logo,
      isWinner = isWinner,
    )
  }

  private fun formatIsoDate(iso: String): String {
    if (iso.isBlank()) return "Today"
    val patterns = listOf("yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (pattern in patterns) {
      try {
        val parser = SimpleDateFormat(pattern, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso)
        if (date != null) {
          val formatter = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
          return formatter.format(date)
        }
      } catch (_: Exception) {}
    }
    return iso
  }
}

package com.example.model

import kotlinx.serialization.Serializable

enum class SportType(val label: String) {
  ALL("All Sports"),
  CRICKET("Cricket"),
  FOOTBALL("Football"),
}

enum class MatchStatus {
  LIVE,
  UPCOMING,
  COMPLETED,
}

data class MatchTeam(
  val name: String,
  val shortName: String,
  val score: String,
  val logoUrl: String?,
  val isWinner: Boolean = false,
)

data class LiveMatch(
  val id: String,
  val sport: SportType,
  val league: String,
  val title: String,
  val status: MatchStatus,
  val statusDetail: String,
  val startTimeLabel: String,
  val venue: String,
  val homeTeam: MatchTeam,
  val awayTeam: MatchTeam,
  val note: String = "",
)

@Serializable
data class TvChannel(
  val id: String,
  val name: String,
  val streamUrl: String,
  val logoUrl: String? = null,
  val category: String = "Sports",
  val playlistSource: String = "Public Sports",
  val isCustom: Boolean = false,
  val isFavorite: Boolean = false,
)

@Serializable
data class PlaylistSource(
  val id: String,
  val name: String,
  val url: String,
  val isBuiltIn: Boolean = false,
  val isEnabled: Boolean = true,
  val channelCount: Int = 0,
  val lastError: String? = null,
)

enum class PlayerResizeMode(val label: String) {
  FIT("Fit"),
  FILL("Fill"),
  ZOOM("Zoom"),
}

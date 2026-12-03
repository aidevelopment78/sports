package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LiveMatch
import com.example.model.MatchStatus
import com.example.model.MatchTeam
import com.example.model.SportType
import com.example.model.TvChannel
import com.example.ui.SportCastUiState
import com.example.ui.UiState
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceHigh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchesScreen(
  uiState: SportCastUiState,
  filteredMatches: List<LiveMatch>,
  allChannels: List<TvChannel>,
  onSelectSport: (SportType) -> Unit,
  onToggleLiveOnly: () -> Unit,
  onRefresh: () -> Unit,
  onOpenMatchSheet: (LiveMatch?) -> Unit,
  onWatchChannel: (TvChannel) -> Unit,
  onWatchCustomUrl: (String, String) -> Unit,
  onNavigateToChannels: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val liveCount =
    (uiState.matchesState as? UiState.Success)?.data?.count { it.status == MatchStatus.LIVE } ?: 0

  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 310.dp),
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      StadiumHeroBanner(
        liveCount = liveCount,
        isRefreshing = uiState.isRefreshingMatches,
        onRefresh = onRefresh,
        onWatchLiveTv = onNavigateToChannels,
      )
    }

    item(span = { GridItemSpan(maxLineSpan) }) {
      SportFilterRow(
        selectedSport = uiState.selectedSport,
        liveOnly = uiState.liveOnlyMatches,
        onSelectSport = onSelectSport,
        onToggleLiveOnly = onToggleLiveOnly,
      )
    }

    if (uiState.selectedSport == SportType.ALL) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        SportArenaQuickRow(
          onSelectCricket = { onSelectSport(SportType.CRICKET) },
          onSelectFootball = { onSelectSport(SportType.FOOTBALL) },
        )
      }
    }

    when (val state = uiState.matchesState) {
      is UiState.Loading -> {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.height(12.dp))
              Text(
                text = "Loading live cricket & football fixtures...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      is UiState.Error -> {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Card(
            colors = CardDefaults.cardColors(containerColor = StadiumSurface),
            border = BorderStroke(1.dp, StadiumBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Scoreboard Feed Unavailable",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(14.dp))
              Button(
                onClick = onRefresh,
                modifier = Modifier.testTag("retry_matches_button"),
              ) {
                Text("Retry Scoreboards")
              }
            }
          }
        }
      }

      is UiState.Success -> {
        if (filteredMatches.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
              colors = CardDefaults.cardColors(containerColor = StadiumSurface),
              border = BorderStroke(1.dp, StadiumBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                  text = "No matches in this filter right now",
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Switch sport tabs or open Live TV channels to browse active streams.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onNavigateToChannels) {
                  Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Browse Live Channels")
                }
              }
            }
          }
        } else {
          items(filteredMatches, key = { it.id }) { match ->
            LiveMatchCard(
              match = match,
              onClick = { onOpenMatchSheet(match) },
            )
          }
        }
      }
    }
  }

  val sheetMatch = uiState.selectedMatchForSheet
  if (sheetMatch != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { onOpenMatchSheet(null) },
      sheetState = sheetState,
      containerColor = StadiumSurface,
    ) {
      MatchStreamSheetContent(
        match = sheetMatch,
        channels = allChannels,
        onWatchChannel = { ch ->
          onOpenMatchSheet(null)
          onWatchChannel(ch)
        },
        onWatchCustomUrl = { title, url ->
          onOpenMatchSheet(null)
          onWatchCustomUrl(title, url)
        },
        onOpenAllChannels = {
          onOpenMatchSheet(null)
          onNavigateToChannels()
        },
      )
    }
  }
}

@Composable
private fun StadiumHeroBanner(
  liveCount: Int,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onWatchLiveTv: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(188.dp)
        .clip(RoundedCornerShape(20.dp))
        .border(1.dp, StadiumBorder, RoundedCornerShape(20.dp)),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_stadium_hero_1796271480918),
      contentDescription = "Stadium broadcast banner",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color(0x55090D16),
                  Color(0xCC090D16),
                  Color(0xF5090D16),
                )
            )
          )
    )
    Column(
      modifier = Modifier.fillMaxSize().padding(18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LivePulsePill(label = if (liveCount > 0) "$liveCount LIVE NOW" else "MATCH CENTER")
        IconButton(
          onClick = onRefresh,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(Color(0x66111827))
              .testTag("refresh_matches_button"),
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = PitchEmerald,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Refresh matches",
              tint = Color.White,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "SPORTCAST LIVE",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Text(
            text = "Cricket, Football & Live IPTV Streams",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFCBD5E1),
          )
        }
        Spacer(Modifier.width(12.dp))
        Button(
          onClick = onWatchLiveTv,
          colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = Color(0xFF00210D)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("hero_watch_tv_button"),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Live TV", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun LivePulsePill(label: String, isLive: Boolean = true) {
  val transition = rememberInfiniteTransition(label = "live_pulse")
  val dotColor by
    transition.animateColor(
      initialValue = if (isLive) BroadcastCrimson else PitchEmerald,
      targetValue = if (isLive) Color(0xFFFF8FA3) else FloodlightCyan,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "dot_color",
    )

  Surface(
    color = if (isLive) Color(0xCC2A0A14) else Color(0xCC0D231A),
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, if (isLive) BroadcastCrimson.copy(alpha = 0.6f) else PitchEmerald.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun SportFilterRow(
  selectedSport: SportType,
  liveOnly: Boolean,
  onSelectSport: (SportType) -> Unit,
  onToggleLiveOnly: () -> Unit,
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items(SportType.entries) { sport ->
      val selected = selectedSport == sport
      FilterChip(
        selected = selected,
        onClick = { onSelectSport(sport) },
        label = { Text(sport.label) },
        leadingIcon = {
          val icon =
            when (sport) {
              SportType.ALL -> Icons.Filled.LiveTv
              SportType.CRICKET -> Icons.Filled.SportsCricket
              SportType.FOOTBALL -> Icons.Filled.SportsSoccer
            }
          Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
        modifier = Modifier.testTag("sport_chip_${sport.name.lowercase()}"),
      )
    }
    item {
      FilterChip(
        selected = liveOnly,
        onClick = onToggleLiveOnly,
        label = { Text("Live Only") },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = BroadcastCrimson.copy(alpha = 0.25f),
            selectedLabelColor = Color(0xFFFFB3C0),
          ),
        modifier = Modifier.testTag("sport_chip_live_only"),
      )
    }
  }
}

@Composable
private fun SportArenaQuickRow(
  onSelectCricket: () -> Unit,
  onSelectFootball: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ArenaShortcutCard(
      title = "CRICKET HUB",
      subtitle = "Tests, ODIs & T20s",
      drawableRes = R.drawable.img_cricket_arena_1796271480882,
      accent = PitchEmerald,
      onClick = onSelectCricket,
      modifier = Modifier.weight(1f).testTag("arena_card_cricket"),
    )
    ArenaShortcutCard(
      title = "FOOTBALL HUB",
      subtitle = "EPL, UCL & La Liga",
      drawableRes = R.drawable.img_football_arena_1796271482057,
      accent = FloodlightCyan,
      onClick = onSelectFootball,
      modifier = Modifier.weight(1f).testTag("arena_card_football"),
    )
  }
}

@Composable
private fun ArenaShortcutCard(
  title: String,
  subtitle: String,
  drawableRes: Int,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .height(92.dp)
        .clip(RoundedCornerShape(16.dp))
        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        .clickable(onClick = onClick),
  ) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = title,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(Color(0xDE090D16), Color(0x66090D16))
            )
          )
    )
    Column(
      modifier = Modifier.fillMaxSize().padding(12.dp),
      verticalArrangement = Arrangement.Bottom,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
      )
    }
  }
}

@Composable
private fun LiveMatchCard(
  match: LiveMatch,
  onClick: () -> Unit,
) {
  val accent =
    when (match.sport) {
      SportType.CRICKET -> PitchEmerald
      SportType.FOOTBALL -> FloodlightCyan
      SportType.ALL -> PitchEmerald
    }

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = StadiumSurface),
    border =
      BorderStroke(
        1.dp,
        if (match.status == MatchStatus.LIVE) BroadcastCrimson.copy(alpha = 0.5f) else StadiumBorder,
      ),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth().testTag("match_card_${match.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = accent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = match.league.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        when (match.status) {
          MatchStatus.LIVE -> LivePulsePill(label = "LIVE • ${match.statusDetail}")
          MatchStatus.UPCOMING ->
            Text(
              text = match.startTimeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = FloodlightCyan,
            )
          MatchStatus.COMPLETED ->
            Text(
              text = match.statusDetail,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
      }

      Spacer(Modifier.height(14.dp))

      TeamScoreRow(team = match.homeTeam, accent = accent)
      Spacer(Modifier.height(10.dp))
      TeamScoreRow(team = match.awayTeam, accent = accent)

      if (match.note.isNotBlank() || match.venue.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = StadiumBorder)
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = match.note.ifBlank { match.venue },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Watch →",
            style = MaterialTheme.typography.labelLarge,
            color = PitchEmerald,
          )
        }
      }
    }
  }
}

@Composable
private fun TeamScoreRow(team: MatchTeam, accent: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!team.logoUrl.isNullOrBlank()) {
        AsyncImage(
          model = team.logoUrl,
          contentDescription = team.name,
          modifier = Modifier.size(30.dp).clip(CircleShape).background(StadiumSurfaceHigh),
          contentScale = ContentScale.Fit,
        )
      } else {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = team.shortName.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
          )
        }
      }
      Spacer(Modifier.width(10.dp))
      Text(
        text = team.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (team.isWinner) FontWeight.Bold else FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = team.score,
      style = MaterialTheme.typography.headlineSmall,
      color = if (team.isWinner) PitchEmerald else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun MatchStreamSheetContent(
  match: LiveMatch,
  channels: List<TvChannel>,
  onWatchChannel: (TvChannel) -> Unit,
  onWatchCustomUrl: (String, String) -> Unit,
  onOpenAllChannels: () -> Unit,
) {
  var customUrl by remember { mutableStateOf("") }
  val suggestedChannels =
    remember(match.id, channels) {
      val sportKey = match.sport.label
      val preferred =
        channels.filter {
          it.category.equals(sportKey, ignoreCase = true) ||
            it.category.equals("Sports", ignoreCase = true) ||
            it.isFavorite
        }
      (if (preferred.isNotEmpty()) preferred else channels).take(5)
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
  ) {
    Text(
      text = match.league.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = PitchEmerald,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "${match.homeTeam.name} vs ${match.awayTeam.name}",
      style = MaterialTheme.typography.titleLarge,
    )
    Text(
      text = "${match.statusDetail} • ${match.venue}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(Modifier.height(16.dp))
    Text(
      text = "Available Sports Channels",
      style = MaterialTheme.typography.titleMedium,
    )
    Spacer(Modifier.height(8.dp))

    suggestedChannels.forEach { channel ->
      Surface(
        onClick = { onWatchChannel(channel) },
        color = StadiumSurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StadiumBorder),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = channel.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${channel.category} • ${channel.playlistSource}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play ${channel.name}",
            tint = PitchEmerald,
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
      value = customUrl,
      onValueChange = { customUrl = it },
      label = { Text("Or paste direct HLS (.m3u8) stream URL") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("match_custom_url_input"),
    )
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onOpenAllChannels,
        modifier = Modifier.weight(1f),
      ) {
        Text("All Channels")
      }
      Button(
        onClick = {
          if (customUrl.trim().startsWith("http", ignoreCase = true)) {
            onWatchCustomUrl(match.title.ifBlank { "Live Match Stream" }, customUrl.trim())
          }
        },
        enabled = customUrl.trim().startsWith("http", ignoreCase = true),
        modifier = Modifier.weight(1f).testTag("match_play_custom_url_button"),
      ) {
        Text("Play Stream")
      }
    }
  }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.TvChannel
import com.example.ui.SportCastUiState
import com.example.ui.UiState
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.WarmGold

private val channelCategories = listOf("All", "Favorites", "Cricket", "Football", "Sports", "News", "Custom")

@Composable
fun ChannelsScreen(
  uiState: SportCastUiState,
  filteredChannels: List<TvChannel>,
  onSearchChange: (String) -> Unit,
  onSelectCategory: (String) -> Unit,
  onRefresh: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onDeleteCustomChannel: (String) -> Unit,
  onWatchChannel: (TvChannel) -> Unit,
  onNavigateToPlaylists: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val allChannels = (uiState.channelsState as? UiState.Success)?.data.orEmpty()
  val recentChannels =
    remember(allChannels, uiState.recentChannelIds) {
      uiState.recentChannelIds.mapNotNull { id -> allChannels.firstOrNull { it.id == id } }
    }

  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 165.dp),
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "LIVE CHANNELS",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${allChannels.size} channels loaded from active playlists",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(48.dp).testTag("refresh_channels_button"),
          ) {
            if (uiState.isRefreshingChannels) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.Refresh, contentDescription = "Refresh channels")
            }
          }
          IconButton(
            onClick = onNavigateToPlaylists,
            modifier = Modifier.size(48.dp).testTag("channels_add_source_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add M3U playlist or stream")
          }
        }
      }
    }

    item(span = { GridItemSpan(maxLineSpan) }) {
      OutlinedTextField(
        value = uiState.channelSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search cricket, football, sports TV...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.channelSearchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("channel_search_input"),
      )
    }

    item(span = { GridItemSpan(maxLineSpan) }) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(channelCategories) { cat ->
          FilterChip(
            selected = uiState.selectedChannelCategory == cat,
            onClick = { onSelectCategory(cat) },
            label = { Text(cat) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier = Modifier.testTag("channel_category_${cat.lowercase()}"),
          )
        }
      }
    }

    if (recentChannels.isNotEmpty() && uiState.channelSearchQuery.isBlank() && uiState.selectedChannelCategory == "All") {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Column {
          Text(
            text = "RECENTLY WATCHED",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(recentChannels, key = { "recent_${it.id}" }) { ch ->
              Surface(
                onClick = { onWatchChannel(ch) },
                color = StadiumSurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StadiumBorder),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = PitchEmerald,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = ch.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }

    when (val state = uiState.channelsState) {
      is UiState.Loading -> {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
      }

      is UiState.Error -> {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRefresh) { Text("Retry Playlists") }
          }
        }
      }

      is UiState.Success -> {
        if (filteredChannels.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
              colors = CardDefaults.cardColors(containerColor = StadiumSurface),
              border = BorderStroke(1.dp, StadiumBorder),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  Icons.Filled.LiveTv,
                  contentDescription = null,
                  tint = FloodlightCyan,
                  modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text("No channels matched", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Try another filter or import your own M3U / HLS stream in Playlists.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onNavigateToPlaylists) {
                  Text("Manage Playlists")
                }
              }
            }
          }
        } else {
          items(filteredChannels, key = { it.id }) { channel ->
            ChannelGridCard(
              channel = channel,
              onPlay = { onWatchChannel(channel) },
              onToggleFavorite = { onToggleFavorite(channel.id) },
              onDeleteCustom = { onDeleteCustomChannel(channel.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChannelGridCard(
  channel: TvChannel,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDeleteCustom: () -> Unit,
) {
  val accent =
    when (channel.category) {
      "Cricket" -> PitchEmerald
      "Football" -> FloodlightCyan
      "News" -> BroadcastCrimson
      else -> PitchEmerald
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = StadiumSurface),
    border = BorderStroke(1.dp, StadiumBorder),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay).testTag("channel_card_${channel.id}"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        if (!channel.logoUrl.isNullOrBlank()) {
          AsyncImage(
            model = channel.logoUrl,
            contentDescription = channel.name,
            contentScale = ContentScale.Fit,
            modifier =
              Modifier.size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StadiumSurfaceHigh)
                .padding(4.dp),
          )
        } else {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = channel.name.take(2).uppercase(),
              style = MaterialTheme.typography.titleMedium,
              color = accent,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Row {
          if (channel.isCustom) {
            IconButton(
              onClick = onDeleteCustom,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Remove ${channel.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp).testTag("favorite_button_${channel.id}"),
          ) {
            Icon(
              imageVector = if (channel.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
              contentDescription = if (channel.isFavorite) "Remove favorite" else "Add favorite",
              tint = if (channel.isFavorite) WarmGold else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = channel.name,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        minLines = 2,
      )

      Spacer(Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = accent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = channel.category.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }

        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(PitchEmerald.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play ${channel.name}",
            tint = PitchEmerald,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

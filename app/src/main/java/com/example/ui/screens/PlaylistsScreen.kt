package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlaylistSource
import com.example.model.TvChannel
import com.example.ui.SportCastUiState
import com.example.ui.UiState
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumSurface

@Composable
fun PlaylistsScreen(
  uiState: SportCastUiState,
  onTogglePlaylist: (String, Boolean) -> Unit,
  onAddPlaylist: (String, String) -> Unit,
  onRemovePlaylist: (String) -> Unit,
  onAddDirectStream: (String, String, String) -> Unit,
  onRemoveCustomChannel: (String) -> Unit,
  onWatchChannel: (TvChannel) -> Unit,
  onRefreshAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddPlaylistDialog by remember { mutableStateOf(false) }
  var showAddStreamDialog by remember { mutableStateOf(false) }

  val customChannels =
    ((uiState.channelsState as? UiState.Success)?.data.orEmpty()).filter { it.isCustom }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("PLAYLISTS & STREAMS", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Import M3U/M3U8 playlists or direct live stream URLs",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onRefreshAll,
          modifier = Modifier.size(48.dp).testTag("sync_playlists_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = "Sync all playlists")
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { showAddPlaylistDialog = true },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = PitchEmerald,
              contentColor = Color(0xFF00210D),
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("add_m3u_playlist_button"),
        ) {
          Icon(Icons.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add M3U URL")
        }
        OutlinedButton(
          onClick = { showAddStreamDialog = true },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("add_direct_stream_button"),
        ) {
          Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Direct Stream")
        }
      }
    }

    item {
      Text(
        text = "PLAYLIST SOURCES",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    items(uiState.playlists, key = { it.id }) { source ->
      PlaylistSourceCard(
        source = source,
        onToggle = { enabled -> onTogglePlaylist(source.id, enabled) },
        onRemove = { onRemovePlaylist(source.id) },
      )
    }

    if (customChannels.isNotEmpty()) {
      item {
        Spacer(Modifier.height(6.dp))
        Text(
          text = "SAVED DIRECT STREAMS",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      items(customChannels, key = { "saved_${it.id}" }) { ch ->
        Card(
          colors = CardDefaults.cardColors(containerColor = StadiumSurface),
          border = BorderStroke(1.dp, StadiumBorder),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = ch.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${ch.category} • ${ch.streamUrl}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onWatchChannel(ch) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${ch.name}", tint = PitchEmerald)
            }
            IconButton(
              onClick = { onRemoveCustomChannel(ch.id) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${ch.name}")
            }
          }
        }
      }
    }
  }

  if (showAddPlaylistDialog) {
    AddM3uPlaylistDialog(
      onDismiss = { showAddPlaylistDialog = false },
      onConfirm = { name, url ->
        showAddPlaylistDialog = false
        onAddPlaylist(name, url)
      },
    )
  }

  if (showAddStreamDialog) {
    AddDirectStreamDialog(
      onDismiss = { showAddStreamDialog = false },
      onConfirm = { name, url, category ->
        showAddStreamDialog = false
        onAddDirectStream(name, url, category)
      },
    )
  }
}

@Composable
private fun PlaylistSourceCard(
  source: PlaylistSource,
  onToggle: (Boolean) -> Unit,
  onRemove: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = StadiumSurface),
    border = BorderStroke(1.dp, StadiumBorder),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = source.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(Modifier.width(8.dp))
          Surface(
            color = FloodlightCyan.copy(alpha = 0.14f),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = if (source.isEnabled) "${source.channelCount} ch" else "Off",
              style = MaterialTheme.typography.labelSmall,
              color = FloodlightCyan,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = source.url,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!source.lastError.isNullOrBlank() && source.isEnabled) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Sync warning: ${source.lastError}",
            style = MaterialTheme.typography.labelSmall,
            color = BroadcastCrimson,
          )
        }
      }
      if (!source.isBuiltIn) {
        IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist")
        }
      }
      Switch(
        checked = source.isEnabled,
        onCheckedChange = onToggle,
        modifier = Modifier.testTag("playlist_switch_${source.id}"),
      )
    }
  }
}

@Composable
private fun AddM3uPlaylistDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add M3U / M3U8 Playlist") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Playlist Name") },
          placeholder = { Text("e.g. Global Sports TV") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_playlist_name_input"),
        )
        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("Playlist URL (.m3u / .m3u8)") },
          placeholder = { Text("https://.../playlist.m3u") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_playlist_url_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name, url) },
        enabled = url.trim().startsWith("http", ignoreCase = true),
        modifier = Modifier.testTag("dialog_playlist_save_button"),
      ) {
        Text("Import")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun AddDirectStreamDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Cricket") }
  val categories = listOf("Cricket", "Football", "Sports", "News")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Direct Live Stream") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Channel Name") },
          placeholder = { Text("e.g. Live Match Feed") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_stream_name_input"),
        )
        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("Stream URL (.m3u8, .mpd, .mp4)") },
          placeholder = { Text("https://.../stream.m3u8") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_stream_url_input"),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(categories) { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name, url, category) },
        enabled = url.trim().startsWith("http", ignoreCase = true),
        modifier = Modifier.testTag("dialog_stream_save_button"),
      ) {
        Text("Save & Play")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

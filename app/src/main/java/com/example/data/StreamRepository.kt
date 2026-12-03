package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PlaylistSource
import com.example.model.TvChannel
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

private val Context.streamDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "sportcast_prefs")

class StreamRepository(
  private val context: Context,
  private val client: OkHttpClient,
) {

  private val json = Json { ignoreUnknownKeys = true }

  private object Keys {
    val FAVORITE_IDS = stringSetPreferencesKey("favorite_channel_ids")
    val DISABLED_BUILTINS = stringSetPreferencesKey("disabled_builtin_playlists")
    val CUSTOM_PLAYLISTS_JSON = stringPreferencesKey("custom_playlists_json")
    val CUSTOM_CHANNELS_JSON = stringPreferencesKey("custom_channels_json")
    val RECENT_IDS_JSON = stringPreferencesKey("recent_channel_ids_json")
  }

  val builtInPlaylists =
    listOf(
      PlaylistSource(
        id = "builtin_iptv_sports",
        name = "Public Sports TV (Free-to-Air)",
        url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
        isBuiltIn = true,
        isEnabled = true,
      ),
      PlaylistSource(
        id = "builtin_iptv_news",
        name = "Public Live News (Free-to-Air)",
        url = "https://iptv-org.github.io/iptv/categories/news.m3u",
        isBuiltIn = true,
        isEnabled = false,
      ),
    )

  private val openReferenceChannels =
    listOf(
      TvChannel(
        id = "ref_mux_live_hls",
        name = "Mux Live Broadcast Test (HLS)",
        streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
        category = "Sports",
        playlistSource = "Open HLS Reference",
      ),
      TvChannel(
        id = "ref_unified_live_hls",
        name = "Unified Live Timecode Stream",
        streamUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
        category = "Sports",
        playlistSource = "Open HLS Reference",
      ),
    )

  val favoriteIdsFlow: Flow<Set<String>> =
    context.streamDataStore.data.map { prefs -> prefs[Keys.FAVORITE_IDS] ?: emptySet() }

  val customPlaylistsFlow: Flow<List<PlaylistSource>> =
    context.streamDataStore.data.map { prefs ->
      val raw = prefs[Keys.CUSTOM_PLAYLISTS_JSON] ?: "[]"
      runCatching { json.decodeFromString<List<PlaylistSource>>(raw) }.getOrDefault(emptyList())
    }

  val customChannelsFlow: Flow<List<TvChannel>> =
    context.streamDataStore.data.map { prefs ->
      val raw = prefs[Keys.CUSTOM_CHANNELS_JSON] ?: "[]"
      runCatching { json.decodeFromString<List<TvChannel>>(raw) }.getOrDefault(emptyList())
    }

  val disabledBuiltInsFlow: Flow<Set<String>> =
    context.streamDataStore.data.map { prefs ->
      prefs[Keys.DISABLED_BUILTINS] ?: setOf("builtin_iptv_news")
    }

  val recentChannelIdsFlow: Flow<List<String>> =
    context.streamDataStore.data.map { prefs ->
      val raw = prefs[Keys.RECENT_IDS_JSON] ?: "[]"
      runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

  suspend fun toggleFavorite(channelId: String) {
    context.streamDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_IDS] ?: emptySet()
      prefs[Keys.FAVORITE_IDS] =
        if (current.contains(channelId)) current - channelId else current + channelId
    }
  }

  suspend fun recordWatched(channelId: String) {
    context.streamDataStore.edit { prefs ->
      val current =
        runCatching {
          json.decodeFromString<List<String>>(prefs[Keys.RECENT_IDS_JSON] ?: "[]")
        }.getOrDefault(emptyList())
      val updated = (listOf(channelId) + current.filterNot { it == channelId }).take(15)
      prefs[Keys.RECENT_IDS_JSON] = json.encodeToString(updated)
    }
  }

  suspend fun togglePlaylistEnabled(playlistId: String, enabled: Boolean) {
    context.streamDataStore.edit { prefs ->
      val isBuiltIn = builtInPlaylists.any { it.id == playlistId }
      if (isBuiltIn) {
        val disabled = prefs[Keys.DISABLED_BUILTINS] ?: setOf("builtin_iptv_news")
        prefs[Keys.DISABLED_BUILTINS] = if (enabled) disabled - playlistId else disabled + playlistId
      } else {
        val list =
          runCatching {
            json.decodeFromString<List<PlaylistSource>>(prefs[Keys.CUSTOM_PLAYLISTS_JSON] ?: "[]")
          }.getOrDefault(emptyList())
        val updated = list.map { if (it.id == playlistId) it.copy(isEnabled = enabled) else it }
        prefs[Keys.CUSTOM_PLAYLISTS_JSON] = json.encodeToString(updated)
      }
    }
  }

  suspend fun addCustomPlaylist(name: String, url: String) {
    val cleanUrl = url.trim()
    val cleanName = name.trim().ifBlank { "Custom Playlist" }
    context.streamDataStore.edit { prefs ->
      val list =
        runCatching {
          json.decodeFromString<List<PlaylistSource>>(prefs[Keys.CUSTOM_PLAYLISTS_JSON] ?: "[]")
        }.getOrDefault(emptyList())
      val newSource =
        PlaylistSource(
          id = "custom_${UUID.randomUUID().toString().take(8)}",
          name = cleanName,
          url = cleanUrl,
          isBuiltIn = false,
          isEnabled = true,
        )
      prefs[Keys.CUSTOM_PLAYLISTS_JSON] = json.encodeToString(listOf(newSource) + list)
    }
  }

  suspend fun removeCustomPlaylist(playlistId: String) {
    context.streamDataStore.edit { prefs ->
      val list =
        runCatching {
          json.decodeFromString<List<PlaylistSource>>(prefs[Keys.CUSTOM_PLAYLISTS_JSON] ?: "[]")
        }.getOrDefault(emptyList())
      prefs[Keys.CUSTOM_PLAYLISTS_JSON] = json.encodeToString(list.filterNot { it.id == playlistId })
    }
  }

  suspend fun addCustomChannel(name: String, streamUrl: String, category: String) {
    val cleanUrl = streamUrl.trim()
    val cleanName = name.trim().ifBlank { "Custom Live Stream" }
    val id = M3uParser.buildChannelId(null, cleanName, cleanUrl)
    val newChannel =
      TvChannel(
        id = id,
        name = cleanName,
        streamUrl = cleanUrl,
        category = category.ifBlank { "Sports" },
        playlistSource = "Custom Streams",
        isCustom = true,
      )
    context.streamDataStore.edit { prefs ->
      val current =
        runCatching {
          json.decodeFromString<List<TvChannel>>(prefs[Keys.CUSTOM_CHANNELS_JSON] ?: "[]")
        }.getOrDefault(emptyList())
      val updated = listOf(newChannel) + current.filterNot { it.streamUrl == cleanUrl }
      prefs[Keys.CUSTOM_CHANNELS_JSON] = json.encodeToString(updated)
    }
  }

  suspend fun removeCustomChannel(channelId: String) {
    context.streamDataStore.edit { prefs ->
      val current =
        runCatching {
          json.decodeFromString<List<TvChannel>>(prefs[Keys.CUSTOM_CHANNELS_JSON] ?: "[]")
        }.getOrDefault(emptyList())
      prefs[Keys.CUSTOM_CHANNELS_JSON] = json.encodeToString(current.filterNot { it.id == channelId })
    }
  }

  suspend fun fetchAllChannels(): Pair<List<PlaylistSource>, List<TvChannel>> = coroutineScope {
    val prefs = context.streamDataStore.data.first()
    val disabledBuiltIns = prefs[Keys.DISABLED_BUILTINS] ?: setOf("builtin_iptv_news")
    val favorites = prefs[Keys.FAVORITE_IDS] ?: emptySet()
    val customPlaylists =
      runCatching {
        json.decodeFromString<List<PlaylistSource>>(prefs[Keys.CUSTOM_PLAYLISTS_JSON] ?: "[]")
      }.getOrDefault(emptyList())
    val customChannels =
      runCatching {
        json.decodeFromString<List<TvChannel>>(prefs[Keys.CUSTOM_CHANNELS_JSON] ?: "[]")
      }.getOrDefault(emptyList())

    val allSources =
      builtInPlaylists.map { it.copy(isEnabled = !disabledBuiltIns.contains(it.id)) } +
        customPlaylists

    val fetchedPerSource =
      allSources
        .map { source ->
          async(Dispatchers.IO) {
            if (!source.isEnabled) {
              source.copy(channelCount = 0, lastError = null) to emptyList()
            } else {
              fetchSingleM3u(source, favorites)
            }
          }
        }
        .awaitAll()

    val updatedSources = fetchedPerSource.map { it.first }
    val remoteChannels = fetchedPerSource.flatMap { it.second }

    val mergedChannels =
      (customChannels.map { it.copy(isFavorite = favorites.contains(it.id)) } +
          remoteChannels +
          openReferenceChannels.map { it.copy(isFavorite = favorites.contains(it.id)) })
        .distinctBy { it.streamUrl }

    updatedSources to mergedChannels
  }

  private suspend fun fetchSingleM3u(
    source: PlaylistSource,
    favorites: Set<String>,
  ): Pair<PlaylistSource, List<TvChannel>> =
    withContext(Dispatchers.IO) {
      try {
        val req =
          Request.Builder()
            .url(source.url)
            .header("User-Agent", "SportCastTV/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IOException("HTTP ${resp.code}")
          }
          val body = resp.body?.string().orEmpty()
          val parsed =
            M3uParser.parse(
              content = body,
              sourceName = source.name,
              favoriteIds = favorites,
              isCustom = !source.isBuiltIn,
            )
          source.copy(channelCount = parsed.size, lastError = null) to parsed
        }
      } catch (e: Exception) {
        source.copy(channelCount = 0, lastError = e.message ?: "Failed to load") to emptyList()
      }
    }
}

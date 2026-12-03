package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EspnScoreboardService
import com.example.data.StreamRepository
import com.example.model.LiveMatch
import com.example.model.MatchStatus
import com.example.model.PlaylistSource
import com.example.model.SportType
import com.example.model.TvChannel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

data class SportCastUiState(
  val matchesState: UiState<List<LiveMatch>> = UiState.Loading,
  val channelsState: UiState<List<TvChannel>> = UiState.Loading,
  val playlists: List<PlaylistSource> = emptyList(),
  val selectedSport: SportType = SportType.ALL,
  val liveOnlyMatches: Boolean = false,
  val channelSearchQuery: String = "",
  val selectedChannelCategory: String = "All",
  val favoriteIds: Set<String> = emptySet(),
  val recentChannelIds: List<String> = emptyList(),
  val selectedMatchForSheet: LiveMatch? = null,
  val isRefreshingMatches: Boolean = false,
  val isRefreshingChannels: Boolean = false,
  val snackbarMessage: String? = null,
)

class SportCastViewModel(application: Application) : AndroidViewModel(application) {

  private val okHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val scoreboardService = EspnScoreboardService(okHttpClient)
  private val streamRepository = StreamRepository(application.applicationContext, okHttpClient)

  private val _uiState = MutableStateFlow(SportCastUiState())
  val uiState: StateFlow<SportCastUiState> = _uiState.asStateFlow()

  init {
    observePreferences()
    refreshMatches()
    refreshChannels()
  }

  private fun observePreferences() {
    viewModelScope.launch {
      streamRepository.favoriteIdsFlow.collectLatest { favs ->
        _uiState.update { state ->
          val updatedChannels =
            when (val cs = state.channelsState) {
              is UiState.Success ->
                UiState.Success(cs.data.map { it.copy(isFavorite = favs.contains(it.id)) })
              else -> cs
            }
          state.copy(favoriteIds = favs, channelsState = updatedChannels)
        }
      }
    }
    viewModelScope.launch {
      streamRepository.recentChannelIdsFlow.collectLatest { recents ->
        _uiState.update { it.copy(recentChannelIds = recents) }
      }
    }
  }

  fun refreshMatches() {
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          isRefreshingMatches = true,
          matchesState =
            if (state.matchesState is UiState.Error) UiState.Loading else state.matchesState,
        )
      }
      val result = scoreboardService.fetchAllMatches()
      _uiState.update { state ->
        result.fold(
          onSuccess = { matches ->
            state.copy(
              matchesState = UiState.Success(matches),
              isRefreshingMatches = false,
            )
          },
          onFailure = { error ->
            state.copy(
              matchesState =
                if (state.matchesState is UiState.Success) state.matchesState
                else UiState.Error(error.message ?: "Unable to load live match feeds"),
              isRefreshingMatches = false,
              snackbarMessage = "Scoreboard refresh failed: ${error.localizedMessage ?: "Network error"}",
            )
          },
        )
      }
    }
  }

  fun refreshChannels() {
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          isRefreshingChannels = true,
          channelsState =
            if (state.channelsState is UiState.Error) UiState.Loading else state.channelsState,
        )
      }
      try {
        val (sources, channels) = streamRepository.fetchAllChannels()
        _uiState.update {
          it.copy(
            playlists = sources,
            channelsState = UiState.Success(channels),
            isRefreshingChannels = false,
          )
        }
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            channelsState = UiState.Error(e.message ?: "Failed to load playlists"),
            isRefreshingChannels = false,
          )
        }
      }
    }
  }

  fun selectSport(sport: SportType) {
    _uiState.update { it.copy(selectedSport = sport) }
  }

  fun toggleLiveOnlyMatches() {
    _uiState.update { it.copy(liveOnlyMatches = !it.liveOnlyMatches) }
  }

  fun setChannelSearchQuery(query: String) {
    _uiState.update { it.copy(channelSearchQuery = query) }
  }

  fun selectChannelCategory(category: String) {
    _uiState.update { it.copy(selectedChannelCategory = category) }
  }

  fun openMatchSheet(match: LiveMatch?) {
    _uiState.update { it.copy(selectedMatchForSheet = match) }
  }

  fun toggleFavorite(channelId: String) {
    viewModelScope.launch { streamRepository.toggleFavorite(channelId) }
  }

  fun recordWatched(channelId: String) {
    viewModelScope.launch { streamRepository.recordWatched(channelId) }
  }

  fun togglePlaylistEnabled(playlistId: String, enabled: Boolean) {
    viewModelScope.launch {
      streamRepository.togglePlaylistEnabled(playlistId, enabled)
      refreshChannels()
    }
  }

  fun addCustomPlaylist(name: String, url: String) {
    if (!url.trim().startsWith("http", ignoreCase = true)) {
      _uiState.update { it.copy(snackbarMessage = "Enter a valid http:// or https:// M3U URL") }
      return
    }
    viewModelScope.launch {
      streamRepository.addCustomPlaylist(name, url)
      _uiState.update { it.copy(snackbarMessage = "Playlist added & syncing channels...") }
      refreshChannels()
    }
  }

  fun removeCustomPlaylist(playlistId: String) {
    viewModelScope.launch {
      streamRepository.removeCustomPlaylist(playlistId)
      _uiState.update { it.copy(snackbarMessage = "Playlist removed") }
      refreshChannels()
    }
  }

  fun addCustomChannel(name: String, streamUrl: String, category: String) {
    if (!streamUrl.trim().startsWith("http", ignoreCase = true)) {
      _uiState.update { it.copy(snackbarMessage = "Enter a valid http:// or https:// stream URL") }
      return
    }
    viewModelScope.launch {
      streamRepository.addCustomChannel(name, streamUrl, category)
      _uiState.update { it.copy(snackbarMessage = "Channel saved to Live TV") }
      refreshChannels()
    }
  }

  fun removeCustomChannel(channelId: String) {
    viewModelScope.launch {
      streamRepository.removeCustomChannel(channelId)
      _uiState.update { it.copy(snackbarMessage = "Custom stream removed") }
      refreshChannels()
    }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun filteredMatches(): List<LiveMatch> {
    val state = _uiState.value
    val list = (state.matchesState as? UiState.Success)?.data ?: return emptyList()
    return list.filter { match ->
      val sportMatch = state.selectedSport == SportType.ALL || match.sport == state.selectedSport
      val liveMatch = !state.liveOnlyMatches || match.status == MatchStatus.LIVE
      sportMatch && liveMatch
    }
  }

  fun filteredChannels(): List<TvChannel> {
    val state = _uiState.value
    val list = (state.channelsState as? UiState.Success)?.data ?: return emptyList()
    val query = state.channelSearchQuery.trim().lowercase()
    return list.filter { ch ->
      val catOk =
        when (state.selectedChannelCategory) {
          "All" -> true
          "Favorites" -> ch.isFavorite
          "Custom" -> ch.isCustom
          else -> ch.category.equals(state.selectedChannelCategory, ignoreCase = true)
        }
      val searchOk =
        query.isEmpty() ||
          ch.name.lowercase().contains(query) ||
          ch.category.lowercase().contains(query) ||
          ch.playlistSource.lowercase().contains(query)
      catOk && searchOk
    }
  }
}

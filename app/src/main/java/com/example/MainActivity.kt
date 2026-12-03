package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.TvChannel
import com.example.ui.SportCastViewModel
import com.example.ui.UiState
import com.example.ui.navigation.ChannelsRoute
import com.example.ui.navigation.MatchesRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.PlaylistsRoute
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SportCastTheme
import com.example.ui.theme.StadiumBg
import com.example.ui.theme.StadiumSurface

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      SportCastTheme(darkTheme = true) {
        SportCastApp()
      }
    }
  }
}

@Composable
fun SportCastApp(viewModel: SportCastViewModel = viewModel()) {
  val navController = rememberNavController()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val isPlayerScreen = currentDestination?.hasRoute<PlayerRoute>() == true

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val allChannels = (uiState.channelsState as? UiState.Success)?.data.orEmpty()

  val openPlayer: (TvChannel) -> Unit = { channel ->
    viewModel.recordWatched(channel.id)
    navController.navigate(
      PlayerRoute(
        channelId = channel.id,
        channelName = channel.name,
        streamUrl = channel.streamUrl,
        category = channel.category,
      )
    )
  }

  val navigateTab: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp && !isPlayerScreen

    Scaffold(
      containerColor = StadiumBg,
      contentWindowInsets =
        if (isPlayerScreen) WindowInsets(0, 0, 0, 0) else WindowInsets.statusBars,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!isPlayerScreen && !useRail) {
          NavigationBar(containerColor = StadiumSurface) {
            val matchesSelected = currentDestination?.hasRoute<MatchesRoute>() == true
            val channelsSelected = currentDestination?.hasRoute<ChannelsRoute>() == true
            val playlistsSelected = currentDestination?.hasRoute<PlaylistsRoute>() == true

            NavigationBarItem(
              selected = matchesSelected,
              onClick = { navigateTab(MatchesRoute) },
              icon = {
                Icon(
                  if (matchesSelected) Icons.Filled.SportsScore else Icons.Outlined.SportsScore,
                  contentDescription = "Matches",
                )
              },
              label = { Text("Matches") },
              colors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = PitchEmerald,
                  selectedTextColor = PitchEmerald,
                  indicatorColor = Color(0xFF003919),
                ),
              modifier = Modifier.testTag("nav_matches"),
            )
            NavigationBarItem(
              selected = channelsSelected,
              onClick = { navigateTab(ChannelsRoute) },
              icon = {
                Icon(
                  if (channelsSelected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv,
                  contentDescription = "Live TV",
                )
              },
              label = { Text("Live TV") },
              colors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = PitchEmerald,
                  selectedTextColor = PitchEmerald,
                  indicatorColor = Color(0xFF003919),
                ),
              modifier = Modifier.testTag("nav_channels"),
            )
            NavigationBarItem(
              selected = playlistsSelected,
              onClick = { navigateTab(PlaylistsRoute) },
              icon = {
                Icon(
                  if (playlistsSelected) Icons.Filled.PlaylistPlay else Icons.Outlined.PlaylistPlay,
                  contentDescription = "Playlists",
                )
              },
              label = { Text("Playlists") },
              colors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = PitchEmerald,
                  selectedTextColor = PitchEmerald,
                  indicatorColor = Color(0xFF003919),
                ),
              modifier = Modifier.testTag("nav_playlists"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          val matchesSelected = currentDestination?.hasRoute<MatchesRoute>() == true
          val channelsSelected = currentDestination?.hasRoute<ChannelsRoute>() == true
          val playlistsSelected = currentDestination?.hasRoute<PlaylistsRoute>() == true

          NavigationRail(containerColor = StadiumSurface) {
            NavigationRailItem(
              selected = matchesSelected,
              onClick = { navigateTab(MatchesRoute) },
              icon = {
                Icon(
                  if (matchesSelected) Icons.Filled.SportsScore else Icons.Outlined.SportsScore,
                  contentDescription = "Matches",
                )
              },
              label = { Text("Matches") },
            )
            NavigationRailItem(
              selected = channelsSelected,
              onClick = { navigateTab(ChannelsRoute) },
              icon = {
                Icon(
                  if (channelsSelected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv,
                  contentDescription = "Live TV",
                )
              },
              label = { Text("Live TV") },
            )
            NavigationRailItem(
              selected = playlistsSelected,
              onClick = { navigateTab(PlaylistsRoute) },
              icon = {
                Icon(
                  if (playlistsSelected) Icons.Filled.PlaylistPlay else Icons.Outlined.PlaylistPlay,
                  contentDescription = "Playlists",
                )
              },
              label = { Text("Playlists") },
            )
          }
        }

        NavHost(
          navController = navController,
          startDestination = MatchesRoute,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<MatchesRoute> {
            MatchesScreen(
              uiState = uiState,
              filteredMatches = viewModel.filteredMatches(),
              allChannels = allChannels,
              onSelectSport = viewModel::selectSport,
              onToggleLiveOnly = viewModel::toggleLiveOnlyMatches,
              onRefresh = viewModel::refreshMatches,
              onOpenMatchSheet = viewModel::openMatchSheet,
              onWatchChannel = openPlayer,
              onWatchCustomUrl = { title, url ->
                navController.navigate(
                  PlayerRoute(
                    channelId = "direct_${url.hashCode()}",
                    channelName = title,
                    streamUrl = url,
                    category = "Live Match",
                  )
                )
              },
              onNavigateToChannels = { navigateTab(ChannelsRoute) },
            )
          }

          composable<ChannelsRoute> {
            ChannelsScreen(
              uiState = uiState,
              filteredChannels = viewModel.filteredChannels(),
              onSearchChange = viewModel::setChannelSearchQuery,
              onSelectCategory = viewModel::selectChannelCategory,
              onRefresh = viewModel::refreshChannels,
              onToggleFavorite = viewModel::toggleFavorite,
              onDeleteCustomChannel = viewModel::removeCustomChannel,
              onWatchChannel = openPlayer,
              onNavigateToPlaylists = { navigateTab(PlaylistsRoute) },
            )
          }

          composable<PlaylistsRoute> {
            PlaylistsScreen(
              uiState = uiState,
              onTogglePlaylist = viewModel::togglePlaylistEnabled,
              onAddPlaylist = viewModel::addCustomPlaylist,
              onRemovePlaylist = viewModel::removeCustomPlaylist,
              onAddDirectStream = { name, url, category ->
                viewModel.addCustomChannel(name, url, category)
                navController.navigate(
                  PlayerRoute(
                    channelId = "custom_${url.hashCode()}",
                    channelName = name.ifBlank { "Live Stream" },
                    streamUrl = url.trim(),
                    category = category,
                  )
                )
              },
              onRemoveCustomChannel = viewModel::removeCustomChannel,
              onWatchChannel = openPlayer,
              onRefreshAll = viewModel::refreshChannels,
            )
          }

          composable<PlayerRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PlayerRoute>()
            PlayerScreen(
              channelId = route.channelId,
              channelName = route.channelName,
              streamUrl = route.streamUrl,
              category = route.category,
              relatedChannels = allChannels.take(30),
              onSwitchChannel = { next ->
                viewModel.recordWatched(next.id)
                navController.navigate(
                  PlayerRoute(
                    channelId = next.id,
                    channelName = next.name,
                    streamUrl = next.streamUrl,
                    category = next.category,
                  )
                ) {
                  popUpTo<PlayerRoute> { inclusive = true }
                }
              },
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}

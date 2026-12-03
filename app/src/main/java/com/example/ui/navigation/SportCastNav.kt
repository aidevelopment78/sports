package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object MatchesRoute

@Serializable data object ChannelsRoute

@Serializable data object PlaylistsRoute

@Serializable
data class PlayerRoute(
  val channelId: String,
  val channelName: String,
  val streamUrl: String,
  val category: String,
)

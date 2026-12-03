package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.PlayerResizeMode
import com.example.model.TvChannel
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBg
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceHigh
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  channelId: String,
  channelName: String,
  streamUrl: String,
  category: String,
  relatedChannels: List<TvChannel>,
  onSwitchChannel: (TvChannel) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val activity = remember(context) { context.findActivity() }

  var isFullscreen by remember { mutableStateOf(false) }
  var controlsVisible by remember { mutableStateOf(true) }
  var isControlsLocked by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(true) }
  var isBuffering by remember { mutableStateOf(true) }
  var isMuted by remember { mutableStateOf(false) }
  var isLiveStream by remember { mutableStateOf(true) }
  var resizeMode by remember { mutableStateOf(PlayerResizeMode.FIT) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val exoPlayer = remember(context) {
    val httpFactory =
      DefaultHttpDataSource.Factory()
        .setUserAgent("SportCastTV/1.0 (Android; ExoPlayer)")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(20_000)

    ExoPlayer.Builder(context)
      .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
      .setLivePlaybackSpeedControl(
        DefaultLivePlaybackSpeedControl.Builder()
          .setFallbackMaxPlaybackSpeed(1.04f)
          .build()
      )
      .build()
      .apply {
        playWhenReady = true
      }
  }

  // Load new stream whenever streamUrl changes
  LaunchedEffect(streamUrl) {
    errorMessage = null
    isBuffering = true
    val mediaItem =
      MediaItem.Builder()
        .setUri(streamUrl)
        .setLiveConfiguration(
          MediaItem.LiveConfiguration.Builder()
            .setMaxPlaybackSpeed(1.02f)
            .build()
        )
        .build()
    exoPlayer.setMediaItem(mediaItem)
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
  }

  // Auto-hide player controls after 4 seconds
  LaunchedEffect(controlsVisible, isPlaying, isControlsLocked) {
    if (controlsVisible && isPlaying && !isControlsLocked) {
      delay(4000)
      controlsVisible = false
    }
  }

  // Sync fullscreen orientation and immersive system bars
  DisposableEffect(isFullscreen) {
    val window = activity?.window
    if (window != null) {
      val controller = WindowCompat.getInsetsController(window, view)
      if (isFullscreen) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
    onDispose { }
  }

  // Player listener & lifecycle cleanup
  DisposableEffect(exoPlayer, lifecycleOwner) {
    val listener =
      object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          isBuffering = playbackState == Player.STATE_BUFFERING
          if (playbackState == Player.STATE_READY) {
            errorMessage = null
            isLiveStream = exoPlayer.isCurrentMediaItemLive
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            exoPlayer.seekToDefaultPosition()
            exoPlayer.prepare()
          } else {
            isBuffering = false
            errorMessage = "Stream error (${error.errorCodeName}). Tap Retry to reconnect."
          }
        }
      }
    exoPlayer.addListener(listener)

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
        Lifecycle.Event.ON_RESUME -> if (errorMessage == null) exoPlayer.play()
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      exoPlayer.removeListener(listener)
      exoPlayer.release()
      activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      activity?.window?.let { w ->
        WindowCompat.getInsetsController(w, view).show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  BackHandler {
    if (isFullscreen) {
      isFullscreen = false
    } else {
      onBack()
    }
  }

  Column(
    modifier = modifier.fillMaxSize().background(StadiumBg),
  ) {
    val videoContainerModifier =
      if (isFullscreen) {
        Modifier.fillMaxSize().background(Color.Black)
      } else {
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .aspectRatio(16f / 9f)
          .background(Color.Black)
      }

    Box(
      modifier =
        videoContainerModifier.clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {
          controlsVisible = !controlsVisible
        },
    ) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            player = exoPlayer
            useController = false
            keepScreenOn = true
          }
        },
        update = { playerView ->
          playerView.player = exoPlayer
          playerView.resizeMode =
            when (resizeMode) {
              PlayerResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
              PlayerResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
              PlayerResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        modifier = Modifier.fillMaxSize(),
      )

      if (isBuffering && errorMessage == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = PitchEmerald)
        }
      }

      if (errorMessage != null) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color(0xCC090D16)),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp),
          ) {
            Text(
              text = errorMessage ?: "Unable to play stream",
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White,
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = {
                errorMessage = null
                isBuffering = true
                exoPlayer.seekToDefaultPosition()
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
              },
              colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = Color(0xFF00210D)),
              modifier = Modifier.testTag("player_retry_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Retry Stream")
            }
          }
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = controlsVisible && errorMessage == null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        PlayerHudOverlay(
          channelName = channelName,
          category = category,
          isPlaying = isPlaying,
          isMuted = isMuted,
          isLive = isLiveStream,
          isFullscreen = isFullscreen,
          isLocked = isControlsLocked,
          resizeMode = resizeMode,
          onBack = {
            if (isFullscreen) isFullscreen = false else onBack()
          },
          onTogglePlayPause = {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
          },
          onSeekBack = {
            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0))
          },
          onSeekForward = {
            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000)
          },
          onJumpToLive = {
            exoPlayer.seekToDefaultPosition()
            exoPlayer.play()
          },
          onToggleMute = {
            isMuted = !isMuted
            exoPlayer.volume = if (isMuted) 0f else 1f
          },
          onCycleResizeMode = {
            val entries = PlayerResizeMode.entries
            resizeMode = entries[(resizeMode.ordinal + 1) % entries.size]
          },
          onToggleLock = { isControlsLocked = !isControlsLocked },
          onToggleFullscreen = { isFullscreen = !isFullscreen },
        )
      }
    }

    if (!isFullscreen) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = channelName,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$category • Hardware HLS/DASH Player",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (isLiveStream) {
            LivePulsePill(label = "LIVE")
          }
        }
      }

      Text(
        text = "QUICK CHANNEL SWITCHER",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(relatedChannels, key = { "switcher_${it.id}" }) { ch ->
          val active = ch.id == channelId || ch.streamUrl == streamUrl
          Surface(
            onClick = { if (!active) onSwitchChannel(ch) },
            color = if (active) StadiumSurfaceHigh else StadiumSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (active) PitchEmerald else StadiumBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = ch.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (active) PitchEmerald else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${ch.category} • ${ch.playlistSource}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (active) {
                Text(
                  text = "PLAYING",
                  style = MaterialTheme.typography.labelSmall,
                  color = PitchEmerald,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "Switch to ${ch.name}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerHudOverlay(
  channelName: String,
  category: String,
  isPlaying: Boolean,
  isMuted: Boolean,
  isLive: Boolean,
  isFullscreen: Boolean,
  isLocked: Boolean,
  resizeMode: PlayerResizeMode,
  onBack: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekBack: () -> Unit,
  onSeekForward: () -> Unit,
  onJumpToLive: () -> Unit,
  onToggleMute: () -> Unit,
  onCycleResizeMode: () -> Unit,
  onToggleLock: () -> Unit,
  onToggleFullscreen: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xAA000000), Color(0x44000000), Color(0xBB000000))
          )
        )
        .padding(10.dp),
  ) {
    if (isLocked) {
      IconButton(
        onClick = onToggleLock,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0x88000000)),
      ) {
        Icon(Icons.Filled.Lock, contentDescription = "Unlock controls", tint = PitchEmerald)
      }
      return@Box
    }

    // Top Bar
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("player_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
          )
        }
        Column {
          Text(
            text = channelName,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = category,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          onClick = onCycleResizeMode,
          color = Color(0x77111827),
          shape = RoundedCornerShape(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.AspectRatio,
              contentDescription = "Resize mode",
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(resizeMode.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
          }
        }
        IconButton(
          onClick = onToggleFullscreen,
          modifier = Modifier.size(48.dp).testTag("player_fullscreen_button"),
        ) {
          Icon(
            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
            tint = Color.White,
          )
        }
      }
    }

    // Center Controls
    Row(
      modifier = Modifier.align(Alignment.Center),
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onSeekBack,
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(Color(0x66000000)),
      ) {
        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White)
      }

      IconButton(
        onClick = onTogglePlayPause,
        modifier =
          Modifier.size(58.dp)
            .clip(CircleShape)
            .background(PitchEmerald)
            .testTag("player_play_pause_button"),
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (isPlaying) "Pause" else "Play",
          tint = Color(0xFF00210D),
          modifier = Modifier.size(32.dp),
        )
      }

      IconButton(
        onClick = onSeekForward,
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(Color(0x66000000)),
      ) {
        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
      }
    }

    // Bottom Bar
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isLive) {
        Surface(
          onClick = onJumpToLive,
          color = BroadcastCrimson,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "LIVE EDGE",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      } else {
        Spacer(Modifier.width(1.dp))
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onToggleMute, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector =
              if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
              else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isMuted) "Unmute" else "Mute",
            tint = Color.White,
          )
        }
        IconButton(onClick = onToggleLock, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = "Lock controls",
            tint = Color.White,
          )
        }
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

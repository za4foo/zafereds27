package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.example.ui.components.ChannelEmblem
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonBroadcast
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun LivePlayerScreen(
  channel: TvChannel,
  allChannels: List<TvChannel>,
  favoriteIds: Set<String>,
  isFullscreen: Boolean,
  onToggleFullscreen: () -> Unit,
  onSetFullscreen: (Boolean) -> Unit,
  onBack: () -> Unit,
  onSelectChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onNextChannel: () -> Unit,
  onPreviousChannel: () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val activity = remember(context) { context.findActivity() }

  var isPlaying by remember { mutableStateOf(true) }
  var isBuffering by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }
  var errorDetails by remember { mutableStateOf<String?>(null) }
  var isMuted by remember { mutableStateOf(false) }
  var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
  var showControls by remember { mutableStateOf(true) }
  var reloadTrigger by remember { mutableIntStateOf(0) }
  var autoRetryCount by remember { mutableIntStateOf(0) }
  var resolutionLabel by remember { mutableStateOf<String?>(null) }
  var switcherCategory by remember { mutableStateOf(ChannelCategory.ALL) }
  var showAspectDialog by remember { mutableStateOf(false) }
  var showQualityDialog by remember { mutableStateOf(false) }

  BackHandler {
    if (isFullscreen) {
      onSetFullscreen(false)
    } else {
      onBack()
    }
  }

  DisposableEffect(isFullscreen, activity) {
    val window = activity?.window
    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (activity != null && window != null) {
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
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      if (activity != null && window != null) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.getInsetsController(window, view)
          .show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  val exoPlayer = remember(context) {
    val httpDataSourceFactory =
      DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(12_000)
        .setReadTimeoutMs(18_000)
        .setUserAgent(
          "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        )

    val mediaSourceFactory =
      DefaultMediaSourceFactory(context)
        .setDataSourceFactory(httpDataSourceFactory)
        .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(4))

    ExoPlayer.Builder(context)
      .setMediaSourceFactory(mediaSourceFactory)
      .build()
      .apply {
        playWhenReady = true
      }
  }

  DisposableEffect(exoPlayer) {
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          when (playbackState) {
            Player.STATE_BUFFERING -> {
              isBuffering = true
              hasError = false
            }
            Player.STATE_READY -> {
              isBuffering = false
              hasError = false
              autoRetryCount = 0
            }
            Player.STATE_ENDED -> {
              isBuffering = false
            }
            Player.STATE_IDLE -> Unit
          }
        }

        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          if (videoSize.height > 0) {
            resolutionLabel = "${videoSize.height}p"
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            exoPlayer.seekToDefaultPosition()
            exoPlayer.prepare()
            return
          }
          if (autoRetryCount < 1) {
            autoRetryCount++
            reloadTrigger++
            return
          }
          isBuffering = false
          hasError = true
          errorDetails = error.errorCodeName
        }
      }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  DisposableEffect(lifecycleOwner, exoPlayer) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
        Lifecycle.Event.ON_RESUME -> {
          if (!hasError) exoPlayer.play()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(channel.streamUrl) {
    autoRetryCount = 0
  }

  LaunchedEffect(channel.streamUrl, reloadTrigger) {
    isBuffering = true
    hasError = false
    errorDetails = null
    resolutionLabel = null
    val mediaItem = MediaItem.fromUri(channel.streamUrl)
    exoPlayer.setMediaItem(mediaItem)
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
  }

  LaunchedEffect(showControls, isPlaying, hasError, showAspectDialog, showQualityDialog) {
    if (showControls && isPlaying && !hasError && !showAspectDialog && !showQualityDialog) {
      delay(4_000)
      showControls = false
    }
  }

  val videoModifier =
    if (isFullscreen) {
      Modifier.fillMaxSize()
    } else {
      Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(ObsidianBackground)
        .let { if (!isFullscreen) it.statusBarsPadding().navigationBarsPadding() else it }
  ) {
    // ────────── VIDEO PLAYER SURFACE ──────────
    Box(
      modifier =
        videoModifier
          .background(Color.Black)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            showControls = !showControls
          }
          .testTag("player_video_surface")
    ) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            useController = false
            layoutParams =
              FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
            player = exoPlayer
          }
        },
        update = { playerView ->
          playerView.player = exoPlayer
          playerView.resizeMode = resizeMode
        },
        modifier = Modifier.fillMaxSize(),
      )

      if (isBuffering && !hasError) {
        Column(
          modifier = Modifier.align(Alignment.Center),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            color = CrimsonBright,
            strokeWidth = 3.dp,
            modifier = Modifier.size(40.dp),
          )
          Surface(
            shape = RoundedCornerShape(50.dp),
            color = Color.Black.copy(alpha = 0.65f),
          ) {
            Text(
              text = stringResource(id = R.string.buffering),
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (hasError) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = stringResource(id = R.string.stream_error),
              style = MaterialTheme.typography.bodyLarge,
              color = TextPrimary,
              textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = { reloadTrigger++ },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonBroadcast),
                modifier = Modifier.height(48.dp).testTag("player_retry_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.retry))
              }
              Button(
                onClick = onNextChannel,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianSurfaceElevated),
                modifier = Modifier.height(48.dp).testTag("player_error_next_button"),
              ) {
                Text("کەناڵا دی")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Filled.SkipNext,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      // Translucent cinema controls overlay
      androidx.compose.animation.AnimatedVisibility(
        visible = showControls && !hasError,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Black.copy(alpha = 0.72f),
                      Color.Transparent,
                      Color.Black.copy(alpha = 0.78f),
                    )
                )
              )
        ) {
          // Top control bar
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              IconButton(
                onClick = {
                  if (isFullscreen) onSetFullscreen(false) else onBack()
                },
                modifier = Modifier.testTag("player_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = TextPrimary,
                )
              }
              Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                  text = channel.nameKu,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  LivePulseDot(color = CrimsonBright)
                  Text(
                    text =
                      buildString {
                        append(stringResource(id = R.string.live_badge))
                        append(" • ")
                        append(resolutionLabel ?: channel.qualityBadge)
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                  )
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { showQualityDialog = true },
                modifier = Modifier.testTag("player_quality_options_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.HighQuality,
                  contentDescription = "Stream quality options",
                  tint = GoldAccent,
                )
              }
              IconButton(
                onClick = { reloadTrigger++ },
                modifier = Modifier.testTag("player_reload_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = "Reload stream",
                  tint = TextPrimary,
                )
              }
              IconButton(
                onClick = { onToggleFavorite(channel.id) },
                modifier = Modifier.testTag("player_fav_button"),
              ) {
                Icon(
                  imageVector =
                    if (favoriteIds.contains(channel.id)) Icons.Filled.Favorite
                    else Icons.Outlined.FavoriteBorder,
                  contentDescription = "Favorite",
                  tint =
                    if (favoriteIds.contains(channel.id)) CrimsonBright else TextPrimary,
                )
              }
            }
          }

          // Center prev / play-pause / next
          Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            IconButton(
              onClick = {
                showControls = true
                onPreviousChannel()
              },
              modifier = Modifier.testTag("player_prev_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "Previous channel",
                tint = TextPrimary,
                modifier = Modifier.size(32.dp),
              )
            }

            Surface(
              shape = CircleShape,
              color = CrimsonBroadcast.copy(alpha = 0.9f),
              modifier = Modifier.size(56.dp),
            ) {
              IconButton(
                onClick = {
                  showControls = true
                  if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                  } else {
                    exoPlayer.play()
                  }
                },
                modifier = Modifier.fillMaxSize().testTag("player_play_pause_button"),
              ) {
                Icon(
                  imageVector =
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription = if (isPlaying) "Pause" else "Play",
                  tint = TextPrimary,
                  modifier = Modifier.size(30.dp),
                )
              }
            }

            IconButton(
              onClick = {
                showControls = true
                onNextChannel()
              },
              modifier = Modifier.testTag("player_next_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "Next channel",
                tint = TextPrimary,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          // Bottom controls bar
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  isMuted = !isMuted
                  exoPlayer.volume = if (isMuted) 0f else 1f
                },
                modifier = Modifier.testTag("player_mute_button"),
              ) {
                Icon(
                  imageVector =
                    if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
                    else Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = "Mute toggle",
                  tint = TextPrimary,
                )
              }
              IconButton(
                onClick = { showAspectDialog = true },
                modifier = Modifier.testTag("player_aspect_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AspectRatio,
                  contentDescription = "Aspect ratio options",
                  tint = if (resizeMode != AspectRatioFrameLayout.RESIZE_MODE_FIT) GoldAccent else TextPrimary,
                )
              }
            }

            IconButton(
              onClick = onToggleFullscreen,
              modifier = Modifier.testTag("player_fullscreen_button"),
            ) {
              Icon(
                imageVector =
                  if (isFullscreen) Icons.Filled.FullscreenExit
                  else Icons.Filled.Fullscreen,
                contentDescription = "Fullscreen toggle",
                tint = TextPrimary,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }
      }
    }

    // ────────── PORTRAIT CHANNEL ZAPPER BELOW PLAYER ──────────
    if (!isFullscreen) {
      NowPlayingInfoCard(
        channel = channel,
        resolutionLabel = resolutionLabel,
      )

      val zapperCategories =
        listOf(
          ChannelCategory.ALL,
          ChannelCategory.KURDISH,
          ChannelCategory.LOCAL,
          ChannelCategory.SPORTS,
          ChannelCategory.FAVORITES,
        )

      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(zapperCategories) { cat ->
          val selected = cat == switcherCategory
          Surface(
            shape = RoundedCornerShape(50.dp),
            color = if (selected) CrimsonBroadcast else ObsidianSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) CrimsonBright else BorderSubtle),
            modifier =
              Modifier.height(48.dp)
                .clip(RoundedCornerShape(50.dp))
                .clickable { switcherCategory = cat },
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = cat.labelKu,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextSecondary,
              )
            }
          }
        }
      }

      val zapperList =
        remember(allChannels, switcherCategory, favoriteIds) {
          when (switcherCategory) {
            ChannelCategory.ALL -> allChannels
            ChannelCategory.FAVORITES -> allChannels.filter { favoriteIds.contains(it.id) }
            else -> allChannels.filter { it.category == switcherCategory }
          }
        }

      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(items = zapperList, key = { it.id }) { item ->
          val isCurrent = item.id == channel.id
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isCurrent) ObsidianSurfaceElevated else ObsidianSurface,
            border =
              BorderStroke(
                if (isCurrent) 1.5.dp else 1.dp,
                if (isCurrent) CrimsonBright else BorderSubtle,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectChannel(item) }
                .testTag("zapper_item_${item.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                ChannelEmblem(channel = item, sizeDp = 46)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = item.nameKu,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${item.name} • ${item.category.labelKu}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CrimsonBroadcast.copy(alpha = 0.22f),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      LivePulseDot(color = CrimsonBright)
                      Text(
                        text = "پەخش",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = CrimsonBright,
                      )
                    }
                  }
                } else {
                  Text(
                    text = item.qualityBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.qualityBadge == "FHD") GoldAccent else TextMuted,
                    modifier = Modifier.padding(end = 4.dp),
                  )
                }
                IconButton(onClick = { onToggleFavorite(item.id) }) {
                  Icon(
                    imageVector =
                      if (favoriteIds.contains(item.id)) Icons.Filled.Favorite
                      else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite ${item.name}",
                    tint =
                      if (favoriteIds.contains(item.id)) CrimsonBright else TextSecondary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // ────────── ASPECT RATIO SELECTION DIALOG ──────────
  if (showAspectDialog) {
    AlertDialog(
      onDismissRequest = { showAspectDialog = false },
      containerColor = ObsidianSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Text(
          text = "شێوازێ شاشێ • Aspect Ratio",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val options =
            listOf(
              Triple("ڕێکخستنی سەرەکی • Fit (16:9)", AspectRatioFrameLayout.RESIZE_MODE_FIT, resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT),
              Triple("نزیککرنەوە • Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM, resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
              Triple("تژی کرنا شاشێ • Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL, resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FILL),
            )
          options.forEach { (label, mode, selected) ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) CrimsonBroadcast else ObsidianSurfaceElevated,
              border = BorderStroke(1.dp, if (selected) CrimsonBright else BorderSubtle),
              modifier =
                Modifier.fillMaxWidth()
                  .height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    resizeMode = mode
                    showAspectDialog = false
                  },
            ) {
              Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                  color = if (selected) TextPrimary else TextSecondary,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAspectDialog = false }) {
          Text("گرتن", color = CrimsonBright)
        }
      },
    )
  }

  // ────────── STREAM QUALITY & OPTIONS DIALOG ──────────
  if (showQualityDialog) {
    AlertDialog(
      onDismissRequest = { showQualityDialog = false },
      containerColor = ObsidianSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Text(
          text = "کوالیتی و زانیارێن پەخشێ • Stream Quality",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "کەناڵ: ${channel.nameKu} (${channel.name})",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Text(
            text = "کوالیتییا دیارکری: ${resolutionLabel ?: channel.qualityBadge}",
            style = MaterialTheme.typography.bodyLarge,
            color = GoldAccent,
          )
          Text(
            text = "تەکنۆلۆژیا: HLS Adaptive Live Stream (.m3u8)",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Text(
            text = "پەخشا ڕاستەوخۆ ب کوالیتییا بەرزترین ژ سەر سێرڤەری هاتە وەرگرتن.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            reloadTrigger++
            showQualityDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonBroadcast),
          modifier = Modifier.height(48.dp),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("نووکرنا پەخشێ • Refresh Stream")
        }
      },
      dismissButton = {
        TextButton(onClick = { showQualityDialog = false }) {
          Text("پەشیمانبوون", color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun NowPlayingInfoCard(
  channel: TvChannel,
  resolutionLabel: String?,
) {
  val accent = Color(channel.accentColorHex)
  Surface(
    color = ObsidianSurface,
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors = listOf(accent.copy(alpha = 0.16f), ObsidianSurface)
            )
          )
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        ChannelEmblem(channel = channel, sizeDp = 48)
        Column {
          Text(
            text = channel.nameKu,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${channel.name} • ${channel.tagline}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = CrimsonBroadcast.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, CrimsonBroadcast.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          LivePulseDot(color = CrimsonBright)
          Text(
            text = resolutionLabel ?: channel.qualityBadge,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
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

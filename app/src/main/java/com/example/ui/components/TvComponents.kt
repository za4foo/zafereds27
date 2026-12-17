package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.example.ui.StreamHealth
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.ElectricCrimson
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChannelEmblem(
  channel: TvChannel,
  sizeDp: Int,
  modifier: Modifier = Modifier,
) {
  val accent = Color(channel.accentColorHex)
  val initials =
    remember(channel.name) {
      channel.name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "TV" }
    }

  Box(
    modifier =
      modifier
        .size(sizeDp.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MidnightCardElevated)
        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (!channel.logoUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model =
          ImageRequest.Builder(LocalContext.current)
            .data(channel.logoUrl)
            .crossfade(true)
            .build(),
        contentDescription = channel.name,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(7.dp),
        loading = { MonogramBadge(initials = initials, accent = accent) },
        error = { MonogramBadge(initials = initials, accent = accent) },
      )
    } else {
      MonogramBadge(initials = initials, accent = accent)
    }
  }
}

@Composable
private fun MonogramBadge(initials: String, accent: Color) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(accent.copy(alpha = 0.38f), accent.copy(alpha = 0.12f))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      fontFamily = OutfitFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp,
      color = TextPrimary,
    )
  }
}

@Composable
fun LivePulseDot(color: Color, sizeDp: Int = 7) {
  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val alpha by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.25f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "pulse_alpha",
    )
  Box(
    modifier =
      Modifier.size(sizeDp.dp)
        .alpha(alpha)
        .clip(CircleShape)
        .background(color)
  )
}

@Composable
fun LiveEqualizerBars(color: Color = ElectricCrimson) {
  val transition = rememberInfiniteTransition(label = "eq")
  val h1 by transition.animateFloat(4f, 13f, infiniteRepeatable(tween(420), RepeatMode.Reverse), "b1")
  val h2 by transition.animateFloat(12f, 5f, infiniteRepeatable(tween(520), RepeatMode.Reverse), "b2")
  val h3 by transition.animateFloat(6f, 14f, infiniteRepeatable(tween(380), RepeatMode.Reverse), "b3")

  Row(
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    modifier = Modifier.height(14.dp),
  ) {
    Box(Modifier.width(2.5.dp).height(h1.dp).clip(RoundedCornerShape(2.dp)).background(color))
    Box(Modifier.width(2.5.dp).height(h2.dp).clip(RoundedCornerShape(2.dp)).background(color))
    Box(Modifier.width(2.5.dp).height(h3.dp).clip(RoundedCornerShape(2.dp)).background(color))
  }
}

@Composable
fun SpotlightChannelPager(
  channels: List<TvChannel>,
  favoriteIds: Set<String>,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
) {
  if (channels.isEmpty()) return
  val pagerState = rememberPagerState(pageCount = { channels.size })

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    HorizontalPager(
      state = pagerState,
      contentPadding = PaddingValues(horizontal = 16.dp),
      pageSpacing = 12.dp,
      modifier = Modifier.fillMaxWidth(),
    ) { page ->
      val channel = channels[page]
      val accent = Color(channel.accentColorHex)
      val isFav = favoriteIds.contains(channel.id)

      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier =
          Modifier.fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable { onPlayChannel(channel) }
            .testTag("spotlight_card_${channel.id}"),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      accent.copy(alpha = 0.34f),
                      MidnightCard,
                      Color(0xFF0A0F1D),
                    )
                )
              )
              .padding(18.dp)
        ) {
          // Top row: Live pill + Favorite
          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50.dp),
              color = Color.Black.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, ElectricCrimson.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                LiveEqualizerBars(color = ElectricCrimson)
                Text(
                  text = "${stringResource(id = R.string.live_badge)} • ${channel.qualityBadge}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextPrimary,
                )
              }
            }

            IconButton(
              onClick = { onToggleFavorite(channel.id) },
              modifier = Modifier.testTag("spotlight_fav_${channel.id}"),
            ) {
              Icon(
                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favorite ${channel.name}",
                tint = if (isFav) ElectricCrimson else TextPrimary,
              )
            }
          }

          // Bottom content: Emblem + Title + Watch CTA
          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              ChannelEmblem(channel = channel, sizeDp = 64)
              Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = channel.nameKu,
                  style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp),
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${channel.name} • ${channel.category.labelKu}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Button(
              onClick = { onPlayChannel(channel) },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
              modifier = Modifier.height(48.dp).testTag("spotlight_watch_${channel.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Play ${channel.name}",
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "پەخش",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
              )
            }
          }
        }
      }
    }

    // Pager dots
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(channels.size) { index ->
        val active = pagerState.currentPage == index
        Box(
          modifier =
            Modifier.padding(horizontal = 3.dp)
              .height(6.dp)
              .width(if (active) 20.dp else 6.dp)
              .clip(CircleShape)
              .background(if (active) ElectricCrimson else GlassStroke)
        )
      }
    }
  }
}

@Composable
fun TvScreenPreviewTile(
  channel: TvChannel,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = Color(channel.accentColorHex)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MidnightCard,
    border = BorderStroke(1.dp, GlassStroke),
    modifier =
      modifier
        .width(172.dp)
        .clip(RoundedCornerShape(20.dp))
        .clickable { onClick() }
        .testTag("preview_tile_${channel.id}"),
  ) {
    Column {
      // Glossy 16:10 TV screen thumbnail box
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(98.dp)
            .background(
              Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.28f), MidnightSurface)
              )
            )
            .padding(10.dp)
      ) {
        ChannelEmblem(
          channel = channel,
          sizeDp = 52,
          modifier = Modifier.align(Alignment.Center),
        )

        Surface(
          shape = RoundedCornerShape(6.dp),
          color = Color.Black.copy(alpha = 0.55f),
          modifier = Modifier.align(Alignment.TopStart),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            LivePulseDot(color = ElectricCrimson, sizeDp = 6)
            Text(
              text = channel.qualityBadge,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = if (channel.qualityBadge == "FHD") AmberGold else TextPrimary,
            )
          }
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.align(Alignment.TopEnd),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = "Favorite ${channel.name}",
            tint = if (isFavorite) ElectricCrimson else TextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Channel title footer
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = channel.nameKu,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = channel.name,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun TvGuideListRow(
  indexNumber: Int,
  channel: TvChannel,
  isFavorite: Boolean,
  isPlaying: Boolean,
  health: StreamHealth,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRemoveCustom: (() -> Unit)? = null,
) {
  val accent = Color(channel.accentColorHex)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isPlaying) MidnightCardElevated else MidnightCard,
    border = BorderStroke(if (isPlaying) 1.5.dp else 1.dp, if (isPlaying) ElectricCrimson else GlassStroke),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable { onClick() }
        .testTag("guide_row_${channel.id}"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent)
            )
          )
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = indexNumber.toString().padStart(2, '0'),
          fontFamily = OutfitFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = if (isPlaying) ElectricCrimson else TextMuted,
          modifier = Modifier.width(24.dp),
        )

        ChannelEmblem(channel = channel, sizeDp = 48)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            when (health) {
              StreamHealth.ONLINE -> LivePulseDot(color = EmeraldLive, sizeDp = 6)
              StreamHealth.OFFLINE ->
                Box(Modifier.size(6.dp).clip(CircleShape).background(TextMuted))
              StreamHealth.CHECKING ->
                CircularProgressIndicator(modifier = Modifier.size(9.dp), strokeWidth = 1.5.dp, color = AmberGold)
              StreamHealth.UNKNOWN -> LivePulseDot(color = ElectricCrimson, sizeDp = 6)
            }
            Text(
              text = "${channel.name} • ${channel.qualityBadge}",
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (onRemoveCustom != null) {
          IconButton(onClick = onRemoveCustom) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete ${channel.name}",
              tint = TextMuted,
              modifier = Modifier.size(19.dp),
            )
          }
        }
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.testTag("fav_button_${channel.id}"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = "Favorite ${channel.name}",
            tint = if (isFavorite) ElectricCrimson else TextSecondary,
            modifier = Modifier.size(20.dp),
          )
        }
        Surface(
          shape = CircleShape,
          color = if (isPlaying) ElectricCrimson else GlassFill,
          modifier = Modifier.size(36.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Play ${channel.name}",
              tint = TextPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}


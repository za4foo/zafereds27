package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.example.ui.MainNavTab
import com.example.ui.TvUiState
import com.example.ui.components.ChannelEmblem
import com.example.ui.components.LiveEqualizerBars
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SpotlightChannelPager
import com.example.ui.components.TvGuideListRow
import com.example.ui.components.TvScreenPreviewTile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanSport
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.ElectricCrimson
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChannelBrowserScreen(
  uiState: TvUiState,
  userDisplayName: String,
  userEmail: String,
  onSelectTab: (MainNavTab) -> Unit,
  onOpenGuideCategory: (ChannelCategory) -> Unit,
  onSelectCategory: (ChannelCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSaveAdminChannel: (
    editingChannelId: String?,
    name: String,
    nameKu: String,
    category: ChannelCategory,
    streamUrl: String,
    logoUrl: String?,
    qualityBadge: String,
    tagline: String,
    accentColorHex: Long,
    status: String,
  ) -> Unit,
  onToggleAdminChannelStatus: (TvChannel) -> Unit,
  onDeleteAdminChannel: (String) -> Unit,
  onCheckHealth: () -> Unit,
  onClearFeedback: () -> Unit,
  onSignInClick: () -> Unit,
  onSignOut: () -> Unit,
) {
  BackHandler(enabled = uiState.activeTab != MainNavTab.HOME) {
    onSelectTab(MainNavTab.HOME)
  }

  val visibleTabs =
    remember(uiState.isAdmin) {
      if (uiState.isAdmin) MainNavTab.entries
      else MainNavTab.entries.filter { it != MainNavTab.ADMIN }
    }

  val snackbarHostState = remember { SnackbarHostState() }
  var showAccountDialog by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.feedbackMessage) {
    val msg = uiState.feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      onClearFeedback()
    }
  }

  Scaffold(
    containerColor = MidnightBg,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.navigationBarsPadding().padding(bottom = 80.dp),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFF1A1026), MidnightBg, MidnightBg),
              radius = 1200f,
            )
          )
          .padding(innerPadding)
    ) {
      val isWideScreen = maxWidth >= 700.dp

      Row(modifier = Modifier.fillMaxSize()) {
        if (isWideScreen) {
          NavigationRail(
            containerColor = MidnightSurface,
            contentColor = TextPrimary,
            modifier = Modifier.fillMaxHeight().statusBarsPadding(),
          ) {
            Spacer(modifier = Modifier.height(16.dp))
            visibleTabs.forEach { tab ->
              val selected = uiState.activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.labelKu,
                  )
                },
                label = {
                  Text(
                    text = tab.labelKu,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = TextPrimary,
                    selectedTextColor = if (tab == MainNavTab.ADMIN) AmberGold else ElectricCrimson,
                    indicatorColor = DeepCrimson.copy(alpha = 0.45f),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            StudioTopBar(
              channelCount = uiState.allChannels.size,
              isAdmin = uiState.isAdmin,
              isCheckingAll = uiState.isCheckingAll,
              onSearchClick = { onSelectTab(MainNavTab.GUIDE) },
              onCheckHealth = onCheckHealth,
              onAccountClick = { showAccountDialog = true },
            )

            AnimatedContent(
              targetState = uiState.activeTab,
              transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
              label = "tab_content",
              modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { tab ->
              val bottomPad = if (isWideScreen) 24.dp else 104.dp
              when (tab) {
                MainNavTab.HOME ->
                  HomeShowcaseTab(
                    uiState = uiState,
                    bottomPadding = bottomPad,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite,
                    onOpenCategory = onOpenGuideCategory,
                  )
                MainNavTab.GUIDE ->
                  ChannelGuideTab(
                    uiState = uiState,
                    bottomPadding = bottomPad,
                    onSelectCategory = onSelectCategory,
                    onSearchQueryChange = onSearchQueryChange,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite,
                  )
                MainNavTab.SPORTS ->
                  SportsArenaTab(
                    uiState = uiState,
                    bottomPadding = bottomPad,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite,
                  )
                MainNavTab.FAVORITES ->
                  FavoritesHubTab(
                    uiState = uiState,
                    bottomPadding = bottomPad,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite,
                    onBrowseChannels = { onSelectTab(MainNavTab.GUIDE) },
                  )
                MainNavTab.ADMIN ->
                  if (uiState.isAdmin) {
                    AdminPanelScreen(
                      uiState = uiState,
                      adminEmail = userEmail,
                      bottomPadding = bottomPad,
                      onPlayChannel = onPlayChannel,
                      onSaveChannel = onSaveAdminChannel,
                      onToggleStatus = onToggleAdminChannelStatus,
                      onDeleteChannel = onDeleteAdminChannel,
                    )
                  } else {
                    HomeShowcaseTab(
                      uiState = uiState,
                      bottomPadding = bottomPad,
                      onPlayChannel = onPlayChannel,
                      onToggleFavorite = onToggleFavorite,
                      onOpenCategory = onOpenGuideCategory,
                    )
                  }
              }
            }
          }

          if (!isWideScreen) {
            FloatingBottomGlassDock(
              tabs = visibleTabs,
              activeTab = uiState.activeTab,
              favoriteCount = uiState.favoriteIds.size,
              onSelectTab = onSelectTab,
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(horizontal = 16.dp, vertical = 12.dp),
            )
          }
        }
      }
    }
  }

  if (showAccountDialog) {
    AlertDialog(
      onDismissRequest = { showAccountDialog = false },
      containerColor = MidnightSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Text(
          text = "هەژمار • Account",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (userDisplayName.isNotBlank()) {
            Text(
              text = userDisplayName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
          }
          Text(
            text = userEmail.ifBlank { "بکارهێنەرێ گشتی (Guest)" },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          if (uiState.isAdmin) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = AmberGold.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
            ) {
              Text(
                text = "ڕێڤەبەر • Verified Admin",
                style = MaterialTheme.typography.labelMedium,
                color = AmberGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        if (uiState.isAdmin) {
          Button(
            onClick = {
              showAccountDialog = false
              onSignOut()
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
            modifier = Modifier.height(48.dp).testTag("sign_out_confirm_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = TextPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("دەرکەفتن • Sign out", color = TextPrimary)
          }
        } else {
          Button(
            onClick = {
              showAccountDialog = false
              onSignInClick()
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
            modifier = Modifier.height(48.dp).testTag("sign_in_dialog_button"),
          ) {
            Icon(Icons.Filled.Login, contentDescription = null, tint = TextPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("چوونا ژوور ب گووگل", color = TextPrimary)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showAccountDialog = false },
          modifier = Modifier.height(48.dp),
        ) {
          Text("گرتن", color = TextSecondary)
        }
      },
    )
  }
}


@Composable
private fun StudioTopBar(
  channelCount: Int,
  isAdmin: Boolean,
  isCheckingAll: Boolean,
  onSearchClick: () -> Unit,
  onCheckHealth: () -> Unit,
  onAccountClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.z9foh_logo),
        contentDescription = stringResource(id = R.string.app_name),
        contentScale = ContentScale.Fit,
        modifier = Modifier.height(42.dp).widthIn(max = 122.dp),
      )

      Surface(
        shape = RoundedCornerShape(50.dp),
        color = GlassFill,
        border = BorderStroke(1.dp, GlassStroke),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LivePulseDot(color = EmeraldLive)
          Text(
            text = "$channelCount کەناڵ",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(
        onClick = onSearchClick,
        modifier = Modifier.testTag("top_search_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Search,
          contentDescription = stringResource(id = R.string.search_hint),
          tint = TextPrimary,
        )
      }
      IconButton(
        onClick = onCheckHealth,
        modifier = Modifier.testTag("check_health_button"),
      ) {
        if (isCheckingAll) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = EmeraldLive,
          )
        } else {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "پشکنینا کەناڵان",
            tint = TextSecondary,
          )
        }
      }
      IconButton(
        onClick = onAccountClick,
        modifier = Modifier.testTag("account_button"),
      ) {
        Icon(
          imageVector = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.AccountCircle,
          contentDescription = "Account",
          tint = if (isAdmin) AmberGold else TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun HomeShowcaseTab(
  uiState: TvUiState,
  bottomPadding: androidx.compose.ui.unit.Dp,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onOpenCategory: (ChannelCategory) -> Unit,
) {
  val spotlightChannels =
    remember(uiState.allChannels, uiState.lastWatchedChannel) {
      val featuredIds = listOf("rudaw_tv", "waar_tv", "nrt_sport", "bein_sports_1", "kurdistan_24")
      val picks = featuredIds.mapNotNull { id -> uiState.allChannels.firstOrNull { it.id == id } }
      val last = uiState.lastWatchedChannel
      if (last != null && picks.none { it.id == last.id }) {
        listOf(last) + picks.take(4)
      } else {
        picks.ifEmpty { uiState.allChannels.take(4) }
      }
    }

  LazyColumn(
    contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    if (uiState.recentChannels.isNotEmpty()) {
      item {
        ChannelShowcaseSection(
          title = "دواترین کەناڵێن لێدایی • Recently Watched",
          subtitle = "هەر ل ڤێرێ بەردەوام بە",
          channels = uiState.recentChannels,
          favoriteIds = uiState.favoriteIds,
          onPlayChannel = onPlayChannel,
          onToggleFavorite = onToggleFavorite,
          onSeeAll = {},
        )
      }
    }

    item {
      SpotlightChannelPager(
        channels = spotlightChannels,
        favoriteIds = uiState.favoriteIds,
        onPlayChannel = onPlayChannel,
        onToggleFavorite = onToggleFavorite,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CategoryBentoTile(
          title = "کوردی",
          count = uiState.kurdishChannels.size,
          icon = Icons.Filled.Tv,
          accent = ElectricCrimson,
          onClick = { onOpenCategory(ChannelCategory.KURDISH) },
          modifier = Modifier.weight(1f).testTag("bento_kurdish"),
        )
        CategoryBentoTile(
          title = "نافخۆیی",
          count = uiState.localChannels.size,
          icon = Icons.Filled.Public,
          accent = CyanSport,
          onClick = { onOpenCategory(ChannelCategory.LOCAL) },
          modifier = Modifier.weight(1f).testTag("bento_local"),
        )
        CategoryBentoTile(
          title = "وەرزشی",
          count = uiState.sportsChannels.size,
          icon = Icons.Filled.SportsSoccer,
          accent = EmeraldLive,
          onClick = { onOpenCategory(ChannelCategory.SPORTS) },
          modifier = Modifier.weight(1f).testTag("bento_sports"),
        )
      }
    }

    item {
      ChannelShowcaseSection(
        title = "کەناڵێن کوردی",
        subtitle = "هەواڵ، خێزانی و کولتووری",
        channels = uiState.kurdishChannels,
        favoriteIds = uiState.favoriteIds,
        onPlayChannel = onPlayChannel,
        onToggleFavorite = onToggleFavorite,
        onSeeAll = { onOpenCategory(ChannelCategory.KURDISH) },
      )
    }

    item {
      ChannelShowcaseSection(
        title = "وەرزشی ڕاستەوخۆ",
        subtitle = "یارێن تۆپا پێ و خولێن جیهانی",
        channels = uiState.sportsChannels,
        favoriteIds = uiState.favoriteIds,
        onPlayChannel = onPlayChannel,
        onToggleFavorite = onToggleFavorite,
        onSeeAll = { onOpenCategory(ChannelCategory.SPORTS) },
      )
    }

    item {
      ChannelShowcaseSection(
        title = "کەناڵێن نافخۆیی",
        subtitle = "کەناڵێن ناوخۆ و عێراقی",
        channels = uiState.localChannels,
        favoriteIds = uiState.favoriteIds,
        onPlayChannel = onPlayChannel,
        onToggleFavorite = onToggleFavorite,
        onSeeAll = { onOpenCategory(ChannelCategory.LOCAL) },
      )
    }
  }
}

@Composable
private fun CategoryBentoTile(
  title: String,
  count: Int,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MidnightCard,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
    modifier =
      modifier
        .height(84.dp)
        .clip(RoundedCornerShape(18.dp))
        .clickable { onClick() },
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(accent.copy(alpha = 0.22f), MidnightCard)
            )
          )
          .padding(12.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accent,
        modifier = Modifier.size(22.dp).align(Alignment.TopStart),
      )
      Text(
        text = "$count",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        modifier = Modifier.align(Alignment.TopEnd),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
        color = TextPrimary,
        modifier = Modifier.align(Alignment.BottomStart),
      )
    }
  }
}

@Composable
private fun ChannelShowcaseSection(
  title: String,
  subtitle: String,
  channels: List<TvChannel>,
  favoriteIds: Set<String>,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSeeAll: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      TextButton(
        onClick = onSeeAll,
        modifier = Modifier.height(48.dp),
      ) {
        Text(
          text = "هەمی",
          style = MaterialTheme.typography.labelMedium,
          color = ElectricCrimson,
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = ElectricCrimson,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(items = channels, key = { it.id }) { channel ->
        TvScreenPreviewTile(
          channel = channel,
          isFavorite = favoriteIds.contains(channel.id),
          onClick = { onPlayChannel(channel) },
          onToggleFavorite = { onToggleFavorite(channel.id) },
        )
      }
    }
  }
}

@Composable
private fun ChannelGuideTab(
  uiState: TvUiState,
  bottomPadding: androidx.compose.ui.unit.Dp,
  onSelectCategory: (ChannelCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
) {
  val guideCategories =
    listOf(
      ChannelCategory.ALL,
      ChannelCategory.KURDISH,
      ChannelCategory.LOCAL,
      ChannelCategory.SPORTS,
    )

  Column(modifier = Modifier.fillMaxSize()) {
    OutlinedTextField(
      value = uiState.searchQuery,
      onValueChange = onSearchQueryChange,
      placeholder = {
        Text(
          text = stringResource(id = R.string.search_hint),
          color = TextMuted,
          style = MaterialTheme.typography.bodyLarge,
        )
      },
      leadingIcon = {
        Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCrimson)
      },
      trailingIcon = {
        if (uiState.searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchQueryChange("") }) {
            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary)
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(18.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MidnightCard,
          unfocusedContainerColor = MidnightCard,
          focusedBorderColor = ElectricCrimson,
          unfocusedBorderColor = GlassStroke,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
          cursorColor = ElectricCrimson,
        ),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("channel_search_input"),
    )

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(guideCategories) { category ->
        val selected = uiState.selectedCategory == category
        val bgColor = if (selected) ElectricCrimson else MidnightCard
        Surface(
          shape = RoundedCornerShape(50.dp),
          color = bgColor,
          border = BorderStroke(1.dp, if (selected) ElectricCrimson else GlassStroke),
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(50.dp))
              .clickable { onSelectCategory(category) }
              .testTag("category_chip_${category.name.lowercase()}"),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = category.labelKu,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) TextPrimary else TextSecondary,
            )
          }
        }
      }
    }

    if (uiState.filteredChannels.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Filled.LiveTv,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(48.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = stringResource(id = R.string.empty_search),
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary,
          )
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        itemsIndexed(
          items = uiState.filteredChannels,
          key = { _, ch -> ch.id },
        ) { idx, channel ->
          TvGuideListRow(
            indexNumber = idx + 1,
            channel = channel,
            isFavorite = uiState.favoriteIds.contains(channel.id),
            isPlaying = uiState.activeChannel?.id == channel.id,
            health = uiState.healthMap[channel.id] ?: com.example.ui.StreamHealth.UNKNOWN,
            onClick = { onPlayChannel(channel) },
            onToggleFavorite = { onToggleFavorite(channel.id) },
            onRemoveCustom = null,
          )
        }
      }
    }
  }
}

@Composable
private fun SportsArenaTab(
  uiState: TvUiState,
  bottomPadding: androidx.compose.ui.unit.Dp,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
) {
  val leadSport = uiState.sportsChannels.firstOrNull()

  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 164.dp),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, EmeraldLive.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      Color(0xFF0A3A2E),
                      MidnightCard,
                      Color(0xFF1D1336),
                    )
                )
              )
              .padding(18.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                LiveEqualizerBars(color = EmeraldLive)
                Text(
                  text = "SPORTS ARENA",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldLive,
                )
              }
              Text(
                text = "یاریگەها وەرزشی",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
              )
              Text(
                text = "${uiState.sportsChannels.size} کەناڵێن وەرزشی ڕاستەوخۆ",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }

            if (leadSport != null) {
              Button(
                onClick = { onPlayChannel(leadSport) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MidnightBg)
                Spacer(Modifier.width(4.dp))
                Text(
                  text = leadSport.name,
                  style = MaterialTheme.typography.labelMedium,
                  color = MidnightBg,
                )
              }
            }
          }
        }
      }
    }

    items(items = uiState.sportsChannels, key = { it.id }) { channel ->
      val accent = Color(channel.accentColorHex)
      val isFav = uiState.favoriteIds.contains(channel.id)

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onPlayChannel(channel) }
            .testTag("sports_card_${channel.id}"),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  colors = listOf(accent.copy(alpha = 0.22f), MidnightCard)
                )
              )
              .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            ChannelEmblem(channel = channel, sizeDp = 52)
            IconButton(onClick = { onToggleFavorite(channel.id) }) {
              Icon(
                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favorite ${channel.name}",
                tint = if (isFav) ElectricCrimson else TextSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = channel.nameKu,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = channel.name,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = EmeraldLive.copy(alpha = 0.16f),
            ) {
              Text(
                text = channel.qualityBadge,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldLive,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Play",
              tint = TextPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FavoritesHubTab(
  uiState: TvUiState,
  bottomPadding: androidx.compose.ui.unit.Dp,
  onPlayChannel: (TvChannel) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onBrowseChannels: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    if (uiState.favoriteChannels.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(24.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.FavoriteBorder,
            contentDescription = null,
            tint = ElectricCrimson.copy(alpha = 0.7f),
            modifier = Modifier.size(56.dp),
          )
          Text(
            text = stringResource(id = R.string.empty_favorites),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          OutlinedButton(
            onClick = onBrowseChannels,
            border = BorderStroke(1.dp, ElectricCrimson),
            modifier = Modifier.height(48.dp),
          ) {
            Text(
              text = "کەناڵان ببینە",
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
            )
          }
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        itemsIndexed(uiState.favoriteChannels, key = { _, ch -> ch.id }) { idx, channel ->
          TvGuideListRow(
            indexNumber = idx + 1,
            channel = channel,
            isFavorite = true,
            isPlaying = uiState.activeChannel?.id == channel.id,
            health = uiState.healthMap[channel.id] ?: com.example.ui.StreamHealth.UNKNOWN,
            onClick = { onPlayChannel(channel) },
            onToggleFavorite = { onToggleFavorite(channel.id) },
            onRemoveCustom = null,
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingBottomGlassDock(
  tabs: List<MainNavTab>,
  activeTab: MainNavTab,
  favoriteCount: Int,
  onSelectTab: (MainNavTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MidnightSurface.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, GlassStroke),
    shadowElevation = 14.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val selected = activeTab == tab
        val activeColor = if (tab == MainNavTab.ADMIN) AmberGold else ElectricCrimson
        val pillColor by
          animateColorAsState(
            targetValue = if (selected) activeColor else Color.Transparent,
            animationSpec = tween(220),
            label = "nav_pill",
          )
        val contentColor by
          animateColorAsState(
            targetValue =
              if (selected) (if (tab == MainNavTab.ADMIN) MidnightBg else TextPrimary)
              else TextSecondary,
            animationSpec = tween(220),
            label = "nav_text",
          )

        Surface(
          shape = RoundedCornerShape(22.dp),
          color = pillColor,
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(22.dp))
              .clickable { onSelectTab(tab) }
              .testTag("nav_tab_${tab.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = tabIcon(tab, selected),
              contentDescription = tab.labelKu,
              tint = contentColor,
              modifier = Modifier.size(20.dp),
            )
            if (selected) {
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text =
                  if (tab == MainNavTab.FAVORITES && favoriteCount > 0) "${tab.labelKu} ($favoriteCount)"
                  else tab.labelKu,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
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

private fun tabIcon(tab: MainNavTab, selected: Boolean): ImageVector =
  when (tab) {
    MainNavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    MainNavTab.GUIDE -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
    MainNavTab.SPORTS -> if (selected) Icons.Filled.SportsSoccer else Icons.Outlined.SportsSoccer
    MainNavTab.FAVORITES -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    MainNavTab.ADMIN ->
      if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
  }

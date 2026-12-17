package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChannelFirestorePayloads
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.example.ui.CloudChannelsState
import com.example.ui.TvUiState
import com.example.ui.components.ChannelEmblem
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanSport
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.ElectricCrimson
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminPanelScreen(
  uiState: TvUiState,
  adminEmail: String,
  bottomPadding: Dp,
  onPlayChannel: (TvChannel) -> Unit,
  onSaveChannel: (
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
  onToggleStatus: (TvChannel) -> Unit,
  onDeleteChannel: (String) -> Unit,
) {
  // Defense-in-depth guard: never render Admin UI for non-admins
  if (!uiState.isAdmin) return

  var showEditorDialog by remember { mutableStateOf(false) }
  var editingChannel by remember { mutableStateOf<TvChannel?>(null) }
  var channelPendingDelete by remember { mutableStateOf<TvChannel?>(null) }

  val cloudChannels = uiState.adminCloudChannels
  val publishedCount = cloudChannels.count { it.status == "published" }
  val hiddenCount = cloudChannels.count { it.status == "hidden" }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize().testTag("admin_panel_screen"),
  ) {
    // Private Admin Hero Card
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MidnightCard,
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(Color(0xFF33230C), MidnightCard, Color(0xFF1A1026))
                )
              )
              .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = AmberGold.copy(alpha = 0.18f),
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = "Admin Panel",
                  tint = AmberGold,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "پانێلێ ڕێڤەبەری • Admin Panel",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
              )
              Text(
                text = "تەنها بۆ تە دەرکەڤیت ($adminEmail)",
                style = MaterialTheme.typography.bodyMedium,
                color = AmberGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AdminStatChip(
              label = "کۆم",
              value = "${cloudChannels.size}",
              accent = CyanSport,
              modifier = Modifier.weight(1f),
            )
            AdminStatChip(
              label = "بەلاڤکری",
              value = "$publishedCount",
              accent = EmeraldLive,
              modifier = Modifier.weight(1f),
            )
            AdminStatChip(
              label = "ڤەشارتی",
              value = "$hiddenCount",
              accent = AmberGold,
              modifier = Modifier.weight(1f),
            )
          }

          Button(
            onClick = {
              editingChannel = null
              showEditorDialog = true
            },
            enabled = !uiState.isMutatingAdmin,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_add_channel_button"),
          ) {
            if (uiState.isMutatingAdmin) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = TextPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
            } else {
              Icon(Icons.Filled.Add, contentDescription = null, tint = TextPrimary)
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
              text = "زیادکرنا کەناڵێ نوو بۆ هەمی بکارهێنەران",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
              color = TextPrimary,
            )
          }
        }
      }
    }

    when (val cloudState = uiState.cloudState) {
      is CloudChannelsState.Loading -> {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = ElectricCrimson)
          }
        }
      }
      is CloudChannelsState.Error -> {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = ElectricCrimson.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, ElectricCrimson.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = cloudState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }
      is CloudChannelsState.Success -> {
        if (cloudChannels.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MidnightCard,
              border = BorderStroke(1.dp, GlassStroke),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.LiveTv,
                  contentDescription = null,
                  tint = TextMuted,
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text = "هێشتا تە چ کەناڵ ب ڕێکا Admin زێدە نەکرینە",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text = "کلیک لسەر دوگمەیا سەری بکە دا کەناڵەکێ نوو د عەوری دا پاشەکەوت بکەی و بۆ هەمی بکارهێنەران دەرکەڤیت.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }
        } else {
          items(items = cloudChannels, key = { it.id }) { channel ->
            AdminChannelRowCard(
              channel = channel,
              isMutating = uiState.isMutatingAdmin,
              onPlay = { onPlayChannel(channel) },
              onEdit = {
                editingChannel = channel
                showEditorDialog = true
              },
              onToggleStatus = { onToggleStatus(channel) },
              onRequestDelete = { channelPendingDelete = channel },
            )
          }
        }
      }
    }
  }

  if (showEditorDialog) {
    AdminChannelEditorDialog(
      initialChannel = editingChannel,
      onDismiss = { showEditorDialog = false },
      onSave = { name, nameKu, category, streamUrl, logoUrl, qualityBadge, tagline, accentHex, status ->
        onSaveChannel(
          editingChannel?.id,
          name,
          nameKu,
          category,
          streamUrl,
          logoUrl,
          qualityBadge,
          tagline,
          accentHex,
          status,
        )
        showEditorDialog = false
      },
    )
  }

  val deleteTarget = channelPendingDelete
  if (deleteTarget != null) {
    AlertDialog(
      onDismissRequest = { channelPendingDelete = null },
      containerColor = MidnightSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Text(
          text = "ژێبرنا کەناڵی؟",
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = "ئەرێ تە دڤێت کەناڵێ \"${deleteTarget.nameKu}\" ب ئێکجاری ژێ ببەی؟",
          style = MaterialTheme.typography.bodyLarge,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteChannel(deleteTarget.id)
            channelPendingDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
          modifier = Modifier.height(48.dp),
        ) {
          Text("بەلێ، ژێ ببە", color = TextPrimary)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { channelPendingDelete = null },
          modifier = Modifier.height(48.dp),
        ) {
          Text("نەخێر", color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun AdminStatChip(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MidnightSurface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = accent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}

@Composable
private fun AdminChannelRowCard(
  channel: TvChannel,
  isMutating: Boolean,
  onPlay: () -> Unit,
  onEdit: () -> Unit,
  onToggleStatus: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val isPublished = channel.status == "published"
  val statusColor = if (isPublished) EmeraldLive else AmberGold

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MidnightCard,
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("admin_channel_row_${channel.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ChannelEmblem(channel = channel, sizeDp = 50)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = channel.nameKu,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${channel.name} • ${channel.category.labelKu} • ${channel.qualityBadge}",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = statusColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        ) {
          Text(
            text = if (isPublished) "بەلاڤکری" else "ڤەشارتی",
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = channel.streamUrl,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
        color = TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          IconButton(
            onClick = onPlay,
            modifier = Modifier.testTag("admin_play_${channel.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Test ${channel.name}",
              tint = EmeraldLive,
            )
          }
          IconButton(
            onClick = onToggleStatus,
            enabled = !isMutating,
            modifier = Modifier.testTag("admin_toggle_${channel.id}"),
          ) {
            Icon(
              imageVector = if (isPublished) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
              contentDescription = "Toggle visibility ${channel.name}",
              tint = statusColor,
            )
          }
          IconButton(
            onClick = onEdit,
            enabled = !isMutating,
            modifier = Modifier.testTag("admin_edit_${channel.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Edit ${channel.name}",
              tint = TextPrimary,
            )
          }
        }

        IconButton(
          onClick = onRequestDelete,
          enabled = !isMutating,
          modifier = Modifier.testTag("admin_delete_${channel.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete ${channel.name}",
            tint = ElectricCrimson,
          )
        }
      }
    }
  }
}

@Composable
private fun AdminChannelEditorDialog(
  initialChannel: TvChannel?,
  onDismiss: () -> Unit,
  onSave: (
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
) {
  var name by remember { mutableStateOf(initialChannel?.name ?: "") }
  var nameKu by remember { mutableStateOf(initialChannel?.nameKu ?: "") }
  var category by remember {
    mutableStateOf(
      initialChannel?.category?.let { ChannelFirestorePayloads.normalizeCategory(it) }
        ?: ChannelCategory.KURDISH
    )
  }
  var streamUrl by remember { mutableStateOf(initialChannel?.streamUrl ?: "") }
  var logoUrl by remember { mutableStateOf(initialChannel?.logoUrl ?: "") }
  var qualityBadge by remember { mutableStateOf(initialChannel?.qualityBadge ?: "FHD") }
  var tagline by remember { mutableStateOf(initialChannel?.tagline ?: "") }
  var accentColorHex by remember { mutableLongStateOf(initialChannel?.accentColorHex ?: 0xFFFF2E4CL) }
  var status by remember { mutableStateOf(initialChannel?.status ?: "published") }

  val trimmedName = name.trim()
  val trimmedUrl = streamUrl.trim()
  val trimmedLogo = logoUrl.trim()
  val isNameValid = trimmedName.length in 1..80
  val isUrlValid = ChannelFirestorePayloads.isValidHttpUrl(trimmedUrl)
  val isLogoValid = trimmedLogo.isEmpty() || ChannelFirestorePayloads.isValidHttpUrl(trimmedLogo)
  val isFormValid = isNameValid && isUrlValid && isLogoValid

  val accentPalette =
    listOf(
      0xFFFF2E4CL,
      0xFF10B981L,
      0xFF06B6D4L,
      0xFFFFBE3DL,
      0xFF6366F1L,
      0xFFEC4899L,
    )
  val qualities = listOf("FHD", "HD", "4K", "LIVE")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MidnightSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextPrimary,
    title = {
      Text(
        text = if (initialChannel == null) "زیادکرنا کەناڵێ نوو" else "دەستکاریکرنا کەناڵی",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 80) name = it },
          label = { Text("ناڤ ب ئینگلیزی (مثال: Duhok TV)") },
          singleLine = true,
          colors = adminFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("admin_input_name"),
        )

        OutlinedTextField(
          value = nameKu,
          onValueChange = { if (it.length <= 80) nameKu = it },
          label = { Text("ناڤ ب کوردی (مثال: دهۆک تیڤی)") },
          singleLine = true,
          colors = adminFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("admin_input_name_ku"),
        )

        OutlinedTextField(
          value = streamUrl,
          onValueChange = { if (it.length <= 1000) streamUrl = it },
          label = { Text("لینکێ پەخشێ (.m3u8 / https://...)") },
          singleLine = true,
          isError = trimmedUrl.isNotEmpty() && !isUrlValid,
          colors = adminFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("admin_input_stream_url"),
        )

        OutlinedTextField(
          value = logoUrl,
          onValueChange = { if (it.length <= 1000) logoUrl = it },
          label = { Text("لینکێ لۆگۆی (نەپێدڤی یە - https://...)") },
          singleLine = true,
          isError = trimmedLogo.isNotEmpty() && !isLogoValid,
          colors = adminFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("admin_input_logo_url"),
        )

        OutlinedTextField(
          value = tagline,
          onValueChange = { if (it.length <= 120) tagline = it },
          label = { Text("وەسفا کورت (مثال: هەواڵ و خێزانی)") },
          singleLine = true,
          colors = adminFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("admin_input_tagline"),
        )

        Text(
          text = "پۆل • Category",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(ChannelCategory.KURDISH, ChannelCategory.LOCAL, ChannelCategory.SPORTS)
            .forEach { cat ->
              val selected = cat == category
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) DeepCrimson else MidnightCardElevated,
                border = BorderStroke(1.dp, if (selected) ElectricCrimson else GlassStroke),
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { category = cat },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = cat.labelKu,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                  )
                }
              }
            }
        }

        Text(
          text = "کوالیتی • Quality",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          qualities.forEach { q ->
            val selected = qualityBadge == q
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) IndigoAccent else MidnightCardElevated,
              border = BorderStroke(1.dp, if (selected) IndigoAccent else GlassStroke),
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { qualityBadge = q },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = q,
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary,
                )
              }
            }
          }
        }

        Text(
          text = "ڕەنگێ کارتێ",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          accentPalette.forEach { hex ->
            val selected = accentColorHex == hex
            Box(
              modifier =
                Modifier.size(36.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) TextPrimary else GlassStroke,
                    shape = CircleShape,
                  )
                  .clickable { accentColorHex = hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  tint = MidnightBg,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Text(
          text = "بارێ دیارکرنێ",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val isPub = status == "published"
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isPub) EmeraldLive.copy(alpha = 0.2f) else MidnightCardElevated,
            border = BorderStroke(1.dp, if (isPub) EmeraldLive else GlassStroke),
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { status = "published" },
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "بەلاڤکری",
                style = MaterialTheme.typography.labelMedium,
                color = if (isPub) EmeraldLive else TextSecondary,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (!isPub) AmberGold.copy(alpha = 0.2f) else MidnightCardElevated,
            border = BorderStroke(1.dp, if (!isPub) AmberGold else GlassStroke),
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { status = "hidden" },
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "ڤەشارتی",
                style = MaterialTheme.typography.labelMedium,
                color = if (!isPub) AmberGold else TextSecondary,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            trimmedName,
            nameKu.trim().ifEmpty { trimmedName },
            category,
            trimmedUrl,
            trimmedLogo.ifEmpty { null },
            qualityBadge,
            tagline.trim().ifEmpty { "${category.labelKu} • Live" },
            accentColorHex,
            status,
          )
        },
        enabled = isFormValid,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCrimson),
        modifier = Modifier.height(48.dp).testTag("admin_save_channel_button"),
      ) {
        Text("پاشەکەوتکرن", color = TextPrimary)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp),
      ) {
        Text("هەڵوەشاندن", color = TextSecondary)
      }
    },
  )
}

@Composable
private fun adminFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCrimson,
    unfocusedBorderColor = GlassStroke,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = TextSecondary,
    unfocusedLabelColor = TextMuted,
  )

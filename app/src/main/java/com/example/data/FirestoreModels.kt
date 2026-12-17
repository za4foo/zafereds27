package com.example.data

import androidx.annotation.Keep
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreChannel(
  @DocumentId val id: String = "",
  val name: String = "",
  val nameKu: String = "",
  val category: String = ChannelCategory.KURDISH.name,
  val streamUrl: String = "",
  val logoUrl: String? = null,
  val qualityBadge: String = "FHD",
  val tagline: String = "",
  val accentColorHex: Long = 0xFFFF2E4CL,
  val status: String = "published",
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toTvChannel(): TvChannel {
    val safeCategory =
      enumValues<ChannelCategory>().firstOrNull {
        it.name == category && it != ChannelCategory.ALL && it != ChannelCategory.FAVORITES
      } ?: ChannelCategory.LOCAL
    return TvChannel(
      id = id,
      name = name,
      nameKu = nameKu.ifBlank { name },
      category = safeCategory,
      streamUrl = streamUrl,
      logoUrl = logoUrl?.takeIf { it.isNotBlank() },
      qualityBadge = qualityBadge.ifBlank { "HD" },
      tagline = tagline,
      accentColorHex = accentColorHex,
      isCustom = true,
      status = if (status == "hidden") "hidden" else "published",
    )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreFavorite(
  @DocumentId val id: String = "",
  val userId: String = "",
  val channelId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

object ChannelFirestorePayloads {
  private val validHttpRegex = Regex("^https?://.+")
  private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")

  fun isValidChannelId(id: String): Boolean =
    id.length in 1..128 && validIdRegex.matches(id)

  fun isValidHttpUrl(url: String): Boolean =
    url.length in 8..1000 && validHttpRegex.matches(url)

  fun normalizeCategory(category: ChannelCategory): ChannelCategory =
    when (category) {
      ChannelCategory.KURDISH, ChannelCategory.LOCAL, ChannelCategory.SPORTS -> category
      else -> ChannelCategory.LOCAL
    }

  fun toCreateMap(
    name: String,
    nameKu: String,
    category: ChannelCategory,
    streamUrl: String,
    logoUrl: String?,
    qualityBadge: String,
    tagline: String,
    accentColorHex: Long,
    status: String,
    createdBy: String,
  ): Map<String, Any> {
    val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotEmpty() }
    val raw: Map<String, Any?> =
      mapOf(
        "name" to name.trim(),
        "nameKu" to nameKu.trim().ifEmpty { name.trim() },
        "category" to normalizeCategory(category).name,
        "streamUrl" to streamUrl.trim(),
        "logoUrl" to cleanLogo,
        "qualityBadge" to qualityBadge.trim().ifEmpty { "FHD" },
        "tagline" to tagline.trim(),
        "accentColorHex" to accentColorHex,
        "status" to if (status == "hidden") "hidden" else "published",
        "createdBy" to createdBy,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return raw.filterValues { it != null }.mapValues { it.value!! }
  }

  fun toUpdateMap(
    name: String,
    nameKu: String,
    category: ChannelCategory,
    streamUrl: String,
    logoUrl: String?,
    qualityBadge: String,
    tagline: String,
    accentColorHex: Long,
    status: String,
  ): Map<String, Any> {
    val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotEmpty() }
    val updates =
      mutableMapOf<String, Any>(
        "name" to name.trim(),
        "nameKu" to nameKu.trim().ifEmpty { name.trim() },
        "category" to normalizeCategory(category).name,
        "streamUrl" to streamUrl.trim(),
        "qualityBadge" to qualityBadge.trim().ifEmpty { "FHD" },
        "tagline" to tagline.trim(),
        "accentColorHex" to accentColorHex,
        "status" to if (status == "hidden") "hidden" else "published",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    if (cleanLogo != null) {
      updates["logoUrl"] = cleanLogo
    } else {
      updates["logoUrl"] = FieldValue.delete()
    }
    return updates
  }
}

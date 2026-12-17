package com.example.model

enum class ChannelCategory(
  val labelKu: String,
  val labelEn: String,
) {
  ALL(labelKu = "هەمی", labelEn = "All"),
  KURDISH(labelKu = "کوردی", labelEn = "Kurdish"),
  LOCAL(labelKu = "نافخۆیی", labelEn = "Local"),
  SPORTS(labelKu = "وەرزشی", labelEn = "Sports"),
  FAVORITES(labelKu = "دڵخواز", labelEn = "Favorites"),
}

data class TvChannel(
  val id: String,
  val name: String,
  val nameKu: String,
  val category: ChannelCategory,
  val streamUrl: String,
  val logoUrl: String? = null,
  val qualityBadge: String = "HD",
  val tagline: String = "",
  val accentColorHex: Long = 0xFFD11F2E,
  val isCustom: Boolean = false,
  val status: String = "published",
)

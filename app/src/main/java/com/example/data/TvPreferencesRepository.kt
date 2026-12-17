package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "z9fohtv_prefs")

class TvPreferencesRepository(private val context: Context) {

  private object Keys {
    val FAVORITE_IDS = stringSetPreferencesKey("favorite_channel_ids")
    val CUSTOM_CHANNELS = stringPreferencesKey("custom_channels_json")
    val LAST_WATCHED_ID = stringPreferencesKey("last_watched_channel_id")
    val RECENT_IDS = stringPreferencesKey("recent_channel_ids_json")
  }

  val favoriteIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs -> prefs[Keys.FAVORITE_IDS] ?: emptySet() }

  val customChannels: Flow<List<TvChannel>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.CUSTOM_CHANNELS] ?: "[]"
      parseCustomChannels(raw)
    }

  val lastWatchedChannelId: Flow<String?> =
    context.dataStore.data.map { prefs -> prefs[Keys.LAST_WATCHED_ID] }

  val recentChannelIds: Flow<List<String>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.RECENT_IDS] ?: "[]"
      parseRecentIds(raw)
    }

  suspend fun toggleFavorite(channelId: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_IDS]?.toMutableSet() ?: mutableSetOf()
      if (current.contains(channelId)) {
        current.remove(channelId)
      } else {
        current.add(channelId)
      }
      prefs[Keys.FAVORITE_IDS] = current
    }
  }

  suspend fun setLastWatched(channelId: String) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_WATCHED_ID] = channelId }
  }

  suspend fun addRecentChannel(channelId: String) {
    context.dataStore.edit { prefs ->
      val current = parseRecentIds(prefs[Keys.RECENT_IDS] ?: "[]").toMutableList()
      current.remove(channelId)
      current.add(0, channelId)
      if (current.size > 10) {
        current.removeAt(current.size - 1)
      }
      prefs[Keys.RECENT_IDS] = serializeRecentIds(current)
    }
  }

  suspend fun addCustomChannel(channel: TvChannel) {
    context.dataStore.edit { prefs ->
      val existing = parseCustomChannels(prefs[Keys.CUSTOM_CHANNELS] ?: "[]").toMutableList()
      existing.add(0, channel)
      prefs[Keys.CUSTOM_CHANNELS] = serializeCustomChannels(existing)
    }
  }

  suspend fun removeCustomChannel(channelId: String) {
    context.dataStore.edit { prefs ->
      val existing = parseCustomChannels(prefs[Keys.CUSTOM_CHANNELS] ?: "[]")
        .filterNot { it.id == channelId }
      prefs[Keys.CUSTOM_CHANNELS] = serializeCustomChannels(existing)
    }
  }

  private fun serializeRecentIds(ids: List<String>): String {
    val arr = JSONArray()
    ids.forEach { arr.put(it) }
    return arr.toString()
  }

  private fun parseRecentIds(raw: String): List<String> {
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val id = arr.optString(i)
          if (id.isNotBlank()) add(id)
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeCustomChannels(channels: List<TvChannel>): String {
    val arr = JSONArray()
    channels.forEach { ch ->
      val obj = JSONObject().apply {
        put("id", ch.id)
        put("name", ch.name)
        put("nameKu", ch.nameKu)
        put("category", ch.category.name)
        put("streamUrl", ch.streamUrl)
        put("qualityBadge", ch.qualityBadge)
        put("tagline", ch.tagline)
        put("accentColorHex", ch.accentColorHex)
      }
      arr.put(obj)
    }
    return arr.toString()
  }

  private fun parseCustomChannels(raw: String): List<TvChannel> {
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val category = runCatching {
            ChannelCategory.valueOf(obj.optString("category", ChannelCategory.LOCAL.name))
          }.getOrDefault(ChannelCategory.LOCAL)
          add(
            TvChannel(
              id = obj.getString("id"),
              name = obj.getString("name"),
              nameKu = obj.optString("nameKu", obj.getString("name")),
              category = category,
              streamUrl = obj.getString("streamUrl"),
              qualityBadge = obj.optString("qualityBadge", "HD"),
              tagline = obj.optString("tagline", "کەناڵێ تایبەت • Custom"),
              accentColorHex = obj.optLong("accentColorHex", 0xFFE11D48L),
              isCustom = true,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ChannelCatalog
import com.example.data.ChannelRepository
import com.example.data.TvPreferencesRepository
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class StreamHealth {
  UNKNOWN,
  CHECKING,
  ONLINE,
  OFFLINE,
}

enum class MainNavTab(val labelKu: String) {
  HOME("سەرەکی"),
  GUIDE("کەناڵ"),
  SPORTS("وەرزش"),
  FAVORITES("دڵخواز"),
  ADMIN("ڕێڤەبەر"),
}

sealed interface CloudChannelsState {
  data object Loading : CloudChannelsState
  data class Success(val channels: List<TvChannel>) : CloudChannelsState
  data class Error(val message: String) : CloudChannelsState
}

data class TvUiState(
  val isAdmin: Boolean = false,
  val activeTab: MainNavTab = MainNavTab.HOME,
  val selectedCategory: ChannelCategory = ChannelCategory.ALL,
  val searchQuery: String = "",
  val allChannels: List<TvChannel> = ChannelCatalog.defaultChannels,
  val filteredChannels: List<TvChannel> = ChannelCatalog.defaultChannels,
  val kurdishChannels: List<TvChannel> =
    ChannelCatalog.defaultChannels.filter { it.category == ChannelCategory.KURDISH },
  val localChannels: List<TvChannel> =
    ChannelCatalog.defaultChannels.filter { it.category == ChannelCategory.LOCAL },
  val sportsChannels: List<TvChannel> =
    ChannelCatalog.defaultChannels.filter { it.category == ChannelCategory.SPORTS },
  val favoriteChannels: List<TvChannel> = emptyList(),
  val favoriteIds: Set<String> = emptySet(),
  val recentChannels: List<TvChannel> = emptyList(),
  val adminCloudChannels: List<TvChannel> = emptyList(),
  val cloudState: CloudChannelsState = CloudChannelsState.Loading,
  val activeChannel: TvChannel? = null,
  val lastWatchedChannel: TvChannel? = null,
  val isFullscreen: Boolean = false,
  val healthMap: Map<String, StreamHealth> = emptyMap(),
  val isCheckingAll: Boolean = false,
  val isMutatingAdmin: Boolean = false,
  val feedbackMessage: String? = null,
)

class TvViewModel(
  private val channelRepository: ChannelRepository,
  private val preferencesRepository: TvPreferencesRepository,
  private val currentUserId: String,
  private val isAdmin: Boolean,
) : ViewModel() {

  private val okHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(5, TimeUnit.SECONDS)
      .readTimeout(5, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val activeTab = MutableStateFlow(MainNavTab.HOME)
  private val selectedCategory = MutableStateFlow(ChannelCategory.ALL)
  private val searchQuery = MutableStateFlow("")
  private val activeChannel = MutableStateFlow<TvChannel?>(null)
  private val isFullscreen = MutableStateFlow(false)
  private val healthMap = MutableStateFlow<Map<String, StreamHealth>>(emptyMap())
  private val isCheckingAll = MutableStateFlow(false)
  private val isMutatingAdmin = MutableStateFlow(false)
  private val feedbackMessage = MutableStateFlow<String?>(null)

  private val cloudChannelsState: StateFlow<CloudChannelsState> =
    channelRepository
      .observeChannels(isAdmin = isAdmin)
      .map<List<TvChannel>, CloudChannelsState> { CloudChannelsState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(CloudChannelsState.Error(rootError.localizedMessage ?: "Failed to load channels"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CloudChannelsState.Loading,
      )

  private val favoriteIdsFlow: Flow<Set<String>> =
    channelRepository
      .observeFavoriteIds(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(emptySet())
      }

  private data class LocalControlsState(
    val tab: MainNavTab,
    val category: ChannelCategory,
    val query: String,
    val active: TvChannel?,
    val fullscreen: Boolean,
    val mutatingAdmin: Boolean,
    val feedback: String?,
  )

  private val controlsFlow =
    combine(
      activeTab,
      selectedCategory,
      searchQuery,
      activeChannel,
      isFullscreen,
      isMutatingAdmin,
      feedbackMessage,
    ) { values ->
      LocalControlsState(
        tab = values[0] as MainNavTab,
        category = values[1] as ChannelCategory,
        query = values[2] as String,
        active = values[3] as TvChannel?,
        fullscreen = values[4] as Boolean,
        mutatingAdmin = values[5] as Boolean,
        feedback = values[6] as String?,
      )
    }

  val uiState: StateFlow<TvUiState> =
    combine(
      combine(controlsFlow, favoriteIdsFlow, preferencesRepository.recentChannelIds) { c, f, r ->
        Triple(c, f, r)
      },
      combine(cloudChannelsState, preferencesRepository.lastWatchedChannelId, healthMap) { cl, lw, hm ->
        Triple(cl, lw, hm)
      },
      isCheckingAll,
    ) { t1, t2, checkingAll ->
      val controls = t1.first
      val favIds = t1.second
      val recentIds = t1.third
      val cloudState = t2.first
      val lastWatchedId = t2.second
      val currentHealth = t2.third

      val cloudList =
        when (cloudState) {
          is CloudChannelsState.Success -> cloudState.channels
          else -> emptyList()
        }
      val publishedCloudChannels = cloudList.filter { it.status == "published" }
      val combinedChannels = publishedCloudChannels + ChannelCatalog.defaultChannels
      val q = controls.query.trim().lowercase()

      val filtered =
        combinedChannels.filter { ch ->
          val matchesCat =
            when (controls.category) {
              ChannelCategory.ALL -> true
              ChannelCategory.FAVORITES -> favIds.contains(ch.id)
              else -> ch.category == controls.category
            }
          val matchesQuery =
            if (q.isEmpty()) true
            else
              ch.name.lowercase().contains(q) ||
                ch.nameKu.lowercase().contains(q) ||
                ch.tagline.lowercase().contains(q)
          matchesCat && matchesQuery
        }

      val lastWatched =
        combinedChannels.firstOrNull { it.id == lastWatchedId }
          ?: combinedChannels.firstOrNull { it.id == "rudaw_tv" }

      val recentList =
        recentIds.mapNotNull { id -> combinedChannels.firstOrNull { it.id == id } }

      TvUiState(
        isAdmin = isAdmin,
        activeTab = controls.tab,
        selectedCategory = controls.category,
        searchQuery = controls.query,
        allChannels = combinedChannels,
        filteredChannels = filtered,
        kurdishChannels = combinedChannels.filter { it.category == ChannelCategory.KURDISH },
        localChannels = combinedChannels.filter { it.category == ChannelCategory.LOCAL },
        sportsChannels = combinedChannels.filter { it.category == ChannelCategory.SPORTS },
        favoriteChannels = combinedChannels.filter { favIds.contains(it.id) },
        favoriteIds = favIds,
        recentChannels = recentList,
        adminCloudChannels = if (isAdmin) cloudList else emptyList(),
        cloudState = cloudState,
        activeChannel = controls.active,
        lastWatchedChannel = lastWatched,
        isFullscreen = controls.fullscreen,
        healthMap = currentHealth,
        isCheckingAll = checkingAll,
        isMutatingAdmin = controls.mutatingAdmin,
        feedbackMessage = controls.feedback,
      )
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = TvUiState(isAdmin = isAdmin),
    )

  fun selectTab(tab: MainNavTab) {
    activeTab.value = tab
  }

  fun openGuideWithCategory(category: ChannelCategory) {
    selectedCategory.value = category
    activeTab.value = MainNavTab.GUIDE
  }

  fun selectCategory(category: ChannelCategory) {
    selectedCategory.value = category
  }

  fun onSearchQueryChange(query: String) {
    searchQuery.value = query
  }

  fun clearFeedback() {
    feedbackMessage.value = null
  }

  fun toggleFavorite(channelId: String) {
    val currentlyFavorite = uiState.value.favoriteIds.contains(channelId)
    viewModelScope.launch {
      channelRepository.toggleFavorite(channelId = channelId, currentlyFavorite = currentlyFavorite)
        .onFailure { error ->
          feedbackMessage.value = error.localizedMessage ?: "نەهاتە پاشەکەوتکرن"
        }
    }
  }

  fun playChannel(channel: TvChannel) {
    activeChannel.value = channel
    viewModelScope.launch {
      preferencesRepository.setLastWatched(channel.id)
      preferencesRepository.addRecentChannel(channel.id)
    }
  }

  fun closePlayer() {
    isFullscreen.value = false
    activeChannel.value = null
  }

  fun toggleFullscreen() {
    isFullscreen.value = !isFullscreen.value
  }

  fun setFullscreen(fullscreen: Boolean) {
    isFullscreen.value = fullscreen
  }

  fun playNextChannel() {
    val current = activeChannel.value ?: return
    val list = uiState.value.filteredChannels.ifEmpty { uiState.value.allChannels }
    if (list.isEmpty()) return
    val index = list.indexOfFirst { it.id == current.id }
    val next = if (index == -1) list.first() else list[(index + 1) % list.size]
    playChannel(next)
  }

  fun playPreviousChannel() {
    val current = activeChannel.value ?: return
    val list = uiState.value.filteredChannels.ifEmpty { uiState.value.allChannels }
    if (list.isEmpty()) return
    val index = list.indexOfFirst { it.id == current.id }
    val prev =
      if (index <= 0) list.last() else list[(index - 1 + list.size) % list.size]
    playChannel(prev)
  }

  fun saveAdminChannel(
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
  ) {
    if (!isAdmin || isMutatingAdmin.value) return
    isMutatingAdmin.value = true
    viewModelScope.launch {
      val result =
        if (editingChannelId.isNullOrBlank()) {
          channelRepository
            .addChannel(
              name = name,
              nameKu = nameKu,
              category = category,
              streamUrl = streamUrl,
              logoUrl = logoUrl,
              qualityBadge = qualityBadge,
              tagline = tagline,
              accentColorHex = accentColorHex,
              status = status,
            )
            .map { Unit }
        } else {
          channelRepository.updateChannel(
            channelId = editingChannelId,
            name = name,
            nameKu = nameKu,
            category = category,
            streamUrl = streamUrl,
            logoUrl = logoUrl,
            qualityBadge = qualityBadge,
            tagline = tagline,
            accentColorHex = accentColorHex,
            status = status,
          )
        }
      isMutatingAdmin.value = false
      result
        .onSuccess {
          feedbackMessage.value =
            if (editingChannelId.isNullOrBlank()) "کەناڵ ب سەرکەفتی هاتە زێدەکرن"
            else "گوهۆڕین هاتنە پاشەکەوتکرن"
        }
        .onFailure { error ->
          feedbackMessage.value = error.localizedMessage ?: "کێشەیەک هەبوو د پاشەکەوتکرنێ دا"
        }
    }
  }

  fun toggleAdminChannelStatus(channel: TvChannel) {
    if (!isAdmin || isMutatingAdmin.value) return
    isMutatingAdmin.value = true
    viewModelScope.launch {
      val result = channelRepository.toggleChannelStatus(channel.id, channel.status)
      isMutatingAdmin.value = false
      result
        .onSuccess {
          feedbackMessage.value =
            if (channel.status == "published") "کەناڵ هاتە ڤەشارتن" else "کەناڵ هاتە بەلاڤکرن"
        }
        .onFailure { error ->
          feedbackMessage.value = error.localizedMessage ?: "گوهۆڕینا باری نەسەرکەفت"
        }
    }
  }

  fun deleteAdminChannel(channelId: String) {
    if (!isAdmin || isMutatingAdmin.value) return
    isMutatingAdmin.value = true
    viewModelScope.launch {
      if (activeChannel.value?.id == channelId) {
        closePlayer()
      }
      val result = channelRepository.deleteChannel(channelId)
      isMutatingAdmin.value = false
      result
        .onSuccess {
          feedbackMessage.value = "کەناڵ ب سەرکەفتی هاتە ژێبرن"
        }
        .onFailure { error ->
          feedbackMessage.value = error.localizedMessage ?: "ژێبرن نەسەرکەفت"
        }
    }
  }

  fun checkStreamsHealth() {
    if (isCheckingAll.value) return
    val channels = uiState.value.allChannels
    isCheckingAll.value = true
    viewModelScope.launch {
      healthMap.update { current ->
        current + channels.associate { it.id to StreamHealth.CHECKING }
      }
      channels.forEach { channel ->
        launch(Dispatchers.IO) {
          val ok = pingHlsStream(channel.streamUrl)
          healthMap.update { map ->
            map + (channel.id to if (ok) StreamHealth.ONLINE else StreamHealth.OFFLINE)
          }
        }
      }
      withContext(Dispatchers.IO) { kotlinx.coroutines.delay(2500) }
      isCheckingAll.value = false
    }
  }

  private fun pingHlsStream(url: String): Boolean {
    return runCatching {
      val req =
        Request.Builder()
          .url(url)
          .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
          .get()
          .build()
      okHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use false
        val body = resp.body?.string() ?: return@use false
        if (!body.contains("#EXTM3U")) return@use false
        val firstRef =
          body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            ?: return@use false
        val resolvedUrl = resp.request.url.resolve(firstRef)?.toString() ?: return@use true
        val childReq =
          Request.Builder()
            .url(resolvedUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            .head()
            .build()
        okHttpClient.newCall(childReq).execute().use { childResp ->
          childResp.isSuccessful
        }
      }
    }.getOrDefault(false)
  }

  companion object {
    fun factory(
      context: Context,
      currentUserId: String,
      isAdmin: Boolean,
    ): ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val appContext = context.applicationContext
        val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        TvViewModel(
          channelRepository = ChannelRepository(db),
          preferencesRepository = TvPreferencesRepository(appContext),
          currentUserId = currentUserId,
          isAdmin = isAdmin,
        )
      }
    }
  }
}

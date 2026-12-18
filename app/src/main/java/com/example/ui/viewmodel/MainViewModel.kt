package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.geo.AzerbaijanGeography
import com.example.core.i18n.AppLanguage
import com.example.core.location.ConnectivityObserver
import com.example.core.location.GpsCoordinates
import com.example.core.location.LocationHelper
import com.example.data.local.CachedReportEntity
import com.example.data.local.DraftReportEntity
import com.example.data.local.MapProviderType
import com.example.data.local.PendingActionEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.data.model.AuditLogEntry
import com.example.data.model.ChatChannel
import com.example.data.model.ChatMessage
import com.example.data.model.CivicReport
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityScope
import com.example.data.model.OfficialAgency
import com.example.data.model.PostComment
import com.example.data.model.PostType
import com.example.data.model.PrivateUserInfo
import com.example.data.model.ReportCategory
import com.example.data.model.ReportHistoryItem
import com.example.data.model.ReportStatus
import com.example.data.model.ReportUrgency
import com.example.data.model.ThemeModePreference
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.remote.NeighborhoodRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
  private val repository: NeighborhoodRepository,
  private val prefs: UserPreferencesRepository,
  private val connectivity: ConnectivityObserver,
  private val locationHelper: LocationHelper,
  val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toUiState(tag: String, initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(tag, "Stream error", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Data observation failed"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = initial,
      )

  val settings: StateFlow<UserSettingsSnapshot> =
    prefs.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UserSettingsSnapshot(),
    )

  val isOnline: StateFlow<Boolean> =
    connectivity.observeOnline().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = connectivity.isCurrentlyOnline(),
    )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiState("ProfileVM")

  val privateInfo: StateFlow<UiState<PrivateUserInfo?>> =
    repository.observePrivateInfo(currentUserId).toUiState("PrivateInfoVM")

  val publicReports: StateFlow<UiState<List<CivicReport>>> =
    repository.observePublicReports().toUiState("ReportsVM")

  val myReports: StateFlow<UiState<List<CivicReport>>> =
    repository.observeMyReports(currentUserId).toUiState("MyReportsVM")

  val publicPosts: StateFlow<UiState<List<CommunityPost>>> =
    repository.observePublicPosts().toUiState("PostsVM")

  val channels: StateFlow<UiState<List<ChatChannel>>> =
    combine(
      repository.observePublicChannels(),
      repository.observePrivateChannels(currentUserId),
    ) { pub, priv ->
      (pub + priv).distinctBy { it.id }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
    }.toUiState("ChannelsVM")

  val notifications: StateFlow<UiState<List<UserNotification>>> =
    repository.observeNotifications(currentUserId).toUiState("NotificationsVM")

  val agencies: StateFlow<UiState<List<OfficialAgency>>> =
    repository.observeOfficialAgencies().toUiState("AgenciesVM")

  val auditLogs: StateFlow<UiState<List<AuditLogEntry>>> =
    repository.observeAuditLogs(currentUserId).toUiState("AuditVM")

  val offlineDrafts: StateFlow<List<DraftReportEntity>> =
    repository.observeOfflineDrafts(currentUserId).stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val cachedReports: StateFlow<List<CachedReportEntity>> =
    repository.observeCachedReports().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val pendingActions: StateFlow<List<PendingActionEntity>> =
    repository.observePendingActions(currentUserId).stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  private val _actionBanner = MutableStateFlow<String?>(null)
  val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  init {
    viewModelScope.launch {
      val s = settings.value
      val node = AzerbaijanGeography.defaultNode()
      repository.ensureUserInitialized(
        city = s.selectedCity.ifBlank { node.city },
        district = s.selectedDistrict.ifBlank { node.district },
        settlement = node.settlement,
        neighborhood = s.selectedNeighborhood.ifBlank { node.neighborhood },
        languageCode = s.language.code,
      )
    }

    viewModelScope.launch {
      isOnline.collect { online ->
        if (online) {
          syncPendingQueue()
        }
      }
    }
  }

  fun clearBanner() {
    _actionBanner.value = null
  }

  fun setBanner(message: String) {
    _actionBanner.value = message
  }

  private fun currentDisplayName(): String =
    (userProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { "Sakin" } ?: "Sakin"

  private fun currentRoleName(): String =
    (userProfile.value as? UiState.Success)?.data?.role ?: "RESIDENT"

  fun syncPendingQueue() {
    viewModelScope.launch {
      if (_isSyncing.value) return@launch
      _isSyncing.value = true
      val res = repository.syncPendingQueue(currentDisplayName())
      _isSyncing.value = false
      res.onSuccess { count ->
        if (count > 0) {
          _actionBanner.value = "$count əməliyyat buludla sinxronlaşdırıldı"
        }
      }.onFailure { err ->
        _actionBanner.value = err.localizedMessage
      }
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch { prefs.setLanguage(lang) }
  }

  fun setThemeMode(mode: ThemeModePreference) {
    viewModelScope.launch { prefs.setThemeMode(mode) }
  }

  fun setMapProvider(provider: MapProviderType) {
    viewModelScope.launch { prefs.setMapProvider(provider) }
  }

  fun setOnboardingDone(done: Boolean) {
    viewModelScope.launch { prefs.setOnboardingDone(done) }
  }

  fun setTerritory(city: String, district: String, neighborhood: String) {
    viewModelScope.launch { prefs.setTerritory(city, district, neighborhood) }
  }

  suspend fun detectGps(): Result<GpsCoordinates> = locationHelper.fetchCurrentLocation()

  fun observeReportHistory(reportId: String): Flow<List<ReportHistoryItem>> =
    repository.observeReportHistory(reportId)

  fun observePostComments(postId: String): Flow<List<PostComment>> =
    repository.observePostComments(postId)

  fun observeChannelMessages(channel: ChatChannel): Flow<List<ChatMessage>> =
    repository.observeChannelMessages(
      channelId = channel.id,
      isPrivate = channel.visibility == "PRIVATE",
      userId = currentUserId,
    )

  fun submitReport(
    title: String,
    description: String,
    category: ReportCategory,
    urgency: ReportUrgency,
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    streetAddress: String,
    latitude: Double,
    longitude: Double,
    approximateLocation: Boolean,
    anonymous: Boolean,
    photoUri: String?,
    saveAsDraftOnly: Boolean,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      if (saveAsDraftOnly || !isOnline.value) {
        val res =
          repository.saveDraftOffline(
            title = title,
            description = description,
            category = category,
            urgency = urgency,
            city = city,
            district = district,
            settlement = settlement,
            neighborhood = neighborhood,
            streetAddress = streetAddress,
            latitude = latitude,
            longitude = longitude,
            approximateLocation = approximateLocation,
            anonymous = anonymous,
            photoUri = photoUri,
            pendingSync = !saveAsDraftOnly,
          )
        onDone(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
      } else {
        val res =
          repository.createReport(
            title = title,
            description = description,
            category = category,
            urgency = urgency,
            city = city,
            district = district,
            settlement = settlement,
            neighborhood = neighborhood,
            streetAddress = streetAddress,
            latitude = latitude,
            longitude = longitude,
            approximateLocation = approximateLocation,
            anonymous = anonymous,
            photoUri = photoUri,
            authorName = currentDisplayName(),
          )
        onDone(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
      }
    }
  }

  fun deleteDraft(localId: Long) {
    viewModelScope.launch { repository.deleteDraft(localId) }
  }

  fun upvoteReport(reportId: String) {
    viewModelScope.launch {
      if (!isOnline.value) {
        repository.queueOfflineAction("UPVOTE_REPORT", reportId)
        _actionBanner.value = "Oflayn növbəyə əlavə edildi"
        return@launch
      }
      repository.upvoteReport(reportId).onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun confirmResolution(reportId: String, confirmed: Boolean) {
    viewModelScope.launch {
      if (!isOnline.value) {
        repository.queueOfflineAction("CONFIRM_RESOLUTION", reportId)
        _actionBanner.value = "Oflayn növbəyə əlavə edildi"
        return@launch
      }
      repository.confirmReportResolution(reportId, confirmed)
        .onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun adminUpdateReportStatus(
    reportId: String,
    fromStatus: String,
    toStatus: ReportStatus,
    note: String,
    onResult: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = repository.adminUpdateReportStatus(reportId, fromStatus, toStatus, note)
      onResult(res)
    }
  }

  fun createPost(
    title: String,
    body: String,
    type: PostType,
    scope: CommunityScope,
    city: String,
    district: String,
    neighborhood: String,
    photoUri: String?,
    lostFoundKind: String?,
    eventDateText: String?,
    pollOptionA: String?,
    pollOptionB: String?,
    onResult: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res =
        repository.createPost(
          title = title,
          body = body,
          type = type,
          scope = scope,
          city = city,
          district = district,
          neighborhood = neighborhood,
          authorName = currentDisplayName(),
          authorRole = currentRoleName(),
          photoUri = photoUri,
          lostFoundKind = lostFoundKind,
          eventDateText = eventDateText,
          pollOptionA = pollOptionA,
          pollOptionB = pollOptionB,
        )
      onResult(res)
    }
  }

  fun likePost(postId: String) {
    viewModelScope.launch {
      repository.likePost(postId).onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun votePoll(postId: String, optionA: Boolean) {
    viewModelScope.launch {
      repository.votePoll(postId, optionA).onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun addComment(postId: String, text: String, onDone: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      val res = repository.addComment(postId, currentDisplayName(), text)
      onDone(res)
    }
  }

  fun createChannel(
    title: String,
    channelType: String,
    isPrivate: Boolean,
    city: String,
    neighborhood: String,
    onDone: (Result<String>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = repository.createChannel(title, channelType, isPrivate, city, neighborhood)
      onDone(res)
    }
  }

  fun sendMessage(
    channel: ChatChannel,
    text: String,
    replyToText: String?,
    onDone: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = repository.sendMessage(channel, currentDisplayName(), text, replyToText)
      onDone(res)
    }
  }

  fun editMessage(channelId: String, messageId: String, newText: String) {
    viewModelScope.launch {
      repository.editMessage(channelId, messageId, newText)
        .onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun deleteMessage(channelId: String, messageId: String) {
    viewModelScope.launch {
      repository.deleteMessage(channelId, messageId)
        .onFailure { _actionBanner.value = it.localizedMessage }
    }
  }

  fun markNotificationRead(notificationId: String) {
    viewModelScope.launch { repository.markNotificationRead(notificationId) }
  }

  fun markAllNotificationsRead(ids: List<String>) {
    viewModelScope.launch { repository.markAllNotificationsRead(ids) }
  }

  fun updateProfile(
    displayName: String,
    username: String,
    city: String,
    district: String,
    settlement: String,
    neighborhood: String,
    language: AppLanguage,
    theme: ThemeModePreference,
    onDone: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      prefs.setLanguage(language)
      prefs.setThemeMode(theme)
      prefs.setTerritory(city, district, neighborhood)
      val res =
        repository.updateUserProfile(
          displayName = displayName,
          username = username,
          city = city,
          district = district,
          settlement = settlement,
          neighborhood = neighborhood,
          languageCode = language.code,
          darkMode = theme.name,
        )
      onDone(res)
    }
  }

  fun updatePrivateSettings(
    phone: String?,
    streetAddress: String?,
    pushEnabled: Boolean,
    smsEnabled: Boolean,
    emailNotifEnabled: Boolean,
    inAppEnabled: Boolean,
    locationPrecision: String,
    onDone: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res =
        repository.updatePrivateSettings(
          phone = phone,
          streetAddress = streetAddress,
          pushEnabled = pushEnabled,
          smsEnabled = smsEnabled,
          emailNotifEnabled = emailNotifEnabled,
          inAppEnabled = inAppEnabled,
          locationPrecision = locationPrecision,
        )
      onDone(res)
    }
  }

  fun deleteOwnAccountData(onDone: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      val res = repository.deleteOwnAccountData()
      onDone(res)
    }
  }

  private companion object {
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}

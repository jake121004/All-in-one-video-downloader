package com.example.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.download.MediaDownloadManager
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.network.CobaltApiService
import com.example.data.repository.DownloaderRepository
import com.example.localization.AppLocalization
import com.example.model.AppLanguage
import com.example.model.DownloadFilter
import com.example.model.DownloadRecord
import com.example.model.DownloadStatus
import com.example.model.FetchedVideoInfo
import com.example.model.MainTab
import com.example.model.MediaPlatform
import com.example.model.QualityOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerMedia(
    val title: String,
    val author: String,
    val mediaUrl: String,
    val isAudio: Boolean,
    val thumbnailUrl: String?
)

sealed interface ApiTestStatus {
    data object Idle : ApiTestStatus
    data object Testing : ApiTestStatus
    data class Success(val info: String) : ApiTestStatus
    data class Error(val message: String) : ApiTestStatus
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DownloaderRepository(
        database = AppDatabase.getInstance(application),
        settings = SettingsPreferences(application),
        apiService = CobaltApiService(),
        downloadManager = MediaDownloadManager(application)
    )

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )

    val language: StateFlow<AppLanguage> = repository.language.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppLanguage.EN
    )

    val apiEndpoint: StateFlow<String> = repository.apiEndpoint.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SettingsPreferences.DEFAULT_COBALT_ENDPOINT
    )

    val platformCounts: StateFlow<Map<MediaPlatform, Int>> = repository.platformCounts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MediaPlatform.entries.associateWith { 0 }
    )

    private val _downloadFilter = MutableStateFlow(DownloadFilter.ALL)
    val downloadFilter: StateFlow<DownloadFilter> = _downloadFilter.asStateFlow()

    val allDownloads: StateFlow<List<DownloadRecord>> = repository.downloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val filteredDownloads: StateFlow<List<DownloadRecord>> = combine(
        allDownloads,
        _downloadFilter
    ) { list, filter ->
        when (filter) {
            DownloadFilter.ALL -> list
            DownloadFilter.ACTIVE -> list.filter {
                it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
            }
            DownloadFilter.COMPLETED -> list.filter {
                it.status == DownloadStatus.COMPLETED
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _quickUrlInput = MutableStateFlow("")
    val quickUrlInput: StateFlow<String> = _quickUrlInput.asStateFlow()

    private val _selectedPlatformForInput = MutableStateFlow<MediaPlatform?>(null)
    val selectedPlatformForInput: StateFlow<MediaPlatform?> = _selectedPlatformForInput.asStateFlow()

    private val _modalUrlInput = MutableStateFlow("")
    val modalUrlInput: StateFlow<String> = _modalUrlInput.asStateFlow()

    private val _isFetching = MutableStateFlow(false)
    val isFetching: StateFlow<Boolean> = _isFetching.asStateFlow()

    private val _fetchError = MutableStateFlow<String?>(null)
    val fetchError: StateFlow<String?> = _fetchError.asStateFlow()

    private val _fetchedVideo = MutableStateFlow<FetchedVideoInfo?>(null)
    val fetchedVideo: StateFlow<FetchedVideoInfo?> = _fetchedVideo.asStateFlow()

    private val _selectedQuality = MutableStateFlow<QualityOption?>(null)
    val selectedQuality: StateFlow<QualityOption?> = _selectedQuality.asStateFlow()

    private val _playerMedia = MutableStateFlow<PlayerMedia?>(null)
    val playerMedia: StateFlow<PlayerMedia?> = _playerMedia.asStateFlow()

    private val _showGuideDialog = MutableStateFlow(false)
    val showGuideDialog: StateFlow<Boolean> = _showGuideDialog.asStateFlow()

    private val _showApiDialog = MutableStateFlow(false)
    val showApiDialog: StateFlow<Boolean> = _showApiDialog.asStateFlow()

    private val _apiTestStatus = MutableStateFlow<ApiTestStatus>(ApiTestStatus.Idle)
    val apiTestStatus: StateFlow<ApiTestStatus> = _apiTestStatus.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            delay(1500L)
            _showSplash.value = false
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!isDarkMode.value)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.EN) AppLanguage.MM else AppLanguage.EN
            repository.setLanguage(next)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(lang)
        }
    }

    fun updateQuickUrl(value: String) {
        _quickUrlInput.value = value
        _fetchError.value = null
    }

    fun openPlatformSheet(platform: MediaPlatform) {
        _selectedPlatformForInput.value = platform
        _modalUrlInput.value = ""
        _fetchError.value = null
    }

    fun closePlatformSheet() {
        _selectedPlatformForInput.value = null
        _fetchError.value = null
    }

    fun updateModalUrl(value: String) {
        _modalUrlInput.value = value
        _fetchError.value = null
    }

    fun fillSampleUrlForPlatform(platform: MediaPlatform) {
        _modalUrlInput.value = platform.exampleUrl
        _fetchError.value = null
    }

    fun fetchFromQuickBar() {
        fetchVideo(
            rawUrl = _quickUrlInput.value,
            preferredPlatform = MediaPlatform.detectFromUrl(_quickUrlInput.value)
        )
    }

    fun fetchFromPlatformSheet() {
        fetchVideo(
            rawUrl = _modalUrlInput.value,
            preferredPlatform = _selectedPlatformForInput.value
        )
    }

    private fun fetchVideo(rawUrl: String, preferredPlatform: MediaPlatform?) {
        val trimmed = rawUrl.trim()
        val strings = AppLocalization.get(language.value)
        if (!isValidWebUrl(trimmed)) {
            _fetchError.value = strings.invalidUrlError
            _snackbarEvents.tryEmit(strings.invalidUrlError)
            return
        }

        viewModelScope.launch {
            _isFetching.value = true
            _fetchError.value = null
            try {
                val info = repository.fetchVideoMetadata(trimmed, preferredPlatform)
                _selectedPlatformForInput.value = null
                _fetchedVideo.value = info
                _selectedQuality.value = info.qualityOptions.firstOrNull()
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: strings.invalidUrlError
                _fetchError.value = msg
                _snackbarEvents.tryEmit(msg)
            } finally {
                _isFetching.value = false
            }
        }
    }

    fun selectQuality(option: QualityOption) {
        _selectedQuality.value = option
    }

    fun dismissVideoQualitySheet() {
        _fetchedVideo.value = null
        _selectedQuality.value = null
    }

    fun watchFetchedVideo() {
        val video = _fetchedVideo.value ?: return
        val chosen = _selectedQuality.value
        val mediaUrl = chosen?.downloadUrl ?: video.previewUrl
        _playerMedia.value = PlayerMedia(
            title = video.title,
            author = video.author,
            mediaUrl = mediaUrl,
            isAudio = chosen?.key?.isAudio == true,
            thumbnailUrl = video.thumbnailUrl
        )
    }

    fun playDownloadedItem(record: DownloadRecord) {
        val playableUrl = record.localUri ?: record.mediaUrl
        _playerMedia.value = PlayerMedia(
            title = record.title,
            author = record.author,
            mediaUrl = playableUrl,
            isAudio = record.isAudio,
            thumbnailUrl = record.thumbnailUrl
        )
    }

    fun closePlayer() {
        _playerMedia.value = null
    }

    fun startDownload() {
        val video = _fetchedVideo.value ?: return
        val quality = _selectedQuality.value ?: video.qualityOptions.firstOrNull() ?: return
        val strings = AppLocalization.get(language.value)

        viewModelScope.launch {
            repository.enqueueDownload(video, quality)
            _fetchedVideo.value = null
            _selectedQuality.value = null
            _quickUrlInput.value = ""
            _snackbarEvents.tryEmit(strings.downloadStartedMsg)
        }
    }

    fun setDownloadFilter(filter: DownloadFilter) {
        _downloadFilter.value = filter
    }

    fun cancelActiveDownload(id: String) {
        repository.cancelActiveDownload(id)
    }

    fun retryDownload(record: DownloadRecord) {
        viewModelScope.launch {
            repository.retryDownload(record)
        }
    }

    fun deleteDownload(record: DownloadRecord) {
        viewModelScope.launch {
            repository.deleteDownload(record)
        }
    }

    fun clearCompletedHistory() {
        viewModelScope.launch {
            repository.clearFinishedDownloads()
        }
    }

    fun openGuideDialog() {
        _showGuideDialog.value = true
    }

    fun closeGuideDialog() {
        _showGuideDialog.value = false
    }

    fun openApiDialog() {
        _apiTestStatus.value = ApiTestStatus.Idle
        _showApiDialog.value = true
    }

    fun closeApiDialog() {
        _showApiDialog.value = false
        _apiTestStatus.value = ApiTestStatus.Idle
    }

    fun testApiEndpoint(endpoint: String) {
        viewModelScope.launch {
            _apiTestStatus.value = ApiTestStatus.Testing
            val result = repository.testApiEndpoint(endpoint)
            _apiTestStatus.value = result.fold(
                onSuccess = { ApiTestStatus.Success(it) },
                onFailure = { ApiTestStatus.Error(it.localizedMessage ?: "Connection failed") }
            )
        }
    }

    fun saveApiEndpoint(endpoint: String) {
        viewModelScope.launch {
            repository.setApiEndpoint(endpoint)
            _showApiDialog.value = false
            _apiTestStatus.value = ApiTestStatus.Idle
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    private fun isValidWebUrl(url: String): Boolean {
        val lower = url.lowercase()
        return (lower.startsWith("http://") || lower.startsWith("https://")) &&
            Patterns.WEB_URL.matcher(url).matches()
    }
}

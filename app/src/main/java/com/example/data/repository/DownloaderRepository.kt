package com.example.data.repository

import com.example.data.download.MediaDownloadManager
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadEntity
import com.example.data.local.PlatformStatEntity
import com.example.data.local.SettingsPreferences
import com.example.data.network.CobaltApiService
import com.example.model.AppLanguage
import com.example.model.DownloadRecord
import com.example.model.DownloadStatus
import com.example.model.FetchedVideoInfo
import com.example.model.MediaPlatform
import com.example.model.QualityOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloaderRepository(
    private val database: AppDatabase,
    private val settings: SettingsPreferences,
    private val apiService: CobaltApiService,
    private val downloadManager: MediaDownloadManager
) {
    private val downloadDao = database.downloadDao()
    private val platformStatDao = database.platformStatDao()
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    val isDarkMode: Flow<Boolean> = settings.isDarkMode
    val language: Flow<AppLanguage> = settings.language
    val apiEndpoint: Flow<String> = settings.apiEndpoint

    val downloads: Flow<List<DownloadRecord>> = downloadDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val platformCounts: Flow<Map<MediaPlatform, Int>> = platformStatDao.observeAll().map { stats ->
        val map = stats.associate { MediaPlatform.fromId(it.platformId) to it.totalDownloads }
        MediaPlatform.entries.associateWith { map[it] ?: 0 }
    }

    suspend fun setDarkMode(enabled: Boolean) = settings.setDarkMode(enabled)

    suspend fun setLanguage(language: AppLanguage) = settings.setLanguage(language)

    suspend fun setApiEndpoint(endpoint: String) = settings.setApiEndpoint(endpoint)

    suspend fun testApiEndpoint(endpoint: String): Result<String> =
        apiService.testEndpoint(endpoint)

    suspend fun fetchVideoMetadata(
        url: String,
        preferredPlatform: MediaPlatform?
    ): FetchedVideoInfo {
        val currentEndpoint = settings.apiEndpoint.first()
        return apiService.fetchVideoInfo(url, preferredPlatform, currentEndpoint)
    }

    suspend fun enqueueDownload(
        videoInfo: FetchedVideoInfo,
        qualityOption: QualityOption
    ): String {
        val downloadId = UUID.randomUUID().toString()
        val initialRecord = DownloadRecord(
            id = downloadId,
            title = videoInfo.title,
            author = videoInfo.author,
            platform = videoInfo.platform,
            qualityId = qualityOption.key.id,
            isAudio = qualityOption.key.isAudio,
            thumbnailUrl = videoInfo.thumbnailUrl,
            sourceUrl = videoInfo.originalUrl,
            mediaUrl = qualityOption.downloadUrl,
            localUri = null,
            status = DownloadStatus.QUEUED,
            progress = 0,
            downloadedBytes = 0L,
            totalBytes = qualityOption.estimatedBytes,
            fileSizeLabel = qualityOption.estimatedSize,
            createdAt = System.currentTimeMillis(),
            errorMessage = null
        )

        downloadDao.upsert(DownloadEntity.fromDomain(initialRecord))
        incrementPlatformCounter(videoInfo.platform)
        launchDownloadJob(initialRecord, qualityOption)
        return downloadId
    }

    suspend fun retryDownload(record: DownloadRecord) {
        val qualityKey = com.example.model.QualityKey.fromId(record.qualityId)
        val option = QualityOption(
            key = qualityKey,
            formatBadge = "${qualityKey.extension.uppercase()} • ${qualityKey.id}",
            estimatedSize = record.fileSizeLabel,
            estimatedBytes = record.totalBytes,
            downloadUrl = record.mediaUrl
        )
        downloadDao.updateProgress(
            id = record.id,
            status = DownloadStatus.QUEUED.name,
            progress = 0,
            downloadedBytes = 0L,
            totalBytes = record.totalBytes,
            sizeLabel = record.fileSizeLabel
        )
        launchDownloadJob(record, option)
    }

    private fun launchDownloadJob(record: DownloadRecord, qualityOption: QualityOption) {
        activeJobs[record.id]?.cancel()
        val job = downloadScope.launch {
            try {
                downloadDao.updateProgress(
                    id = record.id,
                    status = DownloadStatus.DOWNLOADING.name,
                    progress = 2,
                    downloadedBytes = 0L,
                    totalBytes = qualityOption.estimatedBytes,
                    sizeLabel = qualityOption.estimatedSize
                )

                val output = downloadManager.downloadFile(
                    url = qualityOption.downloadUrl,
                    displayName = record.title,
                    mimeType = qualityOption.key.mimeType,
                    extension = qualityOption.key.extension
                ) { progress, downloaded, total ->
                    downloadDao.updateProgress(
                        id = record.id,
                        status = DownloadStatus.DOWNLOADING.name,
                        progress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        sizeLabel = MediaDownloadManager.formatFileSize(total)
                    )
                }

                downloadDao.markCompleted(
                    id = record.id,
                    status = DownloadStatus.COMPLETED.name,
                    localUri = output.uriString,
                    bytes = output.totalBytes,
                    sizeLabel = MediaDownloadManager.formatFileSize(output.totalBytes)
                )
            } catch (_: CancellationException) {
                downloadDao.markFailed(
                    id = record.id,
                    status = DownloadStatus.CANCELLED.name,
                    errorMessage = "Cancelled"
                )
            } catch (e: Exception) {
                downloadDao.markFailed(
                    id = record.id,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = e.localizedMessage ?: "Download failed"
                )
            } finally {
                activeJobs.remove(record.id)
            }
        }
        activeJobs[record.id] = job
    }

    fun cancelActiveDownload(id: String) {
        activeJobs[id]?.cancel()
    }

    suspend fun deleteDownload(record: DownloadRecord) {
        activeJobs[record.id]?.cancel()
        downloadManager.deleteLocalFile(record.localUri)
        downloadDao.deleteById(record.id)
    }

    suspend fun clearFinishedDownloads() {
        val currentList = downloads.first()
        currentList
            .filter { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED }
            .forEach { downloadManager.deleteLocalFile(it.localUri) }
        downloadDao.clearFinished()
    }

    private suspend fun incrementPlatformCounter(platform: MediaPlatform) {
        val current = platformStatDao.getCount(platform.id) ?: 0
        platformStatDao.upsert(
            PlatformStatEntity(
                platformId = platform.id,
                totalDownloads = current + 1
            )
        )
    }
}

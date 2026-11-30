package com.example.model

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    MM("mm", "MM")
}

enum class MainTab {
    HOME,
    DOWNLOADS
}

enum class MediaPlatform(
    val id: String,
    val displayName: String,
    val accentHex: Long,
    val exampleUrl: String,
    val hostPatterns: List<String>
) {
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube",
        accentHex = 0xFFEF4444,
        exampleUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        hostPatterns = listOf("youtube.com", "youtu.be", "youtube-nocookie.com")
    ),
    TIKTOK(
        id = "tiktok",
        displayName = "TikTok",
        accentHex = 0xFF06B6D4,
        exampleUrl = "https://www.tiktok.com/@tiktok/video/7106594312292453675",
        hostPatterns = listOf("tiktok.com", "vm.tiktok.com", "vt.tiktok.com")
    ),
    FACEBOOK(
        id = "facebook",
        displayName = "Facebook",
        accentHex = 0xFF2563EB,
        exampleUrl = "https://www.facebook.com/watch/?v=10153231379946729",
        hostPatterns = listOf("facebook.com", "fb.watch", "fb.com", "m.facebook.com")
    ),
    INSTAGRAM(
        id = "instagram",
        displayName = "Instagram",
        accentHex = 0xFFEC4899,
        exampleUrl = "https://www.instagram.com/reel/C0xExample/",
        hostPatterns = listOf("instagram.com", "instagr.am")
    ),
    X_TWITTER(
        id = "x_twitter",
        displayName = "X (Twitter)",
        accentHex = 0xFF0EA5E9,
        exampleUrl = "https://x.com/SpaceX/status/1768274208764240209",
        hostPatterns = listOf("x.com", "twitter.com", "t.co")
    );

    companion object {
        fun fromId(id: String): MediaPlatform =
            entries.find { it.id == id } ?: YOUTUBE

        fun detectFromUrl(url: String): MediaPlatform? {
            val lower = url.lowercase().trim()
            return entries.firstOrNull { platform ->
                platform.hostPatterns.any { host -> lower.contains(host) }
            }
        }
    }
}

enum class QualityKey(
    val id: String,
    val isAudio: Boolean,
    val qualityParam: String,
    val extension: String,
    val mimeType: String
) {
    HD_1080("1080p", false, "1080", "mp4", "video/mp4"),
    HD_720("720p", false, "720", "mp4", "video/mp4"),
    SD_480("480p", false, "480", "mp4", "video/mp4"),
    AUDIO_MP3("mp3", true, "mp3", "mp3", "audio/mpeg");

    companion object {
        fun fromId(id: String): QualityKey = entries.find { it.id == id } ?: HD_720
    }
}

data class QualityOption(
    val key: QualityKey,
    val formatBadge: String,
    val estimatedSize: String,
    val estimatedBytes: Long,
    val downloadUrl: String
)

data class FetchedVideoInfo(
    val originalUrl: String,
    val platform: MediaPlatform,
    val title: String,
    val author: String,
    val duration: String,
    val thumbnailUrl: String?,
    val qualityOptions: List<QualityOption>,
    val previewUrl: String,
    val isLiveApi: Boolean,
    val apiSourceName: String
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED;

    companion object {
        fun fromString(value: String): DownloadStatus =
            entries.find { it.name == value } ?: COMPLETED
    }
}

data class DownloadRecord(
    val id: String,
    val title: String,
    val author: String,
    val platform: MediaPlatform,
    val qualityId: String,
    val isAudio: Boolean,
    val thumbnailUrl: String?,
    val sourceUrl: String,
    val mediaUrl: String,
    val localUri: String?,
    val status: DownloadStatus,
    val progress: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val fileSizeLabel: String,
    val createdAt: Long,
    val errorMessage: String? = null
)

data class PlatformCounter(
    val platform: MediaPlatform,
    val totalDownloads: Int
)

enum class DownloadFilter {
    ALL,
    ACTIVE,
    COMPLETED
}

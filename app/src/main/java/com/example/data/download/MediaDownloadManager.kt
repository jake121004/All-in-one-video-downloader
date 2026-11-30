package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

data class DownloadOutput(
    val uriString: String,
    val totalBytes: Long
)

class MediaDownloadManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadFile(
        url: String,
        displayName: String,
        mimeType: String,
        extension: String,
        onProgress: suspend (progress: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): DownloadOutput = withContext(Dispatchers.IO) {
        val safeBaseName = displayName
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .trim()
            .take(48)
            .ifBlank { "media_${System.currentTimeMillis()}" }
        val fileName = "${safeBaseName}_${System.currentTimeMillis() % 10000}.$extension"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AllInOneDownloader/1.0")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Server returned HTTP ${response.code}")
            }

            val body = response.body ?: throw IllegalStateException("Empty response body")
            val contentLength = body.contentLength()
            val inputStream = body.byteStream()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/AllInOneDownloader"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Unable to create download destination")

                try {
                    var totalRead = 0L
                    resolver.openOutputStream(itemUri)?.use { outputStream ->
                        totalRead = copyWithProgress(inputStream, outputStream, contentLength, onProgress)
                    } ?: throw IllegalStateException("Unable to open MediaStore output stream")

                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)

                    DownloadOutput(
                        uriString = itemUri.toString(),
                        totalBytes = totalRead
                    )
                } catch (e: Throwable) {
                    resolver.delete(itemUri, null, null)
                    throw e
                }
            } else {
                val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "downloads").apply { mkdirs() }
                val targetFile = File(downloadDir, fileName)

                try {
                    var totalRead = 0L
                    FileOutputStream(targetFile).use { outputStream ->
                        totalRead = copyWithProgress(inputStream, outputStream, contentLength, onProgress)
                    }
                    val providerUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        targetFile
                    )
                    DownloadOutput(
                        uriString = providerUri.toString(),
                        totalBytes = totalRead
                    )
                } catch (e: Throwable) {
                    targetFile.delete()
                    throw e
                }
            }
        }
    }

    private suspend fun copyWithProgress(
        input: java.io.InputStream,
        output: OutputStream,
        contentLength: Long,
        onProgress: suspend (progress: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Long {
        val buffer = ByteArray(16 * 1024)
        var bytesCopied = 0L
        var lastReportedProgress = -1
        var lastEmitTime = 0L

        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            bytesCopied += read

            val progress = if (contentLength > 0) {
                ((bytesCopied * 100L) / contentLength).toInt().coerceIn(0, 99)
            } else {
                // Indeterminate fallback progression
                ((bytesCopied / (100 * 1024)) % 95).toInt().coerceAtLeast(10)
            }

            val now = System.currentTimeMillis()
            if (progress != lastReportedProgress && (now - lastEmitTime >= 150L || progress >= 95)) {
                lastReportedProgress = progress
                lastEmitTime = now
                onProgress(progress, bytesCopied, contentLength.coerceAtLeast(bytesCopied))
            }
        }
        output.flush()
        return bytesCopied
    }

    fun deleteLocalFile(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors for externally removed files
        }
    }

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            return when {
                mb >= 1.0 -> String.format("%.1f MB", mb)
                kb >= 1.0 -> String.format("%.0f KB", kb)
                else -> "$bytes B"
            }
        }
    }
}

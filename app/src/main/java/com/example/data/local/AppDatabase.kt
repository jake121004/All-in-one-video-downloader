package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.DownloadRecord
import com.example.model.DownloadStatus
import com.example.model.MediaPlatform
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val platformId: String,
    val qualityId: String,
    val isAudio: Boolean,
    val thumbnailUrl: String?,
    val sourceUrl: String,
    val mediaUrl: String,
    val localUri: String?,
    val status: String,
    val progress: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val fileSizeLabel: String,
    val createdAt: Long,
    val errorMessage: String?
) {
    fun toDomain(): DownloadRecord = DownloadRecord(
        id = id,
        title = title,
        author = author,
        platform = MediaPlatform.fromId(platformId),
        qualityId = qualityId,
        isAudio = isAudio,
        thumbnailUrl = thumbnailUrl,
        sourceUrl = sourceUrl,
        mediaUrl = mediaUrl,
        localUri = localUri,
        status = DownloadStatus.fromString(status),
        progress = progress,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        fileSizeLabel = fileSizeLabel,
        createdAt = createdAt,
        errorMessage = errorMessage
    )

    companion object {
        fun fromDomain(record: DownloadRecord): DownloadEntity = DownloadEntity(
            id = record.id,
            title = record.title,
            author = record.author,
            platformId = record.platform.id,
            qualityId = record.qualityId,
            isAudio = record.isAudio,
            thumbnailUrl = record.thumbnailUrl,
            sourceUrl = record.sourceUrl,
            mediaUrl = record.mediaUrl,
            localUri = record.localUri,
            status = record.status.name,
            progress = record.progress,
            downloadedBytes = record.downloadedBytes,
            totalBytes = record.totalBytes,
            fileSizeLabel = record.fileSizeLabel,
            createdAt = record.createdAt,
            errorMessage = record.errorMessage
        )
    }
}

@Entity(tableName = "platform_stats")
data class PlatformStatEntity(
    @PrimaryKey val platformId: String,
    val totalDownloads: Int
)

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, progress = :progress, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, fileSizeLabel = :sizeLabel WHERE id = :id")
    suspend fun updateProgress(
        id: String,
        status: String,
        progress: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        sizeLabel: String
    )

    @Query("UPDATE downloads SET status = :status, progress = 100, localUri = :localUri, downloadedBytes = :bytes, totalBytes = :bytes, fileSizeLabel = :sizeLabel, errorMessage = NULL WHERE id = :id")
    suspend fun markCompleted(
        id: String,
        status: String,
        localUri: String,
        bytes: Long,
        sizeLabel: String
    )

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun markFailed(id: String, status: String, errorMessage: String?)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinished()

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?
}

@Dao
interface PlatformStatDao {
    @Query("SELECT * FROM platform_stats")
    fun observeAll(): Flow<List<PlatformStatEntity>>

    @Query("SELECT totalDownloads FROM platform_stats WHERE platformId = :platformId")
    suspend fun getCount(platformId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: PlatformStatEntity)
}

@Database(
    entities = [DownloadEntity::class, PlatformStatEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun platformStatDao(): PlatformStatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "all_in_one_downloader.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

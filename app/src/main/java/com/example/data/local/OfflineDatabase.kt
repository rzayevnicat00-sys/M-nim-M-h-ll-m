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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "draft_reports")
data class DraftReportEntity(
  @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
  val userId: String,
  val title: String,
  val description: String,
  val category: String,
  val urgency: String,
  val city: String,
  val district: String,
  val settlement: String,
  val neighborhood: String,
  val streetAddress: String,
  val latitude: Double,
  val longitude: Double,
  val approximateLocation: Boolean,
  val anonymous: Boolean,
  val photoUri: String?,
  val pendingSync: Boolean,
  val lastSyncError: String?,
  val createdAtMillis: Long,
)

@Entity(tableName = "cached_reports")
data class CachedReportEntity(
  @PrimaryKey val id: String,
  val title: String,
  val category: String,
  val urgency: String,
  val status: String,
  val city: String,
  val district: String,
  val neighborhood: String,
  val assignedAgencyName: String,
  val latitude: Double,
  val longitude: Double,
  val upvotesCount: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "pending_actions")
data class PendingActionEntity(
  @PrimaryKey(autoGenerate = true) val actionId: Long = 0L,
  val userId: String,
  val actionType: String, // "UPVOTE_REPORT", "CONFIRM_RESOLUTION"
  val targetId: String,
  val payloadText: String,
  val createdAtMillis: Long,
)

@Dao
interface OfflineDao {
  @Query("SELECT * FROM draft_reports WHERE userId = :userId ORDER BY createdAtMillis DESC")
  fun observeDrafts(userId: String): Flow<List<DraftReportEntity>>

  @Query("SELECT * FROM draft_reports WHERE userId = :userId AND pendingSync = 1 ORDER BY createdAtMillis ASC")
  suspend fun getPendingSyncDrafts(userId: String): List<DraftReportEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDraft(draft: DraftReportEntity): Long

  @Query("DELETE FROM draft_reports WHERE localId = :localId")
  suspend fun deleteDraft(localId: Long)

  @Query("UPDATE draft_reports SET lastSyncError = :error WHERE localId = :localId")
  suspend fun setDraftSyncError(localId: Long, error: String?)

  @Query("SELECT * FROM cached_reports ORDER BY updatedAtMillis DESC")
  fun observeCachedReports(): Flow<List<CachedReportEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun cacheReports(items: List<CachedReportEntity>)

  @Query("SELECT * FROM pending_actions WHERE userId = :userId ORDER BY createdAtMillis ASC")
  fun observePendingActions(userId: String): Flow<List<PendingActionEntity>>

  @Query("SELECT * FROM pending_actions WHERE userId = :userId ORDER BY createdAtMillis ASC")
  suspend fun getPendingActions(userId: String): List<PendingActionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPendingAction(action: PendingActionEntity)

  @Query("DELETE FROM pending_actions WHERE actionId = :actionId")
  suspend fun deletePendingAction(actionId: Long)
}

@Database(
  entities = [DraftReportEntity::class, CachedReportEntity::class, PendingActionEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun offlineDao(): OfflineDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "menim_mehellem_offline.db",
              )
              .build()
              .also { instance = it }
        }
  }
}

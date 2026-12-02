package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY lastSearchedAt DESC")
    fun observeAll(): Flow<List<SearchHistoryEntry>>

    @Query("SELECT * FROM search_history WHERE appKey = :appKey LIMIT 1")
    suspend fun getByAppKey(appKey: String): SearchHistoryEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntry)

    @Query("DELETE FROM search_history WHERE packageName = :packageName AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))")
    suspend fun deleteByPackageAndUser(packageName: String, userHandleString: String)

    @Transaction
    suspend fun recordLaunch(
        appKey: String,
        packageName: String,
        activityClassName: String?,
        userHandleString: String,
        timestamp: Long,
    ) {
        val existing = getByAppKey(appKey)
        val updated = if (existing != null) {
            existing.copy(
                activityClassName = activityClassName ?: existing.activityClassName,
                searchCount = existing.searchCount + 1,
                lastSearchedAt = timestamp,
            )
        } else {
            SearchHistoryEntry(
                appKey = appKey,
                packageName = packageName,
                activityClassName = activityClassName,
                userHandleString = userHandleString,
                searchCount = 1,
                lastSearchedAt = timestamp,
            )
        }
        upsert(updated)
    }
}

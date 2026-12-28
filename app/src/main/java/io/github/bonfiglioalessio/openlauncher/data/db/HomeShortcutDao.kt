package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeShortcutDao {
    @Query("SELECT * FROM home_shortcuts ORDER BY position ASC")
    fun observeAll(): Flow<List<HomeShortcut>>

    @Query("SELECT * FROM home_shortcuts ORDER BY position ASC")
    suspend fun getAllOnce(): List<HomeShortcut>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: HomeShortcut)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shortcuts: List<HomeShortcut>)

    @Query(
        "DELETE FROM home_shortcuts WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun delete(packageName: String, shortcutId: String, userHandleString: String)

    @Query(
        "DELETE FROM home_shortcuts WHERE packageName = :packageName " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteByPackageAndUser(packageName: String, userHandleString: String)

    @Query("DELETE FROM home_shortcuts")
    suspend fun deleteAll()

    @Query(
        "UPDATE home_shortcuts SET placement = :placement " +
            "WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun updatePlacement(packageName: String, shortcutId: String, userHandleString: String, placement: String)

    @Query(
        "UPDATE home_shortcuts SET customLabel = :customLabel " +
            "WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun updateCustomLabel(packageName: String, shortcutId: String, userHandleString: String, customLabel: String?)

    @Query(
        "UPDATE home_shortcuts SET customIcon = :customIcon " +
            "WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun updateCustomIcon(packageName: String, shortcutId: String, userHandleString: String, customIcon: String?)

    @Query(
        "UPDATE home_shortcuts SET position = :position " +
            "WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun updatePosition(packageName: String, shortcutId: String, userHandleString: String, position: Int)

    @Query("SELECT MAX(position) FROM home_shortcuts")
    suspend fun maxPosition(): Int?
}

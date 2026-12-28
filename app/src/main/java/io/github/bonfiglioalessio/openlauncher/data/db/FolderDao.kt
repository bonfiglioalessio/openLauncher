package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM home_folders ORDER BY position ASC, id ASC")
    fun observeAllFolders(): Flow<List<HomeFolder>>

    @Query("SELECT * FROM folder_apps ORDER BY folderId ASC, position ASC")
    fun observeAllFolderApps(): Flow<List<FolderApp>>

    @Query("SELECT * FROM home_folders ORDER BY position ASC, id ASC")
    suspend fun getAllFoldersOnce(): List<HomeFolder>

    @Query("SELECT * FROM home_folders WHERE id = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: Long): HomeFolder?

    @Query("SELECT * FROM folder_apps WHERE folderId = :folderId ORDER BY position ASC")
    suspend fun getAppsForFolder(folderId: Long): List<FolderApp>

    @Query("SELECT * FROM folder_apps ORDER BY folderId ASC, position ASC")
    suspend fun getAllFolderAppsOnce(): List<FolderApp>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: HomeFolder): Long

    @Query("UPDATE home_folders SET name = :name WHERE id = :folderId")
    suspend fun updateFolderName(folderId: Long, name: String)

    @Query("UPDATE home_folders SET position = :position WHERE id = :folderId")
    suspend fun updateFolderPosition(folderId: Long, position: Int)

    @Query("UPDATE home_folders SET placement = :placement WHERE id = :folderId")
    suspend fun updateFolderPlacement(folderId: Long, placement: String)

    @Query("UPDATE home_folders SET customIcon = :customIcon WHERE id = :folderId")
    suspend fun updateFolderCustomIcon(folderId: Long, customIcon: String?)

    @Query(
        "UPDATE home_folders SET widgetId = :widgetId, widgetPackageName = :packageName, " +
            "widgetUserSerial = :userSerial, widgetHeight = :widgetHeight WHERE id = :folderId"
    )
    suspend fun updateFolderWidget(
        folderId: Long,
        widgetId: Int?,
        packageName: String?,
        userSerial: Long?,
        widgetHeight: String?,
    )

    @Query("UPDATE home_folders SET widgetHeight = :widgetHeight WHERE id = :folderId")
    suspend fun updateFolderWidgetHeight(folderId: Long, widgetHeight: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderApps(apps: List<FolderApp>)

    @Query(
        "DELETE FROM folder_apps WHERE folderId = :folderId AND packageName = :packageName " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteAppFromFolder(folderId: Long, packageName: String, userHandleString: String)

    @Query(
        "DELETE FROM folder_apps WHERE packageName = :packageName " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteAppsByPackageAndUser(packageName: String, userHandleString: String)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId")
    suspend fun deleteAllAppsInFolder(folderId: Long)

    @Query("DELETE FROM home_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM home_folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM folder_apps")
    suspend fun deleteAllFolderApps()

    @Query("SELECT MAX(position) FROM home_folders")
    suspend fun maxFolderPosition(): Int?

    @Query("SELECT * FROM folder_shortcuts ORDER BY folderId ASC, position ASC")
    fun observeAllFolderShortcuts(): Flow<List<FolderShortcut>>

    @Query("SELECT * FROM folder_shortcuts WHERE folderId = :folderId ORDER BY position ASC")
    suspend fun getShortcutsForFolder(folderId: Long): List<FolderShortcut>

    @Query("SELECT * FROM folder_shortcuts ORDER BY folderId ASC, position ASC")
    suspend fun getAllFolderShortcutsOnce(): List<FolderShortcut>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolderShortcuts(shortcuts: List<FolderShortcut>)

    @Query(
        "DELETE FROM folder_shortcuts WHERE folderId = :folderId AND packageName = :packageName " +
            "AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteShortcutFromFolder(
        folderId: Long,
        packageName: String,
        shortcutId: String,
        userHandleString: String,
    )

    @Query(
        "DELETE FROM folder_shortcuts WHERE packageName = :packageName AND shortcutId = :shortcutId " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteShortcutsByKey(packageName: String, shortcutId: String, userHandleString: String)

    @Query(
        "DELETE FROM folder_shortcuts WHERE packageName = :packageName " +
            "AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))"
    )
    suspend fun deleteShortcutsByPackageAndUser(packageName: String, userHandleString: String)

    @Query("DELETE FROM folder_shortcuts WHERE folderId = :folderId")
    suspend fun deleteAllShortcutsInFolder(folderId: Long)

    @Query("DELETE FROM folder_shortcuts")
    suspend fun deleteAllFolderShortcuts()
}

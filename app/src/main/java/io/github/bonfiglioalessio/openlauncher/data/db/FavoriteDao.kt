package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_apps ORDER BY position ASC")
    fun getAllFavorites(): Flow<List<FavoriteApp>>

    @Query("SELECT * FROM favorite_apps ORDER BY position ASC")
    suspend fun getAllFavoritesOnce(): List<FavoriteApp>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteApp)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(favorite: FavoriteApp)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favorites: List<FavoriteApp>)

    @Query("DELETE FROM favorite_apps")
    suspend fun deleteAll()

    @Query("DELETE FROM favorite_apps WHERE packageName = :packageName AND (userHandleString = :userHandleString OR (:userHandleString = '0' AND userHandleString = ''))")
    suspend fun deleteByPackageAndUser(packageName: String, userHandleString: String)

    @Query("SELECT COUNT(*) FROM favorite_apps")
    suspend fun count(): Int

    @Query("SELECT MAX(position) FROM favorite_apps")
    suspend fun maxFavoritePosition(): Int?

    @Transaction
    suspend fun replaceAll(favorites: List<FavoriteApp>) {
        deleteAll()
        if (favorites.isNotEmpty()) {
            val normalized = favorites.mapIndexed { index, item ->
                item.copy(position = index)
            }
            insertAll(normalized)
        }
    }
}

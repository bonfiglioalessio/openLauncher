package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "favorite_apps")
data class FavoriteApp(
    @PrimaryKey
    val position: Int,
    val packageName: String,
    val activityClassName: String? = null,
    val displayName: String,
    val userHandleString: String = "0",
) {
    val appKey: String get() = "$packageName|$userHandleString"
}

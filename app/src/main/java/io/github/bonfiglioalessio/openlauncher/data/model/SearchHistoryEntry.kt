package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_history")
data class SearchHistoryEntry(
    @PrimaryKey
    val appKey: String,
    val packageName: String,
    val activityClassName: String? = null,
    val userHandleString: String = "0",
    val searchCount: Int = 1,
    val lastSearchedAt: Long,
)

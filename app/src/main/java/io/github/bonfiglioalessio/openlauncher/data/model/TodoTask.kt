package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "todo_tasks")
data class TodoTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val text: String,
    val isDone: Boolean = false,
    val scheduledAt: Long? = null,
    val allDay: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

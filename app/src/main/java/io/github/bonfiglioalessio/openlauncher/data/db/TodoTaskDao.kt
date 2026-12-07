package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoTaskDao {
    @Query(
        """
        SELECT * FROM todo_tasks
        ORDER BY isDone ASC,
                 CASE WHEN scheduledAt IS NULL THEN 1 ELSE 0 END ASC,
                 scheduledAt ASC,
                 createdAt DESC
        """
    )
    fun observeAll(): Flow<List<TodoTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TodoTask): Long

    @Update
    suspend fun update(task: TodoTask)

    @Query("UPDATE todo_tasks SET isDone = :isDone WHERE id = :id")
    suspend fun setDone(id: Long, isDone: Boolean)

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM todo_tasks WHERE isDone = 1")
    suspend fun deleteAllDone()
}

package com.example.taskflow.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDependencyDao {
    @Query("SELECT * FROM task_dependencies")
    fun observeAll(): Flow<List<TaskDependencyEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(dependency: TaskDependencyEntity)

    @Delete
    suspend fun delete(dependency: TaskDependencyEntity)
}

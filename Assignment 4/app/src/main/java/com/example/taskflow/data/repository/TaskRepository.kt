package com.example.taskflow.data.repository

import com.example.taskflow.model.Task
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    suspend fun addTask(task: Task): Int

    suspend fun updateTask(task: Task)

    suspend fun setDone(id: Int, done: Boolean)

    suspend fun deleteTask(id: Int)

    suspend fun addDependency(taskId: Int, dependsOnId: Int)

    suspend fun removeDependency(taskId: Int, dependsOnId: Int)
}

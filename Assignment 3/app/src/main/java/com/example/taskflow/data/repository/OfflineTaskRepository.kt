package com.example.taskflow.data.repository

import com.example.taskflow.data.local.TaskDao
import com.example.taskflow.data.local.TaskDependencyDao
import com.example.taskflow.data.local.TaskDependencyEntity
import com.example.taskflow.data.local.TaskEntity
import com.example.taskflow.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class OfflineTaskRepository(
    private val taskDao: TaskDao,
    private val dependencyDao: TaskDependencyDao
) : TaskRepository {
    override fun observeTasks(): Flow<List<Task>> =
        combine(taskDao.observeAll(), dependencyDao.observeAll()) { tasks, dependencies ->
            val prerequisitesByTask = dependencies.groupBy({ it.taskId }, { it.dependsOnId })
            tasks.map { entity ->
                entity.toTask(prerequisitesByTask[entity.id].orEmpty().toSet())
            }
        }

    override suspend fun addTask(task: Task): Int =
        taskDao.insert(task.toEntity()).toInt()

    override suspend fun updateTask(task: Task) =
        taskDao.update(task.toEntity())

    override suspend fun setDone(id: Int, done: Boolean) =
        taskDao.setDone(id, done)

    override suspend fun deleteTask(id: Int) =
        taskDao.deleteById(id)

    override suspend fun addDependency(taskId: Int, dependsOnId: Int) =
        dependencyDao.insert(TaskDependencyEntity(taskId = taskId, dependsOnId = dependsOnId))

    override suspend fun removeDependency(taskId: Int, dependsOnId: Int) =
        dependencyDao.delete(TaskDependencyEntity(taskId = taskId, dependsOnId = dependsOnId))
}

private fun TaskEntity.toTask(dependsOn: Set<Int>) = Task(
    id = id,
    title = title,
    priority = priority,
    estimateHours = estimateHours,
    assignee = assignee,
    tags = tags,
    done = done,
    dependsOn = dependsOn
)

private fun Task.toEntity() = TaskEntity(
    id = id,
    title = title,
    priority = priority,
    estimateHours = estimateHours,
    assignee = assignee,
    tags = tags,
    done = done
)

package com.example.taskflow.domain

import com.example.taskflow.model.Task
import com.example.taskflow.model.TaskResult
import com.example.taskflow.model.User

object TaskRules {
    fun prerequisitesOf(task: Task, all: List<Task>): List<Task> =
        all.filter { it.id in task.dependsOn }

    fun dependentsOf(task: Task, all: List<Task>): List<Task> =
        all.filter { task.id in it.dependsOn }

    fun blockersOf(task: Task, all: List<Task>): List<Task> =
        prerequisitesOf(task, all).filter { !it.done }

    fun isBlocked(task: Task, all: List<Task>): Boolean =
        !task.done && blockersOf(task, all).isNotEmpty()

    fun canToggle(task: Task, user: User): Boolean = task.assignee == user.name

    fun checkToggle(task: Task, all: List<Task>, user: User): TaskResult {
        if (!canToggle(task, user)) {
            return TaskResult.Failure("Only ${task.assignee} can change this task")
        }
        return if (!task.done) {
            val blockers = blockersOf(task, all)
            if (blockers.isNotEmpty()) {
                TaskResult.Failure("Blocked by: " + blockers.joinToString { it.title })
            } else {
                TaskResult.Success(task.copy(done = true))
            }
        } else {
            val doneDependents = dependentsOf(task, all).filter { it.done }
            if (doneDependents.isNotEmpty()) {
                TaskResult.Failure(
                    "Can't reopen: " + doneDependents.joinToString { it.title } +
                        " depends on it and is already done"
                )
            } else {
                TaskResult.Success(task.copy(done = false))
            }
        }
    }

    fun checkDelete(user: User, task: Task?, id: Int): TaskResult = when {
        !user.canDelete() -> TaskResult.Failure("${user.name} has no permission to delete tasks")
        task == null -> TaskResult.NotFound(id)
        else -> TaskResult.Success(task)
    }

    fun checkAddPrerequisite(task: Task, prerequisite: Task, all: List<Task>): TaskResult = when {
        prerequisite.id == task.id ->
            TaskResult.Failure("A task can't depend on itself")
        prerequisite.id in task.dependsOn ->
            TaskResult.Failure("Already a prerequisite")
        wouldCreateCycle(task.id, prerequisite.id, all) ->
            TaskResult.Failure("Circular: it already depends on \"${task.title}\"")
        task.done && !prerequisite.done ->
            TaskResult.Failure("\"${task.title}\" is done; reopen it first")
        else -> TaskResult.Success(task)
    }

    fun wouldCreateCycle(taskId: Int, prerequisiteId: Int, all: List<Task>): Boolean {
        val byId = all.associateBy { it.id }
        val visited = mutableSetOf<Int>()
        val stack = mutableListOf(prerequisiteId)
        while (stack.isNotEmpty()) {
            val id = stack.removeAt(stack.lastIndex)
            if (id == taskId) return true
            if (visited.add(id)) {
                stack.addAll(byId[id]?.dependsOn.orEmpty())
            }
        }
        return false
    }
}

fun TaskResult.toMessage(successPrefix: String): String = when (this) {
    is TaskResult.Success -> "$successPrefix: ${task.title}"
    is TaskResult.NotFound -> "Task #$id not found"
    is TaskResult.Failure -> reason
}

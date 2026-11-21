package com.example.taskflow.model

enum class Priority(val weight: Int) { LOW(1), MEDIUM(2), HIGH(3) }

data class Task(
    val id: Int,
    val title: String,
    val priority: Priority,
    val estimateHours: Int,
    val assignee: String,
    val tags: Set<String> = emptySet(),
    val done: Boolean = false,
    val dependsOn: Set<Int> = emptySet()
)

sealed class TaskResult {
    data class Success(val task: Task) : TaskResult()
    data class NotFound(val id: Int) : TaskResult()
    data class Failure(val reason: String) : TaskResult()
}

open class User(val name: String) {
    open val role: String = "Member"
    open fun canDelete(): Boolean = false
    override fun toString(): String = "$name ($role)"
}

class Manager(name: String) : User(name) {
    override val role: String = "Manager"
    override fun canDelete(): Boolean = true
}

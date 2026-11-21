package com.example.taskflow.di

import android.content.Context
import com.example.taskflow.data.local.TaskFlowDatabase
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.OfflineTaskRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository

interface AppContainer {
    val taskRepository: TaskRepository
    val sessionRepository: SessionRepository
    val messageRepository: MessageRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val taskRepository: TaskRepository by lazy {
        val database = TaskFlowDatabase.getDatabase(context)
        OfflineTaskRepository(database.taskDao(), database.taskDependencyDao())
    }

    override val sessionRepository: SessionRepository by lazy { SessionRepository() }

    override val messageRepository: MessageRepository by lazy { MessageRepository() }
}

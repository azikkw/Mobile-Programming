package com.example.taskflow.di

import android.content.Context
import com.example.taskflow.data.local.TaskFlowDatabase
import com.example.taskflow.data.remote.TodoApiService
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.NetworkTodoRepository
import com.example.taskflow.data.repository.OfflineTaskRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository
import com.example.taskflow.data.repository.TodoRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

interface AppContainer {
    val taskRepository: TaskRepository
    val sessionRepository: SessionRepository
    val messageRepository: MessageRepository
    val todoRepository: TodoRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val taskRepository: TaskRepository by lazy {
        val database = TaskFlowDatabase.getDatabase(context)
        OfflineTaskRepository(database.taskDao(), database.taskDependencyDao())
    }

    override val sessionRepository: SessionRepository by lazy { SessionRepository() }

    override val messageRepository: MessageRepository by lazy { MessageRepository() }

    private val json = Json { ignoreUnknownKeys = true }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(TodoApiService.BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    private val todoApiService: TodoApiService by lazy {
        retrofit.create(TodoApiService::class.java)
    }

    override val todoRepository: TodoRepository by lazy {
        NetworkTodoRepository(todoApiService)
    }
}

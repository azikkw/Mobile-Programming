package com.example.taskflow.data.repository

import com.example.taskflow.data.remote.TodoApiService
import com.example.taskflow.data.remote.TodoDto

interface TodoRepository {
    suspend fun getTodos(): List<TodoDto>
}

class NetworkTodoRepository(
    private val apiService: TodoApiService
) : TodoRepository {

    override suspend fun getTodos(): List<TodoDto> = apiService.getTodos(userId = USER_ID)

    private companion object {
        const val USER_ID = 1
    }
}

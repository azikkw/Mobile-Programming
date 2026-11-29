package com.example.taskflow.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface TodoApiService {
    @GET("todos")
    suspend fun getTodos(@Query("userId") userId: Int): List<TodoDto>

    companion object {
        const val BASE_URL = "https://jsonplaceholder.typicode.com/"
    }
}

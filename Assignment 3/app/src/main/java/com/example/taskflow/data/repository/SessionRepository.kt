package com.example.taskflow.data.repository

import com.example.taskflow.model.Manager
import com.example.taskflow.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionRepository {
    val users: List<User> = listOf(User("Alice"), Manager("Bob"))

    private val _currentUser = MutableStateFlow(users.first())
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    fun switchUser(user: User) {
        _currentUser.value = user
    }
}

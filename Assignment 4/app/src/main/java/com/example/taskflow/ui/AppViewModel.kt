package com.example.taskflow.ui

import androidx.lifecycle.ViewModel
import com.example.taskflow.data.repository.MessageRepository
import kotlinx.coroutines.flow.SharedFlow

class AppViewModel(messageRepository: MessageRepository) : ViewModel() {
    val messages: SharedFlow<String> = messageRepository.messages
}

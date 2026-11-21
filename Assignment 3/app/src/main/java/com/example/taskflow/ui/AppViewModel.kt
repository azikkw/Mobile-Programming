package com.example.taskflow.ui

import androidx.lifecycle.ViewModel
import com.example.taskflow.data.repository.MessageRepository
import kotlinx.coroutines.flow.SharedFlow

/** App-level ViewModel: exposes feedback messages that are shown in a Snackbar on any screen. */
class AppViewModel(messageRepository: MessageRepository) : ViewModel() {
    val messages: SharedFlow<String> = messageRepository.messages
}

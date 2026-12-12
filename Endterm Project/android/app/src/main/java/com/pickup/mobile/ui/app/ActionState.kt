package com.pickup.mobile.ui.app

/** A user action that sends a request (join, sign out, save): whether it runs, and the message to show once. */
data class ActionState(
    val isRunning: Boolean = false,
    val message: String? = null,
)

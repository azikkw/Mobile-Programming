package com.pickup.mobile.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pickup.mobile.MainActivity
import com.pickup.mobile.R

class AppNotifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    /** Channels must exist before anything is posted; creating an existing channel does nothing. */
    fun createChannels() {
        val channel = NotificationChannel(
            CHANNEL_PUBLISHING,
            context.getString(R.string.channel_publishing_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_publishing_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun showGamePublished(gameId: Long, title: String) {
        post(
            id = PUBLISHED_ID_OFFSET + gameId.toInt(),
            title = "Game published",
            text = "\"$title\" is live. Players can join it now.",
        )
    }

    fun showPublishFailed(draftId: Long, title: String, reason: String) {
        post(
            id = FAILED_ID_OFFSET + draftId.toInt(),
            title = "\"$title\" was not published",
            text = reason,
        )
    }

    fun canPostNotifications(): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && manager.areNotificationsEnabled()
    }

    // The permission is checked in canPostNotifications() right above the call.
    @SuppressLint("MissingPermission")
    private fun post(id: Int, title: String, text: String) {
        if (!canPostNotifications()) {
            return
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_PUBLISHING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(id, notification)
        } catch (e: SecurityException) {
            // The permission was revoked between the check and the call: nothing to show.
        }
    }

    private companion object {
        const val CHANNEL_PUBLISHING = "game_publishing"
        const val PUBLISHED_ID_OFFSET = 1_000_000
        const val FAILED_ID_OFFSET = 2_000_000
    }
}

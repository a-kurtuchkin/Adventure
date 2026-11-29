package com.myapp.adventure.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.myapp.adventure.R

/** Single place that creates/updates the step-counter notification channel. */
object StepCounterNotifications {

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            StepCounterConstants.NOTIFICATION_CHANNEL_ID,
            context.getString(R.string.step_service_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

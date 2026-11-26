package org.openguard.family

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import org.openguard.family.service.SupervisionForegroundService

class OpenGuardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createSupervisionChannel()
    }

    private fun createSupervisionChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            SupervisionForegroundService.CHANNEL_ID,
            "Active Family Rules",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Visible status notification shown whenever supervision rules are active."
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}

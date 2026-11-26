package org.openguard.family.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import org.openguard.family.MainActivity

/**
 * Visible Foreground Service ensuring child supervision is always transparent.
 * Never runs hidden or without a persistent user-inspectable notification.
 */
class SupervisionForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildPersistentNotification()
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, notification, serviceType)
        return START_STICKY
    }

    private fun buildPersistentNotification(): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingTap = PendingIntent.getActivity(
            this,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("OpenGuard Family Active")
            .setContentText("Supervision rules are active. Tap to view your Transparency Audit Log.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingTap)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "openguard_supervision_channel"
        private const val NOTIF_ID = 4101
        const val ACTION_START = "org.openguard.family.START_SUPERVISION"
        const val ACTION_STOP = "org.openguard.family.STOP_SUPERVISION"

        fun start(context: Context) {
            val intent = Intent(context, SupervisionForegroundService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SupervisionForegroundService::class.java))
        }
    }
}

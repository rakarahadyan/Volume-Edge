package com.raka.volumeedge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.os.IBinder
import android.view.WindowManager
import com.raka.volumeedge.data.EdgePreferences
import com.raka.volumeedge.data.EdgeSettings
import com.raka.volumeedge.overlay.EdgeHandleOverlay
import com.raka.volumeedge.overlay.VolumePanelOverlay

class EdgeService : Service() {
    private lateinit var prefs: EdgePreferences
    private lateinit var audioManager: AudioManager
    private lateinit var handleOverlay: EdgeHandleOverlay
    private lateinit var panelOverlay: VolumePanelOverlay

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val windowManager = getSystemService(WindowManager::class.java)
        audioManager = getSystemService(AudioManager::class.java)

        prefs = EdgePreferences(this)
        panelOverlay = VolumePanelOverlay(this, windowManager, audioManager)
        handleOverlay = EdgeHandleOverlay(this, windowManager) {
            openVolumePanel(prefs.load())
        }

        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val settings = prefs.load()
        when (intent?.action) {
            ACTION_OPEN_PANEL -> {
                handleOverlay.show(settings)
                openVolumePanel(settings)
            }
            ACTION_REFRESH_HANDLE -> {
                panelOverlay.close()
                handleOverlay.show(settings)
            }
            else -> {
                panelOverlay.close()
                handleOverlay.show(settings)
            }
        }
        return START_STICKY
    }

    private fun openVolumePanel(settings: EdgeSettings) {
        if (settings.useSystemVolumePanel) {
            panelOverlay.close()
            showSystemVolumePanel()
        } else {
            panelOverlay.open(settings)
        }
    }

    private fun showSystemVolumePanel() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
    }

    override fun onDestroy() {
        panelOverlay.destroy()
        handleOverlay.hide()
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Volume Edge",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_volume_media)
            .setContentTitle("Volume Edge aktif")
            .setContentText("Geser garis tepi untuk mengatur volume")
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    companion object {
        const val ACTION_OPEN_PANEL = "com.raka.volumeedge.ACTION_OPEN_PANEL"
        const val ACTION_REFRESH_HANDLE = "com.raka.volumeedge.ACTION_REFRESH_HANDLE"

        private const val CHANNEL_ID = "edge"
        private const val NOTIFICATION_ID = 1
    }
}

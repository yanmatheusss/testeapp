package com.example.system

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.SmartDeckApplication

/**
 * Keeps the local Web LAN server, 1-min weather updates, 1-hr news sync,
 * and panel loop alive while Smart Deck is running, preventing Android OS
 * background process kills when left open continuously.
 */
class PanelKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        promoteToForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        runCatching {
            val app = application as? SmartDeckApplication
            app?.container?.lanWebServer?.start()
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(this, 1001, openIntent, piFlags)

        val notification: Notification = NotificationCompat.Builder(this, SmartDeckApplication.CHANNEL_KEEPALIVE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Smart Deck Beta 1.5.1 ativo")
            .setContentText("Painel contínuo e servidor Web LAN em operação")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4041

        fun startSafely(context: Context) {
            runCatching {
                val intent = Intent(context, PanelKeepAliveService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}

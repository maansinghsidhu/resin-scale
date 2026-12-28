package com.northfield.resinscale.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.northfield.resinscale.MainActivity
import com.northfield.resinscale.R
import com.northfield.resinscale.ResinScaleApp
import com.northfield.resinscale.domain.model.TimerState

class PotLifeTimerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel(this)
        val app = application as? ResinScaleApp
        val state = app?.timerController?.timerState?.value ?: TimerState()
        val notification = buildNotification(this, state)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val CHANNEL_ID = "resinscale_pot_life_channel"
        const val NOTIFICATION_ID = 6701
        const val ACTION_EXTEND_5M = "com.northfield.resinscale.ACTION_EXTEND_5M"
        const val ACTION_POURED = "com.northfield.resinscale.ACTION_POURED"

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
                nm.createNotificationChannel(channel)
            }
        }

        fun updateNotification(context: Context, state: TimerState) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            ensureChannel(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(NOTIFICATION_ID, buildNotification(context, state))
        }

        fun buildNotification(context: Context, state: TimerState): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val extendIntent = Intent(context, PotLifeActionReceiver::class.java).apply {
                action = ACTION_EXTEND_5M
            }
            val extendPending = PendingIntent.getBroadcast(
                context,
                101,
                extendIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val pouredIntent = Intent(context, PotLifeActionReceiver::class.java).apply {
                action = ACTION_POURED
            }
            val pouredPending = PendingIntent.getBroadcast(
                context,
                102,
                pouredIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val minsLeft = (state.remainingSeconds / 60).coerceAtLeast(0)
            val bodyText = if (state.isCompleted) {
                context.getString(R.string.timer_complete)
            } else {
                context.getString(
                    R.string.notif_body,
                    state.batchName.ifBlank { context.getString(R.string.app_name) },
                    minsLeft,
                )
            }

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_timer)
                .setContentTitle(context.getString(R.string.notif_title))
                .setContentText(bodyText)
                .setContentIntent(openPending)
                .setOngoing(state.isRunning)
                .setOnlyAlertOnce(true)
                .apply {
                    if (state.isRunning && state.targetEpochMs > 0L) {
                        setUsesChronometer(true)
                        setChronometerCountDown(true)
                        setWhen(state.targetEpochMs)
                    }
                }
                .addAction(
                    R.drawable.ic_notification_timer,
                    context.getString(R.string.notif_action_extend),
                    extendPending,
                )
                .addAction(
                    R.drawable.ic_notification_timer,
                    context.getString(R.string.notif_action_poured),
                    pouredPending,
                )
                .build()
        }
    }
}

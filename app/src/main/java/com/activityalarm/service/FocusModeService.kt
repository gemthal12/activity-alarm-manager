package com.activityalarm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.activityalarm.ui.FocusModeActivity

class FocusModeService : Service() {

    companion object {
        const val CHANNEL_ID = "focus_mode_channel"
        const val CHANNEL_NAME = "Focus Mode"
        const val NOTIFICATION_ID = 9999
        const val ACTION_FOCUS_FINISHED = "com.activityalarm.FOCUS_FINISHED"

        private val ALLOWED_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.messaging",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
            "com.google.android.apps.tachyon", // Google Meet / Duo
            "com.android.incallui",
            "com.activityalarm" // Our own app
        )
    }

    private var countDownTimer: CountDownTimer? = null
    private var activityName: String = "Activity"
    private var durationMinutes: Int = 30
    private var endTimeMs: Long = 0L
    private var monitorThread: Thread? = null
    private var isRunning = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activityName = intent?.getStringExtra("ACTIVITY_NAME") ?: "Activity"
        durationMinutes = intent?.getIntExtra("DURATION_MINUTES", 30) ?: 30

        endTimeMs = System.currentTimeMillis() + durationMinutes * 60 * 1000L

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification(durationMinutes))

        startCountdown()
        startAppMonitor()

        return START_STICKY
    }

    private fun startCountdown() {
        val durationMs = durationMinutes * 60 * 1000L

        countDownTimer = object : CountDownTimer(durationMs, 60_000) {
            override fun onTick(millisUntilFinished: Long) {
                val minutesLeft = (millisUntilFinished / 60_000).toInt() + 1
                updateNotification(minutesLeft)
            }

            override fun onFinish() {
                stopFocusMode()
            }
        }.start()
    }

    private fun startAppMonitor() {
        isRunning = true
        monitorThread = Thread {
            while (isRunning) {
                try {
                    Thread.sleep(1000)
                    val foregroundApp = getForegroundApp()
                    if (foregroundApp != null && foregroundApp !in ALLOWED_PACKAGES) {
                        bringBackFocusScreen()
                    }
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        monitorThread?.isDaemon = true
        monitorThread?.start()
    }

    private fun getForegroundApp(): String? {
        val usageStatsManager = getSystemService(USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 2000
        val usageStats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        )
        if (usageStats.isNullOrEmpty()) return null

        return usageStats
            .filter { it.lastTimeUsed > 0 }
            .maxByOrNull { it.lastTimeUsed }
            ?.packageName
    }

    private fun bringBackFocusScreen() {
        val focusIntent = Intent(this, FocusModeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            putExtra("ACTIVITY_NAME", activityName)
            putExtra("DURATION_MINUTES", durationMinutes)
            putExtra("END_TIME_MS", endTimeMs)
        }
        startActivity(focusIntent)
    }

    private fun stopFocusMode() {
        isRunning = false
        monitorThread?.interrupt()
        countDownTimer?.cancel()

        // Notify the FocusModeActivity to finish
        sendBroadcast(Intent(ACTION_FOCUS_FINISHED))

        // Show completion notification
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val completionNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Focus Complete!")
            .setContentText("Great job! You completed: $activityName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIFICATION_ID + 1, completionNotification)

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Focus mode active notification"
            setShowBadge(false)
        }
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification(minutesLeft: Int): Notification {
        val focusIntent = Intent(this, FocusModeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            putExtra("ACTIVITY_NAME", activityName)
            putExtra("DURATION_MINUTES", durationMinutes)
            putExtra("END_TIME_MS", endTimeMs)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, focusIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Focus Mode: $activityName")
            .setContentText("$minutesLeft min remaining - Phone locked")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(minutesLeft: Int) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(minutesLeft))
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        monitorThread?.interrupt()
        countDownTimer?.cancel()
    }
}

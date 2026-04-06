package com.activityalarm.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.activityalarm.MainActivity
import com.activityalarm.service.FocusModeService
import com.activityalarm.ui.FocusModeActivity

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "activity_alarm_channel"
        const val CHANNEL_NAME = "Activity Alarms"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        val activityName = intent.getStringExtra("ACTIVITY_NAME") ?: "Activity"
        val notes = intent.getStringExtra("NOTES") ?: ""
        val durationMinutes = intent.getIntExtra("DURATION_MINUTES", 0)

        createNotificationChannel(context)

        // If focus mode duration is set, start the focus mode
        if (durationMinutes > 0) {
            startFocusMode(context, activityName, durationMinutes)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingTapIntent = PendingIntent.getActivity(
            context,
            alarmId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val focusInfo = if (durationMinutes > 0) " | Focus: ${durationMinutes}min" else ""
        val contentText = if (notes.isNotBlank()) {
            "Time for: $activityName - $notes$focusInfo"
        } else {
            "Time for: $activityName$focusInfo"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Activity Alarm")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setContentIntent(pendingTapIntent)
            .setFullScreenIntent(pendingTapIntent, true)
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(alarmId, notification)
    }

    private fun startFocusMode(context: Context, activityName: String, durationMinutes: Int) {
        // Start the foreground service
        val serviceIntent = Intent(context, FocusModeService::class.java).apply {
            putExtra("ACTIVITY_NAME", activityName)
            putExtra("DURATION_MINUTES", durationMinutes)
        }
        context.startForegroundService(serviceIntent)

        // Launch the focus mode activity
        val activityIntent = Intent(context, FocusModeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("ACTIVITY_NAME", activityName)
            putExtra("DURATION_MINUTES", durationMinutes)
        }
        context.startActivity(activityIntent)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for activity alarms"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

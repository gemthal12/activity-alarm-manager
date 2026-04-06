package com.activityalarm.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.activityalarm.receiver.AlarmReceiver
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarm(alarm: Alarm) {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm)
            return
        }

        val repeatDays = alarm.getRepeatDaysList()

        if (repeatDays.isEmpty()) {
            scheduleOneTimeAlarm(alarm)
        } else {
            for (day in repeatDays) {
                scheduleRepeatingAlarmForDay(alarm, day)
            }
        }
    }

    private fun scheduleOneTimeAlarm(alarm: Alarm) {
        val calendar = getNextAlarmTime(alarm.hour, alarm.minute)
        val pendingIntent = createPendingIntent(alarm, alarm.id * 10)

        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(calendar.timeInMillis, pendingIntent),
            pendingIntent
        )
    }

    private fun scheduleRepeatingAlarmForDay(alarm: Alarm, dayOfWeek: Int) {
        val calendar = getNextAlarmTimeForDay(alarm.hour, alarm.minute, dayOfWeek)
        val requestCode = alarm.id * 10 + dayOfWeek
        val pendingIntent = createPendingIntent(alarm, requestCode)

        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(calendar.timeInMillis, pendingIntent),
            pendingIntent
        )
    }

    fun cancelAlarm(alarm: Alarm) {
        val repeatDays = alarm.getRepeatDaysList()
        if (repeatDays.isEmpty()) {
            val pendingIntent = createPendingIntent(alarm, alarm.id * 10)
            alarmManager.cancel(pendingIntent)
        } else {
            for (day in 0..6) {
                val requestCode = alarm.id * 10 + day
                val pendingIntent = createPendingIntent(alarm, requestCode)
                alarmManager.cancel(pendingIntent)
            }
        }
    }

    fun rescheduleAllAlarms(alarms: List<Alarm>) {
        for (alarm in alarms) {
            if (alarm.isEnabled) {
                scheduleAlarm(alarm)
            }
        }
    }

    private fun createPendingIntent(alarm: Alarm, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("ALARM_ID", alarm.id)
            putExtra("ACTIVITY_NAME", alarm.activityName)
            putExtra("NOTES", alarm.notes)
            putExtra("DURATION_MINUTES", alarm.durationMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getNextAlarmTime(hour: Int, minute: Int): Calendar {
        val now = Calendar.getInstance()
        val alarmTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarmTime.before(now)) {
            alarmTime.add(Calendar.DAY_OF_YEAR, 1)
        }
        return alarmTime
    }

    private fun getNextAlarmTimeForDay(hour: Int, minute: Int, dayOfWeek: Int): Calendar {
        val now = Calendar.getInstance()
        // Convert our day index (0=Sun) to Calendar day (1=Sun)
        val calendarDay = dayOfWeek + 1
        val alarmTime = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, calendarDay)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarmTime.before(now)) {
            alarmTime.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return alarmTime
    }
}

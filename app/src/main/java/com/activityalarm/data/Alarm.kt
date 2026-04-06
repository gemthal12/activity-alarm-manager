package com.activityalarm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val activityName: String,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean = true,
    val repeatDays: String = "", // Comma-separated day indices: "0,1,2,3,4,5,6" (Sun-Sat)
    val notes: String = "",
    val durationMinutes: Int = 0, // Focus mode duration in minutes (0 = no focus mode)
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getFormattedTime(): String {
        val period = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format("%d:%02d %s", displayHour, minute, period)
    }

    fun getRepeatDaysList(): List<Int> {
        return if (repeatDays.isBlank()) emptyList()
        else repeatDays.split(",").map { it.trim().toInt() }
    }

    fun getRepeatDaysDisplay(): String {
        if (repeatDays.isBlank()) return "Once"
        val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val days = getRepeatDaysList()
        if (days.size == 7) return "Every day"
        if (days.sorted() == listOf(1, 2, 3, 4, 5)) return "Weekdays"
        if (days.sorted() == listOf(0, 6)) return "Weekends"
        return days.joinToString(", ") { dayNames[it] }
    }
}

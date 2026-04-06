package com.activityalarm.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.activityalarm.data.Alarm
import com.activityalarm.data.AlarmDatabase
import com.activityalarm.data.AlarmRepository
import com.activityalarm.data.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AlarmRepository
    private val scheduler: AlarmScheduler

    val allAlarms: StateFlow<List<Alarm>>

    private val _showAddDialog = MutableStateFlow(false)
    val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    private val _editingAlarm = MutableStateFlow<Alarm?>(null)
    val editingAlarm: StateFlow<Alarm?> = _editingAlarm.asStateFlow()

    init {
        val database = AlarmDatabase.getDatabase(application)
        val dao = database.alarmDao()
        repository = AlarmRepository(dao)
        scheduler = AlarmScheduler(application)

        allAlarms = repository.allAlarms.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun showAddAlarmDialog() {
        _editingAlarm.value = null
        _showAddDialog.value = true
    }

    fun showEditAlarmDialog(alarm: Alarm) {
        _editingAlarm.value = alarm
        _showAddDialog.value = true
    }

    fun dismissDialog() {
        _showAddDialog.value = false
        _editingAlarm.value = null
    }

    fun saveAlarm(
        activityName: String,
        hour: Int,
        minute: Int,
        repeatDays: List<Int>,
        notes: String,
        durationMinutes: Int = 0
    ) {
        viewModelScope.launch {
            val repeatDaysString = repeatDays.joinToString(",")
            val existingAlarm = _editingAlarm.value

            if (existingAlarm != null) {
                val updatedAlarm = existingAlarm.copy(
                    activityName = activityName,
                    hour = hour,
                    minute = minute,
                    repeatDays = repeatDaysString,
                    notes = notes,
                    durationMinutes = durationMinutes
                )
                repository.updateAlarm(updatedAlarm)
                scheduler.cancelAlarm(existingAlarm)
                scheduler.scheduleAlarm(updatedAlarm)
            } else {
                val newAlarm = Alarm(
                    activityName = activityName,
                    hour = hour,
                    minute = minute,
                    repeatDays = repeatDaysString,
                    notes = notes,
                    durationMinutes = durationMinutes
                )
                val id = repository.insertAlarm(newAlarm).toInt()
                val alarmWithId = newAlarm.copy(id = id)
                scheduler.scheduleAlarm(alarmWithId)
            }
            dismissDialog()
        }
    }

    fun toggleAlarm(alarm: Alarm) {
        viewModelScope.launch {
            val newEnabled = !alarm.isEnabled
            repository.updateAlarmEnabled(alarm.id, newEnabled)
            val updatedAlarm = alarm.copy(isEnabled = newEnabled)
            if (newEnabled) {
                scheduler.scheduleAlarm(updatedAlarm)
            } else {
                scheduler.cancelAlarm(updatedAlarm)
            }
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            scheduler.cancelAlarm(alarm)
            repository.deleteAlarm(alarm)
        }
    }
}

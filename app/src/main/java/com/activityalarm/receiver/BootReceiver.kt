package com.activityalarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.activityalarm.data.AlarmDatabase
import com.activityalarm.data.AlarmRepository
import com.activityalarm.data.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val database = AlarmDatabase.getDatabase(context)
            val repository = AlarmRepository(database.alarmDao())
            val scheduler = AlarmScheduler(context)

            CoroutineScope(Dispatchers.IO).launch {
                val enabledAlarms = repository.getEnabledAlarms()
                scheduler.rescheduleAllAlarms(enabledAlarms)
            }
        }
    }
}

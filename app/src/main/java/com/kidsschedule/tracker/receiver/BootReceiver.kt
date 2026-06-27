package com.kidsschedule.tracker.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kidsschedule.tracker.KidsScheduleApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as KidsScheduleApplication
            val repository = app.repository

            CoroutineScope(Dispatchers.IO).launch {
                val events = repository.getAllEventsWithDetailsSync()
                events.forEach { item ->
                    AlarmScheduler.scheduleAlarmsForEvent(
                        context = context,
                        event = item.event,
                        child = item.child,
                        reminders = item.reminders
                    )
                }
            }
        }
    }
}

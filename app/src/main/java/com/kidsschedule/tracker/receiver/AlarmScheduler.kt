package com.kidsschedule.tracker.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kidsschedule.tracker.data.Child
import com.kidsschedule.tracker.data.Event
import com.kidsschedule.tracker.data.Reminder
import java.time.Instant
import java.time.ZoneId

object AlarmScheduler {

    fun scheduleAlarmsForEvent(
        context: Context,
        event: Event,
        child: Child,
        reminders: List<Reminder>
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Calculate event epoch millisecond
        val eventLocalDate = Instant.ofEpochMilli(event.dateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val eventLocalDateTime = eventLocalDate.atTime(event.timeHour, event.timeMinute)
        val eventEpoch = eventLocalDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val now = System.currentTimeMillis()

        reminders.forEach { reminder ->
            val alarmEpoch = eventEpoch - (reminder.minutesBefore * 60 * 1000)

            // Cancel any pre-existing alarm for this reminder ID first
            cancelAlarm(context, reminder.id)

            // Skip past alarms
            if (alarmEpoch <= now) return@forEach

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("event_id", event.id)
                putExtra("event_title", event.title)
                putExtra("child_name", child.name)
                putExtra("child_color", child.colorHex)
                putExtra("reminder_id", reminder.id)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reminder.id.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmEpoch,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmEpoch,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarmEpoch,
                    pendingIntent
                )
            }
        }
    }

    fun cancelAlarmsForEvent(
        context: Context,
        reminders: List<Reminder>
    ) {
        reminders.forEach { cancelAlarm(context, it.id) }
    }

    private fun cancelAlarm(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

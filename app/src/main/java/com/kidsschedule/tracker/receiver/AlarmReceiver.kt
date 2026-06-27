package com.kidsschedule.tracker.receiver

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.kidsschedule.tracker.MainActivity

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SNOOZE = "com.kidsschedule.tracker.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.kidsschedule.tracker.ACTION_DISMISS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val reminderId = intent.getLongExtra("reminder_id", 0L)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (action == ACTION_DISMISS) {
            notificationManager.cancel(reminderId.toInt())
            Toast.makeText(context, "Alarm dismissed", Toast.LENGTH_SHORT).show()
            return
        }

        if (action == ACTION_SNOOZE) {
            notificationManager.cancel(reminderId.toInt())
            
            // Schedule snooze alarm for 5 minutes from now
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
                // Copy all existing extras
                putExtras(intent.extras ?: Bundle())
                // Clear the action so the snoozed alarm triggers the alarm notification
                setAction(null)
            }
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId.toInt(),
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            val snoozeTime = System.currentTimeMillis() + 5 * 60 * 1000 // 5 minutes snooze
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent)
            }
            
            Toast.makeText(context, "Alarm snoozed for 5 minutes", Toast.LENGTH_SHORT).show()
            return
        }

        // Default behavior: Trigger Alarm Ring & Notification
        val eventId = intent.getLongExtra("event_id", 0L)
        val eventTitle = intent.getStringExtra("event_title") ?: "Upcoming Event"
        val childName = intent.getStringExtra("child_name") ?: "Child"
        val childColorHex = intent.getStringExtra("child_color") ?: "#FF8FA3"

        val channelId = "kids_schedule_reminders_alarm"
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val parsedColor = try {
            Color.parseColor(childColorHex)
        } catch (e: Exception) {
            Color.parseColor("#FF8FA3")
        }

        // Create Channel if API 26+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val channel = NotificationChannel(
                channelId,
                "Event Reminders & Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies you of upcoming children events with continuous alarm ring"
                enableLights(true)
                lightColor = parsedColor
                setSound(alarmSound, audioAttributes)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Action when notification is tapped: open MainActivity and pass eventId to deep link
        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("event_id", eventId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            eventId.toInt(),
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze action button intent
        val snoozeButtonIntent = Intent(context, AlarmReceiver::class.java).apply {
            setAction(ACTION_SNOOZE)
            putExtras(intent.extras ?: Bundle())
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt() + 100000,
            snoozeButtonIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action button intent
        val dismissButtonIntent = Intent(context, AlarmReceiver::class.java).apply {
            setAction(ACTION_DISMISS)
            putExtras(intent.extras ?: Bundle())
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt() + 200000,
            dismissButtonIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Title: "Aanya: Annual Day rehearsal"
        val titleText = "$childName: $eventTitle"
        val bodyText = "Reminder for $childName's activity"

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setColor(parsedColor)
            .setSound(alarmSound)
            .addAction(android.R.drawable.ic_lock_idle_alarm, "Snooze", snoozePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
            .build()

        // Set insistent flag so it keeps ringing until dismissed or snoozed
        notification.flags = notification.flags or Notification.FLAG_INSISTENT

        notificationManager.notify(reminderId.toInt(), notification)
    }
}

package com.kidsschedule.tracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = Child::class,
            parentColumns = ["id"],
            childColumns = ["childId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["childId"])]
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String? = null,
    val childId: Long,
    val dateMillis: Long, // Midnight local time of the event date in Epoch Milliseconds
    val timeHour: Int,    // 0-23
    val timeMinute: Int,  // 0-59
    val location: String? = null,
    val category: String, // e.g. "School event", "Exam", "Fees", "PTA meeting", etc.
    val recurrenceRule: String = "NONE" // NONE, DAILY, WEEKLY, MONTHLY
)

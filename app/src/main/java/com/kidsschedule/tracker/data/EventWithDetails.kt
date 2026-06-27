package com.kidsschedule.tracker.data

import androidx.room.Embedded
import androidx.room.Relation

data class EventWithDetails(
    @Embedded val event: Event,
    @Relation(
        parentColumn = "childId",
        entityColumn = "id"
    )
    val child: Child,
    @Relation(
        parentColumn = "id",
        entityColumn = "eventId"
    )
    val reminders: List<Reminder>
)

package com.kidsschedule.tracker.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    // --- Child Operations ---
    @Query("SELECT * FROM children ORDER BY name ASC")
    fun getAllChildren(): Flow<List<Child>>

    @Query("SELECT * FROM children WHERE id = :id LIMIT 1")
    suspend fun getChildById(id: Long): Child?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChild(child: Child): Long

    @Update
    suspend fun updateChild(child: Child)

    @Delete
    suspend fun deleteChild(child: Child)

    // --- Event Operations ---
    @Transaction
    @Query("SELECT * FROM events ORDER BY dateMillis ASC, timeHour ASC, timeMinute ASC")
    fun getAllEventsWithDetails(): Flow<List<EventWithDetails>>

    @Transaction
    @Query("SELECT * FROM events ORDER BY dateMillis ASC, timeHour ASC, timeMinute ASC")
    suspend fun getAllEventsWithDetailsSync(): List<EventWithDetails>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    fun getEventWithDetailsById(id: Long): Flow<EventWithDetails?>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getEventWithDetailsByIdSync(id: Long): EventWithDetails?

    @Transaction
    @Query("SELECT * FROM events WHERE childId = :childId ORDER BY dateMillis ASC, timeHour ASC, timeMinute ASC")
    fun getEventsWithDetailsForChild(childId: Long): Flow<List<EventWithDetails>>

    @Transaction
    @Query("SELECT * FROM events WHERE childId = :childId ORDER BY dateMillis ASC, timeHour ASC, timeMinute ASC")
    suspend fun getEventsWithDetailsForChildSync(childId: Long): List<EventWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event): Long

    @Update
    suspend fun updateEvent(event: Event)

    @Delete
    suspend fun deleteEvent(event: Event)

    @Transaction
    suspend fun insertEventWithReminders(event: Event, reminders: List<Reminder>): Long {
        val eventId = insertEvent(event)
        val remindersWithId = reminders.map { it.copy(eventId = eventId) }
        insertReminders(remindersWithId)
        return eventId
    }

    @Transaction
    suspend fun updateEventWithReminders(event: Event, reminders: List<Reminder>) {
        updateEvent(event)
        deleteRemindersForEvent(event.id)
        val remindersWithId = reminders.map { it.copy(eventId = event.id) }
        insertReminders(remindersWithId)
    }

    // --- Reminder Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: Reminder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<Reminder>)

    @Query("DELETE FROM reminders WHERE eventId = :eventId")
    suspend fun deleteRemindersForEvent(eventId: Long)

    @Query("SELECT * FROM reminders WHERE eventId = :eventId")
    suspend fun getRemindersForEventSync(eventId: Long): List<Reminder>
}

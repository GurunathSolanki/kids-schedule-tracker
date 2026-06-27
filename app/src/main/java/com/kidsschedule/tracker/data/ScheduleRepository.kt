package com.kidsschedule.tracker.data

import kotlinx.coroutines.flow.Flow

class ScheduleRepository(private val scheduleDao: ScheduleDao) {
    // Child Operations
    val allChildren: Flow<List<Child>> = scheduleDao.getAllChildren()
    suspend fun getChildById(id: Long): Child? = scheduleDao.getChildById(id)
    suspend fun insertChild(child: Child): Long = scheduleDao.insertChild(child)
    suspend fun updateChild(child: Child) = scheduleDao.updateChild(child)
    suspend fun deleteChild(child: Child) = scheduleDao.deleteChild(child)

    // Event Operations
    val allEventsWithDetails: Flow<List<EventWithDetails>> = scheduleDao.getAllEventsWithDetails()
    suspend fun getAllEventsWithDetailsSync(): List<EventWithDetails> = scheduleDao.getAllEventsWithDetailsSync()
    fun getEventWithDetailsById(id: Long): Flow<EventWithDetails?> = scheduleDao.getEventWithDetailsById(id)
    suspend fun getEventWithDetailsByIdSync(id: Long): EventWithDetails? = scheduleDao.getEventWithDetailsByIdSync(id)
    fun getEventsWithDetailsForChild(childId: Long): Flow<List<EventWithDetails>> = scheduleDao.getEventsWithDetailsForChild(childId)
    suspend fun getEventsWithDetailsForChildSync(childId: Long): List<EventWithDetails> = scheduleDao.getEventsWithDetailsForChildSync(childId)

    suspend fun insertEvent(event: Event, reminders: List<Reminder>): Long {
        return scheduleDao.insertEventWithReminders(event, reminders)
    }

    suspend fun updateEvent(event: Event, reminders: List<Reminder>) {
        scheduleDao.updateEventWithReminders(event, reminders)
    }

    suspend fun deleteEvent(event: Event) {
        scheduleDao.deleteEvent(event)
    }

    suspend fun getRemindersForEventSync(eventId: Long): List<Reminder> {
        return scheduleDao.getRemindersForEventSync(eventId)
    }
}

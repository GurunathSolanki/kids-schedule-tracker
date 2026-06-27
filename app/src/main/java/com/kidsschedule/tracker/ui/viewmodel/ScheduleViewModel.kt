package com.kidsschedule.tracker.ui.viewmodel

import android.app.Application
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.kidsschedule.tracker.KidsScheduleApplication
import com.kidsschedule.tracker.data.*
import com.kidsschedule.tracker.widget.ScheduleWidget
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ScheduleViewModel(
    application: Application,
    private val repository: ScheduleRepository
) : AndroidViewModel(application) {

    init {
        viewModelScope.launch {
            try {
                val childrenList = repository.allChildren.first()
                if (childrenList.isEmpty()) {
                    val file = java.io.File(getApplication<Application>().filesDir, "auto_backup.json")
                    if (file.exists()) {
                        val ins = java.io.FileInputStream(file)
                        importData(
                            inputStream = ins,
                            onSuccess = {
                                viewModelScope.launch {
                                    try {
                                        val widget = ScheduleWidget()
                                        val manager = GlanceAppWidgetManager(getApplication())
                                        manager.getGlanceIds(ScheduleWidget::class.java).forEach { id ->
                                            widget.update(getApplication(), id)
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            },
                            onError = { e -> e.printStackTrace() }
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun triggerAutoBackup() {
        viewModelScope.launch {
            try {
                // Empty DB Upload Guard: Do not overwrite the auto-backup with empty data
                if (children.value.isEmpty()) {
                    return@launch
                }
                val file = java.io.File(getApplication<Application>().filesDir, "auto_backup.json")
                val out = java.io.FileOutputStream(file)
                exportData(
                    outputStream = out,
                    onSuccess = { /* No-op auto backup success */ },
                    onError = { e -> e.printStackTrace() }
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Filter by Child ID (null means show all)
    private val _selectedChildFilterId = MutableStateFlow<Long?>(null)
    val selectedChildFilterId: StateFlow<Long?> = _selectedChildFilterId.asStateFlow()

    // Selected day in calendar
    private val _selectedCalendarDate = MutableStateFlow<LocalDate>(LocalDate.now())
    val selectedCalendarDate: StateFlow<LocalDate> = _selectedCalendarDate.asStateFlow()

    // Raw flows from Repository
    val children: StateFlow<List<Child>> = repository.allChildren
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allEvents: StateFlow<List<EventWithDetails>> = repository.allEventsWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered events for Home screen
    val homeEvents: StateFlow<List<EventWithDetails>> = combine(
        allEvents,
        selectedChildFilterId
    ) { events, filterId ->
        if (filterId == null) {
            events
        } else {
            events.filter { it.event.childId == filterId }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected day's events for Calendar detail
    val selectedDayEvents: StateFlow<List<EventWithDetails>> = combine(
        allEvents,
        selectedCalendarDate
    ) { events, date ->
        events.filter {
            val eventDate = Instant.ofEpochMilli(it.event.dateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            eventDate == date
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Set filter
    fun setChildFilter(childId: Long?) {
        _selectedChildFilterId.value = childId
    }

    // Set calendar date
    fun setSelectedCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
    }

    // CRUD Event
    fun saveEvent(
        id: Long = 0,
        title: String,
        description: String?,
        childId: Long,
        dateMillis: Long,
        timeHour: Int,
        timeMinute: Int,
        location: String?,
        category: String,
        recurrenceRule: String = "NONE",
        reminders: List<Reminder>,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val event = Event(
                id = id,
                title = title,
                description = description,
                childId = childId,
                dateMillis = dateMillis,
                timeHour = timeHour,
                timeMinute = timeMinute,
                location = location,
                category = category,
                recurrenceRule = recurrenceRule
            )
            val eventId = if (id == 0L) {
                repository.insertEvent(event, reminders)
            } else {
                repository.updateEvent(event, reminders)
                id
            }

            // Fetch children details and new reminders to schedule alarms
            val child = repository.getChildById(childId)
            val insertedReminders = repository.getRemindersForEventSync(eventId)
            if (child != null) {
                val updatedEvent = event.copy(id = eventId)
                com.kidsschedule.tracker.receiver.AlarmScheduler.scheduleAlarmsForEvent(
                    getApplication(),
                    updatedEvent,
                    child,
                    insertedReminders
                )
            }
            try {
                val widget = ScheduleWidget()
                val manager = GlanceAppWidgetManager(getApplication())
                manager.getGlanceIds(ScheduleWidget::class.java).forEach { id ->
                    widget.update(getApplication(), id)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            triggerAutoBackup()
            onComplete()
        }
    }

    fun deleteEvent(event: Event, onComplete: () -> Unit) {
        viewModelScope.launch {
            // Fetch reminders and cancel alarms before deletion
            val reminders = repository.getRemindersForEventSync(event.id)
            com.kidsschedule.tracker.receiver.AlarmScheduler.cancelAlarmsForEvent(
                getApplication(),
                reminders
            )
            repository.deleteEvent(event)
            try {
                val widget = ScheduleWidget()
                val manager = GlanceAppWidgetManager(getApplication())
                manager.getGlanceIds(ScheduleWidget::class.java).forEach { id ->
                    widget.update(getApplication(), id)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            triggerAutoBackup()
            onComplete()
        }
    }

    // CRUD Child
    fun saveChild(child: Child, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            if (child.id == 0L) {
                repository.insertChild(child)
            } else {
                repository.updateChild(child)
            }
            triggerAutoBackup()
            onComplete()
        }
    }

    fun deleteChild(child: Child, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            // Cancel all alarms for this child's events before deleting
            val childEvents = repository.getEventsWithDetailsForChildSync(child.id)
            childEvents.forEach { eventWithDetails ->
                val reminders = repository.getRemindersForEventSync(eventWithDetails.event.id)
                com.kidsschedule.tracker.receiver.AlarmScheduler.cancelAlarmsForEvent(
                    getApplication(),
                    reminders
                )
            }
            repository.deleteChild(child)
            try {
                val widget = ScheduleWidget()
                val manager = GlanceAppWidgetManager(getApplication())
                manager.getGlanceIds(ScheduleWidget::class.java).forEach { id ->
                    widget.update(getApplication(), id)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            triggerAutoBackup()
            onComplete()
        }
    }

    // Backup & Restore structure helper
    data class BackupData(
        val children: List<Child>,
        val events: List<Event>,
        val reminders: List<Reminder>
    )

    fun exportData(outputStream: OutputStream, onSuccess: () -> Unit, onError: (Exception) -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Fetch data
                    val childrenList = children.value
                    val eventsWithDetailsList = repository.getAllEventsWithDetailsSync()
                    val eventsList = eventsWithDetailsList.map { it.event }
                    val remindersList = eventsWithDetailsList.flatMap { it.reminders }

                    val backup = BackupData(childrenList, eventsList, remindersList)
                    val gson = GsonBuilder().setPrettyPrinting().create()
                    val jsonString = gson.toJson(backup)

                    outputStream.use { out ->
                        out.write(jsonString.toByteArray())
                    }
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    fun importData(inputStream: InputStream, onSuccess: () -> Unit, onError: (Exception) -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val jsonString = inputStream.use { stream ->
                        stream.bufferedReader().readText()
                    }
                    val backup = Gson().fromJson(jsonString, BackupData::class.java)

                    val db = (getApplication() as KidsScheduleApplication).database
                    db.clearAllTables()

                    // Insert Children
                    backup.children.forEach { repository.insertChild(it) }
                    // Insert Events & Reminders
                    backup.events.forEach { event ->
                        val eventReminders = backup.reminders.filter { it.eventId == event.id }
                        repository.insertEvent(event, eventReminders)
                    }
                }

                try {
                    val widget = ScheduleWidget()
                    val manager = GlanceAppWidgetManager(getApplication())
                    manager.getGlanceIds(ScheduleWidget::class.java).forEach { id ->
                        widget.update(getApplication(), id)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                onSuccess()
            } catch (e: Exception) {
                onError(e)
            }
        }
    }
}

// ViewModelFactory for manual injection
class ScheduleViewModelFactory(
    private val application: Application,
    private val repository: ScheduleRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScheduleViewModel::class.java)) {
            return ScheduleViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

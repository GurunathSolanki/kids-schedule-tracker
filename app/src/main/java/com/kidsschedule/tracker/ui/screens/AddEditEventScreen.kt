package com.kidsschedule.tracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kidsschedule.tracker.data.Child
import com.kidsschedule.tracker.data.Reminder
import com.kidsschedule.tracker.ui.theme.*
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModel
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    navController: NavController,
    viewModel: ScheduleViewModel,
    eventId: Long // 0 for new event
) {
    val children by viewModel.children.collectAsState()
    val allEvents by viewModel.allEvents.collectAsState()

    // Form states
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedChildId by remember { mutableStateOf<Long?>(null) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedTime by remember { mutableStateOf(LocalTime.now()) }
    var selectedCategory by remember { mutableStateOf("School event") }
    val reminders = remember { mutableStateListOf<Int>(0) }

    var isEditMode by remember { mutableStateOf(false) }

    // Custom Category dialog state
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryText by remember { mutableStateOf("") }

    // Dialog trigger states
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showReminderDatePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var tempReminderDate by remember { mutableStateOf(LocalDate.now()) }

    // Pre-populate data if in edit mode
    LaunchedEffect(eventId, allEvents, children) {
        if (eventId != 0L) {
            val item = allEvents.find { it.event.id == eventId }
            if (item != null) {
                isEditMode = true
                title = item.event.title
                description = item.event.description ?: ""
                selectedChildId = item.event.childId
                selectedDate = Instant.ofEpochMilli(item.event.dateMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                selectedTime = LocalTime.of(item.event.timeHour, item.event.timeMinute)
                selectedCategory = item.event.category
                reminders.clear()
                reminders.addAll(item.reminders.map { it.minutesBefore })
            }
        } else if (selectedChildId == null && children.isNotEmpty()) {
            selectedChildId = children.first().id
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Event" else "New Event",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(
                            onClick = {
                                val item = allEvents.find { it.event.id == eventId }
                                if (item != null) {
                                    viewModel.deleteEvent(item.event) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        ) {
                            Text("🗑️", fontSize = 16.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Cream)
            )
        },
        containerColor = Cream
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Title Input
            Text("Title", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 7.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Annual Day rehearsal", color = Color(0xFFB8AFA6)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Paper)
                    .border(1.dp, Color.Transparent),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Child Selector
            Text("Who's it for?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                children.forEach { child ->
                    val isSelected = child.id == selectedChildId
                    val childColors = getChildColors(child.colorHex)
                    val cardBg = if (isSelected) childColors.bg else Paper
                    val cardBorder = if (isSelected) childColors.primary else Color.Transparent

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(2.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable { selectedChildId = child.id }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Avatar Initial
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(childColors.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = child.avatarInitial,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            text = child.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date & Time Picker trigger
            Text("Date & Time", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 7.dp))
            val dateString = remember(selectedDate, selectedTime) {
                val dayStr = selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                val monthStr = selectedDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                val ampm = if (selectedTime.hour >= 12) "PM" else "AM"
                val hour = when {
                    selectedTime.hour == 0 -> 12
                    selectedTime.hour > 12 -> selectedTime.hour - 12
                    else -> selectedTime.hour
                }
                val minute = String.format("%02d", selectedTime.minute)
                "$dayStr, ${selectedDate.dayOfMonth} $monthStr · $hour:$minute $ampm"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Paper)
                    .clickable { showDatePicker = true }
                    .padding(12.dp, 14.dp)
            ) {
                Text(text = dateString, fontSize = 13.5.sp, color = Ink)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Categories Row
            Text("Category", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val defaultCats = listOf("School event", "Exam", "Fees")
                defaultCats.forEach { cat ->
                    val isActive = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isActive) Ink else Paper)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else InkSoft
                        )
                    }
                }
                // Custom category pill
                val isCustomActive = selectedCategory !in defaultCats
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isCustomActive) Ink else Paper)
                        .clickable {
                            showCustomCategoryDialog = true
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (isCustomActive) selectedCategory else "+ Custom",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCustomActive) Color.White else InkSoft
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Reminders List
            Text("Reminders", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 7.dp))
            reminders.forEachIndexed { index, minutes ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Paper)
                        .padding(10.dp, 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔔", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            text = getReminderLabel(minutes, selectedDate, selectedTime),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )
                    }
                    Text(
                        text = "✕",
                        modifier = Modifier
                            .clickable { reminders.removeAt(index) }
                            .padding(4.dp),
                        color = Color(0xFFDD8888),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Add Reminder Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(2.dp, Color(0xFFD9CFC2)), RoundedCornerShape(14.dp))
                    .clickable {
                        tempReminderDate = selectedDate
                        showReminderDatePicker = true
                    }
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+ Add another reminder",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkSoft
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedChildId != null) {
                        val epochMillis = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val reminderList = reminders.map { mins ->
                            Reminder(eventId = eventId, minutesBefore = mins)
                        }
                        viewModel.saveEvent(
                            id = eventId,
                            title = title,
                            description = description,
                            childId = selectedChildId!!,
                            dateMillis = epochMillis,
                            timeHour = selectedTime.hour,
                            timeMinute = selectedTime.minute,
                            location = if (description.isNotBlank()) description else null,
                            category = selectedCategory,
                            reminders = reminderList
                        ) {
                            navController.popBackStack()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SunDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (isEditMode) "Save Changes" else "Save Event",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }
        }
    }

    // --- Custom Category Entry Dialog ---
    if (showCustomCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCategoryDialog = false },
            title = { Text("Custom Category", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customCategoryText,
                    onValueChange = { customCategoryText = it },
                    placeholder = { Text("e.g. Field Trip") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (customCategoryText.isNotBlank()) {
                            selectedCategory = customCategoryText.trim()
                        }
                        showCustomCategoryDialog = false
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    // --- Date Picker Dialog ---
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = Instant.ofEpochMilli(it)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    showDatePicker = false
                    showTimePicker = true // chain into time picker automatically for convenience!
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // --- Time Picker Dialog ---
    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    // --- Reminder Date Picker Dialog ---
    if (showReminderDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = tempReminderDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showReminderDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        tempReminderDate = Instant.ofEpochMilli(it)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    showReminderDatePicker = false
                    showReminderTimePicker = true
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // --- Reminder Time Picker Dialog ---
    if (showReminderTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showReminderTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val tempReminderTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    val reminderDateTime = tempReminderDate.atTime(tempReminderTime)
                    val eventDateTime = selectedDate.atTime(selectedTime)
                    val duration = Duration.between(reminderDateTime, eventDateTime)
                    val minutesBefore = duration.toMinutes().toInt()
                    if (minutesBefore !in reminders) {
                        reminders.add(minutesBefore)
                    }
                    showReminderTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimePicker = false }) { Text("Cancel") }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

private fun getReminderLabel(minutes: Int, eventDate: LocalDate, eventTime: LocalTime): String {
    if (minutes == 0) return "At time of event"
    val eventDateTime = eventDate.atTime(eventTime)
    val reminderDateTime = eventDateTime.minusMinutes(minutes.toLong())
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault())
    return "Remind on: " + reminderDateTime.format(formatter)
}

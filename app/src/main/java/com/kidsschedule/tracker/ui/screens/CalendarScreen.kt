package com.kidsschedule.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.kidsschedule.tracker.data.EventWithDetails
import com.kidsschedule.tracker.ui.theme.*
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.*

@Composable
fun CalendarScreen(
    navController: NavController,
    viewModel: ScheduleViewModel
) {
    val events by viewModel.allEvents.collectAsState()
    val selectedDate by viewModel.selectedCalendarDate.collectAsState()
    val dayEvents by viewModel.selectedDayEvents.collectAsState()

    var currentYearMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    val days = remember(currentYearMonth) { getDaysInMonth(currentYearMonth) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        // Title
        Text(
            text = "Calendar",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        )

        // Calendar Grid Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Paper)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            // Month navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Prev Month
                IconButton(
                    onClick = { currentYearMonth = currentYearMonth.minusMonths(1) },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Cream)
                ) {
                    Text("‹", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                }

                // Month Label
                Text(
                    text = "${currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentYearMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 17.sp,
                    color = Ink
                )

                // Next Month
                IconButton(
                    onClick = { currentYearMonth = currentYearMonth.plusMonths(1) },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Cream)
                ) {
                    Text("›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                }
            }

            // Weekdays Header
            Row(modifier = Modifier.fillMaxWidth()) {
                val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkSoft
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Days Grid
            val chunkedDays = days.chunked(7)
            chunkedDays.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        CalendarDayCell(
                            date = date,
                            currentMonth = currentYearMonth,
                            selectedDate = selectedDate,
                            dayEvents = events.filter {
                                Instant.ofEpochMilli(it.event.dateMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate() == date
                            },
                            onClick = {
                                if (date != null) {
                                    viewModel.setSelectedCalendarDate(date)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Selected Day Detail List Label
        val formattedDetailLabel = remember(selectedDate) {
            val dayOfWeek = selectedDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            val month = selectedDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            "$dayOfWeek, ${selectedDate.dayOfMonth} $month"
        }

        Text(
            text = formattedDetailLabel,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 14.sp,
            color = Ink,
            modifier = Modifier.padding(start = 18.dp, top = 20.dp, bottom = 8.dp)
        )

        // Day's Events List
        if (dayEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No events scheduled for this day 💤",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                items(dayEvents, key = { it.event.id }) { item ->
                    EventCard(
                        item = item,
                        onClick = {
                            navController.navigate("add_edit_event?eventId=${item.event.id}")
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    date: LocalDate?,
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    dayEvents: List<EventWithDetails>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (date == null) {
        Spacer(modifier = modifier)
        return
    }

    val isSelected = date == selectedDate
    val isToday = date == LocalDate.now()
    val isMuted = YearMonth.from(date) != currentMonth

    // Dots representing children events
    val eventDots = remember(dayEvents) {
        dayEvents.map { it.child.colorHex }.distinct()
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .background(
                when {
                    isSelected -> SunYellow
                    else -> Color.Transparent
                }
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            fontSize = 12.sp,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> Color.White
                isToday && !isSelected -> SunDark
                isMuted -> Color(0xFFD9CFC2)
                else -> Ink
            }
        )

        // Dots row
        Row(
            modifier = Modifier
                .height(5.dp)
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            eventDots.take(3).forEach { hex ->
                val childColors = getChildColors(hex)
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) Color.White else childColors.primary)
                )
            }
        }
    }
}

// Generate calendar cells (including padding for previous and next months to form a grid of 35 or 42 days)
private fun getDaysInMonth(yearMonth: YearMonth): List<LocalDate> {
    val firstDayOfMonth = yearMonth.atDay(1)
    // 0 = Sunday, 1 = Monday ... 6 = Saturday. In Java Time, 1 = Monday, 7 = Sunday
    val dayOfWeekOfFirst = firstDayOfMonth.dayOfWeek.value % 7 // adjust to make 0 = Sunday
    val daysInMonth = yearMonth.lengthOfMonth()

    val list = mutableListOf<LocalDate>()

    // Padding for previous month
    val prevMonth = yearMonth.minusMonths(1)
    val prevMonthLength = prevMonth.lengthOfMonth()
    for (i in dayOfWeekOfFirst - 1 downTo 0) {
        list.add(prevMonth.atDay(prevMonthLength - i))
    }

    // Current month days
    for (i in 1..daysInMonth) {
        list.add(yearMonth.atDay(i))
    }

    // Padding for next month to complete 6-week grid (42 days)
    val totalGrid = 42
    val remaining = totalGrid - list.size
    val nextMonth = yearMonth.plusMonths(1)
    for (i in 1..remaining) {
        list.add(nextMonth.atDay(i))
    }

    return list
}

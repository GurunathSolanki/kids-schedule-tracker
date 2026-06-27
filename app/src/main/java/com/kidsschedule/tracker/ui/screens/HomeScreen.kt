package com.kidsschedule.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kidsschedule.tracker.data.Child
import com.kidsschedule.tracker.data.EventWithDetails
import com.kidsschedule.tracker.ui.theme.*
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: ScheduleViewModel
) {
    val events by viewModel.homeEvents.collectAsState()
    val children by viewModel.children.collectAsState()
    val selectedFilterId by viewModel.selectedChildFilterId.collectAsState()

    val groupedEvents = remember(events) { groupEvents(events) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        // Topbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Hi there 👋",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ink
                )
                Text(
                    text = "Here's what's coming up",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft
                )
            }
            // Settings Gear Button
            IconButton(
                onClick = { navController.navigate("settings") },
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Paper)
            ) {
                Text("⚙️", fontSize = 16.sp)
            }
        }

        // Child Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // "All" chip
            FilterChip(
                selected = selectedFilterId == null,
                onClick = { viewModel.setChildFilter(null) },
                label = "All",
                color = Ink,
                textColor = Color.White,
                unselectedBg = Paper,
                unselectedTextColor = InkSoft
            )

            // Child chips
            children.forEach { child ->
                val childColors = getChildColors(child.colorHex)
                FilterChip(
                    selected = selectedFilterId == child.id,
                    onClick = { viewModel.setChildFilter(child.id) },
                    label = child.name,
                    color = childColors.primary,
                    textColor = childColors.dark,
                    unselectedBg = childColors.bg,
                    unselectedTextColor = childColors.dark,
                    showDot = true
                )
            }
        }

        // Events List or Empty State
        if (groupedEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "🎈",
                        fontSize = 48.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = "All caught up! 🎉",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No upcoming events. Take a break!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                groupedEvents.forEach { (sectionTitle, sectionEvents) ->
                    item {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 2.dp)
                        )
                    }
                    items(sectionEvents, key = { it.event.id }) { item ->
                        EventCard(
                            item = item,
                            onClick = {
                                navController.navigate("add_edit_event?eventId=${item.event.id}")
                            }
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp)) // padding for bottom bar and FAB
                }
            }
        }
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    color: Color,
    textColor: Color,
    unselectedBg: Color,
    unselectedTextColor: Color,
    showDot: Boolean = false
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        color = if (selected) color else unselectedBg,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(textColor)
                        .padding(end = 6.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) (if (color == Ink) Color.White else textColor) else unselectedTextColor
            )
        }
    }
}

@Composable
fun EventCard(
    item: EventWithDetails,
    onClick: () -> Unit
) {
    val childColors = getChildColors(item.child.colorHex)

    // Format Time (e.g. 9:30 AM)
    val timeString = remember(item.event.timeHour, item.event.timeMinute) {
        val ampm = if (item.event.timeHour >= 12) "PM" else "AM"
        val hour = when {
            item.event.timeHour == 0 -> 12
            item.event.timeHour > 12 -> item.event.timeHour - 12
            else -> item.event.timeHour
        }
        val minute = String.format("%02d", item.event.timeMinute)
        "$hour:$minute $ampm"
    }

    val dateLabel = remember(item.event.dateMillis) {
        val date = Instant.ofEpochMilli(item.event.dateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val today = LocalDate.now()
        when (date) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Paper),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawLeftBorder(color = childColors.primary, width = 5.dp)
                .padding(13.dp, 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Time Pill
            val timeParts = timeString.split(" ")
            Column(
                modifier = Modifier.width(52.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeParts[0],
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 14.sp,
                    color = Ink
                )
                if (timeParts.size > 1) {
                    Text(
                        text = timeParts[1],
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSoft
                    )
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            // Body
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.event.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Ink
                )
                if (!item.event.location.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📍 ${item.event.location}",
                        fontSize = 11.5.sp,
                        color = InkSoft
                    )
                } else if (!item.event.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.event.description,
                        fontSize = 11.5.sp,
                        color = InkSoft,
                        maxLines = 1
                    )
                }

                // Child Tag & Date Label Row
                Row(
                    modifier = Modifier.padding(top = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(childColors.bg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.child.name,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = childColors.dark
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "📅 $dateLabel",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSoft
                    )
                }

                // Reminders summary
                if (item.reminders.isNotEmpty()) {
                    val count = item.reminders.size
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔔 $count reminder${if (count > 1) "s" else ""}",
                            fontSize = 10.5.sp,
                            color = InkSoft
                        )
                    }
                }
            }
        }
    }
}

// Custom modifier extension to draw a solid left border
fun Modifier.drawLeftBorder(color: Color, width: androidx.compose.ui.unit.Dp): Modifier = this.drawWithContent {
    drawContent()
    drawRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
        size = androidx.compose.ui.geometry.Size(width.toPx(), size.height)
    )
}

// Group events into Today, Tomorrow, This Week, Later
private fun groupEvents(events: List<EventWithDetails>): Map<String, List<EventWithDetails>> {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)
    val endOfWeek = today.plusDays(7)

    val groups = LinkedHashMap<String, MutableList<EventWithDetails>>()
    groups["Today"] = mutableListOf()
    groups["Tomorrow"] = mutableListOf()
    groups["This Week"] = mutableListOf()
    groups["Later"] = mutableListOf()

    events.forEach { item ->
        val eventDate = Instant.ofEpochMilli(item.event.dateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

        when {
            eventDate == today -> groups["Today"]?.add(item)
            eventDate == tomorrow -> groups["Tomorrow"]?.add(item)
            eventDate.isAfter(tomorrow) && !eventDate.isAfter(endOfWeek) -> groups["This Week"]?.add(item)
            eventDate.isAfter(endOfWeek) -> groups["Later"]?.add(item)
        }
    }

    return groups.filter { it.value.isNotEmpty() }
}

package com.kidsschedule.tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kidsschedule.tracker.KidsScheduleApplication
import com.kidsschedule.tracker.MainActivity
import com.kidsschedule.tracker.data.EventWithDetails
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

class ScheduleWidget : GlanceAppWidget() {

    companion object {
        // Size breakpoints for responsive layout
        private val SMALL_BOX = DpSize(110.dp, 50.dp)
        private val MEDIUM_BOX = DpSize(220.dp, 100.dp)
        private val LARGE_BOX = DpSize(220.dp, 180.dp)
    }

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as KidsScheduleApplication
        val repository = app.repository

        // Fetch events list
        val allEvents = repository.allEventsWithDetails.first()
        val nowMillis = System.currentTimeMillis()

        // Filter for upcoming events (keep events for up to 10 mins after their start)
        val upcomingEvents = allEvents.filter {
            val eventDate = Instant.ofEpochMilli(it.event.dateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val eventDateTime = eventDate.atTime(it.event.timeHour, it.event.timeMinute)
            val eventEpoch = eventDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            eventEpoch >= nowMillis - (10 * 60 * 1000)
        }.take(10) // Fetch up to 10 — we'll limit per size in the composable

        provideContent {
            WidgetContent(upcomingEvents)
        }
    }

    @Composable
    private fun WidgetContent(events: List<EventWithDetails>) {
        val size = LocalSize.current

        // Determine how many events to display based on widget size
        // Determine how many events to display based on widget size
        val maxEvents = when {
            size.height >= 180.dp -> 5
            size.height >= 120.dp -> 3
            size.height >= 70.dp -> 2
            else -> 1
        }
        val isSmall = maxEvents == 1

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFFFFF9F0)))
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            // Widget Title Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = if (isSmall) "Next up" else "Upcoming Events",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ColorProvider(Color(0xFF3D3733))
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (events.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear! 🎈",
                        style = TextStyle(fontSize = 11.sp, color = ColorProvider(Color(0xFF7A726B)))
                    )
                }
            } else {
                val displayEvents = events.take(maxEvents)
                displayEvents.forEachIndexed { index, item ->
                    WidgetItem(item, isSmall)
                    if (index < displayEvents.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun WidgetItem(item: EventWithDetails, isSmall: Boolean) {
        val childColor = getWidgetChildColor(item.child.colorHex)

        // Day label text
        val dayLabel = remember(item.event.dateMillis) {
            val date = Instant.ofEpochMilli(item.event.dateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val today = LocalDate.now()
            when (date) {
                today -> "Today"
                today.plusDays(1) -> "Tomorrow"
                else -> date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
            }
        }

        val ampm = if (item.event.timeHour >= 12) "PM" else "AM"
        val hour = when {
            item.event.timeHour == 0 -> 12
            item.event.timeHour > 12 -> item.event.timeHour - 12
            else -> item.event.timeHour
        }
        val timeStr = "$hour:${String.format("%02d", item.event.timeMinute)}\n$ampm"

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(36.dp)
                .background(ColorProvider(Color.White))
                .padding(end = 8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            // Left color sidebar
            Box(
                modifier = GlanceModifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(ColorProvider(childColor))
            ) {}

            Spacer(modifier = GlanceModifier.width(6.dp))

            // Time Column
            Text(
                text = timeStr,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = ColorProvider(Color(0xFF3D3733))
                ),
                modifier = GlanceModifier.width(44.dp)
            )

            Spacer(modifier = GlanceModifier.width(6.dp))

            // Title and Metadata
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = item.event.title,
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = ColorProvider(Color(0xFF3D3733))
                    ),
                    maxLines = 1
                )
                if (!isSmall) {
                    Text(
                        text = "${item.child.name} · $dayLabel",
                        style = TextStyle(
                            fontSize = 9.sp,
                            color = ColorProvider(Color(0xFF7A726B))
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    private fun getWidgetChildColor(colorHex: String): Color {
        return try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (e: Exception) {
            Color(0xFFFF8FA3)
        }
    }
}

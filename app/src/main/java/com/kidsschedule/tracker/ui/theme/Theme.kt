package com.kidsschedule.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = SunDark,
    onPrimary = Paper,
    secondary = SonTeal,
    onSecondary = Paper,
    background = Cream,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink
)

@Composable
fun KidsScheduleTrackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}

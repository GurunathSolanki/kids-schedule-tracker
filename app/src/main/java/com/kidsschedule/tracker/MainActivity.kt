package com.kidsschedule.tracker

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kidsschedule.tracker.ui.screens.AddEditEventScreen
import com.kidsschedule.tracker.ui.screens.CalendarScreen
import com.kidsschedule.tracker.ui.screens.HomeScreen
import com.kidsschedule.tracker.ui.screens.SettingsScreen
import com.kidsschedule.tracker.ui.theme.Cream
import com.kidsschedule.tracker.ui.theme.DividerLine
import com.kidsschedule.tracker.ui.theme.Ink
import com.kidsschedule.tracker.ui.theme.InkSoft
import com.kidsschedule.tracker.ui.theme.KidsScheduleTrackerTheme
import com.kidsschedule.tracker.ui.theme.Paper
import com.kidsschedule.tracker.ui.theme.SunDark
import com.kidsschedule.tracker.ui.theme.SunYellow
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModel
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KidsScheduleTrackerTheme {
                val context = LocalContext.current
                val app = context.applicationContext as KidsScheduleApplication
                val factory = ScheduleViewModelFactory(app, app.repository)
                val viewModel: ScheduleViewModel = viewModel(factory = factory)
                MainAppScaffold(viewModel)
            }
        }
    }
}


@Composable
fun MainAppScaffold(viewModel: ScheduleViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBars = currentRoute in listOf("home", "calendar", "settings")

    Scaffold(
        bottomBar = {
            if (showBars) {
                AppBottomNavigation(navController = navController, currentRoute = currentRoute)
            }
        },
        floatingActionButton = {
            if (showBars && currentRoute != "settings") {
                FloatingActionButton(
                    onClick = { navController.navigate("add_edit_event?eventId=0") },
                    containerColor = SunYellow,
                    shape = RoundedCornerShape(50),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text("+", fontSize = 26.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        containerColor = Cream
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(bottom = if (showBars) 68.dp else 0.dp) // bottom nav bar offset
        ) {
            composable("home") {
                HomeScreen(navController = navController, viewModel = viewModel)
            }
            composable("calendar") {
                CalendarScreen(navController = navController, viewModel = viewModel)
            }
            composable("settings") {
                SettingsScreen(navController = navController, viewModel = viewModel)
            }
            composable(
                route = "add_edit_event?eventId={eventId}",
                arguments = listOf(
                    navArgument("eventId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getLong("eventId") ?: 0L
                AddEditEventScreen(
                    navController = navController,
                    viewModel = viewModel,
                    eventId = eventId
                )
            }
        }
    }
}

@Composable
fun AppBottomNavigation(
    navController: NavHostController,
    currentRoute: String?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        color = Paper,
        border = BorderStroke(0.5.dp, DividerLine)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = "🏠",
                label = "Home",
                selected = currentRoute == "home",
                onClick = {
                    navController.navigate("home") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
            BottomNavItem(
                icon = "📅",
                label = "Calendar",
                selected = currentRoute == "calendar",
                onClick = {
                    navController.navigate("calendar") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
            BottomNavItem(
                icon = "⚙️",
                label = "Settings",
                selected = currentRoute == "settings",
                onClick = {
                    navController.navigate("settings") {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) SunYellow else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 16.sp, color = if (selected) Color.White else InkSoft)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Ink else InkSoft
        )
    }
}

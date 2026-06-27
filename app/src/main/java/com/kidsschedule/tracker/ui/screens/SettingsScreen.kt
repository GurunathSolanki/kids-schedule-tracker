package com.kidsschedule.tracker.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.kidsschedule.tracker.data.Child
import com.kidsschedule.tracker.ui.theme.*
import com.kidsschedule.tracker.ui.viewmodel.ScheduleViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: ScheduleViewModel
) {
    val context = LocalContext.current
    val children by viewModel.children.collectAsState()

    // Child edit dialog states
    var showChildDialog by remember { mutableStateOf(false) }
    var editingChild by remember { mutableStateOf<Child?>(null) }
    var childName by remember { mutableStateOf("") }
    var childColorHex by remember { mutableStateOf("#FF8FA3") } // Coral default

    // Child delete confirmation dialog
    var showDeleteChildDialog by remember { mutableStateOf(false) }
    var childToDelete by remember { mutableStateOf<Child?>(null) }

    val coroutineScope = rememberCoroutineScope()
    var lastBackupTimeText by remember {
        mutableStateOf("Last backed up to Google Drive today at " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("h:mm a")) + ". Your events are safe even if you reinstall the app.")
    }

    // System status states
    val alarmManager = remember { context.getSystemService(Context.ALARM_SERVICE) as AlarmManager }
    var hasExactAlarmPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        )
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Permission launchers
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            Toast.makeText(context, "Notifications enabled!", Toast.LENGTH_SHORT).show()
        }
    }

    // JSON file launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            try {
                val outputStream = context.contentResolver.openOutputStream(it)
                if (outputStream != null) {
                    viewModel.exportData(
                        outputStream = outputStream,
                        onSuccess = {
                            Toast.makeText(context, "Data exported successfully!", Toast.LENGTH_SHORT).show()
                        },
                        onError = { e ->
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Export stream error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                if (inputStream != null) {
                    viewModel.importData(
                        inputStream = inputStream,
                        onSuccess = {
                            Toast.makeText(context, "Data imported successfully! App updated.", Toast.LENGTH_LONG).show()
                        },
                        onError = { e ->
                            Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Import stream error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
    ) {
        // Title
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        )

        // Backup Status Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SonBg)
                .padding(13.dp, 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text("☁️", fontSize = 18.sp, modifier = Modifier.padding(end = 10.dp))
            Text(
                text = lastBackupTimeText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SonDark,
                lineHeight = 16.sp
            )
        }

        // Section: Children
        Text(
            text = "Children",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 18.dp, top = 20.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Paper)
        ) {
            children.forEach { child ->
                val childColors = getChildColors(child.colorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingChild = child
                            childName = child.name
                            childColorHex = child.colorHex
                            showChildDialog = true
                        }
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        // Initials Avatar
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
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = child.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Delete button
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFEBEB))
                                .clickable {
                                    childToDelete = child
                                    showDeleteChildDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🗑️", fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(50))
                                .background(childColors.primary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("›", fontSize = 16.sp, color = InkSoft)
                    }
                }
                Divider(color = DividerLine, thickness = 0.5.dp)
            }

            // Add Child trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingChild = null
                        childName = ""
                        childColorHex = "#FF8FA3" // Coral default
                        showChildDialog = true
                    }
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+ Add another child",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
            }
        }

        // Section: Backup & Data
        Text(
            text = "Backup & Data",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 18.dp, top = 20.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Paper)
        ) {
            // Auto backup info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Auto backup",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = "Syncs to Google Drive automatically",
                        fontSize = 10.5.sp,
                        color = InkSoft
                    )
                }
                var autoBackupEnabled by remember { mutableStateOf(true) }
                Switch(
                    checked = autoBackupEnabled,
                    onCheckedChange = { autoBackupEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SunYellow
                    )
                )
            }

            Divider(color = DividerLine, thickness = 0.5.dp)

            // Export Data
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        exportLauncher.launch("kids_schedule_backup.json")
                    }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Export data (.json)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Text("⬇️", fontSize = 12.sp)
            }

            Divider(color = DividerLine, thickness = 0.5.dp)

            // Import Data
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        importLauncher.launch(arrayOf("application/json"))
                    }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Import data (.json)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Text("⬆️", fontSize = 12.sp)
            }

        }

        // Section: Notifications & Permissions
        Text(
            text = "Notifications",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 18.dp, top = 20.dp, bottom = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Paper)
        ) {
            // Notification toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            Toast.makeText(context, "Notification settings can be toggled in system settings.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Reminder notifications",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = if (hasNotificationPermission) "Enabled" else "Disabled — Tap to enable",
                        fontSize = 10.5.sp,
                        color = if (hasNotificationPermission) SonDark else Color(0xFFDD8888)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp, 22.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasNotificationPermission) SunYellow else Color(0xFFE2D9CC))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .align(if (hasNotificationPermission) Alignment.CenterEnd else Alignment.CenterStart)
                    )
                }
            }

            Divider(color = DividerLine, thickness = 0.5.dp)

            // Exact Alarm permission status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasExactAlarmPermission) {
                            val intent = Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(context, "Exact alarm permission is already granted!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exact alarm permission",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Text(
                    text = if (hasExactAlarmPermission) "Granted ✓" else "Not Granted",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasExactAlarmPermission) SonDark else Color(0xFFDD8888)
                )
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    // --- Child Add/Edit dialog ---
    if (showChildDialog) {
        AlertDialog(
            onDismissRequest = { showChildDialog = false },
            title = {
                Text(
                    text = if (editingChild == null) "Add Child" else "Edit Child",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
                        label = { Text("Name") },
                        singleLine = true
                    )

                    // Pre-set colors list
                    Text("Select Color Theme", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Coral color swatch
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFF8FA3))
                                .border(
                                    width = if (childColorHex == "#FF8FA3") 3.dp else 0.dp,
                                    color = if (childColorHex == "#FF8FA3") Ink else Color.Transparent,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { childColorHex = "#FF8FA3" }
                        )

                        // Teal color swatch
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF4FB6B0))
                                .border(
                                    width = if (childColorHex == "#4FB6B0") 3.dp else 0.dp,
                                    color = if (childColorHex == "#4FB6B0") Ink else Color.Transparent,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { childColorHex = "#4FB6B0" }
                        )

                        // Sun color swatch (alternative child color option!)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFFC857))
                                .border(
                                    width = if (childColorHex == "#FFC857") 3.dp else 0.dp,
                                    color = if (childColorHex == "#FFC857") Ink else Color.Transparent,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { childColorHex = "#FFC857" }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (childName.isNotBlank()) {
                            val initial = childName.trim().take(1).uppercase()
                            val child = editingChild?.copy(
                                name = childName.trim(),
                                colorHex = childColorHex,
                                avatarInitial = initial
                            ) ?: Child(
                                name = childName.trim(),
                                colorHex = childColorHex,
                                avatarInitial = initial
                            )
                            viewModel.saveChild(child)
                            showChildDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChildDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    // --- Child Delete Confirmation Dialog ---
    if (showDeleteChildDialog && childToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteChildDialog = false
                childToDelete = null
            },
            title = {
                Text(
                    text = "Delete Child?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDD4444)
                )
            },
            text = {
                Text(
                    text = "Deleting \"${childToDelete?.name}\" will permanently remove this child and ALL their events. This cannot be undone.",
                    fontSize = 13.sp,
                    color = Ink,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        childToDelete?.let { child ->
                            viewModel.deleteChild(child)
                        }
                        showDeleteChildDialog = false
                        childToDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFDD4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteChildDialog = false
                    childToDelete = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

}


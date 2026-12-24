package com.bharath.homeforge.ui.screens

import androidx.compose.runtime.LaunchedEffect
import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Delete
import com.bharath.homeforge.data.HealthConnectManager
import com.bharath.homeforge.data.ThemeMode
import com.bharath.homeforge.domain.Goal
import com.bharath.homeforge.domain.Level
import com.bharath.homeforge.domain.LevelProgress
import com.bharath.homeforge.domain.LoadCalculator
import com.bharath.homeforge.domain.Rig
import com.bharath.homeforge.domain.Rotation
import com.bharath.homeforge.ui.SettingsViewModel
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ScreenHeader
import com.bharath.homeforge.ui.theme.Segmented
import com.bharath.homeforge.ui.theme.TagPill
import com.bharath.homeforge.widget.NextWorkoutWidget
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onOpenCredits: () -> Unit, vm: SettingsViewModel = viewModel()) {
    val equipment by vm.equipment.collectAsStateWithLifecycle()
    val rotation by vm.rotation.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val levelStatus by vm.levelStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.refreshBodyWeight() }

    var canNotify by remember { mutableStateOf(!needsNotificationPermission(context)) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canNotify = granted
        if (granted) vm.setRemindersEnabled(true) else vm.onNotificationPermissionDenied()
    }
    val checkInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canNotify = granted
        if (granted) vm.setWeeklyCheckIn(true) else vm.onNotificationPermissionDenied()
    }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingImport = uri
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace your data?", fontWeight = FontWeight.Bold) },
            text = { Text("Importing will replace your existing workouts, body measurements, and equipment settings with the backup file.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.importBackup(uri)
                    pendingImport = null
                }) { Text("Import & Replace", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } },
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { vm.refresh() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = "Settings",
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        item {
            Plate(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(Icons.Filled.Contrast, "Display")
                    Segmented(ThemeMode.entries.map { it to it.label }, userPrefs.themeMode, vm::setThemeMode)
                    Text("Dim the screen in a workout after", style = MaterialTheme.typography.bodyMedium)
                    Segmented(
                        listOf(10 to "10 s", 30 to "30 s", 60 to "1 min", 0 to "Never"),
                        userPrefs.dimAfterSeconds,
                        vm::setDimAfter,
                    )
                    Text(
                        "Saves battery while you lift. Touch the screen to brighten it; it also brightens when a rest ends. If nothing happens for 10 minutes, or the workout is paused, the screen can turn off.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Equipment & Plates
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(Icons.Filled.FitnessCenter, "Your plates")
                    Text(
                        text = "Enter how many of each plate you own in total.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (equipment.plates.isEmpty()) {
                        Text(
                            "No plates registered yet. Add your plate inventory below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    equipment.plates.forEach { plate ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TagPill(
                                    text = "${formatKg(plate.weightKg)} kg",
                                    color = MaterialTheme.colorScheme.primary,
                                )

                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${plate.count} plates total",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )

                                IconButton(
                                    onClick = { vm.changePlateCount(plate.weightKg, -1) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease count", modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { vm.changePlateCount(plate.weightKg, 1) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase count", modifier = Modifier.size(18.dp))
                                }

                                IconButton(
                                    onClick = { vm.removePlate(plate.weightKg) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove plate", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Add Plate Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = vm.newPlateText,
                            onValueChange = vm::onNewPlateChange,
                            label = { Text("Plate size (kg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
                        )
                        Button(
                            onClick = vm::addPlate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                            Text("Add")
                        }
                    }

                    if (vm.equipmentMessage != null) {
                        Text(vm.equipmentMessage.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Achievable Loads Summary
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.Tune, "Weights you can build")
                    Rig.entries.forEach { rig ->
                        val weights = remember(equipment, rig) { LoadCalculator.achievableWeights(equipment, rig) }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rig.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${weights.size} weights, from ${formatKg(weights.first())} kg to ${formatKg(weights.last())} kg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Training Level & Progression
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.FitnessCenter, "Level")
                    Text(levelText(levelStatus), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(levelStatus.level.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Text("Your level", style = MaterialTheme.typography.labelLarge)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Level.entries.forEach { option ->
                            val isSelected = option == userPrefs.level
                            FilterChip(
                                selected = isSelected,
                                onClick = { vm.setLevel(option) },
                                label = { Text(option.label) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Move up automatically", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${LevelProgress.INTERMEDIATE_AT} workouts to Intermediate, ${LevelProgress.ADVANCED_AT} to Advanced",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = userPrefs.autoLevel,
                            onCheckedChange = vm::setAutoLevel,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("No equipment", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Use bodyweight exercises only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.noEquipment,
                            onCheckedChange = vm::setNoEquipment,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("I have a pull-up bar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Adds hangs and pull-ups to your plan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.pullUpBar,
                            onCheckedChange = vm::setPullUpBar,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }

        // Training Goal & Timers
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.Flag, "Goal")
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Goal.entries.forEach { goal ->
                            val isSelected = goal == userPrefs.goal
                            FilterChip(
                                selected = isSelected,
                                onClick = { vm.setGoal(goal) },
                                label = { Text(goal.label) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }
                    Text(userPrefs.goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Rest timer", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Starts when you tick a set", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.restTimerEnabled,
                            onCheckedChange = vm::setRestTimerEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Voice cues", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Speaks countdowns and what comes next", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.voiceCues,
                            onCheckedChange = vm::setVoiceCues,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }

        // 4-Week Exercise Variation Cycle
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.Autorenew, "Variety")
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Change exercises every ${Rotation.WEEKS_PER_BLOCK} weeks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Keeps training fresh and works each muscle in new ways", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = rotation.enabled,
                            onCheckedChange = vm::setRotationEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                    if (rotation.enabled) {
                        TagPill(
                            text = "Block ${rotation.block() + 1}, week ${rotation.week()} of ${Rotation.WEEKS_PER_BLOCK}",
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        OutlinedButton(onClick = vm::restartRotation, shape = RoundedCornerShape(10.dp)) {
                            Text("Restart from today")
                        }
                    }
                }
            }
        }

        if (NextWorkoutWidget.canPin(context)) {
            item {
                Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle(Icons.Filled.Widgets, "Home screen widget")
                        Text(
                            "Shows your next workout and streak, with a button that starts it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = { NextWorkoutWidget.pin(context) }, shape = RoundedCornerShape(10.dp)) { Text("Add widget") }
                    }
                }
            }
        }

        // Reminders
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.Notifications, "Reminders")
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Remind me to train", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("On your training days, unless you already trained", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.remindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable && needsNotificationPermission(context)) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setRemindersEnabled(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                    if (userPrefs.remindersEnabled) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute -> vm.setReminderTime(hour, minute) },
                                    userPrefs.reminderHour,
                                    userPrefs.reminderMinute,
                                    true,
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                            Text("Time: %02d:%02d".format(userPrefs.reminderHour, userPrefs.reminderMinute))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Weekly check-in reminder", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Sunday at 19:00: how your week went", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPrefs.weeklyCheckIn && canNotify,
                            onCheckedChange = { enable ->
                                if (enable && !canNotify) {
                                    checkInLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setWeeklyCheckIn(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                    if (vm.reminderMessage != null) {
                        Text(vm.reminderMessage.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Body Weight & Calorie Estimate
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.MonitorWeight, "Body weight")
                    Text(
                        "Used to calculate estimated calorie burn for workouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vm.bodyWeightText,
                            onValueChange = vm::onBodyWeightChange,
                            label = { Text("Weight (kg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
                        )
                        Button(
                            onClick = vm::saveBodyWeight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Health Connect Integration
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.MonitorHeart, "Health Connect")
                    when {
                        vm.sdkStatus == HealthConnectClient.SDK_UNAVAILABLE ->
                            Text("Health Connect is not supported on this device.", style = MaterialTheme.typography.bodySmall)

                        vm.sdkStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                            Text("Install or update Health Connect to sync workouts.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { openHealthConnectInStore(context) }, shape = RoundedCornerShape(10.dp)) {
                                Text("Open Google Play Store")
                            }
                        }

                        !vm.granted -> {
                            Text("Sync finished sessions and calorie burn to your central health dashboard.", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { permissionLauncher.launch(vm.permissions) }, shape = RoundedCornerShape(10.dp)) {
                                Text("Grant Permission")
                            }
                        }

                        else -> {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Sync New Workouts", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Switch(
                                    checked = vm.syncEnabled,
                                    onCheckedChange = vm::updateSyncEnabled,
                                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = MaterialTheme.colorScheme.primary),
                                )
                            }
                            OutlinedButton(onClick = vm::syncPast, shape = RoundedCornerShape(10.dp)) {
                                Text("Sync Past Workouts")
                            }
                        }
                    }
                    if (vm.info != null) Text(vm.info.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // Data Backup & Export
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.CloudUpload, "Backup")
                    Text(
                        "Your data is only on this phone. Export a file now and then to keep a copy. Progress photos aren't included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("homeforge-backup-${LocalDate.now()}.json") },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                            Text("Import")
                        }
                    }
                    if (vm.backupMessage != null) {
                        Text(vm.backupMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // About & Credits
        item {
            Plate(Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(Icons.Filled.PhotoLibrary, "About")
                    Text(
                        "Exercise demonstration photos are sourced from the wger.de database under Creative Commons licenses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onOpenCredits, shape = RoundedCornerShape(10.dp)) {
                        Text("Picture credits")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun openHealthConnectInStore(context: Context) {
    val uri = Uri.parse(
        "market://details?id=${HealthConnectManager.PROVIDER_PACKAGE}&url=healthconnect%3A%2F%2Fonboarding",
    )
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setPackage("com.android.vending")
                data = uri
                putExtra("overlay", true)
                putExtra("callerId", context.packageName)
            },
        )
    }
}

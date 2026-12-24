package com.bharath.homeforge.ui.screens

import androidx.compose.ui.platform.LocalContext
import com.bharath.homeforge.data.HealthSync
import com.bharath.homeforge.domain.Adaptation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bharath.homeforge.data.Measurement
import com.bharath.homeforge.data.UserPrefs
import com.bharath.homeforge.data.epochDayOf
import com.bharath.homeforge.domain.DayStatus
import com.bharath.homeforge.domain.Goal
import com.bharath.homeforge.domain.MeasurementType
import com.bharath.homeforge.domain.PlanHelper
import com.bharath.homeforge.domain.Routine
import com.bharath.homeforge.domain.ScheduleResult
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.domain.WeightPace
import com.bharath.homeforge.domain.WeightPoint
import com.bharath.homeforge.domain.WeightSummary
import com.bharath.homeforge.domain.WeightTrend
import com.bharath.homeforge.domain.WorkoutShaper
import com.bharath.homeforge.ui.LogViewModel
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.parseDecimal
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ReadoutTextStyle
import com.bharath.homeforge.ui.theme.ScreenHeader
import com.bharath.homeforge.ui.theme.Segmented
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map

/** Home: this week at a glance, one workout to start, and your weight goal. */
@Composable
fun TodayScreen(onOpenExercise: (String) -> Unit, onOpenCalendar: () -> Unit, onOpenCheckIn: () -> Unit, vm: LogViewModel) {
    val prefs by vm.userPrefs.collectAsStateWithLifecycle()
    val schedule by vm.schedule.collectAsStateWithLifecycle()
    val levelStatus by vm.levelStatus.collectAsStateWithLifecycle()
    val warnings by vm.warnings.collectAsStateWithLifecycle()
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val equipment by vm.equipment.collectAsStateWithLifecycle()
    val swaps by vm.swaps.collectAsStateWithLifecycle()
    val rotation by vm.rotation.collectAsStateWithLifecycle()
    val customWorkouts by vm.customWorkouts.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()

    val past by vm.past.collectAsStateWithLifecycle()

    val program = prefs.program
    // Back to the planned day once a workout moves the plan on.
    var chosenTab by rememberSaveable(program, schedule.nextDayIndex) { mutableStateOf<Int?>(null) }
    val tab = chosenTab ?: schedule.nextDayIndex
    // Your own workouts come after the plan's days and the core day.
    val custom = customWorkouts.getOrNull(tab - program.dayNames.size - 1)
    val active = activeDay(program, tab)
    var minutes by rememberSaveable { mutableStateOf<Int?>(null) }
    val full = remember(active, custom, levelStatus.level, prefs, equipment, swaps, rotation) {
        val routine = custom?.let { vm.customRoutine(it, levelStatus.level) }
            ?: vm.routineFor(active.split, active.dayIndex, levelStatus.level)
        WorkoutShaper.shape(routine, null, prefs.circuit)
    }
    val fullMinutes = WorkoutShaper.estimatedMinutes(full, prefs.circuit)
    val shorter = WorkoutShaper.SHORT_MINUTES.filter { it < fullMinutes }
    val limit = minutes?.takeIf { it in shorter }
    val routine = remember(full, limit, past) {
        val shaped = WorkoutShaper.shape(full, limit, prefs.circuit)
        shaped.copy(
            items = shaped.items.map { Adaptation.adapt(it, equipment, past[it.exercise.name].orEmpty(), levelStatus.level.startFactor) },
        )
    }
    val doneDays = remember(sessions) {
        sessions.filter { it.splitName != Split.CORE_DAY.name }.map { epochDayOf(it.startedAt) }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
            ScreenHeader(title = date, subtitle = scheduleHeadline(program, schedule, prefs.startEpochDay)) {
                IconButton(onClick = onOpenCalendar) { Icon(Icons.Filled.CalendarMonth, contentDescription = "Calendar") }
            }
        }
        item { WeekStrip(schedule, doneDays) }
        if (LocalDate.now().dayOfWeek in listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY)) item { CheckInCard(onOpenCheckIn) }
        item { DayChips(program, tab, schedule.nextDayIndex, { chosenTab = it }, extra = customWorkouts.map { it.name }) }
        vm.message?.let { message -> item { Text(message, style = MaterialTheme.typography.bodyMedium) } }
        item {
            SessionCard(
                name = custom?.name ?: active.split.dayNames[active.dayIndex],
                focus = PlanHelper.focusText(routine.items.map { it.exercise.movement }),
                routine = routine,
                kcal = vm.kcalFor(
                    routine.items.flatMap { item -> List(item.sets) { item.exercise.name } },
                    WorkoutShaper.estimatedMinutes(routine, prefs.circuit).toDouble(),
                ),
                circuit = prefs.circuit,
                onCircuitChange = vm::setCircuit,
                shorter = shorter,
                minutes = limit,
                onMinutesChange = { minutes = it },
                onStart = {
                    minutes = null
                    if (custom != null) vm.startCustom(custom, limit) else vm.start(active.split, active.dayIndex, limit)
                },
                onOpenExercise = onOpenExercise,
            )
        }
        if (warnings.isNotEmpty()) item { WarningsCard(warnings) }
        item { WeightCard(prefs, measurements, vm::addWeight, vm::setWeightTarget, vm::clearWeightTarget) }
    }
}

/** Monday to Sunday: filled when done, outlined when planned. */
@Composable
private fun WeekStrip(schedule: ScheduleResult, doneDays: Set<Long>) {
    val today = LocalDate.now()
    val monday = today.minusDays(today.dayOfWeek.value - 1L)
    val byDay = schedule.entries.associateBy { it.epochDay }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0L..6L).forEach { offset ->
            val date = monday.plusDays(offset)
            val status = byDay[date.toEpochDay()]?.status
            val isToday = date == today
            // Includes your own workouts, which aren't part of the plan's schedule.
            val done = date.toEpochDay() in doneDays
            val planned = status == DayStatus.TODAY || status == DayStatus.PLANNED
            val state = when {
                done -> "workout done"
                planned -> "workout planned"
                status == DayStatus.MISSED -> "missed"
                else -> "rest day"
            }
            Column(
                Modifier.clearAndSetSemantics {
                    contentDescription = "${date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())}, $state"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    date.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    Modifier
                        .size(38.dp)
                        .background(if (done) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                        .border(
                            2.dp,
                            when {
                                done || (planned && isToday) -> MaterialTheme.colorScheme.primary
                                planned -> MaterialTheme.colorScheme.outline
                                else -> Color.Transparent
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            "${date.dayOfMonth}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isToday || planned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    name: String,
    focus: String,
    routine: Routine,
    kcal: Int?,
    circuit: Boolean,
    onCircuitChange: (Boolean) -> Unit,
    shorter: List<Int>,
    minutes: Int?,
    onMinutesChange: (Int?) -> Unit,
    onStart: () -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    Plate(Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${routine.items.size} exercises, about ${WorkoutShaper.estimatedMinutes(routine, circuit)} min" +
                            if (kcal != null && kcal > 0) ", $kcal kcal" else "",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(focus, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = onStart,
                        enabled = routine.items.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) { Text("Start workout", style = MaterialTheme.typography.titleMedium) }
                }
            }
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (shorter.isNotEmpty()) {
                    Text("Time you have", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Segmented(
                        listOf<Pair<Int?, String>>(null to "Full") + shorter.sortedDescending().map { it to "$it min" },
                        minutes,
                        onMinutesChange,
                    )
                    if (minutes != null) {
                        Text(
                            "Keeps the main exercises, with fewer sets and shorter rests.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 56.dp).toggleable(circuit, role = Role.Switch, onValueChange = onCircuitChange),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Circuit", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "One set of each, round after round, with short rests",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = circuit, onCheckedChange = null)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.padding(vertical = 8.dp)) {
                routine.items.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenExercise(item.exercise.name) }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExerciseThumbnail(item.exercise)
                        Text(item.exercise.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            targetText(item),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightCard(
    prefs: UserPrefs,
    measurements: List<Measurement>,
    onAddWeight: (Double) -> Unit,
    onSetTarget: (Double, Double, Double?, Boolean) -> Unit,
    onClearTarget: () -> Unit,
) {
    val weighIns = remember(measurements) { measurements.filter { it.type == MeasurementType.BODY_WEIGHT.name } }
    val target = prefs.targetWeightKg
    val summary = remember(weighIns, target) {
        WeightTrend.summary(weighIns.map { WeightPoint(epochDayOf(it.time), it.value) }, target)
    }
    // A weight set in Settings by an older version has no weigh-in behind it.
    val latestKg = weighIns.lastOrNull()?.value ?: HealthSync.savedBodyWeight(LocalContext.current)
    var logging by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf(false) }

    Plate(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Body weight", style = MaterialTheme.typography.titleMedium)
            if (summary == null && target == null) {
                Text(
                    "Set a target and log your weight now and then. The app averages your weigh-ins, so one heavy morning won't throw you off.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { editingTarget = true }, modifier = Modifier.height(48.dp)) { Text("Set a weight goal") }
            } else {
                if (summary == null) {
                    Text(
                        "Goal ${formatKg(target ?: 0.0)} kg. Log your weight to see how far you are.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("%.1f kg".format(summary.currentKg), style = ReadoutTextStyle)
                    summary.kgPerWeek?.let {
                        Text(
                            "%+.1f kg a week".format(it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                val start = prefs.startWeightKg
                if (summary != null && target != null && start != null) {
                    LinearProgressIndicator(
                        progress = { WeightTrend.progress(start, summary.currentKg, target) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        drawStopIndicator = {},
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${formatKg(start)} kg", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Goal ${formatKg(target)} kg", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(paceText(summary, target), style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { logging = true }, modifier = Modifier.height(48.dp)) { Text("Log weight") }
                    TextButton(onClick = { editingTarget = true }, modifier = Modifier.height(48.dp)) {
                        Text(if (target == null) "Set a goal" else "Edit goal")
                    }
                }
            }
        }
    }

    if (logging) {
        LogWeightDialog(
            initial = latestKg,
            onSave = {
                onAddWeight(it)
                logging = false
            },
            onDismiss = { logging = false },
        )
    }
    if (editingTarget) {
        WeightTargetDialog(
            latestKg = latestKg,
            prefs = prefs,
            onSave = { current, goal, height, plan ->
                onSetTarget(current, goal, height, plan)
                editingTarget = false
            },
            onClear = {
                onClearTarget()
                editingTarget = false
            },
            onDismiss = { editingTarget = false },
        )
    }
}

private fun paceText(summary: WeightSummary, targetKg: Double): String = when {
    summary.currentKg <= targetKg -> "You reached your goal. Hold it by training as you do now and eating a little more."
    summary.pace == WeightPace.NOT_ENOUGH_DATA -> "Weigh in a few times over the next week to see your trend."
    summary.pace == WeightPace.TOO_FAST -> "You're losing over 1% of your body weight a week. Eat a little more to hold on to muscle."
    summary.pace == WeightPace.ON_TRACK && summary.weeksToTarget == 1 -> "On track, about a week to go."
    summary.pace == WeightPace.ON_TRACK && summary.weeksToTarget != null -> "On track, about ${summary.weeksToTarget} weeks to go."
    summary.pace == WeightPace.ON_TRACK -> "Going the right way, slowly and steadily."
    summary.pace == WeightPace.STEADY -> "Holding steady. To start losing, eat slightly less or add a daily walk."
    else -> "Trending up. To start losing, eat slightly less or add a daily walk."
}

private fun validWeight(text: String): Double? =
    parseDecimal(text)?.takeIf { it in MeasurementType.BODY_WEIGHT.min..MeasurementType.BODY_WEIGHT.max }

@Composable
private fun DecimalField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LogWeightDialog(initial: Double?, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial?.let(::formatKg).orEmpty()) }
    val kg = validWeight(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log weight") },
        text = { DecimalField(text, { text = it }, "Weight (kg)") },
        confirmButton = { TextButton(onClick = { kg?.let(onSave) }, enabled = kg != null) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun WeightTargetDialog(
    latestKg: Double?,
    prefs: UserPrefs,
    onSave: (Double, Double, Double?, Boolean) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var currentText by remember { mutableStateOf(latestKg?.let(::formatKg).orEmpty()) }
    var targetText by remember { mutableStateOf(prefs.targetWeightKg?.let(::formatKg).orEmpty()) }
    var heightText by remember { mutableStateOf(prefs.heightCm?.let(::formatKg).orEmpty()) }
    var usePlan by remember { mutableStateOf(true) }

    val current = validWeight(currentText)
    val target = validWeight(targetText)
    val height = parseDecimal(heightText)?.takeIf { it in 100.0..250.0 }
    val problem = when {
        (currentText.isNotBlank() && current == null) || (targetText.isNotBlank() && target == null) ->
            "Enter weights between 20 and 300 kg."
        heightText.isNotBlank() && height == null -> "Enter your height in cm, such as 175."
        current != null && target != null && target >= current -> "The goal should be below your current weight."
        target != null && height != null && target < WeightTrend.healthyMinimumKg(height) ->
            "That's below the healthy range for your height. The lowest is about ${WeightTrend.healthyMinimumKg(height).roundToInt()} kg."
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weight goal") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DecimalField(currentText, { currentText = it }, "Current weight (kg)")
                DecimalField(targetText, { targetText = it }, "Goal weight (kg)")
                DecimalField(heightText, { heightText = it }, "Height (cm), optional")
                if (problem != null) {
                    Text(problem, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                if (prefs.goal != Goal.WEIGHT_LOSS) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(usePlan, role = Role.Switch) { usePlan = it },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Train for weight loss: same main lifts, shorter rests and a cardio finisher",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = usePlan, onCheckedChange = null)
                    }
                }
                if (prefs.targetWeightKg != null) TextButton(onClick = onClear) { Text("Remove goal") }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (current != null && target != null) onSave(current, target, height, usePlan) },
                enabled = current != null && target != null && problem == null,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

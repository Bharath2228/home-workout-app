package com.bharath.homeforge.ui.screens

import com.bharath.homeforge.domain.WorkoutShaper
import com.bharath.homeforge.domain.Routine
import com.bharath.homeforge.domain.Adaptation
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bharath.homeforge.data.SwapRepository
import com.bharath.homeforge.domain.CustomWorkout
import com.bharath.homeforge.domain.Equipment
import com.bharath.homeforge.domain.PlanHelper
import com.bharath.homeforge.domain.PlannedExercise
import com.bharath.homeforge.domain.PlateLoader
import com.bharath.homeforge.domain.Rig
import com.bharath.homeforge.domain.Rotation
import com.bharath.homeforge.domain.RoutineGenerator
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.ui.RoutinesViewModel
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ReadoutTextStyleSmall
import com.bharath.homeforge.ui.theme.ScreenHeader
import com.bharath.homeforge.ui.theme.Segmented

@Composable
fun RoutinesScreen(
    onOpenExercise: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onEditWorkout: (Long?) -> Unit,
    onStartWorkout: ((CustomWorkout) -> Unit)?,
    vm: RoutinesViewModel = viewModel(),
) {
    val equipment by vm.equipment.collectAsStateWithLifecycle()
    val swaps by vm.swaps.collectAsStateWithLifecycle()
    val rotation by vm.rotation.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val schedule by vm.schedule.collectAsStateWithLifecycle()
    val levelStatus by vm.levelStatus.collectAsStateWithLifecycle()
    val customWorkouts by vm.customWorkouts.collectAsStateWithLifecycle()
    val past by vm.past.collectAsStateWithLifecycle()
    val nextDay = schedule.nextDayIndex

    val program = userPrefs.program
    var chosenTab by rememberSaveable(program, schedule.nextDayIndex) { mutableStateOf<Int?>(null) }
    var picking by remember { mutableStateOf(false) }
    var visualPlateTarget by remember { mutableStateOf<Pair<Rig, Double>?>(null) }

    val tab = chosenTab ?: nextDay
    val active = activeDay(program, tab)
    val routine = RoutineGenerator.generate(
        active.split,
        active.dayIndex,
        equipment,
        SwapRepository.offsetsFor(swaps, active.split, active.dayIndex),
        rotation.block(),
        userPrefs.goal,
        levelStatus.level,
        userPrefs.noEquipment,
        userPrefs.pullUpBar,
    ).let { plan ->
        plan.copy(items = plan.items.map { Adaptation.adapt(it, equipment, past[it.exercise.name].orEmpty(), levelStatus.level.startFactor) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(title = "Plan", subtitle = program.label) {
                TextButton(onClick = { picking = true }) { Text("Change") }
                IconButton(onClick = onOpenCalendar) { Icon(Icons.Filled.CalendarMonth, contentDescription = "Calendar") }
            }
        }
        item { DayChips(program, tab, nextDay, { chosenTab = it }) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(PlanHelper.focusText(routine.items.map { it.exercise.movement }), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${routine.items.size} exercises, about ${plannedMinutes(routine, userPrefs.circuit)} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (active.split == Split.CORE_DAY) {
                    Text(
                        "An extra for a rest day. It doesn't count toward your streak or rest-day warnings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Plate(Modifier.fillMaxWidth()) {
                Column {
                    routine.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ExerciseLine(
                            item = item,
                            equipment = equipment,
                            onInfo = { onOpenExercise(item.exercise.name) },
                            onSwap = { vm.swap(active.split, active.dayIndex, item.slotIndex) },
                            onShowPlates = { rig, kg -> visualPlateTarget = rig to kg },
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Segmented(
                    options = listOf(false to "My plates", true to "Bodyweight only"),
                    selected = userPrefs.noEquipment,
                    onSelect = vm::setNoEquipment,
                )
                Text(
                    levelText(levelStatus) + if (rotation.enabled) {
                        " Exercises change every ${Rotation.WEEKS_PER_BLOCK} weeks; this is week ${rotation.week()}."
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Your own workouts", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { onEditWorkout(null) }) { Text("New") }
            }
            if (customWorkouts.isEmpty()) {
                Text(
                    "Pick exercises, sets and reps yourself. Saved workouts also show up on Today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(customWorkouts, key = { it.id }) { workout ->
            val minutes = remember(workout, equipment, userPrefs, levelStatus.level) {
                plannedMinutes(workout.toRoutine(equipment, userPrefs.goal, levelStatus.level), userPrefs.circuit)
            }
            Plate(Modifier.fillMaxWidth(), onClick = { onEditWorkout(workout.id) }) {
                Row(
                    Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(workout.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            (if (workout.exercises.size == 1) "1 exercise" else "${workout.exercises.size} exercises") + ", about $minutes min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { onStartWorkout?.invoke(workout) },
                        enabled = onStartWorkout != null,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Start") }
                }
            }
        }
    }

    if (levelStatus.level.ordinal > userPrefs.lastAnnouncedLevel.ordinal) {
        LevelUpDialog(levelStatus.level) { vm.acknowledgeLevel(levelStatus.level) }
    }

    if (picking) {
        ProgramPickerDialog(
            current = program,
            onPick = {
                vm.setProgram(it)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }

    visualPlateTarget?.let { (rig, kg) ->
        PlateCalculatorDialog(
            equipment = equipment,
            rig = rig,
            initialWeightKg = kg,
            onDismiss = { visualPlateTarget = null },
        )
    }
}

/** Tap the row for instructions, the plates for the loading picture, or the arrows for a different exercise. */
@Composable
private fun ExerciseLine(
    item: PlannedExercise,
    equipment: Equipment,
    onInfo: () -> Unit,
    onSwap: () -> Unit,
    onShowPlates: (Rig, Double) -> Unit,
) {
    val rig = item.exercise.rig
    val kg = item.weightKg
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onInfo)
            .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExerciseThumbnail(item.exercise)
        Column(Modifier.weight(1f)) {
            Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${targetText(item)}, ${item.restSeconds} s rest",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (rig != null && kg != null) {
                PlateLoader.describe(equipment, rig, kg)?.let { plates ->
                    Text(
                        plates,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(onClickLabel = "Show plates") { onShowPlates(rig, kg) }
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }
        if (kg != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text("${formatKg(kg)} kg", style = ReadoutTextStyleSmall)
                if (rig == Rig.DUMBBELL_PAIR) {
                    Text("each", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        IconButton(onClick = onSwap) {
            Icon(
                Icons.Filled.SwapHoriz,
                contentDescription = "Swap ${item.exercise.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The same length Today shows: circuits rest less. */
private fun plannedMinutes(routine: Routine, circuit: Boolean): Int =
    WorkoutShaper.estimatedMinutes(WorkoutShaper.shape(routine, null, circuit), circuit)

package com.bharath.homeforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bharath.homeforge.ui.ExerciseDraft
import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.domain.Rig
import com.bharath.homeforge.domain.WarmUp
import com.bharath.homeforge.ui.LogViewModel
import com.bharath.homeforge.ui.WorkoutDraft
import com.bharath.homeforge.ui.formatClock
import com.bharath.homeforge.ui.formatDuration
import com.bharath.homeforge.ui.setsText
import com.bharath.homeforge.ui.theme.ReadoutTextStyleLarge
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The first tab: today's plan, or the workout itself while one is running. */
@Composable
fun LogScreen(onOpenExercise: (String) -> Unit, onOpenCalendar: () -> Unit, onOpenCheckIn: () -> Unit, vm: LogViewModel) {
    val workout = vm.workout
    if (workout == null) TodayScreen(onOpenExercise, onOpenCalendar, onOpenCheckIn, vm) else WorkoutPane(workout, onOpenExercise, vm)

    vm.completedSummary?.let { WorkoutCompleteDialog(summary = it, onDismiss = vm::dismissSummary) }
}

@Composable
private fun WorkoutPane(workout: WorkoutDraft, onOpenExercise: (String) -> Unit, vm: LogViewModel) {
    val equipment by vm.equipment.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val levelStatus by vm.levelStatus.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    var swapping by remember { mutableStateOf<ExerciseDraft?>(null) }
    var discarding by remember { mutableStateOf(false) }
    var finishing by remember { mutableStateOf(false) }
    var plateTarget by remember { mutableStateOf<Pair<Rig, Double>?>(null) }
    val warmUpIndex = workout.exercises.indexOfFirst { WarmUp.eligible(it.planned.exercise) }
    val current = workout.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(workout) {
        while (true) {
            delay(5000)
            vm.persistActiveWorkout()
        }
    }

    // Brings the next exercise into view, which in a circuit is after every set.
    val listState = rememberLazyListState()
    LaunchedEffect(current?.id) {
        val index = workout.exercises.indexOf(current)
        if (index >= 0 && workout.doneSets > 0) listState.animateScrollToItem(index + if (vm.message == null) 1 else 2)
    }

    // Messages sit above the exercises.
    LaunchedEffect(vm.message) { if (vm.message != null) listState.animateScrollToItem(0) }

    Column(Modifier.fillMaxSize()) {
        WorkoutHeader(
            workout = workout,
            kcalFor = vm::kcalFor,
            onPause = vm::pause,
            onResume = vm::resume,
            onDiscard = { discarding = true },
            onFinish = { if (workout.doneSets in 1 until workout.totalSets) finishing = true else vm.finish() },
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            vm.message?.let { message ->
                item { Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            }
            item {
                WarmUpCard(
                    moves = workout.warmUpMoves,
                    done = workout.warmUpDone,
                    onToggle = vm::toggleWarmUp,
                    onTickAll = vm::tickAllWarmUp,
                    onInfo = onOpenExercise,
                )
            }
            itemsIndexed(workout.exercises, key = { _, item -> item.id }) { index, exercise ->
                ExerciseLog(
                    exercise = exercise,
                    equipment = equipment,
                    isCurrent = exercise == current,
                    showWarmUp = index == warmUpIndex,
                    canMoveUp = index > 0,
                    canMoveDown = index < workout.exercises.lastIndex,
                    canLinkNext = !workout.circuit && index < workout.exercises.lastIndex,
                    onMoveUp = { vm.moveExercise(index, -1) },
                    onMoveDown = { vm.moveExercise(index, 1) },
                    onSwap = {
                        focusManager.clearFocus()
                        swapping = exercise
                    },
                    onRemove = { vm.removeExercise(index) },
                    onAddSet = { vm.addSet(exercise) },
                    onRemoveSet = { vm.removeLastSet(exercise) },
                    onSetDone = {
                        focusManager.clearFocus()
                        vm.setDone(exercise)
                    },
                    onStartTimer = { set ->
                        // Closes the keyboard, which would otherwise cover the countdown.
                        focusManager.clearFocus()
                        vm.startWork(exercise, set)
                    },
                    onInfo = { onOpenExercise(exercise.planned.exercise.name) },
                    onToggleSuperset = { vm.toggleSuperset(exercise) },
                    onShowPlates = { rig, kg -> plateTarget = rig to kg },
                    onAddWarmUpSets = { warmUps -> vm.addWarmUpSets(exercise, warmUps) },
                )
            }
            item {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Add exercise")
                }
            }
        }

        CountdownBar(workout, vm)
    }

    if (picking) {
        ExercisePicker(
            noEquipment = userPrefs.noEquipment,
            onPick = {
                vm.addExercise(it)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
    swapping?.let { old ->
        val exercise = old.planned.exercise
        SwapDialog(
            name = exercise.name,
            options = ExerciseLibrary.alternativesFor(
                exercise, levelStatus.level, userPrefs.noEquipment, userPrefs.pullUpBar,
                taken = workout.exercises.map { it.planned.exercise.name }.toSet(),
            ),
            level = levelStatus.level,
            onPick = {
                vm.swapExercise(old, it)
                swapping = null
            },
            onDismiss = { swapping = null },
        )
    }
    if (discarding) {
        ConfirmDialog(
            title = "Discard this workout?",
            text = "The sets you ticked won't be saved.",
            confirm = "Discard",
            dismiss = "Keep going",
            onConfirm = vm::cancel,
            onDismiss = { discarding = false },
        )
    }
    if (finishing) {
        ConfirmDialog(
            title = "Finish now?",
            text = "Not ticked yet: ${setsText(workout.totalSets - workout.doneSets)}. Only ticked sets are saved.",
            confirm = "Finish",
            dismiss = "Keep going",
            onConfirm = vm::finish,
            onDismiss = { finishing = false },
        )
    }
    plateTarget?.let { (rig, kg) ->
        PlateCalculatorDialog(equipment = equipment, rig = rig, initialWeightKg = kg, onDismiss = { plateTarget = null })
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss) } },
    )
}

/** Clock, progress and totals. Stays put while the exercises scroll. */
@Composable
private fun WorkoutHeader(
    workout: WorkoutDraft,
    kcalFor: (List<String>, Double) -> Int?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    onFinish: () -> Unit,
) {
    val paused = workout.pausedAt != null
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(workout, paused) {
        while (!paused) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val total = workout.totalSets
    val done = workout.doneSets

    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    workout.name + if (paused) ", paused" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    formatDuration(workout.elapsedSeconds(now)),
                    style = ReadoutTextStyleLarge,
                    color = if (paused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onDiscard) {
                Icon(Icons.Filled.Close, contentDescription = "Discard workout", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = if (paused) onResume else onPause) {
                Icon(
                    if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (paused) "Resume" else "Pause",
                )
            }
            Button(onClick = onFinish, modifier = Modifier.padding(start = 8.dp).height(48.dp)) { Text("Finish") }
        }
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done / total.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            drawStopIndicator = {},
        )
        val kcal = kcalFor(workout.doneExerciseNames, workout.elapsedSeconds(now) / 60.0) ?: 0
        Text(
            (if (workout.circuit) "Round ${workout.round} of ${workout.rounds}, " else "") +
                "$done of $total sets" + (if (workout.volumeKg > 0) ", ${workout.volumeKg.roundToInt()} kg lifted" else "") +
                if (kcal > 0) ", about $kcal kcal" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Large countdown within thumb reach, for a rest or a timed set. */
@Composable
private fun CountdownBar(workout: WorkoutDraft, vm: LogViewModel) {
    val working = vm.workSet != null
    if (!working && vm.restRemaining <= 0) return
    val paused = workout.pausedAt != null
    val next = workout.current

    Surface(
        color = if (working) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (working) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        working && vm.workPreparing -> if (vm.workSide == 2) "Switch sides" else "Get ready"
                        working -> if (vm.workSide > 0) "Go, side ${vm.workSide} of 2" else "Go"
                        paused -> "Rest, paused"
                        else -> "Rest"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(formatClock(if (working) vm.workRemaining else vm.restRemaining), style = ReadoutTextStyleLarge)
                if (!working && next != null) {
                    Text(
                        "Next: ${next.planned.exercise.name}, set ${next.sets.indexOfFirst { !it.done } + 1} of ${next.sets.size}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (working) {
                Button(onClick = vm::stopWork, modifier = Modifier.height(48.dp)) { Text("Stop") }
            } else if (!paused) {
                TextButton(
                    onClick = { vm.addRest(15) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                ) { Text("+15 s") }
                Button(
                    onClick = vm::skipRest,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) { Text("Skip") }
            }
        }
    }
}

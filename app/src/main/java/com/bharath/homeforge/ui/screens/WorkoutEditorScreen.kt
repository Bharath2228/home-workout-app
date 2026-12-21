package com.bharath.homeforge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bharath.homeforge.domain.CustomExercise
import com.bharath.homeforge.ui.WorkoutEditorViewModel
import com.bharath.homeforge.ui.theme.BackHeader
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ReadoutTextStyleSmall
import kotlinx.coroutines.launch

private const val MAX_NAME = 40

@Composable
fun WorkoutEditorScreen(onBack: () -> Unit, vm: WorkoutEditorViewModel = viewModel()) {
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val leave = { if (vm.hasChanges) leaving = true else onBack() }

    BackHandler(enabled = vm.hasChanges) { leaving = true }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader(if (vm.isNew) "New workout" else "Edit workout", leave, Modifier.padding(top = 8.dp)) {
            if (!vm.isNew) {
                IconButton(onClick = { deleting = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete workout") }
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = vm.name,
                    onValueChange = { vm.name = it.take(MAX_NAME) },
                    label = { Text("Name") },
                    placeholder = { Text("Such as Quick arms") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            itemsIndexed(vm.lines) { index, line ->
                ExerciseEditor(
                    line = line,
                    open = vm.openIndex == index,
                    canMoveUp = index > 0,
                    canMoveDown = index < vm.lines.lastIndex,
                    onToggle = { vm.openIndex = if (vm.openIndex == index) null else index },
                    onChange = { vm.lines[index] = it },
                    onMove = { vm.move(index, it) },
                    onRemove = { vm.remove(index) },
                )
            }
            item {
                OutlinedButton(onClick = {
                    focusManager.clearFocus()
                    picking = true
                }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Add exercise") }
            }
        }
        val missing = when {
            vm.name.isBlank() && vm.lines.isEmpty() -> "Give it a name and add an exercise to save."
            vm.name.isBlank() -> "Give it a name to save."
            vm.lines.isEmpty() -> "Add an exercise to save."
            else -> null
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (missing != null) {
                Text(missing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = {
                    vm.save()
                    onBack()
                },
                enabled = missing == null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save workout") }
        }
    }

    if (picking) {
        ExercisePicker(
            noEquipment = vm.noEquipment,
            onPick = {
                vm.add(it)
                picking = false
                // The name field comes first, so this lands on the button below the new exercise.
                scope.launch { listState.animateScrollToItem(vm.lines.size + 1) }
            },
            onDismiss = { picking = false },
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = "Delete this workout?",
            text = "Sessions you already logged with it stay in your history.",
            confirm = "Delete",
            dismiss = "Keep",
            onConfirm = {
                vm.delete()
                onBack()
            },
            onDismiss = { deleting = false },
        )
    }
    if (leaving) {
        ConfirmDialog(
            title = "Leave without saving?",
            text = "Your changes to this workout will be lost.",
            confirm = "Leave",
            dismiss = "Keep editing",
            onConfirm = onBack,
            onDismiss = { leaving = false },
        )
    }
}

@Composable
private fun ExerciseEditor(
    line: CustomExercise,
    open: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onChange: (CustomExercise) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val exercise = line.exercise
    val timed = exercise?.timed == true
    val unit = if (timed) "seconds" else "reps"
    val step = if (timed) 5 else 1
    val most = if (timed) 600 else 100

    Plate(Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Close" else "Edit", onClick = onToggle).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (exercise != null) ExerciseThumbnail(exercise)
                Column(Modifier.weight(1f)) {
                    Text(line.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${line.sets} × ${rangeText(line.first, line.last)} $unit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (open) {
                Column(Modifier.padding(start = 16.dp, end = 8.dp, bottom = 8.dp)) {
                    Stepper("Sets", line.sets, 1..10, 1) { onChange(line.copy(sets = it)) }
                    Stepper("Fewest $unit", line.first, step..most, step) {
                        onChange(line.copy(first = it, last = maxOf(it, line.last)))
                    }
                    Stepper("Most $unit", line.last, step..most, step) {
                        onChange(line.copy(first = minOf(it, line.first), last = it))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${line.name} up")
                        }
                        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${line.name} down")
                        }
                        TextButton(onClick = onRemove) { Text("Remove") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, step: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onChange((value - step).coerceIn(range)) }, enabled = value > range.first) {
            Icon(Icons.Filled.Remove, contentDescription = "Less: $label")
        }
        Text("$value", style = ReadoutTextStyleSmall, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 48.dp))
        FilledTonalIconButton(onClick = { onChange((value + step).coerceIn(range)) }, enabled = value < range.last) {
            Icon(Icons.Filled.Add, contentDescription = "More: $label")
        }
    }
}

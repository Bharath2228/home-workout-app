package com.bharath.homeforge.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.bharath.homeforge.domain.Equipment
import com.bharath.homeforge.domain.PlateLoader
import com.bharath.homeforge.domain.Rig
import com.bharath.homeforge.domain.WarmUp
import com.bharath.homeforge.domain.WarmUpSet
import com.bharath.homeforge.ui.ExerciseDraft
import com.bharath.homeforge.ui.SetDraft
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.parseDecimal
import com.bharath.homeforge.ui.theme.ForgePalette
import com.bharath.homeforge.ui.theme.Plate

/**
 * An exercise in the running workout. Only the one you are on ([isCurrent]) is open unless you tap another,
 * and everything you rarely need lives in the menu.
 */
@Composable
fun ExerciseLog(
    exercise: ExerciseDraft,
    equipment: Equipment,
    isCurrent: Boolean,
    showWarmUp: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canLinkNext: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSwap: () -> Unit,
    onRemove: () -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: () -> Unit,
    onSetDone: () -> Unit,
    onStartTimer: (SetDraft) -> Unit,
    onInfo: () -> Unit,
    onToggleSuperset: () -> Unit,
    onShowPlates: (Rig, Double) -> Unit,
    onAddWarmUpSets: (List<WarmUpSet>) -> Unit,
) {
    val planned = exercise.planned
    val unit = if (planned.exercise.timed) "sec" else "reps"
    val rig = planned.exercise.rig
    val firstWeight = exercise.sets.firstOrNull()?.weight?.let(::parseDecimal)
    val warmUps = if (showWarmUp && firstWeight != null) WarmUp.sets(equipment, planned.exercise, firstWeight) else emptyList()
    val allDone = exercise.sets.isNotEmpty() && exercise.sets.all { it.done }

    var manuallyExpanded by rememberSaveable(exercise.id) { mutableStateOf<Boolean?>(null) }
    val expanded = manuallyExpanded ?: isCurrent

    Plate(Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { manuallyExpanded = !expanded }
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExerciseThumbnail(planned.exercise)
                if (allDone) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = ForgePalette.Success)
                }
                Column(Modifier.weight(1f)) {
                    Text(planned.exercise.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        (if (expanded || exercise.sets.none { it.done }) targetText(planned) else collapsedSummary(exercise, unit)) +
                            if (exercise.isSuperset) ", superset with next" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExerciseMenu(
                    name = planned.exercise.name,
                    isSuperset = exercise.isSuperset,
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    canLinkNext = canLinkNext,
                    canRemoveSet = exercise.sets.size > 1,
                    onInfo = onInfo,
                    onSwap = onSwap.takeIf { !allDone },
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onToggleSuperset = onToggleSuperset,
                    onRemoveSet = onRemoveSet,
                    onRemove = onRemove,
                )
            }

            if (expanded) {
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOfNotNull(exercise.lastText, exercise.note).forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (rig != null && firstWeight != null) {
                        val plates = PlateLoader.describe(equipment, rig, firstWeight)
                        if (plates != null) {
                            AssistChip(
                                onClick = { onShowPlates(rig, firstWeight) },
                                label = { Text(plates) },
                                leadingIcon = {
                                    Icon(Icons.Filled.FitnessCenter, contentDescription = "Show plates", modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                        } else {
                            Text(
                                "Your plates can't make this weight.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (warmUps.isNotEmpty() && exercise.sets.none { it.done }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Warm-up sets: " + warmUps.joinToString(", ") { "${formatKg(it.weightKg)} kg × ${it.reps}" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onAddWarmUpSets(warmUps) }) { Text("Add") }
                        }
                    }

                    exercise.sets.forEachIndexed { index, set ->
                        SetRow(
                            number = index + 1,
                            set = set,
                            showWeight = rig != null,
                            unit = unit,
                            onDone = onSetDone,
                            onStartTimer = if (planned.exercise.timed) {
                                { onStartTimer(set) }
                            } else {
                                null
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onAddSet) { Text("Add set") }
                        if (!allDone) TextButton(onClick = onSwap) { Text("Swap exercise") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseMenu(
    name: String,
    isSuperset: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canLinkNext: Boolean,
    canRemoveSet: Boolean,
    onInfo: () -> Unit,
    /** Null once every set is done. */
    onSwap: (() -> Unit)?,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleSuperset: () -> Unit,
    onRemoveSet: () -> Unit,
    onRemove: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val actions = listOfNotNull(
        "How to do it" to onInfo,
        onSwap?.let { "Swap exercise" to it },
        ("Move up" to onMoveUp).takeIf { canMoveUp },
        ("Move down" to onMoveDown).takeIf { canMoveDown },
        ((if (isSuperset) "Unlink superset" else "Superset with next") to onToggleSuperset).takeIf { canLinkNext || isSuperset },
        ("Remove last set" to onRemoveSet).takeIf { canRemoveSet },
        "Remove exercise" to onRemove,
    )
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Options for $name", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

internal fun collapsedSummary(exercise: ExerciseDraft, unit: String): String {
    val doneCount = exercise.sets.count { it.done }
    val lastDone = exercise.sets.lastOrNull { it.done }
    val detail = when {
        lastDone == null -> null
        lastDone.weight.isNotBlank() -> "${lastDone.weight} kg × ${lastDone.reps} $unit"
        else -> "${lastDone.reps} $unit"
    }
    return "$doneCount of ${exercise.sets.size} sets done" + if (detail != null) ", $detail" else ""
}

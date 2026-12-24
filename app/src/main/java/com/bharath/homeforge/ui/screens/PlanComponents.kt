package com.bharath.homeforge.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bharath.homeforge.domain.DayStatus
import com.bharath.homeforge.domain.Level
import com.bharath.homeforge.domain.LevelStatus
import com.bharath.homeforge.domain.PlannedExercise
import com.bharath.homeforge.domain.ScheduleResult
import com.bharath.homeforge.domain.Split
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val CORE_TAB_LABEL = "Core (extra)"

/** Which day of the plan, or the optional core day, a tab index stands for. */
data class ActiveDay(val split: Split, val dayIndex: Int)

fun activeDay(program: Split, tabIndex: Int): ActiveDay =
    if (tabIndex >= program.dayNames.size) ActiveDay(Split.CORE_DAY, 0) else ActiveDay(program, tabIndex)

fun formatEpochDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))

/** One line saying what to do today, or when the next workout is. */
fun scheduleHeadline(program: Split, schedule: ScheduleResult, startEpochDay: Long): String {
    val today = LocalDate.now().toEpochDay()
    fun name(dayIndex: Int) = program.dayNames[dayIndex.coerceIn(program.dayNames.indices)]

    val todays = schedule.entries.filter { it.epochDay == today }
    todays.firstOrNull { it.status == DayStatus.TODAY }?.let {
        return "Today: ${name(it.dayIndex)}"
    }
    val next = schedule.entries.firstOrNull { it.status == DayStatus.PLANNED }
        ?: return "No training days chosen. Pick them on the Calendar."
    val prefix = when {
        today < startEpochDay -> "Starts ${formatEpochDay(startEpochDay)}."
        todays.isNotEmpty() -> "Done for today."
        else -> "Rest day."
    }
    return "$prefix Next: ${formatEpochDay(next.epochDay)}, ${name(next.dayIndex)}"
}

fun levelText(status: LevelStatus): String {
    val next = status.nextLevel
    val toNext = status.workoutsToNext
    return "Level: ${status.level.label}." + when {
        !status.auto -> " Manual mode."
        next != null && toNext != null -> " $toNext more ${if (toNext == 1) "workout" else "workouts"} to ${next.label}."
        else -> " Top level reached."
    }
}

@Composable
fun LevelUpDialog(level: Level, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.AutoMirrored.Filled.TrendingUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                "You reached ${level.label}!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                "${level.description} " +
                    "New exercises now start from a heavier suggested weight, and you can adjust your level anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Continue", fontWeight = FontWeight.Bold)
            }
        },
    )
}

/** One chip per day of the plan, the optional core day, then [extra] ones. The next workout is marked with a dot. */
@Composable
fun DayChips(program: Split, selectedTab: Int, nextDay: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, extra: List<String> = emptyList()) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (program.dayNames + CORE_TAB_LABEL + extra).forEachIndexed { index, name ->
            FilterChip(
                selected = index == selectedTab,
                onClick = { onSelect(index) },
                label = { Text(name) },
                leadingIcon = if (index == nextDay) {
                    {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                .semantics { contentDescription = "Next" },
                        )
                    }
                } else {
                    null
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

/** Such as "3 × 8-10 reps". */
fun targetText(item: PlannedExercise): String =
    "${item.sets} × ${rangeText(item.reps.first, item.reps.last)} ${if (item.exercise.timed) "sec" else "reps"}${if (item.exercise.eachSide) " each side" else ""}"

fun rangeText(first: Int, last: Int): String = if (first == last) "$first" else "$first-$last"

/**
 * Lets you switch between the plans, with who each one suits.
 */
@Composable
fun ProgramPickerDialog(current: Split, onPick: (Split) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Choose your plan",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Select based on your weekly availability. Full Body is ideal for 2-3 sessions, while the Split program fits 5-6 training days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Split.programs.forEach { program ->
                    val selected = program == current
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(program) }
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = program.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = program.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = "Best for: ${program.bestFor}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "Schedule: ${program.schedule}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

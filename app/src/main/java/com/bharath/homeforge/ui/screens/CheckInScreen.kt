package com.bharath.homeforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bharath.homeforge.domain.Effort
import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.domain.WeekReview
import com.bharath.homeforge.domain.WeeklyReview
import com.bharath.homeforge.ui.CheckInViewModel
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.theme.BackHeader
import com.bharath.homeforge.ui.theme.EmptyState
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.StatStrip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CheckInScreen(onBack: () -> Unit, vm: CheckInViewModel = viewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val thisWeek = WeeklyReview.mondayOf(today)
    // On a Monday the week that just ended is the interesting one.
    var week by rememberSaveable { mutableLongStateOf(if (today == thisWeek) thisWeek - 7 else thisWeek) }

    Column(Modifier.fillMaxSize()) {
        BackHeader("Weekly check-in", onBack, Modifier.padding(top = 8.dp))
        val loaded = data ?: return@Column
        val firstWeek = loaded.firstWeek
        if (firstWeek == null) {
            EmptyState(Icons.Filled.EventAvailable, "Nothing to look back on yet", "Finish a workout and your week shows up here.")
            return@Column
        }
        val shown = week.coerceIn(firstWeek, thisWeek)
        val review = remember(loaded, shown) { loaded.review(shown) }

        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { week = shown - 7 }, enabled = shown > firstWeek) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
            }
            Text(
                weekText(shown, thisWeek),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { week = shown + 7 }, enabled = shown < thisWeek) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(workoutsText(review), style = MaterialTheme.typography.headlineMedium)
                        Text(review.suggestion, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                StatStrip(
                    listOfNotNull(
                        "${review.minutes}" to "Minutes",
                        review.kcal?.let { "$it" to "Kcal" },
                        "${review.sets}" to "Sets",
                        "${review.volumeKg.roundToInt()}" to "Kg lifted",
                    ),
                )
            }
            volumeText(review, inProgress = shown == thisWeek)?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            item { ReviewCard("Average weight", listOf(weightText(review))) }
            item {
                ReviewCard("New records", review.records.map(::recordText).ifEmpty { listOf("None this week.") })
            }
        }
    }
}

@Composable
private fun ReviewCard(title: String, lines: List<String>) {
    Plate(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

/** Shown on Today around the weekend, when there is a week to look back on. */
@Composable
fun CheckInCard(onOpen: () -> Unit, vm: CheckInViewModel = viewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()
    val loaded = data ?: return
    val firstWeek = loaded.firstWeek ?: return
    val today = LocalDate.now().toEpochDay()
    val monday = WeeklyReview.mondayOf(today)
    val week = if (today == monday) monday - 7 else monday
    if (week < firstWeek) return
    val review = remember(loaded, week) { loaded.review(week) }

    Plate(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Weekly check-in", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${workoutsText(review)}. ${review.suggestion}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun weekText(week: Long, thisWeek: Long): String = when (week) {
    thisWeek -> "This week"
    thisWeek - 7 -> "Last week"
    else -> {
        val format = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        "${LocalDate.ofEpochDay(week).format(format)} to ${LocalDate.ofEpochDay(week + 6).format(format)}"
    }
}

private fun workoutsText(review: WeekReview): String = when {
    review.planned > 0 && review.workouts <= review.planned -> "${review.workouts} of ${review.planned} workouts"
    review.workouts == 1 -> "1 workout"
    else -> "${review.workouts} workouts"
}

/** A week that isn't over always looks lighter than a full one, so that is left out. */
private fun volumeText(review: WeekReview, inProgress: Boolean): String? {
    val before = review.previousVolumeKg?.takeIf { it > 0 } ?: return null
    val percent = ((review.volumeKg / before - 1) * 100).roundToInt()
    return when {
        percent < 0 && inProgress -> null
        percent > 0 -> "$percent% more weight lifted than the week before."
        percent < 0 -> "${-percent}% less weight lifted than the week before."
        else -> "The same weight lifted as the week before."
    }
}

private fun weightText(review: WeekReview): String {
    val average = review.averageWeightKg ?: return "No weigh-ins this week."
    val change = review.weightChangeKg
    val detail = when {
        change == null -> ""
        abs(change) < 0.05 -> ", same as the week before"
        change < 0 -> ", down %.1f kg".format(-change)
        else -> ", up %.1f kg".format(change)
    }
    return "%.1f kg".format(average) + detail
}

private fun recordText(record: Effort): String =
    if (record.weightKg != null) "${record.exercise}: ${formatKg(record.weightKg)} kg × ${record.reps}" else "${record.exercise}: ${record.reps} ${ExerciseLibrary.unitFor(record.exercise)}"

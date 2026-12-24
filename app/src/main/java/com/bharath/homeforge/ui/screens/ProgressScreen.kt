package com.bharath.homeforge.ui.screens

import com.bharath.homeforge.ui.parseDecimal
import androidx.compose.ui.platform.LocalContext
import com.bharath.homeforge.data.HealthSync
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bharath.homeforge.data.WorkoutSession
import com.bharath.homeforge.data.epochDayOf
import com.bharath.homeforge.data.kcal
import com.bharath.homeforge.domain.WeeklyReview
import kotlin.math.roundToInt
import com.bharath.homeforge.data.LoggedSet
import com.bharath.homeforge.data.Measurement
import com.bharath.homeforge.data.SessionPoint
import com.bharath.homeforge.data.buildHistory
import com.bharath.homeforge.domain.Effort
import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.domain.MeasurementType
import com.bharath.homeforge.domain.PersonalRecords
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.domain.Streaks
import com.bharath.homeforge.ui.ProgressViewModel
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.theme.EmptyState
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ReadoutTextStyle
import com.bharath.homeforge.ui.theme.ScreenHeader
import com.bharath.homeforge.ui.theme.Segmented
import com.bharath.homeforge.ui.theme.StatStrip
import com.bharath.homeforge.ui.theme.TagPill
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val MODE_LIFTS = "lifts"
private const val MODE_BODY = "body"
private const val MODE_PHOTOS = "photos"

@Composable
fun ProgressScreen(onOpenHistory: () -> Unit, onOpenCheckIn: () -> Unit, vm: ProgressViewModel = viewModel()) {
    val sets by vm.sets.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val warnings by vm.warnings.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(MODE_LIFTS) }

    val workoutDays = remember(sessions) {
        sessions.filter { it.splitName != Split.CORE_DAY.name }.map {
            Instant.ofEpochMilli(it.startedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        }
    }
    val today = LocalDate.now().toEpochDay()
    val streak = Streaks.weeklyStreak(workoutDays, today)
    val thisWeek = Streaks.workoutsThisWeek(workoutDays, today)

    val context = LocalContext.current
    val calories = remember(sessions, sets, measurements, today) {
        calorieTotals(sessions, sets, measurements, HealthSync.savedBodyWeight(context), today)
    }

    // Part of both lists, so the header scrolls away and leaves the room to the charts.
    val header: LazyListScope.() -> Unit = {
        item {
            ScreenHeader(title = "Progress") {
                TextButton(onClick = onOpenCheckIn) { Text("Check-in") }
                TextButton(onClick = onOpenHistory) { Text("History") }
            }
        }
        item {
            StatStrip(
                listOf(
                    "${workoutDays.size}" to "Workouts",
                    "$thisWeek" to "This week",
                    weeksText(streak) to "Streak",
                ),
            )
        }
        if (calories != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Calories burned in workouts", style = MaterialTheme.typography.titleMedium)
                    StatStrip(listOf("${calories.thisWeek}" to "This week", "${calories.lastWeek}" to "Last week", "${calories.total}" to "In total"))
                    Text(
                        "Estimates, on top of what you burn at rest.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (warnings.isNotEmpty()) item { WarningsCard(warnings) }
        item { Segmented(listOf(MODE_LIFTS to "Lifts", MODE_BODY to "Body", MODE_PHOTOS to "Photos"), mode, { mode = it }) }
    }

    when (mode) {
        MODE_LIFTS -> LiftsPanel(sets, header)
        MODE_PHOTOS -> PhotosPanel(header)
        else -> BodyPanel(measurements, header, onAdd = vm::addMeasurement, onDelete = vm::deleteMeasurement)
    }
}

private class CalorieTotals(val thisWeek: Int, val lastWeek: Int, val total: Int)

/** Null when there is no workout yet, or no body weight to work it out from. */
private fun calorieTotals(
    sessions: List<WorkoutSession>,
    sets: List<LoggedSet>,
    measurements: List<Measurement>,
    savedKg: Double?,
    today: Long,
): CalorieTotals? {
    val bySession = sets.groupBy { it.sessionId }
    val burned = sessions.mapNotNull { session ->
        session.kcal(bySession[session.id].orEmpty(), measurements, savedKg)?.let { epochDayOf(session.startedAt) to it }
    }
    if (burned.isEmpty()) return null
    val monday = WeeklyReview.mondayOf(today)
    fun sum(days: LongRange) = burned.filter { it.first in days }.sumOf { it.second }.roundToInt()
    return CalorieTotals(sum(monday..monday + 6), sum(monday - 7..monday - 1), burned.sumOf { it.second }.roundToInt())
}

private fun weeksText(weeks: Int): String = if (weeks == 1) "1 wk" else "$weeks wks"

@Composable
private fun LiftsPanel(sets: List<LoggedSet>, header: LazyListScope.() -> Unit) {
    val history = remember(sets) { buildHistory(sets) }
    val names = remember(history) { history.keys.sorted() }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val current = selected?.takeIf { it in history } ?: names.firstOrNull()

    if (current == null) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            header()
            item {
                EmptyState(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    title = "No lifts yet",
                    message = "Finish a workout and each exercise gets its own chart here.",
                )
            }
        }
        return
    }

    val points = history.getValue(current)
    val unit = ExerciseLibrary.unitFor(current)
    val weighted = points.any { it.topWeightKg != null }
    val values = points.map { (if (weighted) it.topWeightKg ?: 0.0 else it.totalReps.toDouble()).toFloat() }
    val best = remember(sets, current) {
        PersonalRecords.best(sets.filter { it.exerciseName == current }.map { Effort(it.exerciseName, it.weightKg, it.reps) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        header()
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(names) { name ->
                    FilterChip(
                        selected = name == current,
                        onClick = { selected = name },
                        label = { Text(name) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        }
        item {
            Plate(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current, style = MaterialTheme.typography.titleLarge)
                    if (best != null) {
                        val bestText = if (best.weightKg != null) "${formatKg(best.weightKg)} kg × ${best.reps}" else "${best.reps} $unit"
                        Text(bestText, style = ReadoutTextStyle)
                        Text(
                            if (best.weightKg != null) {
                                "Best set. That's about %.1f kg for a single rep.".format(PersonalRecords.estimated1RM(best.weightKg, best.reps))
                            } else {
                                "Best set"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (values.size > 1) {
                        LineChart(values)
                        Text(
                            if (weighted) "Top weight each session (kg)" else if (unit == "sec") "Total seconds each session" else "Total reps each session",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            "Do this exercise once more to see a chart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Sessions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(points.reversed()) { point ->
            SessionRow(point, weighted, unit)
        }
    }
}

@Composable
private fun BodyPanel(
    measurements: List<Measurement>,
    header: LazyListScope.() -> Unit,
    onAdd: (MeasurementType, Double) -> Unit,
    onDelete: (Measurement) -> Unit,
) {
    var typeName by rememberSaveable { mutableStateOf(MeasurementType.BODY_WEIGHT.name) }
    val type = MeasurementType.valueOf(typeName)
    var input by remember(type) { mutableStateOf("") }
    var error by remember(type) { mutableStateOf<String?>(null) }
    val entries = remember(measurements, type) { measurements.filter { it.type == type.name } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header()
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MeasurementType.entries) { option ->
                    val isSelected = option == type
                    FilterChip(
                        selected = isSelected,
                        onClick = { typeName = option.name },
                        label = { Text(option.label) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        }

        item {
            Plate(
                Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Log ${type.label.lowercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            label = { Text(type.unit) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Button(
                            onClick = {
                                val value = parseDecimal(input)
                                if (value == null || value < type.min || value > type.max) {
                                    error = "Enter ${formatKg(type.min)} to ${formatKg(type.max)} ${type.unit}."
                                } else {
                                    onAdd(type, value)
                                    input = ""
                                    error = null
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (error != null) {
                        Text(
                            error.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Straighten,
                    title = "No ${type.label.lowercase()} logged",
                    message = "Add your first one above.",
                )
            }
        } else {
            item {
                Plate(
                    Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val change = entries.last().value - entries.first().value
                        Text(
                            text = when {
                                entries.size > 1 -> "Latest ${formatKg(entries.last().value)} ${type.unit}, %+.1f since you started".format(change)
                                else -> "Latest ${formatKg(entries.last().value)} ${type.unit}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entries.size > 1) LineChart(entries.map { it.value.toFloat() })
                    }
                }
            }

            items(entries.reversed(), key = { it.id }) { entry ->
                Plate(
                    Modifier.fillMaxWidth(),
                    cornerRadius = 12.dp,
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = formatDate(entry.time),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${formatKg(entry.value)} ${type.unit}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(
                            onClick = { onDelete(entry) },
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete entry", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineChart(values: List<Float>) {
    val color = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(170.dp)
            .padding(vertical = 8.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val min = values.min()
        val max = values.max()
        val range = if (max - min < 1e-6f) 1f else max - min
        val pad = 14.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad

        fun point(i: Int): Offset {
            val x = if (values.size == 1) size.width / 2 else pad + w * i / (values.size - 1)
            val y = if (max - min < 1e-6f) size.height / 2 else pad + h * (1 - (values[i] - min) / range)
            return Offset(x, y)
        }

        if (values.size > 1) {
            val path = Path()
            values.indices.forEach { i ->
                val p = point(i)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(point(values.lastIndex).x, size.height)
                lineTo(point(0).x, size.height)
                close()
            }
            drawPath(
                fill,
                brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.3f), color.copy(alpha = 0.02f)),
                    startY = 0f,
                    endY = size.height,
                ),
            )
            drawPath(path, color, style = Stroke(width = 3.dp.toPx()))
        }
        // Packed dots would hide the line, so a long history only marks the latest value.
        val roomy = values.size == 1 || w / (values.size - 1) >= 12.dp.toPx()
        (if (roomy) values.indices else values.lastIndex..values.lastIndex).forEach {
            val p = point(it)
            drawCircle(ring, radius = 5.dp.toPx(), center = p)
            drawCircle(color, radius = 3.5.dp.toPx(), center = p)
        }
    }
}

@Composable
private fun SessionRow(point: SessionPoint, weighted: Boolean, unit: String) {
    val date = remember(point.time) { formatDate(point.time) }
    Plate(
        Modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = date,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (weighted) {
                    Text(
                        text = "${formatKg(point.volumeKg)} kg lifted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TagPill(
                text = if (weighted) "Top: ${formatKg(point.topWeightKg ?: 0.0)} kg" else "${point.totalReps} $unit",
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

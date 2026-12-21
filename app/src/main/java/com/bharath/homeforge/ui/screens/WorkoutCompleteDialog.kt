package com.bharath.homeforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.ui.WorkoutSummary
import com.bharath.homeforge.ui.setsText
import com.bharath.homeforge.ui.formatDuration
import com.bharath.homeforge.ui.formatKg
import com.bharath.homeforge.ui.theme.Plate
import com.bharath.homeforge.ui.theme.ReadoutTextStyleLarge
import kotlin.math.roundToInt

@Composable
fun WorkoutCompleteDialog(summary: WorkoutSummary, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${summary.title} done") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(formatDuration(summary.durationSeconds), style = ReadoutTextStyleLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    listOfNotNull(
                        setsText(summary.totalSets),
                        "${summary.totalVolumeKg.roundToInt()} kg lifted".takeIf { summary.totalVolumeKg > 0 },
                        summary.activeKcal?.let { "about $it kcal" },
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (summary.newRecords.isNotEmpty()) {
                    Plate(
                        Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        cornerRadius = 16.dp,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (summary.newRecords.size == 1) "New record" else "${summary.newRecords.size} new records",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            summary.newRecords.forEach { record ->
                                Text(
                                    record.exercise + ": " +
                                        if (record.weightKg != null) "${formatKg(record.weightKg)} kg × ${record.reps}" else "${record.reps} ${ExerciseLibrary.unitFor(record.exercise)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                if (summary.syncedToHealthConnect) {
                    Text(
                        "Sent to Health Connect",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

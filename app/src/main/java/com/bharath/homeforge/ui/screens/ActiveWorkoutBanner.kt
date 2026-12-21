package com.bharath.homeforge.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bharath.homeforge.ui.WorkoutDraft
import com.bharath.homeforge.ui.formatClock
import com.bharath.homeforge.ui.formatDuration
import com.bharath.homeforge.ui.theme.ReadoutTextStyleMedium
import kotlinx.coroutines.delay

/**
 * Slim strip shown on every screen except the Workout tab while a workout is running, so the
 * workout clock, set progress and rest countdown stay visible. Tap it to go back to the workout.
 */
@Composable
fun ActiveWorkoutBanner(
    workout: WorkoutDraft,
    restRemaining: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val paused = workout.pausedAt != null
    LaunchedEffect(workout, paused) {
        while (!paused) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Filled.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (paused) "Paused" else "Workout",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${workout.doneSets}/${workout.totalSets} sets",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (restRemaining > 0) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = "Rest",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = formatClock(restRemaining),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = formatDuration(workout.elapsedSeconds(now)),
                style = ReadoutTextStyleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

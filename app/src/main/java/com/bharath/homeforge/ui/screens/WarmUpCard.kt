package com.bharath.homeforge.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bharath.homeforge.domain.WarmUpMove
import com.bharath.homeforge.ui.theme.Plate

/** The mobility warm-up, folded to one line so the first exercise is always in view. */
@Composable
fun WarmUpCard(
    moves: List<WarmUpMove>,
    done: List<Boolean>,
    onToggle: (Int) -> Unit,
    onTickAll: () -> Unit,
    onInfo: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val doneCount = done.count { it }
    val allDone = moves.isNotEmpty() && doneCount == moves.size

    Plate(Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Warm-up", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (allDone) "Done" else "$doneCount of ${moves.size} moves, about 5 min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (allDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!allDone) TextButton(onClick = onTickAll) { Text("Tick all") }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Hide warm-up moves" else "Show warm-up moves",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            if (expanded) {
                moves.forEachIndexed { index, move ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(index) }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = done.getOrElse(index) { false }, onCheckedChange = { onToggle(index) })
                        Text(move.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            move.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(max = 130.dp),
                        )
                        IconButton(onClick = { onInfo(move.name) }) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = "How to do ${move.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

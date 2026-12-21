package com.bharath.homeforge.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The app's one card: flat, with a hairline edge that keeps it visible on both backgrounds. */
@Composable
fun Plate(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = if (containerColor == MaterialTheme.colorScheme.surfaceVariant) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }
    if (onClick != null) {
        Surface(onClick, modifier, shape = shape, color = containerColor, contentColor = contentColor, border = border, content = content)
    } else {
        Surface(modifier, shape = shape, color = containerColor, contentColor = contentColor, border = border, content = content)
    }
}

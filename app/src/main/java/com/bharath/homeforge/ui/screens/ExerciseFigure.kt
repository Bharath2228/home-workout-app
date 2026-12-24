package com.bharath.homeforge.ui.screens

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bharath.homeforge.domain.Exercise
import com.bharath.homeforge.domain.ExerciseFactsLibrary
import com.bharath.homeforge.domain.ExerciseFigures
import com.bharath.homeforge.domain.FigureBounds
import com.bharath.homeforge.domain.FigureRenderer
import com.bharath.homeforge.domain.Ink
import com.bharath.homeforge.domain.InkRole
import com.bharath.homeforge.domain.Vec

@Composable
private fun rememberFigure(name: String): FigureRenderer? =
    remember(name) { ExerciseFigures.forExercise(name)?.let { FigureRenderer(it, ExerciseFactsLibrary.forExercise(name)?.main.orEmpty().toSet()) } }

@Composable
private fun inkColors(): Map<InkRole, Color> {
    val scheme = MaterialTheme.colorScheme
    return mapOf(
        InkRole.BODY to scheme.onSurface,
        // Solid, not see-through, so overlapping limbs don't show darker joints.
        InkRole.BODY_FAR to scheme.onSurface.copy(alpha = 0.4f).compositeOver(scheme.surfaceVariant),
        InkRole.WORKING to scheme.primary,
        InkRole.WEIGHT to scheme.secondary,
        InkRole.SCENERY to scheme.outline,
    )
}

/** The exercise moving through its positions. Stands still if animations are turned off on the phone. */
@Composable
fun AnimatedExerciseFigure(name: String, modifier: Modifier = Modifier) {
    val figure = rememberFigure(name) ?: return
    val colors = inkColors()
    val described = modifier.semantics { contentDescription = "Drawing of $name" }
    if (figure.isStill || !ValueAnimator.areAnimatorsEnabled()) {
        val ink = remember(figure) { figure.still() }
        Canvas(described) { drawFigure(ink, figure.bounds, colors) }
        return
    }
    val loopMillis = remember(name) { ExerciseFigures.forExercise(name)?.let { it.poses.size * it.stepMillis } ?: 1300 }
    val time by rememberInfiniteTransition(label = "exercise").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(loopMillis, easing = LinearEasing)),
        label = "position",
    )
    Canvas(described) { drawFigure(figure.frame(time), figure.bounds, colors) }
}

/** A small still picture for lists. The name is always next to it, so screen readers skip it. */
@Composable
fun ExerciseThumbnail(exercise: Exercise, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val figure = rememberFigure(exercise.name)
    val colors = inkColors()
    Box(
        modifier
            .size(size)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
            .padding(6.dp),
    ) {
        if (figure != null) {
            val ink = remember(figure) { figure.still() }
            Canvas(Modifier.matchParentSize()) { drawFigure(ink, figure.bounds, colors) }
        }
    }
}

private fun DrawScope.drawFigure(ink: List<Ink>, bounds: FigureBounds, colors: Map<InkRole, Color>) {
    val width = bounds.right - bounds.left
    val height = bounds.top - bounds.bottom
    val scale = minOf(size.width / width, size.height / height)
    val left = (size.width - width * scale) / 2 - bounds.left * scale
    val bottom = (size.height + height * scale) / 2 + bounds.bottom * scale
    fun place(point: Vec) = Offset(left + point.x * scale, bottom - point.y * scale)

    ink.forEach {
        val color = colors.getValue(it.role)
        when (it) {
            is Ink.Dot -> drawCircle(color, it.radius * scale, place(it.center))
            is Ink.Stroke -> drawLine(color, place(it.from), place(it.to), it.width * scale, StrokeCap.Round)
        }
    }
}

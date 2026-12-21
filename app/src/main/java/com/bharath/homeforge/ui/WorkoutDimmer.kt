package com.bharath.homeforge.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay

/** Window brightness while dimmed (0 to 1). Low enough to save battery, still readable at a glance. */
const val DIM_BRIGHTNESS = 0.04f

/**
 * While [active] (a workout is running) keeps the screen on, and dims it after [dimAfterSeconds] without a touch
 * (0 never dims).
 * Any touch restores full brightness. Changing [wakeKey] (for example when the rest timer ends) also wakes it.
 * Touches are observed without being consumed, so the first tap still reaches the button under it.
 */
@Composable
fun WorkoutDimmer(active: Boolean, dimAfterSeconds: Int, wakeKey: Any?, content: @Composable () -> Unit) {
    val view = LocalView.current
    var lastTouch by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var dimmed by remember { mutableStateOf(false) }

    DisposableEffect(active) {
        view.keepScreenOn = active
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(wakeKey) { lastTouch = SystemClock.elapsedRealtime() }

    // Dialogs are separate windows whose touches never reach us, so stay bright while one has focus.
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(active, focused, dimAfterSeconds, lastTouch) {
        dimmed = false
        if (!active || !focused || dimAfterSeconds <= 0) return@LaunchedEffect
        delay(dimAfterSeconds * 1000L)
        dimmed = true
    }

    val window = view.context.findActivity()?.window
    DisposableEffect(window, dimmed) {
        fun setBrightness(value: Float) {
            window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = value } }
        }
        setBrightness(if (dimmed) DIM_BRIGHTNESS else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        onDispose { setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }

    Box(
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    lastTouch = SystemClock.elapsedRealtime()
                }
            }
        },
    ) {
        content()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

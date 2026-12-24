package com.bharath.homeforge.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.provider.Settings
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay

/** Brightest a dimmed screen may be (0 to 1), for when the phone itself is set very bright. */
private const val MAX_DIMMED = 0.04f

/** Share of the phone's own brightness that is left while dimmed. */
private const val DIMMED_SHARE = 0.35f

/** Black laid over the app while dimmed. Dark pixels cost an OLED screen less. */
private const val SHADE = 0.35f

/** Nobody has touched the phone or finished a rest for this long: let it switch the screen off as usual. */
private const val KEEP_ON_MILLIS = 10 * 60_000L

/**
 * While [active] (a workout is running) dims the screen after [dimAfterSeconds] without a touch (0 never dims).
 * With [keepOn] the screen also stays on, until nothing has happened for ten minutes.
 * Any touch restores full brightness. Changing [wakeKey] (for example when the rest timer ends) also wakes it.
 * Touches are observed without being consumed, so the first tap still reaches the button under it.
 */
@Composable
fun WorkoutDimmer(active: Boolean, keepOn: Boolean, dimAfterSeconds: Int, wakeKey: Any?, content: @Composable () -> Unit) {
    val view = LocalView.current
    var lastTouch by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var dimmed by remember { mutableStateOf(false) }
    var forgotten by remember { mutableStateOf(false) }

    LaunchedEffect(wakeKey) { lastTouch = SystemClock.elapsedRealtime() }

    LaunchedEffect(active, lastTouch) {
        forgotten = false
        if (!active) return@LaunchedEffect
        delay(KEEP_ON_MILLIS)
        forgotten = true
    }
    val screenOn = active && keepOn && !forgotten
    DisposableEffect(screenOn) {
        view.keepScreenOn = screenOn
        onDispose { view.keepScreenOn = false }
    }

    // A dialog is its own window and its touches don't reach us, so never dim behind one.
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
        setBrightness(if (dimmed) dimmedBrightness(view.context) else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE)
        onDispose { setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }

    Box(
        Modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastTouch = SystemClock.elapsedRealtime()
                    }
                }
            }
            .drawWithContent {
                drawContent()
                if (dimmed) drawRect(Color.Black.copy(alpha = SHADE))
            },
    ) {
        content()
    }
}

/**
 * Always darker than the phone is now. A fixed value doesn't work: indoors a phone often runs at 2 or 3%
 * brightness, so a fixed 4% made the screen brighter.
 */
private fun dimmedBrightness(context: Context): Float {
    val now = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 255) / 255f
    return (now * DIMMED_SHARE).coerceIn(0f, MAX_DIMMED)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

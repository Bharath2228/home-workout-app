package com.bharath.homeforge.ui.theme

import android.app.Activity
import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.bharath.homeforge.data.ThemeMode

/**
 * HomeForge colours: deep pine for actions, brass for time (rest, warm-up, streaks), slate blue for information.
 * Neutrals carry a slight green so cards, text and accents belong together in both themes.
 */
object ForgePalette {
    /** Finished work. Readable as an icon on every surface in both themes, with white on top of it. */
    val Success = Color(0xFF23875E)
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7BDCB5),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF14392D),
    onPrimaryContainer = Color(0xFFC4F3DF),
    secondary = Color(0xFFE6B65C),
    onSecondary = Color(0xFF3A2600),
    secondaryContainer = Color(0xFF362A10),
    onSecondaryContainer = Color(0xFFF9E2B2),
    tertiary = Color(0xFF9CC8E6),
    onTertiary = Color(0xFF08334C),
    tertiaryContainer = Color(0xFF172E3D),
    onTertiaryContainer = Color(0xFFD0E8F7),
    background = Color(0xFF0B100E),
    onBackground = Color(0xFFEAF1ED),
    surface = Color(0xFF0B100E),
    onSurface = Color(0xFFEAF1ED),
    surfaceVariant = Color(0xFF151C19),
    onSurfaceVariant = Color(0xFFA2B2AA),
    surfaceContainerLowest = Color(0xFF080C0A),
    surfaceContainerLow = Color(0xFF151C19),
    surfaceContainer = Color(0xFF151C19),
    surfaceContainerHigh = Color(0xFF1A2320),
    surfaceContainerHighest = Color(0xFF222D28),
    outline = Color(0xFF33413A),
    outlineVariant = Color(0xFF26312C),
    error = Color(0xFFFF9A8F),
    onError = Color(0xFF5F120B),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E5C45),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EADF),
    onPrimaryContainer = Color(0xFF07382A),
    secondary = Color(0xFF835500),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E7C6),
    onSecondaryContainer = Color(0xFF452D00),
    tertiary = Color(0xFF2C5B7A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE9F2),
    onTertiaryContainer = Color(0xFF143448),
    background = Color(0xFFF3F6F4),
    onBackground = Color(0xFF13201B),
    surface = Color(0xFFF3F6F4),
    onSurface = Color(0xFF13201B),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF56665E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE8EEEA),
    outline = Color(0xFFC6D1CB),
    outlineVariant = Color(0xFFDFE6E2),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val ForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val baseline = Typography()

private val ForgeTypography = Typography(
    headlineLarge = baseline.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    headlineMedium = baseline.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = baseline.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = baseline.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = baseline.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    titleSmall = baseline.titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    labelLarge = baseline.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    labelMedium = baseline.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    labelSmall = baseline.labelSmall.copy(letterSpacing = 0.sp),
    bodyLarge = baseline.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = baseline.bodyMedium.copy(letterSpacing = 0.sp),
    bodySmall = baseline.bodySmall.copy(letterSpacing = 0.sp),
)

/** Condensed scoreboard numerals. Fixed-width digits keep a running clock from jittering. */
private val Numerals = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))

private fun readout(size: Int) = TextStyle(
    fontFamily = Numerals,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    fontFeatureSettings = "tnum",
)

val ReadoutTextStyleLarge = readout(44)
val ReadoutTextStyle = readout(34)
val ReadoutTextStyleMedium = readout(24)
val ReadoutTextStyleSmall = readout(20)

@Composable
fun HomeForgeTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    SideEffect {
        // The system bars follow the phone's own setting unless told about a theme chosen in the app.
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = ForgeTypography,
        shapes = ForgeShapes,
        content = content,
    )
}

package com.gerardo.wurf.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val WurfGreen = Color(0xFF3DDB84)
val WurfGreenDark = Color(0xFF0E8F4E)
val WurfCoral = Color(0xFFFF8A7A)
val Ink = Color(0xFF0B0B0D)
val InkSurface = Color(0xFF141418)
val InkSurfaceHigh = Color(0xFF1D1D23)
val TextLight = Color(0xFFF3F3F5)
val TextMuted = Color(0xFF9C9CA8)
val OutlineDark = Color(0xFF2B2B33)

data class AccentPalette(
    val id: String,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color
)

val WurfAccents = listOf(
    AccentPalette(
        "green",
        Color(0xFF3DDB84), Color(0xFF06210F), Color(0xFF103725), Color(0xFFB7F6D2),
        Color(0xFF0E8F4E), Color.White, Color(0xFFD3F5E1), Color(0xFF04331B)
    ),
    AccentPalette(
        "blue",
        Color(0xFF5AA9FF), Color(0xFF04121F), Color(0xFF102A46), Color(0xFFCBE4FF),
        Color(0xFF1565C0), Color.White, Color(0xFFD6E8FF), Color(0xFF06264A)
    ),
    AccentPalette(
        "violet",
        Color(0xFFB388FF), Color(0xFF16062B), Color(0xFF2A1B3D), Color(0xFFE9D7FF),
        Color(0xFF6A1B9A), Color.White, Color(0xFFEEDBFF), Color(0xFF2A003D)
    ),
    AccentPalette(
        "orange",
        Color(0xFFFFB86B), Color(0xFF241004), Color(0xFF3A2310), Color(0xFFFFE0C2),
        Color(0xFFC75B00), Color.White, Color(0xFFFFE2C7), Color(0xFF3A1A00)
    ),
    AccentPalette(
        "pink",
        Color(0xFFFF8AB3), Color(0xFF24060F), Color(0xFF3A1225), Color(0xFFFFD3E3),
        Color(0xFFB0004E), Color.White, Color(0xFFFFD9E6), Color(0xFF3A0019)
    )
)

fun accentPalette(id: String): AccentPalette =
    WurfAccents.firstOrNull { it.id == id } ?: WurfAccents.first()

private fun darkColors(accent: AccentPalette) = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = accent.darkOnPrimary,
    primaryContainer = accent.darkContainer,
    onPrimaryContainer = accent.darkOnContainer,
    secondary = WurfCoral,
    onSecondary = Color(0xFF2B0A05),
    secondaryContainer = Color(0xFF3A1A15),
    onSecondaryContainer = Color(0xFFFFD6CF),
    background = Ink,
    onBackground = TextLight,
    surface = Ink,
    onSurface = TextLight,
    surfaceVariant = InkSurfaceHigh,
    onSurfaceVariant = TextMuted,
    surfaceContainer = InkSurface,
    surfaceContainerHigh = InkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF26262D),
    outline = OutlineDark,
    outlineVariant = Color(0xFF222228),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2A0606)
)

private fun lightColors(accent: AccentPalette) = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = accent.lightOnPrimary,
    primaryContainer = accent.lightContainer,
    onPrimaryContainer = accent.lightOnContainer,
    secondary = Color(0xFFC2452F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD2),
    onSecondaryContainer = Color(0xFF3A0A02),
    background = Color(0xFFF7F7F4),
    onBackground = Color(0xFF15151A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF15151A),
    surfaceVariant = Color(0xFFEDEDE9),
    onSurfaceVariant = Color(0xFF5A5A66),
    surfaceContainer = Color(0xFFF1F1EE),
    surfaceContainerHigh = Color(0xFFE9E9E6),
    surfaceContainerHighest = Color(0xFFE1E1DE),
    outline = Color(0xFFC9C9C4),
    outlineVariant = Color(0xFFE2E2DD),
    error = Color(0xFFB3261E),
    onError = Color.White
)

val WurfTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.5.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.3.sp)
)

@Composable
fun WurfTheme(
    theme: String = "dark",
    accentId: String = "green",
    content: @Composable () -> Unit
) {
    val dark = when (theme) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val accent = accentPalette(accentId)
    val view = LocalView.current
    val context = LocalContext.current
    SideEffect {
        val activity = context.findActivity() ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
    MaterialTheme(
        colorScheme = if (dark) darkColors(accent) else lightColors(accent),
        typography = WurfTypography,
        content = content
    )
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

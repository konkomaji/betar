package app.betar.comm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Betar's design system entry point (redesign 2026-12-04, DESIGN-PHILOSOPHY.md §5). Light and
 * dark, each with a sunlight / high-contrast variant for outdoor glare. No dynamic (wallpaper)
 * colour: the accent green carries meaning (signal, primary action), so it must not change.
 *
 * Stable Material 3, not Material 3 Expressive (that needs the 1.5.0-alpha artifact, AGP 9.1.0
 * and compileSdk 37). Spring motion is set per component with `spring(...)`.
 */
@Composable
fun BetarTheme(
    darkTheme: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        darkTheme && highContrast -> betarDarkHighContrastColorScheme()
        darkTheme -> betarDarkColorScheme()
        highContrast -> betarLightHighContrastColorScheme()
        else -> betarLightColorScheme()
    }
    val extendedColors = if (darkTheme) DarkBetarExtendedColors else LightBetarExtendedColors

    CompositionLocalProvider(LocalBetarExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = BetarShapes,
            typography = BetarTypography,
            content = content,
        )
    }
}

/** Shorthand for the two roles [androidx.compose.material3.ColorScheme] has no slot for. */
object BetarColors {
    val extended: BetarExtendedColors
        @Composable get() = LocalBetarExtendedColors.current
}

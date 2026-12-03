package app.betar.comm.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Redesign palette, 2026-12-04. Values come from the approved HTML preview
// (local/design-2026-12-02/preview/styles.css, `.light` / `.dark` tokens) and
// DESIGN-PHILOSOPHY.md §5.1. Replaces the Civic Calm sage-and-cream palette.
//
// Rules carried over from Civic Calm:
// - Accent green means "the app" (buttons, active tab, links). It is never the only signal for
//   state; a shape, icon or word always comes with it.
// - Danger red is for destructive actions and panic wipe only.
// - Warning amber is for "unverified" and caution notes.

// ---- light ----
private val Accent = Color(0xFF0A7A5A)
private val AccentSoft = Color(0xFFE2F2EB)
private val Bg = Color(0xFFFFFFFF)
private val BgGrouped = Color(0xFFF2F2F7)   // grouped-list background (You, settings)
private val Fill = Color(0xFFEFEFF4)        // chips, inputs, pills
private val Fill2 = Color(0xFFE5E5EA)
private val Text1 = Color(0xFF0B0B0C)
private val Text2 = Color(0xFF6C6C70)
private val Text3 = Color(0xFFAEAEB2)
private val Separator = Color(0x3D3C3C43)   // rgba(60,60,67,.24)
private val Relay = Color(0xFF4F5BD5)
private val YouOrange = Color(0xFFB4500B)
private val Warn = Color(0xFFA15C00)
private val WarnSoft = Color(0xFFFFF1DC)
private val Danger = Color(0xFFD7322C)
private val DangerSoft = Color(0xFFFDEBEA)

// ---- dark ----
private val AccentD = Color(0xFF3DD9A4)
private val OnAccentD = Color(0xFF03261B)
private val AccentSoftD = Color(0xFF0F2E25)
private val BgD = Color(0xFF000000)
private val CellD = Color(0xFF1C1C1E)
private val Fill2D = Color(0xFF2C2C2E)
private val Text2D = Color(0xFF98989F)
private val Text3D = Color(0xFF5A5A5F)
private val SeparatorD = Color(0x8C545458)  // rgba(84,84,88,.55)
private val RelayD = Color(0xFF8F98FF)
private val YouOrangeD = Color(0xFFFF9F4A)
private val WarnD = Color(0xFFF5B83D)
private val WarnSoftD = Color(0xFF33260A)
private val DangerD = Color(0xFFFF6961)
private val DangerSoftD = Color(0xFF3A1715)

fun betarLightColorScheme() = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Accent,
    secondary = Text2,
    onSecondary = Color.White,
    secondaryContainer = Fill,
    onSecondaryContainer = Text1,
    tertiary = Relay,
    onTertiary = Color.White,
    background = Bg,
    onBackground = Text1,
    surface = Bg,
    onSurface = Text1,
    surfaceVariant = Fill,
    onSurfaceVariant = Text2,
    surfaceContainerLowest = Bg,
    surfaceContainerLow = BgGrouped,
    surfaceContainer = Fill,
    surfaceContainerHigh = Fill2,
    surfaceContainerHighest = Fill2,
    outline = Text3,
    outlineVariant = Separator,
    error = Danger,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = Danger,
    scrim = Color(0x47000000),
)

fun betarDarkColorScheme() = darkColorScheme(
    primary = AccentD,
    onPrimary = OnAccentD,
    primaryContainer = AccentSoftD,
    onPrimaryContainer = AccentD,
    secondary = Text2D,
    onSecondary = BgD,
    secondaryContainer = CellD,
    onSecondaryContainer = Color.White,
    tertiary = RelayD,
    onTertiary = BgD,
    background = BgD,
    onBackground = Color.White,
    surface = BgD,
    onSurface = Color.White,
    surfaceVariant = CellD,
    onSurfaceVariant = Text2D,
    surfaceContainerLowest = BgD,
    surfaceContainerLow = BgD,
    surfaceContainer = CellD,
    surfaceContainerHigh = Fill2D,
    surfaceContainerHighest = Fill2D,
    outline = Text3D,
    outlineVariant = SeparatorD,
    error = DangerD,
    onError = BgD,
    errorContainer = DangerSoftD,
    onErrorContainer = DangerD,
    scrim = Color(0x80000000),
)

// Sunlight / high-contrast variants for outdoor glare (Appearance > Sunlight mode). Derived by
// pushing text and accent to maximum contrast; not a separate designed palette.
fun betarLightHighContrastColorScheme() = betarLightColorScheme().copy(
    primary = Color(0xFF00573F),
    onSurface = Color.Black,
    onBackground = Color.Black,
    onSurfaceVariant = Color(0xFF3C3C40),
    outline = Color(0xFF6C6C70),
)

fun betarDarkHighContrastColorScheme() = betarDarkColorScheme().copy(
    primary = Color(0xFF7DF0C6),
    onSurfaceVariant = Color(0xFFC7C7CC),
    outline = Color(0xFF98989F),
)

/**
 * Roles the design needs that Material 3's [androidx.compose.material3.ColorScheme] has no slot
 * for. Field names are kept from the Civic Calm version so call sites did not change:
 * `emergency` is now the danger red, `connected` is now the accent green.
 */
@Immutable
data class BetarExtendedColors(
    val emergency: Color,
    val onEmergency: Color,
    val emergencyContainer: Color,
    val onEmergencyContainer: Color,
    val connected: Color,
    val onConnected: Color,
    val connectedContainer: Color,
    val onConnectedContainer: Color,
    /** Posts and peers that arrived through an internet relay (vs. the nearby mesh). */
    val relay: Color,
    /** The user's own name in feeds and threads. */
    val you: Color,
    val warning: Color,
    val warningContainer: Color,
    /** Grouped-list page background (You, settings). Cells sit on it in [surface]. */
    val groupedBackground: Color,
    /** Grouped-list cell. */
    val cell: Color,
    val separator: Color,
)

val LightBetarExtendedColors = BetarExtendedColors(
    emergency = Danger,
    onEmergency = Color.White,
    emergencyContainer = DangerSoft,
    onEmergencyContainer = Danger,
    connected = Accent,
    onConnected = Color.White,
    connectedContainer = AccentSoft,
    onConnectedContainer = Accent,
    relay = Relay,
    you = YouOrange,
    warning = Warn,
    warningContainer = WarnSoft,
    groupedBackground = BgGrouped,
    cell = Bg,
    separator = Separator,
)

val DarkBetarExtendedColors = BetarExtendedColors(
    emergency = DangerD,
    onEmergency = BgD,
    emergencyContainer = DangerSoftD,
    onEmergencyContainer = DangerD,
    connected = AccentD,
    onConnected = OnAccentD,
    connectedContainer = AccentSoftD,
    onConnectedContainer = AccentD,
    relay = RelayD,
    you = YouOrangeD,
    warning = WarnD,
    warningContainer = WarnSoftD,
    groupedBackground = BgD,
    cell = CellD,
    separator = SeparatorD,
)

val LocalBetarExtendedColors = staticCompositionLocalOf { LightBetarExtendedColors }

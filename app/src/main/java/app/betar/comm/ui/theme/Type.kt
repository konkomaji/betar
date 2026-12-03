package app.betar.comm.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Geist (Vercel, SIL OFL 1.1), chosen by the owner 2026-12-04. It is bundled in the APK, never
 * fetched at runtime: Betar must work with no internet and must not call a font CDN.
 * See [BetarFontFamily] in Fonts.kt for where the file comes from.
 *
 * Sizes follow Instagram on Android (DESIGN-PHILOSOPHY.md §5.2). They are measured from the
 * Instagram app, not taken from a published spec. All sizes are sp, so the system font size
 * setting scales them; there is no in-app text-size control.
 *
 * Tracking: Geist reads best slightly tight. Body -0.004em, headings -0.024em.
 */
private val Body = (-0.004).em
private val Heading = (-0.024).em

// Labels and single-line UI text: center the glyphs in the line box and trim the font's extra
// leading above the first line and below the last, so padding around a button label or tab
// label matches what you see. Same idea as CSS `text-box: trim-both cap alphabetic`.
private val Tight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
// Running text keeps its leading on both ends so paragraphs space normally.
private val Running = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: TextUnit,
    lineStyle: LineHeightStyle,
) = TextStyle(
    fontFamily = BetarFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking,
    lineHeightStyle = lineStyle,
    platformStyle = NoFontPadding,
)

val BetarTypography = Typography(
    // Welcome screen wordmark and hero numbers only.
    displayLarge = style(44, 48, FontWeight.Bold, Heading, Tight),
    displayMedium = style(36, 40, FontWeight.Bold, Heading, Tight),
    displaySmall = style(32, 38, FontWeight.Bold, Heading, Tight),
    // Large screen title (Feed area name, Chats, You).
    headlineLarge = style(28, 34, FontWeight.Bold, Heading, Tight),
    headlineMedium = style(24, 30, FontWeight.Bold, Heading, Tight),
    // Sheet and card titles.
    headlineSmall = style(20, 26, FontWeight.Bold, Heading, Tight),
    // Top bar title (when the large title has scrolled away).
    titleLarge = style(16, 22, FontWeight.SemiBold, Body, Tight),
    // Section titles.
    titleMedium = style(17, 22, FontWeight.SemiBold, Heading, Tight),
    // Names, emphasis.
    titleSmall = style(15, 20, FontWeight.SemiBold, Body, Tight),
    // List row titles, chat bubbles.
    bodyLarge = style(15, 21, FontWeight.Normal, Body, Running),
    // Post text, body copy.
    bodyMedium = style(14, 20, FontWeight.Normal, Body, Running),
    // Secondary lines, metadata.
    bodySmall = style(13, 18, FontWeight.Normal, Body, Running),
    // Buttons (15sp; full-width buttons may use 16sp via copy()).
    labelLarge = style(15, 20, FontWeight.SemiBold, Body, Tight),
    // Tab labels, chips.
    labelMedium = style(12, 16, FontWeight.Medium, 0.em, Tight),
    // Captions, timestamps.
    labelSmall = style(12, 16, FontWeight.Normal, Body, Tight),
)

/** IDs like `#K7Q2XA` are set in monospace so similar characters can't be confused. */
val BetarMono = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    letterSpacing = 0.04.em,
)

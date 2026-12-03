package app.betar.comm.ui.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * Geist variable font, bundled as res/font/geist.ttf (SIL OFL 1.1, from the google/fonts repo,
 * ofl/geist/Geist[wght].ttf, ~165 KB). Until that file is vendored this falls back to the
 * system sans so the app still builds; [BetarTypography] already carries Geist's sizes and
 * tracking.
 */
val BetarFontFamily: FontFamily = FontFamily.Default

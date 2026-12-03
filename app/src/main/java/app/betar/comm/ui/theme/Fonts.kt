package app.betar.comm.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.betar.comm.R

/**
 * Geist variable font (SIL OFL 1.1), bundled as res/font/geist.ttf. Source: google/fonts repo,
 * ofl/geist/Geist[wght].ttf, 169,056 bytes, sha256 73894e04...1de9659, vendored 2026-12-04.
 * Licence text: res/raw/license_geist_ofl.txt, shown on the Open source licenses screen.
 *
 * One file serves every weight: each [Font] below picks a point on the `wght` axis.
 */
@OptIn(ExperimentalTextApi::class)
private fun geist(weight: FontWeight) = Font(
    resId = R.font.geist,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val BetarFontFamily: FontFamily = FontFamily(
    geist(FontWeight.Normal),
    geist(FontWeight.Medium),
    geist(FontWeight.SemiBold),
    geist(FontWeight.Bold),
)

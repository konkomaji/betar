package app.betar.comm.ui.screens.you

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.betar.comm.R
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.theme.AppearancePrefs
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.ThemeMode

/**
 * Appearance (redesign 2026-12-04): three small phone previews to pick Light, Dark or Follow
 * phone, and the Sunlight mode switch. Reads and writes [AppearancePrefs], which MainActivity
 * feeds into [app.betar.comm.ui.theme.BetarTheme].
 */
@Composable
fun AppearanceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = AppearancePrefs.themeMode
    Column(modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).verticalScroll(rememberScrollState())) {
        SectionHeader("Theme", inset = true)
        GroupedCard {
            Row(Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                ThemeChoice(stringResource(R.string.you_appearance_light), ThemePreview.Light, current == ThemeMode.Light) {
                    AppearancePrefs.setThemeMode(context, ThemeMode.Light)
                }
                ThemeChoice(stringResource(R.string.you_appearance_dark), ThemePreview.Dark, current == ThemeMode.Dark) {
                    AppearancePrefs.setThemeMode(context, ThemeMode.Dark)
                }
                ThemeChoice(stringResource(R.string.you_appearance_follow_system), ThemePreview.Split, current == ThemeMode.FollowSystem) {
                    AppearancePrefs.setThemeMode(context, ThemeMode.FollowSystem)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        GroupedCard {
            ListRow(
                stringResource(R.string.you_appearance_sunlight_title),
                icon = Icons.Rounded.WbSunny,
                iconColor = Color(0xFFFF9500),
                trailing = { Switch(checked = AppearancePrefs.sunlightMode, onCheckedChange = { AppearancePrefs.setSunlightMode(context, it) }) },
            )
        }
        Text(
            stringResource(R.string.you_appearance_sunlight_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
        )
        Text(
            "Text size follows your phone's font size setting.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp),
        )
    }
}

private enum class ThemePreview { Light, Dark, Split }

@Composable
private fun ThemeChoice(label: String, preview: ThemePreview, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val light = Color(0xFFF2F2F7); val dark = Color(0xFF000000)
        val bg = when (preview) {
            ThemePreview.Light -> Brush.linearGradient(listOf(light, light))
            ThemePreview.Dark -> Brush.linearGradient(listOf(dark, dark))
            ThemePreview.Split -> Brush.horizontalGradient(0f to light, 0.5f to light, 0.5f to dark, 1f to dark)
        }
        Box(
            Modifier
                .width(66.dp)
                .height(118.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, RoundedCornerShape(14.dp))
                .padding(9.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.8f, 0.55f, 0.7f, 0.45f).forEach { w ->
                    Box(Modifier.fillMaxWidth(w).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF8E8E93).copy(alpha = 0.55f)))
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(width = 30.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF0A7A5A)))
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
        Icon(
            if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            null,
            tint = if (selected) colors.primary else colors.outline,
            modifier = Modifier.size(22.dp),
        )
    }
}

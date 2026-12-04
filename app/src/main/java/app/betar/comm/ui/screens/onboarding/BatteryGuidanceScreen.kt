package app.betar.comm.ui.screens.onboarding

import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.OemBatteryGuidance
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.screens.chats.InlineNotice
import app.betar.comm.ui.theme.BetarColors

/**
 * Keep Betar awake (redesign 2026-12-04). Uses [OemBatteryGuidance] for the real vendor intents
 * (Xiaomi, Oppo, Vivo, realme, Samsung, OnePlus). The three steps are generic because there are
 * no per-vendor screenshots; the heading names [Build.MANUFACTURER] so it is honest about which
 * phone this is.
 */
@Composable
fun BatteryGuidanceScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).padding(vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(colors.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = colors.onPrimary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.onboarding_battery_title), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                InlineNotice(stringResource(R.string.onboarding_battery_warning), Icons.Rounded.WarningAmber, warning = true)
            }
            Text(
                stringResource(R.string.onboarding_battery_manufacturer_heading, Build.MANUFACTURER.replaceFirstChar { it.uppercase() }),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 32.dp, top = 24.dp, bottom = 8.dp),
            )
            GroupedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    listOf(R.string.onboarding_battery_step_1, R.string.onboarding_battery_step_2, R.string.onboarding_battery_step_3).forEachIndexed { i, res ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).background(colors.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                            Text(stringResource(res), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.onboarding_battery_other_phone),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            BetarButton(
                stringResource(R.string.onboarding_battery_open_settings),
                {
                    if (!OemBatteryGuidance.openVendorAutostartSettings(context)) {
                        OemBatteryGuidance.requestIgnoreBatteryOptimizations(context)
                    }
                },
                big = true,
                modifier = Modifier.fillMaxWidth(),
            )
            BetarButton(stringResource(R.string.onboarding_battery_later), onDone, style = BetarButtonStyle.Text, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

package app.betar.comm.ui.screens.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.R
import app.betar.comm.optionalOnboardingPermissions
import app.betar.comm.requiredMeshPermissions
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.IconTile
import app.betar.comm.ui.screens.chats.InlineNotice

/**
 * Before the system dialogs (redesign 2026-12-04, preview `nearby`): a rippling phone, a plain
 * title, and one row per permission saying why. The grant uses [requiredMeshPermissions] plus
 * location, the same set the mesh needs. Onboarding moves on whether or not the person allows
 * them; Your signal shows the mesh as off and lets them try again.
 */
@Composable
fun PermissionsExplainerScreen(onDone: () -> Unit) {
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onDone() }
    val accent = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "ripple")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "t")

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(170.dp)) {
                    for (i in 0 until 3) {
                        val p = (t + i / 3f) % 1f
                        drawCircle(accent.copy(alpha = (1f - p) * 0.6f), radius = size.minDimension / 2f * (0.35f + 0.65f * p), style = Stroke(2.dp.toPx()))
                    }
                }
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(accent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Smartphone, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Find people nearby", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Reason(Icons.Rounded.Devices, Color(0xFF007AFF), R.string.onboarding_permission_nearby_title, R.string.onboarding_permission_nearby_body)
                Reason(Icons.Rounded.NearMe, accent, R.string.onboarding_permission_location_title, R.string.onboarding_permission_location_body)
                Reason(Icons.Rounded.Notifications, Color(0xFFFF3B30), R.string.onboarding_permission_notifications_title, R.string.onboarding_permission_notifications_body)
            }
            Spacer(Modifier.height(20.dp))
            InlineNotice(stringResource(R.string.onboarding_permission_no_internet_note), Icons.Rounded.WifiOff)
        }
        Spacer(Modifier.height(12.dp))
        BetarButton(
            "Continue",
            { permissionLauncher.launch((requiredMeshPermissions().toSet() + optionalOnboardingPermissions()).toTypedArray()) },
            big = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Android asks you next. You can change this later in Your signal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
        )
    }
}

@Composable
private fun Reason(icon: ImageVector, color: Color, titleRes: Int, bodyRes: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(icon, color, size = 36.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

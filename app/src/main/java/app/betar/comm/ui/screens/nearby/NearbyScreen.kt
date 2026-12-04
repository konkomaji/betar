package app.betar.comm.ui.screens.nearby

import android.bluetooth.BluetoothManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.betar.comm.MeshApplication
import app.betar.comm.MeshRelayService
import app.betar.comm.R
import app.betar.comm.requiredMeshPermissions
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.components.TrustChip
import app.betar.comm.ui.components.TrustState
import app.betar.comm.ui.screens.chats.InlineNotice
import app.betar.comm.ui.theme.BetarColors
import kotlinx.coroutines.delay

/**
 * Your signal (redesign 2026-12-04, preview `network` sheet and `relays`): what this phone is
 * doing right now and what leaves it. Opens from the signal pill on every tab.
 *
 * **Real gap, stated plainly:** [MeshCoordinator][app.betar.comm.MeshCoordinator] only exposes
 * `connectedPeerCount(): Int`. There is no per-device name, signal or trust API yet, so the
 * device list ([devices]) is real state that nothing fills. The screen shows the live count and
 * the switches; the per-phone rows appear once that API exists.
 */
data class NearbyDevice(
    val id: String,
    val name: String,
    val link: String,
    val signalWord: String,
    val trust: TrustState,
    val signalBars: List<Float>,
)

@Composable
fun NearbyScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = remember { context.applicationContext as MeshApplication }
    val coordinator = remember { app.coordinator }

    val devices = remember { mutableStateListOf<NearbyDevice>() }
    var selected by remember { mutableStateOf<NearbyDevice?>(null) }

    var meshOn by remember { mutableStateOf(coordinator.isRunning()) }
    var peers by remember { mutableIntStateOf(0) }
    var relayConnected by remember { mutableStateOf(app.relayBridge.isConnected) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            meshOn = coordinator.isRunning()
            peers = if (meshOn) coordinator.connectedPeerCount() else 0
            relayConnected = app.relayBridge.isConnected
            delay(1000)
        }
    }

    val permissionNeededMessage = stringResource(R.string.nearby_permission_needed)
    val enableBluetoothFirstMessage = stringResource(R.string.nearby_enable_bluetooth_first)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        if (results.values.all { it }) {
            statusMessage = null
            ContextCompat.startForegroundService(context, MeshRelayService.startIntent(context))
        } else {
            statusMessage = permissionNeededMessage
        }
    }

    fun onMeshToggle(turnOn: Boolean) {
        if (turnOn) {
            val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
            if (bluetoothManager?.adapter?.isEnabled != true) {
                statusMessage = enableBluetoothFirstMessage
            } else {
                permissionLauncher.launch(requiredMeshPermissions())
            }
        } else {
            context.stopService(MeshRelayService.startIntent(context))
        }
    }

    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(BetarColors.extended.groupedBackground)) {
        BetarTopBar(
            title = "Your signal",
            divider = false,
            leading = { BetarButton("Done", onClose, style = BetarButtonStyle.Text) },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            SignalHero(meshOn = meshOn, peers = peers)
            Text(
                when {
                    !meshOn -> "Nearby is off. You only get posts through relays."
                    peers == 0 -> stringResource(R.string.nearby_empty_body)
                    peers == 1 -> "1 Betar phone in range. It passes posts and messages on."
                    else -> "$peers Betar phones in range. They pass posts and messages on."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
            )
            statusMessage?.let {
                Spacer(Modifier.height(14.dp))
                InlineNotice(it, Icons.Rounded.WarningAmber, warning = true, modifier = Modifier.padding(horizontal = 16.dp))
            }

            SectionHeader("What your phone does", inset = true)
            GroupedCard {
                ListRow(
                    "Nearby mesh",
                    subtitle = if (meshOn) "On. Phones near you see an anonymous signal." else "Off",
                    icon = Icons.Rounded.Bluetooth,
                    iconColor = Color(0xFF007AFF),
                    trailing = { Switch(checked = meshOn, onCheckedChange = ::onMeshToggle) },
                    divider = true,
                )
                ListRow(
                    "Relays",
                    subtitle = if (relayConnected) "Connected. Relays see your ID, timing and internet address." else "Not connected. Posts wait until any phone in the chain is online.",
                    icon = Icons.Rounded.Public,
                    iconColor = BetarColors.extended.relay,
                    divider = true,
                )
                ListRow(
                    "Analytics and tracking",
                    subtitle = "None. Betar has no server.",
                    icon = Icons.Rounded.Analytics,
                )
            }
            Text(
                stringResource(R.string.nearby_carry_for_others_body) + " Nearby uses Bluetooth and Wi-Fi Direct. It never reads your location for this.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )

            if (devices.isNotEmpty()) {
                SectionHeader("Phones in range", inset = true)
                GroupedCard {
                    devices.forEachIndexed { i, device ->
                        ListRow(
                            device.name,
                            subtitle = "${device.link} · ${device.signalWord}",
                            trailing = { SignalBars(device.signalBars) },
                            divider = i < devices.lastIndex,
                            onClick = { selected = device },
                        )
                    }
                }
            }
        }
    }

    selected?.let { device ->
        BetarSheet(onDismiss = { selected = null }) {
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Identicon(device.id, 56.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(device.name, style = MaterialTheme.typography.headlineSmall)
                        TrustChip(state = device.trust)
                    }
                }
                listOf(
                    stringResource(R.string.nearby_detail_link_label) to device.link,
                    stringResource(R.string.nearby_detail_signal_label) to device.signalWord,
                ).forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(k, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(v, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

/** Phone tile with rings that ripple out while the mesh runs. Still, with no rings, when off. */
@Composable
private fun SignalHero(meshOn: Boolean, peers: Int) {
    val accent = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "ripple")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Box(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = if (meshOn) "$peers phones nearby" else "Nearby is off" },
        contentAlignment = Alignment.Center,
    ) {
        if (meshOn) {
            Canvas(Modifier.size(200.dp)) {
                for (i in 0 until 3) {
                    val p = (t + i / 3f) % 1f
                    drawCircle(
                        accent.copy(alpha = (1f - p) * 0.55f),
                        radius = size.minDimension / 2f * (0.35f + 0.65f * p),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(if (meshOn) accent else MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Smartphone, null, tint = if (meshOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(34.dp))
            }
        }
        Text(
            if (meshOn) "$peers nearby" else "Off",
            style = MaterialTheme.typography.titleMedium,
            color = if (meshOn) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun SignalBars(levels: List<Float>) {
    Row(Modifier.height(20.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        levels.forEach { level ->
            Box(
                Modifier
                    .width(4.dp)
                    .height((20 * level).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (level >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

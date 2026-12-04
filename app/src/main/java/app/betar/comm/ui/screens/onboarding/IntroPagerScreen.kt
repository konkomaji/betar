package app.betar.comm.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoAccounts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.IconTile
import app.betar.comm.ui.theme.BetarColors

/**
 * Welcome (redesign 2026-12-04, preview `welcome` and `how`). One screen, not a pager: the
 * Relay Dots mark, the name, the tagline and three plain promises, then Get started. How Betar
 * works opens as a sheet. The function keeps its old name so the onboarding steps stay the same.
 */
@Composable
fun IntroPagerScreen(onFinished: () -> Unit) {
    var howOpen by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
        ) {
            Icon(painterResource(R.drawable.ic_relay_dots), null, tint = colors.primary, modifier = Modifier.size(76.dp))
            Column {
                Text("Betar", fontSize = 52.sp, lineHeight = 54.sp, fontWeight = FontWeight.Bold)
                Text("বেতার · \u201Cwithout wire\u201D", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            }
            Text(
                "Social and chat that keeps working, no matter who tries to shut it off.",
                style = MaterialTheme.typography.titleLarge,
            )
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Promise(Icons.Rounded.CellTower, "Reaches people nearby over Bluetooth and Wi-Fi, even with no internet.")
                Promise(Icons.Rounded.NoAccounts, "No account. No phone number. No email.")
                Promise(Icons.Rounded.Lock, "Every private chat is end-to-end encrypted.")
            }
        }
        Spacer(Modifier.height(16.dp))
        BetarButton("Get started", onFinished, big = true, modifier = Modifier.fillMaxWidth())
        BetarButton("How Betar works", { howOpen = true }, style = BetarButtonStyle.Text, modifier = Modifier.align(Alignment.CenterHorizontally))
    }

    if (howOpen) {
        BetarSheet(onDismiss = { howOpen = false }) {
            Text("How Betar works", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            HowItem(Icons.Rounded.CellTower, colors.primary, "Phone to phone", "Posts and messages hop between nearby phones over Bluetooth and Wi-Fi Direct, so they reach people you never meet.")
            HowItem(Icons.Rounded.GridView, Color(0xFF5856D6), "Areas", "Public posts belong to an area, from your block to your country. Pick one to read its feed.")
            HowItem(Icons.Rounded.Public, BetarColors.extended.relay, "Relays when anyone is online", "When any phone in the chain reaches the internet, it shares through open Nostr relays. Anyone can run one. None can switch Betar off.")
            HowItem(Icons.Rounded.Key, Color(0xFFFF9500), "Your phone is your account", "Your ID comes from a key made on this phone. Nobody can ban it. Nobody can recover it.")
            HowItem(Icons.Rounded.Groups, Color(0xFF34A0A4), "Readers add context", "No one deletes posts. People attach notes with sources, and your phone decides what to show.")
        }
    }
}

@Composable
private fun Promise(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(icon, MaterialTheme.colorScheme.primary, size = 36.dp)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HowItem(icon: ImageVector, color: Color, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        IconTile(icon, color, size = 36.dp)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

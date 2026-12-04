package app.betar.comm.ui.screens.you

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.components.LocalSignal
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SignalPill
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.BetarMono

/**
 * You (redesign 2026-12-04, preview draft 3): grouped list on the grouped background. Profile
 * header (identicon, name, #ID) with My code as the main action, then settings groups.
 *
 * The name lives in [IdentityStore], the same store onboarding writes, so the two never disagree.
 */
@Composable
fun YouHomeScreen(
    onOpenAppearance: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenMyCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = remember { context.applicationContext as MeshApplication }
    val fingerprintHex = remember { app.identity.fingerprintHex() }
    var username by remember { mutableStateOf(IdentityStore.loadOrGenerate(context)) }
    var renaming by remember { mutableStateOf(false) }
    val signal = LocalSignal.current

    LazyColumn(
        modifier = modifier.fillMaxSize().background(BetarColors.extended.groupedBackground),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) { SignalPill() }
        }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Identicon(fingerprintHex, 88.dp)
                Spacer(Modifier.height(14.dp))
                Text(username, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(
                    "#" + IdentityStore.shortIdFrom(fingerprintHex),
                    style = MaterialTheme.typography.bodyMedium.merge(BetarMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BetarButton("My code", onOpenMyCode, icon = Icons.Rounded.QrCode2)
                    BetarButton("Edit name", { renaming = true }, style = BetarButtonStyle.Gray)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
        item {
            GroupedCard {
                ListRow("Network", subtitle = "Nearby phones and relays", icon = Icons.Rounded.CellTower, iconColor = MaterialTheme.colorScheme.primary, chevron = true, divider = true, onClick = signal.onOpen)
                ListRow("My code", subtitle = "Let someone scan you in person", icon = Icons.Rounded.QrCode2, iconColor = Color(0xFF1E88C8), chevron = true, onClick = onOpenMyCode)
            }
            Spacer(Modifier.height(20.dp))
        }
        item {
            GroupedCard {
                ListRow(stringResource(R.string.you_row_appearance), icon = Icons.Rounded.Palette, iconColor = Color(0xFF5856D6), chevron = true, divider = true, onClick = onOpenAppearance)
                ListRow(stringResource(R.string.you_row_privacy), icon = Icons.Rounded.Lock, iconColor = Color(0xFF3949AB), chevron = true, onClick = onOpenPrivacy)
            }
            Spacer(Modifier.height(20.dp))
        }
        item {
            GroupedCard {
                ListRow(stringResource(R.string.documents_index_title), icon = Icons.Outlined.Description, chevron = true, onClick = onOpenDocuments)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Your ID is a fingerprint of a key made on this phone. No phone number, no email.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
            )
        }
    }

    if (renaming) {
        RenameSheet(
            current = username,
            onDismiss = { renaming = false },
            onSave = { name ->
                username = name
                IdentityStore.save(context, name)
                renaming = false
            },
        )
    }
}

@Composable
private fun RenameSheet(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft by remember { mutableStateOf(current) }
    val valid = IdentityStore.isValidUsername(draft) && draft.isNotEmpty()
    val colors = MaterialTheme.colorScheme
    BetarSheet(onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.Icon(Icons.Rounded.Person, null, tint = colors.primary)
                Text("Your name", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "Shown next to your #ID. Anyone can pick any name, so your #ID is what really identifies you.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(colors.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 8) draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                if (valid || draft.isEmpty()) "3 to 8 letters, digits, . or _" else "Use 3 to 8 letters, digits, . or _",
                style = MaterialTheme.typography.bodySmall,
                color = if (valid || draft.isEmpty()) colors.onSurfaceVariant else colors.error,
            )
            BetarButton("Save", { onSave(draft) }, enabled = valid, big = true)
        }
    }
}

package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SheetGroup
import app.betar.comm.ui.theme.BetarColors

/** New chat sheet (redesign 2026-12-04, preview `newchat`): scan a code, start or join a private
 *  group, join a channel. Each row has a spoken label and a one-line reason. */
@Composable
fun NewConversationSheet(
    onDismiss: () -> Unit,
    onScanCode: () -> Unit,
    onJoinChannelByName: () -> Unit,
    onCreateGroup: () -> Unit,
) {
    BetarSheet(onDismiss = onDismiss) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("New chat", style = MaterialTheme.typography.headlineSmall)
            CircleIconButton(Icons.Rounded.Close, "Close", onDismiss)
        }
        SheetGroup {
            ListRow(
                "Scan a code",
                subtitle = "Add someone standing next to you",
                icon = Icons.Rounded.QrCodeScanner,
                iconColor = MaterialTheme.colorScheme.primary,
                divider = true,
                onClick = { onDismiss(); onScanCode() },
            )
            ListRow(
                "Private group",
                subtitle = "Start one, or join with an invite",
                icon = Icons.Rounded.GroupAdd,
                iconColor = Color(0xFF5856D6),
                divider = true,
                onClick = { onDismiss(); onCreateGroup() },
            )
            ListRow(
                "Join a channel",
                subtitle = "Open to anyone with the passphrase",
                icon = Icons.Rounded.Tag,
                iconColor = BetarColors.extended.relay,
                onClick = { onDismiss(); onJoinChannelByName() },
            )
        }
    }
}

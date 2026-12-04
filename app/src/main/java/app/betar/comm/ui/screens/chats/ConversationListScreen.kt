package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.Contact
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.DeliveryGlyph
import app.betar.comm.ui.components.DeliveryState
import app.betar.comm.ui.components.EmptyState
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.components.LargeTitleHeader
import app.betar.comm.ui.components.relativeTime
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarColors
import kotlinx.coroutines.delay

/**
 * Chats list (redesign 2026-12-04, preview draft 3). Large title, signal pill and New chat in the
 * header (no FAB). Rows: identicon, short ID, last message with its delivery glyph, time. Direct
 * contacts only for now; joined channels and groups own their polling in their own screens.
 */
@Composable
fun ConversationListScreen(
    onOpenDirect: (Contact) -> Unit,
    onOpenNewConversation: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val direct = app.directMessenger

    LaunchedEffect(Unit) {
        while (true) {
            direct.pollForNewEnvelopes()
            delay(1500)
        }
    }

    // Newest conversation first; contacts with no messages yet go last.
    val contacts = direct.contacts.sortedByDescending { it.messages.lastOrNull()?.timestampSeconds ?: Long.MIN_VALUE }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            LargeTitleHeader(title = "Chats") {
                CircleIconButton(Icons.Rounded.EditNote, "New chat", onOpenNewConversation, tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (contacts.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.QrCodeScanner,
                    title = stringResource(R.string.chats_empty_title),
                    body = stringResource(R.string.chats_empty_body) + "\n\n" + stringResource(R.string.chats_empty_cta),
                ) { BetarButton("Start a chat", onOpenNewConversation, style = BetarButtonStyle.Tonal) }
            }
        } else {
            items(contacts, key = { it.fingerprintHex }) { contact ->
                ConversationRow(contact = contact, onClick = { onOpenDirect(contact) })
            }
        }
    }
}

@Composable
private fun ConversationRow(contact: Contact, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val lastMessage = contact.messages.lastOrNull()
    val deliveryState = lastMessage?.let {
        if (it.fromMe) DeliveryState.Travelling else DeliveryState.Delivered
    } ?: DeliveryState.Waiting
    val verified = TrustStore.isVerified(contact.fingerprintHex)

    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Identicon(contact.fingerprintHex, 52.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "#" + IdentityStore.shortIdFrom(contact.fingerprintHex),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                    if (verified) {
                        Icon(Icons.Rounded.Verified, "Met in person", tint = colors.primary, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (lastMessage != null) {
                        Text(relativeTime(lastMessage.timestampSeconds), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (lastMessage?.fromMe == true) DeliveryGlyph(deliveryState, size = 15.dp)
                    Text(
                        when {
                            lastMessage == null -> stringResource(R.string.chats_row_no_messages_yet)
                            lastMessage.location != null -> "Shared a location"
                            else -> lastMessage.text
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator, modifier = Modifier.padding(start = 80.dp))
    }
}

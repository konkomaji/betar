package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.location.LocationHelper
import app.betar.comm.messaging.ContactStatus
import app.betar.comm.messaging.DirectChatMessage
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.DeliveryState
import app.betar.comm.ui.components.DeliveryStateIndicator
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.PillShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Direct thread (redesign 2026-12-04). Instagram-style header: back, identicon, short ID and a
 * trust line. Unverified contacts get an amber banner with a Verify button (DESIGN-BRIEF.md §9
 * screen 11). Long-press a bubble for Copy / Resend / Delete for me (screen 17).
 */
@Composable
fun DirectConversationScreen(fingerprintHex: String, onBack: () -> Unit, onVerify: (() -> Unit)? = null) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val direct = app.directMessenger
    val contact = remember(fingerprintHex) { direct.contacts.find { it.fingerprintHex == fingerprintHex } }
        ?: return
    val verified = TrustStore.isVerified(fingerprintHex)
    var draft by remember { mutableStateOf("") }
    var locationShareOpen by remember { mutableStateOf(false) }
    var locationSending by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val appContext = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        while (true) {
            direct.pollForNewEnvelopes()
            delay(1200)
        }
    }
    // Keep the newest message in view as messages arrive.
    LaunchedEffect(contact.messages.size) {
        if (contact.messages.isNotEmpty()) listState.animateScrollToItem(contact.messages.lastIndex)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // Header
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back to Chats", onBack, tint = colors.primary, filled = false)
            Identicon(fingerprintHex, 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("#" + IdentityStore.shortIdFrom(fingerprintHex), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (verified) Icon(Icons.Rounded.Verified, null, tint = colors.primary, modifier = Modifier.size(13.dp))
                    Text(
                        when {
                            contact.status != ContactStatus.CONNECTED -> "Setting up a secure line…"
                            verified -> "Met in person"
                            else -> "Not verified yet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (verified) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)

        if (!verified) {
            Row(
                Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(BetarColors.extended.warningContainer)
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.GppMaybe, null, tint = BetarColors.extended.warning, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.chats_unverified_banner), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (onVerify != null) BetarButton("Verify", onVerify, style = BetarButtonStyle.Gray, small = true)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Text(stringResource(R.string.chats_verified_banner), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            items(contact.messages) { message -> MessageBubble(message) }
        }

        if (locationShareOpen) {
            LocationShareConfirmBar(
                sending = locationSending,
                onCancel = { locationShareOpen = false },
                onConfirm = {
                    locationSending = true
                    coroutineScope.launch {
                        val location = LocationHelper.getOneShotLocation(appContext)
                        if (location != null) {
                            direct.sendLocation(contact, location)
                        }
                        locationSending = false
                        locationShareOpen = false
                    }
                },
            )
        } else {
            Composer(
                draft = draft,
                onDraft = { draft = it },
                onShareLocation = { locationShareOpen = true },
                onSend = {
                    direct.sendMessage(contact, draft)
                    draft = ""
                },
            )
        }
    }
}

/** Pill message field with a one-shot location button on the left and a round Send on the right.
 *  The location share is explicitly once, never live: the confirm bar says so in words. */
@Composable
private fun Composer(draft: String, onDraft: (String) -> Unit, onShareLocation: () -> Unit, onSend: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surfaceContainer)
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(Icons.Outlined.LocationOn, "Share my location once", onShareLocation, tint = colors.primary, filled = false)
            Box(Modifier.weight(1f).padding(vertical = 11.dp)) {
                if (draft.isEmpty()) Text(stringResource(R.string.message_label), style = MaterialTheme.typography.bodyLarge, color = colors.outline)
                BasicTextField(
                    value = draft,
                    onValueChange = onDraft,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val canSend = draft.isNotBlank()
        Box(
            Modifier
                .size(44.dp)
                .clip(PillShape)
                .background(if (canSend) colors.primary else colors.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            CircleIconButton(
                Icons.AutoMirrored.Rounded.Send,
                stringResource(R.string.action_send),
                { if (canSend) onSend() },
                tint = if (canSend) colors.onPrimary else colors.outline,
                filled = false,
            )
        }
    }
}

/**
 * One-shot location share, wired for real 2026-11-01: a [LocationHelper] read plus
 * [DirectMessenger.sendLocation]'s encrypted one-shot payload (see `DirectMessaging.kt`'s class
 * doc for the wire format). If the read fails (no permission, no provider available, timeout),
 * this closes without sending anything rather than showing a fake/blank location, same
 * fail-gracefully pattern every other optional-hardware path in this codebase follows; it does
 * not currently show the user a distinct "that failed" message versus "you cancelled," a real
 * small UX gap left for a follow-up rather than over-building error handling for a first pass.
 */
@Composable
private fun LocationShareConfirmBar(sending: Boolean, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
        Text(
            if (sending) "Getting your location…" else "Share your location once? It is sent one time, not as a live position.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            BetarButton(stringResource(R.string.action_back), onCancel, style = BetarButtonStyle.Gray, enabled = !sending)
            BetarButton("Share once", onConfirm, enabled = !sending, icon = Icons.Outlined.LocationOn)
        }
    }
}

@Composable
private fun MessageBubble(message: DirectChatMessage) {
    var menuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    val mine = message.fromMe
    Column(
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (mine) colors.primary else colors.surfaceContainer)
                    .combinedClickable(onClick = {}, onLongClick = { menuOpen = true })
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                val fg = if (mine) colors.onPrimary else colors.onSurface
                val location = message.location
                if (location != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.LocationOn, null, tint = fg, modifier = Modifier.size(18.dp))
                            Text("Location, shared once", style = MaterialTheme.typography.titleSmall, color = fg)
                        }
                        Text("%.5f, %.5f".format(location.latitude, location.longitude), style = MaterialTheme.typography.bodyMedium, color = fg)
                        Text("Not a live position", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.75f))
                    }
                } else {
                    Text(message.text, style = MaterialTheme.typography.bodyLarge, color = fg)
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.chats_message_action_copy)) },
                    onClick = { clipboard.setText(AnnotatedString(message.text)); menuOpen = false },
                )
                DropdownMenuItem(text = { Text(stringResource(R.string.chats_message_action_resend)) }, onClick = { menuOpen = false })
                DropdownMenuItem(text = { Text(stringResource(R.string.chats_message_action_delete_for_me)) }, onClick = { menuOpen = false })
            }
        }
        if (mine) {
            DeliveryStateIndicator(DeliveryState.Travelling, modifier = Modifier.padding(top = 2.dp, end = 4.dp))
        }
    }
}

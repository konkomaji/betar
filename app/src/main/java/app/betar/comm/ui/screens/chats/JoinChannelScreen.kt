package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.ChannelSession
import app.betar.comm.ui.components.BackButton
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.EmptyState
import app.betar.comm.ui.theme.BetarColors
import kotlinx.coroutines.delay

/**
 * Join a channel by passphrase (redesign 2026-12-04, preview `joinchannel`). The amber warning
 * sits right under the field and cannot be dismissed: anyone with the passphrase can read
 * everything, old messages included.
 */
@Composable
fun JoinChannelScreen(onJoined: (ChannelSession) -> Unit, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MeshApplication
    var passphrase by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BetarTopBar(
            title = "Join a channel",
            leading = { BackButton("Chats", onBack) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            BetarField(
                passphrase,
                { passphrase = it; failed = false },
                label = stringResource(R.string.channel_passphrase_label),
                placeholder = "north-gate-42",
                helper = if (failed) "Could not join. Check the passphrase and try again." else "Everyone who types the same passphrase lands in the same channel.",
                isError = failed,
            )
            InlineNotice(
                stringResource(R.string.chats_join_channel_warning_body),
                Icons.Rounded.Key,
                warning = true,
                title = stringResource(R.string.chats_join_channel_warning_title),
            )
        }
        BetarButton(
            stringResource(R.string.channel_join_button),
            {
                val session = app.channelMessenger.join(passphrase)
                if (session != null) onJoined(session) else failed = true
            },
            enabled = passphrase.isNotBlank(),
            big = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
        )
    }
}

/** Channel thread: same shape as a group thread, with an open-door reminder in the header. */
@Composable
fun ChannelConversationScreen(selectorHex: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val channel = app.channelMessenger
    val session = remember(selectorHex) { channel.sessions.find { it.selectorHex == selectorHex } } ?: return
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            channel.pollForNewPosts()
            delay(1500)
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ThreadHeader(
            title = session.label,
            subtitle = stringResource(R.string.chats_open_channel_reminder),
            subtitleIcon = Icons.Rounded.Visibility,
            avatar = { SymbolAvatar(Icons.Rounded.Tag, 36.dp, tint = BetarColors.extended.relay) },
            onBack = onBack,
        )
        if (session.posts.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                EmptyState(
                    icon = Icons.Rounded.Tag,
                    title = "No posts yet",
                    body = "Posts from anyone with this passphrase show here as phones pass them on.",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = true,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(session.posts, key = { it.idHex }) { post -> ChatBubble(post.text, post.fromMe) }
            }
        }
        ChatComposer(draft, { draft = it }, onSend = { channel.send(session, draft); draft = "" })
    }
}

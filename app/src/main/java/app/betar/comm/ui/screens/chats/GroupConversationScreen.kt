package app.betar.comm.ui.screens.chats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.GroupMessenger
import app.betar.comm.messaging.GroupSession
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.EmptyState
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.theme.BetarColors
import kotlinx.coroutines.delay

/**
 * Private MLS group thread (redesign 2026-12-04, preview `group` and `groupinfo`).
 *
 * The header says the group is members-only and end-to-end. The info button and the title open
 * Group info, which holds the manual membership tools [GroupMessenger] supports: apply a change
 * from another member, remove a member, update this phone's keys, and delete the group locally.
 * Changes still travel by hand (copy and paste), same as adding a member in [CreateGroupScreen].
 */
@Composable
fun GroupConversationScreen(selectorHex: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val group = app.groupMessenger
    val session = remember(selectorHex) { group.sessions.find { it.selectorHex == selectorHex } } ?: return
    var draft by remember { mutableStateOf("") }
    var infoOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            group.pollForNewPosts()
            delay(1500)
        }
    }

    if (infoOpen) {
        BackHandler { infoOpen = false }
        GroupInfoScreen(group, session, onBack = { infoOpen = false }, onLeft = onBack)
        return
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ThreadHeader(
            title = session.label,
            subtitle = "End-to-end · members only",
            subtitleIcon = Icons.Rounded.Lock,
            avatar = { SymbolAvatar(Icons.Rounded.Groups, 36.dp) },
            onBack = onBack,
            onOpenInfo = { infoOpen = true },
            trailing = {
                CircleIconButton(Icons.Outlined.Info, "Group info", { infoOpen = true }, tint = MaterialTheme.colorScheme.primary, filled = false)
            },
        )
        if (session.possiblyLostAccess) {
            InlineNotice(
                stringResource(R.string.group_lost_access_banner),
                Icons.Rounded.WarningAmber,
                warning = true,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                action = { BetarButton("Fix", { infoOpen = true }, style = BetarButtonStyle.Gray, small = true) },
            )
        }
        if (session.posts.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                EmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "No messages yet",
                    body = stringResource(R.string.group_members_only_reminder) + ". Say hello.",
                )
            }
        } else {
            // Posts are newest first, so the list is drawn from the bottom up.
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = true,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(session.posts, key = { it.idHex }) { post -> ChatBubble(post.text, post.fromMe) }
            }
        }
        ChatComposer(draft, { draft = it }, onSend = { group.send(session, draft); draft = "" })
    }
}

@Composable
private fun GroupInfoScreen(group: GroupMessenger, session: GroupSession, onBack: () -> Unit, onLeft: () -> Unit) {
    var commitInput by remember { mutableStateOf("") }
    var applyResult by remember { mutableStateOf<Boolean?>(null) }
    var removeInput by remember { mutableStateOf("") }
    var removeFailed by remember { mutableStateOf(false) }
    var removeCommitHex by remember { mutableStateOf<String?>(null) }
    var selfUpdateFailed by remember { mutableStateOf(false) }
    var selfUpdateCommitHex by remember { mutableStateOf<String?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).imePadding()) {
        BetarTopBar(title = "Group info", onBack = onBack, backLabel = session.label)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            Column(
                Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SymbolAvatar(Icons.Rounded.Groups, 88.dp)
                Text(session.label, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text("Members only · end-to-end (MLS)", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }

            SectionHeader("Apply a change", inset = true)
            GroupedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BetarField(
                        commitInput,
                        { commitInput = it; applyResult = null },
                        label = stringResource(R.string.group_apply_commit_label),
                        singleLine = false,
                        minLines = 2,
                        mono = true,
                        helper = applyResult?.let { stringResource(if (it) R.string.group_apply_commit_applied else R.string.group_apply_commit_failed) },
                        isError = applyResult == false,
                    )
                    BetarButton(
                        stringResource(R.string.group_apply_commit_button),
                        {
                            applyResult = group.processCommit(session, commitInput)
                            if (applyResult == true) commitInput = ""
                        },
                        icon = Icons.Rounded.SyncAlt,
                        enabled = commitInput.isNotBlank(),
                    )
                }
            }
            Text(
                "When someone adds or removes a member, or updates keys, they send every member a change. Paste it here.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )

            SectionHeader("Remove a member", inset = true)
            GroupedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BetarField(
                        removeInput,
                        { removeInput = it; removeFailed = false },
                        label = stringResource(R.string.group_remove_member_label),
                        mono = true,
                        helper = if (removeFailed) stringResource(R.string.group_remove_member_failed) else null,
                        isError = removeFailed,
                    )
                    BetarButton(
                        stringResource(R.string.group_remove_member_button),
                        {
                            val output = group.removeMember(session, removeInput)
                            removeFailed = output == null
                            removeCommitHex = output?.commitBytes?.toHex()
                            if (output != null) removeInput = ""
                        },
                        style = BetarButtonStyle.Gray,
                        icon = Icons.Rounded.PersonRemove,
                        enabled = removeInput.isNotBlank(),
                    )
                    removeCommitHex?.let { HexOutputCard(stringResource(R.string.group_remove_member_commit_label), it) }
                }
            }

            SectionHeader("Your keys", inset = true)
            GroupedCard {
                ListRow(
                    stringResource(R.string.group_self_update_button),
                    subtitle = if (selfUpdateFailed) stringResource(R.string.group_self_update_failed) else "Makes new keys for you in this group",
                    icon = Icons.Rounded.Key,
                    iconColor = androidx.compose.ui.graphics.Color(0xFFFF9500),
                    onClick = {
                        val commit = group.selfUpdate(session)
                        selfUpdateFailed = commit == null
                        selfUpdateCommitHex = commit?.toHex()
                    },
                )
                selfUpdateCommitHex?.let {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        HexOutputCard(stringResource(R.string.group_self_update_commit_label), it)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            GroupedCard {
                ListRow(stringResource(R.string.group_leave_button), danger = true, onClick = { confirmLeave = true })
            }
            Text(
                "Other members still list you until one of them removes you.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.group_leave_confirm_title)) },
            text = { Text(stringResource(R.string.group_leave_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    group.leaveGroup(session)
                    onLeft()
                }) { Text(stringResource(R.string.group_leave_confirm_yes), color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.group_leave_confirm_no)) }
            },
        )
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

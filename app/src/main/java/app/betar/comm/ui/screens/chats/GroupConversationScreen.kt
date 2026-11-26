package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.GroupMessenger
import app.betar.comm.messaging.GroupPost
import app.betar.comm.messaging.GroupSession
import kotlinx.coroutines.delay

/**
 * DESIGN-BRIEF.md §9 screens 16 (group conversation) and 17 (message long-press floating
 * toolbar, shared with DirectConversationScreen's implementation).
 *
 * The header reminder says the group is members-only. Before 2026-11-27 this screen showed the
 * Channel warning ("anyone who knows the name and passphrase can read this"), which is false for
 * an MLS group: reading needs a Welcome from an existing member.
 *
 * "Manage group" exposes the manual, paste-the-hex membership tools [GroupMessenger] supports:
 * apply a Commit from another member, remove a member, rotate this device's own keys, and delete
 * the group locally. Same out-of-band distribution model as add-member in [CreateGroupScreen].
 */
@Composable
fun GroupConversationScreen(selectorHex: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val group = app.groupMessenger
    val session = remember(selectorHex) { group.sessions.find { it.selectorHex == selectorHex } } ?: return
    var draft by remember { mutableStateOf("") }
    var manageOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            group.pollForNewPosts()
            delay(1500)
        }
    }

    Column(Modifier.fillMaxSize()) {
        BackTopBar(session.label, onBack, modifier = Modifier.padding(12.dp))
        Text(
            stringResource(R.string.group_members_only_reminder),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(10.dp),
        )
        if (session.possiblyLostAccess) {
            Text(
                stringResource(R.string.group_lost_access_banner),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(10.dp),
            )
        }
        TextButton(onClick = { manageOpen = !manageOpen }, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(stringResource(if (manageOpen) R.string.group_manage_hide else R.string.group_manage_show))
        }
        if (manageOpen) {
            GroupManagePanel(
                group = group,
                session = session,
                onLeft = onBack,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(session.posts) { post -> GroupPostBubble(post) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.message_label)) },
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { if (draft.isNotBlank()) group.send(session, draft); draft = "" }) {
                Text(stringResource(R.string.action_send))
            }
        }
    }
}

@Composable
private fun GroupManagePanel(
    group: GroupMessenger,
    session: GroupSession,
    onLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var commitInput by remember { mutableStateOf("") }
    var applyResult by remember { mutableStateOf<Boolean?>(null) }
    var removeInput by remember { mutableStateOf("") }
    var removeFailed by remember { mutableStateOf(false) }
    var removeCommitHex by remember { mutableStateOf<String?>(null) }
    var selfUpdateFailed by remember { mutableStateOf(false) }
    var selfUpdateCommitHex by remember { mutableStateOf<String?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Apply a Commit from another member (add / remove / key rotation).
        OutlinedTextField(
            value = commitInput,
            onValueChange = { commitInput = it; applyResult = null },
            label = { Text(stringResource(R.string.group_apply_commit_label)) },
            modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp),
        )
        Button(onClick = {
            applyResult = group.processCommit(session, commitInput)
            if (applyResult == true) commitInput = ""
        }) { Text(stringResource(R.string.group_apply_commit_button)) }
        applyResult?.let { ok ->
            Text(
                stringResource(if (ok) R.string.group_apply_commit_applied else R.string.group_apply_commit_failed),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // Remove a member.
        OutlinedTextField(
            value = removeInput,
            onValueChange = { removeInput = it; removeFailed = false },
            label = { Text(stringResource(R.string.group_remove_member_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = {
            val output = group.removeMember(session, removeInput)
            removeFailed = output == null
            removeCommitHex = output?.commitBytes?.toHex()
            if (output != null) removeInput = ""
        }) { Text(stringResource(R.string.group_remove_member_button)) }
        if (removeFailed) {
            Text(stringResource(R.string.group_remove_member_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        removeCommitHex?.let { CommitOutput(stringResource(R.string.group_remove_member_commit_label), it) { clipboard.setText(AnnotatedString(it)) } }

        // Rotate own keys.
        OutlinedButton(onClick = {
            val commit = group.selfUpdate(session)
            selfUpdateFailed = commit == null
            selfUpdateCommitHex = commit?.toHex()
        }) { Text(stringResource(R.string.group_self_update_button)) }
        if (selfUpdateFailed) {
            Text(stringResource(R.string.group_self_update_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        selfUpdateCommitHex?.let { CommitOutput(stringResource(R.string.group_self_update_commit_label), it) { clipboard.setText(AnnotatedString(it)) } }

        // Delete locally.
        OutlinedButton(onClick = { confirmLeave = true }) {
            Text(stringResource(R.string.group_leave_button), color = MaterialTheme.colorScheme.error)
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
                }) { Text(stringResource(R.string.group_leave_confirm_yes), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.group_leave_confirm_no)) }
            },
        )
    }
}

@Composable
private fun CommitOutput(label: String, commitHex: String, onCopy: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
        Text(commitHex, style = MaterialTheme.typography.bodySmall, maxLines = 2)
        TextButton(onClick = onCopy) { Text(stringResource(R.string.group_copy_commit)) }
    }
}

@Composable
private fun GroupPostBubble(post: GroupPost) {
    var menuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    Box {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                .combinedClickable(onClick = {}, onLongClick = { menuOpen = true })
                .padding(12.dp),
        ) {
            Text(post.text, style = MaterialTheme.typography.bodyLarge)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.chats_message_action_resend)) }, onClick = { menuOpen = false })
            DropdownMenuItem(
                text = { Text(stringResource(R.string.chats_message_action_copy)) },
                onClick = { clipboard.setText(AnnotatedString(post.text)); menuOpen = false },
            )
            DropdownMenuItem(text = { Text(stringResource(R.string.chats_message_action_delete_for_me)) }, onClick = { menuOpen = false })
        }
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

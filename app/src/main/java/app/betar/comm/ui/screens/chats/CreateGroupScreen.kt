package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.GroupSession
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.theme.BetarColors

/**
 * Start a private group, or join one with an invite (redesign 2026-12-04).
 *
 * Backed by the real [app.betar.comm.messaging.GroupMessenger] (MLS). Keys still travel by hand:
 * to be added, you copy your invite key and send it to a member; they add you and send back an
 * invite (an MLS Welcome) that you paste here. Same out-of-band model as the class doc of
 * GroupMessaging.kt states. "Join with invite" is new in this pass: joinFromWelcome had no UI.
 */
@Composable
fun CreateGroupScreen(onGroupCreated: (GroupSession) -> Unit, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).imePadding()) {
        BetarTopBar(title = "Private group", onBack = onBack, backLabel = "Chats")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            listOf("Start a group", "Join with invite").forEachIndexed { i, label ->
                SegmentedButton(
                    selected = mode == i,
                    onClick = { mode = i },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(label) }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            if (mode == 0) StartGroup(onGroupCreated) else JoinWithInvite(onGroupCreated)
        }
    }
}

@Composable
private fun StartGroup(onGroupCreated: (GroupSession) -> Unit) {
    val group = (LocalContext.current.applicationContext as MeshApplication).groupMessenger
    var label by remember { mutableStateOf("") }
    var session by remember { mutableStateOf<GroupSession?>(null) }
    var createFailed by remember { mutableStateOf(false) }
    var keyPackageInput by remember { mutableStateOf("") }
    var addFailed by remember { mutableStateOf(false) }
    var lastCommitHex by remember { mutableStateOf<String?>(null) }
    var lastWelcomeHex by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    val s = session
    if (s == null) {
        Hero(Icons.Rounded.Groups, "Only the people you add can read a private group. Every message is end-to-end encrypted.")
        GroupedCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BetarField(
                    label,
                    { label = it; createFailed = false },
                    label = stringResource(R.string.group_label_hint),
                    placeholder = "Study group",
                    helper = if (createFailed) "Could not create the group. Try again." else "Only you see this name. Others pick their own.",
                    isError = createFailed,
                )
                BetarButton(
                    stringResource(R.string.group_create_button),
                    {
                        session = group.createGroup(label.trim())
                        createFailed = session == null
                    },
                    enabled = label.isNotBlank(),
                    big = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    Hero(Icons.Rounded.Groups, s.label)
    SectionHeader("Add a member", inset = true)
    GroupedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Step(1, "Ask them for their invite key. They find it under Join with invite.")
            Step(2, "Paste it here and tap Add.")
            BetarField(
                keyPackageInput,
                { keyPackageInput = it; addFailed = false },
                label = stringResource(R.string.group_add_member_label),
                singleLine = false,
                minLines = 2,
                mono = true,
                helper = if (addFailed) "This invite key did not work. Ask them to copy it again." else null,
                isError = addFailed,
            )
            BetarButton(
                stringResource(R.string.group_add_member_button),
                {
                    val output = group.addMember(s, keyPackageInput)
                    addFailed = output == null
                    if (output != null) {
                        lastCommitHex = output.commitBytes.toHex()
                        lastWelcomeHex = output.welcomeBytes.toHex()
                        keyPackageInput = ""
                    }
                },
                icon = Icons.Rounded.PersonAdd,
                enabled = keyPackageInput.isNotBlank(),
            )
            Step(3, "Send the invite to the new member, and the change to everyone else.")
            lastWelcomeHex?.let { HexOutputCard(stringResource(R.string.group_add_member_welcome_label), it) }
            lastCommitHex?.let { HexOutputCard(stringResource(R.string.group_add_member_commit_label), it) }
        }
    }
    Spacer(Modifier.height(24.dp))
    BetarButton(
        stringResource(R.string.chats_group_open_conversation),
        { onGroupCreated(s) },
        big = true,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
    Text(
        "You can add more people later from Group info. Keys travel by hand for now.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 10.dp),
    )
}

@Composable
private fun JoinWithInvite(onGroupCreated: (GroupSession) -> Unit) {
    val group = (LocalContext.current.applicationContext as MeshApplication).groupMessenger
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("") }
    var welcome by remember { mutableStateOf("") }
    var joinFailed by remember { mutableStateOf(false) }

    Hero(Icons.Rounded.Lock, "A member must add you first. Send them your invite key, then paste the invite they send back.")
    SectionHeader("1. Send your invite key", inset = true)
    GroupedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "It holds a public key, nothing else. Keep Betar open until you join: the invite works only with this key.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BetarButton(
                if (copied) "Copied" else stringResource(R.string.group_my_key_package_button),
                { group.pendingKeyPackageHex()?.let { clipboard.setText(AnnotatedString(it)); copied = true } },
                style = BetarButtonStyle.Tonal,
                icon = Icons.Rounded.ContentCopy,
            )
        }
    }
    SectionHeader("2. Paste their invite", inset = true)
    GroupedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BetarField(label, { label = it }, label = stringResource(R.string.group_label_hint), placeholder = "Study group")
            BetarField(
                welcome,
                { welcome = it; joinFailed = false },
                label = "Invite",
                singleLine = false,
                minLines = 2,
                mono = true,
                helper = if (joinFailed) "This invite did not work. It must be made from the invite key you copied above." else null,
                isError = joinFailed,
            )
            BetarButton(
                "Join group",
                {
                    val session = group.joinFromWelcome(label.trim().ifEmpty { "Group" }, welcome.trim())
                    if (session != null) onGroupCreated(session) else joinFailed = true
                },
                enabled = welcome.isNotBlank(),
                big = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Hero(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SymbolAvatar(icon, 72.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Text("$n", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

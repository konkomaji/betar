package app.betar.comm.ui.screens.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.BetarMono
import app.betar.comm.ui.theme.PillShape

/*
 * Shared pieces for the group and channel threads and their tool screens (redesign 2026-12-04,
 * preview `.hdr2`, `.bub`, `.composer`, `.inp`, `.sys`). The direct thread keeps its own
 * composer because it has the one-shot location button.
 */

/** Round tile with a symbol, used as the avatar of a group or channel. */
@Composable
fun SymbolAvatar(icon: ImageVector, size: androidx.compose.ui.unit.Dp, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier.size(size).clip(PillShape).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.58f)) }
}

/** Thread header: back chevron, avatar, two-line title. The title area opens [onOpenInfo]. */
@Composable
fun ThreadHeader(
    title: String,
    subtitle: String,
    subtitleIcon: ImageVector?,
    avatar: @Composable () -> Unit,
    onBack: () -> Unit,
    onOpenInfo: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back to Chats", onBack, tint = colors.primary, filled = false)
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (onOpenInfo != null) Modifier.clickable(onClick = onOpenInfo) else Modifier)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                avatar()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (subtitleIcon != null) Icon(subtitleIcon, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            trailing()
        }
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
    }
}

/** Inline notice under a header or inside a form. [warning] uses the amber caution colours. */
@Composable
fun InlineNotice(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    warning: Boolean = false,
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (warning) BetarColors.extended.warningContainer else colors.surfaceContainer)
            .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = if (warning) BetarColors.extended.warning else colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodySmall, color = if (warning) colors.onSurface else colors.onSurfaceVariant)
        }
        action?.invoke()
    }
}

/** A chat bubble: accent and right-aligned for own messages, filled and left for others. */
@Composable
fun ChatBubble(text: String, mine: Boolean) {
    var menuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        Box {
            Box(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (mine) colors.primary else colors.surfaceContainer)
                    .combinedClickable(onClick = {}, onLongClick = { menuOpen = true })
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(text, style = MaterialTheme.typography.bodyLarge, color = if (mine) colors.onPrimary else colors.onSurface)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.chats_message_action_copy)) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                    onClick = { clipboard.setText(AnnotatedString(text)); menuOpen = false },
                )
            }
        }
    }
}

/** Pill message field with a round send button that fills with the accent when there is text. */
@Composable
fun ChatComposer(draft: String, onDraft: (String) -> Unit, onSend: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val canSend = draft.isNotBlank()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surfaceContainer)
                .padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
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
        Box(
            Modifier.size(44.dp).clip(PillShape).background(if (canSend) colors.primary else colors.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            CircleIconButton(
                Icons.Rounded.ArrowUpward,
                stringResource(R.string.action_send),
                { if (canSend) onSend() },
                tint = if (canSend) colors.onPrimary else colors.outline,
                filled = false,
            )
        }
    }
}

/** Text field in the redesign style: label above, filled rounded box, optional helper below. */
@Composable
fun BetarField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helper: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    password: Boolean = false,
    mono: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val base = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
    val style = if (mono) base.merge(BetarMono) else base
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(colors.surfaceContainer)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            if (value.isEmpty() && placeholder != null) Text(placeholder, style = style.copy(color = colors.outline))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                minLines = if (singleLine) 1 else minLines,
                maxLines = if (singleLine) 1 else 6,
                textStyle = style,
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = if (password) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (helper != null) {
            Text(
                helper,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
    }
}

/** A long hex blob someone must pass on by hand, with a copy button. */
@Composable
fun HexOutputCard(label: String, hex: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(hex) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(hex, style = MaterialTheme.typography.bodySmall.merge(BetarMono), color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        BetarButton(
            if (copied) "Copied" else stringResource(R.string.group_copy_commit),
            { clipboard.setText(AnnotatedString(hex)); copied = true },
            style = BetarButtonStyle.Gray,
            icon = Icons.Rounded.ContentCopy,
            small = true,
        )
    }
}

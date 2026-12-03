package app.betar.comm.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.BetarMono
import app.betar.comm.ui.theme.PillShape

/*
 * Shared building blocks for the 2026-12-04 redesign (DESIGN-PHILOSOPHY.md §4-5, preview draft 3).
 * Screens compose these instead of raw Material components so spacing, type and press feedback
 * stay identical everywhere.
 */

// ---------------------------------------------------------------- press feedback

/** Gentle spring "dip" on press instead of a ripple (P8: every touch answered, gently). */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

// ---------------------------------------------------------------- signal (mesh status)

/** Mesh status plus how to open the Network / Nearby view. Provided once by the app shell so
 *  every tab header can show the same signal pill. */
data class SignalInfo(val state: MeshRibbonState, val onOpen: () -> Unit)

val LocalSignal = compositionLocalOf { SignalInfo(MeshRibbonState.Off) {} }

/** "● 3 nearby" pill in the top bar of Feed and Chats. Tapping it opens Nearby. The dot is never
 *  the only signal: the word always says the state too. */
@Composable
fun SignalPill(modifier: Modifier = Modifier) {
    val signal = LocalSignal.current
    val colors = MaterialTheme.colorScheme
    val (dot, label) = when (val s = signal.state) {
        is MeshRibbonState.Off -> colors.outline to "Off"
        is MeshRibbonState.Looking -> BetarColors.extended.warning to "Looking"
        is MeshRibbonState.Connected -> colors.primary to "${s.peerCount} nearby"
    }
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressScale(interaction)
            .height(34.dp)
            .clip(PillShape)
            .background(colors.surfaceContainer)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = signal.onOpen)
            .semantics { contentDescription = "Network status: $label. Opens nearby." }
            .padding(start = 11.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize))
    }
}

// ---------------------------------------------------------------- buttons

/** 44dp round icon button on a soft fill, the preview's `.gbtn`. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    filled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction, 0.88f)
            .size(44.dp)
            .clip(CircleShape)
            .background(if (filled) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
}

enum class BetarButtonStyle { Fill, Tonal, Gray, Text, Danger }

/** Pill-shaped button. 44dp normally, 34dp when [small], 52dp full-width when [big]. */
@Composable
fun BetarButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BetarButtonStyle = BetarButtonStyle.Fill,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    small: Boolean = false,
    big: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = when (style) {
        BetarButtonStyle.Fill -> colors.primary to colors.onPrimary
        BetarButtonStyle.Tonal -> colors.primaryContainer to colors.primary
        BetarButtonStyle.Gray -> colors.surfaceContainer to colors.onSurface
        BetarButtonStyle.Text -> Color.Transparent to colors.primary
        BetarButtonStyle.Danger -> colors.error to colors.onError
    }
    val height = when { small -> 34.dp; big -> 52.dp; else -> 44.dp }
    val interaction = remember { MutableInteractionSource() }
    val textStyle = when {
        small -> MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize)
        big -> MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize)
        else -> MaterialTheme.typography.labelLarge
    }
    Row(
        modifier = modifier
            .then(if (big) Modifier.fillMaxWidth() else Modifier)
            .pressScale(interaction)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .heightIn(min = height)
            .clip(PillShape)
            .background(bg)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (style == BetarButtonStyle.Text) 10.dp else if (small) 14.dp else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (small) 18.dp else 20.dp))
        Text(text, style = textStyle, color = fg, maxLines = 1)
    }
}

// ---------------------------------------------------------------- headers

/**
 * Tab header: a 52dp bar holding the signal pill and [actions] on the right, then the large
 * title on the 16dp content edge. [onTitleClick] adds a chevron and makes the title a picker
 * (Feed's area). [subtitle] is a quiet line under the title.
 */
@Composable
fun LargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    onTitleClick: (() -> Unit)? = null,
    subtitle: String? = null,
    showSignal: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (showSignal) SignalPill()
            actions()
        }
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = if (subtitle == null) 8.dp else 4.dp)
                .then(if (onTitleClick != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onTitleClick) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onTitleClick != null) {
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = "Change",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
    }
}

/**
 * Pushed-screen bar: back chevron + previous screen's name in the accent (left), title centred,
 * [actions] right. Hairline under it when [divider].
 */
@Composable
fun BetarTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backLabel: String = "Back",
    divider: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 96.dp),
            )
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                when {
                    leading != null -> leading()
                    onBack != null -> BackButton(backLabel, onBack)
                }
            }
            Row(
                Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = actions,
            )
        }
        if (divider) HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
    }
}

@Composable
fun BackButton(label: String, onBack: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(PillShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onBack)
            .semantics { contentDescription = "Back to $label" }
            .padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 110.dp),
        )
    }
}

/** Section header: sentence case, semibold, secondary colour, on the 16dp edge (32dp when it
 *  labels an inset grouped list, so it lines up with the cells' text). */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    inset: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (inset) 32.dp else 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

// ---------------------------------------------------------------- grouped lists

/** Inset grouped card (22dp radius) on the grouped background. Put [ListRow]s inside. */
@Composable
fun GroupedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(MaterialTheme.shapes.large)
            .background(BetarColors.extended.cell),
        content = content,
    )
}

/** Coloured rounded-square icon tile used at the start of settings rows. */
@Composable
fun IconTile(icon: ImageVector, color: Color, size: Dp = 30.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.27f)).background(color),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.62f)) }
}

/**
 * A row in a grouped list or sheet. Divider starts under the text, not the icon, and is drawn
 * only when [divider] is true (the caller knows if a row follows).
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = Color(0xFF8E8E93),
    trailingText: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    danger: Boolean = false,
    divider: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (icon != null) IconTile(icon, if (danger) colors.error else iconColor)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = if (danger) colors.error else colors.onSurface)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            if (trailingText != null) Text(trailingText, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            trailing?.invoke()
            if (chevron) Icon(Icons.Rounded.ChevronRight, null, tint = colors.outline, modifier = Modifier.size(22.dp))
        }
        if (divider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = BetarColors.extended.separator,
                modifier = Modifier.padding(start = if (icon != null) 62.dp else 16.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- sheet

/** Bottom sheet with the redesign's 28dp corners and grabber. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetarSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), content = content)
    }
}

/** A grouped block inside a sheet (fill background so it reads on the white sheet). */
@Composable
fun SheetGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

// ---------------------------------------------------------------- identity

/**
 * Generated avatar: a 5x5 mirrored grid from a hash of the key (like the preview), on a 15% tint
 * of the same colour. The palette leaves out the "you" orange so nobody else's avatar looks like
 * your own name colour (DESIGN-PHILOSOPHY.md §5.1).
 */
@Composable
fun Identicon(seed: String, size: Dp, modifier: Modifier = Modifier) {
    val hash = remember(seed) { djb2(seed) }
    val color = IdenticonPalette[(hash % IdenticonPalette.size.toUInt()).toInt()]
    val bits = remember(seed) { (hash shr 8).toInt() }
    Canvas(modifier.size(size).clip(CircleShape)) {
        drawRect(color.copy(alpha = 0.15f))
        val cell = this.size.width / 7f
        for (y in 0 until 5) for (x in 0 until 3) {
            if ((bits shr (y * 3 + x)) and 1 == 1) {
                val cols = if (x == 2) listOf(2) else listOf(x, 4 - x)
                cols.forEach { cx ->
                    drawRoundRect(
                        color,
                        topLeft = Offset((1 + cx) * cell, (1 + y) * cell),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(cell * 0.25f),
                    )
                }
            }
        }
    }
}

private val IdenticonPalette = listOf(
    Color(0xFF0A7A5A), Color(0xFF1E88C8), Color(0xFF5856D6), Color(0xFFC2185B),
    Color(0xFF00897B), Color(0xFF6D4C41), Color(0xFF3949AB), Color(0xFF8E24AA),
)

private fun djb2(s: String): UInt {
    var h = 5381u
    for (c in s) h = (h shl 5) + h + c.code.toUInt()
    return h
}

/** `#K7Q2XA`-style short ID in monospace. */
@Composable
fun MonoId(id: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text("#$id", style = MaterialTheme.typography.labelSmall.merge(BetarMono), color = color, modifier = modifier)
}

/** Relative time like "4m", "3h", "2d" for feeds and lists. */
fun relativeTime(epochSeconds: Long, nowSeconds: Long = System.currentTimeMillis() / 1000): String {
    val d = (nowSeconds - epochSeconds).coerceAtLeast(0)
    return when {
        d < 60 -> "now"
        d < 3600 -> "${d / 60}m"
        d < 86_400 -> "${d / 3600}h"
        d < 7 * 86_400 -> "${d / 86_400}d"
        else -> "${d / (7 * 86_400)}w"
    }
}

/** Standard empty state: icon, title, one line, optional action. Centred, calm. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(6.dp))
            action()
        }
    }
}

/** Content padding that leaves room above the bottom bar. */
val ListBottomPadding = PaddingValues(bottom = 24.dp)

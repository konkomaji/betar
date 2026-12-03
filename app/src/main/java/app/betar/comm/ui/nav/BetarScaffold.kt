package app.betar.comm.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.betar.comm.ui.components.MeshRibbon
import app.betar.comm.ui.components.MeshRibbonState
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.PillShape

/**
 * The app shell: the signal ribbon at the top and a full-width bottom bar with three labelled
 * tabs (redesign 2026-12-04; DESIGN-PHILOSOPHY.md §4.1). The bar is flush with the bottom edge,
 * not a floating capsule, and there is no FAB: New post and New chat live in each screen's top
 * bar.
 *
 * Tapping the ribbon opens the Nearby screen ([onOpenNearby]) now that Nearby is not a tab. The
 * ribbon itself becomes the signal pill + Network sheet when the screens are rebuilt.
 */
@Composable
fun BetarScaffold(
    current: BetarDestination,
    ribbonState: MeshRibbonState,
    onDestinationSelected: (BetarDestination) -> Unit,
    onOpenNearby: () -> Unit,
    content: @Composable (padding: PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // .statusBarsPadding(): Scaffold does not inset a plain composable in topBar (only
        // TopAppBar does that itself). Without it the ribbon sat under the status bar.
        topBar = {
            MeshRibbon(
                state = ribbonState,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(PillShape)
                    .clickable(onClick = onOpenNearby),
            )
        },
        bottomBar = { BetarBottomBar(current = current, onSelected = onDestinationSelected) },
    ) { padding -> content(padding) }
}

@Composable
private fun BetarBottomBar(current: BetarDestination, onSelected: (BetarDestination) -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BetarDestination.entries.forEach { dest ->
                TabItem(
                    dest = dest,
                    selected = dest == current,
                    onClick = { onSelected(dest) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TabItem(dest: BetarDestination, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Gentle press feedback instead of a ripple: the icon pill dips slightly and springs back.
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tabPress",
    )
    val pill by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f),
        animationSpec = tween(220),
        label = "tabPill",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(220),
        label = "tabTint",
    )

    Column(
        modifier = modifier
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .size(width = 64.dp, height = 32.dp)
                .clip(PillShape)
                .background(pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(if (selected) dest.iconSelected else dest.icon),
                contentDescription = null, // the label below names the tab
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

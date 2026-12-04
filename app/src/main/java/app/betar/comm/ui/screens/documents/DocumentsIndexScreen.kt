package app.betar.comm.ui.screens.documents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Description
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.R
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.theme.BetarColors

/** Documents index (redesign 2026-12-04, preview `docs`): one grouped list, one row per document
 *  with a coloured icon and a one-line hint. */
@Composable
fun DocumentsIndexScreen(
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenSafety: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onOpenLicenses: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
) {
    data class Row(val icon: ImageVector, val color: Color, val title: String, val hint: String, val onClick: () -> Unit)
    val rows = listOf(
        Row(Icons.Rounded.Help, Color(0xFF0A7A5A), stringResource(R.string.doc_guide_title), stringResource(R.string.documents_index_guide_hint), onOpenGuide),
        Row(Icons.Rounded.PrivacyTip, Color(0xFF3949AB), stringResource(R.string.doc_privacy_title), stringResource(R.string.documents_index_privacy_hint), onOpenPrivacy),
        Row(Icons.Rounded.Gavel, Color(0xFF8E8E93), stringResource(R.string.doc_terms_title), stringResource(R.string.documents_index_terms_hint), onOpenTerms),
        Row(Icons.Rounded.HealthAndSafety, Color(0xFFFF9500), stringResource(R.string.doc_safety_title), stringResource(R.string.documents_index_safety_hint), onOpenSafety),
        Row(Icons.Rounded.Key, Color(0xFF007AFF), stringResource(R.string.doc_permissions_title), stringResource(R.string.documents_index_permissions_hint), onOpenPermissions),
        Row(Icons.Rounded.Description, Color(0xFF8E8E93), stringResource(R.string.doc_licenses_title), stringResource(R.string.documents_index_licenses_hint), onOpenLicenses),
        Row(Icons.Rounded.Info, Color(0xFF5856D6), stringResource(R.string.doc_about_title), stringResource(R.string.documents_index_about_hint), onOpenAbout),
    )
    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(16.dp))
        GroupedCard {
            rows.forEachIndexed { i, r ->
                ListRow(r.title, subtitle = r.hint, icon = r.icon, iconColor = r.color, chevron = true, divider = i < rows.lastIndex, onClick = r.onClick)
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

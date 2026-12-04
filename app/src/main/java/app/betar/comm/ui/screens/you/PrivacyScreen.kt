package app.betar.comm.ui.screens.you

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.ui.components.GroupedCard
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.theme.BetarColors

/**
 * Privacy (redesign 2026-12-04, preview `privacy`): grouped settings for this phone.
 *
 * **Real gaps, stated plainly:** the core has `DurableStore::wipe` and Argon2id passphrase
 * derivation for a decoy store, but they are not exported over UniFFI and nothing in the app
 * calls them or deletes the Keystore keys. So there is no working erase and no decoy here yet. The
 * old screen ran a working hold-to-erase gesture and then said "Everything is gone", which was
 * false. Both rows now say "Not built yet" and do nothing until the real primitives exist.
 */
@Composable
fun PrivacyScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as MeshApplication
    val onion = app.onionService
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(BetarColors.extended.groupedBackground).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        Text(
            stringResource(R.string.you_privacy_intro),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
        )
        SectionHeader("Extra privacy", inset = true)
        GroupedCard {
            ListRow(
                stringResource(R.string.you_privacy_onion_title),
                subtitle = stringResource(R.string.you_privacy_onion_relays, onion.knownRelayCount),
                icon = Icons.Rounded.Route,
                iconColor = Color(0xFF5856D6),
                trailing = { Switch(checked = onion.relayEnabled, onCheckedChange = { onion.updateRelayEnabled(it) }) },
            )
        }
        Text(
            stringResource(R.string.you_privacy_onion_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
        )

        SectionHeader("If your phone is taken", inset = true)
        GroupedCard {
            ListRow(
                stringResource(R.string.you_privacy_decoy_title),
                subtitle = stringResource(R.string.you_privacy_decoy_body),
                icon = Icons.Rounded.TheaterComedy,
                trailingText = "Not built yet",
                divider = true,
            )
            ListRow(
                "Wipe Betar",
                subtitle = "Erase your key, ID, chats and posts from this phone, with no backup.",
                icon = Icons.Rounded.DeleteForever,
                danger = true,
                trailingText = "Not built yet",
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "These two are planned. Until they ship, uninstalling Betar removes its data from this phone. Posts you already shared stay on other phones and relays.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

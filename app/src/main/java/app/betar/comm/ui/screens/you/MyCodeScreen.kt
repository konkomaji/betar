package app.betar.comm.ui.screens.you

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.components.SafetyCode
import app.betar.comm.ui.components.generateQrBitmap
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.BetarMono

/**
 * My code (redesign 2026-12-04, preview draft 3 `.codepg`). One card: identicon, name, #ID, the
 * QR of the full fingerprint with the Relay Dots mark in the middle, then the six-digit code and
 * three symbols to compare out loud. Share and Copy below. Used from You and from Chats' scan
 * screen ([backLabel] says where Back goes).
 */
@Composable
fun MyCodeScreen(onBack: () -> Unit, backLabel: String = "You") {
    val context = LocalContext.current
    val app = context.applicationContext as MeshApplication
    val fingerprintHex = remember { app.identity.fingerprintHex() }
    val username = remember { IdentityStore.loadOrGenerate(context) }
    val shortId = remember { IdentityStore.shortIdFrom(fingerprintHex) }
    val qr = remember { generateQrBitmap(fingerprintHex, sizePx = 600) }
    val sixDigit = remember { SafetyCode.sixDigitCode(fingerprintHex) }
    val symbols = remember { SafetyCode.threeEmoji(fingerprintHex) }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground)) {
        BetarTopBar(title = "My code", onBack = onBack, backLabel = backLabel, divider = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.08f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(BetarColors.extended.cell)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Identicon(fingerprintHex, 64.dp)
                Spacer(Modifier.height(12.dp))
                Text(username, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text("#$shortId", style = MaterialTheme.typography.bodyMedium.merge(BetarMono), color = colors.onSurfaceVariant)
                Spacer(Modifier.height(22.dp))
                // The QR always sits on white with a black code, in both themes, so every camera
                // reads it. The mark in the middle is covered by error correction level H.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = qr,
                        contentDescription = "QR code of your key. Let them scan it.",
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier.fillMaxWidth(0.24f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_relay_dots), null, tint = MarkOnWhite, modifier = Modifier.fillMaxSize(0.78f))
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("Compare out loud", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    sixDigit.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.headlineMedium.merge(BetarMono),
                    color = colors.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    symbols.joinToString("  "),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { contentDescription = "Your three symbols: ${symbols.joinToString(", ")}" },
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.widthIn(max = 360.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BetarButton(
                    "Share",
                    {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "My Betar ID: #$shortId\n$fingerprintHex")
                        }
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    icon = Icons.Outlined.IosShare,
                    modifier = Modifier.weight(1f),
                )
                BetarButton(
                    if (copied) "Copied" else "Copy key",
                    { clipboard.setText(AnnotatedString(fingerprintHex)); copied = true },
                    style = BetarButtonStyle.Gray,
                    icon = Icons.Rounded.ContentCopy,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.chats_show_my_code_reason),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
    }
}

/** The light-theme accent, used for the mark on the QR's white card in both themes. */
private val MarkOnWhite = Color(0xFF0A7A5A)

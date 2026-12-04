package app.betar.comm.ui.screens.chats

import app.betar.comm.ui.theme.BetarColors
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import app.betar.comm.MeshApplication
import app.betar.comm.R
import app.betar.comm.messaging.Contact
import app.betar.comm.ui.components.QrAnalyzer
import app.betar.comm.ui.components.generateQrBitmap
import app.betar.comm.ui.components.SafetyCode
import app.betar.comm.ui.components.TrustChip
import app.betar.comm.ui.components.TrustState
import app.betar.comm.ui.theme.BetarPolygonShapes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.style.TextAlign
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarMono
import app.betar.comm.ui.theme.PillShape
import java.util.concurrent.Executors

/**
 * Scan a code (redesign 2026-12-04, preview `scan`): a dark camera screen with a framed
 * viewfinder, Show my code below, and typing the key by hand as the fallback. Camera permission
 * is asked here, in context, not during onboarding. Live decode is CameraX + ZXing (QrCode.kt).
 */
@Composable
fun ScanCodeScreen(onManualAdd: (Contact) -> Unit, onShowMyCode: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as MeshApplication
    var fingerprintInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var typing by remember { mutableStateOf(false) }

    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraDeniedOnce by remember { mutableStateOf(false) }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        cameraGranted = granted
        if (!granted) cameraDeniedOnce = true
    }
    LaunchedEffect(Unit) {
        if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    fun tryAdd(hex: String) {
        val contact = app.directMessenger.addContact(hex.trim())
        if (contact != null) onManualAdd(contact) else error = "That is not a Betar key. A key is 64 characters, 0 to 9 and a to f."
    }

    val onDark = Color.White
    val glass = Color.White.copy(alpha = 0.14f)
    Column(Modifier.fillMaxSize().background(Color(0xFF0B0C0E))) {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp)) {
            Box(Modifier.align(Alignment.CenterStart).size(40.dp).clip(PillShape).background(glass), contentAlignment = Alignment.Center) {
                CircleIconButton(Icons.Rounded.Close, "Close", onBack, tint = onDark, filled = false)
            }
            Text(
                stringResource(R.string.chats_new_scan_code),
                style = MaterialTheme.typography.titleMedium,
                color = onDark,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Color(0xFF1C1D20)),
                contentAlignment = Alignment.Center,
            ) {
                if (cameraGranted) {
                    QrScannerPreview(onDecoded = { text -> tryAdd(text) })
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.NoPhotography, null, tint = onDark.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
                        Text(
                            if (cameraDeniedOnce) "No camera access" else stringResource(R.string.chats_scan_camera_not_wired),
                            color = onDark.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                ViewfinderCorners(Modifier.fillMaxSize().padding(18.dp))
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.chats_scan_instruction), style = MaterialTheme.typography.titleMedium, color = onDark)
            Text(
                if (cameraDeniedOnce && !cameraGranted) stringResource(R.string.chats_scan_camera_denied) else stringResource(R.string.chats_scan_reason),
                style = MaterialTheme.typography.bodyMedium,
                color = onDark.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkPillButton("Show my code", Icons.Rounded.QrCode2, onShowMyCode)
                DarkPillButton("Type a key", Icons.Rounded.Keyboard, { typing = true })
            }
        }
    }

    if (typing) {
        BetarSheet(onDismiss = { typing = false }) {
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Type their key", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Use this only if you can't scan. Ask them to read the key from Copy key on their My code page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BetarField(
                    fingerprintInput,
                    { fingerprintInput = it; error = null },
                    label = stringResource(R.string.chats_scan_manual_entry_label),
                    singleLine = false,
                    minLines = 2,
                    mono = true,
                    helper = error,
                    isError = error != null,
                )
                BetarButton(stringResource(R.string.chats_scan_add_button), { tryAdd(fingerprintInput) }, enabled = fingerprintInput.isNotBlank(), big = true, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun DarkPillButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .height(44.dp)
            .clip(PillShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

/** Four rounded corner brackets that frame the scan area. */
@Composable
private fun ViewfinderCorners(modifier: Modifier) {
    Canvas(modifier) {
        val len = size.minDimension * 0.16f
        val w = 4.dp.toPx()
        val c = Color.White
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        val r = size.width; val b = size.height
        drawLine(c, Offset(0f, len), Offset(0f, 0f), w, cap); drawLine(c, Offset(0f, 0f), Offset(len, 0f), w, cap)
        drawLine(c, Offset(r - len, 0f), Offset(r, 0f), w, cap); drawLine(c, Offset(r, 0f), Offset(r, len), w, cap)
        drawLine(c, Offset(0f, b - len), Offset(0f, b), w, cap); drawLine(c, Offset(0f, b), Offset(len, b), w, cap)
        drawLine(c, Offset(r - len, b), Offset(r, b), w, cap); drawLine(c, Offset(r, b - len), Offset(r, b), w, cap)
    }
}

/** Live CameraX preview with a ZXing [QrAnalyzer] bound to it; calls [onDecoded] once and then
 * stops (the caller navigates away on success, so a second decode is never needed). */
@Composable
private fun QrScannerPreview(onDecoded: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

    LaunchedEffect(Unit) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analysis.setAnalyzer(analysisExecutor, QrAnalyzer(onDecoded))
        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis,
            )
        } catch (_: Exception) {
            // Camera bind can fail if the device has no usable back camera; the amber
            // fallback card plus manual entry field on this screen still cover that case.
        }
    }
}

/**
 * Verify in person (redesign 2026-12-04, preview `verify`). Both phones show the same code for
 * this contact: the six digits and three symbols from [SafetyCode], plus a scannable code.
 * Confirming only sets [TrustStore]'s in-memory flag (see its doc for why that is not yet real,
 * persisted, key-bound trust).
 */
@Composable
fun VerifyInPersonScreen(fingerprintHex: String, onConfirmed: () -> Unit, onNotNow: () -> Unit) {
    val sixDigit = remember(fingerprintHex) { SafetyCode.sixDigitCode(fingerprintHex) }
    val emoji = remember(fingerprintHex) { SafetyCode.threeEmoji(fingerprintHex) }
    val qrBitmap = remember(fingerprintHex) { generateQrBitmap(fingerprintHex, sizePx = 480) }
    val shortId = remember(fingerprintHex) { IdentityStore.shortIdFrom(fingerprintHex) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(BetarColors.extended.groupedBackground)) {
        BetarTopBar(title = "Verify", onBack = onNotNow, backLabel = "Chat", divider = false)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Identicon(fingerprintHex, 64.dp)
            Text("Verify #$shortId", style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.chats_verify_instruction), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Column(
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(BetarColors.extended.cell)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(sixDigit.chunked(3).joinToString(" "), style = MaterialTheme.typography.displaySmall.merge(BetarMono), color = colors.primary)
                Text(
                    emoji.joinToString("  "),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.semantics { contentDescription = "Compare these three: ${emoji.joinToString(", ")}" },
                )
                Image(
                    bitmap = qrBitmap,
                    contentDescription = stringResource(R.string.chats_verify_qr_description),
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(168.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp),
                )
            }
            InlineNotice(stringResource(R.string.chats_verify_mismatch_warning), Icons.Rounded.WarningAmber, warning = true)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BetarButton(
                stringResource(R.string.chats_verify_confirm_button),
                { TrustStore.markVerified(fingerprintHex); onConfirmed() },
                icon = Icons.Rounded.Verified,
                big = true,
                modifier = Modifier.fillMaxWidth(),
            )
            BetarButton(stringResource(R.string.chats_verify_not_now), onNotNow, style = BetarButtonStyle.Text)
        }
    }
}

/**
 * DESIGN-BRIEF.md §9 screen 9 ALT: "Show my code instead" -- the other half of scan-to-add. One
 * device shows this, the other scans it via [ScanCodeScreen]. New this pass: previously nothing
 * rendered the local identity as a scannable code at all, so "scan a code" had nothing to scan.
 */
@Composable
fun ShowMyCodeScreen(onBack: () -> Unit) {
    // One My code page for the whole app (redesign 2026-12-04); this entry point is kept so the
    // scan flow's route stays the same.
    app.betar.comm.ui.screens.you.MyCodeScreen(onBack = onBack, backLabel = "Scan")
}

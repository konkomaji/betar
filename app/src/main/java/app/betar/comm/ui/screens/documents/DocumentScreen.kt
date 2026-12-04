package app.betar.comm.ui.screens.documents

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.betar.comm.R
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import java.util.Locale

/**
 * One shared document template (redesign 2026-12-04, preview `cantprotect` and `docs`): a large
 * title, a read-aloud button, a summary card in plain words on the accent tint, then the
 * sections. Every document screen (privacy, terms, safety, permissions, licenses, about, guide)
 * uses it.
 *
 * Read aloud uses the platform [TextToSpeech]: it speaks the summary and every section body in
 * order, in the device's default voice.
 */
data class DocumentSection(val title: String?, val body: String)

@Composable
fun DocumentScreen(
    title: String,
    summary: String,
    sections: List<DocumentSection>,
    modifier: Modifier = Modifier,
    footer: @Composable (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var speaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val instance = TextToSpeech(context) { }
        tts = instance
        onDispose {
            instance.stop()
            instance.shutdown()
        }
    }

    val fullText = remember(summary, sections) {
        (listOf(summary) + sections.map { it.body }).joinToString(" ")
    }
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
    ) {
        item {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(12.dp))
            BetarButton(
                if (speaking) stringResource(R.string.doc_stop_reading_button) else stringResource(R.string.doc_read_aloud_button),
                {
                    val engine = tts ?: return@BetarButton
                    if (speaking) {
                        engine.stop()
                        speaking = false
                    } else {
                        engine.language = Locale.getDefault()
                        engine.speak(fullText, TextToSpeech.QUEUE_FLUSH, null, "document-read-aloud")
                        speaking = true
                    }
                },
                style = BetarButtonStyle.Tonal,
                icon = if (speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                small = true,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                summary,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.primary.copy(alpha = 0.10f))
                    .padding(20.dp),
            )
            Spacer(Modifier.height(26.dp))
        }
        items(sections) { section ->
            Column(Modifier.padding(bottom = 22.dp)) {
                section.title?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                }
                Text(section.body, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            }
        }
        footer?.let { item { it() } }
    }
}


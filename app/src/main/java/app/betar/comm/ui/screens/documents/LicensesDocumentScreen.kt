package app.betar.comm.ui.screens.documents

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.betar.comm.R

/** Third-party list cross-checked against app/build.gradle.kts's dependency block (2026-12-04).
 *  The Geist font ships under the SIL Open Font License 1.1, which requires its full text to
 *  travel with the font, so it is shown verbatim from res/raw. */
@Composable
fun LicensesDocumentScreen() {
    val context = LocalContext.current
    val ofl = remember {
        context.resources.openRawResource(R.raw.license_geist_ofl).bufferedReader().use { it.readText() }
    }
    DocumentScreen(
        title = stringResource(R.string.doc_licenses_title),
        summary = stringResource(R.string.doc_licenses_summary),
        sections = listOf(
            DocumentSection(stringResource(R.string.doc_licenses_third_party_title), stringResource(R.string.doc_licenses_third_party_body)),
            DocumentSection(stringResource(R.string.doc_licenses_font_title), ofl),
        ),
    )
}

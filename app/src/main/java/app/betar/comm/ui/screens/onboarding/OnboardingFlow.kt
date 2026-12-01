package app.betar.comm.ui.screens.onboarding

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private const val PREFS = "betar_onboarding"
private const val KEY_STEP = "step"

/**
 * Onboarding steps, sequenced. A plain step index rather than a nested NavHost route:
 * onboarding is strictly linear and only runs once, so there is nothing here that needs
 * back-stack semantics beyond "next step."
 *
 * Step 2 renamed 2026-11-01 from `NicknameScreen` to [IdentityScreen] for the pivot: it now
 * reveals the real identity ID (a fingerprint of the device's own key) alongside the optional
 * display username, not just a nickname field.
 *
 * The step is saved to SharedPreferences on every advance, not only held in Compose state.
 * Picking a language calls setApplicationLocales, which recreates the activity, and the app can
 * also be killed mid-onboarding (for example while a permission dialog is open). Before
 * 2026-12-02 either one sent the user back to step 0 (found on-device 2026-11-29). The saved
 * step is never cleared: once onboarding finishes, BetarApp's "done" flag (same prefs file)
 * keeps this flow from running again, so the stale value is never read.
 */
@Composable
fun OnboardingFlow(onFinished: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var step by remember { mutableIntStateOf(prefs.getInt(KEY_STEP, 0).coerceIn(0, 4)) }
    fun advanceTo(next: Int) {
        prefs.edit().putInt(KEY_STEP, next).apply()
        step = next
    }

    when (step) {
        0 -> LanguagePickerScreen(onLanguageSelected = { tag ->
            // Save first: setApplicationLocales may recreate the activity straight away.
            advanceTo(1)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        })
        1 -> IntroPagerScreen(onFinished = { advanceTo(2) })
        2 -> IdentityScreen(onDone = { advanceTo(3) })
        3 -> PermissionsExplainerScreen(onDone = { advanceTo(4) })
        4 -> BatteryGuidanceScreen(onDone = onFinished)
    }
}

package app.betar.comm

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import app.betar.comm.ui.BetarApp
import app.betar.comm.ui.theme.AppearancePrefs
import app.betar.comm.ui.theme.BetarTheme
import app.betar.comm.ui.theme.ThemeMode

/**
 * Entry point. The real screen tree lives in [app.betar.comm.ui.BetarApp]
 * (onboarding gate, then the four-destination shell: Feed, Nearby, Chats, You) -- this class
 * now only owns the theme wrapper.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val mode = AppearancePrefs.themeMode
            val dark = mode == ThemeMode.Dark
            // targetSdk 35 forces edge-to-edge on Android 15+, so the app draws under the status
            // and navigation bars whether it asks to or not. Found on a Pixel 6a (2026-11-29):
            // onboarding's bottom button sat under the 3-button nav bar and couldn't be tapped,
            // and the status-bar icons stayed white on the light background. The bar icon colour
            // follows the app's own theme choice, not the system dark-mode setting.
            DisposableEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent)
                else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            BetarTheme(
                darkTheme = dark,
                highContrast = AppearancePrefs.sunlightMode,
            ) {
                // Paint the theme background behind the bars too (otherwise the XML window
                // background, Material's default lavender, shows), then keep content inside
                // the safe area. safeDrawingPadding consumes the insets, so nested Scaffolds
                // don't pad a second time.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.safeDrawingPadding()) {
                        BetarApp()
                    }
                }
            }
        }
    }
}

/** Reused by the onboarding permissions-explainer screen so there is exactly one place that
 *  decides which permissions the mesh actually needs. */
internal fun requiredMeshPermissions(): Array<String> {
    // minSdk is 31, so the runtime Nearby Devices permissions always exist.
    val bluetooth = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
    )
    // Wi-Fi Direct discovery (WifiDirectTransportDriver, now driven via MultiTransport/
    // MeshCoordinator) needs its own runtime grant independent of Bluetooth's: the framework
    // requires ACCESS_FINE_LOCATION for P2P service discovery on API 29-32 regardless of
    // Bluetooth's own permission model (which stopped needing location at API 31), and
    // NEARBY_WIFI_DEVICES from API 33+. Without this, WifiDirectTransportDriver.start() throws
    // at runtime on a real device even though `bluetooth` above already grants everything BLE
    // needs -- caught by re-reading what the driver actually calls, not assumed from the BLE list.
    val wifiDirect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION) // API 31-32
    }
    // The foreground service's persistent notification needs this at runtime on API 33+.
    val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        emptyArray()
    }
    return (bluetooth.toSet() + wifiDirect.toSet() + notifications.toSet()).toTypedArray()
}

/** Both location permissions, always requested as a pair: Android 12+ ignores a request for
 *  ACCESS_FINE_LOCATION alone, and the user may grant only the approximate one. */
internal val locationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

internal fun hasAnyLocationPermission(context: android.content.Context): Boolean =
    locationPermissions.any {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

/** Permissions the onboarding screen lists but the mesh itself does not need: location (to tag
 *  a post to a room, or share it once in a chat). Asked for in the same onboarding dialog as
 *  [requiredMeshPermissions], since the screen promises it, but every feature that uses it also
 *  checks again at the point of use. Denying it never blocks the mesh. The microphone was dropped
 *  2026-12-03 with voice notes (cut for V1). */
internal fun optionalOnboardingPermissions(): Array<String> = locationPermissions

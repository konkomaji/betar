package app.betar.comm.onion

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.betar.comm.MeshCoordinator
import java.util.concurrent.ConcurrentHashMap
import uniffi.mesh_core.FfiException
import uniffi.mesh_core.FfiIdentity
import uniffi.mesh_core.FfiMeshTransport
import uniffi.mesh_core.FfiOnionOutcome
import uniffi.mesh_core.FfiOnionRouter
import uniffi.mesh_core.envelopeUnpack
import uniffi.mesh_core.onionSelectRoute

private const val TAG = "OnionService"
private const val PREFS_NAME = "mesh_onion"
private const val PREF_RELAY_ENABLED = "relay_enabled"

/** First byte of an onion packet frame on the link. Ordinary mesh frames (`relay.rs`'s
 *  `ContactMessage`) always start with `WIRE_VERSION` (`1`), so any frame starting with a
 *  different byte can't be a mesh frame. Kept in Kotlin, not Rust, because `FfiOnionRouter`
 *  hands the transport raw packet bytes and this side owns how they're framed on the link. */
internal const val FRAME_ONION_PACKET: Byte = 0xA0.toByte()

/** First byte of a relay hello: `[0xA1][32-byte X25519 onion address]`. Sent only by a device
 *  that has opted in to relaying (see [OnionService.relayEnabled]). */
internal const val FRAME_ONION_HELLO: Byte = 0xA1.toByte()

private const val ADDRESS_BYTES = 32

/** Per-peer cap on inbound onion packets. Onion packets don't pass through `RelayEngine`, so
 *  they skip the mesh's own proof-of-work puzzle and rate limits. Without some cap here, a
 *  neighbor could make this device forward packets as fast as it can send them. */
private const val MAX_PACKETS_PER_WINDOW = 30
private const val RATE_WINDOW_MS = 60_000L

/**
 * Android wiring for the Sphinx-style onion-routing fallback: owns one [FfiOnionRouter]
 * (`core/src/ffi_onion.rs`), feeds it inbound onion frames, and gives it a transport that frames
 * its forwarded packets so the next hop can tell them apart from mesh frames.
 *
 * **Fallback-only, unchanged scope:** nothing in the default Direct/Group/Feed send paths calls
 * [sendEnvelopeViaOnion]. A device that never enables relaying and never calls that function
 * behaves exactly as before.
 *
 * **Relaying is opt-in, default off.** A relay has to tell its neighbors its onion address, and
 * that address is the device's long-term X25519 agreement key (`onion.rs` deliberately doesn't
 * mint a separate one). Announcing it on every link makes this device recognizable to anyone
 * nearby who sees the same key again somewhere else. That is a real cost, so the user turns it
 * on. Devices that don't relay still *learn* relays' addresses from their hellos, so they can
 * send through them.
 *
 * **Final hop is an exit relay.** When a packet's last layer is peeled here, the payload is
 * treated as a mesh envelope and injected into this device's store via `composeLocal`, which
 * floods it on like any local post. The mesh then sees the exit relay as the envelope's first
 * sender, not the device that built the packet. That hides who *physically* introduced the
 * envelope, nothing more: anything the envelope itself names (a Direct envelope's sender
 * fingerprint, a signed post's author key) stays visible after exit.
 *
 * **What is NOT solved, stated plainly:**
 * - No topology knowledge. A device knows only its own neighbors' addresses (from hellos), so
 *   [sendEnvelopeViaOnion] builds routes from those. A 3-hop route only delivers if hop 1 is
 *   directly linked to hop 2, and hop 2 to hop 3. That holds in a cluster where everyone is in
 *   range of everyone, and fails otherwise (hop 1 errors with "no registered peer" and drops).
 * - Hellos aren't authenticated. A neighbor can claim any address. It can't read a packet sent to
 *   an address it doesn't hold the key for, so a lie only drops traffic, it doesn't break
 *   confidentiality.
 * - Route selection is deterministic (`onion.rs`'s `select_route`). Neighbor order is shuffled
 *   here before the call, which helps only against an observer who can't see this device's
 *   neighbor list.
 * - Packet size shrinks per hop (`CRYPTOGRAPHY.md` §7.3), so position in the route can leak.
 * - No on-device or multi-device verification yet. This host can't run two devices.
 */
class OnionService(
    context: Context,
    private val identity: FfiIdentity,
    private val coordinator: MeshCoordinator,
) : MeshCoordinator.SideChannel {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Prefixes [FRAME_ONION_PACKET] on everything the router forwards. start/stop are no-ops:
     *  the mesh transport's lifetime belongs to [MeshCoordinator], not to this router. */
    private val framingTransport = object : FfiMeshTransport {
        override fun start(serviceId: ByteArray) = Unit
        override fun stop() = Unit
        override fun send(peerHandle: ULong, frame: ByteArray) {
            coordinator.transport.send(peerHandle, byteArrayOf(FRAME_ONION_PACKET) + frame)
        }
    }

    private val router = FfiOnionRouter(identity, framingTransport)
    private val myAddress: ByteArray = router.myAddress()

    /** Neighbors that announced an onion address, by mesh peer handle. */
    private val neighborAddresses = ConcurrentHashMap<ULong, ByteArray>()

    private class RateWindow(var startMs: Long, var count: Int)
    private val rateWindows = ConcurrentHashMap<ULong, RateWindow>()

    var relayEnabled by mutableStateOf(prefs.getBoolean(PREF_RELAY_ENABLED, false))
        private set

    /** How many neighbors currently announce themselves as relays. For the settings UI. */
    var knownRelayCount by mutableStateOf(0)
        private set

    fun updateRelayEnabled(enabled: Boolean) {
        if (enabled == relayEnabled) return
        relayEnabled = enabled
        prefs.edit().putBoolean(PREF_RELAY_ENABLED, enabled).apply()
        if (enabled) {
            // Announce to peers that were already connected before the switch was turned on.
            coordinator.transport.connectedPeerHandles().forEach { sendHello(it) }
        }
        // Turning it off doesn't un-announce: there is no "withdraw" frame, and neighbors that
        // already saw the address can't be made to forget it. New links just won't get a hello,
        // and inbound packets stop being forwarded (see onFrame).
    }

    // ---- MeshCoordinator.SideChannel ----------------------------------------------------

    override fun onPeerConnected(peerHandle: ULong) {
        if (relayEnabled) sendHello(peerHandle)
    }

    override fun onFrame(peerHandle: ULong, bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        when (bytes[0]) {
            FRAME_ONION_HELLO -> handleHello(peerHandle, bytes)
            FRAME_ONION_PACKET -> handlePacket(peerHandle, bytes)
            else -> return false
        }
        return true
    }

    override fun onPeerLost(peerHandle: ULong) {
        if (neighborAddresses.remove(peerHandle) != null) knownRelayCount = neighborAddresses.size
        rateWindows.remove(peerHandle)
        router.forgetPeer(peerHandle)
    }

    // ---- Sending ------------------------------------------------------------------------

    /**
     * Send [envelopeBytes] (a complete packed envelope, e.g. from `envelopePack`) through a
     * 3-hop onion route made of current relay neighbors. The last hop injects it into the mesh
     * (see the class doc). Returns false, without sending anything, if fewer than
     * [OnionRelay.hopCount] relays are known, if the packet can't be built, or if the first
     * hop's send fails. **True means handed to hop 1, not delivered**; there is no ack.
     */
    fun sendEnvelopeViaOnion(envelopeBytes: ByteArray): Boolean {
        val snapshot = neighborAddresses.entries.map { it.key to it.value }.shuffled()
        if (snapshot.size < OnionRelay.hopCount) {
            Log.i(TAG, "sendEnvelopeViaOnion: only ${snapshot.size} relays known, need ${OnionRelay.hopCount}")
            return false
        }
        val (firstHandle, firstAddress) = snapshot[0]
        val exitAddress = snapshot.last().second
        val route = try {
            // select_route keeps candidate order and puts `destination` last, so listing the
            // chosen first hop first pins it to hop 1, the one neighbor this device sends to.
            onionSelectRoute(snapshot.map { it.second }, exitAddress, OnionRelay.hopCount.toUInt())
        } catch (e: FfiException) {
            Log.w(TAG, "onion route selection failed: ${e.message}")
            return false
        }
        if (!route[0].contentEquals(firstAddress)) {
            Log.w(TAG, "onion route didn't start at the chosen neighbor; not sending")
            return false
        }
        val packet = OnionRelay.buildOnionPacket(route, envelopeBytes) ?: return false
        return try {
            coordinator.transport.send(firstHandle, byteArrayOf(FRAME_ONION_PACKET) + packet)
            true
        } catch (e: Exception) {
            Log.w(TAG, "sending onion packet to first hop $firstHandle failed", e)
            false
        }
    }

    // ---- Internals ----------------------------------------------------------------------

    private fun sendHello(peerHandle: ULong) {
        try {
            coordinator.transport.send(peerHandle, byteArrayOf(FRAME_ONION_HELLO) + myAddress)
        } catch (e: Exception) {
            Log.w(TAG, "onion hello to $peerHandle failed", e)
        }
    }

    private fun handleHello(peerHandle: ULong, bytes: ByteArray) {
        if (bytes.size != 1 + ADDRESS_BYTES) {
            Log.w(TAG, "malformed onion hello from $peerHandle (${bytes.size}B)")
            return
        }
        val address = bytes.copyOfRange(1, bytes.size)
        if (address.contentEquals(myAddress)) return
        try {
            router.registerPeer(peerHandle, address)
        } catch (e: FfiException) {
            Log.w(TAG, "registerPeer failed for $peerHandle: ${e.message}")
            return
        }
        neighborAddresses[peerHandle] = address
        knownRelayCount = neighborAddresses.size
    }

    private fun handlePacket(peerHandle: ULong, bytes: ByteArray) {
        if (!allowPacket(peerHandle)) {
            Log.w(TAG, "onion packet rate limit hit for $peerHandle; dropping")
            return
        }
        val packet = bytes.copyOfRange(1, bytes.size)
        if (relayEnabled) {
            // The router peels once and either forwards (via framingTransport) or hands back
            // the final payload.
            try {
                when (val r = router.onPacket(packet)) {
                    is FfiOnionOutcome.Forwarded -> Unit
                    is FfiOnionOutcome.Delivered -> deliverAsExit(r.payload)
                }
            } catch (e: FfiException) {
                // Not decryptable under our key, or the next hop isn't one of our neighbors (see
                // the class doc).
                Log.w(TAG, "onion packet from $peerHandle not forwarded: ${e.message}")
            }
        } else {
            // Not relaying: a sender can still pick this device as a final hop if it learned the
            // address some other way, so accept final delivery, but never forward.
            when (val outcome = OnionRelay.peelOnionLayer(identity, packet)) {
                is OnionRelay.Outcome.Delivered -> deliverAsExit(outcome.payload)
                is OnionRelay.Outcome.Forward, OnionRelay.Outcome.NotForThisDevice -> Unit
            }
        }
    }

    private fun deliverAsExit(payload: ByteArray) {
        try {
            envelopeUnpack(payload) // validate before it goes anywhere near the store
        } catch (e: Exception) {
            Log.w(TAG, "onion payload isn't a valid envelope; dropping")
            return
        }
        try {
            coordinator.node().composeLocal(payload, (System.currentTimeMillis() / 1000L).toULong())
        } catch (e: Exception) {
            Log.w(TAG, "composeLocal of onion-delivered envelope failed", e)
        }
    }

    private fun allowPacket(peerHandle: ULong): Boolean {
        val now = System.currentTimeMillis()
        val window = rateWindows.getOrPut(peerHandle) { RateWindow(now, 0) }
        synchronized(window) {
            if (now - window.startMs >= RATE_WINDOW_MS) {
                window.startMs = now
                window.count = 0
            }
            window.count++
            return window.count <= MAX_PACKETS_PER_WINDOW
        }
    }
}

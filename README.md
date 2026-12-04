<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset=".github/assets/banner-dark.png">
  <img src=".github/assets/banner-light.png" width="100%" alt="Betar (বেতার): social and chat that keeps working, no matter who tries to shut it off. Three phones show the Feed, a chat and the My code page.">
</picture>

# Betar

**Social and chat that keeps working, no matter who tries to shut it off.**

[![Status](https://img.shields.io/badge/status-pre--alpha-orange)](https://github.com/konkomaji/project-mesh/blob/main/docs/IMPLEMENTATION-STATUS.md)
[![Android](https://img.shields.io/badge/Android-12%2B-0A7A5A?logo=android&logoColor=white)](#building)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0A7A5A?logo=kotlin&logoColor=white)](app/)
[![Core](https://img.shields.io/badge/core-Rust%20%C2%B7%20Project%20Mesh-0A7A5A?logo=rust&logoColor=white)](https://github.com/konkomaji/project-mesh)
[![Encryption](https://img.shields.io/badge/chat-end--to--end%20encrypted-0A7A5A)](https://github.com/konkomaji/project-mesh/blob/main/docs/CRYPTOGRAPHY.md)
[![Code licence](https://img.shields.io/badge/code%20licence-AGPL--3.0--or--later-lightgrey)](LICENSE)

**[Website](https://konkomaji.com/betar/)** &middot; **[Releases](https://github.com/konkomaji/betar/releases)** &middot; **[Changelog](CHANGELOG.md)** &middot; **[Protocol: Project Mesh](https://github.com/konkomaji/project-mesh)**

**Developed by [Konko Maji](https://konkomaji.com/)**

</div>

---

Betar is a censorship-resistant social platform with chat, for Android. There is no server, no
account and no phone number. Your phone talks directly to phones near it. When any phone nearby
reaches the internet, it carries posts out to public relays and brings new posts back.

**Betar** (বেতার) is Bengali for radio. Literally it means *be-* (without) *tar* (wire).

<picture>
  <source media="(prefers-color-scheme: dark)" srcset=".github/assets/travel-dark.png">
  <img src=".github/assets/travel-light.png" width="100%" alt="How a post travels: 1, you post and your phone signs it. 2, it hops phone to phone over Bluetooth and Wi-Fi Direct. 3, when any phone is online, it reaches open Nostr relays. 4, people far away read it and can add notes.">
</picture>

## Why

A platform that depends on a server can be subpoenaed, throttled or shut off. In 2026, Iran had
an 88-day national internet shutdown. France's government asked its mobile carriers to be ready
to block four social platforms. India ordered GitHub to restrict three repositories of Bitchat,
a Bluetooth-mesh messenger. Betar has no server, so there is no single thing to shut off.

## Features

Betar is pre-alpha. The status column says how far each feature is verified.

| Feature | What it does | Status |
|---|---|---|
| **Feed** | Posts live in location rooms: block, city, region or country. Newest first. There is no ranking algorithm. Posts are public and signed. | Built. Not yet tested between two phones. |
| **Images in posts** | A small thumbnail travels over the mesh. The full image goes to a blob server when a relay is reachable. | Built. Not yet tested between two phones. |
| **1:1 chat** | End-to-end encrypted: Noise, Double Ratchet, and post-quantum PQXDH for first contact. One-shot location share. | Built. Earlier versions tested on an emulator. Not yet tested between two phones. |
| **Group chat** | MLS groups (RFC 9420). Add and remove members, refresh keys, leave. | Built. Not yet tested between two phones. |
| **Channels** | Rooms that open with a shared passphrase. A channel is only as private as its passphrase. | Built. Earlier versions tested on an emulator. |
| **Community Notes** | Anyone can add a note with two source links. A public, deterministic score decides which notes show. A post's ⋯ menu shows "Add a note" first. | Built. Not yet tested between two phones. |
| **Phone to phone** | Bluetooth LE mesh (multi-hop, store-carry-forward) and Wi-Fi Direct. | Built. One Bluetooth link seen between two real phones. |
| **Relay bridge** | Bridges posts to and from Nostr relays when any phone in range is online. | Built. Not yet tested on a phone. |
| **Onion routing** | A fallback path only, not the default. Relaying for others is off by default. | Wired in. Nothing sends through it yet. |
| **Identity** | A keypair made on your phone. A short ID (for example `#K7Q2XA`) is its fingerprint. One shared My code page shows your QR. | Built. The ID was tested on real phones. The new My code page was not. |
| **Panic wipe** | Erases local data and retires your ID. | The core can wipe its store. The app does not call it yet, so the Privacy screen says Not built yet. |

**Not in Betar:** voice notes, language selection and continuous live location. Betar ships in
English (US) only.

**Not done yet:**

- The 2026-12-03/04 redesign has **not been tested on a phone yet**. It builds and passes lint.
- No message has been sent between two real phones yet.
- There has been **no independent security audit**.
- Every screen now uses the new design. The screens restyled on 2026-12-04 have not been on a
  phone yet either.
- iOS comes later. LoRa radio support is Phase 3 planning.

Do not rely on Betar for anything where a failure could put you at risk.

## Design

The app was redesigned on 2026-12-03 and 2026-12-04:

- Three tabs, **Feed, Chats and You**, in a full-width bottom bar. There is no floating button.
- **Nearby** opens from a signal pill at the top of each tab. The pill shows the mesh state.
- The **Relay Dots** logo: three dots (phones) and two arcs. The signal hops from dot to dot, and
  no dot is the centre.
- The **Geist** font (SIL OFL 1.1) is bundled. Text sizes follow the system font size. There is
  no in-app text-size setting.
- One green accent (`#0A7A5A` light, `#3DD9A4` dark). Caution messages are amber. Real errors are
  red.
- Calm by design: no like counts, no streaks, no "For You" sort.

The full design rules are in Project Mesh's
[`DESIGN-BRIEF.md`](https://github.com/konkomaji/project-mesh/blob/main/docs/DESIGN-BRIEF.md),
section 0.

## Screens

<img src=".github/assets/screens.png" width="100%" alt="Four phone screens: the Feed with a Community Note, the post menu with Add a note first, an end-to-end encrypted chat, and the My code page with a QR code.">

These images come from the **design preview**, not from the app on a phone. The app follows this
design. Some details in the preview are not built yet: repost, bookmarks, mute and block, the
signal tip and disappearing messages. Real screenshots will replace these after the phone test.

## Built on Project Mesh

Betar is the Android app. The protocol, the cryptography and the Rust core are
**[Project Mesh](https://github.com/konkomaji/project-mesh)**. This repo includes Project Mesh as
a git submodule at `core/`. Report protocol or cryptography issues there.

Read the [whitepaper](https://github.com/konkomaji/project-mesh/blob/main/WHITEPAPER.md) and the
[threat model](https://github.com/konkomaji/project-mesh/blob/main/docs/THREAT-MODEL.md) to see
what Betar does and does not claim.

## Get the app

There is no current release of the redesigned app. The older `v0.1.x-prealpha` APKs are on the
[Releases](https://github.com/konkomaji/betar/releases) page. They predate the 2026-10-31 pivot
and do not have the features above.

Betar will ship through F-Droid and direct APK download first. An app store can remove an app on
request. A direct APK cannot be pulled back the same way. Betar is not on F-Droid yet.

## Building

### Requirements

- Android 12 (API 31) or later on the phone. The app targets and compiles against API 35.
- JDK 17.
- Android SDK with platform 35, and NDK r27c (`27.2.12479018`).
- Rust through `rustup`. The submodule's `rust-toolchain.toml` pins Rust 1.96.0.
- [`cargo-ndk`](https://github.com/bbqsrc/cargo-ndk) (tested with 4.1.2).

### Steps

1. Clone with the submodule:

   ```sh
   git clone --recurse-submodules https://github.com/konkomaji/betar.git
   cd betar
   ```

   If you already cloned it, run `git submodule update --init`.

2. Tell Gradle where the Android SDK is. Create `local.properties` with
   `sdk.dir=/path/to/Android/Sdk`. Use forward slashes, also on Windows.

3. Set `ANDROID_NDK_HOME` to the NDK r27c folder.

4. Build the Rust core for Android. Run this in `core/`, so that the pinned toolchain gets the
   targets:

   ```sh
   cd core
   rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
   cargo ndk -o ../app/src/main/jniLibs \
     -t arm64-v8a -t armeabi-v7a -t x86_64 \
     build --release -p mesh-core
   cd ..
   ```

   The libraries are not committed. See
   [`app/src/main/jniLibs/README.md`](app/src/main/jniLibs/README.md) for the 16 KB page
   alignment check and how to confirm the copied `.so` files are not empty.

5. Build the app and run lint:

   ```sh
   ./gradlew assembleDebug
   ./gradlew lintDebug
   ```

   The debug APK is in `app/build/outputs/apk/debug/`.

The Kotlin bindings for the core are committed at
`app/src/main/java/uniffi/mesh_core/mesh_core.kt`. If you change `core/`, regenerate them with
the steps in the [Project Mesh README](https://github.com/konkomaji/project-mesh#building-and-testing-the-core).

Release builds need a signing key in `keystore.properties`. That file is not in the repo.

## Contributing and security

See [`CONTRIBUTING.md`](CONTRIBUTING.md). Report security issues privately, as
[`SECURITY.md`](SECURITY.md) explains.

## Licence

Code: [AGPL-3.0-or-later](LICENSE). The bundled Geist font is under the SIL Open Font License
1.1.

**Developed by [Konko Maji](https://konkomaji.com/)**

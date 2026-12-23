# Uniland — Origin Island Activity Hub

A standalone, OriginOS-inspired floating dynamic island, notification manager, media controller, and Pull-to-Send quick-share shelf built with **Kotlin + Jetpack Compose + Rust (JNI/NDK)**.

Part of the **Uni Ecosystem**:
- **Uniland** (`com.smarak.uniland`) — Dynamic Island & Activity Hub *(this repo)*
- [**Unigal**](https://github.com/SmarakDA5/Unigal) (`com.smarak.unigal`) — Photo & Video Gallery + Rust Image Editor
- [**Unicam**](https://github.com/SmarakDA5/Unicam) (`com.smarak.unicam`) — Native CameraX Photo & Video Capture
- [**Unicall**](https://github.com/SmarakDA5/Unicall) (`com.smarak.unicall`) — Dialer, Contacts, Call History & Telecom InCall UI

## Target Device & Compatibility
- Primary calibration: **Vivo V2338** (Android 16 / OriginOS 6, `1080×2408`, `440 dpi`, centered punch-hole `64px` wide / `96px` top inset)
- Supported range: **Android 8.0 (API 26) – Android 16 (API 36)**
- Zero root, zero Shizuku, zero hidden API reflection — strictly public Android APIs.

## Architecture
- `app/` — Entry point, floating pill navigation shell, manifest, Quick Settings tile registration
- `core/common`, `core/communication`, `core/datastore`, `core/design`, `core/permissions`, `core/rust`
- `feature/overlay` — `UnilandOverlayService` (`TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE`, `DisplayCutout` aware) & Compose Island UI (Idle, Compact Pill, Split Dual-Island, Expanded Card)
- `feature/media` — `MediaSessionManager` bridge for third-party players (Spotify, YouTube, Watchkitty, podcasts)
- `feature/notifications` — `NotificationListenerService`, timer/download parsing, inline `RemoteInput` quick replies
- `feature/calls` — Explicit ecosystem live-activity receiver (`com.smarak.ecosystem.ACTION_LIVE_ACTIVITY`)
- `feature/dragdrop` — Pull-to-Send Quick Share Shelf (`ShareTargetActivity` for `ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
- `feature/settings` — Live punch-hole calibration, 4 themes (Pure Black OLED, Retro Dark, Frosted Glass, Dynamic Material You), OriginOS battery guide
- `rust/uniland-core` — Rust activity priority queue, dual-island pairing, notification text parser, smooth waveform synthesizer, and fuzzy destination search

## Build Instructions

### 1. Compile Rust Native Libraries
```powershell
# Windows (PowerShell)
powershell -ExecutionPolicy Bypass -File scripts\build-rust.ps1
```
```bash
# macOS / Linux
./scripts/build-rust.sh
```
Run unit tests:
```bash
cd rust && cargo test
```

### 2. Build APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk` (release artifact published as `Uniland.apk`).

## Install via ADB
```bash
adb install -r Uniland.apk
```

## Documentation
- [Device Testing Checklist](docs/TESTING_CHECKLIST.md)
- [Troubleshooting & OriginOS Battery Guide](docs/TROUBLESHOOTING.md)

## Platform Limitations
- Third-party `MediaSession` controls depend on each app exposing an active Android `MediaSession` and notification-listener access.
- Android restricts direct cross-app drag-and-drop onto non-focusable overlays; `ShareTargetActivity` provides a reliable system Share Sheet handoff alongside the in-app drop shelf.

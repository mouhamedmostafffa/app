# Dynamic Island v2.1

Android Dynamic Island-style accessibility overlay built with Kotlin and Jetpack Compose.

## v2.1 updates
- Flat, neutral island styling; removed accent/notification colour washes and gradients from the app shell and preview.
- Eight animation presets: Fluid, Snappy, Calm, Bouncy, Elastic, Glide, Pop and Gentle.
- Camera and microphone privacy activity now uses icon-only indicators.
- Incoming calls use an avatar-first layout with separate decline/answer controls when notification data is available.
- Timer and screen-recording compact cards use dedicated Apple-inspired control layouts.
- Hotspot status is best-effort; its action opens Android tethering settings because normal apps cannot directly control the system tethering hotspot on current Android releases.
- Lock-screen mode suppresses notification previews and the toolbox while keeping non-sensitive live activities visible where Android permits accessibility overlays.
- Volume replacement uses a separate vertical side HUD, outside the Dynamic Island. Holding a hardware volume key repeats volume changes while pressed. Enable both **Volume HUD** and **Replace system volume panel**, then allow the accessibility service to filter hardware keys.

## Requirements
- Android 13 (API 33) or newer (minSdk 33).
- Accessibility service enabled for the overlay, gestures and optional hardware volume key filtering.
- Notification access enabled for notification and media activities.
- Optional runtime permissions are requested or can be enabled from the app's permissions section.

## Notes and platform limitations
- Android and OEM firmware control whether accessibility overlays remain visible and touchable over the lock screen. Secure keyguard surfaces are not bypassed.
- A third-party app cannot force-enable or disable the system tethering hotspot through a public API. The hotspot tile opens the system tethering page; state detection depends on the OEM exposing its AP-state broadcast/setting.
- The volume replacement option depends on Android granting this accessibility service key-event filtering. If another accessibility service owns the filter or the OEM blocks it, the regular system volume UI may remain.
- Camera and microphone indicators are based on public CameraManager and AudioManager activity callbacks, so exact attribution can vary by Android build.

## Build
Open the repository in Android Studio or run `./gradlew :app:assembleDebug`. GitHub Actions uses `.github/workflows/build.yml` to assemble the debug APK.

# Dynamic Island — Android 2.0

## Build APK with GitHub Actions
1. Extract this ZIP and upload its **contents directly** to the root of a GitHub repository. The `.github` folder must be directly beside `app`, `build.gradle.kts`, and `settings.gradle.kts`.
2. Open **Actions → Build Android APK**. Pushes to the repository run the workflow automatically; you can also run it manually.
3. Download the `DynamicIsland-debug-apk` artifact and install `app-debug.apk`.

## First launch
1. On Android versions that require it, open App info → three-dot menu → **Allow restricted settings**.
2. Enable the Accessibility service and Notification access. Grant notification, phone, microphone, activity recognition and location permissions only for the features you use.
3. Grant Camera permission only if you want the flashlight shortcut. Grant Calendar permission only if you want the Agenda tab to show events.
4. For Do Not Disturb controls, explicitly grant Notification Policy access from Android settings when prompted.
5. Exclude the app from battery optimization if you want more reliable background operation. On Xiaomi/MIUI/HyperOS, also enable Autostart, set battery use to Unrestricted and lock the app in Recents where available.

## Controls
- Tap the island to expand/collapse; when two activities are visible, tap either segment to open that activity.
- Long press, double tap, swipe up/down and horizontal swipe are configurable in the Gestures tab.
- Swipe down can open the Toolbox. Horizontal swipe can cycle the active event stack.
- Quick Peek is available as a configurable gesture action and auto-collapses after a short preview.

## What's included
- Arabic/English interface, Glass presets, gradient presets, live appearance preview, adaptive sizing, position, opacity, blur, border, glow, per-activity colors and animation presets.
- Concurrent activities: calls, media, notifications, timers/stopwatch, recording, privacy, charging, volume and other transient system events.
- Toolbox: timer, calculator, system status and network speed, weather/prayer information, clipboard, notes, quick controls and a calendar agenda.
- Quick Controls: flashlight, Do Not Disturb and user-selected app shortcuts.
- Notification filtering by selected application packages; JSON settings backup/restore; configurable gestures and visibility rules.

## Android limitations
- Replacing the system volume panel is optional and best-effort. It requires Accessibility key-event filtering; another Accessibility service or OEM behavior may prevent it from working.
- Window background blur depends on the Android compositor and device support.
- Calendar, flashlight and Do Not Disturb need the relevant user-granted permissions. The app does not bypass permission prompts.
- Screen-recording and call controls can only use actions exposed by the phone's system notifications/APIs.
- Closing the main screen or removing it from Recents should not stop the Accessibility-based overlay, but Android battery management may still stop background services. Force Stop and Clear Data cannot be bypassed.

See `FEATURE_ROADMAP.md` for the exact status and limits of all 50 selected features. The source was statically inspected and XML/YAML validated; a real Android build and device test must be completed by GitHub Actions/on the target device because this workspace has no Android SDK or Gradle installation.

# Dynamic Island — Android

## Build APK (GitHub Actions)
1. Upload the **contents** of this folder to the root of a GitHub repository.
2. Open **Actions → Build APK**. A push builds automatically; you can also run the workflow manually.
3. Download the `DynamicIsland-APK` artifact and install `app-debug.apk`.

## First launch (Android 13+)
1. Open App info → the three-dot menu → **Allow restricted settings**, when Android requires it.
2. Open the app and enable Accessibility, Notification access, notification permission, and the battery exemption as needed.
3. On Xiaomi/MIUI/HyperOS, enable Autostart, set battery usage to Unrestricted, and lock the app in Recents when the device offers that option.

## Controls
- Tap: expand/collapse; on the idle island, open the Toolbox.
- Long press: open the app.
- Swipe down: Toolbox; swipe up: dismiss the current event; horizontal swipe: cycle events.
- All gestures can be reassigned in the Gestures tab.

## App features
The app includes Arabic and English UI, appearance presets, size and position controls, configurable modules, media playback controls, notifications, calls, timers, device information, weather/prayer information, clipboard, notes, and voice recording.

## Background behavior
The island is drawn by an Android Accessibility Service, not by the main Activity. Closing the app screen or removing its task from Recents should not normally close the island while the Accessibility Service remains enabled. Android and some device manufacturers may still stop background services under aggressive battery management. A user force-stop or clearing app data cannot be bypassed by an app; reopen the app and re-enable its required services afterward. Clearing cache alone should not erase saved settings.

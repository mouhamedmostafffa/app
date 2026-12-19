# Dynamic Island 2.0 — 50-feature coverage

This release consolidates the existing project features with the 2.0 additions. Status describes source-code functionality, not a guarantee that every OEM exposes every Android capability identically. Device testing is still required for accessibility, background operation, blur and audio key filtering.

| # | Feature | Status in 2.0 |
|---:|---|---|
| 1 | Adaptive expansion and width | Implemented: width follows activity mode and available display width. |
| 2 | Fluid morph animation | Implemented: spring resizing and AnimatedContent with Fluid / Snappy / Calm presets. |
| 3 | Live Appearance Studio | Implemented: live preview plus shape, size, color, opacity, blur, border and glow controls. |
| 4 | Smart activity priority | Implemented: priority modes; calls retain highest priority. |
| 5 | Activity stacking | Implemented with a two-segment compact view, expanded secondary strip, overflow count and swipe cycling. |
| 6 | Gesture editor | Implemented: per-gesture action selectors. |
| 7 | Glass presets | Implemented: theme presets and gradient presets. |
| 8 | Smart context | Implemented: foreground-app rules, fullscreen/landscape behavior and activity priority. |
| 9 | Auto collapse | Implemented: configurable timeout; 0 disables it. Quick Peek uses a short timeout. |
| 10 | Floating position | Implemented: horizontal and vertical position offsets. |
| 11 | Music player | Implemented: active media session metadata and transport controls. |
| 12 | Focus timer | Implemented: configurable Pomodoro focus/break timer. |
| 13 | Stopwatch | Implemented in TimerEngine and Toolbox. |
| 14 | Call activity | Implemented subject to Android/OEM call state and action availability. |
| 15 | Battery widget | Implemented in System panel: level, charge state, power and temperature. |
| 16 | Internet speed | Implemented in System panel: RX/TX throughput sampling. |
| 17 | Network status | Implemented: Wi-Fi/mobile/VPN/Ethernet status and network-change activity. |
| 18 | Clipboard preview | Implemented: clipboard history and quick paste/preview tools. |
| 19 | Volume HUD | Implemented: stream-aware volume HUD and optional Accessibility key interception. Native volume UI replacement is OEM/service dependent. |
| 20 | Screen recording activity | Implemented when the device exposes a recognizable screen-recording notification and stop action. |
| 21 | Swipe left/right | Implemented: cycles active events. |
| 22 | Double tap | Implemented: configurable action. |
| 23 | Long press | Implemented: configurable action. |
| 24 | Swipe down | Implemented: configurable action, defaults to Toolbox. |
| 25 | Swipe up | Implemented: configurable action, defaults to dismiss. |
| 26 | Activity switching | Implemented: segment selection and activity cycling. |
| 27 | Gesture editor | Implemented: action assignment for all gestures. |
| 28 | Gesture threshold | Implemented: adjustable threshold. |
| 29 | Live preview | Implemented: preview follows the selected appearance settings. |
| 30 | Glass presets | Implemented: presets and appearance toggles. |
| 31 | Custom gradients | Implemented: accent blend plus violet, blue, emerald and amber gradients. |
| 32 | Dynamic blur | Implemented through Android window blur-behind where supported; compositor/OEM may ignore it. |
| 33 | Border and glow tuning | Implemented: separate controls. |
| 34 | Custom corner radius | Implemented: shape and custom top/bottom radius controls. |
| 35 | Animation presets | Implemented: Fluid, Snappy and Calm. |
| 36 | Per-activity themes | Implemented: distinct call, media, timer, notification, volume, privacy and recording accents. |
| 37 | Icon packs | Implemented with three built-in styles: Minimal, Solid and Monogram. Importing third-party icon packs is not included. |
| 38 | Custom backgrounds | Implemented through background/accent palettes, theme presets, opacity and gradient presets; arbitrary photo backgrounds are not included. |
| 39 | Focus mode | Implemented with focus and break timer modes. |
| 40 | Upcoming events | Implemented: Calendar agenda for the next seven days after READ_CALENDAR permission is granted. |
| 41 | Quick notes | Implemented: text notes and voice recording tools. |
| 42 | Flashlight shortcut | Implemented through CameraManager when CAMERA permission and flash hardware are available. |
| 43 | Do Not Disturb | Implemented: status events and toggle in Quick Controls after the user grants Notification Policy access in Android settings. |
| 44 | Charging animation | Implemented as a short animated charging event when power is connected; charging state and power are also shown in System. |
| 45 | Custom shortcuts | Implemented: choose installed apps and launch them from Quick Controls. |
| 46 | Smart context | Implemented: app visibility rules, active events and configurable priority. More third-party context providers are not included. |
| 47 | Notification filtering | Implemented: all / selected-only / exclude-selected package filters. Calls and system recording events remain separately prioritized. |
| 48 | Battery optimization monitor | Implemented: service and battery-exemption health checks with OEM guidance. |
| 49 | Backup and restore | Implemented: settings JSON export/import through the clipboard. |
| 50 | Responsive multi-device UI | Implemented: available-width sizing with adaptive compact/expanded layouts. Foldable/tablet physical validation is still required. |

## Android and device limits

- **Volume panel replacement:** optional Accessibility key-event interception consumes volume keys and adjusts the stream without requesting the system UI. A competing Accessibility service or OEM key handling may prevent interception; the normal system panel may remain visible.
- **Blur:** `FLAG_BLUR_BEHIND` is best-effort and requires compositor support. A device may show a translucent gradient without true background blur.
- **Do Not Disturb:** the user must explicitly grant Notification Policy access in Android settings. The app does not grant this permission itself.
- **Calendar:** READ_CALENDAR is requested only so the user can choose to display events. Denying it leaves the rest of the app usable.
- **Flashlight:** requires camera runtime permission and physical flash hardware.
- **Calls and screen recording:** action buttons depend on notifications and system APIs supplied by the phone/OEM; the app cannot fabricate actions the system does not expose.
- **Background operation:** Accessibility and foreground-service settings must remain enabled. Force Stop and Clear Data are system-level actions the app cannot bypass.

## Build status

The GitHub Actions workflow is configured to install Android platform 34/build-tools 34.0.0 and run `clean assembleDebug`. The source was statically inspected and XML/YAML validated in the available environment, but this environment does not include Android SDK/Gradle, so no local APK build or on-device test is claimed. Use GitHub Actions to run the authoritative Android build and share its full failure log if compilation reports an error.

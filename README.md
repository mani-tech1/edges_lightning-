# Edge Lightning

Edge Lightning lights up your screen edges whenever a notification arrives, wherever you are: in any app, on the home screen, on the lock screen, even with the screen off.

Built with Kotlin and Jetpack Compose. Works fully offline.

## Highlights

- No data collected: not your notifications, not your apps, nothing
- 100% offline, no internet access
- No accounts, ads, analytics or trackers
- Lights up for every notification, anywhere
- 30 animation effects and 20 edge styles
- Colour studio with gradients and Wheel, HSV, RGB and HEX pickers
- Border, corner, glow and notch customization
- Live preview and one-tap presets
- Run button to play the light on demand
- OLED dark, light and system themes with accent colours

## Privacy

Edge Lightning uses notification access only to know when a notification arrives. Notification content is never read, saved or sent anywhere, and your installed apps are never listed or tracked. All settings stay on your device.

## Permissions

| Permission | Why it is needed |
|---|---|
| Notification access | To detect that a notification arrived |
| Display over other apps | To draw the light over other apps and the home screen |
| Post notifications | Short status while the light is playing |
| Foreground service | Keeps the light running while it plays |
| Full-screen intent / Wake lock | To show the light on the lock screen and wake the screen |
| Ignore battery optimizations (optional) | Keeps the light reliable on strict battery managers |

## Requirements

- Android 11 (API 30) or newer

## Setup

1. Install the APK.
2. Open the app and tap **Allow** on the notification access banner on Home.
3. Allow **Display over other apps** (Settings > Permissions).
4. Choose your effect, colours and style, then tap the **Run** button to preview.

## Build

Requires JDK 17:

    ./gradlew assembleDebug assembleRelease

APKs are written to `app/build/outputs/apk/`.

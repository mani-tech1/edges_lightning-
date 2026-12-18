# Edge Lightning - Phase 3 (final)

Native Android edge lighting app (Kotlin, Jetpack Compose, custom rendering engine).

Phase 1: UI, lighting engine (30 effects, 20 styles), Colour Studio, live preview.
with 30 animation effects and 20 edge styles, the Colour Studio, all customization and animation
controls, and the Live Preview system (in-app phone preview + full-screen preview). The real overlay,
presets and permissions arrive in Phase 2.

## Build
- JDK 17, Gradle 8.7 (wrapper included), AGP 8.5.2, Kotlin 1.9.24, compileSdk 34, minSdk 30.
- Local:  `./gradlew assembleDebug`  ->  app/build/outputs/apk/debug/app-debug.apk
- GitHub Actions: use JDK 17 and run `chmod +x gradlew && ./gradlew assembleDebug`.

## Structure (package com.manish.edgelightning)
- model/   LightConfig (the single shared config), enums, ColorLibrary
- engine/  EdgeLightRenderer, EffectEngine (30 effects), EdgeLightView, palettes, style specs
- data/    SettingsRepository (DataStore)
- ui/      MainViewModel, AppRoot, screens/, components/

Phase 2 adds: real overlay lighting (foreground service + SYSTEM_ALERT_WINDOW), permission flows,
notification lighting with per-app effects/colours, excluded apps, presets (built-in + custom,
favourites, duplicate, rename, delete), JSON import/export, boot auto-start and battery guidance.

New packages: overlay/ (OverlayService, NotificationLightingService, BootReceiver), permissions/.

Phase 3 adds: full Settings dashboard (Preview, Lighting, Performance, Appearance, Interaction, General),
render quality / battery-saver / high-performance modes (engine/RenderOptions.kt), theme + accent colour,
haptic and sound feedback, confirmation-dialog switch, auto-start lighting, default effect/colour,
hardware-accelerated overlay window, and a release build signed with the debug key.

Build: `./gradlew assembleDebug assembleRelease`
APKs:  app/build/outputs/apk/debug/app-debug.apk and app/build/outputs/apk/release/app-release.apk

v1.0.1: lock-screen / screen-off notification lighting (overlay/LockLightActivity.kt). When a notification
arrives while the screen is off or locked, a transparent activity wakes the screen dimly, shows above the
lock screen (without unlocking) and plays the notification look. Tap to close.

v1.0.2: preview freeze fixes (finished/paused/stalled frame loop), cleaner UI: no option subtext,
simpler Home (preview + overlay switch + tiles), Settings with big bold group headings.

v1.0.5: UI/UX redesign (no feature removed). OLED dark default (#090A0F / #121520 / #1A1F2E, hairline borders),
light + system themes and the accent colour still work. New in-app Live Edge Preview (ui/components/LivePreview.kt) runs
the real EdgeLightView; it is the Home hero and is pinned (collapsible) on Effects, Colours and Customize.
Effects/styles are grouped into categories with search; Colours has a luminous gradient strip with stop markers and
gradient-track sliders; Settings rows use dividers and segmented selectors. UI accents follow the first lighting colour.

v1.0.6: notification-only lighting. Lighting plays only when a notification arrives (in any app, on the home screen,
in this app, on the lock screen, screen off) using one look for every app. Removed: per-app rules, excluded apps,
usage access, always-on overlay, hide-while-app-open, auto-start, start-on-boot. Added: small Run button (bottom-right
on every main tab) that plays the notification look on demand.

v1.0.7: Home tab is now the notification-lighting settings (collapsible headings, Run button). Settings is concise:
Notification lighting, Performance, Appearance, Interaction, General, App info, About - each opens on tap, closes on a second tap,
only one open at a time, and everything is closed again when you leave the tab.

v1.0.8: notifications now play exactly the lighting set in the Effects / Colours / Customize tabs (the old separate
"notification look" is gone; only the duration is kept). New Home screen: master switch, live look, quick toggles,
duration, lock-screen test; the notification-access banner only shows while access is missing.

v1.0.9: colour refinement. Warm graphite surfaces (#0D0E11 / #15171C / #1E2128), soft off-white text, brass accent (#E0A85A),
warm light theme; calmer highlights (lighting-colour accents are desaturated, glows reduced); curated accent / default / preset
palettes; launcher icon recoloured. Home toggle tiles are compact. Settings: App info and About removed.

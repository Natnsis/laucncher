# Launcher

Android home-screen launcher (Kotlin, Jetpack Compose) with three switchable home themes, built from `LAUNCHER_SPEC.md`:

- **Monolith**: editorial poster with a "WELCOME" header, a mountain backdrop, a 3-page pill (search / now playing / battery) and a categorised bottom drawer.
- **Mist**: foggy forest with rain particles, stacked widget pagers, a handwritten script accent and an all-apps grid.
- **Dial**: black and peach, a condensed clock and a rotating radial app wheel (drag, fling, snap, haptics) with a second grid page.

## Build

```
./gradlew :app:installDebug
adb shell cmd package set-home-activity dev.nati.launcher/.MainActivity
```

Requires JDK 17 and Android SDK platform 37. Min SDK 26.

## Notes

- Backgrounds, dial hub and dial wedges use generated placeholders until you pick your own photos (Settings → Images, or long-press the hub or a wedge).
- Optional permissions are granted from Settings → Permissions: notification access (music), location (weather), calendar, contacts, and accessibility (double-tap to lock).
- Weather comes from Open-Meteo, which needs no API key.
- Ambient mode can run in the launcher after 30 s idle or as a system screensaver (`DreamService`).

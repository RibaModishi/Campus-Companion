# Play Store artefacts

## Signed release APK

- File: `campus-companion-release.apk` (produced with a local upload keystore; keystore is **not** in Git)
- Build command (from `Campus_Companion_PROG/` with signing props in `local.properties`):

```bash
.\gradlew.bat assembleRelease
```

Copy the APK from `app/build/outputs/apk/release/app-release.apk` to this folder when regenerating.

## Promotional screenshots

Captured from the running app (emulator / device):

1. `screenshot-01-home.png` — Home + live weather
2. `screenshot-02-navigate.png` — Campus Navigator with Google Maps tiles
3. `screenshot-03-events.png` — Events & Opportunities list
4. `screenshot-04-saved.png` — Saved Items
5. `screenshot-05-settings.png` — Settings (dark mode, language, offline)

Replace with physical-phone shots anytime if Play Console prefers device framing.

See [`../PLAY_STORE_READINESS.md`](../PLAY_STORE_READINESS.md).

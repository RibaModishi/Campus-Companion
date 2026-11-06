# Play Store artefacts

## Signed release APK

- File: `campus-companion-release.apk` (produced with a local upload keystore; keystore is **not** in Git)
- Build command (from `Campus_Companion_PROG/` with signing props in `local.properties`):

```bash
.\gradlew.bat assembleRelease
```

Copy the APK from `app/build/outputs/apk/release/app-release.apk` to this folder when regenerating.

## Promotional screenshots (still needed from a physical phone)

Add at least:

1. `screenshot-01-home.png`
2. `screenshot-02-navigate.png`
3. `screenshot-03-events.png`
4. `screenshot-04-saved.png`
5. `screenshot-05-settings.png`

See [`../PLAY_STORE_READINESS.md`](../PLAY_STORE_READINESS.md).

# Play Store readiness checklist

**Owner (coordination):** Orearabetse Riba  
**Goal:** Verifiable evidence that Campus Companion is prepared for Google Play publication (signed production artefact + promotional screenshots).

## Checklist

| # | Item | Status | Notes |
| :---: | :--- | :---: | :--- |
| 1 | Unique `applicationId` | Done | `com.example.campus_companion_prog` (rename before public listing if required) |
| 2 | Custom launcher icon | In progress | Replace default `@mipmap/ic_launcher` assets |
| 3 | Feature graphic (1024×500) | Pending | Create for Play Console listing |
| 4 | Phone screenshots (min 2) | Done | Five PNGs under `docs/play-store/` (home, navigate+map, events, saved, settings) |
| 5 | Short / full description | Pending | Draft in Play Console |
| 6 | Privacy policy URL | Pending | Required for Auth / FCM / Storage |
| 7 | Content rating questionnaire | Pending | Play Console |
| 8 | Target SDK current | Done | `targetSdk = 36` |
| 9 | Release signing configured | Done (local) | Upload keystore kept gitignored under `Campus_Companion_PROG/keystore/` |
| 10 | Signed release APK or AAB | Done | `docs/play-store/campus-companion-release.apk` |
| 11 | Store listing screenshots in repo | Done | Emulator captures in `docs/play-store/`; optional swap with physical-phone shots later |

## Signing (local only)

1. Generate an upload keystore (Android Studio → Build → Generate Signed Bundle/APK, or `keytool`).
2. Add to `Campus_Companion_PROG/local.properties` (gitignored):

```properties
STORE_FILE=C:\\path\\to\\campus-companion-upload.jks
STORE_PASSWORD=********
KEY_ALIAS=campus
KEY_PASSWORD=********
```

3. Build:

```bash
cd Campus_Companion_PROG
.\gradlew.bat assembleRelease
```

4. Copy the signed APK/AAB into `docs/play-store/` **or** attach it in the LMS if GitHub file size is a problem. Document the path in the root README.

## Promotional screenshots (minimum set)

Capture on a **physical phone** (Play prefers real device imagery):

1. Sign-in / home  
2. Navigate (map or list with weather markers)  
3. Events (outdoor weather banner if visible)  
4. Saved items  
5. Settings (language / biometrics)

Store files as:

```text
docs/play-store/screenshot-01-home.png
docs/play-store/screenshot-02-navigate.png
docs/play-store/screenshot-03-events.png
docs/play-store/screenshot-04-saved.png
docs/play-store/screenshot-05-settings.png
```

## References (IIE Harvard)

Android Developers. 2024. *Publish your app*. [Online]. Available at: https://developer.android.com/studio/publish [Accessed: 6 November 2026].

Google Play Console Help. 2024. *Use Play App Signing*. [Online]. Available at: https://support.google.com/googleplay/android-developer/answer/9842756 [Accessed: 6 November 2026].

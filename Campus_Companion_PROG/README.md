# Campus Companion Android app

The Android app uses the supplied local image resources for location and event cards while the current API models do not include image URLs. The Campus Navigator uses the Google Maps SDK.

**Important:** campus data comes from the **Ktor API** via Retrofit. The app does **not** talk to Firestore directly. Firebase Auth is only for sign-in identity (ID token).

## API setup

### Emulator (default)

If `API_BASE_URL` is unset, the build uses `http://10.0.2.2:8090/` (emulator → host machine).

### Physical phone (required for Part 2 demo)

1. PC and phone on the **same Wi‑Fi**.
2. Find the PC LAN IP (`ipconfig` on Windows — Wi‑Fi IPv4).
3. Run the API from `Campus-Companion-API/`: `.\gradlew.bat run` (and `.\gradlew.bat seed` if needed).
4. Copy [`local.properties.example`](local.properties.example) to `local.properties` and set:

```properties
API_BASE_URL=http://YOUR_PC_LAN_IP:8090/
```

5. Sync Gradle / rebuild / reinstall on the phone.
6. Confirm the API from the phone’s browser if needed: `http://YOUR_PC_LAN_IP:8090/health`

`10.0.2.2` will **not** work on a physical device.

You can also set `API_BASE_URL` via user Gradle properties or the environment. Include the scheme and port; the app adds a trailing slash when needed. Use HTTPS for a deployed API.

## Google Maps setup

Provide a restricted Maps SDK for Android key using one of these options:

- `MAPS_API_KEY=...` in `local.properties` in this project folder
- `MAPS_API_KEY=...` in `%USERPROFILE%\.gradle\gradle.properties` on Windows
- the `MAPS_API_KEY` environment variable

```properties
MAPS_API_KEY=your_maps_sdk_key
API_BASE_URL=http://10.0.2.2:8090/
```

Enable Maps SDK for Android in the associated Google Cloud project and restrict the key to this app's package and signing certificate. Do not commit the key. Without a configured key, the Navigator shows a setup message and keeps the location list available. With a key configured, the map opens centered on the seeded campus area, and map gestures work inside the scrolling screen.

The map markers follow the active weather recommendation and current search/category filters. Select a marker's info window to open the location details. Event cards and detail pages use the bundled mockup photos: bursaries and career opportunities use the conference photo, while workshops and campus activities use the workshop photo.

## External setup still required

- Firebase Email/Password Authentication must be enabled for the Firebase project in `app/google-services.json`.
- The Ktor API must be running and configured with its server-side Firebase service account and OpenWeather key. The Android app does not connect to Firestore directly.
- Google Maps requires a valid Maps SDK for Android key. If the key is absent, the app keeps the location cards available and explains how to configure the map.
- Firebase Cloud Messaging can display incoming messages, but sending targeted notifications requires a configured server sender and registered device tokens.
- Profile name edits are supported. Profile photo upload requires a storage service and is not wired into this project yet.

## Demo tip (marker feedback)

Show Navigate / Events / Saved loading from the API on a **physical phone**, and briefly show `/health` or Postman so markers see **your own API**. Script: [`../Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md`](../Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md).

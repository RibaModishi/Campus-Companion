# Campus Companion Android app

The Android app uses the supplied local image resources for location and event cards while the current API models do not include image URLs. The Campus Navigator uses the Google Maps SDK.

## API setup

The default API address is `http://10.0.2.2:8090/` for the Android emulator talking to a Ktor API running on the same computer. To use another address, provide `API_BASE_URL` in the app project's `local.properties`, your user Gradle properties, or the `API_BASE_URL` environment variable. Include the scheme and port; the app adds a trailing slash when needed. Use an HTTPS address for a deployed API.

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

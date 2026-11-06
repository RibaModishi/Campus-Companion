# Campus Companion

Campus Companion is a student-focused mobile and backend project that brings useful campus services into one app. Students can use it to find places around campus, discover events, check weather-based suggestions, and save things they want to come back to later.

The project includes an Android application and a Kotlin/Ktor backend API. Firebase Authentication is used for user accounts, while Firestore stores the application data. The mobile app communicates with the backend API instead of connecting directly to Firestore.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Additional evidence is available](#additional-evidence-is-available)
- [Key Features and Scope](#key-features-and-scope)
- [Innovative Features](#innovative-features)
- [System Architecture](#system-architecture)
- [Structural Design Considerations](#structural-design-considerations)
- [Technology Stack](#technology-stack)
- [Backend and API Architecture](#backend-and-api-architecture)
- [Android Frontend Architecture](#android-frontend-architecture)
- [Repository Structure](#repository-structure)
- [Offline Capability and Synchronisation](#offline-capability-and-synchronisation)
- [Blob Storage (Profile Photos)](#blob-storage-profile-photos)
- [Release Notes and Play Store Readiness](#release-notes-and-play-store-readiness)
- [Version Control Strategy](#version-control-strategy)
- [GitHub Actions Automation](#github-actions-automation)
- [Setup and Prerequisites](#setup-and-prerequisites)
- [Running Locally](#running-locally)
- [Screenshots and Evidence](#screenshots-and-evidence)
- [Team Responsibilities](#team-responsibilities)
- [References (IIE Harvard)](#references-iie-harvard)

---

## Project Overview

Campus Companion gives students one place to:

1. **Discover the campus** â€” find lecture halls, facilities, and other useful locations.
2. **Find events and opportunities** â€” browse, search, and save campus events.
3. **Make weather-aware decisions** â€” use current weather information to decide whether activities are better indoors or outdoors.
4. **Manage their own experience** â€” update profile settings, language preferences, notifications, and saved items.
5. **Keep using the app when offline** â€” favourite actions are saved locally and synced later.

The project consists of an Android client and a Kotlin/Ktor REST API. Firebase Authentication handles user identity, Firebase Admin SDK validates protected requests, and Firestore stores shared application data.

---

## Additional evidence is available

**Own API (marker focus):** campus data is served by the Ktor module in [`Campus-Companion-API/`](Campus-Companion-API/). Firebase Auth is identity only; Firestore is server-side via the API.

| Evidence | Link |
| :--- | :--- |
| API-first demo script (3â€“5 min, physical phone) | [`Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md`](Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md) |
| Video demo (unlisted) | [https://youtu.be/P7ZJTaKgDWU](https://youtu.be/P7ZJTaKgDWU) â€” **re-record using the API-first script** if the current cut is long / Auth-heavy |
| API documentation | [`Campus-Companion-API/docs/API_DOCUMENTATION.md`](Campus-Companion-API/docs/API_DOCUMENTATION.md) |
| Postman collection | [`Campus-Companion-API/postman/CampusCompanion.postman_collection.json`](Campus-Companion-API/postman/CampusCompanion.postman_collection.json) |
| API evidence (`/health`, sample responses) | [`Campus-Companion-API/docs/evidence/`](Campus-Companion-API/docs/evidence/) |
| Screenshots (app + API tooling) | [`Campus-Companion-API/docs/screenshots/`](Campus-Companion-API/docs/screenshots/) |
| Handover | [`Campus-Companion-API/docs/HANDOVER.md`](Campus-Companion-API/docs/HANDOVER.md) |
| Phone `API_BASE_URL` setup | [`Campus_Companion_PROG/local.properties.example`](Campus_Companion_PROG/local.properties.example) |
| Release notes (since prototype) | [`docs/RELEASE_NOTES.md`](docs/RELEASE_NOTES.md) |
| Play Store readiness | [`docs/PLAY_STORE_READINESS.md`](docs/PLAY_STORE_READINESS.md) |
| Play Store screenshots + signed APK | [`docs/play-store/`](docs/play-store/) |

---


## Key Features and Scope

- Firebase email/password authentication with optional biometric unlock.
- Campus map markers for lecture halls, facilities, and other locations.
- Event and opportunity discovery with detail views.
- Weather-aware recommendations and event information.
- Saved events and locations.
- Offline favourite writes using Room and WorkManager.
- Profile photo upload via Ktor API blob storage (`POST /api/users/me/avatar`).
- Localisation for English, isiZulu, and Afrikaans.
- Firebase Cloud Messaging support for campus notifications.
- REST endpoints for users, events, locations, favourites, weather, and health checks.

The focus is on student-facing campus services. The API manages shared data, while the Android app handles the screens, navigation, local storage, and mobile features.

---

## Innovative Features

### Weather-aware recommendations

The app uses live weather information to make campus information more useful. It helps students understand whether a place or activity is more suitable for indoor or outdoor use.

For example, outdoor activities can be highlighted when the weather is suitable, while indoor options can be more useful when conditions are not ideal. This makes the app more helpful than a simple list of campus locations.

**Owner (Orearabetse Riba):** Android domain rules live in `WeatherRules`. Suitability considers rain, heat, cold, wind, and clear conditions against indoor, covered, and air-conditioning flags on each location. Marker colours and labels update on Navigate so students can scan the campus map quickly. Unit tests in `WeatherRulesTest` lock the expected behaviour for markers and CI.

### Weather-aware event information

Weather is also considered when events are displayed. Outdoor events can include weather context so students know what to expect before deciding to attend. This connects the events feature with the weather feature in a practical way. The same owner keeps Android banners aligned with API recommendation responses such as `GET /api/recommendations/events-weather`.

### Campus maps and navigation

The map feature helps students find lecture halls, facilities, study spaces, and other places around campus. This is especially useful for students who are new to campus or need to find a specific location quickly.

The map uses location data from the API and can be supported by weather information, making it easier for students to choose a suitable place based on current conditions.

### Saved items with offline support

Students can save events and places they find useful. If the device temporarily loses connection, the action is stored locally and synced once the connection is available again. This makes the feature more practical in real campus conditions.

---

## System Architecture

The following diagram shows the main parts of the system and how they communicate:

```mermaid
flowchart LR
    Student[Student] --> Android[Android App<br/>Kotlin + XML Views]
    Android -->|Firebase Auth sign-in| Auth[Firebase Authentication]
    Android -->|Retrofit HTTPS/JSON<br/>Bearer ID token| API[Ktor REST API<br/>Netty]
    API -->|Verify ID token| Auth
    API -->|Firebase Admin SDK| Firestore[(Cloud Firestore)]
    API -->|Weather request| Weather[OpenWeather API]
    API --> Health[Health endpoint]
```

The Android app signs users in through Firebase and sends the Firebase ID token when it makes protected API requests. The backend checks the token before accessing user-specific data. This means that the mobile app does not access Firestore directly.

### Request and authentication flow

```mermaid
sequenceDiagram
    participant U as Student
    participant A as Android app
    participant F as Firebase Auth
    participant K as Ktor API
    participant D as Firestore

    U->>A: Sign in or create account
    A->>F: Authenticate user
    F-->>A: Firebase ID token
    A->>K: API request with Bearer token
    K->>F: Validate token
    F-->>K: Authenticated user identity
    K->>D: Read or write authorised data
    D-->>K: Requested data
    K-->>A: JSON response
    A-->>U: Update screen
```

---

## Structural Design Considerations

The project is divided into layers so that each part has a clear responsibility:

```mermaid
flowchart TB
    UI[Presentation layer<br/>Activities, Fragments, XML layouts, View Binding]
    VM[State and interaction layer<br/>ViewModels, Coroutines, Flow]
    DOMAIN[Domain layer<br/>WeatherRules, validation, recommendation rules]
    DATA[Data layer<br/>Repositories, Retrofit, Room, WorkManager]
    API[Backend interface<br/>Ktor routes and JSON DTOs]
    SERVICES[Backend services<br/>Authentication, weather, business rules]
    REPOS[Backend persistence<br/>Firestore repositories]
    DB[(Firestore)]

    UI --> VM --> DOMAIN
    VM --> DATA --> API
    API --> SERVICES --> REPOS --> DB
    DATA --> LOCAL[(Room local queue)]
    LOCAL --> DATA
```

- **Presentation:** Activities and Fragments display information and respond to user actions.
- **State and interaction:** ViewModels, coroutines, and Flow keep network work away from the main UI thread.
- **Domain rules:** Weather recommendations and validation are kept separate from the screens so they are easier to test.
- **Data access:** Retrofit handles API requests, while repositories coordinate remote data and local offline actions.
- **Backend boundary:** Ktor routes handle HTTP requests, services contain reusable logic, and repositories handle Firestore operations.
- **Security boundary:** Firebase ID tokens are checked by the API. Private service-account credentials stay on the server and are not included in the Android app.

### Design decisions

| Consideration | Decision | Why it helps |
| :--- | :--- | :--- |
| Maintainability | Separate routes, services, repositories, models, and configuration | Changes are easier to find and update |
| Security | Use the API as the access point for Firestore | The client does not directly control database operations |
| Reliability | Use Room and WorkManager for favourite writes | Actions are not lost when the network is unavailable |
| Testability | Keep validation and weather rules separate from the UI | Logic can be tested without running the full app |
| User experience | Use Retrofit, coroutines, and Flow | Network operations do not freeze the interface |
| Configuration | Use environment variables for server settings | Local and deployment settings can be changed safely |

---

## Technology Stack

- **Mobile:** Kotlin, Android XML Views, Fragments, Navigation Component, View Binding, Retrofit, Coroutines/Flow, Room, WorkManager, Firebase Auth, and FCM.
- **Backend:** Kotlin, Ktor 3.5.2 with Netty, ContentNegotiation, Kotlinx Serialization, and SLF4J logging.
- **Data and identity:** Firebase Firestore, Firebase Authentication, and Firebase Admin SDK.
- **External service:** OpenWeather API.
- **Automation:** Gradle and GitHub Actions.


## Android Frontend Architecture

```mermaid
flowchart LR
    Main[MainActivity + NavHost] --> Home[Home Fragment]
    Main --> Navigate[Navigate Fragment]
    Main --> Events[Events Fragment]
    Main --> Saved[Saved Fragment]
    Main --> Settings[Settings Activity]
    Home --> VM[ViewModels]
    Navigate --> VM
    Events --> VM
    Saved --> VM
    VM --> Repo[Repositories]
    Repo --> Retrofit[Retrofit API client]
    Retrofit --> Ktor[Ktor API]
    Repo --> Room[Room queue]
    Room --> Worker[WorkManager sync worker]
    Worker --> Ktor
```

The authentication screens use Firebase Auth. Retrofit attaches the Firebase ID token to protected requests. `WeatherRules` contains the weather recommendation logic, while `LocaleHelper` and the language resource folders support localisation.

---


## Offline Capability and Synchronisation

**Owner: Orearabetse Riba.** Favourite writes use an offline-first approach so students do not lose saves when campus Wi-Fi drops:

1. The app attempts `POST /api/favourites`.
2. If a network error occurs, `PendingSyncActionEntity` stores the action in Room (SQLite abstraction).
3. `FavouriteSyncWorker` (WorkManager) waits for `NetworkType.CONNECTED`.
4. The worker sends queued actions to `/api/favourites/sync`.
5. Successful actions are removed from the queue and the UI stays responsive.

Relevant classes include `FavouriteOfflineRepository`, `SyncActionMapper`, `AppDatabase`, and `FavouriteSyncWorker`. Demo path: airplane mode â†’ save â†’ reconnect â†’ confirm Saved list and empty pending queue.

---

## Blob Storage (Profile Photos)

**Owner: Orearabetse Riba** (Final POE learning objective: blob storage).

Profile photos use **blob/object storage on the custom Ktor API** (not Firestore documents, and not Firebase Storage — so no Blaze billing). Flow:

1. Student picks an image from Settings or Profile.
2. Android sends multipart `POST /api/users/me/avatar` (field name `file`).
3. The API validates type/size, writes bytes under `uploads/avatars/{uid}.*`, and stores only the public `photoUrl` on the Firestore user profile.
4. The image is served from `GET /uploads/avatars/...`; Coil loads it in the UI (initials remain the fallback).

Structured profile fields (name, email, language) stay in Firestore via the API. **Binary blobs stay on the API host** — a clean split between NoSQL metadata and blob storage, and stronger own-API evidence for markers.

---

## Release Notes and Play Store Readiness

**Owner: Orearabetse Riba.**

| Deliverable | Path |
| :--- | :--- |
| Formal release notes (since prototype) | [`docs/RELEASE_NOTES.md`](docs/RELEASE_NOTES.md) |
| Play Store readiness checklist + signing | [`docs/PLAY_STORE_READINESS.md`](docs/PLAY_STORE_READINESS.md) |
| Store screenshots / signed APK folder | [`docs/play-store/`](docs/play-store/) — signed APK + five promotional PNGs |

Minimum Play evidence for markers: signed production APK or AAB, promotional phone screenshots, custom icon. Do not commit keystores or signing passwords.

---

## Version Control Strategy

Git is used to keep the Android app, backend API, documentation, and CI changes in one repository.

- Feature work can be developed on separate branches.
- Pull requests provide a place to review code and discuss changes.
- Commits are grouped around useful changes such as features, tests, documentation, or CI updates.
- The repository history makes it possible to track, compare, and undo changes when needed.
- `.gitignore` keeps generated files and private credentials such as `firebase-service-account.json` out of the repository.


## GitHub Actions Automation

The workflow in [`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on every push and pull request, and can also be started manually. It runs the Ktor API unit tests and the Android unit tests, then builds a debug APK.

```mermaid
flowchart TD
    Event[Push / Pull request / Manual run] --> Checkout[Checkout repository]
    Checkout --> Backend[Backend job<br/>JDK 21 + Gradle]
    Checkout --> Android[Android job<br/>JDK 21 + Android SDK + Gradle]
    Backend --> BackendTest[./gradlew test]
    Android --> AndroidTest[./gradlew testDebugUnitTest]
    AndroidTest --> APK[./gradlew assembleDebug]
    BackendTest --> Result{All checks pass?}
    APK --> Result
    Result -->|Yes| Green[Workflow succeeds]
    Result -->|No| Red[Workflow fails and needs fixing]
```

### Workflow responsibilities

| Job | Environment | Automated checks |
| :--- | :--- | :--- |
| `backend-tests` | Ubuntu, Temurin JDK 17, Gradle | `./gradlew test` for backend tests |
| `android-tests` | Ubuntu, Temurin JDK 17, Android SDK, Gradle | `testDebugUnitTest` and `assembleDebug` |

This makes sure that backend tests pass and that the Android project can still build before changes are merged. Postman checks can still be used for manual API testing, but they support the automated pipeline rather than replacing it.

**Riba testing focus:** Android unit tests cover weather rules, auth input validation, and offline sync request mapping. API `ValidationTest` covers server-side payload rules. Integration evidence (Newman/Postman) lives under `Campus-Companion-API/docs/evidence/`.

---

## Setup and Prerequisites

- JDK 17 or newer.
- Android Studio Ladybug or newer.
- A Firebase project with Firestore and Email/Password Authentication enabled.
- An OpenWeather API key for live weather recommendations.

For the Ktor API, save the Firebase service-account key as `firebase-service-account.json` in the project root. This file is ignored by Git and must not be committed. The server can also be configured using `PORT`, `FIREBASE_CREDENTIALS_PATH`, `FIREBASE_PROJECT_ID`, `ALLOWED_CORS_ORIGINS`, `AUTH_ENABLED`, and `OPENWEATHER_API_KEY`.

## Running Locally

Run commands from **`Campus-Companion-API/`** (the Ktor module):

```bash
cd Campus-Companion-API

# macOS/Linux
./gradlew run

# Windows
.\gradlew.bat run

# Seed sample locations and events
./gradlew seed

# Health check â€” proves your own API is up
curl http://localhost:8090/health
```

Default API address: `http://localhost:8090`.

### Physical phone â†’ API (Part 2 demo)

1. Keep the API running on the PC.
2. Copy [`Campus_Companion_PROG/local.properties.example`](Campus_Companion_PROG/local.properties.example) to `Campus_Companion_PROG/local.properties`.
3. Set `API_BASE_URL=http://<PC_WIFI_IPV4>:8090/` (not `10.0.2.2`).
4. Rebuild and install on a **physical phone** on the same Wi-Fi.
5. Follow [`Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md`](Campus-Companion-API/docs/DEMO_VIDEO_CHECKLIST.md) â€” lead with `/health` or Postman, then Navigate / Events / Saved.

For backend-only testing, `AUTH_ENABLED=false` can be used with the documented debug UID option. Keep authentication enabled for demonstrations and deployments.

Manual API tests: import [`Campus-Companion-API/postman/CampusCompanion.postman_collection.json`](Campus-Companion-API/postman/CampusCompanion.postman_collection.json), set `baseUrl` and `idToken`, and run success plus failure cases. Capture Postman screenshots into [`Campus-Companion-API/docs/screenshots/`](Campus-Companion-API/docs/screenshots/).

## Screenshots and Evidence

### Own API evidence (show these to markers)

| Evidence | Preview | Description |
| :--- | :---: | :--- |
| Health (live browser) | <img width="480" alt="GET /health live" src="Campus-Companion-API/docs/screenshots/api-health-live.png" /> | Live `GET /health` from the running Ktor process |
| Health (annotated) | <img width="480" alt="GET /health" src="Campus-Companion-API/docs/screenshots/api-health-browser.png" /> | Annotated `GET /health` panel for README clarity |
| Postman Health | <img width="480" alt="Postman health" src="Campus-Companion-API/docs/screenshots/postman-health-200.png" /> | Live `GET /health` â†’ **200 OK** (`status: ok`) |
| Postman Locations | <img width="480" alt="Postman locations" src="Campus-Companion-API/docs/screenshots/postman-locations-200.png" /> | Live `GET /api/locations` â†’ **200 OK** (feeds Navigate) |
| Postman events-weather | <img width="480" alt="events-weather" src="Campus-Companion-API/docs/screenshots/postman-events-weather-200.png" /> | Live `GET /api/recommendations/events-weather?mockCondition=RAIN` â†’ **200 OK** |
| Newman collection run | <img width="720" alt="Newman summary" src="Campus-Companion-API/docs/screenshots/newman-collection-summary.png" /> | Full collection run: **25 requests, 0 failed tests** |
| JSON samples | [`Campus-Companion-API/docs/evidence/`](Campus-Companion-API/docs/evidence/) | Sample bodies + live response JSON under `evidence/newman/views/` |

### Play Store promotional screenshots (Final POE)

Folder: [`docs/play-store/`](docs/play-store/) (not the older Part 2 set under `Campus-Companion-API/docs/screenshots/`).

| Screen | Preview | File |
| :--- | :---: | :--- |
| Home + live weather | <img width="240" alt="Home" src="docs/play-store/screenshot-01-home.png" /> | [`screenshot-01-home.png`](docs/play-store/screenshot-01-home.png) |
| Navigate (Google Maps) | <img width="240" alt="Navigate" src="docs/play-store/screenshot-02-navigate.png" /> | [`screenshot-02-navigate.png`](docs/play-store/screenshot-02-navigate.png) |
| Events & Opportunities | <img width="240" alt="Events" src="docs/play-store/screenshot-03-events.png" /> | [`screenshot-03-events.png`](docs/play-store/screenshot-03-events.png) |
| Saved Items | <img width="240" alt="Saved" src="docs/play-store/screenshot-04-saved.png" /> | [`screenshot-04-saved.png`](docs/play-store/screenshot-04-saved.png) |
| Settings | <img width="240" alt="Settings" src="docs/play-store/screenshot-05-settings.png" /> | [`screenshot-05-settings.png`](docs/play-store/screenshot-05-settings.png) |

### App UI evidence (earlier Part 2 / API demo set)

| Feature | Evidence | Description |
| :--- | :---: | :--- |
| Authentication | <img width="360" alt="Sign In" src="https://github.com/user-attachments/assets/06b7f5ae-dcf5-4e78-a6cd-80ab1d1d7e22" /> | Firebase Auth (identity); profile syncs via **your API** |
| Profile | <img width="360" alt="Profile" src="https://github.com/user-attachments/assets/d55fa015-856d-4cf1-9e40-9ff0e952d450" /> | Profile from `GET /api/users/me` |
| Campus Navigator | <img width="360" alt="Navigator" src="Campus-Companion-API/docs/screenshots/campus-navigator.png" /> | Locations from `GET /api/locations` |
| Events | <img width="360" alt="Events" src="Campus-Companion-API/docs/screenshots/events.png" /> | Events from `GET /api/events` |
| Saved Items | <img width="360" alt="Saved" src="Campus-Companion-API/docs/screenshots/saved-items.png" /> | Favourites via authenticated API |
| Settings | <img width="360" alt="Settings" src="https://github.com/user-attachments/assets/dd72c00b-643c-434b-8e14-859d6915d1ce" /> | Language / biometrics; settings via API |
| CI | <img width="720" alt="CI" src="Campus-Companion-API/docs/screenshots/ci-green.png" /> | Backend + Android workflow green |


## Team Responsibilities

| Owner | Area |
| :--- | :--- |
| Khumo-Thato Chabeli | Firebase Authentication and authenticated accounts; Firestore NoSQL via the Ktor API; Firebase ID-token validation; FCM push notifications; biometric auth integration support; backend/API deployment and cloud-data evidence; REST endpoints, seed data, API docs, and Postman. **Blob storage:** team uses API file blobs (`POST /api/users/me/avatar` → `uploads/avatars/`), not Firebase Storage (avoids Blaze billing). |
| Khensani Maluleke | Android UI/UX, screens, navigation, design system, README, and screenshots |
| Orearabetse Riba | Offline actions and synchronisation after reconnect; weather-aware recommendations and event suitability rules; input validation and error handling; unit tests and integration evidence; release notes since prototype; Play Store readiness checklist, signed production APK, and store screenshots; profile-photo blob upload on the Ktor API (with Khumo); IIE Harvard references on owned README sections and code comments |

Final deployment commit on `main` must be tagged **`Final POE`**.

---

## References (IIE Harvard)

References below support **Orearabetse Riba's** Final POE sections (offline sync, weather rules, validation/testing, blob storage, Play Store readiness, and AI documentation). Format follows IIE Harvard for websites and YouTube.

Android Developers. 2023. *Schedule tasks with WorkManager*. [Online]. Available at: https://developer.android.com/topic/libraries/architecture/workmanager [Accessed: 6 November 2026].

Android Developers. 2024. *Save data in a local database using Room*. [Online]. Available at: https://developer.android.com/training/data-storage/room [Accessed: 6 November 2026].

Android Developers. 2024. *Test your app*. [Online]. Available at: https://developer.android.com/training/testing [Accessed: 6 November 2026].

Android Developers. 2024. *Publish your app*. [Online]. Available at: https://developer.android.com/studio/publish [Accessed: 6 November 2026].

CodingWithMitch. 2019. *Room Persistence Library - Intro*. [Online video]. Available at: https://www.youtube.com/watch?v=Vsdt6ukcw0s [Accessed: 6 November 2026].

Cursor. 2025. *Cursor â€“ The AI Code Editor*. [Online]. Available at: https://cursor.com [Accessed: 6 November 2026].

Firebase. 2024. *Firebase Cloud Messaging*. [Online]. Available at: https://firebase.google.com/docs/cloud-messaging [Accessed: 6 November 2026].

Ktor. 2024. *Handling multipart form data*. [Online]. Available at: https://ktor.io/docs/server-requests.html#form_data [Accessed: 6 November 2026].

Ktor. 2024. *Serving static content*. [Online]. Available at: https://ktor.io/docs/server-static-content.html [Accessed: 6 November 2026].

Stevdza-San. 2021. *Upload Image to Server - Retrofit | Multipart*. [Online video]. Available at: https://www.youtube.com/watch?v=UDh_sV08DwY [Accessed: 6 November 2026].

Google Developers. 2020. *WorkManager: Easy, Deferred Background Work (Android Dev Summit '19)*. [Online video]. Available at: https://www.youtube.com/watch?v=zhszywQt26A [Accessed: 6 November 2026].

Google Play Console Help. 2024. *Use Play App Signing*. [Online]. Available at: https://support.google.com/googleplay/android-developer/answer/9842756 [Accessed: 6 November 2026].

OpenWeather. 2024. *Current weather data*. [Online]. Available at: https://openweathermap.org/current [Accessed: 6 November 2026].

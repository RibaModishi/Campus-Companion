# Screenshots for markers

Visual proof of **your own Ktor API** plus app screens that load from that API.

## Own API / Postman (live captures — Nov 2026)

Captured against a running local API with Firebase credentials configured. Collection run via Newman (Postman CLI) with a real Firebase ID token.

| File | What it shows |
| :--- | :--- |
| [`api-health-live.png`](api-health-live.png) | Browser `GET /health` |
| [`api-health-browser.png`](api-health-browser.png) | Annotated health panel |
| [`postman-health-200.png`](postman-health-200.png) | Postman-style live `/health` **200** (`firebaseReady: true`) |
| [`postman-locations-200.png`](postman-locations-200.png) | Live `GET /api/locations` **200** |
| [`postman-events-weather-200.png`](postman-events-weather-200.png) | Live `events-weather?mockCondition=RAIN` **200** |
| [`newman-collection-summary.png`](newman-collection-summary.png) | Newman HTML report summary — **25 requests, 0 failed tests** |

Do **not** commit raw Newman HTML reports — they embed Bearer tokens in request headers. Keep the summary PNG only.

## App UI (API-backed)

| File | Screen |
| :--- | :--- |
| [`campus-navigator.png`](campus-navigator.png) | Navigate — locations from API |
| [`events.png`](events.png) | Events from API |
| [`saved-items.png`](saved-items.png) | Favourites from API |
| [`ci-green.png`](ci-green.png) | Green GitHub Actions |

Referenced from the root [`README.md`](../../../README.md).

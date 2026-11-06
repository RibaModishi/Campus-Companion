# Release notes — Campus Companion (Final POE)

**Owner:** Orearabetse Riba  
**Scope:** Changes since the Part 2 / prototype submission through Final POE.

## Summary

Final POE hardens offline synchronisation, weather-aware business rules, validation, automated tests, Play Store readiness evidence, blob storage for profile photos, and documentation with IIE Harvard referencing.

## Innovative / Final POE features added or completed

| Area | What changed |
| :--- | :--- |
| Offline sync | Room queue + WorkManager flush to `POST /api/favourites/sync` after reconnect; unit coverage for sync mapping |
| Weather rules | `WeatherRules` drives Navigate marker status and outdoor event banners; aligned with API recommendations |
| Validation | Client (`AuthInputValidation`) and API (`Validation`) reject invalid input without crashes |
| Blob storage | Profile-photo upload via Ktor multipart + local `uploads/avatars` (no Firebase Storage / Blaze billing) |
| Testing / CI | Expanded Android + API unit tests; GitHub Actions builds and tests on every push |
| Play Store prep | Signed-release checklist, store screenshot guidance, release APK/AAB process |
| Documentation | Release notes, AI-use write-up, Harvard references on Riba-owned README sections |

## Shared features (team) noted for release context

- Biometric unlock (Android BiometricPrompt)
- Firebase Cloud Messaging
- Multi-language UI (English, isiZulu, Afrikaans)
- Custom Ktor REST API + Firestore (server-side)

## How to verify

1. Physical phone against LAN or hosted API (`API_BASE_URL` in `local.properties`).
2. Airplane mode → save favourite → reconnect → queue clears.
3. Outdoor event under mock/rain condition → weather banner.
4. Settings / Profile → change photo → image appears from Storage.
5. CI green on GitHub Actions; Newman/Postman evidence under `Campus-Companion-API/docs/`.

## Tag

Final submission commit should be tagged **`Final POE`** on `main`.

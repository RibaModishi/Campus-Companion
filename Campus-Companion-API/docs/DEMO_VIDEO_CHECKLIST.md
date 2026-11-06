# Demo video — Final POE (physical phone)

Marker expectations: **physical phone**, **own Ktor API** visible, **professional voice-over**, cover required Final POE flows. Keep **~5–8 minutes** (tight; do not pad).

When done: upload YouTube **unlisted**, paste the link in the root README under **Additional evidence**. Tag the final commit **`Final POE`**.

---

## Before Record

1. Start API (from `Campus-Companion-API/`): `.\gradlew.bat run`
2. Seed if needed: `.\gradlew.bat seed`
3. Confirm health: browser or curl → `http://localhost:8090/health` (or PC LAN IP)
4. Phone + PC on **same Wi‑Fi**
5. In `Campus_Companion_PROG/local.properties` set:
   ```properties
   API_BASE_URL=http://YOUR_PC_LAN_IP:8090/
   ```
   (Not `10.0.2.2` — that is emulator-only.)
6. Rebuild/install the app on a **physical phone** (USB)
7. Optional: Postman open with collection imported, `baseUrl` set
8. Confirm API can write `Campus-Companion-API/uploads/avatars/` (created automatically)
9. Have a second account or biometric ready for auth segment

---

## Recording order (say + click)

### 1. Own API is running (20s) — start here

**Show:** browser or Postman `GET /health` → status ok / JSON.

**Say:** “This is our Ktor REST API. The Android app talks to this server for campus data — not to Firestore directly.”

### 2. Authentication + biometric (45s)

**Clicks:** Sign in (email/password). If biometrics enabled: lock/background → reopen → biometric unlock. Briefly mention SSO-style identity via Firebase Auth + API profile sync.

**Say:** “Firebase Auth handles identity. After sign-in we sync the profile with our API. Biometric unlock uses the Android BiometricPrompt APIs.”

### 3. Navigate — locations from API (40s)

**Clicks:** bottom nav → **Navigate** → wait for list/markers → open one location. Point at weather-coloured markers if visible.

**Say:** “Navigate loads locations from `GET /api/locations`. Weather rules highlight indoor or outdoor suitability.”

### 4. Events — from API + weather banner (40s)

**Clicks:** **Events** → scroll → open outdoor event (weather banner if shown).

**Say:** “Events come from `GET /api/events`. Outdoor events can show weather context from our recommendations.”

### 5. Favourites round-trip (40s)

**Clicks:** Save location and/or event → **Saved** → show items.

**Say:** “Saved items use authenticated calls on our API with the Firebase ID token.”

### 6. Offline sync (60s) — Riba feature

**Clicks:** Enable airplane mode → save or remove a favourite → show offline message → disable airplane mode → wait for sync → confirm Saved list / no pending errors.

**Say:** “Offline actions are queued in Room and WorkManager syncs them to `/api/favourites/sync` when the network returns.”

### 7. Settings + preferences + profile photo (45s)

**Clicks:** **Settings** → show name/email from API → change language or a toggle → change profile photo (API blob upload).

**Say:** “Settings load from `GET /api/users/me`. Profile photos upload to our API at `POST /api/users/me/avatar` — blob storage on our server, not Firestore.”

### 8. Backend evidence (20s)

**Show:** Postman locations or Firestore console briefly, or health again.

**Say:** “Same endpoints the app uses — documented in our Postman collection and GitHub evidence folder.”

### 9. Close (15s)

**Say:** “GitHub has the Ktor module, docs, green CI, release notes, and Play Store readiness checklist. Team: Khensani UI, Khumo API, Orearabetse offline, rules, tests and release. Thanks.”

Stop. Do **not** pad with long Alerts tours or repeated scrolling.

---

## Cheat path

```
/health (browser or Postman)
→ Sign in (+ biometric if ready)
→ Navigate → open location
→ Events → outdoor weather banner
→ Save → Saved
→ Airplane mode → save → reconnect → synced
→ Settings (language / photo)
→ optional Postman
→ stop
```

---

## Do not

- Record mainly on the **emulator** (brief requires a physical device)
- Spend most of the video on Create Account / Firebase UI
- Demo with API down (empty lists look like there is no custom API)
- Use `10.0.2.2` on a physical phone
- Skip offline sync or backend evidence

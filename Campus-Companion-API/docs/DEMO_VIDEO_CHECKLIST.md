# Demo video — API-first (Part 2 feedback)

Marker feedback: **demonstrate more on your own API**, use a **physical phone**, keep the video **short**.

**Target length: 3–5 minutes.** Lead with the Ktor API, not a long Firebase Auth tour.

When done: upload YouTube **unlisted**, paste the link in the root README under **Additional evidence**.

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

---

## Recording order (say + click)

### 1. Own API is running (15–20s) — start here

**Show:** browser or Postman `GET /health` → status ok / JSON.

**Say:** “This is our Ktor REST API. The Android app talks to this server for campus data — not to Firestore directly.”

### 2. Navigate — locations from API (40s)

**Clicks:** bottom nav → **Navigate** → wait for list/markers → open one location.

**Say:** “Navigate loads locations from `GET /api/locations` on our API.”

### 3. Events — from API (40s)

**Clicks:** **Events** → scroll → open one (note outdoor weather banner if shown).

**Say:** “Events come from `GET /api/events`. Outdoor events can show weather context from our recommendations endpoint.”

### 4. Favourites round-trip (45s)

**Clicks:** Save location and/or event → **Saved** → show items → remove one.

**Say:** “Saved items use authenticated calls: `POST` and `DELETE /api/favourites` with the Firebase ID token.”

### 5. Settings profile from API (20s)

**Clicks:** **Settings** → point at name/email.

**Say:** “Profile is loaded from `GET /api/users/me` on our API.”

### 6. Auth briefly (30s max)

**Clicks:** quick Sign out → Sign In (or Create Account if needed).

**Say:** “Firebase Auth only handles identity. After sign-in we sync the profile with `POST /api/auth/profile`.”

### 7. Optional Postman (15s)

**Show:** one successful Locations or Favourites request in Postman.

**Say:** “Same endpoints the app uses — documented in our Postman collection.”

### 8. Close (15s)

**Say:** “GitHub has the Ktor module, API docs, Postman collection, and green CI. Team: Khensani UI, Khumo API, Orearabetse rules and integration. Thanks.”

Stop. Do **not** pad with long Alerts tours or repeated scrolling.

---

## Cheat path

```
/health (browser or Postman)
→ Navigate → open location
→ Events → open event
→ Save → Saved → Remove
→ Settings (profile from API)
→ brief Sign In
→ optional Postman
→ stop
```

---

## Do not

- Record mainly on the **emulator** (marker asked for a phone)
- Spend most of the video on Create Account / Firebase UI
- Demo with API down (empty lists look like there is no custom API)
- Use `10.0.2.2` on a physical phone

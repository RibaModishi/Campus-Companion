# AI-use write-up (Final POE)

**Author:** Orearabetse Riba  
**Word limit:** maximum 500 words  
**Approx. word count:** ~420

## Narrative

Generative AI tools (primarily Cursor’s agentic coding assistant) were used as a productivity aid while completing Orearabetse Riba’s Final POE responsibilities: offline synchronisation evidence, weather business rules, input validation, unit tests, release documentation, Play Store readiness coordination, blob-storage profile photos, and IIE Harvard referencing in the README and code comments.

AI assisted with scaffolding documentation (`RELEASE_NOTES.md`, Play Store checklist, Harvard reference blocks), drafting Kotlin comments that cite official Android and Firebase guides, and proposing unit tests for pure logic such as `WeatherRules`, `AuthInputValidation`, and offline sync request mapping. It also helped diagnose build and documentation gaps against the assignment brief (for example, missing blob-storage evidence and Play Store artefacts).

All AI suggestions were reviewed before acceptance. Business rules for weather suitability and outdoor event banners were checked against the existing API recommendation behaviour. Offline sync still runs through Room and WorkManager against the team’s Ktor `/api/favourites/sync` endpoint; AI did not invent a second sync protocol. Profile-photo upload was switched to the team’s Ktor API (`POST /api/users/me/avatar`) so blob storage works without Firebase Storage / Blaze billing. Settings and Profile screens use validation and user-facing error toasts so invalid or failed uploads do not crash the app.

Automated tests remain the primary verification for Riba-owned logic: Android unit tests run in GitHub Actions alongside backend `Validation` tests. Integration evidence (Postman/Newman, `/health`, screenshots) was produced from a live API process rather than fabricated by AI. Release signing keys and Firebase service-account JSON were never generated or committed by AI; those stay local and gitignored.

Where AI generated prose for the README, citations were converted to IIE Harvard style using official websites and YouTube tutorials (Room, WorkManager, Firebase Storage, Play publishing). YouTube links support learning objectives for markers who want a walkthrough of the same APIs used in code.

In short, AI accelerated documentation, referencing, and boilerplate; human ownership remained on requirements alignment, runtime verification on a physical device, CI green builds, and academic citation accuracy.

## How AI was cited

Inline Harvard references appear in the root README (Riba sections) and in file-level comments on owned Kotlin sources. This write-up itself cites the assistant tooling below.

## References (IIE Harvard)

Cursor. 2025. *Cursor – The AI Code Editor*. [Online]. Available at: https://cursor.com [Accessed: 6 November 2026].

Android Developers. 2024. *Save data in a local database using Room*. [Online]. Available at: https://developer.android.com/training/data-storage/room [Accessed: 6 November 2026].

Ktor. 2024. *Handling multipart form data*. [Online]. Available at: https://ktor.io/docs/server-requests.html#form_data [Accessed: 6 November 2026].

package com.campuscompanion.api.config

/**
 * Central place for environment-driven configuration.
 *
 * All values can be overridden with environment variables, which is how they
 * should be supplied in any hosted environment (Cloud Run, Render, Railway, etc.).
 * Sensible local-development defaults are provided so the API can be run with
 * zero configuration for a first smoke test (see README "Running locally").
 */
object AppConfig {

    /**
     * Port the Ktor server listens on. Defaults to 8090 rather than the more
     * conventional 8080, because 8080 is very commonly already taken on dev
     * machines (Docker Desktop, Tomcat, Jenkins, etc. all default to it).
     * Hosted platforms (Cloud Run, Render, Railway) always inject their own
     * $PORT value at deploy time, so this default only matters for local runs.
     */
    val port: Int
        get() = System.getenv("PORT")?.toIntOrNull() ?: 8090

    /**
     * Path to the Firebase service-account JSON credentials file.
     * Download this from Firebase Console > Project Settings > Service Accounts
     * for project [firebaseProjectId] and NEVER commit it to git.
     *
     * Hosted platforms can instead set `FIREBASE_CREDENTIALS_JSON` to the raw JSON
     * (or base64). That value is written to a temp file once at startup.
     */
    val firebaseCredentialsPath: String by lazy {
        materialiseCredentialsFromEnv()
            ?: System.getenv("FIREBASE_CREDENTIALS_PATH")
            ?: System.getenv("GOOGLE_APPLICATION_CREDENTIALS")
            ?: "firebase-service-account.json"
    }

    private fun materialiseCredentialsFromEnv(): String? {
        val raw = System.getenv("FIREBASE_CREDENTIALS_JSON")?.takeIf { it.isNotBlank() } ?: return null
        val json = if (raw.trimStart().startsWith("{")) {
            raw
        } else {
            try {
                java.util.Base64.getDecoder().decode(raw).toString(Charsets.UTF_8)
            } catch (_: IllegalArgumentException) {
                raw
            }
        }
        val file = java.io.File(System.getProperty("java.io.tmpdir"), "firebase-service-account.json")
        file.writeText(json)
        return file.absolutePath
    }

    /** Firebase project ID, used for logging/diagnostics only (not required by the SDK itself). */
    val firebaseProjectId: String
        get() = System.getenv("FIREBASE_PROJECT_ID") ?: "campus-companion-d4052"

    /** Comma-separated list of allowed CORS origins. "*" allows any origin (fine for coursework demos). */
    val allowedCorsOrigins: List<String>
        get() = (System.getenv("ALLOWED_CORS_ORIGINS") ?: "*")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /**
     * When true, requests missing/invalid Firebase ID tokens are rejected with 401.
     * Kept as a flag (rather than hardcoded) so the team can temporarily disable auth
     * while wiring up the Android client, without touching route code.
     * Defaults to true - auth should stay ON for anything beyond local debugging.
     */
    val authEnabled: Boolean
        get() = System.getenv("AUTH_ENABLED")?.toBooleanStrictOrNull() ?: true

    /**
     * OpenWeather API key (https://openweathermap.org/api), used by
     * GET /api/recommendations/weather. If unset, that endpoint falls back to a
     * clearly-labelled mock response so the route can still be demoed/tested
     * before a real key is obtained.
     *
     * Resolution order:
     * 1. Environment variable `OPENWEATHER_API_KEY`
     * 2. Local file `openweather.local` (gitignored) containing only the key
     */
    val openWeatherApiKey: String?
        get() = System.getenv("OPENWEATHER_API_KEY")?.takeIf { it.isNotBlank() }
            ?: readLocalSecret("openweather.local")

    private fun readLocalSecret(fileName: String): String? {
        val candidates = listOf(
            java.io.File(fileName),
            java.io.File("../$fileName"),
            java.io.File("Campus-Companion-API/$fileName")
        )
        return candidates
            .firstOrNull { it.isFile }
            ?.readText()
            ?.lines()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() && !it.startsWith("#") }
    }

    /** Default campus coordinates used for the weather lookup; override per real campus. */
    val campusLatitude: Double
        get() = System.getenv("CAMPUS_LATITUDE")?.toDoubleOrNull() ?: -29.8587

    val campusLongitude: Double
        get() = System.getenv("CAMPUS_LONGITUDE")?.toDoubleOrNull() ?: 31.0218
}

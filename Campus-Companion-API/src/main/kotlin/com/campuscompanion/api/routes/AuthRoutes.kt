package com.campuscompanion.api.routes

import com.campuscompanion.api.models.DeviceRegistrationRequest
import com.campuscompanion.api.models.PhotoUrlRequest
import com.campuscompanion.api.models.UpsertProfileRequest
import com.campuscompanion.api.plugins.requireUid
import com.campuscompanion.api.repositories.UserRepository
import com.campuscompanion.api.services.PushNotificationService
import com.campuscompanion.api.util.Validation
import org.slf4j.LoggerFactory
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

/**
 * POST /api/auth/profile - create/update the signed-in user's basic profile.
 * GET  /api/users/me     - fetch the signed-in user's profile.
 * PUT  /api/users/me/settings - update settings (currently: preferredLanguage).
 *
 * All three require a valid Firebase ID token (see FirebaseAuth.kt), matching
 * "All API requests that require user information will be authenticated using
 * the user's SSO token."
 */
fun Route.authRoutes(userRepository: UserRepository) {
    val pushNotifications = PushNotificationService()
    val logger = LoggerFactory.getLogger("AuthRoutes")

    post("/api/auth/profile") {
        val uid = call.requireUid()
        val body = call.receive<UpsertProfileRequest>()

        Validation.requireNonBlank(body.name, "name")
        Validation.requireValidEmail(body.email)
        Validation.requireValidLanguage(body.preferredLanguage)

        val profile = userRepository.upsert(uid, body.name, body.email, body.preferredLanguage)
        call.respond(HttpStatusCode.OK, profile)
    }

    get("/api/users/me") {
        val uid = call.requireUid()
        val profile = userRepository.findByUid(uid)
            ?: throw com.campuscompanion.api.util.NotFoundException(
                "No profile found for this user yet. Call POST /api/auth/profile first."
            )
        call.respond(HttpStatusCode.OK, profile)
    }

    put("/api/users/me/settings") {
        val uid = call.requireUid()
        val body = call.receive<Map<String, String>>()
        val language = body["preferredLanguage"]
        language?.let { Validation.requireValidLanguage(it) }

        val profile = userRepository.updateSettings(uid, language)
        call.respond(HttpStatusCode.OK, profile)
    }

    put("/api/users/me/photo") {
        val uid = call.requireUid()
        val body = call.receive<PhotoUrlRequest>()
        val photoUrl = body.photoUrl.trim()
        if (!photoUrl.startsWith("https://")) {
            throw com.campuscompanion.api.util.BadRequestException("photoUrl must be an https download URL.")
        }
        val profile = userRepository.updatePhotoUrl(uid, photoUrl)
        call.respond(HttpStatusCode.OK, profile)
    }

    put("/api/users/me/device") {
        val uid = call.requireUid()
        val body = call.receive<DeviceRegistrationRequest>()
        val token = body.fcmToken.trim()
        Validation.requireNonBlank(token, "fcmToken")
        val previousToken = userRepository.findByUid(uid)?.fcmToken
        val profile = userRepository.updateFcmToken(uid, token)
        if (previousToken != token) {
            try {
                pushNotifications.sendCampusAlert(token)
            } catch (ex: Exception) {
                logger.warn("Device token saved but push was not delivered: {}", ex.message)
            }
        }
        call.respond(HttpStatusCode.OK, profile)
    }
}

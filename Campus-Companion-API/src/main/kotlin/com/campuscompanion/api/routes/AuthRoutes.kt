package com.campuscompanion.api.routes

import com.campuscompanion.api.models.DeviceRegistrationRequest
import com.campuscompanion.api.models.UpsertProfileRequest
import com.campuscompanion.api.plugins.requireUid
import com.campuscompanion.api.repositories.UserRepository
import com.campuscompanion.api.services.AvatarStorage
import com.campuscompanion.api.services.PushNotificationService
import com.campuscompanion.api.util.BadRequestException
import com.campuscompanion.api.util.NotFoundException
import com.campuscompanion.api.util.Validation
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import org.slf4j.LoggerFactory

/**
 * POST /api/auth/profile - create/update the signed-in user's basic profile.
 * GET  /api/users/me     - fetch the signed-in user's profile.
 * PUT  /api/users/me/settings - update settings (currently: preferredLanguage).
 * POST /api/users/me/avatar - multipart blob upload for profile photo (API disk storage).
 * PUT  /api/users/me/device - register FCM token (Khumo).
 *
 * All authenticated routes require a valid Firebase ID token (see FirebaseAuth.kt).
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
            ?: throw NotFoundException(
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

    /**
     * Multipart form field name: `file` (image/jpeg|png|webp, max 5 MB).
     * Bytes are written to local blob storage; Firestore only keeps photoUrl.
     */
    post("/api/users/me/avatar") {
        val uid = call.requireUid()
        if (userRepository.findByUid(uid) == null) {
            throw NotFoundException(
                "No profile found for this user yet. Call POST /api/auth/profile first."
            )
        }

        var bytes: ByteArray? = null
        var contentType: String? = null
        val multipart = call.receiveMultipart()
        multipart.forEachPart { part ->
            when (part) {
                is PartData.FileItem -> {
                    if (part.name == "file" || bytes == null) {
                        contentType = part.contentType?.toString()
                        bytes = part.provider().readRemaining().readByteArray()
                    }
                    part.release()
                }
                else -> part.release()
            }
        }

        val payload = bytes ?: throw BadRequestException("Missing multipart file field named 'file'.")
        val relativePath = AvatarStorage.save(uid, payload, contentType)

        val origin = call.request.local.let { local ->
            val hostHeader = call.request.headers["Host"]
            if (!hostHeader.isNullOrBlank()) {
                val scheme = call.request.headers["X-Forwarded-Proto"]
                    ?: if (local.serverPort == 443) "https" else "http"
                "$scheme://$hostHeader"
            } else {
                "http://${local.serverHost}:${local.serverPort}"
            }
        }
        val photoUrl = origin.trimEnd('/') + relativePath
        logger.info("Saved avatar blob for uid={} path={}", uid, relativePath)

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

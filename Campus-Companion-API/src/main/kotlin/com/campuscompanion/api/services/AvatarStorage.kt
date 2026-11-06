package com.campuscompanion.api.services

import com.campuscompanion.api.util.BadRequestException
import java.io.File
import java.nio.file.Files

/**
 * Local blob/object storage for profile photos (Riba / Final POE).
 *
 * Files live under `uploads/avatars/` on the API host and are served as static
 * content. This satisfies the assignment blob-storage learning objective without
 * Firebase Storage / Blaze billing.
 *
 * References (IIE Harvard):
 * Ktor. 2024. *Serving static content*. [Online].
 * Available at: https://ktor.io/docs/server-static-content.html
 * [Accessed: 6 November 2026].
 * Ktor. 2024. *Handling multipart form data*. [Online].
 * Available at: https://ktor.io/docs/server-requests.html#form_data
 * [Accessed: 6 November 2026].
 */
object AvatarStorage {

    const val MAX_BYTES = 5 * 1024 * 1024 // 5 MB
    private val allowedTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    val rootDir: File by lazy {
        File("uploads/avatars").also { it.mkdirs() }
    }

    fun validate(contentType: String?, size: Int) {
        val type = contentType?.substringBefore(";")?.trim()?.lowercase().orEmpty()
        if (type.isNotBlank() && type !in allowedTypes) {
            throw BadRequestException("Avatar must be a JPEG, PNG, or WebP image.")
        }
        if (size <= 0) throw BadRequestException("Avatar file is empty.")
        if (size > MAX_BYTES) throw BadRequestException("Avatar must be 5 MB or smaller.")
    }

    fun extensionFor(contentType: String?): String = when (
        contentType?.substringBefore(";")?.trim()?.lowercase()
    ) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> "jpg"
    }

    fun relativePublicPath(uid: String, extension: String): String =
        "/uploads/avatars/$uid.$extension"

    fun save(uid: String, bytes: ByteArray, contentType: String?): String {
        validate(contentType, bytes.size)
        val extension = extensionFor(contentType)
        // Remove previous extensions for this uid so only one avatar remains.
        rootDir.listFiles()
            ?.filter { it.name.startsWith("$uid.") }
            ?.forEach { it.delete() }

        val target = File(rootDir, "$uid.$extension")
        Files.write(target.toPath(), bytes)
        return relativePublicPath(uid, extension)
    }
}

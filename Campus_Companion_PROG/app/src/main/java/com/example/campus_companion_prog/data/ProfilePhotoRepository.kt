package com.example.campus_companion_prog.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.campus_companion_prog.api.RetrofitClient
import com.example.campus_companion_prog.api.UserProfile
import com.example.campus_companion_prog.api.toApiError
import com.google.firebase.auth.FirebaseAuth
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/**
 * Profile photo blob upload via the Campus Companion Ktor API (Riba / Final POE).
 *
 * Sends the image as multipart `file` to `POST /api/users/me/avatar`. The API
 * stores bytes on disk (`uploads/avatars/`) and returns an updated [UserProfile]
 * with `photoUrl`. No Firebase Storage / Blaze plan required.
 *
 * References (IIE Harvard):
 * Ktor. 2024. *Handling multipart form data*. [Online].
 * Available at: https://ktor.io/docs/server-requests.html#form_data
 * [Accessed: 6 November 2026].
 * Ktor. 2024. *Serving static content*. [Online].
 * Available at: https://ktor.io/docs/server-static-content.html
 * [Accessed: 6 November 2026].
 * Square. 2024. *Multipart*. [Online].
 * Available at: https://square.github.io/okhttp/features/multipart/
 * [Accessed: 6 November 2026].
 */
class ProfilePhotoRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    companion object {
        private const val TAG = "ProfilePhotoRepository"
        private const val MAX_BYTES = 5L * 1024L * 1024L
    }

    fun currentPhotoUrl(context: Context): String? =
        LocalPreferences(context).profilePhotoUrl

    suspend fun uploadAvatar(context: Context, imageUri: Uri): Result<UserProfile> {
        if (auth.currentUser == null) {
            return Result.failure(IllegalStateException("Sign in before uploading a photo."))
        }

        return try {
            val resolver = context.contentResolver
            val mime = resolver.getType(imageUri)?.substringBefore(";")?.trim().orEmpty()
            if (mime.isNotBlank() && !mime.startsWith("image/")) {
                return Result.failure(IllegalArgumentException("Please choose an image file."))
            }

            val bytes = resolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Could not open the selected image."))

            if (bytes.isEmpty()) {
                return Result.failure(IllegalArgumentException("That image could not be read."))
            }
            if (bytes.size > MAX_BYTES) {
                return Result.failure(IllegalArgumentException("Image must be 5 MB or smaller."))
            }

            val mediaType = (mime.ifBlank { "image/jpeg" }).toMediaTypeOrNull()
            val body = bytes.toRequestBody(mediaType)
            val part = MultipartBody.Part.createFormData(
                name = "file",
                filename = "avatar.jpg",
                body = body
            )

            Log.i(TAG, "Uploading avatar via API bytes=${bytes.size} type=$mime")
            val profile = RetrofitClient.api.uploadAvatar(part)
            val url = profile.photoUrl
            if (!url.isNullOrBlank()) {
                LocalPreferences(context).profilePhotoUrl = url
            }
            Log.i(TAG, "Avatar upload complete photoUrl=$url")
            Result.success(profile)
        } catch (ex: HttpException) {
            Log.e(TAG, "Avatar upload HTTP ${ex.code()}", ex)
            Result.failure(
                IllegalStateException(
                    ex.toApiError()?.message ?: "Could not upload photo (${ex.code()})."
                )
            )
        } catch (ex: Exception) {
            Log.e(TAG, "Avatar upload failed", ex)
            Result.failure(
                IllegalStateException(
                    ex.message?.takeIf { it.isNotBlank() }
                        ?: "Could not upload photo. Is the API running?"
                )
            )
        }
    }
}

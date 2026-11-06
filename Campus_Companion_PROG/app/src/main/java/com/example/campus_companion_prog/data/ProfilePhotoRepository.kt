package com.example.campus_companion_prog.data

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

/**
 * Uploads a profile photo to Firebase Storage (blob storage) and returns the download URL.
 * Objects live at profiles/{uid}/avatar.jpg and are readable by the signed-in user.
 */
class ProfilePhotoRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    suspend fun uploadAvatar(image: Uri): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in before uploading a photo.")
        val ref = storage.reference.child("profiles/$uid/avatar.jpg")
        ref.putFile(image).await()
        return ref.downloadUrl.await().toString()
    }
}

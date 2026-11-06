package com.example.campus_companion_prog.data

import android.util.Log
import com.example.campus_companion_prog.api.DeviceRegistrationRequest
import com.example.campus_companion_prog.api.RetrofitClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

/**
 * Sends the current FCM token to the API, which stores it in Firestore and
 * sends a confirmation push.
 */
object DeviceRegistration {
    private const val TAG = "DeviceRegistration"

    suspend fun registerCurrentToken() {
        if (FirebaseAuth.getInstance().currentUser == null) return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            RetrofitClient.api.registerDevice(DeviceRegistrationRequest(token))
            Log.i(TAG, "FCM token registered with the API")
        } catch (ex: Exception) {
            Log.w(TAG, "Could not register FCM token", ex)
        }
    }
}

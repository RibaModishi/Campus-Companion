package com.example.campus_companion_prog.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.data.LocalPreferences
import com.example.campus_companion_prog.data.DeviceRegistration
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM pushes and registers a refreshed token with the API when the user is signed in.
 */
class CampusMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Log.i(TAG, "FCM registration token refreshed")
        LocalPreferences(this).fcmToken = token
        if (FirebaseAuth.getInstance().currentUser != null) {
            CoroutineScope(Dispatchers.IO).launch {
                DeviceRegistration.registerCurrentToken()
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.i(TAG, "FCM message from=${message.from}")
        if (!LocalPreferences(this).pushNotificationsEnabled) {
            Log.i(TAG, "Push disabled in Settings — ignoring")
            return
        }
        val title = message.notification?.title ?: message.data["title"] ?: "Campus Companion"
        val body = message.notification?.body ?: message.data["body"] ?: "New campus update"
        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        ensureChannel()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications_vector)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Campus alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "CampusFCM"
        const val CHANNEL_ID = "campus_alerts"
    }
}

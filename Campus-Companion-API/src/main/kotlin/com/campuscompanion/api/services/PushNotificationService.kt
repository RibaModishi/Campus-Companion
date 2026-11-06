package com.campuscompanion.api.services

import com.campuscompanion.api.config.FirebaseConfig
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.Notification
import org.slf4j.LoggerFactory

/**
 * Sends a Firebase Cloud Messaging alert to one registered device token.
 */
class PushNotificationService {

    private val logger = LoggerFactory.getLogger(PushNotificationService::class.java)

    fun sendCampusAlert(token: String) {
        val title = "Campus Companion"
        val body = "Your phone is registered for campus alerts."
        val message = Message.builder()
            .setToken(token)
            .setNotification(Notification.builder().setTitle(title).setBody(body).build())
            .putData("title", title)
            .putData("body", body)
            .build()
        val id = FirebaseConfig.messaging().send(message)
        logger.info("Sent FCM message id={}", id)
    }
}

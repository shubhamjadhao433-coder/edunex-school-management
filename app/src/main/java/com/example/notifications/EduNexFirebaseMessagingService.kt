package com.example.notifications

import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlin.math.abs

class EduNexFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        if (token.isBlank()) return
        runCatching {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val tokenId = "android_${abs(token.hashCode())}"
            db.collection("users").document(uid)
                .collection("fcm_tokens").document(tokenId)
                .set(
                    mapOf(
                        "token" to token.take(512),
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
        }.onFailure { err ->
            Log.w("EduNexFCM", "Failed to store refreshed FCM token: ${err.message}")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "EduNexOne Alert"
        val body = message.notification?.body ?: message.data["message"] ?: return
        val category = message.data["deepLinkSection"]?.takeIf { it.isNotBlank() }
            ?: message.data["category"]
            ?: "ANNOUNCEMENT"
        val idSeed = message.messageId ?: "${category}_${title.hashCode()}"
        LocalNotificationHelper.showCampusAlertNotification(
            context = applicationContext,
            idSeed = idSeed,
            title = title,
            message = body,
            category = category
        )
    }
}

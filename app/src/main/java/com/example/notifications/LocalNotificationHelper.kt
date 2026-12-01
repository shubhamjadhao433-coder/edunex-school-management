package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

object LocalNotificationHelper {
    const val CHANNEL_ID = "edunex_campus_alerts"
    private const val CHANNEL_NAME = "EduNex Campus Alerts"
    private const val CHANNEL_DESC = "Attendance updates, fee payment alerts, receipts, and school notices"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showCampusAlertNotification(
        context: Context,
        idSeed: String,
        title: String,
        message: String,
        category: String = "ANNOUNCEMENT"
    ) {
        try {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("edunex_deep_link", category)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                abs(idSeed.hashCode()),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title.take(80))
                .setContentText(message.take(180))
                .setStyle(NotificationCompat.BigTextStyle().bigText(message.take(400)))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(abs(idSeed.hashCode()), notification)
        } catch (se: SecurityException) {
            Log.w("EduNexNotify", "POST_NOTIFICATIONS not granted: ${se.message}")
        } catch (e: Exception) {
            Log.w("EduNexNotify", "Failed to show local notification: ${e.message}")
        }
    }

    suspend fun registerFcmTokenIfSignedIn(db: FirebaseFirestore, auth: FirebaseAuth) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                val tokenId = "android_${abs(token.hashCode())}"
                db.collection("users").document(uid)
                    .collection("fcm_tokens").document(tokenId)
                    .set(
                        mapOf(
                            "token" to token.take(512),
                            "platform" to "android",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }.onFailure { err ->
            Log.d("EduNexNotify", "FCM registration skipped or unavailable on device: ${err.message}")
        }
    }
}

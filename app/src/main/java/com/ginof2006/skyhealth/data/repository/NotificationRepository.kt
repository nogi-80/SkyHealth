package com.ginof2006.skyhealth.data.repository

import com.ginof2006.skyhealth.data.model.AppNotification
import com.google.firebase.firestore.FirebaseFirestore
import java.time.Instant
import kotlinx.coroutines.tasks.await

class NotificationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    suspend fun createNotificationForUserId(
        userId: String,
        type: String,
        title: String,
        message: String,
        appointmentId: String,
    ) {
        if (userId.isBlank()) return

        firestore.collection("notifications")
            .add(
                mapOf(
                    "targetUserId" to userId,
                    "type" to type,
                    "title" to title,
                    "message" to message,
                    "appointmentId" to appointmentId,
                    "read" to false,
                    "createdAt" to Instant.now().toString(),
                )
            )
            .await()
    }

    suspend fun resolveUserIdByEmail(email: String): String? {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank()) return null

        return firestore.collection("users")
            .whereEqualTo("email", normalizedEmail)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
            ?.id
    }

    suspend fun getNotificationsForUser(userId: String): List<AppNotification> {
        if (userId.isBlank()) return emptyList()

        return firestore.collection("notifications")
            .whereEqualTo("targetUserId", userId)
            .get()
            .await()
            .documents
            .map { document ->
                AppNotification(
                    id = document.id,
                    targetUserId = document.getString("targetUserId").orEmpty(),
                    type = document.getString("type").orEmpty(),
                    title = document.getString("title").orEmpty().ifBlank { "Notificacion" },
                    message = document.getString("message").orEmpty(),
                    appointmentId = document.getString("appointmentId").orEmpty(),
                    read = document.getBoolean("read") ?: false,
                    createdAt = document.getString("createdAt").orEmpty(),
                )
            }
            .sortedByDescending { notification -> notification.createdAt }
    }

    suspend fun markAsRead(notificationId: String) {
        if (notificationId.isBlank()) return

        firestore.collection("notifications")
            .document(notificationId)
            .update("read", true)
            .await()
    }
}

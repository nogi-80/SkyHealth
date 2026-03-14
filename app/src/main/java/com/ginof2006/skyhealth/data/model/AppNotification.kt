package com.ginof2006.skyhealth.data.model

data class AppNotification(
    val id: String,
    val targetUserId: String,
    val type: String,
    val title: String,
    val message: String,
    val appointmentId: String,
    val read: Boolean,
    val createdAt: String,
)

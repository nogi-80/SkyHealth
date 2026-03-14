package com.ginof2006.skyhealth.data.model

data class AppointmentSlot(
    val id: String,
    val name: String,
    val price: Double,
    val currency: String,
    val capacity: Int,
    val reserved: Int,
) {
    val available: Int
        get() = (capacity - reserved).coerceAtLeast(0)
}

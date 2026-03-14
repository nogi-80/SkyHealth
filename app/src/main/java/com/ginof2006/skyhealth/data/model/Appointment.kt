package com.ginof2006.skyhealth.data.model

data class Appointment(
    val id: String,
    val userId: String,
    val specialtyId: String,
    val specialtyName: String,
    val slotId: String,
    val slotName: String,
    val status: AppointmentStatus,
    val total: Double,
    val currency: String,
    val createdAtLabel: String,
    val quantity: Int,
    val patientLabel: String,
    val reprogrammingStatus: ReprogrammingStatus,
    val reprogramRequestedBy: String,
    val reprogramRequestNote: String,
    val reprogramRequestedAt: String,
)

enum class AppointmentStatus {
    Pending,
    Confirmed,
    Cancelled,
}

enum class ReprogrammingStatus {
    None,
    Requested,
}

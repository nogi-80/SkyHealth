package com.ginof2006.skyhealth.data.model

data class MedicalPass(
    val id: String,
    val appointmentId: String,
    val slotId: String,
    val specialtyId: String,
    val userId: String,
    val code: String,
    val status: MedicalPassStatus,
    val checkedInAt: String,
    val walletObjectId: String,
    val specialtyName: String,
    val slotName: String,
    val createdAt: String,
    val reprogrammingStatus: ReprogrammingStatus,
    val reprogramRequestedBy: String,
    val reprogramRequestNote: String,
)

enum class MedicalPassStatus {
    Issued,
    CheckedIn,
    Cancelled,
}

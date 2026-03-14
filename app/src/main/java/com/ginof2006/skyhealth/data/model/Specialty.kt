package com.ginof2006.skyhealth.data.model

data class Specialty(
    val id: String,
    val name: String,
    val description: String,
    val availableFrom: String,
    val doctorName: String,
    val doctorEmail: String,
    val clinicAddress: String,
    val status: SpecialtyStatus,
    val walletClassId: String = "",
) {
    val scheduleLabel: String
        get() = availableFrom.ifBlank { "Sin horario" }

    val locationLabel: String
        get() = listOf(doctorName, clinicAddress)
            .filter { it.isNotBlank() }
            .joinToString(" - ")
}

enum class SpecialtyStatus {
    Draft,
    Available,
    Unavailable,
}

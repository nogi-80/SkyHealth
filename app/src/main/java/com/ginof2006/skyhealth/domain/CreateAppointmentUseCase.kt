package com.ginof2006.skyhealth.domain

import com.ginof2006.skyhealth.data.repository.AppointmentRepository

class CreateAppointmentUseCase(
    private val appointmentRepository: AppointmentRepository = AppointmentRepository(),
) {
    suspend operator fun invoke(
        userId: String,
        patientLabel: String,
        specialtyId: String,
        specialtyName: String,
        slotId: String,
        quantity: Int,
    ) {
        appointmentRepository.createAppointment(
            userId = userId,
            patientLabel = patientLabel,
            specialtyId = specialtyId,
            specialtyName = specialtyName,
            slotId = slotId,
            quantity = quantity,
        )
    }
}

package com.ginof2006.skyhealth.domain

import com.ginof2006.skyhealth.data.repository.MedicalPassRepository
import com.ginof2006.skyhealth.data.repository.MedicalPassValidationResult

class ValidateCheckInUseCase(
    private val medicalPassRepository: MedicalPassRepository = MedicalPassRepository(),
) {
    suspend operator fun invoke(code: String): MedicalPassValidationResult {
        return medicalPassRepository.validateMedicalPassCode(code)
    }
}

package com.ginof2006.skyhealth.domain

import com.ginof2006.skyhealth.data.repository.WalletRepository

class GetMedicalPassSaveUrlUseCase(
    private val walletRepository: WalletRepository = WalletRepository(),
) {
    suspend operator fun invoke(medicalPassId: String): Result<String> {
        return walletRepository.getMedicalPassSaveUrl(medicalPassId)
    }
}

package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.domain.GetMedicalPassSaveUrlUseCase
import kotlinx.coroutines.launch

data class UserMedicalPassesWalletUiState(
    val loadingTicketId: String? = null,
    val walletUrl: String? = null,
    val errorMessage: String? = null,
)

class UserMedicalPassesWalletViewModel(
    private val getMedicalPassSaveUrlUseCase: GetMedicalPassSaveUrlUseCase = GetMedicalPassSaveUrlUseCase(),
) : ViewModel() {
    var uiState by mutableStateOf(UserMedicalPassesWalletUiState())
        private set

    fun requestWalletUrl(medicalPassId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(loadingTicketId = medicalPassId, walletUrl = null, errorMessage = null)
            val result = getMedicalPassSaveUrlUseCase(medicalPassId)
            uiState = if (result.isSuccess) {
                UserMedicalPassesWalletUiState(
                    walletUrl = result.getOrNull(),
                )
            } else {
                UserMedicalPassesWalletUiState(
                    errorMessage = result.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo generar el enlace de Google Wallet",
                )
            }
        }
    }

    fun onMessageShown() {
        uiState = uiState.copy(walletUrl = null, errorMessage = null)
    }
}



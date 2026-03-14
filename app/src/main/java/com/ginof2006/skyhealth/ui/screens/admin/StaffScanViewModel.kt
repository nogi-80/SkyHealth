package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.repository.MedicalPassValidationResult
import com.ginof2006.skyhealth.domain.ValidateCheckInUseCase
import kotlinx.coroutines.launch

data class StaffScanUiState(
    val code: String = "",
    val isLoading: Boolean = false,
    val resultMessage: String? = null,
    val isValid: Boolean? = null,
)

class StaffScanViewModel(
    private val validateCheckInUseCase: ValidateCheckInUseCase = ValidateCheckInUseCase(),
) : ViewModel() {
    var uiState by mutableStateOf(StaffScanUiState())
        private set

    fun onCodeChange(value: String) {
        uiState = uiState.copy(code = value, resultMessage = null, isValid = null)
    }

    fun validateTicket() {
        val code = uiState.code.trim()
        validateTicketCode(code)
    }

    fun validateTicketCode(code: String) {
        if (code.isBlank()) {
            uiState = uiState.copy(resultMessage = "Ingresa un codigo", isValid = false)
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, code = code, resultMessage = null, isValid = null)
            try {
                when (val result = validateCheckInUseCase(code)) {
                    is MedicalPassValidationResult.Valid -> {
                        uiState = uiState.copy(
                            isLoading = false,
                            code = "",
                            isValid = true,
                            resultMessage = "Check-in valido: ${result.specialtyName} - ${result.slotName}",
                        )
                    }

                    is MedicalPassValidationResult.Invalid -> {
                        uiState = uiState.copy(
                            isLoading = false,
                            isValid = false,
                            resultMessage = result.message,
                        )
                    }
                }
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    isValid = false,
                    resultMessage = e.localizedMessage ?: "No se pudo validar la cita",
                )
            }
        }
    }

    fun onResultShown() {
        uiState = uiState.copy(resultMessage = null)
    }
}



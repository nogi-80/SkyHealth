package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.MedicalPass
import com.ginof2006.skyhealth.data.repository.AppointmentRepository
import com.ginof2006.skyhealth.data.repository.MedicalPassRepository
import kotlinx.coroutines.launch

data class UserMedicalPassesUiState(
    val isLoading: Boolean = true,
    val medicalPasses: List<MedicalPass> = emptyList(),
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class UserMedicalPassesViewModel(
    private val medicalPassRepository: MedicalPassRepository = MedicalPassRepository(),
    private val appointmentRepository: AppointmentRepository = AppointmentRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(UserMedicalPassesUiState())
        private set

    fun loadMedicalPasses(userId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                uiState = uiState.copy(
                    isLoading = false,
                    medicalPasses = medicalPassRepository.getMedicalPassesForUser(userId),
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    medicalPasses = emptyList(),
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar tus pases medicos",
                )
            }
        }
    }

    fun requestReprogramming(
        medicalPass: MedicalPass,
        requesterLabel: String,
        note: String,
    ) {
        if (medicalPass.appointmentId.isBlank()) {
            uiState = uiState.copy(errorMessage = "No se encontro la cita asociada a este pase")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                appointmentRepository.requestReprogramming(
                    appointmentId = medicalPass.appointmentId,
                    requestedBy = requesterLabel,
                    note = note,
                )
                uiState = uiState.copy(
                    isLoading = false,
                    infoMessage = "Solicitud de reprogramacion enviada",
                )
                loadMedicalPasses(medicalPass.userId)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo solicitar la reprogramacion",
                )
            }
        }
    }

    fun onInfoMessageShown() {
        uiState = uiState.copy(infoMessage = null)
    }

    fun onErrorMessageShown() {
        uiState = uiState.copy(errorMessage = null)
    }
}




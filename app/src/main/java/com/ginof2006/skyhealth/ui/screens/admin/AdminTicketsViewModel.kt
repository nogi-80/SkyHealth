package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.Appointment
import com.ginof2006.skyhealth.data.model.AppointmentSlot
import com.ginof2006.skyhealth.data.repository.AppointmentRepository
import kotlinx.coroutines.launch

data class AdminAppointmentsUiState(
    val isLoading: Boolean = true,
    val appointments: List<Appointment> = emptyList(),
    val availableSlots: List<AppointmentSlot> = emptyList(),
    val selectedResolutionSlotId: String? = null,
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class AdminAppointmentsViewModel(
    private val appointmentRepository: AppointmentRepository = AppointmentRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(AdminAppointmentsUiState())
        private set

    init {
        loadAppointments()
    }

    fun loadAppointments() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                uiState = uiState.copy(
                    isLoading = false,
                    appointments = appointmentRepository.getAppointments(),
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    appointments = emptyList(),
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar las citas",
                )
            }
        }
    }

    fun loadSlotsForAppointment(specialtyId: String, currentSlotId: String?) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val slots = appointmentRepository.getSlotsForSpecialty(specialtyId)
                uiState = uiState.copy(
                    isLoading = false,
                    availableSlots = slots,
                    selectedResolutionSlotId = currentSlotId
                        ?.takeIf { selectedId -> slots.any { it.id == selectedId } }
                        ?: slots.firstOrNull()?.id,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    availableSlots = emptyList(),
                    selectedResolutionSlotId = null,
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar los horarios",
                )
            }
        }
    }

    fun selectResolutionSlot(slotId: String) {
        uiState = uiState.copy(selectedResolutionSlotId = slotId)
    }

    fun resolveReprogramming(appointmentId: String) {
        val slotId = uiState.selectedResolutionSlotId
        if (slotId.isNullOrBlank()) {
            uiState = uiState.copy(errorMessage = "Selecciona un horario para resolver la reprogramacion")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                appointmentRepository.resolveReprogramming(
                    appointmentId = appointmentId,
                    newSlotId = slotId,
                )
                uiState = uiState.copy(
                    isLoading = false,
                    infoMessage = "Reprogramacion resuelta correctamente",
                    availableSlots = emptyList(),
                    selectedResolutionSlotId = null,
                )
                loadAppointments()
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo resolver la reprogramacion",
                )
            }
        }
    }

    fun clearResolutionContext() {
        uiState = uiState.copy(
            availableSlots = emptyList(),
            selectedResolutionSlotId = null,
        )
    }

    fun onInfoMessageShown() {
        uiState = uiState.copy(infoMessage = null)
    }

    fun onErrorMessageShown() {
        uiState = uiState.copy(errorMessage = null)
    }
}



package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.AppointmentSlot
import com.ginof2006.skyhealth.data.model.Specialty
import com.ginof2006.skyhealth.data.repository.SpecialtyRepository
import com.ginof2006.skyhealth.domain.CreateAppointmentUseCase
import kotlinx.coroutines.launch

data class AppointmentBookingUiState(
    val isLoading: Boolean = false,
    val slots: List<AppointmentSlot> = emptyList(),
    val selectedSlotId: String? = null,
    val quantity: String = "1",
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class AppointmentBookingViewModel(
    private val specialtyRepository: SpecialtyRepository = SpecialtyRepository(),
    private val createAppointmentUseCase: CreateAppointmentUseCase = CreateAppointmentUseCase(),
) : ViewModel() {
    var uiState by mutableStateOf(AppointmentBookingUiState())
        private set

    fun loadSlots(specialtyId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val slots = specialtyRepository.getSlots(specialtyId)
                uiState = uiState.copy(
                    isLoading = false,
                    slots = slots,
                    selectedSlotId = uiState.selectedSlotId
                        ?.takeIf { selectedId -> slots.any { it.id == selectedId } }
                        ?: slots.firstOrNull()?.id,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar los horarios disponibles",
                )
            }
        }
    }

    fun selectSlot(slotId: String) {
        uiState = uiState.copy(selectedSlotId = slotId, errorMessage = null, infoMessage = null)
    }

    fun onQuantityChange(value: String) {
        uiState = uiState.copy(quantity = value, errorMessage = null, infoMessage = null)
    }

    fun bookAppointment(
        specialty: Specialty,
        userId: String,
        customerLabel: String,
    ) {
        val slotId = uiState.selectedSlotId
        val quantity = uiState.quantity.trim().toIntOrNull()

        if (slotId.isNullOrBlank() || quantity == null || quantity <= 0) {
            uiState = uiState.copy(errorMessage = "Selecciona un horario y una cantidad valida")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                createAppointmentUseCase(
                    userId = userId,
                    patientLabel = customerLabel,
                    specialtyId = specialty.id,
                    specialtyName = specialty.name,
                    slotId = slotId,
                    quantity = quantity,
                )
                val slots = specialtyRepository.getSlots(specialty.id)
                uiState = uiState.copy(
                    isLoading = false,
                    slots = slots,
                    quantity = "1",
                    infoMessage = "Cita registrada correctamente",
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo completar la reserva",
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



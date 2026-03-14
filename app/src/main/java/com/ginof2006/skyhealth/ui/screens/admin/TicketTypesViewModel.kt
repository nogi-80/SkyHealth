package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.AppointmentSlot
import com.ginof2006.skyhealth.data.repository.SpecialtyRepository
import kotlinx.coroutines.launch

data class AppointmentSlotsUiState(
    val isLoading: Boolean = false,
    val slots: List<AppointmentSlot> = emptyList(),
    val price: String = "",
    val currency: String = "PEN",
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class AppointmentSlotsViewModel(
    private val specialtyRepository: SpecialtyRepository = SpecialtyRepository(),
) : ViewModel() {
    companion object {
        private const val DEFAULT_SLOT_CAPACITY = 1
    }

    var uiState by mutableStateOf(AppointmentSlotsUiState())
        private set

    fun loadSlots(specialtyId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val slots = specialtyRepository.getSlots(specialtyId)
                uiState = uiState.copy(
                    isLoading = false,
                    slots = slots,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar los horarios disponibles",
                )
            }
        }
    }

    fun onPriceChange(value: String) {
        uiState = uiState.copy(price = value, errorMessage = null, infoMessage = null)
    }

    fun onCurrencyChange(value: String) {
        uiState = uiState.copy(currency = value, errorMessage = null, infoMessage = null)
    }

    fun createSlot(specialtyId: String) {
        val price = uiState.price.trim().toDoubleOrNull()
        val currency = uiState.currency.trim().uppercase()

        if (specialtyId.isBlank()) {
            uiState = uiState.copy(errorMessage = "Selecciona una especialidad")
            return
        }
        if (price == null || currency.isBlank()) {
            uiState = uiState.copy(errorMessage = "Completa costo y moneda")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                val specialty = specialtyRepository.getSpecialty(specialtyId)
                val generatedName = specialty?.availableFrom?.trim().orEmpty().ifBlank { "Horario principal" }

                specialtyRepository.createSlot(
                    specialtyId = specialtyId,
                    name = generatedName,
                    price = price,
                    currency = currency,
                    capacity = DEFAULT_SLOT_CAPACITY,
                )
                val slots = specialtyRepository.getSlots(specialtyId)
                uiState = uiState.copy(
                    isLoading = false,
                    slots = slots,
                    price = "",
                    currency = "PEN",
                    infoMessage = "Horario creado correctamente",
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo crear el horario",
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

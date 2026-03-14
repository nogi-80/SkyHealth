package com.ginof2006.skyhealth.ui.screens.admin

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.SpecialtyStatus
import com.ginof2006.skyhealth.data.repository.SpecialtyRepository
import kotlinx.coroutines.launch

data class CreateSpecialtyUiState(
    val specialtyName: String = "",
    val availableFrom: String = "",
    val doctorName: String = "",
    val doctorEmail: String = "",
    val clinicAddress: String = "",
    val description: String = "",
    val isLoading: Boolean = false,
    val infoMessage: String? = null,
    val errorMessage: String? = null,
    val isCreated: Boolean = false,
)

class CreateSpecialtyViewModel(
    private val specialtyRepository: SpecialtyRepository = SpecialtyRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(CreateSpecialtyUiState())
        private set

    fun onSpecialtyNameChange(value: String) {
        uiState = uiState.copy(specialtyName = value, errorMessage = null, infoMessage = null)
    }

    fun onAvailableFromChange(value: String) {
        uiState = uiState.copy(availableFrom = value, errorMessage = null, infoMessage = null)
    }

    fun onDoctorNameChange(value: String) {
        uiState = uiState.copy(doctorName = value, errorMessage = null, infoMessage = null)
    }

    fun onDoctorEmailChange(value: String) {
        uiState = uiState.copy(doctorEmail = value, errorMessage = null, infoMessage = null)
    }

    fun onClinicAddressChange(value: String) {
        uiState = uiState.copy(clinicAddress = value, errorMessage = null, infoMessage = null)
    }

    fun onDescriptionChange(value: String) {
        uiState = uiState.copy(description = value, errorMessage = null, infoMessage = null)
    }

    fun createSpecialty() {
        val title = uiState.specialtyName.trim()
        val startAt = uiState.availableFrom.trim()
        val venueName = uiState.doctorName.trim()
        val doctorEmail = uiState.doctorEmail.trim().lowercase()
        val venueAddress = uiState.clinicAddress.trim()
        val description = uiState.description.trim()

        if (
            title.isBlank() ||
            startAt.isBlank() ||
            venueName.isBlank() ||
            doctorEmail.isBlank() ||
            venueAddress.isBlank() ||
            description.isBlank()
        ) {
            uiState = uiState.copy(errorMessage = "Completa todos los campos")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(doctorEmail).matches()) {
            uiState = uiState.copy(errorMessage = "Ingresa un correo valido para el doctor")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                specialtyRepository.createSpecialty(
                    name = title,
                    description = description,
                    availableFrom = startAt,
                    doctorName = venueName,
                    doctorEmail = doctorEmail,
                    clinicAddress = venueAddress,
                    status = SpecialtyStatus.Draft,
                )
                uiState = uiState.copy(
                    isLoading = false,
                    specialtyName = "",
                    availableFrom = "",
                    doctorName = "",
                    doctorEmail = "",
                    clinicAddress = "",
                    description = "",
                    infoMessage = "Especialidad creada correctamente",
                    isCreated = true,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo guardar la especialidad",
                )
            }
        }
    }

    fun onInfoShown() {
        uiState = uiState.copy(infoMessage = null)
    }

    fun onErrorShown() {
        uiState = uiState.copy(errorMessage = null)
    }

    fun onCreatedHandled() {
        uiState = uiState.copy(isCreated = false)
    }
}

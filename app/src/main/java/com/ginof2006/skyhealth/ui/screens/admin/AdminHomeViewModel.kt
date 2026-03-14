package com.ginof2006.skyhealth.ui.screens.admin

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.model.Specialty
import com.ginof2006.skyhealth.data.repository.SpecialtyRepository
import kotlinx.coroutines.launch

data class AdminSpecialtiesUiState(
    val isLoading: Boolean = true,
    val specialties: List<Specialty> = emptyList(),
    val selectedSpecialtyId: String? = null,
    val searchQuery: String = "",
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class AdminHomeViewModel(
    private val specialtyRepository: SpecialtyRepository = SpecialtyRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(AdminSpecialtiesUiState())
        private set

    init {
        loadSpecialties()
    }

    fun loadSpecialties() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val specialties = specialtyRepository.getSpecialties()
                val filteredSpecialties = specialties.filteredBy(uiState.searchQuery)
                val selectedSpecialtyId = uiState.selectedSpecialtyId
                    ?.takeIf { currentId -> filteredSpecialties.any { it.id == currentId } }
                    ?: filteredSpecialties.firstOrNull()?.id

                uiState = uiState.copy(
                    isLoading = false,
                    specialties = specialties,
                    selectedSpecialtyId = selectedSpecialtyId,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    specialties = emptyList(),
                    selectedSpecialtyId = null,
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar las especialidades",
                )
            }
        }
    }

    fun selectSpecialty(specialtyId: String) {
        uiState = uiState.copy(selectedSpecialtyId = specialtyId)
    }

    fun onSearchQueryChange(value: String) {
        val query = value.trimStart()
        val filteredSpecialties = uiState.specialties.filteredBy(query)
        uiState = uiState.copy(
            searchQuery = query,
            selectedSpecialtyId = uiState.selectedSpecialtyId
                ?.takeIf { currentId -> filteredSpecialties.any { it.id == currentId } }
                ?: filteredSpecialties.firstOrNull()?.id,
        )
    }

    fun updateSpecialty(
        specialtyId: String,
        name: String,
        description: String,
        availableFrom: String,
        doctorName: String,
        doctorEmail: String,
        clinicAddress: String,
    ) {
        if (
            name.isBlank() ||
            description.isBlank() ||
            availableFrom.isBlank() ||
            doctorName.isBlank() ||
            doctorEmail.isBlank() ||
            clinicAddress.isBlank()
        ) {
            uiState = uiState.copy(errorMessage = "Completa todos los campos para editar la especialidad")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(doctorEmail.trim()).matches()) {
            uiState = uiState.copy(errorMessage = "Ingresa un correo valido para el doctor")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                val currentStatus = uiState.specialties.firstOrNull { it.id == specialtyId }?.status
                specialtyRepository.updateSpecialty(
                    specialtyId = specialtyId,
                    name = name,
                    description = description,
                    availableFrom = availableFrom,
                    doctorName = doctorName,
                    doctorEmail = doctorEmail,
                    clinicAddress = clinicAddress,
                    status = currentStatus ?: com.ginof2006.skyhealth.data.model.SpecialtyStatus.Draft,
                )
                loadSpecialties()
                uiState = uiState.copy(infoMessage = "Especialidad actualizada correctamente")
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo actualizar la especialidad",
                )
            }
        }
    }

    fun deleteSpecialty(specialtyId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                specialtyRepository.deleteSpecialty(specialtyId)
                loadSpecialties()
                uiState = uiState.copy(infoMessage = "Especialidad eliminada correctamente")
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo eliminar la especialidad",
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

private fun List<Specialty>.filteredBy(query: String): List<Specialty> {
    val normalizedQuery = query.trim().lowercase()
    if (normalizedQuery.isBlank()) return this

    return filter { specialty ->
        specialty.name.lowercase().contains(normalizedQuery) ||
            specialty.doctorName.lowercase().contains(normalizedQuery) ||
            specialty.description.lowercase().contains(normalizedQuery)
    }
}

package com.ginof2006.skyhealth.ui.screens.register

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ginof2006.skyhealth.data.repository.AuthRepository
import kotlinx.coroutines.launch

data class RegisterUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isRegisterSuccess: Boolean = false,
    val userRole: String? = null,
)

class RegisterViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(RegisterUiState())
        private set

    fun onEmailChange(value: String) {
        uiState = uiState.copy(
            email = value,
            emailError = null,
            errorMessage = null,
        )
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(
            password = value,
            passwordError = null,
            confirmPasswordError = null,
            errorMessage = null,
        )
    }

    fun onConfirmPasswordChange(value: String) {
        uiState = uiState.copy(
            confirmPassword = value,
            confirmPasswordError = null,
            errorMessage = null,
        )
    }

    fun register() {
        val email = uiState.email.trim()
        val password = uiState.password
        val confirmPassword = uiState.confirmPassword

        val emailError = when {
            email.isBlank() -> "Ingresa tu correo"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Correo invalido"
            else -> null
        }
        val passwordError = when {
            password.isBlank() -> "Ingresa una contrasena"
            password.length < 6 -> "La contrasena debe tener al menos 6 caracteres"
            else -> null
        }
        val confirmPasswordError = when {
            confirmPassword.isBlank() -> "Confirma tu contrasena"
            confirmPassword != password -> "Las contrasenas no coinciden"
            else -> null
        }

        if (emailError != null || passwordError != null || confirmPasswordError != null) {
            uiState = uiState.copy(
                emailError = emailError,
                passwordError = passwordError,
                confirmPasswordError = confirmPasswordError,
            )
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(
                isLoading = true,
                errorMessage = null,
            )
            try {
                val role = authRepository.registerWithEmail(email, password)
                uiState = uiState.copy(
                    isLoading = false,
                    isRegisterSuccess = true,
                    userRole = role,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo crear la cuenta",
                )
            }
        }
    }

    fun onErrorMessageShown() {
        uiState = uiState.copy(errorMessage = null)
    }

    fun onRegisterSuccessHandled() {
        uiState = uiState.copy(isRegisterSuccess = false)
    }
}




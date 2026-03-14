package com.ginof2006.skyhealth.ui.screens.login

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.Credential
import androidx.credentials.CustomCredential
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isLoginSuccess: Boolean = false,
    val userRole: String? = null,
)

class LoginViewModel : ViewModel() {
    var uiState by mutableStateOf(LoginUiState())
        private set

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun onEmailChange(email: String) {
        uiState = uiState.copy(
            email = email,
            emailError = null,
            errorMessage = null,
            infoMessage = null,
        )
    }

    fun onPasswordChange(password: String) {
        uiState = uiState.copy(
            password = password,
            passwordError = null,
            errorMessage = null,
            infoMessage = null,
        )
    }

    fun loginWithEmail() {
        val email = uiState.email.trim()
        val password = uiState.password

        val emailError = when {
            email.isBlank() -> "Ingresa tu correo"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Correo invalido"
            else -> null
        }
        val passwordError = if (password.isBlank()) "Ingresa tu contrasena" else null

        if (emailError != null || passwordError != null) {
            uiState = uiState.copy(
                emailError = emailError,
                passwordError = passwordError,
                errorMessage = null,
                infoMessage = null,
            )
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(
                isLoading = true,
                emailError = null,
                passwordError = null,
                errorMessage = null,
                infoMessage = null,
            )
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                val uid = auth.currentUser?.uid
                val role = if (uid != null) resolveUserRole(uid) else "user"
                uiState = uiState.copy(
                    isLoading = false,
                    isLoginSuccess = true,
                    userRole = role,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = mapLoginError(e),
                )
            }
        }
    }

    fun sendPasswordReset() {
        val email = uiState.email.trim()
        val emailError = when {
            email.isBlank() -> "Ingresa tu correo para recuperar tu contrasena"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Correo invalido"
            else -> null
        }

        if (emailError != null) {
            uiState = uiState.copy(emailError = emailError, infoMessage = null)
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(
                isLoading = true,
                emailError = null,
                errorMessage = null,
                infoMessage = null,
            )
            try {
                auth.sendPasswordResetEmail(email).await()
                uiState = uiState.copy(
                    isLoading = false,
                    infoMessage = "Te enviamos un correo para restablecer tu contrasena",
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "No se pudo enviar el correo",
                )
            }
        }
    }

    fun handleGoogleSignInResult(credential: Credential) {
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            firebaseAuthWithGoogle(googleIdTokenCredential.idToken)
        } else {
            uiState = uiState.copy(errorMessage = "Credencial de Google no valida")
        }
    }

    fun onGoogleSignInError(message: String) {
        uiState = uiState.copy(isLoading = false, errorMessage = message)
    }

    fun onErrorMessageShown() {
        uiState = uiState.copy(errorMessage = null)
    }

    fun onInfoMessageShown() {
        uiState = uiState.copy(infoMessage = null)
    }

    fun onLoginSuccessHandled() {
        uiState = uiState.copy(isLoginSuccess = false)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                auth.signInWithCredential(firebaseCredential).await()
                val uid = auth.currentUser?.uid
                val role = if (uid != null) resolveUserRole(uid) else "user"
                uiState = uiState.copy(
                    isLoading = false,
                    isLoginSuccess = true,
                    userRole = role,
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = "No se pudo iniciar sesion con Google",
                )
            }
        }
    }

    private suspend fun resolveUserRole(uid: String): String {
        val documentRef = firestore.collection("users").document(uid)
        val snapshot = documentRef.get().await()
        val currentUser = auth.currentUser

        if (!snapshot.exists()) {
            documentRef.set(
                mapOf(
                    "uid" to uid,
                    "email" to (currentUser?.email ?: ""),
                    "role" to "user",
                )
            ).await()
            return "user"
        }

        return snapshot.getString("role")?.lowercase() ?: "user"
    }

    private fun mapLoginError(error: Exception): String {
        return when (error) {
            is FirebaseAuthInvalidCredentialsException,
            is FirebaseAuthInvalidUserException -> "Correo o contrasena incorrectos"

            is FirebaseNetworkException -> "Error de conexion. Intenta nuevamente"
            is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo"
            else -> "No se pudo iniciar sesion"
        }
    }
}

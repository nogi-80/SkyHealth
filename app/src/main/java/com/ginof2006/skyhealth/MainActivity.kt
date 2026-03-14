package com.ginof2006.skyhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.data.preferences.ThemePreferences
import com.ginof2006.skyhealth.ui.screens.admin.AdminNavigation
import com.ginof2006.skyhealth.ui.screens.login.LoginScreen
import com.ginof2006.skyhealth.ui.screens.login.LoginViewModel
import com.ginof2006.skyhealth.ui.screens.register.RegisterScreen
import com.ginof2006.skyhealth.ui.screens.register.RegisterViewModel
import com.ginof2006.skyhealth.ui.theme.ContrastLevel
import com.ginof2006.skyhealth.ui.theme.SkyHealthTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private enum class AuthScreen {
    Login,
    Register,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { ThemePreferences(applicationContext) }
            val dynamicColorEnabled by preferences.dynamicColorEnabled.collectAsState(initial = false)
            val highContrastEnabled by preferences.highContrastEnabled.collectAsState(initial = false)
            var isLoggedIn by rememberSaveable { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
            var userRole by rememberSaveable { mutableStateOf<String?>(null) }
            var isResolvingRole by remember { mutableStateOf(isLoggedIn) }
            var authScreen by rememberSaveable { mutableStateOf(AuthScreen.Login.name) }

            LaunchedEffect(isLoggedIn) {
                if (!isLoggedIn) {
                    userRole = null
                    isResolvingRole = false
                    authScreen = AuthScreen.Login.name
                    return@LaunchedEffect
                }

                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid == null) {
                    isLoggedIn = false
                    userRole = null
                    isResolvingRole = false
                    return@LaunchedEffect
                }

                isResolvingRole = true
                userRole = try {
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .get()
                        .await()
                        .getString("role")
                        ?.lowercase() ?: "user"
                } catch (_: Exception) {
                    "user"
                }
                isResolvingRole = false
            }

            SkyHealthTheme(
                dynamicColor = dynamicColorEnabled,
                contrastLevel = if (highContrastEnabled) ContrastLevel.High else ContrastLevel.Default,
            ) {
                if (isLoggedIn) {
                    if (isResolvingRole || userRole == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        AdminNavigation(
                            userRole = userRole.orEmpty(),
                            profileContent = {
                                com.ginof2006.skyhealth.ui.screens.admin.AdminProfileScreen(
                                    onSignOut = {
                                        FirebaseAuth.getInstance().signOut()
                                        userRole = null
                                        isResolvingRole = false
                                        authScreen = AuthScreen.Login.name
                                        isLoggedIn = false
                                    },
                                )
                            },
                        )
                    }
                } else {
                    when (AuthScreen.valueOf(authScreen)) {
                        AuthScreen.Login -> {
                            val loginViewModel: LoginViewModel = viewModel()
                            LoginScreen(
                                viewModel = loginViewModel,
                                onLoginSuccess = { role ->
                                    userRole = role.lowercase()
                                    isLoggedIn = true
                                    isResolvingRole = false
                                },
                                onNavigateToRegister = {
                                    authScreen = AuthScreen.Register.name
                                },
                            )
                        }

                        AuthScreen.Register -> {
                            val registerViewModel: RegisterViewModel = viewModel()
                            RegisterScreen(
                                viewModel = registerViewModel,
                                onRegisterSuccess = { role ->
                                    userRole = role.lowercase()
                                    isLoggedIn = true
                                    isResolvingRole = false
                                },
                                onNavigateToLogin = {
                                    authScreen = AuthScreen.Login.name
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}



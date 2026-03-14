package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.AppNotification
import com.ginof2006.skyhealth.data.repository.NotificationRepository
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val notifications: List<AppNotification> = emptyList(),
    val errorMessage: String? = null,
)

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository = NotificationRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(NotificationsUiState())
        private set

    fun loadNotifications(userId: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                uiState = uiState.copy(
                    isLoading = false,
                    notifications = notificationRepository.getNotificationsForUser(userId),
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    notifications = emptyList(),
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar las notificaciones",
                )
            }
        }
    }

    fun markAsRead(notificationId: String, userId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(notificationId)
                loadNotifications(userId)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    errorMessage = e.localizedMessage ?: "No se pudo marcar la notificacion",
                )
            }
        }
    }

    fun onErrorShown() {
        uiState = uiState.copy(errorMessage = null)
    }
}

@Composable
fun NotificationsScreen(
    userId: String,
    modifier: Modifier = Modifier,
    titleText: String,
    emptyMessage: String,
    viewModel: NotificationsViewModel = viewModel(),
) {
    val state = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userId) {
        viewModel.loadNotifications(userId)
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.notifications.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = titleText, style = MaterialTheme.typography.titleLarge)
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(text = titleText, style = MaterialTheme.typography.titleLarge)
                }

                items(state.notifications, key = { it.id }) { notification ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = notification.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (notification.read) FontWeight.Medium else FontWeight.Bold,
                            )
                            Text(
                                text = notification.message,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (notification.createdAt.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.notifications_created_at_format, notification.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!notification.read) {
                                OutlinedButton(
                                    onClick = { viewModel.markAsRead(notification.id, userId) },
                                ) {
                                    Text(stringResource(R.string.notifications_mark_read))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

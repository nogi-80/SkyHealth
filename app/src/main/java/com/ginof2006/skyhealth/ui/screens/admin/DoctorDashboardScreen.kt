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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.Appointment
import com.ginof2006.skyhealth.data.model.ReprogrammingStatus
import com.ginof2006.skyhealth.data.model.AppointmentStatus
import com.ginof2006.skyhealth.data.repository.AppointmentRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

data class DoctorDashboardUiState(
    val isLoading: Boolean = true,
    val appointments: List<Appointment> = emptyList(),
    val infoMessage: String? = null,
    val errorMessage: String? = null,
)

class DoctorDashboardViewModel(
    private val appointmentRepository: AppointmentRepository = AppointmentRepository(),
) : ViewModel() {
    var uiState by mutableStateOf(DoctorDashboardUiState())
        private set

    fun loadAppointments(doctorEmail: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            try {
                uiState = uiState.copy(
                    isLoading = false,
                    appointments = appointmentRepository.getAppointmentsForDoctor(doctorEmail),
                )
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    appointments = emptyList(),
                    errorMessage = e.localizedMessage ?: "No se pudo cargar la agenda del doctor",
                )
            }
        }
    }

    fun cancelAppointment(appointmentId: String, doctorEmail: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                appointmentRepository.cancelAppointment(appointmentId)
                uiState = uiState.copy(infoMessage = "Cita cancelada correctamente")
                loadAppointments(doctorEmail)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo cancelar la cita",
                )
            }
        }
    }

    fun requestReprogramming(
        appointmentId: String,
        doctorEmail: String,
        note: String,
    ) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                appointmentRepository.requestReprogramming(
                    appointmentId = appointmentId,
                    requestedBy = doctorEmail,
                    note = note,
                )
                uiState = uiState.copy(infoMessage = "Solicitud de reprogramacion enviada")
                loadAppointments(doctorEmail)
            } catch (e: Exception) {
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "No se pudo solicitar la reprogramacion",
                )
            }
        }
    }

    fun onMessageShown() {
        uiState = uiState.copy(infoMessage = null, errorMessage = null)
    }
}

@Composable
fun DoctorDashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DoctorDashboardViewModel = viewModel(),
) {
    val state = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val doctorEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty().lowercase()
    var selectedAppointmentForReprogramming by remember { mutableStateOf<Appointment?>(null) }
    var reprogrammingNote by rememberSaveable { mutableStateOf("") }
    val unknownRequester = stringResource(R.string.reprogramming_requested_unknown)

    LaunchedEffect(doctorEmail) {
        viewModel.loadAppointments(doctorEmail)
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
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

            doctorEmail.isBlank() -> EmptyDoctorState(
                modifier = Modifier.padding(innerPadding),
                title = stringResource(R.string.doctor_home_title),
                message = stringResource(R.string.doctor_home_missing_email),
            )

            state.appointments.isEmpty() -> EmptyDoctorState(
                modifier = Modifier.padding(innerPadding),
                title = stringResource(R.string.doctor_home_title),
                message = stringResource(R.string.doctor_home_empty),
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.doctor_home_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                items(state.appointments, key = { it.id }) { appointment ->
                    DoctorAppointmentCard(
                        appointment = appointment,
                        onCancel = {
                            viewModel.cancelAppointment(appointment.id, doctorEmail)
                        },
                        onRequestReprogramming = {
                            selectedAppointmentForReprogramming = appointment
                            reprogrammingNote = ""
                        },
                    )
                }
            }
        }
    }

    if (selectedAppointmentForReprogramming != null) {
        AlertDialog(
            onDismissRequest = { selectedAppointmentForReprogramming = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.requestReprogramming(
                            appointmentId = selectedAppointmentForReprogramming!!.id,
                            doctorEmail = doctorEmail,
                            note = reprogrammingNote,
                        )
                        selectedAppointmentForReprogramming = null
                    },
                ) {
                    Text(stringResource(R.string.reprogramming_send_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAppointmentForReprogramming = null }) {
                    Text(stringResource(R.string.admin_delete_cancel))
                }
            },
            title = { Text(stringResource(R.string.reprogramming_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = reprogrammingNote,
                    onValueChange = { reprogrammingNote = it },
                    label = { Text(stringResource(R.string.reprogramming_note_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
            },
        )
    }
}

@Composable
private fun EmptyDoctorState(
    modifier: Modifier = Modifier,
    title: String,
    message: String,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun DoctorAppointmentCard(
    appointment: Appointment,
    onCancel: () -> Unit,
    onRequestReprogramming: () -> Unit,
) {
    val unknownRequester = stringResource(R.string.reprogramming_requested_unknown)
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = appointment.specialtyName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.admin_tickets_customer_format, appointment.patientLabel),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = appointment.slotName,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.admin_tickets_created_at_format, appointment.createdAtLabel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = when (appointment.status) {
                    AppointmentStatus.Pending -> stringResource(R.string.status_pending)
                    AppointmentStatus.Confirmed -> stringResource(R.string.status_paid)
                    AppointmentStatus.Cancelled -> stringResource(R.string.status_cancelled)
                },
                style = MaterialTheme.typography.labelLarge,
            )
            if (appointment.reprogrammingStatus == ReprogrammingStatus.Requested) {
                Text(
                    text = stringResource(
                        R.string.reprogramming_requested_label,
                        appointment.reprogramRequestedBy.ifBlank { unknownRequester },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (appointment.reprogramRequestNote.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.reprogramming_note_format, appointment.reprogramRequestNote),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (appointment.status != AppointmentStatus.Cancelled) {
                if (appointment.reprogrammingStatus != ReprogrammingStatus.Requested) {
                    OutlinedButton(onClick = onRequestReprogramming) {
                        Text(stringResource(R.string.reprogramming_request_button))
                    }
                }
                OutlinedButton(onClick = onCancel) {
                    Text(stringResource(R.string.doctor_cancel_button))
                }
            }
        }
    }
}

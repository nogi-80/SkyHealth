package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.Appointment
import com.ginof2006.skyhealth.data.model.AppointmentStatus
import com.ginof2006.skyhealth.data.model.ReprogrammingStatus

private enum class AppointmentsContentState {
    Loading,
    Empty,
    Content,
}

@Composable
fun AdminAppointmentsScreen(
    modifier: Modifier = Modifier,
    viewModel: AdminAppointmentsViewModel = viewModel(),
    titleText: String,
    emptyMessage: String,
) {
    val state = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var appointmentToResolve by remember { mutableStateOf<Appointment?>(null) }
    val unknownRequester = stringResource(R.string.reprogramming_requested_unknown)
    val contentState = when {
        state.isLoading -> AppointmentsContentState.Loading
        state.appointments.isEmpty() -> AppointmentsContentState.Empty
        else -> AppointmentsContentState.Content
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onInfoMessageShown()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )

            AnimatedContent(
                targetState = contentState,
                modifier = Modifier.fillMaxSize(),
            ) { target ->
                when (target) {
                    AppointmentsContentState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    AppointmentsContentState.Empty -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(emptyMessage, style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    AppointmentsContentState.Content -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.appointments, key = { it.id }) { appointment ->
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = appointment.specialtyName,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = stringResource(R.string.admin_tickets_order_format, appointment.id),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            text = stringResource(
                                                R.string.admin_tickets_summary_format,
                                                appointment.quantity,
                                                appointment.currency,
                                                appointment.total,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (appointment.createdAtLabel.isNotBlank()) {
                                            Text(
                                                text = stringResource(
                                                    R.string.admin_tickets_created_at_format,
                                                    appointment.createdAtLabel,
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            color = statusContainer(appointment.status),
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.height(28.dp),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                            ) {
                                                Text(
                                                    text = statusLabel(appointment.status),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statusContent(appointment.status),
                                                )
                                            }
                                        }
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
                                                    text = stringResource(
                                                        R.string.reprogramming_note_format,
                                                        appointment.reprogramRequestNote,
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (appointment.reprogramRequestedAt.isNotBlank()) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.reprogramming_requested_at_format,
                                                        appointment.reprogramRequestedAt,
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    appointmentToResolve = appointment
                                                    viewModel.loadSlotsForAppointment(
                                                        specialtyId = appointment.specialtyId,
                                                        currentSlotId = appointment.slotId,
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(stringResource(R.string.reprogramming_resolve_button))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (appointmentToResolve != null) {
        AlertDialog(
            onDismissRequest = {
                appointmentToResolve = null
                viewModel.clearResolutionContext()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resolveReprogramming(appointmentToResolve!!.id)
                        appointmentToResolve = null
                    },
                ) {
                    Text(stringResource(R.string.reprogramming_resolve_button))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        appointmentToResolve = null
                        viewModel.clearResolutionContext()
                    },
                ) {
                    Text(stringResource(R.string.admin_delete_cancel))
                }
            },
            title = { Text(stringResource(R.string.reprogramming_resolve_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.availableSlots.isEmpty()) {
                        Text(
                            text = stringResource(R.string.reprogramming_slots_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        state.availableSlots.forEach { slot ->
                            OutlinedButton(
                                onClick = { viewModel.selectResolutionSlot(slot.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val isSelected = state.selectedResolutionSlotId == slot.id
                                val prefix = if (isSelected) "• " else ""
                                Text(
                                    text = prefix + stringResource(
                                        R.string.reprogramming_slot_option_format,
                                        slot.name,
                                        slot.available,
                                    )
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun statusContainer(status: AppointmentStatus) = when (status) {
    AppointmentStatus.Pending -> MaterialTheme.colorScheme.surfaceVariant
    AppointmentStatus.Confirmed -> MaterialTheme.colorScheme.primaryContainer
    AppointmentStatus.Cancelled -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun statusContent(status: AppointmentStatus) = when (status) {
    AppointmentStatus.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
    AppointmentStatus.Confirmed -> MaterialTheme.colorScheme.onPrimaryContainer
    AppointmentStatus.Cancelled -> MaterialTheme.colorScheme.onErrorContainer
}

@Composable
private fun statusLabel(status: AppointmentStatus): String = when (status) {
    AppointmentStatus.Pending -> stringResource(R.string.status_pending)
    AppointmentStatus.Confirmed -> stringResource(R.string.status_paid)
    AppointmentStatus.Cancelled -> stringResource(R.string.status_cancelled)
}



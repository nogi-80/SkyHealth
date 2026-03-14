package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.Specialty

@Composable
fun AppointmentBookingSection(
    specialty: Specialty,
    userId: String,
    customerLabel: String,
    modifier: Modifier = Modifier,
    viewModel: AppointmentBookingViewModel = viewModel(),
    snackbarHostState: SnackbarHostState? = null,
) {
    val state = viewModel.uiState

    LaunchedEffect(specialty.id) {
        viewModel.loadSlots(specialty.id)
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState?.showSnackbar(it)
            viewModel.onInfoMessageShown()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState?.showSnackbar(it)
            viewModel.onErrorMessageShown()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.purchase_title),
            style = MaterialTheme.typography.titleMedium,
        )

        if (state.slots.isEmpty() && !state.isLoading) {
            Text(
                text = stringResource(R.string.purchase_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.slots.forEach { slot ->
                val selected = state.selectedSlotId == slot.id
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectSlot(slot.id) },
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = slot.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = stringResource(
                                R.string.ticket_types_price_format,
                                slot.currency,
                                slot.price,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                R.string.purchase_available_format,
                                slot.available,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = state.quantity,
            onValueChange = viewModel::onQuantityChange,
            label = { Text(stringResource(R.string.purchase_quantity_label)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = {
                    viewModel.bookAppointment(
                        specialty = specialty,
                        userId = userId,
                        customerLabel = customerLabel,
                    )
                },
                enabled = !state.isLoading && state.slots.isNotEmpty(),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.purchase_button))
                }
            }
        }
    }
}



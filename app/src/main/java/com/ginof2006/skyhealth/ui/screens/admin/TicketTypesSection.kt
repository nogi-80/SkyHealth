package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

@Composable
fun AppointmentSlotsSection(
    specialtyId: String,
    modifier: Modifier = Modifier,
    viewModel: AppointmentSlotsViewModel = viewModel(),
    snackbarHostState: SnackbarHostState? = null,
) {
    val state = viewModel.uiState

    LaunchedEffect(specialtyId) {
        if (specialtyId.isNotBlank()) {
            viewModel.loadSlots(specialtyId)
        }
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
            text = stringResource(R.string.ticket_types_title),
            style = MaterialTheme.typography.titleMedium,
        )

        Text(
            text = stringResource(R.string.ticket_types_helper_auto_schedule),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = state.price,
                onValueChange = viewModel::onPriceChange,
                label = { Text(stringResource(R.string.ticket_types_field_price)) },
                modifier = Modifier.weight(1f),
                enabled = !state.isLoading,
            )
            OutlinedTextField(
                value = state.currency,
                onValueChange = viewModel::onCurrencyChange,
                label = { Text(stringResource(R.string.ticket_types_field_currency)) },
                modifier = Modifier.weight(1f),
                enabled = !state.isLoading,
            )
        }

        Button(
            onClick = { viewModel.createSlot(specialtyId) },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.height(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(stringResource(R.string.ticket_types_button))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (state.slots.isEmpty() && !state.isLoading) {
            Text(
                text = stringResource(R.string.ticket_types_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.slots.forEach { slot ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(slot.name, style = MaterialTheme.typography.titleSmall)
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
                                    R.string.ticket_types_capacity_format,
                                    slot.capacity,
                                    slot.reserved,
                                    slot.available,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

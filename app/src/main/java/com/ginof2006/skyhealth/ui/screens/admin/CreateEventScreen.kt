package com.ginof2006.skyhealth.ui.screens.admin

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import java.util.Calendar

private val predefinedSpecialties = listOf(
    "Medicina General",
    "Pediatria",
    "Cardiologia",
    "Dermatologia",
    "Ginecologia",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSpecialtyScreen(
    modifier: Modifier = Modifier,
    viewModel: CreateSpecialtyViewModel = viewModel(),
    onSpecialtyCreated: () -> Unit = {},
) {
    val state = viewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var specialtyExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }

    fun syncAvailableFrom() {
        viewModel.onAvailableFromChange(
            if (selectedDate.isNotBlank() && selectedTime.isNotBlank()) {
                "$selectedDate $selectedTime"
            } else {
                ""
            }
        )
    }

    LaunchedEffect(state.availableFrom) {
        if (state.availableFrom.isBlank()) {
            selectedDate = ""
            selectedTime = ""
        }
    }

    LaunchedEffect(state.isCreated) {
        if (state.isCreated) {
            onSpecialtyCreated()
            viewModel.onCreatedHandled()
        }
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onInfoShown()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorShown()
        }
    }

    val calendar = remember { Calendar.getInstance() }

    val openDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                selectedDate = "%02d/%02d/%04d".format(dayOfMonth, month + 1, year)
                syncAvailableFrom()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    val openTimePicker = {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val amPm = if (hourOfDay >= 12) "PM" else "AM"
                val displayHour = when (val rawHour = hourOfDay % 12) {
                    0 -> 12
                    else -> rawHour
                }
                selectedTime = "%02d:%02d %s".format(displayHour, minute, amPm)
                syncAvailableFrom()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false,
        ).show()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.create_event_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            ExposedDropdownMenuBox(
                expanded = specialtyExpanded,
                onExpandedChange = { specialtyExpanded = !specialtyExpanded },
            ) {
                OutlinedTextField(
                    value = state.specialtyName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.create_event_field_title)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specialtyExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    enabled = !state.isLoading,
                )
                ExposedDropdownMenu(
                    expanded = specialtyExpanded,
                    onDismissRequest = { specialtyExpanded = false },
                ) {
                    predefinedSpecialties.forEach { specialty ->
                        DropdownMenuItem(
                            text = { Text(specialty) },
                            onClick = {
                                viewModel.onSpecialtyNameChange(specialty)
                                specialtyExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.availableFrom,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.create_event_field_start_at)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = openDatePicker,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                ) {
                    Text(stringResource(R.string.create_event_pick_date))
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = openTimePicker,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                ) {
                    Text(stringResource(R.string.create_event_pick_time))
                }
            }

            OutlinedTextField(
                value = state.doctorName,
                onValueChange = viewModel::onDoctorNameChange,
                label = { Text(stringResource(R.string.create_event_field_venue_name)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            )
            OutlinedTextField(
                value = state.doctorEmail,
                onValueChange = viewModel::onDoctorEmailChange,
                label = { Text(stringResource(R.string.create_event_field_doctor_email)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            )
            OutlinedTextField(
                value = state.clinicAddress,
                onValueChange = viewModel::onClinicAddressChange,
                label = { Text(stringResource(R.string.create_event_field_venue_address)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
            )
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text(stringResource(R.string.create_event_field_description)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                enabled = !state.isLoading,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = viewModel::createSpecialty,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !state.isLoading,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.create_event_button))
                }
            }
        }
    }
}


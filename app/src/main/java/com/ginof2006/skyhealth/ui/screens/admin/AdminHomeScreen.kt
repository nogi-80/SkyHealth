package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.Specialty
import com.ginof2006.skyhealth.data.model.SpecialtyStatus
import com.google.firebase.auth.FirebaseAuth

private enum class ContentState {
    Loading,
    Empty,
    Content,
}

@Composable
fun AdminHomeScreen(
    modifier: Modifier = Modifier,
    viewModel: AdminHomeViewModel = viewModel(),
    canCreateSpecialties: Boolean = true,
    titleText: String,
    emptyMessage: String,
) {
    val state = viewModel.uiState
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSpecialty by remember { mutableStateOf<Specialty?>(null) }
    var deletingSpecialty by remember { mutableStateOf<Specialty?>(null) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val snackbarHostState = remember { SnackbarHostState() }
    val filteredSpecialties = remember(state.specialties, state.searchQuery) {
        val query = state.searchQuery.trim().lowercase()
        if (query.isBlank()) {
            state.specialties
        } else {
            state.specialties.filter { specialty ->
                specialty.name.lowercase().contains(query) ||
                    specialty.doctorName.lowercase().contains(query) ||
                    specialty.description.lowercase().contains(query)
            }
        }
    }
    val contentState = when {
        state.isLoading -> ContentState.Loading
        filteredSpecialties.isEmpty() -> ContentState.Empty
        else -> ContentState.Content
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

    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.material3.Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
            if (canCreateSpecialties) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    label = { Text(stringResource(R.string.admin_search_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                )
                if (canCreateSpecialties) {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            AnimatedContent(targetState = contentState, modifier = Modifier.fillMaxSize()) { target ->
                when (target) {
                    ContentState.Loading -> LoadingState()
                    ContentState.Empty -> EmptyState(message = emptyMessage)
                    ContentState.Content -> {
                        val useListDetail = screenWidthDp >= 840
                        if (useListDetail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .width(360.dp)
                                        .fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(filteredSpecialties, key = { it.id }) { specialty ->
                                        SpecialtyCard(
                                            specialty = specialty,
                                            selected = state.selectedSpecialtyId == specialty.id,
                                            onClick = { viewModel.selectSpecialty(specialty.id) },
                                        )
                                    }
                                }
                                SpecialtyDetailPane(
                                    specialty = filteredSpecialties.firstOrNull { it.id == state.selectedSpecialtyId },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    snackbarHostState = snackbarHostState,
                                    showBookingSection = !canCreateSpecialties,
                                    canManageSpecialties = canCreateSpecialties,
                                    showSlotsManagement = canCreateSpecialties,
                                    onEditSpecialty = { editingSpecialty = it },
                                    onDeleteSpecialty = { deletingSpecialty = it },
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(filteredSpecialties, key = { it.id }) { specialty ->
                                    SpecialtyCard(
                                        specialty = specialty,
                                        selected = false,
                                        onClick = { viewModel.selectSpecialty(specialty.id) },
                                    )
                                }
                                item {
                                    val selectedSpecialty = filteredSpecialties.firstOrNull { it.id == state.selectedSpecialtyId }
                                    if (selectedSpecialty != null) {
                                        SpecialtyDetailPane(
                                            specialty = selectedSpecialty,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp)
                                            .navigationBarsPadding(),
                                            snackbarHostState = snackbarHostState,
                                            showBookingSection = !canCreateSpecialties,
                                            canManageSpecialties = canCreateSpecialties,
                                            showSlotsManagement = canCreateSpecialties,
                                            onEditSpecialty = { editingSpecialty = it },
                                            onDeleteSpecialty = { deletingSpecialty = it },
                                        )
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

    if (showCreateDialog && canCreateSpecialties) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cerrar")
                }
            },
            text = {
                CreateSpecialtyScreen(
                    onSpecialtyCreated = {
                        showCreateDialog = false
                        viewModel.loadSpecialties()
                    },
                )
            },
        )
    }

    if (editingSpecialty != null && canCreateSpecialties) {
        EditSpecialtyDialog(
            specialty = editingSpecialty!!,
            onDismiss = { editingSpecialty = null },
            onSave = { specialtyId, name, description, availableFrom, doctorName, doctorEmail, clinicAddress ->
                viewModel.updateSpecialty(
                    specialtyId = specialtyId,
                    name = name,
                    description = description,
                    availableFrom = availableFrom,
                    doctorName = doctorName,
                    doctorEmail = doctorEmail,
                    clinicAddress = clinicAddress,
                )
                editingSpecialty = null
            },
        )
    }

    if (deletingSpecialty != null && canCreateSpecialties) {
        AlertDialog(
            onDismissRequest = { deletingSpecialty = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSpecialty(deletingSpecialty!!.id)
                        deletingSpecialty = null
                    },
                ) {
                    Text(stringResource(R.string.admin_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpecialty = null }) {
                    Text(stringResource(R.string.admin_delete_cancel))
                }
            },
            title = { Text(stringResource(R.string.admin_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.admin_delete_message,
                        deletingSpecialty!!.name,
                    )
                )
            },
        )
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SpecialtyCard(
    specialty: Specialty,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = specialty.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusBadge(status = specialty.status)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${specialty.availableFrom} - ${specialty.clinicAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = specialty.doctorName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusBadge(status: SpecialtyStatus) {
    val label = when (status) {
        SpecialtyStatus.Draft -> stringResource(R.string.status_draft)
        SpecialtyStatus.Available -> stringResource(R.string.status_published)
        SpecialtyStatus.Unavailable -> stringResource(R.string.status_sold_out)
    }
    val containerColor = when (status) {
        SpecialtyStatus.Draft -> MaterialTheme.colorScheme.surfaceVariant
        SpecialtyStatus.Available -> MaterialTheme.colorScheme.primaryContainer
        SpecialtyStatus.Unavailable -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (status) {
        SpecialtyStatus.Draft -> MaterialTheme.colorScheme.onSurfaceVariant
        SpecialtyStatus.Available -> MaterialTheme.colorScheme.onPrimaryContainer
        SpecialtyStatus.Unavailable -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(color = containerColor, shape = MaterialTheme.shapes.small) {
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SpecialtyDetailPane(
    specialty: Specialty?,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    showBookingSection: Boolean = false,
    canManageSpecialties: Boolean = false,
    showSlotsManagement: Boolean = false,
    onEditSpecialty: (Specialty) -> Unit = {},
    onDeleteSpecialty: (Specialty) -> Unit = {},
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    OutlinedCard(modifier = modifier) {
        Crossfade(targetState = specialty, label = "SpecialtyDetailCrossfade") { selectedSpecialty ->
            if (selectedSpecialty == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.admin_home_select_event))
                }
            } else {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(selectedSpecialty.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    StatusBadge(status = selectedSpecialty.status)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "${selectedSpecialty.availableFrom} - ${selectedSpecialty.clinicAddress}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(selectedSpecialty.doctorName, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(20.dp))
                    if (canManageSpecialties) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { onEditSpecialty(selectedSpecialty) }) {
                                Text(stringResource(R.string.admin_edit_button))
                            }
                            OutlinedButton(onClick = { onDeleteSpecialty(selectedSpecialty) }) {
                                Text(stringResource(R.string.admin_delete_button))
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                    if (showSlotsManagement) {
                        AppointmentSlotsSection(
                            specialtyId = selectedSpecialty.id,
                            snackbarHostState = snackbarHostState,
                        )
                    }
                    if (showBookingSection && currentUser != null) {
                        Spacer(modifier = Modifier.height(20.dp))
                        AppointmentBookingSection(
                            specialty = selectedSpecialty,
                            userId = currentUser.uid,
                            customerLabel = currentUser.email ?: currentUser.uid,
                            snackbarHostState = snackbarHostState,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSpecialtyDialog(
    specialty: Specialty,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit,
) {
    var name by remember(specialty.id) { mutableStateOf(specialty.name) }
    var availableFrom by remember(specialty.id) { mutableStateOf(specialty.availableFrom) }
    var doctorName by remember(specialty.id) { mutableStateOf(specialty.doctorName) }
    var doctorEmail by remember(specialty.id) { mutableStateOf(specialty.doctorEmail) }
    var clinicAddress by remember(specialty.id) { mutableStateOf(specialty.clinicAddress) }
    var description by remember(specialty.id) { mutableStateOf(specialty.description) }
    var localError by remember(specialty.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val normalizedDoctorEmail = doctorEmail.trim()
                    if (
                        name.isBlank() ||
                        availableFrom.isBlank() ||
                        doctorName.isBlank() ||
                        normalizedDoctorEmail.isBlank() ||
                        clinicAddress.isBlank() ||
                        description.isBlank()
                    ) {
                        localError = "Completa todos los campos para editar la especialidad"
                        return@TextButton
                    }
                    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedDoctorEmail).matches()) {
                        localError = "Ingresa un correo valido para el doctor"
                        return@TextButton
                    }
                    onSave(
                        specialty.id,
                        name,
                        description,
                        availableFrom,
                        doctorName,
                        normalizedDoctorEmail,
                        clinicAddress,
                    )
                },
            ) {
                Text(stringResource(R.string.admin_save_changes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.admin_delete_cancel))
            }
        },
        title = { Text(stringResource(R.string.admin_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.create_event_field_title)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = availableFrom,
                    onValueChange = { availableFrom = it },
                    label = { Text(stringResource(R.string.create_event_field_start_at)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text(stringResource(R.string.create_event_field_venue_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = doctorEmail,
                    onValueChange = {
                        doctorEmail = it
                        localError = null
                    },
                    label = { Text(stringResource(R.string.create_event_field_doctor_email)) },
                    modifier = Modifier.fillMaxWidth(),
                    isError = doctorEmail.isNotBlank() &&
                        !android.util.Patterns.EMAIL_ADDRESS.matcher(doctorEmail.trim()).matches(),
                )
                OutlinedTextField(
                    value = clinicAddress,
                    onValueChange = { clinicAddress = it },
                    label = { Text(stringResource(R.string.create_event_field_venue_address)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.create_event_field_description)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
    )
}



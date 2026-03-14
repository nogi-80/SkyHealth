package com.ginof2006.skyhealth.ui.screens.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.model.MedicalPassStatus
import com.ginof2006.skyhealth.data.model.ReprogrammingStatus
import com.google.firebase.auth.FirebaseAuth

private enum class UserMedicalPassesContentState {
    Loading,
    Empty,
    Content,
}

@Composable
fun UserMedicalPassesScreen(
    userId: String,
    modifier: Modifier = Modifier,
    viewModel: UserMedicalPassesViewModel = viewModel(),
    walletViewModel: UserMedicalPassesWalletViewModel = viewModel(),
) {
    val state = viewModel.uiState
    val walletState = walletViewModel.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var selectedPassForReprogramming by remember { mutableStateOf<com.ginof2006.skyhealth.data.model.MedicalPass?>(null) }
    var reprogrammingNote by rememberSaveable { mutableStateOf("") }
    val unknownRequester = stringResource(R.string.reprogramming_requested_unknown)

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) {
            viewModel.loadMedicalPasses(userId)
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorMessageShown()
        }
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onInfoMessageShown()
        }
    }

    LaunchedEffect(walletState.walletUrl) {
        walletState.walletUrl?.let { saveUrl ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(saveUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            walletViewModel.onMessageShown()
        }
    }

    LaunchedEffect(walletState.errorMessage) {
        walletState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            walletViewModel.onMessageShown()
        }
    }

    val contentState = when {
        state.isLoading -> UserMedicalPassesContentState.Loading
        state.medicalPasses.isEmpty() -> UserMedicalPassesContentState.Empty
        else -> UserMedicalPassesContentState.Content
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        AnimatedContent(
            targetState = contentState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { target ->
            when (target) {
                UserMedicalPassesContentState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                UserMedicalPassesContentState.Empty -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.user_tickets_empty),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                UserMedicalPassesContentState.Content -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.medicalPasses, key = { it.id }) { medicalPass ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(medicalPass.specialtyName, style = MaterialTheme.typography.titleMedium)
                                Text(medicalPass.slotName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    stringResource(R.string.user_tickets_code_format, medicalPass.code),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    stringResource(R.string.user_tickets_created_at_format, medicalPass.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val statusText = when (medicalPass.status) {
                                    MedicalPassStatus.Issued -> stringResource(R.string.user_tickets_status_issued)
                                    MedicalPassStatus.CheckedIn -> stringResource(R.string.user_tickets_status_used)
                                    MedicalPassStatus.Cancelled -> stringResource(R.string.user_tickets_status_refunded)
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (medicalPass.reprogrammingStatus == ReprogrammingStatus.Requested) {
                                    Text(
                                        text = stringResource(
                                            R.string.reprogramming_requested_label,
                                            medicalPass.reprogramRequestedBy.ifBlank { unknownRequester },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (medicalPass.reprogramRequestNote.isNotBlank()) {
                                        Text(
                                            text = stringResource(
                                                R.string.reprogramming_note_format,
                                                medicalPass.reprogramRequestNote,
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (medicalPass.checkedInAt.isNotBlank()) {
                                    Text(
                                        text = stringResource(R.string.user_tickets_used_at_format, medicalPass.checkedInAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (medicalPass.status != MedicalPassStatus.Cancelled &&
                                    medicalPass.reprogrammingStatus != ReprogrammingStatus.Requested
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedPassForReprogramming = medicalPass
                                            reprogrammingNote = ""
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(R.string.reprogramming_request_button))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { walletViewModel.requestWalletUrl(medicalPass.id) },
                                    enabled = walletState.loadingTicketId != medicalPass.id,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (walletState.loadingTicketId == medicalPass.id) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Text(stringResource(R.string.user_tickets_wallet_button))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedPassForReprogramming != null) {
        AlertDialog(
            onDismissRequest = { selectedPassForReprogramming = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val requester = FirebaseAuth.getInstance().currentUser?.email ?: userId
                        viewModel.requestReprogramming(
                            medicalPass = selectedPassForReprogramming!!,
                            requesterLabel = requester,
                            note = reprogrammingNote,
                        )
                        selectedPassForReprogramming = null
                    },
                ) {
                    Text(stringResource(R.string.reprogramming_send_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPassForReprogramming = null }) {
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



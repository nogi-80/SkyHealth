package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ginof2006.skyhealth.R
import com.ginof2006.skyhealth.data.preferences.ThemePreferences
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AdminProfileScreen(
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit = {},
) {
    val context = LocalContext.current
    val preferences = remember { ThemePreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()

    val dynamicColorEnabled by preferences.dynamicColorEnabled.collectAsState(initial = false)
    val highContrastEnabled by preferences.highContrastEnabled.collectAsState(initial = false)

    val user = FirebaseAuth.getInstance().currentUser
    val roleNoneText = stringResource(R.string.admin_profile_role_none)
    val roleCheckingText = stringResource(R.string.admin_profile_role_checking)
    val roleGuestText = stringResource(R.string.admin_profile_role_guest)
    val roleNoSessionText = stringResource(R.string.admin_profile_role_no_session)
    val roleFromFirestoreText = stringResource(R.string.admin_profile_role_from_firestore)
    val roleUnavailableText = stringResource(R.string.admin_profile_role_unavailable)
    val roleReadErrorText = stringResource(R.string.admin_profile_role_read_error)

    var role by remember { mutableStateOf(roleNoneText) }
    var roleSubtitle by remember { mutableStateOf(roleCheckingText) }

    LaunchedEffect(user?.uid) {
        if (user == null) {
            role = roleGuestText
            roleSubtitle = roleNoSessionText
            return@LaunchedEffect
        }
        try {
            val roleValue = FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.uid)
                .get()
                .await()
                .getString("role")

            role = roleValue ?: roleNoneText
            roleSubtitle = roleFromFirestoreText
        } catch (e: Exception) {
            role = roleUnavailableText
            roleSubtitle = e.localizedMessage ?: roleReadErrorText
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.admin_profile_title), style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.admin_profile_user_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(user?.email ?: stringResource(R.string.admin_profile_no_email), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.admin_profile_uid_format, user?.uid ?: "N/A"),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    stringResource(R.string.admin_profile_role_format, role),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    roleSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.admin_profile_theme_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.admin_profile_dynamic_color_title), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.admin_profile_dynamic_color_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = dynamicColorEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { preferences.setDynamicColorEnabled(enabled) }
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.admin_profile_high_contrast_title), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.admin_profile_high_contrast_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = highContrastEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { preferences.setHighContrastEnabled(enabled) }
                        },
                    )
                }
            }
        }

        Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.admin_profile_sign_out))
        }
    }
}



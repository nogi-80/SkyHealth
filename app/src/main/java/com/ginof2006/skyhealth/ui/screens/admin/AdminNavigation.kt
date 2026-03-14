package com.ginof2006.skyhealth.ui.screens.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ginof2006.skyhealth.R
import com.google.firebase.auth.FirebaseAuth

private enum class RoleKind {
    Admin,
    Doctor,
    Patient,
}

private enum class RoleDestinationType {
    Home,
    Work,
    Notifications,
    Profile,
}

private data class RoleDestination(
    val type: RoleDestinationType,
    val labelRes: Int,
    val icon: String,
)

private fun resolveRoleKind(userRole: String): RoleKind {
    return when (userRole.trim().lowercase()) {
        "admin", "administrador" -> RoleKind.Admin
        "doctor", "medico", "médico" -> RoleKind.Doctor
        else -> RoleKind.Patient
    }
}

private fun destinationsFor(roleKind: RoleKind): List<RoleDestination> {
    return when (roleKind) {
        RoleKind.Admin -> listOf(
            RoleDestination(RoleDestinationType.Home, R.string.admin_nav_specialties, "E"),
            RoleDestination(RoleDestinationType.Work, R.string.admin_nav_appointments, "C"),
            RoleDestination(RoleDestinationType.Notifications, R.string.common_nav_notifications, "N"),
            RoleDestination(RoleDestinationType.Profile, R.string.common_nav_profile, "P"),
        )

        RoleKind.Doctor -> listOf(
            RoleDestination(RoleDestinationType.Home, R.string.doctor_nav_agenda, "A"),
            RoleDestination(RoleDestinationType.Work, R.string.doctor_nav_checkin, "V"),
            RoleDestination(RoleDestinationType.Notifications, R.string.common_nav_notifications, "N"),
            RoleDestination(RoleDestinationType.Profile, R.string.common_nav_profile, "P"),
        )

        RoleKind.Patient -> listOf(
            RoleDestination(RoleDestinationType.Home, R.string.patient_nav_specialties, "E"),
            RoleDestination(RoleDestinationType.Work, R.string.patient_nav_my_appointments, "M"),
            RoleDestination(RoleDestinationType.Notifications, R.string.common_nav_notifications, "N"),
            RoleDestination(RoleDestinationType.Profile, R.string.common_nav_profile, "P"),
        )
    }
}

@Composable
fun AdminNavigation(
    modifier: Modifier = Modifier,
    userRole: String = "user",
    profileContent: @Composable () -> Unit = { AdminProfileScreen() },
) {
    val roleKind = resolveRoleKind(userRole)
    val destinations = destinationsFor(roleKind)
    var selectedDestinationTypeName by rememberSaveable(roleKind) {
        mutableStateOf(destinations.first().type.name)
    }
    val selectedDestinationType = RoleDestinationType.entries.firstOrNull {
        it.name == selectedDestinationTypeName
    } ?: destinations.first().type

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = selectedDestinationType == destination.type,
                        onClick = { selectedDestinationTypeName = destination.type.name },
                        icon = { Text(destination.icon) },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (roleKind) {
                RoleKind.Admin -> AdminDestinationContent(
                    selectedDestination = selectedDestinationType,
                    profileContent = profileContent,
                )

                RoleKind.Doctor -> DoctorDestinationContent(
                    selectedDestination = selectedDestinationType,
                    profileContent = profileContent,
                )

                RoleKind.Patient -> PatientDestinationContent(
                    selectedDestination = selectedDestinationType,
                    profileContent = profileContent,
                )
            }
        }
    }
}

@Composable
private fun AdminDestinationContent(
    selectedDestination: RoleDestinationType,
    profileContent: @Composable () -> Unit,
) {
    when (selectedDestination) {
        RoleDestinationType.Home -> AdminHomeScreen(
            canCreateSpecialties = true,
            titleText = stringResource(R.string.admin_home_title),
            emptyMessage = stringResource(R.string.admin_home_empty),
        )

        RoleDestinationType.Work -> AdminAppointmentsScreen(
            titleText = stringResource(R.string.admin_appointments_title),
            emptyMessage = stringResource(R.string.admin_tickets_empty),
        )

        RoleDestinationType.Notifications -> NotificationsScreen(
            userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
            titleText = stringResource(R.string.notifications_title),
            emptyMessage = stringResource(R.string.notifications_empty),
        )

        RoleDestinationType.Profile -> profileContent()
    }
}

@Composable
private fun PatientDestinationContent(
    selectedDestination: RoleDestinationType,
    profileContent: @Composable () -> Unit,
) {
    when (selectedDestination) {
        RoleDestinationType.Home -> AdminHomeScreen(
            canCreateSpecialties = false,
            titleText = stringResource(R.string.patient_home_title),
            emptyMessage = stringResource(R.string.patient_home_empty),
        )

        RoleDestinationType.Work -> UserMedicalPassesScreen(
            userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
        )

        RoleDestinationType.Notifications -> NotificationsScreen(
            userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
            titleText = stringResource(R.string.notifications_title),
            emptyMessage = stringResource(R.string.notifications_empty),
        )

        RoleDestinationType.Profile -> profileContent()
    }
}

@Composable
private fun DoctorDestinationContent(
    selectedDestination: RoleDestinationType,
    profileContent: @Composable () -> Unit,
) {
    when (selectedDestination) {
        RoleDestinationType.Home -> DoctorDashboardScreen()
        RoleDestinationType.Work -> StaffScanScreen()
        RoleDestinationType.Notifications -> NotificationsScreen(
            userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
            titleText = stringResource(R.string.notifications_title),
            emptyMessage = stringResource(R.string.notifications_empty),
        )
        RoleDestinationType.Profile -> profileContent()
    }
}

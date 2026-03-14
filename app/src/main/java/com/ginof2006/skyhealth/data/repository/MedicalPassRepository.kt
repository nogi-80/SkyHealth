package com.ginof2006.skyhealth.data.repository

import com.ginof2006.skyhealth.data.model.MedicalPass
import com.ginof2006.skyhealth.data.model.MedicalPassStatus
import com.ginof2006.skyhealth.data.model.ReprogrammingStatus
import com.ginof2006.skyhealth.network.FunctionsGateway
import com.google.firebase.firestore.FirebaseFirestore
import java.time.Instant
import kotlinx.coroutines.tasks.await

class MedicalPassRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functionsGateway: FunctionsGateway = FunctionsGateway(),
) {
    suspend fun getMedicalPassesForUser(userId: String): List<MedicalPass> {
        val passDocuments = firestore.collection("medicalPasses")
            .whereEqualTo("userId", userId)
            .get()
            .await()
            .documents

        return passDocuments
            .map { document -> document.toMedicalPass() }
            .sortedByDescending { medicalPass -> medicalPass.createdAt }
    }

    suspend fun validateMedicalPassCode(code: String): MedicalPassValidationResult {
        val trimmedCode = code.trim()
        require(trimmedCode.isNotBlank()) { "Ingresa un codigo de cita" }

        val functionResult = functionsGateway.validateCheckIn(payload = mapOf("code" to trimmedCode))
        if (functionResult.isSuccess) {
            val data = functionResult.getOrNull().orEmpty()
            val valid = data["valid"] as? Boolean
            if (valid != null) {
                return if (valid) {
                    MedicalPassValidationResult.Valid(
                        specialtyName = data["specialtyName"] as? String ?: "Consulta",
                        slotName = data["slotName"] as? String ?: "Horario",
                        checkedInAt = data["checkedInAt"] as? String ?: "",
                    )
                } else {
                    MedicalPassValidationResult.Invalid(
                        message = data["message"] as? String ?: "Pase medico invalido",
                    )
                }
            }
        }

        val passReference = firestore.collection("medicalPasses")
            .whereEqualTo("code", trimmedCode)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
            ?.reference
            ?: return MedicalPassValidationResult.Invalid("Pase medico no encontrado")

        return firestore.runTransaction { transaction ->
            val passDocument = transaction.get(passReference)
            val status = passDocument.getString("status").toMedicalPassStatus()
            if (status == MedicalPassStatus.CheckedIn) {
                return@runTransaction MedicalPassValidationResult.Invalid("La cita ya fue validada")
            }
            if (status == MedicalPassStatus.Cancelled) {
                return@runTransaction MedicalPassValidationResult.Invalid("La cita fue cancelada")
            }

            val checkedInAt = Instant.now().toString()
            transaction.update(passReference, mapOf("status" to "CHECKED_IN", "checkedInAt" to checkedInAt))

            MedicalPassValidationResult.Valid(
                specialtyName = passDocument.getString("specialtyName").orEmpty().ifBlank { "Consulta" },
                slotName = passDocument.getString("slotName").orEmpty().ifBlank { "Horario" },
                checkedInAt = checkedInAt,
            )
        }.await()
    }

    private suspend fun com.google.firebase.firestore.DocumentSnapshot.toMedicalPass(): MedicalPass {
        val appointmentId = getString("appointmentId").orEmpty()
        val appointmentSnapshot = if (appointmentId.isNotBlank()) {
            firestore.collection("appointments").document(appointmentId).get().await()
        } else {
            null
        }

        return MedicalPass(
            id = id,
            appointmentId = appointmentId,
            slotId = getString("slotId").orEmpty(),
            specialtyId = getString("specialtyId").orEmpty(),
            userId = getString("userId").orEmpty(),
            code = getString("code").orEmpty(),
            status = getString("status").toMedicalPassStatus(),
            checkedInAt = getString("checkedInAt").orEmpty(),
            walletObjectId = getString("walletObjectId").orEmpty(),
            specialtyName = getString("specialtyName").orEmpty().ifBlank { "Consulta" },
            slotName = getString("slotName").orEmpty().ifBlank { "Horario" },
            createdAt = getString("createdAt").orEmpty(),
            reprogrammingStatus = appointmentSnapshot?.getString("reprogrammingStatus").toReprogrammingStatus(),
            reprogramRequestedBy = appointmentSnapshot?.getString("reprogramRequestedBy").orEmpty(),
            reprogramRequestNote = appointmentSnapshot?.getString("reprogramRequestNote").orEmpty(),
        )
    }

    private fun String?.toMedicalPassStatus(): MedicalPassStatus = when (this?.uppercase()) {
        "CHECKED_IN", "USED" -> MedicalPassStatus.CheckedIn
        "CANCELLED", "REFUNDED" -> MedicalPassStatus.Cancelled
        else -> MedicalPassStatus.Issued
    }

    private fun String?.toReprogrammingStatus(): ReprogrammingStatus = when (this?.uppercase()) {
        "REQUESTED" -> ReprogrammingStatus.Requested
        else -> ReprogrammingStatus.None
    }
}

sealed interface MedicalPassValidationResult {
    data class Valid(
        val specialtyName: String,
        val slotName: String,
        val checkedInAt: String,
    ) : MedicalPassValidationResult

    data class Invalid(val message: String) : MedicalPassValidationResult
}

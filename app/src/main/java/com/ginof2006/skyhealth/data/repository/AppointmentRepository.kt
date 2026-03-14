package com.ginof2006.skyhealth.data.repository

import com.ginof2006.skyhealth.data.model.Appointment
import com.ginof2006.skyhealth.data.model.ReprogrammingStatus
import com.ginof2006.skyhealth.data.model.AppointmentStatus
import com.ginof2006.skyhealth.data.model.AppointmentSlot
import com.ginof2006.skyhealth.network.FunctionsGateway
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.tasks.await

class AppointmentRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functionsGateway: FunctionsGateway = FunctionsGateway(),
    private val notificationRepository: NotificationRepository = NotificationRepository(),
) {
    suspend fun getAppointments(): List<Appointment> {
        return firestore.collection("appointments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .map { document ->
                Appointment(
                    id = document.id,
                    userId = document.getString("userId").orEmpty(),
                    specialtyId = document.getString("specialtyId").orEmpty(),
                    specialtyName = document.getString("specialtyName").orEmpty().ifBlank { "Especialidad sin nombre" },
                    slotId = document.getString("slotId").orEmpty(),
                    slotName = document.getString("slotName").orEmpty().ifBlank { "Horario sin nombre" },
                    status = document.getString("status").toAppointmentStatus(),
                    total = document.getDouble("total") ?: 0.0,
                    currency = document.getString("currency").orEmpty().ifBlank { "PEN" },
                    createdAtLabel = document.getString("createdAt").orEmpty(),
                    quantity = (document.getLong("quantity") ?: 0L).toInt(),
                    patientLabel = document.getString("patientLabel").orEmpty().ifBlank {
                        document.getString("userId").orEmpty().ifBlank { "Sin paciente" }
                    },
                    reprogrammingStatus = document.getString("reprogrammingStatus").toReprogrammingStatus(),
                    reprogramRequestedBy = document.getString("reprogramRequestedBy").orEmpty(),
                    reprogramRequestNote = document.getString("reprogramRequestNote").orEmpty(),
                    reprogramRequestedAt = document.getString("reprogramRequestedAt").orEmpty(),
                )
            }
    }

    suspend fun getAppointmentsForDoctor(doctorEmail: String): List<Appointment> {
        val normalizedEmail = doctorEmail.trim().lowercase()
        if (normalizedEmail.isBlank()) return emptyList()

        val specialtyIds = firestore.collection("specialties")
            .whereEqualTo("doctorEmail", normalizedEmail)
            .get()
            .await()
            .documents
            .map { it.id }

        if (specialtyIds.isEmpty()) return emptyList()

        return getAppointments()
            .filter { appointment -> appointment.specialtyId in specialtyIds }
    }

    suspend fun createAppointment(
        userId: String,
        patientLabel: String,
        specialtyId: String,
        specialtyName: String,
        slotId: String,
        quantity: Int,
    ) {
        require(quantity > 0) { "La cantidad debe ser mayor a cero" }

        val functionResult = functionsGateway.createAppointment(
            payload = mapOf(
                "userId" to userId,
                "patientLabel" to patientLabel,
                "specialtyId" to specialtyId,
                "specialtyName" to specialtyName,
                "slotId" to slotId,
                "quantity" to quantity,
            )
        )

        if (functionResult.isSuccess) {
            val data = functionResult.getOrNull().orEmpty()
            val ok = data["ok"] as? Boolean
            if (ok != false) {
                return
            }
        }

        val specialtyRef = firestore.collection("specialties").document(specialtyId)
        val slotRef = specialtyRef.collection("slots").document(slotId)
        val appointmentsRef = firestore.collection("appointments")
        val medicalPassesRef = firestore.collection("medicalPasses")
        val createdAt = Instant.now().toString()

        firestore.runTransaction { transaction ->
            val slotSnapshot = transaction.get(slotRef)
            val slotName = slotSnapshot.getString("name")?.trim().orEmpty()
            val price = slotSnapshot.getDouble("price") ?: 0.0
            val currency = slotSnapshot.getString("currency").orEmpty().ifBlank { "PEN" }
            val capacity = (slotSnapshot.getLong("capacity") ?: 0L).toInt()
            val reserved = (slotSnapshot.getLong("reserved") ?: 0L).toInt()

            require(slotName.isNotBlank()) { "Horario no encontrado" }
            require(reserved + quantity <= capacity) { "No hay cupos disponibles en este horario" }

            val appointmentRef = appointmentsRef.document()
            transaction.set(
                appointmentRef,
                mapOf(
                    "userId" to userId,
                    "patientLabel" to patientLabel,
                    "specialtyId" to specialtyId,
                    "specialtyName" to specialtyName,
                    "slotId" to slotId,
                    "slotName" to slotName,
                    "status" to "CONFIRMED",
                    "total" to (price * quantity),
                    "currency" to currency,
                    "createdAt" to createdAt,
                    "quantity" to quantity,
                    "reprogrammingStatus" to "NONE",
                    "reprogramRequestedBy" to "",
                    "reprogramRequestNote" to "",
                    "reprogramRequestedAt" to "",
                )
            )

            repeat(quantity) {
                val passRef = medicalPassesRef.document()
                transaction.set(
                    passRef,
                    mapOf(
                        "slotId" to slotId,
                        "specialtyId" to specialtyId,
                        "userId" to userId,
                        "code" to UUID.randomUUID().toString(),
                        "status" to "ISSUED",
                        "checkedInAt" to "",
                        "walletObjectId" to "",
                        "appointmentId" to appointmentRef.id,
                        "slotName" to slotName,
                        "specialtyName" to specialtyName,
                        "createdAt" to createdAt,
                    )
                )
            }

            transaction.update(slotRef, "reserved", reserved + quantity)
            null
        }.await()
    }

    suspend fun getSlotsForSpecialty(specialtyId: String): List<AppointmentSlot> {
        return firestore.collection("specialties")
            .document(specialtyId)
            .collection("slots")
            .orderBy("price", Query.Direction.ASCENDING)
            .get()
            .await()
            .documents
            .mapNotNull { document ->
                val name = document.getString("name")?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null

                AppointmentSlot(
                    id = document.id,
                    name = name,
                    price = document.getDouble("price") ?: 0.0,
                    currency = document.getString("currency").orEmpty().ifBlank { "PEN" },
                    capacity = (document.getLong("capacity") ?: 0L).toInt(),
                    reserved = (document.getLong("reserved") ?: 0L).toInt(),
                )
            }
    }

    suspend fun cancelAppointment(appointmentId: String) {
        val appointmentRef = firestore.collection("appointments").document(appointmentId)
        val appointmentSnapshot = appointmentRef.get().await()

        require(appointmentSnapshot.exists()) { "La cita no existe" }

        val specialtyId = appointmentSnapshot.getString("specialtyId").orEmpty()
        val slotId = appointmentSnapshot.getString("slotId").orEmpty()
        val quantity = (appointmentSnapshot.getLong("quantity") ?: 0L).toInt().coerceAtLeast(0)
        val currentStatus = appointmentSnapshot.getString("status").orEmpty().uppercase()

        if (currentStatus == "CANCELLED") {
            return
        }

        val slotRef = firestore.collection("specialties")
            .document(specialtyId)
            .collection("slots")
            .document(slotId)

        val slotSnapshot = slotRef.get().await()
        val reserved = (slotSnapshot.getLong("reserved") ?: 0L).toInt()
        val passSnapshots = firestore.collection("medicalPasses")
            .whereEqualTo("appointmentId", appointmentId)
            .get()
            .await()
            .documents

        val batch = firestore.batch()
        batch.update(
            appointmentRef,
            mapOf(
                "status" to "CANCELLED",
                "reprogrammingStatus" to "NONE",
                "reprogramRequestedBy" to "",
                "reprogramRequestNote" to "",
                "reprogramRequestedAt" to "",
            ),
        )
        if (slotSnapshot.exists()) {
            batch.update(slotRef, "reserved", (reserved - quantity).coerceAtLeast(0))
        }
        passSnapshots.forEach { passSnapshot ->
            batch.update(
                passSnapshot.reference,
                mapOf(
                    "status" to "CANCELLED",
                    "checkedInAt" to "",
                ),
            )
        }
        batch.commit().await()
    }

    suspend fun requestReprogramming(
        appointmentId: String,
        requestedBy: String,
        note: String,
    ) {
        val appointmentRef = firestore.collection("appointments").document(appointmentId)
        val appointmentSnapshot = appointmentRef.get().await()

        require(appointmentSnapshot.exists()) { "La cita no existe" }
        require(appointmentSnapshot.getString("status").orEmpty().uppercase() != "CANCELLED") {
            "No puedes reprogramar una cita cancelada"
        }

        appointmentRef.update(
            mapOf(
                "reprogrammingStatus" to "REQUESTED",
                "reprogramRequestedBy" to requestedBy.trim().ifBlank { "system" },
                "reprogramRequestNote" to note.trim(),
                "reprogramRequestedAt" to Instant.now().toString(),
            )
        ).await()
    }

    suspend fun resolveReprogramming(
        appointmentId: String,
        newSlotId: String,
    ) {
        val appointmentRef = firestore.collection("appointments").document(appointmentId)
        val appointmentSnapshot = appointmentRef.get().await()

        require(appointmentSnapshot.exists()) { "La cita no existe" }

        val specialtyId = appointmentSnapshot.getString("specialtyId").orEmpty()
        val oldSlotId = appointmentSnapshot.getString("slotId").orEmpty()
        val quantity = (appointmentSnapshot.getLong("quantity") ?: 0L).toInt().coerceAtLeast(1)
        val userId = appointmentSnapshot.getString("userId").orEmpty()
        val specialtyName = appointmentSnapshot.getString("specialtyName").orEmpty()

        require(specialtyId.isNotBlank()) { "La cita no tiene especialidad asociada" }
        require(newSlotId.isNotBlank()) { "Selecciona un nuevo horario" }

        val specialtyRef = firestore.collection("specialties").document(specialtyId)
        val specialtySnapshot = specialtyRef.get().await()
        val oldSlotRef = specialtyRef.collection("slots").document(oldSlotId)
        val newSlotRef = specialtyRef.collection("slots").document(newSlotId)
        val oldSlotSnapshot = oldSlotRef.get().await()
        val newSlotSnapshot = newSlotRef.get().await()

        require(newSlotSnapshot.exists()) { "El horario nuevo no existe" }

        val oldReserved = (oldSlotSnapshot.getLong("reserved") ?: 0L).toInt()
        val newReserved = (newSlotSnapshot.getLong("reserved") ?: 0L).toInt()
        val newCapacity = (newSlotSnapshot.getLong("capacity") ?: 0L).toInt()
        val newSlotName = newSlotSnapshot.getString("name").orEmpty()
        require(newSlotName.isNotBlank()) { "El horario nuevo no es valido" }
        require(newReserved + quantity <= newCapacity) { "No hay cupos disponibles en el nuevo horario" }

        val passSnapshots = firestore.collection("medicalPasses")
            .whereEqualTo("appointmentId", appointmentId)
            .get()
            .await()
            .documents

        val batch = firestore.batch()
        batch.update(
            appointmentRef,
            mapOf(
                "slotId" to newSlotId,
                "slotName" to newSlotName,
                "reprogrammingStatus" to "NONE",
                "reprogramRequestedBy" to "",
                "reprogramRequestNote" to "",
                "reprogramRequestedAt" to "",
            ),
        )
        if (oldSlotSnapshot.exists()) {
            batch.update(oldSlotRef, "reserved", (oldReserved - quantity).coerceAtLeast(0))
        }
        batch.update(newSlotRef, "reserved", newReserved + quantity)
        passSnapshots.forEach { passSnapshot ->
            batch.update(
                passSnapshot.reference,
                mapOf(
                    "slotId" to newSlotId,
                    "slotName" to newSlotName,
                    "status" to "ISSUED",
                )
            )
        }
        batch.commit().await()

        val doctorEmail = specialtySnapshot.getString("doctorEmail").orEmpty()
        val doctorUserId = notificationRepository.resolveUserIdByEmail(doctorEmail)
        val message = "La cita de $specialtyName fue reprogramada al horario $newSlotName."
        notificationRepository.createNotificationForUserId(
            userId = userId,
            type = "REPROGRAMMING_RESOLVED",
            title = "Tu cita fue reprogramada",
            message = message,
            appointmentId = appointmentId,
        )
        if (!doctorUserId.isNullOrBlank()) {
            notificationRepository.createNotificationForUserId(
                userId = doctorUserId,
                type = "REPROGRAMMING_RESOLVED",
                title = "Agenda actualizada",
                message = message,
                appointmentId = appointmentId,
            )
        }
    }

    private fun String?.toAppointmentStatus(): AppointmentStatus = when (this?.uppercase()) {
        "CONFIRMED", "PAID" -> AppointmentStatus.Confirmed
        "CANCELLED" -> AppointmentStatus.Cancelled
        else -> AppointmentStatus.Pending
    }

    private fun String?.toReprogrammingStatus(): ReprogrammingStatus = when (this?.uppercase()) {
        "REQUESTED" -> ReprogrammingStatus.Requested
        else -> ReprogrammingStatus.None
    }
}

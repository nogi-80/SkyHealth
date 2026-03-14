package com.ginof2006.skyhealth.data.repository

import com.ginof2006.skyhealth.data.model.AppointmentSlot
import com.ginof2006.skyhealth.data.model.Specialty
import com.ginof2006.skyhealth.data.model.SpecialtyStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class SpecialtyRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val specialtiesCollection = firestore.collection("specialties")

    suspend fun getSpecialties(): List<Specialty> {
        return specialtiesCollection
            .orderBy("name", Query.Direction.ASCENDING)
            .get()
            .await()
            .documents
            .mapNotNull { document ->
                val name = document.getString("name")?.trim().orEmpty()
                if (name.isBlank()) {
                    return@mapNotNull null
                }

                Specialty(
                    id = document.id,
                    name = name,
                    description = document.getString("description").orEmpty(),
                    availableFrom = document.getString("availableFrom").orEmpty(),
                    doctorName = document.getString("doctorName").orEmpty(),
                    doctorEmail = document.getString("doctorEmail").orEmpty(),
                    clinicAddress = document.getString("clinicAddress").orEmpty(),
                    status = document.getString("status").toSpecialtyStatus(),
                    walletClassId = document.getString("walletClassId").orEmpty(),
                )
            }
    }

    suspend fun getSpecialty(specialtyId: String): Specialty? {
        val document = specialtiesCollection.document(specialtyId).get().await()
        if (!document.exists()) return null

        val name = document.getString("name")?.trim().orEmpty()
        if (name.isBlank()) return null

        return Specialty(
            id = document.id,
            name = name,
            description = document.getString("description").orEmpty(),
            availableFrom = document.getString("availableFrom").orEmpty(),
            doctorName = document.getString("doctorName").orEmpty(),
            doctorEmail = document.getString("doctorEmail").orEmpty(),
            clinicAddress = document.getString("clinicAddress").orEmpty(),
            status = document.getString("status").toSpecialtyStatus(),
            walletClassId = document.getString("walletClassId").orEmpty(),
        )
    }

    suspend fun createSpecialty(
        name: String,
        description: String,
        availableFrom: String,
        doctorName: String,
        doctorEmail: String,
        clinicAddress: String,
        status: SpecialtyStatus = SpecialtyStatus.Draft,
    ) {
        specialtiesCollection.add(
            mapOf(
                "name" to name.trim(),
                "description" to description.trim(),
                "availableFrom" to availableFrom.trim(),
                "doctorName" to doctorName.trim(),
                "doctorEmail" to doctorEmail.trim().lowercase(),
                "clinicAddress" to clinicAddress.trim(),
                "status" to status.toFirestoreStatus(),
                "walletClassId" to "",
            )
        ).await()
    }

    suspend fun updateSpecialty(
        specialtyId: String,
        name: String,
        description: String,
        availableFrom: String,
        doctorName: String,
        doctorEmail: String,
        clinicAddress: String,
        status: SpecialtyStatus,
    ) {
        specialtiesCollection
            .document(specialtyId)
            .update(
                mapOf(
                    "name" to name.trim(),
                    "description" to description.trim(),
                    "availableFrom" to availableFrom.trim(),
                    "doctorName" to doctorName.trim(),
                    "doctorEmail" to doctorEmail.trim().lowercase(),
                    "clinicAddress" to clinicAddress.trim(),
                    "status" to status.toFirestoreStatus(),
                )
            )
            .await()
    }

    suspend fun deleteSpecialty(specialtyId: String) {
        val specialtyRef = specialtiesCollection.document(specialtyId)
        val slotDocuments = specialtyRef.collection("slots").get().await().documents
        val batch = firestore.batch()

        slotDocuments.forEach { slotDocument ->
            batch.delete(slotDocument.reference)
        }
        batch.delete(specialtyRef)
        batch.commit().await()
    }

    suspend fun getSlots(specialtyId: String): List<AppointmentSlot> {
        return specialtiesCollection
            .document(specialtyId)
            .collection("slots")
            .orderBy("price", Query.Direction.ASCENDING)
            .get()
            .await()
            .documents
            .mapNotNull { document ->
                val name = document.getString("name")?.trim().orEmpty()
                if (name.isBlank()) {
                    return@mapNotNull null
                }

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

    suspend fun createSlot(
        specialtyId: String,
        name: String,
        price: Double,
        currency: String,
        capacity: Int,
    ) {
        specialtiesCollection
            .document(specialtyId)
            .collection("slots")
            .add(
                mapOf(
                    "name" to name.trim(),
                    "price" to price,
                    "currency" to currency.trim().uppercase(),
                    "capacity" to capacity,
                    "reserved" to 0,
                )
            )
            .await()
    }

    private fun String?.toSpecialtyStatus(): SpecialtyStatus = when (this?.uppercase()) {
        "AVAILABLE" -> SpecialtyStatus.Available
        "UNAVAILABLE" -> SpecialtyStatus.Unavailable
        else -> SpecialtyStatus.Draft
    }

    private fun SpecialtyStatus.toFirestoreStatus(): String = when (this) {
        SpecialtyStatus.Available -> "AVAILABLE"
        SpecialtyStatus.Unavailable -> "UNAVAILABLE"
        SpecialtyStatus.Draft -> "DRAFT"
    }
}

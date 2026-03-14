package com.ginof2006.skyhealth.network

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

class FunctionsGateway(
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance(),
) {
    suspend fun createAppointment(payload: Map<String, Any?>): Result<Map<*, *>> {
        return call("createAppointment", payload)
    }

    suspend fun validateCheckIn(payload: Map<String, Any?>): Result<Map<*, *>> {
        return call("validateCheckIn", payload)
    }

    suspend fun getMedicalPassSaveUrl(payload: Map<String, Any?>): Result<Map<*, *>> {
        return call("getMedicalPassSaveUrl", payload)
    }

    private suspend fun call(name: String, payload: Map<String, Any?>): Result<Map<*, *>> {
        return runCatching {
            val result = functions
                .getHttpsCallable(name)
                .call(payload)
                .await()
                .data

            result as? Map<*, *> ?: emptyMap<String, Any?>()
        }
    }
}




package com.ginof2006.skyhealth.data.repository

import com.ginof2006.skyhealth.network.FunctionsGateway

class WalletRepository(
    private val functionsGateway: FunctionsGateway = FunctionsGateway(),
) {
    suspend fun getMedicalPassSaveUrl(medicalPassId: String): Result<String> {
        if (medicalPassId.isBlank()) {
            return Result.failure(IllegalArgumentException("Pase medico invalido"))
        }

        val result = functionsGateway.getMedicalPassSaveUrl(
            payload = mapOf(
                "medicalPassId" to medicalPassId,
            )
        )
        if (result.isFailure) {
            val message = result.exceptionOrNull()?.localizedMessage.orEmpty()
            val friendlyMessage = when {
                message.isBlank() ->
                    "Google Wallet fallo sin detalle desde Firebase Functions"
                message.contains("NOT_FOUND", ignoreCase = true) ->
                    "Google Wallet aun no esta habilitado en el backend de Firebase"
                message.contains("UNAVAILABLE", ignoreCase = true) ->
                    "No se pudo conectar con Firebase Functions para Google Wallet"
                else -> "Google Wallet fallo: $message"
            }
            return Result.failure(IllegalStateException(friendlyMessage))
        }

        return result.mapCatching { data ->
            val url = data["saveUrl"] as? String
            require(!url.isNullOrBlank()) { "Google Wallet aun no esta configurado para este pase medico" }
            url
        }
    }
}



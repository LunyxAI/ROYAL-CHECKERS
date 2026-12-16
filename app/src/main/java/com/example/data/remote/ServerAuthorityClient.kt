package com.example.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RouletteSpinResult(
    val requestId: String,
    val rewardType: String,
    val rewardLabel: String,
    val coinsGranted: Long,
    val skinId: String,
    val convertedDuplicate: Boolean,
    val newCoins: Long,
)

data class StorePurchaseResult(
    val offerId: String,
    val skinId: String,
    val newCoins: Long,
)

class ServerAuthorityClient(
    private val auth: FirebaseAuth = Firebase.auth,
    private val baseUrl: String = DEFAULT_FUNCTIONS_BASE_URL,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun spinRoulette(requestId: String): Result<RouletteSpinResult> {
        val payload = JSONObject().put("requestId", requestId)
        return postAuthorized("spinRoulette", payload).mapCatching { json ->
            RouletteSpinResult(
                requestId = json.optString("requestId", requestId),
                rewardType = json.optString("rewardType", "COINS"),
                rewardLabel = json.optString("rewardLabel", "Prêmio"),
                coinsGranted = json.optLong("coinsGranted", 0L),
                skinId = json.optString("skinId", ""),
                convertedDuplicate = json.optBoolean("convertedDuplicate", false),
                newCoins = json.optLong("newCoins", 0L),
            )
        }
    }

    suspend fun purchaseStoreOffer(
        offerId: String,
        requestId: String,
    ): Result<StorePurchaseResult> {
        val payload = JSONObject()
            .put("offerId", offerId)
            .put("requestId", requestId)
        return postAuthorized("purchaseStoreOffer", payload).mapCatching { json ->
            StorePurchaseResult(
                offerId = json.optString("offerId", offerId),
                skinId = json.optString("skinId", ""),
                newCoins = json.optLong("newCoins", 0L),
            )
        }
    }

    private suspend fun postAuthorized(
        endpoint: String,
        bodyJson: JSONObject,
    ): Result<JSONObject> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Faça login para executar esta ação no servidor."))

            val token = user.getIdToken(false).await().token
                ?: return Result.failure(IllegalStateException("Token de autenticação indisponível."))

            val request = Request.Builder()
                .url("$baseUrl/$endpoint")
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()

            withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                    if (!response.isSuccessful) {
                        val serverMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                        val message = when (response.code) {
                            404 -> "Função de servidor ($endpoint) ainda não publicada no Firebase Functions. Implante /firebase_backend/functions para habilitar a economia autoritativa."
                            401, 403 -> serverMsg ?: "Sessão não autorizada pelo servidor."
                            else -> serverMsg ?: "Erro do servidor (${response.code}) ao processar $endpoint."
                        }
                        Result.failure(IllegalStateException(message))
                    } else if (parsed == null) {
                        Result.failure(IllegalStateException("Resposta inválida do servidor em $endpoint."))
                    } else {
                        Result.success(parsed)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Não foi possível conectar ao servidor do Royal Checkers ($endpoint). Verifique sua conexão e se o backend Cloud Functions foi implantado.",
                    e
                )
            )
        }
    }

    companion object {
        const val DEFAULT_FUNCTIONS_BASE_URL =
            "https://us-central1-gen-lang-client-0543823447.cloudfunctions.net"
    }
}

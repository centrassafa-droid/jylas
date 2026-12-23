package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class FinikCheckoutResponse(
    val paymentId: String,
    val checkoutUrl: String?,
    val mode: String, // "LIVE" or "SANDBOX_PREVIEW"
    val message: String,
)

/**
 * Integrates with Finik / AversPay Acquiring API (POST /v1/payment).
 * Production note: RSA-SHA256 private-key signing must execute on a secure backend proxy.
 */
class FinikPaymentService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    val baseUrl: String
        get() = BuildConfig.FINIK_API_BASE_URL.trim().trimEnd('/')

    val accountId: String
        get() = BuildConfig.FINIK_ACCOUNT_ID.trim()

    val apiKey: String
        get() = BuildConfig.FINIK_API_KEY.trim()

    val webhookUrl: String
        get() = BuildConfig.FINIK_WEBHOOK_URL.trim()

    val redirectUrl: String
        get() = BuildConfig.FINIK_REDIRECT_URL.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            accountId.isNotBlank() &&
            apiKey.isNotBlank() &&
            !accountId.startsWith("YOUR_") &&
            !apiKey.startsWith("YOUR_")

    suspend fun createPayment(
        paymentId: String = UUID.randomUUID().toString(),
        amountKgs: Long,
        cardType: String,
        orderTitle: String,
    ): Result<FinikCheckoutResponse> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.success(
                FinikCheckoutResponse(
                    paymentId = paymentId,
                    checkoutUrl = FINIK_PORTAL_URL,
                    mode = "SANDBOX_PREVIEW",
                    message = "Finik ачкычтары орнотула элек. Буйрутма тесттик (Sandbox) режимде түзүлдү — реалдуу төлөм үчүн AI Studio Secrets панелине FINIK_API_KEY жана FINIK_ACCOUNT_ID кошуңуз."
                )
            )
        }

        try {
            val payload = JSONObject().apply {
                put("Amount", amountKgs)
                put("CardType", cardType)
                put("PaymentId", paymentId)
                put("RedirectUrl", redirectUrl.ifBlank { FINIK_PORTAL_URL })
                put("Data", JSONObject().apply {
                    put("accountId", accountId)
                    put("name_en", orderTitle.take(80))
                    if (webhookUrl.startsWith("https://")) {
                        put("webhookUrl", webhookUrl)
                    }
                })
            }

            val request = Request.Builder()
                .url("$baseUrl/v1/payment")
                .addHeader("Content-Type", "application/json")
                .addHeader("x-api-key", apiKey)
                .addHeader("x-api-timestamp", System.currentTimeMillis().toString())
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = if (response.code == 401 || response.code == 403) {
                        "Finik RSA кол тамгасы сервер тараптан (backend proxy) талап кылынат (${response.code})."
                    } else {
                        "Finik API катасы (${response.code})."
                    }
                    return@withContext Result.failure(IllegalStateException(hint))
                }

                val json = try {
                    JSONObject(rawBody)
                } catch (_: Exception) {
                    JSONObject()
                }
                val url = json.optString("paymentUrl")
                    .ifBlank { json.optString("checkoutUrl") }
                    .ifBlank { json.optString("url") }
                    .ifBlank { FINIK_PORTAL_URL }

                Result.success(
                    FinikCheckoutResponse(
                        paymentId = paymentId,
                        checkoutUrl = url,
                        mode = "LIVE",
                        message = "Finik төлөм шилтемеси ийгиликтүү түзүлдү."
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Finik серверине туташуу мүмкүн болбоду: ${e.localizedMessage ?: "тармак катасы"}")
            )
        }
    }

    companion object {
        const val FINIK_PORTAL_URL = "https://finik.kg"
    }
}

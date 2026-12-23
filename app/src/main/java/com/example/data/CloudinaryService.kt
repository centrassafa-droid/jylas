package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class CloudinaryUploadResult(
    val secureUrl: String,
    val publicId: String,
)

class CloudinaryService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
) {
    val cloudName: String
        get() = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()

    val uploadPreset: String
        get() = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()

    val isConfigured: Boolean
        get() = cloudName.isNotBlank() &&
            uploadPreset.isNotBlank() &&
            !cloudName.startsWith("YOUR_") &&
            !uploadPreset.startsWith("YOUR_")

    suspend fun uploadImage(context: Context, uri: Uri): Result<CloudinaryUploadResult> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Cloudinary конфигурациясы орнотула элек. AI Studio Secrets панелине CLOUDINARY_CLOUD_NAME жана CLOUDINARY_UPLOAD_PRESET кошуңуз."
                    )
                )
            }

            try {
                val compressedBytes = readAndCompressImage(context, uri)
                    ?: return@withContext Result.failure(IllegalArgumentException("Тандалган сүрөттү окуу мүмкүн болбоду."))

                val endpoint = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"
                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("upload_preset", uploadPreset)
                    .addFormDataPart("folder", "mashina_kg")
                    .addFormDataPart(
                        "file",
                        "car_${System.currentTimeMillis()}.jpg",
                        compressedBytes.toRequestBody("image/jpeg".toMediaType())
                    )
                    .build()

                val request = Request.Builder()
                    .url(endpoint)
                    .post(requestBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val serverErr = try {
                            JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
                        } catch (_: Exception) {
                            ""
                        }
                        val msg = serverErr.ifBlank { "Cloudinary катасы (${response.code})" }
                        return@withContext Result.failure(IllegalStateException(msg))
                    }

                    val json = JSONObject(bodyText)
                    val secureUrl = json.optString("secure_url")
                    val publicId = json.optString("public_id")
                    if (secureUrl.isBlank() || !secureUrl.startsWith("https://")) {
                        return@withContext Result.failure(IllegalStateException("Cloudinary сүрөт шилтемесин кайтарган жок."))
                    }
                    Result.success(CloudinaryUploadResult(secureUrl = secureUrl, publicId = publicId))
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Сүрөт жүктөөдө ката кетти: ${e.localizedMessage ?: "белгисиз ката"}"))
            }
        }

    private fun readAndCompressImage(context: Context, uri: Uri): ByteArray? {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return rawBytes
        val maxDimension = 1600
        val scaled = if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
            val ratio = minOf(maxDimension.toFloat() / bitmap.width, maxDimension.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, output)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        return output.toByteArray()
    }
}

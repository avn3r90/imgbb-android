package com.antigravity.imgbbuploader.data.remote

import android.content.Context
import android.net.Uri
import com.antigravity.imgbbuploader.data.model.ImgBBData
import com.antigravity.imgbbuploader.data.model.ImgBBResponse
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InputStream
import java.util.concurrent.TimeUnit

class ImgBBApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun uploadImage(
        context: Context,
        uri: Uri,
        apiKey: String,
        expirationSeconds: Long
    ): Result<ImgBBData> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val inputStream: InputStream = contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Nie można odczytać pliku: $uri"))

            val imageBytes = inputStream.use { it.readBytes() }

            val urlBuilder = "https://api.imgbb.com/1/upload".toHttpUrlOrNull()?.newBuilder()
                ?: return@withContext Result.failure(Exception("Nieprawidłowy adres URL"))

            urlBuilder.addQueryParameter("key", apiKey)
            if (expirationSeconds > 0) {
                // ImgBB requires minimum 60 seconds
                val effectiveSec = if (expirationSeconds < 60) 60 else expirationSeconds
                urlBuilder.addQueryParameter("expiration", effectiveSec.toString())
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "image",
                    "upload_${System.currentTimeMillis()}.${mimeType.substringAfterLast('/', "jpg")}",
                    imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url(urlBuilder.build())
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                val imgBBResponse = try {
                    gson.fromJson(responseBody, ImgBBResponse::class.java)
                } catch (e: Exception) {
                    return@withContext Result.failure(Exception("Błąd dekodowania odpowiedzi serwera (${response.code}): $responseBody"))
                }

                if (response.isSuccessful && imgBBResponse?.data != null) {
                    Result.success(imgBBResponse.data)
                } else {
                    val errorMsg = imgBBResponse?.error?.message
                        ?: "Błąd wysyłania (HTTP ${response.code}): $responseBody"
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

package com.antigravity.imgbbuploader.data.remote

import android.content.Context
import android.net.Uri
import com.antigravity.imgbbuploader.data.model.ImgBBData
import com.antigravity.imgbbuploader.data.model.ImgBBResponse
import com.antigravity.imgbbuploader.data.model.UploadedImage
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.InputStream
import java.util.concurrent.TimeUnit

class ByteProgressRequestBody(
    private val data: ByteArray,
    private val contentType: MediaType?,
    private val onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit
) : RequestBody() {
    override fun contentType() = contentType
    override fun contentLength() = data.size.toLong()
    override fun writeTo(sink: BufferedSink) {
        val total = data.size.toLong()
        val chunkSize = 8192
        var offset = 0
        while (offset < data.size) {
            val count = minOf(chunkSize, data.size - offset)
            sink.write(data, offset, count)
            offset += count
            val pct = if (total > 0) ((offset * 100) / total).toInt().coerceIn(0, 100) else 0
            onProgress(offset.toLong(), total, pct)
        }
    }
}

class ImgBBApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun uploadImageBytes(
        apiKey: String,
        imageBytes: ByteArray,
        mimeType: String = "image/jpeg",
        expirationSeconds: Long,
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<ImgBBData> = withContext(Dispatchers.IO) {
        try {
            val urlBuilder = "https://api.imgbb.com/1/upload".toHttpUrlOrNull()?.newBuilder()
                ?: return@withContext Result.failure(Exception("Nieprawidłowy adres URL"))

            urlBuilder.addQueryParameter("key", apiKey)
            if (expirationSeconds > 0) {
                val effectiveSec = if (expirationSeconds < 60) 60 else expirationSeconds
                urlBuilder.addQueryParameter("expiration", effectiveSec.toString())
            }

            val extension = mimeType.substringAfterLast('/', "jpg")
            val progressBody = ByteProgressRequestBody(
                data = imageBytes,
                contentType = mimeType.toMediaTypeOrNull(),
                onProgress = onProgress
            )

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "image",
                    "upload_${System.currentTimeMillis()}.$extension",
                    progressBody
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

    suspend fun uploadImage(
        context: Context,
        uri: Uri,
        apiKey: String,
        expirationSeconds: Long,
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<ImgBBData> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val inputStream: InputStream = contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Nie można odczytać pliku: $uri"))

            val imageBytes = inputStream.use { it.readBytes() }
            uploadImageBytes(apiKey, imageBytes, mimeType, expirationSeconds, onProgress)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getImageBytesForReupload(
        context: Context,
        image: UploadedImage
    ): Result<Pair<ByteArray, String>> = withContext(Dispatchers.IO) {
        // 1. Try local gallery Uri if available
        if (!image.localUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(image.localUri)
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val stream = context.contentResolver.openInputStream(uri)
                if (stream != null) {
                    val bytes = stream.use { it.readBytes() }
                    if (bytes.isNotEmpty()) {
                        return@withContext Result.success(Pair(bytes, mimeType))
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. If image is still active on ImgBB, download it from remote URL
        if (image.url.isNotBlank()) {
            try {
                val request = Request.Builder().url(image.url).build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body
                        if (body != null) {
                            val bytes = body.bytes()
                            val contentType = body.contentType()?.toString() ?: "image/jpeg"
                            return@withContext Result.success(Pair(bytes, contentType))
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        Result.failure(Exception("Zdjęcie wygasło na ImgBB i nie jest już dostępne w galerii telefonu."))
    }
}

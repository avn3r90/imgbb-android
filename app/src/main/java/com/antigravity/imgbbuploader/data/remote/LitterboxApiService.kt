package com.antigravity.imgbbuploader.data.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.antigravity.imgbbuploader.data.model.UploadedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import java.util.concurrent.TimeUnit

class LitterboxApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .build()

    suspend fun uploadVideo(
        context: Context,
        uri: Uri,
        timeParam: String // "1h", "12h", "24h", "72h"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "video/mp4"

            var fileName = "video_${System.currentTimeMillis()}.mp4"
            var fileSize = -1L
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                    if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
                }
            }

            // Stream file to avoid OutOfMemoryError on large videos
            val fileRequestBody = object : RequestBody() {
                override fun contentType() = mimeType.toMediaTypeOrNull()
                override fun contentLength() = fileSize
                override fun writeTo(sink: BufferedSink) {
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        sink.writeAll(inputStream.source())
                    } ?: throw Exception("Nie można odczytać pliku wideo: $uri")
                }
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("time", timeParam)
                .addFormDataPart("fileToUpload", fileName, fileRequestBody)
                .build()

            val request = Request.Builder()
                .url("https://litterbox.catbox.moe/resources/internals/api.php")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()?.trim() ?: ""
                if (response.isSuccessful && responseBody.startsWith("http")) {
                    Result.success(responseBody)
                } else {
                    Result.failure(Exception("Błąd Litterbox: $responseBody"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reuploadVideoFromUrlOrLocal(
        context: Context,
        image: UploadedImage,
        timeParam: String
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. Try local uri if available
        if (!image.localUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(image.localUri)
                val uploadRes = uploadVideo(context, uri, timeParam)
                if (uploadRes.isSuccess) return@withContext uploadRes
            } catch (e: Exception) {
                // local file missing or moved
            }
        }

        // 2. Try remote url if still active
        if (image.url.isNotBlank()) {
            try {
                val downloadReq = Request.Builder().url(image.url).build()
                client.newCall(downloadReq).execute().use { response ->
                    if (response.isSuccessful && response.body != null) {
                        val body = response.body!!
                        val mimeType = body.contentType()?.toString() ?: "video/mp4"
                        val bytes = body.bytes()

                        val requestBody = MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("reqtype", "fileupload")
                            .addFormDataPart("time", timeParam)
                            .addFormDataPart(
                                "fileToUpload",
                                "reupload_${System.currentTimeMillis()}.mp4",
                                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
                            )
                            .build()

                        val req = Request.Builder()
                            .url("https://litterbox.catbox.moe/resources/internals/api.php")
                            .post(requestBody)
                            .build()

                        client.newCall(req).execute().use { uploadResp ->
                            val respText = uploadResp.body?.string()?.trim() ?: ""
                            if (uploadResp.isSuccessful && respText.startsWith("http")) {
                                return@withContext Result.success(respText)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // remote download failed
            }
        }

        Result.failure(Exception("Wideo wygasło na Litterbox i nie jest już dostępne w galerii telefonu."))
    }
}

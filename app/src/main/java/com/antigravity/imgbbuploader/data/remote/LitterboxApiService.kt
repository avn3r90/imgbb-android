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
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class LitterboxApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .writeTimeout(600, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun getFileNameAndExt(context: Context, uri: Uri): Pair<String, String> {
        var name = "video_${System.currentTimeMillis()}.mp4"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex != -1) {
                    val displayName = cursor.getString(nameIndex)
                    if (!displayName.isNullOrBlank()) name = displayName
                }
            }
        } catch (_: Exception) {}

        val ext = if (name.contains('.')) name.substringAfterLast('.').lowercase() else "mp4"
        return Pair(name, ext)
    }

    suspend fun uploadVideo(
        context: Context,
        uri: Uri,
        timeParam: String, // "1h", "12h", "24h", "72h"
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        val (fileName, ext) = getFileNameAndExt(context, uri)
        val mimeType = context.contentResolver.getType(uri) ?: "video/$ext"

        // Cache to temp file for 100% reliable length and streaming with progress
        val tempFile = File(context.cacheDir, "litterbox_upload_${System.currentTimeMillis()}.$ext")

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(Exception("Nie można odczytać pliku wideo z galerii."))

            val progressBody = ProgressRequestBody(
                file = tempFile,
                contentType = mimeType.toMediaTypeOrNull(),
                onProgress = onProgress
            )

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("time", timeParam)
                .addFormDataPart("fileToUpload", fileName, progressBody)
                .build()

            val request = Request.Builder()
                .url("https://litterbox.catbox.moe/resources/internals/api.php")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()?.trim() ?: ""
                if (response.isSuccessful && responseBody.startsWith("http")) {
                    Result.success(responseBody)
                } else {
                    Result.failure(Exception("Odpowiedź serwera Litterbox (${response.code}): $responseBody"))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Błąd wysyłania do Litterbox: ${e.localizedMessage ?: e.javaClass.simpleName}"))
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    suspend fun reuploadVideoFromUrlOrLocal(
        context: Context,
        image: UploadedImage,
        timeParam: String,
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. Try local uri if available
        if (!image.localUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(image.localUri)
                val uploadRes = uploadVideo(context, uri, timeParam, onProgress)
                if (uploadRes.isSuccess) return@withContext uploadRes
            } catch (_: Exception) {}
        }

        // 2. Try remote url if still active
        if (image.url.isNotBlank()) {
            val tempFile = File(context.cacheDir, "reupload_${System.currentTimeMillis()}.mp4")
            try {
                val downloadReq = Request.Builder()
                    .url(image.url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile)")
                    .build()

                client.newCall(downloadReq).execute().use { response ->
                    if (response.isSuccessful && response.body != null) {
                        response.body!!.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                }

                if (tempFile.exists() && tempFile.length() > 0) {
                    val progressBody = ProgressRequestBody(
                        file = tempFile,
                        contentType = "video/mp4".toMediaTypeOrNull(),
                        onProgress = onProgress
                    )

                    val requestBody = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("reqtype", "fileupload")
                        .addFormDataPart("time", timeParam)
                        .addFormDataPart("fileToUpload", "video_${System.currentTimeMillis()}.mp4", progressBody)
                        .build()

                    val req = Request.Builder()
                        .url("https://litterbox.catbox.moe/resources/internals/api.php")
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile)")
                        .post(requestBody)
                        .build()

                    client.newCall(req).execute().use { uploadResp ->
                        val respText = uploadResp.body?.string()?.trim() ?: ""
                        if (uploadResp.isSuccessful && respText.startsWith("http")) {
                            return@withContext Result.success(respText)
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (tempFile.exists()) tempFile.delete()
            }
        }

        Result.failure(Exception("Wideo wygasło na Litterbox i nie jest już dostępne w pamięci telefonu."))
    }
}

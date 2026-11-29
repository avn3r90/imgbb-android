package com.antigravity.imgbbuploader.data.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.antigravity.imgbbuploader.data.model.UploadedImage
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class GofileResponse(
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: GofileData?
)

data class GofileData(
    @SerializedName("downloadPage") val downloadPage: String?,
    @SerializedName("code") val code: String?,
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("parentFolder") val parentFolder: String?
)

data class GofileServersResponse(
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: GofileServersData?
)

data class GofileServersData(
    @SerializedName("servers") val servers: List<GofileServerItem>?
)

data class GofileServerItem(
    @SerializedName("name") val name: String
)

class GofileApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .writeTimeout(600, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val gson = Gson()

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

    private suspend fun getBestServer(): String = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.gofile.io/servers")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36")
                .build()
            client.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    val serverResp = gson.fromJson(body, GofileServersResponse::class.java)
                    val serverName = serverResp?.data?.servers?.firstOrNull()?.name
                    if (!serverName.isNullOrBlank()) {
                        return@withContext serverName
                    }
                }
            }
        } catch (_: Exception) {}
        "store4" // fallback default
    }

    suspend fun uploadVideo(
        context: Context,
        uri: Uri,
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        val (fileName, ext) = getFileNameAndExt(context, uri)
        val mimeType = context.contentResolver.getType(uri) ?: "video/$ext"

        val tempFile = File(context.cacheDir, "gofile_upload_${System.currentTimeMillis()}.$ext")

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
                .addFormDataPart("file", fileName, progressBody)
                .build()

            // Try primary endpoint first: https://upload.gofile.io/uploadfile
            val primaryRequest = Request.Builder()
                .url("https://upload.gofile.io/uploadfile")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                .post(requestBody)
                .build()

            try {
                client.newCall(primaryRequest).execute().use { response ->
                    val text = response.body?.string() ?: ""
                    if (response.isSuccessful) {
                        val parsed = gson.fromJson(text, GofileResponse::class.java)
                        if (parsed.status == "ok" && !parsed.data?.downloadPage.isNullOrBlank()) {
                            return@withContext Result.success(parsed.data!!.downloadPage!!)
                        }
                    }
                }
            } catch (_: Exception) {
                // Try fallback server
            }

            // Fallback: request dynamic server
            val serverName = getBestServer()
            val fallbackRequest = Request.Builder()
                .url("https://$serverName.gofile.io/contents/uploadfile")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36")
                .post(requestBody)
                .build()

            client.newCall(fallbackRequest).execute().use { response ->
                val text = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val parsed = gson.fromJson(text, GofileResponse::class.java)
                    if (parsed.status == "ok" && !parsed.data?.downloadPage.isNullOrBlank()) {
                        return@withContext Result.success(parsed.data!!.downloadPage!!)
                    }
                }
                Result.failure(Exception("Błąd serwera Gofile: $text"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Błąd wysyłania do Gofile: ${e.localizedMessage ?: e.javaClass.simpleName}"))
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    suspend fun reuploadVideoFromUrlOrLocal(
        context: Context,
        image: UploadedImage,
        onProgress: (bytesUploaded: Long, totalBytes: Long, percent: Int) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. Try local uri if available
        if (!image.localUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(image.localUri)
                val uploadRes = uploadVideo(context, uri, onProgress)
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
                        .addFormDataPart("file", "video_${System.currentTimeMillis()}.mp4", progressBody)
                        .build()

                    val req = Request.Builder()
                        .url("https://upload.gofile.io/uploadfile")
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile)")
                        .post(requestBody)
                        .build()

                    client.newCall(req).execute().use { uploadResp ->
                        val respText = uploadResp.body?.string() ?: ""
                        val parsed = gson.fromJson(respText, GofileResponse::class.java)
                        if (uploadResp.isSuccessful && parsed?.status == "ok" && !parsed.data?.downloadPage.isNullOrBlank()) {
                            return@withContext Result.success(parsed.data!!.downloadPage!!)
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (tempFile.exists()) tempFile.delete()
            }
        }

        Result.failure(Exception("Wideo wygasło i nie jest już dostępne w pamięci telefonu."))
    }
}

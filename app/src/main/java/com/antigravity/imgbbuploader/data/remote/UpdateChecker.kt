package com.antigravity.imgbbuploader.data.remote

import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val version: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val releaseNotes: String
)

class UpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/avn3r90/ffsend-android/releases/latest"

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remoteParts = normalizeVersion(remoteTag)
            val currentParts = normalizeVersion(currentVersion)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }

        private fun normalizeVersion(version: String): List<Int> {
            return version.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .split(".")
                .map { it.toIntOrNull() ?: 0 }
        }
    }

    fun checkForUpdate(currentVersion: String): UpdateInfo? {
        return try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "ImgBB-Uploader-Android/$currentVersion")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bodyStr = response.body?.string() ?: return null
                val json = JsonParser.parseString(bodyStr).asJsonObject

                val tagName = json.get("tag_name")?.asString ?: return null
                val cleanVersion = tagName.trim().removePrefix("v").removePrefix("V")
                if (!isNewerVersion(cleanVersion, currentVersion)) {
                    return null
                }

                val htmlUrl = json.get("html_url")?.asString
                    ?: "https://github.com/avn3r90/ffsend-android/releases/latest"
                val releaseNotes = json.get("body")?.asString?.trim() ?: ""

                var apkUrl: String? = null
                val assets = json.getAsJsonArray("assets")
                if (assets != null) {
                    for (elem in assets) {
                        val assetObj = elem.asJsonObject
                        val name = assetObj.get("name")?.asString ?: ""
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = assetObj.get("browser_download_url")?.asString
                            break
                        }
                    }
                }

                UpdateInfo(
                    version = cleanVersion,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    releaseNotes = releaseNotes
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}

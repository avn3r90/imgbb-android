package com.antigravity.imgbbuploader.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.concurrent.TimeUnit

@Entity(tableName = "uploaded_images")
data class UploadedImage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val remoteId: String,
    val url: String,
    val viewerUrl: String?,
    val deleteUrl: String?,
    val thumbUrl: String?,
    val title: String?,
    val uploadTimestamp: Long,
    val expirationSeconds: Long,
    val localUri: String? = null,
    val isVideo: Boolean = false
) {
    fun isExpired(): Boolean {
        if (expirationSeconds <= 0) return false
        val expiryTime = uploadTimestamp + (expirationSeconds * 1000L)
        return System.currentTimeMillis() >= expiryTime
    }

    fun isExpiredOlderThan(millis: Long, now: Long = System.currentTimeMillis()): Boolean {
        if (expirationSeconds <= 0) return false
        val expiryTime = uploadTimestamp + (expirationSeconds * 1000L)
        return now >= expiryTime + millis
    }

    fun getRemainingMillis(): Long? {
        if (expirationSeconds <= 0) return null
        val expiryTime = uploadTimestamp + (expirationSeconds * 1000L)
        val diff = expiryTime - System.currentTimeMillis()
        return if (diff > 0) diff else 0L
    }

    fun formattedRemainingTime(): String {
        if (expirationSeconds <= 0) {
            return "Bezterminowo (nie wygasa)"
        }
        val remaining = getRemainingMillis() ?: return "Bezterminowo"
        if (remaining <= 0) {
            return "Wygasło"
        }

        val days = TimeUnit.MILLISECONDS.toDays(remaining)
        val hours = TimeUnit.MILLISECONDS.toHours(remaining) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remaining) % 60

        return when {
            days > 0 -> "Pozostało: ${days}d ${hours}h"
            hours > 0 -> "Pozostało: ${hours}h ${minutes}min"
            minutes > 0 -> "Pozostało: ${minutes} min"
            else -> "Wygasa za kilkadziesiąt sekund"
        }
    }
}

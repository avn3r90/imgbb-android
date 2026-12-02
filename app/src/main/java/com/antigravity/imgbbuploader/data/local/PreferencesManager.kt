package com.antigravity.imgbbuploader.data.local

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("imgbb_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_DEFAULT_EXPIRATION = "default_expiration"
        private const val KEY_COPY_DIRECT_URL = "copy_direct_url"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        private const val KEY_DISMISSED_UPDATE_VERSION = "dismissed_update_version"
        private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
    }

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value.trim()).apply()

    var defaultExpirationSeconds: Long
        get() = prefs.getLong(KEY_DEFAULT_EXPIRATION, 0L)
        set(value) = prefs.edit().putLong(KEY_DEFAULT_EXPIRATION, value).apply()

    var copyDirectUrl: Boolean
        get() = prefs.getBoolean(KEY_COPY_DIRECT_URL, true)
        set(value) = prefs.edit().putBoolean(KEY_COPY_DIRECT_URL, value).apply()

    var lastUpdateCheckTime: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

    var dismissedUpdateVersion: String
        get() = prefs.getString(KEY_DISMISSED_UPDATE_VERSION, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DISMISSED_UPDATE_VERSION, value).apply()

    var lastNotifiedVersion: String
        get() = prefs.getString(KEY_LAST_NOTIFIED_VERSION, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, value).apply()

    fun hasApiKey(): Boolean = apiKey.isNotBlank()
}

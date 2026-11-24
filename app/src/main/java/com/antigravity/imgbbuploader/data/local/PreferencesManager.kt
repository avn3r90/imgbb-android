package com.antigravity.imgbbuploader.data.local

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("imgbb_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_DEFAULT_EXPIRATION = "default_expiration"
        private const val KEY_COPY_DIRECT_URL = "copy_direct_url"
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

    fun hasApiKey(): Boolean = apiKey.isNotBlank()
}

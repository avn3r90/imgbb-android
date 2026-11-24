package com.antigravity.imgbbuploader

import android.app.Application
import com.antigravity.imgbbuploader.data.local.AppDatabase
import com.antigravity.imgbbuploader.data.local.PreferencesManager
import com.antigravity.imgbbuploader.data.remote.ImgBBApiService

class ImgBBApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    val apiService: ImgBBApiService by lazy { ImgBBApiService() }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        preferencesManager = PreferencesManager(this)
    }
}

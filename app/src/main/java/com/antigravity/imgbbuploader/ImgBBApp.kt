package com.antigravity.imgbbuploader

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.antigravity.imgbbuploader.data.local.AppDatabase
import com.antigravity.imgbbuploader.data.local.PreferencesManager
import com.antigravity.imgbbuploader.data.remote.ImgBBApiService
import com.antigravity.imgbbuploader.data.remote.LitterboxApiService

class ImgBBApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    val apiService: ImgBBApiService by lazy { ImgBBApiService() }
    val litterboxService: LitterboxApiService by lazy { LitterboxApiService() }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        preferencesManager = PreferencesManager(this)

        // Setup Coil to decode video frame thumbnails
        val imageLoader = ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(imageLoader)
    }
}

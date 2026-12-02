package com.antigravity.imgbbuploader

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.Coil
import coil.ImageLoader
import coil.decode.VideoFrameDecoder
import com.antigravity.imgbbuploader.data.local.AppDatabase
import com.antigravity.imgbbuploader.data.local.PreferencesManager
import com.antigravity.imgbbuploader.data.remote.GofileApiService
import com.antigravity.imgbbuploader.data.remote.ImgBBApiService
import com.antigravity.imgbbuploader.worker.UpdateCheckWorker
import java.util.concurrent.TimeUnit

class ImgBBApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    val apiService: ImgBBApiService by lazy { ImgBBApiService() }
    val gofileService: GofileApiService by lazy { GofileApiService() }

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

        scheduleUpdateCheck()
    }

    private fun scheduleUpdateCheck() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            UpdateCheckWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}

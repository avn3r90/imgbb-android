package com.antigravity.imgbbuploader.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.imgbbuploader.BuildConfig
import com.antigravity.imgbbuploader.ImgBBApp
import com.antigravity.imgbbuploader.data.model.UploadedImage
import com.antigravity.imgbbuploader.data.remote.UpdateChecker
import com.antigravity.imgbbuploader.data.remote.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

sealed class UpdateDownloadState {
    object Idle : UpdateDownloadState()
    data class Downloading(val percent: Int) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState()
    data class Error(val message: String) : UpdateDownloadState()
}

sealed class UploadState {
    object Idle : UploadState()
    data class Uploading(
        val current: Int,
        val total: Int,
        val percent: Int = 0,
        val bytesUploaded: Long = 0L,
        val totalBytes: Long = 0L
    ) : UploadState()
    data class Success(
        val urls: List<String>,
        val isAlbum: Boolean = false,
        val itemCount: Int = urls.size
    ) : UploadState()
    data class Error(val message: String) : UploadState()
}

enum class FilterType(val label: String) {
    ALL("Wszystkie"),
    ACTIVE("Aktywne"),
    EXPIRED("Wygasłe")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ImgBBApp
    private val dao = app.database.imageDao()
    private val prefs = app.preferencesManager
    private val apiService = app.apiService
    private val gofileService = app.gofileService
    private val updateChecker = UpdateChecker()

    val allImages: StateFlow<List<UploadedImage>> = dao.getAllImages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sharedUris = MutableStateFlow<List<Uri>>(emptyList())
    val sharedUris: StateFlow<List<Uri>> = _sharedUris.asStateFlow()

    private val _isVideoBatch = MutableStateFlow(false)
    val isVideoBatch: StateFlow<Boolean> = _isVideoBatch.asStateFlow()

    private val _uploadState = MutableStateFlow<UploadState>(UploadState.Idle)
    val uploadState: StateFlow<UploadState> = _uploadState.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _filter = MutableStateFlow(FilterType.ACTIVE)
    val filter: StateFlow<FilterType> = _filter.asStateFlow()

    private val _apiKey = MutableStateFlow(prefs.apiKey)
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _defaultExpiration = MutableStateFlow(prefs.defaultExpirationSeconds)
    val defaultExpiration: StateFlow<Long> = _defaultExpiration.asStateFlow()

    private val _reuploadTargets = MutableStateFlow<List<UploadedImage>?>(null)
    val reuploadTargets: StateFlow<List<UploadedImage>?> = _reuploadTargets.asStateFlow()

    private val _currentTime = MutableStateFlow(System.currentTimeMillis())
    val currentTime: StateFlow<Long> = _currentTime.asStateFlow()

    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

    init {
        checkForUpdates(force = false)
        viewModelScope.launch {
            allImages.collect { images ->
                cleanupOldExpiredImages(images)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                val now = System.currentTimeMillis()
                _currentTime.value = now
                cleanupOldExpiredImages(allImages.value)
            }
        }
    }

    private suspend fun cleanupOldExpiredImages(images: List<UploadedImage>) {
        if (images.isEmpty()) return
        val now = System.currentTimeMillis()
        val sevenDaysMillis = TimeUnit.DAYS.toMillis(7)
        val expiredIds = images
            .filter { it.isExpiredOlderThan(sevenDaysMillis, now) }
            .map { it.id }
        if (expiredIds.isNotEmpty()) {
            dao.deleteImagesByIds(expiredIds)
        }
    }

    fun isVideoUri(uri: Uri, intentType: String? = null): Boolean {
        // 1. Check intent type hint
        if (intentType?.startsWith("video/") == true) return true

        // 2. Check contentResolver mime type
        val type = try {
            app.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        if (type?.startsWith("video/") == true) return true

        // 3. Check filename extension from OpenableColumns
        var fileName = uri.lastPathSegment ?: ""
        try {
            app.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex != -1) {
                    val name = cursor.getString(nameIndex)
                    if (!name.isNullOrBlank()) fileName = name
                }
            }
        } catch (_: Exception) {}

        val lower = fileName.lowercase()
        val videoExtensions = listOf(".mp4", ".mov", ".mkv", ".webm", ".3gp", ".avi", ".ts", ".m4v", ".flv", ".wmv")
        return videoExtensions.any { lower.endsWith(it) }
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type

        when (action) {
            Intent.ACTION_SEND -> {
                val uri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    _sharedUris.value = listOf(uri)
                    _isVideoBatch.value = isVideoUri(uri, type)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    _sharedUris.value = uris
                    _isVideoBatch.value = uris.any { isVideoUri(it, type) }
                }
            }
        }
    }

    fun setExplicitPickedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _sharedUris.value = uris
        _isVideoBatch.value = uris.any { isVideoUri(it) }
    }

    fun dismissShareDialog() {
        _sharedUris.value = emptyList()
        _uploadState.value = UploadState.Idle
        _isVideoBatch.value = false
    }

    fun setReuploadTargets(images: List<UploadedImage>?) {
        _reuploadTargets.value = images
    }

    fun startUpload(expirationSeconds: Long, asGofileAlbum: Boolean = false) {
        val uris = _sharedUris.value
        if (uris.isEmpty()) return

        val isVideo = _isVideoBatch.value

        if (!isVideo && !asGofileAlbum && prefs.apiKey.isBlank()) {
            _uploadState.value = UploadState.Error("Brak klucza API! Skonfiguruj go w ustawieniach.")
            return
        }

        viewModelScope.launch {
            val total = uris.size
            val uploadedMedia = mutableListOf<UploadedImage>()
            val copiedUrls = mutableListOf<String>()

            if (asGofileAlbum && !isVideo) {
                val albumResult = gofileService.uploadAlbum(app, uris) { current, totalCount, bytes, totalBytes, pct ->
                    _uploadState.value = UploadState.Uploading(
                        current = current,
                        total = totalCount,
                        percent = pct,
                        bytesUploaded = bytes,
                        totalBytes = totalBytes
                    )
                }

                albumResult.onSuccess { albumUrl ->
                    val code = albumUrl.substringAfterLast('/')
                    val item = UploadedImage(
                        remoteId = code,
                        url = albumUrl,
                        viewerUrl = albumUrl,
                        deleteUrl = null,
                        thumbUrl = null,
                        title = "Album ($total zdjęć) • $code",
                        uploadTimestamp = System.currentTimeMillis(),
                        expirationSeconds = expirationSeconds,
                        localUri = uris.first().toString(),
                        isVideo = false
                    )
                    uploadedMedia.add(item)
                    copiedUrls.add(albumUrl)
                }.onFailure { error ->
                    _uploadState.value = UploadState.Error(
                        "Błąd tworzenia albumu Gofile: ${error.localizedMessage}"
                    )
                    return@launch
                }

                dao.insertImages(uploadedMedia)
                withContext(Dispatchers.Main) {
                    copyToClipboard(copiedUrls)
                    Toast.makeText(
                        app,
                        "Utworzono album ($total zdjęć) i skopiowano 1 wspólny link!",
                        Toast.LENGTH_LONG
                    ).show()
                }
                _uploadState.value = UploadState.Success(
                    urls = copiedUrls,
                    isAlbum = true,
                    itemCount = total
                )
                _sharedUris.value = emptyList()
                _isVideoBatch.value = false
                return@launch
            }

            for ((index, uri) in uris.withIndex()) {
                val itemIsVideo = isVideoUri(uri)

                _uploadState.value = UploadState.Uploading(
                    current = index + 1,
                    total = total,
                    percent = 0,
                    bytesUploaded = 0L,
                    totalBytes = 0L
                )

                if (itemIsVideo) {
                    val result = gofileService.uploadVideo(app, uri) { bytes, totalBytes, pct ->
                        _uploadState.value = UploadState.Uploading(
                            current = index + 1,
                            total = total,
                            percent = pct,
                            bytesUploaded = bytes,
                            totalBytes = totalBytes
                        )
                    }

                    result.onSuccess { videoUrl ->
                        val item = UploadedImage(
                            remoteId = videoUrl.substringAfterLast('/'),
                            url = videoUrl,
                            viewerUrl = videoUrl,
                            deleteUrl = null,
                            thumbUrl = null,
                            title = videoUrl.substringAfterLast('/'),
                            uploadTimestamp = System.currentTimeMillis(),
                            expirationSeconds = expirationSeconds,
                            localUri = uri.toString(),
                            isVideo = true
                        )
                        uploadedMedia.add(item)
                        copiedUrls.add(videoUrl)
                    }.onFailure { error ->
                        _uploadState.value = UploadState.Error(
                            "Błąd wysyłania do Gofile (${index + 1}/$total): ${error.localizedMessage}"
                        )
                        return@launch
                    }
                } else {
                    val result = apiService.uploadImage(
                        context = app,
                        uri = uri,
                        apiKey = prefs.apiKey,
                        expirationSeconds = expirationSeconds
                    ) { bytes, totalBytes, pct ->
                        _uploadState.value = UploadState.Uploading(
                            current = index + 1,
                            total = total,
                            percent = pct,
                            bytesUploaded = bytes,
                            totalBytes = totalBytes
                        )
                    }

                    result.onSuccess { data ->
                        val chosenUrl = if (prefs.copyDirectUrl) data.url else (data.urlViewer ?: data.url)
                        val img = UploadedImage(
                            remoteId = data.id,
                            url = data.url,
                            viewerUrl = data.urlViewer,
                            deleteUrl = data.deleteUrl,
                            thumbUrl = data.thumb?.url ?: data.url,
                            title = data.title,
                            uploadTimestamp = System.currentTimeMillis(),
                            expirationSeconds = expirationSeconds,
                            localUri = uri.toString(),
                            isVideo = false
                        )
                        uploadedMedia.add(img)
                        copiedUrls.add(chosenUrl)
                    }.onFailure { error ->
                        _uploadState.value = UploadState.Error(
                            "Błąd przy zdjęciu ${index + 1}: ${error.localizedMessage}"
                        )
                        return@launch
                    }
                }
            }

            // Save to DB
            dao.insertImages(uploadedMedia)

            // Copy to clipboard
            withContext(Dispatchers.Main) {
                copyToClipboard(copiedUrls)
                val msg = if (copiedUrls.size == 1) {
                    "Wysłano i skopiowano 1 link do schowka!"
                } else {
                    "Wysłano i skopiowano ${copiedUrls.size} linków do schowka!"
                }
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            }

            _uploadState.value = UploadState.Success(copiedUrls)
            _sharedUris.value = emptyList()
            _isVideoBatch.value = false
        }
    }

    fun startReupload(images: List<UploadedImage>, expirationSeconds: Long) {
        viewModelScope.launch {
            val total = images.size
            val updatedImages = mutableListOf<UploadedImage>()
            val copiedUrls = mutableListOf<String>()

            for ((index, oldMedia) in images.withIndex()) {
                _uploadState.value = UploadState.Uploading(
                    current = index + 1,
                    total = total,
                    percent = 0,
                    bytesUploaded = 0L,
                    totalBytes = 0L
                )

                if (oldMedia.isVideo) {
                    val result = gofileService.reuploadVideoFromUrlOrLocal(app, oldMedia) { bytes, totalBytes, pct ->
                        _uploadState.value = UploadState.Uploading(
                            current = index + 1,
                            total = total,
                            percent = pct,
                            bytesUploaded = bytes,
                            totalBytes = totalBytes
                        )
                    }

                    result.onSuccess { newUrl ->
                        val newMedia = oldMedia.copy(
                            remoteId = newUrl.substringAfterLast('/'),
                            url = newUrl,
                            viewerUrl = newUrl,
                            uploadTimestamp = System.currentTimeMillis(),
                            expirationSeconds = expirationSeconds
                        )
                        updatedImages.add(newMedia)
                        copiedUrls.add(newUrl)
                    }.onFailure { error ->
                        _uploadState.value = UploadState.Error("Błąd odświeżania wideo: ${error.localizedMessage}")
                        return@launch
                    }
                } else {
                    if (prefs.apiKey.isBlank()) {
                        _uploadState.value = UploadState.Error("Brak klucza API! Skonfiguruj go w ustawieniach.")
                        return@launch
                    }

                    val bytesResult = apiService.getImageBytesForReupload(app, oldMedia)
                    if (bytesResult.isFailure) {
                        _uploadState.value = UploadState.Error(
                            "Nie udało się pobrać zdjęcia: ${bytesResult.exceptionOrNull()?.localizedMessage}"
                        )
                        return@launch
                    }

                    val (imageBytes, mimeType) = bytesResult.getOrThrow()

                    val uploadResult = apiService.uploadImageBytes(
                        apiKey = prefs.apiKey,
                        imageBytes = imageBytes,
                        mimeType = mimeType,
                        expirationSeconds = expirationSeconds
                    ) { bytes, totalBytes, pct ->
                        _uploadState.value = UploadState.Uploading(
                            current = index + 1,
                            total = total,
                            percent = pct,
                            bytesUploaded = bytes,
                            totalBytes = totalBytes
                        )
                    }

                    uploadResult.onSuccess { data ->
                        val chosenUrl = if (prefs.copyDirectUrl) data.url else (data.urlViewer ?: data.url)
                        val newImg = oldMedia.copy(
                            remoteId = data.id,
                            url = data.url,
                            viewerUrl = data.urlViewer,
                            deleteUrl = data.deleteUrl,
                            thumbUrl = data.thumb?.url ?: data.url,
                            title = data.title,
                            uploadTimestamp = System.currentTimeMillis(),
                            expirationSeconds = expirationSeconds
                        )
                        updatedImages.add(newImg)
                        copiedUrls.add(chosenUrl)
                    }.onFailure { error ->
                        _uploadState.value = UploadState.Error("Błąd wysyłania: ${error.localizedMessage}")
                        return@launch
                    }
                }
            }

            // Update in DB
            dao.insertImages(updatedImages)

            withContext(Dispatchers.Main) {
                copyToClipboard(copiedUrls)
                val msg = if (copiedUrls.size == 1) {
                    "Odświeżono plik i skopiowano nowy link!"
                } else {
                    "Odświeżono ${copiedUrls.size} plików i skopiowano nowe linki!"
                }
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            }

            _uploadState.value = UploadState.Success(copiedUrls)
            _reuploadTargets.value = null
            clearSelection()
        }
    }

    fun copyToClipboard(urls: List<String>) {
        if (urls.isEmpty()) return
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = urls.joinToString("\n")
        val clip = ClipData.newPlainText("Linki", text)
        clipboard.setPrimaryClip(clip)
    }

    fun copySingle(url: String) {
        copyToClipboard(listOf(url))
        Toast.makeText(app, "Skopiowano link do schowka", Toast.LENGTH_SHORT).show()
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value.toMutableSet()
        if (current.contains(id)) {
            current.remove(id)
        } else {
            current.add(id)
        }
        _selectedIds.value = current
    }

    fun selectAll(images: List<UploadedImage>) {
        _selectedIds.value = images.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun copySelected() {
        val selected = _selectedIds.value
        val all = allImages.value
        val urlsToCopy = all.filter { it.id in selected }.map {
            if (prefs.copyDirectUrl) it.url else (it.viewerUrl ?: it.url)
        }
        copyToClipboard(urlsToCopy)
        val count = urlsToCopy.size
        Toast.makeText(app, "Skopiowano $count ${if (count == 1) "link" else "linków"}!", Toast.LENGTH_SHORT).show()
        clearSelection()
    }

    fun deleteSelected() {
        val idsToDelete = _selectedIds.value.toList()
        viewModelScope.launch {
            dao.deleteImagesByIds(idsToDelete)
            clearSelection()
        }
    }

    fun deleteSingle(image: UploadedImage) {
        viewModelScope.launch {
            dao.deleteImage(image)
        }
    }

    fun setFilter(filterType: FilterType) {
        _filter.value = filterType
    }

    fun saveApiKey(newKey: String) {
        prefs.apiKey = newKey
        _apiKey.value = newKey
    }

    fun saveDefaultExpiration(seconds: Long) {
        prefs.defaultExpirationSeconds = seconds
        _defaultExpiration.value = seconds
    }

    fun saveCopyDirectUrl(direct: Boolean) {
        prefs.copyDirectUrl = direct
    }

    fun isCopyDirectUrl(): Boolean = prefs.copyDirectUrl

    fun checkForUpdates(force: Boolean = false) {
        val now = System.currentTimeMillis()
        val sixHoursMillis = TimeUnit.HOURS.toMillis(6)
        if (!force && (now - prefs.lastUpdateCheckTime) < sixHoursMillis) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val update = updateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            prefs.lastUpdateCheckTime = System.currentTimeMillis()

            if (update != null) {
                if (force || update.version != prefs.dismissedUpdateVersion) {
                    _availableUpdate.value = update
                }
            } else if (force) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        app,
                        "Masz najnowszą wersję (v${BuildConfig.VERSION_NAME})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun dismissUpdate(version: String) {
        prefs.dismissedUpdateVersion = version
        _availableUpdate.value = null
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun downloadAndInstallUpdate(update: UpdateInfo) {
        val apkUrl = update.apkDownloadUrl ?: return
        if (_updateDownloadState.value is UpdateDownloadState.Downloading) return

        _updateDownloadState.value = UpdateDownloadState.Downloading(0)
        viewModelScope.launch(Dispatchers.IO) {
            val updatesDir = File(app.cacheDir, "updates")
            updatesDir.listFiles()?.forEach { it.delete() }
            val destFile = File(updatesDir, "imgbb-uploader-${update.version}.apk")

            val success = updateChecker.downloadApk(apkUrl, destFile) { percent ->
                _updateDownloadState.value = UpdateDownloadState.Downloading(percent)
            }

            if (success && destFile.exists()) {
                _updateDownloadState.value = UpdateDownloadState.ReadyToInstall(destFile)
            } else {
                _updateDownloadState.value = UpdateDownloadState.Error("Nie udało się pobrać aktualizacji.")
            }
        }
    }

    fun resetUpdateDownloadState() {
        _updateDownloadState.value = UpdateDownloadState.Idle
    }
}

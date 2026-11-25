package com.antigravity.imgbbuploader.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.imgbbuploader.ImgBBApp
import com.antigravity.imgbbuploader.data.model.UploadedImage
import com.antigravity.imgbbuploader.data.model.VideoExpirationOption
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

sealed class UploadState {
    object Idle : UploadState()
    data class Uploading(val current: Int, val total: Int) : UploadState()
    data class Success(val urls: List<String>) : UploadState()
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
    private val litterboxService = app.litterboxService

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

    private val _filter = MutableStateFlow(FilterType.ALL)
    val filter: StateFlow<FilterType> = _filter.asStateFlow()

    private val _apiKey = MutableStateFlow(prefs.apiKey)
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _defaultExpiration = MutableStateFlow(prefs.defaultExpirationSeconds)
    val defaultExpiration: StateFlow<Long> = _defaultExpiration.asStateFlow()

    // Holds images/videos queued for re-upload expiration selection
    private val _reuploadTargets = MutableStateFlow<List<UploadedImage>?>(null)
    val reuploadTargets: StateFlow<List<UploadedImage>?> = _reuploadTargets.asStateFlow()

    // Clock ticker for updating countdown timers live
    private val _currentTime = MutableStateFlow(System.currentTimeMillis())
    val currentTime: StateFlow<Long> = _currentTime.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(10_000) // update every 10 seconds
                _currentTime.value = System.currentTimeMillis()
            }
        }
    }

    private fun isVideoUri(uri: Uri): Boolean {
        val type = app.contentResolver.getType(uri)
        return type?.startsWith("video/") == true
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type

        if (type?.startsWith("image/") == true || type?.startsWith("video/") == true) {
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
                        _isVideoBatch.value = isVideoUri(uri)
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
                        _isVideoBatch.value = uris.any { isVideoUri(it) }
                    }
                }
            }
        }
    }

    fun dismissShareDialog() {
        _sharedUris.value = emptyList()
        _uploadState.value = UploadState.Idle
        _isVideoBatch.value = false
    }

    fun setReuploadTargets(images: List<UploadedImage>?) {
        _reuploadTargets.value = images
    }

    fun startUpload(expirationSeconds: Long) {
        val uris = _sharedUris.value
        if (uris.isEmpty()) return

        val isVideo = _isVideoBatch.value

        if (!isVideo && prefs.apiKey.isBlank()) {
            _uploadState.value = UploadState.Error("Brak klucza API! Skonfiguruj go w ustawieniach.")
            return
        }

        viewModelScope.launch {
            val total = uris.size
            val uploadedMedia = mutableListOf<UploadedImage>()
            val copiedUrls = mutableListOf<String>()

            for ((index, uri) in uris.withIndex()) {
                _uploadState.value = UploadState.Uploading(current = index + 1, total = total)

                val itemIsVideo = isVideoUri(uri)

                if (itemIsVideo) {
                    val timeParam = VideoExpirationOption.toParam(expirationSeconds)
                    val result = litterboxService.uploadVideo(app, uri, timeParam)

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
                        _uploadState.value = UploadState.Error("Błąd wysyłania wideo ${index + 1}: ${error.localizedMessage}")
                        return@launch
                    }
                } else {
                    val result = apiService.uploadImage(
                        context = app,
                        uri = uri,
                        apiKey = prefs.apiKey,
                        expirationSeconds = expirationSeconds
                    )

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
                        _uploadState.value = UploadState.Error("Błąd przy zdjęciu ${index + 1}: ${error.localizedMessage}")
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
                _uploadState.value = UploadState.Uploading(current = index + 1, total = total)

                if (oldMedia.isVideo) {
                    val timeParam = VideoExpirationOption.toParam(expirationSeconds)
                    val result = litterboxService.reuploadVideoFromUrlOrLocal(app, oldMedia, timeParam)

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
                    )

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
}

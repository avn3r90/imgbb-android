package com.antigravity.imgbbuploader

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.antigravity.imgbbuploader.ui.MainViewModel
import com.antigravity.imgbbuploader.ui.UploadState
import com.antigravity.imgbbuploader.ui.components.ApiKeyDialog
import com.antigravity.imgbbuploader.ui.screens.UploadDialog
import com.antigravity.imgbbuploader.ui.theme.ImgBBUploaderTheme

class ShareUploadActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.handleIntent(intent)

        setContent {
            ImgBBUploaderTheme {
                val sharedUris by viewModel.sharedUris.collectAsState()
                val isVideoBatch by viewModel.isVideoBatch.collectAsState()
                val uploadState by viewModel.uploadState.collectAsState()
                val apiKey by viewModel.apiKey.collectAsState()
                val defaultExpiration by viewModel.defaultExpiration.collectAsState()

                var copyDirectUrl by remember { mutableStateOf(viewModel.isCopyDirectUrl()) }
                var showApiKeyPrompt by remember { mutableStateOf(false) }

                LaunchedEffect(sharedUris, uploadState) {
                    if (sharedUris.isEmpty() && uploadState is UploadState.Idle) {
                        finish()
                    }
                }

                if (sharedUris.isNotEmpty() || uploadState !is UploadState.Idle) {
                    UploadDialog(
                        uris = sharedUris,
                        isVideo = isVideoBatch,
                        uploadState = uploadState,
                        hasApiKey = apiKey.isNotBlank(),
                        defaultExpiration = defaultExpiration,
                        copyDirectUrl = copyDirectUrl,
                        onCopyDirectUrlChanged = {
                            copyDirectUrl = it
                            viewModel.saveCopyDirectUrl(it)
                        },
                        onUploadClicked = { expirationSec, asAlbum ->
                            viewModel.startUpload(expirationSec, asAlbum)
                        },
                        onRequestApiKey = {
                            showApiKeyPrompt = true
                        },
                        onDismiss = {
                            viewModel.dismissShareDialog()
                            finish()
                        }
                    )
                }

                if (showApiKeyPrompt) {
                    ApiKeyDialog(
                        currentKey = apiKey,
                        onDismiss = { showApiKeyPrompt = false },
                        onSave = { newKey ->
                            viewModel.saveApiKey(newKey)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIntent(intent)
    }
}

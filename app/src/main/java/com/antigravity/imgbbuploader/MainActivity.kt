package com.antigravity.imgbbuploader

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.antigravity.imgbbuploader.ui.MainViewModel
import com.antigravity.imgbbuploader.ui.UploadState
import com.antigravity.imgbbuploader.ui.components.ApiKeyDialog
import com.antigravity.imgbbuploader.ui.screens.HistoryScreen
import com.antigravity.imgbbuploader.ui.screens.UploadDialog
import com.antigravity.imgbbuploader.ui.theme.ImgBBUploaderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Handle initial intent if app was opened via "Share"
        viewModel.handleIntent(intent)

        setContent {
            ImgBBUploaderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val sharedUris by viewModel.sharedUris.collectAsState()
                    val isVideoBatch by viewModel.isVideoBatch.collectAsState()
                    val uploadState by viewModel.uploadState.collectAsState()
                    val apiKey by viewModel.apiKey.collectAsState()
                    val defaultExpiration by viewModel.defaultExpiration.collectAsState()

                    var copyDirectUrl by remember { mutableStateOf(viewModel.isCopyDirectUrl()) }
                    var showApiKeyPrompt by remember { mutableStateOf(false) }

                    // Main history dashboard
                    HistoryScreen(
                        viewModel = viewModel,
                        onImagesPicked = { uris ->
                            // When user picks media manually inside the app
                            val firstMime = uris.firstOrNull()?.let { contentResolver.getType(it) } ?: ""
                            val isVideo = firstMime.startsWith("video/")
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND_MULTIPLE
                                type = if (isVideo) "video/*" else "image/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                            }
                            viewModel.handleIntent(sendIntent)
                        }
                    )

                    // Upload dialog shown when images or videos are shared or picked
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
                            onUploadClicked = { expirationSec ->
                                viewModel.startUpload(expirationSec)
                            },
                            onRequestApiKey = {
                                showApiKeyPrompt = true
                            },
                            onDismiss = {
                                viewModel.dismissShareDialog()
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIntent(intent)
    }
}

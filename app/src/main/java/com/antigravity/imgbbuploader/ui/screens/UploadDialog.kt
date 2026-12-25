package com.antigravity.imgbbuploader.ui.screens

import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.antigravity.imgbbuploader.data.model.ExpirationOption
import com.antigravity.imgbbuploader.data.model.VideoExpirationOption
import com.antigravity.imgbbuploader.ui.UploadState
import com.antigravity.imgbbuploader.ui.components.ExpirationPicker
import com.antigravity.imgbbuploader.ui.components.VideoExpirationPicker
import java.util.Locale

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

@Composable
fun UploadDialog(
    uris: List<Uri>,
    isVideo: Boolean,
    uploadState: UploadState,
    hasApiKey: Boolean,
    defaultExpiration: Long,
    copyDirectUrl: Boolean,
    onCopyDirectUrlChanged: (Boolean) -> Unit,
    onUploadClicked: (Long, Boolean) -> Unit,
    onRequestApiKey: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedImgOption by remember {
        mutableStateOf(ExpirationOption.fromSeconds(defaultExpiration))
    }
    var selectedVideoOption by remember {
        mutableStateOf(VideoExpirationOption.fromSeconds(defaultExpiration))
    }
    val canChooseAlbum = uris.size > 1 && !isVideo
    var useGofileAlbum by remember(uris, isVideo, hasApiKey) {
        mutableStateOf(canChooseAlbum && !hasApiKey)
    }

    AlertDialog(
        onDismissRequest = {
            if (uploadState !is UploadState.Uploading) {
                onDismiss()
            }
        },
        icon = {
            Icon(
                imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.CloudUpload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isVideo) {
                    "Wysyłanie do Gofile.io (${uris.size} ${if (uris.size == 1) "wideo" else "filmów"})"
                } else if (useGofileAlbum && canChooseAlbum) {
                    "Album Gofile.io (${uris.size} zdjęć)"
                } else if (uris.isNotEmpty()) {
                    "Wysyłanie do ImgBB (${uris.size} ${if (uris.size == 1) "zdjęcie" else "zdjęć"})"
                } else {
                    "Wysyłanie multimediów"
                },
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column {
                when (uploadState) {
                    is UploadState.Idle -> {
                        if (isVideo) {
                            Text(
                                text = "Wykryto pliki wideo. Zostaną wysłane do serwisu Gofile.io (bez logowania ani klucza API, bez limitu rozmiaru).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            VideoExpirationPicker(
                                selectedOption = selectedVideoOption,
                                onOptionSelected = { selectedVideoOption = it }
                            )
                        } else {
                            if (canChooseAlbum) {
                                Text(
                                    text = "Jak wysłać te zdjęcia?",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                ServiceChoiceRow(
                                    selected = !useGofileAlbum,
                                    title = "ImgBB — osobne linki",
                                    subtitle = "1 zdjęcie = 1 osobny link (wybór czasu wygaśnięcia)",
                                    onClick = { useGofileAlbum = false }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ServiceChoiceRow(
                                    selected = useGofileAlbum,
                                    title = "Gofile.io — 1 link do albumu",
                                    subtitle = "Wszystkie ${uris.size} zdjęć w jednym albumie (bez klucza API)",
                                    onClick = { useGofileAlbum = true }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (useGofileAlbum && canChooseAlbum) {
                                VideoExpirationPicker(
                                    selectedOption = selectedVideoOption,
                                    onOptionSelected = { selectedVideoOption = it }
                                )
                            } else if (!hasApiKey) {
                                Text(
                                    text = "Uwaga: Nie skonfigurowano jeszcze klucza API ImgBB!",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = onRequestApiKey,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Wprowadź klucz API")
                                }
                            } else {
                                ExpirationPicker(
                                    selectedOption = selectedImgOption,
                                    onOptionSelected = { selectedImgOption = it }
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = copyDirectUrl,
                                        onCheckedChange = onCopyDirectUrlChanged
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Kopiuj bezpośredni link (.jpg / .png)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    is UploadState.Uploading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            val sizeText = if (uploadState.totalBytes > 0) {
                                " (${formatBytes(uploadState.bytesUploaded)} / ${formatBytes(uploadState.totalBytes)})"
                            } else {
                                ""
                            }

                            Text(
                                text = "Wysyłanie ${uploadState.current} z ${uploadState.total}: ${uploadState.percent}%$sizeText",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { uploadState.percent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    is UploadState.Error -> {
                        Text(
                            text = "Wystąpił błąd:\n${uploadState.message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is UploadState.Success -> {
                        val successMsg = if (uploadState.isAlbum) {
                            "Gotowe! Utworzono album z ${uploadState.itemCount} zdjęć i skopiowano 1 wspólny link do schowka."
                        } else {
                            "Gotowe! Wysłano ${uploadState.urls.size} ${if (isVideo) "wideo" else "zdjęć"} i automatycznie skopiowano linki do schowka."
                        }
                        Text(
                            text = successMsg,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (uploadState) {
                is UploadState.Idle -> {
                    val albumActive = useGofileAlbum && canChooseAlbum
                    if (isVideo || albumActive || hasApiKey) {
                        Button(
                            onClick = {
                                val seconds = if (isVideo || albumActive) {
                                    selectedVideoOption.seconds
                                } else {
                                    selectedImgOption.seconds
                                }
                                onUploadClicked(seconds, albumActive)
                            }
                        ) {
                            Text(if (albumActive) "Wyślij album (1 link)" else "Wyślij i kopiuj linki")
                        }
                    }
                }
                is UploadState.Error -> {
                    val albumActive = useGofileAlbum && canChooseAlbum
                    Button(
                        onClick = {
                            val seconds = if (isVideo || albumActive) {
                                selectedVideoOption.seconds
                            } else {
                                selectedImgOption.seconds
                            }
                            onUploadClicked(seconds, albumActive)
                        }
                    ) {
                        Text("Spróbuj ponownie")
                    }
                }
                is UploadState.Success -> {
                    Button(onClick = onDismiss) {
                        Text("Zamknij")
                    }
                }
                is UploadState.Uploading -> {}
            }
        },
        dismissButton = {
            if (uploadState !is UploadState.Uploading && uploadState !is UploadState.Success) {
                OutlinedButton(onClick = onDismiss) {
                    Text("Anuluj")
                }
            }
        }
    )
}

@Composable
private fun ServiceChoiceRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

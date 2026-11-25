package com.antigravity.imgbbuploader.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.antigravity.imgbbuploader.data.model.ExpirationOption
import com.antigravity.imgbbuploader.data.model.UploadedImage
import com.antigravity.imgbbuploader.data.model.VideoExpirationOption

@Composable
fun ReuploadDialog(
    images: List<UploadedImage>,
    defaultExpiration: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isVideo = images.any { it.isVideo }

    var selectedImgOption by remember {
        mutableStateOf(ExpirationOption.fromSeconds(defaultExpiration))
    }
    var selectedVideoOption by remember {
        mutableStateOf(VideoExpirationOption.fromSeconds(defaultExpiration))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (images.size == 1) {
                    if (isVideo) "Odśwież ważność wideo" else "Odśwież ważność zdjęcia"
                } else {
                    "Odśwież ważność (${images.size} ${if (isVideo) "plików wideo" else "zdjęć"})"
                }
            )
        },
        text = {
            Column {
                Text(
                    text = if (isVideo) {
                        "Wideo zostanie ponownie wysłane do Litterbox z nowym czasem ważności, a nowy link trafi do schowka."
                    } else {
                        "Zdjęcie zostanie ponownie wysłane do ImgBB z nowym czasem ważności, a nowy link trafi do schowka."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (isVideo) {
                    VideoExpirationPicker(
                        selectedOption = selectedVideoOption,
                        onOptionSelected = { selectedVideoOption = it }
                    )
                } else {
                    ExpirationPicker(
                        selectedOption = selectedImgOption,
                        onOptionSelected = { selectedImgOption = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val seconds = if (isVideo) selectedVideoOption.seconds else selectedImgOption.seconds
                    onConfirm(seconds)
                }
            ) {
                Text("Odśwież i kopiuj link")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}

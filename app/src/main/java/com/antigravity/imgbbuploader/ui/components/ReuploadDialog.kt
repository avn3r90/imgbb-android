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

@Composable
fun ReuploadDialog(
    images: List<UploadedImage>,
    defaultExpiration: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedOption by remember {
        mutableStateOf(ExpirationOption.fromSeconds(defaultExpiration))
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
                    "Odśwież ważność zdjęcia"
                } else {
                    "Odśwież ważność (${images.size} zdjęć)"
                }
            )
        },
        text = {
            Column {
                Text(
                    text = "Zdjęcie zostanie ponownie wysłane do ImgBB z nowo wybranym czasem ważności, a zaktualizowany link trafi do Twojego schowka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                ExpirationPicker(
                    selectedOption = selectedOption,
                    onOptionSelected = { selectedOption = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedOption.seconds) }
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

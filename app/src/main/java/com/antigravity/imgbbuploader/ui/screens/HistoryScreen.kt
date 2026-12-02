package com.antigravity.imgbbuploader.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.antigravity.imgbbuploader.ui.FilterType
import com.antigravity.imgbbuploader.ui.MainViewModel
import com.antigravity.imgbbuploader.ui.components.ApiKeyDialog
import com.antigravity.imgbbuploader.ui.components.ImageCard
import com.antigravity.imgbbuploader.ui.components.ReuploadDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    onImagesPicked: (List<Uri>) -> Unit
) {
    val allImages by viewModel.allImages.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val defaultExpiration by viewModel.defaultExpiration.collectAsState()
    val reuploadTargets by viewModel.reuploadTargets.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val context = LocalContext.current

    var showApiKeyDialog by remember { mutableStateOf(false) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImagesPicked(uris)
        }
    }

    val filteredImages = when (filter) {
        FilterType.ALL -> allImages
        FilterType.ACTIVE -> allImages.filter { !it.isExpired() }
        FilterType.EXPIRED -> allImages.filter { it.isExpired() }
    }

    val isSelectionMode = selectedIds.isNotEmpty()
    val areAllFilteredSelected = filteredImages.isNotEmpty() && filteredImages.all { selectedIds.contains(it.id) }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = { Text("Zaznaczono: ${selectedIds.size}") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Anuluj zaznaczenie")
                        }
                    },
                    actions = {
                        // Select all / toggle all
                        IconButton(onClick = {
                            if (areAllFilteredSelected) {
                                viewModel.clearSelection()
                            } else {
                                viewModel.selectAll(filteredImages)
                            }
                        }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Zaznacz/Odznacz wszystko")
                        }
                        // Reupload selected
                        IconButton(onClick = {
                            val targets = filteredImages.filter { selectedIds.contains(it.id) }
                            viewModel.setReuploadTargets(targets)
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Odśwież ważność zaznaczonych")
                        }
                        // Copy selected
                        IconButton(onClick = { viewModel.copySelected() }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Kopiuj linki zaznaczonych")
                        }
                        // Delete selected
                        IconButton(onClick = { viewModel.deleteSelected() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Usuń zaznaczone")
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = { Text("ImgBB Uploader") },
                    actions = {
                        if (filteredImages.isNotEmpty()) {
                            IconButton(onClick = { viewModel.selectAll(filteredImages) }) {
                                Icon(Icons.Default.SelectAll, contentDescription = "Zaznacz wszystko")
                            }
                        }
                        IconButton(onClick = { showApiKeyDialog = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Ustawienia API")
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    mediaPickerLauncher.launch(
                        PickVisualMediaRequest(PickVisualMedia.ImageAndVideo)
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Wybierz zdjęcia lub wideo")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterType.entries.forEach { f ->
                    val count = when (f) {
                        FilterType.ALL -> allImages.size
                        FilterType.ACTIVE -> allImages.count { !it.isExpired() }
                        FilterType.EXPIRED -> allImages.count { it.isExpired() }
                    }
                    FilterChip(
                        selected = (filter == f),
                        onClick = { viewModel.setFilter(f) },
                        label = { Text("${f.label} ($count)") }
                    )
                }
            }

            // Update available banner
            availableUpdate?.let { update ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dostępna aktualizacja v${update.version}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Nowa wersja na GitHubie",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        TextButton(onClick = { viewModel.dismissUpdate(update.version) }) {
                            Text("Pomiń")
                        }
                        Button(
                            onClick = {
                                val targetUrl = update.apkDownloadUrl ?: update.releaseUrl
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Pobierz")
                        }
                    }
                }
            }

            // Quick "Select all" row when items exist
            if (filteredImages.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (areAllFilteredSelected) {
                                viewModel.clearSelection()
                            } else {
                                viewModel.selectAll(filteredImages)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = areAllFilteredSelected,
                        onCheckedChange = { checked ->
                            if (checked) {
                                viewModel.selectAll(filteredImages)
                            } else {
                                viewModel.clearSelection()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (areAllFilteredSelected) "Odznacz wszystkie" else "Zaznacz wszystkie (${filteredImages.size})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (filteredImages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (allImages.isEmpty()) {
                                "Brak wysłanych zdjęć.\nUdostępnij zdjęcia z dowolnej galerii lub kliknij '+' poniżej."
                            } else {
                                "Brak zdjęć w tej kategorii."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = filteredImages,
                        key = { it.id }
                    ) { image ->
                        ImageCard(
                            image = image,
                            isSelected = selectedIds.contains(image.id),
                            onToggleSelect = { viewModel.toggleSelection(image.id) },
                            onCopy = { viewModel.copySingle(image.url) },
                            onReupload = { viewModel.setReuploadTargets(listOf(image)) },
                            onDelete = { viewModel.deleteSingle(image) }
                        )
                    }
                }
            }
        }
    }

    if (showApiKeyDialog) {
        ApiKeyDialog(
            currentKey = apiKey,
            onDismiss = { showApiKeyDialog = false },
            onSave = { newKey -> viewModel.saveApiKey(newKey) },
            onCheckUpdates = { viewModel.checkForUpdates(force = true) }
        )
    }

    // Reupload expiration selection dialog
    reuploadTargets?.let { targets ->
        ReuploadDialog(
            images = targets,
            defaultExpiration = defaultExpiration,
            onConfirm = { newExpirationSec ->
                viewModel.startReupload(targets, newExpirationSec)
            },
            onDismiss = {
                viewModel.setReuploadTargets(null)
            }
        )
    }
}

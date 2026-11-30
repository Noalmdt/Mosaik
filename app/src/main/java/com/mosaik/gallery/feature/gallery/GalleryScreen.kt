/*
 * Copyright 2026 Noa (Noalmdt)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.mosaik.gallery.feature.gallery

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.mosaik.gallery.domain.gallery.AlbumLabels
import com.mosaik.gallery.domain.gallery.categoryLabel
import com.mosaik.gallery.domain.model.MediaItem
import com.mosaik.gallery.domain.util.DateGrouping
import com.mosaik.gallery.feature.exif.ExifDialog
import com.mosaik.gallery.ui.ThumbnailImage
import com.mosaik.gallery.ui.minimumTouchTarget

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    modifier: Modifier = Modifier,
    onEdit: (MediaItem) -> Unit,
) {
    val context = LocalContext.current
    val pagingItems = viewModel.media.collectAsLazyPagingItems()
    val uiState by viewModel.uiState.collectAsState()
    var vaultCandidate by remember { mutableStateOf<MediaItem?>(null) }
    var trashCandidate by remember { mutableStateOf<MediaItem?>(null) }
    var exifCandidate by remember { mutableStateOf<MediaItem?>(null) }
    var videoCandidate by remember { mutableStateOf<MediaItem?>(null) }
    var pendingExifItem by remember { mutableStateOf<MediaItem?>(null) }
    var showVaultBatchDialog by remember { mutableStateOf(false) }
    var showTrashBatchDialog by remember { mutableStateOf(false) }

    val vaultDeleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.finishVaultMove(result.resultCode == Activity.RESULT_OK)
    }
    val trashDeleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.finishTrashMove(result.resultCode == Activity.RESULT_OK)
    }
    val vaultBatchDeleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.finishVaultBatchMove(result.resultCode == Activity.RESULT_OK)
    }
    val trashBatchDeleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.finishTrashBatchMove(result.resultCode == Activity.RESULT_OK)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> viewModel.exportCopies(uri) }
    val mediaLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        pendingExifItem?.let { exifCandidate = it }
        pendingExifItem = null
        if (!granted) {
            Toast.makeText(
                context,
                "Position GPS absente : autorisation « Localisation des médias » refusée.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun openExif(item: MediaItem) {
        val locationGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_MEDIA_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        if (locationGranted) {
            exifCandidate = item
        } else {
            pendingExifItem = item
            mediaLocationLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
        }
    }

    val pendingVaultMove = uiState.pendingVaultMove
    LaunchedEffect(pendingVaultMove?.id) {
        if (pendingVaultMove == null) return@LaunchedEffect
        val sender = pendingVaultMove.intentSender
        if (sender != null) {
            vaultDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            viewModel.finishVaultMove(true)
        }
    }
    val pendingTrashMove = uiState.pendingTrashMove
    LaunchedEffect(pendingTrashMove?.id) {
        if (pendingTrashMove == null) return@LaunchedEffect
        val sender = pendingTrashMove.intentSender
        if (sender != null) {
            trashDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            viewModel.finishTrashMove(true)
        }
    }
    val pendingVaultBatch = uiState.pendingVaultBatch
    LaunchedEffect(pendingVaultBatch?.id) {
        if (pendingVaultBatch == null) return@LaunchedEffect
        val sender = pendingVaultBatch.intentSender
        if (sender != null) {
            vaultBatchDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            viewModel.finishVaultBatchMove(true)
        }
    }
    val pendingTrashBatch = uiState.pendingTrashBatch
    LaunchedEffect(pendingTrashBatch?.id) {
        if (pendingTrashBatch == null) return@LaunchedEffect
        val sender = pendingTrashBatch.intentSender
        if (sender != null) {
            trashBatchDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            viewModel.finishTrashBatchMove(true)
        }
    }

    fun share(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val single = items.size == 1
        val intent = Intent(
            if (single) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE,
        )
        val mime = if (items.map { it.mimeType }.distinct().size == 1) {
            items.first().mimeType.ifBlank { "*/*" }
        } else {
            "*/*"
        }
        intent.type = mime
        if (single) {
            intent.putExtra(Intent.EXTRA_STREAM, items.first().uri)
        } else {
            intent.putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                ArrayList(items.map { it.uri }),
            )
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { context.startActivity(Intent.createChooser(intent, "Partager")) }
            .onFailure { viewModel.reportError("Aucune application de partage disponible") }
    }

    fun openVideo(item: MediaItem) {
        // On ferme d'abord la visionneuse d'image pour laisser la place au lecteur local.
        viewModel.closeViewer()
        videoCandidate = item
    }

    val selection = uiState.selection

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.error != null) {
            Surface(color = MaterialTheme.colorScheme.errorContainer) {
                RowWithRetry(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::refresh,
                )
            }
        }
        if (uiState.info != null) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = uiState.info.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::dismissInfo) { Text("OK") }
                }
            }
        }

        OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::onQueryChange,
            label = { Text("Nom, date JJ/MM/AAAA ou dossier") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !uiState.favoritesOnly,
                onClick = { viewModel.setFavoritesOnly(false) },
                label = { Text("Tous") },
                modifier = Modifier.minimumTouchTarget(),
            )
            FilterChip(
                selected = uiState.favoritesOnly,
                onClick = { viewModel.setFavoritesOnly(true) },
                label = { Text("Favoris") },
                modifier = Modifier.padding(start = 8.dp).minimumTouchTarget(),
            )
            if (
                uiState.folder == null &&
                (uiState.query.isNotEmpty() || uiState.favoritesOnly)
            ) {
                TextButton(
                    onClick = viewModel::clearFilters,
                    modifier = Modifier.padding(start = 8.dp).minimumTouchTarget(),
                ) { Text("Effacer") }
            }
        }
        val activeCategoryLabel = categoryLabel(uiState.category)
        if (activeCategoryLabel != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = true,
                    onClick = viewModel::clearFilters,
                    label = {
                        Text("Catégorie : $activeCategoryLabel", maxLines = 1)
                    },
                    modifier = Modifier.weight(1f, fill = false).minimumTouchTarget(),
                )
                TextButton(
                    onClick = viewModel::clearFilters,
                    modifier = Modifier.padding(start = 8.dp).minimumTouchTarget(),
                ) { Text("Effacer") }
            }
        }
        if (uiState.folder != null) {
            val folderLabel = AlbumLabels.folder(uiState.folder.orEmpty())
            val volumeLabel = uiState.volume?.let(AlbumLabels::volume)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = true,
                    onClick = viewModel::clearFilters,
                    label = {
                        Text(
                            if (volumeLabel == null || volumeLabel == "Stockage interne") {
                                "Dossier : $folderLabel"
                            } else {
                                "Dossier : $folderLabel ($volumeLabel)"
                            },
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.weight(1f, fill = false).minimumTouchTarget(),
                )
                TextButton(
                    onClick = viewModel::clearFilters,
                    modifier = Modifier.padding(start = 8.dp).minimumTouchTarget(),
                ) { Text("Effacer") }
            }
        }

        if (selection != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${selection.count} sélectionné(s)",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::selectAll) {
                            Text("Tout sélectionner")
                        }
                        TextButton(onClick = viewModel::clearSelection) { Text("Annuler") }
                    }
                    Row {
                        SelectionAction("Coffrer") { showVaultBatchDialog = true }
                        SelectionAction("Corbeille") { showTrashBatchDialog = true }
                        SelectionAction("Partager") { share(selection.items) }
                        SelectionAction("Exporter") { exportLauncher.launch(null) }
                    }
                }
            }
        }

        val filterActive =
            uiState.query.isNotBlank() || uiState.favoritesOnly || uiState.folder != null
        when {
            pagingItems.itemCount == 0 &&
                pagingItems.loadState.refresh is LoadState.NotLoading &&
                !uiState.isRefreshing -> if (filterActive) {
                EmptySearchResult(
                    onClear = viewModel::clearFilters,
                    folderActive = uiState.folder != null,
                )
            } else {
                EmptyGallery(onRetry = viewModel::refresh)
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(2.dp),
            ) {
                for (index in 0 until pagingItems.itemCount) {
                    val item = pagingItems[index]
                    if (item == null) {
                        item(key = "placeholder-$index") { ThumbnailPlaceholder() }
                        continue
                    }

                    val day = item.dayEpochDay()
                    val previousDay = if (index > 0) pagingItems[index - 1]?.dayEpochDay() else null
                    if (previousDay != day) {
                        item(
                            key = "day-$day",
                            span = { GridItemSpan(maxLineSpan) },
                        ) { DayHeader(day) }
                    }
                    item(key = "media-${item.mediaStoreId}") {
                        MediaThumbnail(
                            item = item,
                            selected = selection?.items?.any { it.mediaStoreId == item.mediaStoreId } == true,
                            selectionActive = selection != null,
                            onClick = {
                                if (selection != null) {
                                    viewModel.toggleSelected(item)
                                } else {
                                    viewModel.openViewer(item)
                                }
                            },
                            onLongClick = { viewModel.startSelection(item) },
                            onVaultClick = { viewModel.moveToVault(item) },
                            onTrashClick = { viewModel.moveToTrash(item) },
                            onFavoriteClick = { viewModel.toggleFavorite(item) },
                            onEditClick = { onEdit(item) },
                            onExifClick = { openExif(item) },
                        )
                    }
                }
            }
        }
    }

    val candidate = vaultCandidate
    if (candidate != null) {
        AlertDialog(
            onDismissRequest = { vaultCandidate = null },
            title = { Text("Déplacer vers le coffre ?") },
            text = {
                Text(
                    "Une copie chiffrée sera d'abord créée et vérifiée. Ensuite, le système " +
                        "te demandera de confirmer la suppression de « ${candidate.displayName} » " +
                        "de la galerie. Tu pourras le restaurer depuis le coffre.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.moveToVault(candidate)
                    vaultCandidate = null
                }) { Text("Déplacer") }
            },
            dismissButton = {
                TextButton(onClick = { vaultCandidate = null }) { Text("Annuler") }
            },
        )
    }

    val trash = trashCandidate
    if (trash != null) {
        AlertDialog(
            onDismissRequest = { trashCandidate = null },
            title = { Text("Déplacer vers la corbeille ?") },
            text = {
                Text(
                    "Une copie sera d'abord créée et vérifiée. Ensuite, le système " +
                        "te demandera de confirmer la suppression de « ${trash.displayName} » " +
                        "de la galerie. Tu pourras le restaurer depuis la corbeille.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.moveToTrash(trash)
                    trashCandidate = null
                }) { Text("Déplacer") }
            },
            dismissButton = {
                TextButton(onClick = { trashCandidate = null }) { Text("Annuler") }
            },
        )
    }

    exifCandidate?.let { item ->
        ExifDialog(item = item, onDismiss = { exifCandidate = null })
    }

    if (showVaultBatchDialog && selection != null) {
        AlertDialog(
            onDismissRequest = { showVaultBatchDialog = false },
            title = { Text("Déplacer ${selection.count} média(s) vers le coffre ?") },
            text = {
                Text(
                    "Une copie chiffrée sera créée et vérifiée pour chaque média. " +
                        "Une seule confirmation système sera demandée pour toute la sélection.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showVaultBatchDialog = false
                    viewModel.moveSelectionToVault()
                }) { Text("Déplacer") }
            },
            dismissButton = {
                TextButton(onClick = { showVaultBatchDialog = false }) { Text("Annuler") }
            },
        )
    }

    if (showTrashBatchDialog && selection != null) {
        AlertDialog(
            onDismissRequest = { showTrashBatchDialog = false },
            title = { Text("Déplacer ${selection.count} média(s) vers la corbeille ?") },
            text = {
                Text(
                    "Une copie sera créée et vérifiée pour chaque média. " +
                        "Une seule confirmation système sera demandée pour toute la sélection.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showTrashBatchDialog = false
                    viewModel.moveSelectionToTrash()
                }) { Text("Déplacer") }
            },
            dismissButton = {
                TextButton(onClick = { showTrashBatchDialog = false }) { Text("Annuler") }
            },
        )
    }

    uiState.viewer?.let { viewer ->
        MediaViewer(
            state = viewer,
            onDismiss = viewModel::closeViewer,
            onVault = { item -> viewModel.moveToVault(item) },
            onTrash = { item -> viewModel.moveToTrash(item) },
            onFavorite = { item -> viewModel.toggleFavorite(item) },
            onEdit = { item ->
                viewModel.closeViewer()
                onEdit(item)
            },
            onShare = { item -> share(listOf(item)) },
            onOpenVideo = { item -> openVideo(item) },
        )
    }

    videoCandidate?.let { item ->
        VideoPlayerDialog(
            uri = item.uri,
            title = item.displayName,
            onDismiss = { videoCandidate = null },
        )
    }
}

@Composable
private fun RowScope.SelectionAction(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.weight(1f).minimumTouchTarget(),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun RowWithRetry(message: String, onRetry: () -> Unit) {
    Column(modifier = Modifier.padding(12.dp)) {
        Text(text = message, style = MaterialTheme.typography.bodySmall)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 4.dp)) {
            Text("Réessayer")
        }
    }
}

@Composable
private fun DayHeader(dayEpoch: Long) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Text(
            text = formatFrenchDay(dayEpoch),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaThumbnail(
    item: MediaItem,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onVaultClick: () -> Unit,
    onTrashClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onEditClick: () -> Unit,
    onExifClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        ThumbnailImage(
            model = item.uri,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (selectionActive) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onClick() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(2.dp)
                    .minimumTouchTarget()
                    .semantics { contentDescription = "Sélectionner ${item.displayName}" }
                    .background(Color.White.copy(alpha = 0.7f)),
            )
        } else {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                TextButton(
                    onClick = { expanded = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.55f))
                        .minimumTouchTarget()
                        .semantics { contentDescription = "Actions pour ${item.displayName}" },
                ) {
                    Text(text = "⋮", color = Color.White)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Coffrer") },
                        onClick = { expanded = false; onVaultClick() },
                    )
                    DropdownMenuItem(
                        text = { Text("Corbeille") },
                        onClick = { expanded = false; onTrashClick() },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (item.isLocalFavorite) "Retirer des favoris"
                                else "Ajouter aux favoris",
                            )
                        },
                        onClick = { expanded = false; onFavoriteClick() },
                    )
                    DropdownMenuItem(
                        text = { Text("Informations EXIF") },
                        onClick = { expanded = false; onExifClick() },
                    )
                    if (!item.isVideo) {
                        DropdownMenuItem(
                            text = { Text("Modifier") },
                            onClick = { expanded = false; onEditClick() },
                        )
                    }
                }
            }
        }
        if (item.isVideo) {
            Text(
                text = "▶",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        shape = MaterialTheme.shapes.small,
                    )
                    .padding(horizontal = 4.dp),
            )
        }
        if (item.isLocalFavorite) {
            Text(
                text = "★",
                color = Color(0xFFFFD54F),
                fontSize = 18.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.55f), shape = MaterialTheme.shapes.small)
                    .padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun ThumbnailPlaceholder() {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun EmptyGallery(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Aucune photo pour le moment",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Prenez une photo ou ajoutez un fichier sur cet appareil, " +
                "puis relancez l'indexation.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        Button(onClick = onRetry, modifier = Modifier.padding(top = 20.dp)) {
            Text("Relancer l'indexation")
        }
    }
}

@Composable
private fun EmptySearchResult(
    onClear: () -> Unit,
    folderActive: Boolean = false,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (folderActive) {
                "Aucun média dans ce dossier"
            } else {
                "Aucun résultat pour cette recherche"
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (folderActive) {
                "Ce dossier ne contient pas de média sur cet appareil."
            } else {
                "La recherche porte sur le nom du fichier, la date d'ajout " +
                    "(JJ/MM/AAAA) et le dossier. Elle reste sur cet appareil."
            },
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        Button(onClick = onClear, modifier = Modifier.padding(top = 20.dp)) {
            Text("Effacer les filtres")
        }
    }
}

private fun MediaItem.dayEpochDay(): Long = DateGrouping.epochDayOf(dateAddedSeconds)

private fun formatFrenchDay(epochDay: Long): String = DateGrouping.formatFrenchDay(epochDay)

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
package com.mosaik.gallery.feature.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.data.trash.TrashItem
import com.mosaik.gallery.ui.ThumbnailImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Corbeille locale : les médias y restent sur cet appareil jusqu'à restauration. */
@Composable
fun TrashScreen(viewModel: TrashViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val items by viewModel.items.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Corbeille",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = state.status,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Dans la galerie, appuie sur « Corbeille » sur une vignette pour y déplacer un média. " +
                "La suppression de la galerie est confirmée par le système. Aucun média ne quitte cet appareil.",
            style = MaterialTheme.typography.bodySmall,
        )

        if (items.isEmpty()) {
            Text(
                text = "La corbeille est vide.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    TrashItemCard(
                        item = item,
                        preview = viewModel.previewFile(item),
                        onRestore = { viewModel.restore(item.id) },
                        onDelete = { viewModel.askDelete(item.id) },
                    )
                }
            }
        }
    }

    val deleteId = state.confirmDeleteId
    if (deleteId != null) {
        val name = items.firstOrNull { it.id == deleteId }?.displayName ?: "ce média"
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text("Supprimer définitivement ?") },
            text = {
                Text(
                    "« $name » sera retiré de la corbeille. Tu ne pourras plus le restaurer. " +
                        "La galerie n'est pas modifiée.",
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.deletePermanently(deleteId) }) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun TrashItemCard(
    item: TrashItem,
    preview: File?,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThumbnailImage(
                model = preview,
                contentDescription = item.displayName,
                decodeSize = 96.dp,
                modifier = Modifier.size(64.dp),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${if (item.isVideo) "Vidéo" else "Photo"} • ${formatSize(item.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Retiré le ${formatDate(item.deletedAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Column {
                TextButton(onClick = onRestore) { Text("Restaurer") }
                TextButton(onClick = onDelete) { Text("Supprimer") }
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes o"
    bytes < 1024 * 1024 -> "${bytes / 1024} Ko"
    else -> String.format(Locale.FRANCE, "%.1f Mo", bytes / (1024.0 * 1024.0))
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(millis))

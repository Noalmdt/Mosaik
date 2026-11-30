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
package com.mosaik.gallery.feature.analysis

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.ui.ThumbnailImage
import com.mosaik.gallery.ui.minimumTouchTarget

/** Écran dédié aux suggestions locales : rien n'est supprimé ni modifié automatiquement. */
@Composable
fun AnalysisScreen(viewModel: AnalysisViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Analyse locale", style = MaterialTheme.typography.titleLarge)
            Text(state.status, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Médias déjà analysés : ${state.scanned} — " +
                    "aucune donnée envoyée, aucun média modifié.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.isRunning && state.total > 0) {
                Text(
                    text = "Progression : ${state.scanned} / ${state.total}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = if (state.isRunning) viewModel::stopAnalysis else viewModel::startAnalysis,
                ) {
                    Text(if (state.isRunning) "Arrêter" else "Analyser maintenant")
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    enabled = !state.isRunning,
                ) {
                    Text("Effacer les données")
                }
            }
            Text("Limite par passage", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(25, 50, 100).forEach { limit ->
                    FilterChip(
                        selected = limit == state.maxPerPass,
                        onClick = { viewModel.setMaxPerPass(limit) },
                        enabled = !state.isRunning,
                        label = { Text("$limit médias") },
                        modifier = Modifier.minimumTouchTarget(),
                    )
                }
            }
            Text(
                text = "L'analyse ne démarre jamais toute seule. Les vidéos reçoivent " +
                    "seulement le tag « Vidéo » dans cette version.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        item {
            Text("Qualité à revoir", style = MaterialTheme.typography.titleMedium)
            if (state.qualityIssues.isEmpty()) {
                Text("Aucune suggestion pour le moment.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(state.qualityIssues, key = { it.mediaId }) { item ->
            SuggestionRow(
                uri = item.uri,
                labels = item.labels,
                title = "Média ${item.mediaId}",
            )
        }

        item {
            Text("Doublons et images similaires", style = MaterialTheme.typography.titleMedium)
            if (state.duplicateGroups.isEmpty()) {
                Text("Aucun groupe proposé.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(state.duplicateGroups, key = { it.id }) { group ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (group.exact) "Copies exactes" else "Images similaires",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(group.mediaIds, key = { it }) { mediaId ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ThumbnailImage(
                                    model = state.items
                                        .firstOrNull { it.mediaId == mediaId }
                                        ?.uri
                                        ?.let { Uri.parse(it) },
                                    contentDescription = "Média $mediaId",
                                    decodeSize = 96.dp,
                                    modifier = Modifier.size(64.dp),
                                    contentScale = ContentScale.Crop,
                                )
                                TextButton(
                                    onClick = {
                                        viewModel.chooseDuplicate(group.id, mediaId)
                                    },
                                    modifier = Modifier.minimumTouchTarget(),
                                ) {
                                    Text(if (group.keptMediaId == mediaId) "Choisi" else "Garder")
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { viewModel.ignoreDuplicate(group.id) },
                        modifier = Modifier.minimumTouchTarget(),
                    ) {
                        Text("Ignorer le groupe")
                    }
                }
            }
        }

        item {
            Text("Tags automatiques", style = MaterialTheme.typography.titleMedium)
            if (state.tagCounts.isEmpty()) {
                Text("Aucun tag pour le moment.", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.tagCounts, key = { it.first }) { (tag, count) ->
                    Card {
                        Text(
                            text = "$tag ($count)",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Supprimer les données d'analyse ?") },
            text = {
                Text(
                    "Les suggestions, doublons, tags et la liste des médias déjà analysés " +
                        "seront effacés de cet appareil. Aucune photo ne sera supprimée.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearData()
                        confirmClear = false
                    },
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun SuggestionRow(uri: String, labels: List<String>, title: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThumbnailImage(
                model = Uri.parse(uri),
                contentDescription = null,
                decodeSize = 96.dp,
                modifier = Modifier.size(56.dp),
                contentScale = ContentScale.Crop,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                Text(labels.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

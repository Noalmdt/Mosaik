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
package com.mosaik.gallery.feature.people

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.ui.ThumbnailImage
import com.mosaik.gallery.ui.minimumTouchTarget

/** Écran Personnes : données chiffrées au repos, affichées directement à l'ouverture. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(viewModel: PeopleViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var renameDraft by remember { mutableStateOf("") }
    val visiblePeople = filterPeople(state.people, state.query)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Personnes", style = MaterialTheme.typography.titleLarge)
        Text(state.status, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "Personnes enregistrées : ${state.people.size} — " +
                "visages enregistrés : ${state.faces.size}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = "Les noms, vecteurs et groupes restent chiffrés dans le stockage privé. " +
                "Aucun déverrouillage n'est demandé ici ; le coffre protégé est prévu pour les médias.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = if (state.autoAnalysis) {
                "Analyse automatique activée : les photos pas encore testées sont traitées " +
                    "à l'ouverture de cette page."
            } else {
                "Analyse automatique désactivée. Vous pouvez l'activer dans Réglages → Visages."
            },
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            label = { Text("Rechercher une personne") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = viewModel::analyzeUntestedPhotos,
                enabled = !state.isRunning,
                modifier = Modifier.minimumTouchTarget(),
            ) {
                Text(
                    if (state.isRunning) {
                        "Analyse en cours…"
                    } else {
                        "Analyser les photos non testées"
                    },
                )
            }
            if (state.isRunning) {
                TextButton(
                    onClick = viewModel::stopAnalysis,
                    modifier = Modifier.minimumTouchTarget(),
                ) {
                    Text("Arrêter")
                }
            }
            TextButton(
                onClick = viewModel::askDeleteAll,
                modifier = Modifier.minimumTouchTarget(),
            ) {
                Text("Tout supprimer")
            }
        }
        if (state.isRunning && state.totalPhotos > 0) {
            Text(
                text = "Photos vérifiées : ${state.scannedPhotos} / ${state.totalPhotos}",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        when {
            state.people.isEmpty() -> Text(
                text = "Aucune personne enregistrée. Lancez l'analyse des photos non testées " +
                    "pour commencer.",
                style = MaterialTheme.typography.bodyMedium,
            )
            visiblePeople.isEmpty() -> Text(
                text = "Aucune personne ne correspond à cette recherche.",
                style = MaterialTheme.typography.bodyMedium,
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visiblePeople, key = { it.id }) { person ->
                    PersonCard(
                        person = person,
                        faces = viewModel.facesFor(person.id),
                        targets = state.people.filterNot { it.id == person.id },
                        expanded = state.selectedClusterId == person.id,
                        onToggle = { viewModel.selectCluster(person.id) },
                        onRename = {
                            renameDraft = person.name
                            viewModel.startRename(person.id)
                        },
                        onMerge = { viewModel.startMerge(person.id) },
                        onDelete = { viewModel.askDeleteCluster(person.id) },
                        onReassign = { faceId, targetId ->
                            viewModel.reassign(faceId, targetId)
                        },
                    )
                }
            }
        }
    }

    val renameId = state.renameClusterId
    if (renameId != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelRename,
            title = { Text("Renommer la personne") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Nom") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(renameId, renameDraft)
                    viewModel.cancelRename()
                }) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRename) { Text("Annuler") }
            },
        )
    }

    val mergeSourceId = state.mergeSourceId
    if (mergeSourceId != null) {
        val sourceName = state.people.firstOrNull { it.id == mergeSourceId }?.name ?: "cette personne"
        AlertDialog(
            onDismissRequest = viewModel::cancelMerge,
            title = { Text("Fusionner $sourceName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.people.filterNot { it.id == mergeSourceId }.forEach { target ->
                        TextButton(onClick = {
                            viewModel.merge(mergeSourceId, target.id)
                            viewModel.cancelMerge()
                        }) {
                            Text("Avec ${target.name}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::cancelMerge) { Text("Fermer") }
            },
        )
    }

    val deleteClusterId = state.confirmDeleteClusterId
    if (deleteClusterId != null) {
        val personName = state.people.firstOrNull { it.id == deleteClusterId }?.name
            ?: "cette personne"
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteCluster,
            title = { Text("Supprimer $personName ?") },
            text = {
                Text(
                    "Ses visages et son nom seront retirés des données faciales chiffrées " +
                        "de cet appareil. Les photos d'origine ne sont pas touchées.",
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteCluster(deleteClusterId) }) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteCluster) { Text("Annuler") }
            },
        )
    }

    if (state.confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteAll,
            title = { Text("Supprimer toutes les données faciales ?") },
            text = {
                Text(
                    "Les vecteurs, les groupes, les noms et le fichier chiffré seront supprimés " +
                        "de cet appareil. Les photos d'origine ne sont pas touchées.",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::deleteAll) { Text("Tout supprimer") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteAll) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun PersonCard(
    person: PersonUiModel,
    faces: List<FaceUiModel>,
    targets: List<PersonUiModel>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit,
    onReassign: (faceId: String, targetId: String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThumbnailImage(
                model = person.representativeUri?.let { Uri.parse(it) },
                contentDescription = null,
                decodeSize = 96.dp,
                transformations = listOf(FaceCropTransformation(person.representativeBox)),
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Text(
                person.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            Text(
                "${person.faceCount} visage(s)",
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
                onClick = onToggle,
                modifier = Modifier.minimumTouchTarget(),
            ) {
                Text(if (expanded) "Masquer" else "Voir")
            }
            if (expanded) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(faces, key = { it.id }) { face ->
                        FaceThumb(face = face, targets = targets, onReassign = onReassign)
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    TextButton(
                        onClick = onRename,
                        modifier = Modifier.fillMaxWidth().minimumTouchTarget(),
                    ) { Text("Renommer") }
                    TextButton(
                        onClick = onMerge,
                        modifier = Modifier.fillMaxWidth().minimumTouchTarget(),
                    ) { Text("Fusionner") }
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth().minimumTouchTarget(),
                    ) { Text("Supprimer") }
                }
            }
        }
    }
}

@Composable
private fun FaceThumb(
    face: FaceUiModel,
    targets: List<PersonUiModel>,
    onReassign: (faceId: String, targetId: String) -> Unit,
) {
    var showTargets by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ThumbnailImage(
            model = Uri.parse(face.mediaUri),
            contentDescription = "Visage ${face.indexInPhoto}",
            decodeSize = 96.dp,
            transformations = listOf(FaceCropTransformation(face.box)),
            modifier = Modifier.size(72.dp),
            contentScale = ContentScale.Crop,
        )
        Text("#${face.indexInPhoto}", style = MaterialTheme.typography.bodySmall)
        TextButton(
            onClick = { showTargets = !showTargets },
            modifier = Modifier.minimumTouchTarget(),
        ) {
            Text("Déplacer")
        }
        if (showTargets) {
            Column {
                targets.forEach { target ->
                    TextButton(
                        onClick = {
                            onReassign(face.id, target.id)
                            showTargets = false
                        },
                        modifier = Modifier.minimumTouchTarget(),
                    ) {
                        Text(target.name)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

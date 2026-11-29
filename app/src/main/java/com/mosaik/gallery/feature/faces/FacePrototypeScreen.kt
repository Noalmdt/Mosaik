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
package com.mosaik.gallery.feature.faces

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

private fun formatSimilarity(value: Float): String =
    if (value.isNaN()) "n/a" else String.format("%.4f", value)

@Composable
fun FacePrototypeScreen(
    viewModel: FacePrototypeViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Prototype détection de visages",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Analyse 100 % locale. Aucune image n'est envoyée.",
            style = MaterialTheme.typography.bodySmall,
        )
        Button(
            onClick = viewModel::runDetection,
            enabled = !state.isRunning,
        ) {
            Text(if (state.isRunning) "Analyse en cours…" else "Tester sur une photo")
        }
        Button(
            onClick = { viewModel.runDetectionOnSample(20) },
            enabled = !state.isRunning,
        ) {
            Text("Tester 20 photos récentes")
        }
        Button(
            onClick = viewModel::runEmbeddingTest,
            enabled = !state.isRunning,
        ) {
            Text("Tester embedding 2 visages")
        }
        Button(
            onClick = viewModel::runEmbeddingMatrixTest,
            enabled = !state.isRunning,
        ) {
            Text("Tester embedding 8 visages")
        }
        Button(
            onClick = viewModel::runGroupDetectionTest,
            enabled = !state.isRunning,
        ) {
            Text("Tester detecteur groupe")
        }
        Text(text = state.status, style = MaterialTheme.typography.bodyMedium)

        // Matrice remontée juste sous le statut : sinon elle est hors écran
        // et le dump uiautomator ne la voit pas.
        state.matrix?.let { matrix ->
            if (matrix.similarities.isNotEmpty()) {
                Text("Similarités A → B (chargement ${matrix.modelLoadMs} ms)")
                matrix.similarities.forEachIndexed { rowIndex, row ->
                    val values = row.mapIndexed { colIndex, value ->
                        "B${colIndex + 1}:${String.format("%.2f", value)}"
                    }.joinToString(" ")
                    Text("A${rowIndex + 1} → $values", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        val photosWithFaces = state.sample.filter { it.faceCount > 0 }
        if (photosWithFaces.isNotEmpty()) {
            Text("Photos avec visages détectés : ${photosWithFaces.size}")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(104.dp),
            ) {
                items(
                    items = photosWithFaces,
                    key = { it.uri.toString() },
                ) { photo ->
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = photo.imageName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            text = "${photo.faceCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    shape = MaterialTheme.shapes.small,
                                )
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }

        state.result?.let { result ->
            Text("Visages détectés : ${result.faces.size}")
            Text("Durée détection : ${result.detectionMs} ms")
            Text("Chargement modèle : ${result.modelLoadMs} ms")
            Text("Image analysée : ${result.imageName}")
            Text("Taille décodée : ${result.imageWidth}x${result.imageHeight}")
            result.faces.forEachIndexed { index, face ->
                Text(
                    "Visage ${index + 1} : x=${String.format("%.3f", face.x)} " +
                        "y=${String.format("%.3f", face.y)} " +
                        "largeur=${String.format("%.3f", face.width)} " +
                        "hauteur=${String.format("%.3f", face.height)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (state.sample.isNotEmpty()) {
            val totalFaces = state.sample.sumOf { it.faceCount }
            Text("Photos analysées : ${state.sample.size} — visages trouvés : $totalFaces")
            state.sample.forEach { item ->
                Text(
                    "${item.imageName} : ${item.faceCount} visage(s), " +
                        "${item.boxCount} boite(s), ${item.detectionMs} ms",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        state.embedding?.let { embedding ->
            Text("Embedding — chargement modèles : ${embedding.modelLoadMs} ms")
            embedding.faces.forEach { face ->
                if (face.hasFace) {
                    Text(
                        "${face.imageName} : stabilité même image " +
                            "${formatSimilarity(face.selfSimilarity)}, ${face.inferenceMs} ms",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text(
                        "${face.imageName} : aucun visage ou image introuvable",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text(
                "Similarité entre les 2 visages : " +
                    (embedding.crossSimilarity?.let(::formatSimilarity) ?: "n/a"),
            )
            Text(
                "À confirmer visuellement : même personne ou deux personnes différentes ?",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        state.matrix?.let { matrix ->
            Text("Embedding multi-visages — chargement ${matrix.modelLoadMs} ms")
            matrix.groups.forEachIndexed { index, group ->
                Text(
                    "${('A'.code + index).toChar()} — ${group.imageName} : " +
                        "${group.detectedFaces} détectés, ${group.alignedFaces} alignés",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            matrix.groups.forEachIndexed { groupIndex, group ->
                val samples = matrix.samples.subList(
                    group.sampleStart,
                    group.sampleStart + group.sampleCount,
                )
                if (samples.isNotEmpty()) {
                    Text("Visages ${('A'.code + groupIndex).toChar()} (recadrages alignés)")
                    // Pas de LazyRow : il ne compose que les éléments visibles et
                    // cache A6–A8 au dump. Deux rangées de 4 tiennent à l'écran.
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        samples.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { sample ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(
                                            bitmap = sample.aligned.asImageBitmap(),
                                            contentDescription = sample.label,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .height(72.dp)
                                                .clip(MaterialTheme.shapes.small),
                                        )
                                        Text(sample.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "Vérifie visuellement quels A et B sont la même personne, " +
                    "puis compare avec les scores.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        state.groupFaces?.let { results ->
            Text("Detecteur groupe (BlazeFace full-range)")
            results.forEach { item ->
                val scores = item.scores.joinToString { String.format("%.2f", it) }
                Text(
                    "${item.imageName} : ${item.boxCount} boite(s), scores $scores, " +
                        "${item.detectionMs} ms",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

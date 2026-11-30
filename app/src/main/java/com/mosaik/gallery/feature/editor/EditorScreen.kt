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
package com.mosaik.gallery.feature.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import com.mosaik.gallery.data.editor.ExportFormat
import com.mosaik.gallery.domain.editor.EditorFilter
import com.mosaik.gallery.ui.minimumTouchTarget

@Composable
fun EditorScreen(viewModel: EditorViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val params = state.history.present
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*"),
    ) { uri: Uri? -> viewModel.export(uri) }

    LaunchedEffect(state.ready, params) {
        if (state.ready) viewModel.renderPreview()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Editeur — l'original n'est jamais modifié. Les réglages restent privés sur cet appareil.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            val preview = state.preview
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Aperçu de l'image modifiée",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text("Aperçu en cours…", textAlign = TextAlign.Center)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = viewModel::undo,
                enabled = state.history.canUndo,
            ) { Text("Annuler") }
            TextButton(
                onClick = viewModel::redo,
                enabled = state.history.canRedo,
            ) { Text("Rétablir") }
            TextButton(onClick = viewModel::reset) { Text("Réinitialiser") }
        }

        Text("Filtres", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorFilter.entries.forEach { filter ->
                FilterChip(
                    selected = params.filter == filter,
                    onClick = { viewModel.change { it.copy(filter = filter) } },
                    label = { Text(filter.label) },
                    modifier = Modifier.minimumTouchTarget(),
                )
            }
        }

        Text("Rotation et symétrie", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { viewModel.change { it.copy(rotation = it.rotation - 90) } }) {
                Text("Tourner ↺")
            }
            TextButton(onClick = { viewModel.change { it.copy(rotation = it.rotation + 90) } }) {
                Text("Tourner ↻")
            }
            TextButton(onClick = { viewModel.change { it.copy(flipHorizontal = !it.flipHorizontal) } }) {
                Text("Retourner ↔")
            }
            TextButton(onClick = { viewModel.change { it.copy(flipVertical = !it.flipVertical) } }) {
                Text("Retourner ↕")
            }
        }

        Text("Réglages", style = MaterialTheme.typography.titleMedium)
        EditSlider(
            label = "Luminosité",
            value = params.brightness,
            range = -0.5f..0.5f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(brightness = value) }
            },
            onCommit = viewModel::commitSlider,
        )
        EditSlider(
            label = "Contraste",
            value = params.contrast,
            range = 0.5f..1.5f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(contrast = value) }
            },
            onCommit = viewModel::commitSlider,
        )
        EditSlider(
            label = "Saturation",
            value = params.saturation,
            range = 0f..2f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(saturation = value) }
            },
            onCommit = viewModel::commitSlider,
        )
        EditSlider(
            label = "Exposition",
            value = params.exposure,
            range = -1f..1f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(exposure = value) }
            },
            onCommit = viewModel::commitSlider,
        )
        EditSlider(
            label = "Largeur du recadrage",
            value = params.cropRight,
            range = 0.2f..1f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(cropLeft = 0f, cropRight = value) }
            },
            onCommit = viewModel::commitSlider,
        )
        EditSlider(
            label = "Hauteur du recadrage",
            value = params.cropBottom,
            range = 0.2f..1f,
            onChange = { value ->
                viewModel.beginSlider()
                viewModel.previewSlider { it.copy(cropTop = 0f, cropBottom = value) }
            },
            onCommit = viewModel::commitSlider,
        )

        Text("Format de la copie", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormat.entries.forEach { format ->
                FilterChip(
                    selected = state.format == format,
                    onClick = { viewModel.setFormat(format) },
                    label = { Text(format.extension.uppercase()) },
                    modifier = Modifier.minimumTouchTarget(),
                )
            }
        }
        Button(
            onClick = {
                exportLauncher.launch("mosaik-edit-${state.mediaId}.${state.format.extension}")
            },
            enabled = !state.busy && state.ready,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Exporter une copie")
        }
        Text(
            "Le fichier choisi sera une nouvelle image. L'original reste à sa place, inchangé.",
            style = MaterialTheme.typography.bodySmall,
        )

        if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun EditSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Column {
        Text("$label : ${String.format("%.2f", value)}", style = MaterialTheme.typography.bodySmall)
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onCommit,
            valueRange = range,
            modifier = Modifier
                .minimumTouchTarget()
                .semantics {
                    contentDescription = label
                    stateDescription = String.format("%.2f", value)
                },
        )
    }
}

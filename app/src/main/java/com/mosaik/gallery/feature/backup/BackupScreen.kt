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
package com.mosaik.gallery.feature.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.data.backup.BackupCategory
import com.mosaik.gallery.ui.minimumTouchTarget

@Composable
fun BackupScreen(viewModel: BackupViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? -> viewModel.setOutput(uri) }
    val openDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> viewModel.setInput(uri) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Sauvegarde locale",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "Tout reste sur cet appareil ou dans le dossier que tu choisis. " +
                "Aucun réseau, aucun compte, aucune donnée envoyée.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.mode == BackupMode.SAVE,
                onClick = { viewModel.setMode(BackupMode.SAVE) },
                label = { Text("Sauvegarder") },
                modifier = Modifier.minimumTouchTarget(),
            )
            FilterChip(
                selected = state.mode == BackupMode.RESTORE,
                onClick = { viewModel.setMode(BackupMode.RESTORE) },
                label = { Text("Restaurer") },
                modifier = Modifier.minimumTouchTarget(),
            )
        }

        Text("Coche ce que tu veux inclure", style = MaterialTheme.typography.titleMedium)
        BackupCategory.entries.forEach { category ->
            val checked = state.selection.isEnabled(category)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumTouchTarget()
                    .clickable { viewModel.setCategory(category, !checked) }
                    .semantics(mergeDescendants = true) {
                        role = Role.Checkbox
                        contentDescription = category.label
                        stateDescription = if (checked) "Coché" else "Non coché"
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics { },
                )
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(category.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        category.description,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (state.mode == BackupMode.SAVE && state.selection.isEnabled(BackupCategory.MEDIA)) {
            Text(
                "Attention : « Photos et vidéos » peut être très volumineux. " +
                    "Sur le téléphone de test, la bibliothèque représentait environ 15 Go. " +
                    "Vérifie la place libre, ou décoche cette case pour faire une petite sauvegarde.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        OutlinedTextField(
            value = state.password,
            onValueChange = viewModel::setPassword,
            label = { Text("Mot de passe") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !state.busy,
        )

        if (state.mode == BackupMode.SAVE) {
            Button(
                onClick = { createDocument.launch("mosaik-sauvegarde.bin") },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Choisir le dossier et le nom de la sauvegarde")
            }
            state.outputUri?.let { Text("Fichier choisi : $it", style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = viewModel::save,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Créer la sauvegarde")
            }
        } else {
            Button(
                onClick = { openDocument.launch(arrayOf("*/*")) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Choisir le fichier de sauvegarde")
            }
            state.inputUri?.let { Text("Fichier choisi : $it", style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = viewModel::restore,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Restaurer")
            }
        }

        if (state.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (state.progress.isNotBlank()) {
            Text(state.progress, style = MaterialTheme.typography.bodySmall)
        }
        state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        state.result?.let { result ->
            if (result.warnings.isNotEmpty()) {
                Text(result.warnings.joinToString("\n"), style = MaterialTheme.typography.bodySmall)
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

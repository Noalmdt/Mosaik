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
package com.mosaik.gallery.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.data.settings.ThemeMode
import com.mosaik.gallery.ui.minimumTouchTarget

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val themeMode by viewModel.themeMode.collectAsState()
    val faceAutoAnalysis by viewModel.faceAutoAnalysis.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Apparence", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Choisissez le thème. Le mode « Système » suit le réglage du téléphone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ThemeChip(ThemeMode.SYSTEM, "Système", themeMode, viewModel::setThemeMode)
            ThemeChip(ThemeMode.LIGHT, "Clair", themeMode, viewModel::setThemeMode)
            ThemeChip(ThemeMode.DARK, "Sombre", themeMode, viewModel::setThemeMode)
        }

        Text("Visages", style = MaterialTheme.typography.titleLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Analyse automatique", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Quand cette option est active, les photos pas encore testées " +
                        "sont analysées à l'ouverture de « Personnes ». " +
                        "Désactivée par défaut. Aucune donnée ne quitte le téléphone.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = faceAutoAnalysis,
                onCheckedChange = viewModel::setFaceAutoAnalysis,
                modifier = Modifier
                    .minimumTouchTarget()
                    .semantics {
                        contentDescription = "Analyse automatique"
                        stateDescription = if (faceAutoAnalysis) "Activée" else "Désactivée"
                    },
            )
        }

        Text("Confidentialité", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Mosaïk fonctionne hors ligne. Aucun compte, aucune publicité, " +
                "aucune télémétrie, aucun envoi de photo ou de donnée personnelle.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text("Licences", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Code Mosaïk : Apache License 2.0.\n" +
                "MediaPipe Tasks Vision et le modèle face_landmarker.task : Apache 2.0 (Google).\n" +
                "MobileFaceNet : Apache 2.0 (foamliu).\n" +
                "SQLCipher Community Edition : licence BSD avec attribution (ZETETIC LLC). " +
                "Voir THIRD_PARTY_LICENSES.md dans le dépôt.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ThemeChip(
    mode: ThemeMode,
    label: String,
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    FilterChip(
        selected = current == mode,
        onClick = { onSelect(mode) },
        label = { Text(label) },
        modifier = Modifier.minimumTouchTarget(),
    )
}

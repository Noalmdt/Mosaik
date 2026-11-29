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
package com.mosaik.gallery.feature.exif

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mosaik.gallery.data.exif.ExifReader
import com.mosaik.gallery.domain.exif.ExifDetails
import com.mosaik.gallery.domain.exif.ExifField
import com.mosaik.gallery.domain.exif.ExifFormatter
import com.mosaik.gallery.domain.gallery.AlbumLabels
import com.mosaik.gallery.domain.model.MediaItem

/** Panneau local : les données viennent du fichier, jamais d'un service externe. */
@Composable
fun ExifDialog(
    item: MediaItem,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var details by remember { mutableStateOf<ExifDetails?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(item.uri) {
        ExifReader.read(context, item.uri)
            .onSuccess { value ->
                details = value
                error = null
            }
            .onFailure { throwable ->
                details = null
                error = throwable.message ?: "Impossible de lire les données EXIF"
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Informations EXIF") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when {
                    error != null -> Text(error.orEmpty())
                    details == null -> Text("Lecture des données EXIF…")
                    else -> {
                        val formattedFields = ExifFormatter.fields(details!!)
                        val dimensionsField = if (
                            formattedFields.none { it.label == "Dimensions EXIF" } &&
                            item.width > 0 && item.height > 0
                        ) {
                            ExifField("Dimensions fichier", "${item.width} × ${item.height}")
                        } else {
                            null
                        }
                        val fields = formattedFields + listOfNotNull(dimensionsField) + listOf(
                            ExifField("Fichier", item.displayName),
                            ExifField("Dossier", AlbumLabels.folder(item.relativePath)),
                        )
                        fields.forEach { field ->
                            Text(
                                text = "${field.label} : ${field.value}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        val latitude = details!!.latitude
                        val longitude = details!!.longitude
                        if (latitude != null && longitude != null) {
                            Text(
                                text = "Position GPS : " +
                                    ExifFormatter.coordinates(latitude, longitude),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text(
                                text = "Position GPS : absente",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Lecture locale, sans carte ni réseau.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        },
    )
}

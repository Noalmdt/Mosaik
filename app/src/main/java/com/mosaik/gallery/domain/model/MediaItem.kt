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
package com.mosaik.gallery.domain.model

import android.net.Uri

/** Modèle métier d'un média local. Aucune donnée n'est envoyée hors de l'appareil. */
data class MediaItem(
    val mediaStoreId: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val relativePath: String,
    val isFavorite: Boolean,
    val isVideo: Boolean,
    /** Volume MediaStore d'origine, nécessaire pour restaurer sur le bon support. */
    val volumeName: String = "external_primary",
    /** Favori privé à Mosaïk, stocké uniquement dans l'index chiffré. */
    val isLocalFavorite: Boolean = false,
)

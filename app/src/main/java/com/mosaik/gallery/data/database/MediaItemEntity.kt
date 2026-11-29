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
package com.mosaik.gallery.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_items",
    indices = [Index(value = ["dateAddedSeconds"])],
)
data class MediaItemEntity(
    @PrimaryKey val mediaStoreId: Long,
    val uriString: String,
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
    /** Volume MediaStore d'origine : `external_primary` ou identifiant de carte SD. */
    val volumeName: String = "external_primary",
    /** Favori privé à Mosaïk : jamais écrit dans MediaStore ni envoyé hors de l'appareil. */
    val isLocalFavorite: Boolean = false,
)

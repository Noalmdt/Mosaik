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
package com.mosaik.gallery.domain.gallery

/**
 * Faits nécessaires pour classer un média dans une catégorie automatique.
 * Type purement JVM : aucun `Uri`, aucun accès à MediaStore ni à la base.
 */
data class VirtualMediaFacts(
    val isVideo: Boolean,
    val mimeType: String,
    val relativePath: String,
    val dateAddedSeconds: Long,
    val isLocalFavorite: Boolean,
)

/** Fenêtre des « Récents » : 7 jours, injectée pour être testable sans horloge réelle. */
const val RECENT_DAYS = 7
const val SECONDS_PER_DAY = 86_400L

fun recentSinceSeconds(nowSeconds: Long, days: Int = RECENT_DAYS): Long =
    nowSeconds - days.toLong() * SECONDS_PER_DAY

/** Une vidéo est reconnue par son booléen ou par son MIME, comme dans l'index. */
fun isVideoFacts(facts: VirtualMediaFacts): Boolean =
    facts.isVideo || facts.mimeType.startsWith("video/", ignoreCase = true)

/**
 * Règles de correspondance des vues automatiques. Les favoris sont ceux de
 * Mosaïk (`isLocalFavorite`) : le bit MediaStore n'est jamais modifié.
 */
fun matchesVirtualAlbum(
    kind: VirtualAlbumKind,
    facts: VirtualMediaFacts,
    nowSeconds: Long,
): Boolean = when (kind) {
    VirtualAlbumKind.VIDEOS -> isVideoFacts(facts)
    VirtualAlbumKind.IMAGES -> !isVideoFacts(facts)
    VirtualAlbumKind.CAPTURES -> listOf("dcim", "camera", "capture")
        .any { it in facts.relativePath.lowercase() }
    VirtualAlbumKind.DOWNLOADS -> listOf("download", "télécharg", "telecharg")
        .any { it in facts.relativePath.lowercase() }
    VirtualAlbumKind.RECENTS -> facts.dateAddedSeconds >= recentSinceSeconds(nowSeconds)
    VirtualAlbumKind.FAVORITES -> facts.isLocalFavorite
}

/** Libellé lisible pour une clé de catégorie reçue par la navigation. */
fun categoryLabel(key: String?): String? =
    key?.let { runCatching { VirtualAlbumKind.valueOf(it) }.getOrNull()?.label }

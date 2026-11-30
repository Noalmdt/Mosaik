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
package com.mosaik.gallery.domain.ai

import java.util.Locale

/** Données déjà présentes dans l'index local : aucun modèle ni réseau. */
data class TagInput(
    val relativePath: String,
    val isVideo: Boolean,
    val isFavorite: Boolean,
    val qualityLabels: List<String> = emptyList(),
    val isExactDuplicate: Boolean = false,
    val isSimilarDuplicate: Boolean = false,
)

/**
 * Tags automatiques honestes : ils ne devinent pas le contenu de l'image.
 * Ils traduisent des faits déjà connus (type de média, dossier générique,
 * favori, avertissements de qualité et doublons) en libellés filtrables.
 */
object AutoTags {

    fun forMedia(input: TagInput): List<String> {
        val tags = linkedSetOf<String>()
        tags += if (input.isVideo) "Vidéo" else "Photo"
        if (input.isFavorite) tags += "Favori"

        val path = input.relativePath.lowercase(Locale.ROOT)
        when {
            path.contains("dcim") || path.contains("camera") -> tags += "Capture"
            path.contains("download") || path.contains("télécharg") -> tags += "Téléchargement"
            path.contains("whatsapp") || path.contains("messenger") -> tags += "Messagerie"
        }

        tags.addAll(input.qualityLabels)
        if (input.isExactDuplicate) tags += "Doublon exact"
        if (input.isSimilarDuplicate) tags += "Image similaire"
        return tags.toList()
    }

    /** fréquence des tags, triée par ordre décroissant puis par libellé. */
    fun counts(tags: List<List<String>>): List<Pair<String, Int>> =
        tags.flatten()
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
}

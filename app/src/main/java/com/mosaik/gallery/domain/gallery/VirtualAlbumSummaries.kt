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
 * Bilan d'une catégorie automatique : compteur et couverture réelle.
 * Générique pour rester JVM-pur : le dépôt fournit le type qui porte l'URI.
 */
data class VirtualAlbumSummary<T>(
    val kind: VirtualAlbumKind,
    val mediaCount: Int,
    val cover: T,
    val newestSeconds: Long,
)

/**
 * Calcule toutes les catégories en **un seul passage** sur les médias.
 * Chaque média est converti une fois en faits, puis testé contre les six
 * règles ; l'ancien code refaisait six passes complètes et six conversions.
 *
 * La couverture reste le média le plus récent, avec `mediaStoreId` comme
 * départage en cas d'égalité : le résultat est identique à l'ancien calcul.
 */
fun <T> virtualAlbumSummaries(
    items: Iterable<T>,
    nowSeconds: Long,
    factsOf: (T) -> VirtualMediaFacts,
    tieBreakerOf: (T) -> Long,
): List<VirtualAlbumSummary<T>> {
    val kinds = VirtualAlbumKind.values()
    val counts = mutableMapOf<VirtualAlbumKind, Int>()
    val covers = mutableMapOf<VirtualAlbumKind, T>()
    val newest = mutableMapOf<VirtualAlbumKind, Long>()
    val tieBreakers = mutableMapOf<VirtualAlbumKind, Long>()

    for (item in items) {
        val facts = factsOf(item)
        for (kind in kinds) {
            if (!matchesVirtualAlbum(kind, facts, nowSeconds)) continue
            counts[kind] = (counts[kind] ?: 0) + 1
            val currentTie = tieBreakers[kind]
            val tieBreaker = tieBreakerOf(item)
            if (currentTie == null ||
                facts.dateAddedSeconds > newest.getValue(kind) ||
                (facts.dateAddedSeconds == newest.getValue(kind) && tieBreaker > currentTie)
            ) {
                newest[kind] = facts.dateAddedSeconds
                tieBreakers[kind] = tieBreaker
                covers[kind] = item
            }
        }
    }

    return kinds.mapNotNull { kind ->
        val count = counts[kind] ?: return@mapNotNull null
        VirtualAlbumSummary(
            kind = kind,
            mediaCount = count,
            cover = covers.getValue(kind),
            newestSeconds = newest.getValue(kind),
        )
    }
}

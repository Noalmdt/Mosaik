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

import java.security.MessageDigest

/** Empreinte d'un média : hash exact du contenu + empreinte perceptuelle. */
data class MediaFingerprint(
    val mediaId: Long,
    val contentHash: String,
    val perceptualHash: Long,
)

/** Groupe proposé à l'utilisateur, jamais appliqué automatiquement. */
data class DuplicateGroup(
    val id: String,
    val mediaIds: List<Long>,
    val exact: Boolean,
)

/**
 * Détection de doublons 100 % locale.
 *
 * Le hash exact sert aux copies identiques. Le dHash 64 bits permet de proposer
 * des images similaires (recadrage, compression, petite retouche) sans modèle
 * externe. Toutes les fonctions sont pures et testables en JVM.
 */
object ContentFingerprint {

    const val DEFAULT_MAX_HAMMING_DISTANCE = 8

    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }

    /** dHash horizontal sur une grille 8 × 8, soit 64 bits. */
    fun differenceHash(gray: IntArray, width: Int, height: Int, grid: Int = 8): Long {
        require(grid >= 2) { "Grille de hachage trop petite" }
        require(width >= grid && height >= grid) { "Miniature trop petite pour le hachage" }
        require(gray.size >= width * height) { "Tableau de pixels incomplet" }

        var bits = 0L
        for (y in 0 until grid) {
            val pixelY = y * (height - 1) / (grid - 1)
            for (x in 0 until grid - 1) {
                val left = gray[pixelY * width + x * (width - 1) / (grid - 1)]
                val right = gray[pixelY * width + (x + 1) * (width - 1) / (grid - 1)]
                bits = (bits shl 1) or if (left > right) 1L else 0L
            }
        }
        return bits
    }

    fun hammingDistance(first: Long, second: Long): Int =
        java.lang.Long.bitCount(first xor second)

    /**
     * Regroupe d'abord les contenus strictement identiques, puis les images
     * proches. Les doublons exacts ne sont pas proposés une seconde fois comme
     * « similaires ». L'union transitive évite les groupes en doublon.
     */
    fun groupDuplicates(
        fingerprints: List<MediaFingerprint>,
        maxHammingDistance: Int = DEFAULT_MAX_HAMMING_DISTANCE,
    ): List<DuplicateGroup> {
        require(maxHammingDistance in 0..63) { "Distance de similarité invalide" }

        val exactGroups = fingerprints.groupBy { it.contentHash }
            .values
            .filter { it.size > 1 }
            .mapIndexed { index, items ->
                DuplicateGroup(
                    id = "exact-$index",
                    mediaIds = items.map { it.mediaId },
                    exact = true,
                )
            }
        val exactIds = exactGroups.flatMap { it.mediaIds }.toSet()
        val remaining = fingerprints.filterNot { it.mediaId in exactIds }

        val parent = IntArray(remaining.size) { it }
        fun root(index: Int): Int {
            var current = index
            while (parent[current] != current) current = parent[current]
            return current
        }
        fun union(first: Int, second: Int) {
            val firstRoot = root(first)
            val secondRoot = root(second)
            if (firstRoot != secondRoot) parent[secondRoot] = firstRoot
        }

        for (first in remaining.indices) {
            for (second in first + 1 until remaining.size) {
                if (hammingDistance(
                        remaining[first].perceptualHash,
                        remaining[second].perceptualHash,
                    ) <= maxHammingDistance
                ) {
                    union(first, second)
                }
            }
        }

        val similarIds = mutableSetOf<Int>()
        val similarGroups = remaining.indices.mapNotNull { index ->
            val group = root(index)
            if (!similarIds.add(group)) return@mapNotNull null
            val ids = remaining.indices
                .filter { root(it) == group }
                .map { remaining[it].mediaId }
            if (ids.size < 2) null else DuplicateGroup("similar-$group", ids, exact = false)
        }

        return exactGroups + similarGroups
    }
}

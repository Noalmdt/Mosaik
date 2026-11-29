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
package com.mosaik.gallery.domain.face

/**
 * Regroupement local et corrigeable des embeddings faciaux.
 *
 * Le seuil 0,75 a été mesuré sur le WP56 : les vraies paires obtenues entre
 * deux photos de groupe avaient des similarités de 0,93 à 0,98, alors que
 * toutes les fausses paires étaient à 0,54 ou moins. Le regroupement reste
 * toujours modifiable par l'utilisateur.
 */
object FaceClustering {

    const val DEFAULT_THRESHOLD = 0.75f

    /** Similarité cosinus, bornée ici entre -1 et 1 pour éviter les arrondis. */
    fun cosineSimilarity(first: FloatArray, second: FloatArray): Float {
        require(first.size == second.size) {
            "Les vecteurs doivent avoir la même taille (${first.size} != ${second.size})"
        }
        require(first.isNotEmpty()) { "Les vecteurs ne doivent pas être vides" }

        var dot = 0f
        var firstNorm = 0f
        var secondNorm = 0f
        for (index in first.indices) {
            dot += first[index] * second[index]
            firstNorm += first[index] * first[index]
            secondNorm += second[index] * second[index]
        }
        if (firstNorm == 0f || secondNorm == 0f) return 0f

        val similarity = dot / (kotlin.math.sqrt(firstNorm) * kotlin.math.sqrt(secondNorm))
        return similarity.coerceIn(-1f, 1f)
    }

    /**
     * Regroupement incrémental simple : chaque visage est comparé au visage
     * représentatif des groupes déjà créés. L'ordre des visages influence donc
     * le résultat, ce qui est acceptable ici car toute affectation peut être
     * corrigée ensuite.
     */
    fun cluster(
        embeddings: List<FaceEmbedding>,
        threshold: Float = DEFAULT_THRESHOLD,
    ): List<PersonCluster> {
        require(threshold in 0f..1f) { "Le seuil doit être compris entre 0 et 1" }
        val byId = embeddings.associateBy { it.id }
        val groups = mutableListOf<MutablePersonCluster>()

        for (embedding in embeddings) {
            var bestGroup: MutablePersonCluster? = null
            var bestScore = Float.NEGATIVE_INFINITY
            for (group in groups) {
                val representative = byId[group.representativeEmbeddingId] ?: continue
                val score = cosineSimilarity(embedding.vector, representative.vector)
                if (score >= threshold && score > bestScore) {
                    bestGroup = group
                    bestScore = score
                }
            }

            if (bestGroup == null) {
                groups += MutablePersonCluster(
                    id = "person-${embedding.id}",
                    representativeEmbeddingId = embedding.id,
                    embeddingIds = mutableListOf(embedding.id),
                )
            } else {
                bestGroup.embeddingIds += embedding.id
            }
        }

        return groups.map { it.toPersonCluster() }
    }

    /** Déplace un visage vers un autre groupe ; utilisé pour les corrections manuelles. */
    fun reassign(
        clusters: List<PersonCluster>,
        embeddingId: String,
        targetClusterId: String,
    ): List<PersonCluster> {
        require(clusters.any { it.id == targetClusterId }) { "Groupe cible introuvable" }

        val updated = clusters.map { cluster ->
            cluster.copy(embeddingIds = cluster.embeddingIds.filterNot { it == embeddingId })
        }.filter { it.embeddingIds.isNotEmpty() }

        return updated.map { cluster ->
            if (cluster.id == targetClusterId) {
                val ids = if (embeddingId in cluster.embeddingIds) {
                    cluster.embeddingIds
                } else {
                    cluster.embeddingIds + embeddingId
                }
                cluster.copy(
                    embeddingIds = ids,
                    representativeEmbeddingId = ids.first(),
                )
            } else {
                cluster.copy(
                    representativeEmbeddingId = cluster.embeddingIds.firstOrNull()
                        ?: cluster.representativeEmbeddingId,
                )
            }
        }
    }

    /** Fusionne deux groupes, en conservant le nom du groupe principal s'il existe. */
    fun merge(
        clusters: List<PersonCluster>,
        sourceClusterId: String,
        targetClusterId: String,
    ): List<PersonCluster> {
        require(sourceClusterId != targetClusterId) { "Les deux groupes doivent être différents" }
        val source = clusters.firstOrNull { it.id == sourceClusterId }
            ?: error("Groupe source introuvable")
        val target = clusters.firstOrNull { it.id == targetClusterId }
            ?: error("Groupe cible introuvable")

        val mergedIds = (target.embeddingIds + source.embeddingIds).distinct()
        return clusters.filterNot { it.id == sourceClusterId || it.id == targetClusterId }
            .map { it.copy(representativeEmbeddingId = it.embeddingIds.first()) }
            .toMutableList()
            .also { result ->
                result += PersonCluster(
                    id = target.id,
                    displayName = target.displayName ?: source.displayName,
                    representativeEmbeddingId = mergedIds.first(),
                    embeddingIds = mergedIds,
                )
            }
            .sortedBy { it.id }
    }

    private data class MutablePersonCluster(
        val id: String,
        val displayName: String? = null,
        var representativeEmbeddingId: String,
        val embeddingIds: MutableList<String>,
    ) {
        fun toPersonCluster() = PersonCluster(
            id = id,
            displayName = displayName,
            representativeEmbeddingId = representativeEmbeddingId,
            embeddingIds = embeddingIds.toList(),
        )
    }
}

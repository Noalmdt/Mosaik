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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceClusteringTest {

    @Test
    fun `similarite cosinus vaut un pour un vecteur identique`() {
        val vector = floatArrayOf(0.2f, 0.5f, 0.8f, 0.1f)

        val score = FaceClustering.cosineSimilarity(vector, vector.copyOf())

        assertEquals(1f, score, 0.0001f)
    }

    @Test
    fun `similarite cosinus vaut zero pour deux vecteurs orthogonaux`() {
        val score = FaceClustering.cosineSimilarity(
            floatArrayOf(1f, 0f),
            floatArrayOf(0f, 1f),
        )

        assertEquals(0f, score, 0.0001f)
    }

    @Test
    fun `seuil 0_75 separe les vraies paires des fausses paires mesurees`() {
        // Deux personnes avec une similarité de 0,54, comme la mesure WP56.
        val first = floatArrayOf(1f, 0f)
        val second = floatArrayOf(
            0.54f,
            kotlin.math.sqrt(1f - 0.54f * 0.54f),
        )
        val embeddings = listOf(
            embedding("a1", first),
            embedding("a2", first),
            embedding("b1", second),
            embedding("b2", second),
        )

        val clusters = FaceClustering.cluster(embeddings)

        assertEquals(2, clusters.size)
        assertEquals(2, clusters.first().embeddingIds.size)
        assertEquals(2, clusters.last().embeddingIds.size)

        // Le même jeu de test avec un seuil trop bas fusionne les deux personnes.
        assertEquals(1, FaceClustering.cluster(embeddings, threshold = 0.5f).size)
    }

    @Test
    fun `huit visages de deux photos sont retrouves en huit personnes distinctes`() {
        val embeddings = (0 until 8).flatMap { index ->
            listOf(
                embedding("A${index + 1}", oneHot(index)),
                embedding("B${index + 1}", oneHot(index)),
            )
        }

        val clusters = FaceClustering.cluster(embeddings)

        assertEquals(8, clusters.size)
        assertTrue(clusters.all { it.embeddingIds.size == 2 })
        val pairs = clusters.map { it.embeddingIds.sorted() }.toSet()
        assertTrue(pairs.contains(listOf("A1", "B1")))
        assertTrue(pairs.contains(listOf("A4", "B4")))
        assertTrue(pairs.contains(listOf("A8", "B8")))
    }

    @Test
    fun `une correction manuelle deplace un visage vers un autre groupe`() {
        val embeddings = listOf(
            embedding("a1", oneHot(0)),
            embedding("a2", oneHot(0)),
            embedding("b1", oneHot(1)),
            embedding("b2", oneHot(1)),
        )
        val clusters = FaceClustering.cluster(embeddings)
        val targetId = clusters.first { "b1" in it.embeddingIds }.id

        val corrected = FaceClustering.reassign(clusters, "a2", targetId)

        assertTrue(corrected.first { it.id == targetId }.embeddingIds.contains("a2"))
        assertTrue(corrected.none { "a2" in it.embeddingIds && it.id != targetId })
    }

    @Test
    fun `la fusion conserve les visages et le nom du groupe principal`() {
        val clusters = listOf(
            PersonCluster("person-1", "Alice", "a1", listOf("a1", "a2")),
            PersonCluster("person-2", null, "b1", listOf("b1")),
            PersonCluster("person-3", "Autre", "c1", listOf("c1")),
        )

        val merged = FaceClustering.merge(clusters, "person-2", "person-1")

        assertEquals(2, merged.size)
        val alice = merged.first { it.id == "person-1" }
        assertEquals("Alice", alice.displayName)
        assertEquals(listOf("a1", "a2", "b1"), alice.embeddingIds)
    }

    private fun embedding(id: String, vector: FloatArray) = FaceEmbedding(
        id = id,
        mediaUri = "content://media/$id",
        faceIndex = 0,
        vector = vector,
    )

    private fun oneHot(index: Int, size: Int = 8): FloatArray = FloatArray(size) { position ->
        if (position == index) 1f else 0f
    }
}

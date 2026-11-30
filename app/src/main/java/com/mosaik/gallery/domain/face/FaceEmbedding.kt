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
 * Un visage aligné, associé à son vecteur local.
 *
 * Aucune image ni vecteur ne quitte l'appareil. [mediaUri] permet de retrouver
 * la photo d'origine sans dupliquer les médias dans le coffre facial. [box]
 * est la zone du visage sur cette photo, utilisée pour afficher un recadrage.
 */
data class FaceEmbedding(
    val id: String,
    val mediaUri: String,
    val faceIndex: Int,
    val vector: FloatArray,
    val box: FaceRect = FaceRect.FULL,
)

/** Groupe de visages supposés représenter la même personne. */
data class PersonCluster(
    val id: String,
    val displayName: String? = null,
    val representativeEmbeddingId: String,
    val embeddingIds: List<String>,
)

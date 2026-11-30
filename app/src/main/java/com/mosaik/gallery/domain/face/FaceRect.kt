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
 * Zone occupée par un visage dans la photo d'origine, en coordonnées
 * normalisées (0..1). Elle permet d'afficher un vrai recadrage sans dupliquer
 * ni stocker d'image supplémentaire.
 *
 * [FULL] représente une entrée ancienne, enregistrée avant que la boîte ne
 * soit conservée : l'écran affiche alors la photo entière, comme auparavant.
 */
data class FaceRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    companion object {
        val FULL = FaceRect(0f, 0f, 1f, 1f)
    }
}

/**
 * Contrôles géométriques appliqués avant de considérer une détection comme un
 * visage. Le détecteur BlazeFace « full range » est volontairement permissif :
 * sans ces contrôles, des textures, des ombres ou des objets sont comptés.
 *
 * Cette partie est volontairement sans dépendance Android pour être testable
 * par les tests JVM du projet.
 */
object FaceGeometry {

    const val MIN_WIDTH_RATIO = 0.04f
    const val MIN_HEIGHT_RATIO = 0.05f
    const val MIN_ASPECT_RATIO = 0.55f
    const val MAX_ASPECT_RATIO = 1.80f
    const val MIN_EYE_DISTANCE_PX = 10f

    /**
     * [eyeDistancePx] est la distance entre les yeux, en pixels de l'image
     * complète. Elle vaut [Float.POSITIVE_INFINITY] quand elle n'est pas
     * connue (contrôle de la seule boîte, avant recherche des points).
     */
    fun isValid(
        rect: FaceRect,
        imageWidth: Int,
        imageHeight: Int,
        eyeDistancePx: Float = Float.POSITIVE_INFINITY,
    ): Boolean {
        if (imageWidth <= 0 || imageHeight <= 0) return false
        if (rect.width <= 0f || rect.height <= 0f) return false
        if (rect.x < -0.02f || rect.y < -0.02f) return false
        if (rect.x + rect.width > 1.02f || rect.y + rect.height > 1.02f) return false
        if (rect.width < MIN_WIDTH_RATIO || rect.height < MIN_HEIGHT_RATIO) return false

        val widthPx = rect.width * imageWidth
        val heightPx = rect.height * imageHeight
        val aspectRatio = widthPx / heightPx
        if (aspectRatio !in MIN_ASPECT_RATIO..MAX_ASPECT_RATIO) return false

        if (eyeDistancePx.isFinite() && eyeDistancePx < MIN_EYE_DISTANCE_PX) return false
        return true
    }
}

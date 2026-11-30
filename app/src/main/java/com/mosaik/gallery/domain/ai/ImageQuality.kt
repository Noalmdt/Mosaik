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

import kotlin.math.abs
import kotlin.math.sqrt

/** Mesures brutes calculées sur une miniature en niveaux de gris. */
data class QualityMetrics(
    val blurScore: Double,
    val meanLuminance: Double,
    val contrast: Double,
    val darkRatio: Double,
    val brightRatio: Double,
    val edgeOffsetX: Double,
    val edgeOffsetY: Double,
)

/**
 * Heuristiques locales de qualité : aucun modèle, aucun réseau, aucune permission.
 *
 * Les résultats sont des **suggestions** : l'application ne supprime et ne
 * modifie jamais un média à partir de ces seuls chiffres. Les calculs sont
 * purs et testables en JVM ; le décodeur Android fournit seulement la miniature.
 */
object ImageQuality {

    const val BLUR_THRESHOLD = 60.0
    const val LOW_CONTRAST_THRESHOLD = 18.0
    const val DARK_MEAN_THRESHOLD = 45.0
    const val BRIGHT_MEAN_THRESHOLD = 215.0
    const val OFF_CENTER_THRESHOLD = 0.18

    fun analyze(gray: IntArray, width: Int, height: Int): QualityMetrics {
        require(width >= 3 && height >= 3) { "Miniature trop petite pour l'analyse" }
        require(gray.size >= width * height) { "Tableau de pixels incomplet" }

        var sum = 0.0
        var sumSquares = 0.0
        var dark = 0
        var bright = 0
        for (index in 0 until width * height) {
            val value = gray[index].coerceIn(0, 255)
            sum += value
            sumSquares += value.toDouble() * value
            if (value < 32) dark++
            if (value > 224) bright++
        }
        val count = (width * height).toDouble()
        val mean = sum / count
        val contrast = sqrt(maxOf(0.0, sumSquares / count - mean * mean))

        // Variance du Laplacian : une image nette garde des transitions fortes,
        // une image floue les écrase. Les bords sont exclus du calcul.
        var laplacianSum = 0.0
        var laplacianSquares = 0.0
        var laplacianCount = 0
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val index = y * width + x
                val center = gray[index].coerceIn(0, 255).toDouble()
                val lap = 4 * center -
                    gray[index - 1].coerceIn(0, 255) -
                    gray[index + 1].coerceIn(0, 255) -
                    gray[index - width].coerceIn(0, 255) -
                    gray[index + width].coerceIn(0, 255)
                laplacianSum += lap
                laplacianSquares += lap * lap
                laplacianCount++
            }
        }
        val lapMean = laplacianSum / laplacianCount
        val blurScore = maxOf(0.0, laplacianSquares / laplacianCount - lapMean * lapMean)

        // Centre de gravité des contours. Un sujet très décentré donne une
        // indication de cadrage, sans prétendre détecter ce que représente l'image.
        var gradientSum = 0.0
        var gradientX = 0.0
        var gradientY = 0.0
        for (y in 0 until height - 1) {
            for (x in 0 until width - 1) {
                val index = y * width + x
                val right = gray[index + 1].coerceIn(0, 255)
                val down = gray[index + width].coerceIn(0, 255)
                val center = gray[index].coerceIn(0, 255)
                val gradient = abs(right - center) + abs(down - center).toDouble()
                gradientSum += gradient
                gradientX += gradient * x
                gradientY += gradient * y
            }
        }
        val offsetX = if (gradientSum == 0.0 || width <= 1) {
            0.0
        } else {
            (gradientX / gradientSum / (width - 1) - 0.5) * 2.0
        }
        val offsetY = if (gradientSum == 0.0 || height <= 1) {
            0.0
        } else {
            (gradientY / gradientSum / (height - 1) - 0.5) * 2.0
        }

        return QualityMetrics(
            blurScore = blurScore,
            meanLuminance = mean,
            contrast = contrast,
            darkRatio = dark / count,
            brightRatio = bright / count,
            edgeOffsetX = offsetX,
            edgeOffsetY = offsetY,
        )
    }

    /** Libellés français affichés comme simples suggestions à l'utilisateur. */
    fun labels(metrics: QualityMetrics): List<String> {
        val labels = mutableListOf<String>()
        if (metrics.blurScore < BLUR_THRESHOLD) labels += "Flou probable"
        if (metrics.meanLuminance < DARK_MEAN_THRESHOLD) {
            labels += "Sous-exposée"
        } else if (metrics.meanLuminance > BRIGHT_MEAN_THRESHOLD) {
            labels += "Surexposée"
        }
        if (metrics.contrast < LOW_CONTRAST_THRESHOLD) labels += "Faible contraste"
        if (abs(metrics.edgeOffsetX) > OFF_CENTER_THRESHOLD ||
            abs(metrics.edgeOffsetY) > OFF_CENTER_THRESHOLD
        ) {
            labels += "Cadrage décentré"
        }
        return labels
    }
}

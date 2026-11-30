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
package com.mosaik.gallery.data.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.mosaik.gallery.domain.face.FaceGeometry
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Alignement facial local : 5 points MediaPipe -> gabarit 112x112.
 *
 * Aucune donnée ne quitte l'appareil. Le gabarit utilisé est le gabarit classique
 * de recadrage facial 112x112 (yeux, nez, coins de la bouche). La rotation et
 * l'échelle sont estimées à partir des yeux, puis la translation est centrée sur
 * les 5 points. Ce choix reste à valider par les mesures de similarité sur le WP56.
 */
object FaceAligner {

    const val OUTPUT_SIZE = 112

    // Indices du maillage facial MediaPipe (478 points).
    private const val EYE_A_OUTER = 33
    private const val EYE_A_INNER = 133
    private const val EYE_B_INNER = 362
    private const val EYE_B_OUTER = 263
    private const val NOSE_TIP = 1
    private const val MOUTH_A = 61
    private const val MOUTH_B = 291

    // Gabarit 112x112 : oeil gauche, oeil droit, nez, bouche gauche, bouche droite.
    private val TEMPLATE = floatArrayOf(
        38.2946f, 51.6963f,
        73.5318f, 51.5014f,
        56.0252f, 71.7366f,
        41.5493f, 92.3655f,
        70.7299f, 92.2041f,
    )

    fun align(source: Bitmap, points: List<FacePoint>): Bitmap {
        require(points.size > maxOf(EYE_B_INNER, MOUTH_B)) {
            "Nombre de points faciaux insuffisant : ${points.size}"
        }

        val width = source.width.toFloat()
        val height = source.height.toFloat()

        fun middle(a: FacePoint, b: FacePoint) = FacePoint((a.x + b.x) / 2f, (a.y + b.y) / 2f)

        var eyeA = middle(points[EYE_A_OUTER], points[EYE_A_INNER])
        var eyeB = middle(points[EYE_B_INNER], points[EYE_B_OUTER])
        var mouthA = points[MOUTH_A]
        var mouthB = points[MOUTH_B]

        // Ordonnance gauche -> droite pour éviter un visage aligné à l'envers.
        if (eyeA.x > eyeB.x) {
            val swap = eyeA
            eyeA = eyeB
            eyeB = swap
        }
        if (mouthA.x > mouthB.x) {
            val swap = mouthA
            mouthA = mouthB
            mouthB = swap
        }

        val sourcePoints = listOf(eyeA, eyeB, points[NOSE_TIP], mouthA, mouthB)
            .map { floatArrayOf(it.x * width, it.y * height) }
        val sourceCx = sourcePoints.sumOf { it[0].toDouble() }.toFloat() / sourcePoints.size
        val sourceCy = sourcePoints.sumOf { it[1].toDouble() }.toFloat() / sourcePoints.size
        val targetCx = TEMPLATE.filterIndexed { index, _ -> index % 2 == 0 }.sum() / 5f
        val targetCy = TEMPLATE.filterIndexed { index, _ -> index % 2 == 1 }.sum() / 5f

        val sourceEyeDistance = hypot(
            sourcePoints[1][0] - sourcePoints[0][0],
            sourcePoints[1][1] - sourcePoints[0][1],
        )
        val targetEyeDistance = hypot(
            TEMPLATE[2] - TEMPLATE[0],
            TEMPLATE[3] - TEMPLATE[1],
        )
        require(sourceEyeDistance >= FaceGeometry.MIN_EYE_DISTANCE_PX) {
            "Yeux trop proches pour un alignement fiable"
        }

        val scale = targetEyeDistance / sourceEyeDistance
        val sourceAngle = atan2(
            sourcePoints[1][1] - sourcePoints[0][1],
            sourcePoints[1][0] - sourcePoints[0][0],
        )
        val targetAngle = atan2(TEMPLATE[3] - TEMPLATE[1], TEMPLATE[2] - TEMPLATE[0])
        val rotationDegrees = Math.toDegrees((targetAngle - sourceAngle).toDouble()).toFloat()

        val transform = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotationDegrees)
        }
        val mappedCentroid = floatArrayOf(sourceCx, sourceCy)
        transform.mapPoints(mappedCentroid)
        transform.postTranslate(targetCx - mappedCentroid[0], targetCy - mappedCentroid[1])

        val aligned = Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(aligned)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(
            source,
            transform,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        return aligned
    }
}

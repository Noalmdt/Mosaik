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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.mosaik.gallery.domain.face.FaceGeometry
import com.mosaik.gallery.domain.face.FaceRect
import kotlin.math.hypot

/** Boîte englobante d'un visage, en coordonnées normalisées (0..1). */
data class FaceDetection(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    /** Points faciaux normalisés, conservés pour l'alignement 112x112. */
    val points: List<FacePoint> = emptyList(),
)

/** Point facial normalisé (0..1) issu des points MediaPipe. */
data class FacePoint(val x: Float, val y: Float)

/** Résultat d'une détection locale. Aucune image ne quitte l'appareil. */
data class FaceDetectionResult(
    val faces: List<FaceDetection>,
    val detectionMs: Long,
    val imageWidth: Int,
    val imageHeight: Int,
    val modelLoadMs: Long = 0,
    val imageName: String = "",
    val boxCount: Int = 0,
)

/** Résumé d'une image analysée lors d'un balayage local. */
data class ImageFaceSummary(
    val imageName: String,
    val faceCount: Int,
    val detectionMs: Long,
    val uri: Uri,
    val boxCount: Int = 0,
)

/**
 * Détection et géométrie faciale 100 % locales.
 *
 * `detect()` utilise uniquement le Face Landmarker (comparaison historique).
 * `detectGroup()` utilise d'abord BlazeFace full-range pour trouver les visages
 * d'un groupe, puis recadre chaque boîte pour obtenir les 478 points du
 * Face Landmarker. Aucune donnée ne quitte l'appareil.
 *
 * Une boîte sans points faciaux confirmés n'est plus comptée comme un visage :
 * c'était la cause principale des détections « de n'importe quoi ».
 */
class FaceDetector(context: Context) : AutoCloseable {

    private val landmarker: FaceLandmarker = FaceLandmarker.createFromOptions(
        context,
        FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("models/face_landmarker.task")
                    .build(),
            )
            .setRunningMode(RunningMode.IMAGE)
            .setNumFaces(10)
            .setMinFaceDetectionConfidence(0.4f)
            .setMinFacePresenceConfidence(0.4f)
            .setMinTrackingConfidence(0.4f)
            .setOutputFaceBlendshapes(false)
            .setOutputFacialTransformationMatrixes(false)
            .build(),
    )

    private val boxDetector = FaceBoxDetector(context)

    /** Détection historique par le seul Face Landmarker. */
    fun detect(bitmap: Bitmap): FaceDetectionResult {
        val startedAt = System.currentTimeMillis()
        val faces = BitmapImageBuilder(bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false))
            .build().use { image ->
            val result = landmarker.detect(image)
            result.faceLandmarks().mapNotNull { landmarks ->
                val points = landmarks.map { FacePoint(it.x(), it.y()) }
                val rect = rectOf(points)
                if (!isUsable(rect, points, bitmap.width, bitmap.height)) {
                    return@mapNotNull null
                }
                FaceDetection(
                    x = rect.x,
                    y = rect.y,
                    width = rect.width,
                    height = rect.height,
                    points = points,
                )
            }
        }
        return FaceDetectionResult(
            faces = faces,
            detectionMs = System.currentTimeMillis() - startedAt,
            imageWidth = bitmap.width,
            imageHeight = bitmap.height,
        )
    }

    /**
     * Détection multi-visages pour les photos de groupe.
     *
     * Chaque boîte est agrandie de 25 % puis confiée au Face Landmarker. Les
     * points obtenus sont renormalisés par rapport à l'image complète. Une
     * boîte sans points confirmés, ou dont la géométrie est invraisemblable,
     * est écartée : elle ne compte ni comme visage ni comme personne.
     */
    fun detectGroup(bitmap: Bitmap): FaceDetectionResult {
        val startedAt = System.currentTimeMillis()
        val imageWidth = bitmap.width
        val imageHeight = bitmap.height
        val boxes = boxDetector.detect(bitmap)

        val faces = boxes.mapNotNull { box ->
            val bounds = box.bounds
            val padX = bounds.width() * CROP_PADDING_RATIO
            val padY = bounds.height() * CROP_PADDING_RATIO
            val left = (bounds.left - padX).toInt().coerceIn(0, imageWidth - 1)
            val top = (bounds.top - padY).toInt().coerceIn(0, imageHeight - 1)
            val right = (bounds.right + padX).toInt().coerceIn(left + 1, imageWidth)
            val bottom = (bounds.bottom + padY).toInt().coerceIn(top + 1, imageHeight)
            val cropWidth = right - left
            val cropHeight = bottom - top

            // Recadrage DETACHÉ : Canvas copie réellement les pixels. On évite
            // Bitmap.createBitmap(source, ...) qui partagerait le tampon avec
            // l'original, et MediaPipe pourra recycler ce recadrage sans toucher
            // à l'image d'origine (nécessaire pour les 7 autres visages).
            val crop = Bitmap.createBitmap(cropWidth, cropHeight, Bitmap.Config.ARGB_8888)
            Canvas(crop).drawBitmap(
                bitmap,
                Rect(left, top, right, bottom),
                Rect(0, 0, cropWidth, cropHeight),
                null,
            )
            // Une boîte sans points confirmés n'est pas un visage : la
            // conserver faisait compter des textures et des objets.
            val landmarks = BitmapImageBuilder(crop).build().use { image ->
                landmarker.detect(image).faceLandmarks().firstOrNull()
            } ?: return@mapNotNull null

            val points = landmarks.map { point ->
                FacePoint(
                    x = (left + point.x() * cropWidth) / imageWidth,
                    y = (top + point.y() * cropHeight) / imageHeight,
                )
            }
            val rect = rectOf(points)
            if (!isUsable(rect, points, imageWidth, imageHeight)) {
                return@mapNotNull null
            }
            FaceDetection(
                x = rect.x,
                y = rect.y,
                width = rect.width,
                height = rect.height,
                points = points,
            )
        }

        return FaceDetectionResult(
            faces = faces,
            detectionMs = System.currentTimeMillis() - startedAt,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            boxCount = boxes.size,
        )
    }

    override fun close() {
        landmarker.close()
        boxDetector.close()
    }

    private fun rectOf(points: List<FacePoint>): FaceRect {
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        return FaceRect(
            x = minX,
            y = minY,
            width = maxX - minX,
            height = maxY - minY,
        )
    }

    /** Distance inter-oculaire en pixels de l'image complète. */
    private fun eyeDistance(
        points: List<FacePoint>,
        imageWidth: Int,
        imageHeight: Int,
    ): Float {
        if (points.size <= RIGHT_EYE_INDEX || points.size <= LEFT_EYE_INDEX) return 0f
        val right = points[RIGHT_EYE_INDEX]
        val left = points[LEFT_EYE_INDEX]
        return hypot(
            (right.x - left.x) * imageWidth,
            (right.y - left.y) * imageHeight,
        )
    }

    private fun isUsable(
        rect: FaceRect,
        points: List<FacePoint>,
        imageWidth: Int,
        imageHeight: Int,
    ): Boolean = FaceGeometry.isValid(
        rect = rect,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        eyeDistancePx = eyeDistance(points, imageWidth, imageHeight),
    )

    private companion object {
        const val CROP_PADDING_RATIO = 0.25f
        // Maille faciale MediaPipe : coins externes des deux yeux.
        const val RIGHT_EYE_INDEX = 33
        const val LEFT_EYE_INDEX = 263
    }
}

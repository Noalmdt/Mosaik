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
import android.graphics.RectF
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facedetector.FaceDetector as MediaPipeFaceDetector
import com.mosaik.gallery.domain.face.FaceGeometry
import com.mosaik.gallery.domain.face.FaceRect

/** Boîte faciale renvoyée par le détecteur BlazeFace full-range, en pixels. */
data class FaceBox(
    val bounds: RectF,
    val score: Float,
)

/**
 * Détection multi-visages pour les photos de groupe (appareil photo arrière).
 *
 * Le modèle `blaze_face_full_range.tflite` est Apache 2.0, téléchargé depuis
 * l'URL officielle MediaPipe et vérifié par empreinte SHA-256. Il peut détecter
 * jusqu'à 10 visages, contre 1–2 observés avec le détecteur intégré au
 * Face Landmarker sur nos photos de groupe de 8 personnes.
 *
 * Ce modèle est volontairement très large : à seuil bas, il réagit à des
 * textures ou des objets. Les boîtes trop petites, trop allongées ou hors
 * cadre sont donc écartées avant d'être transmises au Face Landmarker.
 */
class FaceBoxDetector(context: Context) : AutoCloseable {

    private val detector: MediaPipeFaceDetector = MediaPipeFaceDetector.createFromOptions(
        context,
        MediaPipeFaceDetector.FaceDetectorOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("models/blaze_face_full_range.tflite")
                    .build(),
            )
            .setRunningMode(RunningMode.IMAGE)
            .setMinDetectionConfidence(DETECTION_THRESHOLD)
            .setMinSuppressionThreshold(SUPPRESSION_THRESHOLD)
            .build(),
    )

    fun detect(bitmap: Bitmap): List<FaceBox> =
        // MediaPipe recycle le bitmap fourni à BitmapImageContainer.close().
        // On lui donne donc une copie détachée : l'image d'origine reste
        // utilisable pour le recadrage et l'alignement ensuite.
        BitmapImageBuilder(bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false))
            .build().use { image ->
                detector.detect(image).detections().mapNotNull { detection ->
                    val bounds = detection.boundingBox()
                    val normalized = FaceRect(
                        x = bounds.left / bitmap.width,
                        y = bounds.top / bitmap.height,
                        width = bounds.width() / bitmap.width,
                        height = bounds.height() / bitmap.height,
                    )
                    if (!FaceGeometry.isValid(normalized, bitmap.width, bitmap.height)) {
                        return@mapNotNull null
                    }
                    FaceBox(
                        bounds = bounds,
                        score = detection.categories().firstOrNull()?.score() ?: 0f,
                    )
                }
            }

    override fun close() {
        detector.close()
    }

    private companion object {
        // Les visages des photos de groupe mesurées sur le WP56 ont des scores
        // de 0,44 à 0,96 : garder 0,45 n'en perd aucun. Le filtrage des faux
        // positifs est fait ensuite par les points faciaux et la géométrie.
        const val DETECTION_THRESHOLD = 0.45f
        const val SUPPRESSION_THRESHOLD = 0.3f
    }
}

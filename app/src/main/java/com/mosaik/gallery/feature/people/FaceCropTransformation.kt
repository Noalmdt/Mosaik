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
package com.mosaik.gallery.feature.people

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import coil.size.Size
import coil.transform.Transformation
import com.mosaik.gallery.domain.face.FaceRect
import kotlin.math.roundToInt

/**
 * Recadre une vignette sur la zone du visage enregistrée avec l'embedding.
 * Aucune image supplémentaire n'est stockée : la photo d'origine reste la
 * seule source, comme pour le reste de l'application.
 */
internal class FaceCropTransformation(
    private val box: FaceRect,
    private val outputSize: Int = 160,
) : Transformation {

    override val cacheKey: String
        get() = "faceCrop(${box.x},${box.y},${box.width},${box.height},$outputSize)"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (box == FaceRect.FULL || input.width <= 0 || input.height <= 0) return input

        val left = (box.x * input.width).roundToInt().coerceIn(0, input.width - 1)
        val top = (box.y * input.height).roundToInt().coerceIn(0, input.height - 1)
        val right = ((box.x + box.width) * input.width).roundToInt()
            .coerceIn(left + 1, input.width)
        val bottom = ((box.y + box.height) * input.height).roundToInt()
            .coerceIn(top + 1, input.height)

        // Un peu de marge pour garder le front et le menton dans le carré.
        val padX = ((right - left) * PADDING_RATIO).roundToInt()
        val padY = ((bottom - top) * PADDING_RATIO).roundToInt()
        val cropLeft = (left - padX).coerceIn(0, input.width - 1)
        val cropTop = (top - padY).coerceIn(0, input.height - 1)
        val cropRight = (right + padX).coerceIn(cropLeft + 1, input.width)
        val cropBottom = (bottom + padY).coerceIn(cropTop + 1, input.height)

        val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(
            input,
            Rect(cropLeft, cropTop, cropRight, cropBottom),
            Rect(0, 0, outputSize, outputSize),
            null,
        )
        return output
    }

    private companion object {
        const val PADDING_RATIO = 0.15f
    }
}

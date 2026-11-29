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
package com.mosaik.gallery.domain.editor

import kotlin.math.pow

/** Calculs purs de l'éditeur, testables en JVM sans Android. */
object EditMath {

    private const val MIN_CROP_SIZE = 0.05f
    private const val LUMA_R = 0.2126f
    private const val LUMA_G = 0.7152f
    private const val LUMA_B = 0.0722f

    fun clamp(value: Float, min: Float, max: Float): Float =
        value.coerceIn(min, max)

    fun normalize(params: EditParams): EditParams {
        var left = clamp(params.cropLeft, 0f, 1f)
        var top = clamp(params.cropTop, 0f, 1f)
        var right = clamp(params.cropRight, 0f, 1f)
        var bottom = clamp(params.cropBottom, 0f, 1f)
        if (right - left < MIN_CROP_SIZE) {
            right = (left + MIN_CROP_SIZE).coerceAtMost(1f)
            left = right - MIN_CROP_SIZE
        }
        if (bottom - top < MIN_CROP_SIZE) {
            bottom = (top + MIN_CROP_SIZE).coerceAtMost(1f)
            top = bottom - MIN_CROP_SIZE
        }
        val rotation = (((params.rotation % 360) + 360) % 360) / 90 * 90
        return params.copy(
            cropLeft = left,
            cropTop = top,
            cropRight = right,
            cropBottom = bottom,
            rotation = rotation,
            brightness = clamp(params.brightness, -0.5f, 0.5f),
            contrast = clamp(params.contrast, 0.5f, 1.5f),
            saturation = clamp(params.saturation, 0f, 2f),
            exposure = clamp(params.exposure, -1f, 1f),
        )
    }

    fun cropRect(params: EditParams): CropRect {
        val normalized = normalize(params)
        return CropRect(
            left = normalized.cropLeft,
            top = normalized.cropTop,
            right = normalized.cropRight,
            bottom = normalized.cropBottom,
        )
    }

    /** Applique le préréglage avant le calcul de la matrice de couleurs. */
    fun effective(params: EditParams): EditParams = when (params.filter) {
        EditorFilter.NONE -> params
        EditorFilter.CLAIR -> params.copy(
            brightness = clamp(params.brightness + 0.05f, -0.5f, 0.5f),
            contrast = clamp(params.contrast + 0.05f, 0.5f, 1.5f),
        )
        EditorFilter.CHAUD -> params.copy(
            brightness = clamp(params.brightness + 0.02f, -0.5f, 0.5f),
            saturation = clamp(params.saturation + 0.05f, 0f, 2f),
        )
        EditorFilter.NOIR_BLANC -> params.copy(saturation = 0f)
    }

    /**
     * Matrice 4×5 (20 flottants) utilisable par android.graphics.ColorMatrix.
     * L'ordre est : exposition, contraste, luminosité, puis saturation.
     */
    fun colorMatrix(params: EditParams): FloatArray {
        val values = normalize(effective(params))
        val scale = 2f.pow(values.exposure) * values.contrast
        val offset = 0.5f - 0.5f * values.contrast + values.brightness
        val saturation = values.saturation
        val cross = 1f - saturation
        return floatArrayOf(
            scale * (saturation + LUMA_R * cross), scale * (LUMA_G * cross), scale * (LUMA_B * cross), 0f, offset,
            scale * (LUMA_R * cross), scale * (saturation + LUMA_G * cross), scale * (LUMA_B * cross), 0f, offset,
            scale * (LUMA_R * cross), scale * (LUMA_G * cross), scale * (saturation + LUMA_B * cross), 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}

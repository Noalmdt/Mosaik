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
package com.mosaik.gallery.data.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import com.mosaik.gallery.domain.editor.EditMath
import com.mosaik.gallery.domain.editor.EditParams

enum class ExportFormat(val mime: String, val extension: String) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    ;
}

/**
 * Applique les paramètres d'édition sans jamais écrire sur le fichier d'origine.
 * Les bitmaps intermédiaires ne sont pas recyclés : Bitmap.createBitmap peut
 * partager le tampon de pixels avec la source.
 */
object ImageEditor {

    fun load(context: Context, uri: Uri, maxDimension: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val openedForBounds = context.contentResolver.openInputStream(uri)
            ?: error("Image illisible")
        openedForBounds.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Image illisible")

        val sample = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: error("Image illisible")

        return orient(decoded, exifDegrees(context, uri))
    }

    fun apply(params: EditParams, source: Bitmap): Bitmap {
        val crop = EditMath.cropRect(params)
        val left = (crop.left * source.width).toInt().coerceIn(0, source.width - 1)
        val top = (crop.top * source.height).toInt().coerceIn(0, source.height - 1)
        val right = (crop.right * source.width).toInt().coerceIn(left + 1, source.width)
        val bottom = (crop.bottom * source.height).toInt().coerceIn(top + 1, source.height)

        val croppedSource = Bitmap.createBitmap(source, left, top, right - left, bottom - top)
        val cropped = Bitmap.createBitmap(right - left, bottom - top, Bitmap.Config.ARGB_8888)
        Canvas(cropped).drawBitmap(croppedSource, 0f, 0f, null)

        val normalized = EditMath.normalize(params)
        val swap = normalized.rotation == 90 || normalized.rotation == 270
        val outWidth = if (swap) cropped.height else cropped.width
        val outHeight = if (swap) cropped.width else cropped.height
        val transformed = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val matrix = Matrix()
        val centerX = cropped.width / 2f
        val centerY = cropped.height / 2f
        if (normalized.flipHorizontal) matrix.postScale(-1f, 1f, centerX, centerY)
        if (normalized.flipVertical) matrix.postScale(1f, -1f, centerX, centerY)
        if (normalized.rotation != 0) {
            matrix.postRotate(normalized.rotation.toFloat(), centerX, centerY)
        }
        Canvas(transformed).apply {
            translate((outWidth - cropped.width) / 2f, (outHeight - cropped.height) / 2f)
            drawBitmap(cropped, matrix, null)
        }

        val colored = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(EditMath.colorMatrix(params)))
        }
        Canvas(colored).drawBitmap(transformed, 0f, 0f, paint)
        return colored
    }

    fun export(
        context: Context,
        uri: Uri,
        params: EditParams,
        format: ExportFormat,
        output: java.io.OutputStream,
    ) {
        val full = load(context, uri, Int.MAX_VALUE)
        val result = apply(params, full)
        val compressFormat = when (format) {
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        }
        val quality = if (format == ExportFormat.JPEG) 92 else 100
        if (!result.compress(compressFormat, quality, output)) error("Export impossible")
    }

    private fun sampleSize(width: Int, height: Int, maxDimension: Int): Int {
        if (maxDimension <= 0 || maxDimension == Int.MAX_VALUE) return 1
        var sample = 1
        while (maxOf(width / sample, height / sample) > maxDimension) sample *= 2
        return sample.coerceAtLeast(1)
    }

    @Suppress("DEPRECATION")
    private fun exifDegrees(context: Context, uri: Uri): Int {
        val stream = context.contentResolver.openInputStream(uri) ?: return 0
        return stream.use { input ->
            runCatching {
                when (ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }.getOrDefault(0)
        }
    }

    private fun orient(source: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return source
        val matrix = Matrix().apply {
            postRotate(degrees.toFloat(), source.width / 2f, source.height / 2f)
        }
        val swap = degrees == 90 || degrees == 270
        val result = Bitmap.createBitmap(
            if (swap) source.height else source.width,
            if (swap) source.width else source.height,
            Bitmap.Config.ARGB_8888,
        )
        Canvas(result).apply {
            translate(
                (result.width - source.width) / 2f,
                (result.height - source.height) / 2f,
            )
            drawBitmap(source, matrix, null)
        }
        return result
    }
}

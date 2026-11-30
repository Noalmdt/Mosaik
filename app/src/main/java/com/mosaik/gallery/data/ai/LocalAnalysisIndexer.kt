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
import android.graphics.BitmapFactory
import android.net.Uri
import com.mosaik.gallery.domain.ai.AutoTags
import com.mosaik.gallery.domain.ai.ContentFingerprint
import com.mosaik.gallery.domain.ai.ImageQuality
import com.mosaik.gallery.domain.ai.QualityMetrics
import com.mosaik.gallery.domain.ai.TagInput
import com.mosaik.gallery.domain.model.MediaItem
import java.security.MessageDigest

/** Résultats partiels d'un passage, conservés même si l'utilisateur arrête. */
data class AnalysisRunResult(
    val scanned: List<Long>,
    val items: List<AnalysisItemRecord>,
)

/** Miniature carrée en niveaux de gris et mesures associées. */
private data class DecodedSample(
    val gray: IntArray,
    val metrics: QualityMetrics,
)

/**
 * Analyse locale à la demande : une photo décodée à la fois, miniature bornée,
 * arrêt propre entre deux médias et aucun réseau. Les vidéos ne sont pas
 * décodées en V1 : elles reçoivent seulement le tag « Vidéo ».
 */
class LocalAnalysisIndexer(context: Context) {

    private val resolver = context.applicationContext.contentResolver

    fun analyze(
        candidates: List<MediaItem>,
        onProgress: (scanned: Int, total: Int) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
    ): Result<AnalysisRunResult> {
        val scanned = mutableListOf<Long>()
        val items = mutableListOf<AnalysisItemRecord>()
        return try {
            candidates.forEachIndexed { index, media ->
                if (isCancelled()) {
                    return Result.success(AnalysisRunResult(scanned, items))
                }

                val sample = if (media.isVideo) null else loadSample(media.uri)
                val metrics = sample?.metrics
                val qualityLabels = metrics?.let { ImageQuality.labels(it) } ?: emptyList()
                val perceptualHash = sample?.let {
                    ContentFingerprint.differenceHash(it.gray, IMAGE_SAMPLE_SIZE, IMAGE_SAMPLE_SIZE)
                } ?: 0L
                // Les vidéos peuvent faire plusieurs Go : on ne lit pas leur
                // contenu dans cette V1, elles reçoivent seulement un tag.
                val contentHash = if (media.isVideo) "" else contentHash(media.uri)

                val tags = AutoTags.forMedia(
                    TagInput(
                        relativePath = media.relativePath,
                        isVideo = media.isVideo,
                        isFavorite = media.isFavorite || media.isLocalFavorite,
                        qualityLabels = qualityLabels,
                    ),
                )
                items += AnalysisItemRecord(
                    mediaId = media.mediaStoreId,
                    uri = media.uri.toString(),
                    contentHash = contentHash,
                    perceptualHash = perceptualHash,
                    blurScore = metrics?.blurScore ?: 0.0,
                    meanLuminance = metrics?.meanLuminance ?: 0.0,
                    contrast = metrics?.contrast ?: 0.0,
                    edgeOffsetX = metrics?.edgeOffsetX ?: 0.0,
                    edgeOffsetY = metrics?.edgeOffsetY ?: 0.0,
                    qualityLabels = qualityLabels,
                    tags = tags,
                )
                scanned += media.mediaStoreId
                onProgress(index + 1, candidates.size)
            }
            Result.success(AnalysisRunResult(scanned, items))
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    /** Décode une miniature de 64 × 64 pixels sans garder la grande image. */
    private fun loadSample(uri: Uri): DecodedSample? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
        } catch (exception: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > IMAGE_SAMPLE_SIZE) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = try {
            resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }
        } catch (exception: Exception) {
            null
        } ?: return null

        return try {
            val width = bitmap.width
            val height = bitmap.height
            if (width <= 0 || height <= 0) return null
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val gray = IntArray(pixels.size) { index ->
                val color = pixels[index]
                val red = (color shr 16) and 0xff
                val green = (color shr 8) and 0xff
                val blue = color and 0xff
                (0.299 * red + 0.587 * green + 0.114 * blue).toInt().coerceIn(0, 255)
            }
            val square = resizeSquare(gray, width, height)
            DecodedSample(
                gray = square,
                metrics = ImageQuality.analyze(square, IMAGE_SAMPLE_SIZE, IMAGE_SAMPLE_SIZE),
            )
        } finally {
            bitmap.recycle()
        }
    }

    /** Rééchantillonnage par plus proche voisin, suffisant pour une empreinte. */
    private fun resizeSquare(gray: IntArray, width: Int, height: Int): IntArray {
        val output = IntArray(IMAGE_SAMPLE_SIZE * IMAGE_SAMPLE_SIZE)
        for (y in 0 until IMAGE_SAMPLE_SIZE) {
            val sourceY = y * maxOf(1, height - 1) / (IMAGE_SAMPLE_SIZE - 1)
            for (x in 0 until IMAGE_SAMPLE_SIZE) {
                val sourceX = x * maxOf(1, width - 1) / (IMAGE_SAMPLE_SIZE - 1)
                output[y * IMAGE_SAMPLE_SIZE + x] = gray[sourceY * width + sourceX]
            }
        }
        return output
    }

    /** Hash exact par flux : aucun média entier n'est gardé en mémoire. */
    private fun contentHash(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }

    private companion object {
        const val IMAGE_SAMPLE_SIZE = 64
    }
}

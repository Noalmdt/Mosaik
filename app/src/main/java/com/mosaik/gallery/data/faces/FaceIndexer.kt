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
package com.mosaik.gallery.data.faces

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import com.mosaik.gallery.data.ai.FaceAligner
import com.mosaik.gallery.data.ai.FaceDetector
import com.mosaik.gallery.data.ai.FaceEmbedder
import com.mosaik.gallery.domain.face.FaceEmbedding
import com.mosaik.gallery.domain.face.FaceRect
import java.util.UUID

/** Résultat d'une passe d'analyse locale, sans aucune donnée réseau. */
data class FaceIndexResult(
    val photosScanned: Int,
    val photosAlreadyIndexed: Int,
    val photosWithFaces: Int,
    val facesAdded: Int,
    val facesSkipped: Int,
    val durationMs: Long,
    val embeddings: List<FaceEmbedding>,
    /** Photos réellement traitées, y compris celles sans visage : elles ne seront pas revues. */
    val scannedUris: List<String> = emptyList(),
)

/**
 * Analyse locale des photos avec la chaîne validée sur le WP56 : BlazeFace
 * full-range -> Face Landmarker 478 points -> alignement 112x112 ->
 * MobileFaceNet 128 dimensions.
 *
 * Une passe ne garde en mémoire qu'une seule image à la fois : la liste des
 * URI à traiter est construite d'abord sans décoder les photos. Le nombre de
 * photos du téléphone n'influe donc pas sur la consommation mémoire.
 *
 * `limit = null` signifie « toutes les photos pas encore testées ».
 * `isCancelled` permet d'arrêter proprement entre deux photos et de conserver
 * les résultats déjà obtenus.
 */
class FaceIndexer(private val context: Context) {

    fun index(
        limit: Int,
        alreadyIndexedUris: Set<String>,
    ): Result<FaceIndexResult> = index(limit as Int?, alreadyIndexedUris)

    fun index(
        limit: Int?,
        alreadyIndexedUris: Set<String>,
        onProgress: (scanned: Int, total: Int) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
    ): Result<FaceIndexResult> {
        var detector: FaceDetector? = null
        var embedder: FaceEmbedder? = null
        val startedAt = System.currentTimeMillis()

        return try {
            detector = FaceDetector(context)
            embedder = FaceEmbedder(context)
            val activeDetector = detector
            val activeEmbedder = embedder

            val allPhotos = loadPhotoReferences(limit)
            val pending = allPhotos.filterNot { it.uri.toString() in alreadyIndexedUris }
            val alreadyIndexed = allPhotos.size - pending.size

            val embeddings = mutableListOf<FaceEmbedding>()
            val scannedUris = mutableListOf<String>()
            var withFaces = 0
            var skippedFaces = 0

            pending.forEachIndexed { index, photo ->
                if (isCancelled()) return@forEachIndexed

                val bitmap = context.contentResolver.openInputStream(photo.uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
                if (bitmap == null) return@forEachIndexed

                try {
                    val detection = activeDetector.detectGroup(bitmap)
                    val usableFaces = detection.faces.filter { it.points.size > MOUTH_LANDMARK_INDEX }
                    if (usableFaces.isNotEmpty()) withFaces++

                    usableFaces.forEachIndexed { faceIndex, face ->
                        val aligned = try {
                            FaceAligner.align(bitmap, face.points)
                        } catch (exception: IllegalArgumentException) {
                            skippedFaces++
                            return@forEachIndexed
                        }
                        try {
                            embeddings += FaceEmbedding(
                                id = UUID.randomUUID().toString(),
                                mediaUri = photo.uri.toString(),
                                faceIndex = faceIndex,
                                vector = activeEmbedder.embed(aligned).copyOf(),
                                box = FaceRect(face.x, face.y, face.width, face.height),
                            )
                        } finally {
                            aligned.recycle()
                        }
                    }
                    scannedUris += photo.uri.toString()
                } finally {
                    bitmap.recycle()
                }
                onProgress(index + 1, pending.size)
            }

            Result.success(
                FaceIndexResult(
                    photosScanned = scannedUris.size,
                    photosAlreadyIndexed = alreadyIndexed,
                    photosWithFaces = withFaces,
                    facesAdded = embeddings.size,
                    facesSkipped = skippedFaces,
                    durationMs = System.currentTimeMillis() - startedAt,
                    embeddings = embeddings.toList(),
                    scannedUris = scannedUris.toList(),
                ),
            )
        } catch (exception: Throwable) {
            Result.failure(exception)
        } finally {
            detector?.close()
            embedder?.close()
        }
    }

    /** Lit seulement les références MediaStore, sans charger les images. */
    private fun loadPhotoReferences(limit: Int?): List<PhotoReference> {
        val resolver = context.contentResolver
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
        )
        val cursor = resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        ) ?: return emptyList()

        return cursor.use { c ->
            val references = mutableListOf<PhotoReference>()
            val idColumn = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val max = limit ?: Int.MAX_VALUE
            while (c.moveToNext() && references.size < max) {
                val id = c.getLong(idColumn)
                val name = c.getString(nameColumn)
                val uri = Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id.toString(),
                )
                references += PhotoReference(uri, name)
            }
            references
        }
    }

    private data class PhotoReference(
        val uri: Uri,
        val displayName: String,
    )

    private companion object {
        const val MOUTH_LANDMARK_INDEX = 291
    }
}

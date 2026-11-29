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
package com.mosaik.gallery.feature.faces

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.ai.FaceAligner
import com.mosaik.gallery.data.ai.FaceBoxDetector
import com.mosaik.gallery.data.ai.FaceDetectionResult
import com.mosaik.gallery.data.ai.FaceDetector
import com.mosaik.gallery.data.ai.FaceEmbedder
import com.mosaik.gallery.data.ai.ImageFaceSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

data class EmbeddingFaceResult(
    val imageName: String,
    val hasFace: Boolean,
    val selfSimilarity: Float,
    val inferenceMs: Long,
    val embedding: FloatArray,
)

data class EmbeddingTestResult(
    val modelLoadMs: Long,
    val faces: List<EmbeddingFaceResult>,
    val crossSimilarity: Float?,
)

data class GroupFaceResult(
    val imageName: String,
    val boxCount: Int,
    val scores: List<Float>,
    val detectionMs: Long,
)

/** Un visage aligné 112x112 et son embedding, pour vérification visuelle. */
data class FaceEmbeddingSample(
    val label: String,
    val imageName: String,
    val aligned: Bitmap,
    val embedding: FloatArray,
    val inferenceMs: Long,
)

data class EmbeddingGroup(
    val imageName: String,
    val detectedFaces: Int,
    val alignedFaces: Int,
    val sampleStart: Int,
    val sampleCount: Int,
)

data class EmbeddingMatrixResult(
    val modelLoadMs: Long,
    val groups: List<EmbeddingGroup>,
    val samples: List<FaceEmbeddingSample>,
    /** similarités[visage A][visage B] */
    val similarities: List<List<Float>>,
)

data class FacePrototypeUiState(
    val status: String = "Prêt à analyser des photos locales.",
    val isRunning: Boolean = false,
    val result: FaceDetectionResult? = null,
    val sample: List<ImageFaceSummary> = emptyList(),
    val embedding: EmbeddingTestResult? = null,
    val groupFaces: List<GroupFaceResult>? = null,
    val matrix: EmbeddingMatrixResult? = null,
)

/** Prototype de validation de la détection et de l'embedding sur de vraies photos. */
class FacePrototypeViewModel(
    private val application: Application,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FacePrototypeUiState())
    val uiState: StateFlow<FacePrototypeUiState> = _uiState.asStateFlow()

    fun runDetection() {
        if (_uiState.value.isRunning) return
        _uiState.value = FacePrototypeUiState(status = "Analyse en cours…", isRunning = true)

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                var detector: FaceDetector? = null
                try {
                    val loadStartedAt = System.currentTimeMillis()
                    detector = FaceDetector(application)
                    val modelLoadMs = System.currentTimeMillis() - loadStartedAt

                    val loaded = loadRecentImages(1).firstOrNull()
                    if (loaded == null) {
                        Result.failure<FaceDetectionResult>(
                            IllegalStateException("Aucune image disponible dans MediaStore"),
                        )
                    } else {
                        try {
                            val detection = detector.detect(loaded.bitmap)
                            Result.success(
                                detection.copy(
                                    modelLoadMs = modelLoadMs,
                                    imageName = loaded.displayName,
                                ),
                            )
                        } finally {
                            loaded.bitmap.recycle()
                        }
                    }
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    detector?.close()
                }
            }

            _uiState.value = outcome.fold(
                onSuccess = { FacePrototypeUiState(status = "Terminé", result = it) },
                onFailure = { FacePrototypeUiState(status = "Erreur : ${it.message}") },
            )
        }
    }

    /** Balayage de plusieurs photos pour trouver un cas réellement détecté. */
    fun runDetectionOnSample(count: Int = 20) {
        if (_uiState.value.isRunning) return
        _uiState.value = FacePrototypeUiState(
            status = "Analyse de $count photos récentes en cours…",
            isRunning = true,
        )

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                var detector: FaceDetector? = null
                try {
                    detector = FaceDetector(application)
                    val summaries = mutableListOf<ImageFaceSummary>()
                    for (loaded in loadRecentImages(count)) {
                        try {
                            val detection = detector.detectGroup(loaded.bitmap)
                            summaries += ImageFaceSummary(
                                imageName = loaded.displayName,
                                faceCount = detection.faces.size,
                                detectionMs = detection.detectionMs,
                                uri = loaded.uri,
                                boxCount = detection.boxCount,
                            )
                        } finally {
                            loaded.bitmap.recycle()
                        }
                    }
                    Result.success(summaries.toList())
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    detector?.close()
                }
            }

            _uiState.value = outcome.fold(
                onSuccess = { FacePrototypeUiState(status = "Terminé", sample = it) },
                onFailure = { FacePrototypeUiState(status = "Erreur : ${it.message}") },
            )
        }
    }

    /**
     * Validation de l'embedding : stabilité sur la même image, puis similarité
     * entre les deux visages détectés. L'interprétation « même personne ou non »
     * doit être confirmée visuellement par l'utilisateur.
     */
    fun runEmbeddingTest(
        imageNames: List<String> = listOf(
            "IMG_20261122_144639_209.jpg",
            "IMG_20261122_144637_235.jpg",
        ),
    ) {
        if (_uiState.value.isRunning) return
        _uiState.value = FacePrototypeUiState(
            status = "Embedding local en cours…",
            isRunning = true,
        )

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                var detector: FaceDetector? = null
                var embedder: FaceEmbedder? = null
                try {
                    val loadStartedAt = System.currentTimeMillis()
                    detector = FaceDetector(application)
                    embedder = FaceEmbedder(application)
                    val modelLoadMs = System.currentTimeMillis() - loadStartedAt

                    val faces = mutableListOf<EmbeddingFaceResult>()
                    for (name in imageNames) {
                        val loaded = loadImageByName(name, sampleSize = 1)
                        if (loaded == null) {
                            faces += EmbeddingFaceResult(name, false, Float.NaN, 0L, FloatArray(0))
                            continue
                        }
                        try {
                            val face = detector.detectGroup(loaded.bitmap)
                                .faces.firstOrNull { it.points.size > MOUTH_LANDMARK_INDEX }
                            if (face == null || face.points.isEmpty()) {
                                faces += EmbeddingFaceResult(
                                    loaded.displayName, false, Float.NaN, 0L, FloatArray(0),
                                )
                                continue
                            }
                            val aligned = FaceAligner.align(loaded.bitmap, face.points)
                            try {
                                val first = embedder.embed(aligned)
                                val second = embedder.embed(aligned)
                                faces += EmbeddingFaceResult(
                                    imageName = loaded.displayName,
                                    hasFace = true,
                                    selfSimilarity = cosine(first, second),
                                    inferenceMs = embedder.lastInferenceMs,
                                    embedding = first.copyOf(),
                                )
                            } finally {
                                aligned.recycle()
                            }
                        } finally {
                            loaded.bitmap.recycle()
                        }
                    }

                    val usable = faces.filter { it.embedding.size == EMBEDDING_SIZE }
                    val cross = if (usable.size == 2) cosine(usable[0].embedding, usable[1].embedding) else null
                    Result.success(EmbeddingTestResult(modelLoadMs, faces.toList(), cross))
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    detector?.close()
                    embedder?.close()
                }
            }

            _uiState.value = outcome.fold(
                onSuccess = { FacePrototypeUiState(status = "Terminé", embedding = it) },
                onFailure = { FacePrototypeUiState(status = "Erreur : ${it.message}") },
            )
        }
    }

    /**
     * Test étendu : tous les visages alignés des deux photos, puis matrice de
     * similarité croisée. Les recadrages restent dans l'état afin que
     * l'utilisateur puisse vérifier visuellement à quels visages correspondent
     * les scores. Prototype : ils ne sont pas recyclés.
     */
    fun runEmbeddingMatrixTest(
        imageNames: List<String> = listOf(
            "IMG_20261122_144639_209.jpg",
            "IMG_20261122_144637_235.jpg",
        ),
    ) {
        if (_uiState.value.isRunning) return
        _uiState.value = FacePrototypeUiState(
            status = "Embedding 8 visages en cours…",
            isRunning = true,
        )

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                var detector: FaceDetector? = null
                var embedder: FaceEmbedder? = null
                try {
                    val loadStartedAt = System.currentTimeMillis()
                    val activeDetector = FaceDetector(application)
                    val activeEmbedder = FaceEmbedder(application)
                    detector = activeDetector
                    embedder = activeEmbedder
                    val modelLoadMs = System.currentTimeMillis() - loadStartedAt

                    val samples = mutableListOf<FaceEmbeddingSample>()
                    val groups = mutableListOf<EmbeddingGroup>()
                    imageNames.forEachIndexed { imageIndex, name ->
                        val loaded = loadImageByName(name, sampleSize = 1)
                        if (loaded == null) {
                            groups += EmbeddingGroup(name, 0, 0, samples.size, 0)
                            return@forEachIndexed
                        }
                        try {
                            val detection = activeDetector.detectGroup(loaded.bitmap)
                            val alignedFaces = detection.faces
                                .filter { it.points.size > MOUTH_LANDMARK_INDEX }
                            val start = samples.size
                            alignedFaces.forEachIndexed { faceIndex, face ->
                                val aligned = FaceAligner.align(loaded.bitmap, face.points)
                                val embedding = activeEmbedder.embed(aligned)
                                samples += FaceEmbeddingSample(
                                    label = "${('A'.code + imageIndex).toChar()}${faceIndex + 1}",
                                    imageName = loaded.displayName,
                                    aligned = aligned,
                                    embedding = embedding.copyOf(),
                                    inferenceMs = activeEmbedder.lastInferenceMs,
                                )
                            }
                            groups += EmbeddingGroup(
                                imageName = loaded.displayName,
                                detectedFaces = detection.faces.size,
                                alignedFaces = alignedFaces.size,
                                sampleStart = start,
                                sampleCount = samples.size - start,
                            )
                        } finally {
                            loaded.bitmap.recycle()
                        }
                    }

                    val similarities = if (groups.size >= 2) {
                        val first = groups[0]
                        val second = groups[1]
                        val firstSamples = samples.subList(
                            first.sampleStart,
                            first.sampleStart + first.sampleCount,
                        )
                        val secondSamples = samples.subList(
                            second.sampleStart,
                            second.sampleStart + second.sampleCount,
                        )
                        firstSamples.map { a ->
                            secondSamples.map { b -> cosine(a.embedding, b.embedding) }
                        }
                    } else {
                        emptyList()
                    }
                    // Le dump uiautomator ne voit que le haut de l'écran : on
                    // duplicate la matrice dans le logcat pour la mesure réelle.
                    similarities.forEachIndexed { rowIndex, row ->
                        val line = "A${rowIndex + 1} -> " + row.mapIndexed { colIndex, value ->
                            "B${colIndex + 1}:${String.format("%.3f", value)}"
                        }.joinToString(" ")
                        Log.d(MATRIX_LOG_TAG, line)
                    }
                    Result.success(
                        EmbeddingMatrixResult(
                            modelLoadMs = modelLoadMs,
                            groups = groups.toList(),
                            samples = samples.toList(),
                            similarities = similarities,
                        ),
                    )
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    detector?.close()
                    embedder?.close()
                }
            }

            _uiState.value = outcome.fold(
                onSuccess = { FacePrototypeUiState(status = "Terminé", matrix = it) },
                onFailure = { FacePrototypeUiState(status = "Erreur : ${it.message}") },
            )
        }
    }

    /** Test isolé du détecteur full-range sur les photos de groupe. */
    fun runGroupDetectionTest(
        imageNames: List<String> = listOf(
            "IMG_20261122_144639_209.jpg",
            "IMG_20261122_144637_235.jpg",
        ),
    ) {
        if (_uiState.value.isRunning) return
        _uiState.value = FacePrototypeUiState(
            status = "Détecteur de groupe en cours…",
            isRunning = true,
        )

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                var detector: FaceBoxDetector? = null
                try {
                    detector = FaceBoxDetector(application)
                    val results = mutableListOf<GroupFaceResult>()
                    for (name in imageNames) {
                        val loaded = loadImageByName(name, sampleSize = 1)
                        if (loaded == null) {
                            results += GroupFaceResult(name, 0, emptyList(), 0L)
                            continue
                        }
                        try {
                            val startedAt = System.currentTimeMillis()
                            val boxes = detector.detect(loaded.bitmap)
                            results += GroupFaceResult(
                                imageName = loaded.displayName,
                                boxCount = boxes.size,
                                scores = boxes.map { it.score },
                                detectionMs = System.currentTimeMillis() - startedAt,
                            )
                        } finally {
                            loaded.bitmap.recycle()
                        }
                    }
                    Result.success(results.toList())
                } catch (t: Throwable) {
                    Result.failure(t)
                } finally {
                    detector?.close()
                }
            }

            _uiState.value = outcome.fold(
                onSuccess = { FacePrototypeUiState(status = "Terminé", groupFaces = it) },
                onFailure = { FacePrototypeUiState(status = "Erreur : ${it.message}") },
            )
        }
    }

    private data class LoadedImage(val bitmap: Bitmap, val displayName: String, val uri: Uri)

    private fun loadRecentImages(count: Int): List<LoadedImage> {
        val resolver = application.contentResolver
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
            val images = mutableListOf<LoadedImage>()
            val idColumn = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (c.moveToNext() && images.size < count) {
                val id = c.getLong(idColumn)
                val name = c.getString(nameColumn)
                val uri = Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id.toString(),
                )
                val options = BitmapFactory.Options().apply { inSampleSize = 1 }
                val bitmap = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
                if (bitmap != null) images += LoadedImage(bitmap, name, uri)
            }
            images
        }
    }

    private fun loadImageByName(displayName: String, sampleSize: Int): LoadedImage? {
        val resolver = application.contentResolver
        val cursor = resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME),
            "${MediaStore.Images.Media.DISPLAY_NAME}=?",
            arrayOf(displayName),
            null,
        ) ?: return null

        return cursor.use { c ->
            if (!c.moveToFirst()) return null
            val id = c.getLong(c.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
            val name = c.getString(c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
            val uri = Uri.withAppendedPath(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                id.toString(),
            )
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            bitmap?.let { LoadedImage(it, name, uri) }
        }
    }

    private fun cosine(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || a.size != b.size) return Float.NaN
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (index in a.indices) {
            dot += a[index] * b[index]
            normA += a[index] * a[index]
            normB += b[index] * b[index]
        }
        return if (normA == 0f || normB == 0f) {
            Float.NaN
        } else {
            dot / (sqrt(normA) * sqrt(normB))
        }
    }

    private companion object {
        const val EMBEDDING_SIZE = 128
        const val MOUTH_LANDMARK_INDEX = 291
        const val MATRIX_LOG_TAG = "MosaikMatrix"
    }
}

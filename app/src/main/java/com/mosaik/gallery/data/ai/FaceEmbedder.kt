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
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.system.measureTimeMillis

/**
 * Embedding facial local avec MobileFaceNet (TFLite).
 *
 * Le modèle retenu attend DEUX images (img1, img2) et renvoie deux embeddings.
 * Pour obtenir l'embedding d'une seule image, on lui fournit la même image
 * deux fois et on lit le premier vecteur. Ce comportement reste à valider sur
 * le WP56 avant toute utilisation pour le regroupement.
 */
class FaceEmbedder(context: Context) : AutoCloseable {

    private val interpreter: Interpreter

    init {
        val descriptor = context.assets.openFd(MODEL_PATH)
        val buffer: MappedByteBuffer = FileInputStream(descriptor.fileDescriptor).use { stream ->
            stream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                descriptor.startOffset,
                descriptor.declaredLength,
            )
        }
        val options = Interpreter.Options().apply { setNumThreads(2) }
        interpreter = Interpreter(buffer, options)
    }

    /**
     * Calcule un vecteur de 128 flottants pour une image déjà alignée 112x112.
     */
    fun embed(aligned: Bitmap): FloatArray {
        require(aligned.width == INPUT_SIZE && aligned.height == INPUT_SIZE) {
            "L'image doit faire ${INPUT_SIZE}x${INPUT_SIZE} pixels"
        }

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        aligned.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        // Mise en forme NCHW : un vrai tableau 4D [1][3][112][112].
        // Un tableau 3D [1][3][12544]aurait le même nombre d'éléments mais
        // TFLite ne parvient pas à l'interpréter (erreur "BytesRequired ...
        // overflowed" observée sur le WP56). Valeurs RGB normalisées 0..1 :
        // la normalisation (moyenne/écart-type) est déjà incluse dans le modèle.
        val image = Array(1) { Array(CHANNELS) { Array(INPUT_SIZE) { FloatArray(INPUT_SIZE) } } }
        var index = 0
        for (row in 0 until INPUT_SIZE) {
            for (col in 0 until INPUT_SIZE) {
                val pixel = pixels[index++]
                image[0][0][row][col] = (pixel shr 16 and 0xFF) / 255f
                image[0][1][row][col] = (pixel shr 8 and 0xFF) / 255f
                image[0][2][row][col] = (pixel and 0xFF) / 255f
            }
        }

        val outputs = mutableMapOf<Int, Any>(0 to Array(OUTPUT_COUNT) { FloatArray(EMBEDDING_SIZE) })
        val durationMs = measureTimeMillis {
            interpreter.runForMultipleInputsOutputs(
                arrayOf<Any>(image, image),
                outputs,
            )
        }
        lastInferenceMs = durationMs

        @Suppress("UNCHECKED_CAST")
        return (outputs[0] as Array<FloatArray>)[0]
    }

    var lastInferenceMs: Long = 0
        private set

    override fun close() {
        interpreter.close()
    }

    companion object {
        private const val MODEL_PATH = "models/mobile_facenet.tflite"
        private const val INPUT_SIZE = 112
        private const val CHANNELS = 3
        private const val OUTPUT_COUNT = 2
        const val EMBEDDING_SIZE = 128
        /** Seuil validé sur le WP56 : vraies paires 0,93–0,98, fausses paires ≤ 0,54. */
        const val SIMILARITY_THRESHOLD = 0.75f
    }
}

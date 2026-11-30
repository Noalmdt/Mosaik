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
package com.mosaik.gallery.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageQualityTest {

    @Test
    fun `une image unie est declaree floue`() {
        val metrics = ImageQuality.analyze(IntArray(16 * 16) { 128 }, 16, 16)

        assertEquals(0.0, metrics.blurScore, 0.001)
        assertTrue(ImageQuality.labels(metrics).contains("Flou probable"))
        assertTrue(ImageQuality.labels(metrics).contains("Faible contraste"))
    }

    @Test
    fun `un damier net n'est pas declare flou`() {
        val pixels = IntArray(16 * 16) { index ->
            val x = index % 16
            val y = index / 16
            if ((x + y) % 2 == 0) 0 else 255
        }

        val metrics = ImageQuality.analyze(pixels, 16, 16)

        assertTrue(metrics.blurScore > ImageQuality.BLUR_THRESHOLD)
        assertFalse(ImageQuality.labels(metrics).contains("Flou probable"))
    }

    @Test
    fun `une image sombre est sous exposee`() {
        val metrics = ImageQuality.analyze(IntArray(16 * 16) { 10 }, 16, 16)

        assertEquals(10.0, metrics.meanLuminance, 0.001)
        assertEquals(1.0, metrics.darkRatio, 0.001)
        assertTrue(ImageQuality.labels(metrics).contains("Sous-exposée"))
    }

    @Test
    fun `une image claire est surexposee`() {
        val metrics = ImageQuality.analyze(IntArray(16 * 16) { 240 }, 16, 16)

        assertEquals(240.0, metrics.meanLuminance, 0.001)
        assertEquals(1.0, metrics.brightRatio, 0.001)
        assertTrue(ImageQuality.labels(metrics).contains("Surexposée"))
    }

    @Test
    fun `un sujet tres a droite donne un cadrage decentre`() {
        val pixels = IntArray(16 * 16) { index ->
            if (index % 16 >= 14) 255 else 0
        }

        val metrics = ImageQuality.analyze(pixels, 16, 16)

        assertTrue(metrics.edgeOffsetX > ImageQuality.OFF_CENTER_THRESHOLD)
        assertTrue(ImageQuality.labels(metrics).contains("Cadrage décentré"))
    }

    @Test
    fun `une miniature incomplete est refusee`() {
        try {
            ImageQuality.analyze(IntArray(4), 16, 16)
            org.junit.Assert.fail("Une miniature incomplète doit être refusée")
        } catch (exception: IllegalArgumentException) {
            assertTrue(exception.message!!.contains("pixels"))
        }
    }
}

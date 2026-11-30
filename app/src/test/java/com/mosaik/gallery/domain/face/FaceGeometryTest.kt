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
package com.mosaik.gallery.domain.face

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceGeometryTest {

    private val typical = FaceRect(0.35f, 0.20f, 0.18f, 0.25f)

    @Test
    fun `une boite de visage typique est valide`() {
        assertTrue(FaceGeometry.isValid(typical, 1000, 1000, eyeDistancePx = 80f))
    }

    @Test
    fun `une boite minuscule est rejetee`() {
        val tiny = FaceRect(0.50f, 0.50f, 0.01f, 0.01f)

        assertFalse(FaceGeometry.isValid(tiny, 1000, 1000, eyeDistancePx = 80f))
    }

    @Test
    fun `une boite tres allongee est rejetee`() {
        val strip = FaceRect(0.40f, 0.40f, 0.60f, 0.10f)

        assertFalse(FaceGeometry.isValid(strip, 1000, 1000, eyeDistancePx = 80f))
    }

    @Test
    fun `une boite qui depasse du cadre est rejetee`() {
        val outside = FaceRect(0.95f, 0.10f, 0.20f, 0.20f)

        assertFalse(FaceGeometry.isValid(outside, 1000, 1000, eyeDistancePx = 80f))
    }

    @Test
    fun `des yeux trop proches sont rejetes`() {
        assertFalse(FaceGeometry.isValid(typical, 1000, 1000, eyeDistancePx = 3f))
        assertFalse(FaceGeometry.isValid(typical, 1000, 1000, eyeDistancePx = 0f))
    }

    @Test
    fun `une boite valide sans mesure des yeux est acceptee`() {
        assertTrue(FaceGeometry.isValid(typical, 1000, 1000))
    }

    @Test
    fun `un ancien embedding sans boite affiche la photo entiere`() {
        val embedding = FaceEmbedding(
            id = "ancien",
            mediaUri = "content://media/ancien",
            faceIndex = 0,
            vector = floatArrayOf(0.1f, 0.2f),
        )

        assertEquals(FaceRect.FULL, embedding.box)
    }
}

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
import org.junit.Test

class BitmapSamplingTest {

    @Test
    fun `petite image conserve le facteur un`() {
        assertEquals(1, sampleSizeFor(64, 64, 64))
        assertEquals(1, sampleSizeFor(0, 0, 64))
    }

    @Test
    fun `facteur est une puissance de deux qui borne le plus grand cote`() {
        assertEquals(2, sampleSizeFor(128, 64, 64))
        assertEquals(2, sampleSizeFor(65, 65, 64))
        assertEquals(64, sampleSizeFor(4_000, 3_000, 64))
        assertEquals(512, sampleSizeFor(4_096, 4_096, 8))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `taille cible invalide est refusee`() {
        sampleSizeFor(100, 100, 0)
    }
}

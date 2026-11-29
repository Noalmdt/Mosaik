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
package com.mosaik.gallery.data.mediastore

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaVolumesTest {

    @Test
    fun `volume amovible est conserve tel quel`() {
        assertEquals("70c9-131f", MediaVolumes.normalize("70c9-131f"))
    }

    @Test
    fun `volume vide revient au stockage interne`() {
        assertEquals(MediaVolumes.PRIMARY, MediaVolumes.normalize(""))
        assertEquals(MediaVolumes.PRIMARY, MediaVolumes.normalize("   "))
    }

    @Test
    fun `volume absent revient au stockage interne`() {
        assertEquals(MediaVolumes.PRIMARY, MediaVolumes.normalize(null))
    }

    @Test
    fun `espaces autour du volume sont supprimes`() {
        assertEquals("70c9-131f", MediaVolumes.normalize("  70c9-131f  "))
    }
}

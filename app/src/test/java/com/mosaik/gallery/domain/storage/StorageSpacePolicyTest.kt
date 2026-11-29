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
package com.mosaik.gallery.domain.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageSpacePolicyTest {

    private val mib = 1024L * 1024L

    @Test
    fun `une copie est autorisee quand la reserve reste disponible`() {
        assertTrue(StorageSpacePolicy.hasEnough(100L * mib, 30L * mib))
    }

    @Test
    fun `la reserve n est pas consommee par la copie`() {
        assertFalse(StorageSpacePolicy.hasEnough(100L * mib, 50L * mib))
    }

    @Test
    fun `limite exacte autorisee`() {
        val allowance = 100L * mib - StorageSpacePolicy.RESERVE_BYTES
        assertTrue(StorageSpacePolicy.hasEnough(100L * mib, allowance))
        assertFalse(StorageSpacePolicy.hasEnough(100L * mib, allowance + 1L))
    }

    @Test
    fun `stockage trop petit pour la reserve refuse toute copie`() {
        assertFalse(StorageSpacePolicy.hasEnough(8L * mib, 1L))
        assertTrue(StorageSpacePolicy.hasEnough(8L * mib, 0L))
    }

    @Test
    fun `valeurs invalides refusees`() {
        assertFalse(StorageSpacePolicy.hasEnough(0L, 0L))
        assertFalse(StorageSpacePolicy.hasEnough(100L * mib, -1L))
    }

    @Test
    fun `message indique le besoin arrondi au megaoctet superieur`() {
        assertEquals(
            "Espace insuffisant dans le stockage privé de Mosaïk : environ 2 MiO nécessaires. " +
                "Libérez de la place, puis réessayez.",
            StorageSpacePolicy.message(mib + 1L),
        )
    }
}

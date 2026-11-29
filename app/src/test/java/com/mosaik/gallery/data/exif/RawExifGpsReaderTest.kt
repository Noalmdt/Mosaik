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
package com.mosaik.gallery.data.exif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RawExifGpsReaderTest {

    @Test
    fun `les coordonnees GPS sont lues directement dans le JPEG`() {
        val bytes = javaClass.getResourceAsStream("/exif_gps_test.jpg")!!.use { it.readBytes() }
        val position = RawExifGpsReader.read(bytes)!!
        assertEquals(48.85666666666667, position.latitude, 0.000001)
        assertEquals(2.3583333333333334, position.longitude, 0.000001)
    }

    @Test
    fun `un fichier sans segment EXIF ne donne aucune position`() {
        assertNull(RawExifGpsReader.read(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())))
    }
}

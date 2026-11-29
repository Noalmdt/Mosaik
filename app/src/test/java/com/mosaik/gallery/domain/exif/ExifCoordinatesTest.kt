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
package com.mosaik.gallery.domain.exif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExifCoordinatesTest {

    @Test
    fun `les fractions sexagesimales sont converties`() {
        assertEquals(
            48.85666666666667,
            ExifCoordinates.parse("48/1,51/1,24/1", "N")!!,
            0.000001,
        )
        assertEquals(
            2.3583333333333334,
            ExifCoordinates.parse("2/1,21/1,30/1", "E")!!,
            0.000001,
        )
    }

    @Test
    fun `les references sud et ouest sont negatives`() {
        assertEquals(-48.5, ExifCoordinates.parse("48/1,30/1,0/1", "S")!!, 0.000001)
        assertEquals(-2.25, ExifCoordinates.parse("2/1,15/1,0/1", "W")!!, 0.000001)
    }

    @Test
    fun `une coordonnee decimalle est acceptee`() {
        assertEquals(48.856667, ExifCoordinates.parse("48.856667", "N")!!, 0.000001)
    }

    @Test
    fun `une valeur invalide est refusee`() {
        assertNull(ExifCoordinates.parse(null, "N"))
        assertNull(ExifCoordinates.parse("48/1,51/1,24/1", null))
        assertNull(ExifCoordinates.parse("48/1", "N"))
        assertNull(ExifCoordinates.parse("48/1,61/1,0/1", "N"))
        assertNull(ExifCoordinates.parse("48/1,0/1,0/1", "X"))
    }
}

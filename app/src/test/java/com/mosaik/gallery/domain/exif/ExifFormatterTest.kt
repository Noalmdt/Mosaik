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
import org.junit.Assert.assertFalse
import org.junit.Test

class ExifFormatterTest {

    @Test
    fun `les coordonnees sont affichees en francais`() {
        assertEquals(
            "48,856444° ; 2,352222°",
            ExifFormatter.coordinates(48.856444, 2.352222),
        )
    }

    @Test
    fun `les champs utiles sont presentes`() {
        val fields = ExifFormatter.fields(
            ExifDetails(
                make = "Google",
                model = "Pixel",
                dateTime = "2026:11:26 12:34:56",
                orientation = 6,
                fNumber = "2.2",
                iso = "100",
                focalLength = "4.25",
            ),
        )
        assertEquals("Google Pixel", fields.first { it.label == "Appareil" }.value)
        assertEquals("90°", fields.first { it.label == "Orientation" }.value)
        assertEquals("f/2.2", fields.first { it.label == "Ouverture" }.value)
        assertEquals("4.25 mm", fields.first { it.label == "Focale" }.value)
    }

    @Test
    fun `une date exif vide n est pas affichee`() {
        val fields = ExifFormatter.fields(
            ExifDetails(dateTime = "0000:00:00 00:00:00", model = "Appareil"),
        )
        assertFalse(fields.any { it.label == "Date EXIF" })
    }
}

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
package com.mosaik.gallery.domain.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class GallerySearchTest {

    private val zone = ZoneId.of("Europe/Paris")

    @Test
    fun `une recherche vide est inactive`() {
        val spec = GallerySearch.parse("   ", zone)
        assertFalse(spec.isActive)
        assertEquals("", spec.namePattern)
        assertEquals("", spec.folderPattern)
    }

    @Test
    fun `un texte simple cherche le nom du fichier`() {
        val spec = GallerySearch.parse("IMG-2026", zone)
        assertEquals("IMG-2026", spec.namePattern)
        assertEquals("", spec.folderPattern)
        assertEquals(null, spec.startEpochSeconds)
    }

    @Test
    fun `un chemin cherche le dossier`() {
        val spec = GallerySearch.parse("DCIM/Camera", zone)
        assertEquals("", spec.namePattern)
        assertEquals("DCIM/Camera", spec.folderPattern)
    }

    @Test
    fun `une date francaise donne une plage d une journee`() {
        val spec = GallerySearch.parse("25/11/2026", zone)
        assertEquals(Instant.parse("2026-11-24T23:00:00Z").epochSecond, spec.startEpochSeconds)
        assertEquals(86_399L, spec.endEpochSeconds!! - spec.startEpochSeconds!!)
        assertEquals("", spec.folderPattern)
    }

    @Test
    fun `une date ISO est reconnue`() {
        val spec = GallerySearch.parse("2026-11-25", zone)
        assertEquals(Instant.parse("2026-11-24T23:00:00Z").epochSecond, spec.startEpochSeconds)
    }

    @Test
    fun `une date invalide n est pas une plage`() {
        val spec = GallerySearch.parse("31/02/2026", zone)
        assertEquals(null, spec.startEpochSeconds)
        assertEquals("31/02/2026", spec.folderPattern)
    }

    @Test
    fun `les jokers LIKE sont neutralises`() {
        val spec = GallerySearch.parse("IMG%_2026", zone)
        assertEquals("IMG 2026", spec.namePattern)
        assertFalse(spec.namePattern.contains('%'))
        assertFalse(spec.namePattern.contains('_'))
    }

    @Test
    fun `les espaces repetés sont reduits`() {
        val spec = GallerySearch.parse("  IMG   2026  ", zone)
        assertEquals("IMG 2026", spec.namePattern)
        assertTrue(spec.isActive)
    }
}

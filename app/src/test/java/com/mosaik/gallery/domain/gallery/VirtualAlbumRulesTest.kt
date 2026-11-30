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

class VirtualAlbumRulesTest {

    private fun facts(
        isVideo: Boolean = false,
        mimeType: String = "image/jpeg",
        relativePath: String = "DCIM/Camera",
        dateAddedSeconds: Long = 1_000L,
        isLocalFavorite: Boolean = false,
    ) = VirtualMediaFacts(
        isVideo = isVideo,
        mimeType = mimeType,
        relativePath = relativePath,
        dateAddedSeconds = dateAddedSeconds,
        isLocalFavorite = isLocalFavorite,
    )

    @Test
    fun `video reconnue par le booléen ou le MIME`() {
        assertTrue(matchesVirtualAlbum(VirtualAlbumKind.VIDEOS, facts(isVideo = true), 10_000L))
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.VIDEOS,
                facts(mimeType = "video/mp4"),
                10_000L,
            ),
        )
        assertFalse(matchesVirtualAlbum(VirtualAlbumKind.VIDEOS, facts(), 10_000L))
        assertFalse(matchesVirtualAlbum(VirtualAlbumKind.IMAGES, facts(isVideo = true), 10_000L))
    }

    @Test
    fun `captures et telechargements ignorent la casse et les accents`() {
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.CAPTURES,
                facts(relativePath = "DCIM/Camera"),
                10_000L,
            ),
        )
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.CAPTURES,
                facts(relativePath = "Pictures/capture-ecran"),
                10_000L,
            ),
        )
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.DOWNLOADS,
                facts(relativePath = "Téléchargements"),
                10_000L,
            ),
        )
        assertFalse(
            matchesVirtualAlbum(
                VirtualAlbumKind.DOWNLOADS,
                facts(relativePath = "DCIM/Camera"),
                10_000L,
            ),
        )
    }

    @Test
    fun `recents utilisent une fenetre de sept jours`() {
        val now = 100 * SECONDS_PER_DAY
        assertEquals(now - 7 * SECONDS_PER_DAY, recentSinceSeconds(now))
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.RECENTS,
                facts(dateAddedSeconds = recentSinceSeconds(now)),
                now,
            ),
        )
        assertFalse(
            matchesVirtualAlbum(
                VirtualAlbumKind.RECENTS,
                facts(dateAddedSeconds = recentSinceSeconds(now) - 1),
                now,
            ),
        )
    }

    @Test
    fun `favoris sont ceux de Mosaik uniquement`() {
        assertTrue(
            matchesVirtualAlbum(
                VirtualAlbumKind.FAVORITES,
                facts(isLocalFavorite = true),
                10_000L,
            ),
        )
        assertFalse(matchesVirtualAlbum(VirtualAlbumKind.FAVORITES, facts(), 10_000L))
    }

    @Test
    fun `libelle retrouve la categorie depuis la navigation`() {
        assertEquals("Vidéos", categoryLabel("VIDEOS"))
        assertEquals("Favoris", categoryLabel("FAVORITES"))
        assertEquals(null, categoryLabel("DCIM/Camera"))
        assertEquals(null, categoryLabel(null))
    }
}

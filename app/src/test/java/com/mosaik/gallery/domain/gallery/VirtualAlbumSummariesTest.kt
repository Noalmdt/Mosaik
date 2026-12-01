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
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualAlbumSummariesTest {

    private data class Sample(
        val id: Long,
        val isVideo: Boolean = false,
        val mimeType: String = "image/jpeg",
        val path: String = "DCIM/Camera",
        val date: Long = 1_000L,
        val favorite: Boolean = false,
    )

    private fun summarize(items: List<Sample>) = virtualAlbumSummaries(
        items = items,
        nowSeconds = 10 * SECONDS_PER_DAY,
        factsOf = {
            VirtualMediaFacts(
                isVideo = it.isVideo,
                mimeType = it.mimeType,
                relativePath = it.path,
                dateAddedSeconds = it.date,
                isLocalFavorite = it.favorite,
            )
        },
        tieBreakerOf = { it.id },
    )

    @Test
    fun `index vide ne produit aucune categorie`() {
        assertTrue(summarize(emptyList()).isEmpty())
    }

    @Test
    fun `chaque categorie a son compteur et sa couverture la plus recente`() {
        val summaries = summarize(
            listOf(
                Sample(1, date = 100L, path = "Download"),
                Sample(2, isVideo = true, mimeType = "video/mp4", date = 200L),
                Sample(3, date = 300L, favorite = true),
                Sample(4, date = 400L, path = "DCIM/Camera"),
            ),
        )
        val byKind = summaries.associateBy { it.kind }

        assertEquals(setOf(
            VirtualAlbumKind.VIDEOS,
            VirtualAlbumKind.IMAGES,
            VirtualAlbumKind.CAPTURES,
            VirtualAlbumKind.DOWNLOADS,
            VirtualAlbumKind.FAVORITES,
        ), byKind.keys)
        assertEquals(1, byKind.getValue(VirtualAlbumKind.VIDEOS).mediaCount)
        assertEquals(2L, byKind.getValue(VirtualAlbumKind.VIDEOS).cover.id)
        assertEquals(3, byKind.getValue(VirtualAlbumKind.IMAGES).mediaCount)
        assertEquals(400L, byKind.getValue(VirtualAlbumKind.CAPTURES).newestSeconds)
        assertEquals(4L, byKind.getValue(VirtualAlbumKind.CAPTURES).cover.id)
        assertEquals("Download", byKind.getValue(VirtualAlbumKind.DOWNLOADS).cover.path)
        assertTrue(byKind.getValue(VirtualAlbumKind.FAVORITES).cover.favorite)
    }

    @Test
    fun `egalite de date departagee par identifiant comme l ancien calcul`() {
        val summaries = summarize(
            listOf(
                Sample(12, date = 500L, isVideo = true),
                Sample(7, date = 500L, isVideo = true),
            ),
        )
        val videos = summaries.first { it.kind == VirtualAlbumKind.VIDEOS }
        assertEquals(2, videos.mediaCount)
        assertEquals(12L, videos.cover.id)
        assertEquals(500L, videos.newestSeconds)
    }

    @Test
    fun `categories vides sont omises et recents suivent la fenetre`() {
        val old = Sample(1, path = "Pictures", date = SECONDS_PER_DAY)
        val recent = Sample(2, path = "Pictures", date = 9 * SECONDS_PER_DAY)
        val summaries = summarize(listOf(old, recent))
        val byKind = summaries.associateBy { it.kind }

        assertEquals(1, byKind.getValue(VirtualAlbumKind.RECENTS).mediaCount)
        assertEquals(2L, byKind.getValue(VirtualAlbumKind.RECENTS).cover.id)
        assertTrue(VirtualAlbumKind.FAVORITES !in byKind)
        assertTrue(VirtualAlbumKind.DOWNLOADS !in byKind)
    }
}

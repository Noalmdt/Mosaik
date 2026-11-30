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
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoTagsTest {

    @Test
    fun `une capture est marquee photo et capture`() {
        val tags = AutoTags.forMedia(
            TagInput(relativePath = "DCIM/Camera/", isVideo = false, isFavorite = false),
        )

        assertTrue(tags.contains("Photo"))
        assertTrue(tags.contains("Capture"))
    }

    @Test
    fun `une video favorite est marquee video et favori`() {
        val tags = AutoTags.forMedia(
            TagInput(relativePath = "Download/", isVideo = true, isFavorite = true),
        )

        assertTrue(tags.contains("Vidéo"))
        assertTrue(tags.contains("Favori"))
        assertTrue(tags.contains("Téléchargement"))
    }

    @Test
    fun `les avertissements et doublons deviennent des tags`() {
        val tags = AutoTags.forMedia(
            TagInput(
                relativePath = "DCIM/",
                isVideo = false,
                isFavorite = false,
                qualityLabels = listOf("Flou probable"),
                isExactDuplicate = true,
            ),
        )

        assertTrue(tags.contains("Flou probable"))
        assertTrue(tags.contains("Doublon exact"))
    }

    @Test
    fun `les frequences sont triees par ordre decroissant`() {
        val counts = AutoTags.counts(
            listOf(
                listOf("Photo", "Capture"),
                listOf("Photo"),
                listOf("Vidéo"),
            ),
        )

        assertEquals("Photo", counts.first().first)
        assertEquals(2, counts.first().second)
    }
}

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
package com.mosaik.gallery.feature.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Messages d'erreur du lecteur : logique pure, vérifiable sans appareil. */
class VideoPlayerErrorTest {

    @Test
    fun `permission refusee donne une action claire`() {
        assertEquals(
            "Accès au fichier refusé : vérifiez les permissions de lecture.",
            describePlaybackError(2006, "ERROR_CODE_IO_NO_PERMISSION"),
        )
    }

    @Test
    fun `format non decode est distingue du fichier absent`() {
        assertTrue(
            describePlaybackError(3003, "ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED")
                .contains("Format vidéo non pris en charge"),
        )
        assertTrue(
            describePlaybackError(4005, "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED")
                .contains("Format vidéo non pris en charge"),
        )
        assertTrue(
            describePlaybackError(2005, "ERROR_CODE_IO_FILE_NOT_FOUND")
                .contains("introuvable"),
        )
    }

    @Test
    fun `code inconnu conserve le nom Media3`() {
        assertEquals(
            "Lecture impossible : ERROR_CODE_UNSPECIFIED",
            describePlaybackError(1000, "ERROR_CODE_UNSPECIFIED"),
        )
    }
}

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
package com.mosaik.gallery.data.trash

import org.junit.Assert.assertEquals
import org.junit.Test

class TrashPathsTest {

    @Test
    fun `chemin d origine est conserve pour la restauration`() {
        assertEquals(
            "DCIM/Camera",
            TrashPaths.restoreFolder("  DCIM/Camera/  ", false),
        )
    }

    @Test
    fun `dossier photo par defaut`() {
        assertEquals(
            TrashPaths.DEFAULT_PHOTO_FOLDER,
            TrashPaths.restoreFolder("   ", false),
        )
    }

    @Test
    fun `dossier video par defaut`() {
        assertEquals(
            TrashPaths.DEFAULT_VIDEO_FOLDER,
            TrashPaths.restoreFolder("", true),
        )
    }

    @Test
    fun `nom restaure conserve le nom d origine et l horodatage`() {
        assertEquals(
            "mosaik_1234_IMG_0001.jpg",
            TrashPaths.restoreName("IMG_0001.jpg", 1234L),
        )
    }

    @Test
    fun `nom vide utilise un nom generique`() {
        assertEquals(
            "mosaik_1234_media",
            TrashPaths.restoreName("   ", 1234L),
        )
    }
}

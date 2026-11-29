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
import org.junit.Test

class AlbumLabelsTest {

    @Test
    fun `un dossier est affiche tel quel`() {
        assertEquals("DCIM/Camera", AlbumLabels.folder("DCIM/Camera"))
    }

    @Test
    fun `un dossier vide est affiche comme racine`() {
        assertEquals("Racine", AlbumLabels.folder(""))
    }

    @Test
    fun `le stockage interne est nomme en francais`() {
        assertEquals("Stockage interne", AlbumLabels.volume("external_primary"))
    }

    @Test
    fun `un volume de carte est affiche en majuscules`() {
        assertEquals("70C9-131F", AlbumLabels.volume("70c9-131f"))
    }
}

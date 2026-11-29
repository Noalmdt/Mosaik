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
package com.mosaik.gallery.domain.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditMathTest {

    @Test
    fun clamp_borne_les_valeurs() {
        assertEquals(0.5f, EditMath.clamp(2f, 0f, 0.5f))
        assertEquals(0f, EditMath.clamp(-2f, 0f, 0.5f))
        assertEquals(0.25f, EditMath.clamp(0.25f, 0f, 0.5f))
    }

    @Test
    fun normalize_garde_un_recadrage_utilisable() {
        val normalized = EditMath.normalize(
            EditParams(cropLeft = 0.9f, cropRight = 0.91f, rotation = 450),
        )
        assertEquals(90, normalized.rotation)
        assertTrue(normalized.cropRight - normalized.cropLeft >= 0.05f)
        assertTrue(normalized.cropRight <= 1f)
    }

    @Test
    fun matrice_par_defaut_est_identite() {
        val matrix = EditMath.colorMatrix(EditParams.DEFAULT)
        assertEquals(20, matrix.size)
        assertEquals(1f, matrix[0], 0.0001f)
        assertEquals(1f, matrix[6], 0.0001f)
        assertEquals(1f, matrix[12], 0.0001f)
        assertEquals(1f, matrix[18], 0.0001f)
        assertEquals(0f, matrix[4], 0.0001f)
    }

    @Test
    fun filtre_noir_et_blanc_ignore_la_saturation() {
        val matrix = EditMath.colorMatrix(
            EditParams(filter = EditorFilter.NOIR_BLANC, saturation = 2f),
        )
        assertEquals(0.2126f, matrix[0], 0.0001f)
        assertEquals(0.7152f, matrix[1], 0.0001f)
        assertEquals(0.0722f, matrix[2], 0.0001f)
        assertEquals(matrix[0], matrix[5], 0.0001f)
        assertEquals(matrix[0], matrix[10], 0.0001f)
    }

    @Test
    fun codec_fait_un_aller_retour_fidele() {
        val original = EditParams(
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropRight = 0.8f,
            cropBottom = 0.9f,
            rotation = 90,
            flipHorizontal = true,
            brightness = 0.1f,
            contrast = 1.2f,
            saturation = 1.3f,
            exposure = -0.2f,
            filter = EditorFilter.CHAUD,
        )
        val decoded = EditParamsCodec.deserialize(EditParamsCodec.serialize(original))
        assertNotNull(decoded)
        assertEquals(original.copy(), decoded!!.copy())
    }

    @Test
    fun codec_refuse_un_format_inconnu() {
        assertEquals(null, EditParamsCodec.deserialize("v2\ncrop=0,0,1,1"))
    }

    @Test
    fun historique_annule_et_retablit() {
        val first = EditParams.DEFAULT
        val second = first.copy(brightness = 0.2f)
        val history = EditHistory().push(second)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        val undone = history.undo()
        assertEquals(first, undone.present)
        assertTrue(undone.canRedo)
        val redone = undone.redo()
        assertEquals(second, redone.present)
    }

    @Test
    fun push_from_conserve_l_etat_avant_un_curseur() {
        val base = EditParams.DEFAULT
        val moved = base.copy(contrast = 1.4f)
        val history = EditHistory(present = moved).pushFrom(base)
        assertEquals(moved, history.present)
        assertEquals(base, history.past.last())
        assertFalse(history.canRedo)
    }
}

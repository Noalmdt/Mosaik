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
package com.mosaik.gallery.data.editor

import android.content.Context
import com.mosaik.gallery.domain.editor.EditMath
import com.mosaik.gallery.domain.editor.EditParams
import com.mosaik.gallery.domain.editor.EditParamsCodec
import java.io.File

/**
 * Paramètres d'édition conservés dans le stockage privé de Mosaïk.
 * Aucune copie de l'image n'est écrite ici : l'original reste intact.
 */
class EditStore(context: Context) {

    private val directory = File(context.filesDir, "editor")

    fun load(mediaId: Long): EditParams {
        require(mediaId > 0) { "Identifiant de média invalide" }
        val file = fileFor(mediaId)
        if (!file.exists()) return EditParams.DEFAULT
        val text = runCatching { file.readText() }.getOrNull()
        return EditParamsCodec.deserialize(text) ?: EditParams.DEFAULT
    }

    fun save(mediaId: Long, params: EditParams) {
        require(mediaId > 0) { "Identifiant de média invalide" }
        if (!directory.exists() && !directory.mkdirs()) {
            error("Impossible de créer le dossier d'édition privé")
        }
        val file = fileFor(mediaId)
        file.writeText(EditParamsCodec.serialize(EditMath.normalize(params)))
    }

    fun delete(mediaId: Long) {
        if (mediaId <= 0) return
        fileFor(mediaId).delete()
    }

    private fun fileFor(mediaId: Long): File = File(directory, "$mediaId.txt")
}

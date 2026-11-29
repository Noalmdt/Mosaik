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

/**
 * Paramètres d'édition non destructifs. L'image d'origine n'est jamais modifiée :
 * seuls ces paramètres sont conservés, puis appliqués à l'affichage ou à l'export.
 *
 * Toutes les valeurs sont bornées par [EditMath] avant utilisation.
 */
data class EditParams(
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val rotation: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val exposure: Float = 0f,
    val filter: EditorFilter = EditorFilter.NONE,
) {
    companion object {
        val DEFAULT = EditParams()
    }
}

enum class EditorFilter(val label: String) {
    NONE("Aucun"),
    CLAIR("Clair"),
    CHAUD("Chaud"),
    NOIR_BLANC("Noir et blanc"),
    ;
}

data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/** Sérialisation courte, sans dépendance Android, pour le stockage privé. */
object EditParamsCodec {

    fun serialize(params: EditParams): String = buildString {
        append("v1\n")
        append("crop=").append(params.cropLeft).append(',').append(params.cropTop)
            .append(',').append(params.cropRight).append(',').append(params.cropBottom).append('\n')
        append("rotation=").append(params.rotation).append('\n')
        append("flipH=").append(params.flipHorizontal).append('\n')
        append("flipV=").append(params.flipVertical).append('\n')
        append("brightness=").append(params.brightness).append('\n')
        append("contrast=").append(params.contrast).append('\n')
        append("saturation=").append(params.saturation).append('\n')
        append("exposure=").append(params.exposure).append('\n')
        append("filter=").append(params.filter.name).append('\n')
    }

    fun deserialize(text: String?): EditParams? {
        if (text.isNullOrBlank()) return null
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.firstOrNull() != "v1") return null
        val values = lines.associate { line ->
            val index = line.indexOf('=')
            if (index < 0) "" to "" else line.substring(0, index) to line.substring(index + 1)
        }
        val crop = values["crop"]?.split(',')?.mapNotNull { it.toFloatOrNull() }
        if (crop == null || crop.size != 4) return null
        return EditParams(
            cropLeft = crop[0],
            cropTop = crop[1],
            cropRight = crop[2],
            cropBottom = crop[3],
            rotation = values["rotation"]?.toIntOrNull() ?: 0,
            flipHorizontal = values["flipH"]?.toBooleanStrictOrNull() ?: false,
            flipVertical = values["flipV"]?.toBooleanStrictOrNull() ?: false,
            brightness = values["brightness"]?.toFloatOrNull() ?: 0f,
            contrast = values["contrast"]?.toFloatOrNull() ?: 1f,
            saturation = values["saturation"]?.toFloatOrNull() ?: 1f,
            exposure = values["exposure"]?.toFloatOrNull() ?: 0f,
            filter = values["filter"]?.let { runCatching { EditorFilter.valueOf(it) }.getOrNull() }
                ?: EditorFilter.NONE,
        ).let(EditMath::normalize)
    }
}

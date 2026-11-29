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

/** Règles pures de reconstruction d'un chemin MediaStore lors d'une restauration. */
internal object TrashPaths {

    const val DEFAULT_PHOTO_FOLDER = "Pictures/Mosaik"
    const val DEFAULT_VIDEO_FOLDER = "Movies/Mosaik"

    fun restoreFolder(originalRelativePath: String, isVideo: Boolean): String {
        val original = originalRelativePath.trim().trim('/')
        if (original.isNotBlank()) return original
        return if (isVideo) DEFAULT_VIDEO_FOLDER else DEFAULT_PHOTO_FOLDER
    }

    fun restoreName(displayName: String, nowMillis: Long): String {
        val base = displayName.ifBlank { "media" }
        return "mosaik_${nowMillis}_$base"
    }
}

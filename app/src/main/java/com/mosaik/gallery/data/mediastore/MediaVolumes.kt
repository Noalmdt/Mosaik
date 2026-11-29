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
package com.mosaik.gallery.data.mediastore

import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/**
 * Choix du volume MediaStore lors d'une restauration.
 *
 * Le stockage interne est le repli historique. Sur Android 10+, un média
 * originaire d'une carte microSD doit être réécrit sur ce même volume : on
 * utilise alors la collection MediaStore propre au volume, pas
 * `EXTERNAL_CONTENT_URI`. Aucune donnée n'est envoyée hors de l'appareil.
 */
object MediaVolumes {

    /** Valeur de `MediaStore.VOLUME_EXTERNAL_PRIMARY`, disponible sur tous les SDK. */
    const val PRIMARY = "external_primary"

    /** Un volume vide ou inconnu revient au stockage interne principal. */
    fun normalize(volumeName: String?): String =
        if (volumeName.isNullOrBlank()) PRIMARY else volumeName.trim()

    /**
     * Collections à essayer, dans l'ordre : volume d'origine puis stockage interne
     * si le support amovible est absent ou indisponible. Le repli évite de perdre
     * le média si la carte a été retirée entre le déplacement et la restauration.
     */
    fun restoreCollections(isVideo: Boolean, volumeName: String?): List<Uri> {
        val primary = if (isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return listOf(primary)

        val original = normalize(volumeName)
        if (original == PRIMARY) return listOf(primary)

        val source = if (isVideo) {
            MediaStore.Video.Media.getContentUri(original)
        } else {
            MediaStore.Images.Media.getContentUri(original)
        }
        return listOf(source, primary)
    }
}

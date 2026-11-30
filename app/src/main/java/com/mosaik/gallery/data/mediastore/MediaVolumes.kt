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

    private const val IMAGES_PRIMARY_URI = "content://media/external/images/media"
    private const val VIDEO_PRIMARY_URI = "content://media/external/video/media"
    private const val IMAGES_SUFFIX = "/images/media"
    private const val VIDEO_SUFFIX = "/video/media"

    /** Un volume vide ou inconnu revient au stockage interne principal. */
    fun normalize(volumeName: String?): String =
        if (volumeName.isNullOrBlank()) PRIMARY else volumeName.trim()

    /**
     * Collections à essayer, dans l'ordre : volume d'origine puis stockage interne
     * si le support amovible est absent ou indisponible. Le repli évite de perdre
     * le média si la carte a été retirée entre le déplacement et la restauration.
     */
    fun restoreCollections(isVideo: Boolean, volumeName: String?): List<Uri> =
        collectionUris(isVideo, volumeName, Build.VERSION.SDK_INT).map { Uri.parse(it) }

    /**
     * Classement pur des collections, isolé de `MediaStore` pour être testable en JVM.
     * Les chaînes produites sont celles de `MediaStore.*.Media.getContentUri`.
     */
    fun collectionUris(isVideo: Boolean, volumeName: String?, sdkInt: Int): List<String> {
        val primary = if (isVideo) VIDEO_PRIMARY_URI else IMAGES_PRIMARY_URI
        if (sdkInt < Build.VERSION_CODES.Q) return listOf(primary)

        val original = normalize(volumeName)
        if (original == PRIMARY) return listOf(primary)

        val suffix = if (isVideo) VIDEO_SUFFIX else IMAGES_SUFFIX
        return listOf("content://media/$original$suffix", primary)
    }
}

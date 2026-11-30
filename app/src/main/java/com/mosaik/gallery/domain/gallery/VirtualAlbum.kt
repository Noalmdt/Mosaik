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

import android.net.Uri

/** Catégorie automatique calculée depuis l'index local, sans nouvelle table. */
enum class VirtualAlbumKind(val label: String) {
    VIDEOS("Vidéos"),
    IMAGES("Images"),
    CAPTURES("Captures"),
    DOWNLOADS("Téléchargements"),
    RECENTS("Récents"),
    FAVORITES("Favoris"),
    ;

    /** Clé utilisée dans la navigation ; ne jamais confondre avec une clé de dossier. */
    val navigationKey: String get() = name
}

/** Vue automatique avec couverture réelle, comme un album de dossier. */
data class VirtualAlbum(
    val kind: VirtualAlbumKind,
    val mediaCount: Int,
    val coverUri: Uri?,
    val newestSeconds: Long,
) {
    val key: String get() = "virtual:${kind.navigationKey}"
    val label: String get() = kind.label
}

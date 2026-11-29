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
package com.mosaik.gallery.data.backup

/**
 * Toutes les propositions de sauvegarde sont présentées dans une liste avec
 * une case à cocher ou à décocher. Aucune catégorie n'est imposée.
 */
enum class BackupCategory(
    val storageKey: String,
    val label: String,
    val description: String,
) {
    MEDIA(
        "media",
        "Photos et vidéos",
        "Les fichiers visibles dans la galerie.",
    ),
    FAVORITES(
        "favorites",
        "Favoris",
        "La liste des médias marqués comme favoris.",
    ),
    ALBUMS(
        "albums",
        "Albums",
        "Les albums et leur contenu.",
    ),
    PEOPLE(
        "people",
        "Personnes",
        "Les noms et les visages regroupés, chiffrés localement.",
    ),
    VAULT(
        "vault",
        "Coffre",
        "Les médias privés et leur index chiffré.",
    ),
    TRASH(
        "trash",
        "Corbeille",
        "Les médias conservés dans la corbeille de l'application.",
    ),
    SETTINGS(
        "settings",
        "Réglages",
        "Les préférences affichées dans l'application.",
    ),
    ;

    companion object {
        fun fromStorageKey(key: String): BackupCategory? =
            entries.firstOrNull { it.storageKey == key }
    }
}

/** Sélection des catégories à inclure dans une sauvegarde. */
data class BackupSelection(
    val enabled: Set<BackupCategory> = BackupCategory.entries.toSet(),
) {
    fun isEnabled(category: BackupCategory): Boolean = category in enabled

    fun with(category: BackupCategory, checked: Boolean): BackupSelection = copy(
        enabled = if (checked) enabled + category else enabled - category,
    )

    /** Sérialisation courte, sans dépendance Android, pour le manifeste. */
    fun storageValue(): String =
        BackupCategory.entries.filter { it in enabled }.joinToString(",") { it.storageKey }

    companion object {
        val ALL = BackupSelection()

        fun fromStorageValue(value: String?): BackupSelection {
            if (value.isNullOrBlank()) return BackupSelection(emptySet())
            val keys = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            return BackupSelection(keys.mapNotNull { BackupCategory.fromStorageKey(it) }.toSet())
        }
    }
}

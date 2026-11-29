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

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

/** Critères de recherche de la galerie, tous calculés localement. */
data class GallerySearchSpec(
    val namePattern: String = "",
    val folderPattern: String = "",
    val startEpochSeconds: Long? = null,
    val endEpochSeconds: Long? = null,
) {
    val isActive: Boolean
        get() = namePattern.isNotEmpty() || folderPattern.isNotEmpty() || startEpochSeconds != null
}

/**
 * Interprète la saisie de l'utilisateur : une date (JJ/MM/AAAA ou AAAA-MM-JJ),
 * un chemin de dossier (contenant « / ») ou un morceau de nom de fichier.
 * Aucune donnée n'est envoyée hors de l'appareil.
 */
internal object GallerySearch {

    private val frenchDate = DateTimeFormatter
        .ofPattern("dd/MM/uuuu", Locale.FRANCE)
        .withResolverStyle(ResolverStyle.STRICT)
    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    fun parse(query: String, zone: ZoneId = ZoneId.systemDefault()): GallerySearchSpec {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return GallerySearchSpec()

        val day = runCatching { LocalDate.parse(cleaned, frenchDate) }.getOrNull()
            ?: runCatching { LocalDate.parse(cleaned, isoDate) }.getOrNull()
        if (day != null) {
            val start = day.atStartOfDay(zone).toEpochSecond()
            val end = day.plusDays(1).atStartOfDay(zone).toEpochSecond() - 1
            return GallerySearchSpec(startEpochSeconds = start, endEpochSeconds = end)
        }

        val pattern = sanitize(cleaned)
        if (pattern.isEmpty()) return GallerySearchSpec()
        return if (cleaned.contains('/')) {
            GallerySearchSpec(folderPattern = pattern)
        } else {
            GallerySearchSpec(namePattern = pattern)
        }
    }

    /** Les caractères spéciaux LIKE ne doivent pas devenir des jokers. */
    private fun sanitize(value: String): String =
        value.replace('%', ' ').replace('_', ' ').trim().replace(Regex("\\s+"), " ")
}

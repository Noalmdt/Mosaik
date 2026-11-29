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
package com.mosaik.gallery.domain.saf

import java.util.Locale

/** Opération SAF concernée, pour un message qui dit précisément quoi réouvrir. */
internal enum class SafAccessOperation {
    EXPORT,
    BACKUP_SAVE,
    BACKUP_RESTORE,
}

/**
 * Traduit uniquement les refus d'accès à un document ou dossier choisi via Android.
 * Les autres erreurs (espace insuffisant, mot de passe, média illisible) gardent leur message d'origine.
 */
internal object SafAccessPolicy {

    private val accessMarkers = listOf(
        "permission denied",
        "eacces",
        "dossier de destination inaccessible",
        "dossier de sauvegarde inaccessible",
        "sauvegarde illisible",
    )
    private val uriMarkers = listOf("uri", "document id", "invalid")

    fun messageFor(operation: SafAccessOperation, error: Throwable): String? {
        if (!isAccessFailure(error)) return null
        return when (operation) {
            SafAccessOperation.EXPORT ->
                "Accès au dossier d’export expiré ou refusé. " +
                    "Choisis de nouveau le dossier via Android, puis réessaie."
            SafAccessOperation.BACKUP_SAVE ->
                "Accès au dossier de sauvegarde expiré ou refusé. " +
                    "Choisis de nouveau le dossier via Android, puis réessaie."
            SafAccessOperation.BACKUP_RESTORE ->
                "Accès au fichier de sauvegarde expiré ou refusé. " +
                    "Choisis de nouveau le fichier via Android, puis réessaie."
        }
    }

    /** Retourne l'erreur d'origine si elle n'est pas un refus d'accès SAF. */
    fun wrap(operation: SafAccessOperation, error: Throwable): Throwable {
        val message = messageFor(operation, error) ?: return error
        return IllegalStateException(message, error)
    }

    private fun isAccessFailure(error: Throwable): Boolean = when (error) {
        is SecurityException -> true
        is IllegalArgumentException -> containsMarker(error, uriMarkers)
        else -> containsMarker(error, accessMarkers)
    }

    private fun containsMarker(error: Throwable, markers: List<String>): Boolean {
        val message = error.message?.lowercase(Locale.ROOT) ?: return false
        return markers.any { marker -> message.contains(marker) }
    }
}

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
package com.mosaik.gallery.data.vault

import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** Résultat d'une demande de suppression d'un média MediaStore. */
sealed interface DeleteOutcome {
    data object Removed : DeleteOutcome
    data class NeedsConsent(val intentSender: IntentSender) : DeleteOutcome
    data class Failed(val message: String) : DeleteOutcome
}

/**
 * Supprime un média de MediaStore sans MANAGE_EXTERNAL_STORAGE.
 *
 * À partir d'Android 11, le système demande une confirmation à l'utilisateur
 * via un IntentSender : l'app ne supprime rien toute seule.
 */
class MediaStoreDeleter(private val context: Context) {

    fun delete(uri: Uri): DeleteOutcome = delete(listOf(uri))

    /**
     * Une seule demande système pour plusieurs médias : une seule fenêtre de
     * confirmation pour toute la sélection, jamais de suppression silencieuse.
     */
    fun delete(uris: List<Uri>): DeleteOutcome {
        if (uris.isEmpty()) {
            return DeleteOutcome.Failed("Aucun média à supprimer")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                val request = MediaStore.createDeleteRequest(context.contentResolver, uris)
                DeleteOutcome.NeedsConsent(request.intentSender)
            } catch (exception: Exception) {
                DeleteOutcome.Failed(
                    exception.message ?: "Impossible de demander la suppression des médias",
                )
            }
        }

        var removedCount = 0
        for (uri in uris) {
            try {
                removedCount += if (context.contentResolver.delete(uri, null, null) > 0) 1 else 0
            } catch (_: Exception) {
                // Le résultat global est vérifié après la boucle.
            }
        }
        return if (removedCount == uris.size) {
            DeleteOutcome.Removed
        } else {
            DeleteOutcome.Failed(
                "Suppression incomplète : $removedCount média(s) sur ${uris.size}",
            )
        }
    }
}

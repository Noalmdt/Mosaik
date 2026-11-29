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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.io.IOException

class SafAccessPolicyTest {

    @Test
    fun `refus de permission donne le message d export`() {
        assertEquals(
            "Accès au dossier d’export expiré ou refusé. " +
                "Choisis de nouveau le dossier via Android, puis réessaie.",
            SafAccessPolicy.messageFor(SafAccessOperation.EXPORT, SecurityException("denied")),
        )
    }

    @Test
    fun `message de dossier inaccessible est traduit pour la sauvegarde`() {
        assertEquals(
            "Accès au dossier de sauvegarde expiré ou refusé. " +
                "Choisis de nouveau le dossier via Android, puis réessaie.",
            SafAccessPolicy.messageFor(
                SafAccessOperation.BACKUP_SAVE,
                IllegalStateException("Dossier de sauvegarde inaccessible"),
            ),
        )
    }

    @Test
    fun `uri invalide est traduite pour la restauration`() {
        assertEquals(
            "Accès au fichier de sauvegarde expiré ou refusé. " +
                "Choisis de nouveau le fichier via Android, puis réessaie.",
            SafAccessPolicy.messageFor(
                SafAccessOperation.BACKUP_RESTORE,
                IllegalArgumentException("Invalid URI: content://..."),
            ),
        )
    }

    @Test
    fun `permission refusee sur un flux est traduite`() {
        assertEquals(
            "Accès au dossier de sauvegarde expiré ou refusé. " +
                "Choisis de nouveau le dossier via Android, puis réessaie.",
            SafAccessPolicy.messageFor(
                SafAccessOperation.BACKUP_SAVE,
                FileNotFoundException("Permission denied"),
            ),
        )
    }

    @Test
    fun `erreurs hors SAF gardent leur message et leur cause`() {
        val original = IOException("Espace insuffisant dans le stockage privé de Mosaïk")
        assertNull(SafAccessPolicy.messageFor(SafAccessOperation.EXPORT, original))
        assertSame(original, SafAccessPolicy.wrap(SafAccessOperation.EXPORT, original))
    }

    @Test
    fun `wrap conserve la cause pour un refus SAF`() {
        val original = SecurityException("denied")
        val wrapped = SafAccessPolicy.wrap(SafAccessOperation.BACKUP_RESTORE, original)
        assertTrue(wrapped is IllegalStateException)
        assertEquals(
            "Accès au fichier de sauvegarde expiré ou refusé. " +
                "Choisis de nouveau le fichier via Android, puis réessaie.",
            wrapped.message,
        )
        assertSame(original, wrapped.cause)
    }
}

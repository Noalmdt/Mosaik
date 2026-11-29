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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupManifestTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `aller retour du manifeste avec toutes les categories`() {
        val selection = BackupSelection.ALL
        val manifest = BackupManifest(
            createdAt = 1_765_000_000_000L,
            selection = selection,
            entries = listOf(
                BackupEntry("data/media.json", BackupCategory.MEDIA, SHA_ABC, 3),
                BackupEntry("files/vault/photo.enc", BackupCategory.VAULT, SHA_ABC, 3),
            ),
        )

        val parsed = BackupManifest.parse(manifest.serialize())

        assertEquals(manifest, parsed)
        assertEquals(2, parsed.entries.size)
        assertEquals(BackupCategory.VAULT, parsed.entries[1].category)
    }

    @Test
    fun `toutes les categories sont presentes dans la liste`() {
        assertEquals(7, BackupCategory.entries.size)
        val parsed = BackupSelection.fromStorageValue(BackupSelection.ALL.storageValue())
        BackupCategory.entries.forEach { assertTrue(parsed.isEnabled(it)) }
    }

    @Test
    fun `case decochee est conservee`() {
        val selection = BackupSelection.ALL.with(BackupCategory.TRASH, false)
        val parsed = BackupSelection.fromStorageValue(selection.storageValue())
        assertFalse(parsed.isEnabled(BackupCategory.TRASH))
        assertTrue(parsed.isEnabled(BackupCategory.MEDIA))
    }

    @Test
    fun `chemin avec deux points est refuse`() {
        assertFalse(BackupPaths.isSafe("../photo.jpg"))
        assertFalse(BackupPaths.isSafe("a/../../photo.jpg"))
        assertFalse(BackupPaths.isSafe("/sdcard/photo.jpg"))
        assertFalse(BackupPaths.isSafe("a\\photo.jpg"))
        assertTrue(BackupPaths.isSafe("files/media/photo.jpg"))
    }

    @Test
    fun `resolution refuses la sortie du dossier`() {
        val root = folder.newFolder("restore")
        assertNull(BackupPaths.resolve(root, "../photo.jpg"))
        assertNotNullPath(BackupPaths.resolve(root, "files/media/photo.jpg"))
    }

    @Test
    fun `empreinte SHA256 calculee correctement`() {
        val file = folder.newFile("abc.txt")
        file.writeBytes("abc".toByteArray(Charsets.UTF_8))
        assertEquals(SHA_ABC, BackupManifest.sha256(file))
    }

    @Test
    fun `manifeste avec chemin hostile refuse`() {
        val text = """
            MOSAIK-MANIFEST-1
            V|1
            D|1000
            S|media
            E|Li4vcGhvdG8uanBn|media|$SHA_ABC|3
        """.trimIndent()
        val error = runCatching { BackupManifest.parse(text) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun `manifeste avec catégorie inconnue refuse`() {
        val text = """
            MOSAIK-MANIFEST-1
            V|1
            D|1000
            S|media
            E|ZGF0YS9tZWRpYS5qc29u|inconnu|$SHA_ABC|3
        """.trimIndent()
        val error = runCatching { BackupManifest.parse(text) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun `seulement les categories cochees sont ecrites`() {
        val selection = BackupSelection.ALL.with(BackupCategory.TRASH, false)
        val manifest = BackupManifest(1000L, selection, emptyList())
        val parsed = BackupManifest.parse(manifest.serialize())
        assertFalse(parsed.selection.isEnabled(BackupCategory.TRASH))
    }

    private fun assertNotNullPath(path: File?) {
        assertTrue(path != null)
    }

    private companion object {
        const val SHA_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    }
}

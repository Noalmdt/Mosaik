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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class BackupCryptoTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `aller retour avec le bon mot de passe`() {
        val plain = folder.newFile("plain.bin")
        val content = "Photos et vidéos — sauvegarde locale".toByteArray(Charsets.UTF_8)
        plain.writeBytes(content)
        val container = folder.newFile("backup.mosaik")
        val restored = File(folder.root, "restored.bin")

        BackupCrypto.encrypt(plain, container.outputStream(), PASSWORD)
        BackupCrypto.decrypt(container.inputStream(), restored, PASSWORD)

        assertArrayEquals(content, restored.readBytes())
    }

    @Test
    fun `mot de passe incorrect refuse la restoration`() {
        val plain = folder.newFile("plain.bin")
        plain.writeBytes("données privées".toByteArray(Charsets.UTF_8))
        val container = folder.newFile("backup.mosaik")
        val restored = File(folder.root, "restored.bin")

        BackupCrypto.encrypt(plain, container.outputStream(), PASSWORD)
        val error = runCatching {
            BackupCrypto.decrypt(container.inputStream(), restored, "mauvais mot de passe".toCharArray())
        }.exceptionOrNull()

        assertTrue(error is IOException)
        assertTrue(!restored.exists())
    }

    @Test
    fun `contenu modifie refuse la restoration`() {
        val plain = folder.newFile("plain.bin")
        plain.writeBytes("données privées".toByteArray(Charsets.UTF_8))
        val container = folder.newFile("backup.mosaik")
        val restored = File(folder.root, "restored.bin")

        BackupCrypto.encrypt(plain, container.outputStream(), PASSWORD)
        val bytes = container.readBytes()
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0x01).toByte()
        container.writeBytes(bytes)

        val error = runCatching {
            BackupCrypto.decrypt(container.inputStream(), restored, PASSWORD)
        }.exceptionOrNull()

        assertTrue(error is IOException)
        assertTrue(!restored.exists())
    }

    @Test
    fun `fichier vide`() {
        val plain = folder.newFile("empty.bin")
        val container = folder.newFile("backup.mosaik")
        val restored = File(folder.root, "restored.bin")

        BackupCrypto.encrypt(plain, container.outputStream(), PASSWORD)
        BackupCrypto.decrypt(container.inputStream(), restored, PASSWORD)

        assertEquals(0L, restored.length())
    }

    @Test
    fun `gros fichier au dela du tampon`() {
        val plain = folder.newFile("large.bin")
        val content = ByteArray(200_000) { (it % 251).toByte() }
        plain.writeBytes(content)
        val container = folder.newFile("backup.mosaik")
        val restored = File(folder.root, "restored.bin")

        BackupCrypto.encrypt(plain, container.outputStream(), PASSWORD)
        BackupCrypto.decrypt(container.inputStream(), restored, PASSWORD)

        assertArrayEquals(content, restored.readBytes())
    }

    private companion object {
        val PASSWORD = "motdepasse-de-test".toCharArray()
    }
}

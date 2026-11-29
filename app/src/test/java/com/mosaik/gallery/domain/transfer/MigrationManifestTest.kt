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
package com.mosaik.gallery.domain.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MigrationManifestTest {

    private val sha = "a".repeat(64)
    private val nonce = "b".repeat(64)
    private val manifest = MigrationManifest.Manifest(
        deviceName = "Mon téléphone",
        nonceHex = nonce,
        totalSize = 30,
        entries = listOf(
            MigrationManifest.Entry("files/archive.bin", 10, sha),
            MigrationManifest.Entry("data/settings.json", 20, sha),
        ),
    )

    @Test
    fun `un manifeste est decode apres encodage`() {
        val decoded = MigrationManifest.decode(MigrationManifest.encode(manifest))
        assertNotNull(decoded)
        assertEquals(manifest.deviceName, decoded?.deviceName)
        assertEquals(manifest.nonceHex, decoded?.nonceHex)
        assertEquals(manifest.totalSize, decoded?.totalSize)
        assertEquals(manifest.entries, decoded?.entries)
    }

    @Test
    fun `un manifeste vide est valide`() {
        val empty = manifest.copy(totalSize = 0, entries = emptyList())
        assertEquals(empty, MigrationManifest.decode(MigrationManifest.encode(empty)))
    }

    @Test
    fun `un mauvais magic est rejete`() {
        assertNull(MigrationManifest.decode(MigrationManifest.encode(manifest).replace("MOSAIKM1", "MOSAIKM2")))
    }

    @Test
    fun `un nonce invalide est rejete`() {
        assertNull(MigrationManifest.decode(MigrationManifest.encode(manifest).replace(nonce, "xyz")))
    }

    @Test
    fun `un total incoherent est rejete`() {
        assertNull(MigrationManifest.decode(MigrationManifest.encode(manifest.copy(totalSize = 31))))
    }

    @Test
    fun `un compte incorrect est rejete`() {
        val text = MigrationManifest.encode(manifest).replace("count=2", "count=1")
        assertNull(MigrationManifest.decode(text))
    }

    @Test
    fun `un chemin en double est rejete`() {
        val broken = manifest.copy(
            totalSize = 20,
            entries = listOf(manifest.entries[0], manifest.entries[0]),
        )
        assertNull(MigrationManifest.decode(MigrationManifest.encode(broken)))
    }

    @Test
    fun `une empreinte invalide est rejetee`() {
        val text = MigrationManifest.encode(manifest).replace(sha, "z".repeat(64))
        assertNull(MigrationManifest.decode(text))
    }

    @Test
    fun `une taille negative est rejetee`() {
        val broken = manifest.copy(
            totalSize = 10,
            entries = listOf(manifest.entries[0].copy(size = -10)),
        )
        assertNull(MigrationManifest.decode(MigrationManifest.encode(broken)))
    }

    @Test
    fun `l hexadecimal est en minuscules`() {
        assertEquals("00ff10", MigrationManifest.hex(byteArrayOf(0, -1, 16)))
    }
}

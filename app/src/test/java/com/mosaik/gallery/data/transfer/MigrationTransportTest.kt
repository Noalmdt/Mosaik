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
package com.mosaik.gallery.data.transfer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class MigrationTransportTest {

    @Test
    fun `sha256 couvre plusieurs blocs`() {
        val file = File.createTempFile("mosaik-sha256", ".bin")
        try {
            val bytes = ByteArray(200_000) { (it % 251).toByte() }
            file.writeBytes(bytes)
            assertEquals(sha256Hex(bytes), MigrationTransport.sha256(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `sha256 dun fichier vide est stable`() {
        val file = File.createTempFile("mosaik-sha256-empty", ".bin")
        try {
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                MigrationTransport.sha256(file),
            )
        } finally {
            file.delete()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

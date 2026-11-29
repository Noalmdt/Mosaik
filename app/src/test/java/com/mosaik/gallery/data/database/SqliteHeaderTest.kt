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
package com.mosaik.gallery.data.database

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class SqliteHeaderTest {

    private val plain = "SQLite format 3\u0000".toByteArray(StandardCharsets.US_ASCII)

    @Test
    fun `un fichier sqlite en clair est reconnu`() {
        assertTrue(isPlainSqliteHeader(plain))
    }

    @Test
    fun `une base sqlcipher n'est pas reconnue comme claire`() {
        val encrypted = ByteArray(16) { (it * 37).toByte() }
        assertFalse(isPlainSqliteHeader(encrypted))
    }

    @Test
    fun `un en-tête tronqué n'est pas reconnu`() {
        assertFalse(isPlainSqliteHeader(plain.copyOf(10)))
    }

    @Test
    fun `un en-tête vide n'est pas reconnu`() {
        assertFalse(isPlainSqliteHeader(ByteArray(0)))
    }

    @Test
    fun `la signature doit etre au debut du fichier`() {
        val decaled = byteArrayOf(0) + plain
        assertFalse(isPlainSqliteHeader(decaled))
    }

    @Test
    fun `une signature exacte suivie de donnees est reconnue`() {
        assertTrue(isPlainSqliteHeader(plain + byteArrayOf(1, 2, 3)))
    }
}

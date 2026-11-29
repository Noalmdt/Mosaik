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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationPairingTest {

    private val nonce = ByteArray(16) { (it * 17).toByte() }

    @Test
    fun `le code fait six chiffres`() {
        val code = MigrationPairing.code(nonce)
        assertEquals(6, code.length)
        assertTrue(code.all { it in '0'..'9' })
    }

    @Test
    fun `le code est stable pour un meme nonce`() {
        assertEquals(MigrationPairing.code(nonce), MigrationPairing.code(nonce))
    }

    @Test
    fun `deux nonces donnent des codes differents`() {
        val other = ByteArray(16) { (it * 31).toByte() }
        assertFalse(MigrationPairing.code(nonce) == MigrationPairing.code(other))
    }

    @Test
    fun `la saisie exacte est acceptee`() {
        assertTrue(MigrationPairing.matches(MigrationPairing.code(nonce), nonce))
    }

    @Test
    fun `les espaces autour de la saisie sont toleres`() {
        assertTrue(MigrationPairing.matches("  ${MigrationPairing.code(nonce)}  ", nonce))
    }

    @Test
    fun `un mauvais code est refuse`() {
        val wrong = if (MigrationPairing.code(nonce) == "000000") "111111" else "000000"
        assertFalse(MigrationPairing.matches(wrong, nonce))
    }

    @Test
    fun `une saisie mal forme est refusee`() {
        assertFalse(MigrationPairing.matches("12a456", nonce))
        assertFalse(MigrationPairing.matches("12345", nonce))
        assertFalse(MigrationPairing.matches("", nonce))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un nonce trop court est refuse`() {
        MigrationPairing.code(ByteArray(15))
    }
}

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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class MigrationFramingTest {

    @Test
    fun `une trame est decodee apres encodage`() {
        val frame = MigrationFraming.Frame(
            type = MigrationFraming.FrameType.DATA,
            sequence = 42,
            offset = 1_073_741_824L,
            payload = byteArrayOf(1, 2, 3, 4),
        )
        val decoded = MigrationFraming.decode(MigrationFraming.encode(frame))
        assertEquals(MigrationFraming.FrameType.DATA, decoded?.type)
        assertEquals(42, decoded?.sequence)
        assertEquals(1_073_741_824L, decoded?.offset)
        assertArrayEquals(frame.payload, decoded?.payload)
    }

    @Test
    fun `une trame vide est acceptee`() {
        val frame = MigrationFraming.Frame(MigrationFraming.FrameType.ACK, 0, 0L, ByteArray(0))
        val decoded = MigrationFraming.decode(MigrationFraming.encode(frame))
        assertEquals(MigrationFraming.FrameType.ACK, decoded?.type)
        assertEquals(0, decoded?.payload?.size)
    }

    @Test
    fun `une trame modifiee est rejetee`() {
        val bytes = MigrationFraming.encode(
            MigrationFraming.Frame(MigrationFraming.FrameType.DATA, 1, 0L, byteArrayOf(9, 8, 7)),
        )
        bytes[MigrationFraming.HEADER_SIZE] = 99
        assertNull(MigrationFraming.decode(bytes))
    }

    @Test
    fun `une trame tronquee est rejetee`() {
        val bytes = MigrationFraming.encode(
            MigrationFraming.Frame(MigrationFraming.FrameType.DATA, 1, 0L, byteArrayOf(1, 2)),
        )
        assertNull(MigrationFraming.decode(bytes.copyOf(bytes.size - 1)))
    }

    @Test
    fun `un type inconnu est rejete`() {
        val bytes = MigrationFraming.encode(
            MigrationFraming.Frame(MigrationFraming.FrameType.DATA, 1, 0L, ByteArray(0)),
        )
        bytes[0] = 99
        assertNull(MigrationFraming.decode(bytes))
    }

    @Test
    fun `une taille de contenu incoherente est rejetee`() {
        val bytes = MigrationFraming.encode(
            MigrationFraming.Frame(MigrationFraming.FrameType.DATA, 1, 0L, byteArrayOf(1)),
        )
        bytes[13] = 127
        assertNull(MigrationFraming.decode(bytes))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un contenu trop grand est refuse`() {
        MigrationFraming.encode(
            MigrationFraming.Frame(
                MigrationFraming.FrameType.DATA,
                0,
                0L,
                ByteArray(MigrationFraming.MAX_PAYLOAD_SIZE + 1),
            ),
        )
    }

    @Test
    fun `la taille annoncee correspond a la trame`() {
        assertEquals(
            MigrationFraming.HEADER_SIZE + 10 + MigrationFraming.DIGEST_SIZE,
            MigrationFraming.frameSize(10),
        )
    }

    @Test
    fun `plusieurs trames se lisent dans un flux`() {
        val bytes = ByteArrayOutputStream()
        val first = MigrationFraming.Frame(MigrationFraming.FrameType.HANDSHAKE, 0, 0L, "bonjour".toByteArray())
        val second = MigrationFraming.Frame(MigrationFraming.FrameType.DATA, 1, 7L, byteArrayOf(5, 6))
        MigrationFraming.write(bytes, first)
        MigrationFraming.write(bytes, second)

        val input = ByteArrayInputStream(bytes.toByteArray())
        assertEquals(first.payload.asList(), MigrationFraming.read(input)?.payload?.asList())
        assertEquals(second.offset, MigrationFraming.read(input)?.offset)
        assertNull(MigrationFraming.read(input))
    }
}

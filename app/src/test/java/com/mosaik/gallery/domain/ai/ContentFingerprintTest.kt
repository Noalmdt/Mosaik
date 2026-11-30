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
package com.mosaik.gallery.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentFingerprintTest {

    private fun gradient(flipLastColumn: Boolean = false) = IntArray(16 * 16) { index ->
        val x = index % 16
        if (flipLastColumn && x == 14) 0 else x * 16
    }

    private fun stripes() = IntArray(16 * 16) { index ->
        val x = index % 16
        if ((x / 2) % 2 == 0) 0 else 255
    }

    @Test
    fun `sha256 de abc est connu`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ContentFingerprint.sha256("abc".toByteArray()),
        )
    }

    @Test
    fun `la distance de hamming compte les bits differs`() {
        assertEquals(3, ContentFingerprint.hammingDistance(0L, 0b1011L))
        assertEquals(0, ContentFingerprint.hammingDistance(0b1011L, 0b1011L))
    }

    @Test
    fun `une letere modification change peu le dhash`() {
        val original = ContentFingerprint.differenceHash(gradient(), 16, 16)
        val modified = ContentFingerprint.differenceHash(gradient(true), 16, 16)

        assertTrue(ContentFingerprint.hammingDistance(original, modified) <= 8)
    }

    @Test
    fun `deux images tres differentes ont un dhash eloigne`() {
        val gradientHash = ContentFingerprint.differenceHash(gradient(), 16, 16)
        val stripesHash = ContentFingerprint.differenceHash(stripes(), 16, 16)

        assertTrue(ContentFingerprint.hammingDistance(gradientHash, stripesHash) > 8)
    }

    @Test
    fun `les copies exactes sont groupees une seule fois`() {
        val groups = ContentFingerprint.groupDuplicates(
            listOf(
                MediaFingerprint(1, "AAA", 0L),
                MediaFingerprint(2, "AAA", 0L),
                MediaFingerprint(3, "BBB", 9L),
            ),
        )

        assertEquals(1, groups.size)
        assertTrue(groups[0].exact)
        assertEquals(listOf(1L, 2L), groups[0].mediaIds)
    }

    @Test
    fun `les images similaires sont proposees`() {
        val groups = ContentFingerprint.groupDuplicates(
            listOf(
                MediaFingerprint(1, "AAA", 0L),
                MediaFingerprint(2, "BBB", 1L),
            ),
        )

        assertEquals(1, groups.size)
        assertEquals(false, groups[0].exact)
        assertEquals(listOf(1L, 2L), groups[0].mediaIds)
    }

    @Test
    fun `un seul media ne forme pas de groupe`() {
        val groups = ContentFingerprint.groupDuplicates(
            listOf(MediaFingerprint(1, "AAA", 0L)),
        )

        assertTrue(groups.isEmpty())
    }
}

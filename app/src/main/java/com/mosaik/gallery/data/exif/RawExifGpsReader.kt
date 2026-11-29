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
package com.mosaik.gallery.data.exif

import com.mosaik.gallery.domain.exif.ExifCoordinates
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Lecture directe des balises GPS EXIF, sans service ni carte. */
internal object RawExifGpsReader {

    internal data class Position(val latitude: Double, val longitude: Double)

    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val GPS_IFD_POINTER = 34853
    private const val GPS_LATITUDE_REF = 1
    private const val GPS_LATITUDE = 2
    private const val GPS_LONGITUDE_REF = 3
    private const val GPS_LONGITUDE = 4

    fun read(input: InputStream): Position? = read(readLimited(input))

    fun read(bytes: ByteArray): Position? {
        val tiff = findExifTiff(bytes) ?: return null
        val littleEndian = when {
            bytes.size >= tiff + 2 && bytes[tiff] == 'I'.code.toByte() &&
                bytes[tiff + 1] == 'I'.code.toByte() -> true
            bytes.size >= tiff + 2 && bytes[tiff] == 'M'.code.toByte() &&
                bytes[tiff + 1] == 'M'.code.toByte() -> false
            else -> return null
        }
        if (tiff + 8 > bytes.size) return null
        if (u16(bytes, tiff + 2, littleEndian) != 42) return null

        val ifd0Offset = u32(bytes, tiff + 4, littleEndian)?.toInt() ?: return null
        val pointer = readIfd(bytes, tiff + ifd0Offset, littleEndian)
            .firstOrNull { it.tag == GPS_IFD_POINTER && it.type == 4 && it.count == 1 }
            ?: return null
        val gpsOffset = u32(bytes, pointer.valueField, littleEndian)?.toInt() ?: return null
        val entries = readIfd(bytes, tiff + gpsOffset, littleEndian)

        val latitudeRef = ascii(bytes, tiff, entries, GPS_LATITUDE_REF, littleEndian) ?: return null
        val longitudeRef = ascii(bytes, tiff, entries, GPS_LONGITUDE_REF, littleEndian) ?: return null
        val latitudeValue = rationals(bytes, tiff, entries, GPS_LATITUDE, littleEndian) ?: return null
        val longitudeValue = rationals(bytes, tiff, entries, GPS_LONGITUDE, littleEndian) ?: return null

        val latitude = ExifCoordinates.parse(latitudeValue, latitudeRef) ?: return null
        val longitude = ExifCoordinates.parse(longitudeValue, longitudeRef) ?: return null
        return Position(latitude, longitude)
    }

    internal fun readLimited(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (total < MAX_BYTES) {
            val count = input.read(buffer, 0, minOf(buffer.size, MAX_BYTES - total))
            if (count < 0) break
            output.write(buffer, 0, count)
            total += count
        }
        return output.toByteArray()
    }

    /** Renvoie le début de la structure TIFF dans un segment APP1 JPEG. */
    private fun findExifTiff(bytes: ByteArray): Int? {
        if (bytes.size < 4 || u16(bytes, 0, false) != 0xFFD8) return null
        var position = 2
        val signature = byteArrayOf(0x45, 0x78, 0x69, 0x66, 0x00, 0x00) // "Exif\0\0"
        while (position + 4 <= bytes.size) {
            if (bytes[position] != 0xFF.toByte()) {
                position++
                continue
            }
            val marker = u16(bytes, position, false)
            if (marker == 0xFFD9 || marker == 0xFFDA || marker == 0xFF01) return null
            if (marker == 0xFFD8) {
                position += 2
                continue
            }
            val length = u16(bytes, position + 2, false) ?: return null
            if (length < 2 || position + 2 + length > bytes.size) return null
            val segmentStart = position + 4
            if (marker == 0xFFE1 && segmentStart + signature.size <= bytes.size) {
                var same = true
                for (index in signature.indices) {
                    if (bytes[segmentStart + index] != signature[index]) {
                        same = false
                        break
                    }
                }
                if (same) return segmentStart + signature.size
            }
            position += 2 + length
        }
        return null
    }

    private data class Entry(val tag: Int, val type: Int, val count: Int, val valueField: Int)

    private fun readIfd(bytes: ByteArray, offset: Int, littleEndian: Boolean): List<Entry> {
        if (offset < 0 || offset + 2 > bytes.size) return emptyList()
        val count = u16(bytes, offset, littleEndian) ?: return emptyList()
        val entries = mutableListOf<Entry>()
        for (index in 0 until count) {
            val position = offset + 2 + index * 12
            if (position + 12 > bytes.size) break
            entries += Entry(
                tag = u16(bytes, position, littleEndian) ?: break,
                type = u16(bytes, position + 2, littleEndian) ?: break,
                count = u32(bytes, position + 4, littleEndian)?.toInt() ?: break,
                valueField = position + 8,
            )
        }
        return entries
    }

    private fun ascii(
        bytes: ByteArray,
        base: Int,
        entries: List<Entry>,
        tag: Int,
        littleEndian: Boolean,
    ): String? {
        val entry = entries.firstOrNull { it.tag == tag && it.type == 2 } ?: return null
        val size = entry.count
        if (size <= 0) return null
        val start = if (size <= 4) {
            entry.valueField
        } else {
            base + (u32(bytes, entry.valueField, littleEndian)?.toInt() ?: return null)
        }
        if (start < 0 || start + size > bytes.size) return null
        val result = StringBuilder()
        for (index in 0 until size) {
            val value = bytes[start + index].toInt() and 0xFF
            if (value == 0) break
            result.append(value.toChar())
        }
        val text = result.toString().trim().uppercase()
        return text.takeIf { it.isNotEmpty() }
    }

    private fun rationals(
        bytes: ByteArray,
        base: Int,
        entries: List<Entry>,
        tag: Int,
        littleEndian: Boolean,
    ): String? {
        val entry = entries.firstOrNull { it.tag == tag && it.type == 5 && it.count == 3 }
            ?: return null
        val start = base + (u32(bytes, entry.valueField, littleEndian)?.toInt() ?: return null)
        if (start < 0 || start + 24 > bytes.size) return null
        val parts = mutableListOf<String>()
        for (index in 0 until 3) {
            val numerator = u32(bytes, start + index * 8, littleEndian) ?: return null
            val denominator = u32(bytes, start + index * 8 + 4, littleEndian) ?: return null
            if (denominator == 0L) return null
            parts += "$numerator/$denominator"
        }
        return parts.joinToString(",")
    }

    private fun u16(bytes: ByteArray, offset: Int, littleEndian: Boolean): Int? {
        if (offset < 0 || offset + 2 > bytes.size) return null
        val first = bytes[offset].toInt() and 0xFF
        val second = bytes[offset + 1].toInt() and 0xFF
        return if (littleEndian) first or (second shl 8) else (first shl 8) or second
    }

    private fun u32(bytes: ByteArray, offset: Int, littleEndian: Boolean): Long? {
        if (offset < 0 || offset + 4 > bytes.size) return null
        val a = bytes[offset].toLong() and 0xFF
        val b = bytes[offset + 1].toLong() and 0xFF
        val c = bytes[offset + 2].toLong() and 0xFF
        val d = bytes[offset + 3].toLong() and 0xFF
        return if (littleEndian) {
            a or (b shl 8) or (c shl 16) or (d shl 24)
        } else {
            (a shl 24) or (b shl 16) or (c shl 8) or d
        }
    }
}

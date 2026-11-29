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
package com.mosaik.gallery.domain.exif

/** Analyse locale des balises GPS EXIF, sans service externe. */
internal object ExifCoordinates {

    /**
     * Formats EXIF acceptés :
     * - `degrés/minutes/secondes` en trois fractions, par exemple `48/1,51/1,24/1` ;
     * - coordonnée décimale, par exemple `48.856667`.
     */
    fun parse(value: String?, reference: String?): Double? {
        val raw = value?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
        val ref = reference?.trim()?.uppercase().takeUnless { it.isNullOrEmpty() } ?: return null

        val degrees = parseDegreesMinutesSeconds(raw)
            ?: raw.toDoubleOrNull()
            ?: return null
        if (!degrees.isFinite() || degrees < 0.0) return null

        return when (ref) {
            "N", "E" -> degrees
            "S", "W" -> -degrees
            else -> null
        }
    }

    private fun parseDegreesMinutesSeconds(value: String): Double? {
        val parts = value.split(',')
        if (parts.size != 3) return null
        val degrees = ratio(parts[0]) ?: return null
        val minutes = ratio(parts[1]) ?: return null
        val seconds = ratio(parts[2]) ?: return null
        if (minutes !in 0.0..60.0 || seconds !in 0.0..60.0) return null
        return degrees + minutes / 60.0 + seconds / 3600.0
    }

    private fun ratio(value: String): Double? {
        val parts = value.trim().split('/')
        val numerator = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return null
        val denominator = if (parts.size == 1) {
            1.0
        } else {
            parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return null
        }
        if (denominator == 0.0) return null
        val result = numerator / denominator
        return result.takeIf { it.isFinite() }
    }
}

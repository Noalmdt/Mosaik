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

import java.util.Locale

/** Présentation des données EXIF, sans réseau ni service externe. */
internal object ExifFormatter {

    fun fields(details: ExifDetails): List<ExifField> = buildList {
        val device = listOfNotNull(clean(details.make), clean(details.model)).joinToString(" ")
        if (device.isNotEmpty()) add(ExifField("Appareil", device))
        clean(details.software)?.let { add(ExifField("Logiciel", it)) }
        clean(details.dateTime)?.let { add(ExifField("Date EXIF", it)) }
        details.orientation?.let { add(ExifField("Orientation", orientation(it))) }
        if (details.imageWidth != null && details.imageHeight != null) {
            add(ExifField("Dimensions EXIF", "${details.imageWidth} × ${details.imageHeight}"))
        }
        clean(details.exposureTime)?.let { add(ExifField("Exposition", it)) }
        clean(details.fNumber)?.let {
            add(ExifField("Ouverture", if (it.startsWith("f/")) it else "f/$it"))
        }
        clean(details.iso)?.let { add(ExifField("ISO", it)) }
        clean(details.focalLength)?.let {
            add(ExifField("Focale", if ("mm" in it) it else "$it mm"))
        }
    }

    /** Coordonnées demandées par le commanditaire, affichées en français. */
    fun coordinates(latitude: Double, longitude: Double): String =
        String.format(Locale.FRANCE, "%.6f° ; %.6f°", latitude, longitude)

    private fun clean(value: String?): String? = value
        ?.trim()
        ?.takeIf { it.isNotEmpty() && it != "0" && !it.startsWith("0000") }

    private fun orientation(value: Int): String = when (value) {
        1 -> "Normale"
        3 -> "180°"
        6 -> "90°"
        8 -> "270°"
        else -> value.toString()
    }
}

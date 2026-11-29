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
package com.mosaik.gallery.domain.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Regroupement chronologique des médias par jour local. Fonction pure, testable sans Android. */
object DateGrouping {

    fun epochDayOf(epochSeconds: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalDate().toEpochDay()

    fun formatFrenchDay(epochDay: Long): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)
        return LocalDate.ofEpochDay(epochDay).format(formatter).replaceFirstChar { it.uppercase() }
    }
}

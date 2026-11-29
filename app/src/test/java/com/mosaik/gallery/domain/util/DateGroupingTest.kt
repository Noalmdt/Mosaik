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

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class DateGroupingTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `deux instants du meme jour local ont la meme cle`() {
        // 2026-11-23 00:00 UTC et 2026-11-23 22:00 UTC
        val morning = DateGrouping.epochDayOf(1_795_392_000L, utc)
        val evening = DateGrouping.epochDayOf(1_795_471_200L, utc)
        assertEquals(morning, evening)
    }

    @Test
    fun `deux jours distincts ont des clefs differentes`() {
        val day1 = DateGrouping.epochDayOf(1_795_392_000L, utc)
        val day2 = DateGrouping.epochDayOf(1_795_478_400L, utc)
        assertEquals(day1 + 1, day2)
    }

    @Test
    fun `le fuseau local peut changer le jour`() {
        // 2026-11-23 23:30 UTC = 2026-11-24 00:30 à Paris (hiver, UTC+1)
        val epochSeconds = 1_795_476_600L
        val utcDay = DateGrouping.epochDayOf(epochSeconds, ZoneId.of("UTC"))
        val parisDay = DateGrouping.epochDayOf(epochSeconds, ZoneId.of("Europe/Paris"))
        assertEquals(utcDay + 1, parisDay)
    }

    @Test
    fun `format français lisible`() {
        val day = DateGrouping.epochDayOf(1_795_392_000L, utc)
        assertEquals("Lundi 23 novembre 2026", DateGrouping.formatFrenchDay(day))
    }
}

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
package com.mosaik.gallery.feature.people

import org.junit.Assert.assertEquals
import org.junit.Test

class PeopleViewModelTest {

    private val people = listOf(
        PersonUiModel("1", "Alice", 3, null),
        PersonUiModel("2", "Bob", 2, null),
        PersonUiModel("3", "Alix", 1, null),
    )

    @Test
    fun `recherche vide affiche toutes les personnes`() {
        assertEquals(people, filterPeople(people, "  "))
    }

    @Test
    fun `recherche insensible a la casse filtre les personnes`() {
        assertEquals(listOf(people.first()), filterPeople(people, "ALIC"))
    }

    @Test
    fun `recherche peut trouver plusieurs personnes`() {
        assertEquals(listOf(people.first(), people.last()), filterPeople(people, "ali"))
    }

    @Test
    fun `recherche sans resultat ne change pas les donnees`() {
        assertEquals(emptyList<PersonUiModel>(), filterPeople(people, "inconnu"))
    }
}

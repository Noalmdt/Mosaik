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
package com.mosaik.gallery.domain.editor

/** Pile annuler/rétablir pure, sans dépendance Android. */
data class EditHistory(
    val past: List<EditParams> = emptyList(),
    val present: EditParams = EditParams.DEFAULT,
    val future: List<EditParams> = emptyList(),
) {
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    /** Enregistre l'état courant puis applique une modification discrete. */
    fun push(next: EditParams): EditHistory = copy(
        past = (past + present).takeLast(MAX_STEPS),
        present = EditMath.normalize(next),
        future = emptyList(),
    )

    /** Variante utilisée par les curseurs : [base] est l'état avant le geste. */
    fun pushFrom(base: EditParams): EditHistory = copy(
        past = (past + EditMath.normalize(base)).takeLast(MAX_STEPS),
        future = emptyList(),
    )

    fun undo(): EditHistory = if (!canUndo) this else copy(
        past = past.dropLast(1),
        present = past.last(),
        future = listOf(present) + future,
    )

    fun redo(): EditHistory = if (!canRedo) this else copy(
        past = past + present,
        present = future.first(),
        future = future.drop(1),
    )

    private companion object {
        const val MAX_STEPS = 50
    }
}

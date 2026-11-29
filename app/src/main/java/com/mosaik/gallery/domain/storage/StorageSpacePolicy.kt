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
package com.mosaik.gallery.domain.storage

/** Règle locale, testable en JVM, pour refuser une copie avant de remplir le stockage. */
internal object StorageSpacePolicy {

    const val RESERVE_BYTES: Long = 64L * 1024L * 1024L
    private const val MIB: Long = 1024L * 1024L

    fun hasEnough(usableBytes: Long, requiredBytes: Long): Boolean {
        if (usableBytes <= 0L || requiredBytes < 0L) return false
        val reserve = minOf(RESERVE_BYTES, usableBytes)
        return requiredBytes <= usableBytes - reserve
    }

    fun message(requiredBytes: Long): String {
        val mib = requiredBytes / MIB + if (requiredBytes % MIB == 0L) 0L else 1L
        return if (mib > 0L) {
            "Espace insuffisant dans le stockage privé de Mosaïk : environ $mib MiO nécessaires. " +
                "Libérez de la place, puis réessayez."
        } else {
            "Espace insuffisant dans le stockage privé de Mosaïk. Libérez de la place, puis réessayez."
        }
    }
}

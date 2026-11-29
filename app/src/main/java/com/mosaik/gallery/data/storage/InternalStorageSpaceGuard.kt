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
package com.mosaik.gallery.data.storage

import android.content.Context
import android.os.StatFs
import com.mosaik.gallery.domain.storage.StorageSpacePolicy

/** Vérifie l'espace réel du stockage privé avant d'écrire une copie. Aucun réseau. */
internal class InternalStorageSpaceGuard(context: Context) {

    private val privatePath = context.applicationContext.filesDir.path

    fun require(requiredBytes: Long) {
        val usableBytes = StatFs(privatePath).availableBytes
        if (!StorageSpacePolicy.hasEnough(usableBytes, requiredBytes)) {
            throw IllegalStateException(StorageSpacePolicy.message(requiredBytes))
        }
    }
}

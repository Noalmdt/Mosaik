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
package com.mosaik.gallery.data.mediastore

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.mosaik.gallery.data.database.MediaDao
import com.mosaik.gallery.data.database.MediaItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Résultat d'une indexation : nombre d'éléments vus dans MediaStore. */
data class IndexResult(val found: Int, val stored: Int)

/**
 * Lit les photos et vidéos de MediaStore et met à jour l'index local.
 *
 * Aucune donnée ne quitte l'appareil. Les colonnes introduites dans les versions
 * récentes d'Android sont ajoutées conditionnellement pour rester compatible
 * avec minSdk 26.
 */
class MediaStoreIndexer(
    private val context: Context,
    private val dao: MediaDao,
) {

    suspend fun index(): IndexResult = withContext(Dispatchers.IO) {
        val found = mutableListOf<MediaItemEntity>()
        found.addAll(query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false))
        found.addAll(query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true))
        dao.replaceIndex(found)
        IndexResult(found = found.size, stored = dao.count())
    }

    private fun query(baseUri: Uri, isVideo: Boolean): List<MediaItemEntity> {
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.MediaColumns.SIZE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
                add(MediaStore.MediaColumns.VOLUME_NAME)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.MediaColumns.IS_FAVORITE)
            }
            if (isVideo) add(MediaStore.Video.Media.DURATION)
        }.toTypedArray()

        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.MediaColumns.IS_PENDING}=0"
        } else {
            null
        }
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        val items = mutableListOf<MediaItemEntity>()
        val cursor: Cursor? = try {
            context.contentResolver.query(baseUri, projection, selection, null, sortOrder)
        } catch (_: SecurityException) {
            null
        }
        cursor?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = c.columnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeCol = c.columnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val addedCol = c.columnIndex(MediaStore.MediaColumns.DATE_ADDED)
            val modifiedCol = c.columnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val widthCol = c.columnIndex(MediaStore.MediaColumns.WIDTH)
            val heightCol = c.columnIndex(MediaStore.MediaColumns.HEIGHT)
            val sizeCol = c.columnIndex(MediaStore.MediaColumns.SIZE)
            val pathCol = c.columnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            val volumeCol = c.columnIndex(MediaStore.MediaColumns.VOLUME_NAME)
            val favoriteCol = c.columnIndex(MediaStore.MediaColumns.IS_FAVORITE)
            val durationCol = if (isVideo) c.columnIndex(MediaStore.Video.Media.DURATION) else -1

            while (c.moveToNext()) {
                val id = c.longValue(idCol)
                val mime = c.string(mimeCol, if (isVideo) "video/*" else "image/*")
                items += MediaItemEntity(
                    mediaStoreId = id,
                    uriString = ContentUris.withAppendedId(baseUri, id).toString(),
                    displayName = c.string(nameCol, id.toString()),
                    mimeType = mime,
                    dateAddedSeconds = c.longValue(addedCol),
                    dateModifiedSeconds = c.longValue(modifiedCol),
                    width = c.intValue(widthCol),
                    height = c.intValue(heightCol),
                    durationMs = if (durationCol >= 0) c.longValue(durationCol) else 0L,
                    sizeBytes = c.longValue(sizeCol),
                    relativePath = c.string(pathCol, ""),
                    isFavorite = if (favoriteCol >= 0) c.intValue(favoriteCol) == 1 else false,
                    isVideo = isVideo || mime.startsWith("video/"),
                    volumeName = MediaVolumes.normalize(c.string(volumeCol, MediaVolumes.PRIMARY)),
                )
            }
        }
        return items
    }

    private fun Cursor.columnIndex(name: String): Int = try {
        getColumnIndexOrThrow(name)
    } catch (_: IllegalArgumentException) {
        -1
    }

    private fun Cursor.string(index: Int, fallback: String): String =
        if (index >= 0 && !isNull(index)) getString(index) ?: fallback else fallback

    private fun Cursor.longValue(index: Int): Long =
        if (index >= 0 && !isNull(index)) getLong(index) else 0L

    private fun Cursor.intValue(index: Int): Int =
        if (index >= 0 && !isNull(index)) getInt(index) else 0
}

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
package com.mosaik.gallery.data.database

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

/** Projection SQL d'un album : dossier, volume, compte et vignette de couverture. */
data class AlbumRow(
    val relativePath: String,
    val volumeName: String,
    val mediaCount: Int,
    val coverUri: String?,
    val newestSeconds: Long,
)

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items WHERE $FILTER_WHERE ORDER BY dateAddedSeconds DESC, mediaStoreId DESC")
    fun pagingSource(
        favoritesOnly: Boolean,
        nameFilter: String?,
        folderFilter: String?,
        albumFolder: String?,
        albumVolume: String?,
        startSeconds: Long?,
        endSeconds: Long?,
        category: String?,
        recentSince: Long?,
    ): PagingSource<Int, MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE $FILTER_WHERE ORDER BY dateAddedSeconds DESC, mediaStoreId DESC")
    suspend fun allItemsFiltered(
        favoritesOnly: Boolean,
        nameFilter: String?,
        folderFilter: String?,
        albumFolder: String?,
        albumVolume: String?,
        startSeconds: Long?,
        endSeconds: Long?,
        category: String?,
        recentSince: Long?,
    ): List<MediaItemEntity>

    @Query(
        """
        SELECT m.relativePath AS relativePath,
               m.volumeName AS volumeName,
               COUNT(*) AS mediaCount,
               MAX(m.dateAddedSeconds) AS newestSeconds,
               (SELECT m2.uriString FROM media_items m2
                WHERE m2.relativePath = m.relativePath AND m2.volumeName = m.volumeName
                ORDER BY m2.dateAddedSeconds DESC, m2.mediaStoreId DESC
                LIMIT 1) AS coverUri
        FROM media_items m
        GROUP BY m.relativePath, m.volumeName
        ORDER BY newestSeconds DESC
        """,
    )
    suspend fun albumRows(): List<AlbumRow>

    @Query("SELECT * FROM media_items ORDER BY dateAddedSeconds DESC, mediaStoreId DESC")
    suspend fun allItems(): List<MediaItemEntity>

    @Query("SELECT mediaStoreId FROM media_items WHERE isLocalFavorite = 1")
    suspend fun localFavoriteIds(): List<Long>

    @Query("UPDATE media_items SET isLocalFavorite = :favorite WHERE mediaStoreId = :id")
    suspend fun setLocalFavorite(id: Long, favorite: Boolean)

    @Query("SELECT mediaStoreId FROM media_items WHERE displayName = :displayName AND sizeBytes = :sizeBytes")
    suspend fun idsForRestoredMedia(displayName: String, sizeBytes: Long): List<Long>

    @Upsert
    suspend fun upsertAll(items: List<MediaItemEntity>)

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun count(): Int

    @Query("DELETE FROM media_items WHERE mediaStoreId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT mediaStoreId FROM media_items")
    suspend fun allIds(): List<Long>

    /**
     * L'index est reconstruit depuis MediaStore. Les favoris privés sont
     * conservés avant l'upsert, sinon chaque réindexation les effacerait.
     */
    @Transaction
    suspend fun replaceIndex(items: List<MediaItemEntity>) {
        val favoriteIds = localFavoriteIds().toSet()
        val merged = if (favoriteIds.isEmpty()) {
            items
        } else {
            items.map { item ->
                if (item.mediaStoreId in favoriteIds) {
                    item.copy(isLocalFavorite = true)
                } else {
                    item
                }
            }
        }
        val keptIds = merged.map { it.mediaStoreId }.toSet()
        allIds().chunked(MAX_SQL_VARIABLES).forEach { chunk ->
            val stale = chunk.filterNot { it in keptIds }
            if (stale.isNotEmpty()) deleteByIds(stale)
        }
        merged.chunked(MAX_SQL_VARIABLES).forEach { upsertAll(it) }
    }

    private companion object {
        // SQLite limite historiquement le nombre de variables à 999.
        const val MAX_SQL_VARIABLES = 500
    }
}

/** Filtres locale de la galerie : aucune recherche réseau ni permission supplémentaire. */
private const val FILTER_WHERE = """
    (:favoritesOnly = 0 OR isLocalFavorite = 1)
    AND (:nameFilter IS NULL OR displayName LIKE '%' || :nameFilter || '%')
    AND (:folderFilter IS NULL OR relativePath LIKE '%' || :folderFilter || '%')
    AND (:albumFolder IS NULL OR relativePath = :albumFolder)
    AND (:albumVolume IS NULL OR volumeName = :albumVolume)
    AND (:startSeconds IS NULL OR dateAddedSeconds >= :startSeconds)
    AND (:endSeconds IS NULL OR dateAddedSeconds <= :endSeconds)
    AND (:category IS NULL OR (
        (:category = 'VIDEOS' AND (isVideo = 1 OR mimeType LIKE 'video/%'))
        OR (:category = 'IMAGES' AND isVideo = 0 AND mimeType NOT LIKE 'video/%')
        OR (:category = 'FAVORITES' AND isLocalFavorite = 1)
        OR (:category = 'CAPTURES' AND (
            lower(relativePath) LIKE '%dcim%'
            OR lower(relativePath) LIKE '%camera%'
            OR lower(relativePath) LIKE '%capture%'
        ))
        OR (:category = 'DOWNLOADS' AND (
            lower(relativePath) LIKE '%download%'
            OR lower(relativePath) LIKE '%telecharg%'
            OR relativePath LIKE '%télécharg%'
            OR relativePath LIKE '%Télécharg%'
        ))
        OR (:category = 'RECENTS' AND dateAddedSeconds >= :recentSince)
    ))
"""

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
package com.mosaik.gallery.data.repository

import android.net.Uri
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.mosaik.gallery.data.database.MediaDao
import com.mosaik.gallery.data.database.MediaItemEntity
import com.mosaik.gallery.data.mediastore.IndexResult
import com.mosaik.gallery.data.mediastore.MediaStoreIndexer
import com.mosaik.gallery.domain.gallery.Album
import com.mosaik.gallery.domain.gallery.GallerySearchSpec
import com.mosaik.gallery.domain.gallery.VirtualAlbum
import com.mosaik.gallery.domain.gallery.VirtualAlbumKind
import com.mosaik.gallery.domain.gallery.VirtualMediaFacts
import com.mosaik.gallery.domain.gallery.matchesVirtualAlbum
import com.mosaik.gallery.domain.gallery.recentSinceSeconds
import com.mosaik.gallery.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MediaRepository(
    private val dao: MediaDao,
    private val indexer: MediaStoreIndexer,
) {

    fun mediaPagingFlow(
        spec: GallerySearchSpec = GallerySearchSpec(),
        favoritesOnly: Boolean = false,
        albumFolder: String? = null,
        albumVolume: String? = null,
        category: String? = null,
    ): Flow<PagingData<MediaItem>> {
        val filters = spec.filters()
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                enablePlaceholders = true,
                initialLoadSize = PAGE_SIZE * 2,
            ),
            pagingSourceFactory = {
                dao.pagingSource(
                    favoritesOnly = favoritesOnly,
                    nameFilter = filters.name,
                    folderFilter = filters.folder,
                    albumFolder = albumFolder,
                    albumVolume = albumVolume,
                    startSeconds = filters.start,
                    endSeconds = filters.end,
                    category = category,
                    recentSince = category.recentSince(),
                )
            },
        ).flow.map { pagingData -> pagingData.map(MediaItemEntity::toDomain) }
    }

    suspend fun refresh(): IndexResult = indexer.index()

    /** Liste complète et ordonnée, utilisée par la visionneuse pour balayer les médias. */
    suspend fun allItems(): List<MediaItem> = dao.allItems().map(MediaItemEntity::toDomain)

    /** Même jeu de données que la grille, pour la visionneuse et la sélection multiple. */
    suspend fun filteredItems(
        spec: GallerySearchSpec = GallerySearchSpec(),
        favoritesOnly: Boolean = false,
        albumFolder: String? = null,
        albumVolume: String? = null,
        category: String? = null,
    ): List<MediaItem> {
        val filters = spec.filters()
        return dao.allItemsFiltered(
            favoritesOnly = favoritesOnly,
            nameFilter = filters.name,
            folderFilter = filters.folder,
            albumFolder = albumFolder,
            albumVolume = albumVolume,
            startSeconds = filters.start,
            endSeconds = filters.end,
            category = category,
            recentSince = category.recentSince(),
        ).map(MediaItemEntity::toDomain)
    }

    /** Albums déduits du dossier MediaStore et du volume d'origine, sans nouvelle table. */
    suspend fun albums(): List<Album> = dao.albumRows().map { row ->
        Album(
            key = "${row.volumeName}|${row.relativePath}",
            relativePath = row.relativePath,
            volumeName = row.volumeName,
            mediaCount = row.mediaCount,
            coverUri = row.coverUri?.let(Uri::parse),
            newestSeconds = row.newestSeconds,
        )
    }

    /**
     * Vues automatiques calculées en un passage sur l'index local. Aucune table
     * supplémentaire, aucune écriture : la couverture est le média le plus récent.
     */
    suspend fun virtualAlbums(nowSeconds: Long): List<VirtualAlbum> {
        val items = allItems()
        if (items.isEmpty()) return emptyList()
        return VirtualAlbumKind.values().mapNotNull { kind ->
            val matching = items.filter { item ->
                matchesVirtualAlbum(kind, item.toVirtualFacts(), nowSeconds)
            }
            if (matching.isEmpty()) {
                null
            } else {
                val cover = matching.maxWith(
                    compareBy<MediaItem> { it.dateAddedSeconds }
                        .thenBy { it.mediaStoreId },
                )
                VirtualAlbum(
                    kind = kind,
                    mediaCount = matching.size,
                    coverUri = cover.uri,
                    newestSeconds = cover.dateAddedSeconds,
                )
            }
        }
    }

    /** Écrit uniquement dans l'index chiffré : jamais dans MediaStore. */
    suspend fun setFavorite(item: MediaItem, favorite: Boolean) {
        dao.setLocalFavorite(item.mediaStoreId, favorite)
    }

    private companion object {
        const val PAGE_SIZE = 60
    }
}

private data class RepositoryFilters(
    val name: String?,
    val folder: String?,
    val start: Long?,
    val end: Long?,
)

private fun GallerySearchSpec.filters(): RepositoryFilters = RepositoryFilters(
    name = namePattern.ifEmpty { null },
    folder = folderPattern.ifEmpty { null },
    start = startEpochSeconds,
    end = endEpochSeconds,
)

/** Borne « Récents » calculée à l'ouverture de la catégorie. */
private fun String?.recentSince(): Long? =
    if (this == VirtualAlbumKind.RECENTS.navigationKey) {
        recentSinceSeconds(System.currentTimeMillis() / 1_000L)
    } else {
        null
    }

private fun MediaItem.toVirtualFacts(): VirtualMediaFacts = VirtualMediaFacts(
    isVideo = isVideo || mimeType.startsWith("video/", ignoreCase = true),
    mimeType = mimeType,
    relativePath = relativePath,
    dateAddedSeconds = dateAddedSeconds,
    isLocalFavorite = isLocalFavorite,
)

private fun MediaItemEntity.toDomain(): MediaItem = MediaItem(
    mediaStoreId = mediaStoreId,
    uri = Uri.parse(uriString),
    displayName = displayName,
    mimeType = mimeType,
    dateAddedSeconds = dateAddedSeconds,
    dateModifiedSeconds = dateModifiedSeconds,
    width = width,
    height = height,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    relativePath = relativePath,
    isFavorite = isFavorite,
    isVideo = isVideo,
    volumeName = volumeName,
    isLocalFavorite = isLocalFavorite,
)

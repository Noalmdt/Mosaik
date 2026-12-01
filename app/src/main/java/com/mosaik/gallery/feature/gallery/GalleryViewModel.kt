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
package com.mosaik.gallery.feature.gallery

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.mosaik.gallery.data.export.CopyExporter
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.data.trash.TrashRepository
import com.mosaik.gallery.data.vault.VaultRepository
import com.mosaik.gallery.domain.gallery.GallerySearch
import com.mosaik.gallery.domain.gallery.GallerySearchSpec
import com.mosaik.gallery.domain.model.MediaItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingVaultMoveUi(
    val id: String,
    val displayName: String,
    val intentSender: IntentSender?,
)

data class PendingTrashMoveUi(
    val id: String,
    val displayName: String,
    val intentSender: IntentSender?,
)

/** Déplacement groupé en attente de la confirmation système. */
data class PendingBatchMoveUi(
    val id: String,
    val count: Int,
    val intentSender: IntentSender?,
)

/** Sélection multiple : les médias choisis sont conservés tels quels. */
data class SelectionUiState(
    val items: List<MediaItem>,
) {
    val count: Int get() = items.size
}

/** Instantané de la galerie ouvert dans la visionneuse plein écran. */
data class ViewerUiState(
    val items: List<MediaItem>,
    val initialIndex: Int,
)

/** Filtres de la grille, séparés de l'état UI pour ne pas recharger la pagination. */
private data class GalleryFilters(
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val folder: String? = null,
    val volume: String? = null,
    val category: String? = null,
)

data class GalleryUiState(
    val isRefreshing: Boolean = false,
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val folder: String? = null,
    val volume: String? = null,
    val category: String? = null,
    val stored: Int = 0,
    val error: String? = null,
    val info: String? = null,
    val pendingVaultMove: PendingVaultMoveUi? = null,
    val pendingTrashMove: PendingTrashMoveUi? = null,
    val pendingVaultBatch: PendingBatchMoveUi? = null,
    val pendingTrashBatch: PendingBatchMoveUi? = null,
    val selection: SelectionUiState? = null,
    val viewer: ViewerUiState? = null,
)

class GalleryViewModel(
    private val application: Application,
    private val repository: MediaRepository,
    private val vaultRepository: VaultRepository,
    private val trashRepository: TrashRepository,
    private val initialFolder: String? = null,
    private val initialVolume: String? = null,
    private val initialCategory: String? = null,
) : ViewModel() {

    private val _filters = MutableStateFlow(
        GalleryFilters(
            folder = initialFolder,
            volume = initialVolume,
            category = initialCategory,
        ),
    )

    /** La grille suit la recherche et le filtre favoris sans reconstruire le ViewModel. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val media: Flow<PagingData<MediaItem>> = _filters
        .flatMapLatest { filters ->
            repository.mediaPagingFlow(
                spec = filters.spec(),
                favoritesOnly = filters.favoritesOnly,
                albumFolder = filters.folder,
                albumVolume = filters.volume,
                category = filters.category,
            )
        }
        .cachedIn(viewModelScope)

    private val _uiState = MutableStateFlow(
        GalleryUiState(
            folder = initialFolder,
            volume = initialVolume,
            category = initialCategory,
        ),
    )
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            runCatching { repository.refresh() }
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(isRefreshing = false, stored = result.stored, error = null)
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            error = throwable.message ?: "Erreur inconnue lors de l'indexation",
                        )
                    }
                }
        }
    }

    fun onQueryChange(query: String) {
        _filters.update { it.copy(query = query) }
        _uiState.update { it.copy(query = query) }
    }

    fun setFavoritesOnly(enabled: Boolean) {
        _filters.update { it.copy(favoritesOnly = enabled) }
        _uiState.update { it.copy(favoritesOnly = enabled) }
    }

    fun clearFilters() {
        _filters.update { GalleryFilters() }
        _uiState.update {
            it.copy(
                query = "",
                favoritesOnly = false,
                folder = null,
                volume = null,
                category = null,
            )
        }
    }

    /** Un album ou une catégorie ouverts depuis Albums remplace la recherche textuelle. */
    private fun GalleryFilters.spec(): GallerySearchSpec =
        if (folder != null || category != null) GallerySearchSpec() else GallerySearch.parse(query)

    /** Le favori n'est jamais écrit dans MediaStore, seulement dans l'index chiffré. */
    fun toggleFavorite(item: MediaItem) {
        val favorite = !item.isLocalFavorite
        viewModelScope.launch {
            runCatching { repository.setFavorite(item, favorite) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            viewer = state.viewer?.let { viewer ->
                                viewer.copy(items = viewer.items.withFavorite(item.mediaStoreId, favorite))
                            },
                            selection = state.selection?.let { selection ->
                                selection.copy(items = selection.items.withFavorite(item.mediaStoreId, favorite))
                            },
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(error = throwable.message ?: "Impossible d'enregistrer le favori")
                    }
                }
        }
    }

    /** Ne remplace qu'une entrée : évite de recopier toute la visionneuse à chaque tap. */
    private fun List<MediaItem>.withFavorite(id: Long, favorite: Boolean): List<MediaItem> {
        val index = indexOfFirst { it.mediaStoreId == id }
        if (index < 0) return this
        return toMutableList().also { items ->
            items[index] = items[index].copy(isLocalFavorite = favorite)
        }
    }

    fun openViewer(item: MediaItem) {
        viewModelScope.launch {
            val filters = _filters.value
            val all = runCatching {
                repository.filteredItems(
                    spec = filters.spec(),
                    favoritesOnly = filters.favoritesOnly,
                    albumFolder = filters.folder,
                    albumVolume = filters.volume,
                    category = filters.category,
                )
            }.getOrDefault(emptyList())
            val source = if (all.isEmpty()) listOf(item) else all
            val index = source.indexOfFirst { it.mediaStoreId == item.mediaStoreId }
                .takeIf { it >= 0 } ?: 0
            _uiState.update { it.copy(viewer = ViewerUiState(items = source, initialIndex = index)) }
        }
    }

    fun closeViewer() {
        _uiState.update { it.copy(viewer = null) }
    }

    fun startSelection(item: MediaItem) {
        _uiState.update {
            it.copy(viewer = null, selection = SelectionUiState(listOf(item)))
        }
    }

    fun toggleSelected(item: MediaItem) {
        _uiState.update { state ->
            val current = state.selection ?: SelectionUiState(emptyList())
            val already = current.items.any { it.mediaStoreId == item.mediaStoreId }
            val next = if (already) {
                current.items.filterNot { it.mediaStoreId == item.mediaStoreId }
            } else {
                current.items + item
            }
            state.copy(selection = if (next.isEmpty()) null else SelectionUiState(next))
        }
    }

    fun selectAll() {
        viewModelScope.launch {
            val filters = _filters.value
            val all = runCatching {
                repository.filteredItems(
                    spec = filters.spec(),
                    favoritesOnly = filters.favoritesOnly,
                    albumFolder = filters.folder,
                    albumVolume = filters.volume,
                    category = filters.category,
                )
            }.getOrDefault(emptyList())
            if (all.isNotEmpty()) _uiState.update { it.copy(selection = SelectionUiState(all)) }
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selection = null) }
    }

    fun moveToVault(item: MediaItem) {
        if (busy()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(error = null, info = null, viewer = null, selection = null)
            }
            vaultRepository.prepareMove(item)
                .onSuccess { prepared ->
                    if (prepared.alreadyRemoved) {
                        runCatching { repository.refresh() }
                        _uiState.update {
                            it.copy(info = "« ${prepared.displayName} » est dans le coffre chiffré.")
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                pendingVaultMove = PendingVaultMoveUi(
                                    id = prepared.id,
                                    displayName = prepared.displayName,
                                    intentSender = prepared.intentSender,
                                ),
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            error = throwable.message ?: "Déplacement vers le coffre impossible",
                        )
                    }
                }
        }
    }

    fun finishVaultMove(granted: Boolean) {
        val pending = _uiState.value.pendingVaultMove ?: return
        viewModelScope.launch {
            runCatching { vaultRepository.finishMove(pending.id, granted) }
            runCatching { repository.refresh() }
            _uiState.update {
                it.copy(
                    pendingVaultMove = null,
                    info = if (granted) {
                        "« ${pending.displayName} » est dans le coffre chiffré."
                    } else {
                        "Déplacement annulé : le média reste dans la galerie."
                    },
                )
            }
        }
    }

    fun cancelVaultMove() {
        val pending = _uiState.value.pendingVaultMove ?: return
        viewModelScope.launch {
            runCatching { vaultRepository.cancelMove(pending.id) }
            _uiState.update {
                it.copy(
                    pendingVaultMove = null,
                    info = "Déplacement annulé : le média reste dans la galerie.",
                )
            }
        }
    }

    fun moveToTrash(item: MediaItem) {
        if (busy()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(error = null, info = null, viewer = null, selection = null)
            }
            trashRepository.prepareMove(item)
                .onSuccess { prepared ->
                    if (prepared.alreadyRemoved) {
                        runCatching { repository.refresh() }
                        _uiState.update {
                            it.copy(info = "« ${prepared.displayName} » est dans la corbeille.")
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                pendingTrashMove = PendingTrashMoveUi(
                                    id = prepared.id,
                                    displayName = prepared.displayName,
                                    intentSender = prepared.intentSender,
                                ),
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            error = throwable.message ?: "Déplacement vers la corbeille impossible",
                        )
                    }
                }
        }
    }

    fun finishTrashMove(granted: Boolean) {
        val pending = _uiState.value.pendingTrashMove ?: return
        viewModelScope.launch {
            runCatching { trashRepository.finishMove(pending.id, granted) }
            runCatching { repository.refresh() }
            _uiState.update {
                it.copy(
                    pendingTrashMove = null,
                    info = if (granted) {
                        "« ${pending.displayName} » est dans la corbeille."
                    } else {
                        "Déplacement annulé : le média reste dans la galerie."
                    },
                )
            }
        }
    }

    fun cancelTrashMove() {
        val pending = _uiState.value.pendingTrashMove ?: return
        viewModelScope.launch {
            runCatching { trashRepository.cancelMove(pending.id) }
            _uiState.update {
                it.copy(
                    pendingTrashMove = null,
                    info = "Déplacement annulé : le média reste dans la galerie.",
                )
            }
        }
    }

    fun moveSelectionToVault() {
        val items = _uiState.value.selection?.items.orEmpty()
        if (items.isEmpty() || busy()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(error = null, info = null, viewer = null, selection = null)
            }
            vaultRepository.prepareMoveBatch(items)
                .onSuccess { prepared ->
                    if (prepared.alreadyRemoved) {
                        runCatching { repository.refresh() }
                        _uiState.update {
                            it.copy(info = "${prepared.count} média(s) dans le coffre chiffré.")
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                pendingVaultBatch = PendingBatchMoveUi(
                                    id = prepared.id,
                                    count = prepared.count,
                                    intentSender = prepared.intentSender,
                                ),
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            error = throwable.message ?: "Déplacement groupé vers le coffre impossible",
                        )
                    }
                }
        }
    }

    fun finishVaultBatchMove(granted: Boolean) {
        val pending = _uiState.value.pendingVaultBatch ?: return
        viewModelScope.launch {
            runCatching { vaultRepository.finishMoveBatch(pending.id, granted) }
            runCatching { repository.refresh() }
            _uiState.update {
                it.copy(
                    pendingVaultBatch = null,
                    info = if (granted) {
                        "${pending.count} média(s) dans le coffre chiffré."
                    } else {
                        "Déplacement annulé : les médias restent dans la galerie."
                    },
                )
            }
        }
    }

    fun cancelVaultBatchMove() {
        val pending = _uiState.value.pendingVaultBatch ?: return
        viewModelScope.launch {
            runCatching { vaultRepository.cancelMoveBatch(pending.id) }
            _uiState.update {
                it.copy(
                    pendingVaultBatch = null,
                    info = "Déplacement annulé : les médias restent dans la galerie.",
                )
            }
        }
    }

    fun moveSelectionToTrash() {
        val items = _uiState.value.selection?.items.orEmpty()
        if (items.isEmpty() || busy()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(error = null, info = null, viewer = null, selection = null)
            }
            trashRepository.prepareMoveBatch(items)
                .onSuccess { prepared ->
                    if (prepared.alreadyRemoved) {
                        runCatching { repository.refresh() }
                        _uiState.update {
                            it.copy(info = "${prepared.count} média(s) dans la corbeille.")
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                pendingTrashBatch = PendingBatchMoveUi(
                                    id = prepared.id,
                                    count = prepared.count,
                                    intentSender = prepared.intentSender,
                                ),
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            error = throwable.message ?: "Déplacement groupé vers la corbeille impossible",
                        )
                    }
                }
        }
    }

    fun finishTrashBatchMove(granted: Boolean) {
        val pending = _uiState.value.pendingTrashBatch ?: return
        viewModelScope.launch {
            runCatching { trashRepository.finishMoveBatch(pending.id, granted) }
            runCatching { repository.refresh() }
            _uiState.update {
                it.copy(
                    pendingTrashBatch = null,
                    info = if (granted) {
                        "${pending.count} média(s) dans la corbeille."
                    } else {
                        "Déplacement annulé : les médias restent dans la galerie."
                    },
                )
            }
        }
    }

    fun cancelTrashBatchMove() {
        val pending = _uiState.value.pendingTrashBatch ?: return
        viewModelScope.launch {
            runCatching { trashRepository.cancelMoveBatch(pending.id) }
            _uiState.update {
                it.copy(
                    pendingTrashBatch = null,
                    info = "Déplacement annulé : les médias restent dans la galerie.",
                )
            }
        }
    }

    fun exportCopies(treeUri: Uri?) {
        if (treeUri == null) {
            _uiState.update { it.copy(error = "Aucun dossier de destination choisi") }
            return
        }
        val items = _uiState.value.selection?.items.orEmpty()
        if (items.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(error = null, info = null, viewer = null, selection = null)
            }
            CopyExporter.copyToTree(application, treeUri, items)
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(
                            info = "$count copie(s) exportée(s). Les originaux n'ont pas été modifiés.",
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(error = throwable.message ?: "Export impossible")
                    }
                }
        }
    }

    fun shareSelection(): List<MediaItem> {
        val items = _uiState.value.selection?.items.orEmpty()
        if (items.isNotEmpty()) _uiState.update { it.copy(viewer = null) }
        return items
    }

    fun dismissInfo() {
        _uiState.update { it.copy(info = null) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(error = message) }
    }

    private fun busy(): Boolean = _uiState.value.let {
        it.pendingVaultMove != null || it.pendingTrashMove != null ||
            it.pendingVaultBatch != null || it.pendingTrashBatch != null
    }
}

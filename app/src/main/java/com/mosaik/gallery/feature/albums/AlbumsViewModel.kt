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
package com.mosaik.gallery.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.domain.gallery.Album
import com.mosaik.gallery.domain.gallery.VirtualAlbum
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val virtualAlbums: List<VirtualAlbum> = emptyList(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

/** Les albums sont calculés depuis l'index chiffré, sans réseau ni permission supplémentaire. */
class AlbumsViewModel(
    private val repository: MediaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumsUiState())
    val uiState: StateFlow<AlbumsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            runCatching {
                val nowSeconds = System.currentTimeMillis() / 1_000L
                repository.albums() to repository.virtualAlbums(nowSeconds)
            }
                .onSuccess { (albums, virtualAlbums) ->
                    _uiState.update {
                        it.copy(
                            albums = albums,
                            virtualAlbums = virtualAlbums,
                            isRefreshing = false,
                            error = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            error = throwable.message ?: "Impossible de lire les albums",
                        )
                    }
                }
        }
    }
}

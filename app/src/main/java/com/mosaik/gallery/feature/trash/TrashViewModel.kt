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
package com.mosaik.gallery.feature.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.data.trash.TrashItem
import com.mosaik.gallery.data.trash.TrashRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class TrashUiState(
    val status: String,
    val confirmDeleteId: String? = null,
)

/** État de l'écran corbeille : aucun verrouillage n'est demandé ici. */
class TrashViewModel(
    private val repository: TrashRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val items: StateFlow<List<TrashItem>> = repository.items

    private val _uiState = MutableStateFlow(
        TrashUiState(
            status = repository.loadError?.let { "Index de la corbeille illisible : $it" }
                ?: "Médias conservés dans le stockage privé de Mosaïk. L'index est chiffré localement.",
        ),
    )
    val uiState: StateFlow<TrashUiState> = _uiState.asStateFlow()

    fun previewFile(item: TrashItem): File? = runCatching { repository.file(item) }.getOrNull()

    fun askDelete(id: String) {
        _uiState.value = _uiState.value.copy(confirmDeleteId = id)
    }

    fun cancelDelete() {
        _uiState.value = _uiState.value.copy(confirmDeleteId = null)
    }

    fun restore(id: String) {
        viewModelScope.launch {
            repository.restore(id)
                .onSuccess {
                    runCatching { mediaRepository.refresh() }
                    _uiState.value = _uiState.value.copy(
                        status = "Média restauré dans la galerie et retiré de la corbeille.",
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        status = "Restauration impossible : ${error.message}",
                    )
                }
        }
    }

    fun deletePermanently(id: String) {
        viewModelScope.launch {
            repository.deletePermanently(id)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        confirmDeleteId = null,
                        status = "Média supprimé définitivement de la corbeille.",
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        confirmDeleteId = null,
                        status = "Suppression impossible : ${error.message}",
                    )
                }
        }
    }
}

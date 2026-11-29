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
package com.mosaik.gallery.feature.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.vault.VaultItem
import com.mosaik.gallery.data.vault.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class VaultUiState(
    val unlocked: Boolean = false,
    val status: String = "Coffre verrouillé. PIN ou biométrie requis.",
    val confirmDeleteId: String? = null,
)

/** État de l'écran coffre : le déverrouillage est demandé ici, pas sur Personnes. */
class VaultViewModel(private val repository: VaultRepository) : ViewModel() {

    val items: StateFlow<List<VaultItem>> = repository.items

    private val _uiState = MutableStateFlow(
        VaultUiState(
            status = repository.loadError?.let { "Index du coffre illisible : $it" }
                ?: "Coffre verrouillé. PIN ou biométrie requis.",
        ),
    )
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    /**
     * Le prompt du PIN système met l'application en arrière-plan : sans ce drapeau,
     * le verrou automatique ON_STOP annulerait le déverrouillage au retour.
     */
    private var authenticationPending = false

    fun reportAuthProblem(message: String) {
        _uiState.value = _uiState.value.copy(status = message)
    }

    fun beginAuthentication() {
        authenticationPending = true
    }

    fun cancelAuthentication() {
        authenticationPending = false
    }

    fun markUnlocked() {
        authenticationPending = false
        _uiState.value = _uiState.value.copy(
            unlocked = true,
            status = "Coffre déverrouillé. Les aperçus déchiffrés sont effacés à la fermeture.",
        )
    }

    fun lock(force: Boolean = false) {
        if (authenticationPending && !force) return
        repository.clearPreviewCache()
        _uiState.value = _uiState.value.copy(
            unlocked = false,
            confirmDeleteId = null,
            status = "Coffre verrouillé. PIN ou biométrie requis.",
        )
    }

    override fun onCleared() {
        authenticationPending = false
        lock(force = true)
        super.onCleared()
    }

    fun askDelete(id: String) {
        _uiState.value = _uiState.value.copy(confirmDeleteId = id)
    }

    fun cancelDelete() {
        _uiState.value = _uiState.value.copy(confirmDeleteId = null)
    }

    fun previewFile(item: VaultItem): File? = runCatching { repository.previewFile(item) }
        .getOrNull()

    fun restore(id: String) {
        viewModelScope.launch {
            repository.restore(id)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        status = "Média restauré dans la galerie et retiré du coffre.",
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
                        status = "Média supprimé définitivement du coffre.",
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

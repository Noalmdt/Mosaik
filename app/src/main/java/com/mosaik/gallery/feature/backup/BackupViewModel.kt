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
package com.mosaik.gallery.feature.backup

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.backup.BackupArchive
import com.mosaik.gallery.data.backup.BackupCategory
import com.mosaik.gallery.data.backup.BackupSelection
import com.mosaik.gallery.data.backup.RestoreResult
import com.mosaik.gallery.domain.saf.SafAccessOperation
import com.mosaik.gallery.domain.saf.SafAccessPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class BackupMode { SAVE, RESTORE }

data class BackupUiState(
    val mode: BackupMode = BackupMode.SAVE,
    val selection: BackupSelection = BackupSelection.ALL,
    val password: String = "",
    val outputUri: Uri? = null,
    val inputUri: Uri? = null,
    val busy: Boolean = false,
    val progress: String = "",
    val message: String? = null,
    val error: String? = null,
    val result: RestoreResult? = null,
)

/** Pilote la sauvegarde restauratrice : aucun réseau, aucun mot de passe conservé. */
class BackupViewModel(
    private val application: Application,
    private val archive: BackupArchive,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun setMode(mode: BackupMode) {
        _uiState.value = _uiState.value.copy(
            mode = mode,
            message = null,
            error = null,
            progress = "",
            result = null,
        )
    }

    fun setCategory(category: BackupCategory, checked: Boolean) {
        _uiState.value = _uiState.value.copy(
            selection = _uiState.value.selection.with(category, checked),
            message = null,
            error = null,
        )
    }

    fun setPassword(password: String) {
        _uiState.value = _uiState.value.copy(password = password, error = null)
    }

    fun setOutput(uri: Uri?) {
        keepPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        _uiState.value = _uiState.value.copy(outputUri = uri, error = null)
    }

    fun setInput(uri: Uri?) {
        keepPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        _uiState.value = _uiState.value.copy(inputUri = uri, error = null, result = null)
    }

    fun save() = runCatchingAction { state ->
        val uri = state.outputUri
            ?: throw IllegalStateException("Choisis d'abord le dossier de sauvegarde")
        require(state.password.isNotBlank()) { "Choisis un mot de passe" }
        val password = state.password.toCharArray()
        try {
            val output = try {
                application.contentResolver.openOutputStream(uri, "w")
                    ?: throw IllegalStateException("Dossier de sauvegarde inaccessible")
            } catch (error: Exception) {
                throw SafAccessPolicy.wrap(SafAccessOperation.BACKUP_SAVE, error)
            }
            output.use { stream ->
                val count = try {
                    archive.export(stream, password, state.selection) { progress ->
                        _uiState.value = _uiState.value.copy(progress = progress)
                    }
                } catch (error: Exception) {
                    throw SafAccessPolicy.wrap(SafAccessOperation.BACKUP_SAVE, error)
                }
                "Sauvegarde terminée : $count fichier(s) protégé(s) par le mot de passe."
            }
        } finally {
            password.fill('\u0000')
        }
    }

    fun restore() = runCatchingAction { state ->
        val uri = state.inputUri
            ?: throw IllegalStateException("Choisis d'abord le fichier de sauvegarde")
        require(state.password.isNotBlank()) { "Saisis le mot de passe de la sauvegarde" }
        val password = state.password.toCharArray()
        try {
            val input = try {
                application.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Sauvegarde illisible")
            } catch (error: Exception) {
                throw SafAccessPolicy.wrap(SafAccessOperation.BACKUP_RESTORE, error)
            }
            input.use { stream ->
                val result = try {
                    archive.restore(stream, password, state.selection) { progress ->
                        _uiState.value = _uiState.value.copy(progress = progress)
                    }
                } catch (error: Exception) {
                    throw SafAccessPolicy.wrap(SafAccessOperation.BACKUP_RESTORE, error)
                }
                _uiState.value = _uiState.value.copy(result = result)
                summary(result)
            }
        } finally {
            password.fill('\u0000')
        }
    }

    private fun runCatchingAction(action: suspend (BackupUiState) -> String?) {
        if (_uiState.value.busy) return
        _uiState.value = _uiState.value.copy(busy = true, error = null, message = null)
        viewModelScope.launch {
            val message = try {
                action(_uiState.value)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Opération impossible",
                )
                null
            } finally {
                _uiState.value = _uiState.value.copy(busy = false, progress = "")
            }
            if (message != null) {
                _uiState.value = _uiState.value.copy(message = message)
            }
        }
    }

    private fun summary(result: RestoreResult): String = buildString {
        append("Restauration terminée : ")
        append(result.mediaRestored).append(" média(s) restauré(s)")
        if (result.mediaSkipped > 0) append(", ").append(result.mediaSkipped).append(" déjà présents")
        append(", ").append(result.vaultRestored).append(" média(s) du coffre")
        append(", ").append(result.trashRestored).append(" média(s) de la corbeille")
        append(", ").append(result.peopleRestored).append(" sauvegarde(s) de visages")
        append('.')
    }

    private fun keepPermission(uri: Uri?, flags: Int) {
        if (uri == null) return
        runCatching {
            application.contentResolver.takePersistableUriPermission(uri, flags)
        }
    }
}

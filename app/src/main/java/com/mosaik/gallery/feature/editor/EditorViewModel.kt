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
package com.mosaik.gallery.feature.editor

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.editor.EditStore
import com.mosaik.gallery.data.editor.ExportFormat
import com.mosaik.gallery.data.editor.ImageEditor
import com.mosaik.gallery.domain.editor.EditHistory
import com.mosaik.gallery.domain.editor.EditMath
import com.mosaik.gallery.domain.editor.EditParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorTarget(val mediaId: Long, val uri: Uri)

data class EditorUiState(
    val mediaId: Long = 0L,
    val history: EditHistory = EditHistory(),
    val preview: Bitmap? = null,
    val format: ExportFormat = ExportFormat.JPEG,
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val ready: Boolean = false,
)

/** Éditeur non destructif : l'original n'est jamais ouvert en écriture. */
class EditorViewModel(
    private val application: Application,
    private val store: EditStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var target: EditorTarget? = null
    private var sliderBase: EditParams? = null
    private var previewJob: Job? = null

    fun setTarget(target: EditorTarget) {
        if (this.target?.mediaId == target.mediaId) return
        this.target = target
        viewModelScope.launch(Dispatchers.IO) {
            val saved = store.load(target.mediaId)
            _uiState.value = _uiState.value.copy(
                mediaId = target.mediaId,
                history = EditHistory(present = saved),
                ready = true,
                error = null,
                message = null,
                preview = null,
            )
        }
    }

    fun renderPreview() {
        val current = target ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            val params = _uiState.value.history.present
            runCatching {
                withContext(Dispatchers.Default) {
                    val source = ImageEditor.load(application, current.uri, MAX_PREVIEW_DIMENSION)
                    ImageEditor.apply(params, source)
                }
            }.onSuccess { bitmap ->
                _uiState.value = _uiState.value.copy(preview = bitmap, error = null)
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Aperçu impossible",
                )
            }
        }
    }

    fun beginSlider() {
        if (sliderBase == null) sliderBase = _uiState.value.history.present
    }

    fun previewSlider(transform: (EditParams) -> EditParams) {
        val history = _uiState.value.history
        _uiState.value = _uiState.value.copy(
            history = history.copy(present = EditMath.normalize(transform(history.present))),
        )
    }

    fun commitSlider() {
        val base = sliderBase ?: return
        sliderBase = null
        updateHistory { it.pushFrom(base) }
    }

    fun change(transform: (EditParams) -> EditParams) {
        updateHistory { it.push(transform(it.present)) }
    }

    fun undo() = updateHistory { it.undo() }

    fun redo() = updateHistory { it.redo() }

    fun reset() {
        sliderBase = null
        updateHistory { it.push(EditParams.DEFAULT) }
    }

    fun setFormat(format: ExportFormat) {
        _uiState.value = _uiState.value.copy(format = format)
    }

    fun export(outputUri: Uri?) {
        val current = target
        if (current == null) {
            _uiState.value = _uiState.value.copy(error = "Aucun média à exporter")
            return
        }
        if (outputUri == null) {
            _uiState.value = _uiState.value.copy(error = "Aucun fichier de destination choisi")
            return
        }
        if (_uiState.value.busy) return
        _uiState.value = _uiState.value.copy(busy = true, error = null, message = null)
        viewModelScope.launch {
            val state = _uiState.value
            runCatching {
                application.contentResolver.openOutputStream(outputUri, "w").use { output ->
                    if (output == null) error("Dossier de destination inaccessible")
                    ImageEditor.export(
                        application,
                        current.uri,
                        state.history.present,
                        state.format,
                        output,
                    )
                }
                withContext(Dispatchers.IO) {
                    store.save(current.mediaId, state.history.present)
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Export impossible",
                )
            }.onSuccess {
                _uiState.value = _uiState.value.copy(
                    message = "Copie exportée. L'original n'a pas été modifié.",
                )
            }
            _uiState.value = _uiState.value.copy(busy = false)
        }
    }

    private fun updateHistory(transform: (EditHistory) -> EditHistory) {
        val next = transform(_uiState.value.history)
        _uiState.value = _uiState.value.copy(history = next, error = null, message = null)
        val current = target ?: return
        viewModelScope.launch(Dispatchers.IO) {
            store.save(current.mediaId, next.present)
        }
    }

    private companion object {
        const val MAX_PREVIEW_DIMENSION = 1400
    }
}

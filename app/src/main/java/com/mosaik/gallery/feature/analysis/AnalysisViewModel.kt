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
package com.mosaik.gallery.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.ai.AnalysisRunResult
import com.mosaik.gallery.data.ai.DEFAULT_ANALYSIS_MAX_PER_PASS
import com.mosaik.gallery.data.ai.LocalAnalysisIndexer
import com.mosaik.gallery.data.ai.SecureAnalysisStore
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.domain.ai.AutoTags
import com.mosaik.gallery.domain.ai.ContentFingerprint
import com.mosaik.gallery.domain.ai.MediaFingerprint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Suggestion affichée dans l'écran Analyse ; aucune action n'est automatique. */
data class AnalysisItemUi(
    val mediaId: Long,
    val uri: String,
    val labels: List<String>,
    val tags: List<String>,
)

data class DuplicateGroupUi(
    val id: String,
    val mediaIds: List<Long>,
    val exact: Boolean,
    val keptMediaId: Long?,
)

data class AnalysisUiState(
    val isRunning: Boolean = false,
    val status: String = "Analyse à la demande. Aucune donnée n'est envoyée hors de l'appareil.",
    val scanned: Int = 0,
    val total: Int = 0,
    val maxPerPass: Int = DEFAULT_ANALYSIS_MAX_PER_PASS,
    val items: List<AnalysisItemUi> = emptyList(),
    val qualityIssues: List<AnalysisItemUi> = emptyList(),
    val duplicateGroups: List<DuplicateGroupUi> = emptyList(),
    val tagCounts: List<Pair<String, Int>> = emptyList(),
)

class AnalysisViewModel(
    private val store: SecureAnalysisStore,
    private val indexer: LocalAnalysisIndexer,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalysisUiState())
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    @Volatile
    private var stopRequested = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            refreshFromStore()
        }
    }

    fun startAnalysis() {
        if (_uiState.value.isRunning) return
        stopRequested = false
        viewModelScope.launch {
            _uiState.update {
                it.copy(isRunning = true, status = "Préparation de l'analyse locale…", scanned = 0, total = 0)
            }
            val result = withContext(Dispatchers.IO) {
                val snapshot = store.load()
                val candidates = mediaRepository.allItems()
                    .filterNot { it.mediaStoreId in snapshot.scanned }
                    .take(snapshot.maxPerPass)
                _uiState.update {
                    it.copy(total = candidates.size, status = "Analyse de ${candidates.size} média(s)…")
                }
                if (candidates.isEmpty()) {
                    return@withContext Result.success(AnalysisRunResult(emptyList(), emptyList()))
                }
                indexer.analyze(
                    candidates = candidates,
                    onProgress = { scanned, total ->
                        _uiState.update {
                            it.copy(scanned = scanned, total = total)
                        }
                    },
                    isCancelled = { stopRequested },
                )
            }

            result.fold(
                onSuccess = { run ->
                    if (run.scanned.isNotEmpty() || run.items.isNotEmpty()) {
                        val current = store.load()
                        store.save(
                            current.copy(
                                scanned = current.scanned + run.scanned,
                                items = mergeItems(current.items, run.items),
                            ),
                        )
                    }
                    refreshFromStore(
                        status = if (stopRequested) {
                            "Analyse arrêtée. Les résultats déjà calculés sont conservés."
                        } else if (_uiState.value.total == 0) {
                            "Aucun nouveau média à analyser."
                        } else {
                            "Analyse terminée : ${run.scanned.size} média(s) examiné(s)."
                        },
                    )
                },
                onFailure = { exception ->
                    refreshFromStore(
                        status = "Analyse interrompue : ${exception.message ?: "erreur inconnue"}",
                    )
                },
            )
        }
    }

    fun stopAnalysis() {
        if (!_uiState.value.isRunning) return
        stopRequested = true
        _uiState.update { it.copy(status = "Arrêt demandé…") }
    }

    fun setMaxPerPass(value: Int) {
        if (_uiState.value.isRunning) return
        val capped = value.coerceIn(MIN_PER_PASS, MAX_PER_PASS)
        viewModelScope.launch(Dispatchers.IO) {
            val current = store.load()
            store.save(current.copy(maxPerPass = capped))
            _uiState.update { it.copy(maxPerPass = capped) }
        }
    }

    fun chooseDuplicate(groupId: String, mediaId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = store.load()
            if (groupId !in current.ignoredGroups) {
                store.save(
                    current.copy(duplicateChoices = current.duplicateChoices + (groupId to mediaId)),
                )
            }
            refreshFromStore(status = "Choix enregistré. Aucun média n'a été modifié.")
        }
    }

    fun ignoreDuplicate(groupId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = store.load()
            store.save(
                current.copy(
                    ignoredGroups = current.ignoredGroups + groupId,
                    duplicateChoices = current.duplicateChoices - groupId,
                ),
            )
            refreshFromStore(status = "Groupe ignoré. Aucun média n'a été modifié.")
        }
    }

    fun clearData() {
        if (_uiState.value.isRunning) return
        stopRequested = false
        viewModelScope.launch(Dispatchers.IO) {
            store.clear()
            refreshFromStore(status = "Données d'analyse supprimées de cet appareil.")
        }
    }

    private fun mergeItems(
        existing: List<com.mosaik.gallery.data.ai.AnalysisItemRecord>,
        fresh: List<com.mosaik.gallery.data.ai.AnalysisItemRecord>,
    ): List<com.mosaik.gallery.data.ai.AnalysisItemRecord> {
        val byId = existing.associateBy { it.mediaId }.toMutableMap()
        fresh.forEach { byId[it.mediaId] = it }
        return byId.values.toList()
    }

    private fun refreshFromStore(status: String? = null) {
        val snapshot = store.load()
        val fingerprints = snapshot.items
            .filter { it.contentHash.isNotEmpty() && it.perceptualHash != 0L }
            .map { MediaFingerprint(it.mediaId, it.contentHash, it.perceptualHash) }
        val groups = ContentFingerprint.groupDuplicates(fingerprints)
            .filterNot { it.id in snapshot.ignoredGroups }
        val exactIds = groups.filter { it.exact }.flatMap { it.mediaIds }.toSet()
        val similarIds = groups.filterNot { it.exact }.flatMap { it.mediaIds }.toSet()

        val items = snapshot.items.map { item ->
            val labels = mutableListOf<String>()
            labels.addAll(item.qualityLabels)
            if (item.mediaId in exactIds) labels += "Doublon exact"
            if (item.mediaId in similarIds) labels += "Image similaire"
            val tags = (item.tags + labels).distinct()
            AnalysisItemUi(item.mediaId, item.uri, labels, tags)
        }
        val issues = items.filter { it.labels.isNotEmpty() }
        val tagCounts = AutoTags.counts(items.map { it.tags })

        _uiState.update { state ->
            state.copy(
                status = status ?: state.status,
                isRunning = false,
                scanned = snapshot.scanned.size,
                maxPerPass = snapshot.maxPerPass,
                items = items,
                qualityIssues = issues,
                duplicateGroups = groups.map { group ->
                    DuplicateGroupUi(
                        id = group.id,
                        mediaIds = group.mediaIds,
                        exact = group.exact,
                        keptMediaId = snapshot.duplicateChoices[group.id],
                    )
                },
                tagCounts = tagCounts,
            )
        }
    }

    private companion object {
        const val MIN_PER_PASS = 10
        const val MAX_PER_PASS = 200
    }
}

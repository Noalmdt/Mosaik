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
package com.mosaik.gallery.feature.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.faces.FaceDataSnapshot
import com.mosaik.gallery.data.faces.FaceIndexResult
import com.mosaik.gallery.data.faces.FaceIndexer
import com.mosaik.gallery.data.faces.SecureFaceStore
import com.mosaik.gallery.data.settings.SettingsDataStore
import com.mosaik.gallery.domain.face.FaceClustering
import com.mosaik.gallery.domain.face.FaceEmbedding
import com.mosaik.gallery.domain.face.FaceRect
import com.mosaik.gallery.domain.face.PersonCluster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PersonUiModel(
    val id: String,
    val name: String,
    val faceCount: Int,
    val representativeUri: String?,
    val representativeBox: FaceRect = FaceRect.FULL,
)

data class FaceUiModel(
    val id: String,
    val mediaUri: String,
    val indexInPhoto: Int,
    val box: FaceRect = FaceRect.FULL,
)

data class PeopleUiState(
    val isRunning: Boolean = false,
    val status: String = "Données faciales chiffrées localement.",
    val people: List<PersonUiModel> = emptyList(),
    val faces: List<FaceUiModel> = emptyList(),
    val query: String = "",
    val selectedClusterId: String? = null,
    val renameClusterId: String? = null,
    val mergeSourceId: String? = null,
    val confirmDeleteClusterId: String? = null,
    val confirmDeleteAll: Boolean = false,
    val scannedPhotos: Int = 0,
    val totalPhotos: Int = 0,
    val autoAnalysis: Boolean = false,
)

/** Filtre les personnes par nom saisi, sans toucher aux données chiffrées. */
internal fun filterPeople(people: List<PersonUiModel>, query: String): List<PersonUiModel> {
    val cleaned = query.trim()
    if (cleaned.isEmpty()) return people
    return people.filter { it.name.contains(cleaned, ignoreCase = true) }
}

/** Gestion locale des personnes, avec stockage chiffré au repos et corrections manuelles. */
class PeopleViewModel(
    private val store: SecureFaceStore,
    private val indexer: FaceIndexer,
    private val settings: SettingsDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PeopleUiState())
    val uiState: StateFlow<PeopleUiState> = _uiState.asStateFlow()

    private var embeddings: List<FaceEmbedding> = emptyList()
    private var clusters: List<PersonCluster> = emptyList()
    private var scannedUris: Set<String> = emptySet()
    private var stopRequested = false

    init {
        try {
            val snapshot = store.load()
            embeddings = snapshot.embeddings
            clusters = snapshot.clusters
            // Les photos déjà pourvues d'un visage sont considérées comme testées,
            // même si elles proviennent d'une version antérieure sans liste dédiée.
            scannedUris = runCatching { store.loadScannedUris() }.getOrDefault(emptySet()) +
                snapshot.embeddings.map { it.mediaUri }.toSet()
            refreshUi(
                status = "Données faciales chiffrées localement. " +
                    "Aucune donnée ne quitte cet appareil.",
            )
        } catch (exception: Exception) {
            _uiState.value = _uiState.value.copy(
                status = "Données faciales illisibles : ${exception.message}",
            )
        }

        // Le réglage est désactivé par défaut. S'il est activé, l'analyse des
        // photos pas encore testées démarre dès l'ouverture de cette page.
        viewModelScope.launch {
            settings.faceAutoAnalysis.collect { enabled ->
                _uiState.value = _uiState.value.copy(autoAnalysis = enabled)
                if (enabled && !_uiState.value.isRunning) startAnalysis(auto = true)
            }
        }
    }

    fun selectCluster(clusterId: String?) {
        _uiState.value = _uiState.value.copy(
            selectedClusterId = if (_uiState.value.selectedClusterId == clusterId) null else clusterId,
        )
    }

    fun startRename(clusterId: String) {
        _uiState.value = _uiState.value.copy(renameClusterId = clusterId)
    }

    fun cancelRename() {
        _uiState.value = _uiState.value.copy(renameClusterId = null)
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
    }

    fun startMerge(clusterId: String) {
        _uiState.value = _uiState.value.copy(mergeSourceId = clusterId)
    }

    fun cancelMerge() {
        _uiState.value = _uiState.value.copy(mergeSourceId = null)
    }

    fun askDeleteCluster(clusterId: String) {
        _uiState.value = _uiState.value.copy(confirmDeleteClusterId = clusterId)
    }

    fun cancelDeleteCluster() {
        _uiState.value = _uiState.value.copy(confirmDeleteClusterId = null)
    }

    fun askDeleteAll() {
        _uiState.value = _uiState.value.copy(confirmDeleteAll = true)
    }

    fun cancelDeleteAll() {
        _uiState.value = _uiState.value.copy(confirmDeleteAll = false)
    }

    /** Bouton unique : analyse toutes les photos qui n'ont pas encore été testées. */
    fun analyzeUntestedPhotos() = startAnalysis(auto = false)

    /** Arrêt propre : les photos déjà traitées sont conservées et sauvegardées. */
    fun stopAnalysis() {
        if (!_uiState.value.isRunning || stopRequested) return
        stopRequested = true
        _uiState.value = _uiState.value.copy(status = "Arrêt en cours…")
    }

    private fun startAnalysis(auto: Boolean) {
        if (_uiState.value.isRunning) return
        stopRequested = false
        _uiState.value = _uiState.value.copy(
            isRunning = true,
            scannedPhotos = 0,
            totalPhotos = 0,
            status = if (auto) {
                "Analyse automatique : recherche des photos pas encore testées…"
            } else {
                "Analyse locale : recherche des photos pas encore testées…"
            },
        )

        viewModelScope.launch {
            val alreadyIndexed = scannedUris + embeddings.map { it.mediaUri }.toSet()
            val result = withContext(Dispatchers.IO) {
                indexer.index(
                    limit = null,
                    alreadyIndexedUris = alreadyIndexed,
                    onProgress = { scanned, total ->
                        _uiState.value = _uiState.value.copy(
                            scannedPhotos = scanned,
                            totalPhotos = total,
                        )
                    },
                    isCancelled = { stopRequested },
                )
            }
            result.fold(
                onSuccess = { summary ->
                    embeddings = embeddings + summary.embeddings
                    clusters = FaceClustering.cluster(embeddings)
                    scannedUris = scannedUris + summary.scannedUris
                    val saved = runCatching {
                        persist()
                        store.saveScannedUris(scannedUris)
                    }
                    val stopped = stopRequested
                    _uiState.value = _uiState.value.copy(
                        isRunning = false,
                        status = statusFor(summary, saved, auto, stopped),
                        scannedPhotos = summary.photosScanned,
                        totalPhotos = summary.photosScanned + summary.photosAlreadyIndexed,
                    )
                    refreshUi()
                    stopRequested = false
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isRunning = false,
                        status = "Erreur d'analyse : ${error.message}",
                    )
                    stopRequested = false
                },
            )
        }
    }

    private fun statusFor(
        summary: FaceIndexResult,
        saved: Result<Unit>,
        auto: Boolean,
        stopped: Boolean,
    ): String {
        if (saved.isFailure) {
            return "Analyse terminée mais sauvegarde impossible : " +
                "${saved.exceptionOrNull()?.message}"
        }
        val counts = "${summary.photosScanned} photo(s) testée(s), " +
            "${summary.facesAdded} visage(s) ajouté(s), " +
            "${summary.photosAlreadyIndexed} déjà testée(s), ${summary.durationMs} ms."
        return when {
            stopped -> "Analyse arrêtée. Les résultats déjà obtenus sont enregistrés. $counts"
            auto -> "Analyse automatique terminée. $counts"
            else -> counts
        }
    }

    fun rename(clusterId: String, name: String) {
        val cleaned = name.trim()
        clusters = clusters.map { cluster ->
            if (cluster.id == clusterId) {
                cluster.copy(displayName = cleaned.ifEmpty { null })
            } else {
                cluster
            }
        }
        persistAndRefresh("Nom mis à jour.")
    }

    fun reassign(embeddingId: String, targetClusterId: String) {
        clusters = FaceClustering.reassign(clusters, embeddingId, targetClusterId)
        persistAndRefresh("Visage déplacé.")
    }

    fun merge(sourceClusterId: String, targetClusterId: String) {
        if (sourceClusterId == targetClusterId) return
        clusters = FaceClustering.merge(clusters, sourceClusterId, targetClusterId)
        persistAndRefresh("Personnes fusionnées.")
    }

    fun deleteCluster(clusterId: String) {
        val removedIds = clusters.firstOrNull { it.id == clusterId }?.embeddingIds?.toSet()
            ?: return
        embeddings = embeddings.filterNot { it.id in removedIds }
        clusters = clusters
            .filterNot { it.id == clusterId }
            .mapNotNull { cluster ->
                val remaining = cluster.embeddingIds.filterNot { it in removedIds }
                if (remaining.isEmpty()) {
                    null
                } else {
                    cluster.copy(
                        embeddingIds = remaining,
                        representativeEmbeddingId = remaining.first(),
                    )
                }
            }
        _uiState.value = _uiState.value.copy(
            confirmDeleteClusterId = null,
            selectedClusterId = null,
            renameClusterId = null,
            mergeSourceId = null,
        )
        persistAndRefresh("Personne et ses données faciales supprimées.")
    }

    fun deleteAll() {
        try {
            store.clear()
            embeddings = emptyList()
            clusters = emptyList()
            scannedUris = emptySet()
            _uiState.value = _uiState.value.copy(
                confirmDeleteAll = false,
                selectedClusterId = null,
                renameClusterId = null,
                mergeSourceId = null,
                scannedPhotos = 0,
                totalPhotos = 0,
            )
            refreshUi(status = "Toutes les données faciales ont été supprimées.")
        } catch (exception: Exception) {
            _uiState.value = _uiState.value.copy(
                confirmDeleteAll = false,
                status = "Suppression impossible : ${exception.message}",
            )
        }
    }

    fun facesFor(clusterId: String): List<FaceUiModel> {
        val ids = clusters.firstOrNull { it.id == clusterId }?.embeddingIds ?: return emptyList()
        return ids.mapNotNull { id -> embeddings.firstOrNull { it.id == id } }
            .map { embedding ->
                FaceUiModel(
                    id = embedding.id,
                    mediaUri = embedding.mediaUri,
                    indexInPhoto = embedding.faceIndex + 1,
                    box = embedding.box,
                )
            }
    }

    private fun persistAndRefresh(message: String) {
        val saved = runCatching { persist() }
        refreshUi(
            status = if (saved.isFailure) {
                "Modification impossible à sauvegarder : ${saved.exceptionOrNull()?.message}"
            } else {
                message
            },
        )
    }

    private fun persist() {
        store.save(FaceDataSnapshot(embeddings, clusters))
    }

    private fun refreshUi(status: String? = null) {
        val people = clusters.mapIndexed { index, cluster ->
            val representative = embeddings
                .firstOrNull { it.id == cluster.representativeEmbeddingId }
            PersonUiModel(
                id = cluster.id,
                name = cluster.displayName ?: "Personne ${index + 1}",
                faceCount = cluster.embeddingIds.size,
                representativeUri = representative?.mediaUri,
                representativeBox = representative?.box ?: FaceRect.FULL,
            )
        }
        val visibleFaces = embeddings.map { embedding ->
            FaceUiModel(
                id = embedding.id,
                mediaUri = embedding.mediaUri,
                indexInPhoto = embedding.faceIndex + 1,
                box = embedding.box,
            )
        }
        _uiState.value = _uiState.value.copy(
            people = people,
            faces = visibleFaces,
            status = status ?: _uiState.value.status,
        )
    }
}

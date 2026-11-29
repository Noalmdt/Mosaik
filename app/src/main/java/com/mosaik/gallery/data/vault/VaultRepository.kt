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
package com.mosaik.gallery.data.vault

import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.mosaik.gallery.data.mediastore.MediaVolumes
import com.mosaik.gallery.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Déplacement en attente de la confirmation système de suppression MediaStore. */
data class PreparedVaultMove(
    val id: String,
    val displayName: String,
    val intentSender: IntentSender?,
    val alreadyRemoved: Boolean,
)

/**
 * Orchestration locale du coffre : chiffrement, confirmation de suppression,
 * restauration et suppression définitive. Aucun réseau n'est utilisé.
 */
class VaultRepository(
    context: Context,
    private val deleter: MediaStoreDeleter,
) {
    private val app = context.applicationContext
    private val store = VaultStore(app)
    private val mutex = Mutex()
    private val pendingMoves = mutableMapOf<String, PendingVaultItem>()
    private val pendingBatches = mutableMapOf<String, List<PendingVaultItem>>()

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    val items: StateFlow<List<VaultItem>> = _items.asStateFlow()

    private var _loadError: String? = null
    val loadError: String? get() = _loadError

    init {
        val loaded = runCatching { store.load() }
        _loadError = loaded.exceptionOrNull()?.message
        val items = loaded.getOrDefault(emptyList())
        _items.value = items
        store.cleanupOrphans(items)
    }

    /** Chiffre le média puis demande (si nécessaire) la suppression à l'utilisateur. */
    suspend fun prepareMove(item: MediaItem): Result<PreparedVaultMove> =
        withContext(Dispatchers.IO) {
            runCatching {
                mutex.withLock {
                    val pending = store.prepare(item)
                    pendingMoves[pending.id] = pending

                    when (val outcome = deleter.delete(item.uri)) {
                        DeleteOutcome.Removed -> {
                            pendingMoves.remove(pending.id)
                            store.commit(pending)
                            reloadLocked()
                            PreparedVaultMove(
                                id = pending.id,
                                displayName = item.displayName,
                                intentSender = null,
                                alreadyRemoved = true,
                            )
                        }

                        is DeleteOutcome.NeedsConsent -> PreparedVaultMove(
                            id = pending.id,
                            displayName = item.displayName,
                            intentSender = outcome.intentSender,
                            alreadyRemoved = false,
                        )

                        is DeleteOutcome.Failed -> {
                            pendingMoves.remove(pending.id)
                            store.discard(pending.id)
                            throw IllegalStateException(outcome.message)
                        }
                    }
                }
            }
        }

    /** Appelé après la fenêtre système de suppression : valide ou annule le déplacement. */
    suspend fun finishMove(id: String, granted: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val pending = pendingMoves.remove(id) ?: return@withLock
            if (granted) {
                store.commit(pending)
            } else {
                store.discard(pending.id)
            }
            reloadLocked()
        }
    }

    suspend fun cancelMove(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val pending = pendingMoves.remove(id) ?: return@withLock
            store.discard(pending.id)
        }
    }

    /**
     * Chiffre toute la sélection avant de ne demander qu'une seule suppression
     * système. Si une copie échoue, aucune suppression n'est demandée et toutes
     * les copies déjà faites sont effacées.
     */
    suspend fun prepareMoveBatch(items: List<MediaItem>): Result<PreparedBatchMove> =
        withContext(Dispatchers.IO) {
            runCatching {
                mutex.withLock {
                    if (items.isEmpty()) throw IllegalStateException("Aucun média sélectionné")
                    val prepared = mutableListOf<PendingVaultItem>()
                    try {
                        items.forEach { prepared += store.prepare(it) }
                    } catch (exception: Exception) {
                        prepared.forEach { store.discard(it.id) }
                        throw exception
                    }

                    val batchId = UUID.randomUUID().toString()
                    when (val outcome = deleter.delete(items.map { it.uri })) {
                        DeleteOutcome.Removed -> {
                            prepared.forEach { store.commit(it) }
                            reloadLocked()
                            PreparedBatchMove(
                                id = batchId,
                                count = items.size,
                                intentSender = null,
                                alreadyRemoved = true,
                            )
                        }

                        is DeleteOutcome.NeedsConsent -> {
                            pendingBatches[batchId] = prepared
                            PreparedBatchMove(
                                id = batchId,
                                count = items.size,
                                intentSender = outcome.intentSender,
                                alreadyRemoved = false,
                            )
                        }

                        is DeleteOutcome.Failed -> {
                            prepared.forEach { store.discard(it.id) }
                            throw IllegalStateException(outcome.message)
                        }
                    }
                }
            }
        }

    /** Appelé après la fenêtre système : valide ou annule tout le groupe. */
    suspend fun finishMoveBatch(id: String, granted: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val batch = pendingBatches.remove(id) ?: return@withLock
            batch.forEach { pending ->
                if (granted) store.commit(pending) else store.discard(pending.id)
            }
            reloadLocked()
        }
    }

    suspend fun cancelMoveBatch(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val batch = pendingBatches.remove(id) ?: return@withLock
            batch.forEach { store.discard(it.id) }
        }
    }

    /** Réécrit le média dans MediaStore puis le retire du coffre. */
    suspend fun restore(id: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            mutex.withLock {
                val item = _items.value.firstOrNull { it.id == id }
                    ?: throw IllegalStateException("Média introuvable dans le coffre")
                val decoded = store.decryptedFile(item)
                val uri = insertIntoMediaStore(item, decoded)
                    ?: throw IllegalStateException("Impossible de recréer le média dans la galerie")
                store.delete(id)
                reloadLocked()
                uri
            }
        }
    }

    suspend fun deletePermanently(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            mutex.withLock {
                store.delete(id)
                reloadLocked()
            }
        }
    }

    fun previewFile(item: VaultItem): File = store.previewFile(item)

    fun decryptedFile(item: VaultItem): File = store.decryptedFile(item)

    fun clearPreviewCache() = store.clearPreviewCache()

    /** Recharge l'index après une restauration de sauvegarde. */
    suspend fun reload() = withContext(Dispatchers.IO) {
        mutex.withLock { reloadLocked() }
    }

    private fun reloadLocked() {
        _items.value = store.load()
    }

    private fun insertIntoMediaStore(item: VaultItem, file: File): Uri? {
        val resolver = app.contentResolver
        val isVideo = item.isVideo || item.mimeType.startsWith("video/")
        val name = restoreName(item)
        val folder = restoreFolder(item, isVideo)
        val collections = MediaVolumes.restoreCollections(isVideo, item.volumeName)

        for (collection in collections) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType.ifBlank { "application/octet-stream" })
                put(MediaStore.MediaColumns.SIZE, file.length())
                put(MediaStore.MediaColumns.WIDTH, item.width)
                put(MediaStore.MediaColumns.HEIGHT, item.height)
                if (isVideo) put(MediaStore.Video.Media.DURATION, item.durationMs)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val uri = try {
                resolver.insert(collection, values)
            } catch (_: Exception) {
                null
            } ?: continue

            try {
                resolver.openOutputStream(uri)?.use { output ->
                    file.inputStream().use { input -> input.copyTo(output, BUFFER_SIZE) }
                } ?: throw IllegalStateException("Flux de sortie MediaStore indisponible")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val pendingCleared = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(uri, pendingCleared, null, null)
                }
                return uri
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
            }
        }
        return null
    }

    private fun restoreFolder(item: VaultItem, isVideo: Boolean): String {
        val original = item.originalRelativePath.trim().trim('/')
        if (original.isNotBlank()) return original
        return if (isVideo) {
            "${Environment.DIRECTORY_MOVIES}/Mosaik"
        } else {
            "${Environment.DIRECTORY_PICTURES}/Mosaik"
        }
    }

    private fun restoreName(item: VaultItem): String {
        val base = item.displayName.ifBlank { "media" }
        return "mosaik_${System.currentTimeMillis()}_$base"
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

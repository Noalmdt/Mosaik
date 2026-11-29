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
package com.mosaik.gallery.data.trash

import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.mosaik.gallery.data.mediastore.MediaVolumes
import com.mosaik.gallery.data.vault.DeleteOutcome
import com.mosaik.gallery.data.vault.MediaStoreDeleter
import com.mosaik.gallery.data.vault.PreparedBatchMove
import com.mosaik.gallery.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** Déplacement en attente de la confirmation système de suppression MediaStore. */
data class PreparedTrashMove(
    val id: String,
    val displayName: String,
    val intentSender: IntentSender?,
    val alreadyRemoved: Boolean,
)

/**
 * Orchestration locale de la corbeille : copie vérifiée, confirmation système,
 * restauration et suppression définitive. Aucun réseau n'est utilisé.
 */
class TrashRepository(
    context: Context,
    private val deleter: MediaStoreDeleter,
) {
    private val app = context.applicationContext
    private val store = TrashStore(app)
    private val mutex = Mutex()
    private val pendingMoves = mutableMapOf<String, PendingTrashItem>()
    private val pendingBatches = mutableMapOf<String, List<PendingTrashItem>>()

    private val _items = MutableStateFlow<List<TrashItem>>(emptyList())
    val items: StateFlow<List<TrashItem>> = _items.asStateFlow()

    private var _loadError: String? = null
    val loadError: String? get() = _loadError

    init {
        val loaded = runCatching { store.load() }
        _loadError = loaded.exceptionOrNull()?.message
        val items = loaded.getOrDefault(emptyList())
        _items.value = items
        store.cleanupOrphans(items)
    }

    /**
     * Copie le média dans la corbeille puis demande la suppression à l'utilisateur.
     * L'entrée n'est ajoutée à l'index qu'après une suppression confirmée.
     */
    suspend fun prepareMove(item: MediaItem): Result<PreparedTrashMove> =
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
                            PreparedTrashMove(
                                id = pending.id,
                                displayName = item.displayName,
                                intentSender = null,
                                alreadyRemoved = true,
                            )
                        }

                        is DeleteOutcome.NeedsConsent -> PreparedTrashMove(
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

    /** Appelé après la fenêtre système : valide ou annule le déplacement. */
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
     * Copie toute la sélection puis ne demande qu'une seule suppression système.
     * Si une copie échoue, rien n'est supprimé et les copies partielles sont retirées.
     */
    suspend fun prepareMoveBatch(items: List<MediaItem>): Result<PreparedBatchMove> =
        withContext(Dispatchers.IO) {
            runCatching {
                mutex.withLock {
                    if (items.isEmpty()) throw IllegalStateException("Aucun média sélectionné")
                    val prepared = mutableListOf<PendingTrashItem>()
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

    /** Vérifie l'empreinte de la copie avant de la réécrire dans MediaStore. */
    suspend fun restore(id: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            mutex.withLock {
                val item = _items.value.firstOrNull { it.id == id }
                    ?: throw IllegalStateException("Média introuvable dans la corbeille")
                val file = store.file(item)
                if (!file.exists() || file.length() != item.sizeBytes) {
                    throw IllegalStateException("Copie incomplète : restauration annulée")
                }
                val actual = sha256Hex(file)
                if (actual != item.sha256) {
                    throw IllegalStateException("Copie modifiée : restauration annulée")
                }

                val uri = insertIntoMediaStore(item, file)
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

    fun file(item: TrashItem): File = store.file(item)

    /** Recharge l'index après une restauration de sauvegarde. */
    suspend fun reload() = withContext(Dispatchers.IO) {
        mutex.withLock { reloadLocked() }
    }

    private fun reloadLocked() {
        _items.value = store.load()
    }

    private fun insertIntoMediaStore(item: TrashItem, file: File): Uri? {
        val resolver = app.contentResolver
        val isVideo = item.isVideo || item.mimeType.startsWith("video/")
        val name = TrashPaths.restoreName(item.displayName, System.currentTimeMillis())
        val folder = TrashPaths.restoreFolder(item.originalRelativePath, isVideo)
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
                    resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null,
                    )
                }
                return uri
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
            }
        }
        return null
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

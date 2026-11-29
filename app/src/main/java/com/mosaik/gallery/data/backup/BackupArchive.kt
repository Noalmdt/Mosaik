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
package com.mosaik.gallery.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.mosaik.gallery.data.database.MediaDao
import com.mosaik.gallery.data.faces.SecureFaceStore
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.data.settings.SettingsDataStore
import com.mosaik.gallery.data.trash.TrashRepository
import com.mosaik.gallery.data.trash.TrashStore
import com.mosaik.gallery.data.vault.VaultRepository
import com.mosaik.gallery.data.vault.VaultStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** un média décrit dans la sauvegarde, avec son fichier relatif dans l'archive. */
data class ArchivedMedia(
    val file: String,
    val displayName: String,
    val mimeType: String,
    val relativePath: String,
    val sizeBytes: Long,
    val isFavorite: Boolean,
    val isVideo: Boolean,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
)

/** Résultat de la restauration des médias, avec les clés des favoris privés. */
private data class MediaRestoreCounts(
    val restored: Int,
    val skipped: Int,
    val favorites: List<Pair<String, Long>>,
)

/** Résultat d'une restauration, avec des compteurs vérifiables. */
data class RestoreResult(
    val mediaRestored: Int = 0,
    val mediaSkipped: Int = 0,
    val vaultRestored: Int = 0,
    val trashRestored: Int = 0,
    val peopleRestored: Int = 0,
    val settingsRestored: Boolean = false,
    val warnings: List<String> = emptyList(),
)

/**
 * Sauvegarde et restauration 100 % locales.
 *
 * Les fichiers sont regroupés dans un ZIP temporaire puis chiffrés avec le mot
 * de passe choisi par l'utilisateur. À la restauration, chaque entrée est
 * vérifiée par SHA-256 ; les données du coffre, des visages et de la corbeille
 * sont ensuite réencryptées avec les clés Keystore de l'appareil cible.
 */
class BackupArchive(
    context: Context,
    private val dao: MediaDao,
    private val settings: SettingsDataStore,
    private val mediaRepository: MediaRepository,
    private val vaultRepository: VaultRepository,
    private val trashRepository: TrashRepository,
    workDirectory: File? = null,
) {
    private val app = context.applicationContext
    private val faceStore = SecureFaceStore(app)
    private val vaultStore = VaultStore(app)
    private val trashStore = TrashStore(app)
    private val workDir = workDirectory ?: File(app.cacheDir, WORK_DIR)

    suspend fun export(
        output: OutputStream,
        password: CharArray,
        selection: BackupSelection,
        onProgress: (String) -> Unit = {},
    ): Int = withContext(Dispatchers.IO) {
        prepareWorkDir()
        val zipFile = File(workDir, "archive.zip")
        val entries = mutableListOf<BackupEntry>()

        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
                if (selection.isEnabled(BackupCategory.MEDIA) ||
                    selection.isEnabled(BackupCategory.FAVORITES)
                ) {
                    exportMedia(zip, entries, selection, onProgress)
                }
                if (selection.isEnabled(BackupCategory.ALBUMS)) {
                    addText(
                        zip, entries, "data/albums.json",
                        JSONObject().put("version", 1).put("albums", JSONArray()).toString(),
                        BackupCategory.ALBUMS,
                    )
                    onProgress("Albums : aucun album n'est géré dans cette version")
                }
                if (selection.isEnabled(BackupCategory.PEOPLE) && faceStore.exists()) {
                    addText(
                        zip, entries, "data/people.json", faceStore.exportJson(),
                        BackupCategory.PEOPLE,
                    )
                }
                if (selection.isEnabled(BackupCategory.VAULT)) {
                    exportVault(zip, entries, onProgress)
                }
                if (selection.isEnabled(BackupCategory.TRASH)) {
                    exportTrash(zip, entries, onProgress)
                }
                if (selection.isEnabled(BackupCategory.SETTINGS)) {
                    addText(
                        zip, entries, "data/settings.json", settings.exportJson(),
                        BackupCategory.SETTINGS,
                    )
                }

                val manifest = BackupManifest(
                    createdAt = System.currentTimeMillis(),
                    selection = selection,
                    entries = entries,
                )
                addText(zip, entries, BackupManifest.FILE_NAME, manifest.serialize(), BackupCategory.SETTINGS)
            }
            onProgress("Chiffrement avec le mot de passe…")
            BackupCrypto.encrypt(zipFile, output, password)
            entries.size
        } finally {
            vaultStore.clearPreviewCache()
            deleteRecursively(workDir)
        }
    }

    /** Restauration classique : les réglages et les visages sont remplacés. */
    suspend fun restore(
        input: InputStream,
        password: CharArray,
        selection: BackupSelection,
        onProgress: (String) -> Unit = {},
    ): RestoreResult = restoreInternal(input, password, selection, false, onProgress)

    /**
     * Restauration utilisée par la migration : fusion sans suppression.
     * Les réglages et les visages déjà présents sont conservés ; les médias,
     * le coffre et la corbeille sont ajoutés sans écraser l'existant.
     */
    suspend fun restoreForMigration(
        input: InputStream,
        password: CharArray,
        selection: BackupSelection,
        onProgress: (String) -> Unit = {},
    ): RestoreResult = restoreInternal(input, password, selection, true, onProgress)

    private suspend fun restoreInternal(
        input: InputStream,
        password: CharArray,
        selection: BackupSelection,
        preserveExisting: Boolean,
        onProgress: (String) -> Unit,
    ): RestoreResult = withContext(Dispatchers.IO) {
        prepareWorkDir()
        val zipFile = File(workDir, "restored.zip")
        val extracted = File(workDir, "extracted").apply { mkdirs() }

        try {
            onProgress("Vérification du mot de passe…")
            BackupCrypto.decrypt(input, zipFile, password)

            val manifest = readManifest(zipFile)
            onProgress("Vérification de ${manifest.entries.size} fichier(s)…")
            verifyAndExtract(zipFile, extracted, manifest)

            var result = RestoreResult()
            val warnings = mutableListOf<String>()

            if (selection.isEnabled(BackupCategory.SETTINGS)) {
                val file = textFile(extracted, "data/settings.json")
                if (file != null) {
                    if (preserveExisting) {
                        warnings += "Réglages locaux conservés : aucun réglage n'a été écrasé."
                    } else {
                        settings.importJson(file.readText(Charsets.UTF_8))
                        result = result.copy(settingsRestored = true)
                    }
                }
            }
            if (selection.isEnabled(BackupCategory.PEOPLE)) {
                val file = textFile(extracted, "data/people.json")
                if (file != null) {
                    if (preserveExisting && faceStore.exists()) {
                        warnings += "Visages locaux conservés : aucun groupe ni nom n'a été écrasé."
                    } else {
                        faceStore.importJson(file.readText(Charsets.UTF_8))
                        result = result.copy(peopleRestored = 1)
                    }
                }
            }
            if (selection.isEnabled(BackupCategory.VAULT)) {
                val file = textFile(extracted, "data/vault.json")
                if (file != null) {
                    vaultStore.importJson(
                        file.readText(Charsets.UTF_8),
                        File(extracted, "files/vault"),
                    )
                    vaultRepository.reload()
                    result = result.copy(vaultRestored = countItems(file.readText(Charsets.UTF_8)))
                }
            }
            if (selection.isEnabled(BackupCategory.TRASH)) {
                val file = textFile(extracted, "data/trash.json")
                if (file != null) {
                    trashStore.importJson(
                        file.readText(Charsets.UTF_8),
                        File(extracted, "files/trash"),
                    )
                    trashRepository.reload()
                    result = result.copy(trashRestored = countItems(file.readText(Charsets.UTF_8)))
                }
            }

            if (selection.isEnabled(BackupCategory.ALBUMS)) {
                warnings += "Les albums ne sont pas encore gérés dans cette version."
            }
            var favoriteKeys = emptyList<Pair<String, Long>>()
            if (selection.isEnabled(BackupCategory.MEDIA) ||
                selection.isEnabled(BackupCategory.FAVORITES)
            ) {
                val file = textFile(extracted, "data/media.json")
                if (file != null) {
                    val counts = restoreMedia(
                        file.readText(Charsets.UTF_8),
                        extracted,
                        selection,
                        onProgress,
                    )
                    favoriteKeys = counts.favorites
                    result = result.copy(
                        mediaRestored = counts.restored,
                        mediaSkipped = counts.skipped,
                    )
                }
            }

            mediaRepository.refresh()
            if (selection.isEnabled(BackupCategory.FAVORITES) && favoriteKeys.isNotEmpty()) {
                favoriteKeys.forEach { (name, size) ->
                    dao.idsForRestoredMedia(name, size).forEach { id ->
                        dao.setLocalFavorite(id, true)
                    }
                }
            }
            result.copy(warnings = warnings + result.warnings)
        } finally {
            deleteRecursively(workDir)
        }
    }

    private suspend fun exportMedia(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        selection: BackupSelection,
        onProgress: (String) -> Unit,
    ) {
        val items = dao.allItems().let { all ->
            if (!selection.isEnabled(BackupCategory.MEDIA) &&
                selection.isEnabled(BackupCategory.FAVORITES)
            ) {
                all.filter { it.isLocalFavorite }
            } else {
                all
            }
        }
        val archived = mutableListOf<ArchivedMedia>()
        items.forEachIndexed { index, item ->
            onProgress("Média ${index + 1}/${items.size}…")
            val name = "files/media/$index.bin"
            val source = app.contentResolver.openInputStream(Uri.parse(item.uriString))
                ?: throw IllegalStateException("Média illisible : ${item.displayName}")
            addStream(zip, entries, name, source, BackupCategory.MEDIA)
            archived += ArchivedMedia(
                file = name,
                displayName = item.displayName,
                mimeType = item.mimeType,
                relativePath = item.relativePath,
                sizeBytes = item.sizeBytes,
                isFavorite = item.isLocalFavorite,
                isVideo = item.isVideo,
                dateAddedSeconds = item.dateAddedSeconds,
                dateModifiedSeconds = item.dateModifiedSeconds,
                width = item.width,
                height = item.height,
                durationMs = item.durationMs,
            )
        }
        addText(zip, entries, "data/media.json", encodeMedia(archived), BackupCategory.MEDIA)
    }

    private fun exportVault(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        onProgress: (String) -> Unit,
    ) {
        val items = vaultStore.load()
        val plainDir = File(workDir, "vault").apply { mkdirs() }
        items.forEachIndexed { index, item ->
            onProgress("Coffre ${index + 1}/${items.size}…")
            val plain = File(plainDir, "${item.id}.bin")
            vaultStore.exportPlainFile(item, plain)
            addFile(zip, entries, "files/vault/${item.id}.bin", plain, BackupCategory.VAULT)
        }
        addText(zip, entries, "data/vault.json", vaultStore.exportJson(), BackupCategory.VAULT)
    }

    private fun exportTrash(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        onProgress: (String) -> Unit,
    ) {
        val items = trashStore.load()
        items.forEachIndexed { index, item ->
            onProgress("Corbeille ${index + 1}/${items.size}…")
            addFile(
                zip, entries, "files/trash/${item.storedName}",
                trashStore.file(item), BackupCategory.TRASH,
            )
        }
        addText(zip, entries, "data/trash.json", trashStore.exportJson(), BackupCategory.TRASH)
    }

    private fun addText(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        name: String,
        text: String,
        category: BackupCategory,
    ) {
        bytesOf(text.toByteArray(Charsets.UTF_8), name, category).let { (bytes, entry) ->
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
            entries += entry
        }
    }

    private fun addFile(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        name: String,
        file: File,
        category: BackupCategory,
    ) {
        zip.putNextEntry(ZipEntry(name))
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        FileInputStream(file).use { input ->
            DigestInputStream(input, digest).use { checked ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val count = checked.read(buffer)
                    if (count < 0) break
                    zip.write(buffer, 0, count)
                    size += count
                }
            }
        }
        zip.closeEntry()
        entries += BackupEntry(
            path = name,
            category = category,
            sha256 = digest.digest().toHex(),
            size = size,
        )
    }

    private fun addStream(
        zip: ZipOutputStream,
        entries: MutableList<BackupEntry>,
        name: String,
        input: InputStream,
        category: BackupCategory,
    ) {
        zip.putNextEntry(ZipEntry(name))
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        input.use { source ->
            DigestInputStream(source, digest).use { checked ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val count = checked.read(buffer)
                    if (count < 0) break
                    zip.write(buffer, 0, count)
                    size += count
                }
            }
        }
        zip.closeEntry()
        entries += BackupEntry(name, category, digest.digest().toHex(), size)
    }

    private fun bytesOf(
        bytes: ByteArray,
        name: String,
        category: BackupCategory,
    ): Pair<ByteArray, BackupEntry> {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(bytes).toHex()
        return bytes to BackupEntry(name, category, hash, bytes.size.toLong())
    }

    private fun readManifest(zipFile: File): BackupManifest {
        ZipInputStream(FileInputStream(zipFile)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == BackupManifest.FILE_NAME) {
                    return BackupManifest.parse(String(zip.readBytes(), Charsets.UTF_8))
                }
            }
        }
        throw IllegalArgumentException("Manifeste de sauvegarde introuvable")
    }

    private fun verifyAndExtract(zipFile: File, target: File, manifest: BackupManifest) {
        val expected = manifest.entries.associateBy { it.path }
        var found = 0
        ZipInputStream(FileInputStream(zipFile)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == BackupManifest.FILE_NAME) continue
                require(!entry.isDirectory && BackupPaths.isSafe(entry.name)) {
                    "Entrée de sauvegarde refusée : ${entry.name}"
                }
                val info = expected[entry.name]
                    ?: throw IllegalArgumentException("Entrée inattendue dans la sauvegarde : ${entry.name}")
                val output = BackupPaths.resolve(target, entry.name)
                    ?: throw IllegalArgumentException("Chemin de sauvegarde refusé")
                output.parentFile?.mkdirs()
                val digest = MessageDigest.getInstance("SHA-256")
                var size = 0L
                FileOutputStream(output).use { out ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val count = zip.read(buffer)
                        if (count < 0) break
                        out.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        size += count
                    }
                }
                require(size == info.size && digest.digest().toHex() == info.sha256) {
                    "Fichier de sauvegarde modifié : ${entry.name}"
                }
                found++
            }
        }
        require(found == manifest.entries.size) { "Sauvegarde incomplète" }
    }

    private fun restoreMedia(
        json: String,
        extracted: File,
        selection: BackupSelection,
        onProgress: (String) -> Unit,
    ): MediaRestoreCounts {
        val root = JSONObject(json)
        require(root.optInt("version", -1) == 1) { "Format de médias inconnu" }
        val array = root.optJSONArray("items") ?: JSONArray()
        var restored = 0
        var skipped = 0
        val favorites = mutableListOf<Pair<String, Long>>()
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val name = item.getString("file")
            val source = BackupPaths.resolve(extracted, name)
                ?: throw IllegalArgumentException("Chemin de média refusé")
            val displayName = item.getString("displayName")
            val mimeType = item.getString("mimeType")
            val sizeBytes = item.getLong("sizeBytes")
            onProgress("Restauration média ${index + 1}/${array.length()}…")

            val isVideo = item.optBoolean("isVideo") || mimeType.startsWith("video/")
            val collection = if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            if (alreadyExists(collection, displayName, sizeBytes)) {
                skipped++
                continue
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val folder = item.optString("relativePath").ifBlank {
                        if (isVideo) "Movies/Mosaik" else "Pictures/Mosaik"
                    }
                    put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = app.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("Impossible de créer le média restauré : $displayName")
            try {
                app.contentResolver.openOutputStream(uri).use { output ->
                    if (output == null) throw IllegalStateException("Flux de restauration indisponible")
                    FileInputStream(source).use { input -> input.copyTo(output, BUFFER_SIZE) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val clean = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    app.contentResolver.update(uri, clean, null, null)
                }
                if (selection.isEnabled(BackupCategory.FAVORITES) &&
                    item.optBoolean("isFavorite")
                ) {
                    favorites += displayName to sizeBytes
                }
                restored++
            } catch (error: Exception) {
                app.contentResolver.delete(uri, null, null)
                throw error
            }
        }
        return MediaRestoreCounts(restored, skipped, favorites)
    }

    private fun alreadyExists(collection: Uri, displayName: String, sizeBytes: Long): Boolean {
        val cursor = app.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.SIZE}=?",
            arrayOf(displayName, sizeBytes.toString()),
            null,
        )
        return cursor?.use { it.count > 0 } ?: false
    }

    private fun encodeMedia(items: List<ArchivedMedia>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("file", item.file)
                    .put("displayName", item.displayName)
                    .put("mimeType", item.mimeType)
                    .put("relativePath", item.relativePath)
                    .put("sizeBytes", item.sizeBytes)
                    .put("isFavorite", item.isFavorite)
                    .put("isVideo", item.isVideo)
                    .put("dateAddedSeconds", item.dateAddedSeconds)
                    .put("dateModifiedSeconds", item.dateModifiedSeconds)
                    .put("width", item.width)
                    .put("height", item.height)
                    .put("durationMs", item.durationMs),
            )
        }
        return JSONObject().put("version", 1).put("items", array).toString()
    }

    private fun countItems(json: String): Int =
        JSONObject(json).optJSONArray("items")?.length() ?: 0

    private fun textFile(extracted: File, path: String): File? {
        val file = BackupPaths.resolve(extracted, path) ?: return null
        return if (file.exists()) file else null
    }

    private fun prepareWorkDir() {
        deleteRecursively(workDir)
        workDir.mkdirs()
    }

    private fun deleteRecursively(directory: File) {
        if (!directory.exists()) return
        directory.listFiles()?.forEach { child ->
            if (child.isDirectory) deleteRecursively(child) else child.delete()
        }
        directory.delete()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val WORK_DIR = "mosaik_backup"
        const val BUFFER_SIZE = 64 * 1024
    }
}

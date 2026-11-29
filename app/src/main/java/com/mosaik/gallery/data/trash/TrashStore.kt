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

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.mosaik.gallery.data.mediastore.MediaVolumes
import com.mosaik.gallery.data.storage.InternalStorageSpaceGuard
import com.mosaik.gallery.domain.model.MediaItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Média retiré de la galerie mais conservé dans la corbeille privée de Mosaïk. */
data class TrashItem(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val sha256: String,
    val originalRelativePath: String,
    /** Volume MediaStore d'origine, pour restaurer sur le même support. */
    val volumeName: String = MediaVolumes.PRIMARY,
    val storedName: String,
    val deletedAtMillis: Long,
)

/** Copie déjà écrite, en attente de la confirmation système de suppression. */
data class PendingTrashItem(
    val id: String,
    val storedName: String,
    val sizeBytes: Long,
    val sha256: String,
    val source: MediaItem,
) {
    fun toTrashItem(deletedAtMillis: Long): TrashItem = TrashItem(
        id = id,
        displayName = source.displayName,
        mimeType = source.mimeType,
        isVideo = source.isVideo || source.mimeType.startsWith("video/"),
        width = source.width,
        height = source.height,
        durationMs = source.durationMs,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        originalRelativePath = source.relativePath,
        volumeName = MediaVolumes.normalize(source.volumeName),
        storedName = storedName,
        deletedAtMillis = deletedAtMillis,
    )
}

/**
 * Corbeille locale : fichiers copiés dans le stockage privé de l'application.
 *
 * L'index des noms et chemins d'origine est chiffré avec une clé Android
 * Keystore. Les médias ne sont pas chiffrés : ils restent lisibles par Mosaïk
 * seulement, afin de pouvoir les restaurer dans MediaStore sans mot de passe.
 */
class TrashStore(context: Context) {

    private val app = context.applicationContext
    private val trashDir = File(app.filesDir, TRASH_DIR).apply { mkdirs() }
    private val indexFile = File(trashDir, INDEX_FILE)
    private val spaceGuard = InternalStorageSpaceGuard(app)

    fun load(): List<TrashItem> {
        if (!indexFile.exists()) return emptyList()
        val bytes = indexFile.readBytes()
        val plain = decrypt(bytes)
        val items = decode(String(plain, Charsets.UTF_8))
        val existing = items.filter { File(trashDir, it.storedName).exists() }
        if (existing.size != items.size) save(existing)
        return existing
    }

    /**
     * Copie le média dans la corbeille et calcule son empreinte pendant la copie.
     * Rien n'est ajouté à l'index avant `commit`.
     */
    fun prepare(source: MediaItem): PendingTrashItem {
        spaceGuard.require(source.sizeBytes.coerceAtLeast(0L))
        val id = UUID.randomUUID().toString()
        val storedName = "$id.bin"
        val outputFile = File(trashDir, storedName)
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L

        app.contentResolver.openInputStream(source.uri).use { input ->
            if (input == null) throw IllegalStateException("Média source illisible")
            FileOutputStream(outputFile).use { output ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    digest.update(buffer, 0, count)
                    copied += count.toLong()
                }
                output.flush()
            }
        }

        if (copied != source.sizeBytes) {
            outputFile.delete()
            throw IllegalStateException(
                "Copie incomplète : $copied octets copiés pour ${source.sizeBytes} attendus",
            )
        }

        val sha256 = digest.digest().joinToString("") { byte ->
            "%02x".format(byte.toInt() and 0xff)
        }
        if (!outputFile.exists() || outputFile.length() != copied) {
            outputFile.delete()
            throw IllegalStateException("Copie de la corbeille illisible")
        }

        return PendingTrashItem(
            id = id,
            storedName = storedName,
            sizeBytes = copied,
            sha256 = sha256,
            source = source,
        )
    }

    fun commit(pending: PendingTrashItem) {
        save(load() + pending.toTrashItem(System.currentTimeMillis()))
    }

    /** Supprime la copie d'un déplacement annulé ou jamais confirmé. */
    fun discard(id: String) {
        File(trashDir, "$id.bin").delete()
    }

    /** Retire l'entrée de l'index puis supprime la copie. */
    fun delete(id: String) {
        save(load().filterNot { it.id == id })
        discard(id)
    }

    fun file(item: TrashItem): File = File(trashDir, item.storedName)

    /** Exporte l'index de la corbeille ; les médias sont exportés tels quels. */
    fun exportJson(): String = encode(load())

    /** Réimporte les copies après vérification et les réenregistre dans l'index chiffré. */
    fun importJson(json: String, sourceDir: File) {
        val imported = decode(json).map { item ->
            val name = item.storedName
            require(name == File(name).name && name.endsWith(".bin")) {
                "Nom de copie de corbeille invalide"
            }
            val source = File(sourceDir, name)
            require(source.exists()) { "Média de la corbeille introuvable dans la sauvegarde" }

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            var copied = 0L
            FileInputStream(source).use { input ->
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                    copied += count
                }
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            require(copied == item.sizeBytes && actualHash == item.sha256) {
                "Copie modifiée : import de la corbeille annulé"
            }

            val newId = UUID.randomUUID().toString()
            val newName = "$newId.bin"
            source.copyTo(File(trashDir, newName), overwrite = true)
            item.copy(id = newId, storedName = newName)
        }
        save(load() + imported)
    }

    fun cleanupOrphans(items: List<TrashItem>) {
        val kept = items.map { it.storedName }.toSet()
        trashDir.listFiles { file ->
            file.extension == STORED_EXTENSION && file.name !in kept
        }?.forEach { it.delete() }
    }

    private fun save(items: List<TrashItem>) {
        indexFile.writeBytes(encrypt(encode(items).toByteArray(Charsets.UTF_8)))
    }

    private fun encode(items: List<TrashItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("displayName", item.displayName)
                    .put("mimeType", item.mimeType)
                    .put("isVideo", item.isVideo)
                    .put("width", item.width)
                    .put("height", item.height)
                    .put("durationMs", item.durationMs)
                    .put("sizeBytes", item.sizeBytes)
                    .put("sha256", item.sha256)
                    .put("originalRelativePath", item.originalRelativePath)
                    .put("volumeName", item.volumeName)
                    .put("storedName", item.storedName)
                    .put("deletedAtMillis", item.deletedAtMillis),
            )
        }
        return JSONObject()
            .put("version", FORMAT_VERSION)
            .put("items", array)
            .toString()
    }

    private fun decode(json: String): List<TrashItem> {
        val root = JSONObject(json)
        require(root.optInt("version", -1) == FORMAT_VERSION) { "Format de corbeille inconnu" }
        val array = root.optJSONArray("items") ?: JSONArray()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            TrashItem(
                id = item.getString("id"),
                displayName = item.getString("displayName"),
                mimeType = item.getString("mimeType"),
                isVideo = item.getBoolean("isVideo"),
                width = item.getInt("width"),
                height = item.getInt("height"),
                durationMs = item.getLong("durationMs"),
                sizeBytes = item.getLong("sizeBytes"),
                sha256 = item.getString("sha256"),
                originalRelativePath = item.getString("originalRelativePath"),
                volumeName = MediaVolumes.normalize(
                    item.optString("volumeName", MediaVolumes.PRIMARY),
                ),
                storedName = item.getString("storedName"),
                deletedAtMillis = item.getLong("deletedAtMillis"),
            )
        }
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        cipher.iv + cipher.doFinal(plain)
    } catch (exception: GeneralSecurityException) {
        throw IllegalStateException("Impossible de chiffrer l'index de la corbeille", exception)
    }

    private fun decrypt(bytes: ByteArray): ByteArray {
        if (bytes.size <= IV_SIZE) throw IllegalStateException("Index de corbeille corrompu")
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, bytes.copyOfRange(0, IV_SIZE)),
            )
            cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE)
        } catch (exception: GeneralSecurityException) {
            throw IllegalStateException("Index de corbeille illisible ou clé perdue", exception)
        }
    }

    private companion object {
        const val TRASH_DIR = "trash"
        const val INDEX_FILE = "trash_index.enc"
        const val STORED_EXTENSION = "bin"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mosaik_trash_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_LENGTH_BITS = 128
        const val FORMAT_VERSION = 1
        const val BUFFER_SIZE = 64 * 1024
    }
}

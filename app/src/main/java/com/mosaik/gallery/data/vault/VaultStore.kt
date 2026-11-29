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

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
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
import java.io.InputStream
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.use

/** Média déplacé dans le coffre : plus exposé dans MediaStore, relisible depuis l'app seulement. */
data class VaultItem(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val originalRelativePath: String,
    /** Volume MediaStore d'origine, pour restaurer sur le même support. */
    val volumeName: String = MediaVolumes.PRIMARY,
    val encryptedName: String,
    val sizeBytes: Long,
    val sha256: String,
    val addedAtSeconds: Long,
)

/** État intermédiaire : fichier chiffré écrit, mais suppression MediaStore pas encore confirmée. */
data class PendingVaultItem(
    val id: String,
    val encryptedName: String,
    val sizeBytes: Long,
    val sha256: String,
    val source: MediaItem,
) {
    fun toVaultItem(addedAtSeconds: Long): VaultItem = VaultItem(
        id = id,
        displayName = source.displayName,
        mimeType = source.mimeType,
        isVideo = source.isVideo || source.mimeType.startsWith("video/"),
        dateAddedSeconds = source.dateAddedSeconds,
        dateModifiedSeconds = source.dateModifiedSeconds,
        width = source.width,
        height = source.height,
        durationMs = source.durationMs,
        originalRelativePath = source.relativePath,
        volumeName = MediaVolumes.normalize(source.volumeName),
        encryptedName = encryptedName,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        addedAtSeconds = addedAtSeconds,
    )
}

/**
 * Coffre médias local.
 *
 * Les fichiers sont chiffrés en AES-256-GCM dans les fichiers privés de l'app.
 * La clé reste dans Android Keystore. Les aperçus déchiffrés sont écrits dans
 * le cache privé puis supprimés à chaque verrouillage du coffre.
 */
class VaultStore(context: Context) {

    private val app = context.applicationContext
    private val vaultDir = File(app.filesDir, VAULT_DIR).apply { mkdirs() }
    private val previewDir = File(app.cacheDir, PREVIEW_DIR).apply { mkdirs() }
    private val indexFile = File(vaultDir, INDEX_FILE)
    private val spaceGuard = InternalStorageSpaceGuard(app)

    fun load(): List<VaultItem> {
        if (!indexFile.exists()) return emptyList()
        val bytes = indexFile.readBytes()
        val plain = decryptBytes(bytes)
        val items = decodeIndex(String(plain, Charsets.UTF_8))
        // Réparation : une entrée sans fichier chiffré ne doit jamais rester affichée.
        val existing = items.filter { File(vaultDir, it.encryptedName).exists() }
        if (existing.size != items.size) save(existing)
        return existing
    }

    /**
     * Écrit une copie chiffrée et vérifie qu'elle se relit exactement.
     * Rien n'est encore ajouté à l'index : l'appelant doit confirmer la suppression
     * MediaStore avant `commit`.
     */
    fun prepare(source: MediaItem): PendingVaultItem {
        // Copie chiffrée + aperçu déchiffré en cache : les deux occupent le stockage privé.
        val capped = source.sizeBytes.coerceAtLeast(0L).coerceAtMost(Long.MAX_VALUE / 3)
        spaceGuard.require(capped * 2L + ENCRYPTION_OVERHEAD_BYTES)
        val id = UUID.randomUUID().toString()
        val encryptedName = "$id.enc"
        val info = encryptUri(source.uri, File(vaultDir, encryptedName))
        val pending = PendingVaultItem(
            id = id,
            encryptedName = encryptedName,
            sizeBytes = info.size,
            sha256 = info.sha256,
            source = source,
        )
        // Échoue ici si le chiffrement ou la clé est défectueux, avant toute suppression.
        decryptToCache(pending)
        return pending
    }

    fun commit(pending: PendingVaultItem) {
        save(load() + pending.toVaultItem(System.currentTimeMillis() / 1000L))
    }

    fun discard(id: String) {
        File(vaultDir, "$id.enc").delete()
        clearPreview(id)
    }

    fun delete(id: String) {
        // L'index doit être réécrit avant de supprimer le fichier chiffré :
        // sinon l'entrée resterait affichée avec un fichier introuvable.
        save(load().filterNot { it.id == id })
        discard(id)
    }

    /** Supprime les fichiers chiffrés orphelins et tous les aperçus déchiffrés. */
    fun cleanupOrphans(items: List<VaultItem>) {
        val kept = items.map { it.encryptedName }.toSet()
        vaultDir.listFiles { file ->
            file.extension == ENCRYPTED_EXTENSION &&
                file.name != INDEX_FILE &&
                file.name !in kept
        }?.forEach { it.delete() }
        clearPreviewCache()
    }

    fun previewFile(item: VaultItem): File {
        val decoded = decryptedFile(item)
        if (!item.isVideo) return decoded

        val thumbnail = File(previewDir, "${item.id}.thumb.jpg")
        if (thumbnail.exists() && thumbnail.length() > 0L) return thumbnail

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(decoded.absolutePath)
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame != null) {
                FileOutputStream(thumbnail).use { output ->
                    frame.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_QUALITY, output)
                }
                frame.recycle()
            }
        } finally {
            retriever.release()
        }
        return thumbnail
    }

    fun decryptedFile(item: VaultItem): File {
        val cached = File(previewDir, "${item.id}.dec")
        if (cached.exists() && cached.length() == item.sizeBytes) return cached

        val encrypted = File(vaultDir, item.encryptedName)
        if (!encrypted.exists()) {
            throw IllegalStateException("Fichier chiffré introuvable dans le coffre")
        }

        val digest = MessageDigest.getInstance(SHA_ALGORITHM)
        FileInputStream(encrypted).use { rawInput ->
            val iv = ByteArray(IV_SIZE)
            require(rawInput.read(iv) == IV_SIZE) { "Fichier chiffré tronqué" }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, iv),
            )
            CipherInputStream(rawInput, cipher).use { cipherInput ->
                DigestInputStream(cipherInput, digest).use { checkedInput ->
                    FileOutputStream(cached).use { output ->
                        checkedInput.copyTo(output, BUFFER_SIZE)
                    }
                }
            }
        }
        if (cached.length() != item.sizeBytes || digest.digest().toHex() != item.sha256) {
            cached.delete()
            throw IllegalStateException("Fichier du coffre corrompu ou clé perdue")
        }
        return cached
    }

    fun clearPreviewCache() {
        previewDir.listFiles()?.forEach { it.delete() }
    }

    /** Exporte l'index du coffre. Les fichiers sont exportés déchiffrés par [exportPlainFile]. */
    fun exportJson(): String = encodeIndex(load())

    /** Copie le clair dans un dossier temporaire déjà protégé par le mot de passe. */
    fun exportPlainFile(item: VaultItem, target: File) {
        decryptedFile(item).copyTo(target, overwrite = true)
        clearPreview(item.id)
    }

    /**
     * Réimporte les médias du coffre : ils sont rechiffrés avec la clé Keystore de
     * cet appareil. Les identifiants sont régénérés pour éviter les collisions.
     */
    fun importJson(json: String, plainDir: File) {
        val imported = decodeIndex(json).map { item ->
            require(item.encryptedName == "${item.id}.enc") { "Nom chiffré du coffre invalide" }
            require(VALID_ID.matches(item.id)) { "Identifiant du coffre invalide" }
            val plain = File(plainDir, "${item.id}.bin")
            require(plain.exists()) { "Média du coffre introuvable dans la sauvegarde" }
            val newId = UUID.randomUUID().toString()
            val info = encryptStream(plain.inputStream(), File(vaultDir, "$newId.enc"))
            require(info.size == item.sizeBytes && info.sha256 == item.sha256) {
                "Média du coffre modifié : import annulé"
            }
            item.copy(id = newId, encryptedName = "$newId.enc")
        }
        save(load() + imported)
        imported.forEach { clearPreview(it.id) }
    }

    private fun decryptToCache(pending: PendingVaultItem): File {
        val cached = File(previewDir, "${pending.id}.dec")
        val encrypted = File(vaultDir, pending.encryptedName)
        val digest = MessageDigest.getInstance(SHA_ALGORITHM)
        FileInputStream(encrypted).use { rawInput ->
            val iv = ByteArray(IV_SIZE)
            require(rawInput.read(iv) == IV_SIZE) { "Fichier chiffré tronqué" }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, iv),
            )
            CipherInputStream(rawInput, cipher).use { cipherInput ->
                DigestInputStream(cipherInput, digest).use { checkedInput ->
                    FileOutputStream(cached).use { output ->
                        checkedInput.copyTo(output, BUFFER_SIZE)
                    }
                }
            }
        }
        if (cached.length() != pending.sizeBytes ||
            digest.digest().toHex() != pending.sha256
        ) {
            cached.delete()
            throw IllegalStateException("Vérification du chiffrement impossible")
        }
        return cached
    }

    private fun encryptUri(uri: Uri, target: File): EncryptedInfo {
        val sourceStream = app.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Impossible d'ouvrir le média source")
        return sourceStream.use { encryptStream(it, target) }
    }

    private fun encryptStream(source: InputStream, target: File): EncryptedInfo {
        val digest = MessageDigest.getInstance(SHA_ALGORITHM)
        var written = 0L
        source.use { input ->
            DigestInputStream(input, digest).use { checkedSource ->
                FileOutputStream(target).use { rawOutput ->
                    // Android Keystore interdit un IV fourni par l'app en chiffrement :
                    // c'est lui qui le génère, on le lit puis on le place en tête du fichier.
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.ENCRYPT_MODE, secretKey())
                    val iv = cipher.iv
                    require(iv.size == IV_SIZE) { "IV inattendu du Keystore" }
                    rawOutput.write(iv)
                    CipherOutputStream(rawOutput, cipher).use { cipherOutput ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val count = checkedSource.read(buffer)
                            if (count <= 0) break
                            cipherOutput.write(buffer, 0, count)
                            written += count
                        }
                    }
                }
            }
        }
        return EncryptedInfo(written, digest.digest().toHex())
    }

    private fun save(items: List<VaultItem>) {
        val plain = encodeIndex(items).toByteArray(Charsets.UTF_8)
        indexFile.writeBytes(encryptBytes(plain))
    }

    private fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        require(iv.size == IV_SIZE) { "IV inattendu du Keystore" }
        return iv + cipher.doFinal(plain)
    }

    private fun decryptBytes(bytes: ByteArray): ByteArray {
        if (bytes.size <= IV_SIZE) throw IllegalStateException("Index du coffre corrompu")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(TAG_LENGTH_BITS, bytes.copyOfRange(0, IV_SIZE)),
        )
        return try {
            cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE)
        } catch (exception: GeneralSecurityException) {
            throw IllegalStateException("Index du coffre illisible ou clé perdue", exception)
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

    private fun encodeIndex(items: List<VaultItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("displayName", item.displayName)
                    .put("mimeType", item.mimeType)
                    .put("isVideo", item.isVideo)
                    .put("dateAddedSeconds", item.dateAddedSeconds)
                    .put("dateModifiedSeconds", item.dateModifiedSeconds)
                    .put("width", item.width)
                    .put("height", item.height)
                    .put("durationMs", item.durationMs)
                    .put("originalRelativePath", item.originalRelativePath)
                    .put("volumeName", item.volumeName)
                    .put("encryptedName", item.encryptedName)
                    .put("sizeBytes", item.sizeBytes)
                    .put("sha256", item.sha256)
                    .put("addedAtSeconds", item.addedAtSeconds),
            )
        }
        return JSONObject().put("version", FORMAT_VERSION).put("items", array).toString()
    }

    private fun decodeIndex(json: String): List<VaultItem> {
        val root = JSONObject(json)
        require(root.optInt("version", -1) == FORMAT_VERSION) { "Format du coffre inconnu" }
        val array = root.optJSONArray("items") ?: JSONArray()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            VaultItem(
                id = item.getString("id"),
                displayName = item.getString("displayName"),
                mimeType = item.getString("mimeType"),
                isVideo = item.getBoolean("isVideo"),
                dateAddedSeconds = item.getLong("dateAddedSeconds"),
                dateModifiedSeconds = item.getLong("dateModifiedSeconds"),
                width = item.getInt("width"),
                height = item.getInt("height"),
                durationMs = item.getLong("durationMs"),
                originalRelativePath = item.getString("originalRelativePath"),
                volumeName = MediaVolumes.normalize(
                    item.optString("volumeName", MediaVolumes.PRIMARY),
                ),
                encryptedName = item.getString("encryptedName"),
                sizeBytes = item.getLong("sizeBytes"),
                sha256 = item.getString("sha256"),
                addedAtSeconds = item.getLong("addedAtSeconds"),
            )
        }
    }

    private fun clearPreview(id: String) {
        File(previewDir, "$id.dec").delete()
        File(previewDir, "$id.thumb.jpg").delete()
    }

    private data class EncryptedInfo(val size: Long, val sha256: String)

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val VAULT_DIR = "vault"
        const val PREVIEW_DIR = "vault_preview"
        const val INDEX_FILE = "index.enc"
        const val ENCRYPTED_EXTENSION = "enc"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mosaik_vault_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val SHA_ALGORITHM = "SHA-256"
        const val IV_SIZE = 12
        const val TAG_LENGTH_BITS = 128
        const val ENCRYPTION_OVERHEAD_BYTES = IV_SIZE + TAG_LENGTH_BITS / 8
        const val BUFFER_SIZE = 64 * 1024
        const val THUMBNAIL_QUALITY = 80
        const val FORMAT_VERSION = 1
        val VALID_ID = Regex("[A-Za-z0-9-]{1,64}")
    }
}

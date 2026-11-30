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
package com.mosaik.gallery.data.faces

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.mosaik.gallery.domain.face.FaceEmbedding
import com.mosaik.gallery.domain.face.FaceRect
import com.mosaik.gallery.domain.face.PersonCluster
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** État facial complet, chargé depuis le fichier chiffré au démarrage de l'écran. */
data class FaceDataSnapshot(
    val embeddings: List<FaceEmbedding>,
    val clusters: List<PersonCluster>,
) {
    companion object {
        val EMPTY = FaceDataSnapshot(emptyList(), emptyList())
    }
}

/**
 * Stockage local chiffré des visages.
 *
 * Les vecteurs, les noms et l'appartenance aux groupes sont écrits dans un
 * fichier AES-256-GCM dont la clé reste dans Android Keystore. Ce fichier est
 * dans le stockage privé de l'application et n'est jamais écrit dans la base
 * d'index public. L'écran Personnes s'affiche directement : le coffre médias,
 * lui, demandera le PIN ou la biométrie de l'appareil.
 */
class SecureFaceStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    /**
     * Liste séparée des photos déjà examinées, y compris celles sans visage.
     * Fichier distinct : le format de `face_data.enc` reste inchangé pour ne
     * pas rendre illisibles les 26 visages déjà analysés sur le WP56.
     */
    private val scannedFile = File(context.applicationContext.filesDir, SCANNED_FILE_NAME)

    fun exists(): Boolean = file.exists()

    /** Retourne un état vide uniquement lorsqu'aucun fichier chiffré n'existe. */
    fun load(): FaceDataSnapshot {
        if (!file.exists()) return FaceDataSnapshot.EMPTY
        val plain = decrypt(file)
        return try {
            decode(plain)
        } catch (exception: Exception) {
            throw IllegalStateException("Données faciales corrompues", exception)
        }
    }

    fun save(snapshot: FaceDataSnapshot) {
        encrypt(file, encode(snapshot))
    }

    /** Photos déjà testées, même celles où aucun visage n'a été trouvé. */
    fun loadScannedUris(): Set<String> {
        if (!scannedFile.exists()) return emptySet()
        val plain = decrypt(scannedFile)
        return try {
            val root = JSONObject(plain)
            val array = root.optJSONArray("uris") ?: JSONArray()
            (0 until array.length()).mapTo(LinkedHashSet()) { array.getString(it) }
        } catch (exception: Exception) {
            throw IllegalStateException("Liste des photos analysées corrompue", exception)
        }
    }

    fun saveScannedUris(uris: Set<String>) {
        val array = JSONArray()
        uris.forEach { array.put(it) }
        encrypt(scannedFile, JSONObject().put("version", 1).put("uris", array).toString())
    }

    fun addScannedUris(uris: Collection<String>) {
        if (uris.isEmpty()) return
        saveScannedUris(loadScannedUris() + uris)
    }

    /** Supprime les visages et remet la liste des photos testées à zéro. */
    fun clear() {
        if (file.exists() && !file.delete()) {
            throw IllegalStateException("Impossible de supprimer les données faciales")
        }
        if (scannedFile.exists() && !scannedFile.delete()) {
            throw IllegalStateException("Impossible de supprimer la liste des photos analysées")
        }
    }

    /**
     * Déchiffrement par blocs : un appel `doFinal` avec une clé AndroidKeyStore
     * transmet tout le payload au service système. Avec plusieurs centaines de
     * visages, la transaction devient trop grosse et l'application plante.
     * Le format de fichier reste identique (IV + chiffré + tag GCM).
     */
    private fun decrypt(source: File): String {
        val bytes = try {
            source.readBytes()
        } catch (exception: Exception) {
            throw IllegalStateException("Impossible de lire les données faciales", exception)
        }
        if (bytes.size <= IV_SIZE + TAG_LENGTH_BYTES) {
            throw IllegalStateException("Données faciales corrompues")
        }

        val decrypted = try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, bytes.copyOfRange(0, IV_SIZE)),
            )
            val payload = bytes.copyOfRange(IV_SIZE, bytes.size)
            val output = ByteArrayOutputStream()
            val dataLimit = payload.size - TAG_LENGTH_BYTES
            var offset = 0
            while (offset < dataLimit) {
                val length = minOf(CRYPTO_CHUNK_SIZE, dataLimit - offset)
                val decoded = cipher.update(payload, offset, length)
                if (decoded != null) output.write(decoded)
                offset += length
            }
            output.write(cipher.doFinal(payload, offset, payload.size - offset))
            output.toByteArray()
        } catch (exception: GeneralSecurityException) {
            throw IllegalStateException("Données faciales illisibles ou clé perdue", exception)
        }
        return String(decrypted, Charsets.UTF_8)
    }

    /** Chiffrement par blocs, symétrique de [decrypt]. */
    private fun encrypt(target: File, plain: String) {
        val encrypted = try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = cipher.iv
            val payload = plain.toByteArray(Charsets.UTF_8)
            val output = ByteArrayOutputStream()
            var offset = 0
            while (offset < payload.size) {
                val length = minOf(CRYPTO_CHUNK_SIZE, payload.size - offset)
                val encoded = cipher.update(payload, offset, length)
                if (encoded != null) output.write(encoded)
                offset += length
            }
            output.write(cipher.doFinal())
            iv + output.toByteArray()
        } catch (exception: GeneralSecurityException) {
            throw IllegalStateException("Impossible de chiffrer les données faciales", exception)
        }
        target.writeBytes(encrypted)
    }

    /** Export logique : le format chiffré local n'est jamais copié tel quel. */
    fun exportJson(): String = encode(load())

    /** Import logique : les données sont rechiffrées avec la clé de cet appareil. */
    fun importJson(json: String) {
        save(decode(json))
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

    private fun encode(snapshot: FaceDataSnapshot): String {
        val faces = JSONArray()
        snapshot.embeddings.forEach { embedding ->
            val vector = JSONArray()
            embedding.vector.forEach { value -> vector.put(value.toDouble()) }
            faces.put(
                JSONObject()
                    .put("id", embedding.id)
                    .put("mediaUri", embedding.mediaUri)
                    .put("faceIndex", embedding.faceIndex)
                    .put("vector", vector)
                    .put(
                        "box",
                        JSONObject()
                            .put("x", embedding.box.x.toDouble())
                            .put("y", embedding.box.y.toDouble())
                            .put("w", embedding.box.width.toDouble())
                            .put("h", embedding.box.height.toDouble()),
                    ),
            )
        }

        val clusters = JSONArray()
        snapshot.clusters.forEach { cluster ->
            val ids = JSONArray()
            cluster.embeddingIds.forEach { ids.put(it) }
            clusters.put(
                JSONObject()
                    .put("id", cluster.id)
                    .put("displayName", cluster.displayName ?: JSONObject.NULL)
                    .put("representativeEmbeddingId", cluster.representativeEmbeddingId)
                    .put("embeddingIds", ids),
            )
        }

        return JSONObject()
            .put("version", FORMAT_VERSION)
            .put("faces", faces)
            .put("clusters", clusters)
            .toString()
    }

    private fun decode(json: String): FaceDataSnapshot {
        val root = JSONObject(json)
        val version = root.optInt("version", -1)
        require(version == FORMAT_VERSION) { "Format facial inconnu : $version" }

        val embeddings = mutableListOf<FaceEmbedding>()
        val faces = root.optJSONArray("faces") ?: JSONArray()
        for (index in 0 until faces.length()) {
            val item = faces.getJSONObject(index)
            val vectorArray = item.getJSONArray("vector")
            val vector = FloatArray(vectorArray.length()) { position ->
                vectorArray.getDouble(position).toFloat()
            }
            // Champ facultatif : les visages enregistrés avant l'ajout du
            // recadrage restent lisibles et affichent la photo entière.
            val storedBox = item.optJSONObject("box")
            val box = if (storedBox == null) {
                FaceRect.FULL
            } else {
                FaceRect(
                    x = storedBox.optDouble("x", 0.0).toFloat(),
                    y = storedBox.optDouble("y", 0.0).toFloat(),
                    width = storedBox.optDouble("w", 1.0).toFloat(),
                    height = storedBox.optDouble("h", 1.0).toFloat(),
                )
            }
            embeddings += FaceEmbedding(
                id = item.getString("id"),
                mediaUri = item.getString("mediaUri"),
                faceIndex = item.getInt("faceIndex"),
                vector = vector,
                box = box,
            )
        }

        val clusters = mutableListOf<PersonCluster>()
        val storedClusters = root.optJSONArray("clusters") ?: JSONArray()
        for (index in 0 until storedClusters.length()) {
            val item = storedClusters.getJSONObject(index)
            val idsArray = item.getJSONArray("embeddingIds")
            val ids = (0 until idsArray.length()).map { idsArray.getString(it) }
            val name = item.opt("displayName")
            clusters += PersonCluster(
                id = item.getString("id"),
                displayName = if (name == null || name == JSONObject.NULL) null else name.toString(),
                representativeEmbeddingId = item.getString("representativeEmbeddingId"),
                embeddingIds = ids,
            )
        }

        return FaceDataSnapshot(embeddings, clusters)
    }

    private companion object {
        const val FILE_NAME = "face_data.enc"
        const val SCANNED_FILE_NAME = "face_scanned.enc"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mosaik_face_data_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_LENGTH_BITS = 128
        const val TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8
        const val CRYPTO_CHUNK_SIZE = 64 * 1024
        const val FORMAT_VERSION = 1
    }
}

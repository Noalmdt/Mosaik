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
package com.mosaik.gallery.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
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

const val DEFAULT_ANALYSIS_MAX_PER_PASS = 50

/** Résultat d'analyse d'un média, sans image supplémentaire stockée. */
data class AnalysisItemRecord(
    val mediaId: Long,
    val uri: String,
    val contentHash: String,
    val perceptualHash: Long,
    val blurScore: Double,
    val meanLuminance: Double,
    val contrast: Double,
    val edgeOffsetX: Double,
    val edgeOffsetY: Double,
    val qualityLabels: List<String>,
    val tags: List<String>,
)

/** État IA local : résultats, médias déjà vus et choix manuels. */
data class AnalysisSnapshot(
    val scanned: Set<Long> = emptySet(),
    val items: List<AnalysisItemRecord> = emptyList(),
    val maxPerPass: Int = DEFAULT_ANALYSIS_MAX_PER_PASS,
    val duplicateChoices: Map<String, Long> = emptyMap(),
    val ignoredGroups: Set<String> = emptySet(),
)

/**
 * Stockage chiffré des analyses locales (qualité, doublons, tags).
 *
 * Fichier privé distinct de `face_data.enc` : la reconnaissance faciale et ses
 * 26 visages historiques ne sont pas touchés. Clé Android Keystore dédiée,
 * AES-256-GCM par blocs de 64 KiB, comme pour les visages.
 */
class SecureAnalysisStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    fun exists(): Boolean = file.exists()

    fun load(): AnalysisSnapshot {
        if (!file.exists()) return AnalysisSnapshot()
        val plain = decrypt(file)
        return try {
            decode(plain)
        } catch (exception: Exception) {
            throw IllegalStateException("Données d'analyse corrompues", exception)
        }
    }

    fun save(snapshot: AnalysisSnapshot) {
        encrypt(file, encode(snapshot))
    }

    /** Supprime toutes les données IA, y compris la liste des médias analysés. */
    fun clear() {
        if (file.exists() && !file.delete()) {
            throw IllegalStateException("Impossible de supprimer les données d'analyse")
        }
    }

    /** Export logique pour une migration ou une sauvegarde chiffrée. */
    fun exportJson(): String = encode(load())

    /** Import logique : les données sont rechiffrées avec la clé de cet appareil. */
    fun importJson(json: String) {
        save(decode(json))
    }

    private fun decrypt(source: File): String {
        val bytes = try {
            source.readBytes()
        } catch (exception: Exception) {
            throw IllegalStateException("Impossible de lire les données d'analyse", exception)
        }
        if (bytes.size <= IV_SIZE + TAG_LENGTH_BYTES) {
            throw IllegalStateException("Données d'analyse corrompues")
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
            throw IllegalStateException("Données d'analyse illisibles ou clé perdue", exception)
        }
        return String(decrypted, Charsets.UTF_8)
    }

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
            throw IllegalStateException("Impossible de chiffrer les données d'analyse", exception)
        }
        target.writeBytes(encrypted)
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

    private fun encode(snapshot: AnalysisSnapshot): String {
        val scanned = JSONArray()
        snapshot.scanned.forEach { scanned.put(it) }

        val items = JSONArray()
        snapshot.items.forEach { item ->
            items.put(
                JSONObject()
                    .put("mediaId", item.mediaId)
                    .put("uri", item.uri)
                    .put("contentHash", item.contentHash)
                    .put("perceptualHash", item.perceptualHash)
                    .put("blurScore", item.blurScore)
                    .put("meanLuminance", item.meanLuminance)
                    .put("contrast", item.contrast)
                    .put("edgeOffsetX", item.edgeOffsetX)
                    .put("edgeOffsetY", item.edgeOffsetY)
                    .put("qualityLabels", JSONArray(item.qualityLabels))
                    .put("tags", JSONArray(item.tags)),
            )
        }

        val choices = JSONObject()
        snapshot.duplicateChoices.forEach { (groupId, mediaId) -> choices.put(groupId, mediaId) }

        val ignored = JSONArray()
        snapshot.ignoredGroups.forEach { ignored.put(it) }

        return JSONObject()
            .put("version", FORMAT_VERSION)
            .put("maxPerPass", snapshot.maxPerPass)
            .put("scanned", scanned)
            .put("items", items)
            .put("duplicateChoices", choices)
            .put("ignoredGroups", ignored)
            .toString()
    }

    private fun decode(json: String): AnalysisSnapshot {
        val root = JSONObject(json)
        val version = root.optInt("version", -1)
        require(version == FORMAT_VERSION) { "Format d'analyse inconnu : $version" }

        val scanned = (0 until root.optJSONArray("scanned").lengthOrZero())
            .mapTo(LinkedHashSet()) { root.getJSONArray("scanned").getLong(it) }

        val items = mutableListOf<AnalysisItemRecord>()
        val array = root.optJSONArray("items")
        for (index in 0 until array.lengthOrZero()) {
            val item = array?.getJSONObject(index) ?: continue
            items += AnalysisItemRecord(
                mediaId = item.getLong("mediaId"),
                uri = item.optString("uri"),
                contentHash = item.optString("contentHash"),
                perceptualHash = item.optLong("perceptualHash"),
                blurScore = item.optDouble("blurScore"),
                meanLuminance = item.optDouble("meanLuminance"),
                contrast = item.optDouble("contrast"),
                edgeOffsetX = item.optDouble("edgeOffsetX"),
                edgeOffsetY = item.optDouble("edgeOffsetY"),
                qualityLabels = item.optJSONArray("qualityLabels").toStringList(),
                tags = item.optJSONArray("tags").toStringList(),
            )
        }

        val choices = mutableMapOf<String, Long>()
        val choicesObject = root.optJSONObject("duplicateChoices")
        if (choicesObject != null) {
            choicesObject.keys().forEach { key -> choices[key] = choicesObject.getLong(key) }
        }

        val ignored = (0 until root.optJSONArray("ignoredGroups").lengthOrZero())
            .mapTo(LinkedHashSet()) { root.getJSONArray("ignoredGroups").getString(it) }

        return AnalysisSnapshot(
            scanned = scanned,
            items = items,
            maxPerPass = root.optInt("maxPerPass", DEFAULT_ANALYSIS_MAX_PER_PASS)
                .coerceIn(MIN_PER_PASS, MAX_PER_PASS),
            duplicateChoices = choices,
            ignoredGroups = ignored,
        )
    }

    private fun JSONArray?.lengthOrZero(): Int = this?.length() ?: 0

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it) }.filter { it.isNotEmpty() }
    }

    private companion object {
        const val FILE_NAME = "analysis_data.enc"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mosaik_analysis_data_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_LENGTH_BITS = 128
        const val TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8
        const val CRYPTO_CHUNK_SIZE = 64 * 1024
        const val FORMAT_VERSION = 1
        const val MIN_PER_PASS = 10
        const val MAX_PER_PASS = 200
    }
}

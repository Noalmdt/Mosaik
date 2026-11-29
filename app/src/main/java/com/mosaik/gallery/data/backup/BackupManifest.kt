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

import java.io.File
import java.security.MessageDigest
import java.util.Base64

/** Une entrée du conteneur : chemin relatif, catégorie, empreinte et taille. */
data class BackupEntry(
    val path: String,
    val category: BackupCategory,
    val sha256: String,
    val size: Long,
)

/** Liste des fichiers d'une sauvegarde, écrite en clair dans le conteneur chiffré. */
data class BackupManifest(
    val createdAt: Long,
    val selection: BackupSelection,
    val entries: List<BackupEntry>,
) {
    fun serialize(): String = buildString {
        append(HEADER).append('\n')
        append("V|").append(VERSION).append('\n')
        append("D|").append(createdAt).append('\n')
        append("S|").append(selection.storageValue()).append('\n')
        entries.forEach { entry ->
            append("E|")
            append(encode(entry.path)).append('|')
            append(entry.category.storageKey).append('|')
            append(entry.sha256).append('|')
            append(entry.size).append('\n')
        }
    }

    companion object {
        const val VERSION = 1
        const val FILE_NAME = "manifest.txt"
        private const val HEADER = "MOSAIK-MANIFEST-1"
        private val ENCODER = Base64.getUrlEncoder().withoutPadding()
        private val DECODER = Base64.getUrlDecoder()
        private val HEX = Regex("[0-9a-f]{64}")

        fun parse(text: String): BackupManifest {
            val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
            require(lines.firstOrNull() == HEADER) { "Manifeste de sauvegarde invalide" }
            require(lines.getOrNull(1) == "V|$VERSION") { "Version de manifeste non prise en charge" }

            val createdAt = lines.getOrNull(2)?.removePrefix("D|")?.toLongOrNull()
                ?: throw IllegalArgumentException("Date de sauvegarde invalide")
            val selection = BackupSelection.fromStorageValue(lines.getOrNull(3)?.removePrefix("S|"))

            val entries = mutableListOf<BackupEntry>()
            val seen = mutableSetOf<String>()
            lines.drop(4).forEach { line ->
                require(line.startsWith("E|")) { "Ligne de manifeste inconnue" }
                val parts = line.split('|')
                require(parts.size == 5) { "Entrée de manifeste invalide" }
                val path = decode(parts[1])
                require(BackupPaths.isSafe(path)) { "Chemin de sauvegarde refusé" }
                require(seen.add(path)) { "Chemin de sauvegarde en double" }
                val category = BackupCategory.fromStorageKey(parts[2])
                    ?: throw IllegalArgumentException("Catégorie de sauvegarde inconnue")
                require(HEX.matches(parts[3])) { "Empreinte de sauvegarde invalide" }
                val size = parts[4].toLongOrNull()
                    ?: throw IllegalArgumentException("Taille de sauvegarde invalide")
                require(size >= 0) { "Taille de sauvegarde invalide" }
                entries += BackupEntry(path, category, parts[3], size)
            }
            return BackupManifest(createdAt, selection, entries)
        }

        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        private fun encode(value: String): String = ENCODER.encodeToString(value.toByteArray(Charsets.UTF_8))

        private fun decode(value: String): String =
            String(DECODER.decode(value), Charsets.UTF_8)
    }
}

/** Empêche toute écriture hors du dossier de restauration. */
object BackupPaths {
    fun isSafe(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || path.contains('\\')) return false
        if (path.contains('\u0000') || path.contains('\n') || path.contains('\r')) return false
        return path.split('/').all { segment ->
            segment.isNotBlank() && segment != "." && segment != ".."
        }
    }

    /** Chemin de restauration sous [root], ou null si le manifeste est hostile. */
    fun resolve(root: File, path: String): File? {
        if (!isSafe(path)) return null
        val target = File(root, path)
        val canonicalRoot = root.canonicalFile
        val canonicalTarget = target.canonicalFile
        if (!canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)) return null
        return target
    }
}

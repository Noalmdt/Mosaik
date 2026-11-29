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
package com.mosaik.gallery.domain.transfer

/**
 * Manifeste du transfert : fichiers à envoyer, taille et empreinte SHA-256.
 *
 * Format version 1, lignes séparées par `\n` :
 *   MOSAIKM1, device=…, nonce=… (hexadécimal), total=…, count=…,
 *   puis une ligne `item=<chemin>\t<taille>\t<sha256>` par fichier.
 *
 * Le manifeste est signé par le TLS mutuel et comparé au code de jumelage ;
 * il ne contient aucune donnée personnelle lisible, seulement des noms de
 * fichiers générés par l'application.
 */
object MigrationManifest {

    const val MAGIC = "MOSAIKM1"
    private const val HEX_LENGTH = 64

    data class Entry(val path: String, val size: Long, val sha256: String)

    data class Manifest(
        val deviceName: String,
        val nonceHex: String,
        val totalSize: Long,
        val entries: List<Entry>,
    )

    /** Format réseau : toujours `\\n`, jamais le séparateur de ligne de la plateforme. */
    fun encode(manifest: Manifest): String = buildString {
        append(MAGIC).append('\n')
        append("device=").append(manifest.deviceName.replace('\n', ' ').replace('\r', ' ')).append('\n')
        append("nonce=").append(manifest.nonceHex).append('\n')
        append("total=").append(manifest.totalSize).append('\n')
        append("count=").append(manifest.entries.size).append('\n')
        manifest.entries.forEach { entry ->
            append("item=").append(entry.path).append('\t').append(entry.size)
                .append('\t').append(entry.sha256).append('\n')
        }
    }

    /** Décode et valide un manifeste ; retourne `null` si le format est invalide. */
    fun decode(text: String): Manifest? {
        val rawLines = text.lineSequence().toList()
        // Une seule ligne vide finale est tolérée ; toute autre ligne vide est rejetée plus bas.
        val lines = (if (rawLines.lastOrNull() == "") rawLines.dropLast(1) else rawLines)
            .map { it.removeSuffix("\r") }
        if (lines.size < 5 || lines[0] != MAGIC) return null

        val deviceName = lines[1].removePrefix("device=")
        val nonceHex = lines[2].removePrefix("nonce=")
        val total = lines[3].removePrefix("total=").toLongOrNull() ?: return null
        val count = lines[4].removePrefix("count=").toIntOrNull() ?: return null
        if (!lines[1].startsWith("device=") || !lines[2].startsWith("nonce=")) return null
        if (!lines[3].startsWith("total=") || !lines[4].startsWith("count=")) return null
        if (deviceName.isBlank() || !nonceHex.matches(Regex("[0-9a-f]{$HEX_LENGTH}"))) return null
        if (total < 0 || count < 0 || lines.size != 5 + count) return null

        val entries = mutableListOf<Entry>()
        var sum = 0L
        repeat(count) { index ->
            val line = lines[5 + index]
            if (!line.startsWith("item=")) return null
            val parts = line.removePrefix("item=").split('\t')
            if (parts.size != 3) return null
            val path = parts[0]
            val size = parts[1].toLongOrNull() ?: return null
            val sha = parts[2]
            if (path.isBlank() || size < 0 || !sha.matches(Regex("[0-9a-f]{$HEX_LENGTH}"))) return null
            if (entries.any { it.path == path }) return null
            entries += Entry(path, size, sha)
            sum += size
        }
        if (sum != total) return null
        return Manifest(deviceName, nonceHex, total, entries)
    }

    /** Hexadécimal minuscule d'une empreinte SHA-256. */
    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}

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
package com.mosaik.gallery.data.transfer

import com.mosaik.gallery.domain.transfer.MigrationFraming
import com.mosaik.gallery.domain.transfer.MigrationFraming.Frame
import com.mosaik.gallery.domain.transfer.MigrationFraming.FrameType
import com.mosaik.gallery.domain.transfer.MigrationManifest
import com.mosaik.gallery.domain.transfer.MigrationPairing
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.net.ssl.SSLSocket

/**
 * Protocole de transfert sur socket TLS : jumelage, manifeste, trames
 * accusées de réception, puis vérification SHA-256 du fichier reçu.
 *
 * Le code de jumelage est saisi par l'émetteur et vérifié par le récepteur à
 * partir de son nonce : le nonce ne circule donc jamais sur le réseau. Le mot
 * de passe de l'archive est aléatoire, jamais stocké, et ne circule que dans
 * ce canal TLS déjà authentifié des deux côtés.
 *
 * Chaque trame porte son décalage dans le fichier : le format permet une
 * reprise à un octet connu, mais la reconnexion automatique n'est pas encore
 * pilotée par l'interface.
 */
object MigrationTransport {

    data class Handshake(
        val password: CharArray,
        val manifest: MigrationManifest.Manifest,
    )

    /** Envoie le code saisi, le mot de passe éphémère et le manifeste, puis attend l'accord. */
    fun sendHandshake(
        socket: SSLSocket,
        code: String,
        password: CharArray,
        manifest: MigrationManifest.Manifest,
    ) {
        val payload = sequenceOf(
            code,
            String(password),
            MigrationManifest.encode(manifest),
        ).joinToString("\n").toByteArray(StandardCharsets.UTF_8)

        MigrationFraming.write(socket.outputStream, Frame(FrameType.HANDSHAKE, 0, 0L, payload))

        val answer = MigrationFraming.read(socket.inputStream)
            ?: error("Récepteur déconnecté pendant le jumelage")
        require(answer.type == FrameType.ACK) {
            val detail = String(answer.payload, StandardCharsets.UTF_8)
            if (detail.isBlank()) "Jumelage refusé par le récepteur" else detail
        }
    }

    /**
     * Vérifie le code saisi par l'émetteur ; renvoie le mot de passe et le
     * manifeste reçus. N'accuse pas réception : le récepteur doit d'abord
     * confirmer l'opération à l'écran, puis appeler [writeAck].
     */
    fun readHandshake(socket: SSLSocket, nonce: ByteArray): Handshake {
        val frame = MigrationFraming.read(socket.inputStream)
            ?: error("Émetteur déconnecté avant le jumelage")
        require(frame.type == FrameType.HANDSHAKE) { "Première trame inattendue" }

        val text = String(frame.payload, StandardCharsets.UTF_8)
        val firstBreak = text.indexOf('\n')
        val secondBreak = if (firstBreak >= 0) text.indexOf('\n', firstBreak + 1) else -1
        require(firstBreak > 0 && secondBreak > firstBreak + 1) { "Jumelage illisible" }

        val code = text.substring(0, firstBreak)
        val password = text.substring(firstBreak + 1, secondBreak).toCharArray()
        val manifest = MigrationManifest.decode(text.substring(secondBreak + 1))
            ?: error("Manifeste de migration illisible")

        if (!MigrationPairing.matches(code, nonce)) {
            val refusal = Frame(
                FrameType.ERROR,
                0,
                0L,
                "Code de jumelage incorrect".toByteArray(StandardCharsets.UTF_8),
            )
            MigrationFraming.write(socket.outputStream, refusal)
            password.fill('\u0000')
            error("Code de jumelage incorrect")
        }

        return Handshake(password, manifest)
    }

    /** Accuse le jumelage après confirmation explicite du récepteur. */
    fun writeAck(socket: SSLSocket) {
        MigrationFraming.write(socket.outputStream, Frame(FrameType.ACK, 0, 0L, ByteArray(0)))
    }

    /** Envoie le fichier par trames, en attendant un accusé après chacune. */
    fun sendFile(
        socket: SSLSocket,
        file: File,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ) {
        val total = file.length()
        var offset = 0L
        var sequence = 1
        val buffer = ByteArray(MigrationFraming.MAX_PAYLOAD_SIZE)

        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                val chunk = if (read == buffer.size) buffer else buffer.copyOf(read)
                MigrationFraming.write(
                    socket.outputStream,
                    Frame(FrameType.DATA, sequence, offset, chunk),
                )
                val answer = MigrationFraming.read(socket.inputStream)
                    ?: error("Connexion interrompue pendant le transfert")
                require(answer.type == FrameType.ACK && answer.offset == offset + read) {
                    "Accusé de réception inattendu"
                }
                offset += read
                sequence++
                onProgress(offset, total)
            }
        }

        MigrationFraming.write(
            socket.outputStream,
            Frame(FrameType.COMPLETE, sequence, offset, ByteArray(0)),
        )
        val answer = MigrationFraming.read(socket.inputStream) ?: error("Fin de transfert non confirmée")
        require(answer.type == FrameType.ACK && answer.offset == offset) { "Réception non confirmée" }
    }

    /** Écrit les trames reçues puis vérifie l'empreinte globale du fichier. */
    fun receiveFile(
        socket: SSLSocket,
        target: File,
        expectedSize: Long,
        expectedSha256: String,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Long {
        var received = 0L
        RandomAccessFile(target, "rw").use { file ->
            file.setLength(0)
            var offset = 0L
            var sequence = 1
            var complete = false
            while (!complete) {
                val frame = MigrationFraming.read(socket.inputStream)
                    ?: error("Connexion interrompue pendant la réception")
                when (frame.type) {
                    FrameType.DATA -> {
                        require(frame.sequence == sequence && frame.offset == offset) {
                            "Trame hors séquence ou décalage incorrect"
                        }
                        file.seek(offset)
                        file.write(frame.payload)
                        offset += frame.payload.size
                        sequence++
                        MigrationFraming.write(
                            socket.outputStream,
                            Frame(FrameType.ACK, sequence, offset, ByteArray(0)),
                        )
                        onProgress(offset, expectedSize)
                    }

                    FrameType.COMPLETE -> {
                        require(frame.offset == offset) { "Taille reçue différente du manifeste" }
                        complete = true
                    }

                    FrameType.ERROR -> error(String(frame.payload, StandardCharsets.UTF_8))
                    else -> error("Trame inattendue pendant la réception")
                }
            }
            received = offset
        }

        require(received == expectedSize) { "Taille reçue différente du manifeste" }
        val actual = sha256(target)
        require(actual == expectedSha256) { "Empreinte du fichier reçu incorrecte" }
        MigrationFraming.write(
            socket.outputStream,
            Frame(FrameType.ACK, 1, received, ByteArray(0)),
        )
        return received
    }

    /** Empreinte SHA-256 d'un fichier, calculée par blocs. */
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return MigrationManifest.hex(digest.digest())
    }
}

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

import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Format de trame du transfert local, indépendant d'Android et testable en JVM.
 *
 * Une trame est : type (1 octet), numéro de séquence (4), décalage dans le
 * fichier (8), taille du contenu (4), contenu, puis SHA-256 de l'en-tête et du
 * contenu. L'empreinte permet de rejeter une trame corrompue avant même la
 * vérification globale du fichier. Le décalage sert à la reprise après coupure.
 */
object MigrationFraming {

    const val HEADER_SIZE = 17
    const val DIGEST_SIZE = 32
    const val MAX_PAYLOAD_SIZE = 64 * 1024

    enum class FrameType(val code: Byte) {
        HANDSHAKE(1),
        DATA(2),
        ACK(3),
        COMPLETE(4),
        ERROR(5),
        ;

        companion object {
            fun from(code: Byte): FrameType? = entries.firstOrNull { it.code == code }
        }
    }

    data class Frame(
        val type: FrameType,
        val sequence: Int,
        val offset: Long,
        val payload: ByteArray,
    )

    fun encode(frame: Frame): ByteArray {
        require(frame.payload.size <= MAX_PAYLOAD_SIZE) { "Contenu de trame trop grand" }
        val header = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.BIG_ENDIAN)
            .put(frame.type.code)
            .putInt(frame.sequence)
            .putLong(frame.offset)
            .putInt(frame.payload.size)
            .array()
        val digest = MessageDigest.getInstance("SHA-256")
            .apply { update(header); update(frame.payload) }
            .digest()
        return header + frame.payload + digest
    }

    /**
     * Décode une trame. Retourne `null` si la taille, le type ou l'empreinte
     * est invalide : une trame altérée ne doit jamais être appliquée.
     */
    fun decode(bytes: ByteArray): Frame? {
        if (bytes.size < HEADER_SIZE + DIGEST_SIZE) return null
        val header = bytes.copyOfRange(0, HEADER_SIZE)
        val buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        val type = FrameType.from(buffer.get(0)) ?: return null
        val sequence = buffer.getInt(1)
        val offset = buffer.getLong(5)
        val payloadSize = buffer.getInt(13)
        if (payloadSize < 0 || payloadSize > MAX_PAYLOAD_SIZE) return null

        val expectedSize = HEADER_SIZE + payloadSize + DIGEST_SIZE
        if (bytes.size != expectedSize) return null

        val payload = bytes.copyOfRange(HEADER_SIZE, HEADER_SIZE + payloadSize)
        val expectedDigest = bytes.copyOfRange(HEADER_SIZE + payloadSize, expectedSize)
        val actualDigest = MessageDigest.getInstance("SHA-256")
            .apply { update(header); update(payload) }
            .digest()
        if (!MessageDigest.isEqual(expectedDigest, actualDigest)) return null

        return Frame(type, sequence, offset, payload)
    }

    /** Taille attendue d'une trame contenant [payloadSize] octets. */
    fun frameSize(payloadSize: Int): Int = HEADER_SIZE + payloadSize + DIGEST_SIZE

    /** Écrit une trame dans un flux sans fermer celui-ci. */
    fun write(output: OutputStream, frame: Frame) {
        output.write(encode(frame))
        output.flush()
    }

    /**
     * Lit une trame depuis un flux. Retourne `null` en cas de fin de flux ou
     * de trame invalide ; aucun octet n'est alors appliqué.
     */
    fun read(input: InputStream): Frame? {
        val header = ByteArray(HEADER_SIZE)
        if (!readFully(input, header)) return null
        val payloadSize = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN).getInt(13)
        if (payloadSize < 0 || payloadSize > MAX_PAYLOAD_SIZE) return null
        val rest = ByteArray(payloadSize + DIGEST_SIZE)
        if (!readFully(input, rest)) return null
        return decode(header + rest)
    }

    private fun readFully(input: InputStream, target: ByteArray): Boolean {
        var done = 0
        while (done < target.size) {
            val read = input.read(target, done, target.size - done)
            if (read < 0) return false
            done += read
        }
        return true
    }
}

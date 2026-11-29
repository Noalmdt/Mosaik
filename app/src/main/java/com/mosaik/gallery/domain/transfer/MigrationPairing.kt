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

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Code de jumelage à six chiffres, dérivé du nonce de session.
 *
 * Le code n'est jamais transmis sur le réseau : il sert à confirmer de visu
 * que les deux appareils parlent bien de la même session. La comparaison est
 * à temps constant pour ne pas révéler le code par le temps de réponse.
 */
object MigrationPairing {

    const val CODE_LENGTH = 6
    private val DOMAIN = byteArrayOf('M'.code.toByte(), 'P'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())

    /** Code à six chiffres, stable pour un même nonce. */
    fun code(nonce: ByteArray): String {
        require(nonce.size >= 16) { "Nonce de session trop court" }
        val digest = MessageDigest.getInstance("SHA-256")
            .apply { update(DOMAIN); update(nonce) }
            .digest()
        val value = ((digest[0].toInt() and 0xff) shl 24) or
            ((digest[1].toInt() and 0xff) shl 16) or
            ((digest[2].toInt() and 0xff) shl 8) or
            (digest[3].toInt() and 0xff)
        return (value ushr 0).let { (it.toLong() and 0xffff_ffffL) % 1_000_000L }
            .toString()
            .padStart(CODE_LENGTH, '0')
    }

    /** Vrai seulement si la saisie correspond exactement au code de la session. */
    fun matches(input: String, nonce: ByteArray): Boolean {
        val normalized = input.trim()
        if (normalized.length != CODE_LENGTH || normalized.any { it !in '0'..'9' }) return false
        return MessageDigest.isEqual(
            normalized.toByteArray(StandardCharsets.US_ASCII),
            code(nonce).toByteArray(StandardCharsets.US_ASCII),
        )
    }
}

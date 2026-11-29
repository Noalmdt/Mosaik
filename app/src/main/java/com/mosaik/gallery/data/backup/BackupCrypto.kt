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

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Conteneur de sauvegarde chiffré avec un mot de passe choisi par l'utilisateur.
 *
 * Format version 1 :
 *   "MOSAIKB1" (8 octets), version (int), sel (16 octets), IV (12 octets),
 *   itérations PBKDF2 (int), taille du clair (long), puis AES-256-GCM.
 *
 * Le mot de passe n'est jamais stocké. Ce code n'utilise aucune API Android,
 * ce qui permet de le tester par des tests unitaires JVM.
 */
object BackupCrypto {

    fun encrypt(plain: File, output: OutputStream, password: CharArray) {
        val random = SecureRandom()
        val salt = ByteArray(SALT_SIZE).also { random.nextBytes(it) }
        val iv = ByteArray(IV_SIZE).also { random.nextBytes(it) }
        val key = deriveKey(password, salt, ITERATIONS)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        }

        val header = DataOutputStream(output)
        header.write(MAGIC.toByteArray(Charsets.US_ASCII))
        header.writeInt(FORMAT_VERSION)
        header.writeInt(salt.size)
        header.write(salt)
        header.writeInt(iv.size)
        header.write(iv)
        header.writeInt(ITERATIONS)
        header.writeLong(plain.length())
        header.flush()

        try {
            CipherOutputStream(output, cipher).use { encrypted ->
                plain.inputStream().use { input -> input.copyTo(encrypted, BUFFER_SIZE) }
            }
        } catch (exception: IOException) {
            throw IOException("Impossible d'écrire la sauvegarde chiffrée", exception)
        }
    }

    fun decrypt(input: InputStream, plain: File, password: CharArray) {
        val header = DataInputStream(input)
        val magic = ByteArray(MAGIC.length)
        header.readFully(magic)
        require(String(magic, Charsets.US_ASCII) == MAGIC) { "Fichier de sauvegarde Mosaïk introuvable" }
        require(header.readInt() == FORMAT_VERSION) { "Version de sauvegarde non prise en charge" }

        val saltLength = header.readInt()
        require(saltLength == SALT_SIZE) { "Sel de sauvegarde invalide" }
        val salt = ByteArray(saltLength)
        header.readFully(salt)

        val ivLength = header.readInt()
        require(ivLength == IV_SIZE) { "IV de sauvegarde invalide" }
        val iv = ByteArray(ivLength)
        header.readFully(iv)

        val iterations = header.readInt()
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) { "Paramètres de chiffrement invalides" }
        val expectedLength = header.readLong()
        require(expectedLength >= 0) { "Taille de sauvegarde invalide" }

        val key = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        }

        try {
            val copied = CipherInputStream(input, cipher).use { decrypted ->
                plain.outputStream().use { output -> decrypted.copyTo(output, BUFFER_SIZE) }
            }
            if (copied != expectedLength) {
                throw IOException("Sauvegarde incomplète : $copied octets au lieu de $expectedLength")
            }
        } catch (exception: Exception) {
            plain.delete()
            val cause = if (exception is IOException && exception.cause != null) exception.cause else exception
            throw IOException("Mot de passe incorrect ou sauvegarde corrompue", cause)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private const val MAGIC = "MOSAIKB1"
    private const val FORMAT_VERSION = 1
    private const val SALT_SIZE = 16
    private const val IV_SIZE = 12
    private const val KEY_LENGTH_BITS = 256
    private const val TAG_LENGTH_BITS = 128
    private const val ITERATIONS = 120_000
    private const val MIN_ITERATIONS = 10_000
    private const val MAX_ITERATIONS = 1_000_000
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val BUFFER_SIZE = 64 * 1024
}

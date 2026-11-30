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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Principal
import java.security.cert.X509Certificate
import java.util.Date
import javax.security.auth.x500.X500Principal

class MigrationIdentityTest {

    private val encodedCertificate = ByteArray(64) { (it * 7).toByte() }
    private val certificate = StubCertificate(encodedCertificate)

    @Test
    fun `lempreinte complete est le SHA-256 du certificat`() {
        assertEquals(sha256Hex(encodedCertificate), MigrationIdentity.fingerprint(certificate))
    }

    @Test
    fun `lempreinte complete fait 64 caracteres hexadecimaux`() {
        val fingerprint = MigrationIdentity.fingerprint(certificate)
        assertEquals(64, fingerprint.length)
        assertTrue(fingerprint.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun `lempreinte courte est le debut de lempreinte complete`() {
        assertEquals(
            MigrationIdentity.fingerprint(certificate).take(MigrationIdentity.SHORT_FINGERPRINT_LENGTH),
            MigrationIdentity.shortFingerprint(certificate),
        )
        assertEquals(MigrationIdentity.SHORT_FINGERPRINT_LENGTH, MigrationIdentity.shortFingerprint(certificate).length)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Certificat factice : seule la méthode `encoded` est utile à l'empreinte. */
    private class StubCertificate(
        private val encodedBytes: ByteArray,
    ) : X509Certificate() {

        override fun checkValidity() = Unit

        override fun checkValidity(date: Date) = Unit

        override fun getVersion(): Int = 3

        override fun getSerialNumber(): BigInteger = BigInteger.ONE

        override fun getIssuerDN(): Principal = X500Principal("CN=Mosaik Test")

        override fun getSubjectDN(): Principal = X500Principal("CN=Mosaik Test")

        override fun getNotBefore(): Date = Date(0)

        override fun getNotAfter(): Date = Date(Long.MAX_VALUE)

        override fun getTBSCertificate(): ByteArray = encodedBytes

        override fun getSignature(): ByteArray = ByteArray(0)

        override fun getSigAlgName(): String = "SHA256withECDSA"

        override fun getSigAlgOID(): String = "1.2.840.10045.4.3.2"

        override fun getSigAlgParams(): ByteArray? = null

        override fun getIssuerUniqueID(): BooleanArray? = null

        override fun getSubjectUniqueID(): BooleanArray? = null

        override fun getKeyUsage(): BooleanArray? = null

        override fun getBasicConstraints(): Int = -1

        override fun getEncoded(): ByteArray = encodedBytes

        override fun verify(key: PublicKey) = Unit

        override fun verify(key: PublicKey, sigProvider: String) = Unit

        override fun toString(): String = "StubCertificate"

        override fun getPublicKey(): PublicKey = object : PublicKey {
            override fun getAlgorithm(): String = "EC"
            override fun getFormat(): String = "X.509"
            override fun getEncoded(): ByteArray = byteArrayOf(1)
        }

        override fun hasUnsupportedCriticalExtension(): Boolean = false

        override fun getCriticalExtensionOIDs(): MutableSet<String> = mutableSetOf()

        override fun getNonCriticalExtensionOIDs(): MutableSet<String> = mutableSetOf()

        override fun getExtensionValue(oid: String): ByteArray? = null
    }
}

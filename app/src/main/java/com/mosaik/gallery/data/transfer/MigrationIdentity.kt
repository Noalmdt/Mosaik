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

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.mosaik.gallery.domain.transfer.MigrationManifest
import java.math.BigInteger
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Date
import javax.net.ssl.KeyManager
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.security.auth.x500.X500Principal

/**
 * Identité TLS éphémère pour la migration locale.
 *
 * Chaque session génère une paire de clés EC dans Android Keystore : la clé
 * privée n'est jamais exportable. Les deux appareils comparent l'empreinte du
 * certificat et le code de jumelage affichés à l'écran avant tout transfert.
 * Aucune autorité de certification externe n'est contactée.
 */
object MigrationIdentity {

    const val RECEIVER_ALIAS = "mosaik_migration_receiver"
    const val SENDER_ALIAS = "mosaik_migration_sender"

    /** Nombre de caractères hexadécimaux de l'empreinte affichée (48 bits). */
    const val SHORT_FINGERPRINT_LENGTH = 12

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val VALIDITY_BEFORE_MS = 60 * 60 * 1000L
    private const val VALIDITY_AFTER_MS = 24 * 60 * 60 * 1000L

    /** Génère un certificat auto-signé, en remplaçant celui de la session précédente. */
    fun newCertificate(alias: String): X509Certificate {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (store.containsAlias(alias)) store.deleteEntry(alias)

        val now = System.currentTimeMillis()
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setCertificateSubject(X500Principal("CN=Mosaik Migration Locale"))
            .setCertificateSerialNumber(BigInteger.valueOf(now))
            .setCertificateNotBefore(Date(now - VALIDITY_BEFORE_MS))
            .setCertificateNotAfter(Date(now + VALIDITY_AFTER_MS))
            .setKeyValidityStart(Date(now - VALIDITY_BEFORE_MS))
            .setKeyValidityEnd(Date(now + VALIDITY_AFTER_MS))
            .setUserAuthenticationRequired(false)
            .build()

        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
            .apply { initialize(spec) }
            .generateKeyPair()

        return KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            .getCertificate(alias) as? X509Certificate
            ?: throw IllegalStateException("Certificat de migration indisponible")
    }

    /** Empreinte SHA-256 complète du certificat, en hexadécimal. */
    fun fingerprint(certificate: X509Certificate): String =
        MigrationManifest.hex(MessageDigest.getInstance("SHA-256").digest(certificate.encoded))

    /** Forme courte affichée à l'écran et saisie par l'émetteur. */
    fun shortFingerprint(certificate: X509Certificate): String =
        fingerprint(certificate).take(SHORT_FINGERPRINT_LENGTH)

    /** Serveur TLS : exige un certificat client, vérifié ensuite par le code de jumelage. */
    fun serverSocket(alias: String, port: Int): SSLServerSocket {
        val context = SSLContext.getInstance("TLS").apply {
            init(keyManagers(alias), arrayOf<TrustManager>(requireClientCertificate()), null)
        }
        val socket = context.serverSocketFactory.createServerSocket(port) as SSLServerSocket
        socket.needClientAuth = true
        socket.enabledProtocols = strongestProtocols(socket.supportedProtocols)
        return socket
    }

    /** Client TLS : n'accepte que le certificat dont l'empreinte a été saisie. */
    fun clientSocket(
        alias: String,
        host: String,
        port: Int,
        fingerprintPrefix: String,
        timeoutMs: Int,
    ): SSLSocket {
        require(fingerprintPrefix.length == SHORT_FINGERPRINT_LENGTH) {
            "Empreinte du récepteur invalide"
        }
        require(fingerprintPrefix.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Empreinte du récepteur invalide"
        }
        val context = SSLContext.getInstance("TLS").apply {
            init(keyManagers(alias), arrayOf<TrustManager>(pinnedServer(fingerprintPrefix)), null)
        }
        val socket = context.socketFactory.createSocket() as SSLSocket
        socket.enabledProtocols = strongestProtocols(socket.supportedProtocols)
        socket.soTimeout = timeoutMs
        socket.connect(java.net.InetSocketAddress(host, port), timeoutMs)
        socket.startHandshake()
        return socket
    }

    /**
     * Adresse IPv4 du réseau local, en priorisant l'interface Wi-Fi.
     * Retourne `null` si aucune adresse n'est disponible (par exemple Wi-Fi coupé).
     */
    fun localIp(): String? {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        var fallback: String? = null
        while (interfaces.hasMoreElements()) {
            val networkInterface = interfaces.nextElement()
            if (!networkInterface.isUp) continue
            val addresses = networkInterface.inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement()
                if (address !is Inet4Address || address.isLoopbackAddress || address.isLinkLocalAddress) continue
                val ip = address.hostAddress ?: continue
                if (networkInterface.name.startsWith("wlan", ignoreCase = true)) return ip
                if (fallback == null) fallback = ip
            }
        }
        return fallback
    }

    private fun keyManagers(alias: String): Array<KeyManager> {
        val store = keystore()
        require(store.containsAlias(alias)) { "Certificat de migration absent" }
        return KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            .apply { init(store, null) }
            .keyManagers
    }

    private fun keystore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun strongestProtocols(supported: Array<String>): Array<String> = when {
        "TLSv1.3" in supported -> arrayOf("TLSv1.3")
        "TLSv1.2" in supported -> arrayOf("TLSv1.2")
        else -> throw IllegalStateException("Aucun protocole TLS sûr disponible")
    }

    private fun requireClientCertificate() = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            if (chain.isNullOrEmpty()) throw CertificateException("Certificat client absent")
        }

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            throw CertificateException("Rôle serveur inattendu")
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private fun pinnedServer(prefix: String) = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            throw CertificateException("Rôle client inattendu")
        }

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            val certificate = chain?.firstOrNull() ?: throw CertificateException("Certificat serveur absent")
            if (!fingerprint(certificate).startsWith(prefix)) {
                throw CertificateException("Empreinte du récepteur différente de celle affichée")
            }
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }
}

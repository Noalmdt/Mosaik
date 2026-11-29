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
package com.mosaik.gallery.feature.migration

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mosaik.gallery.data.backup.BackupArchive
import com.mosaik.gallery.data.backup.BackupCategory
import com.mosaik.gallery.data.backup.BackupSelection
import com.mosaik.gallery.data.transfer.MigrationIdentity
import com.mosaik.gallery.data.transfer.MigrationTransport
import com.mosaik.gallery.domain.transfer.MigrationManifest
import com.mosaik.gallery.domain.transfer.MigrationPairing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

enum class MigrationRole { RECEIVER, SENDER }

enum class MigrationPhase {
    IDLE,
    PREPARING,
    WAITING,
    CONNECTING,
    PAIRED,
    TRANSFERRING,
    DONE,
    ERROR,
}

data class MigrationUiState(
    val role: MigrationRole = MigrationRole.RECEIVER,
    val phase: MigrationPhase = MigrationPhase.IDLE,
    val selection: BackupSelection = BackupSelection.ALL,
    val typedHost: String = "",
    val typedPort: String = "8787",
    val typedCode: String = "",
    val typedFingerprint: String = "",
    val sessionIp: String? = null,
    val sessionPort: Int = 0,
    val sessionCode: String = "",
    val sessionFingerprint: String = "",
    val qrPayload: String = "",
    val peerDevice: String? = null,
    val bytesDone: Long = 0L,
    val bytesTotal: Long = 0L,
    val progressText: String = "",
    val report: String? = null,
    val error: String? = null,
)

/**
 * Migration locale entre deux téléphones sur le même réseau Wi-Fi.
 *
 * Le récepteur affiche un QR et les valeurs à saisir ; l'émetteur saisit
 * l'adresse, le port, le code à six chiffres et l'empreinte courte. Le flux
 * passe par TLS avec certificat client, puis l'archive chiffrée est fusionnée
 * sans rien supprimer chez le récepteur.
 */
class MigrationViewModel(
    private val application: Application,
    private val archive: BackupArchive,
) : ViewModel() {

    private val _state = MutableStateFlow(MigrationUiState())
    val state = _state.asStateFlow()

    private var job: Job? = null
    private var server: SSLServerSocket? = null
    private var socket: SSLSocket? = null
    private var approval: CompletableDeferred<Boolean>? = null

    override fun onCleared() {
        closeAll()
        super.onCleared()
    }

    fun setRole(role: MigrationRole) {
        closeAll()
        _state.value = MigrationUiState(role = role)
    }

    fun setCategory(category: BackupCategory, checked: Boolean) {
        _state.update { it.copy(selection = it.selection.with(category, checked)) }
    }

    fun setHost(value: String) = _state.update { it.copy(typedHost = value) }

    fun setPort(value: String) = _state.update {
        it.copy(typedPort = value.filter { it.isDigit() }.take(5))
    }

    fun setCode(value: String) = _state.update {
        it.copy(typedCode = value.filter { it.isDigit() }.take(6))
    }

    fun setFingerprint(value: String) = _state.update {
        it.copy(typedFingerprint = value.lowercase().filter { it.isDigit() || it in 'a'..'f' }.take(12))
    }

    /** Prépare le récepteur : certificat éphémère, nonce, socket TLS et QR. */
    fun startReceiving() {
        closeAll()
        job = viewModelScope.launch {
            _state.update { it.copy(phase = MigrationPhase.PREPARING, error = null, report = null) }
            var incomingPassword: CharArray? = null
            try {
                val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
                val certificate = MigrationIdentity.newCertificate(MigrationIdentity.RECEIVER_ALIAS)
                val ip = MigrationIdentity.localIp()
                    ?: error("Aucune adresse Wi-Fi locale. Connecte les deux téléphones au même réseau.")
                val serverSocket = MigrationIdentity.serverSocket(MigrationIdentity.RECEIVER_ALIAS, 0)
                server = serverSocket
                val port = serverSocket.localPort
                val code = MigrationPairing.code(nonce)
                val fingerprint = MigrationIdentity.shortFingerprint(certificate)
                val payload = buildString {
                    appendLine("MOSAIKM1")
                    appendLine("ip=$ip")
                    appendLine("port=$port")
                    appendLine("fp=$fingerprint")
                    appendLine("code=$code")
                }
                _state.update {
                    it.copy(
                        phase = MigrationPhase.WAITING,
                        sessionIp = ip,
                        sessionPort = port,
                        sessionCode = code,
                        sessionFingerprint = fingerprint,
                        qrPayload = payload,
                        progressText = "En attente de l'ancien téléphone…",
                    )
                }

                val peer = withContext(Dispatchers.IO) { serverSocket.accept() } as SSLSocket
                socket = peer
                peer.soTimeout = 120_000
                val handshake = withContext(Dispatchers.IO) {
                    MigrationTransport.readHandshake(peer, nonce)
                }
                incomingPassword = handshake.password
                val single = handshake.manifest.entries.singleOrNull()
                    ?: error("Le manifeste reçu ne contient pas une archive unique")
                require(single.path == ARCHIVE_ENTRY) { "Archive de migration inattendue" }

                val deferred = CompletableDeferred<Boolean>()
                approval = deferred
                _state.update {
                    it.copy(
                        phase = MigrationPhase.PAIRED,
                        peerDevice = handshake.manifest.deviceName,
                        bytesTotal = handshake.manifest.totalSize,
                        progressText = "Ancien téléphone détecté. Vérifie le nom et la taille.",
                    )
                }
                if (!deferred.await()) {
                    approval = null
                    _state.update {
                        it.copy(
                            phase = MigrationPhase.IDLE,
                            progressText = "Migration refusée : rien n'a été modifié.",
                        )
                    }
                    return@launch
                }
                approval = null

                withContext(Dispatchers.IO) { MigrationTransport.writeAck(peer) }
                _state.update { it.copy(phase = MigrationPhase.TRANSFERRING, bytesDone = 0L) }

                val incoming = File(application.cacheDir, "mosaik_migration_in")
                incoming.mkdirs()
                val archiveFile = File(incoming, ARCHIVE_FILE)
                withContext(Dispatchers.IO) {
                    MigrationTransport.receiveFile(
                        peer,
                        archiveFile,
                        handshake.manifest.totalSize,
                        single.sha256,
                    ) { done, total -> _state.update { it.copy(bytesDone = done, bytesTotal = total) } }
                }
                _state.update { it.copy(progressText = "Transfert vérifié. Fusion sans suppression en cours…") }

                val result = FileInputStream(archiveFile).use { input ->
                    runCatching {
                        archive.restoreForMigration(input, handshake.password, BackupSelection.ALL) { text ->
                            _state.update { it.copy(progressText = text) }
                        }
                    }
                }
                archiveFile.delete()
                val restored = result.getOrThrow()
                _state.update {
                    it.copy(
                        phase = MigrationPhase.DONE,
                        progressText = "",
                        report = listOf(
                            "Migration terminée.",
                            "${restored.mediaRestored} média(s) ajouté(s), ${restored.mediaSkipped} déjà présent(s).",
                            "${restored.vaultRestored} élément(s) du coffre, ${restored.trashRestored} élément(s) de la corbeille.",
                            "Réglages et visages locaux conservés.",
                        ).plus(restored.warnings).joinToString("\n"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(phase = MigrationPhase.ERROR, error = messageOf(e)) }
            } finally {
                incomingPassword?.fill('\u0000')
                closeSockets()
            }
        }
    }

    /** Lance la connexion émetteur après saisie des quatre valeurs affichées par le récepteur. */
    fun startSending() {
        closeAll()
        job = viewModelScope.launch {
            _state.update { it.copy(phase = MigrationPhase.CONNECTING, error = null, report = null) }
            var password: CharArray? = null
            try {
                val host = _state.value.typedHost.trim()
                val port = _state.value.typedPort.trim().toIntOrNull()
                    ?: error("Port invalide")
                val code = _state.value.typedCode.trim()
                val fingerprint = _state.value.typedFingerprint.trim().lowercase()
                require(host.isNotBlank()) { "Saisis l'adresse du nouveau téléphone" }
                require(code.length == 6) { "Saisis le code à 6 chiffres" }
                require(fingerprint.length == MigrationIdentity.SHORT_FINGERPRINT_LENGTH) {
                    "Saisis l'empreinte du récepteur"
                }

                MigrationIdentity.newCertificate(MigrationIdentity.SENDER_ALIAS)
                val peer = withContext(Dispatchers.IO) {
                    MigrationIdentity.clientSocket(
                        MigrationIdentity.SENDER_ALIAS,
                        host,
                        port,
                        fingerprint,
                        20_000,
                    )
                }
                socket = peer

                _state.update { it.copy(progressText = "Connexion sécurisée. Préparation de l'archive…") }
                val outDir = File(application.cacheDir, "mosaik_migration_out")
                outDir.mkdirs()
                val archiveFile = File(outDir, ARCHIVE_FILE)
                password = CharArray(64) { HEX[SecureRandom().nextInt(HEX.length)] }
                FileOutputStream(archiveFile).use { output ->
                    archive.export(output, password!!, _state.value.selection) { text ->
                        _state.update { it.copy(progressText = text) }
                    }
                }

                val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
                val manifest = MigrationManifest.Manifest(
                    deviceName = android.os.Build.MODEL,
                    nonceHex = MigrationManifest.hex(nonce),
                    totalSize = archiveFile.length(),
                    entries = listOf(
                        MigrationManifest.Entry(
                            ARCHIVE_ENTRY,
                            archiveFile.length(),
                            MigrationTransport.sha256(archiveFile),
                        ),
                    ),
                )

                _state.update {
                    it.copy(
                        phase = MigrationPhase.PAIRED,
                        bytesTotal = manifest.totalSize,
                        progressText = "En attente de la confirmation du nouveau téléphone…",
                    )
                }
                withContext(Dispatchers.IO) {
                    MigrationTransport.sendHandshake(peer, code, password!!, manifest)
                }
                password?.fill('\u0000')
                password = null

                _state.update { it.copy(phase = MigrationPhase.TRANSFERRING, bytesDone = 0L) }
                withContext(Dispatchers.IO) {
                    MigrationTransport.sendFile(peer, archiveFile) { done, total ->
                        _state.update { it.copy(bytesDone = done, bytesTotal = total) }
                    }
                }
                archiveFile.delete()
                _state.update {
                    it.copy(
                        phase = MigrationPhase.DONE,
                        progressText = "",
                        report = "Transfert terminé et vérifié. Le nouveau téléphone fusionne les données. " +
                            "Rien n'a été supprimé sur cet appareil.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(phase = MigrationPhase.ERROR, error = messageOf(e)) }
            } finally {
                password?.fill('\u0000')
                closeSockets()
            }
        }
    }

    /** Le récepteur accepte la fusion ; sans appel, rien n'est écrit. */
    fun approve() {
        approval?.complete(true)
        approval = null
    }

    /** Le récepteur refuse : aucun octet du manifeste n'est appliqué. */
    fun reject() {
        approval?.complete(false)
        approval = null
    }

    fun cancel() {
        closeAll()
        _state.update {
            it.copy(
                phase = MigrationPhase.IDLE,
                progressText = "",
                bytesDone = 0L,
                bytesTotal = 0L,
                error = null,
            )
        }
    }

    fun clearError() = _state.update { it.copy(error = null, phase = MigrationPhase.IDLE) }

    private fun closeSockets() {
        runCatching { socket?.close() }
        runCatching { server?.close() }
        socket = null
        server = null
    }

    private fun closeAll() {
        approval?.complete(false)
        approval = null
        job?.cancel()
        job = null
        closeSockets()
    }

    private fun messageOf(e: Exception): String = e.message?.takeIf { it.isNotBlank() }
        ?: "Opération de migration impossible"

    private companion object {
        const val ARCHIVE_ENTRY = "files/archive.bin"
        const val ARCHIVE_FILE = "transfer.bin"
        const val HEX = "0123456789abcdef"
    }
}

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

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.mosaik.gallery.data.backup.BackupCategory
import com.mosaik.gallery.ui.minimumTouchTarget
import java.util.Hashtable
import kotlin.math.roundToInt

/** Écran de migration locale : récepteur ou émetteur, sans caméra ni scan. */
@Composable
fun MigrationScreen(viewModel: MigrationViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val showTransfer = state.phase in setOf(
        MigrationPhase.WAITING,
        MigrationPhase.PAIRED,
        MigrationPhase.TRANSFERRING,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Migration locale", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Les deux téléphones doivent être connectés au même réseau Wi-Fi. " +
                "Le transfert passe uniquement par ce réseau local, sans compte ni serveur externe.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.role == MigrationRole.RECEIVER,
                onClick = { viewModel.setRole(MigrationRole.RECEIVER) },
                label = { Text("Recevoir (nouveau téléphone)") },
                modifier = Modifier.minimumTouchTarget(),
            )
            FilterChip(
                selected = state.role == MigrationRole.SENDER,
                onClick = { viewModel.setRole(MigrationRole.SENDER) },
                label = { Text("Envoyer (ancien téléphone)") },
                modifier = Modifier.minimumTouchTarget(),
            )
        }

        when (state.role) {
            MigrationRole.RECEIVER -> ReceiverSection(viewModel, state)
            MigrationRole.SENDER -> SenderSection(viewModel, state)
        }

        if (showTransfer || state.phase == MigrationPhase.DONE) {
            val fraction = if (state.bytesTotal > 0) {
                (state.bytesDone.toFloat() / state.bytesTotal.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            if (state.phase == MigrationPhase.TRANSFERRING ||
                state.phase == MigrationPhase.PAIRED
            ) {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                Text("${formatSize(state.bytesDone)} / ${formatSize(state.bytesTotal)}")
            }
            if (state.progressText.isNotBlank()) Text(state.progressText)
        }

        state.report?.let { report ->
            Text(
                report,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        state.error?.let { error ->
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = { viewModel.clearError() }) { Text("Réessayer") }
        }

        if (showTransfer || state.phase == MigrationPhase.DONE) {
            OutlinedButton(onClick = { viewModel.cancel() }) { Text("Terminer") }
        }
    }
}

@Composable
private fun ReceiverSection(viewModel: MigrationViewModel, state: MigrationUiState) {
    Text(
        "Sur le nouveau téléphone, prépare la réception puis communique ces valeurs à l'ancien téléphone.",
        style = MaterialTheme.typography.bodyMedium,
    )
    OutlinedButton(
        onClick = { viewModel.startReceiving() },
        enabled = state.phase == MigrationPhase.IDLE,
    ) { Text("Préparer la réception") }

    when (state.phase) {
        MigrationPhase.PREPARING -> Text("Préparation en cours…")
        MigrationPhase.WAITING, MigrationPhase.PAIRED, MigrationPhase.TRANSFERRING -> {
            if (state.qrPayload.isNotBlank()) {
                val qr = remember(state.qrPayload) { qrBitmap(state.qrPayload) }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = qr,
                        contentDescription = "QR code de migration locale",
                        modifier = Modifier.size(220.dp),
                    )
                }
            }
            InfoLine("Adresse", state.sessionIp.orEmpty())
            InfoLine("Port", state.sessionPort.toString())
            InfoLine("Code de jumelage", state.sessionCode)
            InfoLine("Empreinte du récepteur", state.sessionFingerprint)
            Text(
                "Vérifie ces valeurs sur l'ancien téléphone. Les réglages et les visages déjà présents " +
                    "ici ne seront pas écrasés.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.phase == MigrationPhase.PAIRED) {
                InfoLine("Ancien téléphone", state.peerDevice.orEmpty())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.approve() }) { Text("Accepter et recevoir") }
                    OutlinedButton(onClick = { viewModel.reject() }) { Text("Refuser") }
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun SenderSection(viewModel: MigrationViewModel, state: MigrationUiState) {
    val busy = state.phase in setOf(
        MigrationPhase.CONNECTING,
        MigrationPhase.PAIRED,
        MigrationPhase.TRANSFERRING,
    )
    Text(
        "Sur l'ancien téléphone, saisis les valeurs affichées par le nouveau.",
        style = MaterialTheme.typography.bodyMedium,
    )
    OutlinedTextField(
        value = state.typedHost,
        onValueChange = viewModel::setHost,
        label = { Text("Adresse du nouveau téléphone") },
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.typedPort,
        onValueChange = viewModel::setPort,
        label = { Text("Port") },
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.typedCode,
        onValueChange = viewModel::setCode,
        label = { Text("Code de jumelage (6 chiffres)") },
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.typedFingerprint,
        onValueChange = viewModel::setFingerprint,
        label = { Text("Empreinte du récepteur (12 caractères)") },
        singleLine = true,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    )

    Text("Coche ce que tu veux transférer", style = MaterialTheme.typography.titleMedium)
    BackupCategory.entries.forEach { category ->
        val checked = state.selection.isEnabled(category)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumTouchTarget()
                .clickable(enabled = !busy) { viewModel.setCategory(category, !checked) }
                .padding(vertical = 4.dp)
                .semantics(mergeDescendants = true) {
                    role = Role.Checkbox
                    contentDescription = category.label
                    stateDescription = if (checked) "Coché" else "Non coché"
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = !busy,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(category.label)
                Text(
                    category.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Text(
        "Attention : « Photos et vidéos » peut être très volumineux. Vérifie la place libre " +
            "et laisse les deux téléphones sur le même Wi-Fi pendant toute l'opération.",
        style = MaterialTheme.typography.bodySmall,
    )

    Button(
        onClick = { viewModel.startSending() },
        enabled = state.phase == MigrationPhase.IDLE,
    ) { Text("Se connecter et envoyer") }
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isNotBlank()) {
        Text("$label : $value", style = MaterialTheme.typography.bodyMedium)
    }
}

/** QR généré sur l'appareil, sans caméra, sans scan et sans réseau externe. */
private fun qrBitmap(text: String, size: Int = 512): ImageBitmap {
    val hints = Hashtable<EncodeHintType, Any>()
    hints[EncodeHintType.MARGIN] = 1
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size)
    val black = android.graphics.Color.BLACK
    val white = android.graphics.Color.WHITE
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) black else white
        }
    }
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    return bitmap.asImageBitmap()
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes octets"
    bytes < 1024 * 1024 -> "${(bytes / 1024f).roundToInt()} Ko"
    else -> String.format(java.util.Locale.FRANCE, "%.1f Mo", bytes / (1024f * 1024f))
}

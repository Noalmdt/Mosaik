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
package com.mosaik.gallery.feature.vault

import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mosaik.gallery.data.vault.VaultItem
import com.mosaik.gallery.ui.ThumbnailImage

/** Coffre médias : PIN/biométrie, FLAG_SECURE et aperçus déchiffrés temporaires. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(viewModel: VaultViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val items by viewModel.items.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            viewModel.lock(force = true)
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.lock()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun authenticate() {
        if (activity == null) {
            viewModel.reportAuthProblem("Activité introuvable pour l'authentification.")
            return
        }
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val availability = BiometricManager.from(context).canAuthenticate(authenticators)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            viewModel.reportAuthProblem(
                "PIN ou biométrie indisponible sur cet appareil (code $availability).",
            )
            return
        }

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult,
                ) {
                    viewModel.markUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    viewModel.cancelAuthentication()
                    viewModel.reportAuthProblem("Authentification : $errString")
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Déverrouiller le coffre")
            .setSubtitle("PIN ou biométrie de cet appareil")
            .setAllowedAuthenticators(authenticators)
            .build()
        viewModel.beginAuthentication()
        prompt.authenticate(promptInfo)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Coffre protégé", style = MaterialTheme.typography.titleLarge)
        Text(state.status, style = MaterialTheme.typography.bodyMedium)

        if (!state.unlocked) {
            Text(
                text = "Les médias du coffre sont chiffrés avec une clé du Keystore. " +
                    "Le déverrouillage utilise le PIN ou la biométrie déjà configurés " +
                    "sur cet appareil. Les captures d'écran sont bloquées sur cette page.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = { authenticate() }) {
                Text("Déverrouiller le coffre")
            }
        } else {
            if (items.isEmpty()) {
                Text(
                    text = "Aucun média dans le coffre. Dans la galerie, appuie sur « Coffrer » " +
                        "sur une vignette pour y déplacer une photo ou une vidéo.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        VaultItemCard(
                            item = item,
                            preview = viewModel.previewFile(item),
                            onRestore = { viewModel.restore(item.id) },
                            onDelete = { viewModel.askDelete(item.id) },
                        )
                    }
                }
            }
        }
    }

    val deleteId = state.confirmDeleteId
    if (deleteId != null) {
        val name = items.firstOrNull { it.id == deleteId }?.displayName ?: "ce média"
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text("Supprimer définitivement ?") },
            text = {
                Text(
                    "« $name » sera retiré du coffre et son fichier chiffré sera supprimé. " +
                        "Cette action est irréversible. La galerie n'est pas modifiée.",
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.deletePermanently(deleteId) }) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun VaultItemCard(
    item: VaultItem,
    preview: java.io.File?,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThumbnailImage(
                model = preview,
                contentDescription = item.displayName,
                decodeSize = 96.dp,
                modifier = Modifier.size(64.dp),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (item.isVideo) "Vidéo chiffrée" else "Photo chiffrée",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Column {
                TextButton(onClick = onRestore) { Text("Restaurer") }
                TextButton(onClick = onDelete) { Text("Supprimer") }
            }
        }
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

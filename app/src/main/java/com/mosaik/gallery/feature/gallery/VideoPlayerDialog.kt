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
package com.mosaik.gallery.feature.gallery

import android.net.Uri
import android.view.View
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.mosaik.gallery.ui.minimumTouchTarget

/**
 * Lecteur vidéo local, plein écran, basé sur Media3/ExoPlayer.
 *
 * La position est conservée dans l'état Compose sauvegardé : une rotation ou un
 * retour depuis une autre application reprend au même endroit. La vitesse et la
 * sourdine sont propres au player ; le bouton « plein écran » masque les barres
 * système de la fenêtre du dialogue. Aucune donnée ne quitte l'appareil et aucune
 * permission supplémentaire n'est demandée.
 */
@Composable
fun VideoPlayerDialog(
    uri: Uri,
    title: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var resumePositionMs by rememberSaveable(uri.toString()) { mutableLongStateOf(0L) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var speedIndex by rememberSaveable { mutableIntStateOf(0) }
    var muted by rememberSaveable { mutableStateOf(false) }
    var immersive by rememberSaveable { mutableStateOf(false) }

    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    playbackError = describePlaybackError(error.errorCode, error.errorCodeName)
                }
            })
            setMediaItem(MediaItem.fromUri(uri))
            seekTo(resumePositionMs)
            setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
            setVolume(if (muted) 0f else 1f)
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        onDispose {
            resumePositionMs = player.currentPosition
            player.release()
        }
    }

    DisposableEffect(view, immersive) {
        val window = findDialogWindow(view)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (immersive) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    fun close() {
        resumePositionMs = player.currentPosition
        onDismiss()
    }

    fun cycleSpeed() {
        speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size
        player.setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
    }

    fun toggleMute() {
        muted = !muted
        player.setVolume(if (muted) 0f else 1f)
    }

    Dialog(
        onDismissRequest = ::close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = true
                        controllerShowTimeoutMs = CONTROLLER_TIMEOUT_MS
                    }
                },
                update = { view -> view.player = player },
            )

            TextButton(
                onClick = ::close,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .minimumTouchTarget()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .semantics { contentDescription = "Fermer le lecteur vidéo" },
            ) {
                Text(text = "← Retour", color = Color.White)
            }

            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = ::cycleSpeed,
                    modifier = Modifier
                        .width(58.dp)
                        .minimumTouchTarget()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .semantics {
                            contentDescription = "Vitesse de lecture : ${PLAYBACK_SPEEDS[speedIndex]} fois"
                        },
                ) {
                    Text(
                        text = "${PLAYBACK_SPEEDS[speedIndex]}×",
                        color = Color.White,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize,
                    )
                }
                TextButton(
                    onClick = ::toggleMute,
                    modifier = Modifier
                        .width(48.dp)
                        .minimumTouchTarget()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .semantics {
                            contentDescription = if (muted) "Réactiver le son" else "Couper le son"
                        },
                ) {
                    Text(text = if (muted) "🔇" else "🔊", color = Color.White)
                }
                TextButton(
                    onClick = { immersive = !immersive },
                    modifier = Modifier
                        .width(48.dp)
                        .minimumTouchTarget()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .semantics {
                            contentDescription = if (immersive) {
                                "Afficher les barres système"
                            } else {
                                "Masquer les barres système"
                            }
                        },
                ) {
                    Text(text = "⛶", color = Color.White)
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = { player.seekTo((player.currentPosition - JUMP_MS).coerceAtLeast(0L)) },
                    modifier = Modifier
                        .minimumTouchTarget()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .semantics { contentDescription = "Reculer de 10 secondes" },
                ) {
                    Text(text = "−10 s", color = Color.White)
                }
                TextButton(
                    onClick = { player.seekTo(player.currentPosition + JUMP_MS) },
                    modifier = Modifier
                        .minimumTouchTarget()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .semantics { contentDescription = "Avancer de 10 secondes" },
                ) {
                    Text(text = "+10 s", color = Color.White)
                }
            }

            playbackError?.let { message ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(16.dp),
                ) {
                    Text(text = message, color = Color.White)
                }
            }
        }
    }
}

/** Remonte l'arbre de la vue Compose pour trouver la fenêtre du dialogue. */
private fun findDialogWindow(view: View): Window? {
    var parent: View? = view
    while (parent != null) {
        val dialogWindow = (parent.parent as? DialogWindowProvider)?.window
        if (dialogWindow != null) return dialogWindow
        parent = parent.parent as? View
    }
    return null
}

/**
 * Traduit un code Media3 en message actionnable. Fonction pure : testable sur JVM
 * sans installer les classes Android du player.
 */
internal fun describePlaybackError(code: Int, codeName: String): String = when (code) {
    ERROR_IO_NO_PERMISSION -> "Accès au fichier refusé : vérifiez les permissions de lecture."
    ERROR_IO_FILE_NOT_FOUND -> "Fichier vidéo introuvable ou déplacé."
    ERROR_PARSING_CONTAINER_UNSUPPORTED,
    ERROR_DECODING_FORMAT_UNSUPPORTED,
    ERROR_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> "Format vidéo non pris en charge par cet appareil."
    ERROR_DECODER_INIT_FAILED,
    ERROR_DECODING_FAILED,
    -> "Le décodeur vidéo n'a pas pu lire ce fichier."
    ERROR_IO_NETWORK_CONNECTION_FAILED,
    ERROR_IO_NETWORK_CONNECTION_TIMEOUT,
    ERROR_IO_BAD_HTTP_STATUS,
    -> "Impossible d'ouvrir la source vidéo."
    else -> "Lecture impossible : $codeName"
}

// Valeurs de androidx.media3.common.PlaybackException (constantes compilées en literals).
private const val ERROR_IO_NO_PERMISSION = 2006
private const val ERROR_IO_FILE_NOT_FOUND = 2005
private const val ERROR_PARSING_CONTAINER_UNSUPPORTED = 3003
private const val ERROR_DECODING_FORMAT_UNSUPPORTED = 4005
private const val ERROR_DECODING_FORMAT_EXCEEDS_CAPABILITIES = 4004
private const val ERROR_DECODER_INIT_FAILED = 4001
private const val ERROR_DECODING_FAILED = 4003
private const val ERROR_IO_NETWORK_CONNECTION_FAILED = 2001
private const val ERROR_IO_NETWORK_CONNECTION_TIMEOUT = 2002
private const val ERROR_IO_BAD_HTTP_STATUS = 2004

private val PLAYBACK_SPEEDS = floatArrayOf(1f, 1.25f, 1.5f, 2f, 0.75f)
private const val JUMP_MS = 10_000L
private const val CONTROLLER_TIMEOUT_MS = 4_000

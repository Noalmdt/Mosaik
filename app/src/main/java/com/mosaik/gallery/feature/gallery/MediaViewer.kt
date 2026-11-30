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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mosaik.gallery.domain.model.MediaItem
import com.mosaik.gallery.ui.minimumTouchTarget

/** Visionneuse V1 : plein écran, balayage, zoom et commandes masquables. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewer(
    state: ViewerUiState,
    onDismiss: () -> Unit,
    onVault: (MediaItem) -> Unit,
    onTrash: (MediaItem) -> Unit,
    onFavorite: (MediaItem) -> Unit,
    onEdit: (MediaItem) -> Unit,
    onShare: (MediaItem) -> Unit,
    onOpenVideo: (MediaItem) -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = state.initialIndex,
        pageCount = { state.items.size },
    )
    val current = state.items.getOrNull(pagerState.currentPage)
    var controlsVisible by remember { mutableStateOf(true) }
    val overlay = Color.Black.copy(alpha = 0.6f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = state.items[page]
                ZoomableItem(
                    item = item,
                    onTap = {
                        if (item.isVideo) onOpenVideo(item) else controlsVisible = !controlsVisible
                    },
                )
            }

            if (controlsVisible && current != null) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 32.dp)) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(overlay)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumTouchTarget(),
                        ) {
                            Text(text = "← Retour", color = Color.White)
                        }
                        Text(
                            text = "${pagerState.currentPage + 1} / ${state.items.size}",
                            color = Color.White,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = current.displayName,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(2f),
                        )
                        TextButton(
                            onClick = { onFavorite(current) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumTouchTarget()
                                .semantics {
                                    contentDescription = if (current.isLocalFavorite) {
                                        "Retirer des favoris"
                                    } else {
                                        "Ajouter aux favoris"
                                    }
                                    stateDescription = if (current.isLocalFavorite) {
                                        "Actif"
                                    } else {
                                        "Inactif"
                                    }
                                },
                        ) {
                            Text(
                                text = if (current.isLocalFavorite) "★" else "☆",
                                color = if (current.isLocalFavorite) {
                                    Color(0xFFFFD54F)
                                } else {
                                    Color.White
                                },
                                fontSize = 18.sp,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(overlay)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    ) {
                        ViewerAction(label = "Coffrer") { onVault(current) }
                        ViewerAction(label = "Corbeille") { onTrash(current) }
                        ViewerAction(label = "Partager") { onShare(current) }
                        if (current.isVideo) {
                            ViewerAction(label = "Lire") { onOpenVideo(current) }
                        } else {
                            ViewerAction(label = "Modifier") { onEdit(current) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.ViewerAction(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.weight(1f, fill = false).minimumTouchTarget(),
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun ZoomableItem(
    item: MediaItem,
    onTap: () -> Unit,
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    LaunchedEffect(item.uri) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(MIN_SCALE, MAX_SCALE)
        if (scale <= MIN_SCALE) {
            offsetX = 0f
            offsetY = 0f
        } else {
            offsetX += offsetChange.x
            offsetY += offsetChange.y
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onTap() }
            }
            .transformable(state = transformState)
            .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offsetX,
                translationY = offsetY,
            ),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = item.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        if (item.isVideo) {
            Text(
                text = "▶ Lire la vidéo",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Lire la vidéo ${item.displayName}" },
            )
        }
    }
}

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f

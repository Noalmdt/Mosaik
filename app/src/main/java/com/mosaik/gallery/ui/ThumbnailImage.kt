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
package com.mosaik.gallery.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.Transformation
import kotlin.math.roundToInt

/**
 * Vignette Coil dont le décodage est borné avant affichage.
 *
 * Sans taille explicite, Coil décode la photo source en pleine résolution puis
 * `ContentScale.Crop` la réduit à l'écran : dans une grille paginée, cela multiplie
 * les bitmaps lourds pour rien. La taille demandée est convertie en pixels avec la
 * densité courante, puis Coil met en cache cette variante.
 */
@Composable
fun ThumbnailImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    decodeSize: Dp = 192.dp,
    transformations: List<Transformation> = emptyList(),
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { decodeSize.toPx().roundToInt() }.coerceAtLeast(1)
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(sizePx)
        .transformations(transformations)
        .build()
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}

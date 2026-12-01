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
package com.mosaik.gallery.domain.ai

/**
 * Facteur de réduction `inSampleSize` utilisé avant de décoder une image.
 * Fonction pure, partagée par les analyseurs : testable sans Android.
 *
 * Le facteur est une puissance de deux ; le plus grand côté après réduction
 * ne dépasse pas `targetSize`, comme dans l'ancienne boucle locale.
 */
fun sampleSizeFor(width: Int, height: Int, targetSize: Int): Int {
    require(targetSize > 0) { "La taille cible doit être positive" }
    require(width >= 0 && height >= 0) { "Les dimensions ne peuvent pas être négatives" }
    val largestSide = maxOf(width, height)
    var sampleSize = 1
    while (largestSide / sampleSize > targetSize) {
        sampleSize *= 2
    }
    return sampleSize
}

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
package com.mosaik.gallery.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mosaik.gallery.data.settings.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F5E5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC2E2DD),
    onPrimaryContainer = Color(0xFF00403C),
    secondary = Color(0xFF8C6D54),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF1DAC4),
    onSecondaryContainer = Color(0xFF3A2513),
    background = Color(0xFFFAF8F5),
    onBackground = Color(0xFF1C1B19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFEDE8E1),
    onSurfaceVariant = Color(0xFF4D4943),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA4C9C4),
    onPrimary = Color(0xFF0A3230),
    primaryContainer = Color(0xFF274946),
    onPrimaryContainer = Color(0xFFC2E2DD),
    secondary = Color(0xFFD5B597),
    onSecondary = Color(0xFF3C2715),
    secondaryContainer = Color(0xFF533D27),
    onSecondaryContainer = Color(0xFFF1DAC4),
    background = Color(0xFF121413),
    onBackground = Color(0xFFE6E2DE),
    surface = Color(0xFF1C1F1E),
    onSurface = Color(0xFFE6E2DE),
    surfaceVariant = Color(0xFF2E302F),
    onSurfaceVariant = Color(0xFFC2C5C1),
)

@Composable
fun MosaikTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

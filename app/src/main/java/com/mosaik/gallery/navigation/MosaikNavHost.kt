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
package com.mosaik.gallery.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mosaik.gallery.MosaikApplication
import com.mosaik.gallery.feature.albums.AlbumsScreen
import com.mosaik.gallery.feature.albums.AlbumsViewModel
import com.mosaik.gallery.feature.analysis.AnalysisScreen
import com.mosaik.gallery.feature.analysis.AnalysisViewModel
import com.mosaik.gallery.feature.backup.BackupScreen
import com.mosaik.gallery.feature.backup.BackupViewModel
import com.mosaik.gallery.feature.editor.EditorScreen
import com.mosaik.gallery.feature.editor.EditorTarget
import com.mosaik.gallery.feature.editor.EditorViewModel
import com.mosaik.gallery.feature.gallery.GalleryScreen
import com.mosaik.gallery.feature.gallery.GalleryViewModel
import com.mosaik.gallery.feature.migration.MigrationScreen
import com.mosaik.gallery.feature.migration.MigrationViewModel
import com.mosaik.gallery.feature.people.PeopleScreen
import com.mosaik.gallery.feature.people.PeopleViewModel
import com.mosaik.gallery.feature.settings.SettingsScreen
import com.mosaik.gallery.feature.settings.SettingsViewModel
import com.mosaik.gallery.feature.trash.TrashScreen
import com.mosaik.gallery.feature.trash.TrashViewModel
import com.mosaik.gallery.feature.vault.VaultScreen
import com.mosaik.gallery.feature.vault.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MosaikNavHost(application: MosaikApplication, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    var menuExpanded by remember { mutableStateOf(false) }
    val route = navController.currentBackStackEntry?.destination?.route
    val title = when {
        route?.startsWith("editor") == true -> "Editeur"
        route == "albums" -> "Albums"
        route?.startsWith("album?") == true -> "Album"
        route == "settings" -> "Réglages"
        route == "people" -> "Personnes"
        route == "analysis" -> "Analyse locale"
        route == "vault" -> "Coffre protégé"
        route == "trash" -> "Corbeille"
        route == "backup" -> "Sauvegarde locale"
        route == "migration" -> "Migration locale"
        else -> "Mosaïk"
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                actions = {
                    TextButton(onClick = { navController.navigate("vault") }) {
                        Text("Coffre")
                    }
                    TextButton(onClick = { navController.navigate("people") }) {
                        Text("Personnes")
                    }
                    TextButton(onClick = { menuExpanded = true }) {
                        Text("Menu")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Galerie") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("gallery")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Albums") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("albums")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Analyse locale") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("analysis")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Corbeille") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("trash")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Sauvegarde locale") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("backup")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Migration locale") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("migration")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Réglages") },
                            onClick = {
                                menuExpanded = false
                                navController.navigate("settings")
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier.padding(padding),
            color = MaterialTheme.colorScheme.background,
        ) {
            NavHost(navController = navController, startDestination = "gallery") {
                composable("gallery") {
                    val viewModel: GalleryViewModel = viewModel(
                        factory = application.container.galleryViewModelFactory(),
                    )
                    GalleryScreen(
                        viewModel = viewModel,
                        onEdit = { item ->
                            navController.navigate(
                                "editor/${item.mediaStoreId}/${Uri.encode(item.uri.toString())}",
                            )
                        },
                    )
                }
                composable("albums") {
                    val viewModel: AlbumsViewModel = viewModel(
                        factory = application.container.albumsViewModelFactory,
                    )
                    AlbumsScreen(
                        viewModel = viewModel,
                        onOpenAlbum = { album ->
                            navController.navigate(
                                "album?folder=${Uri.encode(album.relativePath)}" +
                                    "&volume=${Uri.encode(album.volumeName)}",
                            )
                        },
                        onOpenVirtualAlbum = { album ->
                            navController.navigate(
                                "album?category=${Uri.encode(album.kind.navigationKey)}",
                            )
                        },
                    )
                }
                composable(
                    route = "album?folder={folder}&volume={volume}&category={category}",
                    arguments = listOf(
                        navArgument("folder") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("volume") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("category") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val folder = entry.arguments?.getString("folder")
                    val volume = entry.arguments?.getString("volume")
                    val category = entry.arguments?.getString("category")
                    val viewModel: GalleryViewModel = viewModel(
                        key = "album-$folder-$volume-$category",
                        factory = application.container.galleryViewModelFactory(
                            folder,
                            volume,
                            category,
                        ),
                    )
                    GalleryScreen(
                        viewModel = viewModel,
                        onEdit = { item ->
                            navController.navigate(
                                "editor/${item.mediaStoreId}/${Uri.encode(item.uri.toString())}",
                            )
                        },
                    )
                }
                composable("settings") {
                    val viewModel: SettingsViewModel = viewModel(
                        factory = application.container.settingsViewModelFactory,
                    )
                    SettingsScreen(viewModel = viewModel)
                }
                composable("people") {
                    val viewModel: PeopleViewModel = viewModel(
                        factory = application.container.peopleViewModelFactory,
                    )
                    PeopleScreen(viewModel = viewModel)
                }
                composable("analysis") {
                    val viewModel: AnalysisViewModel = viewModel(
                        factory = application.container.analysisViewModelFactory,
                    )
                    AnalysisScreen(viewModel = viewModel)
                }
                composable("vault") {
                    val viewModel: VaultViewModel = viewModel(
                        factory = application.container.vaultViewModelFactory,
                    )
                    VaultScreen(viewModel = viewModel)
                }
                composable("trash") {
                    val viewModel: TrashViewModel = viewModel(
                        factory = application.container.trashViewModelFactory,
                    )
                    TrashScreen(viewModel = viewModel)
                }
                composable("backup") {
                    val viewModel: BackupViewModel = viewModel(
                        factory = application.container.backupViewModelFactory,
                    )
                    BackupScreen(viewModel = viewModel)
                }
                composable("migration") {
                    val viewModel: MigrationViewModel = viewModel(
                        factory = application.container.migrationViewModelFactory,
                    )
                    MigrationScreen(viewModel = viewModel)
                }
                composable(
                    route = "editor/{mediaId}/{uri}",
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.LongType },
                        navArgument("uri") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val mediaId = entry.arguments?.getLong("mediaId") ?: 0L
                    val uri = Uri.parse(Uri.decode(entry.arguments?.getString("uri").orEmpty()))
                    val viewModel: EditorViewModel = viewModel(
                        factory = application.container.editorViewModelFactory,
                    )
                    LaunchedEffect(mediaId, uri) {
                        viewModel.setTarget(EditorTarget(mediaId, uri))
                    }
                    EditorScreen(viewModel = viewModel)
                }
            }
        }
    }
}

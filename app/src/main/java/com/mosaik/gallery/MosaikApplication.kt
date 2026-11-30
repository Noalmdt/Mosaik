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
package com.mosaik.gallery

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mosaik.gallery.data.ai.LocalAnalysisIndexer
import com.mosaik.gallery.data.ai.SecureAnalysisStore
import com.mosaik.gallery.data.backup.BackupArchive
import com.mosaik.gallery.data.database.MosaikDatabase
import com.mosaik.gallery.data.editor.EditStore
import com.mosaik.gallery.data.faces.FaceIndexer
import com.mosaik.gallery.data.faces.SecureFaceStore
import com.mosaik.gallery.data.mediastore.MediaStoreIndexer
import com.mosaik.gallery.data.repository.MediaRepository
import com.mosaik.gallery.data.settings.SettingsDataStore
import com.mosaik.gallery.data.trash.TrashRepository
import com.mosaik.gallery.data.vault.MediaStoreDeleter
import com.mosaik.gallery.data.vault.VaultRepository
import com.mosaik.gallery.feature.albums.AlbumsViewModel
import com.mosaik.gallery.feature.analysis.AnalysisViewModel
import com.mosaik.gallery.feature.backup.BackupViewModel
import com.mosaik.gallery.feature.editor.EditorViewModel
import com.mosaik.gallery.feature.faces.FacePrototypeViewModel
import com.mosaik.gallery.feature.gallery.GalleryViewModel
import com.mosaik.gallery.feature.migration.MigrationViewModel
import com.mosaik.gallery.feature.people.PeopleViewModel
import com.mosaik.gallery.feature.settings.SettingsViewModel
import com.mosaik.gallery.feature.trash.TrashViewModel
import com.mosaik.gallery.feature.vault.VaultViewModel

/**
 * Conteneur de dépendances simple, sans framework d'injection.
 *
 * Le projet reste mono-module pendant les premières phases afin de limiter le
 * temps de compilation sur une machine à 2 cœurs. Les paquets respectent déjà
 * la séparation core / data / domain / feature validée dans l'architecture.
 */
class AppContainer(private val application: Application) {

    private val database = MosaikDatabase.create(application)
    private val mediaDao = database.mediaDao()

    val settings = SettingsDataStore(application)
    val editStore = EditStore(application)
    val mediaRepository = MediaRepository(mediaDao, MediaStoreIndexer(application, mediaDao))
    private val mediaStoreDeleter = MediaStoreDeleter(application)
    val vaultRepository = VaultRepository(application, mediaStoreDeleter)
    val trashRepository = TrashRepository(application, mediaStoreDeleter)
    val backupArchive = BackupArchive(
        application,
        mediaDao,
        settings,
        mediaRepository,
        vaultRepository,
        trashRepository,
    )

    // Répertoire distinct : la migration et la sauvegarde peuvent être lancées séparément
    // sans écraser le ZIP temporaire de l'autre opération.
    private val migrationArchive = BackupArchive(
        application,
        mediaDao,
        settings,
        mediaRepository,
        vaultRepository,
        trashRepository,
        java.io.File(application.cacheDir, "mosaik_migration_archive"),
    )

    fun galleryViewModelFactory(
        folder: String? = null,
        volume: String? = null,
        category: String? = null,
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            GalleryViewModel(
                application,
                mediaRepository,
                vaultRepository,
                trashRepository,
                folder,
                volume,
                category,
            )
        }
    }

    val albumsViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AlbumsViewModel(mediaRepository) }
    }

    val vaultViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { VaultViewModel(vaultRepository) }
    }

    val trashViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { TrashViewModel(trashRepository, mediaRepository) }
    }

    val settingsViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { SettingsViewModel(settings) }
    }

    val backupViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { BackupViewModel(application, backupArchive) }
    }

    val migrationViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { MigrationViewModel(application, migrationArchive) }
    }

    val editorViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { EditorViewModel(application, editStore) }
    }

    val facePrototypeViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { FacePrototypeViewModel(application) }
    }

    private val secureFaceStore = SecureFaceStore(application)
    private val faceIndexer = FaceIndexer(application)

    val peopleViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { PeopleViewModel(secureFaceStore, faceIndexer, settings) }
    }

    private val secureAnalysisStore = SecureAnalysisStore(application)
    private val localAnalysisIndexer = LocalAnalysisIndexer(application)

    val analysisViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AnalysisViewModel(secureAnalysisStore, localAnalysisIndexer, mediaRepository)
        }
    }
}

class MosaikApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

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
package com.mosaik.gallery.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mosaik.gallery.data.mediastore.MediaVolumes
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.nio.charset.StandardCharsets

@Database(
    entities = [MediaItemEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class MosaikDatabase : RoomDatabase() {

    abstract fun mediaDao(): MediaDao

    companion object {
        private const val DATABASE_NAME = "mosaik_index.db"

        /**
         * Ouvre l'index avec SQLCipher. La bibliothèque native doit être chargée
         * avant toute opération de base, conformément à la documentation SQLCipher.
         */
        fun create(context: Context): MosaikDatabase {
            System.loadLibrary("sqlcipher")
            val app = context.applicationContext
            val passphrase = DatabasePassphrase(app).get()
            removePlaintextIndex(app)
            return Room.databaseBuilder(app, MosaikDatabase::class.java, DATABASE_NAME)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }

        /**
         * L'index n'est qu'un cache reconstruit depuis MediaStore : l'ancien
         * fichier en clair est supprimé au premier lancement chiffré. Les médias,
         * les favoris privés (eux-mêmes dans l'index chiffré), les visages, le
         * coffre et la corbeille ne sont pas touchés.
         */
        private fun removePlaintextIndex(context: Context) {
            val database = context.getDatabasePath(DATABASE_NAME)
            if (!database.exists()) return

            val header = ByteArray(PLAIN_HEADER.size)
            database.inputStream().use { input -> input.read(header) }
            if (!isPlainSqliteHeader(header)) return

            for (suffix in listOf("", "-wal", "-shm", "-journal")) {
                val file = if (suffix.isEmpty()) database else File(database.path + suffix)
                if (file.exists() && !file.delete()) {
                    throw IllegalStateException("Impossible de supprimer l'index en clair : ${file.name}")
                }
            }
        }
    }
}

/**
 * L'index est un simple cache : la colonne du volume d'origine est ajoutée sans
 * toucher aux médias, favoris, visages, coffre ou corbeille. Les entrées déjà
 * présentes sont supposées venir du stockage interne, comme avant cette version.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE media_items ADD COLUMN volumeName TEXT NOT NULL " +
                "DEFAULT '${MediaVolumes.PRIMARY}'",
        )
    }
}

/**
 * Ajout du favori privé : aucun média n'est modifié et rien n'est écrit dans
 * MediaStore. Les entrées existantes ne sont pas favorites au départ.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE media_items ADD COLUMN isLocalFavorite INTEGER NOT NULL DEFAULT 0",
        )
    }
}

/** Un fichier SQLite non chiffré commence toujours par cette signature. */
internal fun isPlainSqliteHeader(header: ByteArray): Boolean =
    header.size >= PLAIN_HEADER.size &&
        header.copyOf(PLAIN_HEADER.size).contentEquals(PLAIN_HEADER)

private val PLAIN_HEADER = "SQLite format 3\u0000".toByteArray(StandardCharsets.US_ASCII)

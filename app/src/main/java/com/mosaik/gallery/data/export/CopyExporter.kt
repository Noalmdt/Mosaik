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
package com.mosaik.gallery.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.mosaik.gallery.domain.model.MediaItem
import com.mosaik.gallery.domain.saf.SafAccessOperation
import com.mosaik.gallery.domain.saf.SafAccessPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Exporte des copies dans un dossier choisi via Android (SAF), sans toucher aux originaux. */
object CopyExporter {

    suspend fun copyToTree(
        context: Context,
        treeUri: Uri,
        items: List<MediaItem>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            if (items.isEmpty()) throw IllegalStateException("Aucun média sélectionné")
            val resolver = context.contentResolver
            runCatching {
                saf(SafAccessOperation.EXPORT) {
                    resolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
            }
            val parentUri = saf(SafAccessOperation.EXPORT) {
                DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri),
                )
            }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            var copied = 0
            items.forEachIndexed { index, item ->
                val name = "${stamp}_${index + 1}_${safeName(item.displayName)}"
                val mime = item.mimeType.ifBlank { "application/octet-stream" }
                val document = saf(SafAccessOperation.EXPORT) {
                    DocumentsContract.createDocument(resolver, parentUri, mime, name)
                        ?: throw IllegalStateException("Dossier de destination inaccessible")
                }
                val output = saf(SafAccessOperation.EXPORT) {
                    resolver.openOutputStream(document, "w")
                        ?: throw IllegalStateException("Dossier de destination inaccessible")
                }
                output.use { stream ->
                    // La source n'est pas une URI SAF : ses erreurs gardent leur message d'origine.
                    resolver.openInputStream(item.uri).use { input ->
                        if (input == null) {
                            throw IllegalStateException("Média source illisible : ${item.displayName}")
                        }
                        input.copyTo(stream, BUFFER_SIZE)
                    }
                }
                copied++
            }
            copied
        }
    }

    private inline fun <T> saf(operation: SafAccessOperation, block: () -> T): T =
        try {
            block()
        } catch (error: Exception) {
            throw SafAccessPolicy.wrap(operation, error)
        }

    private fun safeName(name: String): String {
        val cleaned = name.trim().replace(Regex("[/\\\\:]"), "_")
        return cleaned.ifBlank { "media" }.take(MAX_NAME_LENGTH)
    }

    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_NAME_LENGTH = 100
}

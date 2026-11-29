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
package com.mosaik.gallery.data.exif

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.mosaik.gallery.domain.exif.ExifCoordinates
import com.mosaik.gallery.domain.exif.ExifDetails
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lit l'EXIF directement dans le fichier local. Aucun envoi, aucune carte. */
object ExifReader {

    suspend fun read(context: Context, uri: Uri): Result<ExifDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Impossible d'ouvrir ce fichier")
                input.use { stream ->
                    val bytes = RawExifGpsReader.readLimited(stream)
                    val directGps = RawExifGpsReader.read(bytes)
                    val exif = ExifInterface(ByteArrayInputStream(bytes))
                    val position = FloatArray(2)
                    val hasPosition = exif.getLatLong(position)
                    val rawLatitude = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)
                    val rawLatitudeRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
                    val rawLongitude = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)
                    val rawLongitudeRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)
                    ExifDetails(
                        make = exif.getAttribute(ExifInterface.TAG_MAKE),
                        model = exif.getAttribute(ExifInterface.TAG_MODEL),
                        software = exif.getAttribute(ExifInterface.TAG_SOFTWARE),
                        dateTime = exif.getAttribute(ExifInterface.TAG_DATETIME),
                        orientation = exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_UNDEFINED,
                        ).takeIf { it != ExifInterface.ORIENTATION_UNDEFINED },
                        imageWidth = exif.getAttributeInt(
                            ExifInterface.TAG_IMAGE_WIDTH,
                            0,
                        ).takeIf { it > 0 },
                        imageHeight = exif.getAttributeInt(
                            ExifInterface.TAG_IMAGE_LENGTH,
                            0,
                        ).takeIf { it > 0 },
                        exposureTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME),
                        fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER),
                        iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS),
                        focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH),
                        latitude = directGps?.latitude ?: if (hasPosition) {
                            position[0].toDouble()
                        } else {
                            ExifCoordinates.parse(rawLatitude, rawLatitudeRef)
                        },
                        longitude = directGps?.longitude ?: if (hasPosition) {
                            position[1].toDouble()
                        } else {
                            ExifCoordinates.parse(rawLongitude, rawLongitudeRef)
                        },
                    )
                }
            }
        }
}

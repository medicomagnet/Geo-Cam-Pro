package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaActionSound
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.example.data.repository.GeoPhotoRepository
import com.example.domain.model.GeoPhoto
import com.example.domain.model.GpsLocationSnapshot
import com.example.domain.model.WatermarkConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class PhotoCaptureManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val watermarkRenderer: WatermarkRenderer,
    private val geoPhotoRepository: GeoPhotoRepository
) {
    suspend fun captureAndSavePhoto(
        imageCapture: ImageCapture,
        frozenGps: GpsLocationSnapshot,
        watermarkConfig: WatermarkConfig,
        customNote: String,
        shutterSoundEnabled: Boolean
    ): GeoPhoto {
        val captureTimeMillis = System.currentTimeMillis()
        if (shutterSoundEnabled) {
            runCatching {
                val sound = MediaActionSound()
                sound.play(MediaActionSound.SHUTTER_CLICK)
            }
        }

        val imageProxy = takePictureProxy(imageCapture)

        return withContext(Dispatchers.Default) {
            var workingBitmap: Bitmap? = null
            try {
                val buffer = imageProxy.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val infoRotation = imageProxy.imageInfo.rotationDegrees
                imageProxy.close()

                val exifOrientation = runCatching {
                    ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_UNDEFINED
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_UNDEFINED)

                val decodeOptions = BitmapFactory.Options().apply {
                    inMutable = true
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                    ?: error("Failed to decode captured JPEG image")

                workingBitmap = rotateBitmapIfNeeded(rawBitmap, exifOrientation, infoRotation)
                if (workingBitmap !== rawBitmap) {
                    rawBitmap.recycle()
                }

                val addressDisplay = if (frozenGps.isAddressPending || frozenGps.addressLine.isBlank()) {
                    "Coordinates Only – Offline Capture"
                } else {
                    frozenGps.addressLine
                }

                val payload = WatermarkPayload(
                    dateTimeText = GeoFormatters.formatIstDateTime(captureTimeMillis),
                    addressText = addressDisplay,
                    coordinatesText = GeoFormatters.formatCoordinates(frozenGps.latitude, frozenGps.longitude),
                    accuracyText = GeoFormatters.formatAccuracy(frozenGps.accuracyMeters),
                    mapsUrlText = GeoFormatters.buildShortMapsDisplayUrl(frozenGps.latitude, frozenGps.longitude),
                    customNote = customNote.trim()
                )

                watermarkRenderer.burnWatermark(workingBitmap, payload, watermarkConfig)

                val widthPx = workingBitmap.width
                val heightPx = workingBitmap.height
                val fileName = buildFileName(captureTimeMillis)

                val saved = withContext(Dispatchers.IO) {
                    saveBitmapToMediaStore(
                        bitmap = workingBitmap,
                        displayName = fileName,
                        gps = frozenGps,
                        captureTimeMillis = captureTimeMillis,
                        customNote = customNote.trim()
                    )
                }

                val photo = GeoPhoto(
                    id = 0L,
                    mediaStoreUri = saved.uri.toString(),
                    displayName = fileName,
                    latitude = frozenGps.latitude,
                    longitude = frozenGps.longitude,
                    accuracyMeters = frozenGps.accuracyMeters,
                    address = if (frozenGps.isAddressPending) "" else frozenGps.addressLine,
                    locality = frozenGps.locality,
                    customNote = customNote.trim(),
                    captureTimeMillis = captureTimeMillis,
                    gpsTimeMillis = frozenGps.gpsSatelliteUtcMillis,
                    isAddressPending = frozenGps.isAddressPending || frozenGps.addressLine.isBlank(),
                    isMockLocation = frozenGps.isMockLocation,
                    isClockMismatch = frozenGps.isClockMismatch,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    fileSizeBytes = saved.fileSizeBytes,
                    templateUsed = watermarkConfig.template
                )

                val insertedId = geoPhotoRepository.insertPhoto(photo)
                photo.copy(id = insertedId)
            } finally {
                runCatching { imageProxy.close() }
                workingBitmap?.let {
                    if (!it.isRecycled) it.recycle()
                }
            }
        }
    }

    private suspend fun takePictureProxy(imageCapture: ImageCapture): ImageProxy =
        suspendCancellableCoroutine { cont ->
            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        if (cont.isActive) {
                            cont.resume(image)
                        } else {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (cont.isActive) {
                            cont.resumeWithException(exception)
                        }
                    }
                }
            )
        }

    private fun rotateBitmapIfNeeded(
        bitmap: Bitmap,
        exifOrientation: Int,
        infoRotationDegrees: Int
    ): Bitmap {
        val matrix = Matrix()
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> {
                if (infoRotationDegrees != 0) {
                    matrix.postRotate(infoRotationDegrees.toFloat())
                }
            }
        }

        if (matrix.isIdentity) return bitmap
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        return if (rotated.isMutable) rotated else rotated.copy(Bitmap.Config.ARGB_8888, true).also {
            if (rotated !== it) rotated.recycle()
        }
    }

    private data class SavedFileResult(
        val uri: Uri,
        val fileSizeBytes: Long
    )

    private fun saveBitmapToMediaStore(
        bitmap: Bitmap,
        displayName: String,
        gps: GpsLocationSnapshot,
        captureTimeMillis: Long,
        customNote: String
    ): SavedFileResult {
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GeoCam")
                put(MediaStore.Images.Media.DATE_TAKEN, captureTimeMillis)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore entry")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)) {
                        error("JPEG compression failed")
                    }
                } ?: error("Unable to open MediaStore output stream")

                resolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                    writeExifMetadata(
                        exif = ExifInterface(pfd.fileDescriptor),
                        gps = gps,
                        captureTimeMillis = captureTimeMillis,
                        customNote = customNote
                    )
                }

                val publishValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, publishValues, null, null)

                val sizeBytes = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
                return SavedFileResult(uri = uri, fileSizeBytes = sizeBytes)
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        } else {
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val geoCamDir = File(picturesDir, "GeoCam")
            if (!geoCamDir.exists()) geoCamDir.mkdirs()
            val outFile = File(geoCamDir, displayName)

            FileOutputStream(outFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)) {
                    error("JPEG compression failed")
                }
            }

            writeExifMetadata(
                exif = ExifInterface(outFile.absolutePath),
                gps = gps,
                captureTimeMillis = captureTimeMillis,
                customNote = customNote
            )

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DATA, outFile.absolutePath)
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATE_TAKEN, captureTimeMillis)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: Uri.fromFile(outFile)
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/jpeg"), null)
            return SavedFileResult(uri = uri, fileSizeBytes = outFile.length())
        }
    }

    private fun writeExifMetadata(
        exif: ExifInterface,
        gps: GpsLocationSnapshot,
        captureTimeMillis: Long,
        customNote: String
    ) {
        exif.setLatLong(gps.latitude, gps.longitude)
        gps.altitudeMeters?.let { exif.setAltitude(it) }
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())

        val exifLocalFmt = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        val localStr = exifLocalFmt.format(Date(captureTimeMillis))
        exif.setAttribute(ExifInterface.TAG_DATETIME, localStr)
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, localStr)
        exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, localStr)

        val utcDateFmt = SimpleDateFormat("yyyy:MM:dd", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val utcTimeFmt = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val gpsDate = Date(if (gps.gpsSatelliteUtcMillis > 0L) gps.gpsSatelliteUtcMillis else captureTimeMillis)
        exif.setAttribute(ExifInterface.TAG_GPS_DATESTAMP, utcDateFmt.format(gpsDate))
        exif.setAttribute(ExifInterface.TAG_GPS_TIMESTAMP, utcTimeFmt.format(gpsDate))
        exif.setAttribute(ExifInterface.TAG_MAKE, Build.MANUFACTURER ?: "Android")
        exif.setAttribute(ExifInterface.TAG_MODEL, Build.MODEL ?: "Device")

        val comment = buildString {
            append("GeoCam Pro | Acc ±${gps.accuracyMeters.toInt()}m")
            if (customNote.isNotBlank()) append(" | Note: $customNote")
        }
        exif.setAttribute(ExifInterface.TAG_USER_COMMENT, comment)
        exif.saveAttributes()
    }

    private fun buildFileName(epochMillis: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        return "GEOCAM_${fmt.format(Date(epochMillis))}.jpg"
    }
}

package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URL
import java.util.UUID

data class SavedMedia(
    val mediaUrl: String,
    val mediaType: String, // "IMAGE" or "VIDEO"
    val thumbnailUrl: String = "",
)

/**
 * Copies zero-permission Android Photo/Video Picker selections into app-private internal storage
 * using a single-pass read with layered stream fallbacks (openInputStream, openAssetFileDescriptor,
 * openFileDescriptor) plus ImageDecoder (API 28+) / BitmapFactory decoding so HEIC/WebP/JPEG/PNG/
 * MP4/WebM and cloud picker URIs work reliably without broad storage permissions.
 */
object MediaStorageHelper {
    private const val TAG = "MediaStorageHelper"
    private const val MEDIA_DIR = "media"
    private const val MAX_DIMENSION = 1080
    private const val THUMB_MAX_DIMENSION = 720
    private const val JPEG_QUALITY = 86
    private const val MAX_MEDIA_BYTES = 60L * 1024L * 1024L // 60 MB safety cap

    /**
     * Converts a `file:///...` URI string into a `File` for reliable Coil/VideoView loading,
     * leaving `http://`, `https://`, and `content://` URIs untouched.
     */
    fun toCoilModel(uriOrPath: String): Any {
        if (uriOrPath.startsWith("file://")) {
            val path = Uri.parse(uriOrPath).path
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists()) return file
            }
        } else if (uriOrPath.startsWith("/")) {
            val file = File(uriOrPath)
            if (file.exists()) return file
        }
        return uriOrPath
    }

    suspend fun savePickedMedia(context: Context, sourceUri: Uri): Result<SavedMedia> =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            tryTakePersistablePermission(appContext, sourceUri)

            val tempFile = copyUriToTempFile(appContext, sourceUri)
                ?: return@withContext Result.failure(
                    IllegalStateException("Could not open the selected file. Please pick a photo or video stored on your device.")
                )

            try {
                if (!tempFile.exists() || tempFile.length() == 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("The selected file appears to be empty. Please choose another item.")
                    )
                }

                val mimeType = resolveMimeType(appContext, sourceUri, tempFile)
                if (mimeType.startsWith("video/") || looksLikeVideoFile(tempFile)) {
                    persistVideoFromTempFile(appContext, tempFile, mimeType)
                } else {
                    persistImageFromTempFile(appContext, tempFile, mimeType)
                }
            } finally {
                tempFile.delete()
            }
        }

    suspend fun savePickedImage(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            tryTakePersistablePermission(appContext, sourceUri)

            val tempFile = copyUriToTempFile(appContext, sourceUri)
                ?: return@withContext Result.failure(
                    IllegalStateException("Could not open the selected image. Please pick another photo.")
                )

            try {
                if (!tempFile.exists() || tempFile.length() == 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("The selected image is empty. Please pick another photo.")
                    )
                }
                val mimeType = resolveMimeType(appContext, sourceUri, tempFile)
                persistImageFromTempFile(appContext, tempFile, mimeType).map { it.mediaUrl }
            } finally {
                tempFile.delete()
            }
        }

    private fun tryTakePersistablePermission(context: Context, uri: Uri) {
        if (uri.scheme == "content") {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Transient Photo Picker grants do not support persistable permission — safe to ignore.
            } catch (_: Exception) {
                // Ignore unsupported URI providers.
            }
        }
    }

    /**
     * Reads [sourceUri] exactly ONCE into a local cache file using multiple fallbacks.
     * Reading once prevents ContentProvider failures on second/third open attempts.
     */
    private fun copyUriToTempFile(context: Context, sourceUri: Uri): File? {
        val tempFile = File(context.cacheDir, "pick_${UUID.randomUUID()}.tmp")

        fun writeStream(input: InputStream): Boolean {
            return try {
                input.use { src ->
                    FileOutputStream(tempFile).use { dst ->
                        val buffer = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val read = src.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_MEDIA_BYTES) {
                                return false
                            }
                            dst.write(buffer, 0, read)
                        }
                    }
                }
                tempFile.exists() && tempFile.length() > 0L
            } catch (e: Exception) {
                Log.w(TAG, "Stream copy failed for $sourceUri", e)
                tempFile.delete()
                false
            }
        }

        // Strategy 1: direct file URI
        if (sourceUri.scheme == "file") {
            val filePath = sourceUri.path
            if (!filePath.isNullOrBlank()) {
                val srcFile = File(filePath)
                if (srcFile.exists() && srcFile.canRead()) {
                    if (writeStream(FileInputStream(srcFile))) return tempFile
                }
            }
        }

        // Strategy 2: ContentResolver.openInputStream
        try {
            val stream = context.contentResolver.openInputStream(sourceUri)
            if (stream != null && writeStream(stream)) return tempFile
        } catch (e: Exception) {
            Log.w(TAG, "openInputStream failed for $sourceUri: ${e.message}")
        }

        // Strategy 3: ContentResolver.openAssetFileDescriptor
        try {
            context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { afd ->
                if (writeStream(afd.createInputStream())) return tempFile
            }
        } catch (e: Exception) {
            Log.w(TAG, "openAssetFileDescriptor failed for $sourceUri: ${e.message}")
        }

        // Strategy 4: ContentResolver.openFileDescriptor
        try {
            context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                if (writeStream(FileInputStream(pfd.fileDescriptor))) return tempFile
            }
        } catch (e: Exception) {
            Log.w(TAG, "openFileDescriptor failed for $sourceUri: ${e.message}")
        }

        // Strategy 5: HTTP/HTTPS remote URI fallback
        if (sourceUri.scheme == "http" || sourceUri.scheme == "https") {
            try {
                if (writeStream(URL(sourceUri.toString()).openStream())) return tempFile
            } catch (e: Exception) {
                Log.w(TAG, "URL stream failed for $sourceUri: ${e.message}")
            }
        }

        tempFile.delete()
        return null
    }

    private fun persistImageFromTempFile(
        context: Context,
        tempFile: File,
        mimeType: String,
    ): Result<SavedMedia> {
        val mediaFolder = ensureMediaFolder(context)
        val outFile = File(mediaFolder, "media_${UUID.randomUUID()}.jpg")

        // 1. Preferred on API 28+: ImageDecoder (supports JPEG, PNG, WebP, HEIC, HEIF, AVIF, BMP, GIF + auto-EXIF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(tempFile)
                val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > MAX_DIMENSION) {
                        val ratio = MAX_DIMENSION.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1),
                        )
                    }
                }
                FileOutputStream(outFile).use { fos ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                }
                decoded.recycle()
                if (outFile.exists() && outFile.length() > 0L) {
                    val savedUri = Uri.fromFile(outFile).toString()
                    return Result.success(SavedMedia(savedUri, "IMAGE", savedUri))
                }
            } catch (e: Exception) {
                Log.w(TAG, "ImageDecoder failed, falling back to BitmapFactory: ${e.message}")
            }
        }

        // 2. Fallback: BitmapFactory from local tempFile (single disk file, never re-opens ContentProvider)
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            val sampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            } else {
                1
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts)
            if (decoded != null) {
                val orientation = try {
                    ExifInterface(tempFile.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } catch (_: Exception) {
                    ExifInterface.ORIENTATION_NORMAL
                }
                val rotated = applyExifRotation(decoded, orientation)
                val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                }
                if (scaled !== rotated) scaled.recycle()
                if (rotated !== decoded) rotated.recycle()
                decoded.recycle()
                if (outFile.exists() && outFile.length() > 0L) {
                    val savedUri = Uri.fromFile(outFile).toString()
                    return Result.success(SavedMedia(savedUri, "IMAGE", savedUri))
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "BitmapFactory fallback failed: ${e.message}")
        }

        // 3. Final safety fallback: copy raw file so Coil can still render formats like SVG/WebP/GIF directly
        return try {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() } ?: guessImageExtension(tempFile)
            val rawOut = File(mediaFolder, "media_${UUID.randomUUID()}.$ext")
            tempFile.copyTo(rawOut, overwrite = true)
            val savedUri = Uri.fromFile(rawOut).toString()
            Result.success(SavedMedia(savedUri, "IMAGE", savedUri))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not save selected image. Please try another photo."))
        }
    }

    private fun persistVideoFromTempFile(
        context: Context,
        tempFile: File,
        mimeType: String,
    ): Result<SavedMedia> {
        return try {
            val mediaFolder = ensureMediaFolder(context)
            val id = UUID.randomUUID().toString()
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() } ?: "mp4"
            val videoFile = File(mediaFolder, "video_$id.$ext")
            tempFile.copyTo(videoFile, overwrite = true)

            val thumbFile = File(mediaFolder, "thumb_$id.jpg")
            val thumbUrl = generateVideoThumbnail(videoFile, thumbFile).orEmpty()

            Result.success(
                SavedMedia(
                    mediaUrl = Uri.fromFile(videoFile).toString(),
                    mediaType = "VIDEO",
                    thumbnailUrl = thumbUrl,
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not save selected video. Please try a smaller clip."))
        }
    }

    /**
     * Fast, non-blocking check for an already-generated poster thumbnail path for a video.
     * Never invokes MediaMetadataRetriever on the UI thread.
     */
    fun existingThumbnailUriFor(mediaUrl: String, mediaType: String): String? {
        if (!mediaType.equals("VIDEO", ignoreCase = true)) return mediaUrl
        val path = Uri.parse(mediaUrl).path ?: return null
        val file = File(path)
        if (!file.exists()) return null
        val name = file.nameWithoutExtension
        if (!name.startsWith("video_")) return null
        val thumbFile = File(file.parentFile, "thumb_${name.removePrefix("video_")}.jpg")
        return if (thumbFile.exists()) Uri.fromFile(thumbFile).toString() else null
    }

    /**
     * Generates a poster thumbnail for a video on Dispatchers.IO if it doesn't exist yet.
     */
    suspend fun ensureVideoThumbnail(mediaUrl: String): String? = withContext(Dispatchers.IO) {
        val path = Uri.parse(mediaUrl).path ?: return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        val name = file.nameWithoutExtension
        if (!name.startsWith("video_")) return@withContext null
        val thumbFile = File(file.parentFile, "thumb_${name.removePrefix("video_")}.jpg")
        if (thumbFile.exists()) return@withContext Uri.fromFile(thumbFile).toString()
        generateVideoThumbnail(file, thumbFile)
    }

    private fun generateVideoThumbnail(videoFile: File, thumbFile: File): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            val scaled = scaleDownIfNeeded(frame, THUMB_MAX_DIMENSION)
            FileOutputStream(thumbFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, fos)
            }
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
            Uri.fromFile(thumbFile).toString()
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    private fun resolveMimeType(context: Context, uri: Uri, tempFile: File): String {
        val resolverType = try {
            context.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        if (!resolverType.isNullOrBlank() && resolverType != "application/octet-stream") {
            return resolverType.lowercase()
        }
        val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString()).lowercase()
        if (ext.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it.lowercase() }
        }
        if (looksLikeVideoFile(tempFile)) return "video/mp4"
        return "image/${guessImageExtension(tempFile)}"
    }

    private fun looksLikeVideoFile(file: File): Boolean {
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(12)
                val read = input.read(header)
                if (read < 8) return false
                // MP4 / MOV / 3GP: "ftyp" at offset 4..7
                val isIsoMp4 = header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte()
                // Note: HEIC/HEIF also use ftyp box; exclude heic/heix/hevc/mif1/msf1/avif
                if (isIsoMp4 && read >= 12) {
                    val brand = String(header, 8, 4, Charsets.US_ASCII).lowercase()
                    val imageBrands = setOf("heic", "heix", "hevc", "hevx", "heim", "heis", "mif1", "msf1", "avif", "avis")
                    if (brand in imageBrands) return false
                    return true
                }
                // WebM / MKV EBML magic bytes: 1A 45 DF A3
                header[0] == 0x1A.toByte() &&
                    header[1] == 0x45.toByte() &&
                    header[2] == 0xDF.toByte() &&
                    header[3] == 0xA3.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun guessImageExtension(file: File): String {
        return try {
            FileInputStream(file).use { input ->
                val h = ByteArray(12)
                val n = input.read(h)
                when {
                    n >= 3 && h[0] == 0xFF.toByte() && h[1] == 0xD8.toByte() && h[2] == 0xFF.toByte() -> "jpg"
                    n >= 4 && h[0] == 0x89.toByte() && h[1] == 0x50.toByte() && h[2] == 0x4E.toByte() && h[3] == 0x47.toByte() -> "png"
                    n >= 4 && h[0] == 0x47.toByte() && h[1] == 0x49.toByte() && h[2] == 0x46.toByte() -> "gif"
                    n >= 12 && h[0] == 'R'.code.toByte() && h[8] == 'W'.code.toByte() && h[9] == 'E'.code.toByte() -> "webp"
                    else -> "jpg"
                }
            }
        } catch (_: Exception) {
            "jpg"
        }
    }

    private fun ensureMediaFolder(context: Context): File =
        File(context.filesDir, MEDIA_DIR).apply { if (!exists()) mkdirs() }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        if (largest > maxDim) {
            val half = largest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}

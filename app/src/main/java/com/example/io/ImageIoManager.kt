package com.example.io

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import java.io.File
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Handles memory-safe Bitmap decoding with EXIF orientation normalization
 * and full-resolution JPEG export.
 */
object ImageIoManager {

    private const val TAG = "ImageIoManager"
    internal fun previewLimit(heap: Long, lowRam: Boolean) = when {
        lowRam || heap <= 128L * 1024 * 1024 -> 1280
        heap <= 192L * 1024 * 1024 -> 1600
        else -> 1920
    }

    private fun previewLimit(context: Context) = previewLimit(
        Runtime.getRuntime().maxMemory(),
        context.getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
    )

    data class DecodedPlate(
        val bitmap: Bitmap,
        val originalWidth: Int,
        val originalHeight: Int,
        val isRawDng: Boolean = false
    )

    internal fun isRawMimeOrExtension(context: Context, uri: Uri): Boolean {
        val mime = try {
            context.contentResolver.getType(uri)?.lowercase(Locale.US) ?: ""
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query MIME type for $uri", e)
            ""
        }
        if (mime.contains("dng") || mime.contains("raw") || mime.contains("x-adobe") ||
            mime.contains("x-canon") || mime.contains("x-nikon") || mime.contains("x-sony")
        ) {
            return true
        }
        val pathStr = (uri.lastPathSegment ?: uri.toString()).lowercase(Locale.US)
        return pathStr.endsWith(".dng") || pathStr.endsWith(".raw") || pathStr.endsWith(".cr2") ||
            pathStr.endsWith(".nef") || pathStr.endsWith(".arw") || pathStr.endsWith(".rw2") ||
            pathStr.endsWith(".orf") || pathStr.endsWith(".pef")
    }

    private fun ensureSoftwareArgb8888(source: Bitmap): Bitmap {
        if (source.config == Bitmap.Config.ARGB_8888) return source
        return try {
            val converted = source.copy(Bitmap.Config.ARGB_8888, false)
            if (converted != null && converted !== source && !source.isRecycled) {
                source.recycle()
                converted
            } else {
                converted ?: source
            }
        } catch (_: OutOfMemoryError) {
            source
        }
    }

    private fun clampBitmapMaxDimension(source: Bitmap, maxDim: Int): Bitmap {
        val argbSource = ensureSoftwareArgb8888(source)
        val maxSide = max(argbSource.width, argbSource.height)
        if (maxSide <= maxDim || maxDim <= 0) return argbSource
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val targetW = max(1, (argbSource.width * scale).roundToInt())
        val targetH = max(1, (argbSource.height * scale).roundToInt())
        return try {
            val scaled = Bitmap.createScaledBitmap(argbSource, targetW, targetH, true)
            if (scaled != argbSource && !argbSource.isRecycled) {
                argbSource.recycle()
            }
            ensureSoftwareArgb8888(scaled)
        } catch (_: OutOfMemoryError) {
            argbSource
        }
    }

    private fun decodeScaledPlate(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        logTagContext: String,
        isRaw: Boolean = isRawMimeOrExtension(context, uri),
        triedImageDecoder: Boolean = false
    ): DecodedPlate? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val rawW = boundsOptions.outWidth
            val rawH = boundsOptions.outHeight

            val exifOrientation = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Throwable) {
                ExifInterface.ORIENTATION_NORMAL
            }

            var decoded: Bitmap? = null
            if (rawW > 0 && rawH > 0) {
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(rawW, rawH, maxDimension, maxDimension)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
                    }
                }
                decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
            }

            // Fallback to ExifInterface embedded preview if a RAW container returned null or a tiny IFD0 sub-thumbnail
            if (maxDimension != Int.MAX_VALUE && (decoded == null || (isRaw && max(decoded.width, decoded.height) < 512))) {
                val exifPreview = try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).thumbnailBitmap
                    }
                } catch (_: Throwable) {
                    null
                }
                if (exifPreview != null && (decoded == null || exifPreview.width > decoded.width)) {
                    if (decoded != null && decoded != exifPreview && !decoded.isRecycled) {
                        decoded.recycle()
                    }
                    decoded = exifPreview
                }
            }

            // Universal API 28+ ImageDecoder software fallback for HEIC/AVIF/modern containers
            // Note: ImageDecoder already applies EXIF orientation automatically.
            var decodedViaImageDecoder = false
            if (decoded == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !triedImageDecoder) {
                decoded = decodeViaImageDecoder(context, uri, maxDimension)?.bitmap
                decodedViaImageDecoder = decoded != null
            }

            val validBitmap = decoded ?: return null

            val orientedRaw = if (decodedViaImageDecoder) {
                validBitmap
            } else {
                applyExifOrientation(validBitmap, exifOrientation)
            }
            val oriented = clampBitmapMaxDimension(orientedRaw, maxDimension)

            val isSwapped = exifOrientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                exifOrientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
            val fullW = if (rawW > 0 && rawH > 0) (if (isSwapped) rawH else rawW) else oriented.width
            val fullH = if (rawW > 0 && rawH > 0) (if (isSwapped) rawW else rawH) else oriented.height

            DecodedPlate(
                bitmap = oriented,
                originalWidth = max(oriented.width, fullW),
                originalHeight = max(oriented.height, fullH),
                isRawDng = isRaw
            )
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Insufficient memory to decode $logTagContext", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode $logTagContext bitmap from URI: $uri", e)
            null
        }
    }

    suspend fun decodeFromUri(context: Context, uri: Uri, previewLimit: Int = previewLimit(context)): DecodedPlate? = withContext(Dispatchers.IO) {
        val raw = isRawMimeOrExtension(context, uri)
        // ImageDecoder reads oriented dimensions and decodes to preview size from one source.
        // Keep the existing RAW/legacy decoder as a fallback.
        val useImageDecoder = !raw && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        if (useImageDecoder) {
            decodeViaImageDecoder(context, uri, previewLimit)?.let { return@withContext it }
        }
        decodeScaledPlate(
            context = context,
            uri = uri,
            maxDimension = previewLimit,
            logTagContext = "preview",
            isRaw = raw,
            triedImageDecoder = useImageDecoder
        )
    }

    suspend fun decodeHighResBitmapForExport(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val targetCap = Int.MAX_VALUE
        val raw = isRawMimeOrExtension(context, uri)
        val modern = !raw && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        if (modern) {
            decodeViaImageDecoder(context, uri, targetCap)?.let { return@withContext it.bitmap }
        }
        decodeScaledPlate(
            context = context,
            uri = uri,
            maxDimension = targetCap,
            logTagContext = "high-resolution export",
            isRaw = raw,
            triedImageDecoder = modern
        )?.bitmap
    }

    private fun decodeViaImageDecoder(context: Context, uri: Uri, maxDim: Int): DecodedPlate? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            var originalWidth = 0
            var originalHeight = 0
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                val w = info.size.width
                val h = info.size.height
                originalWidth = w
                originalHeight = h
                val maxSide = max(w, h)
                if (maxSide > maxDim && maxDim > 0) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(max(1, (w * scale).roundToInt()), max(1, (h * scale).roundToInt()))
                }
            }
            DecodedPlate(ensureSoftwareArgb8888(bitmap), originalWidth, originalHeight)
        } catch (t: Throwable) {
            Log.w(TAG, "ImageDecoder failed", t)
            null
        }
    }

    suspend fun saveBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        cancelled: () -> Boolean = { false }
    ): String? = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val fileName = "FORTNOX_${timestamp}.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.WIDTH, bitmap.width)
            put(MediaStore.Images.Media.HEIGHT, bitmap.height)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/FortnoxLab"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        var itemUri: Uri? = null
        var published = false
        val temp = File.createTempFile("export-", ".jpg", context.cacheDir)
        try {
            ensureActive()
            if (cancelled()) return@withContext null
            temp.outputStream().buffered().use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it))
            }
            // The decoder has already oriented and converted pixels to sRGB.
            // Never carry GPS, a stale thumbnail or the original rotation across.
            ExifInterface(temp.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(ExifInterface.TAG_COLOR_SPACE, "1")
                setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, bitmap.width.toString())
                setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, bitmap.height.toString())
                saveAttributes()
            }
            ensureActive()
            if (cancelled()) return@withContext null
            itemUri = resolver.insert(collection, contentValues) ?: return@withContext null
            checkNotNull(resolver.openOutputStream(itemUri)).use { stream ->
                temp.inputStream().use { input -> input.copyTo(stream, 65536) }
            }
            ensureActive()
            if (cancelled()) return@withContext null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publishValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                check(resolver.update(itemUri, publishValues, null, null) == 1)
            }
            published = true
            fileName
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save exported bitmap to MediaStore", e)
            null
        } finally {
            temp.delete()
            if (!published) itemUri?.let { uri ->
                try {
                    resolver.delete(uri, null, null)
                } catch (deleteError: Exception) {
                    Log.w(TAG, "Failed to clean up pending MediaStore entry: $uri", deleteError)
                }
            }

        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight || halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) {
                bitmap.recycle()
            }
            rotated
        } catch (e: OutOfMemoryError) {
            bitmap
        }
    }
}

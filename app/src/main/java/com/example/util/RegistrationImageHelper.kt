package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.data.WebpUploadAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object RegistrationImageHelper {

    private const val DRAFT_MEDIA_DIR = "registration_draft_media"

    private fun draftMediaDir(context: Context): File {
        return File(context.applicationContext.filesDir, DRAFT_MEDIA_DIR).apply { mkdirs() }
    }

    fun createCameraOutputUri(context: Context, prefix: String): Pair<Uri, File> {
        val dir = draftMediaDir(context)
        val file = File(dir, "${prefix}_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /**
     * Immediately copies a picked content:// or file:// URI into app-private persistent storage
     * so temporary Photo Picker permissions or cache purges never lose the user's photo mid-form.
     */
    suspend fun copyUriToSafeFile(context: Context, uri: Uri, prefix: String): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                if (uri.scheme == "file") {
                    val existing = uri.path?.let { File(it) }
                    if (existing != null && existing.exists() && existing.length() > 0L) {
                        if (existing.parentFile?.absolutePath == draftMediaDir(appCtx).absolutePath) {
                            return@runCatching existing
                        }
                        val dest = File(draftMediaDir(appCtx), "${prefix}_src_${System.currentTimeMillis()}.img")
                        existing.inputStream().use { input ->
                            FileOutputStream(dest).use { output -> input.copyTo(output) }
                        }
                        return@runCatching dest.takeIf { it.exists() && it.length() > 0L }
                    }
                }
                val dest = File(draftMediaDir(appCtx), "${prefix}_src_${System.currentTimeMillis()}.img")
                val copied = appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                        true
                    }
                } ?: false
                if (copied && dest.exists() && dest.length() > 0L) dest else {
                    dest.delete()
                    null
                }
            }.getOrNull()
        }

    fun decodeFilePreviewSafe(filePath: String, maxDim: Int = 720): Bitmap? {
        if (filePath.isBlank()) return null
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    suspend fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            val safeFile = if (uri.scheme == "file") {
                uri.path?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            } else {
                copyUriToSafeFile(context, uri, "decode")
            }

            if (safeFile != null) {
                val fromFile = decodeOrientedFromFile(safeFile, maxDim)
                if (fromFile != null) return@withContext fromFile
            }

            // Fallback direct stream decode if copying wasn't possible
            decodeOrientedFromUri(context, uri, maxDim)
        }

    private fun decodeOrientedFromFile(file: File, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(file.absolutePath, boundsOpts) }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val rotationDegrees = runCatching {
            val exif = ExifInterface(file.absolutePath)
            exifOrientationToDegrees(
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            )
        }.getOrDefault(0f)

        val attempts = listOf(
            maxDim to Bitmap.Config.ARGB_8888,
            (maxDim * 3 / 4).coerceAtLeast(640) to Bitmap.Config.RGB_565,
            640 to Bitmap.Config.RGB_565
        )
        for ((limit, config) in attempts) {
            val decoded = try {
                var sampleSize = 1
                while (boundsOpts.outWidth / sampleSize > limit || boundsOpts.outHeight / sampleSize > limit) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = config
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (_: OutOfMemoryError) {
                null
            } catch (_: Throwable) {
                null
            }
            if (decoded != null) {
                return rotateIfNeeded(decoded, rotationDegrees)
            }
        }
        return null
    }

    private fun decodeOrientedFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    val exif = ExifInterface(stream)
                    exifOrientationToDegrees(
                        exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    )
                }.getOrDefault(0f)
            } ?: 0f

            rotateIfNeeded(rawBitmap, rotationDegrees)
        }.getOrNull()
    }

    private fun exifOrientationToDegrees(orientation: Int): Float = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    private fun rotateIfNeeded(rawBitmap: Bitmap, rotationDegrees: Float): Bitmap {
        if (rotationDegrees == 0f) return rawBitmap
        return try {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                .also { if (it !== rawBitmap) rawBitmap.recycle() }
        } catch (_: Throwable) {
            rawBitmap
        }
    }

    /**
     * Crops [sourceBitmap] using normalized viewport parameters (scale >= 1f, panX/panY normalized
     * to viewport offset) and compresses cleanly into persistent WebP <= [maxBytes] (~18-20 KB).
     */
    suspend fun cropAndCompressWebp(
        context: Context,
        sourceBitmap: Bitmap,
        targetAspect: Float,
        scale: Float,
        offsetFractionX: Float,
        offsetFractionY: Float,
        rotationDegrees: Float = 0f,
        sourceUriString: String = "",
        outputWidth: Int,
        outputHeight: Int,
        filePrefix: String,
        maxBytes: Int = 20 * 1024
    ): WebpUploadAsset? = withContext(Dispatchers.IO) {
        runCatching {
            val rotatedBitmap = if (rotationDegrees % 360f != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true)
            } else {
                sourceBitmap
            }

            val srcW = rotatedBitmap.width.toFloat()
            val srcH = rotatedBitmap.height.toFloat()
            val srcAspect = srcW / srcH

            val baseCropW: Float
            val baseCropH: Float
            if (srcAspect > targetAspect) {
                baseCropH = srcH
                baseCropW = baseCropH * targetAspect
            } else {
                baseCropW = srcW
                baseCropH = baseCropW / targetAspect
            }

            val effScale = scale.coerceIn(1f, 5f)
            val cropW = (baseCropW / effScale).coerceIn(16f, srcW)
            val cropH = (baseCropH / effScale).coerceIn(16f, srcH)

            val centerX = (srcW / 2f) - (offsetFractionX * cropW)
            val centerY = (srcH / 2f) - (offsetFractionY * cropH)

            val left = (centerX - cropW / 2f).coerceIn(0f, (srcW - cropW).coerceAtLeast(0f)).roundToInt()
            val top = (centerY - cropH / 2f).coerceIn(0f, (srcH - cropH).coerceAtLeast(0f)).roundToInt()
            val widthInt = cropW.roundToInt().coerceIn(1, rotatedBitmap.width - left)
            val heightInt = cropH.roundToInt().coerceIn(1, rotatedBitmap.height - top)

            val cropped = Bitmap.createBitmap(rotatedBitmap, left, top, widthInt, heightInt)
            if (rotatedBitmap !== sourceBitmap) rotatedBitmap.recycle()

            val working = Bitmap.createScaledBitmap(cropped, outputWidth, outputHeight, true)
            if (cropped !== working) cropped.recycle()

            val webpBytes = compressToTargetWebpBytes(working, maxBytes)
            working.recycle()

            val outDir = draftMediaDir(context)
            val outFile = File(outDir, "${filePrefix}_${System.currentTimeMillis()}.webp")
            FileOutputStream(outFile).use { it.write(webpBytes) }

            WebpUploadAsset(
                filePath = outFile.absolutePath,
                sizeBytes = webpBytes.size,
                label = outFile.name,
                sourceUri = sourceUriString
            )
        }.getOrNull()
    }

    fun encodeWebpFileToDataUrl(filePath: String): String {
        val file = File(filePath)
        if (!file.exists()) return ""
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return ""
        val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        return "data:image/webp;base64,$b64"
    }

    @Suppress("DEPRECATION")
    fun compressToTargetWebpBytes(bitmap: Bitmap, maxBytes: Int = 20 * 1024): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

        var current = bitmap
        var bestBytes = ByteArray(0)
        var scaleStep = 0

        while (scaleStep < 5) {
            for (quality in intArrayOf(86, 76, 66, 56, 46, 36, 28, 20)) {
                val baos = ByteArrayOutputStream()
                current.compress(format, quality, baos)
                val bytes = baos.toByteArray()
                bestBytes = bytes
                if (bytes.size <= maxBytes) {
                    if (current !== bitmap) current.recycle()
                    return bytes
                }
            }
            val nextW = (current.width * 0.82f).roundToInt().coerceAtLeast(160)
            val nextH = (current.height * 0.82f).roundToInt().coerceAtLeast(100)
            if (nextW == current.width && nextH == current.height) break
            val scaled = Bitmap.createScaledBitmap(current, nextW, nextH, true)
            if (current !== bitmap) current.recycle()
            current = scaled
            scaleStep++
        }

        if (current !== bitmap) current.recycle()
        return bestBytes
    }
}

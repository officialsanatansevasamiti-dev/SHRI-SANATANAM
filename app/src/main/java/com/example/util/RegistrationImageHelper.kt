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

    fun createCameraOutputUri(context: Context, prefix: String): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    suspend fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sampleSize = 1
                while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null

                val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        val exif = ExifInterface(stream)
                        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    }.getOrDefault(0f)
                } ?: 0f

                if (rotationDegrees == 0f) {
                    rawBitmap
                } else {
                    val matrix = Matrix().apply { postRotate(rotationDegrees) }
                    Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                        .also { if (it !== rawBitmap) rawBitmap.recycle() }
                }
            }.getOrNull()
        }

    /**
     * Crops [sourceBitmap] using normalized viewport parameters (scale >= 1f, panX/panY normalized
     * to viewport offset) and compresses cleanly into WebP <= [maxBytes] (~18-20 KB).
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

            val outDir = File(context.cacheDir, "cropped_webp").apply { mkdirs() }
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

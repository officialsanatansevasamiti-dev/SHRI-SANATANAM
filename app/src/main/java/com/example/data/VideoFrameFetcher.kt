package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Zero-dependency Coil Fetcher that extracts and disk-caches a REAL first frame
 * from remote/local video URLs (.mp4, .mov, .webm, .m4v, .3gp) via MediaMetadataRetriever,
 * so video stories, Drishyam tiles, and video posts never fall back to a static logo.
 */
class VideoFrameFetcher(
    private val context: Context,
    private val url: String,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val cleanUrl = url.substringBefore("#").trim()
        if (cleanUrl.isBlank()) return null

        val cacheDir = File(context.cacheDir, "sanatanam_video_frames").apply { mkdirs() }
        val cacheKey = sha256(cleanUrl)
        val cachedFile = File(cacheDir, "$cacheKey.jpg")

        if (cachedFile.exists() && cachedFile.length() > 128L) {
            val bmp = BitmapFactory.decodeFile(cachedFile.absolutePath)
            if (bmp != null) {
                return DrawableResult(
                    drawable = BitmapDrawable(context.resources, bmp),
                    isSampled = true,
                    dataSource = DataSource.DISK
                )
            }
        }

        val retriever = MediaMetadataRetriever()
        val rawFrame: Bitmap? = try {
            val headers = buildHeaders(context, cleanUrl)
            if (cleanUrl.startsWith("http://", ignoreCase = true) ||
                cleanUrl.startsWith("https://", ignoreCase = true)
            ) {
                retriever.setDataSource(cleanUrl, headers)
            } else {
                retriever.setDataSource(cleanUrl)
            }
            retriever.getFrameAtTime(100_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }

        if (rawFrame == null) return null

        val scaled = scaleDownIfNeeded(rawFrame, maxDimPx = 720)
        runCatching {
            FileOutputStream(cachedFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
            }
        }

        return DrawableResult(
            drawable = BitmapDrawable(context.resources, scaled),
            isSampled = scaled !== rawFrame,
            dataSource = DataSource.NETWORK
        )
    }

    private fun buildHeaders(ctx: Context, targetUrl: String): HashMap<String, String> {
        val headers = HashMap<String, String>()
        headers["User-Agent"] = USER_AGENT_HEADER
        runCatching {
            val cookies = SanatanamNetworkClient.cookieJar(ctx).snapshotCookies()
            val host = android.net.Uri.parse(targetUrl).host.orEmpty().lowercase()
            val matching = cookies.filter {
                val dom = it.domain.trimStart('.').lowercase()
                host.endsWith(dom)
            }
            if (matching.isNotEmpty()) {
                headers["Cookie"] = matching.joinToString("; ") { "${it.name}=${it.value}" }
            }
        }
        return headers
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDimPx: Int): Bitmap {
        val maxSide = maxOf(src.width, src.height)
        if (maxSide <= maxDimPx || maxSide <= 0) return src
        val ratio = maxDimPx.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    class Factory(private val context: Context) : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!isVideoUrl(data)) return null
            return VideoFrameFetcher(context.applicationContext, data, options)
        }
    }

    companion object {
        private val VIDEO_EXT_REGEX = Regex("\\.(mp4|mov|webm|m4v|3gp)(\\?.*|#.*)?$", RegexOption.IGNORE_CASE)

        fun isVideoUrl(raw: String?): Boolean {
            val clean = raw.orEmpty().trim()
            if (clean.isBlank()) return false
            return VIDEO_EXT_REGEX.containsMatchIn(clean)
        }
    }
}

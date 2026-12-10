package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import com.example.data.EffectiveBrandingState
import com.example.data.GranthalayPinStore
import com.example.data.IshtDevtaOption
import com.example.data.PersonalizedLogoStore
import com.example.data.PinnedBookEntry
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min

enum class PinShortcutOutcome {
    PIN_REQUEST_SENT,
    UPDATED_EXISTING,
    LAUNCHER_UNSUPPORTED,
    FAILED
}

data class PinShortcutResult(
    val outcome: PinShortcutOutcome,
    val message: String
)

object GranthalayShortcutHelper {
    const val ACTION_PIN_SHORTCUT_CALLBACK = "com.example.action.PIN_SHORTCUT_CALLBACK"

    suspend fun pinOrUpdateBookShortcut(
        context: Context,
        entry: PinnedBookEntry
    ): PinShortcutResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val coverBitmap = loadBookCoverBitmap(appContext, entry.coverUrl, maxDimension = 384)
        val logoBitmap = loadLogoBitmap(appContext)
        val compositeBitmap = createShortcutCompositeBitmap(
            coverBitmap = coverBitmap,
            logoBitmap = logoBitmap,
            sizePx = 256
        )

        val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IconCompat.createWithAdaptiveBitmap(compositeBitmap)
        } else {
            IconCompat.createWithBitmap(compositeBitmap)
        }

        val launchIntent = GranthalayPinStore.buildLaunchBookIntent(
            context = appContext,
            entry = entry,
            openReader = entry.openReaderDirectly
        )

        val shortTitle = entry.title.trim().take(28).ifBlank { "सनातन ग्रंथ" }
        val longTitle = entry.title.trim().take(64).ifBlank { shortTitle }

        val shortcutInfo = ShortcutInfoCompat.Builder(appContext, entry.shortcutId)
            .setShortLabel(shortTitle)
            .setLongLabel(longTitle)
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()

        // Re-enable if it had been previously disabled when removed
        runCatching {
            ShortcutManagerCompat.enableShortcuts(appContext, listOf(shortcutInfo))
        }

        val livePinnedIds = GranthalayPinStore.getLiveLauncherPinnedShortcutIds(appContext)
        if (livePinnedIds != null && livePinnedIds.contains(entry.shortcutId)) {
            val updated = runCatching {
                ShortcutManagerCompat.updateShortcuts(appContext, listOf(shortcutInfo))
            }.getOrDefault(false)
            GranthalayPinStore.savePinnedShortcutRecord(appContext, entry)
            return@withContext if (updated) {
                PinShortcutResult(
                    PinShortcutOutcome.UPDATED_EXISTING,
                    "होम स्क्रीन शॉर्टकट का आइकन व विवरण अपडेट हो गया है (डुप्लिकेट नहीं बना)।"
                )
            } else {
                PinShortcutResult(
                    PinShortcutOutcome.UPDATED_EXISTING,
                    "यह पुस्तक पहले से होम स्क्रीन पर जुड़ी है।"
                )
            }
        }

        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
            return@withContext PinShortcutResult(
                PinShortcutOutcome.LAUNCHER_UNSUPPORTED,
                "आपके मोबाइल लॉन्चर द्वारा डायरेक्ट होम स्क्रीन पिन समर्थित नहीं है। आप नीचे दिए Web लिंक या विजेट विकल्प का उपयोग कर सकते हैं।"
            )
        }

        val callbackIntent = Intent(appContext, GranthalayPinReceiver::class.java).apply {
            action = ACTION_PIN_SHORTCUT_CALLBACK
            putExtra(GranthalayPinStore.EXTRA_BOOK_STABLE_ID, entry.stableId)
            putExtra(GranthalayPinStore.EXTRA_BOOK_ID, entry.bookId)
            putExtra(GranthalayPinStore.EXTRA_BOOK_SLUG, entry.slug)
            putExtra(GranthalayPinStore.EXTRA_BOOK_URL, entry.bookUrl)
            putExtra(GranthalayPinStore.EXTRA_BOOK_READ_URL, entry.readUrl)
            putExtra(GranthalayPinStore.EXTRA_BOOK_TITLE, entry.title)
            putExtra(GranthalayPinStore.EXTRA_BOOK_COVER, entry.coverUrl)
            putExtra(GranthalayPinStore.EXTRA_OPEN_DIRECT_READER, entry.openReaderDirectly)
        }
        val callbackFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val callbackPendingIntent = PendingIntent.getBroadcast(
            appContext,
            entry.shortcutId.hashCode(),
            callbackIntent,
            callbackFlags
        )

        val requested = runCatching {
            ShortcutManagerCompat.requestPinShortcut(
                appContext,
                shortcutInfo,
                callbackPendingIntent.intentSender
            )
        }.getOrDefault(false)

        if (requested) {
            GranthalayPinStore.savePinnedShortcutRecord(appContext, entry)
            PinShortcutResult(
                PinShortcutOutcome.PIN_REQUEST_SENT,
                "\"$shortTitle\" को होम स्क्रीन पर जोड़ने का अनुरोध भेजा गया है। कृपया लॉन्चर पॉपअप में 'Add' दबाएं।"
            )
        } else {
            PinShortcutResult(
                PinShortcutOutcome.FAILED,
                "शॉर्टकट जोड़ने में समस्या आई। कृपया पुनः प्रयास करें।"
            )
        }
    }

    suspend fun refreshPinnedShortcutIfExists(
        context: Context,
        entry: PinnedBookEntry
    ): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val livePinnedIds = GranthalayPinStore.getLiveLauncherPinnedShortcutIds(appContext)
        val existsInStore = GranthalayPinStore.getPinnedShortcutRecords(appContext)
            .any { it.stableId == entry.stableId }
        if (livePinnedIds?.contains(entry.shortcutId) != true && !existsInStore) {
            return@withContext false
        }

        val coverBitmap = loadBookCoverBitmap(appContext, entry.coverUrl, maxDimension = 384)
        val logoBitmap = loadLogoBitmap(appContext)
        val compositeBitmap = createShortcutCompositeBitmap(coverBitmap, logoBitmap, sizePx = 256)
        val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IconCompat.createWithAdaptiveBitmap(compositeBitmap)
        } else {
            IconCompat.createWithBitmap(compositeBitmap)
        }
        val launchIntent = GranthalayPinStore.buildLaunchBookIntent(appContext, entry, entry.openReaderDirectly)
        val shortcutInfo = ShortcutInfoCompat.Builder(appContext, entry.shortcutId)
            .setShortLabel(entry.title.trim().take(28).ifBlank { "सनातन ग्रंथ" })
            .setLongLabel(entry.title.trim().take(64).ifBlank { "सनातन ग्रंथ" })
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()

        GranthalayPinStore.savePinnedShortcutRecord(appContext, entry)
        runCatching {
            ShortcutManagerCompat.updateShortcuts(appContext, listOf(shortcutInfo))
        }.getOrDefault(false)
    }

    fun removeBookShortcut(context: Context, stableId: String) {
        val appContext = context.applicationContext
        val shortcutId = GranthalayPinStore.shortcutIdFor(stableId)
        runCatching {
            ShortcutManagerCompat.disableShortcuts(
                appContext,
                listOf(shortcutId),
                "पुस्तक शॉर्टकट ऐप से हटाया गया — आप इसे कभी भी फिर जोड़ सकते हैं।"
            )
        }
        GranthalayPinStore.removePinnedShortcutRecord(appContext, stableId)
    }

    fun loadLogoBitmap(context: Context): Bitmap? {
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        }.getOrNull()
    }

    suspend fun loadBookCoverBitmap(
        context: Context,
        coverUrl: String,
        maxDimension: Int = 420
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cleanUrl = coverUrl.trim()
        if (cleanUrl.isBlank()) return@withContext loadLogoBitmap(context)

        val cacheDir = File(context.applicationContext.filesDir, "granthalay_pin_covers").apply { mkdirs() }
        val urlHash = sha256Short(cleanUrl)
        val cachedFile = File(cacheDir, "$urlHash.png")

        // Try fresh download first if URL might have changed; fallback to disk cache if offline
        val downloaded = runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context.applicationContext)
            val request = Request.Builder().url(cleanUrl).get().build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body?.bytes() ?: return@runCatching null
                decodeScaledBitmap(bytes, maxDimension)?.also { bmp ->
                    runCatching {
                        FileOutputStream(cachedFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                    }
                }
            }
        }.getOrNull()

        if (downloaded != null) return@withContext downloaded

        if (cachedFile.exists()) {
            val cached = runCatching { BitmapFactory.decodeFile(cachedFile.absolutePath) }.getOrNull()
            if (cached != null) return@withContext cached
        }

        loadLogoBitmap(context)
    }

    suspend fun loadRemoteLogoBitmap(
        context: Context,
        rawUrl: String,
        maxDimension: Int = 256
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cleanUrl = IshtDevtaOption.normalizeBrandDomainUrl(rawUrl)
        if (cleanUrl.isBlank()) return@withContext loadLogoBitmap(context)

        val cacheDir = File(context.applicationContext.filesDir, "personalized_logos_cache").apply { mkdirs() }
        val urlHash = sha256Short("${cleanUrl}_$maxDimension")
        val cachedFile = File(cacheDir, "$urlHash.png")
        if (cachedFile.exists() && cachedFile.length() > 128L) {
            val cached = runCatching { BitmapFactory.decodeFile(cachedFile.absolutePath) }.getOrNull()
            if (cached != null) return@withContext cached
        }

        val downloaded = runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context.applicationContext)
            val request = Request.Builder().url(cleanUrl).get().build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body?.bytes() ?: return@runCatching null
                decodeScaledBitmap(bytes, maxDimension)?.also { bmp ->
                    runCatching {
                        FileOutputStream(cachedFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                        }
                    }
                }
            }
        }.getOrNull()

        downloaded ?: loadLogoBitmap(context)
    }

    internal fun decodeScaledBitmap(bytes: ByteArray, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension * 2 ||
            bounds.outHeight / sample > maxDimension * 2
        ) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDimension) return decoded
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it !== decoded) decoded.recycle()
        }
    }

    /**
     * Composes an adaptive-icon-safe bitmap (256x256):
     * - Royal Maroon & Saffron-Gold radial background (fills outer bleed zone cleanly)
     * - Centered actual Book Cover card inside inner safe zone with Gold border
     * - Small circular SANATANAM App Logo badge pinned at bottom-right
     */
    fun createShortcutCompositeBitmap(
        coverBitmap: Bitmap?,
        logoBitmap: Bitmap?,
        sizePx: Int = 256
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        // 1. Background royal maroon-saffron radial gradient (safe across circular/squircle launcher masks)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                sizePx * 0.65f,
                intArrayOf(
                    Color.rgb(140, 42, 8),   // Saffron-Maroon warm glow
                    Color.rgb(78, 16, 13),   // Royal Maroon deep
                    Color.rgb(49, 9, 6)      // Dark maroon edge
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        // Subtle gold inner halo ring around adaptive safe zone
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.014f
            color = Color.argb(120, 221, 182, 109)
        }
        canvas.drawCircle(cx, cy, sizePx * 0.34f, haloPaint)

        // 2. Book cover rectangle centered within adaptive icon 66% safe zone
        val bookHeight = sizePx * 0.56f
        val bookWidth = bookHeight * 0.74f
        val bookLeft = cx - (bookWidth / 2f) - sizePx * 0.02f
        val bookTop = cy - (bookHeight / 2f)
        val bookRect = RectF(bookLeft, bookTop, bookLeft + bookWidth, bookTop + bookHeight)
        val corner = sizePx * 0.045f

        // Soft drop shadow behind book
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 18, 4, 2)
        }
        val shadowRect = RectF(
            bookRect.left + sizePx * 0.015f,
            bookRect.top + sizePx * 0.02f,
            bookRect.right + sizePx * 0.015f,
            bookRect.bottom + sizePx * 0.025f
        )
        canvas.drawRoundRect(shadowRect, corner, corner, shadowPaint)

        // Book card clip & bitmap draw
        val clipPath = Path().apply { addRoundRect(bookRect, corner, corner, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 244, 232) // Cream bg
        }
        canvas.drawRect(bookRect, cardFillPaint)

        val effectiveCover = coverBitmap ?: logoBitmap
        if (effectiveCover != null) {
            val scale = maxOf(
                bookRect.width() / effectiveCover.width.toFloat(),
                bookRect.height() / effectiveCover.height.toFloat()
            )
            val drawW = effectiveCover.width * scale
            val drawH = effectiveCover.height * scale
            val drawLeft = bookRect.centerX() - drawW / 2f
            val drawTop = bookRect.centerY() - drawH / 2f
            val dest = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
            canvas.drawBitmap(effectiveCover, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        canvas.restore()

        // Gold border around Book Cover
        val goldBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.016f
            color = Color.rgb(244, 196, 48) // Gold Bright
        }
        canvas.drawRoundRect(bookRect, corner, corner, goldBorderPaint)

        // 3. Small circular SANATANAM App Logo badge at bottom-right corner of cover
        if (logoBitmap != null) {
            val badgeRadius = sizePx * 0.115f
            val badgeCx = min(bookRect.right + badgeRadius * 0.18f, sizePx * 0.77f)
            val badgeCy = min(bookRect.bottom - badgeRadius * 0.18f, sizePx * 0.76f)

            // Outer dark maroon shadow ring
            val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(78, 16, 13)
            }
            canvas.drawCircle(badgeCx, badgeCy, badgeRadius * 1.12f, badgeBgPaint)

            // Crisp gold badge rim
            val badgeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.014f
                color = Color.rgb(255, 244, 194)
            }
            canvas.drawCircle(badgeCx, badgeCy, badgeRadius * 1.04f, badgeRimPaint)

            // Clipped circular logo
            val logoPath = Path().apply {
                addCircle(badgeCx, badgeCy, badgeRadius * 0.94f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(logoPath)
            val logoDest = RectF(
                badgeCx - badgeRadius,
                badgeCy - badgeRadius,
                badgeCx + badgeRadius,
                badgeCy + badgeRadius
            )
            canvas.drawBitmap(logoBitmap, null, logoDest, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }

        return out
    }

    /**
     * Rounds corners on a book cover bitmap cleanly for RemoteViews ImageView display.
     */
    fun createRoundedWidgetCoverBitmap(
        coverBitmap: Bitmap,
        targetWidth: Int = 260,
        targetHeight: Int = 360,
        cornerRadiusPx: Float = 18f
    ): Bitmap {
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat())
        val path = Path().apply { addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        val scale = maxOf(
            rect.width() / coverBitmap.width.toFloat(),
            rect.height() / coverBitmap.height.toFloat()
        )
        val drawW = coverBitmap.width * scale
        val drawH = coverBitmap.height * scale
        val left = rect.centerX() - drawW / 2f
        val top = rect.centerY() - drawH / 2f
        canvas.drawBitmap(
            coverBitmap,
            null,
            RectF(left, top, left + drawW, top + drawH),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        canvas.restore()

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.rgb(221, 182, 109)
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, border)
        return out
    }

    /**
     * Builds an adaptive-safe 256x256 icon bitmap for the SANATANAM app shortcut.
     * When [deityBitmap] is provided, displays the Isht Devta prominently in a gold medallion
     * paired with a crisp circular SANATANAM crest badge. Otherwise renders the default SANATANAM logo.
     */
    fun createPersonalizedSanatanamIconBitmap(
        deityBitmap: Bitmap?,
        sanatanamLogo: Bitmap?,
        sizePx: Int = 256
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                sizePx * 0.65f,
                intArrayOf(
                    Color.rgb(165, 52, 10),  // Radiant Bhagwa center
                    Color.rgb(88, 18, 12),   // Royal Maroon mid
                    Color.rgb(49, 9, 6)      // Deep Maroon edge
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        val primaryBitmap = deityBitmap ?: sanatanamLogo
        val mainRadius = sizePx * 0.28f

        // Soft ambient ring around main emblem
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.018f
            color = Color.argb(140, 244, 196, 48)
        }
        canvas.drawCircle(cx, cy, mainRadius + sizePx * 0.03f, haloPaint)

        if (primaryBitmap != null) {
            val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 244, 232) }
            canvas.drawCircle(cx, cy, mainRadius, bgFill)

            val clipPath = Path().apply { addCircle(cx, cy, mainRadius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            val destSize = mainRadius * 2f
            val scale = maxOf(
                destSize / primaryBitmap.width.toFloat(),
                destSize / primaryBitmap.height.toFloat()
            )
            val drawW = primaryBitmap.width * scale
            val drawH = primaryBitmap.height * scale
            canvas.drawBitmap(
                primaryBitmap,
                null,
                RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.02f
                color = Color.rgb(255, 244, 194)
            }
            canvas.drawCircle(cx, cy, mainRadius, rimPaint)
        }

        // When personalized Isht Devta is active, stamp small SANATANAM emblem at bottom-right
        if (deityBitmap != null && sanatanamLogo != null) {
            val badgeRadius = sizePx * 0.115f
            val badgeCx = sizePx * 0.72f
            val badgeCy = sizePx * 0.72f

            canvas.drawCircle(
                badgeCx,
                badgeCy,
                badgeRadius * 1.14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(49, 9, 6) }
            )
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.014f
                color = Color.rgb(244, 196, 48)
            }
            canvas.drawCircle(badgeCx, badgeCy, badgeRadius * 1.05f, rim)

            val badgeClip = Path().apply { addCircle(badgeCx, badgeCy, badgeRadius * 0.96f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(badgeClip)
            canvas.drawBitmap(
                sanatanamLogo,
                null,
                RectF(badgeCx - badgeRadius, badgeCy - badgeRadius, badgeCx + badgeRadius, badgeCy + badgeRadius),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        }

        return out
    }

    /**
     * Builds an adaptive-safe 256x256 icon bitmap for "SANATANAM Granthalay" Home Screen shortcut
     * using real `https://shrisanatanam.com/granthalay/granthalay.png` + small SANATANAM crest badge.
     */
    fun createGranthalayAppIconBitmap(
        granthalayBitmap: Bitmap?,
        sanatanamLogo: Bitmap?,
        sizePx: Int = 256
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                sizePx * 0.65f,
                intArrayOf(
                    Color.rgb(140, 42, 8),
                    Color.rgb(78, 16, 13),
                    Color.rgb(49, 9, 6)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        val cardSize = sizePx * 0.56f
        val cardRect = RectF(cx - cardSize / 2f, cy - cardSize / 2f, cx + cardSize / 2f, cy + cardSize / 2f)
        val corner = sizePx * 0.08f
        val cardClip = Path().apply { addRoundRect(cardRect, corner, corner, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(cardClip)
        canvas.drawRect(cardRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 244, 232) })

        val mainImg = granthalayBitmap ?: sanatanamLogo
        if (mainImg != null) {
            val scale = maxOf(cardRect.width() / mainImg.width.toFloat(), cardRect.height() / mainImg.height.toFloat())
            val drawW = mainImg.width * scale
            val drawH = mainImg.height * scale
            canvas.drawBitmap(
                mainImg,
                null,
                RectF(cardRect.centerX() - drawW / 2f, cardRect.centerY() - drawH / 2f, cardRect.centerX() + drawW / 2f, cardRect.centerY() + drawH / 2f),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
        }
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.018f
            color = Color.rgb(244, 196, 48)
        }
        canvas.drawRoundRect(cardRect, corner, corner, borderPaint)

        if (sanatanamLogo != null) {
            val badgeRadius = sizePx * 0.11f
            val badgeCx = sizePx * 0.74f
            val badgeCy = sizePx * 0.74f
            canvas.drawCircle(badgeCx, badgeCy, badgeRadius * 1.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(49, 9, 6) })
            val clip = Path().apply { addCircle(badgeCx, badgeCy, badgeRadius * 0.95f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(
                sanatanamLogo,
                null,
                RectF(badgeCx - badgeRadius, badgeCy - badgeRadius, badgeCx + badgeRadius, badgeCy + badgeRadius),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
            canvas.drawCircle(
                badgeCx,
                badgeCy,
                badgeRadius * 1.03f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.012f
                    color = Color.rgb(255, 244, 194)
                }
            )
        }

        return out
    }

    private suspend fun buildSanatanamAppShortcutInfo(
        appContext: Context,
        shortcutId: String,
        branding: EffectiveBrandingState
    ): ShortcutInfoCompat {
        val logoBitmap = loadLogoBitmap(appContext)
        val deityBitmap = branding.selectedOption?.let { option ->
            loadRemoteLogoBitmap(appContext, option.logoUrl, maxDimension = 256)
        }
        val iconBmp = createPersonalizedSanatanamIconBitmap(
            deityBitmap = deityBitmap,
            sanatanamLogo = logoBitmap,
            sizePx = 256
        )
        val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IconCompat.createWithAdaptiveBitmap(iconBmp)
        } else {
            IconCompat.createWithBitmap(iconBmp)
        }
        val shortLabel = branding.selectedOption?.let { "SANATANAM + ${it.hindiName}" }?.take(28)
            ?: "SANATANAM"
        val longLabel = branding.selectedOption?.titleBadge?.take(64)
            ?: "श्री सनातनम् पोर्टल"
        val launchIntent = GranthalayPinStore.buildLaunchSanatanamAppIntent(appContext)
        return ShortcutInfoCompat.Builder(appContext, shortcutId)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()
    }

    /**
     * Immediately updates both dynamic shortcut menu and any pinned personalized SANATANAM
     * Home Screen shortcut so branding stays 100% consistent across selection, expiry, and logout.
     */
    suspend fun syncOrRevertSanatanamAppShortcut(
        context: Context,
        branding: EffectiveBrandingState
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val pinnedInfo = buildSanatanamAppShortcutInfo(
            appContext = appContext,
            shortcutId = GranthalayPinStore.SHORTCUT_ID_SANATANAM_APP,
            branding = branding
        )
        val livePinnedIds = GranthalayPinStore.getLiveLauncherPinnedShortcutIds(appContext)
        if (livePinnedIds?.contains(GranthalayPinStore.SHORTCUT_ID_SANATANAM_APP) == true) {
            runCatching {
                ShortcutManagerCompat.updateShortcuts(appContext, listOf(pinnedInfo))
            }
        }
        val dynamicInfo = buildSanatanamAppShortcutInfo(
            appContext = appContext,
            shortcutId = "sanatanam_personalized_dynamic",
            branding = branding
        )
        runCatching {
            ShortcutManagerCompat.pushDynamicShortcut(appContext, dynamicInfo)
        }
    }

    suspend fun pinOrUpdateSanatanamPersonalizedShortcut(
        context: Context,
        branding: EffectiveBrandingState
    ): PinShortcutResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val shortcutInfo = buildSanatanamAppShortcutInfo(
            appContext = appContext,
            shortcutId = GranthalayPinStore.SHORTCUT_ID_SANATANAM_APP,
            branding = branding
        )
        runCatching {
            ShortcutManagerCompat.enableShortcuts(appContext, listOf(shortcutInfo))
        }
        syncOrRevertSanatanamAppShortcut(appContext, branding)

        val livePinnedIds = GranthalayPinStore.getLiveLauncherPinnedShortcutIds(appContext)
        if (livePinnedIds?.contains(GranthalayPinStore.SHORTCUT_ID_SANATANAM_APP) == true) {
            val updated = runCatching {
                ShortcutManagerCompat.updateShortcuts(appContext, listOf(shortcutInfo))
            }.getOrDefault(false)
            return@withContext PinShortcutResult(
                outcome = PinShortcutOutcome.UPDATED_EXISTING,
                message = if (updated) {
                    "होम स्क्रीन पर आपका SANATANAM आइकन अपडेट हो गया है!"
                } else {
                    "SANATANAM शॉर्टकट पहले से होम स्क्रीन पर जुड़ा है।"
                }
            )
        }

        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
            return@withContext PinShortcutResult(
                outcome = PinShortcutOutcome.LAUNCHER_UNSUPPORTED,
                message = "आपके लॉन्चर में पिन शॉर्टकट समर्थित नहीं है, लेकिन ऐप लॉन्ग-प्रेस मेनू में आपका लोगो अपडेट कर दिया गया है।"
            )
        }

        val requested = runCatching {
            ShortcutManagerCompat.requestPinShortcut(appContext, shortcutInfo, null)
        }.getOrDefault(false)

        if (requested) {
            PinShortcutResult(
                outcome = PinShortcutOutcome.PIN_REQUEST_SENT,
                message = "होम स्क्रीन पर पर्सनलाइज्ड SANATANAM शॉर्टकट जोड़ने का अनुरोध भेजा गया है — कृपया 'Add' दबाएं।"
            )
        } else {
            PinShortcutResult(
                outcome = PinShortcutOutcome.FAILED,
                message = "शॉर्टकट जोड़ने में समस्या आई। कृपया पुनः प्रयास करें।"
            )
        }
    }

    /**
     * Pins or updates the dedicated "SANATANAM Granthalay" Home Screen shortcut
     * using `https://shrisanatanam.com/granthalay/granthalay.png`.
     */
    suspend fun pinOrUpdateGranthalayAppShortcut(context: Context): PinShortcutResult =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val granthalayBmp = loadRemoteLogoBitmap(appContext, PortalUrls.GRANTHALAY_APP_ICON, maxDimension = 256)
            val sanatanamBmp = loadLogoBitmap(appContext)
            val composite = createGranthalayAppIconBitmap(granthalayBmp, sanatanamBmp, sizePx = 256)
            val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                IconCompat.createWithAdaptiveBitmap(composite)
            } else {
                IconCompat.createWithBitmap(composite)
            }
            val launchIntent = GranthalayPinStore.buildLaunchGranthalayAppIntent(appContext)

            val pinnedInfo = ShortcutInfoCompat.Builder(appContext, GranthalayPinStore.SHORTCUT_ID_GRANTHALAY_APP)
                .setShortLabel("SANATANAM Granthalay")
                .setLongLabel("SANATANAM Granthalay — डिजिटल पुस्तकालय")
                .setIcon(icon)
                .setIntent(launchIntent)
                .build()

            val dynamicInfo = ShortcutInfoCompat.Builder(appContext, "sanatanam_granthalay_dynamic")
                .setShortLabel("SANATANAM Granthalay")
                .setLongLabel("SANATANAM Granthalay खोलें")
                .setIcon(icon)
                .setIntent(launchIntent)
                .build()

            runCatching {
                ShortcutManagerCompat.enableShortcuts(appContext, listOf(pinnedInfo))
                ShortcutManagerCompat.pushDynamicShortcut(appContext, dynamicInfo)
            }

            val livePinnedIds = GranthalayPinStore.getLiveLauncherPinnedShortcutIds(appContext)
            if (livePinnedIds?.contains(GranthalayPinStore.SHORTCUT_ID_GRANTHALAY_APP) == true) {
                runCatching {
                    ShortcutManagerCompat.updateShortcuts(appContext, listOf(pinnedInfo))
                }
                PersonalizedLogoStore.setGranthalayShortcutAdded(appContext, true)
                return@withContext PinShortcutResult(
                    outcome = PinShortcutOutcome.UPDATED_EXISTING,
                    message = "📚 \"SANATANAM Granthalay\" शॉर्टकट होम स्क्रीन पर अपडेट हो गया है!"
                )
            }

            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
                return@withContext PinShortcutResult(
                    outcome = PinShortcutOutcome.LAUNCHER_UNSUPPORTED,
                    message = "आपका मोबाइल लॉन्चर डायरेक्ट पिन समर्थित नहीं करता। ऐप आइकन को लॉन्ग-प्रेस करके भी Granthalay खोला जा सकता है।"
                )
            }

            val requested = runCatching {
                ShortcutManagerCompat.requestPinShortcut(appContext, pinnedInfo, null)
            }.getOrDefault(false)

            if (requested) {
                PersonalizedLogoStore.setGranthalayShortcutAdded(appContext, true)
                PinShortcutResult(
                    outcome = PinShortcutOutcome.PIN_REQUEST_SENT,
                    message = "📚 \"SANATANAM Granthalay\" को होम स्क्रीन पर जोड़ने का अनुरोध भेजा गया है — कृपया 'Add' दबाएं।"
                )
            } else {
                PinShortcutResult(
                    outcome = PinShortcutOutcome.FAILED,
                    message = "ग्रंथालय शॉर्टकट जोड़ने में समस्या आई। कृपया पुनः प्रयास करें।"
                )
            }
        }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }
}

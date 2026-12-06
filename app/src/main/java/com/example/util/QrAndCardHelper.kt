package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

object QrAndCardHelper {

    fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun openExternalUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildReferralShareMessage(profile: DashboardProfile): String {
        val refCode = profile.referralCodeUpper.trim().uppercase().ifBlank { "SNMP-000000" }
        val refLink = profile.referralLink.ifBlank { PortalUrls.buildReferralLink(refCode) }
        return buildString {
            appendLine("🙏 जय सनातनम् 🙏")
            appendLine()
            appendLine("🚩 श्री सनातनम् — संस्कार • संस्कृति • सेवा 🚩")
            appendLine("✨ सनातन सेवा समिति एवं श्री सनातनम् परिवार से आज ही जुड़ें!")
            appendLine()
            appendLine("🔑 मेरा रेफ़रल कोड: $refCode")
            appendLine("🔗 रेफ़रल लिंक: $refLink")
            appendLine("📲 ऐप डाउनलोड / पोर्टल: ${PortalUrls.APP_DOWNLOAD}")
        }.trim()
    }

    suspend fun shareReferralWithPromoImage(context: Context, profile: DashboardProfile) {
        val shareBody = buildReferralShareMessage(profile)
        val promoUri = withContext(Dispatchers.IO) {
            runCatching {
                val client = SanatanamNetworkClient.okHttpClient(context)
                val req = Request.Builder().url(PortalUrls.APP_SHARE_IMAGE).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                    decoded.recycle()
                    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                    val file = File(dir, "add.png")
                    FileOutputStream(file).use { it.write(bytes) }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }.getOrNull()
        }

        if (promoUri != null) {
            val imageIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, promoUri)
                putExtra(Intent.EXTRA_SUBJECT, "🙏 जय सनातनम् - श्री सनातनम् से जुड़ें")
                putExtra(Intent.EXTRA_TEXT, shareBody)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val started = runCatching {
                context.startActivity(Intent.createChooser(imageIntent, "रेफ़रल लिंक साझा करें"))
                true
            }.getOrDefault(false)
            if (started) return
        }

        shareReferralTextOnly(context, profile)
    }

    fun shareReferralTextOnly(context: Context, profile: DashboardProfile) {
        val shareBody = buildReferralShareMessage(profile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "🙏 जय सनातनम् - श्री सनातनम् से जुड़ें")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "रेफ़रल लिंक साझा करें"))
        }.onFailure {
            copyToClipboard(context, "Referral Message", shareBody, "रेफ़रल संदेश कॉपी हो गया!")
        }
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        centerLogo: Bitmap? = null
    ): Bitmap {
        val qrContent = content.trim().ifBlank { PortalUrls.buildReferralLink("SNMP-000000") }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(qrContent, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val darkInk = Color.parseColor("#3A0C06")
        val accentBhagwa = Color.parseColor("#B8320A")
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                val isEdgeAccent = (x < sizePx * 0.25 && y < sizePx * 0.25) ||
                    (x > sizePx * 0.75 && y < sizePx * 0.25) ||
                    (x < sizePx * 0.25 && y > sizePx * 0.75)
                pixels[offset + x] = if (matrix[x, y]) {
                    if (isEdgeAccent) accentBhagwa else darkInk
                } else {
                    Color.WHITE
                }
            }
        }
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

        if (centerLogo != null) {
            // Keep center logo strictly <= 17% of QR width so ErrorCorrectionLevel.H scans reliably
            val logoSize = (sizePx * 0.165f)
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val halfLogo = logoSize / 2f
            val pad = sizePx * 0.016f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF6B00")
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.009f
            }
            val outerRadius = halfLogo + pad
            canvas.drawCircle(cx, cy, outerRadius, bgPaint)
            canvas.drawCircle(cx, cy, outerRadius, borderPaint)

            val clipPath = Path().apply {
                addCircle(cx, cy, halfLogo, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            val destRect = RectF(cx - halfLogo, cy - halfLogo, cx + halfLogo, cy + halfLogo)
            val srcRect = centerCropRect(centerLogo)
            canvas.drawBitmap(centerLogo, srcRect, destRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        }

        return bitmap
    }

    suspend fun buildReferralCardBitmap(
        context: Context,
        profile: DashboardProfile
    ): Bitmap = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Cream card background
        canvas.drawColor(Color.parseColor("#FFFDF9"))

        // Outer gold border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E00")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        canvas.drawRoundRect(RectF(20f, 20f, width - 20f, height - 20f), 44f, 44f, borderPaint)

        // Top Sindoori-Bhagwa-Gold Header
        val headerHeight = 368f
        val headerPath = Path().apply {
            addRoundRect(
                RectF(25f, 25f, width - 25f, headerHeight),
                floatArrayOf(40f, 40f, 40f, 40f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 25f, width.toFloat(), headerHeight,
                intArrayOf(
                    Color.parseColor("#E03131"),
                    Color.parseColor("#FF6B00"),
                    Color.parseColor("#F59E00")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(headerPath, headerPaint)

        val fallbackLogo = BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        val avatarBitmap = downloadBitmapOrNull(context, profile.profilePhoto1x1) ?: fallbackLogo

        // User circular avatar
        val avatarSize = 158f
        val avatarCx = 148f
        val avatarCy = 190f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF9") }
        canvas.drawCircle(avatarCx, avatarCy, avatarSize / 2f + 8f, ringPaint)
        if (avatarBitmap != null) {
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(avatarCx, avatarCy, avatarSize / 2f, Path.Direction.CW) })
            val src = centerCropRect(avatarBitmap)
            val dst = RectF(avatarCx - avatarSize / 2f, avatarCy - avatarSize / 2f, avatarCx + avatarSize / 2f, avatarCy + avatarSize / 2f)
            canvas.drawBitmap(avatarBitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        }

        // User Name + @username / identity + REFERRAL chip
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF3D9")
            textSize = 31f
        }
        canvas.drawText(profile.displayName.take(24), 260f, 154f, titlePaint)
        val handleLine = buildString {
            append("@${profile.username}")
            if (profile.identity.isNotBlank() && !profile.identity.equals(profile.username, ignoreCase = true)) {
                append(" • ${profile.identity}")
            }
        }
        canvas.drawText(handleLine.take(36), 260f, 206f, subPaint)

        val refText = "REFERRAL: ${profile.referralCodeUpper}"
        val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val measuredChipWidth = chipTextPaint.measureText(refText)
        val chipRect = RectF(260f, 232f, (260f + measuredChipWidth + 60f).coerceAtLeast(560f), 302f)
        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33FFFFFF") }
        canvas.drawRoundRect(chipRect, 35f, 35f, chipPaint)
        canvas.drawText(refText, 290f, 277f, chipTextPaint)

        // MY REFERRAL QR CARD label
        val qrHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9480F")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MY REFERRAL QR CARD", width / 2f, 444f, qrHeaderPaint)

        // QR Code
        val qrSize = 620
        val qrBitmap = generateQrBitmap(profile.referralLink, qrSize, fallbackLogo)
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 486f
        val qrFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E00")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(
            RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f),
            32f, 32f, qrFramePaint
        )
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, Paint(Paint.FILTER_BITMAP_FLAG))

        // Caption below QR
        val scanNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A4424")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("रेफ़रल से जुड़ने के लिए यह रंगीन QR स्कैन करें", width / 2f, 1184f, scanNotePaint)

        // Bottom Branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A0C06")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("श्री सनातनम् — संस्कार • संस्कृति • सेवा", width / 2f, 1264f, footerPaint)

        val scanPillRect = RectF(width / 2f - 190f, 1306f, width / 2f + 190f, 1384f)
        val scanPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF6B00") }
        canvas.drawRoundRect(scanPillRect, 39f, 39f, scanPillPaint)
        val scanTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SCAN & JOIN", width / 2f, 1356f, scanTextPaint)

        bitmap
    }

    suspend fun saveCardToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ShriSanatanam")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            }.getOrDefault(false)
        }

    suspend fun shareCardImage(context: Context, bitmap: Bitmap, profile: DashboardProfile) {
        val shareText = buildReferralShareMessage(profile)
        val uriResult = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                val file = File(dir, "sanatanam_referral_card.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }

        if (uriResult != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uriResult)
                putExtra(Intent.EXTRA_SUBJECT, "🙏 जय सनातनम् - मेरा रेफ़रल कार्ड")
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shared = runCatching {
                context.startActivity(Intent.createChooser(intent, "Share Referral Card"))
                true
            }.getOrDefault(false)
            if (shared) return
        }

        // Fallback if card file share fails: save card to gallery & share text
        val saved = saveCardToGallery(context, bitmap, "sanatanam_referral_${profile.referralCodeUpper}")
        if (saved) {
            Toast.makeText(context, "रेफ़रल कार्ड गैलरी में सेव हो गया!", Toast.LENGTH_SHORT).show()
        }
        shareReferralTextOnly(context, profile)
    }

    private fun centerCropRect(bitmap: Bitmap): Rect {
        val w = bitmap.width
        val h = bitmap.height
        val size = minOf(w, h)
        val left = (w - size) / 2
        val top = (h - size) / 2
        return Rect(left, top, left + size, top + size)
    }

    private fun downloadBitmapOrNull(context: Context, url: String): Bitmap? {
        if (url.isBlank()) return null
        return runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body?.bytes() ?: return@runCatching null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }
}

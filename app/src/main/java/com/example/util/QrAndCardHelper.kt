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
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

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

    fun shareReferralText(context: Context, profile: DashboardProfile) {
        val shareBody = buildString {
            appendLine("🙏 जय सनातनम् 🙏")
            appendLine()
            appendLine("श्री सनातनम् एवं सनातन सेवा समिति से जुड़ें!")
            appendLine("मेरा रेफ़रल कोड: ${profile.referralCodeUpper}")
            appendLine("रेफ़रल लिंक: ${profile.referralLink}")
            appendLine("ऐप डाउनलोड / पोर्टल: ${PortalUrls.APP_DOWNLOAD}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Shri Sanatanam - Join with my Referral")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        context.startActivity(Intent.createChooser(intent, "Share Referral Link"))
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        centerLogo: Bitmap? = null
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content.ifBlank { PortalUrls.REGISTER }, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val darkInk = Color.parseColor("#3A0C06")
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) darkInk else Color.WHITE
            }
        }
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

        if (centerLogo != null) {
            val logoSize = (sizePx * 0.22f).toInt()
            val left = (sizePx - logoSize) / 2f
            val top = (sizePx - logoSize) / 2f
            val pad = (sizePx * 0.028f)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF6B00")
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.012f
            }
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val radius = (logoSize / 2f) + pad
            canvas.drawCircle(cx, cy, radius, bgPaint)
            canvas.drawCircle(cx, cy, radius, borderPaint)

            val clipPath = Path().apply {
                addCircle(cx, cy, logoSize / 2f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            val destRect = RectF(left, top, left + logoSize, top + logoSize)
            canvas.drawBitmap(centerLogo, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }

        return bitmap
    }

    suspend fun buildReferralCardBitmap(
        context: Context,
        profile: DashboardProfile
    ): Bitmap = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1420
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
        val headerHeight = 360f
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
        val avatarBitmap = downloadBitmapOrNull(profile.profilePhoto1x1) ?: fallbackLogo

        // User circular avatar
        val avatarSize = 156f
        val avatarCx = 148f
        val avatarCy = 185f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF9") }
        canvas.drawCircle(avatarCx, avatarCy, avatarSize / 2f + 8f, ringPaint)
        if (avatarBitmap != null) {
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(avatarCx, avatarCy, avatarSize / 2f, Path.Direction.CW) })
            canvas.drawBitmap(
                avatarBitmap,
                null,
                RectF(avatarCx - avatarSize / 2f, avatarCy - avatarSize / 2f, avatarCx + avatarSize / 2f, avatarCy + avatarSize / 2f),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        }

        // User Name + @username + REFERRAL chip
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF3D9")
            textSize = 32f
        }
        canvas.drawText(profile.displayName.take(24), 260f, 156f, titlePaint)
        canvas.drawText("@${profile.username}", 260f, 206f, subPaint)

        val chipRect = RectF(260f, 232f, 700f, 300f)
        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33FFFFFF") }
        canvas.drawRoundRect(chipRect, 34f, 34f, chipPaint)
        val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("REFERRAL: ${profile.referralCodeUpper}", 288f, 276f, chipTextPaint)

        // MY REFERRAL QR CARD label
        val qrHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9480F")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MY REFERRAL QR CARD", width / 2f, 448f, qrHeaderPaint)

        // QR Code
        val qrSize = 640
        val qrBitmap = generateQrBitmap(profile.referralLink, qrSize, fallbackLogo)
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 490f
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

        // Bottom Branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A0C06")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("श्री सनातनम् — संस्कार • संस्कृति • सेवा", width / 2f, 1230f, footerPaint)

        val scanPillRect = RectF(width / 2f - 180f, 1270f, width / 2f + 180f, 1344f)
        val scanPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF6B00") }
        canvas.drawRoundRect(scanPillRect, 38f, 38f, scanPillPaint)
        val scanTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SCAN & JOIN", width / 2f, 1318f, scanTextPaint)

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
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val file = File(dir, "sanatanam_referral_card.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "🙏 जय सनातनम् 🙏\nश्री सनातनम् से जुड़ें!\nरेफ़रल कोड: ${profile.referralCodeUpper}\n${profile.referralLink}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Referral Card"))
    }

    private fun downloadBitmapOrNull(url: String): Bitmap? {
        if (url.isBlank()) return null
        return runCatching {
            URL(url).openStream().use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }
}

package com.example.ui.sangam

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.SangamRoyalIdCardData
import com.example.data.SangamUserProfileData
import com.example.util.QrAndCardHelper
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SangamProfileCardUtils {

    /**
     * Always resolves a clean, scannable canonical Sangam profile URL:
     * https://shrisanatanam.com/sangam/{username}
     */
    fun canonicalSangamProfileUrl(rawUrl: String?, username: String): String {
        val cleanUser = username.trim().trimStart('@')
        val unescaped = rawUrl.orEmpty()
            .replace("\\/", "/")
            .trim()
        val candidate = when {
            unescaped.startsWith("https://", ignoreCase = true) -> unescaped
            unescaped.startsWith("http://shrisanatanam.com", ignoreCase = true) ->
                "https://" + unescaped.removePrefix("http://").removePrefix("HTTP://")
            unescaped.startsWith("http://", ignoreCase = true) -> unescaped
            unescaped.startsWith("/") -> "https://shrisanatanam.com$unescaped"
            unescaped.startsWith("shrisanatanam.com", ignoreCase = true) -> "https://$unescaped"
            cleanUser.isNotBlank() -> {
                val enc = java.net.URLEncoder.encode(cleanUser, "UTF-8").replace("+", "%20")
                "https://shrisanatanam.com/sangam/$enc"
            }
            else -> "https://shrisanatanam.com/sangam/"
        }
        return candidate.ifBlank { "https://shrisanatanam.com/sangam/" }
    }

    /**
     * Exact styled QR matching /sangam/profile/share/index.php:
     * Lemon yellow background (#FFF59D), rounded high-contrast red dots (#7F0000 -> #B71C1C),
     * crisp rounded dark maroon eyes (#6A0000), quiet zone, and compact circular center logo
     * rendered directly via pixel buffer for razor-sharp, 100% reliable scanning everywhere.
     */
    fun generateStyledShareQrBitmap(
        content: String,
        sizePx: Int,
        centerLogo: Bitmap?
    ): Bitmap {
        val safeContent = content.replace("\\/", "/").trim()
            .ifBlank { "https://shrisanatanam.com/sangam/" }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, 0, 0, hints)
        val modules = matrix.width

        val yellowBg = AndroidColor.parseColor("#FFF59D")
        val redStartR = 0x7F; val redStartG = 0x00; val redStartB = 0x00
        val redEndR = 0xB7; val redEndG = 0x1C; val redEndB = 0x1C
        val eyeColor = AndroidColor.parseColor("#6A0000")
        val ringColor = AndroidColor.parseColor("#B71C1C")

        val pixels = IntArray(sizePx * sizePx) { yellowBg }

        val quietMargin = sizePx * 0.04f
        val drawSize = sizePx - quietMargin * 2f
        val cell = drawSize / modules

        // Detect actual QR finder bounds inside matrix (with MARGIN=2)
        var minX = modules
        var minY = modules
        var maxX = -1
        var maxY = -1
        for (y in 0 until modules) {
            for (x in 0 until modules) {
                if (matrix.get(x, y)) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        val fMinX = if (maxX >= minX) minX else 0
        val fMinY = if (maxY >= minY) minY else 0
        val fMaxX = if (maxX >= minX) maxX - 6 else modules - 7
        val fMaxY = if (maxY >= minY) maxY - 6 else modules - 7

        fun isFinder(mx: Int, my: Int): Boolean =
            (mx in fMinX..(fMinX + 6) && my in fMinY..(fMinY + 6)) ||
                (mx in fMaxX..(fMaxX + 6) && my in fMinY..(fMinY + 6)) ||
                (mx in fMinX..(fMinX + 6) && my in fMaxY..(fMaxY + 6))

        fun insideRoundRect(px: Float, py: Float, l: Float, t: Float, r: Float, b: Float, rad: Float): Boolean {
            if (px < l || px > r || py < t || py > b) return false
            val cr = rad.coerceAtMost((r - l) / 2f).coerceAtMost((b - t) / 2f)
            val cx = when {
                px < l + cr -> l + cr
                px > r - cr -> r - cr
                else -> return true
            }
            val cy = when {
                py < t + cr -> t + cr
                py > b - cr -> b - cr
                else -> return true
            }
            val dx = px - cx
            val dy = py - cy
            return dx * dx + dy * dy <= cr * cr
        }

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        // Compact circular center logo (~22% width) stays safely inside ECC-H recovery margin
        val logoRadius = sizePx * 0.112f
        val clearRadius = logoRadius + cell * 0.25f
        val clearRadiusSq = clearRadius * clearRadius

        // 1) Draw rounded red-gradient QR data modules
        val pad = cell * 0.03f
        val dotCorner = cell * 0.24f
        for (my in 0 until modules) {
            for (mx in 0 until modules) {
                if (!matrix.get(mx, my) || isFinder(mx, my)) continue
                val l = quietMargin + mx * cell
                val t = quietMargin + my * cell
                val modCx = l + cell / 2f
                val modCy = t + cell / 2f
                if (centerLogo != null) {
                    val ddx = modCx - cx
                    val ddy = modCy - cy
                    if (ddx * ddx + ddy * ddy < clearRadiusSq) continue
                }
                val progress = ((mx + my).toFloat() / (modules * 2f)).coerceIn(0f, 1f)
                val rr = (redStartR + (redEndR - redStartR) * progress).toInt()
                val gg = (redStartG + (redEndG - redStartG) * progress).toInt()
                val bb = (redStartB + (redEndB - redStartB) * progress).toInt()
                val dotColor = AndroidColor.rgb(rr, gg, bb)

                val x0 = (l + pad).toInt().coerceAtLeast(0)
                val y0 = (t + pad).toInt().coerceAtLeast(0)
                val x1 = (l + cell - pad).toInt().coerceAtMost(sizePx - 1)
                val y1 = (t + cell - pad).toInt().coerceAtMost(sizePx - 1)
                for (py in y0..y1) {
                    val rowOff = py * sizePx
                    for (px in x0..x1) {
                        if (insideRoundRect(px + 0.5f, py + 0.5f, l + pad, t + pad, l + cell - pad, t + cell - pad, dotCorner)) {
                            pixels[rowOff + px] = dotColor
                        }
                    }
                }
            }
        }

        // 2) Draw 3 crisp rounded dark maroon finder eyes (#6A0000)
        fun drawEye(startX: Int, startY: Int) {
            val l = quietMargin + startX * cell
            val t = quietMargin + startY * cell
            val outer = cell * 7f
            val x0 = l.toInt().coerceAtLeast(0)
            val y0 = t.toInt().coerceAtLeast(0)
            val x1 = (l + outer).toInt().coerceAtMost(sizePx - 1)
            val y1 = (t + outer).toInt().coerceAtMost(sizePx - 1)
            for (py in y0..y1) {
                val rowOff = py * sizePx
                for (px in x0..x1) {
                    val fx = px + 0.5f
                    val fy = py + 0.5f
                    val inOuter = insideRoundRect(fx, fy, l, t, l + outer, t + outer, cell * 0.9f)
                    if (!inOuter) continue
                    val inGap = insideRoundRect(fx, fy, l + cell, t + cell, l + outer - cell, t + outer - cell, cell * 0.55f)
                    val inInner = insideRoundRect(fx, fy, l + cell * 2f, t + cell * 2f, l + cell * 5f, t + cell * 5f, cell * 0.55f)
                    pixels[rowOff + px] = if (inInner || !inGap) eyeColor else yellowBg
                }
            }
        }
        drawEye(fMinX, fMinY)
        drawEye(fMaxX, fMinY)
        drawEye(fMinX, fMaxY)

        // 3) Draw center circular logo + crisp border ring directly into pixels
        if (centerLogo != null) {
            val haloR = logoRadius + 4f
            val ringInnerR = (logoRadius - (sizePx * 0.008f).coerceAtLeast(2f)).coerceAtLeast(1f)
            val logoDiam = (ringInnerR * 2f).toInt().coerceAtLeast(1)
            val srcMin = minOf(centerLogo.width, centerLogo.height).coerceAtLeast(1)
            val srcL = (centerLogo.width - srcMin) / 2
            val srcT = (centerLogo.height - srcMin) / 2
            val scaledLogo = runCatching {
                Bitmap.createScaledBitmap(
                    Bitmap.createBitmap(centerLogo, srcL, srcT, srcMin, srcMin),
                    logoDiam,
                    logoDiam,
                    true
                )
            }.getOrNull()

            val x0 = (cx - haloR).toInt().coerceAtLeast(0)
            val y0 = (cy - haloR).toInt().coerceAtLeast(0)
            val x1 = (cx + haloR).toInt().coerceAtMost(sizePx - 1)
            val y1 = (cy + haloR).toInt().coerceAtMost(sizePx - 1)
            for (py in y0..y1) {
                val rowOff = py * sizePx
                val dy = py + 0.5f - cy
                for (px in x0..x1) {
                    val dx = px + 0.5f - cx
                    val distSq = dx * dx + dy * dy
                    if (distSq > haloR * haloR) continue
                    when {
                        distSq > logoRadius * logoRadius -> pixels[rowOff + px] = yellowBg
                        distSq > ringInnerR * ringInnerR -> pixels[rowOff + px] = ringColor
                        scaledLogo != null -> {
                            val lx = (px - (cx - ringInnerR)).toInt().coerceIn(0, scaledLogo.width - 1)
                            val ly = (py - (cy - ringInnerR)).toInt().coerceIn(0, scaledLogo.height - 1)
                            val sp = scaledLogo.getPixel(lx, ly)
                            pixels[rowOff + px] = if (AndroidColor.alpha(sp) > 120) sp else yellowBg
                        }
                        else -> pixels[rowOff + px] = yellowBg
                    }
                }
            }
        }

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return bitmap
    }

    /**
     * Exact plain Royal ID Card QR (#3b0710 on #FAF7F2).
     */
    fun generateIdCardQrBitmap(content: String, sizePx: Int): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val dark = AndroidColor.parseColor("#3b0710")
        val light = AndroidColor.parseColor("#FAF7F2")
        val pixels = IntArray(sizePx * sizePx) { i ->
            val x = i % sizePx
            val y = i / sizePx
            if (matrix.get(x, y)) dark else light
        }
        return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    private fun cropCircularBitmap(src: Bitmap, diameter: Int): Bitmap {
        val out = Bitmap.createBitmap(diameter, diameter, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = Path().apply {
            addCircle(diameter / 2f, diameter / 2f, diameter / 2f, Path.Direction.CW)
        }
        canvas.clipPath(path)
        val minDim = minOf(src.width, src.height)
        val sx = (src.width - minDim) / 2
        val sy = (src.height - minDim) / 2
        canvas.drawBitmap(
            src,
            Rect(sx, sy, sx + minDim, sy + minDim),
            Rect(0, 0, diameter, diameter),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        return out
    }

    fun loadDefaultLogoBitmap(context: Context): Bitmap? =
        runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo) }.getOrNull()

    suspend fun downloadBitmapSafely(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        runCatching {
            val req = okhttp3.Request.Builder().url(url).get().build()
            com.example.data.SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    /**
     * Render high-res Share Profile Card PNG matching /sangam/profile/share/index.php
     */
    suspend fun renderShareCardBitmap(
        context: Context,
        profile: SangamUserProfileData,
        isHi: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 960
        val h = 1180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val corner = 52f
        val rect = RectF(10f, 10f, w - 10f, h - 10f)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#FFFDF9"),
                    AndroidColor.parseColor("#FFF3E0"),
                    AndroidColor.parseColor("#FFE0B2")
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)
        c.drawRect(rect, cardBg)

        // Divine Top Bar
        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(
                    AndroidColor.parseColor("#B71C1C"),
                    AndroidColor.parseColor("#FF6F00"),
                    AndroidColor.parseColor("#FFD54F"),
                    AndroidColor.parseColor("#FF6F00"),
                    AndroidColor.parseColor("#B71C1C")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 10f, w.toFloat(), 26f, topBarPaint)

        // Red-Orange User Strip
        val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 26f, w.toFloat(), 176f,
                intArrayOf(
                    AndroidColor.parseColor("#B71C1C"),
                    AndroidColor.parseColor("#D84315"),
                    AndroidColor.parseColor("#F4511E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 26f, w.toFloat(), 176f, stripPaint)
        c.drawRect(0f, 174f, w.toFloat(), 180f, Paint().apply { color = AndroidColor.parseColor("#FFB300") })

        val logo = loadDefaultLogoBitmap(context)
        val avatar = downloadBitmapSafely(context, profile.profilePhotoUrl) ?: logo
        if (avatar != null) {
            val av = cropCircularBitmap(avatar, 108)
            c.drawCircle(92f, 100f, 59f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FFD54F") })
            c.drawBitmap(av, 38f, 46f, null)
        }

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FFFDE7")
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(profile.displayNameForLang(isHi).take(26), 174f, 94f, namePaint)

        val bioLine = profile.bio.ifBlank {
            if (isHi) "सनातन सेवा समिति सदस्य" else "Sanatan Seva Samiti Member"
        }.replace("\n", " ").take(46)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FFE0B2")
            textSize = 26f
        }
        c.drawText(bioLine, 174f, 134f, subPaint)

        val typeBadgeText = when {
            profile.isOrganisation || profile.profileType.equals("organisation", ignoreCase = true) ->
                if (isHi) "संगठन प्रोफ़ाइल" else "Organisation"
            profile.profileType.equals("deity", ignoreCase = true) ->
                if (isHi) "देवालय प्रोफ़ाइल" else "Deity Profile"
            profile.profileType.contains("professional", ignoreCase = true) ->
                if (isHi) "विभूति प्रोफ़ाइल" else "Vibhuti Profile"
            else -> ""
        }
        if (typeBadgeText.isNotBlank()) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FFD54F")
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText(typeBadgeText, 174f, 162f, badgePaint)
        }

        // MY PROFILE QR badge
        val badgeW = 360f
        val badgeL = (w - badgeW) / 2f
        val badgeRect = RectF(badgeL, 224f, badgeL + badgeW, 286f)
        c.drawRoundRect(
            badgeRect, 31f, 31f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    badgeL, 224f, badgeL + badgeW, 286f,
                    AndroidColor.parseColor("#D84315"),
                    AndroidColor.parseColor("#FF6D00"),
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.drawRoundRect(
            badgeRect, 31f, 31f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FFD54F")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("MY PROFILE QR", w / 2f, 265f, badgeText)

        // Outer white QR Frame with corner brackets
        val qrOuter = RectF(180f, 326f, 780f, 926f)
        c.drawRoundRect(qrOuter, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE })
        c.drawRoundRect(
            qrOuter, 40f, 40f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FF6F00")
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
        )
        val canonicalUrl = canonicalSangamProfileUrl(profile.profileUrl, profile.username)
        val qrBmp = generateStyledShareQrBitmap(canonicalUrl, 530, logo)
        c.drawBitmap(qrBmp, 215f, 361f, null)

        // Scan hint + visible canonical link
        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#BF360C")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(
            if (isHi) "प्रोफ़ाइल देखने के लिए QR स्कैन करें" else "Scan QR to view profile on Sangam",
            w / 2f,
            966f,
            hintPaint
        )
        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#6D4C41")
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val shortDisplayUrl = canonicalUrl.removePrefix("https://").removePrefix("http://").take(48)
        c.drawText(shortDisplayUrl, w / 2f, 996f, urlPaint)

        // Dashed App Footer Strip
        val footRect = RectF(38f, 1012f, w - 38f, 1142f)
        c.drawRoundRect(
            footRect, 28f, 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 1012f, w.toFloat(), 1142f,
                    AndroidColor.parseColor("#FFF3E0"),
                    AndroidColor.parseColor("#FFE0B2"),
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.drawRoundRect(
            footRect, 28f, 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#E65100")
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                pathEffect = DashPathEffect(floatArrayOf(12f, 9f), 0f)
            }
        )
        val appQr = downloadBitmapSafely(context, "https://shrisanatanam.com/app/qr.code.png")
            ?: generateIdCardQrBitmap("https://shrisanatanam.com/app/", 96)
        val appQrRect = RectF(64f, 1029f, 160f, 1125f)
        c.drawRoundRect(appQrRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE })
        c.drawBitmap(appQr, null, RectF(70f, 1035f, 154f, 1119f), Paint(Paint.FILTER_BITMAP_FLAG))

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D84315")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#4E342E")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("SCAN & DOWNLOAD", 178f, 1068f, lblPaint)
        c.drawText("ऐप डाउनलोड करें", 178f, 1102f, subLblPaint)

        c.drawLine(w / 2f + 10f, 1034f, w / 2f + 10f, 1120f, Paint().apply {
            color = AndroidColor.parseColor("#44D84315")
            strokeWidth = 3f
        })

        val brandRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#B71C1C")
            textSize = 30f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val brandSubRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E65100")
            textSize = 21f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("श्री सनातनम् ऐप", w - 168f, 1070f, brandRight)
        c.drawText("संस्कार • संस्कृति • सेवा", w - 168f, 1102f, brandSubRight)

        if (logo != null) {
            c.drawRoundRect(
                RectF(w - 150f, 1033f, w - 62f, 1121f), 20f, 20f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
            )
            c.drawBitmap(logo, null, RectF(w - 144f, 1039f, w - 68f, 1115f), Paint(Paint.FILTER_BITMAP_FLAG))
        }

        c.restore()

        // Outer orange card border
        c.drawRoundRect(
            rect, corner, corner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#E65100")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
        )
        bmp
    }

    /**
     * Render Royal Digital ID Card Front bitmap for Download / Print
     */
    suspend fun renderIdCardFrontBitmap(
        context: Context,
        data: SangamRoyalIdCardData
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 900
        val h = 1492
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h * 0.28f, h * 0.65f,
                intArrayOf(
                    AndroidColor.parseColor("#791d2a"),
                    AndroidColor.parseColor("#4a0e17"),
                    AndroidColor.parseColor("#3b0710")
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val cardRect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        c.drawRoundRect(cardRect, 44f, 44f, bgPaint)

        // Triple gold borders
        c.drawRoundRect(cardRect, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 8f
        })
        c.drawRoundRect(RectF(18f, 18f, w - 18f, h - 18f), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E5D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        c.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#55F3E5AB")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })

        val logo = loadDefaultLogoBitmap(context)
        val leftLogo = downloadBitmapSafely(context, data.leftLogoUrl) ?: logo
        if (leftLogo != null) {
            c.drawCircle(118f, 128f, 68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#D4AF37") })
            c.drawBitmap(cropCircularBitmap(leftLogo, 126), 55f, 65f, null)
        }

        val orgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        c.drawText(data.sangathanName.take(26), w / 2f, 122f, orgPaint)
        c.drawText(
            if (data.isMainSamiti) "OFFICIAL MEMBERSHIP CARD" else "UNDER SANATAN SEVA SAMITI",
            w / 2f,
            154f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#D4AF37")
                textSize = 18f
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        if (!data.isMainSamiti && data.rightLogoUrl.isNotBlank()) {
            val rLogo = downloadBitmapSafely(context, data.rightLogoUrl) ?: logo
            if (rLogo != null) {
                c.drawCircle(w - 118f, 128f, 68f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#D4AF37") })
                c.drawBitmap(cropCircularBitmap(rLogo, 126), w - 181f, 65f, null)
            }
        }

        // Portrait
        val pCx = w / 2f
        val pCy = 468f
        c.drawCircle(pCx, pCy, 212f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pCx - 200f, pCy - 200f, pCx + 200f, pCy + 200f,
                intArrayOf(
                    AndroidColor.parseColor("#AA771C"),
                    AndroidColor.parseColor("#F3E5AB"),
                    AndroidColor.parseColor("#D4AF37")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        })
        val photo = downloadBitmapSafely(context, data.profilePhotoUrl) ?: logo
        if (photo != null) {
            c.drawCircle(pCx, pCy, 198f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#3b0710") })
            c.drawBitmap(cropCircularBitmap(photo, 384), pCx - 192f, pCy - 192f, null)
        }

        // SANATANAM pill
        val pillRect = RectF(pCx - 150f, pCy + 178f, pCx + 150f, pCy + 228f)
        c.drawRoundRect(pillRect, 25f, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#3b0710") })
        c.drawRoundRect(pillRect, 25f, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        c.drawText("★  SANATANAM  ★", pCx, pCy + 212f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 21f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })

        // Name
        val nameTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 48f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sl = StaticLayout.Builder.obtain(data.fullName, 0, data.fullName.length, nameTp, w - 120)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        c.save()
        c.translate(60f, 752f)
        sl.draw(c)
        c.restore()

        val desigY = 752f + sl.height + 34f
        val dpRect = RectF(175f, desigY, w - 175f, desigY + 104f)
        c.drawRoundRect(dpRect, 52f, 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#3b0710") })
        c.drawRoundRect(dpRect, 52f, 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        })
        c.drawText("पद", pCx, desigY + 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D4AF37")
            textSize = 19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        c.drawText(data.designation.take(26), pCx, desigY + 76f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })

        // SSS ID Plaque
        val idY = desigY + 132f
        val idRect = RectF(200f, idY, w - 200f, idY + 68f)
        c.drawRoundRect(idRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#5c131f") })
        c.drawRoundRect(idRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        c.drawText(data.sssId, pCx, idY + 45f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })

        // Location & Expiry
        c.drawText(data.location.take(36), pCx, idY + 124f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FAF7F2")
            textSize = 27f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        c.drawText(
            if (data.isLifetime) "आजीवन सदस्यता" else "वैधता: ${data.expiryDisplay}",
            pCx, idY + 166f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#D4AF37")
                textSize = 22f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        // Footer Divider
        c.drawLine(60f, 1230f, 330f, 1230f, Paint().apply { color = AndroidColor.parseColor("#D4AF37"); strokeWidth = 2f })
        c.drawLine(570f, 1230f, w - 60f, 1230f, Paint().apply { color = AndroidColor.parseColor("#D4AF37"); strokeWidth = 2f })
        c.drawText("VERIFIED MEMBER", pCx, 1237f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 18f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.16f
        })

        // Footer Brand + QR
        if (logo != null) {
            c.drawRoundRect(RectF(62f, 1296f, 162f, 1396f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FAF7F2")
            })
            c.drawBitmap(logo, null, RectF(68f, 1302f, 156f, 1390f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawText("SHRI SANATANAM", 184f, 1338f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F3E5AB")
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })
        c.drawText("SANATAN • SEVA • SAMITI", 184f, 1372f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#CCFAF7F2")
            textSize = 17f
            letterSpacing = 0.1f
        })

        val qrBox = RectF(w - 222f, 1264f, w - 62f, 1424f)
        c.drawRoundRect(qrBox, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FAF7F2") })
        c.drawRoundRect(qrBox, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        val qrBmp = generateIdCardQrBitmap(data.qrTargetUrl, 136)
        c.drawBitmap(qrBmp, w - 210f, 1276f, null)
        c.drawText("SCAN FOR PROFILE", w - 142f, 1450f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#CCFAF7F2")
            textSize = 15f
            textAlign = Paint.Align.CENTER
        })

        bmp
    }

    fun shareBitmapWithText(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        shareTitle: String,
        shareText: String
    ) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, shareTitle)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, shareTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun printBitmap(context: Context, bitmap: Bitmap, jobName: String) {
        runCatching {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            printManager.print(jobName, object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val pdf = PrintedPdfDocument(
                        context,
                        PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .build()
                    )
                    try {
                        val page = pdf.startPage(0)
                        val canvas = page.canvas
                        val scale = minOf(
                            (canvas.width - 60f) / bitmap.width.toFloat(),
                            (canvas.height - 60f) / bitmap.height.toFloat()
                        )
                        val drawW = bitmap.width * scale
                        val drawH = bitmap.height * scale
                        val left = (canvas.width - drawW) / 2f
                        val top = (canvas.height - drawH) / 2f
                        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                        pdf.finishPage(page)
                        FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        pdf.close()
                    }
                }
            }, null)
        }
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean =
        QrAndCardHelper.saveCardToGallery(context, bitmap, fileName)
}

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
     * Exact styled QR matching /sangam/profile/share/index.php:
     * Lemon yellow background (#FFF59D), rounded gradient red-orange dots (#B71C1C -> #D84315),
     * extra-rounded dark maroon eyes (#8E0000), and circular center Shri Sanatanam logo.
     */
    fun generateStyledShareQrBitmap(
        content: String,
        sizePx: Int,
        centerLogo: Bitmap?
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val modules = matrix.width
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Lemon-yellow background (#FFF59D)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#FFF59D")
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()),
            sizePx * 0.04f,
            sizePx * 0.04f,
            bgPaint
        )

        val quietMargin = sizePx * 0.06f
        val drawSize = sizePx - quietMargin * 2f
        val cell = drawSize / modules

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                AndroidColor.parseColor("#B71C1C"),
                AndroidColor.parseColor("#D84315"),
                Shader.TileMode.CLAMP
            )
        }
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#8E0000")
        }

        // Helper to test if module is inside a 7x7 finder eye pattern
        fun isFinder(x: Int, y: Int): Boolean =
            (x < 7 && y < 7) || (x >= modules - 7 && y < 7) || (x < 7 && y >= modules - 7)

        // Hide dots under center circular logo
        val logoRadius = sizePx * 0.165f
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        for (y in 0 until modules) {
            for (x in 0 until modules) {
                if (!matrix.get(x, y)) continue
                if (isFinder(x, y)) continue
                val left = quietMargin + x * cell
                val top = quietMargin + y * cell
                val mx = left + cell / 2f
                val my = top + cell / 2f
                val dx = mx - cx
                val dy = my - cy
                if (centerLogo != null && (dx * dx + dy * dy) < (logoRadius + cell * 0.8f) * (logoRadius + cell * 0.8f)) {
                    continue
                }
                val pad = cell * 0.09f
                canvas.drawRoundRect(
                    RectF(left + pad, top + pad, left + cell - pad, top + cell - pad),
                    cell * 0.38f,
                    cell * 0.38f,
                    dotPaint
                )
            }
        }

        // Draw 3 extra-rounded finder eyes (#8E0000)
        fun drawEye(startX: Int, startY: Int) {
            val l = quietMargin + startX * cell
            val t = quietMargin + startY * cell
            val outer = cell * 7f
            canvas.drawRoundRect(RectF(l, t, l + outer, t + outer), cell * 1.9f, cell * 1.9f, eyePaint)
            canvas.drawRoundRect(
                RectF(l + cell, t + cell, l + outer - cell, t + outer - cell),
                cell * 1.25f,
                cell * 1.25f,
                bgPaint
            )
            val innerL = l + cell * 2f
            val innerT = t + cell * 2f
            val inner = cell * 3f
            canvas.drawOval(RectF(innerL, innerT, innerL + inner, innerT + inner), eyePaint)
        }
        drawEye(0, 0)
        drawEye(modules - 7, 0)
        drawEye(0, modules - 7)

        // Draw circular logo in center with #D84315 border
        if (centerLogo != null) {
            val whitePadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FFF59D")
            }
            canvas.drawCircle(cx, cy, logoRadius + 6f, whitePadPaint)

            val logoSize = (logoRadius * 2f).toInt().coerceAtLeast(16)
            val circular = cropCircularBitmap(centerLogo, logoSize)
            canvas.drawBitmap(circular, cx - logoRadius, cy - logoRadius, null)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#D84315")
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.012f).coerceAtLeast(3f)
            }
            canvas.drawCircle(cx, cy, logoRadius, ringPaint)
        }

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
        val qrBmp = generateStyledShareQrBitmap(profile.profileUrl, 530, logo)
        c.drawBitmap(qrBmp, 215f, 361f, null)

        // Scan hint
        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#BF360C")
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(
            if (isHi) "प्रोफ़ाइल देखने के लिए QR स्कैन करें" else "Scan QR to view profile on Sangam",
            w / 2f,
            974f,
            hintPaint
        )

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

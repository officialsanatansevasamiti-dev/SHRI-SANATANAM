package com.example.util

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
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.RegistrationReceiptData
import com.example.data.SanatanamNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

object RegistrationReceiptHelper {

    suspend fun buildReceiptBitmap(
        context: Context,
        receipt: RegistrationReceiptData
    ): Bitmap = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1660
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Cream parchment canvas
        canvas.drawColor(Color.parseColor("#FFFDF5"))

        // Top Dark Maroon-Gold Header (#3F0C16 -> #791D2A)
        val headerH = 380f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), headerH,
                intArrayOf(
                    Color.parseColor("#3F0C16"),
                    Color.parseColor("#621622"),
                    Color.parseColor("#791D2A")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), headerH, headerPaint)

        // Gold header bottom trim
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7A04B")
            strokeWidth = 8f
        }
        canvas.drawLine(0f, headerH, width.toFloat(), headerH, goldLinePaint)

        // Logo in header
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        if (logoBitmap != null) {
            val logoR = 56f
            val lx = width / 2f
            val ly = 96f
            canvas.drawCircle(lx, ly, logoR + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C7A04B") })
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(lx, ly, logoR, Path.Direction.CW) })
            canvas.drawBitmap(
                logoBitmap,
                Rect(0, 0, logoBitmap.width, logoBitmap.height),
                RectF(lx - logoR, ly - logoR, lx + logoR, ly + logoR),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        }

        val centerGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE6A8")
            textAlign = Paint.Align.CENTER
            textSize = 44f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("SHRI SANATANAM", width / 2f, 208f, centerGoldPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5DFB0")
            textAlign = Paint.Align.CENTER
            textSize = 23f
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("A DIVINE COMMUNITY", width / 2f, 248f, subtitlePaint)

        // Pill badge: USER REGISTRATION RECEIPT
        val badgeRect = RectF(width / 2f - 280f, 276f, width / 2f + 280f, 336f)
        canvas.drawRoundRect(
            badgeRect,
            30f, 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A070E") }
        )
        canvas.drawRoundRect(
            badgeRect,
            30f, 30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C7A04B")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        canvas.drawText(
            "USER REGISTRATION RECEIPT",
            width / 2f,
            316f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FCE7A6")
                textAlign = Paint.Align.CENTER
                textSize = 25f
                letterSpacing = 0.09f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        // Main Cream Receipt Card (#FFFAF0, border #C7A04B)
        val cardRect = RectF(46f, 412f, width - 46f, height - 46f)
        canvas.drawRoundRect(
            cardRect,
            32f, 32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFAF0") }
        )
        canvas.drawRoundRect(
            cardRect,
            32f, 32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C7A04B")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
        )

        // Profile Photo
        val avatarBitmap = loadAvatarBitmap(context, receipt.profilePhotoPathOrUrl) ?: logoBitmap
        val avR = 76f
        val avX = width / 2f
        val avY = 524f
        canvas.drawCircle(avX, avY, avR + 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C7A04B") })
        if (avatarBitmap != null) {
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(avX, avY, avR, Path.Direction.CW) })
            val minSide = minOf(avatarBitmap.width, avatarBitmap.height)
            val l = (avatarBitmap.width - minSide) / 2
            val t = (avatarBitmap.height - minSide) / 2
            canvas.drawBitmap(
                avatarBitmap,
                Rect(l, t, l + minSide, t + minSide),
                RectF(avX - avR, avY - avR, avX + avR, avY + avR),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        }

        // Full Name + REGISTERED MEMBER badge
        canvas.drawText(
            receipt.fullName.ifBlank { receipt.username }.take(30),
            width / 2f,
            654f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#3F0C16")
                textAlign = Paint.Align.CENTER
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        val memPill = RectF(width / 2f - 190f, 678f, width / 2f + 190f, 728f)
        canvas.drawRoundRect(memPill, 25f, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7E6B7") })
        canvas.drawText(
            "REGISTERED MEMBER",
            width / 2f,
            712f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#791D2A")
                textAlign = Paint.Align.CENTER
                textSize = 24f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        // Detail Rows
        val rows = buildList {
            add("NAME" to receipt.fullName.ifBlank { "-" })
            add("USERNAME" to "@${receipt.username.trimStart('@')}")
            add("EMAIL" to receipt.email.ifBlank { "-" })
            add("PASSWORD" to receipt.password.ifBlank { "-" })
            if (receipt.mobile.isNotBlank()) add("MOBILE" to receipt.mobile)
            add("REGISTERED BY" to receipt.registeredBy.ifBlank { "SHRI SANATANAM" })
            add("DATE" to receipt.dateText.ifBlank { "-" })
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A5228")
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B090C")
            textSize = 28f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAD9B0")
            strokeWidth = 2f
        }

        var rowY = 790f
        val leftX = 96f
        val rightX = width - 96f
        for ((index, pair) in rows.withIndex()) {
            canvas.drawText(pair.first, leftX, rowY, labelPaint)
            canvas.drawText(pair.second.take(36), rightX, rowY, valuePaint)
            if (index < rows.lastIndex) {
                canvas.drawLine(leftX, rowY + 24f, rightX, rowY + 24f, rowDividerPaint)
            }
            rowY += 76f
        }

        // Warning Note Box
        val warnTop = (rowY + 28f).coerceAtLeast(1340f)
        val warnRect = RectF(90f, warnTop, width - 90f, warnTop + 104f)
        canvas.drawRoundRect(warnRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF0D6") })
        canvas.drawRoundRect(
            warnRect,
            20f, 20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D9480F")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )
        canvas.drawText(
            "⚠ पासवर्ड सुरक्षित रखें। यह रसीद केवल एक बार दिखाई जाती है।",
            width / 2f,
            warnTop + 62f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#9A270A")
                textAlign = Paint.Align.CENTER
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        // Footer
        canvas.drawText(
            "WELCOME TO SHRI SANATANAM  •  धर्मो रक्षति रक्षितः",
            width / 2f,
            height - 88f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B2D0B")
                textAlign = Paint.Align.CENTER
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        bitmap
    }

    suspend fun downloadReceiptPng(context: Context, receipt: RegistrationReceiptData): Boolean {
        val bitmap = buildReceiptBitmap(context, receipt)
        val fileName = "ShriSanatanam_Receipt_${receipt.username.ifBlank { "member" }}"
        return QrAndCardHelper.saveCardToGallery(context, bitmap, fileName)
    }

    suspend fun shareReceiptPng(context: Context, receipt: RegistrationReceiptData) {
        val bitmap = buildReceiptBitmap(context, receipt)
        val uri = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
                val file = File(dir, "registration_receipt_${receipt.username.ifBlank { "member" }}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }

        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Shri Sanatanam Registration Receipt")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "🙏 श्री सनातनम् परिवार में आपका स्वागत है! Username: @${receipt.username}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val started = runCatching {
                context.startActivity(Intent.createChooser(intent, "Share Registration Receipt"))
                true
            }.getOrDefault(false)
            if (started) return
        }

        Toast.makeText(context, "Unable to share receipt", Toast.LENGTH_SHORT).show()
    }

    private fun loadAvatarBitmap(context: Context, pathOrUrl: String): Bitmap? {
        if (pathOrUrl.isBlank()) return null
        val localFile = File(pathOrUrl)
        if (localFile.exists()) {
            return runCatching { BitmapFactory.decodeFile(localFile.absolutePath) }.getOrNull()
        }
        if (pathOrUrl.startsWith("http")) {
            return runCatching {
                val client = SanatanamNetworkClient.okHttpClient(context)
                val req = Request.Builder().url(pathOrUrl).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        }
        return null
    }
}

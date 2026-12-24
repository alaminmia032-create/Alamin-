package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.toBengaliDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object AyahImageShareHelper {
    private const val CARD_WIDTH = 1080
    private const val OUTER_PAD = 64f
    private const val INNER_PAD = 56f

    fun renderAyahCardBitmap(
        context: Context,
        surahNumber: Int,
        surahNameBn: String,
        surahNameAr: String,
        ayahNumber: Int,
        textAr: String,
        textBn: String
    ): Bitmap {
        val amiriTypeface = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF
        val bengaliTypeface = ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.SANS_SERIF

        val contentWidth = (CARD_WIDTH - (OUTER_PAD + INNER_PAD) * 2).toInt()

        val headerText = "${surahNameBn.ifBlank { "সূরা ${toBengaliDigits(surahNumber)}" }} • আয়াত ${toBengaliDigits(ayahNumber)}"
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8C15A")
            textSize = 36f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val surahArPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9B866")
            textSize = 44f
            typeface = amiriTypeface
            textAlign = Paint.Align.CENTER
        }

        val arPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFDF7")
            textSize = 58f
            typeface = amiriTypeface
        }

        val bnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8F2EC")
            textSize = 36f
            typeface = bengaliTypeface
        }

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C5D6CC")
            textSize = 28f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val arLayout = if (textAr.isNotBlank()) {
            StaticLayout.Builder.obtain(textAr, 0, textAr.length, arPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(14f, 1.35f)
                .build()
        } else null

        val bnLayout = if (textBn.isNotBlank()) {
            StaticLayout.Builder.obtain(textBn, 0, textBn.length, bnPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.25f)
                .build()
        } else null

        val headerBlockH = if (surahNameAr.isNotBlank()) 136f else 84f
        val arH = (arLayout?.height ?: 0).toFloat()
        val bnH = (bnLayout?.height ?: 0).toFloat()
        val dividerGap = if (arLayout != null && bnLayout != null) 72f else 32f
        val totalHeight = (OUTER_PAD * 2 + INNER_PAD * 2 + headerBlockH + 40f + arH + dividerGap + bnH + 110f)
            .coerceAtLeast(920f)
            .toInt()

        val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep emerald gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), totalHeight.toFloat(),
                intArrayOf(
                    Color.parseColor("#083322"),
                    Color.parseColor("#0E5438"),
                    Color.parseColor("#0A3D28")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), totalHeight.toFloat(), bgPaint)

        // Subtle gold ornamental double border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66E8C15A")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val outerRect = RectF(OUTER_PAD, OUTER_PAD, CARD_WIDTH - OUTER_PAD, totalHeight - OUTER_PAD)
        val innerRect = RectF(OUTER_PAD + 14f, OUTER_PAD + 14f, CARD_WIDTH - OUTER_PAD - 14f, totalHeight - OUTER_PAD - 14f)
        canvas.drawRoundRect(outerRect, 36f, 36f, outerBorderPaint)
        canvas.drawRoundRect(innerRect, 28f, 28f, innerBorderPaint)

        var y = OUTER_PAD + INNER_PAD + 42f
        val centerX = CARD_WIDTH / 2f

        // Header Surah & Ayah
        canvas.drawText(headerText, centerX, y, headerPaint)
        if (surahNameAr.isNotBlank()) {
            y += 58f
            canvas.drawText(surahNameAr, centerX, y, surahArPaint)
        }

        // Gold horizontal divider
        y += 34f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99E8C15A")
            strokeWidth = 2f
        }
        canvas.drawLine(centerX - 160f, y, centerX + 160f, y, linePaint)
        y += 42f

        // Arabic Ayah
        if (arLayout != null) {
            canvas.save()
            canvas.translate(OUTER_PAD + INNER_PAD, y)
            arLayout.draw(canvas)
            canvas.restore()
            y += arH
        }

        if (arLayout != null && bnLayout != null) {
            y += 34f
            canvas.drawCircle(centerX, y, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E8C15A")
            })
            y += 38f
        } else {
            y += 32f
        }

        // Bengali translation
        if (bnLayout != null) {
            canvas.save()
            canvas.translate(OUTER_PAD + INNER_PAD, y)
            bnLayout.draw(canvas)
            canvas.restore()
        }

        // Footer app name
        val footerY = totalHeight - OUTER_PAD - INNER_PAD + 14f
        canvas.drawLine(centerX - 100f, footerY - 46f, centerX + 100f, footerY - 46f, linePaint)
        canvas.drawText("Alamin এর কোরআন শরীফ", centerX, footerY, footerPaint)

        return bitmap
    }

    suspend fun saveAndShareBitmap(
        context: Context,
        bitmap: Bitmap,
        surahNumber: Int,
        ayahNumber: Int,
        shareTitle: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, "shared_ayahs")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val file = File(cacheDir, "ayah_${surahNumber}_${ayahNumber}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(sendIntent, shareTitle))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

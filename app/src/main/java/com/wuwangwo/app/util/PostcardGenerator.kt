package com.wuwangwo.app.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.wuwangwo.app.data.AppFontStyle
import com.wuwangwo.app.data.QuoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

object PostcardGenerator {

    /**
     * 渲染奶油勿忘蓝微卡通手账风金句明信片（1080px 高清宽幅）
     */
    suspend fun renderPostcard(
        quote: QuoteEntity,
        includeNote: Boolean = true,
        fontStyle: AppFontStyle = AppFontStyle.SERIF,
        customFontPath: String = ""
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = 1080
        val outerPad = 64f
        val cardPadH = 82f
        val textWidth = (width - outerPad * 2 - cardPadH * 2).toInt()

        val normalTf = CustomFontManager.resolveAndroidTypeface(fontStyle, customFontPath, bold = false)
        val boldTf = CustomFontManager.resolveAndroidTypeface(fontStyle, customFontPath, bold = true)

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2F2B28.toInt()
            textSize = 44f
            typeface = normalTf
        }
        val quoteLayout = StaticLayout.Builder
            .obtain(quote.content.trim(), 0, quote.content.trim().length, quotePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(22f, 1.0f)
            .setIncludePad(true)
            .build()

        val attrText = quote.attributionText()
        val attrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF456B96.toInt()
            textSize = 30f
            typeface = boldTf
        }
        val attrLayout = if (attrText.isNotBlank()) {
            StaticLayout.Builder
                .obtain(attrText, 0, attrText.length, attrPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(10f, 1.0f)
                .build()
        } else null

        val cleanNote = quote.note.trim()
        val showNote = includeNote && cleanNote.isNotEmpty()
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF78716A.toInt()
            textSize = 27f
            typeface = normalTf
        }
        val noteLayout = if (showNote) {
            val txt = "小记：$cleanNote"
            StaticLayout.Builder
                .obtain(txt, 0, txt.length, notePaint, textWidth - 56)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(12f, 1.0f)
                .build()
        } else null

        val topSpace = 170f
        val attrSpace = if (attrLayout != null) attrLayout.height + 44f else 24f
        val noteSpace = if (noteLayout != null) noteLayout.height + 76f else 0f
        val bottomSpace = 160f

        val cardHeight = (topSpace + quoteLayout.height + attrSpace + noteSpace + bottomSpace)
            .coerceAtLeast(760f)
        val totalHeight = (cardHeight + outerPad * 2 + 16f).toInt()

        val bmp = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. 奶油纸底
        canvas.drawColor(0xFFFAF8F4.toInt())

        val cardRect = RectF(outerPad, outerPad, width - outerPad, outerPad + cardHeight)

        // 2. 纸片实体偏移微投影
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEAE3D8.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + 10f, cardRect.right, cardRect.bottom + 10f),
            48f,
            48f,
            shadowPaint
        )

        // 3. 纯白手账主卡片 + 1.5dp 柔和描边
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC5D8EC.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardBorderPaint)

        // 4. 内层手账虚线框
        val innerDashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5DFD5.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
        }
        val innerRect = RectF(
            cardRect.left + 26f,
            cardRect.top + 26f,
            cardRect.right - 26f,
            cardRect.bottom - 26f
        )
        canvas.drawRoundRect(innerRect, 36f, 36f, innerDashPaint)

        // 5. 顶部暖杏微卡通手账胶带
        val tapeRect = RectF(width / 2f - 105f, cardRect.top - 18f, width / 2f + 105f, cardRect.top + 24f)
        val tapeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFDF2E9.toInt() }
        val tapeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF0D2BC.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(tapeRect, 12f, 12f, tapeFill)
        canvas.drawRoundRect(tapeRect, 12f, 12f, tapeBorder)

        // 6. 左上角装饰大引号 + 勿忘我小蓝花
        drawForgetMeNotFlower(canvas, cardRect.left + 86f, cardRect.top + 88f, 26f)
        val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD9E6F4.toInt()
            textSize = 112f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", cardRect.left + 122f, cardRect.top + 132f, quoteMarkPaint)

        // 7. 绘制句子正文
        var cursorY = cardRect.top + topSpace
        canvas.save()
        canvas.translate(cardRect.left + cardPadH, cursorY)
        quoteLayout.draw(canvas)
        canvas.restore()
        cursorY += quoteLayout.height

        // 8. 绘制出处/作者
        if (attrLayout != null) {
            cursorY += 36f
            canvas.save()
            canvas.translate(cardRect.left + cardPadH, cursorY)
            attrLayout.draw(canvas)
            canvas.restore()
            cursorY += attrLayout.height
        }

        // 9. 绘制可选随手小批注
        if (noteLayout != null) {
            cursorY += 36f
            val noteBox = RectF(
                cardRect.left + cardPadH,
                cursorY,
                cardRect.right - cardPadH,
                cursorY + noteLayout.height + 40f
            )
            val noteBoxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFAF8F4.toInt() }
            val noteBoxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE5DFD5.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(noteBox, 22f, 22f, noteBoxFill)
            canvas.drawRoundRect(noteBox, 22f, 22f, noteBoxStroke)

            canvas.save()
            canvas.translate(noteBox.left + 28f, noteBox.top + 20f)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        // 10. 底部勿忘窝印章与日期
        val footerY = cardRect.bottom - 68f
        drawForgetMeNotFlower(canvas, cardRect.left + cardPadH + 16f, footerY - 10f, 16f)
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF5C88B8.toInt()
            textSize = 25f
            typeface = boldTf
        }
        canvas.drawText("勿忘窝 · 拾句签", cardRect.left + cardPadH + 44f, footerY, stampPaint)

        val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.CHINA).format(Date(quote.createdAt))
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA69E95.toInt()
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(dateStr, cardRect.right - cardPadH, footerY, datePaint)

        bmp
    }

    private fun drawForgetMeNotFlower(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5C88B8.toInt() }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFAF8F4.toInt() }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE09A6B.toInt() }

        val orbit = radius * 0.46f
        val pr = radius * 0.40f
        for (i in 0 until 5) {
            val rad = Math.toRadians(-90.0 + i * 72.0)
            canvas.drawCircle(
                cx + (orbit * cos(rad)).toFloat(),
                cy + (orbit * sin(rad)).toFloat(),
                pr,
                petalPaint
            )
        }
        canvas.drawCircle(cx, cy, radius * 0.28f, ringPaint)
        canvas.drawCircle(cx, cy, radius * 0.18f, centerPaint)
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = "勿忘窝_拾句_${System.currentTimeMillis()}.png"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/勿忘窝")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("无法写入系统相册")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("无法打开图片输出流")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    resolver.update(uri, done, null, null)
                }
                uri
            }
        }

    suspend fun sharePostcard(context: Context, bitmap: Bitmap) {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "postcards").apply { mkdirs() }
            val file = File(dir, "wuwangwo_quote_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享拾句明信片"))
    }
}

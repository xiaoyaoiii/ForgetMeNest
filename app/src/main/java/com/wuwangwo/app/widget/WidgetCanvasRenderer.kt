package com.wuwangwo.app.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.wuwangwo.app.data.AppFontStyle
import com.wuwangwo.app.data.ChecklistItem
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.CustomFontManager
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class WidgetDataSnapshot(
    val today: LocalDate = LocalDate.now(),
    val activeDayEvents: List<DayEventEntity> = emptyList(),
    val activeMemos: List<MemoEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs()
)

data class SlotInteractionMeta(
    val openType: String = "",   // "day", "memo", "quote", ""
    val targetId: Long = -1L,
    val checklistMemoId: Long = -1L,
    val checklistItemIds: List<String> = emptyList(),
    val hasQuoteNextAction: Boolean = false,
    val hasNewMemoAction: Boolean = false
)

data class RenderedWidgetBundle(
    val bitmap: Bitmap,
    val primaryMeta: SlotInteractionMeta,
    val secondaryMeta: SlotInteractionMeta?
)

/**
 * Retina 高分屏超采样离屏矢量小组件绘制器：
 * 同时服务于 App 内「小组件工坊」高清预览与手机桌面真实像素密度 / 真实宽高比渲染
 */
object WidgetCanvasRenderer {

    private const val SHAPE_PAINT_FLAGS =
        Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG

    private const val TEXT_PAINT_FLAGS =
        Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG

    private val FULL_CN_YMD_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日")
    private val SHORT_YMD_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private inline fun shapePaint(block: Paint.() -> Unit = {}): Paint =
        Paint(SHAPE_PAINT_FLAGS).apply(block)

    private inline fun crispTextPaint(block: TextPaint.() -> Unit = {}): TextPaint =
        TextPaint(TEXT_PAINT_FLAGS).apply {
            hinting = Paint.HINTING_ON
            block()
        }

    fun render(
        spec: CustomWidgetSpec,
        data: WidgetDataSnapshot,
        metrics: WidgetRenderMetrics? = null
    ): RenderedWidgetBundle {
        val sizeType = WidgetSizeType.fromCode(spec.sizeType)
        val resolvedMetrics = metrics ?: sizeType.defaultMetrics()
        val w = resolvedMetrics.widthPx.coerceAtLeast(320)
        val h = resolvedMetrics.heightPx.coerceAtLeast(280)
        val pxPerDp = resolvedMetrics.pxPerDp.coerceAtLeast(2.0f)

        // 1 设计单位 ≈ 0.545 dp；同时以实际画布宽高做安全夹紧，无论何种屏幕拉伸比例均锐利且不越界
        val scale = minOf(pxPerDp * 0.545f, w / 295f, h / 295f)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val effectiveStyle = when (spec.fontMode) {
            "SANS" -> AppFontStyle.SANS
            "SERIF" -> AppFontStyle.SERIF
            "MONO" -> AppFontStyle.MONO
            else -> data.prefs.fontStyle
        }
        val normalTf = CustomFontManager.resolveAndroidTypeface(effectiveStyle, data.prefs.customFontPath, bold = false)
        val boldTf = CustomFontManager.resolveAndroidTypeface(effectiveStyle, data.prefs.customFontPath, bold = true)

        val accentColor = if (spec.accentKey == "APRICOT") 0xFFE09A6B.toInt() else 0xFF5C88B8.toInt()
        val accentSoftColor = if (spec.accentKey == "APRICOT") 0xFFFDF2E9.toInt() else 0xFFEAF1F8.toInt()
        val primaryTextCol = if (spec.lightTextMode) 0xFFFAF8F4.toInt() else 0xFF2B2724.toInt()
        val secondaryTextCol = if (spec.lightTextMode) 0xFFDCD8D2.toInt() else 0xFF6A635C.toInt()
        val dividerCol = if (spec.lightTextMode) 0x44FFFFFF else 0xFFE2DBD0.toInt()

        val pad = 1.6f * pxPerDp
        val cardRect = RectF(pad, pad, w - pad, h - pad)
        val radiusPx = spec.cornerRadiusDp.coerceIn(6, 32) * pxPerDp

        // 1. 绘制背景（自定义相册高清图 或 预设色 + 0~100% 不透明度）
        val opacityAlpha = ((spec.bgOpacity.coerceIn(0, 100) * 255) / 100).coerceIn(0, 255)
        val bgBitmap = loadBgPhotoIfPresent(spec.bgImagePath)

        if (bgBitmap != null && opacityAlpha > 0) {
            val shaderPaint = shapePaint {
                alpha = opacityAlpha
                shader = createCenterCropShader(bgBitmap, cardRect.width(), cardRect.height(), cardRect.left, cardRect.top)
            }
            canvas.drawRoundRect(cardRect, radiusPx, radiusPx, shaderPaint)

            val maskPct = spec.bgImageMaskAlpha.coerceIn(0, 85)
            if (maskPct > 0) {
                val maskColor = if (spec.lightTextMode) {
                    Color.argb((maskPct * 255) / 100, 22, 24, 28)
                } else {
                    Color.argb((maskPct * 255) / 100, 250, 248, 244)
                }
                val maskPaint = shapePaint { color = maskColor }
                canvas.drawRoundRect(cardRect, radiusPx, radiusPx, maskPaint)
            }
        } else if (opacityAlpha > 0) {
            val preset = WidgetBgPreset.fromCode(spec.bgPreset)
            val baseRgb = preset.argb and 0x00FFFFFF
            val bgPaint = shapePaint {
                color = (opacityAlpha shl 24) or baseRgb
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(cardRect, radiusPx, radiusPx, bgPaint)
        }

        // 2. 顶部微卡通装饰（彩带顶栏 / 活页双孔 / 手账小胶带）
        val topDecor = WidgetTopDecor.fromCode(spec.topDecor)
        var contentTopInset = 18f * scale

        when (topDecor) {
            WidgetTopDecor.COLOR_BAND -> {
                val bandH = 43f * scale
                canvas.save()
                val clipPath = Path().apply {
                    addRoundRect(cardRect, radiusPx, radiusPx, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                val bandPaint = shapePaint {
                    color = Color.argb(
                        opacityAlpha.coerceAtLeast(195),
                        Color.red(accentColor),
                        Color.green(accentColor),
                        Color.blue(accentColor)
                    )
                }
                canvas.drawRect(cardRect.left, cardRect.top, cardRect.right, cardRect.top + bandH, bandPaint)
                // 彩带左右两个正圆小白孔
                val holePaint = shapePaint { color = 0xEEFAF8F4.toInt() }
                canvas.drawCircle(cardRect.left + 22f * scale, cardRect.top + bandH * 0.5f, 5.5f * scale, holePaint)
                canvas.drawCircle(cardRect.right - 22f * scale, cardRect.top + bandH * 0.5f, 5.5f * scale, holePaint)
                canvas.restore()
                contentTopInset = bandH + 12f * scale
            }

            WidgetTopDecor.BINDER_HOLES -> {
                val holeFill = shapePaint {
                    color = if (spec.lightTextMode) 0x55FFFFFF else 0xFFEAE3D8.toInt()
                }
                val holeStroke = shapePaint {
                    color = dividerCol
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f * pxPerDp
                }
                val holeCount = if (sizeType == WidgetSizeType.SMALL_2X2) 2 else 4
                val step = cardRect.width() / (holeCount + 1)
                for (i in 1..holeCount) {
                    val hx = cardRect.left + step * i
                    val hy = cardRect.top + 16f * scale
                    canvas.drawCircle(hx, hy, 6f * scale, holeFill)
                    canvas.drawCircle(hx, hy, 6f * scale, holeStroke)
                }
                contentTopInset = 32f * scale
            }

            WidgetTopDecor.WASHI_TAPE -> {
                val tapeW = 94f * scale
                val tapeH = 18f * scale
                val tapeRect = RectF(
                    cardRect.centerX() - tapeW / 2f,
                    cardRect.top + 4f * scale,
                    cardRect.centerX() + tapeW / 2f,
                    cardRect.top + 4f * scale + tapeH
                )
                val tapeFill = shapePaint {
                    color = if (spec.accentKey == "APRICOT") 0xDDFDF2E9.toInt() else 0xDDEAF1F8.toInt()
                }
                val tapeBorder = shapePaint {
                    color = accentColor
                    alpha = 115
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f * pxPerDp
                }
                canvas.drawRoundRect(tapeRect, 6f * scale, 6f * scale, tapeFill)
                canvas.drawRoundRect(tapeRect, 6f * scale, 6f * scale, tapeBorder)
                contentTopInset = 28f * scale
            }

            WidgetTopDecor.NONE -> {
                contentTopInset = 18f * scale
            }
        }

        // 3. 1.5dp 手账圆角描边
        if (spec.showBorder) {
            val borderPaint = shapePaint {
                color = if (spec.lightTextMode) 0x55FFFFFF else 0xFFDDD5C8.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.5f * pxPerDp
            }
            canvas.drawRoundRect(cardRect, radiusPx, radiusPx, borderPaint)
        }

        // 4. 内容分区与模块绘制
        val effectiveLayout = if (sizeType == WidgetSizeType.SMALL_2X2) {
            WidgetLayoutMode.SINGLE
        } else {
            WidgetLayoutMode.fromCode(spec.layoutMode)
        }

        val innerRect = RectF(
            cardRect.left + 18f * scale,
            cardRect.top + contentTopInset,
            cardRect.right - 18f * scale,
            cardRect.bottom - 16f * scale
        )

        val dashPaint = shapePaint {
            color = dividerCol
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * pxPerDp
            pathEffect = DashPathEffect(floatArrayOf(7f * scale, 5.5f * scale), 0f)
        }

        val primaryMeta: SlotInteractionMeta
        var secondaryMeta: SlotInteractionMeta? = null

        when (effectiveLayout) {
            WidgetLayoutMode.SINGLE -> {
                primaryMeta = drawSlotContent(
                    canvas = canvas,
                    rect = innerRect,
                    slot = spec.primarySlot,
                    spec = spec,
                    topBandTitleRect = if (topDecor == WidgetTopDecor.COLOR_BAND) {
                        RectF(cardRect.left + 36f * scale, cardRect.top, cardRect.right - 36f * scale, cardRect.top + 43f * scale)
                    } else null,
                    data = data,
                    normalTf = normalTf,
                    boldTf = boldTf,
                    primaryCol = primaryTextCol,
                    secondaryCol = secondaryTextCol,
                    accentCol = accentColor,
                    accentSoftCol = accentSoftColor,
                    dividerCol = dividerCol,
                    scale = scale
                )
            }

            WidgetLayoutMode.SPLIT_LR -> {
                val midX = innerRect.centerX()
                canvas.drawLine(midX, innerRect.top + 4f * scale, midX, innerRect.bottom - 4f * scale, dashPaint)
                val leftRect = RectF(innerRect.left, innerRect.top, midX - 12f * scale, innerRect.bottom)
                val rightRect = RectF(midX + 12f * scale, innerRect.top, innerRect.right, innerRect.bottom)

                primaryMeta = drawSlotContent(
                    canvas, leftRect, spec.primarySlot, spec, null,
                    data, normalTf, boldTf, primaryTextCol, secondaryTextCol, accentColor, accentSoftColor, dividerCol, scale * 0.92f
                )
                secondaryMeta = drawSlotContent(
                    canvas, rightRect, spec.secondarySlot, spec, null,
                    data, normalTf, boldTf, primaryTextCol, secondaryTextCol, accentColor, accentSoftColor, dividerCol, scale * 0.92f
                )
            }

            WidgetLayoutMode.SPLIT_TB -> {
                val splitRatio = if (WidgetModuleType.fromCode(spec.primarySlot.moduleType) == WidgetModuleType.TODAY_CALENDAR) {
                    0.34f
                } else {
                    0.48f
                }
                val splitY = innerRect.top + innerRect.height() * splitRatio
                canvas.drawLine(innerRect.left + 4f * scale, splitY, innerRect.right - 4f * scale, splitY, dashPaint)
                val topRect = RectF(innerRect.left, innerRect.top, innerRect.right, splitY - 10f * scale)
                val bottomRect = RectF(innerRect.left, splitY + 10f * scale, innerRect.right, innerRect.bottom)

                primaryMeta = drawSlotContent(
                    canvas, topRect, spec.primarySlot, spec, null,
                    data, normalTf, boldTf, primaryTextCol, secondaryTextCol, accentColor, accentSoftColor, dividerCol, scale * 0.92f
                )
                secondaryMeta = drawSlotContent(
                    canvas, bottomRect, spec.secondarySlot, spec, null,
                    data, normalTf, boldTf, primaryTextCol, secondaryTextCol, accentColor, accentSoftColor, dividerCol, scale * 0.92f
                )
            }
        }

        // 5. 右下角勿忘我五瓣小蓝花贴纸装饰
        if (spec.showCornerFlower) {
            drawForgetMeNotFlower(
                canvas = canvas,
                cx = cardRect.right - 22f * scale,
                cy = cardRect.bottom - 22f * scale,
                radius = 13.5f * scale
            )
        }

        return RenderedWidgetBundle(
            bitmap = bmp,
            primaryMeta = primaryMeta,
            secondaryMeta = secondaryMeta
        )
    }

    private fun drawSlotContent(
        canvas: Canvas,
        rect: RectF,
        slot: WidgetSlotConfig,
        spec: CustomWidgetSpec,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        accentSoftCol: Int,
        dividerCol: Int,
        scale: Float
    ): SlotInteractionMeta {
        return when (WidgetModuleType.fromCode(slot.moduleType)) {
            WidgetModuleType.DAY_SINGLE -> drawDaySingle(
                canvas, rect, slot, topBandTitleRect, data, normalTf, boldTf, primaryCol, secondaryCol, accentCol, dividerCol, scale
            )
            WidgetModuleType.DAY_LIST -> drawDayList(
                canvas, rect, topBandTitleRect, data, normalTf, boldTf, primaryCol, secondaryCol, accentCol, accentSoftCol, spec.lightTextMode, scale
            )
            WidgetModuleType.TODAY_CALENDAR -> drawTodayCalendar(
                canvas, rect, topBandTitleRect, data, normalTf, boldTf, primaryCol, secondaryCol, accentCol, scale
            )
            WidgetModuleType.MEMO_CARD -> drawMemoSlot(
                canvas, rect, slot, topBandTitleRect, data, normalTf, boldTf, primaryCol, secondaryCol, accentCol, dividerCol, scale
            )
            WidgetModuleType.QUOTE_SLIP -> drawQuoteSlot(
                canvas, rect, slot, topBandTitleRect, data, normalTf, boldTf, primaryCol, secondaryCol, accentCol, scale
            )
        }
    }

    private fun drawDaySingle(
        canvas: Canvas,
        rect: RectF,
        slot: WidgetSlotConfig,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        dividerCol: Int,
        scale: Float
    ): SlotInteractionMeta {
        val visibleEvents = data.activeDayEvents.filter { !it.isHidden && !it.isArchived }
        val target = visibleEvents.firstOrNull { it.id == slot.targetDayId }
            ?: visibleEvents.firstOrNull { it.isPinned }
            ?: visibleEvents.firstOrNull()

        if (target == null) {
            drawCenteredHint(canvas, rect, "点击添加重要时光", secondaryCol, normalTf, 22f * scale)
            return SlotInteractionMeta(openType = "day", targetId = -1L)
        }

        val resolved = target.resolve(data.today)
        var topY = rect.top

        // 标题（若有彩带顶栏则画在彩带上，否则画在卡片顶部）
        if (topBandTitleRect != null) {
            val bandTitlePaint = crispTextPaint {
                color = Color.WHITE
                textSize = 22f * scale
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val ellipsized = TextUtils.ellipsize(resolved.headerLabel, bandTitlePaint, topBandTitleRect.width(), TextUtils.TruncateAt.END).toString()
            val fm = bandTitlePaint.fontMetrics
            val baseline = topBandTitleRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(ellipsized, topBandTitleRect.centerX(), baseline, bandTitlePaint)
        } else {
            val titlePaint = crispTextPaint {
                color = if (target.isCountUp) 0xFFD98650.toInt() else accentCol
                textSize = 22f * scale
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val ellipsized = TextUtils.ellipsize(resolved.headerLabel, titlePaint, rect.width(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellipsized, rect.centerX(), topY + 23f * scale, titlePaint)
            topY += 33f * scale
        }

        // 底部具体年月日 + 农历星期行数高度预留
        val footerLines = mutableListOf<Pair<String, Boolean>>()
        if (slot.showTargetYmd) {
            footerLines.add(resolved.targetSolarDate.format(FULL_CN_YMD_FMT) to true)
        }
        if (slot.showTargetLunarAndWeek) {
            val lunarShort = "农历${resolved.targetLunarDate.formatShort()}"
            val week = ChineseLunarCalendar.weekdayText(resolved.targetSolarDate)
            footerLines.add("$lunarShort · $week" to false)
        }

        val footerHeight = when (footerLines.size) {
            2 -> 56f * scale
            1 -> 31f * scale
            else -> 4f * scale
        }

        // 中部超大倒计时/正数天数
        val centerAreaBottom = (rect.bottom - footerHeight).coerceAtLeast(topY + 40f * scale)
        val centerY = (topY + centerAreaBottom) / 2f

        val isTodayCountdown = !target.isCountUp && resolved.isToday
        val mainNumStr = if (isTodayCountdown) "今天" else resolved.daysCount.toString()
        val numTextSize = when {
            rect.height() < 150f * scale -> 52f * scale
            mainNumStr.length >= 4 -> 64f * scale
            else -> 76f * scale
        }

        val numPaint = crispTextPaint {
            color = primaryCol
            textSize = numTextSize
            typeface = boldTf
        }
        val unitPaint = crispTextPaint {
            color = secondaryCol
            textSize = 21f * scale
            typeface = boldTf
        }

        val numWidth = numPaint.measureText(mainNumStr)
        val unitStr = if (isTodayCountdown) "" else "天"
        val unitWidth = if (unitStr.isEmpty()) 0f else unitPaint.measureText(unitStr) + 6f * scale
        val totalW = numWidth + unitWidth
        val startX = rect.centerX() - totalW / 2f

        val nFm = numPaint.fontMetrics
        val numBaseline = centerY - (nFm.ascent + nFm.descent) / 2f
        canvas.drawText(mainNumStr, startX, numBaseline, numPaint)
        if (unitStr.isNotEmpty()) {
            canvas.drawText(unitStr, startX + numWidth + 6f * scale, numBaseline - 4f * scale, unitPaint)
        }

        // 底部分割虚线与具体年月日
        if (footerLines.isNotEmpty()) {
            val dashY = centerAreaBottom + 2f * scale
            val dashPaint = shapePaint {
                color = dividerCol
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * scale
                pathEffect = DashPathEffect(floatArrayOf(6f * scale, 5f * scale), 0f)
            }
            canvas.drawLine(rect.left + 8f * scale, dashY, rect.right - 8f * scale, dashY, dashPaint)

            var fy = dashY + 22f * scale
            for ((lineText, isPrimary) in footerLines) {
                val fp = crispTextPaint {
                    color = if (isPrimary) primaryCol else secondaryCol
                    textSize = (if (isPrimary) 19.5f else 16.2f) * scale
                    typeface = if (isPrimary) boldTf else normalTf
                    textAlign = Paint.Align.CENTER
                }
                val txt = TextUtils.ellipsize(lineText, fp, rect.width(), TextUtils.TruncateAt.END).toString()
                canvas.drawText(txt, rect.centerX(), fy, fp)
                fy += 22f * scale
            }
        }

        return SlotInteractionMeta(openType = "day", targetId = target.id)
    }

    private fun drawDayList(
        canvas: Canvas,
        rect: RectF,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        accentSoftCol: Int,
        lightTextMode: Boolean,
        scale: Float
    ): SlotInteractionMeta {
        var curY = rect.top
        if (topBandTitleRect != null) {
            drawBandCenterTitle(canvas, topBandTitleRect, "重要时光一览", boldTf, 21f * scale)
        } else {
            val hp = crispTextPaint {
                color = accentCol
                textSize = 20.5f * scale
                typeface = boldTf
            }
            canvas.drawText("✿ 重要时光", rect.left, curY + 21f * scale, hp)
            curY += 31f * scale
        }

        val list = data.activeDayEvents.filter { !it.isHidden && !it.isArchived }
        if (list.isEmpty()) {
            drawCenteredHint(canvas, rect, "暂无重要时光，点击添加", secondaryCol, normalTf, 20f * scale)
            return SlotInteractionMeta(openType = "day")
        }

        val availH = (rect.bottom - curY).coerceAtLeast(40f)
        val rowH = 52f * scale
        val maxRows = max(1, (availH / rowH).toInt()).coerceAtMost(6)

        val titlePaint = crispTextPaint {
            color = primaryCol
            textSize = 19.2f * scale
            typeface = boldTf
        }
        val datePaint = crispTextPaint {
            color = secondaryCol
            textSize = 15f * scale
            typeface = normalTf
        }

        list.take(maxRows).forEach { ev ->
            val res = ev.resolve(data.today)
            val badgeText = when {
                !ev.isCountUp && res.isToday -> "今天"
                ev.isCountUp -> "已 ${res.daysCount} 天"
                else -> "剩 ${res.daysCount} 天"
            }
            val badgePaint = crispTextPaint {
                color = if (lightTextMode) Color.WHITE else if (ev.isCountUp) 0xFFC27C4E.toInt() else 0xFF456B96.toInt()
                textSize = 17.5f * scale
                typeface = boldTf
            }
            val bw = badgePaint.measureText(badgeText) + 22f * scale
            val badgeRect = RectF(rect.right - bw, curY + 6f * scale, rect.right, curY + 40f * scale)
            val badgeBg = shapePaint {
                color = if (lightTextMode) 0x33FFFFFF else if (ev.isCountUp) 0xFFFDF2E9.toInt() else accentSoftCol
            }
            canvas.drawRoundRect(badgeRect, 12f * scale, 12f * scale, badgeBg)
            canvas.drawText(badgeText, badgeRect.left + 11f * scale, badgeRect.centerY() + 6f * scale, badgePaint)

            val maxTitleW = (badgeRect.left - rect.left - 10f * scale).coerceAtLeast(40f)
            val tStr = TextUtils.ellipsize(ev.title, titlePaint, maxTitleW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(tStr, rect.left, curY + 21f * scale, titlePaint)

            val ymdLunar = "${res.targetSolarDate.format(SHORT_YMD_FMT)} · ${res.targetLunarDate.formatShort()}"
            val dStr = TextUtils.ellipsize(ymdLunar, datePaint, maxTitleW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(dStr, rect.left, curY + 41f * scale, datePaint)

            curY += rowH
        }

        return SlotInteractionMeta(openType = "day", targetId = list.first().id)
    }

    private fun drawTodayCalendar(
        canvas: Canvas,
        rect: RectF,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        scale: Float
    ): SlotInteractionMeta {
        val today = data.today
        val lunar = ChineseLunarCalendar.solarToLunar(today)
        val weekStr = ChineseLunarCalendar.weekdayText(today)
        val ymStr = "${today.year}年${today.monthValue}月"

        if (topBandTitleRect != null) {
            drawBandCenterTitle(canvas, topBandTitleRect, "$ymStr · $weekStr", boldTf, 21f * scale)
        }

        val compactHorizontal = rect.height() < 125f * scale && rect.width() > 260f * scale
        if (compactHorizontal) {
            val dayPaint = crispTextPaint {
                color = accentCol
                textSize = 54f * scale
                typeface = boldTf
            }
            val dayStr = "%02d".format(today.dayOfMonth)
            val dw = dayPaint.measureText(dayStr)
            val fm = dayPaint.fontMetrics
            val base = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(dayStr, rect.left + 4f * scale, base, dayPaint)

            val line1Paint = crispTextPaint {
                color = primaryCol
                textSize = 20.5f * scale
                typeface = boldTf
            }
            val line2Paint = crispTextPaint {
                color = secondaryCol
                textSize = 17f * scale
                typeface = normalTf
            }
            val tx = rect.left + dw + 18f * scale
            canvas.drawText("${today.format(FULL_CN_YMD_FMT)} $weekStr", tx, rect.centerY() - 5f * scale, line1Paint)
            canvas.drawText("农历 ${lunar.formatFull()}（${lunar.zodiac()}年）", tx, rect.centerY() + 20f * scale, line2Paint)
        } else {
            var cy = rect.top
            if (topBandTitleRect == null) {
                val headP = crispTextPaint {
                    color = accentCol
                    textSize = 20f * scale
                    typeface = boldTf
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("$ymStr · $weekStr", rect.centerX(), cy + 21f * scale, headP)
                cy += 29f * scale
            }

            val dayNumP = crispTextPaint {
                color = primaryCol
                textSize = 74f * scale
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val midY = (cy + rect.bottom - 36f * scale) / 2f
            val fm = dayNumP.fontMetrics
            canvas.drawText(today.dayOfMonth.toString(), rect.centerX(), midY - (fm.ascent + fm.descent) / 2f, dayNumP)

            val lunarP = crispTextPaint {
                color = secondaryCol
                textSize = 17.5f * scale
                typeface = boldTf
                textAlign = Paint.Align.CENTER
            }
            val lunarTxt = "${lunar.ganzhiYear()}${lunar.zodiac()}年 · ${lunar.formatShort()}"
            val ellip = TextUtils.ellipsize(lunarTxt, lunarP, rect.width(), TextUtils.TruncateAt.END).toString()
            canvas.drawText(ellip, rect.centerX(), rect.bottom - 8f * scale, lunarP)
        }

        return SlotInteractionMeta(openType = "day", targetId = -1L)
    }

    private fun drawMemoSlot(
        canvas: Canvas,
        rect: RectF,
        slot: WidgetSlotConfig,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        dividerCol: Int,
        scale: Float
    ): SlotInteractionMeta {
        val visibleMemos = data.activeMemos.filter { !it.isArchived && !it.isHidden }
        val specificMemo = if (slot.targetMemoId > 0) {
            visibleMemos.firstOrNull { it.id == slot.targetMemoId }
        } else {
            null
        }

        var curY = rect.top
        val headerTitle = specificMemo?.title?.takeIf { it.isNotBlank() } ?: "置顶随记"

        if (topBandTitleRect != null) {
            drawBandCenterTitle(canvas, topBandTitleRect, headerTitle, boldTf, 21f * scale)
        } else {
            val hp = crispTextPaint {
                color = accentCol
                textSize = 20f * scale
                typeface = boldTf
            }
            val maxW = (rect.width() - 46f * scale).coerceAtLeast(40f)
            val t = TextUtils.ellipsize("✿ $headerTitle", hp, maxW, TextUtils.TruncateAt.END).toString()
            canvas.drawText(t, rect.left, curY + 21f * scale, hp)

            val addP = crispTextPaint {
                color = accentCol
                textSize = 22.5f * scale
                typeface = boldTf
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("＋", rect.right, curY + 22f * scale, addP)
            curY += 31f * scale
        }

        if (visibleMemos.isEmpty()) {
            drawCenteredHint(canvas, rect, "暂无随记，点右上角＋新建", secondaryCol, normalTf, 19.5f * scale)
            return SlotInteractionMeta(openType = "memo", hasNewMemoAction = true)
        }

        val checklistTarget = specificMemo?.takeIf { it.isChecklist }
            ?: visibleMemos.firstOrNull { it.isPinned && it.isChecklist && slot.targetMemoId == -1L && visibleMemos.count { m -> m.isPinned } == 1 }

        if (checklistTarget != null) {
            val items: List<ChecklistItem> = checklistTarget.checklistItems()
            val availH = (rect.bottom - curY).coerceAtLeast(36f)
            val rowH = 42f * scale
            val maxRows = max(1, (availH / rowH).toInt()).coerceAtMost(4)
            val shown = items.take(maxRows)

            val boxStroke = shapePaint {
                color = accentCol
                style = Paint.Style.STROKE
                strokeWidth = 2.4f * scale
            }
            val boxFill = shapePaint {
                color = accentCol
                style = Paint.Style.FILL
            }
            val checkMarkP = shapePaint {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 2.6f * scale
                strokeCap = Paint.Cap.ROUND
            }

            shown.forEach { item ->
                val boxSize = 21f * scale
                val bx = rect.left + 2f * scale
                val by = curY + (rowH - boxSize) / 2f
                val boxRect = RectF(bx, by, bx + boxSize, by + boxSize)

                if (item.checked) {
                    canvas.drawRoundRect(boxRect, 6f * scale, 6f * scale, boxFill)
                    canvas.drawLine(bx + 5f * scale, by + 11f * scale, bx + 9f * scale, by + 15f * scale, checkMarkP)
                    canvas.drawLine(bx + 9f * scale, by + 15f * scale, bx + 16f * scale, by + 6.5f * scale, checkMarkP)
                } else {
                    canvas.drawRoundRect(boxRect, 6f * scale, 6f * scale, boxStroke)
                }

                val tp = crispTextPaint {
                    color = if (item.checked) secondaryCol else primaryCol
                    textSize = 18.5f * scale
                    typeface = normalTf
                    isStrikeThruText = item.checked
                }
                val txtW = (rect.width() - boxSize - 14f * scale).coerceAtLeast(30f)
                val line = TextUtils.ellipsize(item.text, tp, txtW, TextUtils.TruncateAt.END).toString()
                canvas.drawText(line, bx + boxSize + 10f * scale, curY + rowH * 0.66f, tp)
                curY += rowH
            }

            return SlotInteractionMeta(
                openType = "memo",
                targetId = checklistTarget.id,
                checklistMemoId = checklistTarget.id,
                checklistItemIds = shown.map { it.id },
                hasNewMemoAction = true
            )
        }

        if (specificMemo != null) {
            val body = specificMemo.content.ifBlank { specificMemo.previewText() }
            val tp = crispTextPaint {
                color = primaryCol
                textSize = 19f * scale
                typeface = normalTf
            }
            val availH = (rect.bottom - curY).coerceAtLeast(30f)
            val maxLines = max(1, (availH / (26f * scale)).toInt()).coerceAtMost(8)
            val layout = StaticLayout.Builder
                .obtain(body, 0, body.length, tp, rect.width().toInt().coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(5f * scale, 1f)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(rect.left, curY + 4f * scale)
            layout.draw(canvas)
            canvas.restore()
            return SlotInteractionMeta(openType = "memo", targetId = specificMemo.id, hasNewMemoAction = true)
        }

        val availH = (rect.bottom - curY).coerceAtLeast(36f)
        val rowH = 44f * scale
        val maxRows = max(1, (availH / rowH).toInt()).coerceAtMost(6)
        val rowTp = crispTextPaint {
            color = primaryCol
            textSize = 18.5f * scale
            typeface = normalTf
        }
        val dotPaint = shapePaint { color = accentCol }

        visibleMemos.take(maxRows).forEachIndexed { idx, m ->
            canvas.drawCircle(rect.left + 6f * scale, curY + rowH * 0.5f, 4f * scale, dotPaint)
            val line = TextUtils.ellipsize(
                m.previewText(),
                rowTp,
                (rect.width() - 22f * scale).coerceAtLeast(30f),
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(line, rect.left + 18f * scale, curY + rowH * 0.66f, rowTp)
            if (idx < maxRows - 1) {
                val sepP = shapePaint {
                    color = dividerCol
                    strokeWidth = 1.2f * scale
                }
                canvas.drawLine(rect.left, curY + rowH - 2f * scale, rect.right, curY + rowH - 2f * scale, sepP)
            }
            curY += rowH
        }

        return SlotInteractionMeta(
            openType = "memo",
            targetId = visibleMemos.first().id,
            hasNewMemoAction = true
        )
    }

    private fun drawQuoteSlot(
        canvas: Canvas,
        rect: RectF,
        slot: WidgetSlotConfig,
        topBandTitleRect: RectF?,
        data: WidgetDataSnapshot,
        normalTf: Typeface,
        boldTf: Typeface,
        primaryCol: Int,
        secondaryCol: Int,
        accentCol: Int,
        scale: Float
    ): SlotInteractionMeta {
        var curY = rect.top
        if (topBandTitleRect != null) {
            drawBandCenterTitle(canvas, topBandTitleRect, "拾句小纸条 ↻", boldTf, 20.5f * scale)
        } else {
            val hp = crispTextPaint {
                color = accentCol
                textSize = 19f * scale
                typeface = boldTf
            }
            canvas.drawText("✿ 拾句签", rect.left, curY + 20f * scale, hp)

            val refP = crispTextPaint {
                color = accentCol
                textSize = 17.5f * scale
                typeface = boldTf
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("换一句 ↻", rect.right, curY + 20f * scale, refP)
            curY += 29f * scale
        }

        val pool = if (data.prefs.quoteStarredOnly) {
            data.quotes.filter { it.isFavorite }.ifEmpty { data.quotes }
        } else {
            data.quotes
        }

        if (pool.isEmpty()) {
            drawCenteredHint(canvas, rect, "点击进拾句盒收藏第一句好话", secondaryCol, normalTf, 19.5f * scale)
            return SlotInteractionMeta(openType = "quote", hasQuoteNextAction = true)
        }

        val chosen = if (data.prefs.pinnedQuoteId > 0 && slot.quoteSeed == 0) {
            pool.firstOrNull { it.id == data.prefs.pinnedQuoteId } ?: pool.first()
        } else {
            val idx = (data.today.toEpochDay().toInt() + slot.quoteSeed).mod(pool.size)
            pool[idx]
        }

        val attr = chosen.attributionText()
        val attrReserve = if (attr.isNotBlank()) 26f * scale else 4f * scale
        val bodyAvailH = (rect.bottom - curY - attrReserve).coerceAtLeast(36f)
        val lineH = 26.5f * scale
        val maxLines = max(2, (bodyAvailH / lineH).toInt()).coerceAtMost(7)

        val qp = crispTextPaint {
            color = primaryCol
            textSize = 19.8f * scale
            typeface = normalTf
        }
        val qText = "“${chosen.content.trim()}”"
        val qLayout = StaticLayout.Builder
            .obtain(qText, 0, qText.length, qp, rect.width().toInt().coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(5f * scale, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        canvas.save()
        canvas.translate(rect.left, curY + 4f * scale)
        qLayout.draw(canvas)
        canvas.restore()

        if (attr.isNotBlank()) {
            val ap = crispTextPaint {
                color = secondaryCol
                textSize = 15.5f * scale
                typeface = boldTf
                textAlign = Paint.Align.RIGHT
            }
            val cleanAttr = TextUtils.ellipsize(attr, ap, rect.width() - 28f * scale, TextUtils.TruncateAt.END).toString()
            canvas.drawText(cleanAttr, rect.right - 22f * scale, rect.bottom - 4f * scale, ap)
        }

        return SlotInteractionMeta(openType = "quote", hasQuoteNextAction = true)
    }

    private fun drawBandCenterTitle(
        canvas: Canvas,
        bandRect: RectF,
        title: String,
        boldTf: Typeface,
        textSize: Float
    ) {
        val p = crispTextPaint {
            color = Color.WHITE
            this.textSize = textSize
            typeface = boldTf
            textAlign = Paint.Align.CENTER
        }
        val txt = TextUtils.ellipsize(title, p, bandRect.width(), TextUtils.TruncateAt.END).toString()
        val fm = p.fontMetrics
        canvas.drawText(txt, bandRect.centerX(), bandRect.centerY() - (fm.ascent + fm.descent) / 2f, p)
    }

    private fun drawCenteredHint(
        canvas: Canvas,
        rect: RectF,
        hint: String,
        color: Int,
        tf: Typeface,
        textSize: Float
    ) {
        val p = crispTextPaint {
            this.color = color
            this.textSize = textSize
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val txt = TextUtils.ellipsize(hint, p, rect.width(), TextUtils.TruncateAt.END).toString()
        canvas.drawText(txt, rect.centerX(), rect.centerY() + textSize * 0.35f, p)
    }

    private fun drawForgetMeNotFlower(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val petalPaint = shapePaint { color = 0xFF5C88B8.toInt() }
        val ringPaint = shapePaint { color = 0xFFFAF8F4.toInt() }
        val centerPaint = shapePaint { color = 0xFFE09A6B.toInt() }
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

    private fun loadBgPhotoIfPresent(path: String): Bitmap? {
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.exists() || !f.isFile) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    private fun createCenterCropShader(
        bmp: Bitmap,
        dstW: Float,
        dstH: Float,
        dstLeft: Float,
        dstTop: Float
    ): BitmapShader {
        val scale = max(dstW / bmp.width.toFloat(), dstH / bmp.height.toFloat())
        val dx = dstLeft + (dstW - bmp.width * scale) * 0.5f
        val dy = dstTop + (dstH - bmp.height * scale) * 0.5f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        return BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(matrix)
        }
    }
}

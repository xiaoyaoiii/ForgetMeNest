package com.wuwangwo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.CreamSurfaceSubtle
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.ForgetBlueBorder
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.ForgetBlueSoft
import com.wuwangwo.app.ui.theme.InkMuted
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotBorder
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline
import com.wuwangwo.app.ui.theme.WarmShadow
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.DayResolvedInfo
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.cos
import kotlin.math.sin

/**
 * 自绘五瓣「勿忘我」微卡通小蓝花矢量图标
 */
@Composable
fun ForgetMeNotFlower(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    petalColor: Color = ForgetBlue,
    stamenColor: Color = WarmApricot
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        val orbit = r * 0.44f
        val petalRadius = r * 0.38f

        for (i in 0 until 5) {
            val rad = Math.toRadians((-90.0 + i * 72.0))
            val px = cx + (orbit * cos(rad)).toFloat()
            val py = cy + (orbit * sin(rad)).toFloat()
            drawCircle(
                color = petalColor,
                radius = petalRadius,
                center = Offset(px, py)
            )
        }
        drawCircle(
            color = CreamBg,
            radius = r * 0.27f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = stamenColor,
            radius = r * 0.17f,
            center = Offset(cx, cy)
        )
    }
}

/**
 * 自绘微卡通「温暖小窝 + 勿忘我小蓝花 + 手账纸片」插画（用于空状态与品牌点缀）
 */
@Composable
fun CozyNestIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // 柔和底光圆
        drawCircle(
            color = CreamSurfaceSubtle,
            radius = w * 0.44f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        // 窝里露出的手账小纸卡
        val cardLeft = w * 0.30f
        val cardTop = h * 0.22f
        val cardW = w * 0.36f
        val cardH = h * 0.38f
        drawRoundRect(
            color = CardWhite,
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = ForgetBlue,
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = w * 0.022f)
        )
        drawLine(
            color = ForgetBlueBorder,
            start = Offset(cardLeft + cardW * 0.2f, cardTop + cardH * 0.32f),
            end = Offset(cardLeft + cardW * 0.78f, cardTop + cardH * 0.32f),
            strokeWidth = w * 0.024f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ForgetBlueBorder,
            start = Offset(cardLeft + cardW * 0.2f, cardTop + cardH * 0.52f),
            end = Offset(cardLeft + cardW * 0.60f, cardTop + cardH * 0.52f),
            strokeWidth = w * 0.024f,
            cap = StrokeCap.Round
        )

        // 圆润温暖的小窝碗身
        val nestPath = Path().apply {
            moveTo(w * 0.20f, h * 0.53f)
            lineTo(w * 0.80f, h * 0.53f)
            cubicTo(
                w * 0.80f, h * 0.72f,
                w * 0.66f, h * 0.80f,
                w * 0.50f, h * 0.80f
            )
            cubicTo(
                w * 0.34f, h * 0.80f,
                w * 0.20f, h * 0.72f,
                w * 0.20f, h * 0.53f
            )
            close()
        }
        drawPath(path = nestPath, color = WarmApricotSoft)
        drawPath(
            path = nestPath,
            color = WarmApricot,
            style = Stroke(width = w * 0.026f, join = StrokeJoin.Round)
        )

        // 窝上的轻快编织弧线
        val twig1 = Path().apply {
            moveTo(w * 0.28f, h * 0.61f)
            quadraticTo(w * 0.42f, h * 0.67f, w * 0.55f, h * 0.60f)
        }
        val twig2 = Path().apply {
            moveTo(w * 0.46f, h * 0.68f)
            quadraticTo(w * 0.60f, h * 0.74f, w * 0.72f, h * 0.64f)
        }
        drawPath(twig1, color = WarmApricot, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
        drawPath(twig2, color = WarmApricot, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))

        // 窝边绽放的五瓣勿忘我小蓝花
        val fx = w * 0.70f
        val fy = h * 0.44f
        val fr = w * 0.11f
        for (i in 0 until 5) {
            val rad = Math.toRadians(-90.0 + i * 72.0)
            drawCircle(
                color = ForgetBlue,
                radius = fr * 0.40f,
                center = Offset(
                    fx + (fr * 0.46f * cos(rad)).toFloat(),
                    fy + (fr * 0.46f * sin(rad)).toFloat()
                )
            )
        }
        drawCircle(color = CreamBg, radius = fr * 0.28f, center = Offset(fx, fy))
        drawCircle(color = WarmApricot, radius = fr * 0.18f, center = Offset(fx, fy))
    }
}

/**
 * 手账贴纸微卡通卡片：1.5dp 柔和描边 + 2.5dp 干净纸片底影
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardWhite,
    borderColor: Color = WarmOutline,
    shadowColor: Color = WarmShadow,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        onClick != null -> Modifier.clickable(onClick = onClick)
        else -> Modifier
    }

    Box(
        modifier = modifier
            .drawBehind {
                val rPx = cornerRadius.toPx()
                val offsetPx = 2.5.dp.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(0f, offsetPx),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(rPx, rPx)
                )
            }
            .clip(shape)
            .background(containerColor, shape)
            .border(1.5.dp, borderColor, shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * 克制圆润的筛选胶囊
 */
@Composable
fun CartoonPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useApricotAccent: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val bg = when {
        selected && useApricotAccent -> WarmApricotSoft
        selected -> ForgetBlueSoft
        else -> CardWhite
    }
    val border = when {
        selected && useApricotAccent -> WarmApricot
        selected -> ForgetBlue
        else -> WarmOutline
    }
    val fg = when {
        selected && useApricotAccent -> WarmApricotDark
        selected -> ForgetBlueDark
        else -> InkSecondary
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.2.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = fg
            )
        }
    }
}

/**
 * 备忘首页顶部「拾句小纸条」：带胶带装饰、随机换句与一键记一句
 */
@Composable
fun QuoteSlipBanner(
    quote: QuoteEntity?,
    isLocked: Boolean,
    onOpenQuoteBox: () -> Unit,
    onShuffle: () -> Unit,
    onQuickAddQuote: () -> Unit,
    onHideSlip: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            containerColor = CardWhite,
            borderColor = ForgetBlueBorder,
            shadowColor = WarmShadow,
            cornerRadius = 20.dp,
            onClick = onOpenQuoteBox,
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgetMeNotFlower(size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isLocked) "拾句小纸条 · 常驻" else "拾句小纸条",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ForgetBlueDark
                )
                Spacer(Modifier.weight(1f))
                if (!isLocked && quote != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ForgetBlueSoft)
                            .clickable(onClick = onShuffle)
                            .padding(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "换一句",
                            tint = ForgetBlueDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ForgetBlueSoft)
                        .clickable(onClick = onQuickAddQuote)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+ 记一句",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ForgetBlueDark
                    )
                }
                if (onHideSlip != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CreamSurfaceSubtle)
                            .clickable(onClick = onHideSlip)
                            .padding(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "隐藏小纸条",
                            tint = InkSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (quote == null) {
                Text(
                    text = "读到喜欢的优美句子时，点右上角「+ 记一句」把它收进小窝吧。",
                    fontSize = 14.sp,
                    color = InkSecondary,
                    lineHeight = 21.sp
                )
            } else {
                Text(
                    text = "“${quote.content}”",
                    fontSize = 14.5.sp,
                    color = InkPrimary,
                    lineHeight = 22.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                val attr = quote.attributionText()
                if (attr.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = attr,
                        fontSize = 12.sp,
                        color = InkSecondary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 顶部居中微透明手账小胶带装饰
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(54.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(WarmApricotSoft.copy(alpha = 0.95f))
                .border(1.dp, WarmApricotBorder, RoundedCornerShape(4.dp))
        )
    }
}

/**
 * 倒数日 & 纪念日双列微卡通打孔翻页大数字卡（参考图二升级版）
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FlipDayCard(
    event: DayEventEntity,
    resolved: DayResolvedInfo,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val headerBg = if (event.isCountUp) WarmApricot else ForgetBlue
    val borderCol = if (event.isCountUp) WarmApricotBorder else ForgetBlueBorder
    val shape = RoundedCornerShape(20.dp)

    val clickMod = when {
        onClick != null && onLongClick != null -> Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        else -> Modifier.clickable(onClick = onClick)
    }

    Box(
        modifier = modifier
            .drawBehind {
                val rPx = 20.dp.toPx()
                drawRoundRect(
                    color = WarmShadow,
                    topLeft = Offset(0f, 2.5.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(rPx, rPx)
                )
            }
            .clip(shape)
            .background(CardWhite, shape)
            .border(1.5.dp, borderCol, shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 顶部彩带（带两个微卡通手账活页圆孔）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CreamBg.copy(alpha = 0.85f))
                )
                Text(
                    text = resolved.headerLabel,
                    color = CardWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                if (event.isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "已置顶",
                        tint = CardWhite,
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(CreamBg.copy(alpha = 0.85f))
                    )
                }
            }

            // 中部大数字
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!event.isCountUp && resolved.isToday) {
                    Text(
                        text = "今天",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ForgetBlueDark
                    )
                } else {
                    val numStr = resolved.daysCount.toString()
                    val numSize = when {
                        numStr.length >= 5 -> 28.sp
                        numStr.length == 4 -> 33.sp
                        else -> 38.sp
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = numStr,
                            fontSize = numSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "天",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkMuted,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // 虚线撕页分割线
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    drawLine(
                        color = WarmOutline,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }

                // 底部公历/农历日期栏
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CreamBg)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = resolved.footerDateText,
                        fontSize = 11.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun bookIconForKey(key: String): ImageVector = when (key) {
    "WORK" -> Icons.Outlined.WorkOutline
    "HEART" -> Icons.Outlined.FavoriteBorder
    "BOOK" -> Icons.Outlined.Book
    "STAR" -> Icons.Outlined.StarOutline
    "FLOWER" -> Icons.Outlined.AutoAwesome
    "HOME" -> Icons.Outlined.Home
    else -> Icons.Outlined.WbSunny
}

/**
 * 倒数本微卡通小手账封面卡（参考图一顶部横滑本子，克制配色升级版）
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DayBookCoverCard(
    title: String,
    count: Int,
    iconKey: String,
    accentKey: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isApricot = accentKey == "APRICOT"
    val fill = when {
        selected && isApricot -> WarmApricot
        selected -> ForgetBlue
        isApricot -> WarmApricotSoft
        else -> ForgetBlueSoft
    }
    val border = when {
        selected && isApricot -> WarmApricotDark
        selected -> ForgetBlueDark
        isApricot -> WarmApricotBorder
        else -> ForgetBlueBorder
    }
    val contentCol = if (selected) CardWhite else if (isApricot) WarmApricotDark else ForgetBlueDark
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .width(86.dp)
            .height(104.dp)
            .drawBehind {
                drawRoundRect(
                    color = WarmShadow,
                    topLeft = Offset(0f, 2.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
            }
            .clip(shape)
            .background(fill, shape)
            .border(1.5.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        // 左侧手账装订书脊线
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(7.dp)
                .background(border.copy(alpha = 0.35f))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 9.dp, top = 10.dp, bottom = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = bookIconForKey(iconKey),
                contentDescription = null,
                tint = contentCol,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count 项",
                    fontSize = 11.sp,
                    color = contentCol.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * 新建倒数本虚线封面卡
 */
@Composable
fun AddDayBookCoverCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .width(82.dp)
            .height(104.dp)
            .clip(shape)
            .background(CardWhite, shape)
            .border(1.5.dp, WarmOutline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ForgetBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "添加倒数本",
                    tint = ForgetBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "新时光本",
                fontSize = 11.sp,
                color = InkSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * 公历 / 农历双模联动日期选择弹窗（支持闰月与动态月长）
 */
@Composable
fun LunarSolarDatePickerDialog(
    initialSolarDate: LocalDate,
    initialIsLunar: Boolean,
    allowCalendarSwitch: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (solarDate: LocalDate, isLunar: Boolean, lunarYear: Int, lunarMonth: Int, lunarDay: Int, isLeapMonth: Boolean) -> Unit
) {
    val initLunar = remember(initialSolarDate) { ChineseLunarCalendar.solarToLunar(initialSolarDate) }

    var isLunar by remember { mutableStateOf(initialIsLunar) }

    // 公历状态
    var sYear by remember { mutableIntStateOf(initialSolarDate.year.coerceIn(1930, 2099)) }
    var sMonth by remember { mutableIntStateOf(initialSolarDate.monthValue) }
    var sDay by remember { mutableIntStateOf(initialSolarDate.dayOfMonth) }

    // 农历状态
    var lYear by remember { mutableIntStateOf(initLunar.lunarYear.coerceIn(1930, 2099)) }
    var lMonth by remember { mutableIntStateOf(initLunar.lunarMonth) }
    var lLeap by remember { mutableStateOf(initLunar.isLeapMonth) }
    var lDay by remember { mutableIntStateOf(initLunar.lunarDay) }

    // 修正有效天数
    val maxSolarDay = remember(sYear, sMonth) { YearMonth.of(sYear, sMonth).lengthOfMonth() }
    if (sDay > maxSolarDay) sDay = maxSolarDay

    val leapMonthOfYear = remember(lYear) { ChineseLunarCalendar.getLeapMonthOfYear(lYear) }
    if (lLeap && leapMonthOfYear != lMonth) {
        lLeap = false
    }
    val maxLunarDay = remember(lYear, lMonth, lLeap) {
        ChineseLunarCalendar.getLunarMonthDays(lYear, lMonth, lLeap)
    }
    if (lDay > maxLunarDay) lDay = maxLunarDay

    val currentSolar = remember(isLunar, sYear, sMonth, sDay, lYear, lMonth, lDay, lLeap) {
        if (isLunar) {
            ChineseLunarCalendar.lunarToSolar(lYear, lMonth, lDay, lLeap)
        } else {
            LocalDate.of(sYear, sMonth, sDay.coerceAtMost(YearMonth.of(sYear, sMonth).lengthOfMonth()))
        }
    }
    val currentLunar = remember(currentSolar) {
        ChineseLunarCalendar.solarToLunar(currentSolar)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择日期",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (allowCalendarSwitch) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CreamSurfaceSubtle)
                                .padding(3.dp)
                        ) {
                            listOf(false to "公历", true to "农历").forEach { (lunarTab, label) ->
                                val active = isLunar == lunarTab
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) ForgetBlue else Color.Transparent)
                                        .clickable {
                                            if (isLunar != lunarTab) {
                                                if (lunarTab) {
                                                    val converted = ChineseLunarCalendar.solarToLunar(currentSolar)
                                                    lYear = converted.lunarYear.coerceIn(1930, 2099)
                                                    lMonth = converted.lunarMonth
                                                    lDay = converted.lunarDay
                                                    lLeap = converted.isLeapMonth
                                                } else {
                                                    sYear = currentSolar.year.coerceIn(1930, 2099)
                                                    sMonth = currentSolar.monthValue
                                                    sDay = currentSolar.dayOfMonth
                                                }
                                                isLunar = lunarTab
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) CardWhite else InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ForgetBlueSoft)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Column {
                        Text(
                            text = "公历：${ChineseLunarCalendar.formatSolarWithWeekday(currentSolar)}",
                            fontSize = 12.sp,
                            color = ForgetBlueDark,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "农历：${currentLunar.formatFull()}",
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                    }
                }
            }
        },
        text = {
            if (!isLunar) {
                val years = remember { (1930..2099).toList() }
                val months = remember { (1..12).toList() }
                val days = remember(maxSolarDay) { (1..maxSolarDay).toList() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PickerColumn(
                        items = years,
                        selectedItem = sYear,
                        labelOf = { "${it}年" },
                        onSelect = { sYear = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    PickerColumn(
                        items = months,
                        selectedItem = sMonth,
                        labelOf = { "${it}月" },
                        onSelect = { sMonth = it },
                        modifier = Modifier.weight(0.9f)
                    )
                    PickerColumn(
                        items = days,
                        selectedItem = sDay,
                        labelOf = { "${it}日" },
                        onSelect = { sDay = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            } else {
                val years = remember { (1930..2099).toList() }
                val monthOptions = remember(lYear, leapMonthOfYear) {
                    buildList {
                        for (m in 1..12) {
                            add(m to false)
                            if (leapMonthOfYear == m) {
                                add(m to true)
                            }
                        }
                    }
                }
                val days = remember(maxLunarDay) { (1..maxLunarDay).toList() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PickerColumn(
                        items = years,
                        selectedItem = lYear,
                        labelOf = { "${ChineseLunarCalendar.ganzhiOfYear(it)}($it)" },
                        onSelect = { lYear = it },
                        modifier = Modifier.weight(1.35f)
                    )
                    PickerColumn(
                        items = monthOptions,
                        selectedItem = (lMonth to lLeap),
                        labelOf = { (m, leap) -> ChineseLunarCalendar.lunarMonthText(m, leap) },
                        onSelect = { (m, leap) ->
                            lMonth = m
                            lLeap = leap
                        },
                        modifier = Modifier.weight(1.0f)
                    )
                    PickerColumn(
                        items = days,
                        selectedItem = lDay,
                        labelOf = { ChineseLunarCalendar.lunarDayText(it) },
                        onSelect = { lDay = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val outLunar = if (isLunar) {
                        com.wuwangwo.app.util.LunarDate(lYear, lMonth, lDay, lLeap)
                    } else {
                        currentLunar
                    }
                    onConfirm(
                        currentSolar,
                        isLunar,
                        outLunar.lunarYear,
                        outLunar.lunarMonth,
                        outLunar.lunarDay,
                        outLunar.isLeapMonth
                    )
                }
            ) {
                Text("确定", color = ForgetBlueDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun <T> PickerColumn(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = remember(items, selectedItem) {
        items.indexOf(selectedItem).coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0))

    LaunchedEffect(selectedIndex) {
        val target = (selectedIndex - 2).coerceAtLeast(0)
        if (kotlin.math.abs(listState.firstVisibleItemIndex - target) > 4) {
            listState.scrollToItem(target)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .border(1.dp, WarmOutline, RoundedCornerShape(14.dp)),
        contentPadding = PaddingValues(vertical = 6.dp)
    ) {
        items(items) { item ->
            val active = item == selectedItem
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) ForgetBlueSoft else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) ForgetBlueDark else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

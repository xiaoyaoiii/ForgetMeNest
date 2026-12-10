package com.wuwangwo.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmOutline
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 桌面式置顶区微晃动原地拖拽换位网格（支持 1 列列表与 2 列卡片墙）：
 * 1. 普通态不抢子组件单击（清单打勾与打开详情均原样工作），长按立即震动进入微晃动编辑态且手指不抬起直接连贯拖走；
 * 2. 编辑态拦截主内容区误触，按住任意置顶卡即可 120Hz 丝滑跨列/跨行拖拽换位，其余卡片弹簧让位；
 * 3. 编辑态左上角提供「📌 取消置顶」角标，右上角提供「⋯ 更多操作」角标。
 */
@Composable
fun <T> PinnedLauncherDragGrid(
    items: List<T>,
    keySelector: (T) -> Long,
    columns: Int,
    cellHeight: Dp,
    isEditMode: Boolean,
    useApricotAccent: Boolean = false,
    onEditModeChange: (Boolean) -> Unit,
    onTogglePinClick: (T) -> Unit,
    onMoreClick: (T) -> Unit,
    onOrderCommitted: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 12.dp,
    verticalGap: Dp = 12.dp,
    cornerRadius: Dp = 20.dp,
    cellContent: @Composable BoxScope.(item: T, isEditing: Boolean, isDragging: Boolean) -> Unit
) {
    val safeColumns = columns.coerceAtLeast(1)
    val view = LocalView.current
    val density = LocalDensity.current
    val accentColor = if (useApricotAccent) WarmApricot else ForgetBlue

    val cellHeightPx = with(density) { cellHeight.toPx() }
    val hGapPx = with(density) { horizontalGap.toPx() }
    val vGapPx = with(density) { verticalGap.toPx() }
    val badgeHitRadiusPx = with(density) { 22.dp.toPx() }
    val badgeInsetPx = with(density) { 14.dp.toPx() }
    val dragSlopPx = with(density) { 5.dp.toPx() }

    val workingList = remember { mutableStateListOf<T>().apply { addAll(items) } }
    var draggingKey by remember { mutableStateOf<Long?>(null) }
    var draggedTopLeft by remember { mutableStateOf(Offset.Zero) }
    var containerWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items) {
        if (draggingKey == null) {
            workingList.clear()
            workingList.addAll(items)
        }
    }

    BackHandler(enabled = isEditMode) {
        onEditModeChange(false)
    }

    val currentEditMode by rememberUpdatedState(isEditMode)
    val currentOnEditModeChange by rememberUpdatedState(onEditModeChange)
    val currentOnTogglePin by rememberUpdatedState(onTogglePinClick)
    val currentOnMore by rememberUpdatedState(onMoreClick)
    val currentOnOrderCommitted by rememberUpdatedState(onOrderCommitted)
    val currentKeySelector by rememberUpdatedState(keySelector)

    fun hapticTick(longPress: Boolean = false) {
        view.performHapticFeedback(
            if (longPress) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    val cellWidthPx = if (containerWidthPx > 0f) {
        ((containerWidthPx - hGapPx * (safeColumns - 1)) / safeColumns.toFloat()).coerceAtLeast(1f)
    } else {
        1f
    }
    val cellWidthDp = with(density) { cellWidthPx.toDp() }

    val rowCount = if (workingList.isEmpty()) 0 else (workingList.size + safeColumns - 1) / safeColumns
    val totalHeightDp = if (rowCount == 0) {
        0.dp
    } else {
        cellHeight * rowCount + verticalGap * (rowCount - 1)
    }

    fun slotTopLeftPx(slotIndex: Int): Offset {
        val c = slotIndex % safeColumns
        val r = slotIndex / safeColumns
        return Offset(
            x = c * (cellWidthPx + hGapPx),
            y = r * (cellHeightPx + vGapPx)
        )
    }

    fun hitTestPinBadgeIndex(pos: Offset): Int {
        if (workingList.isEmpty() || containerWidthPx <= 0f) return -1
        for (idx in workingList.indices) {
            val tl = slotTopLeftPx(idx)
            val center = Offset(tl.x + badgeInsetPx, tl.y + badgeInsetPx)
            if (hypot(pos.x - center.x, pos.y - center.y) <= badgeHitRadiusPx) return idx
        }
        return -1
    }

    fun hitTestMoreBadgeIndex(pos: Offset): Int {
        if (workingList.isEmpty() || containerWidthPx <= 0f) return -1
        for (idx in workingList.indices) {
            val tl = slotTopLeftPx(idx)
            val center = Offset(tl.x + cellWidthPx - badgeInsetPx, tl.y + badgeInsetPx)
            if (hypot(pos.x - center.x, pos.y - center.y) <= badgeHitRadiusPx) return idx
        }
        return -1
    }

    fun hitTestSlotIndex(pos: Offset): Int {
        if (workingList.isEmpty() || containerWidthPx <= 0f) return -1
        for (idx in workingList.indices) {
            val tl = slotTopLeftPx(idx)
            if (pos.x >= tl.x && pos.x <= tl.x + cellWidthPx &&
                pos.y >= tl.y && pos.y <= tl.y + cellHeightPx
            ) {
                return idx
            }
        }
        return -1
    }

    fun updateSlotSwapByCenter(activeKey: Long, currentTopLeft: Offset) {
        val curIdx = workingList.indexOfFirst { currentKeySelector(it) == activeKey }
        if (curIdx < 0) return
        val center = Offset(
            x = currentTopLeft.x + cellWidthPx * 0.5f,
            y = currentTopLeft.y + cellHeightPx * 0.5f
        )
        val strideX = cellWidthPx + hGapPx
        val strideY = cellHeightPx + vGapPx
        val targetCol = (center.x / strideX).toInt().coerceIn(0, safeColumns - 1)
        val maxRow = ((workingList.size - 1) / safeColumns).coerceAtLeast(0)
        val targetRow = (center.y / strideY).toInt().coerceIn(0, maxRow)
        val targetIdx = (targetRow * safeColumns + targetCol).coerceIn(0, workingList.lastIndex)

        if (targetIdx != curIdx) {
            val targetOrigin = slotTopLeftPx(targetIdx)
            val targetCenter = Offset(
                x = targetOrigin.x + cellWidthPx * 0.5f,
                y = targetOrigin.y + cellHeightPx * 0.5f
            )
            val withinCoreX = abs(center.x - targetCenter.x) <= cellWidthPx * 0.42f
            val withinCoreY = abs(center.y - targetCenter.y) <= cellHeightPx * 0.42f
            if (withinCoreX && withinCoreY) {
                val moved = workingList.removeAt(curIdx)
                workingList.add(targetIdx, moved)
                hapticTick(longPress = false)
            }
        }
    }

    val jiggleDegrees = if (safeColumns == 1) 0.5f else 0.95f
    val infiniteTransition = rememberInfiniteTransition(label = "pinned_jiggle")
    val jigglePhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pinned_jiggle_phase"
    )

    if (workingList.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .onSizeChanged { sz ->
                if (sz.width > 0) containerWidthPx = sz.width.toFloat()
            }
            .pointerInput(safeColumns, cellHeightPx) {
                awaitEachGesture {
                    val pass = if (currentEditMode) PointerEventPass.Initial else PointerEventPass.Main
                    val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                    val startPos = down.position

                    if (currentEditMode) {
                        // 1. 左上角 📌 置顶切换角标
                        val pinIdx = hitTestPinBadgeIndex(startPos)
                        if (pinIdx >= 0) {
                            val item = workingList[pinIdx]
                            down.consume()
                            var cleanTap = true
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                                if ((ch.position - startPos).getDistance() > dragSlopPx * 3f) cleanTap = false
                                ch.consume()
                            }
                            if (cleanTap) {
                                hapticTick(longPress = false)
                                currentOnTogglePin(item)
                            }
                            return@awaitEachGesture
                        }

                        // 2. 右上角 ⋯ 更多菜单角标
                        val moreIdx = hitTestMoreBadgeIndex(startPos)
                        if (moreIdx >= 0) {
                            val item = workingList[moreIdx]
                            down.consume()
                            var cleanTap = true
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                                if ((ch.position - startPos).getDistance() > dragSlopPx * 3f) cleanTap = false
                                ch.consume()
                            }
                            if (cleanTap) {
                                hapticTick(longPress = false)
                                currentOnMore(item)
                            }
                            return@awaitEachGesture
                        }

                        // 3. 按住卡片本体直接丝滑拖拽换位
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitKey = currentKeySelector(hitItem)
                        down.consume()

                        var startedDragging = false
                        var accumDelta = Offset.Zero
                        val initialOrigin = slotTopLeftPx(hitIdx)

                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                ch.consume()
                                break
                            }
                            val step = ch.positionChange()
                            ch.consume()
                            accumDelta += step
                            if (!startedDragging && accumDelta.getDistance() > dragSlopPx) {
                                startedDragging = true
                                draggingKey = hitKey
                                draggedTopLeft = initialOrigin + accumDelta
                                hapticTick(longPress = false)
                            } else if (startedDragging) {
                                draggedTopLeft += step
                                updateSlotSwapByCenter(hitKey, draggedTopLeft)
                            }
                        }

                        if (startedDragging) {
                            draggingKey = null
                            currentOnOrderCommitted(workingList.map(currentKeySelector))
                        }
                    } else {
                        // 普通态：不消费 down，保留子组件单击与清单勾选；仅在达成 400ms 长按时立即切入微晃动并连贯开拖
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitKey = currentKeySelector(hitItem)
                        val longPress = awaitLongPressOrCancellation(down.id)
                        if (longPress != null) {
                            longPress.consume()
                            hapticTick(longPress = true)
                            currentOnEditModeChange(true)

                            val curSlot = workingList.indexOfFirst { currentKeySelector(it) == hitKey }
                            if (curSlot >= 0) {
                                draggingKey = hitKey
                                draggedTopLeft = slotTopLeftPx(curSlot) + (longPress.position - startPos)

                                drag(longPress.id) { ch ->
                                    val step = ch.positionChange()
                                    ch.consume()
                                    draggedTopLeft += step
                                    updateSlotSwapByCenter(hitKey, draggedTopLeft)
                                }

                                draggingKey = null
                                currentOnOrderCommitted(workingList.map(currentKeySelector))
                            }
                        }
                    }
                }
            }
    ) {
        if (containerWidthPx > 0f) {
            workingList.forEachIndexed { slotIndex, item ->
                val itemKey = keySelector(item)
                key(itemKey) {
                    val isThisDragging = draggingKey == itemKey
                    val targetSlotPx = slotTopLeftPx(slotIndex)
                    val animatedSlotPx by animateOffsetAsState(
                        targetValue = targetSlotPx,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "pinned_slot_spring"
                    )

                    val displayOffsetPx = if (isThisDragging) draggedTopLeft else animatedSlotPx
                    val paritySign = if ((itemKey and 1L) == 0L) 1f else -1f
                    val rotationAngle = if (isEditMode && !isThisDragging) {
                        jigglePhase * jiggleDegrees * paritySign
                    } else {
                        0f
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = displayOffsetPx.x.roundToInt(),
                                    y = displayOffsetPx.y.roundToInt()
                                )
                            }
                            .width(cellWidthDp)
                            .height(cellHeight)
                            .zIndex(if (isThisDragging) 30f else 0f)
                            .graphicsLayer {
                                rotationZ = rotationAngle
                                scaleX = if (isThisDragging) 1.05f else 1f
                                scaleY = if (isThisDragging) 1.05f else 1f
                            }
                            .then(
                                if (isThisDragging) {
                                    Modifier.shadow(10.dp, RoundedCornerShape(cornerRadius))
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        cellContent(item, isEditMode, isThisDragging)

                        if (isEditMode) {
                            EditCornerBadges(
                                isPinned = true,
                                accentColor = accentColor,
                                onPinClick = null, // 由父容器 Initial 通道精确命中消费
                                onMoreClick = null
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 未置顶卡片在桌面微晃动编辑态下的包装容器：同步轻微晃动，并展示左上角「📌 置顶」与右上角「⋯ 更多」角标
 */
@Composable
fun UnpinnedJiggleWrapper(
    itemKey: Long,
    isEditMode: Boolean,
    useApricotAccent: Boolean = false,
    onPinClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accentColor = if (useApricotAccent) WarmApricot else ForgetBlue
    val infiniteTransition = rememberInfiniteTransition(label = "unpinned_jiggle")
    val jigglePhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 155, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "unpinned_jiggle_phase"
    )
    val paritySign = if ((itemKey and 1L) == 0L) 1f else -1f
    val angle = if (isEditMode) jigglePhase * 0.65f * paritySign else 0f

    Box(
        modifier = modifier.graphicsLayer { rotationZ = angle }
    ) {
        content()
        if (isEditMode) {
            // 遮罩主卡片点击防止编辑态误打开编辑页
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
            EditCornerBadges(
                isPinned = false,
                accentColor = accentColor,
                onPinClick = onPinClick,
                onMoreClick = onMoreClick
            )
        }
    }
}

@Composable
private fun BoxScope.EditCornerBadges(
    isPinned: Boolean,
    accentColor: Color,
    onPinClick: (() -> Unit)?,
    onMoreClick: (() -> Unit)?
) {
    // 左上角：📌 置顶 / 取消置顶
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(top = 4.dp, start = 4.dp)
            .size(24.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(if (isPinned) accentColor else CardWhite)
            .border(1.dp, if (isPinned) accentColor else WarmOutline, CircleShape)
            .then(if (onPinClick != null) Modifier.clickable(onClick = onPinClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (isPinned) "取消置顶" else "置顶",
            tint = if (isPinned) CardWhite else InkSecondary,
            modifier = Modifier.size(13.dp)
        )
    }

    // 右上角：⋯ 更多操作（隐藏/归档/删除）
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 4.dp, end = 4.dp)
            .size(24.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(CardWhite)
            .border(1.dp, WarmOutline, CircleShape)
            .then(if (onMoreClick != null) Modifier.clickable(onClick = onMoreClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.MoreHoriz,
            contentDescription = "更多操作",
            tint = InkPrimary,
            modifier = Modifier.size(15.dp)
        )
    }
}

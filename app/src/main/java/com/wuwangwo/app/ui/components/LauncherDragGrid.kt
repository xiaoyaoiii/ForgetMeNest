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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * 不断列一体化混排桌面微晃动拖拽网格：
 * 1. 置顶项与常规项合并在同一连续双列/单列流中无缝紧跟排布（奇数个置顶绝不独自成列留出半边空白）；
 * 2. 拖拽时置顶项在置顶槽位区间 [0, pinnedCount) 内自由换位，常规项（若开启 allowDragUnpinned）在 [pinnedCount, lastIndex] 内自由换位；
 * 3. 普通态不消费单击事件，长按任意卡片立即震动切入微晃动编辑态并可连贯起拖。
 */
@Composable
fun <T> UnifiedLauncherDragGrid(
    items: List<T>,
    keySelector: (T) -> Long,
    isPinnedSelector: (T) -> Boolean,
    columns: Int,
    cellHeight: Dp,
    isEditMode: Boolean,
    allowDragUnpinned: Boolean,
    useApricotAccent: Boolean = false,
    onEditModeChange: (Boolean) -> Unit,
    onTogglePinClick: (T) -> Unit,
    onMoreClick: (T) -> Unit,
    onPinnedOrderCommitted: (List<Long>) -> Unit,
    onUnpinnedOrderCommitted: ((List<Long>) -> Unit)? = null,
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
    val currentAllowDragUnpinned by rememberUpdatedState(allowDragUnpinned)
    val currentOnEditModeChange by rememberUpdatedState(onEditModeChange)
    val currentOnTogglePin by rememberUpdatedState(onTogglePinClick)
    val currentOnMore by rememberUpdatedState(onMoreClick)
    val currentOnPinnedCommitted by rememberUpdatedState(onPinnedOrderCommitted)
    val currentOnUnpinnedCommitted by rememberUpdatedState(onUnpinnedOrderCommitted)
    val currentKeySelector by rememberUpdatedState(keySelector)
    val currentIsPinnedSelector by rememberUpdatedState(isPinnedSelector)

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
        val pinWidePx = with(density) { 56.dp.toPx() }
        val pinTallPx = with(density) { 32.dp.toPx() }
        for (idx in workingList.indices) {
            val tl = slotTopLeftPx(idx)
            val isPinnedItem = currentIsPinnedSelector(workingList[idx])
            if (isPinnedItem) {
                if (pos.x >= tl.x && pos.x <= tl.x + pinWidePx &&
                    pos.y >= tl.y && pos.y <= tl.y + pinTallPx
                ) {
                    return idx
                }
            } else {
                val center = Offset(tl.x + badgeInsetPx, tl.y + badgeInsetPx)
                if (hypot(pos.x - center.x, pos.y - center.y) <= badgeHitRadiusPx) return idx
            }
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

    fun updateSlotSwapByCenter(activeKey: Long, currentTopLeft: Offset, draggingPinned: Boolean) {
        val curIdx = workingList.indexOfFirst { currentKeySelector(it) == activeKey }
        if (curIdx < 0) return

        val pinnedCount = workingList.count { currentIsPinnedSelector(it) }
        val minSlot = if (draggingPinned) 0 else pinnedCount
        val maxSlot = if (draggingPinned) (pinnedCount - 1) else workingList.lastIndex
        if (minSlot >= maxSlot) return

        val center = Offset(
            x = currentTopLeft.x + cellWidthPx * 0.5f,
            y = currentTopLeft.y + cellHeightPx * 0.5f
        )
        val strideX = cellWidthPx + hGapPx
        val strideY = cellHeightPx + vGapPx
        val targetCol = (center.x / strideX).toInt().coerceIn(0, safeColumns - 1)
        val maxRow = ((workingList.size - 1) / safeColumns).coerceAtLeast(0)
        val targetRow = (center.y / strideY).toInt().coerceIn(0, maxRow)
        val targetIdx = (targetRow * safeColumns + targetCol).coerceIn(minSlot, maxSlot)

        if (targetIdx != curIdx) {
            val targetOrigin = slotTopLeftPx(targetIdx)
            val targetCenter = Offset(
                x = targetOrigin.x + cellWidthPx * 0.5f,
                y = targetOrigin.y + cellHeightPx * 0.5f
            )
            val withinCoreX = abs(center.x - targetCenter.x) <= cellWidthPx * 0.44f
            val withinCoreY = abs(center.y - targetCenter.y) <= cellHeightPx * 0.44f
            if (withinCoreX && withinCoreY) {
                val moved = workingList.removeAt(curIdx)
                workingList.add(targetIdx, moved)
                hapticTick(longPress = false)
            }
        }
    }

    fun commitGroupOrder(wasDraggingPinned: Boolean) {
        if (wasDraggingPinned) {
            val pinnedIds = workingList.filter { currentIsPinnedSelector(it) }.map(currentKeySelector)
            currentOnPinnedCommitted(pinnedIds)
        } else {
            val unpinnedIds = workingList.filterNot { currentIsPinnedSelector(it) }.map(currentKeySelector)
            currentOnUnpinnedCommitted?.invoke(unpinnedIds)
        }
    }

    val jiggleDegrees = if (safeColumns == 1) 0.5f else 0.9f
    val infiniteTransition = rememberInfiniteTransition(label = "unified_jiggle")
    val jigglePhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "unified_jiggle_phase"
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
                        // 1. 左上角 📌 置顶/取消置顶角标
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

                        // 2. 右上角 ⋯ 更多操作角标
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

                        // 3. 按住卡片本体拖拽换位
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitPinned = currentIsPinnedSelector(hitItem)
                        val canDragThis = hitPinned || currentAllowDragUnpinned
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
                            if (canDragThis) {
                                accumDelta += step
                                if (!startedDragging && accumDelta.getDistance() > dragSlopPx) {
                                    startedDragging = true
                                    draggingKey = hitKey
                                    draggedTopLeft = initialOrigin + accumDelta
                                    hapticTick(longPress = false)
                                } else if (startedDragging) {
                                    draggedTopLeft += step
                                    updateSlotSwapByCenter(hitKey, draggedTopLeft, hitPinned)
                                }
                            }
                        }

                        if (startedDragging) {
                            draggingKey = null
                            commitGroupOrder(hitPinned)
                        }
                    } else {
                        // 普通浏览态：保留单击与清单打勾，长按任意卡片进入微晃动并连贯起拖
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitPinned = currentIsPinnedSelector(hitItem)
                        val canDragThis = hitPinned || currentAllowDragUnpinned
                        val hitKey = currentKeySelector(hitItem)

                        val longPress = awaitLongPressOrCancellation(down.id)
                        if (longPress != null) {
                            longPress.consume()
                            hapticTick(longPress = true)
                            currentOnEditModeChange(true)

                            if (canDragThis) {
                                val curSlot = workingList.indexOfFirst { currentKeySelector(it) == hitKey }
                                if (curSlot >= 0) {
                                    draggingKey = hitKey
                                    draggedTopLeft = slotTopLeftPx(curSlot) + (longPress.position - startPos)

                                    drag(longPress.id) { ch ->
                                        val step = ch.positionChange()
                                        ch.consume()
                                        draggedTopLeft += step
                                        updateSlotSwapByCenter(hitKey, draggedTopLeft, hitPinned)
                                    }

                                    draggingKey = null
                                    commitGroupOrder(hitPinned)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        if (containerWidthPx > 0f) {
            val activeDraggingPinned: Boolean? = draggingKey?.let { dKey ->
                workingList.firstOrNull { keySelector(it) == dKey }?.let(isPinnedSelector)
            }

            workingList.forEachIndexed { slotIndex, item ->
                val itemKey = keySelector(item)
                val itemPinned = isPinnedSelector(item)
                val isOtherZoneLocked = activeDraggingPinned != null && activeDraggingPinned != itemPinned

                key(itemKey) {
                    val isThisDragging = draggingKey == itemKey
                    val targetSlotPx = slotTopLeftPx(slotIndex)
                    val animatedSlotPx by animateOffsetAsState(
                        targetValue = targetSlotPx,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "unified_slot_spring"
                    )

                    val displayOffsetPx = if (isThisDragging) draggedTopLeft else animatedSlotPx
                    val paritySign = if ((itemKey and 1L) == 0L) 1f else -1f
                    val rotationAngle = if (isEditMode && !isThisDragging && !isOtherZoneLocked) {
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
                                alpha = if (isOtherZoneLocked) 0.45f else 1f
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
                                isPinned = itemPinned,
                                accentColor = accentColor,
                                onPinClick = null,
                                onMoreClick = null
                            )
                        }
                    }
                }
            }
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
    // 左上角：置顶卡显示醒目「📌 置顶」胶囊标，非置顶卡显示白色镂空「📌」圆标，清晰分区一眼隔离
    if (isPinned) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 4.dp, start = 4.dp)
                .height(24.dp)
                .shadow(2.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(accentColor)
                .then(if (onPinClick != null) Modifier.clickable(onClick = onPinClick) else Modifier)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = "取消置顶",
                tint = CardWhite,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = "置顶",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = CardWhite
            )
        }
    } else {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 4.dp, start = 4.dp)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(CardWhite)
                .border(1.dp, WarmOutline, CircleShape)
                .then(if (onPinClick != null) Modifier.clickable(onClick = onPinClick) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = "置顶",
                tint = InkSecondary,
                modifier = Modifier.size(13.dp)
            )
        }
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

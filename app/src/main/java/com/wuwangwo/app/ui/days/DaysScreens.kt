package com.wuwangwo.app.ui.days

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.ui.components.AddDayBookCoverCard
import com.wuwangwo.app.ui.components.CartoonPillChip
import com.wuwangwo.app.ui.components.CozyNestIllustration
import com.wuwangwo.app.ui.components.DayBookCoverCard
import com.wuwangwo.app.ui.components.FlipDayCard
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.LunarSolarDatePickerDialog
import com.wuwangwo.app.ui.components.PinnedLauncherDragGrid
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.components.UnpinnedJiggleWrapper
import com.wuwangwo.app.ui.components.bookIconForKey
import com.wuwangwo.app.ui.memo.TimeStepBox
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.CreamSurfaceSubtle
import com.wuwangwo.app.ui.theme.DangerRed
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
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.DayResolvedInfo
import com.wuwangwo.app.util.RepeatCycle
import java.time.LocalDate

@Composable
fun DaysTabScreen(
    books: List<DayBookEntity>,
    events: List<DayEventEntity>,
    selectedBookId: Long,
    onClearBookFilter: () -> Unit,
    isGridMode: Boolean,
    onToggleGridMode: () -> Unit,
    onOpenDayDetail: (DayEventEntity) -> Unit,
    onOpenDayEditor: (DayEventEntity?, Long?) -> Unit,
    onTogglePin: (DayEventEntity) -> Unit,
    onReorderPinned: (List<Long>) -> Unit,
    onToggleHidden: (DayEventEntity) -> Unit,
    onToggleArchive: (DayEventEntity) -> Unit,
    onDeleteEvent: (DayEventEntity) -> Unit
) {
    val view = LocalView.current
    val today = remember { LocalDate.now() }
    var actionEvent by remember { mutableStateOf<DayEventEntity?>(null) }
    var isJiggleEditMode by remember { mutableStateOf(false) }

    BackHandler(enabled = isJiggleEditMode) {
        isJiggleEditMode = false
    }

    val activeEvents = remember(events) { events.filter { !it.isArchived && !it.isHidden } }
    val hiddenEvents = remember(events) { events.filter { it.isHidden && !it.isArchived } }
    val archivedEvents = remember(events) { events.filter { it.isArchived } }

    val rawFiltered = remember(events, selectedBookId) {
        when (selectedBookId) {
            -2L -> hiddenEvents
            -3L -> archivedEvents
            -1L -> activeEvents
            else -> activeEvents.filter { it.bookId == selectedBookId }
        }
    }

    // 置顶区严格按自定义 pinOrder 排序；未置顶区保持智能剩余天数排序
    val pinnedWithResolved = remember(rawFiltered, today) {
        rawFiltered
            .filter { it.isPinned }
            .sortedWith(compareBy<DayEventEntity> { it.pinOrder }.thenByDescending { it.id })
            .map { it to it.resolve(today) }
    }
    val unpinnedWithResolved = remember(rawFiltered, today) {
        rawFiltered
            .filter { !it.isPinned }
            .map { it to it.resolve(today) }
            .sortedWith(
                compareBy<Pair<DayEventEntity, DayResolvedInfo>> { pair ->
                    if (!pair.first.isCountUp && !pair.second.isPastCountdown) 0 else if (pair.first.isCountUp) 1 else 2
                }.thenBy { it.second.daysCount }
            )
    }

    val totalFilteredCount = pinnedWithResolved.size + unpinnedWithResolved.size
    val bookMap = remember(books) { books.associateBy { it.id } }
    val activeFilterName = remember(selectedBookId, bookMap) {
        when (selectedBookId) {
            -1L -> null
            -2L -> "隐藏区"
            -3L -> "已归档"
            else -> bookMap[selectedBookId]?.name
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
    ) {
        // 顶部纯净标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ForgetMeNotFlower(size = 23.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "勿忘窝",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 21.sp
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(WarmApricotSoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isJiggleEditMode) "拖动调序中" else "时光",
                    fontSize = 11.sp,
                    color = WarmApricotDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.weight(1f))
            if (isJiggleEditMode) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WarmApricot)
                        .clickable { isJiggleEditMode = false }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("完成", fontSize = 13.sp, color = CardWhite, fontWeight = FontWeight.Bold)
                }
            } else {
                IconButton(onClick = onToggleGridMode) {
                    Icon(
                        imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                        contentDescription = "切换卡片/列表",
                        tint = InkPrimary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeFilterName != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WarmApricotSoft)
                            .border(1.dp, WarmApricotBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "当前筛选：$activeFilterName（$totalFilteredCount 项）",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmApricotDark
                        )
                        Text(
                            text = "显示全部 ×",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForgetBlueDark,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClearBookFilter)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (totalFilteredCount == 0) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CozyNestIllustration(size = 92.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("还没有记录重要时光", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "点右下角「+ 记时光」添加纪念日、农历生日或倒数日，也可在「我的」打开中国节日库一键导入。",
                            fontSize = 12.5.sp,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // 1. 置顶区（支持主页长按直接进入微晃动并原地自由拖拽换位）
                if (pinnedWithResolved.isNotEmpty()) {
                    if (isJiggleEditMode) {
                        item(key = "pinned_hint") {
                            Text(
                                text = "📌 已置顶（按住卡片直接拖动调序，点左上角取消置顶）",
                                fontSize = 11.5.sp,
                                color = WarmApricotDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    item(key = "pinned_drag_grid") {
                        PinnedLauncherDragGrid(
                            items = pinnedWithResolved,
                            keySelector = { it.first.id },
                            columns = if (isGridMode) 2 else 1,
                            cellHeight = if (isGridMode) 152.dp else 72.dp,
                            isEditMode = isJiggleEditMode,
                            useApricotAccent = true,
                            onEditModeChange = { isJiggleEditMode = it },
                            onTogglePinClick = { onTogglePin(it.first) },
                            onMoreClick = { actionEvent = it.first },
                            onOrderCommitted = onReorderPinned
                        ) { (ev, resolved), _, _ ->
                            if (isGridMode) {
                                FlipDayCard(
                                    event = ev,
                                    resolved = resolved,
                                    onClick = { onOpenDayDetail(ev) },
                                    onLongClick = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                DayListRowCard(
                                    event = ev,
                                    resolved = resolved,
                                    bookName = bookMap[ev.bookId]?.name ?: "生活",
                                    onClick = { onOpenDayDetail(ev) },
                                    onLongClick = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // 2. 未置顶常规区（智能排序；长按同样进入微晃动编辑态，编辑态左上角点 📌 即可升入置顶区）
                if (unpinnedWithResolved.isNotEmpty()) {
                    if (isJiggleEditMode && pinnedWithResolved.isNotEmpty()) {
                        item(key = "unpinned_hint") {
                            Text(
                                text = "常规时光（按剩余天数智能排序 · 点左上角 📌 可升入置顶区）",
                                fontSize = 11.5.sp,
                                color = InkSecondary
                            )
                        }
                    }

                    if (isGridMode) {
                        val rows = unpinnedWithResolved.chunked(2)
                        items(rows) { pairRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val first = pairRow[0]
                                UnpinnedJiggleWrapper(
                                    itemKey = first.first.id,
                                    isEditMode = isJiggleEditMode,
                                    useApricotAccent = true,
                                    onPinClick = { onTogglePin(first.first) },
                                    onMoreClick = { actionEvent = first.first },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    FlipDayCard(
                                        event = first.first,
                                        resolved = first.second,
                                        onClick = { onOpenDayDetail(first.first) },
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            isJiggleEditMode = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (pairRow.size > 1) {
                                    val second = pairRow[1]
                                    UnpinnedJiggleWrapper(
                                        itemKey = second.first.id,
                                        isEditMode = isJiggleEditMode,
                                        useApricotAccent = true,
                                        onPinClick = { onTogglePin(second.first) },
                                        onMoreClick = { actionEvent = second.first },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        FlipDayCard(
                                            event = second.first,
                                            resolved = second.second,
                                            onClick = { onOpenDayDetail(second.first) },
                                            onLongClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                isJiggleEditMode = true
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(unpinnedWithResolved, key = { it.first.id }) { (ev, resolved) ->
                            UnpinnedJiggleWrapper(
                                itemKey = ev.id,
                                isEditMode = isJiggleEditMode,
                                useApricotAccent = true,
                                onPinClick = { onTogglePin(ev) },
                                onMoreClick = { actionEvent = ev },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                DayListRowCard(
                                    event = ev,
                                    resolved = resolved,
                                    bookName = bookMap[ev.bookId]?.name ?: "生活",
                                    onClick = { onOpenDayDetail(ev) },
                                    onLongClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        isJiggleEditMode = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    actionEvent?.let { target ->
        DayEventQuickActionDialog(
            event = target,
            onDismiss = { actionEvent = null },
            onEdit = {
                val ev = target
                actionEvent = null
                onOpenDayEditor(ev, null)
            },
            onTogglePin = {
                onTogglePin(target)
                actionEvent = null
            },
            onToggleHidden = {
                onToggleHidden(target)
                actionEvent = null
            },
            onToggleArchive = {
                onToggleArchive(target)
                actionEvent = null
            },
            onDelete = {
                onDeleteEvent(target)
                actionEvent = null
            }
        )
    }
}

@Composable
private fun DayListRowCard(
    event: DayEventEntity,
    resolved: DayResolvedInfo,
    bookName: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isApricot = event.isCountUp
    StickerCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = CardWhite,
        borderColor = if (event.isPinned) (if (isApricot) WarmApricotBorder else ForgetBlueBorder) else WarmOutline,
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.isPinned) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "已置顶",
                            tint = if (isApricot) WarmApricot else ForgetBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "$bookName · ${resolved.footerDateText}",
                    fontSize = 12.sp,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isApricot) WarmApricotSoft else ForgetBlueSoft)
                    .border(
                        1.dp,
                        if (isApricot) WarmApricotBorder else ForgetBlueBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                val badgeText = when {
                    !event.isCountUp && resolved.isToday -> "就是今天"
                    event.isCountUp -> "已经 ${resolved.daysCount} 天"
                    resolved.isPastCountdown -> "已过 ${resolved.daysCount} 天"
                    else -> "还有 ${resolved.daysCount} 天"
                }
                Text(
                    text = badgeText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isApricot) WarmApricotDark else ForgetBlueDark
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayBookEditorDialog(
    initial: DayBookEntity?,
    onDismiss: () -> Unit,
    onSave: (DayBookEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "LIFE") }
    var accentKey by remember { mutableStateOf(initial?.accentKey ?: "BLUE") }

    val iconChoices = listOf(
        "LIFE" to "日常",
        "WORK" to "工作",
        "HEART" to "纪念",
        "BOOK" to "学习",
        "STAR" to "心愿",
        "FLOWER" to "美好"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (initial == null) "新建时光本" else "编辑时光本") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("时光本名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = ForgetBlue,
                        unfocusedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("封面色调", fontSize = 12.sp, color = InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CartoonPillChip(
                        text = "勿忘雾蓝",
                        selected = accentKey == "BLUE",
                        onClick = { accentKey = "BLUE" }
                    )
                    CartoonPillChip(
                        text = "温暖奶杏",
                        selected = accentKey == "APRICOT",
                        useApricotAccent = true,
                        onClick = { accentKey = "APRICOT" }
                    )
                }

                Text("封面小图标", fontSize = 12.sp, color = InkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    iconChoices.forEach { (k, label) ->
                        CartoonPillChip(
                            text = label,
                            selected = iconKey == k,
                            useApricotAccent = accentKey == "APRICOT",
                            leadingIcon = bookIconForKey(k),
                            onClick = { iconKey = k }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                onClick = {
                    val base = initial ?: DayBookEntity(name = name.trim())
                    onSave(base.copy(name = name.trim(), iconKey = iconKey, accentKey = accentKey))
                }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除本子", color = DangerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消", color = InkSecondary)
                }
            }
        }
    )
}

@Composable
private fun DayEventQuickActionDialog(
    event: DayEventEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CreamBg,
            title = { Text("删除「${event.title}」？") },
            text = { Text("删除后对应的提醒与里程碑记录将一并移除。") },
            confirmButton = {
                TextButton(onClick = onDelete) {
                    Text("确认删除", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消", color = InkSecondary)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(22.dp),
        title = { Text(event.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DayQuickRow(Icons.Outlined.Edit, "编辑日子详情", InkPrimary, onEdit)
                DayQuickRow(
                    Icons.Outlined.PushPin,
                    if (event.isPinned) "取消置顶" else "置顶重要日子",
                    InkPrimary,
                    onTogglePin
                )
                DayQuickRow(
                    Icons.Outlined.VisibilityOff,
                    if (event.isHidden) "移出隐藏区" else "折叠收进隐藏区",
                    InkPrimary,
                    onToggleHidden
                )
                DayQuickRow(
                    Icons.Outlined.Archive,
                    if (event.isArchived) "取消归档" else "归档收纳",
                    InkPrimary,
                    onToggleArchive
                )
                HorizontalDivider(color = WarmOutline, modifier = Modifier.padding(vertical = 4.dp))
                DayQuickRow(Icons.Outlined.DeleteOutline, "删除日子", DangerRed) {
                    confirmDelete = true
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun DayQuickRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = tint, fontWeight = FontWeight.Medium)
    }
}

/**
 * 重要日子详情与「纪念日里程碑」时间轴页面
 */
@Composable
fun DayDetailScreen(
    event: DayEventEntity,
    bookName: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val resolved = remember(event, today) { event.resolve(today) }
    val milestones = remember(event, today) {
        if (event.isCountUp) {
            ChineseLunarCalendar.buildMilestones(
                startSolarDate = resolved.targetSolarDate,
                includeStartDay = event.includeStartDay,
                today = today
            )
        } else emptyList()
    }
    val nextMilestone = remember(milestones) {
        milestones.firstOrNull { it.remainingDays >= 0 }
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = InkPrimary)
            }
            Text(
                text = "时光详情",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑", tint = ForgetBlueDark)
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = DangerRed)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 主视觉大翻页卡片
            item {
                val headerCol = if (event.isCountUp) WarmApricot else ForgetBlue
                val borderCol = if (event.isCountUp) WarmApricotBorder else ForgetBlueBorder
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CardWhite,
                    borderColor = borderCol,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerCol)
                            .padding(vertical = 14.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = resolved.headerLabel,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = CardWhite
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!event.isCountUp && resolved.isToday) {
                            Text(
                                text = "就是今天！",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ForgetBlueDark
                            )
                        } else {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = resolved.daysCount.toString(),
                                    fontSize = 56.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InkPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "天",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                            }
                        }

                        if (resolved.daysCount >= 7) {
                            val weeks = resolved.daysCount / 7
                            val extraDays = resolved.daysCount % 7
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (extraDays == 0L) "折合 $weeks 周" else "折合 $weeks 周零 $extraDays 天",
                                fontSize = 12.5.sp,
                                color = InkSecondary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CreamBg)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "公历：${ChineseLunarCalendar.formatSolarWithWeekday(resolved.targetSolarDate)}",
                            fontSize = 13.sp,
                            color = InkPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "农历：${resolved.targetLunarDate.formatFull()}（${resolved.targetLunarDate.zodiac()}年）",
                            fontSize = 13.sp,
                            color = InkSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            MiniInfoBadge("时光本：$bookName", isApricot = event.isCountUp)
                            if (!event.isCountUp) {
                                MiniInfoBadge("周期：${RepeatCycle.fromCode(event.repeatType).label}", isApricot = false)
                            } else if (event.includeStartDay) {
                                MiniInfoBadge("含起始日(+1天)", isApricot = true)
                            }
                        }
                        if (event.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "备注：${event.note}",
                                fontSize = 13.sp,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }

            // 下一个里程碑高亮提示
            if (nextMilestone != null) {
                item {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = WarmApricotSoft,
                        borderColor = WarmApricotBorder,
                        contentPadding = PaddingValues(15.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = WarmApricotDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "下一个纪念里程碑：${nextMilestone.title}",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmApricotDark
                                )
                                Text(
                                    text = "${ChineseLunarCalendar.formatSolarWithWeekday(nextMilestone.targetDate)}（${nextMilestone.targetLunar.formatShort()}）",
                                    fontSize = 12.sp,
                                    color = InkSecondary
                                )
                            }
                            Text(
                                text = if (nextMilestone.remainingDays == 0L) "就在今天" else "还有 ${nextMilestone.remainingDays} 天",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmApricotDark
                            )
                        }
                    }
                }
            }

            // 完整纪念日里程碑列表
            if (milestones.isNotEmpty()) {
                item {
                    Text(
                        text = "纪念日里程碑推算",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(milestones) { ms ->
                    val reached = ms.remainingDays < 0
                    val isNext = nextMilestone == ms
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isNext) CardWhite else if (reached) CreamBg else CardWhite,
                        borderColor = if (isNext) WarmApricot else WarmOutline,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) InkMuted else WarmApricot)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ms.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (reached) InkSecondary else InkPrimary
                                )
                                Text(
                                    text = "${ms.targetDate} · ${ms.targetLunar.formatFull()}",
                                    fontSize = 11.5.sp,
                                    color = InkMuted
                                )
                            }
                            Text(
                                text = when {
                                    ms.remainingDays == 0L -> "今天达成"
                                    ms.remainingDays > 0L -> "还有 ${ms.remainingDays} 天"
                                    else -> "已达成"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = if (ms.remainingDays >= 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (ms.remainingDays >= 0) WarmApricotDark else InkMuted
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CreamBg,
            title = { Text("删除「${event.title}」？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("确认删除", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun MiniInfoBadge(text: String, isApricot: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isApricot) WarmApricotSoft else ForgetBlueSoft)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = if (isApricot) WarmApricotDark else ForgetBlueDark,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 新建 / 编辑重要日子全屏页（支持倒数/正数、公农历切换、重复周期、倒数本、提前提醒）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayEditorScreen(
    initialEvent: DayEventEntity?,
    books: List<DayBookEntity>,
    defaultBookId: Long?,
    onBack: () -> Unit,
    onSave: (DayEventEntity) -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val initSolar = remember(initialEvent) {
        initialEvent?.let { LocalDate.ofEpochDay(it.solarEpochDay) } ?: today
    }
    val initLunar = remember(initialEvent, initSolar) {
        if (initialEvent != null) {
            com.wuwangwo.app.util.LunarDate(
                initialEvent.lunarYear,
                initialEvent.lunarMonth,
                initialEvent.lunarDay,
                initialEvent.isLeapMonth
            )
        } else {
            ChineseLunarCalendar.solarToLunar(initSolar)
        }
    }

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var isCountUp by remember { mutableStateOf(initialEvent?.isCountUp ?: false) }
    var includeStartDay by remember { mutableStateOf(initialEvent?.includeStartDay ?: true) }
    var isLunar by remember { mutableStateOf(initialEvent?.isLunar ?: false) }
    var solarDate by remember { mutableStateOf(initSolar) }
    var lunarYear by remember { mutableIntStateOf(initLunar.lunarYear) }
    var lunarMonth by remember { mutableIntStateOf(initLunar.lunarMonth) }
    var lunarDay by remember { mutableIntStateOf(initLunar.lunarDay) }
    var isLeapMonth by remember { mutableStateOf(initLunar.isLeapMonth) }

    var bookId by remember {
        mutableLongStateOf(
            initialEvent?.bookId
                ?: defaultBookId?.takeIf { it > 0 }
                ?: books.firstOrNull()?.id
                ?: 1L
        )
    }
    var repeatType by remember { mutableStateOf(initialEvent?.repeatType ?: RepeatCycle.NONE.code) }
    var note by remember { mutableStateOf(initialEvent?.note.orEmpty()) }
    var isPinned by remember { mutableStateOf(initialEvent?.isPinned ?: false) }
    var isHidden by remember { mutableStateOf(initialEvent?.isHidden ?: false) }

    var remindSameDay by remember { mutableStateOf(initialEvent?.remindSameDay ?: true) }
    var remind1DayBefore by remember { mutableStateOf(initialEvent?.remind1DayBefore ?: false) }
    var remind7DaysBefore by remember { mutableStateOf(initialEvent?.remind7DaysBefore ?: false) }
    var remindHour by remember { mutableIntStateOf(initialEvent?.remindHour ?: 9) }
    var remindMinute by remember { mutableIntStateOf(initialEvent?.remindMinute ?: 0) }

    var showDatePicker by remember { mutableStateOf(false) }

    val livePreview = remember(
        title, isCountUp, includeStartDay, isLunar, solarDate,
        lunarYear, lunarMonth, lunarDay, isLeapMonth, repeatType
    ) {
        ChineseLunarCalendar.resolveDayEvent(
            title = title.ifBlank { if (isCountUp) "纪念日" else "目标日" },
            isCountUp = isCountUp,
            includeStartDay = includeStartDay,
            isLunar = isLunar,
            baseSolarDate = solarDate,
            lunarYear = lunarYear,
            lunarMonth = lunarMonth,
            lunarDay = lunarDay,
            isLeapMonth = isLeapMonth,
            repeatCycle = if (isCountUp) RepeatCycle.NONE else RepeatCycle.fromCode(repeatType),
            today = today
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = InkPrimary)
            }
            Text(
                text = if (initialEvent == null) "记一段重要时光" else "编辑重要时光",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "先给这个日子起个名字吧", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val base = initialEvent ?: DayEventEntity(title = title.trim(), bookId = bookId)
                    onSave(
                        base.copy(
                            title = title.trim(),
                            bookId = bookId,
                            isCountUp = isCountUp,
                            includeStartDay = includeStartDay,
                            isLunar = isLunar,
                            solarEpochDay = solarDate.toEpochDay(),
                            lunarYear = lunarYear,
                            lunarMonth = lunarMonth,
                            lunarDay = lunarDay,
                            isLeapMonth = isLeapMonth,
                            repeatType = if (isCountUp) RepeatCycle.NONE.code else repeatType,
                            note = note.trim(),
                            isPinned = isPinned,
                            isHidden = isHidden,
                            remindSameDay = remindSameDay,
                            remind1DayBefore = remind1DayBefore,
                            remind7DaysBefore = remind7DaysBefore,
                            remindHour = remindHour,
                            remindMinute = remindMinute
                        )
                    )
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCountUp) WarmApricot else ForgetBlue
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text("保存", fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 倒数 / 正数双模式切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CreamSurfaceSubtle)
                    .padding(4.dp)
            ) {
                listOf(
                    false to "倒数日（还有多少天）",
                    true to "纪念日（已经多少天）"
                ).forEach { (countUpMode, label) ->
                    val selected = isCountUp == countUpMode
                    val activeColor = if (countUpMode) WarmApricot else ForgetBlue
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) activeColor else Color.Transparent)
                            .clickable {
                                isCountUp = countUpMode
                                if (countUpMode) {
                                    // 切换到纪念日且默认选择纪念日本
                                    books.firstOrNull { it.name == "纪念日" }?.let { bookId = it.id }
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) CardWhite else InkSecondary
                        )
                    }
                }
            }

            // 实时小预览条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCountUp) WarmApricotSoft else ForgetBlueSoft)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "卡片预览：${livePreview.headerLabel}",
                        fontSize = 13.sp,
                        color = if (isCountUp) WarmApricotDark else ForgetBlueDark,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${livePreview.daysCount} 天",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCountUp) WarmApricotDark else ForgetBlueDark
                    )
                }
            }

            // 2. 名称输入
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (isCountUp) "纪念日名称（如：和TA在一起、入职）" else "事件名称（如：元旦、放假、妈妈生日）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                    focusedBorderColor = if (isCountUp) WarmApricot else ForgetBlue,
                    unfocusedBorderColor = WarmOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 3. 目标/起始日期（公历 & 农历自由选）
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showDatePicker = true },
                contentPadding = PaddingValues(15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isCountUp) "起始日期（点击切换公历 / 农历）" else "目标日期（点击切换公历 / 农历）",
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        val curLunar = com.wuwangwo.app.util.LunarDate(lunarYear, lunarMonth, lunarDay, isLeapMonth)
                        Text(
                            text = if (isLunar) "农历 ${curLunar.formatFull()}" else "公历 ${ChineseLunarCalendar.formatSolarWithWeekday(solarDate)}",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = if (isLunar) "对应公历：${ChineseLunarCalendar.formatSolarWithWeekday(solarDate)}"
                            else "对应农历：${ChineseLunarCalendar.solarToLunar(solarDate).formatFull()}",
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isLunar) WarmApricotSoft else ForgetBlueSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isLunar) "农历" else "公历",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLunar) WarmApricotDark else ForgetBlueDark
                        )
                    }
                }
            }

            // 4. 所属时光本
            Text("所属时光本", fontSize = 12.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                books.forEach { b ->
                    CartoonPillChip(
                        text = b.name,
                        selected = bookId == b.id,
                        useApricotAccent = b.accentKey == "APRICOT",
                        leadingIcon = bookIconForKey(b.iconKey),
                        onClick = { bookId = b.id }
                    )
                }
            }

            // 5. 正数专属：包含起始日 +1天；倒数专属：重复周期
            if (isCountUp) {
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("起始日当天算第 1 天（+1 天）", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("恋爱、习惯打卡通常建议开启", fontSize = 11.5.sp, color = InkSecondary)
                        }
                        Switch(
                            checked = includeStartDay,
                            onCheckedChange = { includeStartDay = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CardWhite,
                                checkedTrackColor = WarmApricot
                            )
                        )
                    }
                }
            } else {
                Text("重复周期（支持农历每年自动循环）", fontSize = 12.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatCycle.entries.forEach { cycle ->
                        CartoonPillChip(
                            text = cycle.label,
                            selected = repeatType == cycle.code,
                            onClick = { repeatType = cycle.code }
                        )
                    }
                }
            }

            // 6. 本地定时提前提醒
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(15.dp)
            ) {
                Text(
                    text = if (isCountUp) "周年 / 里程碑提醒通知" else "倒数日到期提醒通知",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CartoonPillChip(
                        text = "当天提醒",
                        selected = remindSameDay,
                        onClick = { remindSameDay = !remindSameDay }
                    )
                    CartoonPillChip(
                        text = "提前 1 天",
                        selected = remind1DayBefore,
                        onClick = { remind1DayBefore = !remind1DayBefore }
                    )
                    CartoonPillChip(
                        text = "提前 7 天",
                        selected = remind7DaysBefore,
                        onClick = { remind7DaysBefore = !remind7DaysBefore }
                    )
                }
                if (remindSameDay || remind1DayBefore || remind7DaysBefore) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeStepBox(
                            label = "时",
                            value = remindHour,
                            range = 0..23,
                            onChange = { remindHour = it },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepBox(
                            label = "分",
                            value = remindMinute,
                            range = 0..55 step 5,
                            onChange = { remindMinute = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7. 置顶、隐藏区与备注
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CartoonPillChip(
                    text = if (isPinned) "★ 已置顶" else "置顶显示",
                    selected = isPinned,
                    onClick = { isPinned = !isPinned }
                )
                CartoonPillChip(
                    text = if (isHidden) "已收进隐藏区" else "放入隐藏区",
                    selected = isHidden,
                    useApricotAccent = true,
                    onClick = { isHidden = !isHidden }
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注小记（选填）") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                    focusedBorderColor = ForgetBlue,
                    unfocusedBorderColor = WarmOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(30.dp))
        }
    }

    if (showDatePicker) {
        LunarSolarDatePickerDialog(
            initialSolarDate = solarDate,
            initialIsLunar = isLunar,
            allowCalendarSwitch = true,
            onDismiss = { showDatePicker = false },
            onConfirm = { newSolar, pickedLunar, lY, lM, lD, lLeap ->
                solarDate = newSolar
                isLunar = pickedLunar
                lunarYear = lY
                lunarMonth = lM
                lunarDay = lD
                isLeapMonth = lLeap
                showDatePicker = false
            }
        )
    }
}

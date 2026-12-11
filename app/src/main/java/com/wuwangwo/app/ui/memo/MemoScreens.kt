package com.wuwangwo.app.ui.memo

import android.Manifest
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.wuwangwo.app.data.ChecklistItem
import com.wuwangwo.app.data.JsonCodec
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.MemoPaperTone
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.reminder.ReminderScheduler
import com.wuwangwo.app.ui.components.CartoonPillChip
import com.wuwangwo.app.ui.components.CozyNestIllustration
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.LunarSolarDatePickerDialog
import com.wuwangwo.app.ui.components.QuoteSlipBanner
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.components.UnifiedLauncherDragGrid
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
import com.wuwangwo.app.ui.theme.PaperApricotWash
import com.wuwangwo.app.ui.theme.PaperBlueWash
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotBorder
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline
import com.wuwangwo.app.util.LocalImageStorage
import com.wuwangwo.app.util.rememberLocalImageBitmap
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.UUID

private val PRESET_MEMO_TAGS = listOf("日常", "待办", "灵感", "工作", "购物")

fun paperBackgroundFor(code: String): Color = when (MemoPaperTone.fromCode(code)) {
    MemoPaperTone.WHITE -> CardWhite
    MemoPaperTone.BLUE_WASH -> PaperBlueWash
    MemoPaperTone.APRICOT_WASH -> PaperApricotWash
}

fun paperBorderFor(code: String, isPinned: Boolean): Color = when {
    isPinned -> ForgetBlueBorder
    MemoPaperTone.fromCode(code) == MemoPaperTone.BLUE_WASH -> ForgetBlueBorder
    MemoPaperTone.fromCode(code) == MemoPaperTone.APRICOT_WASH -> WarmApricotBorder
    else -> WarmOutline
}

@Composable
fun MemoTabScreen(
    memos: List<MemoEntity>,
    bannerQuote: QuoteEntity?,
    isQuoteLocked: Boolean,
    showQuoteSlip: Boolean,
    isGridMode: Boolean,
    onToggleGridMode: () -> Unit,
    onHideQuoteSlip: () -> Unit,
    onOpenQuoteBox: () -> Unit,
    onShuffleQuote: () -> Unit,
    onQuickAddQuote: () -> Unit,
    onOpenMemoEditor: (MemoEntity?) -> Unit,
    onToggleChecklistItem: (MemoEntity, String) -> Unit,
    onTogglePin: (MemoEntity) -> Unit,
    onReorderPinned: (List<Long>) -> Unit,
    onReorderUnpinned: (List<Long>) -> Unit,
    onToggleArchive: (MemoEntity) -> Unit,
    onToggleHidden: (MemoEntity) -> Unit,
    onConvertToQuote: (MemoEntity) -> Unit,
    onDeleteMemo: (MemoEntity) -> Unit
) {
    val view = LocalView.current
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ACTIVE") }
    var actionTarget by remember { mutableStateOf<MemoEntity?>(null) }
    var isJiggleEditMode by remember { mutableStateOf(false) }

    BackHandler(enabled = isJiggleEditMode) {
        isJiggleEditMode = false
    }

    val activeMemos = remember(memos) { memos.filter { !it.isArchived && !it.isHidden } }
    val hiddenCount = remember(memos) { memos.count { it.isHidden && !it.isArchived } }
    val archivedCount = remember(memos) { memos.count { it.isArchived } }
    val allTags = remember(activeMemos) {
        activeMemos.sortedBy { it.createdAt }.flatMap { it.tags() }.distinct()
    }

    val displayedMemos = remember(memos, selectedFilter, searchQuery) {
        val base = when {
            selectedFilter == "HIDDEN" -> memos.filter { it.isHidden && !it.isArchived }
            selectedFilter == "ARCHIVED" -> memos.filter { it.isArchived }
            selectedFilter == "CHECKLIST" -> memos.filter { !it.isArchived && !it.isHidden && it.isChecklist }
            selectedFilter.startsWith("TAG:") -> {
                val t = selectedFilter.removePrefix("TAG:")
                memos.filter { !it.isArchived && !it.isHidden && it.tags().contains(t) }
            }
            else -> memos.filter { !it.isArchived && !it.isHidden }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) base
        else base.filter { m ->
            m.title.contains(q, ignoreCase = true) ||
                m.content.contains(q, ignoreCase = true) ||
                m.tags().any { it.contains(q, ignoreCase = true) } ||
                m.checklistItems().any { it.text.contains(q, ignoreCase = true) }
        }
    }

    val unifiedMemos = remember(displayedMemos) {
        val pinned = displayedMemos
            .filter { it.isPinned }
            .sortedWith(compareBy<MemoEntity> { it.pinOrder }.thenByDescending { it.createdAt })
        val unpinned = displayedMemos.filter { !it.isPinned }
        pinned + unpinned
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
    ) {
        // 顶部品牌标题栏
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
                    .background(ForgetBlueSoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isJiggleEditMode) "拖动调序中" else "随记",
                    fontSize = 11.sp,
                    color = ForgetBlueDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.weight(1f))
            if (isJiggleEditMode) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ForgetBlue)
                        .clickable { isJiggleEditMode = false }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("完成", fontSize = 13.sp, color = CardWhite, fontWeight = FontWeight.Bold)
                }
            } else {
                if (!showQuoteSlip) {
                    IconButton(onClick = onOpenQuoteBox) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = "拾句盒",
                            tint = ForgetBlueDark
                        )
                    }
                }
                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                }) {
                    Icon(Icons.Outlined.Search, contentDescription = "搜索", tint = InkPrimary)
                }
                IconButton(onClick = onToggleGridMode) {
                    Icon(
                        imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                        contentDescription = "切换视图",
                        tint = InkPrimary
                    )
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜索备忘标题、清单内容或标签…", fontSize = 13.sp, color = InkMuted) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = InkSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "清除", tint = InkSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                    focusedBorderColor = ForgetBlue,
                    unfocusedBorderColor = WarmOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (isGridMode) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalItemSpacing = 11.dp
            ) {
                if (!showSearch && showQuoteSlip) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        QuoteSlipBanner(
                            quote = bannerQuote,
                            isLocked = isQuoteLocked,
                            onOpenQuoteBox = onOpenQuoteBox,
                            onShuffle = onShuffleQuote,
                            onQuickAddQuote = onQuickAddQuote,
                            onHideSlip = onHideQuoteSlip
                        )
                    }
                }
                item(span = StaggeredGridItemSpan.FullLine) {
                    MemoFilterBar(
                        selectedFilter = selectedFilter,
                        allTags = allTags,
                        hiddenCount = hiddenCount,
                        archivedCount = archivedCount,
                        onSelect = { selectedFilter = it }
                    )
                }
                if (unifiedMemos.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        EmptyMemoBlock(selectedFilter = selectedFilter)
                    }
                } else if (isJiggleEditMode) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "memo_jiggle_hint") {
                        Text(
                            text = "📌 按住任意置顶或常规随记即可拖动微调顺序 · 点左上角 📌 切换置顶",
                            fontSize = 11.5.sp,
                            color = ForgetBlueDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    item(span = StaggeredGridItemSpan.FullLine, key = "memo_unified_drag_grid") {
                        UnifiedLauncherDragGrid(
                            items = unifiedMemos,
                            keySelector = { it.id },
                            isPinnedSelector = { it.isPinned },
                            columns = 2,
                            cellHeight = 148.dp,
                            isEditMode = true,
                            allowDragUnpinned = true,
                            useApricotAccent = false,
                            onEditModeChange = { isJiggleEditMode = it },
                            onTogglePinClick = { onTogglePin(it) },
                            onMoreClick = { actionTarget = it },
                            onPinnedOrderCommitted = onReorderPinned,
                            onUnpinnedOrderCommitted = onReorderUnpinned,
                            horizontalGap = 11.dp,
                            verticalGap = 11.dp
                        ) { memo, _, _ ->
                            MemoStickerItem(
                                memo = memo,
                                compactGrid = true,
                                fixedSlotMode = true,
                                onClick = {},
                                onLongClick = null,
                                onToggleChecklistItem = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    // 普通浏览态：置顶与常规在同一双列瀑布流中无缝紧跟（不留空列、不留 152dp 空白高度）
                    items(unifiedMemos, key = { it.id }) { memo ->
                        MemoStickerItem(
                            memo = memo,
                            compactGrid = true,
                            fixedSlotMode = false,
                            onClick = { onOpenMemoEditor(memo) },
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                isJiggleEditMode = true
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(memo, itemId) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                if (!showSearch && showQuoteSlip) {
                    item {
                        QuoteSlipBanner(
                            quote = bannerQuote,
                            isLocked = isQuoteLocked,
                            onOpenQuoteBox = onOpenQuoteBox,
                            onShuffle = onShuffleQuote,
                            onQuickAddQuote = onQuickAddQuote,
                            onHideSlip = onHideQuoteSlip
                        )
                    }
                }
                item {
                    MemoFilterBar(
                        selectedFilter = selectedFilter,
                        allTags = allTags,
                        hiddenCount = hiddenCount,
                        archivedCount = archivedCount,
                        onSelect = { selectedFilter = it }
                    )
                }
                if (unifiedMemos.isEmpty()) {
                    item { EmptyMemoBlock(selectedFilter = selectedFilter) }
                } else if (isJiggleEditMode) {
                    item(key = "memo_list_jiggle_hint") {
                        Text(
                            text = "📌 按住任意置顶或常规随记上下拖动即可微调顺序 · 点左上角 📌 切换置顶",
                            fontSize = 11.5.sp,
                            color = ForgetBlueDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    item(key = "memo_list_unified_drag") {
                        UnifiedLauncherDragGrid(
                            items = unifiedMemos,
                            keySelector = { it.id },
                            isPinnedSelector = { it.isPinned },
                            columns = 1,
                            cellHeight = 112.dp,
                            isEditMode = true,
                            allowDragUnpinned = true,
                            useApricotAccent = false,
                            onEditModeChange = { isJiggleEditMode = it },
                            onTogglePinClick = { onTogglePin(it) },
                            onMoreClick = { actionTarget = it },
                            onPinnedOrderCommitted = onReorderPinned,
                            onUnpinnedOrderCommitted = onReorderUnpinned,
                            verticalGap = 11.dp
                        ) { memo, _, _ ->
                            MemoStickerItem(
                                memo = memo,
                                compactGrid = false,
                                fixedSlotMode = true,
                                onClick = {},
                                onLongClick = null,
                                onToggleChecklistItem = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    items(unifiedMemos, key = { it.id }) { memo ->
                        MemoStickerItem(
                            memo = memo,
                            compactGrid = false,
                            fixedSlotMode = false,
                            onClick = { onOpenMemoEditor(memo) },
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                isJiggleEditMode = true
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(memo, itemId) }
                        )
                    }
                }
            }
        }
    }

    actionTarget?.let { target ->
        MemoQuickActionDialog(
            memo = target,
            onDismiss = { actionTarget = null },
            onTogglePin = {
                onTogglePin(target)
                actionTarget = null
            },
            onToggleHidden = {
                onToggleHidden(target)
                actionTarget = null
            },
            onToggleArchive = {
                onToggleArchive(target)
                actionTarget = null
            },
            onConvertToQuote = {
                onConvertToQuote(target)
                actionTarget = null
            },
            onDelete = {
                onDeleteMemo(target)
                actionTarget = null
            }
        )
    }
}

@Composable
private fun MemoFilterBar(
    selectedFilter: String,
    allTags: List<String>,
    hiddenCount: Int,
    archivedCount: Int,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CartoonPillChip(
            text = "全部随记",
            selected = selectedFilter == "ACTIVE",
            onClick = { onSelect("ACTIVE") }
        )
        CartoonPillChip(
            text = "待办清单",
            selected = selectedFilter == "CHECKLIST",
            leadingIcon = Icons.Outlined.Checklist,
            onClick = { onSelect("CHECKLIST") }
        )
        allTags.forEach { tag ->
            CartoonPillChip(
                text = "#$tag",
                selected = selectedFilter == "TAG:$tag",
                onClick = { onSelect("TAG:$tag") }
            )
        }
        if (hiddenCount > 0 || selectedFilter == "HIDDEN") {
            CartoonPillChip(
                text = "隐藏区 ($hiddenCount)",
                selected = selectedFilter == "HIDDEN",
                useApricotAccent = true,
                leadingIcon = Icons.Outlined.VisibilityOff,
                onClick = { onSelect(if (selectedFilter == "HIDDEN") "ACTIVE" else "HIDDEN") }
            )
        }
        if (archivedCount > 0 || selectedFilter == "ARCHIVED") {
            CartoonPillChip(
                text = "已归档 ($archivedCount)",
                selected = selectedFilter == "ARCHIVED",
                leadingIcon = Icons.Outlined.Archive,
                onClick = { onSelect(if (selectedFilter == "ARCHIVED") "ACTIVE" else "ARCHIVED") }
            )
        }
    }
}

@Composable
private fun EmptyMemoBlock(selectedFilter: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 42.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CozyNestIllustration(size = 92.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = when (selectedFilter) {
                "HIDDEN" -> "隐藏区还没有备忘"
                "ARCHIVED" -> "归档箱空空如也"
                "CHECKLIST" -> "还没有待办清单"
                else -> "小窝里还没有备忘"
            },
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "点右下角圆润的「+」按钮，随手记下想法、待办或附图便签吧。",
            fontSize = 12.5.sp,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoStickerItem(
    memo: MemoEntity,
    compactGrid: Boolean,
    fixedSlotMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onToggleChecklistItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val images = remember(memo.imagePathsJson) { memo.imagePaths() }
    val checklist = remember(memo.checklistJson) { memo.checklistItems() }
    val tags = remember(memo.tagsJson) { memo.tags() }
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.CHINA) }
    val createdFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA) }

    StickerCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = paperBackgroundFor(memo.paperTone),
        borderColor = paperBorderFor(memo.paperTone, memo.isPinned),
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = PaddingValues(13.dp)
    ) {
        if (memo.isPinned || memo.title.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (memo.title.isNotBlank()) {
                    Text(
                        text = memo.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (memo.isPinned) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "已置顶",
                        tint = ForgetBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
        }

        if (memo.isChecklist && checklist.isNotEmpty()) {
            val maxPreview = when {
                fixedSlotMode -> 2
                compactGrid -> 4
                else -> 6
            }
            checklist.take(maxPreview).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleChecklistItem(item.id) }
                        .padding(vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (item.checked) ForgetBlue else InkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.text.ifBlank { "待办项" },
                        fontSize = 13.sp,
                        color = if (item.checked) InkMuted else InkPrimary,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val doneCount = checklist.count { it.checked }
            if (checklist.size > maxPreview) {
                Text(
                    text = "…还有 ${checklist.size - maxPreview} 项（已完成 $doneCount/${checklist.size}）",
                    fontSize = 11.sp,
                    color = InkSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            } else {
                Text(
                    text = "进度 $doneCount/${checklist.size}",
                    fontSize = 11.sp,
                    color = ForgetBlueDark,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        } else if (memo.content.isNotBlank()) {
            Text(
                text = memo.content,
                fontSize = 13.5.sp,
                color = InkPrimary,
                lineHeight = 20.sp,
                maxLines = when {
                    fixedSlotMode && images.isNotEmpty() -> 1
                    fixedSlotMode -> 3
                    compactGrid -> 6
                    else -> 4
                },
                overflow = TextOverflow.Ellipsis
            )
        }

        if (images.isNotEmpty() && (!fixedSlotMode || (!memo.isChecklist && memo.content.isBlank()))) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                images.take(if (compactGrid) 2 else 4).forEach { imgName ->
                    val bmp by rememberLocalImageBitmap(imgName, thumbnail = true)
                    Box(
                        modifier = Modifier
                            .size(if (compactGrid) 60.dp else 66.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CreamSurfaceSubtle)
                            .border(1.dp, WarmOutline, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp!!,
                                contentDescription = "备忘图片",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                if (images.size > (if (compactGrid) 2 else 4)) {
                    Box(
                        modifier = Modifier
                            .size(if (compactGrid) 60.dp else 66.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ForgetBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+${images.size - (if (compactGrid) 2 else 4)}", fontSize = 12.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (memo.reminderAtMillis != null || tags.isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                memo.reminderAtMillis?.let { remindAt ->
                    val isFuture = remindAt > System.currentTimeMillis()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isFuture) WarmApricotSoft else CreamSurfaceSubtle)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "⏰ ${timeFmt.format(Date(remindAt))}",
                            fontSize = 10.5.sp,
                            color = if (isFuture) WarmApricotDark else InkMuted
                        )
                    }
                }
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ForgetBlueSoft)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("#$tag", fontSize = 10.5.sp, color = ForgetBlueDark)
                    }
                }
            }
        }

        if (!fixedSlotMode) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = createdFmt.format(Date(memo.createdAt)),
                fontSize = 10.5.sp,
                color = InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MemoQuickActionDialog(
    memo: MemoEntity,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleArchive: () -> Unit,
    onConvertToQuote: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CreamBg,
            title = { Text("删除这条备忘？") },
            text = { Text("删除后关联的本地图片附件也会一并清理，无法撤销。") },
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
        title = {
            Text(memo.previewText(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = if (memo.isPinned) "取消置顶" else "置顶备忘（同步至桌面小组件）",
                    onClick = onTogglePin
                )
                QuickActionRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = if (memo.isHidden) "移出隐藏区" else "折叠收进隐藏区",
                    onClick = onToggleHidden
                )
                QuickActionRow(
                    icon = Icons.Outlined.Archive,
                    label = if (memo.isArchived) "取消归档" else "归档收纳",
                    onClick = onToggleArchive
                )
                if (memo.content.isNotBlank() || memo.title.isNotBlank()) {
                    QuickActionRow(
                        icon = Icons.Outlined.FormatQuote,
                        label = "一键摘录进「拾句盒」",
                        onClick = onConvertToQuote
                    )
                }
                HorizontalDivider(color = WarmOutline, modifier = Modifier.padding(vertical = 4.dp))
                QuickActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "删除备忘",
                    tint = DangerRed,
                    onClick = { confirmDelete = true }
                )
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
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = InkPrimary,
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
 * 备忘全屏手账编辑页（支持文字/清单无损互转、相册多图、标签、信笺底色与精确本地定时提醒）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoEditorScreen(
    initialMemo: MemoEntity?,
    startAsChecklist: Boolean = false,
    onBack: () -> Unit,
    onSave: (MemoEntity) -> Unit,
    onDelete: ((MemoEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(initialMemo?.title.orEmpty()) }
    var content by remember { mutableStateOf(initialMemo?.content.orEmpty()) }
    var isChecklist by remember { mutableStateOf(initialMemo?.isChecklist ?: startAsChecklist) }
    var checklistItems by remember {
        mutableStateOf(
            initialMemo?.checklistItems()?.takeIf { it.isNotEmpty() }
                ?: if (startAsChecklist) listOf(ChecklistItem(UUID.randomUUID().toString(), "", false))
                else emptyList()
        )
    }
    var imagePaths by remember { mutableStateOf(initialMemo?.imagePaths() ?: emptyList()) }
    var selectedTags by remember { mutableStateOf(initialMemo?.tags()?.toSet() ?: emptySet()) }
    var paperTone by remember { mutableStateOf(initialMemo?.paperTone ?: MemoPaperTone.WHITE.code) }
    var isPinned by remember { mutableStateOf(initialMemo?.isPinned ?: false) }
    var isHidden by remember { mutableStateOf(initialMemo?.isHidden ?: false) }
    var isArchived by remember { mutableStateOf(initialMemo?.isArchived ?: false) }
    var reminderAtMillis by remember { mutableStateOf(initialMemo?.reminderAtMillis) }

    var customTagInput by remember { mutableStateOf("") }
    var showReminderDialog by remember { mutableStateOf(false) }
    var previewImageName by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.mapNotNull { LocalImageStorage.importUriToPrivateStorage(context, it) }
                imagePaths = imagePaths + imported
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "未开启通知权限，定时提醒可能无法响铃弹出，可在系统设置开启", Toast.LENGTH_LONG).show()
        }
    }

    fun buildValidEntityOrNull(): MemoEntity? {
        val cleanedChecklist = checklistItems
            .map { it.copy(text = it.text.trim()) }
            .filter { it.text.isNotEmpty() }
        val hasSomething = title.isNotBlank() ||
            content.isNotBlank() ||
            cleanedChecklist.isNotEmpty() ||
            imagePaths.isNotEmpty()
        if (!hasSomething) return null
        val base = initialMemo ?: MemoEntity()
        return base.copy(
            title = title.trim(),
            content = content.trim(),
            isChecklist = isChecklist,
            checklistJson = JsonCodec.encodeChecklist(cleanedChecklist),
            imagePathsJson = JsonCodec.encodeStrings(imagePaths),
            tagsJson = JsonCodec.encodeStrings(selectedTags.toList()),
            paperTone = paperTone,
            isPinned = isPinned,
            isHidden = isHidden,
            isArchived = isArchived,
            reminderAtMillis = reminderAtMillis
        )
    }

    fun saveAndExit() {
        val entity = buildValidEntityOrNull()
        if (entity != null) {
            val unchanged = initialMemo != null &&
                entity.title == initialMemo.title &&
                entity.content == initialMemo.content &&
                entity.isChecklist == initialMemo.isChecklist &&
                entity.checklistJson == initialMemo.checklistJson &&
                entity.imagePathsJson == initialMemo.imagePathsJson &&
                entity.tagsJson == initialMemo.tagsJson &&
                entity.paperTone == initialMemo.paperTone &&
                entity.isPinned == initialMemo.isPinned &&
                entity.isHidden == initialMemo.isHidden &&
                entity.isArchived == initialMemo.isArchived &&
                entity.reminderAtMillis == initialMemo.reminderAtMillis
            if (!unchanged) {
                onSave(entity)
            }
        } else if (initialMemo == null && imagePaths.isNotEmpty()) {
            LocalImageStorage.deleteImageFiles(context, imagePaths)
        }
        onBack()
    }

    BackHandler { saveAndExit() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBackgroundFor(paperTone))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // 顶部工具栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { saveAndExit() }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回自动保存", tint = InkPrimary)
            }
            Spacer(Modifier.weight(1f))

            IconButton(onClick = { isPinned = !isPinned }) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = "置顶",
                    tint = if (isPinned) ForgetBlue else InkSecondary
                )
            }

            IconButton(onClick = {
                if (!isChecklist) {
                    val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    checklistItems = if (lines.isNotEmpty()) {
                        lines.map { ChecklistItem(UUID.randomUUID().toString(), it, false) }
                    } else if (checklistItems.isEmpty()) {
                        listOf(ChecklistItem(UUID.randomUUID().toString(), "", false))
                    } else checklistItems
                    isChecklist = true
                } else {
                    if (checklistItems.isNotEmpty() && content.isBlank()) {
                        content = checklistItems.map { it.text.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
                    }
                    isChecklist = false
                }
            }) {
                Icon(
                    imageVector = Icons.Outlined.Checklist,
                    contentDescription = "切换待办清单",
                    tint = if (isChecklist) ForgetBlue else InkSecondary
                )
            }

            IconButton(onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "添加图片", tint = InkSecondary)
            }

            IconButton(onClick = { showReminderDialog = true }) {
                Icon(
                    imageVector = if (reminderAtMillis != null) Icons.Outlined.NotificationsActive else Icons.Outlined.AccessTime,
                    contentDescription = "定时提醒",
                    tint = if (reminderAtMillis != null) WarmApricotDark else InkSecondary
                )
            }

            if (initialMemo != null && onDelete != null) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除", tint = DangerRed)
                }
            }

            Button(
                onClick = {
                    val entity = buildValidEntityOrNull()
                    if (entity == null) {
                        Toast.makeText(context, "写点内容或加张图片再保存吧", Toast.LENGTH_SHORT).show()
                    } else {
                        onSave(entity)
                        onBack()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 6.dp),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text("保存", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // 信笺底色与折叠选项条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemoPaperTone.entries.forEach { tone ->
                    val selected = paperTone == tone.code
                    Surface(
                        onClick = { paperTone = tone.code },
                        shape = RoundedCornerShape(50),
                        color = paperBackgroundFor(tone.code),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) ForgetBlue else WarmOutline
                        )
                    ) {
                        Text(
                            text = tone.label,
                            fontSize = 11.5.sp,
                            color = if (selected) ForgetBlueDark else InkSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                CartoonPillChip(
                    text = if (isHidden) "已收进隐藏区" else "隐藏区",
                    selected = isHidden,
                    useApricotAccent = true,
                    onClick = { isHidden = !isHidden }
                )
            }

            reminderAtMillis?.let { remindMillis ->
                val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA) }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(WarmApricotSoft)
                        .border(1.dp, WarmApricotBorder, RoundedCornerShape(12.dp))
                        .clickable { showReminderDialog = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⏰ 提醒时间：${fmt.format(Date(remindMillis))}",
                        fontSize = 12.5.sp,
                        color = WarmApricotDark,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "清除提醒",
                        tint = WarmApricotDark,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { reminderAtMillis = null }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            val metaFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA) }
            val createdMillis = initialMemo?.createdAt ?: remember { System.currentTimeMillis() }
            val metaText = remember(initialMemo, createdMillis) {
                val baseStr = "建立于 ${metaFmt.format(Date(createdMillis))}"
                if (initialMemo != null && initialMemo.updatedAt - initialMemo.createdAt > 60_000L) {
                    "$baseStr · 修改于 ${metaFmt.format(Date(initialMemo.updatedAt))}"
                } else {
                    baseStr
                }
            }
            Text(
                text = metaText,
                fontSize = 11.5.sp,
                color = InkMuted
            )
            Spacer(Modifier.height(10.dp))

            // 标题输入
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                ),
                cursorBrush = SolidColor(ForgetBlue),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text("标题（选填）", fontSize = 20.sp, color = InkMuted, fontWeight = FontWeight.SemiBold)
                    }
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
            Spacer(Modifier.height(14.dp))

            // 正文或可勾选待办清单
            if (isChecklist) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    checklistItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardWhite.copy(alpha = 0.75f))
                                .border(1.dp, WarmOutline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.checked) ForgetBlue else InkSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        checklistItems = checklistItems.toMutableList().also {
                                            it[index] = item.copy(checked = !item.checked)
                                        }
                                    }
                            )
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                value = item.text,
                                onValueChange = { newText ->
                                    if (newText.contains("\n")) {
                                        val parts = newText.split("\n")
                                        val updated = checklistItems.toMutableList()
                                        updated[index] = item.copy(text = parts.first())
                                        updated.add(
                                            index + 1,
                                            ChecklistItem(UUID.randomUUID().toString(), parts.drop(1).joinToString(" "), false)
                                        )
                                        checklistItems = updated
                                    } else {
                                        checklistItems = checklistItems.toMutableList().also {
                                            it[index] = item.copy(text = newText)
                                        }
                                    }
                                },
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = if (item.checked) InkMuted else InkPrimary,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                cursorBrush = SolidColor(ForgetBlue),
                                decorationBox = { inner ->
                                    if (item.text.isEmpty()) {
                                        Text("输入待办事项…", fontSize = 15.sp, color = InkMuted)
                                    }
                                    inner()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    checklistItems = checklistItems.filterIndexed { i, _ -> i != index }
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "移除项", tint = InkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            checklistItems = checklistItems + ChecklistItem(UUID.randomUUID().toString(), "", false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = ForgetBlueSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("添加清单子项", fontSize = 13.5.sp, color = ForgetBlueDark, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = TextStyle(
                        fontSize = 15.5.sp,
                        color = InkPrimary,
                        lineHeight = 24.sp
                    ),
                    cursorBrush = SolidColor(ForgetBlue),
                    decorationBox = { inner ->
                        if (content.isEmpty()) {
                            Text("在这里随手写下备忘、灵感或记录…", fontSize = 15.5.sp, color = InkMuted)
                        }
                        inner()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 88.dp)
                )
            }

            // 本地图片附件栏
            if (imagePaths.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text("图片附件 (${imagePaths.size})", fontSize = 12.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(imagePaths, key = { it }) { imgName ->
                        val bmp by rememberLocalImageBitmap(imgName, thumbnail = true)
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CreamSurfaceSubtle)
                                .border(1.dp, WarmOutline, RoundedCornerShape(14.dp))
                                .clickable { previewImageName = imgName }
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp!!,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(InkPrimary.copy(alpha = 0.65f))
                                    .clickable {
                                        imagePaths = imagePaths - imgName
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "移除图片", tint = CardWhite, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            // 标签管理区
            Spacer(Modifier.height(22.dp))
            Text("分类标签", fontSize = 12.5.sp, color = InkSecondary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            val tagCandidates = (PRESET_MEMO_TAGS + selectedTags).distinct()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                tagCandidates.forEach { tag ->
                    val chosen = selectedTags.contains(tag)
                    CartoonPillChip(
                        text = "#$tag",
                        selected = chosen,
                        onClick = {
                            selectedTags = if (chosen) selectedTags - tag else selectedTags + tag
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    placeholder = { Text("新建标签…", fontSize = 13.sp, color = InkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = ForgetBlue,
                        unfocusedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        val clean = customTagInput.trim().removePrefix("#")
                        if (clean.isNotEmpty()) {
                            selectedTags = selectedTags + clean
                            customTagInput = ""
                        }
                    }
                ) {
                    Text("+ 添加标签", color = ForgetBlueDark, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    if (showReminderDialog) {
        MemoReminderDialog(
            currentMillis = reminderAtMillis,
            onDismiss = { showReminderDialog = false },
            onSelect = { newMillis ->
                reminderAtMillis = newMillis
                showReminderDialog = false
                if (newMillis != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ReminderScheduler.hasNotificationPermission(context)
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        )
    }

    previewImageName?.let { imgName ->
        Dialog(onDismissRequest = { previewImageName = null }) {
            val fullBmp by rememberLocalImageBitmap(imgName, thumbnail = false)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardWhite)
                    .clickable { previewImageName = null }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp!!,
                        contentDescription = "大图预览",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && initialMemo != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CreamBg,
            title = { Text("删除这条备忘？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(initialMemo)
                    onBack()
                }) {
                    Text("删除", color = DangerRed, fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoReminderDialog(
    currentMillis: Long?,
    onDismiss: () -> Unit,
    onSelect: (Long?) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val initDt = remember(currentMillis) {
        if (currentMillis != null && currentMillis > System.currentTimeMillis()) {
            Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalDateTime()
        } else {
            LocalDateTime.now().plusHours(2).withMinute(0).withSecond(0)
        }
    }
    var pickedDate by remember { mutableStateOf(initDt.toLocalDate()) }
    var pickedHour by remember { mutableIntStateOf(initDt.hour) }
    var pickedMinute by remember { mutableIntStateOf(initDt.minute) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = { Text("设置备忘定时提醒") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("快捷提醒", fontSize = 12.sp, color = InkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CartoonPillChip(
                        text = "1小时后",
                        selected = false,
                        onClick = {
                            val dt = LocalDateTime.now().plusHours(1)
                            onSelect(dt.atZone(zone).toInstant().toEpochMilli())
                        }
                    )
                    CartoonPillChip(
                        text = "今晚 20:00",
                        selected = false,
                        onClick = {
                            var dt = LocalDate.now().atTime(20, 0)
                            if (dt.isBefore(LocalDateTime.now())) dt = dt.plusDays(1)
                            onSelect(dt.atZone(zone).toInstant().toEpochMilli())
                        }
                    )
                    CartoonPillChip(
                        text = "明早 09:00",
                        selected = false,
                        onClick = {
                            val dt = LocalDate.now().plusDays(1).atTime(9, 0)
                            onSelect(dt.atZone(zone).toInstant().toEpochMilli())
                        }
                    )
                }

                HorizontalDivider(color = WarmOutline)

                Text("自定义日期与时间（点击数字可直接键盘输入 00~23 时 : 00~59 分）", fontSize = 12.sp, color = InkSecondary)

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = CardWhite,
                    border = androidx.compose.foundation.BorderStroke(1.dp, WarmOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("日期", fontSize = 14.sp, color = InkSecondary)
                        Text(pickedDate.toString(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ForgetBlueDark)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeStepBox(
                        label = "时",
                        value = pickedHour,
                        range = 0..23,
                        onChange = { pickedHour = it },
                        modifier = Modifier.weight(1f)
                    )
                    TimeStepBox(
                        label = "分",
                        value = pickedMinute,
                        range = 0..59,
                        onChange = { pickedMinute = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                onClick = {
                    val millis = LocalDateTime.of(pickedDate, LocalTime.of(pickedHour, pickedMinute))
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    onSelect(millis)
                }
            ) {
                Text("开启提醒")
            }
        },
        dismissButton = {
            Row {
                if (currentMillis != null) {
                    TextButton(onClick = { onSelect(null) }) {
                        Text("清除提醒", color = DangerRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消", color = InkSecondary)
                }
            }
        }
    )

    if (showDatePicker) {
        LunarSolarDatePickerDialog(
            initialSolarDate = pickedDate,
            initialIsLunar = false,
            allowCalendarSwitch = false,
            onDismiss = { showDatePicker = false },
            onConfirm = { solar, _, _, _, _, _ ->
                pickedDate = solar
                showDatePicker = false
            }
        )
    }
}

@Composable
fun TimeStepBox(
    label: String,
    value: Int,
    range: IntProgression,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val minVal = range.first
    val maxVal = range.last
    var isFocused by remember { mutableStateOf(false) }
    var textInput by remember(value) { mutableStateOf("%02d".format(value)) }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) ForgetBlue else WarmOutline,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = {
                val prev = if (value <= minVal) maxVal else value - 1
                textInput = "%02d".format(prev)
                onChange(prev)
            },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(30.dp)
        ) {
            Text("−", fontSize = 18.sp, color = ForgetBlueDark)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f)
        ) {
            BasicTextField(
                value = textInput,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }
                    if (digits.isEmpty()) {
                        textInput = ""
                        return@BasicTextField
                    }
                    val candidateStr = if (digits.length > 2) digits.takeLast(2) else digits
                    val parsed = candidateStr.toIntOrNull()
                    if (parsed != null) {
                        if (parsed in minVal..maxVal) {
                            textInput = candidateStr
                            onChange(parsed)
                        } else {
                            val lastDigit = digits.last().digitToInt()
                            if (lastDigit in minVal..maxVal) {
                                textInput = lastDigit.toString()
                                onChange(lastDigit)
                            }
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(ForgetBlue),
                modifier = Modifier
                    .width(30.dp)
                    .onFocusChanged { st ->
                        if (!isFocused && st.isFocused) {
                            // 聚焦时清空前导格式便于直接敲入新数字，若未改失焦会自动回填
                            textInput = value.toString()
                        } else if (isFocused && !st.isFocused) {
                            val finalNum = textInput.toIntOrNull()?.coerceIn(minVal, maxVal) ?: value
                            onChange(finalNum)
                            textInput = "%02d".format(finalNum)
                        }
                        isFocused = st.isFocused
                    }
            )
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSecondary
            )
        }

        TextButton(
            onClick = {
                val next = if (value >= maxVal) minVal else value + 1
                textInput = "%02d".format(next)
                onChange(next)
            },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(30.dp)
        ) {
            Text("+", fontSize = 18.sp, color = ForgetBlueDark)
        }
    }
}

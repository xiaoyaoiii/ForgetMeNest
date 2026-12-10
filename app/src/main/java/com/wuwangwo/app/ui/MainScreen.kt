package com.wuwangwo.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.ui.days.DateCalculatorScreen
import com.wuwangwo.app.ui.days.DayDetailScreen
import com.wuwangwo.app.ui.days.DayEditorScreen
import com.wuwangwo.app.ui.days.DaysTabScreen
import com.wuwangwo.app.ui.days.FestivalLibraryScreen
import com.wuwangwo.app.ui.memo.MemoEditorScreen
import com.wuwangwo.app.ui.memo.MemoTabScreen
import com.wuwangwo.app.ui.quote.QuoteBoxScreen
import com.wuwangwo.app.ui.quote.QuoteEditorDialog
import com.wuwangwo.app.ui.settings.SettingsScreen
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.ForgetBlueSoft
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline

data class ExternalLaunchRequest(
    val nonce: Long = System.currentTimeMillis(),
    val quickType: String? = null, // memo, day, quote
    val openType: String? = null,  // memo, day
    val targetId: Long = -1L
)

private sealed interface SubRoute {
    data object None : SubRoute
    data class MemoEditor(val memoId: Long?) : SubRoute
    data object QuoteBox : SubRoute
    data class DayDetail(val eventId: Long) : SubRoute
    data class DayEditor(val eventId: Long?, val defaultBookId: Long?) : SubRoute
    data object DateCalculator : SubRoute
    data object FestivalLibrary : SubRoute
    data object Settings : SubRoute
}

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    launchRequest: ExternalLaunchRequest?,
    onConsumeLaunchRequest: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf("MEMO") }
    var hasAppliedInitialTab by rememberSaveable { mutableStateOf(false) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var showQuickQuoteDialog by remember { mutableStateOf(false) }

    // 首次加载完用户偏好后定位默认首页
    LaunchedEffect(state.isReady, state.prefs.defaultTab) {
        if (state.isReady && !hasAppliedInitialTab) {
            currentTab = state.prefs.defaultTab
            hasAppliedInitialTab = true
        }
    }

    // 处理桌面小组件 / 快捷方式 / 通知栏点击跳转
    LaunchedEffect(launchRequest, state.isReady) {
        val req = launchRequest ?: return@LaunchedEffect
        if (!state.isReady) return@LaunchedEffect
        when (req.quickType) {
            "memo" -> {
                currentTab = "MEMO"
                subRoute = SubRoute.MemoEditor(null)
            }
            "day" -> {
                currentTab = "DAYS"
                subRoute = SubRoute.DayEditor(null, null)
            }
            "quote" -> {
                currentTab = "MEMO"
                showQuickQuoteDialog = true
            }
        }
        when (req.openType) {
            "memo" -> {
                currentTab = "MEMO"
                if (req.targetId > 0) subRoute = SubRoute.MemoEditor(req.targetId)
            }
            "day" -> {
                currentTab = "DAYS"
                if (req.targetId > 0) subRoute = SubRoute.DayDetail(req.targetId)
            }
        }
        onConsumeLaunchRequest()
    }

    // 子页面路由优先渲染
    when (val route = subRoute) {
        is SubRoute.MemoEditor -> {
            val existing = route.memoId?.let { id -> state.memos.firstOrNull { it.id == id } }
            MemoEditorScreen(
                initialMemo = existing,
                onBack = { subRoute = SubRoute.None },
                onSave = { viewModel.saveMemo(it) },
                onDelete = { viewModel.deleteMemo(it) }
            )
            return
        }

        SubRoute.QuoteBox -> {
            BackHandler { subRoute = SubRoute.None }
            QuoteBoxScreen(
                quotes = state.quotes,
                prefs = state.prefs,
                onBack = { subRoute = SubRoute.None },
                onSaveQuote = { viewModel.saveQuote(it) },
                onDeleteQuote = { viewModel.deleteQuote(it) },
                onToggleFavorite = { viewModel.toggleQuoteFavorite(it) },
                onPinQuoteToHome = { viewModel.setPinnedQuoteId(it) },
                onSetStarredOnlyCarousel = { viewModel.setQuoteStarredOnly(it) }
            )
            return
        }

        is SubRoute.DayDetail -> {
            BackHandler { subRoute = SubRoute.None }
            val ev = state.dayEvents.firstOrNull { it.id == route.eventId }
            if (ev == null) {
                subRoute = SubRoute.None
            } else {
                val bookName = state.dayBooks.firstOrNull { it.id == ev.bookId }?.name ?: "生活"
                DayDetailScreen(
                    event = ev,
                    bookName = bookName,
                    onBack = { subRoute = SubRoute.None },
                    onEdit = { subRoute = SubRoute.DayEditor(ev.id, ev.bookId) },
                    onDelete = {
                        viewModel.deleteDayEvent(ev)
                        subRoute = SubRoute.None
                    }
                )
            }
            return
        }

        is SubRoute.DayEditor -> {
            BackHandler { subRoute = SubRoute.None }
            val existing = route.eventId?.let { id -> state.dayEvents.firstOrNull { it.id == id } }
            DayEditorScreen(
                initialEvent = existing,
                books = state.dayBooks,
                defaultBookId = route.defaultBookId,
                onBack = {
                    if (existing != null) subRoute = SubRoute.DayDetail(existing.id)
                    else subRoute = SubRoute.None
                },
                onSave = { viewModel.saveDayEvent(it) }
            )
            return
        }

        SubRoute.DateCalculator -> {
            BackHandler { subRoute = SubRoute.None }
            DateCalculatorScreen(onBack = { subRoute = SubRoute.None })
            return
        }

        SubRoute.FestivalLibrary -> {
            BackHandler { subRoute = SubRoute.None }
            FestivalLibraryScreen(
                existingEvents = state.dayEvents,
                onBack = { subRoute = SubRoute.None },
                onImportFestival = { viewModel.importPresetFestival(it) }
            )
            return
        }

        SubRoute.Settings -> {
            BackHandler { subRoute = SubRoute.None }
            SettingsScreen(
                prefs = state.prefs,
                memoCount = state.memos.size,
                dayCount = state.dayEvents.size,
                quoteCount = state.quotes.size,
                onBack = { subRoute = SubRoute.None },
                onOpenQuoteBox = { subRoute = SubRoute.QuoteBox },
                onChangeDefaultTab = { viewModel.setDefaultTab(it) }
            )
            return
        }

        SubRoute.None -> Unit
    }

    // 主界面：极简双 Tab 底栏 + 悬浮新建按钮
    Scaffold(
        containerColor = CreamBg,
        floatingActionButton = {
            val isDays = currentTab == "DAYS"
            ExtendedFloatingActionButton(
                onClick = {
                    if (isDays) {
                        subRoute = SubRoute.DayEditor(null, null)
                    } else {
                        subRoute = SubRoute.MemoEditor(null)
                    }
                },
                containerColor = if (isDays) WarmApricot else ForgetBlue,
                contentColor = CardWhite,
                shape = RoundedCornerShape(50),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isDays) "记日子" else "记备忘",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        bottomBar = {
            CartoonBottomBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            if (currentTab == "DAYS") {
                DaysTabScreen(
                    books = state.dayBooks,
                    events = state.dayEvents,
                    isGridMode = state.prefs.dayGridMode,
                    onToggleGridMode = { viewModel.toggleDayGridMode() },
                    onOpenSettings = { subRoute = SubRoute.Settings },
                    onOpenDayDetail = { subRoute = SubRoute.DayDetail(it.id) },
                    onOpenDayEditor = { ev, bookId -> subRoute = SubRoute.DayEditor(ev?.id, bookId) },
                    onOpenCalculator = { subRoute = SubRoute.DateCalculator },
                    onOpenFestivalLibrary = { subRoute = SubRoute.FestivalLibrary },
                    onSaveBook = { viewModel.saveDayBook(it) },
                    onDeleteBook = { viewModel.deleteDayBook(it) },
                    onTogglePin = { viewModel.toggleDayPin(it) },
                    onToggleHidden = { viewModel.toggleDayHidden(it) },
                    onToggleArchive = { viewModel.toggleDayArchive(it) },
                    onDeleteEvent = { viewModel.deleteDayEvent(it) }
                )
            } else {
                MemoTabScreen(
                    memos = state.memos,
                    bannerQuote = state.bannerQuote,
                    isQuoteLocked = state.isQuoteLocked,
                    isGridMode = state.prefs.memoGridMode,
                    onToggleGridMode = { viewModel.toggleMemoGridMode() },
                    onOpenSettings = { subRoute = SubRoute.Settings },
                    onOpenQuoteBox = { subRoute = SubRoute.QuoteBox },
                    onShuffleQuote = { viewModel.shuffleBannerQuote() },
                    onQuickAddQuote = { showQuickQuoteDialog = true },
                    onOpenMemoEditor = { memo -> subRoute = SubRoute.MemoEditor(memo?.id) },
                    onToggleChecklistItem = { memo, itemId -> viewModel.toggleMemoChecklistItem(memo, itemId) },
                    onTogglePin = { viewModel.toggleMemoPin(it) },
                    onToggleArchive = { viewModel.toggleMemoArchive(it) },
                    onToggleHidden = { viewModel.toggleMemoHidden(it) },
                    onConvertToQuote = { memo ->
                        val text = memo.content.ifBlank { memo.title }.trim()
                        if (text.isNotEmpty()) {
                            viewModel.saveQuote(
                                QuoteEntity(
                                    content = text,
                                    source = if (memo.content.isNotBlank() && memo.title.isNotBlank()) memo.title else ""
                                )
                            )
                            Toast.makeText(context, "已摘录进「拾句盒」", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteMemo = { viewModel.deleteMemo(it) }
                )
            }
        }
    }

    if (showQuickQuoteDialog) {
        QuoteEditorDialog(
            initial = null,
            onDismiss = { showQuickQuoteDialog = false },
            onConfirm = { quote ->
                viewModel.saveQuote(quote)
                showQuickQuoteDialog = false
                Toast.makeText(context, "已收进「拾句盒」", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun CartoonBottomBar(
    currentTab: String,
    onSelectTab: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardWhite)
            .border(width = 1.dp, color = WarmOutline)
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BottomTabPill(
                title = "备忘",
                icon = Icons.Outlined.EditNote,
                selected = currentTab == "MEMO",
                activeBg = ForgetBlueSoft,
                activeFg = ForgetBlueDark,
                onClick = { onSelectTab("MEMO") },
                modifier = Modifier.weight(1f)
            )
            BottomTabPill(
                title = "日子",
                icon = Icons.Outlined.CalendarMonth,
                selected = currentTab == "DAYS",
                activeBg = WarmApricotSoft,
                activeFg = WarmApricotDark,
                onClick = { onSelectTab("DAYS") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomTabPill(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) activeFg else InkSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeFg else InkSecondary
        )
    }
}

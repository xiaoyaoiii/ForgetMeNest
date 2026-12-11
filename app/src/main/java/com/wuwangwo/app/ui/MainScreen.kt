package com.wuwangwo.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.wuwangwo.app.ui.mine.MineTabScreen
import com.wuwangwo.app.ui.quote.QuoteBoxScreen
import com.wuwangwo.app.ui.quote.QuoteEditorDialog
import com.wuwangwo.app.ui.widget.WidgetStudioScreen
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
    data object WidgetStudio : SubRoute
}

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    launchRequest: ExternalLaunchRequest?,
    onConsumeLaunchRequest: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf("MEMO") } // MEMO(随记), DAYS(时光), MINE(我的)
    var hasAppliedInitialTab by rememberSaveable { mutableStateOf(false) }
    var selectedDayBookId by rememberSaveable { mutableLongStateOf(-1L) } // -1=全部, -2=隐藏, -3=归档, >0=具体时光本
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var showQuickQuoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.isReady, state.prefs.defaultTab) {
        if (state.isReady && !hasAppliedInitialTab) {
            currentTab = state.prefs.defaultTab
            hasAppliedInitialTab = true
        }
    }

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
            "memo_tab" -> {
                currentTab = "MEMO"
                subRoute = SubRoute.None
            }
            "day" -> {
                currentTab = "DAYS"
                if (req.targetId > 0) subRoute = SubRoute.DayDetail(req.targetId)
            }
            "day_tab" -> {
                currentTab = "DAYS"
                subRoute = SubRoute.None
            }
            "quote" -> {
                currentTab = "MEMO"
                subRoute = SubRoute.QuoteBox
            }
        }
        onConsumeLaunchRequest()
    }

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

        SubRoute.WidgetStudio -> {
            WidgetStudioScreen(onBack = { subRoute = SubRoute.None })
            return
        }

        SubRoute.None -> Unit
    }

    Scaffold(
        containerColor = CreamBg,
        floatingActionButton = {
            if (currentTab != "MINE") {
                val isDays = currentTab == "DAYS"
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isDays) {
                            val defaultBook = selectedDayBookId.takeIf { it > 0 }
                            subRoute = SubRoute.DayEditor(null, defaultBook)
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
                        text = if (isDays) "记时光" else "写随记",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        },
        bottomBar = {
            CartoonBottomBar(
                currentTab = currentTab,
                hasUpdateBadge = state.hasUpdateBadge,
                onSelectTab = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                "DAYS" -> {
                    DaysTabScreen(
                        books = state.dayBooks,
                        events = state.dayEvents,
                        selectedBookId = selectedDayBookId,
                        onClearBookFilter = { selectedDayBookId = -1L },
                        isGridMode = state.prefs.dayGridMode,
                        onToggleGridMode = { viewModel.toggleDayGridMode() },
                        onOpenDayDetail = { subRoute = SubRoute.DayDetail(it.id) },
                        onOpenDayEditor = { ev, bookId -> subRoute = SubRoute.DayEditor(ev?.id, bookId) },
                        onTogglePin = { viewModel.toggleDayPin(it) },
                        onReorderPinned = { viewModel.reorderPinnedDayEvents(it) },
                        onReorderUnpinned = { viewModel.reorderUnpinnedDayEvents(it) },
                        onToggleHidden = { viewModel.toggleDayHidden(it) },
                        onToggleArchive = { viewModel.toggleDayArchive(it) },
                        onDeleteEvent = { viewModel.deleteDayEvent(it) }
                    )
                }

                "MINE" -> {
                    MineTabScreen(
                        prefs = state.prefs,
                        memos = state.memos,
                        dayBooks = state.dayBooks,
                        dayEvents = state.dayEvents,
                        quotes = state.quotes,
                        hasUpdateBadge = state.hasUpdateBadge,
                        selectedDayBookId = selectedDayBookId,
                        onJumpToMemos = { currentTab = "MEMO" },
                        onJumpToDaysWithFilter = { bookId ->
                            selectedDayBookId = bookId
                            currentTab = "DAYS"
                        },
                        onOpenQuoteBox = { subRoute = SubRoute.QuoteBox },
                        onOpenCalculator = { subRoute = SubRoute.DateCalculator },
                        onOpenFestivalLibrary = { subRoute = SubRoute.FestivalLibrary },
                        onOpenWidgetStudio = { subRoute = SubRoute.WidgetStudio },
                        onSaveDayBook = { viewModel.saveDayBook(it) },
                        onDeleteDayBook = { target ->
                            if (selectedDayBookId == target.id) selectedDayBookId = -1L
                            viewModel.deleteDayBook(target)
                        },
                        onUpdateProfile = { nick, bio -> viewModel.updateProfile(nick, bio) },
                        onSetAvatarSpec = { viewModel.setAvatarSpec(it) },
                        onSetShowQuoteSlip = { viewModel.setShowQuoteSlip(it) },
                        onSetFontStyle = { viewModel.setFontStyle(it) },
                        onSetFontScale = { viewModel.setFontScale(it) },
                        onSetCustomFont = { path, name -> viewModel.setCustomFont(path, name) },
                        onClearCustomFont = { viewModel.clearCustomFont() },
                        onChangeDefaultTab = { viewModel.setDefaultTab(it) },
                        onSetPreferMirrorFirst = { viewModel.setPreferMirrorFirst(it) },
                        onSetDailySilentCheck = { viewModel.setDailySilentUpdateCheck(it) },
                        onRecordUpdateResult = { viewModel.recordUpdateResult(it) }
                    )
                }

                else -> {
                    MemoTabScreen(
                        memos = state.memos,
                        bannerQuote = state.bannerQuote,
                        isQuoteLocked = state.isQuoteLocked,
                        showQuoteSlip = state.prefs.showQuoteSlip,
                        isGridMode = state.prefs.memoGridMode,
                        onToggleGridMode = { viewModel.toggleMemoGridMode() },
                        onHideQuoteSlip = {
                            viewModel.setShowQuoteSlip(false)
                            Toast.makeText(
                                context,
                                "已收起小纸条，顶栏保留了书签入口，可在「我的-设置」重开",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onOpenQuoteBox = { subRoute = SubRoute.QuoteBox },
                        onShuffleQuote = { viewModel.shuffleBannerQuote() },
                        onQuickAddQuote = { showQuickQuoteDialog = true },
                        onOpenMemoEditor = { memo -> subRoute = SubRoute.MemoEditor(memo?.id) },
                        onToggleChecklistItem = { memo, itemId -> viewModel.toggleMemoChecklistItem(memo, itemId) },
                        onTogglePin = { viewModel.toggleMemoPin(it) },
                        onReorderPinned = { viewModel.reorderPinnedMemos(it) },
                        onReorderUnpinned = { viewModel.reorderUnpinnedMemos(it) },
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
    hasUpdateBadge: Boolean,
    onSelectTab: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardWhite)
            .border(width = 1.dp, color = WarmOutline)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BottomTabPill(
                title = "随记",
                icon = Icons.Outlined.EditNote,
                selected = currentTab == "MEMO",
                activeBg = ForgetBlueSoft,
                activeFg = ForgetBlueDark,
                showDot = false,
                onClick = { onSelectTab("MEMO") },
                modifier = Modifier.weight(1f)
            )
            BottomTabPill(
                title = "时光",
                icon = Icons.Outlined.CalendarMonth,
                selected = currentTab == "DAYS",
                activeBg = WarmApricotSoft,
                activeFg = WarmApricotDark,
                showDot = false,
                onClick = { onSelectTab("DAYS") },
                modifier = Modifier.weight(1f)
            )
            BottomTabPill(
                title = "我的",
                icon = Icons.Outlined.PersonOutline,
                selected = currentTab == "MINE",
                activeBg = ForgetBlueSoft,
                activeFg = ForgetBlueDark,
                showDot = hasUpdateBadge,
                onClick = { onSelectTab("MINE") },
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
    showDot: Boolean,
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
        Box {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) activeFg else InkSecondary,
                modifier = Modifier.size(21.dp)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-2).dp)
                        .size(6.dp)
                        .background(ForgetBlue, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeFg else InkSecondary
        )
    }
}

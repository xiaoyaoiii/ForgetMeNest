package com.wuwangwo.app.ui.mine

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wuwangwo.app.BuildConfig
import com.wuwangwo.app.data.AppFontScale
import com.wuwangwo.app.data.AppFontStyle
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.ui.components.AddDayBookCoverCard
import com.wuwangwo.app.ui.components.AvatarHelper
import com.wuwangwo.app.ui.components.CartoonPillChip
import com.wuwangwo.app.ui.components.CozyNestIllustration
import com.wuwangwo.app.ui.components.DayBookCoverCard
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.components.UserAvatarView
import com.wuwangwo.app.ui.days.DayBookEditorDialog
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
import com.wuwangwo.app.util.ApkAutoUpdater
import com.wuwangwo.app.util.ApkDownloadProgress
import com.wuwangwo.app.util.BackupManager
import com.wuwangwo.app.util.CustomFontManager
import com.wuwangwo.app.util.GitHubUpdateChecker
import com.wuwangwo.app.util.GitHubVersionInfo
import com.wuwangwo.app.widget.DayAppWidgetProvider
import com.wuwangwo.app.widget.MemoAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

@Composable
fun MineTabScreen(
    prefs: UserPrefs,
    memos: List<MemoEntity>,
    dayBooks: List<DayBookEntity>,
    dayEvents: List<DayEventEntity>,
    quotes: List<QuoteEntity>,
    hasUpdateBadge: Boolean,
    selectedDayBookId: Long,
    onJumpToMemos: () -> Unit,
    onJumpToDaysWithFilter: (Long) -> Unit,
    onOpenQuoteBox: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenFestivalLibrary: () -> Unit,
    onSaveDayBook: (DayBookEntity) -> Unit,
    onDeleteDayBook: (DayBookEntity) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSetAvatarSpec: (String) -> Unit,
    onSetShowQuoteSlip: (Boolean) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetCustomFont: (String, String) -> Unit,
    onClearCustomFont: () -> Unit,
    onChangeDefaultTab: (String) -> Unit,
    onSetPreferMirrorFirst: (Boolean) -> Unit,
    onSetDailySilentCheck: (Boolean) -> Unit,
    onRecordUpdateResult: (String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSettingsSubPage by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<DayBookEntity?>(null) }
    var showBookDialog by remember { mutableStateOf(false) }

    // 备份恢复状态
    var isBackupBusy by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    // GitHub 在线检测与应用内覆盖更新状态
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfoDialog by remember { mutableStateOf<GitHubVersionInfo?>(null) }
    var updateErrorDialog by remember { mutableStateOf<String?>(null) }
    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<ApkDownloadProgress?>(null) }
    var downloadErrorText by remember { mutableStateOf<String?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallApkFile by remember { mutableStateOf<File?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val targetApk = pendingInstallApkFile
        if (targetApk != null && targetApk.exists() && ApkAutoUpdater.canRequestPackageInstalls(context)) {
            pendingInstallApkFile = null
            ApkAutoUpdater.launchSystemOverlayInstaller(context, targetApk).onFailure { err ->
                Toast.makeText(context, "拉起安装器失败：${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun triggerOverlayInstall(apkFile: File) {
        if (ApkAutoUpdater.canRequestPackageInstalls(context)) {
            ApkAutoUpdater.launchSystemOverlayInstaller(context, apkFile).onFailure { err ->
                Toast.makeText(context, "无法拉起系统安装界面：${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        } else {
            pendingInstallApkFile = apkFile
            Toast.makeText(
                context,
                "首次应用内更新请开启「允许来自此来源的应用」，返回后将自动继续覆盖安装",
                Toast.LENGTH_LONG
            ).show()
            unknownSourcesLauncher.launch(ApkAutoUpdater.buildManageUnknownAppSourcesIntent(context))
        }
    }

    fun startApkDownload(info: GitHubVersionInfo, useMirrorFirst: Boolean) {
        val url = info.apkDownloadUrl
        if (url.isNullOrBlank()) {
            downloadErrorText = "该版本暂未找到可下载的 APK 直链，可点击跳转仓库查看"
            return
        }
        downloadJob?.cancel()
        isDownloadingApk = true
        downloadErrorText = null
        downloadProgress = ApkDownloadProgress(
            channelName = if (useMirrorFirst) "正在连接公益加速通道…" else "正在连接 GitHub 官方通道…",
            downloadedBytes = 0L,
            totalBytes = -1L,
            percent = 0
        )
        downloadJob = scope.launch {
            val res = ApkAutoUpdater.downloadAndVerifyApk(
                context = context,
                officialApkUrl = url,
                versionTag = info.latestVersion,
                preferMirrorFirst = useMirrorFirst
            ) { prog ->
                downloadProgress = prog
            }
            isDownloadingApk = false
            res.onSuccess { apkFile ->
                updateInfoDialog = null
                downloadProgress = null
                triggerOverlayInstall(apkFile)
            }.onFailure { err ->
                downloadErrorText = err.message ?: "下载中断，请重试"
            }
        }
    }

    fun triggerVersionCheck() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        scope.launch {
            val res = GitHubUpdateChecker.checkLatestVersion(preferMirrorFirst = prefs.preferMirrorFirst)
            isCheckingUpdate = false
            res.onSuccess { info ->
                onRecordUpdateResult(info.latestVersion)
                downloadErrorText = null
                updateInfoDialog = info
            }.onFailure { err ->
                updateErrorDialog = err.message ?: "连接更新服务器失败"
            }
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            isBackupBusy = true
            scope.launch {
                BackupManager.exportFullZip(context, uri)
                    .onSuccess { stats ->
                        Toast.makeText(
                            context,
                            "备份完成：${stats.memoCount}篇随记、${stats.dayCount}个时光、${stats.quoteCount}句拾句、${stats.imageCount}张图",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "备份失败：${err.message}", Toast.LENGTH_LONG).show()
                    }
                isBackupBusy = false
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    // 二级设置子页面（对齐《轻记》双层结构）
    if (showSettingsSubPage) {
        BackHandler { showSettingsSubPage = false }
        MineSettingsSubScreen(
            prefs = prefs,
            isCheckingUpdate = isCheckingUpdate,
            hasUpdateBadge = hasUpdateBadge,
            onBack = { showSettingsSubPage = false },
            onSetShowQuoteSlip = onSetShowQuoteSlip,
            onSetFontStyle = onSetFontStyle,
            onSetFontScale = onSetFontScale,
            onSetCustomFont = onSetCustomFont,
            onClearCustomFont = onClearCustomFont,
            onChangeDefaultTab = onChangeDefaultTab,
            onSetPreferMirrorFirst = onSetPreferMirrorFirst,
            onSetDailySilentCheck = onSetDailySilentCheck,
            onCheckUpdate = { triggerVersionCheck() }
        )
    } else {
        val activeDays = remember(dayEvents) { dayEvents.filter { !it.isArchived && !it.isHidden } }
        val hiddenDaysCount = remember(dayEvents) { dayEvents.count { it.isHidden && !it.isArchived } }
        val archivedDaysCount = remember(dayEvents) { dayEvents.count { it.isArchived } }
        val activeMemosCount = remember(memos) { memos.count { !it.isArchived } }
        val stayDays = remember(prefs.firstJoinEpochDay) {
            (ChronoUnit.DAYS.between(LocalDate.ofEpochDay(prefs.firstJoinEpochDay), LocalDate.now()) + 1L)
                .coerceAtLeast(1L)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .statusBarsPadding()
        ) {
            // 1. 顶部工具栏（右上角双滑块进二级设置页，有新版带雾蓝小圆点）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgetMeNotFlower(size = 22.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "我的小窝",
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showSettingsSubPage = true }) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "外观与偏好设置",
                            tint = InkPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                        if (hasUpdateBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(7.dp)
                                    .background(ForgetBlue, CircleShape)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // 2. 个人头像 + 昵称 + 入窝天数徽章
                item(key = "profile_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showEditProfileDialog = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatarView(
                            avatarSpec = prefs.avatarSpec,
                            size = 64.dp,
                            onClick = { showEditProfileDialog = true }
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = prefs.userNickname,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .border(1.dp, ForgetBlueBorder, CircleShape)
                                        .clip(CircleShape)
                                        .background(CardWhite)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(ForgetBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = CardWhite,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "入窝 ${stayDays} 天",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ForgetBlueDark
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = prefs.userBio.ifBlank { "把温柔的日常与时光，轻轻收进窝里" },
                                fontSize = 12.5.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(CreamSurfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "编辑资料",
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 3. 小窝收纳统计三格贴纸卡
                item(key = "stats_card") {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(
                                count = activeMemosCount.toString(),
                                label = "随记",
                                onClick = onJumpToMemos,
                                modifier = Modifier.weight(1f)
                            )
                            StatCell(
                                count = activeDays.size.toString(),
                                label = "时光",
                                onClick = { onJumpToDaysWithFilter(-1L) },
                                modifier = Modifier.weight(1f)
                            )
                            StatCell(
                                count = quotes.size.toString(),
                                label = "拾句",
                                highlightApricot = true,
                                onClick = onOpenQuoteBox,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4. 时光本分类封面条（从原「日子」顶部完美收纳进来！）
                item(key = "time_books_section") {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("时光本分类", style = MaterialTheme.typography.titleMedium)
                            Text("点击筛选查看 · 长按编辑", fontSize = 11.5.sp, color = InkMuted)
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            item {
                                DayBookCoverCard(
                                    title = "全部",
                                    count = activeDays.size,
                                    iconKey = "STAR",
                                    accentKey = "BLUE",
                                    selected = selectedDayBookId == -1L,
                                    onClick = { onJumpToDaysWithFilter(-1L) }
                                )
                            }
                            items(dayBooks, key = { it.id }) { book ->
                                val cnt = activeDays.count { it.bookId == book.id }
                                DayBookCoverCard(
                                    title = book.name,
                                    count = cnt,
                                    iconKey = book.iconKey,
                                    accentKey = book.accentKey,
                                    selected = selectedDayBookId == book.id,
                                    onClick = { onJumpToDaysWithFilter(book.id) },
                                    onLongClick = {
                                        editingBook = book
                                        showBookDialog = true
                                    }
                                )
                            }
                            item {
                                AddDayBookCoverCard(
                                    onClick = {
                                        editingBook = null
                                        showBookDialog = true
                                    }
                                )
                            }
                        }

                        if (hiddenDaysCount > 0 || archivedDaysCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hiddenDaysCount > 0) {
                                    CartoonPillChip(
                                        text = "时光隐藏区 ($hiddenDaysCount)",
                                        selected = selectedDayBookId == -2L,
                                        useApricotAccent = true,
                                        leadingIcon = Icons.Outlined.VisibilityOff,
                                        onClick = { onJumpToDaysWithFilter(-2L) }
                                    )
                                }
                                if (archivedDaysCount > 0) {
                                    CartoonPillChip(
                                        text = "已归档时光 ($archivedDaysCount)",
                                        selected = selectedDayBookId == -3L,
                                        leadingIcon = Icons.Outlined.Archive,
                                        onClick = { onJumpToDaysWithFilter(-3L) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. 小窝百宝箱（拾句盒 + 日期计算器 + 中国节日库）
                item(key = "toolbox_card") {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
                    ) {
                        MineEntryRow(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "拾句盒",
                            subtitle = "收藏优美句子、随手批注与微卡通明信片",
                            trailingText = "${quotes.size} 句",
                            iconTint = ForgetBlue,
                            onClick = onOpenQuoteBox
                        )
                        HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                        MineEntryRow(
                            icon = Icons.Outlined.Calculate,
                            title = "日期计算器",
                            subtitle = "两日期相隔天数与前后 N 天公农历推算",
                            iconTint = ForgetBlue,
                            onClick = onOpenCalculator
                        )
                        HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                        MineEntryRow(
                            icon = Icons.Outlined.Celebration,
                            title = "中国常见节日库",
                            subtitle = "19 项公历与农历传统节日一键导入",
                            iconTint = WarmApricotDark,
                            onClick = onOpenFestivalLibrary
                        )
                    }
                }

                // 6. 桌面小组件、本地备份与 GitHub 在线更新
                item(key = "data_and_update_card") {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(15.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Widgets, contentDescription = null, tint = ForgetBlue, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("桌面小组件快捷添加", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val mgr = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, DayAppWidgetProvider::class.java)
                                    if (mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(provider, null, null)
                                    } else {
                                        Toast.makeText(context, "请在手机桌面长按空白处添加「勿忘窝」组件", Toast.LENGTH_LONG).show()
                                    }
                                },
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ 重要时光 2×2", fontSize = 12.sp, color = ForgetBlueDark)
                            }
                            OutlinedButton(
                                onClick = {
                                    val mgr = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, MemoAppWidgetProvider::class.java)
                                    if (mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(provider, null, null)
                                    } else {
                                        Toast.makeText(context, "请在手机桌面长按空白处添加「勿忘窝」组件", Toast.LENGTH_LONG).show()
                                    }
                                },
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ 置顶随记 4×2", fontSize = 12.sp, color = ForgetBlueDark)
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                        Spacer(Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, tint = ForgetBlue, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("本地完整备份与恢复 (.zip 含图片)", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (isBackupBusy) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ForgetBlue, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("正在处理备份包…", fontSize = 12.5.sp, color = ForgetBlueDark)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())
                                        exportZipLauncher.launch("勿忘窝完整备份_$stamp.zip")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                                    shape = RoundedCornerShape(13.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("导出备份", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                    },
                                    shape = RoundedCornerShape(13.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("从备份恢复", fontSize = 12.5.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                        Spacer(Modifier.height(4.dp))

                        // 检查 GitHub 在线更新行
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { triggerVersionCheck() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdateAlt,
                                contentDescription = null,
                                tint = ForgetBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("检查版本更新", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                Text(
                                    text = if (prefs.preferMirrorFirst) "默认已开启公益加速通道" else "当前使用 GitHub 官方直连",
                                    fontSize = 11.5.sp,
                                    color = InkSecondary
                                )
                            }
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ForgetBlue, strokeWidth = 2.dp)
                            } else if (hasUpdateBadge && prefs.discoveredRemoteVersion.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(WarmApricotSoft)
                                        .border(1.dp, WarmApricotBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "发现 ${prefs.discoveredRemoteVersion}",
                                        fontSize = 11.5.sp,
                                        color = WarmApricotDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = "当前 ${BuildConfig.VERSION_NAME} ›",
                                    fontSize = 12.5.sp,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 个人资料与头像编辑弹窗
    if (showEditProfileDialog) {
        EditProfileDialog(
            currentNickname = prefs.userNickname,
            currentBio = prefs.userBio,
            currentAvatarSpec = prefs.avatarSpec,
            onDismiss = { showEditProfileDialog = false },
            onSaveProfile = { nick, bio, avatar ->
                onUpdateProfile(nick, bio)
                onSetAvatarSpec(avatar)
                showEditProfileDialog = false
            }
        )
    }

    // 时光本新建/编辑弹窗
    if (showBookDialog) {
        DayBookEditorDialog(
            initial = editingBook,
            onDismiss = { showBookDialog = false },
            onSave = { saved ->
                onSaveDayBook(saved)
                showBookDialog = false
            },
            onDelete = editingBook?.takeIf { !it.isSystemDefault }?.let { target ->
                {
                    onDeleteDayBook(target)
                    showBookDialog = false
                }
            }
        )
    }

    // 备份恢复模式选择弹窗
    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = CreamBg,
            shape = RoundedCornerShape(24.dp),
            title = { Text("选择备份恢复方式") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• 合并导入（推荐）：保留当前手机已有数据，自动去重并导入备份中的新记录与图片。", fontSize = 13.sp)
                    Text("• 覆盖恢复：清空当前本地数据，完全还原为该备份包状态。", fontSize = 13.sp, color = InkSecondary)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            val target = uri
                            pendingRestoreUri = null
                            isBackupBusy = true
                            scope.launch {
                                BackupManager.importFullZip(context, target, overwriteExisting = true)
                                    .onSuccess { stats ->
                                        Toast.makeText(context, "覆盖恢复完成（${stats.memoCount}篇随记/${stats.dayCount}个时光/${stats.quoteCount}句拾句）", Toast.LENGTH_LONG).show()
                                    }
                                    .onFailure { Toast.makeText(context, "恢复失败：${it.message}", Toast.LENGTH_LONG).show() }
                                isBackupBusy = false
                            }
                        }
                    ) {
                        Text("覆盖恢复", color = DangerRed, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                        onClick = {
                            val target = uri
                            pendingRestoreUri = null
                            isBackupBusy = true
                            scope.launch {
                                BackupManager.importFullZip(context, target, overwriteExisting = false)
                                    .onSuccess { stats ->
                                        Toast.makeText(context, "合并导入完成（解析 ${stats.memoCount}篇随记/${stats.dayCount}个时光/${stats.quoteCount}句拾句）", Toast.LENGTH_LONG).show()
                                    }
                                    .onFailure { Toast.makeText(context, "导入失败：${it.message}", Toast.LENGTH_LONG).show() }
                                isBackupBusy = false
                            }
                        }
                    ) {
                        Text("合并导入")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("取消", color = InkSecondary)
                }
            }
        )
    }

    // GitHub 版本更新与应用内加速下载弹窗
    updateInfoDialog?.let { info ->
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingApk) updateInfoDialog = null
            },
            containerColor = CreamBg,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ForgetMeNotFlower(size = 19.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (info.hasNewerVersion) "发现新版本 ${info.latestVersion}" else "已是最新版本",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "当前版本：${info.currentVersion}  ·  最新版本：${info.latestVersion}\n检测通道：${info.checkedViaChannel}",
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardWhite)
                            .border(1.dp, WarmOutline, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = info.releaseNotes,
                            fontSize = 13.sp,
                            color = InkPrimary,
                            lineHeight = 20.sp
                        )
                    }

                    if (isDownloadingApk) {
                        val prog = downloadProgress
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${prog?.channelName ?: "正在下载"} " +
                                if ((prog?.percent ?: -1) >= 0) "${prog?.percent}%" else "",
                            fontSize = 12.sp,
                            color = ForgetBlueDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        if ((prog?.percent ?: -1) >= 0) {
                            LinearProgressIndicator(
                                progress = { (prog!!.percent / 100f).coerceIn(0f, 1f) },
                                color = ForgetBlue,
                                trackColor = ForgetBlueSoft,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                        } else {
                            LinearProgressIndicator(
                                color = ForgetBlue,
                                trackColor = ForgetBlueSoft,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    if (!downloadErrorText.isNullOrBlank()) {
                        Text(
                            text = downloadErrorText!!,
                            fontSize = 12.sp,
                            color = DangerRed
                        )
                    }
                }
            },
            confirmButton = {
                if (isDownloadingApk) {
                    TextButton(onClick = {
                        downloadJob?.cancel()
                        isDownloadingApk = false
                        downloadProgress = null
                    }) {
                        Text("取消下载", color = DangerRed)
                    }
                } else if (info.hasNewerVersion && !info.apkDownloadUrl.isNullOrBlank()) {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                        onClick = { startApkDownload(info, useMirrorFirst = prefs.preferMirrorFirst) }
                    ) {
                        Text(if (prefs.preferMirrorFirst) "加速下载并覆盖更新" else "立即下载覆盖更新")
                    }
                } else {
                    TextButton(onClick = { updateInfoDialog = null }) {
                        Text("知道了", color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isDownloadingApk) {
                    Row {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlPageUrl)))
                            }
                        }) {
                            Text("打开 GitHub", color = InkSecondary)
                        }
                        if (info.hasNewerVersion) {
                            TextButton(onClick = { updateInfoDialog = null }) {
                                Text("稍后", color = InkSecondary)
                            }
                        }
                    }
                }
            }
        )
    }

    updateErrorDialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { updateErrorDialog = null },
            containerColor = CreamBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("检查更新提示") },
            text = { Text(msg, fontSize = 13.5.sp, color = InkPrimary) },
            confirmButton = {
                TextButton(onClick = { updateErrorDialog = null }) {
                    Text("确定", color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    updateErrorDialog = null
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.RELEASES_WEB_URL)))
                    }
                }) {
                    Text("打开仓库网页", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatCell(
    count: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightApricot: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlightApricot) WarmApricotDark else ForgetBlueDark
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = InkSecondary
        )
    }
}

@Composable
private fun MineEntryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (iconTint == WarmApricotDark) WarmApricotSoft else ForgetBlueSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!trailingText.isNullOrBlank()) {
            Text(trailingText, fontSize = 12.5.sp, color = ForgetBlueDark, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = InkMuted, modifier = Modifier.size(18.dp))
    }
}

/**
 * 编辑个人头像、昵称与个性签名弹窗
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    currentNickname: String,
    currentBio: String,
    currentAvatarSpec: String,
    onDismiss: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nickname by remember { mutableStateOf(currentNickname) }
    var bio by remember { mutableStateOf(currentBio) }
    var avatarSpec by remember { mutableStateOf(currentAvatarSpec) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    AvatarHelper.copyAndCropGalleryAvatar(context, uri)
                }
                if (saved != null) {
                    avatarSpec = saved
                } else {
                    Toast.makeText(context, "读取头像图片失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        shape = RoundedCornerShape(24.dp),
        title = { Text("编辑小窝名片") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                UserAvatarView(avatarSpec = avatarSpec, size = 72.dp, selectedRing = true)

                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("从手机相册选择头像", fontSize = 12.5.sp, color = ForgetBlueDark)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AvatarHelper.presetAvatars.forEach { preset ->
                        val spec = "PRESET:${preset.index}"
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            UserAvatarView(
                                avatarSpec = spec,
                                size = 44.dp,
                                selectedRing = avatarSpec == spec,
                                onClick = { avatarSpec = spec }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(preset.label, fontSize = 10.5.sp, color = InkSecondary)
                        }
                    }
                }

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it.take(18) },
                    label = { Text("小窝昵称") },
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

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(40) },
                    label = { Text("个性签名") },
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
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                onClick = { onSaveProfile(nickname, bio, avatarSpec) }
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = InkSecondary)
            }
        }
    )
}

/**
 * 二级设置页：拾句小纸条显隐、字体风格 + 本地 .ttf/.otf 导入 + 全局字号、启动页、公益加速通道与关于
 */
@Composable
private fun MineSettingsSubScreen(
    prefs: UserPrefs,
    isCheckingUpdate: Boolean,
    hasUpdateBadge: Boolean,
    onBack: () -> Unit,
    onSetShowQuoteSlip: (Boolean) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetCustomFont: (String, String) -> Unit,
    onClearCustomFont: () -> Unit,
    onChangeDefaultTab: (String) -> Unit,
    onSetPreferMirrorFirst: (Boolean) -> Unit,
    onSetDailySilentCheck: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                CustomFontManager.importFontFromUri(context, uri)
                    .onSuccess { imported ->
                        onSetCustomFont(imported.filePath, imported.displayName)
                        Toast.makeText(context, "已启用字体「${imported.displayName}」", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, err.message ?: "导入字体失败", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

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
            Text("外观、字体与系统设置", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 拾句小纸条显隐与默认启动页
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text("首页与外观偏好", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("在「随记」顶部显示拾句小纸条", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("关闭后列表更紧凑，随记顶栏会自动保留一个小书签入口", fontSize = 11.5.sp, color = InkSecondary)
                    }
                    Switch(
                        checked = prefs.showQuoteSlip,
                        onCheckedChange = onSetShowQuoteSlip,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = ForgetBlue
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(12.dp))

                Text("打开 App 默认进入", fontSize = 12.5.sp, color = InkSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(CreamSurfaceSubtle)
                        .padding(4.dp)
                ) {
                    listOf(
                        "MEMO" to "随记",
                        "DAYS" to "时光"
                    ).forEach { (tabCode, label) ->
                        val active = prefs.defaultTab == tabCode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ForgetBlue else Color.Transparent)
                                .clickable { onChangeDefaultTab(tabCode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) CardWhite else InkSecondary
                            )
                        }
                    }
                }
            }

            // 2. 字体风格、自定义 .ttf/.otf 导入与字号大小
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FontDownload, contentDescription = null, tint = ForgetBlue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("字体风格与字号大小", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "全局页面与「拾句明信片」导出图片均会自动同步所选字体。",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
                Spacer(Modifier.height(10.dp))

                listOf(AppFontStyle.SANS, AppFontStyle.SERIF, AppFontStyle.MONO).forEach { style ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetFontStyle(style) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.fontStyle == style,
                            onClick = { onSetFontStyle(style) },
                            colors = RadioButtonDefaults.colors(selectedColor = ForgetBlue)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(style.desc, fontSize = 11.5.sp, color = InkSecondary)
                        }
                    }
                }

                // 自定义字体行
                if (prefs.customFontPath.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ForgetBlueSoft.copy(alpha = 0.6f))
                            .clickable { onSetFontStyle(AppFontStyle.CUSTOM) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.fontStyle == AppFontStyle.CUSTOM,
                            onClick = { onSetFontStyle(AppFontStyle.CUSTOM) },
                            colors = RadioButtonDefaults.colors(selectedColor = ForgetBlue)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("自定义：${prefs.customFontName.ifBlank { "本地字体" }}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ForgetBlueDark)
                            Text("已导入手机本地字体文件", fontSize = 11.5.sp, color = InkSecondary)
                        }
                        TextButton(onClick = {
                            CustomFontManager.deleteAllCustomFonts(context)
                            onClearCustomFont()
                        }) {
                            Text("移除", fontSize = 12.sp, color = DangerRed)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-opentype", "application/octet-stream", "*/*"))
                    },
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (prefs.customFontPath.isBlank()) "+ 从手机导入 .ttf / .otf 自定义字体" else "更换本地 .ttf / .otf 字体文件",
                        fontSize = 12.5.sp,
                        color = ForgetBlueDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(12.dp))

                Text("全局字号缩放", fontSize = 12.5.sp, color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontScale.entries.forEach { scale ->
                        CartoonPillChip(
                            text = scale.title,
                            selected = prefs.fontScale == scale,
                            onClick = { onSetFontScale(scale) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. 在线更新加速通道与通知权限
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text("更新通道与系统提醒", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("默认优先使用公益加速通道", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("检测更新与下载 APK 时优先走国内公益镜像加速，失败自动切换官方直连", fontSize = 11.5.sp, color = InkSecondary)
                    }
                    Switch(
                        checked = prefs.preferMirrorFirst,
                        onCheckedChange = onSetPreferMirrorFirst,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = ForgetBlue
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("每日自动静默检测新版本", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("发现更新时仅在设置图标亮起小蓝点，不弹窗打扰", fontSize = 11.5.sp, color = InkSecondary)
                    }
                    Switch(
                        checked = prefs.dailySilentUpdateCheck,
                        onCheckedChange = onSetDailySilentCheck,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = ForgetBlue
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("系统提醒通知权限", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (hasNotifPermission) "已开启（随记与重要时光可正常准时提醒）" else "尚未开启，点击右侧授权",
                            fontSize = 11.5.sp,
                            color = if (hasNotifPermission) ForgetBlueDark else WarmApricotDark
                        )
                    }
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("开启", fontSize = 12.sp)
                        }
                    }
                }
            }

            // 4. 关于与 GitHub 开源仓库
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ForgetBlueBorder,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CozyNestIllustration(size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("勿忘窝 · ForgetMeNest", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Text("版本 ${BuildConfig.VERSION_NAME} · 纯本地离线隐私保护", fontSize = 12.sp, color = InkSecondary)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = !isCheckingUpdate,
                        onClick = onCheckUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when {
                                isCheckingUpdate -> "检测中…"
                                hasUpdateBadge -> "更新新版本"
                                else -> "检查更新"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdateChecker.REPO_WEB_URL)))
                            }
                        },
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("GitHub 仓库", fontSize = 12.5.sp, color = ForgetBlueDark)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

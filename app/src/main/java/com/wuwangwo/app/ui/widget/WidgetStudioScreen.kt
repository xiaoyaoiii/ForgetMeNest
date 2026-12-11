package com.wuwangwo.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.ViewTreeObserver
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.StickerCard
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
import com.wuwangwo.app.widget.CustomWidgetSpec
import com.wuwangwo.app.widget.WidgetBgPreset
import com.wuwangwo.app.widget.WidgetCanvasRenderer
import com.wuwangwo.app.widget.WidgetDataSnapshot
import com.wuwangwo.app.widget.WidgetLayoutMode
import com.wuwangwo.app.widget.WidgetModuleType
import com.wuwangwo.app.widget.WidgetSizeType
import com.wuwangwo.app.widget.WidgetSlotConfig
import com.wuwangwo.app.widget.WidgetStore
import com.wuwangwo.app.widget.WidgetStudioPayload
import com.wuwangwo.app.widget.WidgetTopDecor
import com.wuwangwo.app.widget.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun WidgetStudioScreen(
    configAppWidgetId: Int? = null,
    initialSizeHint: WidgetSizeType = WidgetSizeType.SMALL_2X2,
    onBack: () -> Unit,
    onConfigConfirmed: ((Int, CustomWidgetSpec) -> Unit)? = null
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf(WidgetDataSnapshot()) }
    var payload by remember { mutableStateOf(WidgetStudioPayload(templates = WidgetStore.defaultPresetTemplates())) }
    var installedWidgets by remember { mutableStateOf<List<Pair<Int, WidgetSizeType>>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }

    // 编辑态：draftSpec != null 表示进入 1:1 实时画布编辑器
    var editingSpec by remember { mutableStateOf<CustomWidgetSpec?>(null) }
    var editingLiveWidgetId by remember { mutableStateOf<Int?>(null) }
    var isEditingExistingTemplate by remember { mutableStateOf(false) }

    var showHelpDialog by remember { mutableStateOf(false) }
    var showPinPermissionBanner by remember { mutableStateOf(false) }
    var jumpedToPermissionSettings by remember { mutableStateOf(false) }

    suspend fun reloadStudioState() {
        snapshot = WidgetUpdater.loadDataSnapshot(context)
        installedWidgets = WidgetUpdater.getAllInstalledWidgetIds(context)
        WidgetStore.pruneInactiveBindings(context, installedWidgets.map { it.first }.toSet())
        payload = WidgetStore.load(context)
    }

    // 从系统桌面添加弹窗或系统权限设置页返回时，自动同步最新生效小组件列表并收起已失效的权限提醒
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && isLoaded) {
                scope.launch {
                    val prevCount = installedWidgets.size
                    reloadStudioState()
                    if (installedWidgets.size > prevCount || jumpedToPermissionSettings) {
                        showPinPermissionBanner = false
                        jumpedToPermissionSettings = false
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(configAppWidgetId) {
        reloadStudioState()
        if (configAppWidgetId != null) {
            // 若桌面已存在该 widgetId 绑定（说明用户是在手机桌面长按小组件点了「编辑」），直接跳进 1:1 编辑器！
            val bound = payload.activeBindings[configAppWidgetId]
            if (bound != null) {
                editingLiveWidgetId = configAppWidgetId
                isEditingExistingTemplate = false
                editingSpec = bound.copy(sizeType = initialSizeHint.code)
            }
        }
        isLoaded = true
    }

    fun requestPinToLauncher(spec: CustomWidgetSpec) {
        scope.launch {
            WidgetStore.saveTemplate(context, spec)
            WidgetStore.setPendingPinSpec(context, spec)
            reloadStudioState()

            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) {
                Toast.makeText(
                    context,
                    "已存入方案库！当前系统桌面不支持应用内直推，请回桌面双指捏合添加「勿忘窝」一键套用",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            val sizeType = WidgetSizeType.fromCode(spec.sizeType)
            val providerCls = WidgetUpdater.providerClassForSize(sizeType)
            val providerComp = ComponentName(context, providerCls)

            val pinStartMs = System.currentTimeMillis()
            val countBefore = WidgetUpdater.getAllInstalledWidgetIds(context).size
            var systemDialogTookFocus = false

            val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (!hasFocus) systemDialogTookFocus = true
            }
            val lifecycleWatcher = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                    systemDialogTookFocus = true
                }
            }

            val vto = hostView.viewTreeObserver
            if (vto.isAlive) vto.addOnWindowFocusChangeListener(focusListener)
            lifecycleOwner.lifecycle.addObserver(lifecycleWatcher)

            val callbackIntent = Intent(context, providerCls).apply {
                action = WidgetUpdater.ACTION_WIDGET_PIN_SUCCESS
                data = Uri.parse("wuwangwo://pin_ok/$pinStartMs")
            }
            val mutabilityFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val successPi = PendingIntent.getBroadcast(
                context,
                0,
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag
            )

            val accepted = try {
                mgr.requestPinAppWidget(providerComp, null, successPi)
            } catch (_: Throwable) {
                false
            }

            if (!accepted) {
                if (hostView.viewTreeObserver.isAlive) {
                    runCatching { hostView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener) }
                }
                lifecycleOwner.lifecycle.removeObserver(lifecycleWatcher)
                showPinPermissionBanner = true
                Toast.makeText(context, "系统未允许直接创建桌面组件，请开启「桌面快捷方式」权限", Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 自动探测 880ms：若权限已开启，系统确认弹窗会立刻接管焦点，或「始终允许」机型会直接完成桌面组件创建
            var confirmedWorking = false
            for (step in 0 until 11) {
                delay(80L)
                val nowInstalled = WidgetUpdater.getAllInstalledWidgetIds(context).size
                val callbackFired = WidgetStore.lastPinSuccessTimestampMs >= pinStartMs
                if (!hostView.hasWindowFocus() || systemDialogTookFocus || callbackFired || nowInstalled > countBefore) {
                    confirmedWorking = true
                    break
                }
            }

            if (hostView.viewTreeObserver.isAlive) {
                runCatching { hostView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener) }
            }
            lifecycleOwner.lifecycle.removeObserver(lifecycleWatcher)

            if (confirmedWorking) {
                // 权限已开启：不弹任何啰嗦提示与权限横幅！若属于免弹窗「始终允许」直接上屏，仅轻提示成功并刷新列表
                showPinPermissionBanner = false
                val nowInstalled = WidgetUpdater.getAllInstalledWidgetIds(context).size
                if (nowInstalled > countBefore || WidgetStore.lastPinSuccessTimestampMs >= pinStartMs) {
                    reloadStudioState()
                    Toast.makeText(context, "已添加到手机桌面", Toast.LENGTH_SHORT).show()
                }
            } else {
                // 850ms 内既无系统弹窗接管焦点、桌面也未新增组件 -> 确认为系统拦截了「桌面快捷方式」权限，此时才展示权限引导！
                showPinPermissionBanner = true
                Toast.makeText(context, "未检测到系统添加弹窗，请开启「桌面快捷方式」权限", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val currentDraft = editingSpec
    if (currentDraft != null) {
        BackHandler {
            if (configAppWidgetId != null && payload.activeBindings[configAppWidgetId] != null && editingLiveWidgetId == configAppWidgetId) {
                onBack()
            } else {
                editingSpec = null
                editingLiveWidgetId = null
            }
        }

        StudioEditorView(
            initialSpec = currentDraft,
            lockedSize = when {
                configAppWidgetId != null -> initialSizeHint
                editingLiveWidgetId != null -> installedWidgets.firstOrNull { it.first == editingLiveWidgetId }?.second
                else -> null
            },
            isLauncherConfigMode = configAppWidgetId != null,
            editingLiveWidgetId = editingLiveWidgetId,
            snapshot = snapshot,
            onExitEditor = {
                if (configAppWidgetId != null && payload.activeBindings[configAppWidgetId] != null) {
                    onBack()
                } else {
                    editingSpec = null
                    editingLiveWidgetId = null
                }
            },
            onSwitchToTemplatePicker = if (configAppWidgetId != null) {
                {
                    editingSpec = null
                }
            } else null,
            onSaveTemplateOnly = { finalSpec ->
                scope.launch {
                    val toSave = if (isEditingExistingTemplate) finalSpec else finalSpec.copy(id = UUID.randomUUID().toString())
                    WidgetStore.saveTemplate(context, toSave)
                    reloadStudioState()
                    editingSpec = null
                    editingLiveWidgetId = null
                    Toast.makeText(context, "已保存至「我的组件方案库」", Toast.LENGTH_SHORT).show()
                }
            },
            onSaveAndApplyDesktop = { finalSpec ->
                if (configAppWidgetId != null && onConfigConfirmed != null) {
                    scope.launch {
                        // 同步更新或存入方案库方便以后复用
                        WidgetStore.saveTemplate(context, finalSpec)
                        onConfigConfirmed(configAppWidgetId, finalSpec)
                    }
                } else if (editingLiveWidgetId != null) {
                    val liveId = editingLiveWidgetId!!
                    scope.launch {
                        WidgetStore.bindWidget(context, liveId, finalSpec)
                        WidgetUpdater.refreshSingleWidget(context, liveId)
                        reloadStudioState()
                        editingSpec = null
                        editingLiveWidgetId = null
                        Toast.makeText(context, "已实时刷新手机桌面上的小组件", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val toPin = if (isEditingExistingTemplate) finalSpec else finalSpec.copy(id = UUID.randomUUID().toString())
                    editingSpec = null
                    editingLiveWidgetId = null
                    requestPinToLauncher(toPin)
                }
            }
        )
        return
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 顶部栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = InkPrimary)
            }
            ForgetMeNotFlower(size = 20.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (configAppWidgetId != null) "选择或定制桌面组件 (${initialSizeHint.label})" else "桌面小组件工坊",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = if (configAppWidgetId != null) "点选下方方案一键上屏，或自由 DIY 新样式" else "自由双拼 · 相册底图 · 桌面长按可随时重编",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }
            TextButton(onClick = { showHelpDialog = true }) {
                Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("添加指南", fontSize = 12.5.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
            }
        }

        if (!isLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("正在唤醒小组件画布…", color = InkSecondary, fontSize = 13.5.sp)
            }
            return@Column
        }

        val sortedTemplates = remember(payload.templates, configAppWidgetId, initialSizeHint) {
            if (configAppWidgetId == null) {
                payload.templates
            } else {
                payload.templates.sortedByDescending { it.sizeType == initialSizeHint.code }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 国产系统「桌面快捷方式」权限友好提示条
            if (showPinPermissionBanner && configAppWidgetId == null) {
                item {
                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = WarmApricotSoft,
                        borderColor = WarmApricotBorder
                    ) {
                        Text(
                            text = "没看到桌面添加弹窗？",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarmApricotDark
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "小米/华为/OPPO/vivo 等系统默认会静默拦截应用内添加请求。你可以点下方按钮开启「桌面快捷方式」权限后再试，或直接回手机桌面双指捏合添加「勿忘窝」，1 秒套用刚存好的方案！",
                            fontSize = 12.sp,
                            color = InkSecondary,
                            lineHeight = 17.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    jumpedToPermissionSettings = true
                                    openAppDetailsSettings(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WarmApricot, contentColor = CardWhite),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("去开启「桌面快捷方式」权限", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { showPinPermissionBanner = false }) {
                                Text("知道了", fontSize = 12.sp, color = InkSecondary)
                            }
                        }
                    }
                }
            }

            // 新建 DIY 大按钮卡
            item {
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ForgetBlueSoft,
                    borderColor = ForgetBlueBorder,
                    onClick = {
                        val targetSize = configAppWidgetId?.let { initialSizeHint } ?: WidgetSizeType.MEDIUM_4X2
                        editingLiveWidgetId = configAppWidgetId
                        isEditingExistingTemplate = false
                        editingSpec = CustomWidgetSpec(
                            id = UUID.randomUUID().toString(),
                            name = if (targetSize == WidgetSizeType.SMALL_2X2) "我的时光方卡" else "我的手账双拼卡",
                            sizeType = targetSize.code,
                            layoutMode = if (targetSize == WidgetSizeType.SMALL_2X2) {
                                WidgetLayoutMode.SINGLE.code
                            } else {
                                WidgetLayoutMode.SPLIT_LR.code
                            },
                            primarySlot = WidgetSlotConfig(
                                moduleType = WidgetModuleType.DAY_SINGLE.code,
                                showTargetYmd = true,
                                showTargetLunarAndWeek = true
                            ),
                            secondarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
                            bgPreset = WidgetBgPreset.CREAM.code,
                            topDecor = WidgetTopDecor.BINDER_HOLES.code,
                            showCornerFlower = true
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ForgetBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = CardWhite)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (configAppWidgetId != null) "从零自由 DIY 此桌面组件" else "+ 新建自定义桌面小组件",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForgetBlueDark
                            )
                            Text(
                                text = "任选时光/日历/桌面打勾待办/拾句双拼，支持相册照片底图与全透明",
                                fontSize = 12.sp,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }

            // 区块 A：当前手机桌面上已放置生效的小组件（集中管理，随时改样式！）
            if (configAppWidgetId == null && installedWidgets.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "手机桌面生效中的小组件 (${installedWidgets.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = "点击任意一张可修改内容或外观并秒级同步桌面（在手机桌面长按组件点「编辑」亦可直达）",
                        fontSize = 11.5.sp,
                        color = InkSecondary
                    )
                }

                items(installedWidgets, key = { "live_${it.first}" }) { (liveId, liveSize) ->
                    val boundSpec = remember(payload.activeBindings, liveId, liveSize) {
                        (payload.activeBindings[liveId] ?: CustomWidgetSpec(
                            name = "桌面组件 #$liveId",
                            sizeType = liveSize.code
                        )).copy(sizeType = liveSize.code)
                    }
                    val previewBmp = remember(boundSpec, snapshot) {
                        WidgetCanvasRenderer.render(boundSpec, snapshot).bitmap.asImageBitmap()
                    }

                    StickerCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CardWhite,
                        borderColor = ForgetBlueBorder,
                        onClick = {
                            editingLiveWidgetId = liveId
                            isEditingExistingTemplate = false
                            editingSpec = boundSpec
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ForgetBlueSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(liveSize.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = boundSpec.name,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "编辑并刷新 >",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForgetBlueDark
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        WidgetPreviewStageBox(
                            bitmap = previewBmp,
                            sizeType = liveSize,
                            darkBackdrop = boundSpec.lightTextMode && boundSpec.bgOpacity < 65,
                            maxPreviewHeight = 148.dp
                        )
                    }
                }
            }

            // 区块 B：我的组件方案库与精选预设
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "我的组件方案与精选预设 (${sortedTemplates.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = if (configAppWidgetId != null) {
                        "若看中其他尺寸的方案也可直接套用，画布会自动适配当前 ${initialSizeHint.label} 尺寸"
                    } else {
                        "捏好的组件方案都会保存在这里，随时送到桌面或二次微调"
                    },
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }

            items(sortedTemplates, key = { it.id }) { tpl ->
                val effectivePreviewSpec = remember(tpl, configAppWidgetId, initialSizeHint) {
                    if (configAppWidgetId != null) {
                        tpl.copy(
                            sizeType = initialSizeHint.code,
                            layoutMode = if (initialSizeHint == WidgetSizeType.SMALL_2X2) {
                                WidgetLayoutMode.SINGLE.code
                            } else {
                                tpl.layoutMode
                            }
                        )
                    } else {
                        tpl
                    }
                }
                val tplSize = WidgetSizeType.fromCode(effectivePreviewSpec.sizeType)
                val previewBmp = remember(effectivePreviewSpec, snapshot) {
                    WidgetCanvasRenderer.render(effectivePreviewSpec, snapshot).bitmap.asImageBitmap()
                }

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CardWhite
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CreamSurfaceSubtle)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = WidgetSizeType.fromCode(tpl.sizeType).label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tpl.name,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (configAppWidgetId == null && sortedTemplates.size > 1) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        WidgetStore.deleteTemplate(context, tpl.id)
                                        reloadStudioState()
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "删除方案",
                                    tint = InkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    WidgetPreviewStageBox(
                        bitmap = previewBmp,
                        sizeType = tplSize,
                        darkBackdrop = effectivePreviewSpec.lightTextMode && effectivePreviewSpec.bgOpacity < 65,
                        maxPreviewHeight = 156.dp
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                editingLiveWidgetId = configAppWidgetId
                                isEditingExistingTemplate = configAppWidgetId == null
                                editingSpec = effectivePreviewSpec
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, WarmOutline)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("自由微调", fontSize = 13.sp, color = InkPrimary, fontWeight = FontWeight.Medium)
                        }

                        Button(
                            onClick = {
                                if (configAppWidgetId != null && onConfigConfirmed != null) {
                                    onConfigConfirmed(configAppWidgetId, effectivePreviewSpec)
                                } else {
                                    requestPinToLauncher(tpl)
                                }
                            },
                            modifier = Modifier.weight(1.25f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue, contentColor = CardWhite)
                        ) {
                            Text(
                                text = if (configAppWidgetId != null) "一键套用到桌面" else "送到手机桌面",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = CardWhite,
            title = {
                Text("桌面小组件添加与长按编辑指南", fontWeight = FontWeight.Bold, fontSize = 16.5.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "方式一：在工坊直接「送到手机桌面」\n设计好样式后点击「送到手机桌面」。若小米/华为/OPPO/vivo 桌面未弹窗，点击下方按钮进入系统设置开启「桌面快捷方式」权限即可。",
                        fontSize = 13.sp,
                        color = InkPrimary,
                        lineHeight = 19.sp
                    )
                    Text(
                        text = "方式二：从系统桌面组件库拖出（100% 通用）\n在手机桌面空白处双指捏合（或长按）→ 点「小组件/窗口小工具」→ 找到「勿忘窝」拖出 2×2、4×2 或 4×4 → 直接一键点选你在工坊存好的方案！",
                        fontSize = 13.sp,
                        color = InkPrimary,
                        lineHeight = 19.sp
                    )
                    Text(
                        text = "随时重设：桌面长按 → 系统「编辑」\n无需删掉重建！直接在手机桌面上长按已放好的勿忘窝小组件，点击系统气泡菜单里的「编辑」，或回到本工坊「桌面生效中的小组件」，随时换照片、改透明度、换模块。",
                        fontSize = 13.sp,
                        color = ForgetBlueDark,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("太好啦", color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        openAppDetailsSettings(context)
                    }
                ) {
                    Text("开启桌面快捷方式权限", color = WarmApricotDark, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioEditorView(
    initialSpec: CustomWidgetSpec,
    lockedSize: WidgetSizeType?,
    isLauncherConfigMode: Boolean,
    editingLiveWidgetId: Int?,
    snapshot: WidgetDataSnapshot,
    onExitEditor: () -> Unit,
    onSwitchToTemplatePicker: (() -> Unit)?,
    onSaveTemplateOnly: (CustomWidgetSpec) -> Unit,
    onSaveAndApplyDesktop: (CustomWidgetSpec) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var draft by remember(initialSpec.id, editingLiveWidgetId) { mutableStateOf(initialSpec) }
    var editorTab by remember { mutableIntStateOf(0) } // 0 = 内容与双拼, 1 = 外观、照片与装饰
    var darkPreviewMat by remember { mutableStateOf(initialSpec.lightTextMode && initialSpec.bgOpacity < 80) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = WidgetStore.importWidgetBackgroundImage(context, uri)
                if (savedPath != null) {
                    draft = draft.copy(
                        bgImagePath = savedPath,
                        bgOpacity = 100
                    )
                    Toast.makeText(context, "已载入背景照片，可拖动下方遮罩滑块调节文字清晰度", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "无法读取该图片，请换一张照片试试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val activeSize = WidgetSizeType.fromCode(draft.sizeType)
    val liveBitmap = remember(draft, snapshot) {
        WidgetCanvasRenderer.render(draft, snapshot).bitmap.asImageBitmap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExitEditor) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = InkPrimary)
            }
            Text(
                text = when {
                    editingLiveWidgetId != null && !isLauncherConfigMode -> "编辑桌面生效组件"
                    isLauncherConfigMode -> "定制桌面组件 (${activeSize.label})"
                    else -> "自由捏组件工坊"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            if (onSwitchToTemplatePicker != null) {
                TextButton(onClick = onSwitchToTemplatePicker) {
                    Text("选现成方案", fontSize = 12.5.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 顶部固定 1:1 实时预览舞台（滑动下方参数时始终悬停可见）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Box {
                WidgetPreviewStageBox(
                    bitmap = liveBitmap,
                    sizeType = activeSize,
                    darkBackdrop = darkPreviewMat,
                    maxPreviewHeight = if (activeSize == WidgetSizeType.LARGE_4X4) 182.dp else 154.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CardWhite.copy(alpha = 0.88f))
                        .border(1.dp, WarmOutline, RoundedCornerShape(50))
                        .clickable { darkPreviewMat = !darkPreviewMat }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (darkPreviewMat) "预览底板：深色壁纸" else "预览底板：浅色壁纸",
                        fontSize = 10.5.sp,
                        color = InkSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 两大分页胶囊切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CreamSurfaceSubtle)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioTabPill(
                    title = "① 尺寸与内容拼装",
                    selected = editorTab == 0,
                    onClick = { editorTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                StudioTabPill(
                    title = "② 底图、透明与装饰",
                    selected = editorTab == 1,
                    onClick = { editorTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 下方滚动编辑区
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (editorTab == 0) {
                // 方案名称 + 尺寸与分区布局
                StickerCard(modifier = Modifier.fillMaxWidth(), containerColor = CardWhite) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it.take(20)) },
                        label = { Text("方案名称（便于在方案库识别）", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForgetBlue,
                            unfocusedBorderColor = WarmOutline
                        )
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("底座尺寸", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    if (lockedSize != null) {
                        Text(
                            text = "当前正在配置手机桌面上的 ${lockedSize.label} 组件底座（如需其他尺寸可在桌面拖出对应尺寸底座）",
                            fontSize = 11.5.sp,
                            color = InkSecondary
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            WidgetSizeType.entries.forEach { st ->
                                val selected = draft.sizeType == st.code
                                ChoicePill(
                                    label = st.label,
                                    selected = selected,
                                    onClick = {
                                        draft = draft.copy(
                                            sizeType = st.code,
                                            layoutMode = if (st == WidgetSizeType.SMALL_2X2) {
                                                WidgetLayoutMode.SINGLE.code
                                            } else {
                                                draft.layoutMode
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (activeSize != WidgetSizeType.SMALL_2X2) {
                        Spacer(Modifier.height(12.dp))
                        Text("卡片内部拼装方式", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            WidgetLayoutMode.entries.forEach { lm ->
                                ChoicePill(
                                    label = lm.label,
                                    selected = draft.layoutMode == lm.code,
                                    onClick = { draft = draft.copy(layoutMode = lm.code) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                val currentLayout = if (activeSize == WidgetSizeType.SMALL_2X2) {
                    WidgetLayoutMode.SINGLE
                } else {
                    WidgetLayoutMode.fromCode(draft.layoutMode)
                }

                val primaryHeading = when (currentLayout) {
                    WidgetLayoutMode.SINGLE -> "卡片展示内容模块"
                    WidgetLayoutMode.SPLIT_LR -> "【左半区】展示内容模块"
                    WidgetLayoutMode.SPLIT_TB -> "【上半区】展示内容模块"
                }

                SlotConfigCard(
                    heading = primaryHeading,
                    slot = draft.primarySlot,
                    snapshot = snapshot,
                    onSlotChange = { draft = draft.copy(primarySlot = it) }
                )

                if (currentLayout != WidgetLayoutMode.SINGLE) {
                    val secHeading = if (currentLayout == WidgetLayoutMode.SPLIT_LR) {
                        "【右半区】展示内容模块"
                    } else {
                        "【下半区】展示内容模块"
                    }
                    SlotConfigCard(
                        heading = secHeading,
                        slot = draft.secondarySlot,
                        snapshot = snapshot,
                        onSlotChange = { draft = draft.copy(secondarySlot = it) }
                    )
                }
            } else {
                // 页签 ②：底色、相册照片、透明度与微卡通手账装饰
                StickerCard(modifier = Modifier.fillMaxWidth(), containerColor = CardWhite) {
                    Text("背景底色与自定义照片", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Spacer(Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetBgPreset.entries.forEach { preset ->
                            val isSelected = draft.bgImagePath.isBlank() && draft.bgPreset == preset.code
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) ForgetBlueSoft else CreamSurfaceSubtle)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) ForgetBlue else WarmOutline,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        draft = draft.copy(
                                            bgPreset = preset.code,
                                            bgImagePath = "",
                                            lightTextMode = preset.defaultLightText
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.argb))
                                        .border(1.dp, WarmOutline, CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = preset.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) ForgetBlueDark else InkPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ForgetBlueBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (draft.bgImagePath.isBlank()) "从相册选照片做背景" else "更换相册背景照片",
                                fontSize = 12.5.sp,
                                color = ForgetBlueDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (draft.bgImagePath.isNotBlank()) {
                            TextButton(onClick = { draft = draft.copy(bgImagePath = "") }) {
                                Text("移除照片", fontSize = 12.5.sp, color = DangerRed)
                            }
                        }
                    }

                    if (draft.bgImagePath.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("照片柔和遮罩浓淡（防花眼）", fontSize = 12.5.sp, color = InkPrimary)
                            Text("${draft.bgImageMaskAlpha}%", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
                        }
                        Slider(
                            value = draft.bgImageMaskAlpha.toFloat(),
                            onValueChange = { draft = draft.copy(bgImageMaskAlpha = it.roundToInt()) },
                            valueRange = 0f..80f,
                            colors = SliderDefaults.colors(thumbColor = ForgetBlue, activeTrackColor = ForgetBlue)
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("背景不透明度（0% 即全透明悬浮）", fontSize = 12.5.sp, color = InkPrimary)
                        Text("${draft.bgOpacity}%", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
                    }
                    Slider(
                        value = draft.bgOpacity.toFloat(),
                        onValueChange = {
                            val v = it.roundToInt()
                            draft = draft.copy(bgOpacity = v)
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = ForgetBlue, activeTrackColor = ForgetBlue)
                    )
                }

                // 文字颜色、点缀色与字体同步
                StickerCard(modifier = Modifier.fillMaxWidth(), containerColor = CardWhite) {
                    Text("字色、点缀色与自定义字体", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Spacer(Modifier.height(8.dp))

                    Text("文字主色", fontSize = 12.sp, color = InkSecondary)
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ChoicePill(
                            label = "柔和炭褐（浅底适用）",
                            selected = !draft.lightTextMode,
                            onClick = { draft = draft.copy(lightTextMode = false) },
                            modifier = Modifier.weight(1f)
                        )
                        ChoicePill(
                            label = "奶油纯白（深底/照片）",
                            selected = draft.lightTextMode,
                            onClick = {
                                draft = draft.copy(lightTextMode = true)
                                if (draft.bgOpacity < 80) darkPreviewMat = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("主题点缀色", fontSize = 12.sp, color = InkSecondary)
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ChoicePill(
                            label = "勿忘雾蓝",
                            selected = draft.accentKey != "APRICOT",
                            onClick = { draft = draft.copy(accentKey = "BLUE") },
                            modifier = Modifier.weight(1f)
                        )
                        ChoicePill(
                            label = "温暖奶杏",
                            selected = draft.accentKey == "APRICOT",
                            onClick = { draft = draft.copy(accentKey = "APRICOT") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    val customFontHint = if (snapshot.prefs.customFontName.isNotBlank()) {
                        "跟随 App (${snapshot.prefs.customFontName})"
                    } else {
                        "跟随 App 当前字体"
                    }
                    Text("桌面组件渲染字体", fontSize = 12.sp, color = InkSecondary)
                    Spacer(Modifier.height(5.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "FOLLOW_APP" to customFontHint,
                            "SANS" to "现代黑体",
                            "SERIF" to "人文书宋",
                            "MONO" to "等宽几何"
                        ).forEach { (code, title) ->
                            ChoicePill(
                                label = title,
                                selected = draft.fontMode == code,
                                onClick = { draft = draft.copy(fontMode = code) }
                            )
                        }
                    }
                }

                // 手账微卡通装饰细节
                StickerCard(modifier = Modifier.fillMaxWidth(), containerColor = CardWhite) {
                    Text("手账微卡通装饰细节", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Spacer(Modifier.height(8.dp))

                    Text("卡片顶部装饰", fontSize = 12.sp, color = InkSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetTopDecor.entries.forEach { decor ->
                            ChoicePill(
                                label = decor.label,
                                selected = draft.topDecor == decor.code,
                                onClick = { draft = draft.copy(topDecor = decor.code) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("卡片圆角弧度", fontSize = 12.5.sp, color = InkPrimary)
                        Text("${draft.cornerRadiusDp} dp", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
                    }
                    Slider(
                        value = draft.cornerRadiusDp.toFloat(),
                        onValueChange = { draft = draft.copy(cornerRadiusDp = it.roundToInt()) },
                        valueRange = 8f..28f,
                        colors = SliderDefaults.colors(thumbColor = ForgetBlue, activeTrackColor = ForgetBlue)
                    )

                    HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))

                    SwitchRow(
                        title = "1.5dp 手账纸片柔和描边",
                        checked = draft.showBorder,
                        onCheckedChange = { draft = draft.copy(showBorder = it) }
                    )
                    SwitchRow(
                        title = "右下角勿忘我五瓣小蓝花贴纸",
                        checked = draft.showCornerFlower,
                        onCheckedChange = { draft = draft.copy(showCornerFlower = it) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        // 底部固定保存操作栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .border(1.dp, WarmOutline)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isLauncherConfigMode && editingLiveWidgetId == null) {
                OutlinedButton(
                    onClick = { onSaveTemplateOnly(draft) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ForgetBlueBorder)
                ) {
                    Text("存入方案库", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
                }
            }

            Button(
                onClick = { onSaveAndApplyDesktop(draft) },
                modifier = Modifier.weight(1.35f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue, contentColor = CardWhite)
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = when {
                        isLauncherConfigMode -> "完成并应用到桌面"
                        editingLiveWidgetId != null -> "保存并同步刷新桌面"
                        else -> "保存并送到桌面"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotConfigCard(
    heading: String,
    slot: WidgetSlotConfig,
    snapshot: WidgetDataSnapshot,
    onSlotChange: (WidgetSlotConfig) -> Unit
) {
    val activeModule = WidgetModuleType.fromCode(slot.moduleType)
    val visibleDays = remember(snapshot.activeDayEvents) {
        snapshot.activeDayEvents.filter { !it.isHidden && !it.isArchived }
    }
    val visibleMemos = remember(snapshot.activeMemos) {
        snapshot.activeMemos.filter { !it.isHidden && !it.isArchived }
    }

    StickerCard(modifier = Modifier.fillMaxWidth(), containerColor = CardWhite) {
        Text(heading, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ForgetBlueDark)
        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetModuleType.entries.forEach { mod ->
                ChoicePill(
                    label = mod.label,
                    selected = activeModule == mod,
                    onClick = { onSlotChange(slot.copy(moduleType = mod.code)) }
                )
            }
        }

        when (activeModule) {
            WidgetModuleType.DAY_SINGLE -> {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Text("绑定要展示的重要时光", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(
                        label = "自动（首条置顶/最近时光）",
                        selected = slot.targetDayId <= 0L,
                        onClick = { onSlotChange(slot.copy(targetDayId = -1L)) }
                    )
                    visibleDays.forEach { ev ->
                        ChoicePill(
                            label = ev.title,
                            selected = slot.targetDayId == ev.id,
                            onClick = { onSlotChange(slot.copy(targetDayId = ev.id)) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                SwitchRow(
                    title = "显示具体公历年月日（如 2027年02月06日）",
                    checked = slot.showTargetYmd,
                    onCheckedChange = { onSlotChange(slot.copy(showTargetYmd = it)) }
                )
                SwitchRow(
                    title = "显示农历日期与星期",
                    checked = slot.showTargetLunarAndWeek,
                    onCheckedChange = { onSlotChange(slot.copy(showTargetLunarAndWeek = it)) }
                )
            }

            WidgetModuleType.MEMO_CARD -> {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WarmOutline.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "选择要贴在桌面的随记或待办清单",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = "提示：绑定一条「待办清单」后，可直接在手机桌面上点选方框打勾完成！",
                    fontSize = 11.5.sp,
                    color = WarmApricotDark
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill(
                        label = "自动展示置顶/近期随记列表",
                        selected = slot.targetMemoId <= 0L,
                        onClick = { onSlotChange(slot.copy(targetMemoId = -1L)) }
                    )
                    visibleMemos.take(16).forEach { m ->
                        val prefix = if (m.isChecklist) "☑ " else "✎ "
                        val title = (m.title.ifBlank { m.previewText() }).take(12)
                        ChoicePill(
                            label = prefix + title,
                            selected = slot.targetMemoId == m.id,
                            onClick = { onSlotChange(slot.copy(targetMemoId = m.id)) }
                        )
                    }
                }
            }

            WidgetModuleType.QUOTE_SLIP -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "在手机桌面点击卡片右上角「换一句 ↻」即可免进 App 直接切换下一条好句子。",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }

            WidgetModuleType.DAY_LIST -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "自动按置顶优先顺序展示近期重要时光清单，同时呈现剩余/累计天数与具体公历农日期。",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }

            WidgetModuleType.TODAY_CALENDAR -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "自动展示当天的公历年月日、星期与干支生肖农历日期，做上下/左右双拼抬头格外清爽。",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
private fun WidgetPreviewStageBox(
    bitmap: androidx.compose.ui.graphics.ImageBitmap,
    sizeType: WidgetSizeType,
    darkBackdrop: Boolean,
    maxPreviewHeight: androidx.compose.ui.unit.Dp
) {
    val bgBase = if (darkBackdrop) Color(0xFF1F2227) else Color(0xFFEDE8DF)
    val dotColor = if (darkBackdrop) Color(0x33FFFFFF) else Color(0x3378716A)
    val aspect = sizeType.widthPx.toFloat() / sizeType.heightPx.toFloat()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 110.dp, max = maxPreviewHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(bgBase)
            .border(1.dp, WarmOutline, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 16.dp.toPx()
            var x = step / 2f
            while (x < size.width) {
                var y = step / 2f
                while (y < size.height) {
                    drawCircle(color = dotColor, radius = 1.3.dp.toPx(), center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }

        Image(
            bitmap = bitmap,
            contentDescription = "小组件实时预览",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 14.dp)
                .aspectRatio(aspect)
        )
    }
}

@Composable
private fun StudioTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) CardWhite else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, ForgetBlueBorder, RoundedCornerShape(11.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ForgetBlueDark else InkSecondary
        )
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ForgetBlueSoft else CreamSurfaceSubtle)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ForgetBlue else WarmOutline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) ForgetBlueDark else InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            color = InkPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CardWhite,
                checkedTrackColor = ForgetBlue
            )
        )
    }
}

private fun openAppDetailsSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "请前往系统设置 → 应用管理 → 勿忘窝 → 权限管理中开启桌面快捷方式", Toast.LENGTH_LONG).show()
    }
}

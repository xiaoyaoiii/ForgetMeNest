package com.wuwangwo.app.widget

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wuwangwo.app.MainActivity
import com.wuwangwo.app.R
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.JsonCodec
import com.wuwangwo.app.data.PreferencesRepository
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.ui.theme.WuWangWoTheme
import com.wuwangwo.app.ui.widget.WidgetStudioScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.math.sqrt

object WidgetUpdater {
    const val ACTION_WIDGET_TOGGLE_CHECK = "com.wuwangwo.app.ACTION_WIDGET_TOGGLE_CHECK"
    const val ACTION_WIDGET_NEXT_QUOTE = "com.wuwangwo.app.ACTION_WIDGET_NEXT_QUOTE"
    const val ACTION_WIDGET_PIN_SUCCESS = "com.wuwangwo.app.ACTION_WIDGET_PIN_SUCCESS"

    const val EXTRA_MEMO_ID = "extra_memo_id"
    const val EXTRA_CHECK_ITEM_ID = "extra_check_item_id"
    const val EXTRA_WIDGET_ID = "extra_widget_id"
    const val EXTRA_IS_SECONDARY = "extra_is_secondary"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun providerClassForSize(sizeType: WidgetSizeType): Class<out AppWidgetProvider> =
        when (sizeType) {
            WidgetSizeType.SMALL_2X2 -> DayAppWidgetProvider::class.java
            WidgetSizeType.MEDIUM_4X2 -> MemoAppWidgetProvider::class.java
            WidgetSizeType.LARGE_4X4 -> LargeAppWidgetProvider::class.java
        }

    fun detectSizeForWidgetId(context: Context, appWidgetId: Int): WidgetSizeType {
        val cls = AppWidgetManager.getInstance(context)
            .getAppWidgetInfo(appWidgetId)
            ?.provider
            ?.className
            .orEmpty()
        return when {
            cls.endsWith("LargeAppWidgetProvider") -> WidgetSizeType.LARGE_4X4
            cls.endsWith("MemoAppWidgetProvider") -> WidgetSizeType.MEDIUM_4X2
            else -> WidgetSizeType.SMALL_2X2
        }
    }

    fun getAllInstalledWidgetIds(context: Context): List<Pair<Int, WidgetSizeType>> {
        val mgr = AppWidgetManager.getInstance(context)
        val result = mutableListOf<Pair<Int, WidgetSizeType>>()
        mgr.getAppWidgetIds(ComponentName(context, DayAppWidgetProvider::class.java))
            .forEach { result.add(it to WidgetSizeType.SMALL_2X2) }
        mgr.getAppWidgetIds(ComponentName(context, MemoAppWidgetProvider::class.java))
            .forEach { result.add(it to WidgetSizeType.MEDIUM_4X2) }
        mgr.getAppWidgetIds(ComponentName(context, LargeAppWidgetProvider::class.java))
            .forEach { result.add(it to WidgetSizeType.LARGE_4X4) }
        return result
    }

    suspend fun loadDataSnapshot(context: Context): WidgetDataSnapshot {
        val db = AppDatabase.getInstance(context)
        val prefs = PreferencesRepository(context).getSnapshot()
        return WidgetDataSnapshot(
            today = LocalDate.now(),
            activeDayEvents = db.dayEventDao().getActiveEvents(),
            activeMemos = db.memoDao().getAll(),
            quotes = db.quoteDao().getAll(),
            prefs = prefs
        )
    }

    fun refreshAllAsync(context: Context) {
        val appCtx = context.applicationContext
        bgScope.launch {
            refreshAllSuspend(appCtx)
        }
    }

    suspend fun refreshAllSuspend(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val installed = getAllInstalledWidgetIds(context)
        WidgetStore.pruneInactiveBindings(context, installed.map { it.first }.toSet())
        if (installed.isEmpty()) return

        val snapshot = loadDataSnapshot(context)
        for ((widgetId, sizeType) in installed) {
            renderAndPushWidget(context, mgr, widgetId, sizeType, snapshot)
        }
    }

    suspend fun refreshSingleWidget(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val mgr = AppWidgetManager.getInstance(context)
        val sizeType = detectSizeForWidgetId(context, appWidgetId)
        val snapshot = loadDataSnapshot(context)
        renderAndPushWidget(context, mgr, appWidgetId, sizeType, snapshot)
    }

    suspend fun resolveOrInitWidgetSpec(
        context: Context,
        appWidgetId: Int,
        sizeType: WidgetSizeType
    ): CustomWidgetSpec {
        val payload = WidgetStore.load(context)
        payload.activeBindings[appWidgetId]?.let { existing ->
            return if (existing.sizeType == sizeType.code) {
                existing
            } else {
                existing.copy(sizeType = sizeType.code)
            }
        }

        // 1. 检查是否刚从工坊点击「送到桌面」带着待绑定样式
        WidgetStore.consumePendingPinSpec(context, sizeType)?.let { pinnedSpec ->
            WidgetStore.bindWidget(context, appWidgetId, pinnedSpec)
            return pinnedSpec
        }

        // 2. 兼容 V1.2.x 旧版已绑定的 2×2 重要时光组件（无损迁移）
        val prefs = PreferencesRepository(context)
        val legacyPendingDayId = if (sizeType == WidgetSizeType.SMALL_2X2) {
            prefs.consumePendingPinWidgetDayId()
        } else -1L
        val legacyBoundDayId = if (legacyPendingDayId > 0L) {
            prefs.bindWidgetToDayEvent(appWidgetId, legacyPendingDayId)
            legacyPendingDayId
        } else {
            prefs.getBoundDayEventId(appWidgetId)
        }

        val fallback = when (sizeType) {
            WidgetSizeType.SMALL_2X2 -> CustomWidgetSpec(
                id = "bound_$appWidgetId",
                name = "重要时光方卡",
                sizeType = WidgetSizeType.SMALL_2X2.code,
                layoutMode = WidgetLayoutMode.SINGLE.code,
                primarySlot = WidgetSlotConfig(
                    moduleType = WidgetModuleType.DAY_SINGLE.code,
                    targetDayId = legacyBoundDayId,
                    showTargetYmd = true,
                    showTargetLunarAndWeek = true
                ),
                bgPreset = WidgetBgPreset.WHITE.code,
                topDecor = WidgetTopDecor.COLOR_BAND.code,
                showCornerFlower = true
            )

            WidgetSizeType.MEDIUM_4X2 -> CustomWidgetSpec(
                id = "bound_$appWidgetId",
                name = "置顶随记宽卡",
                sizeType = WidgetSizeType.MEDIUM_4X2.code,
                layoutMode = WidgetLayoutMode.SINGLE.code,
                primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
                bgPreset = WidgetBgPreset.CREAM.code,
                topDecor = WidgetTopDecor.WASHI_TAPE.code,
                showCornerFlower = true
            )

            WidgetSizeType.LARGE_4X4 -> CustomWidgetSpec(
                id = "bound_$appWidgetId",
                name = "时光与随记看板",
                sizeType = WidgetSizeType.LARGE_4X4.code,
                layoutMode = WidgetLayoutMode.SPLIT_TB.code,
                primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.DAY_LIST.code),
                secondarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
                bgPreset = WidgetBgPreset.CREAM.code,
                topDecor = WidgetTopDecor.BINDER_HOLES.code,
                showCornerFlower = true
            )
        }
        WidgetStore.bindWidget(context, appWidgetId, fallback)
        return fallback
    }

    internal fun resolveDesktopRenderMetrics(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        sizeType: WidgetSizeType
    ): WidgetRenderMetrics {
        val dm = context.resources.displayMetrics
        val cfg = context.resources.configuration
        val density = dm.density.coerceIn(1.75f, 4.5f)
        val shortScreenPx = minOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(720)
        val longScreenPx = maxOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1280)
        val screenWidthDp = (shortScreenPx / density).coerceAtLeast(320f)

        val opts = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
        val minW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
        val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0

        val isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE
        val reportedWDp = if (isLandscape) maxW else minW
        val reportedHDp = if (isLandscape) minH else maxH

        val (fallbackWDp, fallbackHDp) = when (sizeType) {
            WidgetSizeType.SMALL_2X2 -> {
                val cellW = (screenWidthDp - 36f) * 0.5f
                cellW to (cellW * 1.07f)
            }
            WidgetSizeType.MEDIUM_4X2 -> {
                val fullW = screenWidthDp - 24f
                val halfH = (screenWidthDp - 36f) * 0.5f * 1.05f
                fullW to halfH
            }
            WidgetSizeType.LARGE_4X4 -> {
                val fullW = screenWidthDp - 24f
                fullW to (fullW * 1.05f)
            }
        }

        // 部分桌面在首次创建时尚未写入真实网格 dp，而是直接回传 xml 里的 minWidth/minHeight 占位值 (110 或 250)
        val isUncalibratedXmlDefault = when (sizeType) {
            WidgetSizeType.SMALL_2X2 -> reportedWDp in 1..125 && reportedHDp in 1..125
            WidgetSizeType.MEDIUM_4X2 -> reportedWDp in 235..265 && reportedHDp in 1..125
            WidgetSizeType.LARGE_4X4 -> reportedWDp in 235..265 && reportedHDp in 235..265
        }

        val wDp = if (reportedWDp >= 60 && !isUncalibratedXmlDefault) {
            reportedWDp.toFloat()
        } else {
            fallbackWDp
        }
        val rawHDp = when {
            reportedHDp >= 60 && !isUncalibratedXmlDefault -> reportedHDp.toFloat()
            minH >= 60 && !isUncalibratedXmlDefault -> minH.toFloat()
            else -> fallbackHDp
        }
        val hDp = rawHDp.coerceIn(60f, (longScreenPx / density) * 0.85f)

        // 1.38× Retina 物理像素超采样，彻底消除桌面宿主轻微放大导致的文字/圆点发糊
        var pxPerDp = density * 1.38f
        var targetW = (wDp * pxPerDp).roundToInt().coerceAtLeast(420)
        var targetH = (hDp * pxPerDp).roundToInt().coerceAtLeast(380)

        // 保底高清像素门槛（即使低上报值也保证足够采样密度）
        val minWidthFloor = when (sizeType) {
            WidgetSizeType.SMALL_2X2 -> (shortScreenPx * 0.58f).roundToInt().coerceAtLeast(680)
            WidgetSizeType.MEDIUM_4X2 -> (shortScreenPx * 1.12f).roundToInt().coerceAtLeast(1280)
            WidgetSizeType.LARGE_4X4 -> (shortScreenPx * 1.02f).roundToInt().coerceAtLeast(1160)
        }
        if (targetW < minWidthFloor) {
            val boost = minWidthFloor.toFloat() / targetW.toFloat()
            targetW = (targetW * boost).roundToInt()
            targetH = (targetH * boost).roundToInt()
            pxPerDp *= boost
        }

        // 动态显存安全上限（严格控制在系统 mMaxWidgetBitmapMemory 的 50% 以内，兼顾超清与 0 崩溃）
        val maxSafePixels = (shortScreenPx.toLong() * longScreenPx.toLong() * 72L / 100L)
            .toInt()
            .coerceIn(720_000, 1_880_000)

        val totalPixels = targetW.toLong() * targetH.toLong()
        if (totalPixels > maxSafePixels) {
            val ratio = sqrt(maxSafePixels.toDouble() / totalPixels.toDouble()).toFloat()
            targetW = (targetW * ratio).roundToInt().coerceAtLeast(360)
            targetH = (targetH * ratio).roundToInt().coerceAtLeast(320)
            pxPerDp *= ratio
        }

        return WidgetRenderMetrics(
            widthPx = targetW,
            heightPx = targetH,
            pxPerDp = pxPerDp
        )
    }

    internal suspend fun renderAndPushWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        sizeType: WidgetSizeType,
        snapshot: WidgetDataSnapshot
    ) {
        val spec = resolveOrInitWidgetSpec(context, widgetId, sizeType).copy(sizeType = sizeType.code)
        val renderMetrics = resolveDesktopRenderMetrics(context, appWidgetManager, widgetId, sizeType)
        val bundle = WidgetCanvasRenderer.render(spec, snapshot, renderMetrics)
        val views = RemoteViews(context.packageName, R.layout.widget_canvas_host)
        views.setImageViewBitmap(R.id.widget_canvas_img, bundle.bitmap)

        val effectiveLayout = if (sizeType == WidgetSizeType.SMALL_2X2) {
            WidgetLayoutMode.SINGLE
        } else {
            WidgetLayoutMode.fromCode(spec.layoutMode)
        }

        views.setViewVisibility(
            R.id.widget_overlay_single,
            if (effectiveLayout == WidgetLayoutMode.SINGLE) View.VISIBLE else View.GONE
        )
        views.setViewVisibility(
            R.id.widget_overlay_lr,
            if (effectiveLayout == WidgetLayoutMode.SPLIT_LR) View.VISIBLE else View.GONE
        )
        views.setViewVisibility(
            R.id.widget_overlay_tb,
            if (effectiveLayout == WidgetLayoutMode.SPLIT_TB) View.VISIBLE else View.GONE
        )

        val providerCls = providerClassForSize(sizeType)

        when (effectiveLayout) {
            WidgetLayoutMode.SINGLE -> {
                bindSlotHotspots(
                    context = context,
                    views = views,
                    widgetId = widgetId,
                    providerClass = providerCls,
                    isSecondary = false,
                    meta = bundle.primaryMeta,
                    headerId = R.id.hs_single_header,
                    actionId = R.id.hs_single_action,
                    bodyId = R.id.hs_single_body,
                    chkBoxId = R.id.hs_single_chk_box,
                    chkRowIds = intArrayOf(
                        R.id.hs_single_chk_0,
                        R.id.hs_single_chk_1,
                        R.id.hs_single_chk_2,
                        R.id.hs_single_chk_3
                    ),
                    chkRestId = R.id.hs_single_chk_rest
                )
            }

            WidgetLayoutMode.SPLIT_LR -> {
                bindSlotHotspots(
                    context = context,
                    views = views,
                    widgetId = widgetId,
                    providerClass = providerCls,
                    isSecondary = false,
                    meta = bundle.primaryMeta,
                    headerId = R.id.hs_lr_left_header,
                    actionId = R.id.hs_lr_left_action,
                    bodyId = R.id.hs_lr_left_body,
                    chkBoxId = R.id.hs_lr_left_chk_box,
                    chkRowIds = intArrayOf(
                        R.id.hs_lr_left_chk_0,
                        R.id.hs_lr_left_chk_1,
                        R.id.hs_lr_left_chk_2,
                        R.id.hs_lr_left_chk_3
                    ),
                    chkRestId = R.id.hs_lr_left_chk_rest
                )
                bundle.secondaryMeta?.let { secMeta ->
                    bindSlotHotspots(
                        context = context,
                        views = views,
                        widgetId = widgetId,
                        providerClass = providerCls,
                        isSecondary = true,
                        meta = secMeta,
                        headerId = R.id.hs_lr_right_header,
                        actionId = R.id.hs_lr_right_action,
                        bodyId = R.id.hs_lr_right_body,
                        chkBoxId = R.id.hs_lr_right_chk_box,
                        chkRowIds = intArrayOf(
                            R.id.hs_lr_right_chk_0,
                            R.id.hs_lr_right_chk_1,
                            R.id.hs_lr_right_chk_2,
                            R.id.hs_lr_right_chk_3
                        ),
                        chkRestId = R.id.hs_lr_right_chk_rest
                    )
                }
            }

            WidgetLayoutMode.SPLIT_TB -> {
                bindSlotHotspots(
                    context = context,
                    views = views,
                    widgetId = widgetId,
                    providerClass = providerCls,
                    isSecondary = false,
                    meta = bundle.primaryMeta,
                    headerId = R.id.hs_tb_top_header,
                    actionId = R.id.hs_tb_top_action,
                    bodyId = R.id.hs_tb_top_body,
                    chkBoxId = R.id.hs_tb_top_chk_box,
                    chkRowIds = intArrayOf(
                        R.id.hs_tb_top_chk_0,
                        R.id.hs_tb_top_chk_1,
                        R.id.hs_tb_top_chk_2,
                        R.id.hs_tb_top_chk_3
                    ),
                    chkRestId = R.id.hs_tb_top_chk_rest
                )
                bundle.secondaryMeta?.let { secMeta ->
                    bindSlotHotspots(
                        context = context,
                        views = views,
                        widgetId = widgetId,
                        providerClass = providerCls,
                        isSecondary = true,
                        meta = secMeta,
                        headerId = R.id.hs_tb_bot_header,
                        actionId = R.id.hs_tb_bot_action,
                        bodyId = R.id.hs_tb_bot_body,
                        chkBoxId = R.id.hs_tb_bot_chk_box,
                        chkRowIds = intArrayOf(
                            R.id.hs_tb_bot_chk_0,
                            R.id.hs_tb_bot_chk_1,
                            R.id.hs_tb_bot_chk_2,
                            R.id.hs_tb_bot_chk_3
                        ),
                        chkRestId = R.id.hs_tb_bot_chk_rest
                    )
                }
            }
        }

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private fun bindSlotHotspots(
        context: Context,
        views: RemoteViews,
        widgetId: Int,
        providerClass: Class<out AppWidgetProvider>,
        isSecondary: Boolean,
        meta: SlotInteractionMeta,
        headerId: Int,
        actionId: Int,
        bodyId: Int,
        chkBoxId: Int,
        chkRowIds: IntArray,
        chkRestId: Int
    ) {
        val sideSalt = if (isSecondary) "sec" else "pri"
        val openSlotPi = buildOpenAppPendingIntent(
            context = context,
            uniqueTag = "open_${widgetId}_$sideSalt",
            openType = meta.openType,
            targetId = meta.targetId
        )

        views.setOnClickPendingIntent(headerId, openSlotPi)

        // 右上角热区：拾句「换一句 ↻」广播 或 随记「＋新建」 或 默认打开对应页
        val topActionPi = when {
            meta.hasQuoteNextAction -> {
                val nextIntent = Intent(context, providerClass).apply {
                    action = ACTION_WIDGET_NEXT_QUOTE
                    data = Uri.parse("wuwangwo://widget_quote/$widgetId/$sideSalt")
                    putExtra(EXTRA_WIDGET_ID, widgetId)
                    putExtra(EXTRA_IS_SECONDARY, isSecondary)
                }
                PendingIntent.getBroadcast(
                    context,
                    0,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            meta.hasNewMemoAction -> {
                val quickIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    data = Uri.parse("wuwangwo://quick_memo/$widgetId/$sideSalt")
                    putExtra("quick_type", "memo")
                }
                PendingIntent.getActivity(
                    context,
                    0,
                    quickIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            else -> openSlotPi
        }
        views.setOnClickPendingIntent(actionId, topActionPi)

        // 主体区：若为待办清单则激活逐行桌面打勾，否则整块点击进入详情
        if (meta.checklistMemoId > 0L && meta.checklistItemIds.isNotEmpty()) {
            views.setViewVisibility(bodyId, View.GONE)
            views.setViewVisibility(chkBoxId, View.VISIBLE)
            for (i in chkRowIds.indices) {
                val itemId = meta.checklistItemIds.getOrNull(i)
                if (itemId != null) {
                    val toggleIntent = Intent(context, providerClass).apply {
                        action = ACTION_WIDGET_TOGGLE_CHECK
                        data = Uri.parse("wuwangwo://widget_chk/$widgetId/$sideSalt/${meta.checklistMemoId}/$itemId")
                        putExtra(EXTRA_WIDGET_ID, widgetId)
                        putExtra(EXTRA_MEMO_ID, meta.checklistMemoId)
                        putExtra(EXTRA_CHECK_ITEM_ID, itemId)
                    }
                    val togglePi = PendingIntent.getBroadcast(
                        context,
                        0,
                        toggleIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(chkRowIds[i], togglePi)
                } else {
                    views.setOnClickPendingIntent(chkRowIds[i], openSlotPi)
                }
            }
            views.setOnClickPendingIntent(chkRestId, openSlotPi)
        } else {
            views.setViewVisibility(chkBoxId, View.GONE)
            views.setViewVisibility(bodyId, View.VISIBLE)
            views.setOnClickPendingIntent(bodyId, openSlotPi)
        }
    }

    private fun buildOpenAppPendingIntent(
        context: Context,
        uniqueTag: String,
        openType: String,
        targetId: Long
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = Uri.parse("wuwangwo://open/$uniqueTag/$openType/$targetId")
            when {
                openType == "day" && targetId <= 0L -> putExtra("open_type", "day_tab")
                openType == "day" -> {
                    putExtra("open_type", "day")
                    putExtra("target_id", targetId)
                }
                openType == "memo" && targetId > 0L -> {
                    putExtra("open_type", "memo")
                    putExtra("target_id", targetId)
                }
                openType == "quote" -> putExtra("open_type", "quote")
                else -> putExtra("open_type", "memo_tab")
            }
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    suspend fun handleBroadcastAction(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_WIDGET_TOGGLE_CHECK -> {
                val memoId = intent.getLongExtra(EXTRA_MEMO_ID, -1L)
                val itemId = intent.getStringExtra(EXTRA_CHECK_ITEM_ID).orEmpty()
                if (memoId > 0L && itemId.isNotBlank()) {
                    val db = AppDatabase.getInstance(context)
                    val memo = db.memoDao().getById(memoId)
                    if (memo != null) {
                        val updated = memo.checklistItems().map {
                            if (it.id == itemId) it.copy(checked = !it.checked) else it
                        }
                        db.memoDao().update(memo.copy(checklistJson = JsonCodec.encodeChecklist(updated)))
                        refreshAllSuspend(context)
                    }
                }
            }

            ACTION_WIDGET_NEXT_QUOTE -> {
                val widgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val isSecondary = intent.getBooleanExtra(EXTRA_IS_SECONDARY, false)
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    WidgetStore.bumpWidgetQuoteSeed(context, widgetId, isSecondary)
                    refreshSingleWidget(context, widgetId)
                }
            }

            ACTION_WIDGET_PIN_SUCCESS -> {
                WidgetStore.markPinSucceededNow()
                refreshAllSuspend(context)
            }
        }
    }
}

abstract class BaseStudioWidgetProvider(
    private val fixedSize: WidgetSizeType
) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val act = intent.action
        if (act == WidgetUpdater.ACTION_WIDGET_TOGGLE_CHECK ||
            act == WidgetUpdater.ACTION_WIDGET_NEXT_QUOTE ||
            act == WidgetUpdater.ACTION_WIDGET_PIN_SUCCESS
        ) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetUpdater.handleBroadcastAction(context.applicationContext, intent)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = WidgetUpdater.loadDataSnapshot(appCtx)
                for (id in appWidgetIds) {
                    WidgetUpdater.renderAndPushWidget(appCtx, appWidgetManager, id, fixedSize, snapshot)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = WidgetUpdater.loadDataSnapshot(appCtx)
                WidgetUpdater.renderAndPushWidget(appCtx, appWidgetManager, appWidgetId, fixedSize, snapshot)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(appCtx)
                for (id in appWidgetIds) {
                    prefs.removeWidgetBinding(id)
                    WidgetStore.removeWidget(appCtx, id)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** 小号 2×2 桌面小组件 */
class DayAppWidgetProvider : BaseStudioWidgetProvider(WidgetSizeType.SMALL_2X2)

/** 中号 4×2 桌面小组件 */
class MemoAppWidgetProvider : BaseStudioWidgetProvider(WidgetSizeType.MEDIUM_4X2)

/** 大号 4×4 桌面看板小组件 */
class LargeAppWidgetProvider : BaseStudioWidgetProvider(WidgetSizeType.LARGE_4X4)

/**
 * 系统桌面添加小组件 & 桌面长按「编辑」配置入口：直接复用「桌面小组件工坊」专设系统
 */
class DayWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(
            Activity.RESULT_CANCELED,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val detectedSize = WidgetUpdater.detectSizeForWidgetId(applicationContext, appWidgetId)

        setContent {
            var userPrefs by remember { mutableStateOf(UserPrefs()) }
            var readyToShowStudio by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(appWidgetId) {
                val prefsRepo = PreferencesRepository(applicationContext)
                userPrefs = prefsRepo.getSnapshot()

                // 若刚在 App 内工坊点击「送到桌面」触发了带 pendingPinSpec 的系统固定流程，直接秒级自动绑定完成，无需二次配置
                val pendingSpec = WidgetStore.consumePendingPinSpec(applicationContext, detectedSize)
                if (pendingSpec != null) {
                    WidgetStore.bindWidget(applicationContext, appWidgetId, pendingSpec)
                    WidgetUpdater.refreshSingleWidget(applicationContext, appWidgetId)
                    setResult(
                        Activity.RESULT_OK,
                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    )
                    finish()
                } else {
                    readyToShowStudio = true
                }
            }

            WuWangWoTheme(
                fontStyle = userPrefs.fontStyle,
                fontScale = userPrefs.fontScale,
                customFontPath = userPrefs.customFontPath
            ) {
                if (readyToShowStudio) {
                    WidgetStudioScreen(
                        configAppWidgetId = appWidgetId,
                        initialSizeHint = detectedSize,
                        onBack = { finish() },
                        onConfigConfirmed = { targetId, finalSpec ->
                            scope.launch {
                                val normalized = finalSpec.copy(sizeType = detectedSize.code)
                                WidgetStore.bindWidget(applicationContext, targetId, normalized)
                                WidgetUpdater.refreshSingleWidget(applicationContext, targetId)
                                setResult(
                                    Activity.RESULT_OK,
                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, targetId)
                                )
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }
}

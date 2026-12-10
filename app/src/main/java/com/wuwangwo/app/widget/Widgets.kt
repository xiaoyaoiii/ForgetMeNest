package com.wuwangwo.app.widget

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.MainActivity
import com.wuwangwo.app.R
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.PreferencesRepository
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.ForgetBlueBorder
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricotBorder
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WuWangWoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

object WidgetUpdater {
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllAsync(context: Context) {
        val appCtx = context.applicationContext
        bgScope.launch {
            refreshAllSuspend(appCtx)
        }
    }

    suspend fun refreshAllSuspend(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)

        val dayIds = mgr.getAppWidgetIds(ComponentName(context, DayAppWidgetProvider::class.java))
        if (dayIds.isNotEmpty()) {
            DayAppWidgetProvider.updateWidgets(context, mgr, dayIds)
        }

        val memoIds = mgr.getAppWidgetIds(ComponentName(context, MemoAppWidgetProvider::class.java))
        if (memoIds.isNotEmpty()) {
            MemoAppWidgetProvider.updateWidgets(context, mgr, memoIds)
        }
    }
}

class DayAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context)
                appWidgetIds.forEach { prefs.removeWidgetBinding(it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = AppDatabase.getInstance(context)
            val prefs = PreferencesRepository(context)
            val activeEvents = db.dayEventDao().getActiveEvents()
            val today = LocalDate.now()

            for (widgetId in appWidgetIds) {
                val boundId = prefs.getBoundDayEventId(widgetId)
                val targetEvent = activeEvents.firstOrNull { it.id == boundId }
                    ?: activeEvents.firstOrNull { it.isPinned && !it.isHidden }
                    ?: activeEvents.firstOrNull { !it.isHidden }

                val views = RemoteViews(context.packageName, R.layout.widget_day_card)
                if (targetEvent == null) {
                    views.setInt(R.id.widget_day_header, "setBackgroundResource", R.drawable.bg_widget_header_blue)
                    views.setTextViewText(R.id.widget_day_header, "勿忘窝 · 日子")
                    views.setTextViewText(R.id.widget_day_number, "+")
                    views.setTextViewText(R.id.widget_day_unit, "")
                    views.setTextViewText(R.id.widget_day_date, "点击添加重要日子")

                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("quick_type", "day")
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        widgetId + 10_000,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_day_root, pi)
                } else {
                    val resolved = targetEvent.resolve(today)
                    val headerRes = if (targetEvent.isCountUp) {
                        R.drawable.bg_widget_header_apricot
                    } else {
                        R.drawable.bg_widget_header_blue
                    }
                    views.setInt(R.id.widget_day_header, "setBackgroundResource", headerRes)
                    views.setTextViewText(R.id.widget_day_header, resolved.headerLabel)

                    if (!targetEvent.isCountUp && resolved.isToday) {
                        views.setTextViewText(R.id.widget_day_number, "今天")
                        views.setTextViewText(R.id.widget_day_unit, "")
                    } else {
                        views.setTextViewText(R.id.widget_day_number, resolved.daysCount.toString())
                        views.setTextViewText(R.id.widget_day_unit, "天")
                    }
                    views.setTextViewText(R.id.widget_day_date, resolved.footerDateText)

                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("open_type", "day")
                        putExtra("target_id", targetEvent.id)
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        widgetId + 20_000,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_day_root, pi)
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

class MemoAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = AppDatabase.getInstance(context)
            val topMemos = db.memoDao().getTopActiveForWidget(3)
            val rowIds = intArrayOf(
                R.id.widget_memo_item_1,
                R.id.widget_memo_item_2,
                R.id.widget_memo_item_3
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_memo_card)

                // 点击标题区打开 App 备忘首页
                val homeIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                views.setOnClickPendingIntent(
                    R.id.widget_memo_header_title,
                    PendingIntent.getActivity(
                        context,
                        widgetId + 30_000,
                        homeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                // 点击 "+ 记一条" 直达新建备忘
                val addIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("quick_type", "memo")
                }
                views.setOnClickPendingIntent(
                    R.id.widget_memo_add_btn,
                    PendingIntent.getActivity(
                        context,
                        widgetId + 40_000,
                        addIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                if (topMemos.isEmpty()) {
                    views.setViewVisibility(R.id.widget_memo_empty, View.VISIBLE)
                    rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_memo_empty, View.GONE)
                    for (i in rowIds.indices) {
                        val rowViewId = rowIds[i]
                        val memo = topMemos.getOrNull(i)
                        if (memo == null) {
                            views.setViewVisibility(rowViewId, View.GONE)
                        } else {
                            views.setViewVisibility(rowViewId, View.VISIBLE)
                            val prefix = if (memo.isPinned) "📌 " else "• "
                            views.setTextViewText(rowViewId, prefix + memo.previewText())
                            val detailIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra("open_type", "memo")
                                putExtra("target_id", memo.id)
                            }
                            views.setOnClickPendingIntent(
                                rowViewId,
                                PendingIntent.getActivity(
                                    context,
                                    widgetId * 10 + 50_000 + i,
                                    detailIntent,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                            )
                        }
                    }
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

/**
 * 2×2 重要日子桌面小组件配置页：添加组件时选择要贴在桌面的日子
 */
class DayWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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

        val db = AppDatabase.getInstance(applicationContext)
        val prefs = PreferencesRepository(applicationContext)

        setContent {
            WuWangWoTheme {
                var events by remember { mutableStateOf<List<DayEventEntity>>(emptyList()) }
                val scope = rememberCoroutineScope()
                val today = remember { LocalDate.now() }

                LaunchedEffect(Unit) {
                    events = db.dayEventDao().getActiveEvents().filter { !it.isHidden }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CreamBg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ForgetMeNotFlower(size = 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("选择一个重要日子贴到桌面", style = MaterialTheme.typography.titleLarge)
                            Text("小组件会每天零点自动刷新最新天数", fontSize = 12.sp, color = InkSecondary)
                        }
                        TextButton(onClick = { finish() }) {
                            Text("取消", color = InkSecondary)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (events.isEmpty()) {
                        StickerCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                scope.launch {
                                    prefs.bindWidgetToDayEvent(appWidgetId, -1L)
                                    val mgr = AppWidgetManager.getInstance(applicationContext)
                                    DayAppWidgetProvider.updateWidgets(applicationContext, mgr, intArrayOf(appWidgetId))
                                    setResult(
                                        Activity.RESULT_OK,
                                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                    )
                                    finish()
                                }
                            }
                        ) {
                            Text("当前还没有重要日子，点此先创建空组件，稍后进 App 添加即可自动显示。", fontSize = 14.sp, color = InkSecondary)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(events, key = { it.id }) { ev ->
                                val resolved = remember(ev, today) { ev.resolve(today) }
                                StickerCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = CardWhite,
                                    borderColor = if (ev.isCountUp) WarmApricotBorder else ForgetBlueBorder,
                                    onClick = {
                                        scope.launch {
                                            prefs.bindWidgetToDayEvent(appWidgetId, ev.id)
                                            val mgr = AppWidgetManager.getInstance(applicationContext)
                                            DayAppWidgetProvider.updateWidgets(
                                                applicationContext,
                                                mgr,
                                                intArrayOf(appWidgetId)
                                            )
                                            setResult(
                                                Activity.RESULT_OK,
                                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                            )
                                            finish()
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ev.title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                                            Text(resolved.footerDateText, fontSize = 12.sp, color = InkSecondary)
                                        }
                                        Text(
                                            text = if (ev.isCountUp) "已经 ${resolved.daysCount} 天" else "还有 ${resolved.daysCount} 天",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ev.isCountUp) WarmApricotDark else ForgetBlueDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

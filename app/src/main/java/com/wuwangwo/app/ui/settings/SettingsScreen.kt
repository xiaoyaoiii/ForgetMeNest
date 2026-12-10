package com.wuwangwo.app.ui.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wuwangwo.app.BuildConfig
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.ui.components.CozyNestIllustration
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
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline
import com.wuwangwo.app.util.BackupManager
import com.wuwangwo.app.widget.DayAppWidgetProvider
import com.wuwangwo.app.widget.MemoAppWidgetProvider
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    memoCount: Int,
    dayCount: Int,
    quoteCount: Int,
    onBack: () -> Unit,
    onOpenQuoteBox: () -> Unit,
    onChangeDefaultTab: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isBusy by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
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
        Toast.makeText(
            context,
            if (granted) "已开启本地定时提醒通知" else "未授予通知权限，可在系统设置中随时开启",
            Toast.LENGTH_SHORT
        ).show()
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                BackupManager.exportFullZip(context, uri)
                    .onSuccess { stats ->
                        Toast.makeText(
                            context,
                            "备份成功：${stats.memoCount}条备忘、${stats.dayCount}个日子、${stats.quoteCount}条拾句、${stats.imageCount}张图片",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "导出备份失败：${err.message}", Toast.LENGTH_LONG).show()
                    }
                isBusy = false
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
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
            Text("小窝设置与备份", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 品牌与统计卡片
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = CardWhite,
                borderColor = ForgetBlueBorder,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CozyNestIllustration(size = 70.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("勿忘窝", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ForgetBlueSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(BuildConfig.VERSION_NAME, fontSize = 11.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "100% 纯本地离线存储 · 无广告无云端打扰",
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "已收纳 $memoCount 条备忘 · $dayCount 个日子 · $quoteCount 句好话",
                            fontSize = 12.sp,
                            color = ForgetBlueDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 偏好与拾句盒快捷入口
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text("使用偏好", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                Text("打开 App 默认进入页面", fontSize = 12.5.sp, color = InkSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CreamSurfaceSubtle)
                        .padding(4.dp)
                ) {
                    listOf(
                        "MEMO" to "备忘（含顶部拾句签）",
                        "DAYS" to "日子（倒数与纪念日）"
                    ).forEach { (tabCode, label) ->
                        val active = prefs.defaultTab == tabCode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) ForgetBlue else Color.Transparent)
                                .clickable { onChangeDefaultTab(tabCode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) CardWhite else InkSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ForgetBlueSoft)
                        .clickable(onClick = onOpenQuoteBox)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ForgetMeNotFlower(size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("打开「拾句盒」管理全部优美句子", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = ForgetBlueDark)
                    }
                    Text("$quoteCount 句 ›", fontSize = 12.5.sp, color = ForgetBlueDark)
                }
            }

            // 本地提醒与桌面小组件一键添加
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Widgets, contentDescription = null, tint = ForgetBlue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("本地提醒与桌面小组件", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("系统提醒通知权限", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (hasNotifPermission) "已开启（备忘与重要日子可正常到点提醒）" else "尚未开启，点击右侧授权",
                            fontSize = 12.sp,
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

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = WarmOutline)
                Spacer(Modifier.height(12.dp))

                Text("一键固定桌面小组件（也可在手机桌面长按添加）", fontSize = 12.5.sp, color = InkSecondary)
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
                                Toast.makeText(context, "请在手机桌面空白处双指捏合或长按添加「勿忘窝」组件", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ 重要日子 (2×2)", fontSize = 12.sp, color = ForgetBlueDark)
                    }
                    OutlinedButton(
                        onClick = {
                            val mgr = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, MemoAppWidgetProvider::class.java)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(provider, null, null)
                            } else {
                                Toast.makeText(context, "请在手机桌面空白处双指捏合或长按添加「勿忘窝」组件", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ 置顶备忘 (4×2)", fontSize = 12.sp, color = ForgetBlueDark)
                    }
                }
            }

            // 本地完整备份与恢复（.zip 含文字与图片）
            StickerCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Backup, contentDescription = null, tint = ForgetBlue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("一键本地完整备份与恢复", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "打包导出为单一 .zip 文件，完整包含备忘、勾选清单、重要日子、倒数本、拾句盒以及全部备忘本地图片，换手机也能无损迁移。",
                    fontSize = 12.5.sp,
                    color = InkSecondary,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(12.dp))

                if (isBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ForgetBlue, strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在处理备份包，请稍候…", fontSize = 13.sp, color = ForgetBlueDark)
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("导出 .zip 备份", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, tint = ForgetBlueDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("从 .zip 恢复", fontSize = 13.sp, color = ForgetBlueDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = CreamBg,
            shape = RoundedCornerShape(24.dp),
            title = { Text("选择备份恢复方式") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• 合并导入（推荐）：保留当前手机里已有的数据，自动跳过重复项并导入备份中的新记录与图片。",
                        fontSize = 13.sp,
                        color = InkPrimary
                    )
                    Text(
                        "• 覆盖恢复：清空当前所有本地数据，完全还原为该备份包的状态。",
                        fontSize = 13.sp,
                        color = InkSecondary
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            val target = uri
                            pendingRestoreUri = null
                            isBusy = true
                            scope.launch {
                                BackupManager.importFullZip(context, target, overwriteExisting = true)
                                    .onSuccess { stats ->
                                        Toast.makeText(
                                            context,
                                            "覆盖恢复完成：${stats.memoCount}条备忘、${stats.dayCount}个日子、${stats.quoteCount}条拾句",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(context, "恢复失败：${err.message}", Toast.LENGTH_LONG).show()
                                    }
                                isBusy = false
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
                            isBusy = true
                            scope.launch {
                                BackupManager.importFullZip(context, target, overwriteExisting = false)
                                    .onSuccess { stats ->
                                        Toast.makeText(
                                            context,
                                            "合并导入完成（解析 ${stats.memoCount} 条备忘 / ${stats.dayCount} 个日子 / ${stats.quoteCount} 句拾句）",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(context, "导入失败：${err.message}", Toast.LENGTH_LONG).show()
                                    }
                                isBusy = false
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
}

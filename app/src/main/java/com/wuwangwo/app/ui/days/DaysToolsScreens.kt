package com.wuwangwo.app.ui.days

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.ui.components.CartoonPillChip
import com.wuwangwo.app.ui.components.ForgetMeNotFlower
import com.wuwangwo.app.ui.components.LunarSolarDatePickerDialog
import com.wuwangwo.app.ui.components.StickerCard
import com.wuwangwo.app.ui.theme.CardWhite
import com.wuwangwo.app.ui.theme.CreamBg
import com.wuwangwo.app.ui.theme.CreamSurfaceSubtle
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.ForgetBlueBorder
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.ForgetBlueSoft
import com.wuwangwo.app.ui.theme.InkPrimary
import com.wuwangwo.app.ui.theme.InkSecondary
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotBorder
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import com.wuwangwo.app.ui.theme.WarmOutline
import com.wuwangwo.app.util.ChineseFestivals
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.PresetFestival
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * 日期计算器（支持公农历互选：1. 两日期间隔天数  2. 某日前后 N 天推算）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateCalculatorScreen(
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=间隔天数, 1=前后推算

    // Tab 0 状态
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var endDate by remember { mutableStateOf(LocalDate.now().plusDays(100)) }
    var includeFirstDay by remember { mutableStateOf(false) }
    var pickingWhich by remember { mutableIntStateOf(0) } // 0=none, 1=start, 2=end, 3=base

    // Tab 1 状态
    var baseDate by remember { mutableStateOf(LocalDate.now()) }
    var offsetDaysText by remember { mutableStateOf("100") }
    var isForward by remember { mutableStateOf(true) }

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
            ForgetMeNotFlower(size = 20.dp)
            Spacer(Modifier.width(7.dp))
            Text("日期计算器", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CreamSurfaceSubtle)
                    .padding(4.dp)
            ) {
                listOf(0 to "日期相隔天数", 1 to "前后 N 天推算").forEach { (idx, label) ->
                    val active = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (active) ForgetBlue else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) CardWhite else InkSecondary
                        )
                    }
                }
            }

            if (tab == 0) {
                DateSelectCard(
                    label = "起始日期（点击可按公历/农历选）",
                    date = startDate,
                    onClick = { pickingWhich = 1 }
                )
                DateSelectCard(
                    label = "目标日期（点击可按公历/农历选）",
                    date = endDate,
                    onClick = { pickingWhich = 2 }
                )

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("包含起始日当天（+1 天）", fontSize = 14.sp)
                        Switch(
                            checked = includeFirstDay,
                            onCheckedChange = { includeFirstDay = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CardWhite,
                                checkedTrackColor = ForgetBlue
                            )
                        )
                    }
                }

                val rawDiff = ChronoUnit.DAYS.between(startDate, endDate)
                val absDays = abs(rawDiff) + if (includeFirstDay) 1L else 0L
                val earlier = minOf(startDate, endDate)
                val later = maxOf(startDate, endDate)
                val period = Period.between(earlier, later)

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ForgetBlueSoft,
                    borderColor = ForgetBlueBorder,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Text(
                        text = if (rawDiff >= 0) "两日期相隔" else "目标早于起始日，相差",
                        fontSize = 13.sp,
                        color = ForgetBlueDark
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = absDays.toString(),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "天",
                            fontSize = 15.sp,
                            color = InkSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "折合：${absDays / 7} 周零 ${absDays % 7} 天",
                        fontSize = 13.sp,
                        color = InkSecondary
                    )
                    if (period.years > 0 || period.months > 0) {
                        Text(
                            text = "自然年月跨度：${period.years} 年 ${period.months} 个月 ${period.days} 天",
                            fontSize = 13.sp,
                            color = InkSecondary
                        )
                    }
                }
            } else {
                DateSelectCard(
                    label = "基准日期（点击可按公历/农历选）",
                    date = baseDate,
                    onClick = { pickingWhich = 3 }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CartoonPillChip(
                        text = "往后推（未来）",
                        selected = isForward,
                        onClick = { isForward = true }
                    )
                    CartoonPillChip(
                        text = "往前推（过去）",
                        selected = !isForward,
                        useApricotAccent = true,
                        onClick = { isForward = false }
                    )
                }

                OutlinedTextField(
                    value = offsetDaysText,
                    onValueChange = { input ->
                        offsetDaysText = input.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("推算天数 N") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = ForgetBlue,
                        unfocusedBorderColor = WarmOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("30", "100", "200", "365", "520", "1000").forEach { preset ->
                        CartoonPillChip(
                            text = "$preset 天",
                            selected = offsetDaysText == preset,
                            onClick = { offsetDaysText = preset }
                        )
                    }
                }

                val n = offsetDaysText.toLongOrNull() ?: 0L
                val resultDate = if (isForward) baseDate.plusDays(n) else baseDate.minusDays(n)
                val resultLunar = remember(resultDate) { ChineseLunarCalendar.solarToLunar(resultDate) }

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = WarmApricotSoft,
                    borderColor = WarmApricotBorder,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Text(
                        text = "${baseDate} ${if (isForward) "往后" else "往前"} $n 天是：",
                        fontSize = 13.sp,
                        color = WarmApricotDark
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ChineseLunarCalendar.formatSolarWithWeekday(resultDate),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "农历：${resultLunar.formatFull()}（${resultLunar.zodiac()}年）",
                        fontSize = 14.sp,
                        color = InkSecondary
                    )
                }
            }
        }
    }

    if (pickingWhich != 0) {
        val init = when (pickingWhich) {
            1 -> startDate
            2 -> endDate
            else -> baseDate
        }
        LunarSolarDatePickerDialog(
            initialSolarDate = init,
            initialIsLunar = false,
            allowCalendarSwitch = true,
            onDismiss = { pickingWhich = 0 },
            onConfirm = { pickedSolar, _, _, _, _, _ ->
                when (pickingWhich) {
                    1 -> startDate = pickedSolar
                    2 -> endDate = pickedSolar
                    3 -> baseDate = pickedSolar
                }
                pickingWhich = 0
            }
        )
    }
}

@Composable
private fun DateSelectCard(
    label: String,
    date: LocalDate,
    onClick: () -> Unit
) {
    val lunar = remember(date) { ChineseLunarCalendar.solarToLunar(date) }
    StickerCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(15.dp)
    ) {
        Text(label, fontSize = 12.sp, color = InkSecondary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = ChineseLunarCalendar.formatSolarWithWeekday(date),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        Text(
            text = "农历 ${lunar.formatFull()}",
            fontSize = 12.5.sp,
            color = InkSecondary
        )
    }
}

/**
 * 内置中国常见节日库页面（支持实时倒数预览与一键添加）
 */
@Composable
fun FestivalLibraryScreen(
    existingEvents: List<DayEventEntity>,
    onBack: () -> Unit,
    onImportFestival: (PresetFestival) -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val existingTitles = remember(existingEvents) {
        existingEvents.filter { !it.isArchived }.map { it.title.trim() }.toSet()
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
            ForgetMeNotFlower(size = 20.dp)
            Spacer(Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("中国常见节日库", style = MaterialTheme.typography.titleLarge)
                Text("支持农历/公历自动每年循环换算，一键加入倒数日", fontSize = 11.5.sp, color = InkSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ChineseFestivals.PRESETS, key = { it.key }) { preset ->
                val preview = remember(preset, today) { preset.resolvePreview(today) }
                val alreadyAdded = existingTitles.contains(preset.title)

                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CardWhite,
                    borderColor = if (preset.isLunar) WarmApricotBorder else ForgetBlueBorder,
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (preset.isLunar) WarmApricotSoft else ForgetBlueSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (preset.isLunar) "农历" else "公历",
                                        fontSize = 10.5.sp,
                                        color = if (preset.isLunar) WarmApricotDark else ForgetBlueDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(preset.subtitle, fontSize = 12.sp, color = InkSecondary)
                            Text(
                                text = "下一次：${ChineseLunarCalendar.formatSolarWithWeekday(preview.targetSolarDate)}（还有 ${preview.daysCount} 天）",
                                fontSize = 11.5.sp,
                                color = ForgetBlueDark
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        if (alreadyAdded) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CreamSurfaceSubtle)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = InkSecondary,
                                    modifier = Modifier.padding(end = 3.dp)
                                )
                                Text("已添加", fontSize = 12.sp, color = InkSecondary)
                            }
                        } else {
                            Button(
                                onClick = {
                                    onImportFestival(preset)
                                    Toast.makeText(context, "已添加「${preset.title}」倒数日", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ForgetBlue),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("+ 导入", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

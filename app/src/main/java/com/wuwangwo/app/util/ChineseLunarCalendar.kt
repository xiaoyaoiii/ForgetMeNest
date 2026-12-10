package com.wuwangwo.app.util

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class LunarDate(
    val lunarYear: Int,
    val lunarMonth: Int, // 1..12
    val lunarDay: Int,   // 1..30
    val isLeapMonth: Boolean
) {
    fun ganzhiYear(): String = ChineseLunarCalendar.ganzhiOfYear(lunarYear)
    fun zodiac(): String = ChineseLunarCalendar.zodiacOfYear(lunarYear)
    fun monthText(): String = ChineseLunarCalendar.lunarMonthText(lunarMonth, isLeapMonth)
    fun dayText(): String = ChineseLunarCalendar.lunarDayText(lunarDay)

    /** 形如：丙午(2026) 腊月 廿四 */
    fun formatFull(): String = "${ganzhiYear()}($lunarYear) ${monthText()} ${dayText()}"

    /** 形如：腊月廿四 */
    fun formatShort(): String = "${monthText()}${dayText()}"
}

enum class RepeatCycle(val code: String, val label: String) {
    NONE("NONE", "不重复"),
    WEEKLY("WEEKLY", "每周"),
    MONTHLY("MONTHLY", "每月"),
    YEARLY("YEARLY", "每年");

    companion object {
        fun fromCode(code: String?): RepeatCycle =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

data class DayResolvedInfo(
    val targetSolarDate: LocalDate,
    val targetLunarDate: LunarDate,
    val daysCount: Long,
    val headerLabel: String, // 例如 "元旦还有" / "交往已经" / "就是今天"
    val isToday: Boolean,
    val isPastCountdown: Boolean,
    val footerDateText: String
)

data class MilestoneItem(
    val title: String,
    val daysOffset: Long,
    val targetDate: LocalDate,
    val targetLunar: LunarDate,
    val remainingDays: Long // >=0 表示还有多少天，<0 表示已过去多少天
)

object ChineseLunarCalendar {

    private val SHANGHAI_ICU_TZ: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")
    private val SHANGHAI_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

    private val TIANGAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val DIZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    private val ZODIAC = arrayOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")

    private val LUNAR_MONTHS = arrayOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月"
    )

    private val LUNAR_DAYS = arrayOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    private val SOLAR_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-M-d")

    // 使用已知锚点 2000-02-05（庚辰年正月初一）自动校准 ICU EXTENDED_YEAR 偏移量
    private val EXTENDED_YEAR_OFFSET: Int by lazy {
        val anchorMillis = LocalDate.of(2000, 2, 5)
            .atTime(12, 0)
            .atZone(SHANGHAI_ZONE)
            .toInstant()
            .toEpochMilli()
        val cal = ChineseCalendar(SHANGHAI_ICU_TZ)
        cal.timeInMillis = anchorMillis
        cal.get(Calendar.EXTENDED_YEAR) - 2000
    }

    fun ganzhiOfYear(lunarYear: Int): String {
        val tg = (lunarYear - 4).mod(10)
        val dz = (lunarYear - 4).mod(12)
        return "${TIANGAN[tg]}${DIZHI[dz]}"
    }

    fun zodiacOfYear(lunarYear: Int): String {
        val dz = (lunarYear - 4).mod(12)
        return ZODIAC[dz]
    }

    fun lunarMonthText(month: Int, isLeap: Boolean): String {
        val base = LUNAR_MONTHS.getOrElse((month - 1).coerceIn(0, 11)) { "正月" }
        return if (isLeap) "闰$base" else base
    }

    fun lunarDayText(day: Int): String =
        LUNAR_DAYS.getOrElse((day - 1).coerceIn(0, 29)) { "初一" }

    fun weekdayText(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "星期一"
        DayOfWeek.TUESDAY -> "星期二"
        DayOfWeek.WEDNESDAY -> "星期三"
        DayOfWeek.THURSDAY -> "星期四"
        DayOfWeek.FRIDAY -> "星期五"
        DayOfWeek.SATURDAY -> "星期六"
        DayOfWeek.SUNDAY -> "星期日"
    }

    fun solarToLunar(date: LocalDate): LunarDate {
        val millis = date.atTime(12, 0).atZone(SHANGHAI_ZONE).toInstant().toEpochMilli()
        val cal = ChineseCalendar(SHANGHAI_ICU_TZ)
        cal.timeInMillis = millis
        val year = cal.get(Calendar.EXTENDED_YEAR) - EXTENDED_YEAR_OFFSET
        val month = cal.get(Calendar.MONTH) + 1
        val isLeap = cal.get(Calendar.IS_LEAP_MONTH) == 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return LunarDate(
            lunarYear = year,
            lunarMonth = month.coerceIn(1, 12),
            lunarDay = day.coerceIn(1, 30),
            isLeapMonth = isLeap
        )
    }

    /**
     * 查询某农历年的闰月月份（1..12），无闰月返回 0
     */
    fun getLeapMonthOfYear(lunarYear: Int): Int {
        for (m in 1..12) {
            val cal = ChineseCalendar(SHANGHAI_ICU_TZ)
            cal.clear()
            cal.set(Calendar.EXTENDED_YEAR, lunarYear + EXTENDED_YEAR_OFFSET)
            cal.set(Calendar.MONTH, m - 1)
            cal.set(Calendar.IS_LEAP_MONTH, 1)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val resolvedMonth = cal.get(Calendar.MONTH) + 1
            val resolvedLeap = cal.get(Calendar.IS_LEAP_MONTH) == 1
            if (resolvedLeap && resolvedMonth == m) {
                return m
            }
        }
        return 0
    }

    /**
     * 查询指定农历年月的实际天数（29 或 30）
     */
    fun getLunarMonthDays(lunarYear: Int, lunarMonth: Int, isLeapMonth: Boolean): Int {
        val actualLeap = isLeapMonth && (getLeapMonthOfYear(lunarYear) == lunarMonth)
        val cal = ChineseCalendar(SHANGHAI_ICU_TZ)
        cal.clear()
        cal.set(Calendar.EXTENDED_YEAR, lunarYear + EXTENDED_YEAR_OFFSET)
        cal.set(Calendar.MONTH, (lunarMonth - 1).coerceIn(0, 11))
        cal.set(Calendar.IS_LEAP_MONTH, if (actualLeap) 1 else 0)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        // 验证次月1日与当月1日差值以确保 29/30 天严格准确
        val startDate = Instant.ofEpochMilli(cal.timeInMillis).atZone(SHANGHAI_ZONE).toLocalDate()
        cal.add(Calendar.MONTH, 1)
        val nextMonthStart = Instant.ofEpochMilli(cal.timeInMillis).atZone(SHANGHAI_ZONE).toLocalDate()
        return ChronoUnit.DAYS.between(startDate, nextMonthStart).toInt().coerceIn(29, 30)
    }

    /**
     * 农历转公历：若当年无对应闰月则自动回退到同月平月；若小月只有29天则将30日自动对齐至29日（如除夕）
     */
    fun lunarToSolar(
        lunarYear: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean = false
    ): LocalDate {
        val safeMonth = lunarMonth.coerceIn(1, 12)
        val actualLeap = isLeapMonth && (getLeapMonthOfYear(lunarYear) == safeMonth)
        val maxDays = getLunarMonthDays(lunarYear, safeMonth, actualLeap)
        val safeDay = lunarDay.coerceIn(1, maxDays)

        val cal = ChineseCalendar(SHANGHAI_ICU_TZ)
        cal.clear()
        cal.set(Calendar.EXTENDED_YEAR, lunarYear + EXTENDED_YEAR_OFFSET)
        cal.set(Calendar.MONTH, safeMonth - 1)
        cal.set(Calendar.IS_LEAP_MONTH, if (actualLeap) 1 else 0)
        cal.set(Calendar.DAY_OF_MONTH, safeDay)
        cal.set(Calendar.HOUR_OF_DAY, 12)
        return Instant.ofEpochMilli(cal.timeInMillis).atZone(SHANGHAI_ZONE).toLocalDate()
    }

    fun formatSolarWithWeekday(date: LocalDate): String =
        "${date.format(SOLAR_FMT)} ${weekdayText(date)}"

    /**
     * 根据基础事件配置解析展示用目标日期、剩余/已过天数与页脚文案
     */
    fun resolveDayEvent(
        title: String,
        isCountUp: Boolean,
        includeStartDay: Boolean,
        isLunar: Boolean,
        baseSolarDate: LocalDate,
        lunarYear: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean,
        repeatCycle: RepeatCycle,
        today: LocalDate = LocalDate.now()
    ): DayResolvedInfo {
        if (isCountUp) {
            val startSolar = if (isLunar) {
                lunarToSolar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
            } else {
                baseSolarDate
            }
            val rawDiff = ChronoUnit.DAYS.between(startSolar, today)
            val displayDays = if (rawDiff >= 0) {
                rawDiff + if (includeStartDay) 1L else 0L
            } else {
                abs(rawDiff)
            }
            val startLunar = solarToLunar(startSolar)
            val header = if (rawDiff >= 0) "${title}已经" else "距离${title}还有"
            val footer = if (isLunar) startLunar.formatFull() else formatSolarWithWeekday(startSolar)
            return DayResolvedInfo(
                targetSolarDate = startSolar,
                targetLunarDate = startLunar,
                daysCount = displayDays,
                headerLabel = header,
                isToday = rawDiff == 0L,
                isPastCountdown = false,
                footerDateText = footer
            )
        } else {
            val effectiveSolar = resolveNextCountdownDate(
                isLunar = isLunar,
                baseSolarDate = baseSolarDate,
                lunarYear = lunarYear,
                lunarMonth = lunarMonth,
                lunarDay = lunarDay,
                isLeapMonth = isLeapMonth,
                repeatCycle = repeatCycle,
                today = today
            )
            val diff = ChronoUnit.DAYS.between(today, effectiveSolar)
            val targetLunar = solarToLunar(effectiveSolar)
            val header = when {
                diff > 0 -> "${title}还有"
                diff == 0L -> "${title}就是今天"
                else -> "${title}已过"
            }
            val footer = if (isLunar) targetLunar.formatFull() else formatSolarWithWeekday(effectiveSolar)
            return DayResolvedInfo(
                targetSolarDate = effectiveSolar,
                targetLunarDate = targetLunar,
                daysCount = abs(diff),
                headerLabel = header,
                isToday = diff == 0L,
                isPastCountdown = diff < 0L,
                footerDateText = footer
            )
        }
    }

    fun resolveNextCountdownDate(
        isLunar: Boolean,
        baseSolarDate: LocalDate,
        lunarYear: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean,
        repeatCycle: RepeatCycle,
        today: LocalDate = LocalDate.now()
    ): LocalDate {
        val initialDate = if (isLunar) {
            lunarToSolar(lunarYear, lunarMonth, lunarDay, isLeapMonth)
        } else {
            baseSolarDate
        }
        if (repeatCycle == RepeatCycle.NONE) return initialDate

        return when (repeatCycle) {
            RepeatCycle.NONE -> initialDate
            RepeatCycle.WEEKLY -> {
                if (!initialDate.isBefore(today)) {
                    initialDate
                } else {
                    val daysDiff = ChronoUnit.DAYS.between(initialDate, today)
                    val weeks = (daysDiff + 6) / 7
                    initialDate.plusWeeks(weeks)
                }
            }
            RepeatCycle.MONTHLY -> {
                if (isLunar) {
                    val todayLunar = solarToLunar(today)
                    var y = todayLunar.lunarYear
                    var m = todayLunar.lunarMonth
                    repeat(26) {
                        val candidate = lunarToSolar(y, m, lunarDay, false)
                        if (!candidate.isBefore(today)) return candidate
                        m += 1
                        if (m > 12) {
                            m = 1
                            y += 1
                        }
                    }
                    initialDate
                } else {
                    val targetDom = baseSolarDate.dayOfMonth
                    var ym = java.time.YearMonth.from(today)
                    repeat(24) {
                        val candidate = ym.atDay(minOf(targetDom, ym.lengthOfMonth()))
                        if (!candidate.isBefore(today)) return candidate
                        ym = ym.plusMonths(1)
                    }
                    initialDate
                }
            }
            RepeatCycle.YEARLY -> {
                if (isLunar) {
                    val todayLunar = solarToLunar(today)
                    for (y in (todayLunar.lunarYear - 1)..(todayLunar.lunarYear + 3)) {
                        val candidate = lunarToSolar(y, lunarMonth, lunarDay, isLeapMonth)
                        if (!candidate.isBefore(today)) return candidate
                    }
                    lunarToSolar(todayLunar.lunarYear + 1, lunarMonth, lunarDay, isLeapMonth)
                } else {
                    for (y in today.year..(today.year + 4)) {
                        val ym = java.time.YearMonth.of(y, baseSolarDate.month)
                        val candidate = ym.atDay(minOf(baseSolarDate.dayOfMonth, ym.lengthOfMonth()))
                        if (!candidate.isBefore(today)) return candidate
                    }
                    baseSolarDate
                }
            }
        }
    }

    /**
     * 为正数纪念日（如交往、入职、出生）生成精选里程碑时间轴
     */
    fun buildMilestones(
        startSolarDate: LocalDate,
        includeStartDay: Boolean,
        today: LocalDate = LocalDate.now()
    ): List<MilestoneItem> {
        val shift = if (includeStartDay) -1L else 0L
        val fixedDays = listOf(
            30L to "满 30 天",
            100L to "第 100 天",
            200L to "第 200 天",
            300L to "第 300 天",
            500L to "第 500 天",
            520L to "520 纪念",
            666L to "第 666 天",
            800L to "第 800 天",
            999L to "第 999 天",
            1000L to "第 1000 天",
            1314L to "1314 纪念",
            2000L to "第 2000 天",
            3000L to "第 3000 天",
            5000L to "第 5000 天"
        )
        val result = mutableListOf<MilestoneItem>()
        for ((days, name) in fixedDays) {
            val date = startSolarDate.plusDays((days + shift).coerceAtLeast(0L))
            val rem = ChronoUnit.DAYS.between(today, date)
            result.add(
                MilestoneItem(
                    title = name,
                    daysOffset = days,
                    targetDate = date,
                    targetLunar = solarToLunar(date),
                    remainingDays = rem
                )
            )
        }
        // 加入 1 ~ 15 周年及下一个即将到来的周年
        val maxYears = maxOf(10, (today.year - startSolarDate.year) + 3)
        for (yr in 1..maxYears) {
            val ym = java.time.YearMonth.of(startSolarDate.year + yr, startSolarDate.month)
            val date = ym.atDay(minOf(startSolarDate.dayOfMonth, ym.lengthOfMonth()))
            val totalDays = ChronoUnit.DAYS.between(startSolarDate, date) + if (includeStartDay) 1L else 0L
            val rem = ChronoUnit.DAYS.between(today, date)
            result.add(
                MilestoneItem(
                    title = "$yr 周年",
                    daysOffset = totalDays,
                    targetDate = date,
                    targetLunar = solarToLunar(date),
                    remainingDays = rem
                )
            )
        }
        return result.sortedBy { it.targetDate }
    }
}

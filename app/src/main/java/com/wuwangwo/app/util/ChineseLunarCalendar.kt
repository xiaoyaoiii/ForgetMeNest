package com.wuwangwo.app.util

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarMonth
import com.nlf.calendar.LunarYear
import com.nlf.calendar.Solar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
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

    /** 形如：丙午(2026) 腊月 廿九 */
    fun formatFull(): String = "${ganzhiYear()}($lunarYear) ${monthText()} ${dayText()}"

    /** 形如：正月初一 / 腊月廿九 */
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
    val headerLabel: String,
    val isToday: Boolean,
    val isPastCountdown: Boolean,
    val footerDateText: String
)

data class MilestoneItem(
    val title: String,
    val daysOffset: Long,
    val targetDate: LocalDate,
    val targetLunar: LunarDate,
    val remainingDays: Long
)

/**
 * 基于紫金山天文台《中国天文年历》与国家标准 GB/T 33661-2017（6tail/lunar 权威历算数据）
 * 精确处理定朔（如 2027-02-06 23:56 合朔 → 2026腊月小29天、2027-02-05除夕、2027-02-06春节）、闰月与二十四节气。
 */
object ChineseLunarCalendar {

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

    /**
     * 公历转农历（严格遵循紫金山天文台定朔与置闰）
     */
    fun solarToLunar(date: LocalDate): LunarDate {
        val lunar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth).lunar
        val rawMonth = lunar.month
        val isLeap = rawMonth < 0
        val absMonth = abs(rawMonth).coerceIn(1, 12)
        return LunarDate(
            lunarYear = lunar.year,
            lunarMonth = absMonth,
            lunarDay = lunar.day.coerceIn(1, 30),
            isLeapMonth = isLeap
        )
    }

    /**
     * 查询某农历年的闰月月份（1..12），无闰月返回 0
     */
    fun getLeapMonthOfYear(lunarYear: Int): Int {
        return runCatching {
            LunarYear.fromYear(lunarYear).leapMonth
        }.getOrDefault(0).coerceIn(0, 12)
    }

    /**
     * 查询指定农历年月的实际准确天数（29 或 30）
     */
    fun getLunarMonthDays(lunarYear: Int, lunarMonth: Int, isLeapMonth: Boolean): Int {
        val safeMonth = lunarMonth.coerceIn(1, 12)
        val actualLeap = isLeapMonth && (getLeapMonthOfYear(lunarYear) == safeMonth)
        val signedMonth = if (actualLeap) -safeMonth else safeMonth
        return runCatching {
            LunarMonth.fromYm(lunarYear, signedMonth)?.dayCount ?: 29
        }.getOrDefault(29).coerceIn(29, 30)
    }

    /**
     * 农历转公历：
     * 1. 若当年无对应闰月，自动回退至同月平月；
     * 2. 若当年该月为小月（29天，如 2026丙午年腊月），传入 30 日（如除夕“腊月三十”）会自动精准对齐到 29 日（2027-02-05 腊月廿九），绝不越界到次月初一！
     */
    fun lunarToSolar(
        lunarYear: Int,
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean = false
    ): LocalDate {
        val safeMonth = lunarMonth.coerceIn(1, 12)
        val actualLeap = isLeapMonth && (getLeapMonthOfYear(lunarYear) == safeMonth)
        val signedMonth = if (actualLeap) -safeMonth else safeMonth
        val maxDays = getLunarMonthDays(lunarYear, safeMonth, actualLeap)
        val safeDay = lunarDay.coerceIn(1, maxDays)

        val solar = Lunar.fromYmd(lunarYear, signedMonth, safeDay).solar
        return LocalDate.of(solar.year, solar.month, solar.day)
    }

    /**
     * 精确查询指定公历年的二十四节气日期（如 "清明"、"冬至"）
     */
    fun findSolarTermDateInYear(solarYear: Int, termName: String): LocalDate? {
        val searchRange = when (termName) {
            "清明" -> 4 to (3..6)
            "冬至" -> 12 to (20..23)
            else -> null
        }
        if (searchRange != null) {
            val (month, days) = searchRange
            for (d in days) {
                val s = Solar.fromYmd(solarYear, month, d)
                if (s.lunar.jieQi == termName) {
                    return LocalDate.of(solarYear, month, d)
                }
            }
        }
        return runCatching {
            val table = Lunar.fromYmd(solarYear, 6, 1).jieQiTable
            table[termName]?.let { LocalDate.of(it.year, it.month, it.day) }
        }.getOrNull()
    }

    fun formatSolarCompact(date: LocalDate): String = date.format(SOLAR_FMT)

    fun formatSolarWithWeekday(date: LocalDate): String =
        "${date.format(SOLAR_FMT)} ${weekdayText(date)}"

    /**
     * 主页卡片底栏格式：农历事件直观同显「公历 · 简明农历」（如 2027-2-6 · 正月初一），一眼核对无误
     */
    fun formatCardFooter(solarDate: LocalDate, lunarDate: LunarDate, isLunarEvent: Boolean): String {
        return if (isLunarEvent) {
            "${formatSolarCompact(solarDate)} · ${lunarDate.formatShort()}"
        } else {
            formatSolarWithWeekday(solarDate)
        }
    }

    private fun solarTermKeyForTitle(title: String, isLunar: Boolean): String? {
        if (isLunar) return null
        return when (title.trim()) {
            "清明", "清明节" -> "清明"
            "冬至", "冬至节" -> "冬至"
            else -> null
        }
    }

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
            val footer = formatCardFooter(startSolar, startLunar, isLunar)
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
                title = title,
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
            val footer = formatCardFooter(effectiveSolar, targetLunar, isLunar)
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
        today: LocalDate = LocalDate.now(),
        title: String = ""
    ): LocalDate {
        val termName = solarTermKeyForTitle(title, isLunar)
        if (termName != null && repeatCycle == RepeatCycle.YEARLY) {
            for (y in today.year..(today.year + 3)) {
                val termDate = findSolarTermDateInYear(y, termName)
                if (termDate != null && !termDate.isBefore(today)) {
                    return termDate
                }
            }
        }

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
                    var ym = YearMonth.from(today)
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
                        val ym = YearMonth.of(y, baseSolarDate.month)
                        val candidate = ym.atDay(minOf(baseSolarDate.dayOfMonth, ym.lengthOfMonth()))
                        if (!candidate.isBefore(today)) return candidate
                    }
                    baseSolarDate
                }
            }
        }
    }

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
        val maxYears = maxOf(10, (today.year - startSolarDate.year) + 3)
        for (yr in 1..maxYears) {
            val ym = YearMonth.of(startSolarDate.year + yr, startSolarDate.month)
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

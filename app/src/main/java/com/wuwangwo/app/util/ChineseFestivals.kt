package com.wuwangwo.app.util

import java.time.LocalDate

data class PresetFestival(
    val key: String,
    val title: String,
    val subtitle: String,
    val isLunar: Boolean,
    val month: Int,
    val day: Int,
    val defaultBookName: String = "生活",
    val solarTermName: String? = null
) {
    fun resolvePreview(today: LocalDate = LocalDate.now()): DayResolvedInfo {
        val baseSolar = when {
            solarTermName != null -> {
                ChineseLunarCalendar.findSolarTermDateInYear(today.year, solarTermName)
                    ?.takeIf { !it.isBefore(today) }
                    ?: ChineseLunarCalendar.findSolarTermDateInYear(today.year + 1, solarTermName)
                    ?: LocalDate.of(today.year, month, day)
            }
            isLunar -> {
                val todayLunar = ChineseLunarCalendar.solarToLunar(today)
                ChineseLunarCalendar.lunarToSolar(todayLunar.lunarYear, month, day, false)
            }
            else -> LocalDate.of(today.year, month, day)
        }
        return ChineseLunarCalendar.resolveDayEvent(
            title = title,
            isCountUp = false,
            includeStartDay = false,
            isLunar = isLunar,
            baseSolarDate = baseSolar,
            lunarYear = ChineseLunarCalendar.solarToLunar(today).lunarYear,
            lunarMonth = month,
            lunarDay = day,
            isLeapMonth = false,
            repeatCycle = RepeatCycle.YEARLY,
            today = today
        )
    }
}

object ChineseFestivals {
    val PRESETS: List<PresetFestival> = listOf(
        PresetFestival("new_year", "元旦", "公历 1月1日 · 每年循环", false, 1, 1, "生活"),
        PresetFestival("chinese_ny_eve", "除夕", "农历 腊月最后一天(小月廿九/大月三十) · 团圆夜", true, 12, 30, "生活"),
        PresetFestival("spring_festival", "春节", "农历 正月初一 · 新春大吉", true, 1, 1, "生活"),
        PresetFestival("lantern", "元宵节", "农历 正月十五 · 灯火团圆", true, 1, 15, "生活"),
        PresetFestival("valentine", "情人节", "公历 2月14日 · 浪漫纪念", false, 2, 14, "纪念日"),
        PresetFestival("longtaitou", "龙抬头", "农历 二月初二 · 春回大地", true, 2, 2, "生活"),
        PresetFestival("womens_day", "妇女节", "公历 3月8日 · 温柔闪耀", false, 3, 8, "生活"),
        PresetFestival("qingming", "清明", "二十四节气精确推算(4月4/5日) · 踏青思远", false, 4, 4, "生活", solarTermName = "清明"),
        PresetFestival("labor_day", "劳动节", "公历 5月1日 · 小长假", false, 5, 1, "生活"),
        PresetFestival("dragon_boat", "端午节", "农历 五月初五 · 粽香安康", true, 5, 5, "生活"),
        PresetFestival("childrens_day", "儿童节", "公历 6月1日 · 童心未泯", false, 6, 1, "生活"),
        PresetFestival("qixi", "七夕", "农历 七月初七 · 星河浪漫", true, 7, 7, "纪念日"),
        PresetFestival("teachers_day", "教师节", "公历 9月10日 · 桃李芬芳", false, 9, 10, "工作"),
        PresetFestival("mid_autumn", "中秋节", "农历 八月十五 · 花好月圆", true, 8, 15, "生活"),
        PresetFestival("national_day", "国庆节", "公历 10月1日 · 黄金周假期", false, 10, 1, "生活"),
        PresetFestival("chongyang", "重阳节", "农历 九月初九 · 登高敬老", true, 9, 9, "生活"),
        PresetFestival("winter_solstice", "冬至", "二十四节气精确推算(12月21/22日) · 冬至大如年", false, 12, 22, "生活", solarTermName = "冬至"),
        PresetFestival("laba", "腊八节", "农历 腊月初八 · 过了腊八就是年", true, 12, 8, "生活"),
        PresetFestival("xiaonian", "北方小年", "农历 腊月廿三 · 迎祥纳福", true, 12, 23, "生活")
    )
}

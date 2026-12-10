package com.wuwangwo.app

import android.app.Application
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.AppRepository
import com.wuwangwo.app.data.AppSyncHooks
import com.wuwangwo.app.data.PreferencesRepository
import com.wuwangwo.app.reminder.ReminderScheduler
import com.wuwangwo.app.util.ApkAutoUpdater
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.RepeatCycle
import com.wuwangwo.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class WuWangWoApp : Application() {

    lateinit var repository: AppRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesRepository(this)
        repository = AppRepository(this, db, prefs)

        AppSyncHooks.onMemosChanged = { ctx ->
            ReminderScheduler.syncAllAsync(ctx)
            WidgetUpdater.refreshAllAsync(ctx)
        }
        AppSyncHooks.onDaysChanged = { ctx ->
            ReminderScheduler.syncAllAsync(ctx)
            WidgetUpdater.refreshAllAsync(ctx)
        }

        appScope.launch {
            prefs.ensureFirstJoinRecorded()
            ApkAutoUpdater.cleanOldApkCache(this@WuWangWoApp)
            calibrateExistingCalendarEvents(db)
            ReminderScheduler.syncAllSuspend(this@WuWangWoApp)
            WidgetUpdater.refreshAllSuspend(this@WuWangWoApp)
        }
    }

    /**
     * 自动校准升级前旧版本由系统 ICU 误差写入的农历与节气公历基准日，无需用户手动删除重建
     */
    private suspend fun calibrateExistingCalendarEvents(db: AppDatabase) {
        runCatching {
            val today = LocalDate.now()
            val allEvents = db.dayEventDao().getAll()
            for (ev in allEvents) {
                val expectedSolar = if (ev.isLunar) {
                    if (!ev.isCountUp && RepeatCycle.fromCode(ev.repeatType) != RepeatCycle.NONE) {
                        ChineseLunarCalendar.resolveNextCountdownDate(
                            title = ev.title,
                            isLunar = true,
                            baseSolarDate = LocalDate.ofEpochDay(ev.solarEpochDay),
                            lunarYear = ev.lunarYear,
                            lunarMonth = ev.lunarMonth,
                            lunarDay = ev.lunarDay,
                            isLeapMonth = ev.isLeapMonth,
                            repeatCycle = RepeatCycle.fromCode(ev.repeatType),
                            today = today
                        )
                    } else {
                        ChineseLunarCalendar.lunarToSolar(
                            lunarYear = ev.lunarYear,
                            lunarMonth = ev.lunarMonth,
                            lunarDay = ev.lunarDay,
                            isLeapMonth = ev.isLeapMonth
                        )
                    }
                } else if (!ev.isCountUp && (ev.title.trim() == "清明" || ev.title.trim() == "清明节" || ev.title.trim() == "冬至")) {
                    ChineseLunarCalendar.resolveNextCountdownDate(
                        title = ev.title,
                        isLunar = false,
                        baseSolarDate = LocalDate.ofEpochDay(ev.solarEpochDay),
                        lunarYear = ev.lunarYear,
                        lunarMonth = ev.lunarMonth,
                        lunarDay = ev.lunarDay,
                        isLeapMonth = false,
                        repeatCycle = RepeatCycle.YEARLY,
                        today = today
                    )
                } else {
                    null
                }

                if (expectedSolar != null && expectedSolar.toEpochDay() != ev.solarEpochDay) {
                    val syncedLunar = ChineseLunarCalendar.solarToLunar(expectedSolar)
                    db.dayEventDao().update(
                        ev.copy(
                            solarEpochDay = expectedSolar.toEpochDay(),
                            lunarYear = if (ev.isLunar && !ev.isCountUp && ev.repeatType == "YEARLY") syncedLunar.lunarYear else ev.lunarYear
                        )
                    )
                }
            }
        }
    }
}

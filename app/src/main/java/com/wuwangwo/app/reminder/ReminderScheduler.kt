package com.wuwangwo.app.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.RepeatCycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL_MEMO = "wuwangwo_memo_reminders"
    const val CHANNEL_DAYS = "wuwangwo_day_reminders"

    const val ACTION_MEMO_ALARM = "com.wuwangwo.app.ACTION_MEMO_ALARM"
    const val ACTION_DAY_ALARM = "com.wuwangwo.app.ACTION_DAY_ALARM"
    const val ACTION_MIDNIGHT_TICK = "com.wuwangwo.app.ACTION_MIDNIGHT_TICK"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureNotificationChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val memoChannel = NotificationChannel(
            CHANNEL_MEMO,
            "备忘定时提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "勿忘窝备忘与待办清单到点提醒"
        }
        val dayChannel = NotificationChannel(
            CHANNEL_DAYS,
            "重要日子与纪念日提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "勿忘窝倒数日与纪念日提前提醒"
        }
        nm.createNotificationChannel(memoChannel)
        nm.createNotificationChannel(dayChannel)
    }

    fun syncAllAsync(context: Context) {
        val appCtx = context.applicationContext
        bgScope.launch {
            syncAllSuspend(appCtx)
        }
    }

    suspend fun syncAllSuspend(context: Context) {
        ensureNotificationChannels(context)
        val db = AppDatabase.getInstance(context)
        val now = System.currentTimeMillis()

        // 1. 同步所有未送达的备忘提醒
        val pendingMemos = db.memoDao().getPendingReminders()
        for (memo in pendingMemos) {
            val triggerAt = memo.reminderAtMillis ?: continue
            if (triggerAt > now - 60_000L) {
                scheduleMemoAlarm(context, memo, triggerAt.coerceAtLeast(now + 1500L))
            }
        }

        // 2. 同步所有未归档的重要日子提醒
        val activeEvents = db.dayEventDao().getActiveEvents()
        for (ev in activeEvents) {
            scheduleNextDayEventAlarms(context, ev, now)
        }

        // 3. 每日零点刷新桌面小组件天数
        scheduleMidnightTick(context)
    }

    private fun scheduleMemoAlarm(context: Context, memo: MemoEntity, triggerAtMillis: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MEMO_ALARM
            putExtra("memo_id", memo.id)
            putExtra("title", memo.title.ifBlank { "勿忘窝 · 备忘提醒" })
            putExtra("body", memo.previewText())
        }
        val reqCode = (100_000 + (memo.id % 800_000)).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setSafeAlarm(context, triggerAtMillis, pi)
    }

    private fun scheduleNextDayEventAlarms(context: Context, event: DayEventEntity, nowMillis: Long) {
        if (!event.remindSameDay && !event.remind1DayBefore && !event.remind7DaysBefore) return
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val remindTime = LocalTime.of(event.remindHour.coerceIn(0, 23), event.remindMinute.coerceIn(0, 59))

        val targetPair: Pair<LocalDate, String>? = if (!event.isCountUp) {
                val nextDate = ChineseLunarCalendar.resolveNextCountdownDate(
                title = event.title,
                isLunar = event.isLunar,
                baseSolarDate = LocalDate.ofEpochDay(event.solarEpochDay),
                lunarYear = event.lunarYear,
                lunarMonth = event.lunarMonth,
                lunarDay = event.lunarDay,
                isLeapMonth = event.isLeapMonth,
                repeatCycle = RepeatCycle.fromCode(event.repeatType),
                today = today
            )
            nextDate to event.title
        } else {
            val startSolar = if (event.isLunar) {
                ChineseLunarCalendar.lunarToSolar(event.lunarYear, event.lunarMonth, event.lunarDay, event.isLeapMonth)
            } else {
                LocalDate.ofEpochDay(event.solarEpochDay)
            }
            val nextMs = ChineseLunarCalendar.buildMilestones(startSolar, event.includeStartDay, today)
                .firstOrNull { it.remainingDays >= 0 }
            nextMs?.let { it.targetDate to "${event.title} · ${it.title}" }
        }

        val (targetDate, labelTitle) = targetPair ?: return
        val offsets = buildList {
            if (event.remindSameDay) add(0)
            if (event.remind1DayBefore) add(1)
            if (event.remind7DaysBefore) add(7)
        }

        for (daysBefore in offsets) {
            val alarmDate = targetDate.minusDays(daysBefore.toLong())
            val triggerMillis = LocalDateTime.of(alarmDate, remindTime).atZone(zone).toInstant().toEpochMilli()
            if (triggerMillis <= nowMillis) continue

            val body = when (daysBefore) {
                0 -> "今天就是「$labelTitle」啦，记得留心这个特别的日子。"
                1 -> "明天就是「$labelTitle」了（提前 1 天提醒）。"
                else -> "距离「$labelTitle」还有 $daysBefore 天。"
            }
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_DAY_ALARM
                putExtra("day_id", event.id)
                putExtra("title", labelTitle)
                putExtra("body", body)
            }
            val reqCode = (1_000_000 + ((event.id * 10 + daysBefore) % 8_000_000)).toInt()
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setSafeAlarm(context, triggerMillis, pi)
        }
    }

    fun scheduleMidnightTick(context: Context) {
        val nextMidnight = LocalDate.now().plusDays(1).atTime(0, 1)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_TICK
        }
        val pi = PendingIntent.getBroadcast(
            context,
            999_991,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, pi)
    }

    private fun setSafeAlarm(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }.onFailure {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}

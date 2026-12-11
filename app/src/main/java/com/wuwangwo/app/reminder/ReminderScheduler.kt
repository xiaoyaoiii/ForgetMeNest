package com.wuwangwo.app.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wuwangwo.app.MainActivity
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
    const val CHANNEL_MEMO = "wuwangwo_memo_alarm_v2"
    const val CHANNEL_DAYS = "wuwangwo_day_alarm_v2"

    const val ACTION_MEMO_ALARM = "com.wuwangwo.app.ACTION_MEMO_ALARM"
    const val ACTION_DAY_ALARM = "com.wuwangwo.app.ACTION_DAY_ALARM"
    const val ACTION_TEST_ALARM = "com.wuwangwo.app.ACTION_TEST_ALARM"
    const val ACTION_MIDNIGHT_TICK = "com.wuwangwo.app.ACTION_MIDNIGHT_TICK"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun ensureNotificationChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val memoChannel = NotificationChannel(
            CHANNEL_MEMO,
            "随记定时提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "勿忘窝随记与待办清单准点提醒"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 260, 150, 260)
            if (soundUri != null) setSound(soundUri, audioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val dayChannel = NotificationChannel(
            CHANNEL_DAYS,
            "重要时光与纪念日提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "勿忘窝倒数日与纪念日提前提醒"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 260, 150, 260)
            if (soundUri != null) setSound(soundUri, audioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(memoChannel)
        nm.createNotificationChannel(dayChannel)
    }

    fun scheduleTestReminder(context: Context, delaySeconds: Int = 5) {
        ensureNotificationChannels(context)
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TEST_ALARM
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            999_888,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmClockExact(context, triggerAt, pi)
    }

    fun cancelMemoAlarm(context: Context, memoId: Long) {
        if (memoId <= 0L) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MEMO_ALARM
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val reqCode = (100_000 + (memoId % 800_000)).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(pi)
            pi.cancel()
        }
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

        // 1. 同步所有未送达的随记提醒
        val pendingMemos = db.memoDao().getPendingReminders()
        for (memo in pendingMemos) {
            val triggerAt = memo.reminderAtMillis ?: continue
            if (triggerAt > now - 60_000L) {
                scheduleMemoAlarm(context, memo, triggerAt.coerceAtLeast(now + 1200L))
            }
        }

        // 2. 同步所有未归档的重要时光提醒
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
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra("memo_id", memo.id)
            putExtra("title", memo.title.ifBlank { "勿忘窝 · 随记提醒" })
            putExtra("body", memo.previewText())
        }
        val reqCode = (100_000 + (memo.id % 800_000)).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmClockExact(context, triggerAtMillis, pi)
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
            if (!startSolar.isBefore(today)) {
                startSolar to event.title
            } else {
                val nextMs = ChineseLunarCalendar.buildMilestones(startSolar, event.includeStartDay, today)
                    .firstOrNull { it.remainingDays >= 0 }
                nextMs?.let { it.targetDate to "${event.title} · ${it.title}" }
            }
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
                addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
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
            setAlarmClockExact(context, triggerMillis, pi)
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

    /**
     * 使用系统最高优先级 AlarmClock 通道调度用户提醒，彻底免受 Doze 休眠与国产 ROM 后台延迟影响
     */
    private fun setAlarmClockExact(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showAppPi = PendingIntent.getActivity(
            context,
            999_001,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showAppPi), pi)
        }.onFailure {
            runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }.onFailure {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }
}

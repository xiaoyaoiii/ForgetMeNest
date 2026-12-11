package com.wuwangwo.app.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wuwangwo.app.MainActivity
import com.wuwangwo.app.R
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderScheduler.ensureNotificationChannels(context)
                when (action) {
                    ReminderScheduler.ACTION_MEMO_ALARM -> {
                        val memoId = intent.getLongExtra("memo_id", -1L)
                        val title = intent.getStringExtra("title") ?: "勿忘窝 · 随记提醒"
                        val body = intent.getStringExtra("body") ?: "你有一条待查看的随记"
                        if (memoId > 0) {
                            val db = AppDatabase.getInstance(context)
                            db.memoDao().getById(memoId)?.let { m ->
                                db.memoDao().update(m.copy(reminderDelivered = true))
                            }
                        }
                        postNotification(
                            context = context,
                            channelId = ReminderScheduler.CHANNEL_MEMO,
                            notifId = (200_000 + (memoId.coerceAtLeast(1L) % 500_000)).toInt(),
                            title = title,
                            body = body,
                            openType = "memo",
                            targetId = memoId
                        )
                    }

                    ReminderScheduler.ACTION_DAY_ALARM -> {
                        val dayId = intent.getLongExtra("day_id", -1L)
                        val title = intent.getStringExtra("title") ?: "重要时光提醒"
                        val body = intent.getStringExtra("body") ?: "来看看这个值得纪念的日子吧"
                        postNotification(
                            context = context,
                            channelId = ReminderScheduler.CHANNEL_DAYS,
                            notifId = (700_000 + (dayId.coerceAtLeast(1L) % 500_000)).toInt(),
                            title = title,
                            body = body,
                            openType = "day",
                            targetId = dayId
                        )
                        ReminderScheduler.syncAllSuspend(context)
                    }

                    ReminderScheduler.ACTION_TEST_ALARM -> {
                        postNotification(
                            context = context,
                            channelId = ReminderScheduler.CHANNEL_MEMO,
                            notifId = 888_888,
                            title = "勿忘窝 · 提醒功能测试成功",
                            body = "准点提醒通知、提示音与震动均工作正常！",
                            openType = "",
                            targetId = -1L
                        )
                    }

                    ReminderScheduler.ACTION_MIDNIGHT_TICK -> {
                        WidgetUpdater.refreshAllSuspend(context)
                        ReminderScheduler.syncAllSuspend(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String,
        openType: String,
        targetId: Long
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openType.isNotBlank()) putExtra("open_type", openType)
            if (targetId > 0) putExtra("target_id", targetId)
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_nest)
            .setColor(0xFF5C88B8.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderScheduler.syncAllSuspend(context)
                WidgetUpdater.refreshAllSuspend(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

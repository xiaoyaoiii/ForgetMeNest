package com.wuwangwo.app

import android.app.Application
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.AppRepository
import com.wuwangwo.app.data.AppSyncHooks
import com.wuwangwo.app.data.PreferencesRepository
import com.wuwangwo.app.reminder.ReminderScheduler
import com.wuwangwo.app.util.ApkAutoUpdater
import com.wuwangwo.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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
        }

        ReminderScheduler.syncAllAsync(this)
        WidgetUpdater.refreshAllAsync(this)
    }
}

package com.wuwangwo.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wuwangwo_prefs")

data class UserPrefs(
    val defaultTab: String = "MEMO", // MEMO or DAYS
    val memoGridMode: Boolean = true,
    val dayGridMode: Boolean = true,
    val pinnedQuoteId: Long = -1L, // >0 表示锁定某句常驻首页纸签
    val quoteStarredOnly: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_TAB = stringPreferencesKey("default_tab")
        val MEMO_GRID_MODE = booleanPreferencesKey("memo_grid_mode")
        val DAY_GRID_MODE = booleanPreferencesKey("day_grid_mode")
        val PINNED_QUOTE_ID = longPreferencesKey("pinned_quote_id")
        val QUOTE_STARRED_ONLY = booleanPreferencesKey("quote_starred_only")
        fun widgetDayKey(appWidgetId: Int) = longPreferencesKey("widget_day_$appWidgetId")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            defaultTab = prefs[Keys.DEFAULT_TAB] ?: "MEMO",
            memoGridMode = prefs[Keys.MEMO_GRID_MODE] ?: true,
            dayGridMode = prefs[Keys.DAY_GRID_MODE] ?: true,
            pinnedQuoteId = prefs[Keys.PINNED_QUOTE_ID] ?: -1L,
            quoteStarredOnly = prefs[Keys.QUOTE_STARRED_ONLY] ?: false
        )
    }

    suspend fun getSnapshot(): UserPrefs = prefsFlow.first()

    suspend fun setDefaultTab(tab: String) {
        context.dataStore.edit { it[Keys.DEFAULT_TAB] = tab }
    }

    suspend fun setMemoGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.MEMO_GRID_MODE] = grid }
    }

    suspend fun setDayGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.DAY_GRID_MODE] = grid }
    }

    suspend fun setPinnedQuoteId(quoteId: Long) {
        context.dataStore.edit { it[Keys.PINNED_QUOTE_ID] = quoteId }
    }

    suspend fun setQuoteStarredOnly(starredOnly: Boolean) {
        context.dataStore.edit { it[Keys.QUOTE_STARRED_ONLY] = starredOnly }
    }

    suspend fun bindWidgetToDayEvent(appWidgetId: Int, dayEventId: Long) {
        context.dataStore.edit { it[Keys.widgetDayKey(appWidgetId)] = dayEventId }
    }

    suspend fun getBoundDayEventId(appWidgetId: Int): Long =
        context.dataStore.data.first()[Keys.widgetDayKey(appWidgetId)] ?: -1L

    suspend fun removeWidgetBinding(appWidgetId: Int) {
        context.dataStore.edit { it.remove(Keys.widgetDayKey(appWidgetId)) }
    }
}

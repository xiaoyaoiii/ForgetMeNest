package com.wuwangwo.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wuwangwo.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "wuwangwo_prefs")

enum class AppFontStyle(val key: String, val title: String, val desc: String) {
    SANS("SANS", "现代黑体（默认）", "干净圆润的无衬线字体，日常高频阅读清爽顺眼"),
    SERIF("SERIF", "人文书宋", "温润典雅的衬线书卷质感，适合品读拾句与长篇随记"),
    MONO("MONO", "等宽几何体", "数字与字符严整对齐，克制理性的手账秩序感"),
    CUSTOM("CUSTOM", "自定义本地字体", "使用从手机导入的 .ttf / .otf 专属字体文件");

    companion object {
        fun fromKey(key: String?): AppFontStyle =
            entries.firstOrNull { it.key == key } ?: SANS
    }
}

enum class AppFontScale(val level: Int, val title: String, val scaleFactor: Float) {
    COMPACT(0, "紧凑小字", 0.93f),
    STANDARD(1, "标准舒适", 1.00f),
    LARGE(2, "清晰大字", 1.08f);

    companion object {
        fun fromLevel(level: Int?): AppFontScale =
            entries.firstOrNull { it.level == level } ?: STANDARD
    }
}

data class UserPrefs(
    val defaultTab: String = "MEMO", // MEMO(随记) or DAYS(时光)
    val memoGridMode: Boolean = true,
    val dayGridMode: Boolean = true,
    val pinnedQuoteId: Long = -1L,
    val quoteStarredOnly: Boolean = false,
    val showQuoteSlip: Boolean = true,
    val userNickname: String = "小窝主人",
    val userBio: String = "把温柔的日常与时光，轻轻收进窝里",
    val avatarSpec: String = "PRESET:0",
    val firstJoinEpochDay: Long = LocalDate.now().toEpochDay(),
    val fontStyle: AppFontStyle = AppFontStyle.SANS,
    val fontScale: AppFontScale = AppFontScale.STANDARD,
    val customFontPath: String = "",
    val customFontName: String = "",
    val preferMirrorFirst: Boolean = true,
    val dailySilentUpdateCheck: Boolean = true,
    val lastSilentCheckEpochDay: Long = 0L,
    val discoveredRemoteVersion: String = ""
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_TAB = stringPreferencesKey("default_tab")
        val MEMO_GRID_MODE = booleanPreferencesKey("memo_grid_mode")
        val DAY_GRID_MODE = booleanPreferencesKey("day_grid_mode")
        val PINNED_QUOTE_ID = longPreferencesKey("pinned_quote_id")
        val QUOTE_STARRED_ONLY = booleanPreferencesKey("quote_starred_only")
        val SHOW_QUOTE_SLIP = booleanPreferencesKey("show_quote_slip")

        val USER_NICKNAME = stringPreferencesKey("user_nickname")
        val USER_BIO = stringPreferencesKey("user_bio")
        val AVATAR_SPEC = stringPreferencesKey("avatar_spec")
        val FIRST_JOIN_EPOCH_DAY = longPreferencesKey("first_join_epoch_day")

        val FONT_STYLE = stringPreferencesKey("app_font_style")
        val FONT_SCALE = intPreferencesKey("app_font_scale")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")

        val PREFER_MIRROR_FIRST = booleanPreferencesKey("prefer_mirror_first")
        val DAILY_SILENT_CHECK = booleanPreferencesKey("daily_silent_update_check")
        val LAST_SILENT_CHECK_DAY = longPreferencesKey("last_silent_check_epoch_day")
        val DISCOVERED_REMOTE_VER = stringPreferencesKey("discovered_remote_version")
        val PENDING_PIN_WIDGET_DAY_ID = longPreferencesKey("pending_pin_widget_day_id")

        fun widgetDayKey(appWidgetId: Int) = longPreferencesKey("widget_day_$appWidgetId")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val rawStyle = AppFontStyle.fromKey(prefs[Keys.FONT_STYLE])
        val cPath = prefs[Keys.CUSTOM_FONT_PATH].orEmpty()
        val effectiveStyle = if (rawStyle == AppFontStyle.CUSTOM && cPath.isBlank()) {
            AppFontStyle.SANS
        } else {
            rawStyle
        }
        UserPrefs(
            defaultTab = prefs[Keys.DEFAULT_TAB] ?: "MEMO",
            memoGridMode = prefs[Keys.MEMO_GRID_MODE] ?: true,
            dayGridMode = prefs[Keys.DAY_GRID_MODE] ?: true,
            pinnedQuoteId = prefs[Keys.PINNED_QUOTE_ID] ?: -1L,
            quoteStarredOnly = prefs[Keys.QUOTE_STARRED_ONLY] ?: false,
            showQuoteSlip = prefs[Keys.SHOW_QUOTE_SLIP] ?: true,
            userNickname = prefs[Keys.USER_NICKNAME] ?: "小窝主人",
            userBio = prefs[Keys.USER_BIO] ?: "把温柔的日常与时光，轻轻收进窝里",
            avatarSpec = prefs[Keys.AVATAR_SPEC] ?: "PRESET:0",
            firstJoinEpochDay = prefs[Keys.FIRST_JOIN_EPOCH_DAY] ?: LocalDate.now().toEpochDay(),
            fontStyle = effectiveStyle,
            fontScale = AppFontScale.fromLevel(prefs[Keys.FONT_SCALE]),
            customFontPath = cPath,
            customFontName = prefs[Keys.CUSTOM_FONT_NAME].orEmpty(),
            preferMirrorFirst = prefs[Keys.PREFER_MIRROR_FIRST] ?: true,
            dailySilentUpdateCheck = prefs[Keys.DAILY_SILENT_CHECK] ?: true,
            lastSilentCheckEpochDay = prefs[Keys.LAST_SILENT_CHECK_DAY] ?: 0L,
            discoveredRemoteVersion = prefs[Keys.DISCOVERED_REMOTE_VER].orEmpty()
        )
    }

    suspend fun ensureFirstJoinRecorded() {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.FIRST_JOIN_EPOCH_DAY] == null) {
                prefs[Keys.FIRST_JOIN_EPOCH_DAY] = LocalDate.now().toEpochDay()
            }
        }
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
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setQuoteStarredOnly(starredOnly: Boolean) {
        context.dataStore.edit { it[Keys.QUOTE_STARRED_ONLY] = starredOnly }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setShowQuoteSlip(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_QUOTE_SLIP] = show }
    }

    suspend fun updateProfile(nickname: String, bio: String) {
        context.dataStore.edit {
            it[Keys.USER_NICKNAME] = nickname.trim().ifEmpty { "小窝主人" }
            it[Keys.USER_BIO] = bio.trim()
        }
    }

    suspend fun setAvatarSpec(spec: String) {
        context.dataStore.edit { it[Keys.AVATAR_SPEC] = spec }
    }

    suspend fun setFontStyle(style: AppFontStyle) {
        context.dataStore.edit { it[Keys.FONT_STYLE] = style.key }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setFontScale(scale: AppFontScale) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.level }
    }

    suspend fun setCustomFont(filePath: String, displayName: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_FONT_PATH] = filePath
            it[Keys.CUSTOM_FONT_NAME] = displayName
            it[Keys.FONT_STYLE] = AppFontStyle.CUSTOM.key
        }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun clearCustomFont() {
        context.dataStore.edit {
            it.remove(Keys.CUSTOM_FONT_PATH)
            it.remove(Keys.CUSTOM_FONT_NAME)
            if (it[Keys.FONT_STYLE] == AppFontStyle.CUSTOM.key) {
                it[Keys.FONT_STYLE] = AppFontStyle.SANS.key
            }
        }
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun setPreferMirrorFirst(prefer: Boolean) {
        context.dataStore.edit { it[Keys.PREFER_MIRROR_FIRST] = prefer }
    }

    suspend fun setDailySilentUpdateCheck(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_SILENT_CHECK] = enabled }
    }

    suspend fun recordUpdateCheckResult(epochDay: Long, latestRemoteVersion: String?) {
        context.dataStore.edit {
            it[Keys.LAST_SILENT_CHECK_DAY] = epochDay
            if (!latestRemoteVersion.isNullOrBlank()) {
                it[Keys.DISCOVERED_REMOTE_VER] = latestRemoteVersion
            }
        }
    }

    suspend fun bindWidgetToDayEvent(appWidgetId: Int, dayEventId: Long) {
        context.dataStore.edit { it[Keys.widgetDayKey(appWidgetId)] = dayEventId }
    }

    suspend fun setPendingPinWidgetDayId(dayEventId: Long) {
        context.dataStore.edit { it[Keys.PENDING_PIN_WIDGET_DAY_ID] = dayEventId }
    }

    suspend fun consumePendingPinWidgetDayId(): Long {
        val id = context.dataStore.data.first()[Keys.PENDING_PIN_WIDGET_DAY_ID] ?: -1L
        if (id > 0L) {
            context.dataStore.edit { it.remove(Keys.PENDING_PIN_WIDGET_DAY_ID) }
        }
        return id
    }

    suspend fun getBoundDayEventId(appWidgetId: Int): Long =
        context.dataStore.data.first()[Keys.widgetDayKey(appWidgetId)] ?: -1L

    suspend fun removeWidgetBinding(appWidgetId: Int) {
        context.dataStore.edit { it.remove(Keys.widgetDayKey(appWidgetId)) }
    }
}

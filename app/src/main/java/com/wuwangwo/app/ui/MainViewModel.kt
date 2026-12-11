package com.wuwangwo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wuwangwo.app.BuildConfig
import com.wuwangwo.app.data.AppFontScale
import com.wuwangwo.app.data.AppFontStyle
import com.wuwangwo.app.data.AppRepository
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.util.GitHubUpdateChecker
import com.wuwangwo.app.util.PresetFestival
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

data class AppUiState(
    val isReady: Boolean = false,
    val memos: List<MemoEntity> = emptyList(),
    val dayBooks: List<DayBookEntity> = emptyList(),
    val dayEvents: List<DayEventEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val bannerQuote: QuoteEntity? = null,
    val isQuoteLocked: Boolean = false,
    val hasUpdateBadge: Boolean = false
)

class MainViewModel(private val repo: AppRepository) : ViewModel() {

    private val shuffleSeed = MutableStateFlow(Random.nextInt(100_000))

    val uiState: StateFlow<AppUiState> = combine(
        repo.memosFlow,
        repo.dayBooksFlow,
        repo.dayEventsFlow,
        repo.quotesFlow,
        combine(repo.userPrefsFlow, shuffleSeed) { p, s -> p to s }
    ) { memos, books, events, quotes, (prefs, seed) ->
        val locked = if (prefs.pinnedQuoteId > 0) {
            quotes.firstOrNull { it.id == prefs.pinnedQuoteId }
        } else null

        val banner = locked ?: run {
            val pool = if (prefs.quoteStarredOnly) {
                quotes.filter { it.isFavorite }.ifEmpty { quotes }
            } else {
                quotes
            }
            if (pool.isEmpty()) null else pool[seed.mod(pool.size)]
        }

        val hasBadge = prefs.discoveredRemoteVersion.isNotBlank() &&
            GitHubUpdateChecker.isRemoteNewer(prefs.discoveredRemoteVersion, BuildConfig.VERSION_NAME)

        AppUiState(
            isReady = true,
            memos = memos,
            dayBooks = books,
            dayEvents = events,
            quotes = quotes,
            prefs = prefs,
            bannerQuote = banner,
            isQuoteLocked = locked != null,
            hasUpdateBadge = hasBadge
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            val prefs = repo.userPrefsFlow.first()
            val todayEpoch = LocalDate.now().toEpochDay()
            if (prefs.dailySilentUpdateCheck && prefs.lastSilentCheckEpochDay != todayEpoch) {
                GitHubUpdateChecker.checkLatestVersion(preferMirrorFirst = prefs.preferMirrorFirst)
                    .onSuccess { info ->
                        repo.prefs.recordUpdateCheckResult(todayEpoch, info.latestVersion)
                    }
            }
        }
    }

    fun shuffleBannerQuote() {
        val poolSize = uiState.value.quotes.size
        if (poolSize <= 1) return
        shuffleSeed.value = shuffleSeed.value + Random.nextInt(1, poolSize)
    }

    // 偏好与外观
    fun setDefaultTab(tab: String) = viewModelScope.launch { repo.prefs.setDefaultTab(tab) }
    fun toggleMemoGridMode() = viewModelScope.launch {
        repo.prefs.setMemoGridMode(!uiState.value.prefs.memoGridMode)
    }
    fun toggleDayGridMode() = viewModelScope.launch {
        repo.prefs.setDayGridMode(!uiState.value.prefs.dayGridMode)
    }
    fun setPinnedQuoteId(id: Long) = viewModelScope.launch { repo.prefs.setPinnedQuoteId(id) }
    fun setQuoteStarredOnly(only: Boolean) = viewModelScope.launch { repo.prefs.setQuoteStarredOnly(only) }
    fun setShowQuoteSlip(show: Boolean) = viewModelScope.launch { repo.prefs.setShowQuoteSlip(show) }

    // 个人名片与字体
    fun updateProfile(nickname: String, bio: String) = viewModelScope.launch {
        repo.prefs.updateProfile(nickname, bio)
    }
    fun setAvatarSpec(spec: String) = viewModelScope.launch { repo.prefs.setAvatarSpec(spec) }
    fun setFontStyle(style: AppFontStyle) = viewModelScope.launch { repo.prefs.setFontStyle(style) }
    fun setFontScale(scale: AppFontScale) = viewModelScope.launch { repo.prefs.setFontScale(scale) }
    fun setCustomFont(path: String, name: String) = viewModelScope.launch {
        repo.prefs.setCustomFont(path, name)
    }
    fun clearCustomFont() = viewModelScope.launch { repo.prefs.clearCustomFont() }

    // 更新偏好
    fun setPreferMirrorFirst(prefer: Boolean) = viewModelScope.launch {
        repo.prefs.setPreferMirrorFirst(prefer)
    }
    fun setDailySilentUpdateCheck(enabled: Boolean) = viewModelScope.launch {
        repo.prefs.setDailySilentUpdateCheck(enabled)
    }
    fun recordUpdateResult(latestVersion: String?) = viewModelScope.launch {
        repo.prefs.recordUpdateCheckResult(LocalDate.now().toEpochDay(), latestVersion)
    }

    // 随记
    fun saveMemo(memo: MemoEntity) = viewModelScope.launch { repo.saveMemo(memo) }
    fun toggleMemoChecklistItem(memo: MemoEntity, itemId: String) = viewModelScope.launch {
        repo.toggleMemoChecklistItem(memo, itemId)
    }
    fun toggleMemoPin(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoPin(memo) }
    fun reorderPinnedMemos(orderedIds: List<Long>) = viewModelScope.launch {
        repo.reorderPinnedMemos(orderedIds)
    }
    fun reorderUnpinnedMemos(orderedIds: List<Long>) = viewModelScope.launch {
        repo.reorderUnpinnedMemos(orderedIds)
    }
    fun toggleMemoArchive(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoArchive(memo) }
    fun toggleMemoHidden(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoHidden(memo) }
    fun deleteMemo(memo: MemoEntity) = viewModelScope.launch { repo.deleteMemo(memo) }

    // 时光与时光本
    fun saveDayBook(book: DayBookEntity) = viewModelScope.launch { repo.saveDayBook(book) }
    fun deleteDayBook(book: DayBookEntity) = viewModelScope.launch { repo.deleteDayBook(book) }
    fun saveDayEvent(event: DayEventEntity) = viewModelScope.launch { repo.saveDayEvent(event) }
    fun toggleDayPin(event: DayEventEntity) = viewModelScope.launch { repo.toggleDayPin(event) }
    fun reorderPinnedDayEvents(orderedIds: List<Long>) = viewModelScope.launch {
        repo.reorderPinnedDayEvents(orderedIds)
    }
    fun reorderUnpinnedDayEvents(orderedIds: List<Long>) = viewModelScope.launch {
        repo.reorderUnpinnedDayEvents(orderedIds)
    }
    fun toggleDayArchive(event: DayEventEntity) = viewModelScope.launch { repo.toggleDayArchive(event) }
    fun toggleDayHidden(event: DayEventEntity) = viewModelScope.launch { repo.toggleDayHidden(event) }
    fun deleteDayEvent(event: DayEventEntity) = viewModelScope.launch { repo.deleteDayEvent(event) }
    fun importPresetFestival(preset: PresetFestival) = viewModelScope.launch {
        repo.importPresetFestival(preset)
    }

    // 拾句
    fun saveQuote(quote: QuoteEntity) = viewModelScope.launch { repo.saveQuote(quote) }
    fun toggleQuoteFavorite(quote: QuoteEntity) = viewModelScope.launch { repo.toggleQuoteFavorite(quote) }
    fun deleteQuote(quote: QuoteEntity) = viewModelScope.launch { repo.deleteQuote(quote) }

    class Factory(private val repo: AppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repo) as T
        }
    }
}

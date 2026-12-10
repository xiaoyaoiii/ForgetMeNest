package com.wuwangwo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wuwangwo.app.data.AppRepository
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.QuoteEntity
import com.wuwangwo.app.data.UserPrefs
import com.wuwangwo.app.util.PresetFestival
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class AppUiState(
    val isReady: Boolean = false,
    val memos: List<MemoEntity> = emptyList(),
    val dayBooks: List<DayBookEntity> = emptyList(),
    val dayEvents: List<DayEventEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val bannerQuote: QuoteEntity? = null,
    val isQuoteLocked: Boolean = false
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

        AppUiState(
            isReady = true,
            memos = memos,
            dayBooks = books,
            dayEvents = events,
            quotes = quotes,
            prefs = prefs,
            bannerQuote = banner,
            isQuoteLocked = locked != null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    fun shuffleBannerQuote() {
        val poolSize = uiState.value.quotes.size
        if (poolSize <= 1) return
        shuffleSeed.value = shuffleSeed.value + Random.nextInt(1, poolSize)
    }

    // 偏好
    fun setDefaultTab(tab: String) = viewModelScope.launch { repo.prefs.setDefaultTab(tab) }
    fun toggleMemoGridMode() = viewModelScope.launch {
        repo.prefs.setMemoGridMode(!uiState.value.prefs.memoGridMode)
    }
    fun toggleDayGridMode() = viewModelScope.launch {
        repo.prefs.setDayGridMode(!uiState.value.prefs.dayGridMode)
    }
    fun setPinnedQuoteId(id: Long) = viewModelScope.launch { repo.prefs.setPinnedQuoteId(id) }
    fun setQuoteStarredOnly(only: Boolean) = viewModelScope.launch { repo.prefs.setQuoteStarredOnly(only) }

    // 备忘
    fun saveMemo(memo: MemoEntity) = viewModelScope.launch { repo.saveMemo(memo) }
    fun toggleMemoChecklistItem(memo: MemoEntity, itemId: String) = viewModelScope.launch {
        repo.toggleMemoChecklistItem(memo, itemId)
    }
    fun toggleMemoPin(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoPin(memo) }
    fun toggleMemoArchive(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoArchive(memo) }
    fun toggleMemoHidden(memo: MemoEntity) = viewModelScope.launch { repo.toggleMemoHidden(memo) }
    fun deleteMemo(memo: MemoEntity) = viewModelScope.launch { repo.deleteMemo(memo) }

    // 日子与倒数本
    fun saveDayBook(book: DayBookEntity) = viewModelScope.launch { repo.saveDayBook(book) }
    fun deleteDayBook(book: DayBookEntity) = viewModelScope.launch { repo.deleteDayBook(book) }
    fun saveDayEvent(event: DayEventEntity) = viewModelScope.launch { repo.saveDayEvent(event) }
    fun toggleDayPin(event: DayEventEntity) = viewModelScope.launch { repo.toggleDayPin(event) }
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

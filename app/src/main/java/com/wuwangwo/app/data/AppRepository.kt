package com.wuwangwo.app.data

import android.content.Context
import androidx.room.withTransaction
import com.wuwangwo.app.reminder.ReminderScheduler
import com.wuwangwo.app.util.LocalImageStorage
import com.wuwangwo.app.util.PresetFestival
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

object AppSyncHooks {
    @Volatile
    var onMemosChanged: ((Context) -> Unit)? = null

    @Volatile
    var onDaysChanged: ((Context) -> Unit)? = null
}

class AppRepository(
    private val appContext: Context,
    val db: AppDatabase,
    val prefs: PreferencesRepository
) {
    val memosFlow: Flow<List<MemoEntity>> = db.memoDao().observeAll()
    val dayBooksFlow: Flow<List<DayBookEntity>> = db.dayBookDao().observeAll()
    val dayEventsFlow: Flow<List<DayEventEntity>> = db.dayEventDao().observeAll()
    val quotesFlow: Flow<List<QuoteEntity>> = db.quoteDao().observeAll()
    val userPrefsFlow: Flow<UserPrefs> = prefs.prefsFlow

    // -------------------- 备忘操作 --------------------

    suspend fun saveMemo(memo: MemoEntity): Long {
        val now = System.currentTimeMillis()
        val old = if (memo.id > 0) db.memoDao().getById(memo.id) else null
        if (old != null) {
            val removedImages = old.imagePaths().toSet() - memo.imagePaths().toSet()
            if (removedImages.isNotEmpty()) {
                LocalImageStorage.deleteImageFiles(appContext, removedImages.toList())
            }
        }
        val reminderChanged = old?.reminderAtMillis != memo.reminderAtMillis
        val resolvedPinOrder = when {
            !memo.isPinned -> 0
            old != null && old.isPinned && old.pinOrder > 0 -> old.pinOrder
            memo.pinOrder > 0 -> memo.pinOrder
            else -> db.memoDao().getMaxPinOrder() + 1
        }
        val resolvedSortOrder = when {
            old != null -> old.sortOrder
            memo.id == 0L -> db.memoDao().getMinUnpinnedSortOrder() - 1
            else -> memo.sortOrder
        }
        val contentActuallyChanged = old == null ||
            old.title != memo.title ||
            old.content != memo.content ||
            old.isChecklist != memo.isChecklist ||
            old.checklistJson != memo.checklistJson ||
            old.imagePathsJson != memo.imagePathsJson ||
            old.tagsJson != memo.tagsJson ||
            old.paperTone != memo.paperTone ||
            reminderChanged
        val normalized = memo.copy(
            pinOrder = resolvedPinOrder,
            sortOrder = resolvedSortOrder,
            updatedAt = if (contentActuallyChanged) now else old!!.updatedAt,
            createdAt = if (memo.id == 0L) now else (old?.createdAt ?: memo.createdAt),
            reminderDelivered = if (reminderChanged) false else memo.reminderDelivered
        )
        val savedId = if (normalized.id == 0L) {
            db.memoDao().insert(normalized)
        } else {
            db.memoDao().update(normalized)
            normalized.id
        }
        if (normalized.reminderAtMillis == null) {
            ReminderScheduler.cancelMemoAlarm(appContext, savedId)
        }
        AppSyncHooks.onMemosChanged?.invoke(appContext)
        return savedId
    }

    suspend fun toggleMemoChecklistItem(memo: MemoEntity, itemId: String) {
        val updatedItems = memo.checklistItems().map {
            if (it.id == itemId) it.copy(checked = !it.checked) else it
        }
        db.memoDao().update(
            memo.copy(
                checklistJson = JsonCodec.encodeChecklist(updatedItems)
            )
        )
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun toggleMemoPin(memo: MemoEntity) {
        val nextPinned = !memo.isPinned
        val nextOrder = if (nextPinned) db.memoDao().getMaxPinOrder() + 1 else 0
        db.memoDao().update(
            memo.copy(
                isPinned = nextPinned,
                pinOrder = nextOrder
            )
        )
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun reorderPinnedMemos(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                db.memoDao().updatePinOrder(id, index + 1)
            }
        }
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun reorderUnpinnedMemos(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                db.memoDao().updateSortOrder(id, index + 1)
            }
        }
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun toggleMemoArchive(memo: MemoEntity) {
        db.memoDao().update(memo.copy(isArchived = !memo.isArchived, updatedAt = System.currentTimeMillis()))
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun toggleMemoHidden(memo: MemoEntity) {
        db.memoDao().update(memo.copy(isHidden = !memo.isHidden, updatedAt = System.currentTimeMillis()))
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    suspend fun deleteMemo(memo: MemoEntity) {
        ReminderScheduler.cancelMemoAlarm(appContext, memo.id)
        LocalImageStorage.deleteImageFiles(appContext, memo.imagePaths())
        db.memoDao().delete(memo)
        AppSyncHooks.onMemosChanged?.invoke(appContext)
    }

    // -------------------- 倒数本与日子操作 --------------------

    suspend fun saveDayBook(book: DayBookEntity): Long {
        AppDatabase.ensureDefaultBooks(db)
        val id = if (book.id == 0L) {
            val nextOrder = (db.dayBookDao().getAll().maxOfOrNull { it.sortOrder } ?: 0) + 1
            db.dayBookDao().insert(book.copy(sortOrder = nextOrder))
        } else {
            db.dayBookDao().update(book)
            book.id
        }
        AppSyncHooks.onDaysChanged?.invoke(appContext)
        return id
    }

    suspend fun deleteDayBook(book: DayBookEntity) {
        if (book.isSystemDefault) return
        val books = AppDatabase.ensureDefaultBooks(db)
        val fallbackId = books.firstOrNull { it.id != book.id }?.id ?: 1L
        db.dayEventDao().reassignBook(book.id, fallbackId)
        db.dayBookDao().delete(book)
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun saveDayEvent(event: DayEventEntity): Long {
        val now = System.currentTimeMillis()
        val old = if (event.id > 0) db.dayEventDao().getById(event.id) else null
        val resolvedPinOrder = when {
            !event.isPinned -> 0
            old != null && old.isPinned && old.pinOrder > 0 -> old.pinOrder
            event.pinOrder > 0 -> event.pinOrder
            else -> db.dayEventDao().getMaxPinOrder() + 1
        }
        val resolvedSortOrder = when {
            event.isPinned -> 0
            old != null && !old.isPinned -> old.sortOrder
            event.sortOrder > 0 -> event.sortOrder
            else -> {
                val maxUnpinned = db.dayEventDao().getMaxUnpinnedSortOrder()
                if (maxUnpinned > 0) maxUnpinned + 1 else 0
            }
        }
        val normalized = event.copy(
            pinOrder = resolvedPinOrder,
            sortOrder = resolvedSortOrder,
            createdAt = if (event.id == 0L) now else event.createdAt,
            updatedAt = now
        )
        val id = if (normalized.id == 0L) {
            db.dayEventDao().insert(normalized)
        } else {
            db.dayEventDao().update(normalized)
            normalized.id
        }
        AppSyncHooks.onDaysChanged?.invoke(appContext)
        return id
    }

    suspend fun toggleDayPin(event: DayEventEntity) {
        val nextPinned = !event.isPinned
        val nextPinOrder = if (nextPinned) db.dayEventDao().getMaxPinOrder() + 1 else 0
        val nextSortOrder = if (nextPinned) {
            0
        } else {
            val maxUnpinned = db.dayEventDao().getMaxUnpinnedSortOrder()
            if (maxUnpinned > 0) maxUnpinned + 1 else 0
        }
        db.dayEventDao().update(
            event.copy(
                isPinned = nextPinned,
                pinOrder = nextPinOrder,
                sortOrder = nextSortOrder
            )
        )
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun reorderPinnedDayEvents(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                db.dayEventDao().updatePinOrder(id, index + 1)
            }
        }
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun reorderUnpinnedDayEvents(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                db.dayEventDao().updateSortOrder(id, index + 1)
            }
        }
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun toggleDayArchive(event: DayEventEntity) {
        db.dayEventDao().update(event.copy(isArchived = !event.isArchived, updatedAt = System.currentTimeMillis()))
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun toggleDayHidden(event: DayEventEntity) {
        db.dayEventDao().update(event.copy(isHidden = !event.isHidden, updatedAt = System.currentTimeMillis()))
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun deleteDayEvent(event: DayEventEntity) {
        db.dayEventDao().delete(event)
        AppSyncHooks.onDaysChanged?.invoke(appContext)
    }

    suspend fun importPresetFestival(preset: PresetFestival, targetBookId: Long? = null): Long {
        val books = AppDatabase.ensureDefaultBooks(db)
        val resolvedBookId = targetBookId
            ?: books.firstOrNull { it.name == preset.defaultBookName }?.id
            ?: books.first().id
        val today = LocalDate.now()
        val preview = preset.resolvePreview(today)
        val entity = DayEventEntity(
            title = preset.title,
            bookId = resolvedBookId,
            isCountUp = false,
            includeStartDay = false,
            isLunar = preset.isLunar,
            solarEpochDay = preview.targetSolarDate.toEpochDay(),
            lunarYear = preview.targetLunarDate.lunarYear,
            lunarMonth = if (preset.isLunar) preset.month else preview.targetLunarDate.lunarMonth,
            lunarDay = if (preset.isLunar) preset.day else preview.targetLunarDate.lunarDay,
            isLeapMonth = false,
            repeatType = "YEARLY",
            note = preset.subtitle,
            remindSameDay = true,
            remind1DayBefore = true
        )
        return saveDayEvent(entity)
    }

    // -------------------- 拾句盒操作 --------------------

    suspend fun saveQuote(quote: QuoteEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = quote.copy(
            createdAt = if (quote.id == 0L) now else quote.createdAt,
            updatedAt = now
        )
        return if (normalized.id == 0L) {
            db.quoteDao().insert(normalized)
        } else {
            db.quoteDao().update(normalized)
            normalized.id
        }
    }

    suspend fun toggleQuoteFavorite(quote: QuoteEntity) {
        db.quoteDao().update(quote.copy(isFavorite = !quote.isFavorite))
    }

    suspend fun deleteQuote(quote: QuoteEntity) {
        val currentPinned = prefs.getSnapshot().pinnedQuoteId
        if (currentPinned == quote.id) {
            prefs.setPinnedQuoteId(-1L)
        }
        db.quoteDao().delete(quote)
    }
}

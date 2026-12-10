package com.wuwangwo.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoDao {
    @Query("SELECT * FROM memos ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, updatedAt DESC")
    fun observeAll(): Flow<List<MemoEntity>>

    @Query("SELECT * FROM memos ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, updatedAt DESC")
    suspend fun getAll(): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MemoEntity?

    @Query("SELECT * FROM memos WHERE isArchived = 0 AND isHidden = 0 ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, updatedAt DESC LIMIT :limit")
    suspend fun getTopActiveForWidget(limit: Int = 3): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE reminderAtMillis IS NOT NULL AND reminderDelivered = 0 AND isArchived = 0")
    suspend fun getPendingReminders(): List<MemoEntity>

    @Query("SELECT COALESCE(MAX(pinOrder), 0) FROM memos WHERE isPinned = 1")
    suspend fun getMaxPinOrder(): Int

    @Query("UPDATE memos SET pinOrder = :order WHERE id = :id")
    suspend fun updatePinOrder(id: Long, order: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memo: MemoEntity): Long

    @Update
    suspend fun update(memo: MemoEntity)

    @Delete
    suspend fun delete(memo: MemoEntity)

    @Query("DELETE FROM memos")
    suspend fun deleteAll()
}

@Dao
interface DayBookDao {
    @Query("SELECT * FROM day_books ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<DayBookEntity>>

    @Query("SELECT * FROM day_books ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<DayBookEntity>

    @Query("SELECT * FROM day_books WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DayBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(book: DayBookEntity): Long

    @Update
    suspend fun update(book: DayBookEntity)

    @Delete
    suspend fun delete(book: DayBookEntity)

    @Query("DELETE FROM day_books")
    suspend fun deleteAll()
}

@Dao
interface DayEventDao {
    @Query("SELECT * FROM day_events ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, solarEpochDay ASC, id DESC")
    fun observeAll(): Flow<List<DayEventEntity>>

    @Query("SELECT * FROM day_events ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, solarEpochDay ASC, id DESC")
    suspend fun getAll(): List<DayEventEntity>

    @Query("SELECT * FROM day_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DayEventEntity?

    @Query("SELECT * FROM day_events WHERE isArchived = 0 ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, solarEpochDay ASC, id DESC")
    suspend fun getActiveEvents(): List<DayEventEntity>

    @Query("SELECT COALESCE(MAX(pinOrder), 0) FROM day_events WHERE isPinned = 1")
    suspend fun getMaxPinOrder(): Int

    @Query("UPDATE day_events SET pinOrder = :order WHERE id = :id")
    suspend fun updatePinOrder(id: Long, order: Int)

    @Query("UPDATE day_events SET bookId = :fallbackBookId WHERE bookId = :deletedBookId")
    suspend fun reassignBook(deletedBookId: Long, fallbackBookId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: DayEventEntity): Long

    @Update
    suspend fun update(event: DayEventEntity)

    @Delete
    suspend fun delete(event: DayEventEntity)

    @Query("DELETE FROM day_events")
    suspend fun deleteAll()
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, updatedAt DESC")
    suspend fun getAll(): List<QuoteEntity>

    @Query("SELECT * FROM quotes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): QuoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quote: QuoteEntity): Long

    @Update
    suspend fun update(quote: QuoteEntity)

    @Delete
    suspend fun delete(quote: QuoteEntity)

    @Query("DELETE FROM quotes")
    suspend fun deleteAll()
}

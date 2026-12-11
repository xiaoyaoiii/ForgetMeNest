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
    /**
     * 置顶区按 pinOrder 升序；未置顶区按手动 sortOrder 升序、再按建立时间 createdAt 降序固定位置
     * （点开查看、勾选待办、修改文字均不会改变 createdAt 与 sortOrder，绝不乱跳！）
     */
    @Query(
        """
        SELECT * FROM memos
        ORDER BY isPinned DESC,
        CASE WHEN isPinned = 1 THEN pinOrder ELSE sortOrder END ASC,
        createdAt DESC,
        id DESC
        """
    )
    fun observeAll(): Flow<List<MemoEntity>>

    @Query(
        """
        SELECT * FROM memos
        ORDER BY isPinned DESC,
        CASE WHEN isPinned = 1 THEN pinOrder ELSE sortOrder END ASC,
        createdAt DESC,
        id DESC
        """
    )
    suspend fun getAll(): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MemoEntity?

    @Query(
        """
        SELECT * FROM memos
        WHERE isArchived = 0 AND isHidden = 0
        ORDER BY isPinned DESC,
        CASE WHEN isPinned = 1 THEN pinOrder ELSE sortOrder END ASC,
        createdAt DESC,
        id DESC
        LIMIT :limit
        """
    )
    suspend fun getTopActiveForWidget(limit: Int = 3): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE reminderAtMillis IS NOT NULL AND reminderDelivered = 0 AND isArchived = 0")
    suspend fun getPendingReminders(): List<MemoEntity>

    @Query("SELECT COALESCE(MAX(pinOrder), 0) FROM memos WHERE isPinned = 1")
    suspend fun getMaxPinOrder(): Int

    @Query("SELECT COALESCE(MIN(sortOrder), 0) FROM memos WHERE isPinned = 0")
    suspend fun getMinUnpinnedSortOrder(): Int

    @Query("UPDATE memos SET pinOrder = :order WHERE id = :id")
    suspend fun updatePinOrder(id: Long, order: Int)

    @Query("UPDATE memos SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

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
    @Query(
        """
        SELECT * FROM day_events
        ORDER BY isPinned DESC,
        CASE
            WHEN isPinned = 1 THEN pinOrder
            WHEN sortOrder > 0 THEN sortOrder
            ELSE 999999
        END ASC,
        solarEpochDay ASC,
        id DESC
        """
    )
    fun observeAll(): Flow<List<DayEventEntity>>

    @Query(
        """
        SELECT * FROM day_events
        ORDER BY isPinned DESC,
        CASE
            WHEN isPinned = 1 THEN pinOrder
            WHEN sortOrder > 0 THEN sortOrder
            ELSE 999999
        END ASC,
        solarEpochDay ASC,
        id DESC
        """
    )
    suspend fun getAll(): List<DayEventEntity>

    @Query("SELECT * FROM day_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DayEventEntity?

    @Query(
        """
        SELECT * FROM day_events
        WHERE isArchived = 0
        ORDER BY isPinned DESC,
        CASE
            WHEN isPinned = 1 THEN pinOrder
            WHEN sortOrder > 0 THEN sortOrder
            ELSE 999999
        END ASC,
        solarEpochDay ASC,
        id DESC
        """
    )
    suspend fun getActiveEvents(): List<DayEventEntity>

    @Query("SELECT COALESCE(MAX(pinOrder), 0) FROM day_events WHERE isPinned = 1")
    suspend fun getMaxPinOrder(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM day_events WHERE isPinned = 0")
    suspend fun getMaxUnpinnedSortOrder(): Int

    @Query("UPDATE day_events SET pinOrder = :order WHERE id = :id")
    suspend fun updatePinOrder(id: Long, order: Int)

    @Query("UPDATE day_events SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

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
    @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, createdAt DESC, id DESC")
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

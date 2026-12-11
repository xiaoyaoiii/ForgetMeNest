package com.wuwangwo.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wuwangwo.app.util.ChineseLunarCalendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

@Database(
    entities = [
        MemoEntity::class,
        DayBookEntity::class,
        DayEventEntity::class,
        QuoteEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoDao(): MemoDao
    abstract fun dayBookDao(): DayBookDao
    abstract fun dayEventDao(): DayEventDao
    abstract fun quoteDao(): QuoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN pinOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE day_events ADD COLUMN pinOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE day_events ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "wuwangwo.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                                seedInitialData(getInstance(appContext))
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun ensureDefaultBooks(database: AppDatabase): List<DayBookEntity> {
            val existing = database.dayBookDao().getAll()
            if (existing.isNotEmpty()) return existing
            val lifeId = database.dayBookDao().insert(
                DayBookEntity(name = "生活", iconKey = "LIFE", accentKey = "BLUE", sortOrder = 0, isSystemDefault = true)
            )
            val workId = database.dayBookDao().insert(
                DayBookEntity(name = "工作", iconKey = "WORK", accentKey = "BLUE", sortOrder = 1, isSystemDefault = true)
            )
            val loveId = database.dayBookDao().insert(
                DayBookEntity(name = "纪念日", iconKey = "HEART", accentKey = "APRICOT", sortOrder = 2, isSystemDefault = true)
            )
            return listOfNotNull(
                database.dayBookDao().getById(lifeId),
                database.dayBookDao().getById(workId),
                database.dayBookDao().getById(loveId)
            )
        }

        private suspend fun seedInitialData(database: AppDatabase) {
            val books = ensureDefaultBooks(database)
            val lifeBookId = books.firstOrNull { it.name == "生活" }?.id ?: 1L
            val loveBookId = books.firstOrNull { it.name == "纪念日" }?.id ?: lifeBookId

            if (database.quoteDao().getAll().isEmpty()) {
                val now = System.currentTimeMillis()
                database.quoteDao().insert(
                    QuoteEntity(
                        content = "把平凡的日子过得有声有色，把值得的人与事轻轻收进心里。",
                        author = "勿忘窝",
                        source = "开窝寄语",
                        note = "点开这张小纸条就能进入「拾句盒」，收藏你读到的每一句心动好话。",
                        tagsJson = JsonCodec.encodeStrings(listOf("温柔", "日常")),
                        isFavorite = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                database.quoteDao().insert(
                    QuoteEntity(
                        content = "正是你为你的玫瑰花费的时光，才使你的玫瑰变得如此重要。",
                        author = "圣埃克苏佩里",
                        source = "小王子",
                        note = "",
                        tagsJson = JsonCodec.encodeStrings(listOf("读书", "温柔")),
                        isFavorite = true,
                        createdAt = now - 1000,
                        updatedAt = now - 1000
                    )
                )
                database.quoteDao().insert(
                    QuoteEntity(
                        content = "万物皆有裂痕，那是光照进来的地方。",
                        author = "莱昂纳德·科恩",
                        source = "颂歌",
                        note = "",
                        tagsJson = JsonCodec.encodeStrings(listOf("清醒")),
                        isFavorite = false,
                        createdAt = now - 2000,
                        updatedAt = now - 2000
                    )
                )
            }

            if (database.dayEventDao().getAll().isEmpty()) {
                val today = LocalDate.now()
                val nextJan1 = LocalDate.of(today.year + 1, 1, 1)
                val jan1Lunar = ChineseLunarCalendar.solarToLunar(nextJan1)
                database.dayEventDao().insert(
                    DayEventEntity(
                        title = "元旦",
                        bookId = lifeBookId,
                        isCountUp = false,
                        includeStartDay = false,
                        isLunar = false,
                        solarEpochDay = nextJan1.toEpochDay(),
                        lunarYear = jan1Lunar.lunarYear,
                        lunarMonth = jan1Lunar.lunarMonth,
                        lunarDay = jan1Lunar.lunarDay,
                        isLeapMonth = jan1Lunar.isLeapMonth,
                        repeatType = "YEARLY",
                        note = "新一年的起点",
                        isPinned = true
                    )
                )

                val todayLunar = ChineseLunarCalendar.solarToLunar(today)
                val nextCnyYear = if (todayLunar.lunarMonth == 1 && todayLunar.lunarDay == 1) {
                    todayLunar.lunarYear
                } else {
                    todayLunar.lunarYear + 1
                }
                val nextCnySolar = ChineseLunarCalendar.lunarToSolar(nextCnyYear, 1, 1, false)
                database.dayEventDao().insert(
                    DayEventEntity(
                        title = "春节",
                        bookId = lifeBookId,
                        isCountUp = false,
                        includeStartDay = false,
                        isLunar = true,
                        solarEpochDay = nextCnySolar.toEpochDay(),
                        lunarYear = nextCnyYear,
                        lunarMonth = 1,
                        lunarDay = 1,
                        isLeapMonth = false,
                        repeatType = "YEARLY",
                        note = "农历正月初一 · 阖家团圆",
                        isPinned = false
                    )
                )

                val meetLunar = ChineseLunarCalendar.solarToLunar(today)
                database.dayEventDao().insert(
                    DayEventEntity(
                        title = "与勿忘窝相遇",
                        bookId = loveBookId,
                        isCountUp = true,
                        includeStartDay = true,
                        isLunar = false,
                        solarEpochDay = today.toEpochDay(),
                        lunarYear = meetLunar.lunarYear,
                        lunarMonth = meetLunar.lunarMonth,
                        lunarDay = meetLunar.lunarDay,
                        isLeapMonth = meetLunar.isLeapMonth,
                        repeatType = "NONE",
                        note = "可以编辑成你的恋爱纪念日、入职日或生日（可随时删除）",
                        isPinned = true
                    )
                )
            }

            if (database.memoDao().getAll().isEmpty()) {
                val now = System.currentTimeMillis()
                database.memoDao().insert(
                    MemoEntity(
                        title = "欢迎住进「勿忘窝」",
                        content = "",
                        isChecklist = true,
                        checklistJson = JsonCodec.encodeChecklist(
                            listOf(
                                ChecklistItem("w1", "点顶部小纸条，收藏读到的优美句子", false),
                                ChecklistItem("w2", "去「日子」页添加重要纪念日或农历生日", false),
                                ChecklistItem("w3", "长按手机桌面添加「勿忘窝」小组件", false)
                            )
                        ),
                        tagsJson = JsonCodec.encodeStrings(listOf("日常")),
                        paperTone = MemoPaperTone.WHITE.code,
                        isPinned = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }
}

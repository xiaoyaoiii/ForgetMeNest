package com.wuwangwo.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.wuwangwo.app.util.ChineseLunarCalendar
import com.wuwangwo.app.util.DayResolvedInfo
import com.wuwangwo.app.util.RepeatCycle
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

object JsonCodec {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decodeStrings(raw: String): List<String> =
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())

    fun encodeStrings(list: List<String>): String =
        json.encodeToString(list.map { it.trim() }.filter { it.isNotEmpty() }.distinct())

    fun decodeChecklist(raw: String): List<ChecklistItem> =
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<ChecklistItem>>(raw) }.getOrDefault(emptyList())

    fun encodeChecklist(items: List<ChecklistItem>): String =
        json.encodeToString(items)
}

@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

enum class MemoPaperTone(val code: String, val label: String) {
    WHITE("WHITE", "纯白纸"),
    BLUE_WASH("BLUE_WASH", "雾蓝笺"),
    APRICOT_WASH("APRICOT_WASH", "暖杏笺");

    companion object {
        fun fromCode(code: String?): MemoPaperTone =
            entries.firstOrNull { it.code == code } ?: WHITE
    }
}

@Serializable
@Entity(tableName = "memos")
data class MemoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val isChecklist: Boolean = false,
    val checklistJson: String = "[]",
    val imagePathsJson: String = "[]",
    val tagsJson: String = "[]",
    val paperTone: String = "WHITE",
    val isPinned: Boolean = false,
    val pinOrder: Int = 0,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isHidden: Boolean = false,
    val reminderAtMillis: Long? = null,
    val reminderDelivered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun checklistItems(): List<ChecklistItem> = JsonCodec.decodeChecklist(checklistJson)
    fun imagePaths(): List<String> = JsonCodec.decodeStrings(imagePathsJson)
    fun tags(): List<String> = JsonCodec.decodeStrings(tagsJson)

    fun previewText(): String {
        val items = checklistItems()
        return when {
            title.isNotBlank() -> title
            isChecklist && items.isNotEmpty() -> {
                val done = items.count { it.checked }
                "[清单 $done/${items.size}] ${items.first().text}"
            }
            content.isNotBlank() -> content.lineSequence().firstOrNull()?.trim().orEmpty()
            imagePaths().isNotEmpty() -> "[图片备忘 · ${imagePaths().size}张]"
            else -> "未命名备忘"
        }
    }
}

@Serializable
@Entity(tableName = "day_books")
data class DayBookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val iconKey: String = "LIFE", // LIFE, WORK, HEART, BOOK, STAR, FLOWER
    val accentKey: String = "BLUE", // BLUE or APRICOT
    val sortOrder: Int = 0,
    val isSystemDefault: Boolean = false
)

@Serializable
@Entity(tableName = "day_events")
data class DayEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val bookId: Long,
    val isCountUp: Boolean = false,
    val includeStartDay: Boolean = false,
    val isLunar: Boolean = false,
    val solarEpochDay: Long = LocalDate.now().toEpochDay(),
    val lunarYear: Int = 2026,
    val lunarMonth: Int = 1,
    val lunarDay: Int = 1,
    val isLeapMonth: Boolean = false,
    val repeatType: String = "NONE",
    val note: String = "",
    val isPinned: Boolean = false,
    val pinOrder: Int = 0,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val isHidden: Boolean = false,
    val remindSameDay: Boolean = true,
    val remind1DayBefore: Boolean = false,
    val remind7DaysBefore: Boolean = false,
    val remindHour: Int = 9,
    val remindMinute: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun resolve(today: LocalDate = LocalDate.now()): DayResolvedInfo =
        ChineseLunarCalendar.resolveDayEvent(
            title = title,
            isCountUp = isCountUp,
            includeStartDay = includeStartDay,
            isLunar = isLunar,
            baseSolarDate = LocalDate.ofEpochDay(solarEpochDay),
            lunarYear = lunarYear,
            lunarMonth = lunarMonth,
            lunarDay = lunarDay,
            isLeapMonth = isLeapMonth,
            repeatCycle = RepeatCycle.fromCode(repeatType),
            today = today
        )
}

@Serializable
@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val content: String,
    val author: String = "",
    val source: String = "",
    val note: String = "",
    val tagsJson: String = "[]",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun tags(): List<String> = JsonCodec.decodeStrings(tagsJson)

    fun attributionText(): String {
        val parts = mutableListOf<String>()
        if (author.isNotBlank()) parts.add(author.trim())
        if (source.isNotBlank()) {
            val s = source.trim()
            val wrapped = if (s.startsWith("《") || s.startsWith("〈")) s else "《$s》"
            parts.add(wrapped)
        }
        return if (parts.isEmpty()) "" else "—— ${parts.joinToString(" · ")}"
    }
}

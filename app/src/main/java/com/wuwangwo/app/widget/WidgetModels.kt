package com.wuwangwo.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

data class WidgetRenderMetrics(
    val widthPx: Int,
    val heightPx: Int,
    val pxPerDp: Float
)

enum class WidgetSizeType(
    val code: String,
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
    val defaultPxPerDp: Float
) {
    SMALL_2X2("2x2", "小号 2×2", 680, 680, 3.8f),
    MEDIUM_4X2("4x2", "中号 4×2", 1360, 660, 3.8f),
    LARGE_4X4("4x4", "大号 4×4", 1160, 1160, 3.2f);

    fun defaultMetrics(): WidgetRenderMetrics = WidgetRenderMetrics(
        widthPx = widthPx,
        heightPx = heightPx,
        pxPerDp = defaultPxPerDp
    )

    companion object {
        fun fromCode(code: String?): WidgetSizeType =
            entries.firstOrNull { it.code == code } ?: SMALL_2X2
    }
}

enum class WidgetLayoutMode(val code: String, val label: String) {
    SINGLE("SINGLE", "单模块整卡"),
    SPLIT_LR("SPLIT_LR", "左右双拼"),
    SPLIT_TB("SPLIT_TB", "上下双拼");

    companion object {
        fun fromCode(code: String?): WidgetLayoutMode =
            entries.firstOrNull { it.code == code } ?: SINGLE
    }
}

enum class WidgetModuleType(val code: String, val label: String) {
    DAY_SINGLE("DAY_SINGLE", "单个重要时光（大数字）"),
    DAY_LIST("DAY_LIST", "近期重要时光列表"),
    TODAY_CALENDAR("TODAY_CALENDAR", "今日日历（年月日+农历）"),
    MEMO_CARD("MEMO_CARD", "随记与待办清单（可桌面打勾）"),
    QUOTE_SLIP("QUOTE_SLIP", "拾句小纸条（可桌面换句）");

    companion object {
        fun fromCode(code: String?): WidgetModuleType =
            entries.firstOrNull { it.code == code } ?: DAY_SINGLE
    }
}

enum class WidgetBgPreset(
    val code: String,
    val label: String,
    val argb: Int,
    val defaultLightText: Boolean
) {
    CREAM("CREAM", "奶油纸白", 0xFFFAF8F4.toInt(), false),
    WHITE("WHITE", "纯净雪白", 0xFFFFFFFF.toInt(), false),
    BLUE_PAPER("BLUE_PAPER", "雾蓝信笺", 0xFFEAF1F8.toInt(), false),
    APRICOT_PAPER("APRICOT_PAPER", "暖杏信笺", 0xFFFDF2E9.toInt(), false),
    NIGHT_CHARCOAL("NIGHT_CHARCOAL", "暗夜炭灰", 0xFF26282C.toInt(), true);

    companion object {
        fun fromCode(code: String?): WidgetBgPreset =
            entries.firstOrNull { it.code == code } ?: CREAM
    }
}

enum class WidgetTopDecor(val code: String, val label: String) {
    NONE("NONE", "极简无顶饰"),
    COLOR_BAND("COLOR_BAND", "手账彩带顶栏"),
    BINDER_HOLES("BINDER_HOLES", "活页双圆孔"),
    WASHI_TAPE("WASHI_TAPE", "半透明小胶带");

    companion object {
        fun fromCode(code: String?): WidgetTopDecor =
            entries.firstOrNull { it.code == code } ?: BINDER_HOLES
    }
}

@Serializable
data class WidgetSlotConfig(
    val moduleType: String = WidgetModuleType.DAY_SINGLE.code,
    val targetDayId: Long = -1L, // -1 表示自动取置顶/最近时光
    val showTargetYmd: Boolean = true,
    val showTargetLunarAndWeek: Boolean = true,
    val targetMemoId: Long = -1L, // -1 表示自动取置顶随记列表，>0 表示展示特定随记/待办清单
    val quoteSeed: Int = 0
)

@Serializable
data class CustomWidgetSpec(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "我的小组件",
    val sizeType: String = WidgetSizeType.SMALL_2X2.code,
    val layoutMode: String = WidgetLayoutMode.SINGLE.code,
    val primarySlot: WidgetSlotConfig = WidgetSlotConfig(),
    val secondarySlot: WidgetSlotConfig = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
    val bgPreset: String = WidgetBgPreset.CREAM.code,
    val bgImagePath: String = "",
    val bgImageMaskAlpha: Int = 35, // 0..80%
    val bgOpacity: Int = 100,       // 0..100%
    val cornerRadiusDp: Int = 20,   // 8..28
    val showBorder: Boolean = true,
    val topDecor: String = WidgetTopDecor.COLOR_BAND.code,
    val showCornerFlower: Boolean = true,
    val lightTextMode: Boolean = false,
    val accentKey: String = "BLUE", // BLUE or APRICOT
    val fontMode: String = "FOLLOW_APP" // FOLLOW_APP, SANS, SERIF, MONO
)

@Serializable
data class WidgetStudioPayload(
    val templates: List<CustomWidgetSpec> = emptyList(),
    val activeBindings: Map<Int, CustomWidgetSpec> = emptyMap(),
    val pendingPinSpec: CustomWidgetSpec? = null,
    val pendingPinTimestampMs: Long = 0L
)

object WidgetStore {
    private const val FILE_NAME = "widget_studio_v130.json"
    private const val BG_DIR = "widget_backgrounds"
    private val mutex = Mutex()

    @Volatile
    var lastPinSuccessTimestampMs: Long = 0L
        private set

    fun markPinSucceededNow() {
        lastPinSuccessTimestampMs = System.currentTimeMillis()
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun defaultPresetTemplates(): List<CustomWidgetSpec> = listOf(
        CustomWidgetSpec(
            id = "preset_day_2x2",
            name = "奶油时光翻页卡",
            sizeType = WidgetSizeType.SMALL_2X2.code,
            layoutMode = WidgetLayoutMode.SINGLE.code,
            primarySlot = WidgetSlotConfig(
                moduleType = WidgetModuleType.DAY_SINGLE.code,
                showTargetYmd = true,
                showTargetLunarAndWeek = true
            ),
            bgPreset = WidgetBgPreset.WHITE.code,
            topDecor = WidgetTopDecor.COLOR_BAND.code,
            showCornerFlower = true,
            accentKey = "BLUE"
        ),
        CustomWidgetSpec(
            id = "preset_cal_day_4x2",
            name = "今日日历 + 重要时光",
            sizeType = WidgetSizeType.MEDIUM_4X2.code,
            layoutMode = WidgetLayoutMode.SPLIT_LR.code,
            primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.TODAY_CALENDAR.code),
            secondarySlot = WidgetSlotConfig(
                moduleType = WidgetModuleType.DAY_SINGLE.code,
                showTargetYmd = true,
                showTargetLunarAndWeek = true
            ),
            bgPreset = WidgetBgPreset.CREAM.code,
            topDecor = WidgetTopDecor.BINDER_HOLES.code,
            showCornerFlower = true,
            accentKey = "BLUE"
        ),
        CustomWidgetSpec(
            id = "preset_day_memo_4x2",
            name = "左时光 + 右待办双拼",
            sizeType = WidgetSizeType.MEDIUM_4X2.code,
            layoutMode = WidgetLayoutMode.SPLIT_LR.code,
            primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.DAY_SINGLE.code),
            secondarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
            bgPreset = WidgetBgPreset.CREAM.code,
            topDecor = WidgetTopDecor.WASHI_TAPE.code,
            showCornerFlower = true,
            accentKey = "APRICOT"
        ),
        CustomWidgetSpec(
            id = "preset_quote_4x2",
            name = "桌面拾句小纸条",
            sizeType = WidgetSizeType.MEDIUM_4X2.code,
            layoutMode = WidgetLayoutMode.SINGLE.code,
            primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.QUOTE_SLIP.code),
            bgPreset = WidgetBgPreset.CREAM.code,
            topDecor = WidgetTopDecor.WASHI_TAPE.code,
            showCornerFlower = true,
            accentKey = "BLUE"
        ),
        CustomWidgetSpec(
            id = "preset_board_4x4",
            name = "时光与随记全能看板",
            sizeType = WidgetSizeType.LARGE_4X4.code,
            layoutMode = WidgetLayoutMode.SPLIT_TB.code,
            primarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.DAY_LIST.code),
            secondarySlot = WidgetSlotConfig(moduleType = WidgetModuleType.MEMO_CARD.code),
            bgPreset = WidgetBgPreset.CREAM.code,
            topDecor = WidgetTopDecor.BINDER_HOLES.code,
            showCornerFlower = true,
            accentKey = "BLUE"
        )
    )

    suspend fun load(context: Context): WidgetStudioPayload = withContext(Dispatchers.IO) {
        mutex.withLock {
            readUnlocked(context)
        }
    }

    private fun readUnlocked(context: Context): WidgetStudioPayload {
        val file = storeFile(context)
        if (!file.exists()) {
            return WidgetStudioPayload(templates = defaultPresetTemplates())
        }
        val parsed = runCatching {
            json.decodeFromString<WidgetStudioPayload>(file.readText(Charsets.UTF_8))
        }.getOrNull()
        return if (parsed == null || parsed.templates.isEmpty()) {
            WidgetStudioPayload(
                templates = defaultPresetTemplates(),
                activeBindings = parsed?.activeBindings.orEmpty(),
                pendingPinSpec = parsed?.pendingPinSpec
            )
        } else {
            parsed
        }
    }

    private fun writeUnlocked(context: Context, payload: WidgetStudioPayload) {
        storeFile(context).writeText(json.encodeToString(payload), Charsets.UTF_8)
    }

    suspend fun saveTemplate(context: Context, spec: CustomWidgetSpec) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cur = readUnlocked(context)
            val updatedList = cur.templates.toMutableList()
            val idx = updatedList.indexOfFirst { it.id == spec.id }
            if (idx >= 0) updatedList[idx] = spec else updatedList.add(0, spec)
            writeUnlocked(context, cur.copy(templates = updatedList))
        }
    }

    suspend fun deleteTemplate(context: Context, templateId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cur = readUnlocked(context)
            val updated = cur.templates.filterNot { it.id == templateId }
            writeUnlocked(
                context,
                cur.copy(templates = updated.ifEmpty { defaultPresetTemplates() })
            )
        }
    }

    suspend fun bindWidget(context: Context, appWidgetId: Int, spec: CustomWidgetSpec) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = readUnlocked(context)
                val map = cur.activeBindings.toMutableMap()
                map[appWidgetId] = spec
                writeUnlocked(context, cur.copy(activeBindings = map))
            }
        }

    suspend fun removeWidget(context: Context, appWidgetId: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cur = readUnlocked(context)
            val map = cur.activeBindings.toMutableMap()
            map.remove(appWidgetId)
            writeUnlocked(context, cur.copy(activeBindings = map))
        }
    }

    suspend fun setPendingPinSpec(context: Context, spec: CustomWidgetSpec?) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = readUnlocked(context)
                writeUnlocked(
                    context,
                    cur.copy(
                        pendingPinSpec = spec,
                        pendingPinTimestampMs = if (spec != null) System.currentTimeMillis() else 0L
                    )
                )
            }
        }

    suspend fun consumePendingPinSpec(context: Context, expectedSize: WidgetSizeType): CustomWidgetSpec? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = readUnlocked(context)
                val pending = cur.pendingPinSpec
                val fresh = (System.currentTimeMillis() - cur.pendingPinTimestampMs) in 0..90_000L
                if (pending != null && fresh && pending.sizeType == expectedSize.code) {
                    writeUnlocked(context, cur.copy(pendingPinSpec = null, pendingPinTimestampMs = 0L))
                    pending
                } else {
                    null
                }
            }
        }

    suspend fun pruneInactiveBindings(context: Context, validWidgetIds: Set<Int>) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = readUnlocked(context)
                if (cur.activeBindings.keys.all { it in validWidgetIds }) return@withLock
                val filtered = cur.activeBindings.filterKeys { it in validWidgetIds }
                writeUnlocked(context, cur.copy(activeBindings = filtered))
            }
        }

    suspend fun bumpWidgetQuoteSeed(context: Context, appWidgetId: Int, isSecondary: Boolean) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val cur = readUnlocked(context)
                val spec = cur.activeBindings[appWidgetId] ?: return@withLock
                val updated = if (isSecondary) {
                    spec.copy(secondarySlot = spec.secondarySlot.copy(quoteSeed = spec.secondarySlot.quoteSeed + 1))
                } else {
                    spec.copy(primarySlot = spec.primarySlot.copy(quoteSeed = spec.primarySlot.quoteSeed + 1))
                }
                val map = cur.activeBindings.toMutableMap()
                map[appWidgetId] = updated
                writeUnlocked(context, cur.copy(activeBindings = map))
            }
        }

    suspend fun importWidgetBackgroundImage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@runCatching null

                val maxSide = 1600
                val ratio = min(1f, maxSide.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
                val targetW = (raw.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (raw.height * ratio).toInt().coerceAtLeast(1)
                val scaled = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                } else {
                    raw
                }

                val dir = File(context.filesDir, BG_DIR).apply { mkdirs() }
                val outFile = File(dir, "wbg_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                outFile.absolutePath
            }.getOrNull()
        }
}

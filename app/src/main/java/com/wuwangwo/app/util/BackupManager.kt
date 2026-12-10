package com.wuwangwo.app.util

import android.content.Context
import android.net.Uri
import com.wuwangwo.app.BuildConfig
import com.wuwangwo.app.data.AppDatabase
import com.wuwangwo.app.data.AppSyncHooks
import com.wuwangwo.app.data.DayBookEntity
import com.wuwangwo.app.data.DayEventEntity
import com.wuwangwo.app.data.MemoEntity
import com.wuwangwo.app.data.PreferencesRepository
import com.wuwangwo.app.data.QuoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 2,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAt: Long = System.currentTimeMillis(),
    val defaultTab: String = "MEMO",
    val memoGridMode: Boolean = true,
    val dayGridMode: Boolean = true,
    val showQuoteSlip: Boolean = true,
    val userNickname: String = "小窝主人",
    val userBio: String = "把温柔的日常与时光，轻轻收进窝里",
    val memos: List<MemoEntity> = emptyList(),
    val dayBooks: List<DayBookEntity> = emptyList(),
    val dayEvents: List<DayEventEntity> = emptyList(),
    val quotes: List<QuoteEntity> = emptyList()
)

data class BackupStats(
    val memoCount: Int,
    val dayCount: Int,
    val quoteCount: Int,
    val imageCount: Int
)

object BackupManager {

    private val backupJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    /**
     * 导出一键完整本地备份包 (.zip)，内含 backup.json 与备忘关联图片 images/ 目录
     */
    suspend fun exportFullZip(
        context: Context,
        targetUri: Uri
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val db = AppDatabase.getInstance(context)
            val prefs = PreferencesRepository(context).getSnapshot()
            val memos = db.memoDao().getAll()
            val books = db.dayBookDao().getAll()
            val events = db.dayEventDao().getAll()
            val quotes = db.quoteDao().getAll()

            val payload = BackupPayload(
                defaultTab = prefs.defaultTab,
                memoGridMode = prefs.memoGridMode,
                dayGridMode = prefs.dayGridMode,
                showQuoteSlip = prefs.showQuoteSlip,
                userNickname = prefs.userNickname,
                userBio = prefs.userBio,
                memos = memos,
                dayBooks = books,
                dayEvents = events,
                quotes = quotes
            )

            val jsonBytes = backupJson.encodeToString(payload).toByteArray(Charsets.UTF_8)
            val referencedImages = memos.flatMap { it.imagePaths() }.map { File(it).name }.distinct()
            var writtenImages = 0

            val outStream = context.contentResolver.openOutputStream(targetUri)
                ?: error("无法写入所选备份文件路径")

            ZipOutputStream(BufferedOutputStream(outStream)).use { zos ->
                zos.putNextEntry(ZipEntry("backup.json"))
                zos.write(jsonBytes)
                zos.closeEntry()

                for (imgName in referencedImages) {
                    val imgFile = LocalImageStorage.resolveFile(context, imgName)
                    if (imgFile.exists() && imgFile.isFile) {
                        zos.putNextEntry(ZipEntry("images/$imgName"))
                        FileInputStream(imgFile).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                        writtenImages += 1
                    }
                }
            }

            BackupStats(
                memoCount = memos.size,
                dayCount = events.size,
                quoteCount = quotes.size,
                imageCount = writtenImages
            )
        }
    }

    /**
     * 从 .zip 备份恢复全部数据与图片（支持覆盖恢复或合并导入）
     */
    suspend fun importFullZip(
        context: Context,
        sourceUri: Uri,
        overwriteExisting: Boolean
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            val inStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("无法读取备份文件")

            var payload: BackupPayload? = null
            var restoredImages = 0
            val imgDir = LocalImageStorage.imagesDir(context)

            val tempExtractDir = File(context.cacheDir, "restore_tmp_${System.currentTimeMillis()}").apply {
                mkdirs()
            }

            try {
                ZipInputStream(BufferedInputStream(inStream)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == "backup.json" -> {
                                    val baos = ByteArrayOutputStream()
                                    zis.copyTo(baos)
                                    val raw = baos.toString(Charsets.UTF_8.name())
                                    payload = backupJson.decodeFromString<BackupPayload>(raw)
                                }
                                entry.name.startsWith("images/") -> {
                                    val safeFileName = File(entry.name).name
                                    if (safeFileName.isNotBlank()) {
                                        val tmpOut = File(tempExtractDir, safeFileName)
                                        FileOutputStream(tmpOut).use { fos -> zis.copyTo(fos) }
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                val data = payload ?: error("该压缩包内未找到有效的勿忘窝 backup.json 数据")
                val db = AppDatabase.getInstance(context)
                val prefsRepo = PreferencesRepository(context)

                if (overwriteExisting) {
                    // 清理旧图片与表数据
                    imgDir.listFiles()?.forEach { it.delete() }
                    db.memoDao().deleteAll()
                    db.dayEventDao().deleteAll()
                    db.dayBookDao().deleteAll()
                    db.quoteDao().deleteAll()

                    tempExtractDir.listFiles()?.forEach { tmpFile ->
                        tmpFile.copyTo(File(imgDir, tmpFile.name), overwrite = true)
                        restoredImages += 1
                    }

                    if (data.dayBooks.isEmpty()) {
                        AppDatabase.ensureDefaultBooks(db)
                    } else {
                        data.dayBooks.forEach { db.dayBookDao().insert(it) }
                    }
                    data.dayEvents.forEach { db.dayEventDao().insert(it) }
                    data.memos.forEach { db.memoDao().insert(it) }
                    data.quotes.forEach { db.quoteDao().insert(it) }

                    prefsRepo.setDefaultTab(data.defaultTab)
                    prefsRepo.setMemoGridMode(data.memoGridMode)
                    prefsRepo.setDayGridMode(data.dayGridMode)
                    prefsRepo.setShowQuoteSlip(data.showQuoteSlip)
                    prefsRepo.updateProfile(data.userNickname, data.userBio)
                    prefsRepo.setPinnedQuoteId(-1L)
                } else {
                    // 合并模式：保留现有记录，按书名合并倒数本并重新映射新主键
                    tempExtractDir.listFiles()?.forEach { tmpFile ->
                        val target = File(imgDir, tmpFile.name)
                        if (!target.exists()) {
                            tmpFile.copyTo(target, overwrite = false)
                        }
                        restoredImages += 1
                    }

                    val existingBooks = AppDatabase.ensureDefaultBooks(db).toMutableList()
                    val bookIdMap = mutableMapOf<Long, Long>()
                    for (b in data.dayBooks) {
                        val matched = existingBooks.firstOrNull { it.name == b.name }
                        if (matched != null) {
                            bookIdMap[b.id] = matched.id
                        } else {
                            val newId = db.dayBookDao().insert(b.copy(id = 0))
                            val inserted = b.copy(id = newId)
                            existingBooks.add(inserted)
                            bookIdMap[b.id] = newId
                        }
                    }
                    val fallbackBookId = existingBooks.first().id

                    val existingEvents = db.dayEventDao().getAll()
                    for (ev in data.dayEvents) {
                        val dup = existingEvents.any {
                            it.title == ev.title && it.solarEpochDay == ev.solarEpochDay && it.isCountUp == ev.isCountUp
                        }
                        if (!dup) {
                            db.dayEventDao().insert(
                                ev.copy(
                                    id = 0,
                                    bookId = bookIdMap[ev.bookId] ?: fallbackBookId
                                )
                            )
                        }
                    }

                    val existingMemos = db.memoDao().getAll()
                    for (m in data.memos) {
                        val dup = existingMemos.any {
                            it.title == m.title && it.content == m.content && it.checklistJson == m.checklistJson
                        }
                        if (!dup) {
                            db.memoDao().insert(m.copy(id = 0))
                        }
                    }

                    val existingQuotes = db.quoteDao().getAll()
                    for (q in data.quotes) {
                        val dup = existingQuotes.any { it.content.trim() == q.content.trim() }
                        if (!dup) {
                            db.quoteDao().insert(q.copy(id = 0))
                        }
                    }
                }

                AppSyncHooks.onMemosChanged?.invoke(context.applicationContext)
                AppSyncHooks.onDaysChanged?.invoke(context.applicationContext)

                BackupStats(
                    memoCount = data.memos.size,
                    dayCount = data.dayEvents.size,
                    quoteCount = data.quotes.size,
                    imageCount = restoredImages
                )
            } finally {
                tempExtractDir.deleteRecursively()
            }
        }
    }
}

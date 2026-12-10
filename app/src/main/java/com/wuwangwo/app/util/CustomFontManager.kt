package com.wuwangwo.app.util

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.wuwangwo.app.data.AppFontStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedFontInfo(
    val filePath: String,
    val displayName: String
)

object CustomFontManager {

    private const val FONT_DIR = "custom_fonts"

    @Volatile
    private var cachedPath: String = ""

    @Volatile
    private var cachedTypeface: Typeface? = null

    @Volatile
    private var cachedComposeFamily: FontFamily? = null

    private fun fontsDir(context: Context): File =
        File(context.filesDir, FONT_DIR).apply { mkdirs() }

    suspend fun importFontFromUri(context: Context, uri: Uri): Result<ImportedFontInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                var rawName = "自定义字体.ttf"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val fetched = cursor.getString(idx)
                            if (!fetched.isNullOrBlank()) rawName = fetched.trim()
                        }
                    }
                }

                val lower = rawName.lowercase()
                if (!lower.endsWith(".ttf") && !lower.endsWith(".otf") && !lower.endsWith(".ttc")) {
                    error("请选择 .ttf 或 .otf 格式的字体文件")
                }

                val ext = rawName.substringAfterLast('.', "ttf")
                val dir = fontsDir(context)
                val tempFile = File(dir, "pending_${System.currentTimeMillis()}.$ext")

                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("无法读取所选字体文件")

                if (tempFile.length() < 1024L) {
                    tempFile.delete()
                    error("字体文件无效或已损坏")
                }

                // 使用系统 Typeface 引擎校验字体文件合法性
                val parsed = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
                if (parsed == null || parsed == Typeface.DEFAULT) {
                    // 注意部分字体可能与系统默认不同但 createFromFile 抛异常会返回 null
                    if (parsed == null) {
                        tempFile.delete()
                        error("无法解析该字体文件，请换一个标准 .ttf / .otf 字体")
                    }
                }

                // 清理旧字体文件释放空间
                dir.listFiles()?.forEach { existing ->
                    if (existing.absolutePath != tempFile.absolutePath) {
                        existing.delete()
                    }
                }

                val finalFile = File(dir, "user_font_${System.currentTimeMillis()}.$ext")
                val targetFile = if (tempFile.renameTo(finalFile)) finalFile else tempFile

                cachedPath = targetFile.absolutePath
                cachedTypeface = parsed
                cachedComposeFamily = parsed?.let { FontFamily(it) }

                val cleanTitle = rawName.substringBeforeLast('.').ifBlank { rawName }
                ImportedFontInfo(
                    filePath = targetFile.absolutePath,
                    displayName = cleanTitle
                )
            }
        }

    fun deleteAllCustomFonts(context: Context) {
        cachedPath = ""
        cachedTypeface = null
        cachedComposeFamily = null
        runCatching {
            File(context.filesDir, FONT_DIR).listFiles()?.forEach { it.delete() }
        }
    }

    private fun loadCustomTypefaceOrNull(path: String): Typeface? {
        if (path.isBlank()) return null
        if (path == cachedPath && cachedTypeface != null) return cachedTypeface
        val f = File(path)
        if (!f.exists() || !f.isFile) return null
        return runCatching {
            Typeface.createFromFile(f)?.also {
                cachedPath = path
                cachedTypeface = it
                cachedComposeFamily = FontFamily(it)
            }
        }.getOrNull()
    }

    fun resolveComposeFontFamily(style: AppFontStyle, customPath: String): FontFamily {
        return when (style) {
            AppFontStyle.SANS -> FontFamily.SansSerif
            AppFontStyle.SERIF -> FontFamily.Serif
            AppFontStyle.MONO -> FontFamily.Monospace
            AppFontStyle.CUSTOM -> {
                if (customPath == cachedPath && cachedComposeFamily != null) {
                    cachedComposeFamily!!
                } else {
                    loadCustomTypefaceOrNull(customPath)?.let { cachedComposeFamily }
                        ?: FontFamily.SansSerif
                }
            }
        }
    }

    fun resolveAndroidTypeface(style: AppFontStyle, customPath: String, bold: Boolean = false): Typeface {
        val tfStyle = if (bold) Typeface.BOLD else Typeface.NORMAL
        return when (style) {
            AppFontStyle.SANS -> Typeface.create(Typeface.SANS_SERIF, tfStyle)
            AppFontStyle.SERIF -> Typeface.create(Typeface.SERIF, tfStyle)
            AppFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, tfStyle)
            AppFontStyle.CUSTOM -> {
                val base = loadCustomTypefaceOrNull(customPath)
                if (base != null) Typeface.create(base, tfStyle)
                else Typeface.create(Typeface.SERIF, tfStyle)
            }
        }
    }
}

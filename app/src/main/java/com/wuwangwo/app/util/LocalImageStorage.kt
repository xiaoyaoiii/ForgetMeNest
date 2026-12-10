package com.wuwangwo.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalImageStorage {
    private const val DIR_NAME = "memo_images"

    private val memoryCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun imagesDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveFile(context: Context, relativeName: String): File =
        File(imagesDir(context), File(relativeName).name)

    suspend fun importUriToPrivateStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                // 1. 读取尺寸进行安全降采样
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                val maxSide = 1600
                var sampleSize = 1
                while (boundsOpts.outWidth / sampleSize > maxSide || boundsOpts.outHeight / sampleSize > maxSide) {
                    sampleSize *= 2
                }

                // 2. 读取 EXIF 旋转角
                val rotation = resolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null

                val finalBitmap = if (rotation != 0f) {
                    val matrix = Matrix().apply { postRotate(rotation) }
                    Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                        .also { if (it != rawBitmap) rawBitmap.recycle() }
                } else {
                    rawBitmap
                }

                val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
                val outFile = File(imagesDir(context), fileName)
                FileOutputStream(outFile).use { fos ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
                fileName
            }.getOrNull()
        }

    fun deleteImageFiles(context: Context, relativeNames: List<String>) {
        for (name in relativeNames) {
            val safeName = File(name).name
            memoryCache.remove("$safeName:thumb")
            memoryCache.remove("$safeName:full")
            runCatching { resolveFile(context, safeName).delete() }
        }
    }

    suspend fun loadBitmap(context: Context, relativeName: String, thumbnail: Boolean): Bitmap? =
        withContext(Dispatchers.IO) {
            val safeName = File(relativeName).name
            val cacheKey = "$safeName:${if (thumbnail) "thumb" else "full"}"
            memoryCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }

            val file = resolveFile(context, safeName)
            if (!file.exists()) return@withContext null

            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                val targetMax = if (thumbnail) 420 else 1600
                var sample = 1
                while (opts.outWidth / sample > targetMax || opts.outHeight / sample > targetMax) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.also {
                    memoryCache.put(cacheKey, it)
                }
            }.getOrNull()
        }
}

@Composable
fun rememberLocalImageBitmap(relativeName: String, thumbnail: Boolean = true): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, relativeName, thumbnail) {
        value = LocalImageStorage.loadBitmap(context, relativeName, thumbnail)?.asImageBitmap()
    }
}

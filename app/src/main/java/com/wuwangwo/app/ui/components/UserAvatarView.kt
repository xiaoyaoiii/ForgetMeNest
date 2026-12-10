package com.wuwangwo.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wuwangwo.app.ui.theme.ForgetBlue
import com.wuwangwo.app.ui.theme.ForgetBlueBorder
import com.wuwangwo.app.ui.theme.ForgetBlueDark
import com.wuwangwo.app.ui.theme.ForgetBlueSoft
import com.wuwangwo.app.ui.theme.WarmApricot
import com.wuwangwo.app.ui.theme.WarmApricotBorder
import com.wuwangwo.app.ui.theme.WarmApricotDark
import com.wuwangwo.app.ui.theme.WarmApricotSoft
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

data class PresetAvatarItem(
    val index: Int,
    val label: String,
    val isApricot: Boolean,
    val icon: ImageVector? // null for index 0 (勿忘花) & index 1 (温暖窝)
)

object AvatarHelper {
    val presetAvatars: List<PresetAvatarItem> = listOf(
        PresetAvatarItem(0, "勿忘花", false, null),
        PresetAvatarItem(1, "温暖窝", true, null),
        PresetAvatarItem(2, "暖阳", true, Icons.Rounded.WbSunny),
        PresetAvatarItem(3, "书卷", false, Icons.Rounded.AutoStories),
        PresetAvatarItem(4, "心动", true, Icons.Rounded.Favorite),
        PresetAvatarItem(5, "星光", false, Icons.Rounded.AutoAwesome),
        PresetAvatarItem(6, "萌宠", true, Icons.Rounded.Pets),
        PresetAvatarItem(7, "咖啡", false, Icons.Rounded.LocalCafe)
    )

    fun copyAndCropGalleryAvatar(context: Context, uri: Uri): String? {
        return try {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val side = min(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
            val x = (rawBitmap.width - side) / 2
            val y = (rawBitmap.height - side) / 2
            val square = Bitmap.createBitmap(rawBitmap, x, y, side, side)
            val targetSize = min(side, 360)
            val scaled = if (side > targetSize) {
                Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
            } else {
                square
            }

            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            "FILE:${outFile.absolutePath}"
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun UserAvatarView(
    avatarSpec: String,
    size: Dp = 64.dp,
    selectedRing: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fileBitmap = remember(avatarSpec) {
        if (avatarSpec.startsWith("FILE:")) {
            val path = avatarSpec.removePrefix("FILE:")
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else {
            null
        }
    }

    val presetIdx = remember(avatarSpec) {
        if (avatarSpec.startsWith("PRESET:")) {
            avatarSpec.removePrefix("PRESET:").toIntOrNull() ?: 0
        } else {
            0
        }
    }

    val item = AvatarHelper.presetAvatars[presetIdx.mod(AvatarHelper.presetAvatars.size)]
    val bgCol: Color = if (item.isApricot) WarmApricotSoft else ForgetBlueSoft
    val borderCol: Color = when {
        selectedRing && item.isApricot -> WarmApricot
        selectedRing -> ForgetBlue
        item.isApricot -> WarmApricotBorder
        else -> ForgetBlueBorder
    }
    val fgCol: Color = if (item.isApricot) WarmApricotDark else ForgetBlueDark

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgCol, CircleShape)
            .border(if (selectedRing) 2.2.dp else 1.5.dp, borderCol, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (fileBitmap != null) {
            Image(
                bitmap = fileBitmap,
                contentDescription = "用户头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (item.index) {
                0 -> ForgetMeNotFlower(size = size * 0.56f)
                1 -> CozyNestIllustration(size = size * 0.78f)
                else -> {
                    item.icon?.let { vec ->
                        Icon(
                            imageVector = vec,
                            contentDescription = item.label,
                            tint = fgCol,
                            modifier = Modifier.size(size * 0.50f)
                        )
                    }
                }
            }
        }
    }
}

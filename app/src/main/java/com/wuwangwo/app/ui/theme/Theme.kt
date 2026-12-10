package com.wuwangwo.app.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.wuwangwo.app.data.AppFontScale
import com.wuwangwo.app.data.AppFontStyle
import com.wuwangwo.app.util.CustomFontManager

private val WuWangWoLightScheme = lightColorScheme(
    primary = ForgetBlue,
    onPrimary = CardWhite,
    primaryContainer = ForgetBlueSoft,
    onPrimaryContainer = ForgetBlueDark,
    secondary = WarmApricot,
    onSecondary = CardWhite,
    secondaryContainer = WarmApricotSoft,
    onSecondaryContainer = WarmApricotDark,
    tertiary = WarmApricot,
    background = CreamBg,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    outlineVariant = WarmShadow,
    error = DangerRed
)

private fun buildWuWangWoTypography(family: FontFamily): Typography = Typography(
    headlineMedium = TextStyle(
        fontFamily = family,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = InkPrimary,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = InkPrimary,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkPrimary,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = family,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkPrimary,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        color = InkPrimary,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = InkPrimary,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = family,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = InkSecondary,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = family,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = InkSecondary,
        lineHeight = 16.sp
    )
)

@Composable
fun WuWangWoTheme(
    fontStyle: AppFontStyle = AppFontStyle.SANS,
    fontScale: AppFontScale = AppFontScale.STANDARD,
    customFontPath: String = "",
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = CreamBg.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = CardWhite.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    val family = remember(fontStyle, customFontPath) {
        CustomFontManager.resolveComposeFontFamily(fontStyle, customFontPath)
    }
    val typography = remember(family) {
        buildWuWangWoTypography(family)
    }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * fontScale.scaleFactor
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = WuWangWoLightScheme,
            typography = typography
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = family),
                content = content
            )
        }
    }
}

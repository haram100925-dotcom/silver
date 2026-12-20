package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class FontScaleLevel(val label: String, val multiplier: Float) {
    NORMAL("보통", 1.0f),
    LARGE("크게", 1.22f),
    EXTRA_LARGE("아주 크게", 1.42f)
}

enum class WidgetFontScaleLevel(val label: String, val multiplier: Float, val summary: String) {
    SMALL("작게", 0.78f, "글씨가 잘리지 않게 아담하게 표시합니다."),
    NORMAL("보통", 1.0f, "표준 크기로 깔끔하게 표시합니다."),
    LARGE("크게", 1.12f, "조금 더 크고 시원하게 표시합니다."),
    EXTRA_LARGE("아주 크게", 1.24f, "넓은 바탕화면에 맞춰 아주 크게 표시합니다.")
}

data class SeniorThemeConfig(
    val isHighContrast: Boolean = false,
    val fontScaleLevel: FontScaleLevel = FontScaleLevel.EXTRA_LARGE,
    val cardBorderWidth: Dp = 1.dp,
    val cardBorderColor: Color = Color(0xFFDDE2DF)
)

val LocalSeniorThemeConfig = staticCompositionLocalOf { SeniorThemeConfig() }

private val WarmLightColorScheme = lightColorScheme(
    primary = DeepJadePrimary,
    onPrimary = Color.White,
    primaryContainer = DeepJadeContainer,
    onPrimaryContainer = OnDeepJadeContainer,
    secondary = WarmAmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = TileRemoteAccent,
    onTertiary = Color.White,
    background = WarmIvoryBackground,
    onBackground = DeepCharcoalInk,
    surface = WarmIvorySurface,
    onSurface = DeepCharcoalInk,
    surfaceVariant = WarmIvorySurfaceVariant,
    onSurfaceVariant = MutedSlateInk,
    error = EmergencyCrimson,
    onError = Color.White,
    outline = Color(0xFFBFC8C4)
)

private val HighContrastColorScheme = lightColorScheme(
    primary = HighContrastPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = HighContrastInk,
    secondary = HighContrastSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = HighContrastInk,
    tertiary = Color(0xFF1E3A8A),
    onTertiary = Color.White,
    background = HighContrastBackground,
    onBackground = HighContrastInk,
    surface = HighContrastSurface,
    onSurface = HighContrastInk,
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = HighContrastInk,
    error = Color(0xFF991B1B),
    onError = Color.White,
    outline = HighContrastBorder
)

private val SeniorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SeniorHelperTheme(
    fontScaleLevel: FontScaleLevel = FontScaleLevel.EXTRA_LARGE,
    highContrastMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (highContrastMode) HighContrastColorScheme else WarmLightColorScheme
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * fontScaleLevel.multiplier).coerceAtMost(1.85f)
    )
    val config = SeniorThemeConfig(
        isHighContrast = highContrastMode,
        fontScaleLevel = fontScaleLevel,
        cardBorderWidth = if (highContrastMode) 2.5.dp else 1.dp,
        cardBorderColor = if (highContrastMode) HighContrastBorder else Color(0xFFDCE3DF)
    )

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalSeniorThemeConfig provides config
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SeniorTypography,
            shapes = SeniorShapes,
            content = content
        )
    }
}

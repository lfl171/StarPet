package com.starpet.core.utils.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** StarPet 全局限定字体（默认 Material 字体） */
val StarPetTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = 0.5.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelSmall = TextStyle(fontSize = 11.sp, letterSpacing = 0.4.sp),
)

/** 深空星海（默认暗色主题） */
private val DeepSpaceScheme = darkColorScheme(
    primary = StarPetColors.DeepAccent,
    onPrimary = Color(0xFF062033),
    primaryContainer = Color(0xFF1E4A66),
    onPrimaryContainer = Color(0xFFD6F0FF),
    secondary = StarPetColors.DeepViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF3A2A78),
    onSecondaryContainer = Color(0xFFE4DDFF),
    tertiary = StarPetColors.DeepGold,
    onTertiary = Color(0xFF332A00),
    background = StarPetColors.DeepBackground,
    onBackground = StarPetColors.DeepOnBackground,
    surface = StarPetColors.DeepCard,
    onSurface = StarPetColors.DeepOnCard,
    surfaceVariant = StarPetColors.DeepCardAlt,
    onSurfaceVariant = StarPetColors.DeepMuted,
    outline = StarPetColors.DeepOutline,
    outlineVariant = Color(0xFF2A3550),
    error = StarPetColors.DeepError,
    onError = Color(0xFF3A0000),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDADA),
    surfaceContainerLowest = Color(0xFF0C1019),
    surfaceContainerLow = Color(0xFF151B2A),
    surfaceContainer = Color(0xFF1A2234),
    surfaceContainerHigh = Color(0xFF202A40),
    surfaceContainerHighest = Color(0xFF26324C),
)

/** 极简纯黑（OLED 省电） */
private val OledScheme = darkColorScheme(
    primary = StarPetColors.OledAccent,
    onPrimary = Color(0xFF04182B),
    primaryContainer = Color(0xFF103A52),
    onPrimaryContainer = Color(0xFFCBE9FF),
    secondary = StarPetColors.OledViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2B2160),
    onSecondaryContainer = Color(0xFFE0DAFF),
    tertiary = StarPetColors.DeepGold,
    onTertiary = Color(0xFF2E2600),
    background = StarPetColors.OledBackground,
    onBackground = StarPetColors.OledOnBackground,
    surface = StarPetColors.OledCard,
    onSurface = Color(0xFFC7D3EA),
    surfaceVariant = StarPetColors.OledCardAlt,
    onSurfaceVariant = StarPetColors.OledMuted,
    outline = Color(0xFF1E2940),
    outlineVariant = Color(0xFF1A2338),
    error = StarPetColors.DeepError,
    onError = Color(0xFF360000),
    errorContainer = Color(0xFF521414),
    onErrorContainer = Color(0xFFFFD6D6),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080C16),
    surfaceContainer = Color(0xFF0D1322),
    surfaceContainerHigh = Color(0xFF111A2E),
    surfaceContainerHighest = Color(0xFF16213A),
)

/** 晨光治愈（浅色） */
private val AuroraScheme = lightColorScheme(
    primary = StarPetColors.AuroraAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF16325E),
    secondary = StarPetColors.AuroraViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBDFFF),
    onSecondaryContainer = Color(0xFF34155E),
    tertiary = Color(0xFFFF8FA5),
    onTertiary = Color(0xFF4A1120),
    background = StarPetColors.AuroraBackground,
    onBackground = StarPetColors.AuroraOnBackground,
    surface = StarPetColors.AuroraCard,
    onSurface = Color(0xFF222B3E),
    surfaceVariant = StarPetColors.AuroraCardAlt,
    onSurfaceVariant = StarPetColors.AuroraMuted,
    outline = StarPetColors.AuroraOutline,
    outlineVariant = Color(0xFFE4EAF5),
    error = Color(0xFFD64545),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDADA),
    onErrorContainer = Color(0xFF5C1010),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5FC),
    surfaceContainer = Color(0xFFECF1FA),
    surfaceContainerHigh = Color(0xFFE6ECF7),
    surfaceContainerHighest = Color(0xFFDFE7F4),
)

/**
 * StarPet 主题入口：按 [ThemeMode] 应用配色与字体。
 */
@Composable
fun StarPetTheme(
    mode: ThemeMode = ThemeMode.DEEP_SPACE,
    content: @Composable () -> Unit,
) {
    val scheme = when (mode) {
        ThemeMode.DEEP_SPACE -> DeepSpaceScheme
        ThemeMode.OLED -> OledScheme
        ThemeMode.AURORA -> AuroraScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = StarPetTypography,
        content = content,
    )
}

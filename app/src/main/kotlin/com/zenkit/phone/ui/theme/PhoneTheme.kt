package com.zenkit.phone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitColors
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.common.designsystem.ZenKitTheme

data class PhonePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerSoft: Color,
    val hairline: Color,
    val scrim: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
)

fun lightPhonePalette(): PhonePalette = PhonePalette(
    isDark = false,
    background = ZenKitColors.LightBackground,
    surface = ZenKitColors.LightSurface,
    surfaceAlt = Color(0xFFF1F3F2),
    text = ZenKitColors.LightText,
    muted = ZenKitColors.LightMuted,
    accent = Color(0xFF1FB56B),
    onAccent = Color.White,
    accentSoft = Color(0xFFE1F4EA),
    onAccentSoft = Color(0xFF127A47),
    danger = Color(0xFFD9483F),
    onDanger = Color.White,
    dangerSoft = Color(0xFFFCE8E6),
    hairline = Color(0x14000000),
    scrim = Color(0x66000000),
    shimmerBase = Color(0xFFE5E7E9),
    shimmerHighlight = Color(0xFFF7F8F9),
)

fun darkPhonePalette(): PhonePalette = PhonePalette(
    isDark = true,
    background = ZenKitColors.DarkBackground,
    surface = ZenKitColors.DarkSurface,
    surfaceAlt = Color(0xFF343438),
    text = ZenKitColors.DarkText,
    muted = ZenKitColors.DarkMuted,
    accent = Color(0xFF52C57F),
    onAccent = Color(0xFF082312),
    accentSoft = Color(0xFF17382A),
    onAccentSoft = Color(0xFF7EE0A6),
    danger = Color(0xFFFF6B61),
    onDanger = Color(0xFF1D1D1D),
    dangerSoft = Color(0xFF3D2321),
    hairline = Color(0x1AFFFFFF),
    scrim = Color(0x99000000),
    shimmerBase = Color(0xFF323236),
    shimmerHighlight = Color(0xFF404046),
)

val LocalPhonePalette = staticCompositionLocalOf { lightPhonePalette() }

object PhoneShapes {
    /** 卡片 / 引导面板的大圆角。 */
    val Card = RoundedCornerShape(22.dp)

    /** 单行卡片、小卡片。 */
    val CardSmall = RoundedCornerShape(18.dp)

    /** 列表同组行：组首 / 组尾 20dp，组内 4dp。 */
    fun groupedRow(first: Boolean, last: Boolean): RoundedCornerShape = RoundedCornerShape(
        topStart = if (first) 20.dp else 4.dp,
        topEnd = if (first) 20.dp else 4.dp,
        bottomStart = if (last) 20.dp else 4.dp,
        bottomEnd = if (last) 20.dp else 4.dp,
    )

    val Pill = ZenKitShapes.Pill
    val Control = RoundedCornerShape(16.dp)
    val Menu = RoundedCornerShape(20.dp)
}

private val PhoneTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.7).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun PhoneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    ZenKitTheme(darkTheme = darkTheme) {
        val palette = if (darkTheme) darkPhonePalette() else lightPhonePalette()
        val base = MaterialTheme.colorScheme
        val colors = base.copy(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.onAccentSoft,
            inversePrimary = palette.onAccentSoft,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.onAccentSoft,
            tertiary = palette.accent,
            onTertiary = palette.onAccent,
            tertiaryContainer = palette.accentSoft,
            onTertiaryContainer = palette.onAccentSoft,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.muted,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = palette.surface,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surface,
            surfaceContainerHighest = palette.surfaceAlt,
            outline = palette.muted,
            outlineVariant = palette.hairline,
            error = palette.danger,
            onError = palette.onDanger,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger,
            inverseSurface = palette.text,
            inverseOnSurface = palette.surface,
            scrim = palette.scrim,
        )
        MaterialTheme(
            colorScheme = colors,
            typography = PhoneTypography,
        ) {
            CompositionLocalProvider(
                LocalPhonePalette provides palette,
                content = content,
            )
        }
    }
}

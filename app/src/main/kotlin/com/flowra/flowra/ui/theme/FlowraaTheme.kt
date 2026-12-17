package com.flowra.flowra.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.flowra.flowra.domain.model.AppThemeMode

/**
 * Legacy brand palette anchors kept alongside Astryx tokens for charts & fixed accents.
 */
object AppBrandColors {
    val primaryBlue = Color(0xFF4F46E5)
    val primaryIndigo = Color(0xFF6366F1)
    val studyBlue = Color(0xFF3B82F6)
    val successGreen = Color(0xFF10B981)
    val warningOrange = Color(0xFFF59E0B)
    val dangerRed = Color(0xFFEF4444)
    val budgetSafe = Color(0xFF22C55E)
}

@Composable
fun isReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            ) == 0.0f
        }.getOrDefault(false)
    }
}

@Composable
fun FlowraaTheme(
    preset: AstryxThemePreset = AstryxThemePreset.INDIGO,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }

    val ax = remember(preset, isDark) {
        AstryxThemeData.forPreset(preset, isDark)
    }

    val errorTone = ax.tone(AstryxTone.ERROR)
    val infoTone = ax.tone(AstryxTone.INFO)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = ax.accent,
            onPrimary = ax.onAccent,
            primaryContainer = ax.accentMuted,
            onPrimaryContainer = ax.textPrimary,
            secondary = infoTone.solid,
            onSecondary = infoTone.onSolid,
            secondaryContainer = infoTone.muted,
            onSecondaryContainer = infoTone.onMuted,
            background = ax.bgBody,
            onBackground = ax.textPrimary,
            surface = ax.bgSurface,
            onSurface = ax.textPrimary,
            surfaceVariant = ax.bgMuted,
            onSurfaceVariant = ax.textSecondary,
            surfaceContainerHighest = ax.bgPopover,
            surfaceContainerLow = ax.bgCard,
            error = errorTone.solid,
            onError = errorTone.onSolid,
            outline = ax.borderEmphasized,
            outlineVariant = ax.border,
        )
    } else {
        lightColorScheme(
            primary = ax.accent,
            onPrimary = ax.onAccent,
            primaryContainer = ax.accentMuted,
            onPrimaryContainer = ax.textPrimary,
            secondary = infoTone.solid,
            onSecondary = infoTone.onSolid,
            secondaryContainer = infoTone.muted,
            onSecondaryContainer = infoTone.onMuted,
            background = ax.bgBody,
            onBackground = ax.textPrimary,
            surface = ax.bgSurface,
            onSurface = ax.textPrimary,
            surfaceVariant = ax.bgMuted,
            onSurfaceVariant = ax.textSecondary,
            surfaceContainerHighest = ax.bgPopover,
            surfaceContainerLow = ax.bgCard,
            error = errorTone.solid,
            onError = errorTone.onSolid,
            outline = ax.borderEmphasized,
            outlineVariant = ax.border,
        )
    }

    val typography = remember(ax) {
        buildFlowraaTypography(ax)
    }

    val shapes = remember {
        Shapes(
            extraSmall = RoundedCornerShape(AstryxRadius.inner),
            small = RoundedCornerShape(AstryxRadius.element),
            medium = RoundedCornerShape(AstryxRadius.container),
            large = RoundedCornerShape(AstryxRadius.sheet),
            extraLarge = RoundedCornerShape(AstryxRadius.page),
        )
    }

    CompositionLocalProvider(LocalAstryxTheme provides ax) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

private fun buildFlowraaTypography(ax: AstryxThemeData): Typography {
    val heading = ax.headingFontFamily
    val body = ax.bodyFontFamily
    return Typography(
        displaySmall = TextStyle(
            fontFamily = heading,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            color = ax.textPrimary,
        ),
        headlineLarge = TextStyle(
            fontFamily = heading,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.5).sp,
            color = ax.textPrimary,
        ),
        headlineMedium = TextStyle(
            fontFamily = heading,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.4).sp,
            color = ax.textPrimary,
        ),
        headlineSmall = TextStyle(
            fontFamily = heading,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.3).sp,
            color = ax.textPrimary,
        ),
        titleLarge = TextStyle(
            fontFamily = heading,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.25).sp,
            color = ax.textPrimary,
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.1).sp,
            color = ax.textPrimary,
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = ax.textPrimary,
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = ax.textPrimary,
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = ax.textPrimary,
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = ax.textSecondary,
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            color = ax.textPrimary,
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            color = ax.textSecondary,
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            color = ax.textSecondary,
        ),
    )
}

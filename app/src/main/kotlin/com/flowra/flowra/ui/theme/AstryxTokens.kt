package com.flowra.flowra.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flowra.flowra.R

/**
 * Available Astryx-inspired visual theme presets selectable in Settings.
 * Protected keys ('indigo', 'neutral', 'matcha', 'stone', 'butter') remain unchanged.
 */
enum class AstryxThemePreset(
    val key: String,
    val displayName: String,
    val description: String,
) {
    INDIGO("indigo", "Flowraa Indigo", "Signature indigo accent on crisp Astryx surfaces"),
    NEUTRAL("neutral", "Astryx Neutral", "Minimalist grayscale palette with blue accents"),
    MATCHA("matcha", "Astryx Matcha", "Earthy botanical greens and warm organic surfaces"),
    STONE("stone", "Astryx Stone", "Cool architectural slate and sandstone tones"),
    BUTTER("butter", "Astryx Butter", "Warm golden cream surfaces with vivid blue & amber");

    companion object {
        fun fromKey(key: String?): AstryxThemePreset =
            entries.firstOrNull { it.key == key } ?: INDIGO
    }
}

enum class AstryxElevation {
    NONE,
    LOW,
    MED,
    HIGH,
}

enum class AstryxTone {
    NEUTRAL,
    ACCENT,
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    BLUE,
    CYAN,
    GREEN,
    ORANGE,
    PINK,
    PURPLE,
    RED,
    TEAL,
    YELLOW,
}

object AstryxSpacing {
    val s2: Dp = 2.dp
    val xs: Dp = 4.dp
    val s6: Dp = 6.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val base: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object AstryxRadius {
    val none: Dp = 0.dp
    val inner: Dp = 6.dp
    val element: Dp = 10.dp
    val container: Dp = 12.dp
    val sheet: Dp = 20.dp
    val page: Dp = 28.dp
    val full: Dp = 9999.dp
}

object AstryxMotion {
    // Meta Astryx motion tokens: --duration-fast / -medium / -slow
    const val FAST_MS = 175
    const val MEDIUM_MS = 410
    const val SLOW_MS = 975
    val standardEasing = CubicBezierEasing(0.24f, 1.0f, 0.4f, 1.0f)
    val exitEasing = CubicBezierEasing(0.3f, 0.0f, 0.6f, 0.6f)
}

@Immutable
data class AstryxToneColors(
    val solid: Color,
    val onSolid: Color,
    val muted: Color,
    val onMuted: Color,
    val border: Color,
    val icon: Color,
    val text: Color,
)

object AstryxFontFamilies {
    val figtree: FontFamily = FontFamily(
        Font(R.font.figtree_regular, FontWeight.Normal),
        Font(R.font.figtree_medium, FontWeight.Medium),
        Font(R.font.figtree_semibold, FontWeight.SemiBold),
        Font(R.font.figtree_bold, FontWeight.Bold),
        Font(R.font.figtree_extrabold, FontWeight.ExtraBold),
    )

    val dmSans: FontFamily = FontFamily(
        Font(R.font.dm_sans_regular, FontWeight.Normal),
        Font(R.font.dm_sans_medium, FontWeight.Medium),
        Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
        Font(R.font.dm_sans_bold, FontWeight.Bold),
        Font(R.font.dm_sans_bold, FontWeight.ExtraBold),
    )

    val montserrat: FontFamily = FontFamily(
        Font(R.font.montserrat_regular, FontWeight.Normal),
        Font(R.font.montserrat_medium, FontWeight.Medium),
        Font(R.font.montserrat_semibold, FontWeight.SemiBold),
        Font(R.font.montserrat_bold, FontWeight.Bold),
        Font(R.font.montserrat_extrabold, FontWeight.ExtraBold),
    )

    val outfit: FontFamily = FontFamily(
        Font(R.font.outfit_regular, FontWeight.Normal),
        Font(R.font.outfit_medium, FontWeight.Medium),
        Font(R.font.outfit_semibold, FontWeight.SemiBold),
        Font(R.font.outfit_bold, FontWeight.Bold),
        Font(R.font.outfit_extrabold, FontWeight.ExtraBold),
    )

    fun byName(name: String): FontFamily = when (name) {
        "DM Sans" -> dmSans
        "Montserrat" -> montserrat
        "Outfit" -> outfit
        else -> figtree
    }
}

@Immutable
data class AstryxThemeData(
    val preset: AstryxThemePreset,
    val isDark: Boolean,
    val bgBody: Color,
    val bgSurface: Color,
    val bgCard: Color,
    val bgPopover: Color,
    val bgMuted: Color,
    val bgInverted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val textAccent: Color,
    val iconPrimary: Color,
    val iconSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentMuted: Color,
    val neutralFill: Color,
    val overlayHover: Color,
    val overlayPressed: Color,
    val border: Color,
    val borderEmphasized: Color,
    val borderControl: Color,
    val track: Color,
    val bodyFontName: String,
    val headingFontName: String,
    val bodyFontFamily: FontFamily,
    val headingFontFamily: FontFamily,
    private val tones: Map<AstryxTone, AstryxToneColors>,
) {
    fun tone(tone: AstryxTone): AstryxToneColors =
        tones[tone] ?: tones.getValue(AstryxTone.NEUTRAL)

    fun bezelBorder(elevation: AstryxElevation): Color {
        if (!isDark) return border
        return when (elevation) {
            AstryxElevation.NONE -> border
            AstryxElevation.LOW -> Color.White.copy(alpha = 0.09f)
            AstryxElevation.MED -> Color.White.copy(alpha = 0.12f)
            AstryxElevation.HIGH -> Color.White.copy(alpha = 0.16f)
        }
    }

    fun shadowElevationDp(elevation: AstryxElevation): Dp {
        if (elevation == AstryxElevation.NONE) return 0.dp
        return when (elevation) {
            AstryxElevation.LOW -> if (isDark) 3.dp else 2.dp
            AstryxElevation.MED -> if (isDark) 6.dp else 4.dp
            AstryxElevation.HIGH -> if (isDark) 10.dp else 8.dp
            AstryxElevation.NONE -> 0.dp
        }
    }

    companion object {
        fun forPreset(preset: AstryxThemePreset, isDark: Boolean): AstryxThemeData {
            val spec = presetSpecs.getValue(preset)

            val bgBody = if (isDark) spec.darkBody else spec.lightBody
            val bgSurface = if (isDark) spec.darkSurface else spec.lightSurface
            val bgCard = if (isDark) spec.darkCard else spec.lightCard
            val bgPopover = if (isDark) spec.darkPopover else spec.lightPopover
            val bgMuted = if (isDark) spec.darkMuted else spec.lightMuted
            val textPrimary = if (isDark) spec.darkTextPrimary else spec.lightTextPrimary
            val textSecondary = if (isDark) spec.darkTextSecondary else spec.lightTextSecondary
            val accent = if (isDark) spec.darkAccent else spec.lightAccent
            val onAccent = if (isDark) spec.darkOnAccent else spec.lightOnAccent
            val border = if (isDark) spec.darkBorder else spec.lightBorder
            val borderEmphasized =
                if (isDark) spec.darkBorderEmphasized else spec.lightBorderEmphasized

            val neutralFill = textPrimary.copy(alpha = if (isDark) 0.14f else 0.07f)

            val infoSolid = if (isDark) spec.darkInfo else spec.lightInfo
            val successSolid = if (isDark) spec.darkSuccess else spec.lightSuccess
            val warningSolid = if (isDark) spec.darkWarning else spec.lightWarning
            val errorSolid = if (isDark) spec.darkError else spec.lightError

            fun makeTone(
                solid: Color,
                lightText: Color,
                darkText: Color,
                onSolidLight: Color = Color.White,
                onSolidDark: Color = Color(0xFF111111),
                lightMutedBg: Color = solid.copy(alpha = 0.12f),
                darkMutedBg: Color = solid.copy(alpha = 0.18f),
            ): AstryxToneColors {
                val fg = if (isDark) darkText else lightText
                return AstryxToneColors(
                    solid = solid,
                    onSolid = if (isDark) onSolidDark else onSolidLight,
                    muted = if (isDark) darkMutedBg else lightMutedBg,
                    onMuted = fg,
                    border = solid.copy(alpha = if (isDark) 0.36f else 0.28f),
                    icon = fg,
                    text = fg,
                )
            }

            val tones = mapOf(
                AstryxTone.NEUTRAL to AstryxToneColors(
                    solid = if (isDark) Color(0xFFE2E2E2) else Color(0xFF1B1B1B),
                    onSolid = if (isDark) Color(0xFF111111) else Color.White,
                    muted = neutralFill,
                    onMuted = textPrimary,
                    border = borderEmphasized,
                    icon = textSecondary,
                    text = textPrimary,
                ),
                AstryxTone.ACCENT to makeTone(
                    solid = accent,
                    lightText = accent,
                    darkText = accent,
                    onSolidLight = spec.lightOnAccent,
                    onSolidDark = spec.darkOnAccent,
                    lightMutedBg = accent.copy(alpha = 0.12f),
                    darkMutedBg = accent.copy(alpha = 0.20f),
                ),
                AstryxTone.INFO to makeTone(
                    solid = infoSolid,
                    lightText = Color(0xFF0055B3),
                    darkText = Color(0xFF93BCFF),
                ),
                AstryxTone.SUCCESS to makeTone(
                    solid = successSolid,
                    lightText = Color(0xFF146C14),
                    darkText = Color(0xFF7AD268),
                ),
                AstryxTone.WARNING to makeTone(
                    solid = warningSolid,
                    lightText = Color(0xFF8C5A00),
                    darkText = Color(0xFFFFD84D),
                    onSolidLight = Color(0xFF111111),
                    onSolidDark = Color(0xFF111111),
                ),
                AstryxTone.ERROR to makeTone(
                    solid = errorSolid,
                    lightText = Color(0xFFB41E2B),
                    darkText = Color(0xFFFF9388),
                ),
                AstryxTone.BLUE to makeTone(
                    solid = infoSolid,
                    lightText = Color(0xFF042F97),
                    darkText = Color(0xFFAFD7FF),
                ),
                AstryxTone.CYAN to makeTone(
                    solid = if (isDark) Color(0xFF26C6DA) else Color(0xFF0C6F82),
                    lightText = Color(0xFF014975),
                    darkText = Color(0xFFA1EEF9),
                ),
                AstryxTone.GREEN to makeTone(
                    solid = successSolid,
                    lightText = Color(0xFF09441F),
                    darkText = Color(0xFFA5F690),
                ),
                AstryxTone.ORANGE to makeTone(
                    solid = if (isDark) Color(0xFFF7A266) else Color(0xFFD57113),
                    lightText = Color(0xFF733100),
                    darkText = Color(0xFFFFB37E),
                ),
                AstryxTone.PINK to makeTone(
                    solid = if (isDark) Color(0xFFEC407A) else Color(0xFFB10E69),
                    lightText = Color(0xFF650053),
                    darkText = Color(0xFFFEADE3),
                ),
                AstryxTone.PURPLE to makeTone(
                    solid = if (isDark) Color(0xFFA594FF) else Color(0xFF5B08D8),
                    lightText = Color(0xFF3E0697),
                    darkText = Color(0xFFC4B5FD),
                ),
                AstryxTone.RED to makeTone(
                    solid = errorSolid,
                    lightText = Color(0xFF7B0210),
                    darkText = Color(0xFFFFB2B8),
                ),
                AstryxTone.TEAL to makeTone(
                    solid = if (isDark) Color(0xFF40DCCD) else Color(0xFF0C7365),
                    lightText = Color(0xFF083943),
                    darkText = Color(0xFF7BE8DF),
                ),
                AstryxTone.YELLOW to makeTone(
                    solid = warningSolid,
                    lightText = Color(0xFF753F07),
                    darkText = Color(0xFFFBCE03),
                    onSolidLight = Color(0xFF111111),
                    onSolidDark = Color(0xFF111111),
                ),
            )

            return AstryxThemeData(
                preset = preset,
                isDark = isDark,
                bgBody = bgBody,
                bgSurface = bgSurface,
                bgCard = bgCard,
                bgPopover = bgPopover,
                bgMuted = bgMuted,
                bgInverted = if (isDark) Color(0xFFF1F1F1) else Color(0xFF1B1B1B),
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                textDisabled = textPrimary.copy(alpha = 0.38f),
                textAccent = accent,
                iconPrimary = textPrimary,
                iconSecondary = textSecondary,
                accent = accent,
                onAccent = onAccent,
                accentMuted = accent.copy(alpha = if (isDark) 0.22f else 0.12f),
                neutralFill = neutralFill,
                overlayHover = textPrimary.copy(alpha = 0.05f),
                overlayPressed = textPrimary.copy(alpha = 0.10f),
                border = border,
                borderEmphasized = borderEmphasized,
                borderControl = if (isDark) Color(0xFF6A6A70) else Color(0xFF848489),
                track = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                bodyFontName = spec.bodyFont,
                headingFontName = spec.headingFont,
                bodyFontFamily = AstryxFontFamilies.byName(spec.bodyFont),
                headingFontFamily = AstryxFontFamilies.byName(spec.headingFont),
                tones = tones,
            )
        }
    }
}

private data class PresetSpec(
    val lightBody: Color,
    val lightSurface: Color,
    val lightCard: Color,
    val lightPopover: Color,
    val lightMuted: Color,
    val lightTextPrimary: Color,
    val lightTextSecondary: Color,
    val lightAccent: Color,
    val lightOnAccent: Color,
    val lightBorder: Color,
    val lightBorderEmphasized: Color,
    val darkBody: Color,
    val darkSurface: Color,
    val darkCard: Color,
    val darkPopover: Color,
    val darkMuted: Color,
    val darkTextPrimary: Color,
    val darkTextSecondary: Color,
    val darkAccent: Color,
    val darkOnAccent: Color,
    val darkBorder: Color,
    val darkBorderEmphasized: Color,
    val lightInfo: Color = Color(0xFF0074E2),
    val darkInfo: Color = Color(0xFF6D9CFE),
    val bodyFont: String = "Figtree",
    val headingFont: String = "Figtree",
) {
    val lightSuccess: Color get() = Color(0xFF198100)
    val darkSuccess: Color get() = Color(0xFF64AF4C)
    val lightWarning: Color get() = Color(0xFFF59E0B)
    val darkWarning: Color get() = Color(0xFFFFCE2F)
    val lightError: Color get() = Color(0xFFC9303A)
    val darkError: Color get() = Color(0xFFFF705D)
}

private val presetSpecs: Map<AstryxThemePreset, PresetSpec> = mapOf(
    AstryxThemePreset.INDIGO to PresetSpec(
        lightBody = Color(0xFFF3F4F8),
        lightSurface = Color(0xFFFFFFFF),
        lightCard = Color(0xFFFFFFFF),
        lightPopover = Color(0xFFFFFFFF),
        lightMuted = Color(0xFFECEDF3),
        lightTextPrimary = Color(0xFF0F1322),
        lightTextSecondary = Color(0xFF4B5568),
        lightAccent = Color(0xFF4F46E5),
        lightOnAccent = Color.White,
        lightBorder = Color(0x140F1322),
        lightBorderEmphasized = Color(0xFFD5D8E4),
        darkBody = Color(0xFF111218),
        darkSurface = Color(0xFF1A1C24),
        darkCard = Color(0xFF181A22),
        darkPopover = Color(0xFF222530),
        darkMuted = Color(0xFF20222C),
        darkTextPrimary = Color(0xFFF3F4F8),
        darkTextSecondary = Color(0xFFA6ACBE),
        darkAccent = Color(0xFF7B82FF),
        darkOnAccent = Color(0xFF0B0D18),
        darkBorder = Color(0x1AF3F4F8),
        darkBorderEmphasized = Color(0xFF343848),
    ),
    AstryxThemePreset.NEUTRAL to PresetSpec(
        lightBody = Color(0xFFF1F1F1),
        lightSurface = Color(0xFFFFFFFF),
        lightCard = Color(0xFFFFFFFF),
        lightPopover = Color(0xFFFFFFFF),
        lightMuted = Color(0xFFE7E7E7),
        lightTextPrimary = Color(0xFF000000),
        lightTextSecondary = Color(0xFF474747),
        lightAccent = Color(0xFF1B1B1B),
        lightOnAccent = Color.White,
        lightBorder = Color(0x14000000),
        lightBorderEmphasized = Color(0xFFD4D4D4),
        darkBody = Color(0xFF141414),
        darkSurface = Color(0xFF222222),
        darkCard = Color(0xFF1B1B1B),
        darkPopover = Color(0xFF262626),
        darkMuted = Color(0xFF1E1E1E),
        darkTextPrimary = Color(0xFFFFFFFF),
        darkTextSecondary = Color(0xFFABABAB),
        darkAccent = Color(0xFFF1F1F1),
        darkOnAccent = Color(0xFF111111),
        darkBorder = Color(0x1AFFFFFF),
        darkBorderEmphasized = Color(0xFF474747),
    ),
    AstryxThemePreset.MATCHA to PresetSpec(
        lightBody = Color(0xFFF0F0E0),
        lightSurface = Color(0xFFFFFFFF),
        lightCard = Color(0xFFFFFFFF),
        lightPopover = Color(0xFFFFFFFF),
        lightMuted = Color(0xFFE7EAD4),
        lightTextPrimary = Color(0xFF21270A),
        lightTextSecondary = Color(0xFF5A6B2A),
        lightAccent = Color(0xFF3E481D),
        lightOnAccent = Color.White,
        lightBorder = Color(0xFFDCE3CE),
        lightBorderEmphasized = Color(0xFFB7C29E),
        darkBody = Color(0xFF12140E),
        darkSurface = Color(0xFF1E2016),
        darkCard = Color(0xFF1A1C14),
        darkPopover = Color(0xFF24281B),
        darkMuted = Color(0xFF171912),
        darkTextPrimary = Color(0xFFC0CBA9),
        darkTextSecondary = Color(0xFFA8BF6A),
        darkAccent = Color(0xFFC0CBA9),
        darkOnAccent = Color(0xFF1E2016),
        darkBorder = Color(0x1AC0CBA9),
        darkBorderEmphasized = Color(0xFF4C552E),
        bodyFont = "DM Sans",
        headingFont = "DM Sans",
    ),
    AstryxThemePreset.STONE to PresetSpec(
        lightBody = Color(0xFFF0F0F7),
        lightSurface = Color(0xFFFFFFFF),
        lightCard = Color(0xFFFFFFFF),
        lightPopover = Color(0xFFFFFFFF),
        lightMuted = Color(0xFFE2E2E8),
        lightTextPrimary = Color(0xFF25252A),
        lightTextSecondary = Color(0xFF5F5F64),
        lightAccent = Color(0xFF25252A),
        lightOnAccent = Color.White,
        lightBorder = Color(0x1425252A),
        lightBorderEmphasized = Color(0xFFC6C5D0),
        darkBody = Color(0xFF101018),
        darkSurface = Color(0xFF1B1B21),
        darkCard = Color(0xFF1B1B21),
        darkPopover = Color(0xFF25252A),
        darkMuted = Color(0xFF25252A),
        darkTextPrimary = Color(0xFFF0F0F9),
        darkTextSecondary = Color(0xFFABABB3),
        darkAccent = Color(0xFFF0F0F9),
        darkOnAccent = Color(0xFF1B1B21),
        darkBorder = Color(0x1AF0F0F9),
        darkBorderEmphasized = Color(0xFF46464E),
        bodyFont = "Figtree",
        headingFont = "Montserrat",
    ),
    AstryxThemePreset.BUTTER to PresetSpec(
        lightBody = Color(0xFFFDFBE4),
        lightSurface = Color(0xFFFFFFFF),
        lightCard = Color(0xFFFFFFFF),
        lightPopover = Color(0xFFFFFFFF),
        lightMuted = Color(0xFFF3F2E2),
        lightTextPrimary = Color(0xFF1D1C11),
        lightTextSecondary = Color(0xFF605F52),
        lightAccent = Color(0xFF225BFF),
        lightOnAccent = Color.White,
        lightBorder = Color(0xFFE5E3D4),
        lightBorderEmphasized = Color(0xFFC7C4B2),
        darkBody = Color(0xFF1A120C),
        darkSurface = Color(0xFF261A13),
        darkCard = Color(0xFF2E2117),
        darkPopover = Color(0xFF3A2A1F),
        darkMuted = Color(0xFF2E2117),
        darkTextPrimary = Color(0xFFF3F2E2),
        darkTextSecondary = Color(0xFFADAC9E),
        darkAccent = Color(0xFFF3F2E2),
        darkOnAccent = Color(0xFF1D1C11),
        darkBorder = Color(0x1AF3F2E2),
        darkBorderEmphasized = Color(0xFF605F52),
        lightInfo = Color(0xFF225BFF),
        darkInfo = Color(0xFF81A9FF),
        bodyFont = "Outfit",
        headingFont = "Outfit",
    ),
)

val LocalAstryxTheme = compositionLocalOf {
    AstryxThemeData.forPreset(AstryxThemePreset.INDIGO, isDark = false)
}

/// Meta Astryx Design System Tokens & Multi-Theme Engine for Flowra.
///
/// Faithfully ports design tokens, OKLCH-derived palettes, Figma-style
/// dark-mode bezel elevation rims, and motion curves from:
/// https://github.com/meta/astryx
library;

import 'package:flutter/material.dart';

/// Available Astryx-inspired visual theme presets selectable in Settings.
enum AstryxThemePreset {
  indigo('indigo', 'Flowra Indigo', 'Signature indigo accent on crisp Astryx surfaces'),
  neutral('neutral', 'Astryx Neutral', 'Minimalist grayscale palette with blue accents'),
  matcha('matcha', 'Astryx Matcha', 'Earthy botanical greens and warm organic surfaces'),
  stone('stone', 'Astryx Stone', 'Cool architectural slate and sandstone tones'),
  butter('butter', 'Astryx Butter', 'Warm golden cream surfaces with vivid blue & amber');

  final String key;
  final String displayName;
  final String description;

  const AstryxThemePreset(this.key, this.displayName, this.description);

  static AstryxThemePreset fromKey(String? key) {
    for (final preset in values) {
      if (preset.key == key) return preset;
    }
    return AstryxThemePreset.indigo;
  }
}

/// Elevation levels matching Astryx `--shadow-low` / `med` / `high`.
enum AstryxElevation { none, low, med, high }

/// Semantic and categorical tone keys matching Astryx Badge/Card/Banner variants.
enum AstryxTone {
  neutral,
  accent,
  info,
  success,
  warning,
  error,
  blue,
  cyan,
  green,
  orange,
  pink,
  purple,
  red,
  teal,
  yellow,
}

/// Exact Astryx spacing scale (`4px * step`).
class AstryxSpacing {
  AstryxSpacing._();

  static const double s2 = 2;
  static const double xs = 4;
  static const double s6 = 6;
  static const double sm = 8;
  static const double md = 12;
  static const double base = 16;
  static const double lg = 20;
  static const double xl = 24;
  static const double xxl = 32;
}

/// Exact Astryx radius tokens (`neutralTheme.ts` & `tokens.stylex.ts`).
class AstryxRadius {
  AstryxRadius._();

  static const double none = 0;
  static const double inner = 6; // 0.375rem
  static const double element = 10; // 0.625rem
  static const double container = 12; // 0.75rem
  static const double sheet = 20;
  static const double page = 28; // 1.75rem
  static const double full = 9999;
}

/// Exact Astryx motion tokens (`neutralTheme.ts` + `tokens.stylex.ts`).
class AstryxMotion {
  AstryxMotion._();

  static const Duration fast = Duration(milliseconds: 125);
  static const Duration medium = Duration(milliseconds: 300);
  static const Duration slow = Duration(milliseconds: 700);

  /// `--ease-standard`: cubic-bezier(0.24, 1, 0.4, 1)
  static const Curve standard = Cubic(0.24, 1.0, 0.4, 1.0);

  /// `--ease-exit`: cubic-bezier(0.3, 0, 0.6, 0.6)
  static const Curve exit = Cubic(0.3, 0.0, 0.6, 0.6);
}

/// Paired colors for a semantic or categorical tone (`INV11` contrast pairing).
@immutable
class AstryxToneColors {
  final Color solid;
  final Color onSolid;
  final Color muted;
  final Color onMuted;
  final Color border;
  final Color icon;
  final Color text;

  const AstryxToneColors({
    required this.solid,
    required this.onSolid,
    required this.muted,
    required this.onMuted,
    required this.border,
    required this.icon,
    required this.text,
  });
}

/// ThemeExtension storing all resolved Astryx tokens for the active mode/preset.
@immutable
class AstryxThemeData extends ThemeExtension<AstryxThemeData> {
  final AstryxThemePreset preset;
  final Brightness brightness;

  // Surface hierarchy
  final Color bgBody;
  final Color bgSurface;
  final Color bgCard;
  final Color bgPopover;
  final Color bgMuted;
  final Color bgInverted;

  // Text & Icon roles
  final Color textPrimary;
  final Color textSecondary;
  final Color textDisabled;
  final Color textAccent;
  final Color iconPrimary;
  final Color iconSecondary;

  // Accent & Neutral fills
  final Color accent;
  final Color onAccent;
  final Color accentMuted;
  final Color neutralFill;
  final Color overlayHover;
  final Color overlayPressed;

  // Border & Track tokens
  final Color border;
  final Color borderEmphasized;
  final Color borderControl;
  final Color track;

  // Typography family identifiers for display/heading/body
  final String bodyFontName;
  final String headingFontName;

  // Semantic & categorical palette map
  final Map<AstryxTone, AstryxToneColors> _tones;

  const AstryxThemeData({
    required this.preset,
    required this.brightness,
    required this.bgBody,
    required this.bgSurface,
    required this.bgCard,
    required this.bgPopover,
    required this.bgMuted,
    required this.bgInverted,
    required this.textPrimary,
    required this.textSecondary,
    required this.textDisabled,
    required this.textAccent,
    required this.iconPrimary,
    required this.iconSecondary,
    required this.accent,
    required this.onAccent,
    required this.accentMuted,
    required this.neutralFill,
    required this.overlayHover,
    required this.overlayPressed,
    required this.border,
    required this.borderEmphasized,
    required this.borderControl,
    required this.track,
    required this.bodyFontName,
    required this.headingFontName,
    required Map<AstryxTone, AstryxToneColors> tones,
  }) : _tones = tones;

  bool get isDark => brightness == Brightness.dark;

  /// Looks up a tone palette safely without special-case branching.
  AstryxToneColors tone(AstryxTone tone) =>
      _tones[tone] ?? _tones[AstryxTone.neutral]!;

  /// Returns Astryx elevation shadows (`low` / `med` / `high`).
  List<BoxShadow> shadows(AstryxElevation elevation) {
    if (elevation == AstryxElevation.none) return const [];
    if (!isDark) {
      return switch (elevation) {
        AstryxElevation.low => const [
            BoxShadow(
                color: Color(0x0D000000), blurRadius: 4, offset: Offset(0, 2)),
            BoxShadow(
                color: Color(0x14000000), blurRadius: 8, offset: Offset(0, 4)),
          ],
        AstryxElevation.med => const [
            BoxShadow(
                color: Color(0x0D000000), blurRadius: 4, offset: Offset(0, 2)),
            BoxShadow(
                color: Color(0x1A000000),
                blurRadius: 12,
                offset: Offset(0, 4)),
          ],
        AstryxElevation.high => const [
            BoxShadow(
                color: Color(0x17000000), blurRadius: 6, offset: Offset(0, 4)),
            BoxShadow(
                color: Color(0x21000000),
                blurRadius: 24,
                offset: Offset(0, 12)),
          ],
        AstryxElevation.none => const [],
      };
    }
    return switch (elevation) {
      AstryxElevation.low => const [
          BoxShadow(
              color: Color(0x40000000), blurRadius: 6, offset: Offset(0, 2)),
          BoxShadow(
              color: Color(0x66000000), blurRadius: 10, offset: Offset(0, 4)),
        ],
      AstryxElevation.med => const [
          BoxShadow(
              color: Color(0x59000000), blurRadius: 6, offset: Offset(0, 2)),
          BoxShadow(
              color: Color(0x80000000), blurRadius: 14, offset: Offset(0, 5)),
        ],
      AstryxElevation.high => const [
          BoxShadow(
              color: Color(0x80000000), blurRadius: 8, offset: Offset(0, 4)),
          BoxShadow(
              color: Color(0xB3000000), blurRadius: 24, offset: Offset(0, 12)),
        ],
      AstryxElevation.none => const [],
    };
  }

  /// Dark mode uses Astryx's subtle white rim highlight ("Figma bezel").
  Color bezelBorder(AstryxElevation elevation) {
    if (!isDark) return border;
    return switch (elevation) {
      AstryxElevation.none => border,
      AstryxElevation.low => Colors.white.withValues(alpha: 0.09),
      AstryxElevation.med => Colors.white.withValues(alpha: 0.12),
      AstryxElevation.high => Colors.white.withValues(alpha: 0.16),
    };
  }

  /// Resolves the Astryx theme extension from context, falling back cleanly
  /// when widgets are mounted in bare `MaterialApp` test harnesses.
  static AstryxThemeData of(BuildContext context) {
    final theme = Theme.of(context);
    return theme.extension<AstryxThemeData>() ??
        forPresetStatic(AstryxThemePreset.indigo, theme.brightness);
  }

  /// Constructs an [AstryxThemeData] for a given preset and brightness.
  factory AstryxThemeData.forPreset(
    AstryxThemePreset preset,
    Brightness brightness,
  ) {
    return forPresetStatic(preset, brightness);
  }

  static AstryxThemeData forPresetStatic(
    AstryxThemePreset preset,
    Brightness brightness,
  ) {
    final isDark = brightness == Brightness.dark;
    final spec = _presetSpecs[preset]!;

    final bgBody = isDark ? spec.darkBody : spec.lightBody;
    final bgSurface = isDark ? spec.darkSurface : spec.lightSurface;
    final bgCard = isDark ? spec.darkCard : spec.lightCard;
    final bgPopover = isDark ? spec.darkPopover : spec.lightPopover;
    final bgMuted = isDark ? spec.darkMuted : spec.lightMuted;
    final textPrimary = isDark ? spec.darkTextPrimary : spec.lightTextPrimary;
    final textSecondary =
        isDark ? spec.darkTextSecondary : spec.lightTextSecondary;
    final accent = isDark ? spec.darkAccent : spec.lightAccent;
    final onAccent = isDark ? spec.darkOnAccent : spec.lightOnAccent;
    final border = isDark ? spec.darkBorder : spec.lightBorder;
    final borderEmphasized =
        isDark ? spec.darkBorderEmphasized : spec.lightBorderEmphasized;

    final neutralFill = isDark
        ? textPrimary.withValues(alpha: 0.14)
        : textPrimary.withValues(alpha: 0.07);

    // Core semantic colors derived from Astryx neutralTheme / palette specs
    final infoSolid = isDark ? spec.darkInfo : spec.lightInfo;
    final successSolid = isDark ? spec.darkSuccess : spec.lightSuccess;
    final warningSolid = isDark ? spec.darkWarning : spec.lightWarning;
    final errorSolid = isDark ? spec.darkError : spec.lightError;

    AstryxToneColors makeTone({
      required Color solid,
      required Color lightText,
      required Color darkText,
      Color? onSolidLight,
      Color? onSolidDark,
      Color? lightMutedBg,
      Color? darkMutedBg,
    }) {
      final fg = isDark ? darkText : lightText;
      return AstryxToneColors(
        solid: solid,
        onSolid: isDark
            ? (onSolidDark ?? const Color(0xFF111111))
            : (onSolidLight ?? Colors.white),
        muted: isDark
            ? (darkMutedBg ?? solid.withValues(alpha: 0.18))
            : (lightMutedBg ?? solid.withValues(alpha: 0.12)),
        onMuted: fg,
        border: solid.withValues(alpha: isDark ? 0.36 : 0.28),
        icon: fg,
        text: fg,
      );
    }

    final tones = <AstryxTone, AstryxToneColors>{
      AstryxTone.neutral: AstryxToneColors(
        solid: isDark ? const Color(0xFFE2E2E2) : const Color(0xFF1B1B1B),
        onSolid: isDark ? const Color(0xFF111111) : Colors.white,
        muted: neutralFill,
        onMuted: textPrimary,
        border: borderEmphasized,
        icon: textSecondary,
        text: textPrimary,
      ),
      AstryxTone.accent: makeTone(
        solid: accent,
        lightText: accent,
        darkText: isDark ? accent : accent,
        onSolidLight: spec.lightOnAccent,
        onSolidDark: spec.darkOnAccent,
        lightMutedBg: accent.withValues(alpha: 0.12),
        darkMutedBg: accent.withValues(alpha: 0.20),
      ),
      AstryxTone.info: makeTone(
        solid: infoSolid,
        lightText: const Color(0xFF0055B3),
        darkText: const Color(0xFF93BCFF),
      ),
      AstryxTone.success: makeTone(
        solid: successSolid,
        lightText: const Color(0xFF146C14),
        darkText: const Color(0xFF7AD268),
      ),
      AstryxTone.warning: makeTone(
        solid: warningSolid,
        lightText: const Color(0xFF8C5A00),
        darkText: const Color(0xFFFFD84D),
        onSolidLight: const Color(0xFF111111),
        onSolidDark: const Color(0xFF111111),
      ),
      AstryxTone.error: makeTone(
        solid: errorSolid,
        lightText: const Color(0xFFB41E2B),
        darkText: const Color(0xFFFF9388),
      ),
      AstryxTone.blue: makeTone(
        solid: infoSolid,
        lightText: const Color(0xFF042F97),
        darkText: const Color(0xFFAFD7FF),
      ),
      AstryxTone.cyan: makeTone(
        solid: isDark ? const Color(0xFF26C6DA) : const Color(0xFF0C6F82),
        lightText: const Color(0xFF014975),
        darkText: const Color(0xFFA1EEF9),
      ),
      AstryxTone.green: makeTone(
        solid: successSolid,
        lightText: const Color(0xFF09441F),
        darkText: const Color(0xFFA5F690),
      ),
      AstryxTone.orange: makeTone(
        solid: isDark ? const Color(0xFFF7A266) : const Color(0xFFD57113),
        lightText: const Color(0xFF733100),
        darkText: const Color(0xFFFFB37E),
      ),
      AstryxTone.pink: makeTone(
        solid: isDark ? const Color(0xFFEC407A) : const Color(0xFFB10E69),
        lightText: const Color(0xFF650053),
        darkText: const Color(0xFFFEADE3),
      ),
      AstryxTone.purple: makeTone(
        solid: isDark ? const Color(0xFFA594FF) : const Color(0xFF5B08D8),
        lightText: const Color(0xFF3E0697),
        darkText: const Color(0xFFC4B5FD),
      ),
      AstryxTone.red: makeTone(
        solid: errorSolid,
        lightText: const Color(0xFF7B0210),
        darkText: const Color(0xFFFFB2B8),
      ),
      AstryxTone.teal: makeTone(
        solid: isDark ? const Color(0xFF40DCCD) : const Color(0xFF0C7365),
        lightText: const Color(0xFF083943),
        darkText: const Color(0xFF7BE8DF),
      ),
      AstryxTone.yellow: makeTone(
        solid: warningSolid,
        lightText: const Color(0xFF753F07),
        darkText: const Color(0xFFFBCE03),
        onSolidLight: const Color(0xFF111111),
        onSolidDark: const Color(0xFF111111),
      ),
    };

    return AstryxThemeData(
      preset: preset,
      brightness: brightness,
      bgBody: bgBody,
      bgSurface: bgSurface,
      bgCard: bgCard,
      bgPopover: bgPopover,
      bgMuted: bgMuted,
      bgInverted: isDark ? const Color(0xFFF1F1F1) : const Color(0xFF1B1B1B),
      textPrimary: textPrimary,
      textSecondary: textSecondary,
      textDisabled: textPrimary.withValues(alpha: 0.38),
      textAccent: accent,
      iconPrimary: textPrimary,
      iconSecondary: textSecondary,
      accent: accent,
      onAccent: onAccent,
      accentMuted: accent.withValues(alpha: isDark ? 0.22 : 0.12),
      neutralFill: neutralFill,
      overlayHover: textPrimary.withValues(alpha: 0.05),
      overlayPressed: textPrimary.withValues(alpha: 0.10),
      border: border,
      borderEmphasized: borderEmphasized,
      borderControl:
          isDark ? const Color(0xFF6A6A70) : const Color(0xFF848489),
      track: isDark
          ? Colors.white.withValues(alpha: 0.16)
          : Colors.black.withValues(alpha: 0.12),
      bodyFontName: spec.bodyFont,
      headingFontName: spec.headingFont,
      tones: tones,
    );
  }

  @override
  ThemeExtension<AstryxThemeData> copyWith({
    AstryxThemePreset? preset,
    Brightness? brightness,
  }) {
    if (preset != null || brightness != null) {
      return forPresetStatic(
        preset ?? this.preset,
        brightness ?? this.brightness,
      );
    }
    return this;
  }

  @override
  ThemeExtension<AstryxThemeData> lerp(
      covariant ThemeExtension<AstryxThemeData>? other, double t) {
    if (other is! AstryxThemeData) return this;
    return t < 0.5 ? this : other;
  }
}

class _PresetSpec {
  final Color lightBody;
  final Color lightSurface;
  final Color lightCard;
  final Color lightPopover;
  final Color lightMuted;
  final Color lightTextPrimary;
  final Color lightTextSecondary;
  final Color lightAccent;
  final Color lightOnAccent;
  final Color lightBorder;
  final Color lightBorderEmphasized;

  final Color darkBody;
  final Color darkSurface;
  final Color darkCard;
  final Color darkPopover;
  final Color darkMuted;
  final Color darkTextPrimary;
  final Color darkTextSecondary;
  final Color darkAccent;
  final Color darkOnAccent;
  final Color darkBorder;
  final Color darkBorderEmphasized;

  final Color lightInfo;
  final Color darkInfo;

  Color get lightSuccess => const Color(0xFF198100);
  Color get darkSuccess => const Color(0xFF64AF4C);
  Color get lightWarning => const Color(0xFFF59E0B);
  Color get darkWarning => const Color(0xFFFFCE2F);
  Color get lightError => const Color(0xFFC9303A);
  Color get darkError => const Color(0xFFFF705D);

  final String bodyFont;
  final String headingFont;

  const _PresetSpec({
    required this.lightBody,
    required this.lightSurface,
    required this.lightCard,
    required this.lightPopover,
    required this.lightMuted,
    required this.lightTextPrimary,
    required this.lightTextSecondary,
    required this.lightAccent,
    required this.lightOnAccent,
    required this.lightBorder,
    required this.lightBorderEmphasized,
    required this.darkBody,
    required this.darkSurface,
    required this.darkCard,
    required this.darkPopover,
    required this.darkMuted,
    required this.darkTextPrimary,
    required this.darkTextSecondary,
    required this.darkAccent,
    required this.darkOnAccent,
    required this.darkBorder,
    required this.darkBorderEmphasized,
    this.lightInfo = const Color(0xFF0074E2),
    this.darkInfo = const Color(0xFF6D9CFE),
    this.bodyFont = 'Figtree',
    this.headingFont = 'Figtree',
  });
}

const Map<AstryxThemePreset, _PresetSpec> _presetSpecs = {
  // Flowra signature indigo accent paired with Astryx Neutral structural geometry
  AstryxThemePreset.indigo: _PresetSpec(
    lightBody: Color(0xFFF3F4F8),
    lightSurface: Color(0xFFFFFFFF),
    lightCard: Color(0xFFFFFFFF),
    lightPopover: Color(0xFFFFFFFF),
    lightMuted: Color(0xFFECEDF3),
    lightTextPrimary: Color(0xFF0F1322),
    lightTextSecondary: Color(0xFF4B5568),
    lightAccent: Color(0xFF4F46E5),
    lightOnAccent: Colors.white,
    lightBorder: Color(0x140F1322),
    lightBorderEmphasized: Color(0xFFD5D8E4),
    darkBody: Color(0xFF111218),
    darkSurface: Color(0xFF1A1C24),
    darkCard: Color(0xFF181A22),
    darkPopover: Color(0xFF222530),
    darkMuted: Color(0xFF20222C),
    darkTextPrimary: Color(0xFFF3F4F8),
    darkTextSecondary: Color(0xFFA6ACBE),
    darkAccent: Color(0xFF7B82FF),
    darkOnAccent: Color(0xFF0B0D18),
    darkBorder: Color(0x1AF3F4F8),
    darkBorderEmphasized: Color(0xFF343848),
  ),

  // @astryxdesign/theme-neutral exact palette values
  AstryxThemePreset.neutral: _PresetSpec(
    lightBody: Color(0xFFF1F1F1),
    lightSurface: Color(0xFFFFFFFF),
    lightCard: Color(0xFFFFFFFF),
    lightPopover: Color(0xFFFFFFFF),
    lightMuted: Color(0xFFE7E7E7),
    lightTextPrimary: Color(0xFF000000),
    lightTextSecondary: Color(0xFF474747),
    lightAccent: Color(0xFF1B1B1B),
    lightOnAccent: Colors.white,
    lightBorder: Color(0x14000000),
    lightBorderEmphasized: Color(0xFFD4D4D4),
    darkBody: Color(0xFF141414),
    darkSurface: Color(0xFF222222),
    darkCard: Color(0xFF1B1B1B),
    darkPopover: Color(0xFF262626),
    darkMuted: Color(0xFF1E1E1E),
    darkTextPrimary: Color(0xFFFFFFFF),
    darkTextSecondary: Color(0xFFABABAB),
    darkAccent: Color(0xFFF1F1F1),
    darkOnAccent: Color(0xFF111111),
    darkBorder: Color(0x1AFFFFFF),
    darkBorderEmphasized: Color(0xFF474747),
  ),

  // @astryxdesign/theme-matcha exact palette values
  AstryxThemePreset.matcha: _PresetSpec(
    lightBody: Color(0xFFF0F0E0),
    lightSurface: Color(0xFFFFFFFF),
    lightCard: Color(0xFFFFFFFF),
    lightPopover: Color(0xFFFFFFFF),
    lightMuted: Color(0xFFE7EAD4),
    lightTextPrimary: Color(0xFF21270A),
    lightTextSecondary: Color(0xFF5A6B2A),
    lightAccent: Color(0xFF3E481D),
    lightOnAccent: Colors.white,
    lightBorder: Color(0xFFDCE3CE),
    lightBorderEmphasized: Color(0xFFB7C29E),
    darkBody: Color(0xFF12140E),
    darkSurface: Color(0xFF1E2016),
    darkCard: Color(0xFF1A1C14),
    darkPopover: Color(0xFF24281B),
    darkMuted: Color(0xFF171912),
    darkTextPrimary: Color(0xFFC0CBA9),
    darkTextSecondary: Color(0xFFA8BF6A),
    darkAccent: Color(0xFFC0CBA9),
    darkOnAccent: Color(0xFF1E2016),
    darkBorder: Color(0x1AC0CBA9),
    darkBorderEmphasized: Color(0xFF4C552E),
    bodyFont: 'DM Sans',
    headingFont: 'DM Sans',
  ),

  // @astryxdesign/theme-stone exact palette values
  AstryxThemePreset.stone: _PresetSpec(
    lightBody: Color(0xFFF0F0F7),
    lightSurface: Color(0xFFFFFFFF),
    lightCard: Color(0xFFFFFFFF),
    lightPopover: Color(0xFFFFFFFF),
    lightMuted: Color(0xFFE2E2E8),
    lightTextPrimary: Color(0xFF25252A),
    lightTextSecondary: Color(0xFF5F5F64),
    lightAccent: Color(0xFF25252A),
    lightOnAccent: Colors.white,
    lightBorder: Color(0x1425252A),
    lightBorderEmphasized: Color(0xFFC6C5D0),
    darkBody: Color(0xFF101018),
    darkSurface: Color(0xFF1B1B21),
    darkCard: Color(0xFF1B1B21),
    darkPopover: Color(0xFF25252A),
    darkMuted: Color(0xFF25252A),
    darkTextPrimary: Color(0xFFF0F0F9),
    darkTextSecondary: Color(0xFFABABB3),
    darkAccent: Color(0xFFF0F0F9),
    darkOnAccent: Color(0xFF1B1B21),
    darkBorder: Color(0x1AF0F0F9),
    darkBorderEmphasized: Color(0xFF46464E),
    bodyFont: 'Figtree',
    headingFont: 'Montserrat',
  ),

  // @astryxdesign/theme-butter exact palette values
  AstryxThemePreset.butter: _PresetSpec(
    lightBody: Color(0xFFFDFBE4),
    lightSurface: Color(0xFFFFFFFF),
    lightCard: Color(0xFFFFFFFF),
    lightPopover: Color(0xFFFFFFFF),
    lightMuted: Color(0xFFF3F2E2),
    lightTextPrimary: Color(0xFF1D1C11),
    lightTextSecondary: Color(0xFF605F52),
    lightAccent: Color(0xFF225BFF),
    lightOnAccent: Colors.white,
    lightBorder: Color(0xFFE5E3D4),
    lightBorderEmphasized: Color(0xFFC7C4B2),
    darkBody: Color(0xFF1A120C),
    darkSurface: Color(0xFF261A13),
    darkCard: Color(0xFF2E2117),
    darkPopover: Color(0xFF3A2A1F),
    darkMuted: Color(0xFF2E2117),
    darkTextPrimary: Color(0xFFF3F2E2),
    darkTextSecondary: Color(0xFFADAC9E),
    darkAccent: Color(0xFFF3F2E2),
    darkOnAccent: Color(0xFF1D1C11),
    darkBorder: Color(0x1AF3F2E2),
    darkBorderEmphasized: Color(0xFF605F52),
    lightInfo: Color(0xFF225BFF),
    darkInfo: Color(0xFF81A9FF),
    bodyFont: 'Outfit',
    headingFont: 'Outfit',
  ),
};

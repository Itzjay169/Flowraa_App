/// Theme configuration for Flowra powered by the Meta Astryx design tokens.
/// Supports Light, Dark, and System modes across 5 Astryx palettes:
/// Flowra Indigo, Neutral, Matcha, Stone, and Butter.
library;

import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:flowra/design_system/astryx_tokens.dart';

class AppTheme {
  AppTheme._();

  // Brand & semantic color constants (kept for backwards compatibility)
  static const Color primaryBlue = Color(0xFF4F46E5);
  static const Color primaryIndigo = Color(0xFF6366F1);
  static const Color studyBlue = Color(0xFF3B82F6);
  static const Color successGreen = Color(0xFF10B981);
  static const Color warningOrange = Color(0xFFF59E0B);
  static const Color dangerRed = Color(0xFFEF4444);
  static const Color budgetSafe = Color(0xFF22C55E);

  // Legacy surface tokens mapped cleanly to default dark/light anchors
  static const Color darkBg = Color(0xFF111218);
  static const Color darkSurface = Color(0xFF1A1C24);
  static const Color darkSurfaceHigh = Color(0xFF222530);
  static const Color darkBorder = Color(0x1AF3F4F8);

  static const Color lightBg = Color(0xFFF3F4F8);
  static const Color lightSurface = Color(0xFFFFFFFF);
  static const Color lightSurfaceHigh = Color(0xFFECEDF3);
  static const Color lightBorder = Color(0x140F1322);

  static TextTheme _buildTextTheme(TextTheme base, AstryxThemeData ax) {
    final isTest =
        WidgetsBinding.instance.runtimeType.toString().contains('Test');
    TextTheme themed = isTest
        ? base
        : switch (ax.bodyFontName) {
            'DM Sans' => GoogleFonts.dmSansTextTheme(base),
            'Outfit' => GoogleFonts.outfitTextTheme(base),
            _ => GoogleFonts.figtreeTextTheme(base),
          };

    final headingStyle = isTest
        ? null
        : switch (ax.headingFontName) {
            'Montserrat' => GoogleFonts.montserrat(),
            'DM Sans' => GoogleFonts.dmSans(),
            'Outfit' => GoogleFonts.outfit(),
            _ => GoogleFonts.figtree(),
          };

    return themed
        .apply(
          bodyColor: ax.textPrimary,
          displayColor: ax.textPrimary,
        )
        .copyWith(
          headlineLarge: themed.headlineLarge?.merge(headingStyle).copyWith(
                fontWeight: FontWeight.w700,
                letterSpacing: -0.5,
              ),
          headlineMedium: themed.headlineMedium?.merge(headingStyle).copyWith(
                fontWeight: FontWeight.w700,
                letterSpacing: -0.4,
              ),
          titleLarge: themed.titleLarge?.merge(headingStyle).copyWith(
                fontWeight: FontWeight.w700,
                letterSpacing: -0.25,
              ),
          titleMedium: themed.titleMedium?.copyWith(
            fontWeight: FontWeight.w600,
            letterSpacing: -0.1,
          ),
          bodyMedium: themed.bodyMedium?.copyWith(
            fontSize: 14,
            height: 1.45,
          ),
          bodySmall: themed.bodySmall?.copyWith(
            fontSize: 12,
            color: ax.textSecondary,
            height: 1.4,
          ),
        );
  }

  static ThemeData lightTheme([
    AstryxThemePreset preset = AstryxThemePreset.indigo,
  ]) =>
      _buildTheme(preset, Brightness.light);

  static ThemeData darkTheme([
    AstryxThemePreset preset = AstryxThemePreset.indigo,
  ]) =>
      _buildTheme(preset, Brightness.dark);

  static ThemeData _buildTheme(
    AstryxThemePreset preset,
    Brightness brightness,
  ) {
    final isDark = brightness == Brightness.dark;
    final ax = AstryxThemeData.forPresetStatic(preset, brightness);
    final base = isDark
        ? ThemeData.dark(useMaterial3: true)
        : ThemeData.light(useMaterial3: true);
    final textTheme = _buildTextTheme(base.textTheme, ax);
    final errorTone = ax.tone(AstryxTone.error);
    final infoTone = ax.tone(AstryxTone.info);

    final colorScheme = ColorScheme.fromSeed(
      seedColor: ax.accent,
      brightness: brightness,
      primary: ax.accent,
      onPrimary: ax.onAccent,
      secondary: infoTone.solid,
      surface: ax.bgSurface,
      onSurface: ax.textPrimary,
      onSurfaceVariant: ax.textSecondary,
      error: errorTone.solid,
      onError: errorTone.onSolid,
      outline: ax.borderEmphasized,
      outlineVariant: ax.border,
    );

    return base.copyWith(
      colorScheme: colorScheme,
      scaffoldBackgroundColor: ax.bgBody,
      textTheme: textTheme,
      extensions: [ax],
      appBarTheme: AppBarTheme(
        backgroundColor: ax.bgBody,
        foregroundColor: ax.textPrimary,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: false,
        titleTextStyle: textTheme.titleLarge?.copyWith(
          fontSize: 20,
          fontWeight: FontWeight.w700,
          color: ax.textPrimary,
        ),
        iconTheme: IconThemeData(color: ax.iconPrimary),
      ),
      cardTheme: CardThemeData(
        color: ax.bgCard,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.container),
          side: BorderSide(color: ax.border),
        ),
      ),
      bottomNavigationBarTheme: BottomNavigationBarThemeData(
        backgroundColor: ax.bgSurface,
        selectedItemColor: ax.accent,
        unselectedItemColor: ax.textSecondary,
        type: BottomNavigationBarType.fixed,
        elevation: 0,
        selectedLabelStyle: textTheme.labelMedium?.copyWith(
          fontSize: 11.5,
          fontWeight: FontWeight.w600,
        ),
        unselectedLabelStyle: textTheme.labelMedium?.copyWith(
          fontSize: 11.5,
          fontWeight: FontWeight.w500,
        ),
      ),
      floatingActionButtonTheme: FloatingActionButtonThemeData(
        backgroundColor: ax.accent,
        foregroundColor: ax.onAccent,
        elevation: 2,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.container),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: ax.bgSurface,
        hintStyle: TextStyle(color: ax.textDisabled),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.element),
          borderSide: BorderSide(color: ax.borderEmphasized),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.element),
          borderSide: BorderSide(color: ax.borderEmphasized),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.element),
          borderSide: BorderSide(color: ax.accent, width: 1.8),
        ),
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 14, vertical: 13),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: ax.accent,
          foregroundColor: ax.onAccent,
          elevation: 0,
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 13),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AstryxRadius.element),
          ),
          textStyle: textTheme.labelLarge?.copyWith(
            fontSize: 15,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: ax.textPrimary,
          side: BorderSide(color: ax.borderEmphasized, width: 1.5),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AstryxRadius.element),
          ),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor: ax.accent,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AstryxRadius.element),
          ),
        ),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: ax.bgPopover,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.sheet),
          side: BorderSide(color: ax.bezelBorder(AstryxElevation.high)),
        ),
      ),
      bottomSheetTheme: BottomSheetThemeData(
        backgroundColor: ax.bgPopover,
        surfaceTintColor: Colors.transparent,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(
            top: Radius.circular(AstryxRadius.sheet),
          ),
        ),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: ax.bgSurface,
        selectedColor: ax.accentMuted,
        side: BorderSide(color: ax.border),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.full),
        ),
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: ax.bgInverted,
        contentTextStyle: TextStyle(
          color: isDark ? const Color(0xFF111111) : Colors.white,
          fontWeight: FontWeight.w500,
        ),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AstryxRadius.element),
        ),
      ),
      dividerTheme: DividerThemeData(color: ax.border, thickness: 1),
      switchTheme: SwitchThemeData(
        thumbColor: WidgetStateProperty.resolveWith((states) {
          if (states.contains(WidgetState.selected)) return ax.onAccent;
          return ax.textSecondary;
        }),
        trackColor: WidgetStateProperty.resolveWith((states) {
          if (states.contains(WidgetState.selected)) return ax.accent;
          return ax.neutralFill;
        }),
        trackOutlineColor: WidgetStateProperty.all(ax.borderEmphasized),
      ),
    );
  }
}

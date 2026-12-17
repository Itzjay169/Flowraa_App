import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/utils/theme.dart';

void main() {
  group('AstryxThemeData & AppTheme presets', () {
    test('AstryxThemePreset.fromKey resolves known keys and defaults safely',
        () {
      expect(AstryxThemePreset.fromKey('indigo'), AstryxThemePreset.indigo);
      expect(AstryxThemePreset.fromKey('neutral'), AstryxThemePreset.neutral);
      expect(AstryxThemePreset.fromKey('matcha'), AstryxThemePreset.matcha);
      expect(AstryxThemePreset.fromKey('stone'), AstryxThemePreset.stone);
      expect(AstryxThemePreset.fromKey('butter'), AstryxThemePreset.butter);
      expect(AstryxThemePreset.fromKey('unknown'), AstryxThemePreset.indigo);
      expect(AstryxThemePreset.fromKey(null), AstryxThemePreset.indigo);
    });

    test('All 5 presets build light and dark themes with AstryxThemeData', () {
      for (final preset in AstryxThemePreset.values) {
        final light = AppTheme.lightTheme(preset);
        final dark = AppTheme.darkTheme(preset);

        final lightAx = light.extension<AstryxThemeData>();
        final darkAx = dark.extension<AstryxThemeData>();

        expect(lightAx, isNotNull);
        expect(darkAx, isNotNull);
        expect(lightAx!.isDark, isFalse);
        expect(darkAx!.isDark, isTrue);
        expect(lightAx.preset, preset);
        expect(darkAx.preset, preset);

        for (final tone in AstryxTone.values) {
          final lt = lightAx.tone(tone);
          final dt = darkAx.tone(tone);
          expect(lt.solid.a, greaterThan(0));
          expect(dt.solid.a, greaterThan(0));
        }

        expect(lightAx.shadows(AstryxElevation.none), isEmpty);
        expect(darkAx.shadows(AstryxElevation.med), isNotEmpty);
      }
    });

    testWidgets('AstryxThemeData.of falls back cleanly inside bare MaterialApp',
        (tester) async {
      AstryxThemeData? captured;

      await tester.pumpWidget(
        MaterialApp(
          home: Builder(
            builder: (context) {
              captured = AstryxThemeData.of(context);
              return const SizedBox.shrink();
            },
          ),
        ),
      );

      expect(captured, isNotNull);
      expect(captured!.preset, AstryxThemePreset.indigo);
    });
  });

  group('Astryx UI Components', () {
    testWidgets('AstryxCard renders all variants and handles onTap',
        (tester) async {
      var tapped = false;

      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.darkTheme(AstryxThemePreset.neutral),
          home: Scaffold(
            body: Column(
              children: [
                AstryxCard(
                  elevation: AstryxElevation.med,
                  onTap: () => tapped = true,
                  child: const Text('Interactive Card'),
                ),
                const AstryxCard(
                  variant: AstryxCardVariant.muted,
                  child: Text('Muted Card'),
                ),
                const AstryxCard(
                  variant: AstryxCardVariant.tinted,
                  tone: AstryxTone.success,
                  child: Text('Tinted Card'),
                ),
                const AstryxCard(
                  variant: AstryxCardVariant.transparent,
                  child: Text('Transparent Card'),
                ),
              ],
            ),
          ),
        ),
      );

      expect(find.text('Interactive Card'), findsOneWidget);
      expect(find.text('Muted Card'), findsOneWidget);
      expect(find.text('Tinted Card'), findsOneWidget);
      expect(find.text('Transparent Card'), findsOneWidget);

      await tester.tap(find.text('Interactive Card'));
      await tester.pump();
      expect(tapped, isTrue);
    });

    testWidgets('AstryxButton triggers onPressed and respects isLoading',
        (tester) async {
      var count = 0;

      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.lightTheme(AstryxThemePreset.matcha),
          home: Scaffold(
            body: Column(
              children: [
                AstryxButton(
                  label: 'Primary Action',
                  icon: Icons.bolt_rounded,
                  isFullWidth: true,
                  onPressed: () => count++,
                ),
                AstryxButton(
                  label: 'Loading Action',
                  isLoading: true,
                  onPressed: () => count++,
                ),
                const AstryxButton(
                  label: 'Delete',
                  variant: AstryxButtonVariant.destructive,
                ),
              ],
            ),
          ),
        ),
      );

      await tester.tap(find.text('Primary Action'));
      await tester.pump();
      expect(count, 1);

      expect(find.byType(CircularProgressIndicator), findsOneWidget);
      expect(find.text('Delete'), findsOneWidget);
    });

    testWidgets('AstryxBadge lays out cleanly inside unbounded horizontal scroll',
        (tester) async {
      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.lightTheme(AstryxThemePreset.butter),
          home: const Scaffold(
            body: SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  AstryxBadge(
                    label: 'Active',
                    tone: AstryxTone.success,
                    showStatusDot: true,
                  ),
                  SizedBox(width: 8),
                  AstryxBadge(
                    label: 'SOLID',
                    tone: AstryxTone.accent,
                    isSolid: true,
                    isCompact: true,
                  ),
                ],
              ),
            ),
          ),
        ),
      );

      expect(find.text('Active'), findsOneWidget);
      expect(find.text('SOLID'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });

    testWidgets('AstryxBanner expands collapsible body on tap', (tester) async {
      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.darkTheme(AstryxThemePreset.stone),
          home: const Scaffold(
            body: AstryxBanner(
              tone: AstryxTone.warning,
              title: 'Restricted Settings',
              description: 'How to enable Usage Access safely.',
              isCollapsible: true,
              initiallyExpanded: false,
              body: Text('Step 1: Open App Info'),
            ),
          ),
        ),
      );

      expect(find.text('Restricted Settings'), findsOneWidget);
      expect(find.text('Step 1: Open App Info'), findsNothing);

      await tester.tap(find.text('Restricted Settings'));
      await tester.pumpAndSettle();

      expect(find.text('Step 1: Open App Info'), findsOneWidget);
    });

    testWidgets('AstryxSegmentedControl switches values cleanly',
        (tester) async {
      var selected = 'day';

      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.lightTheme(),
          home: Scaffold(
            body: StatefulBuilder(
              builder: (context, setState) {
                return AstryxSegmentedControl<String>(
                  value: selected,
                  segments: const [
                    AstryxSegment(value: 'day', label: 'Daily'),
                    AstryxSegment(value: 'week', label: 'Weekly'),
                    AstryxSegment(value: 'month', label: 'Monthly'),
                  ],
                  onChanged: (val) => setState(() => selected = val),
                );
              },
            ),
          ),
        ),
      );

      await tester.tap(find.text('Weekly'));
      await tester.pumpAndSettle();
      expect(selected, 'week');
    });

    testWidgets('AstryxProgressBar and AstryxItem render cleanly',
        (tester) async {
      var itemTapped = false;

      await tester.pumpWidget(
        MaterialApp(
          theme: AppTheme.darkTheme(),
          home: Scaffold(
            body: Column(
              children: [
                const AstryxProgressBar(
                  value: 0.75,
                  label: 'Monthly Budget',
                  valueLabel: '75%',
                  tone: AstryxTone.accent,
                  marks: [AstryxProgressMark(position: 0.8, tooltip: '80%')],
                ),
                const AstryxDivider(),
                AstryxItem(
                  icon: Icons.palette_outlined,
                  title: 'Design Palette',
                  subtitle: 'Astryx Neutral',
                  onTap: () => itemTapped = true,
                ),
              ],
            ),
          ),
        ),
      );

      expect(find.text('Monthly Budget'), findsOneWidget);
      expect(find.text('75%'), findsOneWidget);
      expect(find.text('Design Palette'), findsOneWidget);

      await tester.tap(find.text('Design Palette'));
      await tester.pump();
      expect(itemTapped, isTrue);
    });
  });
}
